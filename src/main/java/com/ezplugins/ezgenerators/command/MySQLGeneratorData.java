package com.ezplugins.ezgenerators.command;

import java.sql.*;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.logging.Logger;

/** Serializes database operations off the server thread and caches online levels. */
public final class MySQLGeneratorData implements PlayerGeneratorData {
    private final String url, user, pass, table;
    private final Logger logger;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Map<UUID, Map<String, Integer>> cache = new ConcurrentHashMap<>();
    private final Map<UUID, Object> sessions = new ConcurrentHashMap<>();

    public MySQLGeneratorData(String host, int port, String database, String user,
                              String pass, String table, Logger logger) {
        if (!table.matches("[A-Za-z0-9_]+")) throw new IllegalArgumentException("Invalid SQL table name");
        this.url = "jdbc:mysql://" + host + ":" + port + "/" + database;
        this.user = user;
        this.pass = pass;
        this.table = table;
        this.logger = logger;
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, pass);
    }

    @Override public void load(UUID uuid) {
        Object session = new Object();
        sessions.put(uuid, session);
        worker.execute(() -> {
            try (Connection connection = connect(); Statement statement = connection.createStatement()) {
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + table
                    + " (uuid VARCHAR(36) NOT NULL, type VARCHAR(16) NOT NULL, level INT NOT NULL, PRIMARY KEY (uuid,type))");
                Map<String, Integer> levels = new ConcurrentHashMap<>();
                try (PreparedStatement query = connection.prepareStatement("SELECT type, level FROM " + table + " WHERE uuid=?")) {
                    query.setString(1, uuid.toString());
                    try (ResultSet rows = query.executeQuery()) {
                        while (rows.next()) levels.put(rows.getString(1), rows.getInt(2));
                    }
                }
                if (sessions.get(uuid) == session) cache.put(uuid, levels);
            } catch (SQLException error) {
                logger.warning("Could not load generator levels: " + error.getMessage());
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
                    "INSERT INTO " + table + " (uuid,type,level) VALUES (?,?,?) ON DUPLICATE KEY UPDATE level=VALUES(level)")) {
                update.setString(1, uuid.toString());
                update.setString(2, type);
                update.setInt(3, level);
                update.executeUpdate();
            } catch (SQLException error) {
                logger.severe("Could not save generator level: " + error.getMessage());
            }
        });
    }
    @Override public void unload(UUID uuid) { sessions.remove(uuid); cache.remove(uuid); }
    @Override public void close() {
        worker.shutdown();
        try {
            if (!worker.awaitTermination(15, TimeUnit.SECONDS)) logger.warning("Database writes still pending.");
        } catch (InterruptedException error) { Thread.currentThread().interrupt(); }
    }
}
