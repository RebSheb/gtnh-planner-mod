package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BlueprintNamesTest {

    @Test
    void acceptsAPlainBasename(@TempDir final Path dir) {
        assertTrue(BlueprintNames.safe("ore-line"));
        assertTrue(BlueprintNames.safe("ore-line.json"));
        assertEquals("ore-line.json", BlueprintNames.resolveName("ore-line"));
        assertEquals(
            dir.resolve("ore-line.json")
                .toAbsolutePath()
                .normalize(),
            BlueprintNames.resolve(dir, "ore-line.json"));
        assertEquals(
            dir.resolve("ore-line.diff.json")
                .toAbsolutePath()
                .normalize(),
            BlueprintNames.diffFile(dir, "ore-line"));
    }

    @Test
    void rejectsTraversalAndSeparators() {
        assertFalse(BlueprintNames.safe("../secret"));
        assertFalse(BlueprintNames.safe("a/b"));
        assertFalse(BlueprintNames.safe("a\\\\b"));
        assertFalse(BlueprintNames.safe(""));
        assertFalse(BlueprintNames.safe(".hidden"));
        assertNull(BlueprintNames.resolve(Path.of("/tmp"), "../x"));
        assertNull(BlueprintNames.resolveName("ore-line.diff.json"));
    }
}
