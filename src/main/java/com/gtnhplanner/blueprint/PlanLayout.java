package com.gtnhplanner.blueprint;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

/**
 * Places plan cards in world space: cards that already have a spot stay put, the rest follow the board left-to-right
 * and north-to-south with a gap, then a ring search so footprints do not overlap.
 */
public final class PlanLayout {

    public static final int GAP = 3;

    private PlanLayout() {}

    public record Machine(String id, String label, float boardX, float boardY, float boardW, float boardH,
        @Nullable Vec3i world, int facing, int size, int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
        @Nullable String registryName, int meta, @Nullable String tier, @Nullable Double euPerTick,
        List<HatchAssign.Need> needs, List<HatchAssign.Seat> seats) {

        public Machine {
            id = id == null ? "" : id;
            label = label == null ? "" : label;
            needs = needs == null ? List.of() : List.copyOf(needs);
            seats = seats == null ? List.of() : List.copyOf(seats);
        }

        public int spanX() {
            return Math.max(1, maxX - minX + 1);
        }

        public int spanZ() {
            return Math.max(1, maxZ - minZ + 1);
        }
    }

    public record Placed(String id, String label, Vec3i local, Facing facing, int size, @Nullable String registryName,
        int meta, @Nullable String tier, @Nullable Double euPerTick, List<HatchAssign.Pick> hatches) {

        public Placed {
            hatches = hatches == null ? List.of() : List.copyOf(hatches);
        }
    }

    public record Result(Blueprint.Origin origin, List<Placed> machines) {

        public Result {
            machines = machines == null ? List.of() : List.copyOf(machines);
        }
    }

    public static Result arrange(final List<Machine> machines, final Blueprint.Origin hint) {
        final List<Machine> all = machines == null ? List.of() : List.copyOf(machines);
        Blueprint.Origin origin = hint == null ? Blueprint.Origin.ZERO : hint;
        boolean originSet = hint != null;
        for (final Machine m : all) {
            if (m.world() == null) continue;
            if (!originSet) {
                origin = new Blueprint.Origin(
                    m.world()
                        .x(),
                    m.world()
                        .y(),
                    m.world()
                        .z(),
                    origin.dimension());
                originSet = true;
            }
        }
        final Set<Vec3i> occupied = new HashSet<>();
        final List<Holder> holders = new ArrayList<>();
        for (final Machine m : all) {
            if (m.world() == null) continue;
            final Vec3i world = m.world();
            occupy(occupied, m, world.x(), world.y(), world.z(), m.facing());
            holders.add(new Holder(m, world, Facing.ofIndex(m.facing())));
        }
        float minBoardX = Float.MAX_VALUE, minBoardY = Float.MAX_VALUE;
        for (final Machine m : all) {
            if (m.world() != null) continue;
            minBoardX = Math.min(minBoardX, m.boardX());
            minBoardY = Math.min(minBoardY, m.boardY());
        }
        final List<Machine> pending = new ArrayList<>();
        for (final Machine m : all) if (m.world() == null) pending.add(m);
        pending.sort(
            Comparator.comparingDouble(Machine::boardX)
                .thenComparingDouble(Machine::boardY)
                .thenComparing(Machine::id));
        for (final Machine m : pending) {
            final float cellW = Math.max(80f, m.boardW() <= 0 ? 320f : m.boardW());
            final float cellH = Math.max(48f, m.boardH() <= 0 ? 140f : m.boardH());
            final int col = minBoardX == Float.MAX_VALUE ? 0 : (int) Math.floor((m.boardX() - minBoardX) / cellW);
            final int row = minBoardY == Float.MAX_VALUE ? 0 : (int) Math.floor((m.boardY() - minBoardY) / cellH);
            final int pitchX = m.spanX() + GAP;
            final int pitchZ = m.spanZ() + GAP;
            final int guessX = origin.x() + col * pitchX;
            final int guessZ = origin.z() + row * pitchZ;
            final int y = origin.y();
            final Spot spot = clearSpot(occupied, m, guessX, y, guessZ, m.facing());
            occupy(occupied, m, spot.x, spot.y, spot.z, m.facing());
            holders.add(new Holder(m, new Vec3i(spot.x, spot.y, spot.z), Facing.ofIndex(m.facing())));
        }
        final List<Placed> placed = new ArrayList<>();
        for (final Holder h : holders) {
            final Vec3i local = new Vec3i(h.world.x() - origin.x(), h.world.y() - origin.y(), h.world.z() - origin.z());
            placed.add(
                new Placed(
                    h.machine.id(),
                    h.machine.label(),
                    local,
                    h.facing,
                    h.machine.size(),
                    h.machine.registryName(),
                    h.machine.meta(),
                    h.machine.tier(),
                    h.machine.euPerTick(),
                    HatchAssign.assign(h.machine.seats(), h.machine.needs())));
        }
        return new Result(origin, placed);
    }

    private record Holder(Machine machine, Vec3i world, Facing facing) {}

    private record Spot(int x, int y, int z) {}

    private static Spot clearSpot(final Set<Vec3i> occupied, final Machine m, final int gx, final int y, final int gz,
        final int facing) {
        if (fits(occupied, m, gx, y, gz, facing)) return new Spot(gx, y, gz);
        for (int r = 1; r <= 48; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    if (fits(occupied, m, gx + dx, y, gz + dz, facing)) return new Spot(gx + dx, y, gz + dz);
                }
            }
        }
        return new Spot(gx, y, gz);
    }

    private static boolean fits(final Set<Vec3i> occupied, final Machine m, final int x, final int y, final int z,
        final int facing) {
        for (final Vec3i c : footprint(m, x, y, z, facing)) if (occupied.contains(c)) return false;
        return true;
    }

    private static void occupy(final Set<Vec3i> occupied, final Machine m, final int x, final int y, final int z,
        final int facing) {
        occupied.addAll(footprint(m, x, y, z, facing));
    }

    static List<Vec3i> footprint(final Machine m, final int x, final int y, final int z, final int facing) {
        final List<Vec3i> out = new ArrayList<>();
        for (int dx = m.minX(); dx <= m.maxX(); dx++) {
            for (int dy = m.minY(); dy <= m.maxY(); dy++) {
                for (int dz = m.minZ(); dz <= m.maxZ(); dz++) {
                    final int[] t = turn(dx, dz, facing);
                    out.add(new Vec3i(x + t[0], y + dy, z + t[1]));
                }
            }
        }
        if (out.isEmpty()) out.add(new Vec3i(x, y, z));
        return out;
    }

    /** Same compass as {@code StructureGhosts.turn}: 0 south, 1 west, 2 north, 3 east. */
    public static int[] turn(final int dx, final int dz, final int facing) {
        return switch (facing & 3) {
            case 1 -> new int[] { -dz, dx };
            case 2 -> new int[] { -dx, -dz };
            case 3 -> new int[] { dz, -dx };
            default -> new int[] { dx, dz };
        };
    }
}
