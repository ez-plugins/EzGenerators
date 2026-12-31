package com.ezplugins.ezgenerators.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;
import org.bukkit.Material;

/**
 * Represents a configurable generator upgrade service made available to other plugins.
 */
public interface GeneratorUpgradeService {

    /**
     * @return the number of upgrade levels that are available.
     */
    int getMaxLevel();

    /**
     * Resolves the configured level data for the provided level, clamping out of range values.
     *
     * @param level level to fetch data for
     * @return generator level data
     */
    GeneratorUpgradeLevel getLevel(int level);

    /**
     * @param level current level
     * @return the next available level or {@code null} if already at the maximum tier
     */
    GeneratorUpgradeLevel getNextLevel(int level);

    /**
     * Chooses a material using the default single-roll algorithm.
     *
     * @param level generator level
     * @return the material that should be produced by the generator
     */
    Material chooseMaterial(int level);

    /**
     * Chooses a material using the provided reroll multiplier.
     *
     * @param level generator level
     * @param qualityMultiplier multiplier controlling how many rolls are attempted
     * @return the material that should be produced by the generator
     */
    Material chooseMaterial(int level, double qualityMultiplier);

    /**
     * Immutable description of a generator upgrade level.
     */
    final class GeneratorUpgradeLevel {
        private final int level;
        private final double cost;
        private final List<WeightedMaterial> materials;
        private final double total;
        private final double[] cumulative;
        private final java.util.Map<Material, Double> weights;

        public GeneratorUpgradeLevel(int level, double cost, List<WeightedMaterial> materials) {
            this.level = Math.max(1, level);
            this.cost = Math.max(0.0, cost);
            this.materials = Collections.unmodifiableList(new ArrayList<>(materials));
            this.cumulative = new double[materials.size()];
            var byMaterial = new java.util.EnumMap<Material, Double>(Material.class);
            double sum = 0;
            for (int i = 0; i < materials.size(); i++) {
                WeightedMaterial entry = materials.get(i);
                sum += entry.weight();
                if (!Double.isFinite(sum)) throw new IllegalArgumentException("Invalid total weight");
                cumulative[i] = sum;
                byMaterial.putIfAbsent(entry.material(), entry.weight());
            }
            this.total = sum;
            this.weights = Collections.unmodifiableMap(byMaterial);
        }

        public int level() {
            return level;
        }

        public double cost() {
            return cost;
        }

        public List<WeightedMaterial> materials() {
            return materials;
        }

        public double totalWeight() {
            return total;
        }

        public double weightFor(Material material) {
            return material == null ? Double.MAX_VALUE : weights.getOrDefault(material, Double.MAX_VALUE);
        }

        public Material choose(Random random, Material fallback) {
            Objects.requireNonNull(random, "random");
            if (materials.isEmpty()) {
                return fallback == null ? Material.COBBLESTONE : fallback;
            }
            double total = totalWeight();
            if (total <= 0.0D) {
                return fallback == null ? Material.COBBLESTONE : fallback;
            }
            double target = random.nextDouble(total);
            int low = 0, high = cumulative.length - 1;
            while (low < high) {
                int middle = (low + high) >>> 1;
                if (target < cumulative[middle]) high = middle;
                else low = middle + 1;
            }
            return materials.get(low).material();
        }
    }

    /**
     * Immutable pair of material and weight for random selection.
     */
    final class WeightedMaterial {
        private final Material material;
        private final double weight;

        public WeightedMaterial(Material material, double weight) {
            this.material = Objects.requireNonNull(material, "material");
            if (!Double.isFinite(weight) || weight <= 0) throw new IllegalArgumentException("Weight must be finite and positive");
            this.weight = weight;
        }

        public Material material() {
            return material;
        }

        public double weight() {
            return weight;
        }

        @Override
        public String toString() {
            return material.name().toLowerCase(Locale.ROOT) + ":" + weight;
        }
    }
}
