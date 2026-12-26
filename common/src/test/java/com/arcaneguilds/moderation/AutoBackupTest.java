package com.arcaneguilds.moderation;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeSet;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AutoBackupTest {
    @Test
    void aFileThatCantBeReadDoesNotStopTheBackup(@TempDir Path dir) throws IOException {
        Path world = Files.createDirectories(dir.resolve("world"));
        Files.createDirectories(world.resolve("playerdata"));
        Files.writeString(world.resolve("level.dat"), "level");
        Files.writeString(world.resolve("session.lock"), "lock");
        Files.writeString(world.resolve("playerdata/a.dat"), "a");
        // A save that was replaced while the world was being listed: the name is there, the file isn't.
        Files.createSymbolicLink(world.resolve("playerdata/gone.dat"), world.resolve("nowhere"));
        Path out = dir.resolve("auto-world-1.zip");
        AutoBackup.zip(world, out);
        try (var zip = new ZipFile(out.toFile())) {
            var names = new TreeSet<String>();
            zip.stream().forEach(e -> names.add(e.getName()));
            assertTrue(names.contains("world/level.dat") && names.contains("world/playerdata/a.dat"), names.toString());
            assertFalse(names.contains("world/session.lock"));
        }
        assertFalse(Files.exists(dir.resolve("auto-world-1.zip.part")));
    }

    @Test
    void aFailedBackupLeavesNothingBehind(@TempDir Path dir) throws IOException {
        Path out = dir.resolve("auto-world-1.zip");
        assertThrows(IOException.class, () -> AutoBackup.zip(dir.resolve("no-world"), out));
        try (var left = Files.list(dir)) {
            assertEquals(0, left.count());
        }
    }
}
