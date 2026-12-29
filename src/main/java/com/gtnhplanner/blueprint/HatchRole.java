package com.gtnhplanner.blueprint;

/**
 * Hatch and bus roles a blueprint seat can hold. Ids are Blueprint v1 ({@code input_bus}, {@code energy_hatch}, …).
 * Pipe routing still uses only the item/fluid four.
 */
public enum HatchRole {

    FLUID_IN("input_hatch", 0),
    FLUID_OUT("output_hatch", 1),
    ITEM_IN("input_bus", 2),
    ITEM_OUT("output_bus", 3),
    ENERGY("energy_hatch", 4),
    DYNAMO("dynamo_hatch", 5),
    MAINTENANCE("maintenance_hatch", 6),
    MUFFLER("muffler_hatch", 7),
    ME_ITEM_IN("me_input_bus", 8),
    ME_ITEM_OUT("me_output_bus", 9),
    ME_FLUID_IN("me_input_hatch", 10),
    ME_FLUID_OUT("me_output_hatch", 11),
    OTHER("other", -1);

    /** Seat bits walked by structure scan; {@link #OTHER} is not a seat. */
    public static final int KIND_COUNT = 12;

    private final String id;
    private final int bitIndex;

    HatchRole(final String id, final int bitIndex) {
        this.id = id;
        this.bitIndex = bitIndex;
    }

    public String id() {
        return id;
    }

    public int bitIndex() {
        return bitIndex;
    }

    public int bit() {
        return bitIndex < 0 ? 0 : 1 << bitIndex;
    }

    public boolean fluid() {
        return this == FLUID_IN || this == FLUID_OUT || this == ME_FLUID_IN || this == ME_FLUID_OUT;
    }

    public boolean output() {
        return this == ITEM_OUT || this == FLUID_OUT || this == ME_ITEM_OUT || this == ME_FLUID_OUT || this == DYNAMO;
    }

    public boolean me() {
        return this == ME_ITEM_IN || this == ME_ITEM_OUT || this == ME_FLUID_IN || this == ME_FLUID_OUT;
    }

    /** The ME bus or hatch that occupies the same seat as this pipe hatch, or this role if it has none. */
    public HatchRole meVariant() {
        return switch (this) {
            case ITEM_IN -> ME_ITEM_IN;
            case ITEM_OUT -> ME_ITEM_OUT;
            case FLUID_IN -> ME_FLUID_IN;
            case FLUID_OUT -> ME_FLUID_OUT;
            default -> this;
        };
    }

    /** The item/fluid seat this ME role sits in, or this role. */
    public HatchRole seatRole() {
        return switch (this) {
            case ME_ITEM_IN -> ITEM_IN;
            case ME_ITEM_OUT -> ITEM_OUT;
            case ME_FLUID_IN -> FLUID_IN;
            case ME_FLUID_OUT -> FLUID_OUT;
            default -> this;
        };
    }

    /**
     * Whether a structure seat whose {@code bits} came from {@link com.gtnhplanner.logistics.HatchKind} will take this
     * role. An ME bus is allowed on a matching item/fluid seat even when the definition did not name ME separately.
     */
    public boolean takes(final int bits) {
        if (bitIndex < 0) return bits == 0;
        if ((bits & bit()) != 0) return true;
        final HatchRole seat = seatRole();
        return seat != this && (bits & seat.bit()) != 0;
    }

    public static HatchRole parse(final String text) {
        if (text == null || text.isBlank()) return ITEM_IN;
        final String t = text.trim()
            .toLowerCase()
            .replace('-', '_')
            .replace(' ', '_');
        return switch (t) {
            case "input_bus", "item_in", "inputbus" -> ITEM_IN;
            case "output_bus", "item_out", "outputbus" -> ITEM_OUT;
            case "input_hatch", "fluid_in", "inputhatch" -> FLUID_IN;
            case "output_hatch", "fluid_out", "outputhatch" -> FLUID_OUT;
            case "energy_hatch", "energy", "energy_in" -> ENERGY;
            case "dynamo_hatch", "dynamo", "energy_out" -> DYNAMO;
            case "maintenance_hatch", "maintenance" -> MAINTENANCE;
            case "muffler_hatch", "muffler" -> MUFFLER;
            case "me_input_bus", "me_item_in" -> ME_ITEM_IN;
            case "me_output_bus", "me_item_out" -> ME_ITEM_OUT;
            case "me_input_hatch", "me_fluid_in" -> ME_FLUID_IN;
            case "me_output_hatch", "me_fluid_out" -> ME_FLUID_OUT;
            case "other" -> OTHER;
            default -> OTHER;
        };
    }

    public static HatchRole ofBitIndex(final int index) {
        for (final HatchRole role : values()) if (role.bitIndex == index) return role;
        return ITEM_IN;
    }

    /** Player-facing hatch-picker row. */
    public String label() {
        return switch (this) {
            case ITEM_IN -> "Input Bus";
            case ITEM_OUT -> "Output Bus";
            case FLUID_IN -> "Input Hatch";
            case FLUID_OUT -> "Output Hatch";
            case ENERGY -> "Energy Hatch";
            case DYNAMO -> "Dynamo Hatch";
            case MAINTENANCE -> "Maintenance Hatch";
            case MUFFLER -> "Muffler Hatch";
            case ME_ITEM_IN -> "ME Input Bus";
            case ME_ITEM_OUT -> "ME Output Bus";
            case ME_FLUID_IN -> "ME Input Hatch";
            case ME_FLUID_OUT -> "ME Output Hatch";
            case OTHER -> "Other";
        };
    }
}
