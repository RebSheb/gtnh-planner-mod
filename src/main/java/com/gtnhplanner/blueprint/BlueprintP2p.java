package com.gtnhplanner.blueprint;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Matching P2P in/out endpoints on a blueprint, for a dashed highlight between the pair.
 */
public final class BlueprintP2p {

    private BlueprintP2p() {}

    public record Pair(Vec3i a, Vec3i b, String label) {}

    public static List<Pair> pairs(final Blueprint blueprint) {
        final List<Blueprint.Ae2Endpoint> ins = new ArrayList<>();
        final List<Blueprint.Ae2Endpoint> outs = new ArrayList<>();
        for (final Blueprint.Ae2Endpoint e : blueprint.ae2Endpoints()) {
            final String role = e.role() == null ? ""
                : e.role()
                    .trim()
                    .toLowerCase()
                    .replace('-', '_');
            if ("p2p_in".equals(role) || "p2pin".equals(role) || "p2p_input".equals(role)) ins.add(e);
            else if ("p2p_out".equals(role) || "p2pout".equals(role) || "p2p_output".equals(role)) outs.add(e);
        }
        final List<Pair> out = new ArrayList<>();
        final Set<String> usedOut = new LinkedHashSet<>();
        for (final Blueprint.Ae2Endpoint in : ins) {
            Blueprint.Ae2Endpoint match = find(outs, usedOut, in, true);
            if (match == null) match = find(outs, usedOut, in, false);
            if (match == null) continue;
            usedOut.add(match.id());
            final String label = in.subnetId() != null && !in.subnetId()
                .isBlank() ? in.subnetId() : "P2P";
            out.add(new Pair(blueprint.world(in.position()), blueprint.world(match.position()), label));
        }
        return out;
    }

    private static Blueprint.Ae2Endpoint find(final List<Blueprint.Ae2Endpoint> outs, final Set<String> used,
        final Blueprint.Ae2Endpoint in, final boolean requireSubnet) {
        for (final Blueprint.Ae2Endpoint o : outs) {
            if (used.contains(o.id())) continue;
            if (requireSubnet) {
                if (in.subnetId() == null || in.subnetId()
                    .isBlank()
                    || o.subnetId() == null
                    || !in.subnetId()
                        .equals(o.subnetId()))
                    continue;
            }
            return o;
        }
        return null;
    }
}
