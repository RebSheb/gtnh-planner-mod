package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class BlueprintExportSafetyTest {

    @Test
    void exportRoundTripsRequiredV1Keys() {
        final Blueprint b = BlueprintJson.parse("""
            {
              "schemaVersion": "1.0",
              "coordinateSpace": "relative",
              "meta": { "name": "export-safe" },
              "origin": { "x": 1, "y": 64, "z": 2, "dimension": 0 },
              "facing": "SOUTH",
              "nodes": [],
              "hatches": [],
              "blocks": [{ "x": 0, "y": 0, "z": 0, "registryName": "minecraft:stone" }]
            }
            """);
        final JsonObject o = new JsonParser().parse(BlueprintJson.write(b))
            .getAsJsonObject();
        assertEquals(
            "1.0",
            o.get("schemaVersion")
                .getAsString());
        assertEquals(
            "relative",
            o.get("coordinateSpace")
                .getAsString());
        assertTrue(o.has("origin"));
        assertEquals(
            0,
            o.getAsJsonObject("origin")
                .get("dimension")
                .getAsInt());
        assertEquals(
            "SOUTH",
            o.get("facing")
                .getAsString());
        assertTrue(
            o.getAsJsonArray("blocks")
                .get(0)
                .getAsJsonObject()
                .has("x"));
        final Blueprint again = BlueprintJson.parse(o.toString());
        assertEquals(
            b.blocks()
                .get(0)
                .registryName(),
            again.blocks()
                .get(0)
                .registryName());
    }

    @Test
    void resolveNeverLeavesTheBlueprintsFolder(@TempDir final Path dir) {
        assertNull(BlueprintNames.resolve(dir, "../outside.json"));
        assertNull(BlueprintNames.resolve(dir, "..\\secret"));
        assertNull(BlueprintNames.resolve(dir, "/tmp/x.json"));
        assertNull(BlueprintNames.resolve(dir, "a/b.json"));
        final Path inside = BlueprintNames.resolve(dir, "safe-name");
        assertNotNull(inside);
        assertTrue(
            inside.toAbsolutePath()
                .normalize()
                .startsWith(
                    dir.toAbsolutePath()
                        .normalize()));
        assertEquals(
            "safe-name.json",
            inside.getFileName()
                .toString());
        assertFalse(
            BlueprintNames.diffFile(dir, "safe-name")
                .getFileName()
                .toString()
                .contains(".."));
    }
}
