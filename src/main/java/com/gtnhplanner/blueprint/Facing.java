package com.gtnhplanner.blueprint;

/**
 * Horizontal facing used in Blueprint v1 JSON. The planner's placements store the same compass as
 * {@code 0=SOUTH, 1=WEST, 2=NORTH, 3=EAST}.
 */
public enum Facing {

    SOUTH(0),
    WEST(1),
    NORTH(2),
    EAST(3);

    private final int index;

    Facing(final int index) {
        this.index = index;
    }

    /** The planner's world-link facing: 0 south, 1 west, 2 north, 3 east. */
    public int index() {
        return index;
    }

    public static Facing ofIndex(final int index) {
        return switch (index & 3) {
            case 1 -> WEST;
            case 2 -> NORTH;
            case 3 -> EAST;
            default -> SOUTH;
        };
    }

    /** Missing or unknown names are south, the planner's default for older placements. */
    public static Facing parse(final String text) {
        if (text == null || text.isBlank()) return SOUTH;
        return switch (text.trim()
            .toUpperCase()) {
            case "WEST", "W" -> WEST;
            case "NORTH", "N" -> NORTH;
            case "EAST", "E" -> EAST;
            case "SOUTH", "S" -> SOUTH;
            default -> SOUTH;
        };
    }
}
