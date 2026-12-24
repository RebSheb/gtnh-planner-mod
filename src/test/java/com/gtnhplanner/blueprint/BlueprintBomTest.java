package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class BlueprintBomTest {

    private static Blueprint sample() {
        return BlueprintJson.parse("""
            {
              "origin": { "x": 0, "y": 64, "z": 0, "dimension": 0 },
              "blocks": [
                { "x": 0, "y": 0, "z": 0, "registryName": "gregtech:gt.blockcasings", "meta": 1 },
                { "x": 1, "y": 0, "z": 0, "registryName": "gregtech:gt.blockcasings", "meta": 1 },
                { "x": 2, "y": 0, "z": 0, "registryName": "minecraft:stone", "placeholder": true }
              ],
              "hatches": [
                { "id": "h1", "role": "energy_hatch", "position": { "x": 0, "y": 1, "z": 0 }, "tier": "EV" }
              ],
              "ae2Edges": [{
                "id": "e1", "cableColor": "blue", "cableType": "covered",
                "path": [[0, 2, 0], [1, 2, 0]], "channelsUsed": 3, "capacity": 8
              }]
            }
            """);
    }

    @Test
    void groupsBlocksHatchesAndCablesWithoutDiff() {
        final BlueprintBom.Report r = BlueprintBom.of(sample(), BlueprintDiff.none());
        final BlueprintBom.Line casing = line(r.craft(), "gregtech:gt.blockcasings:1");
        assertEquals(2, casing.needed());
        assertEquals(2, casing.remaining());
        final BlueprintBom.Line hatch = line(r.craft(), "energy_hatch EV");
        assertEquals(1, hatch.needed());
        assertEquals("hatch", hatch.group());
        final BlueprintBom.Line cable = line(r.craft(), "ae2 covered blue");
        assertEquals(2, cable.needed());
        assertEquals("ae2", cable.group());
        assertEquals(
            1,
            r.placeholders()
                .size());
        assertEquals(
            "minecraft:stone",
            r.placeholders()
                .get(0)
                .name());
        assertTrue(
            r.placeholders()
                .get(0)
                .placeholder());
        assertEquals(0, r.matchedSubtracted());
    }

    @Test
    void subtractsMatchedAndKeepsPlaceholdersSeparate() {
        final BlueprintDiff diff = BlueprintDiff.parse("""
            {
              "matched": [
                { "x": 0, "y": 64, "z": 0 },
                { "x": 2, "y": 64, "z": 0 }
              ]
            }
            """);
        final BlueprintBom.Report r = BlueprintBom.of(sample(), diff);
        final BlueprintBom.Line casing = line(r.craft(), "gregtech:gt.blockcasings:1");
        assertEquals(2, casing.needed());
        assertEquals(1, casing.remaining());
        assertEquals(
            1,
            r.placeholders()
                .get(0)
                .needed());
        assertEquals(
            0,
            r.placeholders()
                .get(0)
                .remaining());
        assertTrue(r.matchedSubtracted() >= 2);
        for (final BlueprintBom.Line line : r.craft()) {
            assertFalsePlaceholder(line);
        }
    }

    private static void assertFalsePlaceholder(final BlueprintBom.Line line) {
        assertTrue(!line.placeholder());
    }

    private static BlueprintBom.Line line(final List<BlueprintBom.Line> lines, final String name) {
        return lines.stream()
            .filter(l -> name.equals(l.name()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("missing " + name + " in " + lines));
    }
}
