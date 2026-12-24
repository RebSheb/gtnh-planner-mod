package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    }

    @Test
    void unknownLiveFieldsAreIgnored() {
        final BlueprintDiff d = BlueprintDiff.parse("""
            {
              "schemaVersion": "1.0",
              "matched": [{ "x": 1, "y": 2, "z": 3, "registryName": "minecraft:stone", "tileNbt": { "id": "x" } }],
              "missing": [{ "x": 4, "y": 5, "z": 6, "reason": "not_placed" }],
              "generatedAt": "2026-12-24T00:00:00Z",
              "extra": { "foo": true }
            }
            """);
        assertEquals(DiffTint.MATCHED, d.tint(new Vec3i(1, 2, 3)));
        assertEquals(DiffTint.MISSING, d.tint(new Vec3i(4, 5, 6)));
    }
}
