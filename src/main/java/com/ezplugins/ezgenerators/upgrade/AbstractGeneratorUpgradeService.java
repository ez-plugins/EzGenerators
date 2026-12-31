package com.ezplugins.ezgenerators.upgrade;

import com.ezplugins.ezgenerators.api.GeneratorUpgradeService;
import com.ezplugins.ezgenerators.api.GeneratorUpgradeService.GeneratorUpgradeLevel;
import com.ezplugins.ezgenerators.api.GeneratorUpgradeService.WeightedMaterial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Shared logic for generator upgrade services backed by EzGenerators' configuration.
 */
public abstract class AbstractGeneratorUpgradeService implements GeneratorUpgradeService {

    private final JavaPlugin plugin;
    private final List<GeneratorUpgradeLevel> levels;
    private final Random random = new Random();

    protected AbstractGeneratorUpgradeService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.levels = Collections.unmodifiableList(loadLevelsFromFile());
    }

    @Override
    public int getMaxLevel() {
        return levels.isEmpty() ? 0 : levels.size();
    }

    @Override
    public GeneratorUpgradeLevel getLevel(int level) {
        if (levels.isEmpty()) {
            return defaultFallbackLevel();
        }
        int index = Math.max(1, Math.min(level, levels.size())) - 1;
        return levels.get(index);
    }

    @Override
    public GeneratorUpgradeLevel getNextLevel(int level) {
        if (levels.isEmpty() || level >= levels.size()) {
            return null;
        }
        return levels.get(Math.max(0, level));
    }

    @Override
    public Material chooseMaterial(int level) {
        return chooseMaterial(level, 1.0D);
    }

    @Override
    public Material chooseMaterial(int level, double qualityMultiplier) {
        GeneratorUpgradeLevel generatorLevel = getLevel(level);
        if (qualityMultiplier <= 1.0D) {
            return generatorLevel.choose(random, getFallbackMaterial());
        }
        double sanitizedMultiplier = Double.isNaN(qualityMultiplier) || Double.isInfinite(qualityMultiplier)
                ? 1.0D
                : Math.min(64.0D, Math.max(1.0D, qualityMultiplier));
        int guaranteedRolls = Math.max(1, (int) Math.floor(sanitizedMultiplier));
        double fractional = sanitizedMultiplier - guaranteedRolls;
        int attempts = guaranteedRolls;
        if (fractional > 1.0E-6 && random.nextDouble() < fractional) {
            attempts++;
        }
        Material chosen = generatorLevel.choose(random, getFallbackMaterial());
        double chosenWeight = generatorLevel.weightFor(chosen);
        for (int index = 1; index < attempts; index++) {
            Material candidate = generatorLevel.choose(random, getFallbackMaterial());
            double candidateWeight = generatorLevel.weightFor(candidate);
            if (candidateWeight < chosenWeight) {
                chosen = candidate;
                chosenWeight = candidateWeight;
            }
        }
        return chosen;
    }

    protected abstract String getConfigPath();

    protected abstract String getUpgradeDisplayName();

    protected abstract Material getFallbackMaterial();

    protected abstract List<GeneratorUpgradeLevel> createDefaultLevels();

    protected final GeneratorUpgradeLevel createLevel(int level, double cost, Material fallback, Object... entries) {
        List<WeightedMaterial> materials = buildWeightedMaterials(entries);
        if (materials.isEmpty()) {
            materials.add(new WeightedMaterial(fallback, 1.0));
        }
        return new GeneratorUpgradeLevel(level, cost, materials);
    }

    protected final List<WeightedMaterial> buildWeightedMaterials(Object... entries) {
        List<WeightedMaterial> materials = new ArrayList<>();
        if (entries == null) {
            return materials;
        }
        for (int index = 0; index + 1 < entries.length; index += 2) {
            Object nameEntry = entries[index];
            Object weightEntry = entries[index + 1];
            if (!(nameEntry instanceof String)) {
                continue;
            }
            double weight = weightEntry instanceof Number number ? number.doubleValue() : 0.0;
            if (weight <= 0.0) {
                continue;
            }
            Material material = Material.matchMaterial((String) nameEntry);
            if (material != null) {
                materials.add(new WeightedMaterial(material, weight));
            }
        }
        return materials;
    }

    protected final Material resolveMaterial(String name, Material fallback) {
        Material resolved = Material.matchMaterial(name);
        return resolved != null ? resolved : fallback;
    }

    private List<GeneratorUpgradeLevel> loadLevelsFromFile() {
        List<GeneratorUpgradeLevel> parsed = new ArrayList<>();
        String fileName = getConfigFileName();
        java.io.File file = new java.io.File(plugin.getDataFolder(), fileName);
        if (!file.exists()) {
            getLogger().warning("Could not find " + fileName + " for " + getUpgradeDisplayName() + ". Using defaults.");
            parsed.addAll(createDefaultLevels());
            return parsed;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        List<?> rawLevels = config.getList("levels");
        if (rawLevels != null) {
            for (int index = 0; index < rawLevels.size(); index++) {
                Object raw = rawLevels.get(index);
                if (raw instanceof Map<?, ?> map) {
                    double cost = parseCost(map.get("cost"), index);
                    List<WeightedMaterial> materials = parseMaterials(map.get("blocks"), index);
                    if (!materials.isEmpty()) {
                        parsed.add(new GeneratorUpgradeLevel(parsed.size() + 1, cost, materials));
                    } else {
                        getLogger().warning(capitalizeUpgradeName() + " level " + (index + 1)
                                + " does not define any valid blocks.");
                    }
                } else if (raw instanceof ConfigurationSection section) {
                    double cost = section.getDouble("cost", 0.0);
                    List<WeightedMaterial> materials = parseMaterials(section.get("blocks"), index);
                    if (!materials.isEmpty()) {
                        parsed.add(new GeneratorUpgradeLevel(parsed.size() + 1, Math.max(0.0, cost), materials));
                    } else {
                        getLogger().warning(capitalizeUpgradeName() + " level " + section.getName()
                                + " does not define any valid blocks.");
                    }
                } else {
                    getLogger().warning(capitalizeUpgradeName() + " level entry at index " + index
                            + " must be a map.");
                }
            }
        }
        if (parsed.isEmpty()) {
            getLogger().warning("No " + getUpgradeDisplayName() + " levels configured. Falling back to defaults.");
            parsed.addAll(createDefaultLevels());
        }
        return parsed;
    }

    protected abstract String getConfigFileName();

    private GeneratorUpgradeLevel defaultFallbackLevel() {
        return new GeneratorUpgradeLevel(1, 0.0, List.of(new WeightedMaterial(getFallbackMaterial(), 1.0)));
    }

    private double parseCost(Object value, int index) {
        if (value instanceof Number number) {
            return Math.max(0.0, number.doubleValue());
        }
        if (value != null) {
            try {
                return Math.max(0.0, Double.parseDouble(value.toString()));
            } catch (NumberFormatException ex) {
                getLogger().warning(capitalizeUpgradeName() + " level " + (index + 1)
                        + " has an invalid cost value: " + value);
            }
        }
        return 0.0;
    }

    private List<WeightedMaterial> parseMaterials(Object rawBlocks, int index) {
        List<WeightedMaterial> materials = new ArrayList<>();
        if (rawBlocks instanceof ConfigurationSection section) {
            for (String key : section.getKeys(false)) {
                Object raw = section.get(key);
                parseMaterialEntry(materials, index, key, raw);
            }
            return materials;
        }

        if (rawBlocks instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = Objects.toString(entry.getKey(), "");
                parseMaterialEntry(materials, index, key, entry.getValue());
            }
            return materials;
        }

        if (rawBlocks != null) {
            getLogger().warning(capitalizeUpgradeName() + " level " + (index + 1)
                    + " defines blocks in an unsupported format.");
        }
        return materials;
    }

    private void parseMaterialEntry(List<WeightedMaterial> materials, int levelIndex, String key, Object rawValue) {
        Material material = Material.matchMaterial(key);
        if (material == null || !material.isBlock() || material.isAir()) {
            getLogger().warning(capitalizeUpgradeName() + " level " + (levelIndex + 1)
                    + " references unknown material '" + key + "'.");
            return;
        }

        double weight = parseWeight(rawValue, levelIndex, material);
        if (!Double.isFinite(weight) || weight <= 0) {
            getLogger().warning(capitalizeUpgradeName() + " level " + (levelIndex + 1)
                    + " material '" + key + "' must have a positive weight.");
            return;
        }

        materials.add(new WeightedMaterial(material, weight));
    }

    private double parseWeight(Object value, int levelIndex, Material material) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value != null) {
            try {
                return Double.parseDouble(value.toString());
            } catch (NumberFormatException ex) {
                getLogger().warning(capitalizeUpgradeName() + " level " + (levelIndex + 1)
                        + " material '" + material.name().toLowerCase(Locale.ROOT)
                        + "' has invalid weight " + value);
            }
        }
        return 0.0;
    }

    private Logger getLogger() {
        return plugin.getLogger();
    }

    private String capitalizeUpgradeName() {
        String name = getUpgradeDisplayName();
        if (name == null || name.isBlank()) {
            return "Generator upgrade";
        }
        String trimmed = name.trim();
        return Character.toUpperCase(trimmed.charAt(0)) + trimmed.substring(1);
    }
}
