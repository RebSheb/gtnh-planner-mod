package com.gtnhplanner.blueprint.game;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

import com.gtnhplanner.blueprint.Blueprint;
import com.gtnhplanner.blueprint.Blueprint.Hatch;
import com.gtnhplanner.blueprint.Blueprint.Meta;
import com.gtnhplanner.blueprint.Blueprint.Node;
import com.gtnhplanner.blueprint.Blueprint.Origin;
import com.gtnhplanner.blueprint.BlueprintDiff;
import com.gtnhplanner.blueprint.BlueprintJson;
import com.gtnhplanner.blueprint.Blueprints;
import com.gtnhplanner.blueprint.Facing;
import com.gtnhplanner.blueprint.HatchRole;
import com.gtnhplanner.blueprint.Vec3i;
import com.gtnhplanner.data.flowchart.Graph;
import com.gtnhplanner.data.flowchart.Plan;
import com.gtnhplanner.ui.world.WorldLinks;

/**
 * The blueprint currently drawn in the world, if any. Nothing is shown until one is loaded and the gear toggle is on.
 */
public final class BlueprintSession {

    private static Blueprint blueprint = BlueprintJson.empty();
    private static BlueprintDiff diff = BlueprintDiff.none();
    @Nullable
    private static String fileName;
    private static boolean loaded;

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

    public static void clear() {
        blueprint = BlueprintJson.empty();
        diff = BlueprintDiff.none();
        fileName = null;
        loaded = false;
    }

    public static void load(final String name) throws IOException {
        final Blueprint next = BlueprintStore.read(name);
        if (next == null) throw new IOException("No blueprint named " + name + ".");
        blueprint = next;
        diff = BlueprintStore.readDiff(name);
        fileName = name;
        loaded = true;
    }

    public static void setDiff(final BlueprintDiff next) {
        diff = next == null ? BlueprintDiff.none() : next;
    }

    public static void putHatch(final Hatch hatch) {
        if (!loaded) return;
        blueprint = Blueprints.withHatch(blueprint, hatch.id(), hatch);
        if (fileName != null) {
            try {
                BlueprintStore.write(fileName, blueprint);
            } catch (final IOException ignored) {}
        }
    }

    public static Hatch hatchAt(final Vec3i world) {
        for (final Hatch h : blueprint.hatches()) {
            if (blueprint.world(h.position())
                .equals(world)) return h;
        }
        return null;
    }

    public static void routeFromWorld() {
        if (!loaded) return;
        blueprint = Blueprints.routed(blueprint, worldObstacles());
        if (fileName != null) {
            try {
                BlueprintStore.write(fileName, blueprint);
            } catch (final IOException ignored) {}
        }
    }

    /** Occupied live blocks in the loaded world's blueprint volume (air is free). */
    public static Set<Vec3i> worldObstacles() {
        final Set<Vec3i> out = new HashSet<>();
        final Minecraft mc = Minecraft.getMinecraft();
        final World world = mc.theWorld;
        if (world == null) {
            for (final Blueprint.Block b : blueprint.blocks()) out.add(blueprint.world(b.position()));
            return out;
        }
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (final Blueprint.Block b : blueprint.blocks()) {
            final Vec3i w = blueprint.world(b.position());
            out.add(w);
            minX = Math.min(minX, w.x());
            minY = Math.min(minY, w.y());
            minZ = Math.min(minZ, w.z());
            maxX = Math.max(maxX, w.x());
            maxY = Math.max(maxY, w.y());
            maxZ = Math.max(maxZ, w.z());
        }
        for (final Node n : blueprint.nodes()) {
            final Vec3i w = blueprint.world(n.position());
            out.add(w);
            minX = Math.min(minX, w.x() - 8);
            minY = Math.min(minY, w.y() - 4);
            minZ = Math.min(minZ, w.z() - 8);
            maxX = Math.max(maxX, w.x() + 8);
            maxY = Math.max(maxY, w.y() + 8);
            maxZ = Math.max(maxZ, w.z() + 8);
        }
        if (minX == Integer.MAX_VALUE) return out;
        for (int x = minX; x <= maxX; x++) {
            for (int y = Math.max(0, minY); y <= Math.min(255, maxY); y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (out.contains(new Vec3i(x, y, z))) continue;
                    if (world.isAirBlock(x, y, z)) continue;
                    out.add(new Vec3i(x, y, z));
                }
            }
        }
        return out;
    }

    public static Blueprint exportPlan(final String name) {
        final Plan plan = Plan.loaded();
        final List<Node> nodes = new ArrayList<>();
        final Minecraft mc = Minecraft.getMinecraft();
        final int dim = mc.theWorld == null ? 0 : mc.theWorld.provider.dimensionId;
        Origin origin = Origin.ZERO;
        boolean originSet = false;
        if (plan != null) {
            for (final Graph graph : plan.getGraphs()) {
                for (final com.gtnhplanner.data.flowchart.Node n : graph.nodes.values()) {
                    for (final int[] link : n.worldLinks) {
                        if (link.length < 4) continue;
                        if (!originSet) {
                            origin = new Origin(link[1], link[2], link[3], link[0]);
                            originSet = true;
                        }
                        final Facing facing = Facing.ofIndex(WorldLinks.facing(link));
                        nodes.add(
                            new Node(
                                n.id.toString(),
                                n.machineName,
                                "machine",
                                null,
                                0,
                                new Vec3i(link[1] - origin.x(), link[2] - origin.y(), link[3] - origin.z()),
                                facing,
                                null,
                                null,
                                null,
                                null,
                                n.id.toString(),
                                null,
                                WorldLinks.size(link) > 0 ? new Blueprint.Size(
                                    WorldLinks.size(link),
                                    WorldLinks.size(link),
                                    WorldLinks.size(link)) : null));
                    }
                }
            }
        }
        return new Blueprint(
            Blueprint.SCHEMA,
            Blueprint.RELATIVE,
            new Meta(
                name,
                null,
                null,
                "gtnh-planner-mod",
                Instant.now()
                    .toString(),
                plan == null ? null : planId(plan)),
            originSet ? origin : new Origin(0, 64, 0, dim),
            Facing.SOUTH,
            nodes,
            blueprint.hatches(),
            blueprint.blocks(),
            blueprint.subnets(),
            blueprint.ae2Endpoints(),
            blueprint.ae2Edges(),
            blueprint.constraints());
    }

    @Nullable
    private static String planId(final Plan plan) {
        try {
            return plan.getGraphs()
                .isEmpty() ? null
                    : plan.getGraphs()
                        .get(0)
                        .planId();
        } catch (final RuntimeException e) {
            return null;
        }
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
        return new Hatch(
            id,
            existing != null ? existing.nodeId() : null,
            role,
            local,
            existing != null ? existing.side() : null,
            existing != null ? existing.registryName() : null,
            existing != null ? existing.meta() : 0,
            existing != null ? existing.gtMetaId() : null,
            tier,
            existing != null ? existing.slotIndex() : null,
            filter,
            subnetId,
            existing != null ? existing.label() : null);
    }
}
