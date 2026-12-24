package com.gtnhplanner.blueprint.ae2;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

import com.gtnhplanner.blueprint.Vec3i;
import com.gtnhplanner.logistics.BlockRoute;
import com.gtnhplanner.logistics.BlockRoute.Cell;

/**
 * 3D AE2 cable routing and channel budgets. Pure Java: no world or GL. Obstacles are whatever the caller blocked
 * (planned machines, live non-air blocks). Reuses {@link BlockRoute}'s grid walk when colour isolation does not apply.
 */
public final class Ae2Router {

    public static final int CONTROLLER_FACE = 32;
    private static final int PADDING = 8;
    private static final int MAX_STEPS = 12_000;
    private static final int[][] STEPS = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 },
        { 0, 0, -1 } };

    private Ae2Router() {}

    public record Endpoint(String id, Vec3i position, String subnetId, Ae2Color color, int channels, String role) {

        public Endpoint {
            subnetId = subnetId == null || subnetId.isBlank() ? "main" : subnetId;
            color = color == null ? Ae2Color.FLUIX : color;
            channels = Math.max(0, channels);
            role = role == null ? "device" : role;
        }

        public boolean controller() {
            return "controller".equalsIgnoreCase(role) || "controller_face".equalsIgnoreCase(role);
        }
    }

    public record RoutedEdge(String id, String subnetId, Ae2Color color, Ae2CableType type, String fromId, String toId,
        List<Vec3i> path, int channelsUsed, int capacity, List<String> warnings, boolean p2pSuggested) {}

    public record Hazard(Vec3i position, String kind, String message) {}

    public record Result(List<RoutedEdge> edges, List<Hazard> hazards, Map<Vec3i, Integer> load,
        Map<Vec3i, Ae2Color> occupancy) {}

    /**
     * Route every non-controller endpoint of a subnet to that subnet's controller (or the first endpoint). Cables of
     * one colour refuse to sit beside a different non-fluix colour. Load is devices whose path uses the cell. Covered
     * cable auto-upgrades to dense at 9–32 channels; above 32 a P2P tunnel is suggested.
     */
    public static Result route(final List<Endpoint> endpoints, final Set<Vec3i> blocked) {
        return route(endpoints, blocked, Map.of());
    }

    /**
     * {@link #route(List, Set)} with colours already occupying cells (other planned cables). Those cells are walkable
     * only when the new cable's colour may connect to them.
     */
    public static Result route(final List<Endpoint> endpoints, final Set<Vec3i> blocked,
        final Map<Vec3i, Ae2Color> reserved) {
        final List<Endpoint> all = endpoints == null ? List.of() : List.copyOf(endpoints);
        final Set<Vec3i> walls = blocked == null ? Set.of() : Set.copyOf(blocked);
        final Map<Vec3i, Ae2Color> occupancy = new HashMap<>();
        if (reserved != null) occupancy.putAll(reserved);

        final Map<String, List<Endpoint>> bySubnet = new LinkedHashMap<>();
        for (final Endpoint e : all) bySubnet.computeIfAbsent(e.subnetId(), k -> new ArrayList<>())
            .add(e);

        final List<RoutedEdge> edges = new ArrayList<>();
        final List<Hazard> hazards = new ArrayList<>();
        final Map<Vec3i, Integer> load = new HashMap<>();
        int edge = 0;
        for (final Map.Entry<String, List<Endpoint>> group : bySubnet.entrySet()) {
            final List<Endpoint> net = group.getValue();
            final Endpoint hub = hub(net);
            for (final Endpoint end : net) {
                if (end.id()
                    .equals(hub.id())) continue;
                final Search found = search(end.position(), hub.position(), walls, occupancy, end.color());
                final List<String> warnings = new ArrayList<>();
                if (found.path.isEmpty()) {
                    warnings.add("unreachable");
                    hazards.add(new Hazard(end.position(), "unreachable", "No cable path to the subnet controller."));
                    edges.add(
                        new RoutedEdge(
                            "ae2-" + (++edge),
                            group.getKey(),
                            end.color(),
                            Ae2CableType.COVERED,
                            end.id(),
                            hub.id(),
                            List.of(),
                            0,
                            8,
                            List.copyOf(warnings),
                            false));
                    continue;
                }
                for (final Vec3i p : found.path) occupancy.putIfAbsent(p, end.color());
                final int used = Math.max(1, end.channels());
                for (final Vec3i p : found.path) load.merge(p, used, Integer::sum);
                if (found.colourHazard) {
                    warnings.add("mixed-colour");
                    hazards
                        .add(new Hazard(end.position(), "mixed-colour", "Path would touch a different cable colour."));
                }
                edges.add(
                    new RoutedEdge(
                        "ae2-" + (++edge),
                        group.getKey(),
                        end.color(),
                        Ae2CableType.COVERED,
                        end.id(),
                        hub.id(),
                        found.path,
                        used,
                        8,
                        List.copyOf(warnings),
                        false));
            }
        }

        colourTouch(occupancy, hazards);
        final List<RoutedEdge> budgeted = budget(edges, load, hazards);
        controllerFaces(all, occupancy, load, hazards);
        return new Result(budgeted, List.copyOf(hazards), Map.copyOf(load), Map.copyOf(occupancy));
    }

    /** Quartz Fiber at {@code at} is a power-only wall: channels do not cross it. */
    public static boolean fiberBarrier(final Vec3i at, final Set<Vec3i> fibers) {
        return fibers != null && fibers.contains(at);
    }

    private static Endpoint hub(final List<Endpoint> net) {
        for (final Endpoint e : net) if (e.controller()) return e;
        return net.get(0);
    }

    private record Search(List<Vec3i> path, boolean colourHazard) {}

    private static Search search(final Vec3i start, final Vec3i goal, final Set<Vec3i> walls,
        final Map<Vec3i, Ae2Color> occupancy, final Ae2Color color) {
        if (start.equals(goal)) return new Search(List.of(start), false);
        if (walls.contains(start) || walls.contains(goal)) return new Search(List.of(), false);
        final List<Vec3i> isolated = isolatedSearch(start, goal, walls, occupancy, color, true);
        if (!isolated.isEmpty()) return new Search(isolated, false);
        final List<Vec3i> loose = isolatedSearch(start, goal, walls, occupancy, color, false);
        if (!loose.isEmpty()) return new Search(loose, true);
        final List<Cell> fallback = BlockRoute.path(cell(start), cell(goal), cells(walls));
        if (fallback.isEmpty()) return new Search(List.of(), false);
        final List<Vec3i> path = new ArrayList<>(fallback.size());
        for (final Cell c : fallback) path.add(new Vec3i(c.x(), c.y(), c.z()));
        return new Search(List.copyOf(path), touchesOther(path, occupancy, color));
    }

    private static List<Vec3i> isolatedSearch(final Vec3i start, final Vec3i goal, final Set<Vec3i> walls,
        final Map<Vec3i, Ae2Color> occupancy, final Ae2Color color, final boolean strict) {
        final int minX = Math.min(start.x(), goal.x()) - PADDING, maxX = Math.max(start.x(), goal.x()) + PADDING;
        final int minY = Math.min(start.y(), goal.y()) - PADDING, maxY = Math.max(start.y(), goal.y()) + PADDING;
        final int minZ = Math.min(start.z(), goal.z()) - PADDING, maxZ = Math.max(start.z(), goal.z()) + PADDING;
        final Map<Vec3i, Vec3i> came = new HashMap<>();
        final Map<Vec3i, Integer> cost = new HashMap<>();
        final PriorityQueue<Open> open = new PriorityQueue<>(
            Comparator.comparingInt(Open::f)
                .thenComparingInt(o -> o.at.x())
                .thenComparingInt(o -> o.at.y())
                .thenComparingInt(o -> o.at.z()));
        cost.put(start, 0);
        open.add(new Open(start, 0, start.manhattan(goal), 0));
        final Set<Vec3i> closed = new HashSet<>();
        int steps = 0;
        while (!open.isEmpty() && steps++ < MAX_STEPS) {
            final Open next = open.poll();
            if (next.g != cost.getOrDefault(next.at, Integer.MAX_VALUE) || !closed.add(next.at)) continue;
            if (next.at.equals(goal)) return walk(came, start, goal);
            for (final int[] step : STEPS) {
                final Vec3i to = new Vec3i(next.at.x() + step[0], next.at.y() + step[1], next.at.z() + step[2]);
                if (to.x() < minX || to.x() > maxX || to.y() < minY || to.y() > maxY || to.z() < minZ || to.z() > maxZ)
                    continue;
                if (walls.contains(to) || closed.contains(to)) continue;
                if (strict && !mayEnter(to, occupancy, color)) continue;
                final boolean turn = next.dir() != 0
                    && (step[0] != next.dx() || step[1] != next.dy() || step[2] != next.dz());
                final int nextCost = next.g + 10 + (turn ? 4 : 0) + neighbourPenalty(to, occupancy, color);
                if (nextCost >= cost.getOrDefault(to, Integer.MAX_VALUE)) continue;
                cost.put(to, nextCost);
                came.put(to, next.at);
                open.add(new Open(to, nextCost, nextCost + 10 * to.manhattan(goal), pack(step)));
            }
        }
        return List.of();
    }

    private static boolean mayEnter(final Vec3i to, final Map<Vec3i, Ae2Color> occupancy, final Ae2Color color) {
        final Ae2Color here = occupancy.get(to);
        if (here != null && !color.connectsTo(here)) return false;
        for (final int[] step : STEPS) {
            final Vec3i n = new Vec3i(to.x() + step[0], to.y() + step[1], to.z() + step[2]);
            final Ae2Color beside = occupancy.get(n);
            if (beside != null && !color.connectsTo(beside)) return false;
        }
        return true;
    }

    private static int neighbourPenalty(final Vec3i to, final Map<Vec3i, Ae2Color> occupancy, final Ae2Color color) {
        int p = 0;
        for (final int[] step : STEPS) {
            final Ae2Color beside = occupancy.get(new Vec3i(to.x() + step[0], to.y() + step[1], to.z() + step[2]));
            if (beside != null && !color.connectsTo(beside)) p += 80;
        }
        return p;
    }

    private static boolean touchesOther(final List<Vec3i> path, final Map<Vec3i, Ae2Color> occupancy,
        final Ae2Color color) {
        for (final Vec3i p : path) if (!mayEnter(p, occupancy, color)) return true;
        return false;
    }

    private static void colourTouch(final Map<Vec3i, Ae2Color> occupancy, final List<Hazard> hazards) {
        final Set<Vec3i> seen = new HashSet<>();
        for (final Map.Entry<Vec3i, Ae2Color> e : occupancy.entrySet()) {
            for (final int[] step : STEPS) {
                final Vec3i n = new Vec3i(
                    e.getKey()
                        .x() + step[0],
                    e.getKey()
                        .y() + step[1],
                    e.getKey()
                        .z() + step[2]);
                final Ae2Color other = occupancy.get(n);
                if (other == null || e.getValue()
                    .connectsTo(other)) continue;
                final Vec3i a = e.getKey()
                    .x()
                    + e.getKey()
                        .y() * 31
                    + e.getKey()
                        .z() * 97
                    > n.x() + n.y() * 31 + n.z() * 97 ? n : e.getKey();
                if (!seen.add(a)) continue;
                hazards.add(new Hazard(e.getKey(), "mixed-colour", "Different dyed cables touch."));
            }
        }
    }

    private static List<RoutedEdge> budget(final List<RoutedEdge> edges, final Map<Vec3i, Integer> load,
        final List<Hazard> hazards) {
        final List<RoutedEdge> out = new ArrayList<>(edges.size());
        for (final RoutedEdge e : edges) {
            if (e.path()
                .isEmpty()) {
                out.add(e);
                continue;
            }
            int peak = 0;
            for (final Vec3i p : e.path()) peak = Math.max(peak, load.getOrDefault(p, e.channelsUsed()));
            final List<String> warnings = new ArrayList<>(e.warnings());
            boolean p2p = false;
            Ae2CableType type = Ae2CableType.forLoad(peak);
            int cap = type.channels();
            if (peak > 32) {
                type = Ae2CableType.DENSE;
                cap = 32;
                p2p = true;
                warnings.add("p2p");
                hazards.add(
                    new Hazard(
                        e.path()
                            .get(
                                e.path()
                                    .size() / 2),
                        "p2p",
                        "P2P Tunnel (2→32): trunk is over dense capacity."));
            } else if (peak > 8) {
                warnings.add("dense");
            }
            if (peak > cap) warnings.add("overload");
            out.add(
                new RoutedEdge(
                    e.id(),
                    e.subnetId(),
                    e.color(),
                    type,
                    e.fromId(),
                    e.toId(),
                    e.path(),
                    peak,
                    cap,
                    List.copyOf(warnings),
                    p2p));
        }
        return out;
    }

    private static void controllerFaces(final List<Endpoint> endpoints, final Map<Vec3i, Ae2Color> occupancy,
        final Map<Vec3i, Integer> load, final List<Hazard> hazards) {
        for (final Endpoint e : endpoints) {
            if (!e.controller()) continue;
            final int[] faceLoad = new int[6];
            for (int i = 0; i < STEPS.length; i++) {
                final Vec3i n = new Vec3i(
                    e.position()
                        .x() + STEPS[i][0],
                    e.position()
                        .y() + STEPS[i][1],
                    e.position()
                        .z() + STEPS[i][2]);
                if (occupancy.containsKey(n)) faceLoad[i] = load.getOrDefault(n, 0);
            }
            for (int i = 0; i < faceLoad.length; i++) {
                if (faceLoad[i] <= CONTROLLER_FACE) continue;
                hazards.add(
                    new Hazard(
                        e.position(),
                        "controller-face",
                        "Controller face carries " + faceLoad[i] + " channels (max " + CONTROLLER_FACE + ")."));
            }
        }
    }

    private record Open(Vec3i at, int g, int f, int dir) {

        int dx() {
            return unpackX(dir);
        }

        int dy() {
            return unpackY(dir);
        }

        int dz() {
            return unpackZ(dir);
        }
    }

    private static int pack(final int[] step) {
        return (step[0] + 1) | (step[1] + 1) << 2 | (step[2] + 1) << 4;
    }

    private static int unpackX(final int dir) {
        return (dir & 3) - 1;
    }

    private static int unpackY(final int dir) {
        return (dir >> 2 & 3) - 1;
    }

    private static int unpackZ(final int dir) {
        return (dir >> 4 & 3) - 1;
    }

    private static List<Vec3i> walk(final Map<Vec3i, Vec3i> came, final Vec3i start, final Vec3i goal) {
        final List<Vec3i> out = new ArrayList<>();
        for (Vec3i at = goal; at != null && !at.equals(start); at = came.get(at)) out.add(at);
        out.add(start);
        java.util.Collections.reverse(out);
        return List.copyOf(out);
    }

    private static Cell cell(final Vec3i v) {
        return new Cell(v.x(), v.y(), v.z());
    }

    private static Set<Cell> cells(final Set<Vec3i> in) {
        final Set<Cell> out = new HashSet<>(in.size());
        for (final Vec3i v : in) out.add(cell(v));
        return out;
    }

}
