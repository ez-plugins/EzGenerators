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
            var world = Bukkit.getWorlds().get(0);
            var block = world.getSpawnLocation().clone().add(0, 100, 0).getBlock();
            verifyOwnershipModes(plugin, block);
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
            getLogger().info("SMOKE TEST PASSED");
        } catch (Throwable error) {
            getLogger().log(java.util.logging.Level.SEVERE, "SMOKE TEST FAILED", error);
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
