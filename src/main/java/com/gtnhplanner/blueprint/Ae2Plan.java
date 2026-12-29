package com.gtnhplanner.blueprint;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * AE2 endpoints for a laid-out plan: each ME hatch is a device on subnet {@code main}, plus one controller hub when
 * there is at least one device.
 */
public final class Ae2Plan {

    public static final String MAIN = "main";

    private Ae2Plan() {}

    public static List<Blueprint.Ae2Endpoint> endpoints(final List<Blueprint.Hatch> hatches, final Vec3i hub) {
        final List<Blueprint.Ae2Endpoint> out = new ArrayList<>();
        int n = 0;
        if (hatches != null) {
            for (final Blueprint.Hatch h : hatches) {
                if (!h.role()
                    .me()) continue;
                final String subnet = h.subnetId() == null || h.subnetId()
                    .isBlank() ? MAIN : h.subnetId();
                out.add(
                    new Blueprint.Ae2Endpoint(
                        "ae2-d-" + (++n),
                        h.nodeId(),
                        h.id(),
                        h.position(),
                        subnet,
                        "fluix",
                        Math.max(1, h.slotIndex() == null ? 1 : h.slotIndex()),
                        "device",
                        h.label(),
                        h.side()));
            }
        }
        if (out.isEmpty()) return List.of();
        out.add(
            0,
            new Blueprint.Ae2Endpoint(
                "ae2-c",
                null,
                null,
                hub == null ? new Vec3i(0, 2, 0) : hub,
                MAIN,
                "fluix",
                0,
                "controller",
                "ME Controller",
                null));
        return List.copyOf(out);
    }

    /** A free cell above the devices' bounding box, or {@code fallback} when that box is empty. */
    public static Vec3i hub(final List<Vec3i> devices, final Set<Vec3i> occupied, final Vec3i fallback) {
        if (devices == null || devices.isEmpty()) return fallback == null ? new Vec3i(0, 2, 0) : fallback;
        int sx = 0, sy = 0, sz = 0, maxY = Integer.MIN_VALUE;
        for (final Vec3i p : devices) {
            sx += p.x();
            sy += p.y();
            sz += p.z();
            maxY = Math.max(maxY, p.y());
        }
        final int x = Math.round(sx / (float) devices.size());
        final int z = Math.round(sz / (float) devices.size());
        int y = Math.max(maxY + 2, sy / devices.size() + 2);
        final Vec3i guess = new Vec3i(x, y, z);
        if (occupied == null || !occupied.contains(guess)) return guess;
        for (int dy = 1; dy <= 16; dy++) {
            final Vec3i up = new Vec3i(x, y + dy, z);
            if (!occupied.contains(up)) return up;
        }
        return guess;
    }
}
