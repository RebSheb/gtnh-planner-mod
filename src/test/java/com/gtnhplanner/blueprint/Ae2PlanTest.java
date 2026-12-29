package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class Ae2PlanTest {

    @Test
    void noMeHatchesMeansNoEndpoints() {
        final Blueprint.Hatch bus = new Blueprint.Hatch(
            "h",
            "n",
            HatchRole.ITEM_IN,
            new Vec3i(1, 0, 0),
            null,
            null,
            0,
            null,
            null,
            null,
            null,
            null,
            null);
        assertTrue(
            Ae2Plan.endpoints(List.of(bus), new Vec3i(0, 2, 0))
                .isEmpty());
    }

    @Test
    void meHatchesGetAControllerHub() {
        final Blueprint.Hatch me = new Blueprint.Hatch(
            "h",
            "n",
            HatchRole.ME_ITEM_IN,
            new Vec3i(1, 0, 0),
            null,
            null,
            0,
            null,
            null,
            null,
            null,
            "main",
            null);
        final List<Blueprint.Ae2Endpoint> ends = Ae2Plan.endpoints(List.of(me), new Vec3i(0, 3, 0));
        assertEquals(2, ends.size());
        assertEquals(
            "controller",
            ends.get(0)
                .role());
        assertEquals(
            "device",
            ends.get(1)
                .role());
        assertEquals(
            "h",
            ends.get(1)
                .hatchId());
    }

    @Test
    void hubSitsAboveOccupiedCells() {
        final Vec3i device = new Vec3i(2, 64, 2);
        final Set<Vec3i> occ = Set.of(new Vec3i(2, 66, 2));
        final Vec3i hub = Ae2Plan.hub(List.of(device), occ, new Vec3i(0, 0, 0));
        assertEquals(2, hub.x());
        assertEquals(2, hub.z());
        assertTrue(hub.y() > 64);
        assertTrue(!occ.contains(hub) || hub.y() >= 67);
    }
}
