package com.ezplugins.ezgenerators.ownership;

import com.ezplugins.ezgenerators.EzGeneratorsPlugin;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

/** Resolves a generator's level without performing storage I/O during block formation. */
public final class GeneratorOwnership {
    public enum Mode { OWNER, NEAREST_PLAYER, HIGHEST_NEARBY_PLAYER, REGION, SHARED }
    private final EzGeneratorsPlugin plugin;
    private final Map<BlockKey, UUID> claims = new HashMap<>();
    private final Map<UUID, List<Region>> regions = new HashMap<>();
    private Mode mode = Mode.HIGHEST_NEARBY_PLAYER;
    private double radius = 5, verticalRadius = 2;
    private final Map<String, Integer> shared = new HashMap<>();
    private final File claimsFile;
    private boolean claimsWritable = true;

    public GeneratorOwnership(EzGeneratorsPlugin plugin) {
        this.plugin = plugin;
        claimsFile = new File(plugin.getDataFolder(), "generator-claims.yml");
        loadClaims();
        reload();
    }

    public void reload() {
        var config = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "ownership.yml"));
        try {
            mode = Mode.valueOf(config.getString("mode", "HIGHEST_NEARBY_PLAYER").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException error) {
            mode = Mode.OWNER;
            plugin.getLogger().warning("Invalid ownership mode; using OWNER.");
        }
        radius = bounded(config.getDouble("radius", 5), 1, 32, 5);
        verticalRadius = bounded(config.getDouble("vertical-radius", 2), 1, 32, 2);
        shared.clear();
        for (String type : List.of("cobble", "basalt", "obsidian"))
            shared.put(type, Math.max(1, config.getInt("shared-levels." + type, 1)));
        regions.clear();
        var section = config.getConfigurationSection("regions");
        if (section == null) return;
        for (String name : section.getKeys(false)) {
            var entry = section.getConfigurationSection(name);
            if (entry == null) continue;
            var world = plugin.getServer().getWorld(entry.getString("world", ""));
            if (world == null || !entry.isConfigurationSection("min") || !entry.isConfigurationSection("max")) {
                plugin.getLogger().warning("Skipping invalid ownership region " + name);
                continue;
            }
            var min = entry.getConfigurationSection("min");
            var max = entry.getConfigurationSection("max");
            if (!validBounds(min) || !validBounds(max)) {
                plugin.getLogger().warning("Skipping ownership region with incomplete bounds: " + name);
                continue;
            }
            Map<String, Integer> levels = new HashMap<>();
            for (String type : List.of("cobble", "basalt", "obsidian"))
                levels.put(type, Math.max(1, entry.getInt("levels." + type, 1)));
            regions.computeIfAbsent(world.getUID(), ignored -> new ArrayList<>()).add(new Region(
                min.getInt("x"), min.getInt("y"), min.getInt("z"),
                max.getInt("x"), max.getInt("y"), max.getInt("z"), levels));
        }
    }

    private static double bounded(double value, double min, double max, double fallback) {
        return Double.isFinite(value) ? Math.max(min, Math.min(max, value)) : fallback;
    }
    private static boolean validBounds(org.bukkit.configuration.ConfigurationSection section) {
        return section != null && section.isInt("x") && section.isInt("y") && section.isInt("z");
    }

    public int level(Block block, String type) {
        return switch (mode) {
            case SHARED -> shared.getOrDefault(type, 1);
            case OWNER -> {
                UUID owner = claims.get(BlockKey.of(block));
                Player player = owner == null ? null : plugin.getServer().getPlayer(owner);
                yield player == null ? 1 : playerLevel(player, type);
            }
            case REGION -> {
                int level = 1;
                for (Region region : regions.getOrDefault(block.getWorld().getUID(), List.of())) {
                    if (region.contains(block.getX(), block.getY(), block.getZ())) {
                        level = region.levels.getOrDefault(type, 1);
                        break;
                    }
                }
                yield level;
            }
            case NEAREST_PLAYER, HIGHEST_NEARBY_PLAYER -> nearby(block, type);
        };
    }

    private int playerLevel(Player player, String type) {
        var data = plugin.getPlayerGeneratorData();
        if (!data.isReady(player.getUniqueId())) return 1;
        return plugin.progression().accessibleLevel(player, type, data.getLevel(player.getUniqueId(), type));
    }

    private int nearby(Block block, String type) {
        int highest = 1;
        Player nearest = null;
        double distance = Double.POSITIVE_INFINITY;
        Location center = block.getLocation().add(0.5, 0.5, 0.5);
        for (var entity : block.getWorld().getNearbyEntities(center, radius, verticalRadius, radius, e -> e instanceof Player)) {
            Player player = (Player) entity;
            if (mode == Mode.HIGHEST_NEARBY_PLAYER) {
                highest = Math.max(highest, playerLevel(player, type));
            } else {
                double d = player.getLocation().distanceSquared(center);
                if (d < distance || (d == distance && nearest != null && player.getUniqueId().compareTo(nearest.getUniqueId()) < 0)) {
                    nearest = player;
                    distance = d;
                }
            }
        }
        return mode == Mode.NEAREST_PLAYER && nearest != null ? playerLevel(nearest, type) : highest;
    }

    public Mode mode() { return mode; }
    public UUID owner(Block block) { return claims.get(BlockKey.of(block)); }
    public boolean claim(Block block, UUID owner) {
        var key = BlockKey.of(block);
        if (claims.containsKey(key)) return false;
        claims.put(key, owner);
        if (saveClaims()) return true;
        claims.remove(key);
        return false;
    }
    public boolean release(Block block) {
        var key = BlockKey.of(block);
        UUID previous = claims.remove(key);
        if (previous == null) return false;
        if (saveClaims()) return true;
        claims.put(key, previous);
        return false;
    }
    public static boolean supported(Material material) {
        return material == Material.STONE || material == Material.COBBLESTONE
                || material == Material.BASALT || material == Material.OBSIDIAN;
    }

    private void loadClaims() {
        if (!claimsFile.exists()) return;
        var config = new YamlConfiguration();
        try {
            config.load(claimsFile);
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException error) {
            claimsWritable = false;
            plugin.getLogger().severe("Cannot read generator claims. Claim changes are disabled until the file is repaired and the server restarts: " + error.getMessage());
            return;
        }
        var section = config.getConfigurationSection("claims");
        if (section == null) return;
        for (String id : section.getKeys(false)) {
            try {
                String path = "claims." + id;
                UUID world = UUID.fromString(config.getString(path + ".world", ""));
                UUID owner = UUID.fromString(config.getString(path + ".owner", ""));
                if (!config.isInt(path + ".x") || !config.isInt(path + ".y") || !config.isInt(path + ".z"))
                    throw new IllegalArgumentException("Incomplete coordinates");
                claims.put(new BlockKey(world, config.getInt(path + ".x"), config.getInt(path + ".y"), config.getInt(path + ".z")), owner);
            } catch (IllegalArgumentException error) {
                claimsWritable = false;
                plugin.getLogger().warning("Invalid generator claim " + id + "; claim changes are disabled.");
            }
        }
    }

    // Claims change only through commands. Atomic replacement keeps the previous file intact on failure.
    private boolean saveClaims() {
        if (!claimsWritable) return false;
        var config = new YamlConfiguration();
        int i = 0;
        for (var entry : claims.entrySet()) {
            String path = "claims." + i++;
            BlockKey key = entry.getKey();
            config.set(path + ".world", key.world.toString());
            config.set(path + ".x", key.x);
            config.set(path + ".y", key.y);
            config.set(path + ".z", key.z);
            config.set(path + ".owner", entry.getValue().toString());
        }
        try {
            var target = claimsFile.toPath();
            var temp = target.resolveSibling(claimsFile.getName() + ".tmp");
            Files.writeString(temp, config.saveToString());
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException error) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException error) {
            plugin.getLogger().severe("Could not save generator claims: " + error.getMessage());
            return false;
        }
    }

    record BlockKey(UUID world, int x, int y, int z) {
        static BlockKey of(Block block) { return new BlockKey(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ()); }
    }
    record Region(int x1, int y1, int z1, int x2, int y2, int z2, Map<String, Integer> levels) {
        boolean contains(int x, int y, int z) {
            return x >= Math.min(x1, x2) && x <= Math.max(x1, x2)
                && y >= Math.min(y1, y2) && y <= Math.max(y1, y2)
                && z >= Math.min(z1, z2) && z <= Math.max(z1, z2);
        }
    }
}
