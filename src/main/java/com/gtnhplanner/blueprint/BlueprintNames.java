package com.gtnhplanner.blueprint;

import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

/**
 * Safe file names under a blueprints folder: a basename only, never a path. Rejects {@code ..}, separators and empty
 * names so a dropped file cannot leave the folder.
 */
public final class BlueprintNames {

    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,120}");
    private static final Pattern TRAVERSAL = Pattern.compile("\\.\\.|[\\\\/]|\\x00");

    private BlueprintNames() {}

    /** True when {@code name} is a single safe file name (with or without {@code .json}). */
    public static boolean safe(final String name) {
        return resolveName(name) != null;
    }

    /**
     * The file under {@code dir} for this name, or null when the name is not a safe basename. Always stays inside
     * {@code dir}.
     */
    @Nullable
    public static Path resolve(final Path dir, final String name) {
        final String file = resolveName(name);
        if (file == null || dir == null) return null;
        final Path root = dir.toAbsolutePath()
            .normalize();
        final Path out = root.resolve(file)
            .normalize();
        if (!out.startsWith(root)) return null;
        return out;
    }

    /** {@code name.json} when the name is safe, else null. */
    @Nullable
    public static String resolveName(final String name) {
        if (name == null) return null;
        String trimmed = name.trim();
        if (trimmed.isEmpty() || TRAVERSAL.matcher(trimmed)
            .find()) return null;
        if (trimmed.toLowerCase(Locale.ROOT)
            .endsWith(".diff.json")) return null;
        if (trimmed.toLowerCase(Locale.ROOT)
            .endsWith(".json")) trimmed = trimmed.substring(0, trimmed.length() - 5);
        if (!SAFE.matcher(trimmed)
            .matches()) return null;
        return trimmed + ".json";
    }

    /** The stem without {@code .json}, or null when the name is not safe. */
    @Nullable
    public static String stem(final String name) {
        final String file = resolveName(name);
        return file == null ? null : file.substring(0, file.length() - 5);
    }

    /** Sidecar {@code <stem>.diff.json} next to a blueprint file, or null when the name is not safe. */
    @Nullable
    public static Path diffFile(final Path dir, final String name) {
        final String stem = stem(name);
        if (stem == null || dir == null) return null;
        final Path root = dir.toAbsolutePath()
            .normalize();
        final Path out = root.resolve(stem + ".diff.json")
            .normalize();
        return out.startsWith(root) ? out : null;
    }
}
