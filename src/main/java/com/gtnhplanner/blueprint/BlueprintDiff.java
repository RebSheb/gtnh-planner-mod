package com.gtnhplanner.blueprint;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Optional sidecar {@code <stem>.diff.json}: planned vs built blocks. Missing is fine; the hologram then draws every
 * ghost the same. Aligns with agentbridge-474cf22: HTTP {@code {ok,data}} unwraps, {@code coordinateSpace} describes
 * the blueprint (not the rows), and row {@code x,y,z} is already world unless {@code rowCoordinateSpace} or a legacy
 * relative sidecar says otherwise. Flat {@code registryName}/{@code actualRegistryName} fill {@link Spec}.
 */
public record BlueprintDiff(List<Hit> matchedHits, List<Hit> missingHits, List<Hit> wrongHits,
    List<Hit> extraObstacleHits, List<Hit> placeholderHits, List<Hit> unloadedHits, @Nullable String summary,
    boolean syntheticFixture, @Nullable String ae2LiveChannelsNote, String coordinateSpace) {

    public BlueprintDiff {
        matchedHits = copy(matchedHits);
        missingHits = copy(missingHits);
        wrongHits = copy(wrongHits);
        extraObstacleHits = copy(extraObstacleHits);
        placeholderHits = copy(placeholderHits);
        unloadedHits = copy(unloadedHits);
        coordinateSpace = Blueprint.RELATIVE.equalsIgnoreCase(coordinateSpace) ? Blueprint.RELATIVE : Blueprint.WORLD;
    }

    public record Spec(@Nullable String registryName, int meta) {}

    public record Hit(Vec3i position, @Nullable Spec expected, @Nullable Spec found, @Nullable String label,
        @Nullable String reason) {

        public Hit {
            position = position == null ? new Vec3i(0, 0, 0) : position;
        }
    }

    public static BlueprintDiff none() {
        return new BlueprintDiff(
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            null,
            false,
            null,
            Blueprint.WORLD);
    }

    public boolean relative() {
        return Blueprint.RELATIVE.equals(coordinateSpace);
    }

    /** Diff cell in the blueprint's world space. Relative sidecars are origin + local. */
    public Vec3i worldOf(final Vec3i position, final Blueprint blueprint) {
        if (position == null) return new Vec3i(0, 0, 0);
        return relative() && blueprint != null ? blueprint.world(position) : position;
    }

    public boolean empty() {
        return matchedHits.isEmpty() && missingHits.isEmpty()
            && wrongHits.isEmpty()
            && extraObstacleHits.isEmpty()
            && placeholderHits.isEmpty()
            && unloadedHits.isEmpty();
    }

    public List<Vec3i> matched() {
        return pos(matchedHits);
    }

    public List<Vec3i> missing() {
        return pos(missingHits);
    }

    public List<Vec3i> wrong() {
        return pos(wrongHits);
    }

    public List<Vec3i> extraObstacles() {
        return pos(extraObstacleHits);
    }

    public List<Vec3i> placeholders() {
        return pos(placeholderHits);
    }

    public List<Vec3i> unloaded() {
        return pos(unloadedHits);
    }

    public static BlueprintDiff parse(@Nullable final String json) {
        if (json == null || json.isBlank()) return none();
        final JsonElement rootEl;
        try {
            rootEl = new JsonParser().parse(json);
        } catch (final RuntimeException e) {
            return none();
        }
        if (!rootEl.isJsonObject()) return none();
        JsonObject o = rootEl.getAsJsonObject();
        if (o.has("ok") && o.get("ok")
            .isJsonPrimitive()) {
            if (!bool(o, "ok")) return none();
            if (o.has("data") && o.get("data")
                .isJsonObject()) o = o.getAsJsonObject("data");
        }
        return new BlueprintDiff(
            hits(o, "matched"),
            hits(o, "missing"),
            hits(o, "wrong"),
            hits(o, "extraObstacles"),
            hits(o, "placeholders"),
            hits(o, "unloaded"),
            text(o, "summary"),
            bool(o, "syntheticFixture"),
            text(o, "ae2LiveChannelsNote"),
            space(o));
    }

    /**
     * Tint for a world cell: extra/wrong/missing beat unloaded/placeholder/matched. Null when this diff says nothing.
     */
    @Nullable
    public DiffTint tint(final Vec3i world) {
        return index().get(world);
    }

    @Nullable
    public Hit hit(final Vec3i world) {
        final Map<Vec3i, Hit> map = new LinkedHashMap<>();
        putHits(map, matchedHits);
        putHits(map, placeholderHits);
        putHits(map, unloadedHits);
        putHits(map, missingHits);
        putHits(map, wrongHits);
        putHits(map, extraObstacleHits);
        return map.get(world);
    }

    public Map<Vec3i, DiffTint> index() {
        return index(null);
    }

    /** Tint keys in world space when this sidecar is relative to {@code blueprint}. */
    public Map<Vec3i, DiffTint> index(@Nullable final Blueprint blueprint) {
        final Map<Vec3i, DiffTint> out = new LinkedHashMap<>();
        putTint(out, matched(), DiffTint.MATCHED, blueprint, false);
        putTint(out, placeholders(), DiffTint.PLACEHOLDER, blueprint, true);
        putTint(out, unloaded(), DiffTint.UNLOADED, blueprint, true);
        putTint(out, missing(), DiffTint.MISSING, blueprint, true);
        putTint(out, wrong(), DiffTint.WRONG, blueprint, true);
        putTint(out, extraObstacles(), DiffTint.OBSTACLE, blueprint, true);
        return out;
    }

    private void putTint(final Map<Vec3i, DiffTint> out, final List<Vec3i> cells, final DiffTint tint,
        @Nullable final Blueprint blueprint, final boolean overwrite) {
        for (final Vec3i p : cells) {
            final Vec3i key = worldOf(p, blueprint);
            if (overwrite) out.put(key, tint);
            else out.putIfAbsent(key, tint);
        }
    }

    private static void putHits(final Map<Vec3i, Hit> map, final List<Hit> hits) {
        for (final Hit h : hits) map.put(h.position(), h);
    }

    private static List<Hit> copy(final List<Hit> hits) {
        return hits == null ? List.of() : List.copyOf(hits);
    }

    private static List<Vec3i> pos(final List<Hit> hits) {
        final List<Vec3i> out = new ArrayList<>(hits.size());
        for (final Hit h : hits) out.add(h.position());
        return List.copyOf(out);
    }

    private static List<Hit> hits(final JsonObject o, final String key) {
        final List<Hit> out = new ArrayList<>();
        if (!o.has(key) || !o.get(key)
            .isJsonArray()) return out;
        for (final JsonElement el : o.getAsJsonArray(key)) {
            if (el.isJsonArray()) {
                final JsonArray a = el.getAsJsonArray();
                out.add(new Hit(new Vec3i(i(a, 0), i(a, 1), i(a, 2)), null, null, null, null));
            } else if (el.isJsonObject()) {
                final JsonObject p = el.getAsJsonObject();
                out.add(
                    new Hit(
                        new Vec3i(n(p, "x"), n(p, "y"), n(p, "z")),
                        expectedSpec(p),
                        foundSpec(p),
                        text(p, "label"),
                        text(p, "reason")));
            }
        }
        return out;
    }

    @Nullable
    private static Spec expectedSpec(final JsonObject p) {
        final Spec nested = spec(p, "expected");
        if (nested != null) return nested;
        final String name = text(p, "registryName");
        return name == null ? null : new Spec(name, n(p, "meta"));
    }

    @Nullable
    private static Spec foundSpec(final JsonObject p) {
        final Spec nested = spec(p, "found");
        if (nested != null) return nested;
        final String name = text(p, "actualRegistryName");
        return name == null ? null : new Spec(name, n(p, "actualMeta"));
    }

    @Nullable
    private static Spec spec(final JsonObject o, final String key) {
        if (!o.has(key) || o.get(key)
            .isJsonNull()) return null;
        try {
            final JsonElement el = o.get(key);
            if (!el.isJsonObject()) return null;
            final JsonObject s = el.getAsJsonObject();
            final String name = text(s, "registryName");
            return name == null && !s.has("meta") ? null : new Spec(name, n(s, "meta"));
        } catch (final RuntimeException e) {
            return null;
        }
    }

    private static int i(final JsonArray a, final int at) {
        if (at >= a.size()) return 0;
        try {
            return a.get(at)
                .getAsInt();
        } catch (final RuntimeException e) {
            return 0;
        }
    }

    private static int n(final JsonObject o, final String key) {
        if (!o.has(key)) return 0;
        try {
            return o.get(key)
                .getAsInt();
        } catch (final RuntimeException e) {
            return 0;
        }
    }

    @Nullable
    private static String text(final JsonObject o, final String key) {
        if (!o.has(key) || o.get(key)
            .isJsonNull()) return null;
        try {
            final JsonElement el = o.get(key);
            if (el.isJsonPrimitive()) return el.getAsString();
            if (el.isJsonObject() || el.isJsonArray()) return el.toString();
            return null;
        } catch (final RuntimeException e) {
            return null;
        }
    }

    private static boolean bool(final JsonObject o, final String key) {
        if (!o.has(key)) return false;
        try {
            return o.get(key)
                .getAsBoolean();
        } catch (final RuntimeException e) {
            return false;
        }
    }

    private static String space(final JsonObject o) {
        if (o.has("rowCoordinateSpace") && o.get("rowCoordinateSpace")
            .isJsonPrimitive()) {
            return Blueprint.RELATIVE.equalsIgnoreCase(text(o, "rowCoordinateSpace")) ? Blueprint.RELATIVE
                : Blueprint.WORLD;
        }
        if (worldRows(o)) return Blueprint.WORLD;
        final String raw = text(o, "coordinateSpace");
        return Blueprint.RELATIVE.equalsIgnoreCase(raw) ? Blueprint.RELATIVE : Blueprint.WORLD;
    }

    /**
     * agentbridge-474cf22: {@code coordinateSpace} is the blueprint's space; row xyz is already world. Detect that
     * shape so we never add origin a second time.
     */
    private static boolean worldRows(final JsonObject o) {
        if (o.has("coordinateNote") && !o.get("coordinateNote")
            .isJsonNull()) return true;
        if (o.has("counts") && o.get("counts")
            .isJsonObject()) return true;
        if (o.has("origin") && o.get("origin")
            .isJsonObject()
            && o.has("summary")
            && o.get("summary")
                .isJsonObject())
            return true;
        for (final String key : new String[] { "matched", "missing", "wrong", "placeholders", "unloaded",
            "extraObstacles" }) {
            if (!o.has(key) || !o.get(key)
                .isJsonArray()) continue;
            for (final JsonElement el : o.getAsJsonArray(key)) {
                if (!el.isJsonObject()) continue;
                final JsonObject p = el.getAsJsonObject();
                if (p.has("actualRegistryName") || p.has("actualMeta") || p.has("actualGtMetaId") || p.has("kind"))
                    return true;
            }
        }
        return false;
    }
}
