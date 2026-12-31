package com.ezplugins.ezgenerators.mines;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class MineProfileService {

    private final JavaPlugin plugin;
    private final Random random = new Random();
    private final Map<String, List<WeightedMaterial>> profiles = new HashMap<>();
    private final List<MineRegion> regions = new ArrayList<>();
    private boolean debugEnabled;

    public MineProfileService(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        debugEnabled = plugin.getConfig().getBoolean("debug", false);
        profiles.clear();
        regions.clear();
        YamlConfiguration config = loadConfiguration();
        loadProfiles(config);
        loadRegions(config);
    }

    public Optional<String> findProfileId(Location location) {
        if (location == null || location.getWorld() == null) {
            return Optional.empty();
        }
        for (MineRegion region : regions) {
            if (region.contains(location)) {
                return Optional.of(region.profileId());
            }
        }
        return Optional.empty();
    }

    public Material chooseMaterial(String profileId) {
        if (profileId == null) {
            return Material.STONE;
        }
        List<WeightedMaterial> materials = profiles.get(profileId);
        if (materials == null || materials.isEmpty()) {
            if (debugEnabled) {
                plugin.getLogger().warning("Mine profile '" + profileId + "' has no materials configured.");
            }
            return Material.STONE;
        }
        int totalWeight = 0;
        for (WeightedMaterial entry : materials) {
            totalWeight += entry.weight();
        }
        if (totalWeight <= 0) {
            return Material.STONE;
        }
        int roll = random.nextInt(totalWeight) + 1;
        int current = 0;
        for (WeightedMaterial entry : materials) {
            current += entry.weight();
            if (roll <= current) {
                return entry.material();
            }
        }
        return materials.get(materials.size() - 1).material();
    }

    private void loadProfiles(YamlConfiguration config) {
        ConfigurationSection profilesSection = config.getConfigurationSection("mines.profiles");
        if (profilesSection == null) {
            if (debugEnabled) {
                plugin.getLogger().warning("No mine profiles configured under mines.profiles.");
            }
            return;
        }
        for (String profileId : profilesSection.getKeys(false)) {
            ConfigurationSection profileSection = profilesSection.getConfigurationSection(profileId);
            if (profileSection == null) {
                continue;
            }
            List<Map<?, ?>> blockEntries = profileSection.getMapList("blocks");
            if (blockEntries.isEmpty()) {
                continue;
            }
            List<WeightedMaterial> materials = new ArrayList<>();
            for (Map<?, ?> entry : blockEntries) {
                String materialName = Objects.toString(entry.get("material"), null);
                Material material = materialName != null ? Material.matchMaterial(materialName) : null;
                if (material == null || !material.isBlock() || material.isAir()) {
                    if (debugEnabled) {
                        plugin.getLogger().warning("Invalid material '" + materialName + "' in mine profile '" + profileId + "'.");
                    }
                    continue;
                }
                int weight = getInt(entry.get("weight")).orElse(0);
                if (weight <= 0) {
                    continue;
                }
                materials.add(new WeightedMaterial(material, weight));
            }
            if (!materials.isEmpty()) {
                profiles.put(profileId, Collections.unmodifiableList(materials));
            }
        }
    }

    private void loadRegions(YamlConfiguration config) {
        List<Map<?, ?>> regionEntries = config.getMapList("mines.regions");
        for (Map<?, ?> entry : regionEntries) {
            String id = Objects.toString(entry.get("id"), "unknown");
            String world = Objects.toString(entry.get("world"), null);
            String profileId = Objects.toString(entry.get("profile"), null);
            if (world == null || profileId == null) {
                if (debugEnabled) {
                    plugin.getLogger().warning("Skipping mine region '" + id + "' due to missing world/profile.");
                }
                continue;
            }
            if (!profiles.containsKey(profileId)) {
                plugin.getLogger().warning("Skipping mine region '" + id + "' with unknown profile.");
                continue;
            }
            Bounds bounds = parseBounds(entry);
            if (bounds == null && (entry.containsKey("min") || entry.containsKey("max"))) {
                plugin.getLogger().warning("Skipping mine region '" + id + "' with invalid bounds.");
                continue;
            }
            regions.add(new MineRegion(id, world, profileId, bounds));
        }
    }

    private Bounds parseBounds(Map<?, ?> entry) {
        Object minObj = entry.get("min");
        Object maxObj = entry.get("max");
        if (!(minObj instanceof Map<?, ?> minMap) || !(maxObj instanceof Map<?, ?> maxMap)) {
            return null;
        }
        Optional<Integer> minX = getInt(minMap.get("x"));
        Optional<Integer> minY = getInt(minMap.get("y"));
        Optional<Integer> minZ = getInt(minMap.get("z"));
        Optional<Integer> maxX = getInt(maxMap.get("x"));
        Optional<Integer> maxY = getInt(maxMap.get("y"));
        Optional<Integer> maxZ = getInt(maxMap.get("z"));
        if (minX.isEmpty() || minY.isEmpty() || minZ.isEmpty() || maxX.isEmpty() || maxY.isEmpty() || maxZ.isEmpty()) {
            return null;
        }
        return new Bounds(minX.get(), minY.get(), minZ.get(), maxX.get(), maxY.get(), maxZ.get());
    }

    private Optional<Integer> getInt(Object value) {
        if (value instanceof Number number) {
            return Optional.of(number.intValue());
        }
        if (value instanceof String string) {
            try {
                return Optional.of(Integer.parseInt(string));
            } catch (NumberFormatException ignored) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private YamlConfiguration loadConfiguration() {
        File minesFile = new File(plugin.getDataFolder(), "mines.yml");
        YamlConfiguration defaults = new YamlConfiguration();
        if (plugin.getResource("mines.yml") != null) {
            try (InputStreamReader reader = new InputStreamReader(plugin.getResource("mines.yml"), StandardCharsets.UTF_8)) {
                defaults = YamlConfiguration.loadConfiguration(reader);
            } catch (IOException exception) {
                plugin.getLogger().warning("Failed to load default mines.yml from plugin JAR: " + exception.getMessage());
            }
        }
        YamlConfiguration minesConfig = new YamlConfiguration();
        boolean loaded = false;
        if (minesFile.exists()) {
            try {
                minesConfig.load(minesFile);
                loaded = true;
            } catch (IOException | InvalidConfigurationException exception) {
                plugin.getLogger().warning("Failed to load mines.yml; falling back to defaults: " + exception.getMessage());
            }
        }
        minesConfig.setDefaults(defaults);
        minesConfig.options().copyDefaults(true);
        if (!minesFile.exists() || !loaded) {
            plugin.getLogger().info("Using default mines.yml configuration values.");
        }
        return minesConfig;
    }

    private record WeightedMaterial(Material material, int weight) {}

    private record Bounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        boolean contains(Location location) {
            int x = location.getBlockX();
            int y = location.getBlockY();
            int z = location.getBlockZ();
            int lowerX = Math.min(minX, maxX);
            int upperX = Math.max(minX, maxX);
            int lowerY = Math.min(minY, maxY);
            int upperY = Math.max(minY, maxY);
            int lowerZ = Math.min(minZ, maxZ);
            int upperZ = Math.max(minZ, maxZ);
            return x >= lowerX && x <= upperX
                && y >= lowerY && y <= upperY
                && z >= lowerZ && z <= upperZ;
        }
    }

    private record MineRegion(String id, String world, String profileId, Bounds bounds) {
        boolean contains(Location location) {
            if (!location.getWorld().getName().equalsIgnoreCase(world)) {
                return false;
            }
            if (bounds == null) {
                return true;
            }
            return bounds.contains(location);
        }
    }
}
