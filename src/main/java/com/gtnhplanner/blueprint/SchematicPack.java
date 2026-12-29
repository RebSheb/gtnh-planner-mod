package com.gtnhplanner.blueprint;

import java.util.List;

/**
 * Classic Schematica / MCEdit schematic volume from world cells. Numeric block ids are supplied by the caller (the
 * game's {@code Block.getIdFromBlock}); this pack never invents them. IDs above 255 go in the AddBlocks nibble array.
 */
public final class SchematicPack {

    private SchematicPack() {}

    public record Cell(int x, int y, int z, int blockId, int meta) {}

    public record Schematic(int width, int height, int length, byte[] blocks, byte[] data, byte[] addBlocks, int weOffX,
        int weOffY, int weOffZ) {}

    public static Schematic pack(final List<Cell> cells) {
        if (cells == null || cells.isEmpty()) {
            return new Schematic(1, 1, 1, new byte[1], new byte[1], new byte[0], 0, 0, 0);
        }
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        boolean extra = false;
        for (final Cell c : cells) {
            minX = Math.min(minX, c.x());
            minY = Math.min(minY, c.y());
            minZ = Math.min(minZ, c.z());
            maxX = Math.max(maxX, c.x());
            maxY = Math.max(maxY, c.y());
            maxZ = Math.max(maxZ, c.z());
            if ((c.blockId() & 0xFFF) > 255) extra = true;
        }
        final int w = maxX - minX + 1, h = maxY - minY + 1, d = maxZ - minZ + 1;
        final int n = w * h * d;
        final byte[] blocks = new byte[n];
        final byte[] data = new byte[n];
        final byte[] add = extra ? new byte[(n + 1) / 2] : new byte[0];
        for (final Cell c : cells) {
            final int i = (c.y() - minY) * w * d + (c.z() - minZ) * w + (c.x() - minX);
            final int id = c.blockId() & 0xFFF;
            blocks[i] = (byte) (id & 0xFF);
            data[i] = (byte) (c.meta() & 0xF);
            if (extra) {
                final int hi = (id >> 8) & 0xF;
                if ((i & 1) == 0) add[i / 2] = (byte) (add[i / 2] | hi);
                else add[i / 2] = (byte) (add[i / 2] | (hi << 4));
            }
        }
        return new Schematic(w, h, d, blocks, data, add, minX, minY, minZ);
    }
}
