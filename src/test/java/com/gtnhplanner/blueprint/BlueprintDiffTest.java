package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BlueprintDiffTest {

    @Test
    void missingSidecarIsEmpty() {
        assertTrue(
            BlueprintDiff.parse(null)
                .empty());
        assertTrue(
            BlueprintDiff.parse("{}")
                .empty());
        assertNull(
            BlueprintDiff.none()
                .tint(new Vec3i(0, 0, 0)));
    }

    @Test
    void wrongBeatsMatched() {
        final BlueprintDiff d = BlueprintDiff.parse("""
            {
              "matched": [{ "x": 1, "y": 2, "z": 3 }],
              "missing": [[4, 5, 6]],
              "wrong": [{ "x": 1, "y": 2, "z": 3 }],
              "extraObstacles": [{ "x": 7, "y": 8, "z": 9 }]
            }
            """);
        assertEquals(DiffTint.WRONG, d.tint(new Vec3i(1, 2, 3)));
        assertEquals(DiffTint.MISSING, d.tint(new Vec3i(4, 5, 6)));
        assertEquals(DiffTint.OBSTACLE, d.tint(new Vec3i(7, 8, 9)));
        assertEquals(0xFFB300, DiffTint.WRONG.rgb());
        assertEquals(0x4DD0E1, DiffTint.MISSING.rgb());
        assertEquals(0xE53935, DiffTint.OBSTACLE.rgb());
        assertTrue(DiffTint.MATCHED.hideable());
        assertFalse(DiffTint.PLACEHOLDER.hideable());
        assertTrue(DiffTint.PLACEHOLDER.dashed());
        assertFalse(DiffTint.UNLOADED.dashed());
    }

    @Test
    void placeholdersAreNotAMismatchTint() {
        final BlueprintDiff d = BlueprintDiff.parse("""
            {
              "matched": [{ "x": 1, "y": 0, "z": 0 }],
              "placeholders": [{ "x": 2, "y": 0, "z": 0 }, [3, 0, 0]],
              "unloaded": [{ "x": 4, "y": 0, "z": 0 }],
              "missing": [{ "x": 5, "y": 0, "z": 0 }]
            }
            """);
        assertEquals(DiffTint.PLACEHOLDER, d.tint(new Vec3i(2, 0, 0)));
        assertEquals(DiffTint.PLACEHOLDER, d.tint(new Vec3i(3, 0, 0)));
        assertEquals(DiffTint.UNLOADED, d.tint(new Vec3i(4, 0, 0)));
        assertEquals(DiffTint.MISSING, d.tint(new Vec3i(5, 0, 0)));
        assertEquals(0x9E9E9E, DiffTint.PLACEHOLDER.rgb());
        assertEquals(0x7E57C2, DiffTint.UNLOADED.rgb());
        assertFalse(DiffTint.PLACEHOLDER.rgb() == DiffTint.WRONG.rgb());
        assertFalse(DiffTint.PLACEHOLDER.rgb() == DiffTint.OBSTACLE.rgb());
        assertFalse(DiffTint.UNLOADED.rgb() == DiffTint.MISSING.rgb());
    }

    @Test
    void missingBeatsPlaceholderOnSameCell() {
        final BlueprintDiff d = BlueprintDiff.parse("""
            {
              "placeholders": [{ "x": 1, "y": 0, "z": 0 }],
              "unloaded": [{ "x": 1, "y": 0, "z": 0 }],
              "missing": [{ "x": 1, "y": 0, "z": 0 }]
            }
            """);
        assertEquals(DiffTint.MISSING, d.tint(new Vec3i(1, 0, 0)));
    }

    @Test
    void unknownLiveFieldsAreIgnored() {
        final BlueprintDiff d = BlueprintDiff.parse("""
            {
              "schemaVersion": "1.0",
              "matched": [{ "x": 1, "y": 2, "z": 3, "registryName": "minecraft:stone", "tileNbt": { "id": "x" } }],
              "missing": [{ "x": 4, "y": 5, "z": 6, "reason": "not_placed" }],
              "generatedAt": "2026-12-24T00:00:00Z",
              "extra": { "foo": true },
              "summary": { "matched": 1, "missing": 1 },
              "syntheticFixture": true,
              "ae2LiveChannelsNote": "planned channels only"
            }
            """);
        assertEquals(DiffTint.MATCHED, d.tint(new Vec3i(1, 2, 3)));
        assertEquals(DiffTint.MISSING, d.tint(new Vec3i(4, 5, 6)));
        assertTrue(d.syntheticFixture());
        assertEquals("planned channels only", d.ae2LiveChannelsNote());
        assertTrue(
            d.summary()
                .contains("matched"));
    }

    @Test
    void malformedOptionalFieldsDoNotFail() {
        final BlueprintDiff d = BlueprintDiff.parse("""
            {
              "placeholders": "nope",
              "unloaded": null,
              "summary": 12,
              "syntheticFixture": "yes",
              "ae2LiveChannelsNote": { "note": "x" },
              "matched": [{ "x": 0, "y": 1, "z": 2 }]
            }
            """);
        assertEquals(DiffTint.MATCHED, d.tint(new Vec3i(0, 1, 2)));
        assertTrue(
            d.placeholders()
                .isEmpty());
        assertTrue(
            d.unloaded()
                .isEmpty());
        assertEquals("12", d.summary());
        assertFalse(d.syntheticFixture());
        assertTrue(
            d.ae2LiveChannelsNote()
                .contains("note"));
    }

    @Test
    void httpOkFalseIsEmpty() {
        assertTrue(
            BlueprintDiff.parse("{\"ok\":false,\"error\":\"blueprint not found\"}")
                .empty());
    }

    @Test
    void httpOkTrueUnwrapsData() {
        final BlueprintDiff d = BlueprintDiff.parse(
            """
                {
                  "ok": true,
                  "data": {
                    "coordinateSpace": "relative",
                    "coordinateNote": "world coordinates are used as stored",
                    "matched": [{ "x": 11, "y": 64, "z": 0, "registryName": "minecraft:stone", "actualRegistryName": "minecraft:stone" }]
                  }
                }
                """);
        assertFalse(d.relative());
        assertEquals(
            new Vec3i(11, 64, 0),
            d.matched()
                .get(0));
        assertEquals(
            "minecraft:stone",
            d.matchedHits()
                .get(0)
                .expected()
                .registryName());
        assertEquals(
            "minecraft:stone",
            d.matchedHits()
                .get(0)
                .found()
                .registryName());
    }

    @Test
    void legacyRelativeSidecarStillShiftsByOrigin() {
        final Blueprint b = BlueprintJson.parse("{ \"origin\": { \"x\": 0, \"y\": 64, \"z\": 0, \"dimension\": 0 } }");
        final BlueprintDiff d = BlueprintDiff.parse("""
            { "coordinateSpace": "relative", "matched": [{ "x": 11, "y": 0, "z": 0 }] }
            """);
        assertTrue(d.relative());
        assertEquals(
            new Vec3i(11, 0, 0),
            d.matched()
                .get(0));
        assertEquals(
            new Vec3i(11, 64, 0),
            d.worldOf(
                d.matched()
                    .get(0),
                b));
    }

    @Test
    void rowCoordinateSpaceWinsOverBlueprintCoordinateSpace() {
        final BlueprintDiff world = BlueprintDiff.parse("""
            { "coordinateSpace": "relative", "rowCoordinateSpace": "world", "matched": [{ "x": 11, "y": 64, "z": 0 }] }
            """);
        assertFalse(world.relative());
        final BlueprintDiff rel = BlueprintDiff.parse("""
            { "coordinateSpace": "world", "rowCoordinateSpace": "relative", "matched": [{ "x": 11, "y": 0, "z": 0 }] }
            """);
        assertTrue(rel.relative());
    }
}
