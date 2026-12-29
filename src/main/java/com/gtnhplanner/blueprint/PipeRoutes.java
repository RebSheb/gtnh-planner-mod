package com.gtnhplanner.blueprint;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.gtnhplanner.logistics.BlockRoute;
import com.gtnhplanner.logistics.BlockRoute.Cell;
import com.gtnhplanner.logistics.PipeCatalog;
import com.gtnhplanner.logistics.PipeSelect;

/**
 * Item and fluid pipe runs between placed machines, using {@link BlockRoute}. Hatches are the seats already assigned;
 * the first pipe cell is the block in front of that seat.
 */
public final class PipeRoutes {

    public static final String GT_MACHINES = "gregtech:gt.blockmachines";

    private PipeRoutes() {}

    public record Stop(String id, Vec3i controller, Facing facing, List<HatchAssign.Pick> hatches) {

        public Stop {
            hatches = hatches == null ? List.of() : List.copyOf(hatches);
        }
    }

    public record Link(String fromId, String toId, String resource, boolean fluid, double perSecond, int stackSize) {}

    public record Run(String resource, boolean fluid, List<Vec3i> path, @Nullable String registryName, int meta,
        @Nullable String label) {

        public Run {
            path = path == null ? List.of() : List.copyOf(path);
        }
    }

    public static List<Run> route(final List<Stop> stops, final List<Link> links, final Set<Vec3i> blocked) {
        final Map<String, Stop> byId = new HashMap<>();
        if (stops != null) for (final Stop s : stops) byId.put(s.id(), s);
        final Set<Cell> walls = new HashSet<>();
        if (blocked != null) for (final Vec3i p : blocked) walls.add(new Cell(p.x(), p.y(), p.z()));
        final List<Run> out = new ArrayList<>();
        if (links == null) return out;
        for (final Link link : links) {
            final Stop from = byId.get(link.fromId());
            final Stop to = byId.get(link.toId());
            if (from == null || to == null) continue;
            final HatchRole outRole = link.fluid() ? HatchRole.FLUID_OUT : HatchRole.ITEM_OUT;
            final HatchRole inRole = link.fluid() ? HatchRole.FLUID_IN : HatchRole.ITEM_IN;
            final Vec3i start = dock(from, outRole);
            final Vec3i goal = dock(to, inRole);
            if (start == null || goal == null) continue;
            walls.remove(new Cell(start.x(), start.y(), start.z()));
            walls.remove(new Cell(goal.x(), goal.y(), goal.z()));
            final List<Cell> cells = BlockRoute
                .path(new Cell(start.x(), start.y(), start.z()), new Cell(goal.x(), goal.y(), goal.z()), walls);
            for (final Cell c : cells) walls.add(c);
            final PipeSelect.Choice choice = PipeSelect.choose(
                link.fluid() ? PipeCatalog.Kind.FLUID : PipeCatalog.Kind.ITEM,
                Math.max(link.perSecond(), 1e-6),
                Math.max(1, link.stackSize()),
                0,
                false);
            final PipeCatalog.Spec spec = choice == null ? null : choice.spec();
            out.add(
                new Run(
                    link.resource(),
                    link.fluid(),
                    toVec(cells),
                    spec == null ? null : GT_MACHINES,
                    spec == null ? 0 : spec.meta(),
                    spec == null ? null : spec.name()));
        }
        return List.copyOf(out);
    }

    @Nullable
    private static Vec3i dock(final Stop stop, final HatchRole role) {
        for (final HatchAssign.Pick pick : stop.hatches()) {
            if (pick.role()
                .seatRole() != role.seatRole() && pick.role() != role) continue;
            if (pick.role()
                .output() != role.output()) continue;
            final int[] t = PlanLayout.turn(
                pick.seat()
                    .dx(),
                pick.seat()
                    .dz(),
                stop.facing()
                    .index());
            final int[] f = PlanLayout.turn(
                pick.seat()
                    .fx(),
                pick.seat()
                    .fz(),
                stop.facing()
                    .index());
            final int y = stop.controller()
                .y()
                + pick.seat()
                    .dy()
                + pick.seat()
                    .fy();
            return new Vec3i(
                stop.controller()
                    .x() + t[0]
                    + f[0],
                y,
                stop.controller()
                    .z() + t[1]
                    + f[1]);
        }
        final int[] front = PlanLayout.turn(
            0,
            1,
            stop.facing()
                .index());
        return new Vec3i(
            stop.controller()
                .x() + front[0],
            stop.controller()
                .y(),
            stop.controller()
                .z() + front[1]);
    }

    private static List<Vec3i> toVec(final List<Cell> cells) {
        final List<Vec3i> out = new ArrayList<>();
        for (final Cell c : cells) out.add(new Vec3i(c.x(), c.y(), c.z()));
        return out;
    }
}
