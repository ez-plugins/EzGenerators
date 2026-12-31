package com.ezplugins.ezgenerators.upgrade;

import com.ezplugins.ezgenerators.api.BasaltGeneratorUpgradeService;
import com.ezplugins.ezgenerators.api.GeneratorUpgradeService.GeneratorUpgradeLevel;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Loads basalt generator upgrades from the EzGenerators configuration.
 */
public final class BasaltGeneratorUpgradeServiceImpl extends AbstractGeneratorUpgradeService
        implements BasaltGeneratorUpgradeService {

    public BasaltGeneratorUpgradeServiceImpl(JavaPlugin plugin) {
        super(plugin);
    }

    @Override
    protected String getConfigFileName() {
        return "basalt.yml";
    }

    @Override
    protected String getConfigPath() {
        return "generators.basalt.levels";
    }

    @Override
    protected String getUpgradeDisplayName() {
        return "basalt generator upgrade";
    }

    @Override
    protected Material getFallbackMaterial() {
        return resolveMaterial("BASALT", Material.STONE);
    }

    @Override
    protected List<GeneratorUpgradeLevel> createDefaultLevels() {
        Material fallback = getFallbackMaterial();
        List<GeneratorUpgradeLevel> defaults = new ArrayList<>();
        defaults.add(createLevel(1, 0.0, fallback,
                "BASALT", 1.0
        ));
        defaults.add(createLevel(2, 5000.0, fallback,
                "BASALT", 0.75,
                "BLACKSTONE", 0.25
        ));
        defaults.add(createLevel(3, 20000.0, fallback,
                "BASALT", 0.6,
                "BLACKSTONE", 0.3,
                "ANCIENT_DEBRIS", 0.1
        ));
        defaults.add(createLevel(4, 60000.0, fallback,
                "BASALT", 0.5,
                "BLACKSTONE", 0.35,
                "ANCIENT_DEBRIS", 0.15
        ));
        return defaults;
    }
}
