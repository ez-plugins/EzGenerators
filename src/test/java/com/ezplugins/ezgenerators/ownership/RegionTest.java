package com.ezplugins.ezgenerators.ownership;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RegionTest {
    @Test void boundsAreInclusiveAndMayBeReversed() {
        var region = new GeneratorOwnership.Region(10, 20, 30, -10, 0, -30, Map.of("cobble", 3));
        assertTrue(region.contains(-10, 0, -30));
        assertTrue(region.contains(10, 20, 30));
        assertTrue(region.contains(0, 10, 0));
        assertFalse(region.contains(11, 10, 0));
        assertFalse(region.contains(0, -1, 0));
    }

    @Test void claimsIncludeWorldAndCoordinates() {
        UUID world = UUID.randomUUID();
        var key = new GeneratorOwnership.BlockKey(world, 1, 2, 3);
        assertEquals(key, new GeneratorOwnership.BlockKey(world, 1, 2, 3));
        assertNotEquals(key, new GeneratorOwnership.BlockKey(UUID.randomUUID(), 1, 2, 3));
        assertNotEquals(key, new GeneratorOwnership.BlockKey(world, 2, 2, 3));
    }
}
