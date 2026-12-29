package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class SchematicPackTest {

    @Test
    void packsATwoBlockLine() {
        final SchematicPack.Schematic s = SchematicPack
            .pack(List.of(new SchematicPack.Cell(10, 64, 20, 1, 0), new SchematicPack.Cell(11, 64, 20, 1, 2)));
        assertEquals(2, s.width());
        assertEquals(1, s.height());
        assertEquals(1, s.length());
        assertEquals(10, s.weOffX());
        assertEquals(64, s.weOffY());
        assertEquals((byte) 1, s.blocks()[0]);
        assertEquals((byte) 1, s.blocks()[1]);
        assertEquals((byte) 2, s.data()[1]);
    }

    @Test
    void highIdsUseAddBlocks() {
        final SchematicPack.Schematic s = SchematicPack.pack(List.of(new SchematicPack.Cell(0, 0, 0, 300, 0)));
        assertEquals(1, s.addBlocks().length);
        assertEquals((byte) (300 & 0xFF), s.blocks()[0]);
        assertEquals((byte) ((300 >> 8) & 0xF), s.addBlocks()[0]);
    }
}
