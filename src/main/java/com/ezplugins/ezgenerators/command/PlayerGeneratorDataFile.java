package com.ezplugins.ezgenerators.command;

import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Stores and manages per-player generator levels for standalone EzGenerators (file-based).
 */
public class PlayerGeneratorDataFile implements PlayerGeneratorData {
    private final File file;
    private final YamlConfiguration config;
    // Map: UUID -> Map<type, level>
    private final Map<UUID, Map<String, Integer>> cache = new HashMap<>();

    private final java.util.concurrent.ExecutorService writer = java.util.concurrent.Executors.newSingleThreadExecutor();

    public PlayerGeneratorDataFile(File dataFile) {
        this.file = dataFile;
        this.config = YamlConfiguration.loadConfiguration(file);
        loadAll();
    }

    private void loadAll() {
        for (String uuidStr : config.getKeys(false)) {
            UUID uuid;
            try { uuid = UUID.fromString(uuidStr); } catch (Exception e) { continue; }
            Map<String, Integer> levels = new HashMap<>();
            var section = config.getConfigurationSection(uuidStr);
            if (section == null) continue;
            for (String type : section.getKeys(false)) {
                int lvl = config.getInt(uuidStr + "." + type, 1);
                levels.put(type, lvl);
            }
            cache.put(uuid, levels);
        }
    }

    @Override
    public int getLevel(UUID uuid, String type) {
        return cache.getOrDefault(uuid, Map.of()).getOrDefault(type, 1);
    }

    @Override
    public void setLevel(UUID uuid, String type, int level) {
        cache.computeIfAbsent(uuid, k -> new HashMap<>()).put(type, level);
        writer.execute(() -> {
            config.set(uuid.toString() + "." + type, level);
            save();
        });
    }

    // Called only by the writer so YAML serialization stays off the server thread.
    private void save() {
        try {
            var path = file.toPath();
            var temporary = path.resolveSibling(file.getName() + ".tmp");
            java.nio.file.Files.writeString(temporary, config.saveToString());
            try {
                java.nio.file.Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                java.nio.file.Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException error) {
            org.bukkit.Bukkit.getLogger().severe("Could not save EzGenerators levels: " + error.getMessage());
        }
    }

    @Override public void close() {
        writer.shutdown();
        try {
            if (!writer.awaitTermination(15, java.util.concurrent.TimeUnit.SECONDS))
                org.bukkit.Bukkit.getLogger().warning("EzGenerators file writes still pending.");
        } catch (InterruptedException error) { Thread.currentThread().interrupt(); }
    }

    /**
     * Reloads the player generator data from file.
     */
    public void reload() {
        try {
            writer.submit(() -> {}).get(15, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Exception error) {
            org.bukkit.Bukkit.getLogger().warning("Could not flush generator data before reload.");
            return;
        }
        cache.clear();
        try {
            config.load(file);
        } catch (Exception ignored) {}
        loadAll();
    }
}