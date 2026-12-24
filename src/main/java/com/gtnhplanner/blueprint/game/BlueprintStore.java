package com.gtnhplanner.blueprint.game;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;

import com.gtnhplanner.blueprint.Blueprint;
import com.gtnhplanner.blueprint.BlueprintDiff;
import com.gtnhplanner.blueprint.BlueprintJson;
import com.gtnhplanner.blueprint.BlueprintNames;

/**
 * File drop folder: {@code .minecraft/config/gtnhplanner/blueprints/}. Names are validated so a load cannot leave it.
 */
public final class BlueprintStore {

    private BlueprintStore() {}

    public static Path dir() {
        return Minecraft.getMinecraft().mcDataDir.toPath()
            .resolve("config")
            .resolve("gtnhplanner")
            .resolve("blueprints");
    }

    public static Path ensureDir() throws IOException {
        final Path dir = dir();
        Files.createDirectories(dir);
        return dir;
    }

    public static List<String> list() {
        final Path dir = dir();
        if (!Files.isDirectory(dir)) return List.of();
        final List<String> out = new ArrayList<>();
        try (final var stream = Files.list(dir)) {
            stream.filter(
                p -> p.getFileName()
                    .toString()
                    .endsWith(".json")
                    && !p.getFileName()
                        .toString()
                        .endsWith(".diff.json"))
                .map(
                    p -> p.getFileName()
                        .toString())
                .filter(BlueprintNames::safe)
                .sorted()
                .forEach(out::add);
        } catch (final IOException ignored) {}
        return out;
    }

    @Nullable
    public static Blueprint read(final String name) throws IOException {
        final Path file = BlueprintNames.resolve(dir(), name);
        if (file == null || !Files.isRegularFile(file)) return null;
        return BlueprintJson.parse(Files.readString(file, StandardCharsets.UTF_8));
    }

    @Nullable
    public static BlueprintDiff readDiff(final String name) {
        final Path file = BlueprintNames.diffFile(dir(), name);
        if (file == null || !Files.isRegularFile(file)) return BlueprintDiff.none();
        try {
            return BlueprintDiff.parse(Files.readString(file, StandardCharsets.UTF_8));
        } catch (final IOException e) {
            return BlueprintDiff.none();
        }
    }

    public static Path write(final String name, final Blueprint blueprint) throws IOException {
        final Path dir = ensureDir();
        final Path file = BlueprintNames.resolve(dir, name);
        if (file == null) throw new IOException("That name is not a safe file name.");
        Files.writeString(file, BlueprintJson.write(blueprint), StandardCharsets.UTF_8);
        return file;
    }
}
