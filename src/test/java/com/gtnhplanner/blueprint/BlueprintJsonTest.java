package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BlueprintJsonTest {

    @Test
    void roundTripsCanonicalV1() {
        final String json = """
            {
              "schemaVersion": "1.0",
              "coordinateSpace": "relative",
              "meta": { "name": "Ore line", "description": "test", "gtnhVersion": "2.9.0", "source": "unit" },
              "origin": { "x": 100, "y": 64, "z": 200, "dimension": 0 },
              "facing": "WEST",
              "nodes": [{
                "id": "n1", "label": "IMS", "kind": "multiblock",
                "registryName": "gregtech:gt.blockmachines", "meta": 0,
                "position": { "x": 6, "y": 0, "z": 8 }, "facing": "SOUTH",
                "plannerCardId": "abc"
              }],
              "hatches": [{
                "id": "h1", "nodeId": "n1", "role": "energy_hatch",
                "position": { "x": 6, "y": 0, "z": 6 }, "tier": "EV", "subnetId": "main", "gtMetaId": 41, "label": "EV energy"
              }],
              "blocks": [{ "x": 4, "y": 1, "z": 8, "registryName": "gregtech:gt.blockcasings", "meta": 16, "hatchId": "h1", "placeholder": true, "gtMetaId": 99 }],
              "subnets": [{ "id": "main", "name": "Main", "cableColor": "blue" }],
              "ae2Endpoints": [{
                "id": "e1", "nodeId": "n1", "position": { "x": 6, "y": 1, "z": 6 },
                "subnetId": "main", "cableColor": "blue", "channels": 1, "role": "device"
              }],
              "ae2Edges": [{
                "id": "edge1", "subnetId": "main", "cableColor": "blue", "cableType": "covered",
                "fromEndpointId": "e1", "toEndpointId": "c1",
                "path": [[6, 1, 7]], "channelsUsed": 1, "peakChannels": 1, "capacity": 8, "warnings": [], "note": "ok"
              }],
              "constraints": [{ "kind": "keep_clear", "severity": "info", "message": "aisle", "positions": [[0,0,0]], "subnetId": "main", "source": "ae2_router" }]
            }
            """;
        final Blueprint b = BlueprintJson.parse(json);
        assertEquals("1.0", b.schemaVersion());
        assertEquals(
            "Ore line",
            b.meta()
                .name());
        assertEquals(Facing.WEST, b.facing());
        assertEquals(
            100,
            b.origin()
                .x());
        assertEquals(
            1,
            b.nodes()
                .size());
        assertEquals(
            HatchRole.ENERGY,
            b.hatches()
                .get(0)
                .role());
        assertEquals(
            "gregtech:gt.blockcasings",
            b.blocks()
                .get(0)
                .registryName());
        assertEquals(
            "blue",
            b.ae2Edges()
                .get(0)
                .cableColor());
        assertEquals(
            16,
            b.blocks()
                .get(0)
                .meta());
        assertTrue(
            b.blocks()
                .get(0)
                .placeholder());
        assertEquals(
            "h1",
            b.blocks()
                .get(0)
                .hatchId());
        assertEquals(
            1,
            b.ae2Edges()
                .get(0)
                .peakChannels());
        assertEquals(
            "ae2_router",
            b.constraints()
                .get(0)
                .source());
        final String written = BlueprintJson.write(b);
        assertTrue(written.contains("\"peakChannels\": 1"));
        assertTrue(written.contains("\"energy_hatch\""));
        assertTrue(written.contains("\"placeholder\": true"));
        assertTrue(written.contains("ae2_router"));
        final com.google.gson.JsonArray path = new com.google.gson.JsonParser().parse(written)
            .getAsJsonObject()
            .getAsJsonArray("ae2Edges")
            .get(0)
            .getAsJsonObject()
            .getAsJsonArray("path");
        assertTrue(
            path.get(0)
                .isJsonArray());
        final Blueprint again = BlueprintJson.parse(written);
        assertEquals(
            b.nodes()
                .get(0)
                .id(),
            again.nodes()
                .get(0)
                .id());
        assertEquals(
            b.hatches()
                .get(0)
                .role(),
            again.hatches()
                .get(0)
                .role());
    }

    @Test
    void missingFieldsStayUsable() {
        final Blueprint b = BlueprintJson.parse("{ \"meta\": { \"name\": \"x\" } }");
        assertEquals("1.0", b.schemaVersion());
        assertEquals("relative", b.coordinateSpace());
        assertEquals(Facing.SOUTH, b.facing());
        assertTrue(
            b.nodes()
                .isEmpty());
        assertEquals(
            "x",
            b.meta()
                .name());
    }

    @Test
    void relativeWorldAddsOrigin() {
        final Blueprint b = BlueprintJson.parse("""
            { "origin": { "x": 10, "y": 2, "z": 3, "dimension": 0 },
              "blocks": [{ "x": 1, "y": 0, "z": 0, "registryName": "minecraft:stone" }] }
            """);
        assertEquals(
            new Vec3i(11, 2, 3),
            b.world(
                b.blocks()
                    .get(0)
                    .position()));
    }

    @Test
    void worldSpaceLeavesPositions() {
        final Blueprint b = BlueprintJson.parse("""
            { "coordinateSpace": "world", "origin": { "x": 10, "y": 2, "z": 3, "dimension": 0 },
              "blocks": [{ "x": 1, "y": 0, "z": 0 }] }
            """);
        assertEquals(
            new Vec3i(1, 0, 0),
            b.world(
                b.blocks()
                    .get(0)
                    .position()));
        assertFalse(b.relative());
    }

    @Test
    void acceptsPosArraysAndDimAlias() {
        final Blueprint b = BlueprintJson.parse("""
            { "origin": { "x": 0, "y": 0, "z": 0, "dim": 7 },
              "nodes": [{ "id": "n", "pos": [2, 3, 4], "facing": "east" }] }
            """);
        assertEquals(
            7,
            b.origin()
                .dimension());
        assertEquals(
            new Vec3i(2, 3, 4),
            b.nodes()
                .get(0)
                .position());
        assertEquals(
            Facing.EAST,
            b.nodes()
                .get(0)
                .facing());
    }
}
