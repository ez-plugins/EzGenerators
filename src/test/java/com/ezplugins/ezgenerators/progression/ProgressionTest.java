package com.ezplugins.ezgenerators.progression;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProgressionTest {
    @Test void experienceThresholdsAreContinuous() {
        for (int level = 0; level < 100; level++) {
            assertEquals(Progression.xpAtLevel(level + 1) - Progression.xpAtLevel(level),
                    Progression.xpToNext(level), 0.001, "level " + level);
        }
        assertEquals(0, Progression.xpAtLevel(0));
        assertEquals(352, Progression.xpAtLevel(16));
    }
}
