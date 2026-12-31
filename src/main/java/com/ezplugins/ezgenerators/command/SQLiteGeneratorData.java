package com.ezplugins.ezgenerators.command;

import java.io.File;
import java.sql.*;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.logging.Logger;

/** SQLite operations run on one worker. Sessions prevent stale loads after a quit. */
public final class SQLiteGeneratorData implements PlayerGeneratorData {
    private final String url;
    private final Logger logger;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Map<UUID, Map<String, Integer>> cache = new ConcurrentHashMap<>();
    private final Map<UUID, Object> sessions = new ConcurrentHashMap<>();

    public SQLiteGeneratorData(File file, Logger logger) {
        this.url = "jdbc:sqlite:" + file.getAbsolutePath();
        this.logger = logger;
    }

    private Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA busy_timeout=5000");
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS player_generators (uuid TEXT NOT NULL, type TEXT NOT NULL, level INTEGER NOT NULL, PRIMARY KEY(uuid,type))");
        } catch (SQLException error) {
            connection.close();
            throw error;
        }
        return connection;
    }

    @Override public void load(UUID uuid) {
        Object session = new Object();
        sessions.put(uuid, session);
        worker.execute(() -> {
            try (Connection connection = connect(); PreparedStatement query = connection.prepareStatement(
                    "SELECT type, level FROM player_generators WHERE uuid=?")) {
                query.setString(1, uuid.toString());
                Map<String, Integer> levels = new ConcurrentHashMap<>();
                try (ResultSet rows = query.executeQuery()) {
                    while (rows.next()) levels.put(rows.getString(1), Math.max(1, rows.getInt(2)));
                }
                if (sessions.get(uuid) == session) cache.put(uuid, levels);
            } catch (SQLException error) {
                logger.severe("Could not load SQLite generator levels: " + error.getMessage());
            }
        });
    }

    @Override public boolean isReady(UUID uuid) { return cache.containsKey(uuid); }
    @Override public int getLevel(UUID uuid, String type) {
        return cache.getOrDefault(uuid, Map.of()).getOrDefault(type, 1);
    }
    @Override public void setLevel(UUID uuid, String type, int level) {
        Map<String, Integer> levels = cache.get(uuid);
        if (levels == null) throw new IllegalStateException("Player data is not loaded");
        levels.put(type, level);
        worker.execute(() -> {
            try (Connection connection = connect(); PreparedStatement update = connection.prepareStatement(
                    "INSERT INTO player_generators(uuid,type,level) VALUES (?,?,?) ON CONFLICT(uuid,type) DO UPDATE SET level=excluded.level")) {
                update.setString(1, uuid.toString());
                update.setString(2, type);
                update.setInt(3, level);
                update.executeUpdate();
            } catch (SQLException error) {
                logger.severe("Could not save SQLite generator level: " + error.getMessage());
            }
        });
    }
    @Override public void unload(UUID uuid) { sessions.remove(uuid); cache.remove(uuid); }
    @Override public void close() {
        worker.shutdown();
        try {
            if (!worker.awaitTermination(15, TimeUnit.SECONDS)) logger.warning("SQLite writes still pending.");
        } catch (InterruptedException error) { Thread.currentThread().interrupt(); }
    }
}
