package com.ezplugins.ezgenerators.listener;

import com.ezplugins.ezgenerators.api.GeneratorUpgradeService;
import com.ezplugins.ezgenerators.mines.MineProfileService;
import com.ezplugins.ezgenerators.scope.PrisonMineScope;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.plugin.Plugin;


/** Applies configured outcomes to supported block formation events. */
public final class CobbleGeneratorListener implements Listener {
    private final GeneratorUpgradeService cobble;
    private final GeneratorUpgradeService basalt;
    private final GeneratorUpgradeService obsidian;
    private final MineProfileService mines;
    private final PrisonMineScope scope;
    private final com.ezplugins.ezgenerators.EzGeneratorsPlugin plugin;

    public CobbleGeneratorListener(com.ezplugins.ezgenerators.EzGeneratorsPlugin plugin, GeneratorUpgradeService cobble,
            GeneratorUpgradeService basalt, GeneratorUpgradeService obsidian,
            MineProfileService mines, FileConfiguration config) {
        this.plugin = plugin;
        this.cobble = cobble;
        this.basalt = basalt;
        this.obsidian = obsidian;
        this.mines = mines;
        this.scope = PrisonMineScope.fromConfig(config, plugin.getLogger(), config.getBoolean("debug", false));
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockForm(BlockFormEvent event) {
        Material material = event.getNewState().getType();
        GeneratorUpgradeService service;

        switch (material) {
            case STONE, COBBLESTONE -> { service = cobble; }
            case BASALT -> { service = basalt; }
            case OBSIDIAN -> { service = obsidian; }
            default -> { return; }
        }
        if (service == null) return;
        Block block = event.getBlock();
        if (!scope.isAllowed(block)) return;
        var profile = mines.findProfileId(block.getLocation());
        if (profile.isPresent()) {
            event.getNewState().setType(mines.chooseMaterial(profile.get()));
            return;
        }
        String type = material == Material.BASALT ? "basalt" : material == Material.OBSIDIAN ? "obsidian" : "cobble";
        int level = plugin.ownership().level(block, type);
        event.getNewState().setType(service.chooseMaterial(level));
    }

}
