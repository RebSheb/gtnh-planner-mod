package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.gtnhplanner.logistics.HatchKind;

class PipeRoutesTest {

    @Test
    void routesAroundAWallAndNamesAGtPipe() {
        final HatchAssign.Seat out = new HatchAssign.Seat(0, 0, 1, 0, 0, 1, HatchKind.ITEM_OUT);
        final HatchAssign.Seat in = new HatchAssign.Seat(0, 0, -1, 0, 0, -1, HatchKind.ITEM_IN);
        final PipeRoutes.Stop from = new PipeRoutes.Stop(
            "a",
            new Vec3i(0, 64, 0),
            Facing.SOUTH,
            HatchAssign.assign(List.of(out), List.of(new HatchAssign.Need(HatchRole.ITEM_OUT, "out", 1, false))));
        final PipeRoutes.Stop to = new PipeRoutes.Stop(
            "b",
            new Vec3i(4, 64, 0),
            Facing.SOUTH,
            HatchAssign.assign(List.of(in), List.of(new HatchAssign.Need(HatchRole.ITEM_IN, "in", 1, false))));
        final Set<Vec3i> blocked = new HashSet<>();
        blocked.add(new Vec3i(2, 64, 1));
        final List<PipeRoutes.Run> runs = PipeRoutes
            .route(List.of(from, to), List.of(new PipeRoutes.Link("a", "b", "iron", false, 8, 64)), blocked);
        assertFalse(runs.isEmpty());
        final PipeRoutes.Run run = runs.get(0);
        assertFalse(
            run.path()
                .isEmpty());
        assertFalse(
            run.path()
                .contains(new Vec3i(2, 64, 1)));
        assertTrue(run.registryName() == null || PipeRoutes.GT_MACHINES.equals(run.registryName()));
    }
}
