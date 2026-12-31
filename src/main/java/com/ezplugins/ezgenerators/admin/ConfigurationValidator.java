package com.ezplugins.ezgenerators.admin;

import com.ezplugins.ezgenerators.EzGeneratorsPlugin;
import java.io.File;
import java.util.*;
import org.bukkit.Material;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

/** Read-only checks against the files on disk. */
public final class ConfigurationValidator {
    private final EzGeneratorsPlugin plugin;
    private final List<String> issues = new ArrayList<>();
    public ConfigurationValidator(EzGeneratorsPlugin plugin) { this.plugin = plugin; }

    public void report(CommandSender sender) {
        issues.clear();
        for (String file : List.of("config.yml", "cobblestone.yml", "basalt.yml", "obsidian.yml",
                "progression.yml", "ownership.yml", "gui.yml", "mines.yml", "mysql.yml")) {
            var config = read(file);
            if (config == null) continue;
            if (Set.of("cobblestone.yml", "basalt.yml", "obsidian.yml").contains(file)) levels(file, config);
            if (file.equals("gui.yml")) gui(config);
            if (file.equals("progression.yml")) progression(config);
            if (file.equals("ownership.yml")) ownership(config);
        }
        sender.sendMessage((issues.isEmpty() ? ChatColor.GREEN : ChatColor.YELLOW)
                + plugin.text(sender, "admin-validation", "count", issues.size()));
        for (int i = 0; i < Math.min(20, issues.size()); i++) sender.sendMessage(ChatColor.RED + "- " + issues.get(i));
        if (issues.size() > 20) sender.sendMessage(ChatColor.YELLOW + "... " + (issues.size() - 20));
    }

    private YamlConfiguration read(String file) {
        File path = new File(plugin.getDataFolder(), file);
        var config = new YamlConfiguration();
        try { config.load(path); return config; }
        catch (Exception error) { issues.add(file + ": " + error.getClass().getSimpleName()); return null; }
    }

    private void levels(String file, YamlConfiguration config) {
        var levels = config.getMapList("levels");
        if (levels.isEmpty()) { issues.add(file + ": levels must contain at least one entry"); return; }
        int index = 0;
        for (var level : levels) {
            String path = file + " level " + (++index);
            if (!nonnegative(level.getOrDefault("cost", null), true)) issues.add(path + ": invalid cost");
            if (!(level.get("blocks") instanceof Map<?, ?> blocks) || blocks.isEmpty()) {
                issues.add(path + ": missing blocks"); continue;
            }
            for (var entry : blocks.entrySet()) {
                Material material = Material.matchMaterial(String.valueOf(entry.getKey()));
                if (material == null || !material.isBlock() || material.isAir()) issues.add(path + ": invalid block " + entry.getKey());
                if (!nonnegative(entry.getValue(), false)) issues.add(path + ": invalid weight for " + entry.getKey());
            }
        }
    }

    private boolean nonnegative(Object value, boolean allowZero) {
        if (value == null) return allowZero;
        try {
            double n = Double.parseDouble(value.toString());
            return Double.isFinite(n) && (allowZero ? n >= 0 : n > 0);
        } catch (NumberFormatException error) { return false; }
    }

    private void gui(YamlConfiguration config) {
        for (String key : List.of("main.size", "levels.size")) {
            int size = config.getInt(key, 0);
            if (size != 0 && (size < 9 || size > 54 || size % 9 != 0)) issues.add("gui.yml: invalid " + key);
        }
        int size = config.getInt("main.size", 27);
        Set<Integer> used = new HashSet<>();
        for (String type : List.of("cobble", "basalt", "obsidian")) {
            String path = "main.entries." + type;
            if (config.contains(path + ".slot")) {
                int slot = config.getInt(path + ".slot", -1);
                if (slot < 0 || slot >= size || !used.add(slot)) issues.add("gui.yml: invalid or duplicate " + path + ".slot");
            }
            material(config, path + ".material");
            material(config, "levels.icons." + type);
        }
        material(config, "filler.material");
        for (String button : List.of("back", "previous", "next")) material(config, "levels.navigation." + button + ".material");
    }

    private void material(YamlConfiguration config, String path) {
        if (!config.contains(path)) return;
        Material material = Material.matchMaterial(config.getString(path, ""));
        if (material == null || !material.isItem() || material.isAir()) issues.add("gui.yml: invalid material at " + path);
    }

    private void progression(YamlConfiguration config) {
        var tiers = config.getConfigurationSection("tiers");
        if (tiers == null) return;
        for (String type : tiers.getKeys(false)) {
            if (!List.of("cobble", "basalt", "obsidian").contains(type)) issues.add("progression.yml: unknown type " + type);
            var section = tiers.getConfigurationSection(type);
            if (section == null) continue;
            for (String level : section.getKeys(false)) {
                String path = type + "." + level;
                try { if (Integer.parseInt(level) < 2) issues.add("progression.yml: invalid tier " + path); }
                catch (NumberFormatException error) { issues.add("progression.yml: invalid tier " + path); }
                String currency = section.getString(level + ".currency", "money");
                if (!List.of("money", "xp", "xp-levels", "none").contains(currency)) issues.add("progression.yml: invalid currency at " + path);
                for (String key : List.of("amount", "island-minimum"))
                    if (!nonnegative(section.get(level + "." + key), true)) issues.add("progression.yml: invalid " + path + "." + key);
            }
        }
    }

    private void ownership(YamlConfiguration config) {
        try {
            com.ezplugins.ezgenerators.ownership.GeneratorOwnership.Mode.valueOf(
                config.getString("mode", "HIGHEST_NEARBY_PLAYER").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException error) { issues.add("ownership.yml: invalid mode"); }
        var regions = config.getConfigurationSection("regions");
        if (regions == null) return;
        for (String region : regions.getKeys(false)) {
            String world = regions.getString(region + ".world", "");
            if (plugin.getServer().getWorld(world) == null) issues.add("ownership.yml: unknown world for " + region);
            for (String corner : List.of("min", "max")) for (String axis : List.of("x", "y", "z"))
                if (!regions.isInt(region + "." + corner + "." + axis)) issues.add("ownership.yml: missing " + region + "." + corner + "." + axis);
        }
    }
}
