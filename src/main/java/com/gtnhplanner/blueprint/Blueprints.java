package com.gtnhplanner.blueprint;

import java.util.ArrayList;
import java.util.List;

import com.gtnhplanner.blueprint.Blueprint.Ae2Edge;
import com.gtnhplanner.blueprint.Blueprint.Hatch;
import com.gtnhplanner.blueprint.ae2.Ae2CableType;
import com.gtnhplanner.blueprint.ae2.Ae2Color;
import com.gtnhplanner.blueprint.ae2.Ae2Router;
import com.gtnhplanner.blueprint.ae2.Ae2Router.Endpoint;
import com.gtnhplanner.blueprint.ae2.Ae2Router.Result;
import com.gtnhplanner.blueprint.ae2.Ae2Router.RoutedEdge;

/** Edits and routing on a {@link Blueprint} that stay in memory until written back to JSON. */
public final class Blueprints {

    private Blueprints() {}

    public static Blueprint withHatch(final Blueprint blueprint, final String hatchId, final Hatch hatch) {
        final List<Hatch> hatches = new ArrayList<>();
        boolean found = false;
        for (final Hatch h : blueprint.hatches()) {
            if (h.id()
                .equals(hatchId)) {
                hatches.add(hatch);
                found = true;
            } else hatches.add(h);
        }
        if (!found) hatches.add(hatch);
        return new Blueprint(
            blueprint.schemaVersion(),
            blueprint.coordinateSpace(),
            blueprint.meta(),
            blueprint.origin(),
            blueprint.facing(),
            blueprint.nodes(),
            hatches,
            blueprint.blocks(),
            blueprint.subnets(),
            blueprint.ae2Endpoints(),
            blueprint.ae2Edges(),
            blueprint.constraints());
    }

    /** Fills {@link Blueprint#ae2Edges()} from the endpoints, avoiding {@code blocked} cells. */
    public static Blueprint routed(final Blueprint blueprint, final java.util.Set<Vec3i> blocked) {
        final List<Endpoint> ends = new ArrayList<>();
        for (final Blueprint.Ae2Endpoint e : blueprint.ae2Endpoints()) {
            ends.add(
                new Endpoint(
                    e.id(),
                    e.position(),
                    e.subnetId(),
                    Ae2Color.parse(e.cableColor()),
                    e.channels(),
                    e.role()));
        }
        final Result result = Ae2Router.route(ends, blocked);
        final List<Ae2Edge> edges = new ArrayList<>();
        for (final RoutedEdge e : result.edges()) {
            edges.add(
                new Ae2Edge(
                    e.id(),
                    e.subnetId(),
                    e.color()
                        .id(),
                    e.type()
                        .id(),
                    e.fromId(),
                    e.toId(),
                    e.path(),
                    e.channelsUsed(),
                    e.channelsUsed(),
                    e.capacity(),
                    e.warnings(),
                    e.p2pSuggested() ? "P2P Tunnel (2→32)" : null));
        }
        return new Blueprint(
            blueprint.schemaVersion(),
            blueprint.coordinateSpace(),
            blueprint.meta(),
            blueprint.origin(),
            blueprint.facing(),
            blueprint.nodes(),
            blueprint.hatches(),
            blueprint.blocks(),
            blueprint.subnets(),
            blueprint.ae2Endpoints(),
            edges,
            blueprint.constraints());
    }

    public static Ae2CableType cableType(final Ae2Edge edge) {
        return Ae2CableType.parse(edge.cableType());
    }
}
