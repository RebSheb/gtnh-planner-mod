package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BlueprintP2pTest {

    @Test
    void pairsInAndOutOnTheSameSubnet() {
        final Blueprint b = BlueprintJson.parse("""
            {
              "origin": { "x": 100, "y": 64, "z": 200, "dimension": 0 },
              "ae2Endpoints": [
                { "id": "a", "role": "p2p_in", "subnetId": "main", "position": { "x": 0, "y": 0, "z": 0 } },
                { "id": "b", "role": "p2p_out", "subnetId": "main", "position": { "x": 5, "y": 0, "z": 0 } },
                { "id": "c", "role": "device", "subnetId": "main", "position": { "x": 9, "y": 0, "z": 0 } }
              ]
            }
            """);
        final var pairs = BlueprintP2p.pairs(b);
        assertEquals(1, pairs.size());
        assertEquals(
            new Vec3i(100, 64, 200),
            pairs.get(0)
                .a());
        assertEquals(
            new Vec3i(105, 64, 200),
            pairs.get(0)
                .b());
        assertEquals(
            "main",
            pairs.get(0)
                .label());
    }
}
