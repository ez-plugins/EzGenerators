package com.ezplugins.ezgenerators.gui;

import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GuiConfigTest {
    @Test void validatesSizesMaterialsAndSlots() {
        var yaml = new YamlConfiguration();
        yaml.set("main.size", 13);
        yaml.set("levels.size", 100);
        yaml.set("levels.slots", List.of(1, 1, -1, 8, 99, 2));
        yaml.set("main.icon", "not_a_material");
        var gui = new GuiConfig(yaml);
        assertEquals(27, gui.mainSize());
        assertEquals(9, gui.levelSize(3));
        assertEquals(54, gui.levelSize(100));
        assertEquals(List.of(1, 2), gui.levelSlots(9, Set.of(8)));
        assertEquals(Material.STONE, gui.material("main.icon", Material.STONE));
    }

    @Test void emptySlotListsRemainUsable() {
        var yaml = new YamlConfiguration();
        yaml.set("levels.slots", List.of());
        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6, 7), new GuiConfig(yaml).levelSlots(9, Set.of(8)));
    }
}
