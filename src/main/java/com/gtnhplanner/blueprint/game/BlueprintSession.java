package com.gtnhplanner.blueprint.game;

import java.io.IOException;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.world.World;

import com.gtnhplanner.blueprint.Blueprint;
import com.gtnhplanner.blueprint.Blueprint.Hatch;
import com.gtnhplanner.blueprint.Blueprint.Meta;
import com.gtnhplanner.blueprint.Blueprint.Node;
import com.gtnhplanner.blueprint.BlueprintDiff;
import com.gtnhplanner.blueprint.BlueprintJson;
import com.gtnhplanner.blueprint.BlueprintSlice;
import com.gtnhplanner.blueprint.Blueprints;
import com.gtnhplanner.blueprint.HatchIds;
import com.gtnhplanner.blueprint.HatchRole;
import com.gtnhplanner.blueprint.LiveDiff;
import com.gtnhplanner.blueprint.Vec3i;
import com.gtnhplanner.blueprint.WorldScan;
import com.gtnhplanner.ui.PlannerSettings;
import com.gtnhplanner.ui.world.HatchPickerGui;

/**
 * The blueprint currently drawn in the world, if any. Nothing is shown until one is loaded and the gear toggle is on.
 */
public final class BlueprintSession {

    private static Blueprint blueprint = BlueprintJson.empty();
    private static BlueprintDiff diff = BlueprintDiff.none();
    @Nullable
    private static String fileName;
    private static boolean loaded;
    private static boolean fromPlan;
    private static boolean liveDiff;
    @Nullable
    private static Integer sliceY;
    @Nullable
    private static WorldScan.Report lastScan;

    private BlueprintSession() {}

    public static boolean loaded() {
        return loaded;
    }

    @Nullable
    public static String fileName() {
        return fileName;
    }

    public static Blueprint blueprint() {
        return blueprint;
    }

    public static BlueprintDiff diff() {
        return diff;
    }

    @Nullable
    public static Integer sliceY() {
        return sliceY;
    }

    public static void setSliceY(@Nullable final Integer y) {
        sliceY = y;
    }

    public static boolean showsLayer(final int worldY) {
        return BlueprintSlice.shows(sliceY, worldY);
    }

    @Nullable
    public static WorldScan.Report lastScan() {
        return lastScan;
    }

    public static void clear() {
        blueprint = BlueprintJson.empty();
        diff = BlueprintDiff.none();
        fileName = null;
        loaded = false;
        fromPlan = false;
        liveDiff = false;
        sliceY = null;
        lastScan = null;
        closePicker();
    }

    /**
     * Drops live-world caches and closes the hatch picker. The loaded JSON stays so returning to the blueprint's
     * dimension can draw again.
     */
    public static void releaseWorld() {
        lastScan = null;
        closePicker();
    }

    public static boolean sameDimension(@Nullable final World world) {
        if (world == null || world.provider == null || !loaded) return false;
        return world.provider.dimensionId == blueprint.origin()
            .dimension();
    }

    public static boolean drawable(@Nullable final Minecraft mc) {
        if (mc == null || mc.theWorld == null || mc.thePlayer == null) return false;
        return loaded && sameDimension(mc.theWorld);
    }

    public static void load(final String name) throws IOException {
        readFile(name);
        sliceY = null;
    }

    /** Re-reads the active JSON and {@code <stem>.diff.json} without clearing slice or legend prefs. */
    public static void reload() throws IOException {
        if (!loaded || fileName == null) throw new IOException("No blueprint loaded.");
        readFile(fileName);
    }

    private static void readFile(final String name) throws IOException {
        final Blueprint next = BlueprintStore.read(name);
        if (next == null) throw new IOException("No blueprint named " + name + ".");
        blueprint = next;
        diff = BlueprintStore.readDiff(name);
        fileName = name;
        loaded = true;
        fromPlan = false;
        liveDiff = false;
        lastScan = null;
    }

    public static boolean fromPlan() {
        return fromPlan;
    }

    public static boolean liveDiff() {
        return liveDiff;
    }

    public static void loadFromPlan(final String name, final Blueprint next, final boolean live) {
        blueprint = next == null ? BlueprintJson.empty() : next;
        fileName = name;
        loaded = true;
        fromPlan = true;
        liveDiff = live;
        diff = BlueprintDiff.none();
        lastScan = null;
    }

    public static void setBlueprint(final Blueprint next, final boolean save) {
        if (!loaded || next == null) return;
        blueprint = next;
        if (save && fileName != null) {
            try {
                BlueprintStore.write(fileName, blueprint);
            } catch (final IOException ignored) {}
        }
    }

    public static void scanLive() {
        if (!loaded) return;
        if (!liveDiff && !PlannerSettings.blueprintLiveScan()) return;
        if (!diff.empty() && !liveDiff) return;
        final Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || !sameDimension(mc.theWorld)) return;
        final World world = mc.theWorld;
        diff = LiveDiff.compare(LiveDiff.cellsOf(blueprint), (x, y, z) -> PlanHologram.probe(world, x, y, z));
        liveDiff = true;
    }

    public static void setDiff(final BlueprintDiff next) {
        diff = next == null ? BlueprintDiff.none() : next;
        if (!diff.empty()) liveDiff = false;
    }

    public static void putHatch(final Hatch hatch) {
        if (!loaded) return;
        blueprint = Blueprints.withHatch(blueprint, hatch.id(), hatch);
        if (fileName != null) {
            try {
                BlueprintStore.write(fileName, blueprint);
            } catch (final IOException ignored) {}
        }
        if (fromPlan) PlanHologram.queueRoute();
    }

    public static Hatch hatchAt(final Vec3i world) {
        for (final Hatch h : blueprint.hatches()) {
            if (blueprint.world(h.position())
                .equals(world)) return h;
        }
        return null;
    }

    public static WorldScan.Report routeFromWorld() {
        final WorldScan.Report report = scanWorld();
        lastScan = report;
        if (!loaded) return report;
        blueprint = Blueprints.routed(blueprint, report.blocked());
        if (fileName != null) {
            try {
                BlueprintStore.write(fileName, blueprint);
            } catch (final IOException ignored) {}
        }
        return report;
    }

    public static WorldScan.Report scanWorld() {
        final Set<Vec3i> planned = plannedCells();
        final Minecraft mc = Minecraft.getMinecraft();
        final World world = mc.theWorld;
        if (world == null || !sameDimension(world)) {
            return new WorldScan.Report(
                planned,
                0,
                0,
                false,
                WorldScan.DEFAULT_CAP,
                WorldScan.of(planned, 0, 0, 0, 255));
        }
        final WorldScan.Bounds bounds = WorldScan.of(planned, 8, 4, 0, 255);
        return WorldScan.scan(bounds, planned, WorldScan.DEFAULT_CAP, new WorldScan.Probe() {

            @Override
            public boolean loaded(final int x, final int y, final int z) {
                return world.blockExists(x, y, z);
            }

            @Override
            public boolean occupied(final int x, final int y, final int z) {
                return !world.isAirBlock(x, y, z);
            }
        });
    }

    private static Set<Vec3i> plannedCells() {
        final Set<Vec3i> out = new HashSet<>();
        for (final Blueprint.Block b : blueprint.blocks()) out.add(blueprint.world(b.position()));
        for (final Node n : blueprint.nodes()) out.add(blueprint.world(n.position()));
        for (final Hatch h : blueprint.hatches()) out.add(blueprint.world(h.position()));
        for (final Blueprint.Ae2Endpoint e : blueprint.ae2Endpoints()) out.add(blueprint.world(e.position()));
        for (final Blueprint.Ae2Edge edge : blueprint.ae2Edges()) {
            for (final Vec3i p : edge.path()) out.add(blueprint.world(p));
        }
        return out;
    }

    public static Blueprint exportPlan(final String name) {
        if (loaded) {
            return blueprint.withMeta(
                new Meta(
                    name,
                    blueprint.meta()
                        .description(),
                    blueprint.meta()
                        .gtnhVersion(),
                    "gtnh-planner-mod",
                    Instant.now()
                        .toString(),
                    blueprint.meta()
                        .plannerPlanId()));
        }
        return PlanHologram.exportCurrent()
            .withMeta(
                new Meta(
                    name,
                    null,
                    null,
                    "gtnh-planner-mod",
                    Instant.now()
                        .toString(),
                    null));
    }

    public static Hatch newHatch(final Vec3i world, final HatchRole role, @Nullable final String tier,
        @Nullable final String filter, @Nullable final String subnetId) {
        final Vec3i local = blueprint.relative() ? new Vec3i(
            world.x() - blueprint.origin()
                .x(),
            world.y() - blueprint.origin()
                .y(),
            world.z() - blueprint.origin()
                .z())
            : world;
        final Hatch existing = hatchAt(world);
        final String id = existing != null ? existing.id() : "h-" + UUID.randomUUID();
        final com.gtnhplanner.blueprint.HatchIds.Item item = HatchIds.of(role, role == HatchRole.ENERGY ? tier : null);
        final String registry = item != null ? item.registryName() : existing != null ? existing.registryName() : null;
        final int meta = item != null ? item.meta() : existing != null ? existing.meta() : 0;
        final String subnet = subnetId != null ? subnetId
            : role.me() ? com.gtnhplanner.blueprint.Ae2Plan.MAIN : existing != null ? existing.subnetId() : null;
        return new Hatch(
            id,
            existing != null ? existing.nodeId() : null,
            role,
            local,
            existing != null ? existing.side() : null,
            registry,
            meta,
            item != null ? item.meta() : existing != null ? existing.gtMetaId() : null,
            tier,
            existing != null ? existing.slotIndex() : null,
            filter,
            subnet,
            existing != null ? existing.label() : null);
    }

    private static void closePicker() {
        final Minecraft mc = Minecraft.getMinecraft();
        if (mc == null) return;
        final GuiScreen open = mc.currentScreen;
        if (open instanceof HatchPickerGui) mc.displayGuiScreen(null);
    }
}
