package com.gtnhplanner.blueprint;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

/**
 * Turns a {@link PlanLayout} plus pipe and AE2 runs into a Blueprint v1 document. Pure: no world, no GL.
 */
public final class PlanBlueprint {

    private PlanBlueprint() {}

    public static Blueprint assemble(final String name, @Nullable final String planId, final PlanLayout.Result layout,
        final List<PipeRoutes.Run> pipes, final List<Blueprint.Block> extraBlocks) {
        final Blueprint.Origin origin = layout == null ? Blueprint.Origin.ZERO : layout.origin();
        final List<Blueprint.Node> nodes = new ArrayList<>();
        final List<Blueprint.Hatch> hatches = new ArrayList<>();
        final List<Blueprint.Block> blocks = new ArrayList<>();
        final Set<Vec3i> hatchCells = new HashSet<>();
        if (layout != null) {
            for (final PlanLayout.Placed p : layout.machines()) {
                nodes.add(
                    new Blueprint.Node(
                        p.id(),
                        p.label(),
                        "machine",
                        p.registryName(),
                        p.meta(),
                        p.local(),
                        p.facing(),
                        p.registryName() != null && p.registryName()
                            .startsWith("gregtech:") ? p.meta() : null,
                        p.tier(),
                        p.euPerTick(),
                        null,
                        p.id(),
                        null,
                        null));
                if (p.registryName() != null && !p.registryName()
                    .isBlank()) {
                    blocks.add(
                        new Blueprint.Block(
                            p.local()
                                .x(),
                            p.local()
                                .y(),
                            p.local()
                                .z(),
                            p.registryName(),
                            p.meta(),
                            "controller",
                            p.id(),
                            null,
                            p.label(),
                            null,
                            null,
                            false,
                            false));
                }
                for (final HatchAssign.Pick pick : p.hatches()) {
                    final int[] t = PlanLayout.turn(
                        pick.seat()
                            .dx(),
                        pick.seat()
                            .dz(),
                        p.facing()
                            .index());
                    final Vec3i local = new Vec3i(
                        p.local()
                            .x() + t[0],
                        p.local()
                            .y()
                            + pick.seat()
                                .dy(),
                        p.local()
                            .z() + t[1]);
                    hatchCells.add(local);
                    final HatchIds.Item item = HatchIds
                        .of(pick.role(), pick.role() == HatchRole.ENERGY ? "standard" : null);
                    final String side = sideName(
                        PlanLayout.turn(
                            pick.seat()
                                .fx(),
                            pick.seat()
                                .fz(),
                            p.facing()
                                .index()),
                        pick.seat()
                            .fy());
                    hatches.add(
                        new Blueprint.Hatch(
                            "h-" + UUID.randomUUID(),
                            p.id(),
                            pick.role(),
                            local,
                            side,
                            item == null ? null : item.registryName(),
                            item == null ? 0 : item.meta(),
                            item == null ? null : item.meta(),
                            p.tier(),
                            null,
                            pick.label()
                                .isEmpty() ? null : pick.label(),
                            pick.role()
                                .me() ? Ae2Plan.MAIN : null,
                            pick.label()
                                .isEmpty()
                                    ? pick.role()
                                        .label()
                                    : pick.label()));
                }
            }
        }
        if (pipes != null) {
            for (final PipeRoutes.Run run : pipes) {
                for (final Vec3i world : run.path()) {
                    final Vec3i local = new Vec3i(
                        world.x() - origin.x(),
                        world.y() - origin.y(),
                        world.z() - origin.z());
                    if (hatchCells.contains(local)) continue;
                    blocks.add(
                        new Blueprint.Block(
                            local.x(),
                            local.y(),
                            local.z(),
                            run.registryName(),
                            run.meta(),
                            run.fluid() ? "fluid_pipe" : "item_pipe",
                            null,
                            null,
                            run.label(),
                            run.registryName() == null ? null : run.meta(),
                            null,
                            run.registryName() == null,
                            run.registryName() == null));
                }
            }
        }
        if (extraBlocks != null) blocks.addAll(extraBlocks);
        final Blueprint.Meta meta = new Blueprint.Meta(
            name == null ? "" : name,
            null,
            null,
            "gtnh-planner-mod",
            Instant.now()
                .toString(),
            planId);
        final List<Blueprint.Ae2Endpoint> ends = Ae2Plan
            .endpoints(hatches, Ae2Plan.hub(mePositions(hatches), Set.of(), new Vec3i(0, 2, 0)));
        return new Blueprint(
            Blueprint.SCHEMA,
            Blueprint.RELATIVE,
            meta,
            origin,
            Facing.SOUTH,
            nodes,
            hatches,
            blocks,
            List.of(),
            ends,
            List.of(),
            List.of());
    }

    private static List<Vec3i> mePositions(final List<Blueprint.Hatch> hatches) {
        final List<Vec3i> out = new ArrayList<>();
        for (final Blueprint.Hatch h : hatches) if (h.role()
            .me()) out.add(h.position());
        return out;
    }

    static String sideName(final int[] xz, final int fy) {
        if (fy > 0) return "up";
        if (fy < 0) return "down";
        if (xz[0] > 0) return "east";
        if (xz[0] < 0) return "west";
        if (xz[1] > 0) return "south";
        if (xz[1] < 0) return "north";
        return "south";
    }
}
