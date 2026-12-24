package com.gtnhplanner.blueprint;

/** An integer block position in a blueprint, relative to origin or in world space. */
public record Vec3i(int x, int y, int z) {

    public Vec3i plus(final Vec3i other) {
        return new Vec3i(x + other.x, y + other.y, z + other.z);
    }

    public int manhattan(final Vec3i other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y) + Math.abs(z - other.z);
    }
}
