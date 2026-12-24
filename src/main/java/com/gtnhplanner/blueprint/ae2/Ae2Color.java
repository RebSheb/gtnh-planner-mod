package com.gtnhplanner.blueprint.ae2;

/**
 * AE2 cable colours. Fluix joins every colour; two different dyed colours must not touch orthogonally or the networks
 * merge.
 */
public enum Ae2Color {

    FLUIX,
    WHITE,
    ORANGE,
    MAGENTA,
    LIGHT_BLUE,
    YELLOW,
    LIME,
    PINK,
    GRAY,
    LIGHT_GRAY,
    CYAN,
    PURPLE,
    BLUE,
    BROWN,
    GREEN,
    RED,
    BLACK;

    public boolean fluix() {
        return this == FLUIX;
    }

    /** Blueprint v1 lowercase name. Fluix is AE2's transparent / uncoloured cable. */
    public String id() {
        return name().toLowerCase();
    }

    /**
     * Whether this cable may sit on a block face next to {@code other}. Fluix joins all; the same dye joins itself;
     * different dyes must not touch.
     */
    public boolean connectsTo(final Ae2Color other) {
        if (other == null || this == other) return true;
        return fluix() || other.fluix();
    }

    public static Ae2Color parse(final String text) {
        if (text == null || text.isBlank()) return FLUIX;
        final String t = text.trim()
            .toUpperCase()
            .replace('-', '_')
            .replace(' ', '_');
        return switch (t) {
            case "WHITE" -> WHITE;
            case "ORANGE" -> ORANGE;
            case "MAGENTA" -> MAGENTA;
            case "LIGHT_BLUE", "LIGHTBLUE" -> LIGHT_BLUE;
            case "YELLOW" -> YELLOW;
            case "LIME" -> LIME;
            case "PINK" -> PINK;
            case "GRAY", "GREY" -> GRAY;
            case "LIGHT_GRAY", "LIGHT_GREY", "SILVER" -> LIGHT_GRAY;
            case "CYAN" -> CYAN;
            case "PURPLE" -> PURPLE;
            case "BLUE" -> BLUE;
            case "BROWN" -> BROWN;
            case "GREEN" -> GREEN;
            case "RED" -> RED;
            case "BLACK" -> BLACK;
            case "FLUIX", "TRANSPARENT", "UNCOLOURED", "UNCOLORED", "NONE" -> FLUIX;
            default -> FLUIX;
        };
    }

    public int rgb() {
        return switch (this) {
            case FLUIX -> 0xB266FF;
            case WHITE -> 0xF0F0F0;
            case ORANGE -> 0xF9801D;
            case MAGENTA -> 0xC74EBD;
            case LIGHT_BLUE -> 0x3AB3DA;
            case YELLOW -> 0xFED83D;
            case LIME -> 0x80C71F;
            case PINK -> 0xF38BAA;
            case GRAY -> 0x474F52;
            case LIGHT_GRAY -> 0x9D9D97;
            case CYAN -> 0x169C9C;
            case PURPLE -> 0x8932B8;
            case BLUE -> 0x3C44AA;
            case BROWN -> 0x835432;
            case GREEN -> 0x5E7C16;
            case RED -> 0xB02E26;
            case BLACK -> 0x1D1D21;
        };
    }
}
