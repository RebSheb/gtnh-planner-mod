package com.gtnhplanner.blueprint.ae2;

/** AE2 cable kinds and how many channels they carry (GTNH Applied Energistics 2). */
public enum Ae2CableType {

    COVERED(8),
    SMART(8),
    DENSE(32),
    QUARTZ_FIBER(0),
    P2P(32);

    private final int channels;

    Ae2CableType(final int channels) {
        this.channels = channels;
    }

    public int channels() {
        return channels;
    }

    public String id() {
        return switch (this) {
            case COVERED -> "covered";
            case SMART -> "smart";
            case DENSE -> "dense";
            case QUARTZ_FIBER -> "quartz_fiber";
            case P2P -> "p2p";
        };
    }

    public static Ae2CableType parse(final String text) {
        if (text == null || text.isBlank()) return COVERED;
        return switch (text.trim()
            .toLowerCase()
            .replace('-', '_')) {
            case "smart" -> SMART;
            case "dense", "dense_smart", "dense_covered" -> DENSE;
            case "quartz_fiber", "quartzfibre", "quartz_fibre", "fiber" -> QUARTZ_FIBER;
            case "p2p" -> P2P;
            default -> COVERED;
        };
    }

    /**
     * Smallest cable that can carry {@code used} channels: covered/smart at 8, dense at 32. Fiber never carries any.
     */
    public static Ae2CableType forLoad(final int used) {
        if (used <= 0) return COVERED;
        if (used <= 8) return COVERED;
        return DENSE;
    }
}
