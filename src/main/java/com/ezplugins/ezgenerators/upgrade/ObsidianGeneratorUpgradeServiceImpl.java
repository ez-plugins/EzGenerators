package com.ezplugins.ezgenerators.upgrade;

import com.ezplugins.ezgenerators.api.GeneratorUpgradeService.GeneratorUpgradeLevel;
import com.ezplugins.ezgenerators.api.ObsidianGeneratorUpgradeService;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Loads obsidian forge upgrades from the EzGenerators configuration.
 */
public final class ObsidianGeneratorUpgradeServiceImpl extends AbstractGeneratorUpgradeService
        implements ObsidianGeneratorUpgradeService {

    public ObsidianGeneratorUpgradeServiceImpl(JavaPlugin plugin) {
        super(plugin);
    }

    @Override
    protected String getConfigFileName() {
        return "obsidian.yml";
    }

    @Override
    protected String getConfigPath() {
        return "generators.obsidian.levels";
    }

    @Override
    protected String getUpgradeDisplayName() {
        return "obsidian forge upgrade";
    }

    @Override
    protected Material getFallbackMaterial() {
        return Material.OBSIDIAN;
    }

    @Override
    protected List<GeneratorUpgradeLevel> createDefaultLevels() {
        Material fallback = getFallbackMaterial();
        List<GeneratorUpgradeLevel> defaults = new ArrayList<>();
        defaults.add(createLevel(1, 0.0, fallback,
                "OBSIDIAN", 1.0
        ));
        defaults.add(createLevel(2, 15000.0, fallback,
                "OBSIDIAN", 0.8,
                "CRYING_OBSIDIAN", 0.2
        ));
        defaults.add(createLevel(3, 50000.0, fallback,
                "OBSIDIAN", 0.6,
                "CRYING_OBSIDIAN", 0.25,
                "ANCIENT_DEBRIS", 0.15
        ));
        defaults.add(createLevel(4, 125000.0, fallback,
                "OBSIDIAN", 0.5,
                "CRYING_OBSIDIAN", 0.25,
                "NETHERITE_BLOCK", 0.15,
                "ANCIENT_DEBRIS", 0.1
        ));
        return defaults;
    }
}
