package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class LiveDiffTest {

    @Test
    void classifiesMatchedMissingWrongUnloadedAndPlaceholder() {
        final List<LiveDiff.Planned> planned = List.of(
            new LiveDiff.Planned(new Vec3i(0, 64, 0), "minecraft:stone", 0, false),
            new LiveDiff.Planned(new Vec3i(1, 64, 0), "minecraft:stone", 0, false),
            new LiveDiff.Planned(new Vec3i(2, 64, 0), "minecraft:stone", 0, false),
            new LiveDiff.Planned(new Vec3i(3, 64, 0), "minecraft:stone", 0, false),
            new LiveDiff.Planned(new Vec3i(4, 64, 0), "mystery:pipe", 0, true));
        final BlueprintDiff d = LiveDiff.compare(planned, (x, y, z) -> {
            if (x == 0) return LiveDiff.Seen.block("minecraft:stone", 0);
            if (x == 1) return LiveDiff.Seen.empty();
            if (x == 2) return LiveDiff.Seen.block("minecraft:dirt", 0);
            if (x == 3) return LiveDiff.Seen.unloaded();
            return LiveDiff.Seen.empty();
        });
        assertEquals(
            1,
            d.matched()
                .size());
        assertEquals(
            1,
            d.missing()
                .size());
        assertEquals(
            1,
            d.wrong()
                .size());
        assertEquals(
            1,
            d.unloaded()
                .size());
        assertEquals(
            1,
            d.placeholders()
                .size());
        assertTrue(
            d.extraObstacles()
                .isEmpty());
        assertEquals(Blueprint.WORLD, d.coordinateSpace());
    }

    @Test
    void bomSubtractsLiveMatches() {
        final Blueprint b = new Blueprint(
            Blueprint.SCHEMA,
            Blueprint.RELATIVE,
            Blueprint.Meta.empty(),
            new Blueprint.Origin(0, 64, 0, 0),
            Facing.SOUTH,
            List.of(),
            List.of(),
            List.of(
                new Blueprint.Block(
                    0,
                    0,
                    0,
                    "minecraft:stone",
                    0,
                    "casing",
                    null,
                    null,
                    null,
                    null,
                    null,
                    false,
                    false),
                new Blueprint.Block(
                    1,
                    0,
                    0,
                    "minecraft:stone",
                    0,
                    "casing",
                    null,
                    null,
                    null,
                    null,
                    null,
                    false,
                    false)),
            List.of(),
            List.of(),
            List.of(),
            List.of());
        final BlueprintDiff d = LiveDiff.compare(
            LiveDiff.cellsOf(b),
            (x, y, z) -> x == 0 && y == 64 ? LiveDiff.Seen.block("minecraft:stone", 0) : LiveDiff.Seen.empty());
        final BlueprintBom.Report report = BlueprintBom.of(b, d);
        assertEquals(
            2,
            report.craft()
                .get(0)
                .needed());
        assertEquals(
            1,
            report.craft()
                .get(0)
                .remaining());
        assertEquals(1, report.matchedSubtracted());
    }
}
