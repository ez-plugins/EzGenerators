package com.ezplugins.ezgenerators.command;

import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class SQLiteGeneratorDataTest {
    @TempDir Path directory;

    private void awaitReady(SQLiteGeneratorData data, UUID id) {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            while (!data.isReady(id)) Thread.sleep(10);
        });
    }

    @Test void savesAndReloadsLevels() {
        UUID id = UUID.randomUUID();
        var file = directory.resolve("generators.db").toFile();
        var logger = Logger.getAnonymousLogger();
        var data = new SQLiteGeneratorData(file, logger);
        data.load(id);
        awaitReady(data, id);
        assertEquals(1, data.getLevel(id, "cobble"));
        data.setLevel(id, "cobble", 3);
        data.setLevel(id, "basalt", 2);
        data.close();
        var reopened = new SQLiteGeneratorData(file, logger);
        reopened.load(id);
        awaitReady(reopened, id);
        assertEquals(3, reopened.getLevel(id, "cobble"));
        assertEquals(2, reopened.getLevel(id, "basalt"));
        reopened.unload(id);
        assertFalse(reopened.isReady(id));
        reopened.close();
    }
}
