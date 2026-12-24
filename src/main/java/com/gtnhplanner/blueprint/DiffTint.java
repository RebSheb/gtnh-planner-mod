package com.gtnhplanner.blueprint;

/**
 * How a planned block should look against a live build. RGB is 0xRRGGBB for world outlines; matched may be hidden
 * instead of green. Placeholders and unloaded chunks are never a mismatch tint.
 */
public enum DiffTint {

    MATCHED(0x3DDC84, true, false),
    MISSING(0x4DD0E1, false, false),
    WRONG(0xFFB300, false, false),
    OBSTACLE(0xE53935, false, false),
    /** Planned cell whose block id is a placeholder — muted grey, dashed, not a mismatch. */
    PLACEHOLDER(0x9E9E9E, false, true),
    /** Server chunk was not loaded when the sidecar was written — muted slate/violet outline. */
    UNLOADED(0x7E57C2, false, false);

    private final int rgb;
    private final boolean hideable;
    private final boolean dashed;

    DiffTint(final int rgb, final boolean hideable, final boolean dashed) {
        this.rgb = rgb;
        this.hideable = hideable;
        this.dashed = dashed;
    }

    public int rgb() {
        return rgb;
    }

    /** Matched blocks can be left undrawn so only what still needs work shows. */
    public boolean hideable() {
        return hideable;
    }

    /** Placeholder ghosts use a dashed outline so they never read as red/amber mismatch. */
    public boolean dashed() {
        return dashed;
    }
}
