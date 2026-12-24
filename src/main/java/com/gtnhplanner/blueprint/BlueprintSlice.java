package com.gtnhplanner.blueprint;

import javax.annotation.Nullable;

/**
 * Y-layer filter for hologram ghosts and hatch markers. {@code null} slice means every layer.
 */
public final class BlueprintSlice {

    private BlueprintSlice() {}

    public static boolean shows(@Nullable final Integer sliceY, final int worldY) {
        return sliceY == null || sliceY == worldY;
    }

    /**
     * {@code all} clears the filter; {@code up}/{@code down} steps one block from {@code current} (or {@code playerY}
     * when none); a number is an absolute world Y.
     */
    @Nullable
    public static Integer apply(@Nullable final Integer current, final String arg, final int playerY, final int minY,
        final int maxY) {
        if (arg == null || arg.isBlank() || "all".equalsIgnoreCase(arg.trim())) return null;
        final String t = arg.trim()
            .toLowerCase();
        final int base = current == null ? clamp(playerY, minY, maxY) : current;
        if ("up".equals(t) || "+".equals(t)) return clamp(base + 1, minY, maxY);
        if ("down".equals(t) || "-".equals(t)) return clamp(base - 1, minY, maxY);
        try {
            return clamp(Integer.parseInt(t), minY, maxY);
        } catch (final NumberFormatException e) {
            throw new IllegalArgumentException("Need Y, all, up or down.");
        }
    }

    public static String label(@Nullable final Integer sliceY) {
        return sliceY == null ? "Y all" : "Y " + sliceY;
    }

    private static int clamp(final int v, final int min, final int max) {
        return Math.max(min, Math.min(max, v));
    }
}
