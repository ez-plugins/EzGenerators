package smoke;

import com.ezplugins.ezgenerators.api.CobbleGeneratorUpgradeService;
import com.ezplugins.ezgenerators.EzGeneratorsPlugin;
import com.ezplugins.ezgenerators.economy.EconomyAccess;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.UUID;

/** Run only on a disposable test server with Vault and EzEconomy installed. */
public final class SmokeTest extends JavaPlugin {
    @Override public void onEnable() {
        UUID id = UUID.randomUUID();
        var plugin = (EzGeneratorsPlugin) Bukkit.getPluginManager().getPlugin("EzGenerators");
        plugin.getPlayerGeneratorData().load(id);
        awaitData(plugin, id, 0);
    }
    private void awaitData(EzGeneratorsPlugin plugin, UUID id, int attempts) {
        if (plugin.getPlayerGeneratorData().isReady(id)) {
            verify(id);
        } else if (attempts < 200) {
            Bukkit.getScheduler().runTaskLater(this, () -> awaitData(plugin, id, attempts + 1), 1L);
        } else {
            getLogger().severe("SMOKE TEST FAILED: storage did not load");
        }
    }
    private void verify(UUID id) {
        try {
            var plugin = (EzGeneratorsPlugin) Bukkit.getPluginManager().getPlugin("EzGenerators");
            check(plugin != null && plugin.isEnabled(), "plugin enabled");
            var manager = Bukkit.getServicesManager();
            var service = manager.load(CobbleGeneratorUpgradeService.class);
            check(service != null && service.getMaxLevel() > 0, "service registered");
            verifyGui(plugin);
            verifyPlaceholders(plugin);
            verifyProgression(plugin);
            var world = Bukkit.getWorlds().get(0);
            var block = world.getSpawnLocation().clone().add(0, 100, 0).getBlock();
            verifyOwnershipModes(plugin, block);
            verifyScopesAndDisabledTypes(plugin, block);
            UUID claimOwner = UUID.randomUUID();
            check(plugin.ownership().claim(block, claimOwner), "claim saved");
            try {
                plugin.reloadAllConfigs();
                check(claimOwner.equals(plugin.ownership().owner(block)), "claim retained on reload");
            } finally {
                check(plugin.ownership().release(block), "claim released");
            }
            var state = block.getState();
            state.setType(Material.STONE);
            Bukkit.getPluginManager().callEvent(new BlockFormEvent(block, state));
            check(service.getLevel(1).materials().stream().anyMatch(m -> m.material() == state.getType()), "formation outcome");
            plugin.getPlayerGeneratorData().setLevel(id, "cobble", 2);
            plugin.reloadAllConfigs();
            check(plugin.getPlayerGeneratorData().getLevel(id, "cobble") == 2, "storage cache after reload");
            check(manager.load(CobbleGeneratorUpgradeService.class) != service, "service reload");
            Economy economy = manager.load(Economy.class);
            check(economy != null && economy.isEnabled(), "Vault provider");
            var account = Bukkit.getOfflinePlayer(UUID.randomUUID());
            double before = economy.getBalance(account);
            check(economy.depositPlayer(account, 100).transactionSuccess(), "deposit");
            var access = EconomyAccess.find(plugin);
            check(access != null && access.has(account, 100), "economy adapter balance");
            check(access.withdraw(account, 100), "economy adapter withdrawal");
            check(Math.abs(economy.getBalance(account) - before) < 0.001, "balance restored");
            var data = plugin.getPlayerGeneratorData();
            data.setLevel(id, "basalt", 2);
            data.setLevel(id, "obsidian", 3);
            if (data instanceof com.ezplugins.ezgenerators.command.PlayerGeneratorDataFile file) file.reload();
            data.unload(id);
            data.load(id);
            awaitRoundTrip(plugin, id, 0);
        } catch (Throwable error) {
            getLogger().log(java.util.logging.Level.SEVERE, "SMOKE TEST FAILED", error);
        }
    }
    private void awaitRoundTrip(EzGeneratorsPlugin plugin, UUID id, int attempts) {
        var data = plugin.getPlayerGeneratorData();
        if (!data.isReady(id) && attempts < 200) {
            Bukkit.getScheduler().runTaskLater(this, () -> awaitRoundTrip(plugin, id, attempts + 1), 1L);
            return;
        }
        try {
            check(data.isReady(id), "storage reload ready");
            check(data.getLevel(id, "cobble") == 2, "cobble round trip");
            check(data.getLevel(id, "basalt") == 2, "basalt round trip");
            check(data.getLevel(id, "obsidian") == 3, "obsidian round trip");
            getLogger().info("SMOKE TEST PASSED");
        } catch (Throwable error) {
            getLogger().log(java.util.logging.Level.SEVERE, "SMOKE TEST FAILED", error);
        }
    }

    private void verifyProgression(EzGeneratorsPlugin plugin) throws Exception {
        var path = plugin.getDataFolder().toPath().resolve("progression.yml");
        String original = java.nio.file.Files.readString(path);
        int[] level = {10};
        float[] exp = {0.5f};
        boolean[] permitted = {false};
        var player = (org.bukkit.entity.Player) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.entity.Player.class.getClassLoader(), new Class<?>[]{org.bukkit.entity.Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getLevel" -> level[0];
                    case "getExp" -> exp[0];
                    case "setLevel" -> { level[0] = (int) args[0]; yield null; }
                    case "setExp" -> { exp[0] = (float) args[0]; yield null; }
                    case "setTotalExperience" -> null;
                    case "hasPermission" -> permitted[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        try {
            var config = new org.bukkit.configuration.file.YamlConfiguration();
            config.set("tiers.cobble.2.permission", "test.tier");
            config.set("tiers.cobble.2.currency", "xp");
            config.set("tiers.cobble.2.amount", 20);
            config.save(path.toFile());
            plugin.reloadAllConfigs();
            var progression = plugin.progression();
            check("permission".equals(progression.purchase(player, "cobble", 2, 0)), "permission denied");
            permitted[0] = true;
            check(progression.purchase(player, "cobble", 2, 0) == null, "XP purchase");
            check(level[0] == 9 && Math.abs(exp[0] - 19f / 25f) < 0.001f, "XP points deducted");
            config.set("tiers.cobble.2.currency", "xp-levels");
            config.set("tiers.cobble.2.amount", 3);
            config.save(path.toFile());
            plugin.reloadAllConfigs();
            check(progression.purchase(player, "cobble", 2, 0) == null && level[0] == 6, "XP levels deducted");
            config.set("tiers.cobble.2.island-minimum", 10);
            config.save(path.toFile());
            plugin.reloadAllConfigs();
            check("island-unavailable".equals(progression.purchase(player, "cobble", 2, 0)), "missing island placeholder blocked");
        } finally {
            java.nio.file.Files.writeString(path, original);
            plugin.reloadAllConfigs();
        }
    }

    private void verifyPlaceholders(EzGeneratorsPlugin plugin) {
        for (String type : new String[]{"cobble", "basalt", "obsidian"}) {
            var service = plugin.service(type);
            check(service != null, type + " service");
            String actual = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(
                    (org.bukkit.OfflinePlayer) null, "%ezgenerators_" + type + "_max%");
            check(actual.equals(String.valueOf(service.getMaxLevel())), type + " maximum placeholder");
        }
    }

    private void verifyScopesAndDisabledTypes(EzGeneratorsPlugin plugin, org.bukkit.block.Block block) throws Exception {
        var config = new org.bukkit.configuration.file.YamlConfiguration();
        config.set("prison-mine-scope.bounds", java.util.List.of(java.util.Map.of("world", block.getWorld().getName())));
        var scope = com.ezplugins.ezgenerators.scope.PrisonMineScope.fromConfig(config, getLogger(), false);
        check(!scope.isAllowed(block), "invalid bounds fail closed");
        var min = java.util.Map.of("x", block.getX(), "y", block.getY(), "z", block.getZ());
        config.set("prison-mine-scope.bounds", java.util.List.of(java.util.Map.of(
                "world", block.getWorld().getName(), "min", min, "max", min)));
        scope = com.ezplugins.ezgenerators.scope.PrisonMineScope.fromConfig(config, getLogger(), false);
        check(scope.isAllowed(block), "valid bounds match");
        if (Bukkit.getPluginManager().isPluginEnabled("WorldGuard")) {
            config.set("prison-mine-scope.bounds", null);
            config.set("prison-mine-scope.worldguard-regions", java.util.List.of("test"));
            scope = com.ezplugins.ezgenerators.scope.PrisonMineScope.fromConfig(config, getLogger(), false);
            check(scope.isAllowed(block), "WorldGuard region match");
            check(!scope.isAllowed(block.getWorld().getBlockAt(20000, block.getY(), 20000)), "WorldGuard outside region");
        }
        var mainPath = plugin.getDataFolder().toPath().resolve("config.yml");
        var minesPath = plugin.getDataFolder().toPath().resolve("mines.yml");
        String main = java.nio.file.Files.readString(mainPath);
        String mines = java.nio.file.Files.readString(minesPath);
        try {
            var mainConfig = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(mainPath.toFile());
            mainConfig.set("generators.cobblestone", false);
            mainConfig.save(mainPath.toFile());
            var mineConfig = new org.bukkit.configuration.file.YamlConfiguration();
            mineConfig.set("mines.profiles.test.blocks", java.util.List.of(java.util.Map.of("material", "DIAMOND_ORE", "weight", 1)));
            mineConfig.set("mines.regions", java.util.List.of(java.util.Map.of("id", "test",
                    "world", block.getWorld().getName(), "profile", "test")));
            mineConfig.save(minesPath.toFile());
            plugin.reloadAllConfigs();
            var state = block.getState();
            state.setType(Material.STONE);
            Bukkit.getPluginManager().callEvent(new BlockFormEvent(block, state));
            check(state.getType() == Material.STONE, "disabled generator ignores mine profiles");
            mainConfig.set("generators.cobblestone", true);
            mainConfig.save(mainPath.toFile());
            plugin.reloadAllConfigs();
            state.setType(Material.STONE);
            Bukkit.getPluginManager().callEvent(new BlockFormEvent(block, state));
            check(state.getType() == Material.DIAMOND_ORE, "mine profile applied");
            mineConfig.set("mines.regions", java.util.List.of(java.util.Map.of("id", "bad",
                    "world", block.getWorld().getName(), "profile", "test", "min", min)));
            mineConfig.save(minesPath.toFile());
            plugin.reloadAllConfigs();
            state.setType(Material.STONE);
            Bukkit.getPluginManager().callEvent(new BlockFormEvent(block, state));
            check(state.getType() != Material.DIAMOND_ORE, "incomplete mine bounds do not become world wide");
        } finally {
            java.nio.file.Files.writeString(mainPath, main);
            java.nio.file.Files.writeString(minesPath, mines);
            plugin.reloadAllConfigs();
        }
    }

    // This test temporarily changes ownership.yml on a disposable test server.
    private void verifyOwnershipModes(EzGeneratorsPlugin plugin, org.bukkit.block.Block block) throws Exception {
        var path = plugin.getDataFolder().toPath().resolve("ownership.yml");
        String original = java.nio.file.Files.readString(path);
        try {
            var config = new org.bukkit.configuration.file.YamlConfiguration();
            config.set("mode", "SHARED");
            config.set("shared-levels.cobble", 2);
            config.save(path.toFile());
            plugin.reloadAllConfigs();
            check(plugin.ownership().level(block, "cobble") == 2, "shared level");
            config.set("mode", "REGION");
            config.set("regions.test.world", block.getWorld().getName());
            for (String corner : new String[]{"min", "max"}) {
                config.set("regions.test." + corner + ".x", block.getX());
                config.set("regions.test." + corner + ".y", block.getY());
                config.set("regions.test." + corner + ".z", block.getZ());
            }
            config.set("regions.test.levels.cobble", 3);
            config.save(path.toFile());
            plugin.reloadAllConfigs();
            check(plugin.ownership().level(block, "cobble") == 3, "region level");
            config.set("mode", "OWNER");
            config.save(path.toFile());
            plugin.reloadAllConfigs();
            check(plugin.ownership().level(block, "cobble") == 1, "unclaimed level");
            check(plugin.ownership().claim(block, UUID.randomUUID()), "offline claim");
            try {
                check(plugin.ownership().level(block, "cobble") == 1, "offline owner fallback");
            } finally {
                check(plugin.ownership().release(block), "offline claim released");
            }
        } finally {
            java.nio.file.Files.writeString(path, original);
            plugin.reloadAllConfigs();
        }
    }

    // Exercise menu rendering on a disposable server using a player proxy.
    private void verifyGui(EzGeneratorsPlugin plugin) throws Exception {
        var captured = new java.util.concurrent.atomic.AtomicReference<org.bukkit.inventory.Inventory>();
        var id = UUID.randomUUID();
        var player = (org.bukkit.entity.Player) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.entity.Player.class.getClassLoader(),
                new Class<?>[]{org.bukkit.entity.Player.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> id;
                    case "getLocale" -> "en_us";
                    case "getName" -> "GuiSmoke";
                    case "isOnline" -> true;
                    case "hasPermission" -> true;
                    case "openInventory" -> { captured.set((org.bukkit.inventory.Inventory) args[0]); yield null; }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        var field = EzGeneratorsPlugin.class.getDeclaredField("commandExecutor");
        field.setAccessible(true);
        var command = field.get(plugin);
        var main = command.getClass().getDeclaredMethod("openMainMenu", org.bukkit.entity.Player.class);
        main.setAccessible(true);
        main.invoke(command, player);
        check(captured.get() != null && captured.get().getSize() >= 9, "main GUI");
        var levels = command.getClass().getDeclaredMethod("openLevelMenu", org.bukkit.entity.Player.class, String.class, int.class);
        levels.setAccessible(true);
        levels.invoke(command, player, "cobble", 0);
        check(captured.get() != null && captured.get().getItem(0) != null, "level GUI");
    }
    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
    }
}
