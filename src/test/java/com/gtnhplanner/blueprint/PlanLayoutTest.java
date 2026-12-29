package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class PlanLayoutTest {

    @Test
    void keepsAPlacedMachineAndArrangesTheOther() {
        final PlanLayout.Machine placed = machine("a", 0, 0, new Vec3i(100, 64, 200));
        final PlanLayout.Machine free = machine("b", 400, 0, null);
        final PlanLayout.Result r = PlanLayout.arrange(List.of(placed, free), new Blueprint.Origin(100, 64, 200, 0));
        assertEquals(
            2,
            r.machines()
                .size());
        PlanLayout.Placed a = null, b = null;
        for (final PlanLayout.Placed p : r.machines()) {
            if ("a".equals(p.id())) a = p;
            if ("b".equals(p.id())) b = p;
        }
        assertEquals(new Vec3i(0, 0, 0), a.local());
        assertNotEquals(a.local(), b.local());
    }

    @Test
    void footprintsDoNotOverlap() {
        final PlanLayout.Machine left = fat("l", 0, 0);
        final PlanLayout.Machine right = fat("r", 40, 0);
        final PlanLayout.Result r = PlanLayout.arrange(List.of(left, right), Blueprint.Origin.ZERO);
        final Set<Vec3i> cells = new HashSet<>();
        int n = 0;
        for (final PlanLayout.Placed p : r.machines()) {
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                final int[] t = PlanLayout.turn(
                    dx,
                    dz,
                    p.facing()
                        .index());
                final Vec3i c = new Vec3i(
                    p.local()
                        .x() + t[0],
                    p.local()
                        .y(),
                    p.local()
                        .z() + t[1]);
                assertTrue(cells.add(c), "overlap at " + c);
                n++;
            }
        }
        assertEquals(50, n);
    }

    @Test
    void turnMatchesSouthWestNorthEast() {
        assertEquals(1, PlanLayout.turn(1, 0, 1)[1]);
        assertEquals(-1, PlanLayout.turn(1, 0, 2)[0]);
        assertEquals(-1, PlanLayout.turn(1, 0, 3)[1]);
    }

    private static PlanLayout.Machine machine(final String id, final float x, final float y, final Vec3i world) {
        return new PlanLayout.Machine(
            id,
            id,
            x,
            y,
            320,
            140,
            world,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            null,
            0,
            null,
            null,
            List.of(),
            List.of());
    }

    private static PlanLayout.Machine fat(final String id, final float x, final float y) {
        return new PlanLayout.Machine(
            id,
            id,
            x,
            y,
            80,
            80,
            null,
            0,
            0,
            -2,
            0,
            -2,
            2,
            0,
            2,
            null,
            0,
            null,
            null,
            List.of(),
            List.of());
    }
}
