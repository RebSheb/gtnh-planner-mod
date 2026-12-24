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
 * ghost the same. Aligns with agentbridge-29c8471: {@code placeholders[]} and {@code unloaded[]} are first-class, and
 * optional {@code summary}, {@code syntheticFixture}, {@code ae2LiveChannelsNote} are tolerated.
 */
public record BlueprintDiff(List<Vec3i> matched, List<Vec3i> missing, List<Vec3i> wrong, List<Vec3i> extraObstacles,
    List<Vec3i> placeholders, List<Vec3i> unloaded, @Nullable String summary, boolean syntheticFixture,
    @Nullable String ae2LiveChannelsNote) {

    public BlueprintDiff {
        matched = matched == null ? List.of() : List.copyOf(matched);
        missing = missing == null ? List.of() : List.copyOf(missing);
        wrong = wrong == null ? List.of() : List.copyOf(wrong);
        extraObstacles = extraObstacles == null ? List.of() : List.copyOf(extraObstacles);
        placeholders = placeholders == null ? List.of() : List.copyOf(placeholders);
        unloaded = unloaded == null ? List.of() : List.copyOf(unloaded);
    }

    public static BlueprintDiff none() {
        return new BlueprintDiff(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), null, false, null);
    }

    public boolean empty() {
        return matched.isEmpty() && missing
            .isEmpty() && wrong.isEmpty() && extraObstacles.isEmpty() && placeholders.isEmpty() && unloaded.isEmpty();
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
        final JsonObject o = rootEl.getAsJsonObject();
        return new BlueprintDiff(
            vecs(o, "matched"),
            vecs(o, "missing"),
            vecs(o, "wrong"),
            vecs(o, "extraObstacles"),
            vecs(o, "placeholders"),
            vecs(o, "unloaded"),
            text(o, "summary"),
            bool(o, "syntheticFixture"),
            text(o, "ae2LiveChannelsNote"));
    }

    /**
     * Tint for a world cell: extra/wrong/missing beat unloaded/placeholder/matched. Null when this diff says nothing.
     */
    @Nullable
    public DiffTint tint(final Vec3i world) {
        return index().get(world);
    }

    public Map<Vec3i, DiffTint> index() {
        final Map<Vec3i, DiffTint> out = new LinkedHashMap<>();
        for (final Vec3i p : matched) out.putIfAbsent(p, DiffTint.MATCHED);
        for (final Vec3i p : placeholders) out.put(p, DiffTint.PLACEHOLDER);
        for (final Vec3i p : unloaded) out.put(p, DiffTint.UNLOADED);
        for (final Vec3i p : missing) out.put(p, DiffTint.MISSING);
        for (final Vec3i p : wrong) out.put(p, DiffTint.WRONG);
        for (final Vec3i p : extraObstacles) out.put(p, DiffTint.OBSTACLE);
        return out;
    }

    private static List<Vec3i> vecs(final JsonObject o, final String key) {
        final List<Vec3i> out = new ArrayList<>();
        if (!o.has(key) || !o.get(key)
            .isJsonArray()) return out;
        for (final JsonElement el : o.getAsJsonArray(key)) {
            if (el.isJsonArray()) {
                final JsonArray a = el.getAsJsonArray();
                out.add(new Vec3i(i(a, 0), i(a, 1), i(a, 2)));
            } else if (el.isJsonObject()) {
                final JsonObject p = el.getAsJsonObject();
                out.add(new Vec3i(n(p, "x"), n(p, "y"), n(p, "z")));
            }
        }
        return out;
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
}
