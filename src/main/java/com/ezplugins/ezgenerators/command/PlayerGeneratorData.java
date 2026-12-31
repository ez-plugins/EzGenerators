package com.ezplugins.ezgenerators.command;

import java.util.UUID;

/** Player levels are read from memory on the server thread. */
public interface PlayerGeneratorData {
    int getLevel(UUID uuid, String type);
    void setLevel(UUID uuid, String type, int level);
    default void load(UUID uuid) {}
    default boolean isReady(UUID uuid) { return true; }
    default void unload(UUID uuid) {}
    default void close() {}
}
