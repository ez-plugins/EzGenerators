package com.ezplugins.ezgenerators.command;

import com.ezplugins.ezgenerators.EzGeneratorsPlugin;
import com.ezplugins.ezgenerators.api.CobbleGeneratorUpgradeService;
import com.ezplugins.ezgenerators.api.BasaltGeneratorUpgradeService;
import com.ezplugins.ezgenerators.api.ObsidianGeneratorUpgradeService;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.NamespacedKey;
import com.ezplugins.ezgenerators.economy.EconomyAccess;
import java.io.File;
import java.util.UUID;

/**
 * Standalone /generator command for EzGenerators.
 * Shows generator upgrade levels and allows upgrades without Skyblock core.
 */
public class GeneratorCommand implements CommandExecutor, Listener, org.bukkit.command.TabCompleter {
        // Utility to update player metadata for generator levels
        public void refreshPlayerMetadata(Player player) { updatePlayerGeneratorMetadata(player); }

        private void updatePlayerGeneratorMetadata(Player player) {
            player.setMetadata("cobblegen_level", new org.bukkit.metadata.FixedMetadataValue(plugin, playerData.getLevel(player.getUniqueId(), "cobble")));
            player.setMetadata("basaltgen_level", new org.bukkit.metadata.FixedMetadataValue(plugin, playerData.getLevel(player.getUniqueId(), "basalt")));
            player.setMetadata("obsidiangen_level", new org.bukkit.metadata.FixedMetadataValue(plugin, playerData.getLevel(player.getUniqueId(), "obsidian")));
        }
    // NamespacedKeys for menu actions
    private final NamespacedKey menuKey;
    private final NamespacedKey typeKey;
    private final EzGeneratorsPlugin plugin;
    private final CobbleGeneratorUpgradeService cobbleService;
    private final BasaltGeneratorUpgradeService basaltService;
    private final ObsidianGeneratorUpgradeService obsidianService;
    private final PlayerGeneratorData playerData;

    private String tr(org.bukkit.command.CommandSender sender, String key, Object... args) { return plugin.text(sender, key, args); }

    // Try to get Vault economy if present
    private EconomyAccess getEconomy() {
        return EconomyAccess.find(plugin);
    }

    public GeneratorCommand(EzGeneratorsPlugin plugin,
                            CobbleGeneratorUpgradeService cobbleService,
                            BasaltGeneratorUpgradeService basaltService,
                            ObsidianGeneratorUpgradeService obsidianService) {
        this.plugin = plugin;
        this.cobbleService = cobbleService;
        this.basaltService = basaltService;
        this.obsidianService = obsidianService;
        this.menuKey = new NamespacedKey(plugin, "generator_menu");
        this.typeKey = new NamespacedKey(plugin, "generator_type");
        Bukkit.getPluginManager().registerEvents(this, plugin);
        this.playerData = plugin.getPlayerGeneratorData();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("generators") && (args.length == 0 || !args[0].equalsIgnoreCase("reload"))) {
            plugin.adminCommands().execute(sender, args);
            return true;
        }
                if (args.length > 0 && args[0].equalsIgnoreCase("debugmeta") && sender.hasPermission("ezgenerators.command.reload")) {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ChatColor.RED + tr(sender, "players-only"));
                        return true;
                    }
                    // Always update metadata before showing
                    updatePlayerGeneratorMetadata(player);
                    sender.sendMessage(ChatColor.GOLD + "--- Player Metadata ---");
                    var metaList = player.getMetadata("cobblegen_level");
                    sender.sendMessage(ChatColor.YELLOW + "cobblegen_level: " + (metaList.isEmpty() ? "<none>" : metaList.get(0).asString()));
                    for (String key : new String[]{"cobblegen_level", "basaltgen_level", "obsidiangen_level"}) {
                        var metas = player.getMetadata(key);
                        sender.sendMessage(ChatColor.YELLOW + key + ": " + (metas.isEmpty() ? "<none>" : metas.get(0).asString()));
                    }
                    sender.sendMessage(ChatColor.GOLD + "----------------------");
                    // Bukkit Player does not have getMetadataKeys(), so just note this.
                    // If you want to see all metadata, you would need to track keys elsewhere or use reflection on the metadata map.
                    return true;
                }
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("ezgenerators.command.reload")) {
                sender.sendMessage(ChatColor.RED + tr(sender, "no-reload"));
                return true;
            }
            plugin.reloadAllConfigs();
            sender.sendMessage(ChatColor.GREEN + tr(sender, "reloaded"));
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + tr(sender, "players-only"));
            return true;
        }
        if (args.length > 0 && java.util.Set.of("claim", "unclaim", "owner").contains(args[0].toLowerCase(java.util.Locale.ROOT))) {
            handleClaim(player, args[0].toLowerCase(java.util.Locale.ROOT), args);
            return true;
        }
        if (!playerData.isReady(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + tr(player, "loading"));
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("levels")) {
            showLevelsInfo(player, args.length > 1 ? args[1] : null);
            return true;
        }
        openMainMenu(player);
        return true;
    }

    @Override public java.util.List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (command.getName().equalsIgnoreCase("generators")) return plugin.adminCommands().complete(sender, args);
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(java.util.Locale.ROOT);
            var options = new java.util.ArrayList<>(java.util.List.of("levels"));
            if (sender.hasPermission("ezgenerators.command.reload")) options.add("reload");
            if (sender.hasPermission("ezgenerators.command.claim")) options.addAll(java.util.List.of("claim", "unclaim", "owner"));
            return options.stream().filter(s -> s.startsWith(prefix)).toList();
        }
        return java.util.List.of();
    }

    private void handleClaim(Player player, String action, String[] args) {
        if (!player.hasPermission("ezgenerators.command.claim")) {
            player.sendMessage(ChatColor.RED + tr(player, "claim-denied"));
            return;
        }
        var block = player.getTargetBlockExact(6);
        if (block == null || !block.getType().isBlock() || block.getType().isAir()) {
            player.sendMessage(ChatColor.RED + tr(player, "claim-target"));
            return;
        }
        var ownership = plugin.ownership();
        UUID owner = ownership.owner(block);
        if (action.equals("owner")) {
            player.sendMessage(ChatColor.YELLOW + tr(player, "claim-owner", "owner", owner == null ? "-" : owner));
        } else if (action.equals("claim")) {
            if (owner != null) {
                player.sendMessage(ChatColor.RED + tr(player, "claim-exists"));
            } else {
                UUID target = player.getUniqueId();
                if (args.length > 1) {
                    if (!player.hasPermission("ezgenerators.command.claim.admin")) {
                        player.sendMessage(ChatColor.RED + tr(player, "claim-denied"));
                        return;
                    }
                    var recipient = Bukkit.getPlayerExact(args[1]);
                    if (recipient == null) {
                        player.sendMessage(ChatColor.RED + tr(player, "claim-player-offline"));
                        return;
                    }
                    target = recipient.getUniqueId();
                }
                if (ownership.claim(block, target)) {
                    player.sendMessage(ChatColor.GREEN + tr(player, "claim-success"));
                } else player.sendMessage(ChatColor.RED + tr(player, "claim-failed"));
            }
        } else {
            if (owner == null || (!owner.equals(player.getUniqueId()) && !player.hasPermission("ezgenerators.command.claim.admin"))) {
                player.sendMessage(ChatColor.RED + tr(player, "claim-denied"));
            } else if (ownership.release(block)) {
                player.sendMessage(ChatColor.GREEN + tr(player, "claim-released"));
            } else player.sendMessage(ChatColor.RED + tr(player, "claim-failed"));
        }
    }

    // Shows generator block chances for each level
    private void showLevelsInfo(Player player, String typeArg) {
        String type = typeArg != null ? typeArg.toLowerCase() : "cobble";
        int maxLevel;
        java.util.function.Function<Integer, java.util.Map<Material, Double>> getChances;
        switch (type) {
            case "basalt" -> {
                if (basaltService == null) {
                    player.sendMessage(ChatColor.RED + tr(player, "disabled-basalt"));
                    return;
                }
                maxLevel = Math.max(1, basaltService.getMaxLevel());
                getChances = lvl -> toChanceMap(basaltService.getLevel(lvl));
            }
            case "obsidian" -> {
                if (obsidianService == null) {
                    player.sendMessage(ChatColor.RED + tr(player, "disabled-obsidian"));
                    return;
                }
                maxLevel = Math.max(1, obsidianService.getMaxLevel());
                getChances = lvl -> toChanceMap(obsidianService.getLevel(lvl));
            }
            default -> {
                if (cobbleService == null) {
                    player.sendMessage(ChatColor.RED + tr(player, "disabled-cobble"));
                    return;
                }
                maxLevel = Math.max(1, cobbleService.getMaxLevel());
                getChances = lvl -> toChanceMap(cobbleService.getLevel(lvl));
            }
        }
        player.sendMessage(ChatColor.GOLD + tr(player, "levels-heading", "type", type));
        for (int level = 1; level <= maxLevel; level++) {
            player.sendMessage(ChatColor.YELLOW + tr(player, "level-prefix") + level + ":");
            java.util.Map<Material, Double> chances = getChances.apply(level);
            if (chances == null || chances.isEmpty()) {
                player.sendMessage(ChatColor.GRAY + tr(player, "no-chances"));
                continue;
            }
            for (var entry : chances.entrySet()) {
                player.sendMessage(ChatColor.GRAY + "  " + entry.getKey().name() + ChatColor.WHITE + ": " + String.format("%.2f%%", entry.getValue() * 100));
            }
        }
    }

    // Helper to convert GeneratorUpgradeLevel.materials() to a Map<Material, Double> of chances
    private java.util.Map<Material, Double> toChanceMap(com.ezplugins.ezgenerators.api.GeneratorUpgradeService.GeneratorUpgradeLevel level) {
        java.util.List<com.ezplugins.ezgenerators.api.GeneratorUpgradeService.WeightedMaterial> mats = level.materials();
        double total = level.totalWeight();
        java.util.Map<Material, Double> map = new java.util.LinkedHashMap<>();
        if (total <= 0.0) return map;
        for (com.ezplugins.ezgenerators.api.GeneratorUpgradeService.WeightedMaterial wm : mats) {
            map.put(wm.material(), wm.weight() / total);
        }
        return map;
    }

    private ItemStack button(Material material, String name, java.util.List<String> lore,
            String action, String type, Integer level, Integer page) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.setDisplayName(name);
        if (!lore.isEmpty()) meta.setLore(lore);
        if (action != null) {
            var data = meta.getPersistentDataContainer();
            data.set(menuKey, PersistentDataType.STRING, action);
            if (type != null) data.set(typeKey, PersistentDataType.STRING, type);
            if (level != null) data.set(new NamespacedKey(plugin, "level"), PersistentDataType.INTEGER, level);
            if (page != null) data.set(new NamespacedKey(plugin, "page"), PersistentDataType.INTEGER, page);
        }
        item.setItemMeta(meta);
        return item;
    }

    private Inventory menu(int size, String title) {
        Inventory inventory = GeneratorMenu.create(size, title);
        var gui = plugin.gui();
        if (gui.fill()) {
            ItemStack filler = button(gui.filler(), gui.text("filler.name", " "), java.util.List.of(), null, null, null, null);
            for (int slot = 0; slot < size; slot++) inventory.setItem(slot, filler);
        }
        return inventory;
    }

    private void openMainMenu(Player player) {
        var gui = plugin.gui();
        int size = gui.mainSize();
        Inventory inv = menu(size, gui.text("main.title", ChatColor.DARK_GREEN + tr(player, "menu-title")));
        String[] types = {"cobble", "basalt", "obsidian"};
        int[] slots = {11, 13, 15};
        Material[] icons = {Material.COBBLESTONE, Material.BASALT, Material.OBSIDIAN};
        ChatColor[] colors = {ChatColor.YELLOW, ChatColor.AQUA, ChatColor.LIGHT_PURPLE};
        var occupied = new java.util.HashSet<Integer>();
        for (int i = 0; i < types.length; i++) {
            String type = types[i];
            String path = "main.entries." + type;
            boolean enabled = plugin.service(type) != null;
            int fallback = Math.min(slots[i], size - 1);
            int slot = gui.slot(path + ".slot", fallback, size);
            if (occupied.contains(slot)) {
                slot = -1;
                for (int candidate = 0; candidate < size; candidate++)
                    if (!occupied.contains(candidate)) { slot = candidate; break; }
            }
            if (slot < 0) continue;
            occupied.add(slot);
            Material icon = enabled ? gui.material(path + ".material", icons[i]) : Material.BARRIER;
            String name = enabled ? colors[i] + tr(player, "menu-" + type)
                    : ChatColor.GRAY + tr(player, "menu-" + type + "-disabled");
            if (type.equals("cobble") && !enabled) name = ChatColor.GRAY + tr(player, "disabled-cobble");
            name = gui.text(path + ".name", name, "type", type);
            var lore = gui.lore(path + ".lore", java.util.List.of(), "type", type);
            inv.setItem(slot, button(icon, name, lore, "main", type, null, null));
        }
        player.openInventory(inv);
    }

    private void openLevelMenu(Player player, String type) { openLevelMenu(player, type, 0); }

    private void openLevelMenu(Player player, String type, int requestedPage) {
        var service = plugin.service(type);
        if (service == null) {
            player.sendMessage(ChatColor.RED + tr(player, "unavailable"));
            return;
        }
        var gui = plugin.gui();
        int maxLevel = service.getMaxLevel();
        if (maxLevel < 1) return;
        Material defaultIcon = switch (type) {
            case "basalt" -> Material.BASALT;
            case "obsidian" -> Material.OBSIDIAN;
            default -> Material.COBBLESTONE;
        };
        ChatColor color = switch (type) {
            case "basalt" -> ChatColor.AQUA;
            case "obsidian" -> ChatColor.LIGHT_PURPLE;
            default -> ChatColor.YELLOW;
        };
        String title = gui.text("levels.titles." + type, color + tr(player, "levels-" + type), "type", type);
        int size = gui.levelSize(maxLevel);
        int back = gui.slot("levels.navigation.back.slot", size - 1, size);
        int previous = gui.slot("levels.navigation.previous.slot", size - 3, size);
        int next = gui.slot("levels.navigation.next.slot", size - 2, size);
        // Resolve conflicting navigation slots before assigning level buttons.
        if (previous == back) previous = freeSlot(size, java.util.Set.of(back));
        if (next == back || next == previous) next = freeSlot(size, java.util.Set.of(back, previous));
        var slots = gui.levelSlots(size, java.util.Set.of(back));
        boolean paginated = slots.size() < maxLevel;
        if (paginated) slots = gui.levelSlots(size, java.util.Set.of(back, previous, next));
        int capacity = slots.size();
        if (capacity == 0) return;
        int pages = (maxLevel + capacity - 1) / capacity;
        int page = Math.max(0, Math.min(requestedPage, pages - 1));
        Inventory inv = menu(size, title);
        int current = plugin.progression().accessibleLevel(player, type, playerData.getLevel(player.getUniqueId(), type));
        for (int index = 0; index < capacity; index++) {
            int level = page * capacity + index + 1;
            if (level > maxLevel) break;
            String override = "levels.overrides." + type + "." + level;
            Material icon = gui.material(override + ".material", gui.material("levels.icons." + type, defaultIcon));
            double cost = service.getLevel(level).cost();
            String costString = plugin.progression().costText(player, type, level, cost);
            double minimum = plugin.progression().islandMinimum(type, level);
            String state = level == current ? "current" : level < current ? "unlocked" : level == current + 1 ? "next" : "locked";
            String status = switch (state) {
                case "current" -> ChatColor.GREEN + tr(player, "current");
                case "unlocked" -> ChatColor.AQUA + tr(player, "unlocked");
                case "next" -> ChatColor.YELLOW + tr(player, "click");
                default -> ChatColor.DARK_GRAY + tr(player, "locked");
            };
            var fallbackLore = new java.util.ArrayList<String>();
            fallbackLore.add(status);
            fallbackLore.add(ChatColor.GRAY + tr(player, "cost-prefix") + costString);
            if (level > 1 && minimum > 0) fallbackLore.add(ChatColor.GRAY + tr(player, "island-requirement", "amount", minimum));
            if (level > 1 && plugin.progression().hasPermissionRequirement(type, level))
                fallbackLore.add(ChatColor.GRAY + tr(player, "permission-requirement"));
            Object[] args = {"type", type, "level", level, "cost", costString, "status", status, "island", minimum, "permission", plugin.progression().permission(type, level)};
            String name = gui.text(override + ".name", gui.text("levels.name",
                    ChatColor.GOLD + tr(player, "level-prefix") + ChatColor.YELLOW + level, args), args);
            var lore = gui.lore(override + ".lore", gui.lore("levels.lore." + state, fallbackLore, args), args);
            inv.setItem(slots.get(index), button(icon, name, lore, "level", type, level, page));
        }
        inv.setItem(back, button(gui.material("levels.navigation.back.material", Material.ARROW),
                gui.text("levels.navigation.back.name", ChatColor.GRAY + tr(player, "back")),
                gui.lore("levels.navigation.back.lore", java.util.List.of()), "back", type, null, null));
        if (page > 0) inv.setItem(previous, button(gui.material("levels.navigation.previous.material", Material.ARROW),
                gui.text("levels.navigation.previous.name", ChatColor.GRAY + tr(player, "previous")),
                gui.lore("levels.navigation.previous.lore", java.util.List.of()), "page", type, null, page - 1));
        if (page + 1 < pages) inv.setItem(next, button(gui.material("levels.navigation.next.material", Material.ARROW),
                gui.text("levels.navigation.next.name", ChatColor.GRAY + tr(player, "next-page")),
                gui.lore("levels.navigation.next.lore", java.util.List.of()), "page", type, null, page + 1));
        player.openInventory(inv);
    }

    private static int freeSlot(int size, java.util.Set<Integer> reserved) {
        for (int slot = size - 1; slot >= 0; slot--) if (!reserved.contains(slot)) return slot;
        throw new IllegalArgumentException("No free navigation slot");
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof GeneratorMenu)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!playerData.isReady(player.getUniqueId())) return;
        ItemStack item = event.getCurrentItem();
        if (item == null || !item.hasItemMeta()) return;
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer container = meta.getPersistentDataContainer();
        if (!container.has(menuKey, PersistentDataType.STRING)) return;
        String menu = container.get(menuKey, PersistentDataType.STRING);
        event.setCancelled(true);
        if (menu == null) return;
        if (menu.equals("main")) {
            // Open level menu for selected type
            String type = container.get(typeKey, PersistentDataType.STRING);
            if (type != null) Bukkit.getScheduler().runTask(plugin, () -> openLevelMenu(player, type));
        } else if (menu.equals("page")) {
            String type = container.get(typeKey, PersistentDataType.STRING);
            Integer page = container.get(new NamespacedKey(plugin, "page"), PersistentDataType.INTEGER);
            if (type != null && page != null) Bukkit.getScheduler().runTask(plugin, () -> openLevelMenu(player, type, page));
        } else if (menu.equals("back")) {
            Bukkit.getScheduler().runTask(plugin, () -> openMainMenu(player));
        } else if (menu.equals("level")) {
            // Handle upgrade logic
            String type = container.get(typeKey, PersistentDataType.STRING);
            Integer level = container.get(new NamespacedKey(plugin, "level"), PersistentDataType.INTEGER);
            if (type == null || level == null) return;
            int currentLevel = plugin.progression().accessibleLevel(player, type, playerData.getLevel(player.getUniqueId(), type));
            if (level <= currentLevel) {
                player.sendMessage(ChatColor.RED + tr(player, "already"));
                return;
            }
            if (level != currentLevel + 1) {
                player.sendMessage(ChatColor.RED + tr(player, "sequential"));
                return;
            }
            if ((type.equals("basalt") && basaltService == null)
                    || (type.equals("obsidian") && obsidianService == null)
                    || (type.equals("cobble") && cobbleService == null)
                    || !java.util.Set.of("cobble", "basalt", "obsidian").contains(type)) {
                player.sendMessage(ChatColor.RED + tr(player, "unavailable"));
                return;
            }
            int max = switch (type) {
                case "basalt" -> basaltService.getMaxLevel();
                case "obsidian" -> obsidianService.getMaxLevel();
                default -> cobbleService.getMaxLevel();
            };
            if (level > max) return;
            // Get cost for this level
            double cost = 0.0;
            switch (type) {
                case "basalt" -> cost = basaltService.getLevel(level).cost();
                case "obsidian" -> cost = obsidianService.getLevel(level).cost();
                default -> cost = cobbleService.getLevel(level).cost();
            }
            String failure = plugin.progression().purchase(player, type, level, cost);
            if (failure != null) {
                player.sendMessage(ChatColor.RED + tr(player, "purchase-" + failure));
                return;
            }
            // Upgrade
            playerData.setLevel(player.getUniqueId(), type, level);
            updatePlayerGeneratorMetadata(player);
            player.sendMessage(ChatColor.GREEN + tr(player, "upgraded", "type", type, "level", level));
            Integer page = container.get(new NamespacedKey(plugin, "page"), PersistentDataType.INTEGER);
            Bukkit.getScheduler().runTask(plugin, () -> openLevelMenu(player, type, page == null ? 0 : page));
        }
    }

    // Register a PlayerJoinEvent to set metadata for all players on join
    @EventHandler
    public void onInventoryDrag(org.bukkit.event.inventory.InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof GeneratorMenu) event.setCancelled(true);
    }

    private static final class GeneratorMenu implements org.bukkit.inventory.InventoryHolder {
        private Inventory inventory;
        static Inventory create(int size, String title) {
            GeneratorMenu holder = new GeneratorMenu();
            holder.inventory = Bukkit.createInventory(holder, size, title);
            return holder.inventory;
        }
        @Override public Inventory getInventory() { return inventory; }
    }

    @EventHandler
    public void onPlayerJoin(org.bukkit.event.player.PlayerJoinEvent event) {
        initializePlayer(event.getPlayer());
    }

    public void initializePlayer(Player player) {
        playerData.load(player.getUniqueId());
        refreshWhenReady(player, 0);
    }

    private void refreshWhenReady(Player player, int attempts) {
        if (!player.isOnline()) return;
        if (playerData.isReady(player.getUniqueId())) {
            updatePlayerGeneratorMetadata(player);
        } else if (attempts < 120) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> refreshWhenReady(player, attempts + 1), 20L);
        }
    }

    @EventHandler
    public void onPlayerQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        playerData.unload(event.getPlayer().getUniqueId());
    }
}
