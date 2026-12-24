package com.gtnhplanner.blueprint.ae2;

import com.gtnhplanner.blueprint.Blueprint.Ae2Edge;

/** Pure helpers for AE2 edge badges so overlay code cannot NPE on a live fixture. */
public final class Ae2Edges {

    private Ae2Edges() {}

    public static String badgeExtra(final Ae2Edge edge) {
        if (edge == null) return "";
        final StringBuilder s = new StringBuilder();
        if (edge.subnetId() != null && !edge.subnetId()
            .isEmpty()) s.append(edge.subnetId());
        if (edge.warnings() == null) return s.toString();
        for (final String w : edge.warnings()) {
            if (w == null || w.isBlank()) continue;
            if (s.length() > 0) s.append(' ');
            if ("p2p".equals(w)) s.append("P2P 2→32");
            else if ("mixed-colour".equals(w)) s.append("colour!");
            else if ("unreachable".equals(w)) s.append("no path");
            else if ("overload".equals(w)) s.append("overload");
            else if ("dense".equals(w)) s.append("dense");
            else s.append(w);
        }
        return s.toString();
    }
}
