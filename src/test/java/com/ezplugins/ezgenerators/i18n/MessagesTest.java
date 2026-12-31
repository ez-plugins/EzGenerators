package com.ezplugins.ezgenerators.i18n;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

class MessagesTest {
    private YamlConfiguration load(String locale) throws Exception {
        try (var stream = getClass().getResourceAsStream("/messages/" + locale + ".yml")) {
            assertNotNull(stream);
            return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
    }

    @Test void translationsCoverEnglishKeys() throws Exception {
        var english = load("en_US");
        for (String locale : new String[]{"de_DE", "es_ES", "fr_FR", "pt_BR"}) {
            var translated = load(locale);
            assertEquals(english.getKeys(false), translated.getKeys(false), locale);
            for (String key : english.getKeys(false)) {
                String original = english.getString(key);
                String value = translated.getString(key);
                assertNotNull(value, key);
                for (String token : new String[]{"{amount}", "{type}", "{level}"})
                    assertEquals(original.contains(token), value.contains(token), locale + ": " + key);
            }
        }
    }
}
