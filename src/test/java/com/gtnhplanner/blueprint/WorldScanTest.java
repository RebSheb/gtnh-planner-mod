package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class WorldScanTest {

    @Test
    void skipsUnloadedAndDoesNotProbeThem() {
        final Set<Vec3i> planned = Set.of(new Vec3i(0, 1, 0));
        final WorldScan.Bounds bounds = new WorldScan.Bounds(0, 1, 0, 2, 1, 0);
        final Set<Vec3i> probed = new HashSet<>();
        final WorldScan.Report r = WorldScan.scan(bounds, planned, 65_536, new WorldScan.Probe() {

            @Override
            public boolean loaded(final int x, final int y, final int z) {
                return x != 1;
            }

            @Override
            public boolean occupied(final int x, final int y, final int z) {
                probed.add(new Vec3i(x, y, z));
                return x == 2;
            }
        });
        assertFalse(probed.contains(new Vec3i(1, 1, 0)));
        assertFalse(probed.contains(new Vec3i(0, 1, 0)));
        assertTrue(
            r.blocked()
                .contains(new Vec3i(2, 1, 0)));
        assertTrue(
            r.blocked()
                .contains(new Vec3i(0, 1, 0)));
        assertEquals(1, r.skippedUnloaded());
        assertEquals(1, r.scanned());
        assertFalse(r.truncated());
        assertTrue(
            r.chat()
                .contains("unloaded skipped"));
    }

    @Test
    void truncatesAtCapAndReports() {
        final WorldScan.Bounds bounds = new WorldScan.Bounds(0, 0, 0, 9, 0, 9);
        assertEquals(100, bounds.volume());
        final WorldScan.Report r = WorldScan.scan(bounds, Set.of(), 8, new WorldScan.Probe() {

            @Override
            public boolean loaded(final int x, final int y, final int z) {
                return true;
            }

            @Override
            public boolean occupied(final int x, final int y, final int z) {
                return false;
            }
        });
        assertEquals(8, r.scanned());
        assertTrue(r.truncated());
        assertTrue(
            r.chat()
                .contains("truncated at 8"));
    }

    @Test
    void volumeOfPaddedCells() {
        final WorldScan.Bounds b = WorldScan.of(Set.of(new Vec3i(10, 64, 10)), 1, 2, 0, 255);
        assertEquals(9, (b.maxX() - b.minX() + 1) * (b.maxZ() - b.minZ() + 1));
        assertEquals(62, b.minY());
        assertEquals(66, b.maxY());
    }
}
