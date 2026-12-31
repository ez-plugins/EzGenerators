package com.ezplugins.ezgenerators.api;

import java.util.List;
import java.util.Random;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GeneratorUpgradeLevelTest {
    @Test void selectsAtWeightBoundaries() {
        var level = new GeneratorUpgradeService.GeneratorUpgradeLevel(2, 10, List.of(
            new GeneratorUpgradeService.WeightedMaterial(Material.STONE, 3),
            new GeneratorUpgradeService.WeightedMaterial(Material.IRON_ORE, 1)));
        assertEquals(4, level.totalWeight());
        assertEquals(Material.STONE, level.choose(roll(0), Material.COBBLESTONE));
        assertEquals(Material.IRON_ORE, level.choose(roll(3), Material.COBBLESTONE));
        assertEquals(1, level.weightFor(Material.IRON_ORE));
        assertEquals(Double.MAX_VALUE, level.weightFor(Material.DIRT));
    }
    @Test void rejectsInvalidWeightsAndUsesFallbackForEmptyLevels() {
        assertThrows(IllegalArgumentException.class, () -> new GeneratorUpgradeService.WeightedMaterial(Material.STONE, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new GeneratorUpgradeService.WeightedMaterial(Material.STONE, 0));
        var empty = new GeneratorUpgradeService.GeneratorUpgradeLevel(0, -1, List.of());
        assertEquals(1, empty.level());
        assertEquals(0, empty.cost());
        assertEquals(Material.BASALT, empty.choose(new Random(), Material.BASALT));
    }
    private static Random roll(double value) {
        return new Random() {
            @Override public double nextDouble(double bound) { return value; }
        };
    }
}
