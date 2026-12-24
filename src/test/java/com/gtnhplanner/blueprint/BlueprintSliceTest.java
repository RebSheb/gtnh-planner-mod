package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BlueprintSliceTest {

    @Test
    void allClearsFilter() {
        assertNull(BlueprintSlice.apply(70, "all", 64, 0, 255));
        assertTrue(BlueprintSlice.shows(null, 12));
        assertEquals("Y all", BlueprintSlice.label(null));
    }

    @Test
    void numberIsWorldY() {
        assertEquals(72, BlueprintSlice.apply(null, "72", 64, 0, 255));
        assertTrue(BlueprintSlice.shows(72, 72));
        assertFalse(BlueprintSlice.shows(72, 71));
        assertEquals("Y 72", BlueprintSlice.label(72));
    }

    @Test
    void upDownFromCurrentOrPlayer() {
        assertEquals(65, BlueprintSlice.apply(null, "up", 64, 0, 255));
        assertEquals(63, BlueprintSlice.apply(null, "down", 64, 0, 255));
        assertEquals(11, BlueprintSlice.apply(10, "up", 64, 0, 255));
        assertEquals(9, BlueprintSlice.apply(10, "down", 64, 0, 255));
        assertEquals(255, BlueprintSlice.apply(255, "up", 64, 0, 255));
        assertEquals(0, BlueprintSlice.apply(0, "down", 64, 0, 255));
    }

    @Test
    void badArgRejected() {
        assertThrows(IllegalArgumentException.class, () -> BlueprintSlice.apply(null, "sideways", 64, 0, 255));
    }
}
