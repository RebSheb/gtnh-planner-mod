package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class BlueprintsTest {

    @Test
    void replacingAHatchKeepsTheRest() {
        final Blueprint.Hatch a = new Blueprint.Hatch(
            "h1",
            "n1",
            HatchRole.ITEM_IN,
            new Vec3i(0, 0, 0),
            null,
            null,
            0,
            null,
            null,
            null,
            null,
            null,
            null);
        final Blueprint.Hatch b = new Blueprint.Hatch(
            "h1",
            "n1",
            HatchRole.ME_ITEM_IN,
            new Vec3i(0, 0, 0),
            null,
            "appliedenergistics2:tile.BlockInterface",
            0,
            null,
            "EV",
            0,
            "ores",
            "main",
            "ME bus");
        final Blueprint start = new Blueprint(
            Blueprint.SCHEMA,
            Blueprint.RELATIVE,
            Blueprint.Meta.empty(),
            Blueprint.Origin.ZERO,
            Facing.SOUTH,
            List.of(),
            List.of(a),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of());
        final Blueprint next = Blueprints.withHatch(start, "h1", b);
        assertEquals(
            HatchRole.ME_ITEM_IN,
            next.hatches()
                .get(0)
                .role());
        assertEquals(
            "ores",
            next.hatches()
                .get(0)
                .filter());
        assertEquals(
            "main",
            next.hatches()
                .get(0)
                .subnetId());
    }

    @Test
    void routingFillsEdges() {
        final Blueprint.Ae2Endpoint device = new Blueprint.Ae2Endpoint(
            "d",
            null,
            null,
            new Vec3i(0, 0, 0),
            "main",
            "blue",
            1,
            "device",
            null,
            null);
        final Blueprint.Ae2Endpoint hub = new Blueprint.Ae2Endpoint(
            "c",
            null,
            null,
            new Vec3i(3, 0, 0),
            "main",
            "blue",
            0,
            "controller",
            null,
            null);
        final Blueprint start = new Blueprint(
            Blueprint.SCHEMA,
            Blueprint.RELATIVE,
            Blueprint.Meta.empty(),
            Blueprint.Origin.ZERO,
            Facing.SOUTH,
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(device, hub),
            List.of(),
            List.of());
        final Blueprint routed = Blueprints.routed(start, Set.of());
        assertEquals(
            1,
            routed.ae2Edges()
                .size());
        assertEquals(
            "d",
            routed.ae2Edges()
                .get(0)
                .fromEndpointId());
    }
}
