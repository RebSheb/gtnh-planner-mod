package com.gtnhplanner.blueprint;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

/**
 * Planned vs built cells from the client's own world. Does not read a sidecar. Unloaded chunks are counted, never
 * probed.
 */
public final class LiveDiff {

    private LiveDiff() {}

    public record Planned(Vec3i world, @Nullable String registryName, int meta, boolean placeholder) {

        public Planned {
            world = world == null ? new Vec3i(0, 0, 0) : world;
        }
    }

    public record Seen(boolean loaded, boolean vacant, @Nullable String registryName, int meta) {

        public static Seen unloaded() {
            return new Seen(false, true, null, 0);
        }

        public static Seen empty() {
            return new Seen(true, true, null, 0);
        }

        public static Seen block(final String registryName, final int meta) {
            return new Seen(true, false, registryName, meta);
        }
    }

    public interface Probe {

        Seen at(int x, int y, int z);
    }

    public static BlueprintDiff compare(final List<Planned> planned, final Probe probe) {
        final List<BlueprintDiff.Hit> matched = new ArrayList<>();
        final List<BlueprintDiff.Hit> missing = new ArrayList<>();
        final List<BlueprintDiff.Hit> wrong = new ArrayList<>();
        final List<BlueprintDiff.Hit> placeholders = new ArrayList<>();
        final List<BlueprintDiff.Hit> unloaded = new ArrayList<>();
        if (planned == null || probe == null) {
            return new BlueprintDiff(
                matched,
                missing,
                wrong,
                List.of(),
                placeholders,
                unloaded,
                "live",
                false,
                "planned channels only",
                Blueprint.WORLD);
        }
        for (final Planned cell : planned) {
            final Seen seen = probe.at(
                cell.world()
                    .x(),
                cell.world()
                    .y(),
                cell.world()
                    .z());
            final BlueprintDiff.Spec expected = new BlueprintDiff.Spec(cell.registryName(), cell.meta());
            if (!seen.loaded()) {
                unloaded.add(new BlueprintDiff.Hit(cell.world(), expected, null, null, "unloaded"));
                continue;
            }
            if (cell.placeholder() && (seen.vacant() || !same(cell, seen))) {
                placeholders.add(new BlueprintDiff.Hit(cell.world(), expected, found(seen), null, "placeholder"));
                continue;
            }
            if (seen.vacant()) {
                missing.add(new BlueprintDiff.Hit(cell.world(), expected, null, null, "missing"));
                continue;
            }
            if (same(cell, seen)) {
                matched.add(new BlueprintDiff.Hit(cell.world(), expected, found(seen), null, null));
            } else {
                wrong.add(new BlueprintDiff.Hit(cell.world(), expected, found(seen), null, "wrong"));
            }
        }
        return new BlueprintDiff(
            matched,
            missing,
            wrong,
            List.of(),
            placeholders,
            unloaded,
            "live",
            false,
            "planned channels only",
            Blueprint.WORLD);
    }

    private static boolean same(final Planned cell, final Seen seen) {
        if (cell.registryName() == null || cell.registryName()
            .isBlank()) return false;
        if (seen.registryName() == null) return false;
        if (!cell.registryName()
            .equals(seen.registryName())) return false;
        return cell.meta() == seen.meta();
    }

    @Nullable
    private static BlueprintDiff.Spec found(final Seen seen) {
        if (seen.vacant() || seen.registryName() == null) return null;
        return new BlueprintDiff.Spec(seen.registryName(), seen.meta());
    }

    public static List<Planned> cellsOf(final Blueprint blueprint) {
        final List<Planned> out = new ArrayList<>();
        if (blueprint == null) return out;
        for (final Blueprint.Block b : blueprint.blocks()) {
            out.add(new Planned(blueprint.world(b.position()), b.registryName(), b.meta(), b.placeholder()));
        }
        for (final Blueprint.Hatch h : blueprint.hatches()) {
            out.add(new Planned(blueprint.world(h.position()), h.registryName(), h.meta(), h.registryName() == null));
        }
        for (final Blueprint.Node n : blueprint.nodes()) {
            out.add(
                new Planned(
                    blueprint.world(n.position()),
                    n.registryName(),
                    n.meta(),
                    n.registryName() == null || n.registryName()
                        .isBlank()));
        }
        for (final Blueprint.Ae2Edge edge : blueprint.ae2Edges()) {
            for (final Vec3i p : edge.path()) {
                out.add(new Planned(blueprint.world(p), Ae2CableIds.CABLE_BUS, 0, false));
            }
        }
        return out;
    }
}
