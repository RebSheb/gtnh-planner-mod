package com.gtnhplanner.blueprint;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.gtnhplanner.blueprint.ae2.Ae2CableType;
import com.gtnhplanner.blueprint.ae2.Ae2Color;

/**
 * Missing-materials / bill of materials for a blueprint. Placeholders never mix with craft counts. When a diff is
 * loaded, {@code matched[]} subtracts from remaining.
 */
public final class BlueprintBom {

    private BlueprintBom() {}

    public record Line(String name, String group, int needed, int remaining, boolean placeholder) {}

    public record Report(List<Line> craft, List<Line> placeholders, int matchedSubtracted) {

        public Report {
            craft = craft == null ? List.of() : List.copyOf(craft);
            placeholders = placeholders == null ? List.of() : List.copyOf(placeholders);
        }

        public boolean empty() {
            return craft.isEmpty() && placeholders.isEmpty();
        }
    }

    public static Report of(final Blueprint blueprint, @Nullable final BlueprintDiff diff) {
        final Set<Vec3i> matched = matchedWorld(blueprint, diff);
        final Map<String, Acc> craft = new LinkedHashMap<>();
        final Map<String, Acc> placeholders = new LinkedHashMap<>();
        int subtracted = 0;
        for (final Blueprint.Block b : blueprint.blocks()) {
            final Vec3i w = blueprint.world(b.position());
            final boolean hit = matched.contains(w);
            if (hit) subtracted++;
            if (b.placeholder()) {
                bump(placeholders, blockKey(b), "placeholder", hit);
            } else {
                bump(craft, blockKey(b), "block", hit);
            }
        }
        for (final Blueprint.Hatch h : blueprint.hatches()) {
            final Vec3i w = blueprint.world(h.position());
            final boolean hit = matched.contains(w);
            if (hit) subtracted++;
            bump(craft, hatchKey(h), "hatch", hit);
        }
        final Map<Vec3i, String> cells = new LinkedHashMap<>();
        for (final Blueprint.Ae2Edge edge : blueprint.ae2Edges()) {
            final String key = ae2Key(edge);
            for (final Vec3i local : edge.path()) {
                cells.putIfAbsent(blueprint.world(local), key);
            }
        }
        for (final Map.Entry<Vec3i, String> e : cells.entrySet()) {
            final boolean hit = matched.contains(e.getKey());
            if (hit) subtracted++;
            bump(craft, e.getValue(), "ae2", hit);
        }
        return new Report(lines(craft, false), lines(placeholders, true), subtracted);
    }

    private static void bump(final Map<String, Acc> into, final String name, final String group,
        final boolean matched) {
        final Acc acc = into.computeIfAbsent(name, k -> new Acc(group));
        acc.needed++;
        if (!matched) acc.remaining++;
    }

    private static List<Line> lines(final Map<String, Acc> map, final boolean placeholder) {
        final List<Line> out = new ArrayList<>();
        for (final Map.Entry<String, Acc> e : map.entrySet()) {
            out.add(new Line(e.getKey(), e.getValue().group, e.getValue().needed, e.getValue().remaining, placeholder));
        }
        out.sort(
            Comparator.comparing(Line::group)
                .thenComparing(Line::name));
        return out;
    }

    private static String blockKey(final Blueprint.Block b) {
        final String id = b.registryName() == null || b.registryName()
            .isBlank() ? "unknown block" : b.registryName();
        return b.meta() == 0 ? id : id + ":" + b.meta();
    }

    private static String hatchKey(final Blueprint.Hatch h) {
        final String role = h.role()
            .id();
        if (h.registryName() != null && !h.registryName()
            .isBlank()) {
            final String id = h.meta() == 0 ? h.registryName() : h.registryName() + ":" + h.meta();
            return role + " " + id;
        }
        return role + (h.tier() == null || h.tier()
            .isBlank() ? "" : " " + h.tier());
    }

    private static Set<Vec3i> matchedWorld(final Blueprint blueprint, @Nullable final BlueprintDiff diff) {
        if (diff == null) return Set.of();
        final java.util.LinkedHashSet<Vec3i> out = new java.util.LinkedHashSet<>();
        for (final Vec3i p : diff.matched()) out.add(diff.worldOf(p, blueprint));
        return out;
    }

    private static String ae2Key(final Blueprint.Ae2Edge edge) {
        final Ae2CableType type = Ae2CableType.parse(edge.cableType());
        final Ae2Color color = Ae2Color.parse(edge.cableColor());
        return "ae2 " + type.id() + " " + color.id();
    }

    private static final class Acc {

        final String group;
        int needed;
        int remaining;

        Acc(final String group) {
            this.group = group;
        }
    }
}
