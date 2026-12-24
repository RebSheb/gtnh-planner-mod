package com.gtnhplanner.blueprint;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Bounded, chunk-safe obstacle scan for AE2 routing. Pure so a huge volume can be capped and unloaded cells counted
 * without touching the world.
 */
public final class WorldScan {

    /** Default live-world probe budget: 256³ would freeze the client; this is one 32×32×64 chunk column. */
    public static final int DEFAULT_CAP = 65_536;

    private WorldScan() {}

    public record Bounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

        public Bounds {
            if (minX > maxX) {
                final int t = minX;
                minX = maxX;
                maxX = t;
            }
            if (minY > maxY) {
                final int t = minY;
                minY = maxY;
                maxY = t;
            }
            if (minZ > maxZ) {
                final int t = minZ;
                minZ = maxZ;
                maxZ = t;
            }
        }

        public long volume() {
            return (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        }
    }

    public record Report(Set<Vec3i> blocked, int scanned, int skippedUnloaded, boolean truncated, int cap,
        Bounds bounds) {

        public Report {
            blocked = blocked == null ? Set.of() : Set.copyOf(blocked);
        }

        public String chat() {
            final StringBuilder s = new StringBuilder();
            s.append("Obstacle scan: ")
                .append(scanned)
                .append(" block")
                .append(scanned == 1 ? "" : "s");
            if (skippedUnloaded > 0) {
                s.append(", ")
                    .append(skippedUnloaded)
                    .append(" unloaded skipped");
            }
            if (truncated) {
                s.append(", truncated at ")
                    .append(cap);
            }
            s.append('.');
            return s.toString();
        }
    }

    /** World-space volume covering every planned cell plus padding, clamped to the world's Y. */
    public static Bounds of(final Iterable<Vec3i> cells, final int padXZ, final int padY, final int minY,
        final int maxY) {
        int minX = Integer.MAX_VALUE, loY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, hiY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (final Vec3i c : cells) {
            minX = Math.min(minX, c.x() - padXZ);
            loY = Math.min(loY, c.y() - padY);
            minZ = Math.min(minZ, c.z() - padXZ);
            maxX = Math.max(maxX, c.x() + padXZ);
            hiY = Math.max(hiY, c.y() + padY);
            maxZ = Math.max(maxZ, c.z() + padXZ);
        }
        if (minX == Integer.MAX_VALUE) return new Bounds(0, minY, 0, 0, minY, 0);
        return new Bounds(minX, Math.max(minY, loY), minZ, maxX, Math.min(maxY, hiY), maxZ);
    }

    public interface Probe {

        /** Chunk is loaded and a block lookup is safe. */
        boolean loaded(int x, int y, int z);

        /** Solid (not air) — only called when {@link #loaded} is true. */
        boolean occupied(int x, int y, int z);
    }

    /**
     * Walks {@code bounds} in Y, X, Z order. Planned cells stay blocked without a world lookup. Unloaded cells are
     * skipped (never {@code getBlock}). Stops after {@code cap} loaded probes.
     */
    public static Report scan(final Bounds bounds, final Set<Vec3i> planned, final int cap, final Probe probe) {
        final int limit = Math.max(1, cap);
        final Set<Vec3i> blocked = new LinkedHashSet<>();
        if (planned != null) blocked.addAll(planned);
        int scanned = 0;
        int skipped = 0;
        boolean truncated = false;
        outer: for (int y = bounds.minY(); y <= bounds.maxY(); y++) {
            for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
                for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                    final Vec3i p = new Vec3i(x, y, z);
                    if (planned != null && planned.contains(p)) continue;
                    if (!probe.loaded(x, y, z)) {
                        skipped++;
                        continue;
                    }
                    if (scanned >= limit) {
                        truncated = true;
                        break outer;
                    }
                    scanned++;
                    if (probe.occupied(x, y, z)) blocked.add(p);
                }
            }
        }
        return new Report(blocked, scanned, skipped, truncated, limit, bounds);
    }
}
