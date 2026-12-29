package com.gtnhplanner.blueprint.game;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;

import com.gtnhplanner.blueprint.Blueprint;
import com.gtnhplanner.blueprint.BlueprintNames;
import com.gtnhplanner.blueprint.SchematicPack;

/**
 * Writes a Schematica-compatible {@code .schematic} beside the blueprint JSON. Skips cells whose registry name is not
 * in this client's {@code Block.blockRegistry}.
 */
public final class SchematicExport {

    private SchematicExport() {}

    public static Path write(final String name, final Blueprint blueprint) throws IOException {
        final Path dir = BlueprintStore.ensureDir();
        final Path json = BlueprintNames.resolve(dir, name);
        if (json == null) throw new IOException("Need a safe file name.");
        final String fileName = json.getFileName()
            .toString()
            .replace(".json", ".schematic");
        final Path out = dir.resolve(fileName);
        final List<SchematicPack.Cell> cells = new ArrayList<>();
        for (final Blueprint.Block b : blueprint.blocks()) {
            final int id = idOf(b.registryName());
            if (id < 0) continue;
            cells.add(new SchematicPack.Cell(b.x(), b.y(), b.z(), id, b.meta() & 0xF));
        }
        for (final Blueprint.Hatch h : blueprint.hatches()) {
            final int id = idOf(h.registryName());
            if (id < 0) continue;
            cells.add(
                new SchematicPack.Cell(
                    h.position()
                        .x(),
                    h.position()
                        .y(),
                    h.position()
                        .z(),
                    id,
                    h.meta() & 0xF));
        }
        final SchematicPack.Schematic s = SchematicPack.pack(cells);
        final NBTTagCompound tag = new NBTTagCompound();
        tag.setShort("Width", (short) s.width());
        tag.setShort("Height", (short) s.height());
        tag.setShort("Length", (short) s.length());
        tag.setByteArray("Blocks", s.blocks());
        tag.setByteArray("Data", s.data());
        if (s.addBlocks().length > 0) tag.setByteArray("AddBlocks", s.addBlocks());
        tag.setInteger("WEOffsetX", s.weOffX());
        tag.setInteger("WEOffsetY", s.weOffY());
        tag.setInteger("WEOffsetZ", s.weOffZ());
        tag.setString("Materials", "Alpha");
        CompressedStreamTools.writeCompressed(tag, Files.newOutputStream(out));
        return out;
    }

    private static int idOf(final String registryName) {
        if (registryName == null || registryName.isBlank()) return -1;
        try {
            final Object o = Block.blockRegistry.getObject(registryName);
            if (!(o instanceof final Block block) || block == Blocks.air) return -1;
            return Block.getIdFromBlock(block);
        } catch (final RuntimeException e) {
            return -1;
        }
    }
}
