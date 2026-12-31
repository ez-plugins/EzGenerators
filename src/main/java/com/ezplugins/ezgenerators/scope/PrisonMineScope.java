package com.ezplugins.ezgenerators.scope;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;

public final class PrisonMineScope {

    private final Set<String> worlds;
    private final Set<String> regionIds;
    private final List<CuboidBounds> bounds;
    private final WorldGuardScope worldGuardScope;
    private final boolean hasRestrictions;
    private final boolean boundsConfigured;
    private final Logger logger;
    private final boolean debugEnabled;

    private PrisonMineScope(Set<String> worlds,
                            Set<String> regionIds,
                            List<CuboidBounds> bounds,
                            WorldGuardScope worldGuardScope,
                            boolean hasRestrictions,
                            boolean boundsConfigured,
                            Logger logger,
                            boolean debugEnabled) {
        this.worlds = worlds;
        this.regionIds = regionIds;
        this.bounds = bounds;
        this.worldGuardScope = worldGuardScope;
        this.hasRestrictions = hasRestrictions;
        this.boundsConfigured = boundsConfigured;
        this.logger = logger;
        this.debugEnabled = debugEnabled;
    }

    public static PrisonMineScope fromConfig(FileConfiguration config, Logger logger, boolean debugEnabled) {
        ConfigurationSection section = config.getConfigurationSection("prison-mine-scope");
        if (section == null) {
            return new PrisonMineScope(Set.of(), Set.of(), List.of(), null, false, false, logger, debugEnabled);
        }

        Set<String> worlds = section.getStringList("worlds").stream()
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(value -> !value.isEmpty())
            .collect(Collectors.toSet());

        Set<String> regionIds = section.getStringList("worldguard-regions").stream()
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(value -> !value.isEmpty())
            .map(value -> value.toLowerCase(Locale.ROOT))
            .collect(Collectors.toSet());

        List<CuboidBounds> bounds = parseBounds(section, logger);

        boolean boundsConfigured = section.contains("bounds")
                && (!section.isList("bounds") || !section.getList("bounds", List.of()).isEmpty());
        boolean hasRestrictions = !(worlds.isEmpty() && regionIds.isEmpty() && !boundsConfigured);
        WorldGuardScope worldGuardScope = null;
        if (!regionIds.isEmpty()) {
            worldGuardScope = WorldGuardScope.create(logger, debugEnabled);
            if (worldGuardScope == null) {
                logger.warning("[EzGenerators] WorldGuard regions configured but WorldGuard is unavailable; region checks will be skipped.");
            }
        }

        return new PrisonMineScope(
            Collections.unmodifiableSet(worlds),
            Collections.unmodifiableSet(regionIds),
            Collections.unmodifiableList(bounds),
            worldGuardScope,
            hasRestrictions,
            boundsConfigured,
            logger,
            debugEnabled
        );
    }

    public boolean isAllowed(Block block) {
        if (!hasRestrictions) {
            return true;
        }

        String worldName = block.getWorld().getName();
        if (!worlds.isEmpty() && !worlds.contains(worldName)) {
            return false;
        }

        boolean requiresRegionCheck = !regionIds.isEmpty() || boundsConfigured;
        if (!requiresRegionCheck) {
            return true;
        }

        Location location = block.getLocation();
        boolean inBounds = bounds.stream().anyMatch(bound -> bound.contains(location));
        if (inBounds) {
            return true;
        }

        return worldGuardScope != null && worldGuardScope.matches(block, regionIds);
    }

    private static List<CuboidBounds> parseBounds(ConfigurationSection section, Logger logger) {
        List<Map<?, ?>> entries = section.getMapList("bounds");
        if (entries == null || entries.isEmpty()) {
            return List.of();
        }

        List<CuboidBounds> bounds = new ArrayList<>();
        for (Map<?, ?> entry : entries) {
            if (entry == null) {
                continue;
            }
            Object worldObj = entry.get("world");
            if (!(worldObj instanceof String worldName) || worldName.isBlank()) {
                logger.warning("[EzGenerators] Skipping prison-mine-scope bounds entry without a valid world.");
                continue;
            }
            Optional<BoundsAxis> min = readAxis(entry.get("min"));
            Optional<BoundsAxis> max = readAxis(entry.get("max"));
            if (min.isEmpty() || max.isEmpty()) {
                logger.warning("[EzGenerators] Skipping prison-mine-scope bounds entry for world '" + worldName + "' due to missing min/max.");
                continue;
            }
            bounds.add(new CuboidBounds(worldName, min.get(), max.get()));
        }
        return bounds;
    }

    private static Optional<BoundsAxis> readAxis(Object axisObj) {
        if (!(axisObj instanceof Map<?, ?> axisMap)) {
            return Optional.empty();
        }
        Integer x = readInt(axisMap, "x");
        Integer y = readInt(axisMap, "y");
        Integer z = readInt(axisMap, "z");
        if (x == null || y == null || z == null) {
            return Optional.empty();
        }
        return Optional.of(new BoundsAxis(x, y, z));
    }

    private static Integer readInt(Map<?, ?> map, String key) {
        Object value = map.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text) {
            try {
                return Integer.parseInt(text.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private record BoundsAxis(int x, int y, int z) {
    }

    private static final class CuboidBounds {
        private final String world;
        private final int minX;
        private final int minY;
        private final int minZ;
        private final int maxX;
        private final int maxY;
        private final int maxZ;

        private CuboidBounds(String world, BoundsAxis min, BoundsAxis max) {
            this.world = world;
            this.minX = Math.min(min.x(), max.x());
            this.minY = Math.min(min.y(), max.y());
            this.minZ = Math.min(min.z(), max.z());
            this.maxX = Math.max(min.x(), max.x());
            this.maxY = Math.max(min.y(), max.y());
            this.maxZ = Math.max(min.z(), max.z());
        }

        private boolean contains(Location location) {
            if (!location.getWorld().getName().equals(world)) {
                return false;
            }
            int x = location.getBlockX();
            int y = location.getBlockY();
            int z = location.getBlockZ();
            return x >= minX && x <= maxX
                && y >= minY && y <= maxY
                && z >= minZ && z <= maxZ;
        }
    }

    private static final class WorldGuardScope {
        private final Object regionContainer;
        private final Method adaptMethod;
        private final Method blockVectorAtMethod;
        private final Method containerGet;
        private final Method applicableIds;
        private final Logger logger;
        private final boolean debugEnabled;

        private WorldGuardScope(Object regionContainer, Method adaptMethod, Method blockVectorAtMethod,
                                Method containerGet, Method applicableIds, Logger logger, boolean debugEnabled) {
            this.regionContainer = regionContainer;
            this.adaptMethod = adaptMethod;
            this.blockVectorAtMethod = blockVectorAtMethod;
            this.containerGet = containerGet;
            this.applicableIds = applicableIds;
            this.logger = logger;
            this.debugEnabled = debugEnabled;
        }

        private static WorldGuardScope create(Logger logger, boolean debugEnabled) {
            Plugin plugin = Bukkit.getPluginManager().getPlugin("WorldGuard");
            if (plugin == null || !plugin.isEnabled()) return null;
            try {
                Class<?> worldGuardClass = Class.forName("com.sk89q.worldguard.WorldGuard");
                Object worldGuard = worldGuardClass.getMethod("getInstance").invoke(null);
                Object platform = worldGuardClass.getMethod("getPlatform").invoke(worldGuard);
                Object container = platform.getClass().getMethod("getRegionContainer").invoke(platform);
                Class<?> adapter = Class.forName("com.sk89q.worldedit.bukkit.BukkitAdapter");
                Method adapt = adapter.getMethod("adapt", World.class);
                Class<?> vector = Class.forName("com.sk89q.worldedit.math.BlockVector3");
                Method at = vector.getMethod("at", int.class, int.class, int.class);
                Method get = Class.forName("com.sk89q.worldguard.protection.regions.RegionContainer")
                        .getMethod("get", adapt.getReturnType());
                Method ids = Class.forName("com.sk89q.worldguard.protection.managers.RegionManager")
                        .getMethod("getApplicableRegionsIDs", vector);
                return new WorldGuardScope(container, adapt, at, get, ids, logger, debugEnabled);
            } catch (Exception exception) {
                logger.warning("[EzGenerators] Failed to initialize WorldGuard integration: " + exception.getMessage());
                return null;
            }
        }

        private boolean matches(Block block, Set<String> regionIds) {
            try {
                Object world = adaptMethod.invoke(null, block.getWorld());
                Object manager = containerGet.invoke(regionContainer, world);
                if (manager == null) return false;
                Object vector = blockVectorAtMethod.invoke(null, block.getX(), block.getY(), block.getZ());
                Object ids = applicableIds.invoke(manager, vector);
                return ids instanceof Collection<?> collection && containsAnyIds(collection, regionIds);
            } catch (Exception exception) {
                debug("WorldGuard region check failed: " + exception.getMessage());
                return false;
            }
        }

        private boolean containsAnyIds(Collection<?> ids, Set<String> regionIds) {
            for (Object id : ids) {
                if (id instanceof String name && regionIds.contains(name.toLowerCase(Locale.ROOT))) {
                    return true;
                }
            }
            return false;
        }

        private void debug(String message) {
            if (debugEnabled) {
                logger.info("[EzGenerators] " + message);
            }
        }


    }
}
