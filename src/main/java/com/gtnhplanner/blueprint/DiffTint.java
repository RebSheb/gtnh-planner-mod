package com.gtnhplanner.blueprint;

/**
 * How a planned block should look against a live build. RGB is 0xRRGGBB for world outlines; matched may be hidden
 * instead of green.
 */
public enum DiffTint {

    MATCHED(0x3DDC84, true),
    MISSING(0x4DD0E1, false),
    WRONG(0xFFB300, false),
    OBSTACLE(0xE53935, false);

    private final int rgb;
    private final boolean hideable;

    DiffTint(final int rgb, final boolean hideable) {
        this.rgb = rgb;
        this.hideable = hideable;
    }

    public int rgb() {
        return rgb;
    }

    /** Matched blocks can be left undrawn so only what still needs work shows. */
    public boolean hideable() {
        return hideable;
    }
}
