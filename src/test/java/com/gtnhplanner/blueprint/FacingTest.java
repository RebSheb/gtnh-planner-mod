package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FacingTest {

    @Test
    void plannerIndexesMatchWorldLinks() {
        assertEquals(0, Facing.SOUTH.index());
        assertEquals(1, Facing.WEST.index());
        assertEquals(2, Facing.NORTH.index());
        assertEquals(3, Facing.EAST.index());
        assertEquals(Facing.SOUTH, Facing.ofIndex(0));
        assertEquals(Facing.WEST, Facing.ofIndex(1));
        assertEquals(Facing.NORTH, Facing.ofIndex(2));
        assertEquals(Facing.EAST, Facing.ofIndex(3));
        assertEquals(Facing.SOUTH, Facing.ofIndex(4));
    }

    @Test
    void namesRoundTrip() {
        assertEquals(Facing.NORTH, Facing.parse("north"));
        assertEquals(Facing.EAST, Facing.parse("E"));
        assertEquals(Facing.SOUTH, Facing.parse(null));
        assertEquals(Facing.SOUTH, Facing.parse("up"));
    }
}
