package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.gtnhplanner.blueprint.Blueprint.Ae2Edge;
import com.gtnhplanner.blueprint.Blueprint.Block;
import com.gtnhplanner.blueprint.Blueprint.Hatch;
import com.gtnhplanner.blueprint.ae2.Ae2CableType;
import com.gtnhplanner.blueprint.ae2.Ae2Color;
import com.gtnhplanner.blueprint.ae2.Ae2Edges;

class BlueprintFixtureTest {

    @Test
    void oreProcParsesLosslessly() {
        final Blueprint b = load("ore_proc_sample.blueprint.json");
        assertEquals("1.0", b.schemaVersion());
        assertEquals(Blueprint.RELATIVE, b.coordinateSpace());
        assertEquals(
            977,
            b.blocks()
                .size());
        assertEquals(
            12,
            b.nodes()
                .size());
        assertEquals(
            43,
            b.hatches()
                .size());
        assertEquals(
            2,
            b.subnets()
                .size());
        assertEquals(
            28,
            b.ae2Endpoints()
                .size());
        assertEquals(
            20,
            b.ae2Edges()
                .size());
        assertEquals(48, placeholders(b));
        assertEquals(
            0,
            b.origin()
                .x());
        assertEquals(
            64,
            b.origin()
                .y());
        assertEquals(
            0,
            b.origin()
                .z());
        assertEquals(31, count(b, "gregtech:gt.blockframes", 305));
        assertEquals(20, count(b, "gregtech:gt.blockframes", 348));
        assertEquals(20, count(b, "gregtech:gt.blockframes", 372));
        assertEquals(0, count(b, "gregtech:gt.blockframes", 0));
        assertTrue(countName(b, "miscutils:blockFrameGtWatertightSteel") > 0);
        assertTrue(countName(b, "miscutils:blockFrameGtEglinSteel") > 0);
        assertTrue(countName(b, "miscutils:blockFrameGtPotin") > 0);
        assertEquals(1, countName(b, "appliedenergistics2:tile.BlockDrive"));
        assertEquals(16, countName(b, "gregtech:gt.blockcasings5"));
        assertEquals(6, countName(b, "gregtech:gt.blockcasings.cyclotron_coils"));
        final Block first = b.blocks()
            .get(0);
        assertEquals(new Vec3i(first.x(), 64 + first.y(), first.z()), b.world(first.position()));
        for (final Block block : b.blocks()) {
            final Vec3i world = b.world(block.position());
            assertEquals(
                block.x() + b.origin()
                    .x(),
                world.x());
            assertEquals(
                block.y() + b.origin()
                    .y(),
                world.y());
            assertEquals(
                block.z() + b.origin()
                    .z(),
                world.z());
        }
        final Blueprint again = BlueprintJson.parse(BlueprintJson.write(b));
        assertEquals(
            977,
            again.blocks()
                .size());
        assertEquals(
            12,
            again.nodes()
                .size());
        assertEquals(
            43,
            again.hatches()
                .size());
        assertEquals(31, count(again, "gregtech:gt.blockframes", 305));
        assertEquals(20, count(again, "gregtech:gt.blockframes", 348));
        assertEquals(20, count(again, "gregtech:gt.blockframes", 372));
        assertEquals(48, placeholders(again));
    }

    @Test
    void vacuumNukeParsesLosslessly() {
        final Blueprint b = load("vacuum_nuke_sample.blueprint.json");
        assertEquals(
            35,
            b.blocks()
                .size());
        assertEquals(
            4,
            b.nodes()
                .size());
        assertEquals(
            4,
            b.hatches()
                .size());
        assertEquals(
            1,
            b.subnets()
                .size());
        assertEquals(
            2,
            b.ae2Endpoints()
                .size());
        assertEquals(
            1,
            b.ae2Edges()
                .size());
        assertEquals(2, placeholders(b));
        assertEquals(21, count(b, "gregtech:gt.blockcasings2", 1));
        assertEquals(1, count(b, "IC2:blockGenerator", 5));
        assertEquals(6, count(b, "IC2:blockReactorChamber", 0));
        assertEquals(0, count(b, "ic2:blockGenerator", 5));
        assertEquals(0, count(b, "IC2:blockGenerator", 0));
        final Block first = b.blocks()
            .get(0);
        assertEquals(new Vec3i(first.x(), 64 + first.y(), first.z()), b.world(first.position()));
        final Blueprint again = BlueprintJson.parse(BlueprintJson.write(b));
        assertEquals(
            35,
            again.blocks()
                .size());
        assertEquals(2, placeholders(again));
        assertEquals(21, count(again, "gregtech:gt.blockcasings2", 1));
        assertEquals(1, count(again, "IC2:blockGenerator", 5));
        assertEquals(6, count(again, "IC2:blockReactorChamber", 0));
        assertEquals(0, count(again, "ic2:blockReactorChamber", 0));
    }

    @Test
    void oreProcDiffIsWorldRowsNotDoubleOffset() {
        final Blueprint ore = load("ore_proc_sample.blueprint.json");
        final String raw = read("ore_proc_sample.diff.mock.json");
        final BlueprintDiff d = BlueprintDiff.parse(raw);
        assertFalse(d.relative(), "agentbridge rows are already world; coordinateSpace is the blueprint's");
        assertEquals(
            40,
            d.matched()
                .size());
        assertEquals(
            12,
            d.missing()
                .size());
        assertEquals(
            6,
            d.wrong()
                .size());
        assertEquals(
            6,
            d.placeholders()
                .size());
        assertEquals(
            4,
            d.unloaded()
                .size());
        assertEquals(
            2,
            d.extraObstacles()
                .size());
        assertTrue(d.syntheticFixture());
        final BlueprintDiff.Hit matched = d.matchedHits()
            .get(0);
        assertEquals(new Vec3i(11, 64, 0), matched.position());
        assertEquals(new Vec3i(11, 64, 0), d.worldOf(matched.position(), ore));
        assertNotEquals(new Vec3i(11, 128, 0), d.worldOf(matched.position(), ore));
        assertNotNull(matched.expected());
        assertNotNull(matched.found());
        assertEquals(
            "gtplusplus:blockcasings.2",
            matched.expected()
                .registryName());
        assertEquals(
            4,
            matched.expected()
                .meta());
        assertEquals(
            "gtplusplus:blockcasings.2",
            matched.found()
                .registryName());
        assertEquals(
            4,
            matched.found()
                .meta());
        final BlueprintDiff.Hit missing = d.missingHits()
            .get(0);
        assertEquals(new Vec3i(12, 64, 5), missing.position());
        assertNotNull(missing.expected());
        assertNull(missing.found());
        final BlueprintDiff.Hit wrong = d.wrongHits()
            .get(0);
        assertEquals(
            "miscutils:blockcasings",
            wrong.expected()
                .registryName());
        assertEquals(
            "minecraft:stone",
            wrong.found()
                .registryName());
        assertEquals(DiffTint.WRONG, d.tint(wrong.position()));
        int labelled = 0;
        for (final BlueprintDiff.Hit h : d.placeholderHits()) {
            assertEquals(DiffTint.PLACEHOLDER, d.tint(h.position()));
            assertEquals(
                64,
                h.position()
                    .y());
            assertNotNull(h.label());
            assertFalse(
                h.label()
                    .isBlank());
            labelled++;
        }
        assertEquals(6, labelled);
        assertEquals(
            DiffTint.UNLOADED,
            d.tint(
                d.unloadedHits()
                    .get(0)
                    .position()));
        assertEquals(
            DiffTint.OBSTACLE,
            d.tint(
                d.extraObstacleHits()
                    .get(0)
                    .position()));
        assertEquals(
            "minecraft:stone",
            d.extraObstacleHits()
                .get(0)
                .expected()
                .registryName());

        final BlueprintBom.Report withDiff = BlueprintBom.of(ore, d);
        assertEquals(40, withDiff.matchedSubtracted());

        final BlueprintDiff wrapped = BlueprintDiff.parse("{\"ok\":true,\"data\":" + raw + "}");
        assertEquals(d.matched(), wrapped.matched());
        assertEquals(d.wrong(), wrapped.wrong());
        assertFalse(wrapped.relative());
        assertEquals(
            new Vec3i(11, 64, 0),
            wrapped.worldOf(
                wrapped.matched()
                    .get(0),
                ore));
        assertEquals(
            "gtplusplus:blockcasings.2",
            wrapped.matchedHits()
                .get(0)
                .found()
                .registryName());
    }

    @Test
    void bomSeparatesPlaceholdersAndKeepsFrameMetasDistinct() {
        final Blueprint ore = load("ore_proc_sample.blueprint.json");
        final BlueprintBom.Report oreBom = BlueprintBom.of(ore, BlueprintDiff.none());
        assertEquals(48, sum(oreBom.placeholders()));
        assertEquals(929, sum(oreBom.craft()) - hatchAndAe2(oreBom));
        assertEquals(31, needed(oreBom, "gregtech:gt.blockframes:305"));
        assertEquals(20, needed(oreBom, "gregtech:gt.blockframes:348"));
        assertEquals(20, needed(oreBom, "gregtech:gt.blockframes:372"));
        assertNull(line(oreBom, "gregtech:gt.blockframes"));
        for (final BlueprintBom.Line line : oreBom.placeholders()) assertTrue(line.placeholder());
        for (final BlueprintBom.Line line : oreBom.craft()) assertFalse(line.placeholder());

        final BlueprintDiff diff = BlueprintDiff.parse(read("ore_proc_sample.diff.mock.json"));
        final BlueprintBom.Report withDiff = BlueprintBom.of(ore, diff);
        assertEquals(40, withDiff.matchedSubtracted());
        assertEquals(48, sum(withDiff.placeholders()));
        assertTrue(
            needed(withDiff, "gtplusplus:blockcasings.2:4") > remaining(withDiff, "gtplusplus:blockcasings.2:4"));

        final Blueprint nuke = load("vacuum_nuke_sample.blueprint.json");
        final BlueprintBom.Report nukeBom = BlueprintBom.of(nuke, BlueprintDiff.none());
        assertEquals(2, sum(nukeBom.placeholders()));
        assertEquals(21, needed(nukeBom, "gregtech:gt.blockcasings2:1"));
        assertEquals(1, needed(nukeBom, "IC2:blockGenerator:5"));
        assertEquals(6, needed(nukeBom, "IC2:blockReactorChamber"));
        assertNull(line(nukeBom, "gregtech:gt.blockcasings2"));
    }

    @Test
    void sliceFiltersOreAndVacuumLayers() {
        final Blueprint ore = load("ore_proc_sample.blueprint.json");
        int oreShown = 0;
        for (int localY = 0; localY <= 7; localY++) {
            final int worldY = 64 + localY;
            int blocks = 0, hatches = 0;
            for (final Block b : ore.blocks()) {
                if (BlueprintSlice.shows(
                    worldY,
                    ore.world(b.position())
                        .y()))
                    blocks++;
            }
            for (final Hatch h : ore.hatches()) {
                if (BlueprintSlice.shows(
                    worldY,
                    ore.world(h.position())
                        .y()))
                    hatches++;
            }
            assertTrue(blocks > 0, "ore layer " + localY);
            oreShown += blocks;
            assertEquals(localY == 0 ? 23 : localY == 1 ? 15 : localY == 2 ? 3 : localY == 4 ? 2 : 0, hatches);
        }
        assertEquals(977, oreShown);
        assertFalse(BlueprintSlice.shows(64, 65));

        final Blueprint nuke = load("vacuum_nuke_sample.blueprint.json");
        int nukeShown = 0;
        for (int localY = 0; localY <= 2; localY++) {
            final int worldY = 64 + localY;
            int blocks = 0;
            for (final Block b : nuke.blocks()) {
                if (BlueprintSlice.shows(
                    worldY,
                    nuke.world(b.position())
                        .y()))
                    blocks++;
            }
            assertTrue(blocks > 0, "nuke layer " + localY);
            nukeShown += blocks;
        }
        assertEquals(35, nukeShown);
    }

    @Test
    void routeScanSkipsUnloadedAndCapsObstacles() {
        final Blueprint ore = load("ore_proc_sample.blueprint.json");
        final Set<Vec3i> planned = new HashSet<>();
        for (final Block b : ore.blocks()) planned.add(ore.world(b.position()));
        final WorldScan.Bounds bounds = WorldScan.of(planned, 2, 1, 0, 255);
        final Set<Vec3i> probed = new HashSet<>();
        final WorldScan.Report report = WorldScan.scan(bounds, planned, WorldScan.DEFAULT_CAP, new WorldScan.Probe() {

            @Override
            public boolean loaded(final int x, final int y, final int z) {
                return x < 24;
            }

            @Override
            public boolean occupied(final int x, final int y, final int z) {
                probed.add(new Vec3i(x, y, z));
                return z >= 18;
            }
        });
        assertTrue(report.skippedUnloaded() > 0);
        assertFalse(report.truncated());
        for (final Vec3i p : probed) {
            assertTrue(p.x() < 24);
            assertFalse(planned.contains(p));
        }
        assertTrue(
            report.blocked()
                .size() > planned.size());
        final Blueprint routed = Blueprints.routed(ore, report.blocked());
        assertNotNull(routed.ae2Edges());
        for (final Ae2Edge edge : routed.ae2Edges()) {
            assertNotNull(edge.path());
            assertNotNull(edge.warnings());
            Ae2Edges.badgeExtra(edge);
        }
    }

    @Test
    void oreAe2EdgesRenderWithoutWarningsOrNpe() {
        final Blueprint b = load("ore_proc_sample.blueprint.json");
        assertEquals(
            20,
            b.ae2Edges()
                .size());
        for (final Ae2Edge edge : b.ae2Edges()) {
            assertNotNull(edge.id());
            assertNotNull(edge.path());
            assertFalse(
                edge.path()
                    .isEmpty());
            assertTrue(
                edge.warnings() == null || edge.warnings()
                    .isEmpty());
            assertNotNull(Ae2Color.parse(edge.cableColor()));
            assertNotNull(Ae2CableType.parse(edge.cableType()));
            assertNotNull(Ae2Edges.badgeExtra(edge));
            for (final Vec3i cell : edge.path()) {
                assertEquals(
                    cell.x() + b.origin()
                        .x(),
                    b.world(cell)
                        .x());
            }
        }
        final Blueprint nuke = load("vacuum_nuke_sample.blueprint.json");
        assertEquals(
            1,
            nuke.ae2Edges()
                .size());
        assertTrue(
            nuke.ae2Edges()
                .get(0)
                .warnings()
                .isEmpty());
        assertEquals(
            3,
            nuke.ae2Edges()
                .get(0)
                .path()
                .size());
    }

    @Test
    void hatchPickerAcceptsEveryOreProcSeatAndMeRoles() {
        final Blueprint b = load("ore_proc_sample.blueprint.json");
        final EnumSet<HatchRole> seen = EnumSet.noneOf(HatchRole.class);
        for (final Hatch h : b.hatches()) {
            assertNotNull(h.role());
            assertNotNull(
                h.role()
                    .label());
            assertEquals(
                h.role(),
                HatchRole.parse(
                    h.role()
                        .id()));
            seen.add(h.role());
            assertNotNull(b.world(h.position()));
            assertTrue(
                h.position()
                    .y() >= 0
                    && h.position()
                        .y() <= 255);
        }
        assertTrue(seen.contains(HatchRole.ENERGY));
        assertTrue(seen.contains(HatchRole.MAINTENANCE));
        assertTrue(seen.contains(HatchRole.ITEM_IN));
        assertTrue(seen.contains(HatchRole.ITEM_OUT));
        assertEquals("ME Input Bus", HatchRole.ME_ITEM_IN.label());
        assertEquals("ME Output Bus", HatchRole.ME_ITEM_OUT.label());
        assertEquals(HatchRole.ME_ITEM_IN, HatchRole.parse("me_input_bus"));
        assertEquals(HatchRole.ME_ITEM_OUT, HatchRole.parse("me_output_bus"));
        assertEquals(HatchRole.ENERGY, HatchRole.parse("energy_hatch"));
        assertEquals(HatchRole.MAINTENANCE, HatchRole.parse("maintenance_hatch"));
        for (final HatchRole role : HatchRole.values()) {
            assertFalse(
                role.label()
                    .isBlank());
        }
    }

    @Test
    void tileSidecarKeepsFrameMetaAbove15() {
        final JsonObject root = new JsonParser().parse(read("ore_proc_sample.tiles.json"))
            .getAsJsonObject();
        final JsonArray tiles = root.getAsJsonArray("tiles");
        assertEquals(124, tiles.size());
        int m305 = 0, m348 = 0, m372 = 0;
        for (int i = 0; i < tiles.size(); i++) {
            final JsonObject t = tiles.get(i)
                .getAsJsonObject();
            if (!t.has("meta")) continue;
            final int meta = t.get("meta")
                .getAsInt();
            if (meta == 305) m305++;
            if (meta == 348) m348++;
            if (meta == 372) m372++;
            if (t.has("world") && t.has("blueprint")) {
                final JsonObject world = t.getAsJsonObject("world");
                final JsonObject local = t.getAsJsonObject("blueprint");
                assertEquals(
                    local.get("y")
                        .getAsInt() + 64,
                    world.get("y")
                        .getAsInt());
            }
        }
        assertEquals(31, m305);
        assertEquals(20, m348);
        assertEquals(20, m372);
    }

    private static Blueprint load(final String name) {
        return BlueprintJson.parse(read(name));
    }

    private static String read(final String name) {
        try (final InputStream in = BlueprintFixtureTest.class.getResourceAsStream("/blueprint/" + name)) {
            assertNotNull(in, name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (final IOException e) {
            throw new AssertionError(name, e);
        }
    }

    private static int placeholders(final Blueprint b) {
        int n = 0;
        for (final Block block : b.blocks()) if (block.placeholder()) n++;
        return n;
    }

    private static int count(final Blueprint b, final String name, final int meta) {
        int n = 0;
        for (final Block block : b.blocks()) {
            if (name.equals(block.registryName()) && block.meta() == meta) n++;
        }
        return n;
    }

    private static int countName(final Blueprint b, final String name) {
        int n = 0;
        for (final Block block : b.blocks()) {
            if (name.equals(block.registryName())) n++;
        }
        return n;
    }

    private static int sum(final java.util.List<BlueprintBom.Line> lines) {
        int n = 0;
        for (final BlueprintBom.Line line : lines) n += line.needed();
        return n;
    }

    private static int hatchAndAe2(final BlueprintBom.Report r) {
        int n = 0;
        for (final BlueprintBom.Line line : r.craft()) {
            if ("hatch".equals(line.group()) || "ae2".equals(line.group())) n += line.needed();
        }
        return n;
    }

    private static int needed(final BlueprintBom.Report r, final String name) {
        final BlueprintBom.Line line = line(r, name);
        assertNotNull(line, name);
        return line.needed();
    }

    private static int remaining(final BlueprintBom.Report r, final String name) {
        final BlueprintBom.Line line = line(r, name);
        assertNotNull(line, name);
        return line.remaining();
    }

    private static BlueprintBom.Line line(final BlueprintBom.Report r, final String name) {
        for (final BlueprintBom.Line line : r.craft()) if (name.equals(line.name())) return line;
        for (final BlueprintBom.Line line : r.placeholders()) if (name.equals(line.name())) return line;
        return null;
    }
}
