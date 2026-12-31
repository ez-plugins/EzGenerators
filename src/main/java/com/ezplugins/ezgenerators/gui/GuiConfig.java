package com.ezplugins.ezgenerators.gui;

import java.io.File;
import java.util.*;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** Menu presentation only. Actions remain bound to plugin-owned item tags. */
public final class GuiConfig {
    private final JavaPlugin plugin;
    private YamlConfiguration config;

    public GuiConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    GuiConfig(YamlConfiguration config) {
        this.plugin = null;
        this.config = config;
    }

    public void reload() {
        config = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "gui.yml"));
    }

    public int mainSize() { return size(config.getInt("main.size", 27), 27); }
    private int size(int requested, int fallback) {
        return requested >= 9 && requested <= 54 && requested % 9 == 0 ? requested : fallback;
    }
    public int levelSize(int count) {
        int configured = config.getInt("levels.size", 0);
        int automatic = Math.min(54, Math.max(9, ((Math.min(count, 51) + 3 + 8) / 9) * 9));
        return configured == 0 ? automatic : size(configured, automatic);
    }
    public int slot(String path, int fallback, int size) {
        int slot = config.getInt(path, fallback);
        return slot >= 0 && slot < size ? slot : fallback;
    }
    public Material material(String path, Material fallback) {
        String name = config.getString(path);
        if (name == null) return fallback;
        Material material = Material.matchMaterial(name);
        return material != null && material.isItem() && !material.isAir() ? material : fallback;
    }
    public String text(String path, String fallback, Object... args) {
        String value = config.getString(path, fallback);
        return format(value, args);
    }
    public List<String> lore(String path, List<String> fallback, Object... args) {
        if (!config.isList(path)) return fallback;
        return config.getStringList(path).stream().map(line -> format(line, args)).toList();
    }
    private String format(String value, Object... args) {
        for (int i = 0; i + 1 < args.length; i += 2)
            value = value.replace("{" + args[i] + "}", String.valueOf(args[i + 1]));
        return ChatColor.translateAlternateColorCodes('&', value);
    }

    /** Returns usable slots in display order, excluding navigation buttons. */
    public List<Integer> levelSlots(int size, Set<Integer> reserved) {
        List<Integer> result = new ArrayList<>();
        if (config.isList("levels.slots")) {
            for (int slot : config.getIntegerList("levels.slots"))
                if (slot >= 0 && slot < size && !reserved.contains(slot) && !result.contains(slot)) result.add(slot);
        } else {
            for (int slot = 0; slot < size; slot++) if (!reserved.contains(slot)) result.add(slot);
        }
        // An empty or invalid list must never make the menu unusable.
        if (result.isEmpty())
            for (int slot = 0; slot < size; slot++) if (!reserved.contains(slot)) result.add(slot);
        return result;
    }
    public Material filler() { return material("filler.material", Material.GRAY_STAINED_GLASS_PANE); }
    public boolean fill() { return config.getBoolean("filler.enabled", false); }
}
