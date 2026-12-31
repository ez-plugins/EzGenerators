package com.ezplugins.ezgenerators;

import com.ezplugins.ezgenerators.listener.CobbleGeneratorListener;
import com.ezplugins.ezgenerators.mines.MineProfileService;
import com.ezplugins.ezgenerators.upgrade.BasaltGeneratorUpgradeServiceImpl;
import com.ezplugins.ezgenerators.upgrade.CobbleGeneratorUpgradeServiceImpl;
import com.ezplugins.ezgenerators.upgrade.ObsidianGeneratorUpgradeServiceImpl;
import com.ezplugins.ezgenerators.api.BasaltGeneratorUpgradeService;
import com.ezplugins.ezgenerators.api.CobbleGeneratorUpgradeService;
import com.ezplugins.ezgenerators.api.ObsidianGeneratorUpgradeService;
import com.ezplugins.ezgenerators.command.MySQLGeneratorData;
import com.ezplugins.ezgenerators.command.PlayerGeneratorData;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;


/**
 * Entry point for the EzGenerators plugin.
 */
public final class EzGeneratorsPlugin extends JavaPlugin {

    private com.ezplugins.ezgenerators.ownership.GeneratorOwnership ownership;
    public com.ezplugins.ezgenerators.ownership.GeneratorOwnership ownership() { return ownership; }
    private com.ezplugins.ezgenerators.gui.GuiConfig gui;
    public com.ezplugins.ezgenerators.gui.GuiConfig gui() { return gui; }
    private com.ezplugins.ezgenerators.i18n.Messages messages;
    public String text(org.bukkit.command.CommandSender sender, String key, Object... args) {
        return messages.text(sender, key, args);
    }
    private com.ezplugins.ezgenerators.progression.Progression progression;
    public com.ezplugins.ezgenerators.progression.Progression progression() { return progression; }

    public com.ezplugins.ezgenerators.api.GeneratorUpgradeService service(String type) {
        return switch (type) {
            case "cobble" -> cobbleService;
            case "basalt" -> basaltService;
            case "obsidian" -> obsidianService;
            default -> null;
        };
    }
    private Runnable unregisterExpansion;
    private CobbleGeneratorUpgradeService cobbleService;
    private BasaltGeneratorUpgradeService basaltService;
    private ObsidianGeneratorUpgradeService obsidianService;
    private PlayerGeneratorData playerGeneratorData;
    private MineProfileService mineProfileService;
    private com.ezplugins.ezgenerators.command.GeneratorCommand commandExecutor;
    private com.ezplugins.ezgenerators.admin.AdminCommands adminCommands;
    public com.ezplugins.ezgenerators.admin.AdminCommands adminCommands() { return adminCommands; }
    public void refreshPlayerMetadata(org.bukkit.entity.Player player) {
        if (commandExecutor != null) commandExecutor.refreshPlayerMetadata(player);
    }

    @Override
        public void onEnable() {

        // Save config.yml and all other default config files if missing
        saveDefaultConfig();
        saveResourceIfMissing("cobblestone.yml");
        saveResourceIfMissing("basalt.yml");
        saveResourceIfMissing("obsidian.yml");
        saveResourceIfMissing("mysql.yml");
        saveResourceIfMissing("player-generators.yml");
        saveResourceIfMissing("mines.yml");
        saveResourceIfMissing("progression.yml");
        saveResourceIfMissing("gui.yml");
        saveResourceIfMissing("ownership.yml");
        ownership = new com.ezplugins.ezgenerators.ownership.GeneratorOwnership(this);
        gui = new com.ezplugins.ezgenerators.gui.GuiConfig(this);
        messages = new com.ezplugins.ezgenerators.i18n.Messages(this);
        progression = new com.ezplugins.ezgenerators.progression.Progression(this);
        reloadConfig();

        boolean cobbleEnabled = getConfig().getBoolean("generators.cobblestone", true);
        boolean basaltEnabled = getConfig().getBoolean("generators.basalt", true);
        boolean obsidianEnabled = getConfig().getBoolean("generators.obsidian", true);

        cobbleService = cobbleEnabled ? new CobbleGeneratorUpgradeServiceImpl(this) : null;
        basaltService = basaltEnabled ? new BasaltGeneratorUpgradeServiceImpl(this) : null;
        obsidianService = obsidianEnabled ? new ObsidianGeneratorUpgradeServiceImpl(this) : null;
        mineProfileService = new MineProfileService(this);

        // MySQL or file storage selection
        YamlConfiguration mysqlConfig = loadMysqlConfiguration();
        boolean mysqlEnabled = mysqlConfig.getBoolean("mysql.enabled", false);
        if (getConfig().getString("storage.type", "file").equalsIgnoreCase("sqlite")) {
            playerGeneratorData = new com.ezplugins.ezgenerators.command.SQLiteGeneratorData(
                    new File(getDataFolder(), "generators.db"), getLogger());
            getLogger().info("Using SQLite storage for player generator levels.");
        } else if (mysqlEnabled || getConfig().getString("storage.type", "file").equalsIgnoreCase("mysql")) {
            String host = mysqlConfig.getString("mysql.host", "localhost");
            int port = mysqlConfig.getInt("mysql.port", 3306);
            String database = mysqlConfig.getString("mysql.database", "ezgenerators");
            String user = mysqlConfig.getString("mysql.user", "root");
            String password = mysqlConfig.getString("mysql.password", "");
            String table = mysqlConfig.getString("mysql.table", "player_generators");
            playerGeneratorData = new MySQLGeneratorData(host, port, database, user, password, table, getLogger());
            getLogger().info("Using MySQL storage for player generator levels.");
        } else {
            File dataFile = new File(getDataFolder(), "player-generators.yml");
            playerGeneratorData = new com.ezplugins.ezgenerators.command.PlayerGeneratorDataFile(dataFile);
            getLogger().info("Using file storage for player generator levels.");
        }

        if (cobbleService != null) {
            getServer().getServicesManager().register(
                CobbleGeneratorUpgradeService.class, cobbleService, this, ServicePriority.Normal);
        }
        if (basaltService != null) {
            getServer().getServicesManager().register(
                BasaltGeneratorUpgradeService.class, basaltService, this, ServicePriority.Normal);
        }
        if (obsidianService != null) {
            getServer().getServicesManager().register(
                ObsidianGeneratorUpgradeService.class, obsidianService, this, ServicePriority.Normal);
        }

        getServer().getPluginManager().registerEvents(
            new CobbleGeneratorListener(this, cobbleService, basaltService, obsidianService, mineProfileService, getConfig()), this);

        adminCommands = new com.ezplugins.ezgenerators.admin.AdminCommands(this);
        registerCommands();
        for (var player : getServer().getOnlinePlayers()) {
            commandExecutor.initializePlayer(player);
        }

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            var expansion = new com.ezplugins.ezgenerators.placeholder.GeneratorExpansion(this);
            if (expansion.register()) unregisterExpansion = expansion::unregister;
        }
        getLogger().info("EzGenerators enabled.");
    }

    public PlayerGeneratorData getPlayerGeneratorData() {
        return playerGeneratorData;
    }

    @Override
    public void onDisable() {
        if (unregisterExpansion != null) unregisterExpansion.run();
        if (playerGeneratorData != null) playerGeneratorData.close();
        HandlerList.unregisterAll(this);
        getServer().getServicesManager().unregisterAll(this);
        cobbleService = null;
        basaltService = null;
        obsidianService = null;
        getLogger().info("EzGenerators disabled.");
    }

    /**
     * Reloads all EzGenerators config files and services.
     */
    public void reloadAllConfigs() {
        reloadConfig();
        progression.reload();
        messages.reload();
        gui.reload();
        ownership.reload();

        // Unregister any services/listeners previously registered by this plugin
        try {
            getServer().getServicesManager().unregisterAll(this);
        } catch (Throwable t) {
            getLogger().warning("Failed to unregister services during reload: " + t.getMessage());
        }
        try {
            HandlerList.unregisterAll(this);
        } catch (Throwable t) {
            getLogger().warning("Failed to unregister listeners during reload: " + t.getMessage());
        }

        // Re-instantiate upgrade services to reload ymls according to config
        boolean cobbleEnabled = getConfig().getBoolean("generators.cobblestone", true);
        boolean basaltEnabled = getConfig().getBoolean("generators.basalt", true);
        boolean obsidianEnabled = getConfig().getBoolean("generators.obsidian", true);

        this.cobbleService = cobbleEnabled ? new CobbleGeneratorUpgradeServiceImpl(this) : null;
        this.basaltService = basaltEnabled ? new BasaltGeneratorUpgradeServiceImpl(this) : null;
        this.obsidianService = obsidianEnabled ? new ObsidianGeneratorUpgradeServiceImpl(this) : null;

        // Re-register services that are enabled
        if (cobbleService != null) {
            getServer().getServicesManager().register(
                CobbleGeneratorUpgradeService.class, cobbleService, this, ServicePriority.Normal);
        }
        if (basaltService != null) {
            getServer().getServicesManager().register(
                BasaltGeneratorUpgradeService.class, basaltService, this, ServicePriority.Normal);
        }
        if (obsidianService != null) {
            getServer().getServicesManager().register(
                ObsidianGeneratorUpgradeService.class, obsidianService, this, ServicePriority.Normal);
        }

        // Re-register listener with updated services
        try {
            getServer().getPluginManager().registerEvents(
                new CobbleGeneratorListener(this, cobbleService, basaltService, obsidianService, mineProfileService, getConfig()), this);
        } catch (Throwable t) {
            getLogger().warning("Failed to register CobbleGeneratorListener during reload: " + t.getMessage());
        }

        registerCommands();

        if (mineProfileService != null) {
            mineProfileService.reload();
        }

        // Reload player data file if used
        if (playerGeneratorData instanceof com.ezplugins.ezgenerators.command.PlayerGeneratorDataFile fileData) {
            fileData.reload();
        }

        getLogger().info("All EzGenerators config files reloaded.");
    }

    /**
     * Saves a resource from the JAR to the plugin data folder if it does not already exist.
     */
    private void registerCommands() {
        commandExecutor = new com.ezplugins.ezgenerators.command.GeneratorCommand(
                this, cobbleService, basaltService, obsidianService);
        if (getCommand("generator") != null) getCommand("generator").setExecutor(commandExecutor);
        if (getCommand("generators") != null) getCommand("generators").setExecutor(commandExecutor);
    }

    private void saveResourceIfMissing(String resource) {
        File outFile = new File(getDataFolder(), resource);
        if (!outFile.exists()) {
            if (getResource(resource) == null) {
                getLogger().severe("Default resource '" + resource + "' not found in plugin JAR! This file will not be created.");
                return;
            }
            saveResource(resource, false);
        }
    }

    private YamlConfiguration loadMysqlConfiguration() {
        File mysqlFile = new File(getDataFolder(), "mysql.yml");
        YamlConfiguration defaults = new YamlConfiguration();
        if (getResource("mysql.yml") != null) {
            try (InputStreamReader reader = new InputStreamReader(getResource("mysql.yml"), StandardCharsets.UTF_8)) {
                defaults = YamlConfiguration.loadConfiguration(reader);
            } catch (IOException exception) {
                getLogger().warning("Failed to load default mysql.yml from plugin JAR: " + exception.getMessage());
            }
        }

        YamlConfiguration mysqlConfig = new YamlConfiguration();
        boolean loaded = false;
        if (mysqlFile.exists()) {
            try {
                mysqlConfig.load(mysqlFile);
                loaded = true;
            } catch (IOException | InvalidConfigurationException exception) {
                getLogger().warning("Failed to load mysql.yml; falling back to defaults: " + exception.getMessage());
            }
        }

        mysqlConfig.setDefaults(defaults);
        mysqlConfig.options().copyDefaults(true);
        if (!mysqlFile.exists() || !loaded) {
            getLogger().info("Using default MySQL configuration values.");
        }
        return mysqlConfig;
    }
}
