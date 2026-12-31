package com.ezplugins.ezgenerators.upgrade;

import com.ezplugins.ezgenerators.api.CobbleGeneratorUpgradeService;
import com.ezplugins.ezgenerators.api.GeneratorUpgradeService.GeneratorUpgradeLevel;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Loads cobblestone generator upgrades from the EzGenerators configuration.
 */
public final class CobbleGeneratorUpgradeServiceImpl extends AbstractGeneratorUpgradeService
        implements CobbleGeneratorUpgradeService {

    public CobbleGeneratorUpgradeServiceImpl(JavaPlugin plugin) {
        super(plugin);
    }

    @Override
    protected String getConfigFileName() {
        return "cobblestone.yml";
    }

    @Override
    protected String getConfigPath() {
        return "generators.cobblestone.levels";
    }

    @Override
    protected String getUpgradeDisplayName() {
        return "cobblestone generator upgrade";
    }

    @Override
    protected Material getFallbackMaterial() {
        return Material.COBBLESTONE;
    }

    @Override
    protected List<GeneratorUpgradeLevel> createDefaultLevels() {
        Material fallback = getFallbackMaterial();
        List<GeneratorUpgradeLevel> defaults = new ArrayList<>();
        defaults.add(createLevel(1, 0.0, fallback,
                "COBBLESTONE", 1.0
        ));
        defaults.add(createLevel(2, 2500.0, fallback,
                "COBBLESTONE", 0.6,
                "STONE", 0.15,
                "COAL_ORE", 0.15,
                "IRON_ORE", 0.1
        ));
        defaults.add(createLevel(3, 10000.0, fallback,
                "COBBLESTONE", 0.5,
                "STONE", 0.15,
                "IRON_ORE", 0.15,
                "GOLD_ORE", 0.1,
                "REDSTONE_ORE", 0.05,
                "LAPIS_ORE", 0.05
        ));
        defaults.add(createLevel(4, 45000.0, fallback,
                "COBBLESTONE", 0.4,
                "STONE", 0.15,
                "GOLD_ORE", 0.15,
                "REDSTONE_ORE", 0.1,
                "LAPIS_ORE", 0.08,
                "DIAMOND_ORE", 0.07,
                "EMERALD_ORE", 0.05
        ));
        defaults.add(createLevel(5, 120000.0, fallback,
                "COBBLESTONE", 0.3,
                "STONE", 0.1,
                "GOLD_ORE", 0.12,
                "REDSTONE_ORE", 0.1,
                "LAPIS_ORE", 0.08,
                "DIAMOND_ORE", 0.1,
                "EMERALD_ORE", 0.1,
                "DEEPSLATE_DIAMOND_ORE", 0.05,
                "DEEPSLATE_EMERALD_ORE", 0.05
        ));
        defaults.add(createLevel(6, 250000.0, fallback,
                "COBBLESTONE", 0.25,
                "STONE", 0.05,
                "GOLD_ORE", 0.1,
                "REDSTONE_ORE", 0.08,
                "LAPIS_ORE", 0.07,
                "DIAMOND_ORE", 0.1,
                "EMERALD_ORE", 0.1,
                "DEEPSLATE_DIAMOND_ORE", 0.1,
                "DEEPSLATE_EMERALD_ORE", 0.08,
                "ANCIENT_DEBRIS", 0.07
        ));
        return defaults;
    }
}
