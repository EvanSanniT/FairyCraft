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
        var missing = new java.util.ArrayList<String>();
        AutoBackup.zip(world, out, missing);
        assertEquals(java.util.List.of(), missing, "a file that is gone is no loss");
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
        assertThrows(IOException.class, () -> AutoBackup.zip(dir.resolve("no-world"), out, new java.util.ArrayList<>()));
        try (var left = Files.list(dir)) {
            assertEquals(0, left.count());
        }
    }

    @Test
    void aBackupWithAHoleSaysSoAndKeepsTheGoodOnes(@TempDir Path dir) throws IOException {
        Path backups = Files.createDirectories(dir.resolve("backups"));
        for (int i = 1; i <= 3; i++) Files.writeString(backups.resolve("auto-world-" + i + ".zip"), "good");
        Path out = Files.writeString(backups.resolve("auto-world-4.zip"), "holes");
        Path done = AutoBackup.finished(backups, out, java.util.List.of("region/r.0.0.mca"), 2);
        assertEquals("auto-world-4-INCOMPLETE.zip", done.getFileName().toString());
        try (var left = Files.list(backups)) {
            assertEquals(4, left.count(), "no good backup goes for one with holes");
        }
        Path next = Files.writeString(backups.resolve("auto-world-5.zip"), "good");
        assertEquals(next, AutoBackup.finished(backups, next, java.util.List.of(), 2));
        try (var left = Files.list(backups)) {
            assertEquals(java.util.List.of("auto-world-3.zip", "auto-world-4-INCOMPLETE.zip", "auto-world-5.zip"),
                    left.map(p -> p.getFileName().toString()).sorted().toList());
        }
    }

    @Test
    void anUnreadableFileIsReported(@TempDir Path dir) throws IOException {
        Path world = Files.createDirectories(dir.resolve("world"));
        Files.writeString(world.resolve("level.dat"), "level");
        Path locked = Files.writeString(world.resolve("secret.dat"), "x");
        Files.setPosixFilePermissions(locked, java.util.Set.of());
        org.junit.jupiter.api.Assumptions.assumeFalse(Files.isReadable(locked), "root reads everything");
        var missing = new java.util.ArrayList<String>();
        AutoBackup.copy(world, dir.resolve("copy"), missing);
        assertEquals(java.util.List.of("secret.dat"), missing);
    }

    @Test
    void whatComesOutOfABackupIsTheWorld(@TempDir Path dir) throws IOException {
        Path world = Files.createDirectories(dir.resolve("world"));
        var rnd = new java.util.Random(7);
        for (String n : new String[] {"level.dat", "region/r.0.0.mca", "region/r.-1.0.mca", "data/arcaneguilds_guilds.dat", "playerdata/a.dat"}) {
            byte[] some = new byte[200_000 + rnd.nextInt(100_000)];
            rnd.nextBytes(some);
            Files.createDirectories(world.resolve(n).getParent());
            Files.write(world.resolve(n), some);
        }
        var missing = new java.util.ArrayList<String>();
        AutoBackup.copy(world, dir.resolve("auto-x.copy/world"), missing);
        Path out = dir.resolve("auto-x.zip");
        AutoBackup.zip(dir.resolve("auto-x.copy/world"), out, missing);
        assertTrue(missing.isEmpty());
        int n = 0;
        try (var zip = new ZipFile(out.toFile())) {
            for (var e : java.util.Collections.list(zip.entries())) {
                assertArrayEquals(Files.readAllBytes(dir.resolve(e.getName())), zip.getInputStream(e).readAllBytes(), e.getName());
                n++;
            }
        }
        assertEquals(5, n);
        AutoBackup.sweep(dir);
        assertFalse(Files.exists(dir.resolve("auto-x.copy")), "a copy left by a crash goes");
    }

    @Test
    void halfWrittenBackupsGoAndTheNewestIsFound(@TempDir Path dir) throws IOException {
        assertEquals(0, AutoBackup.newest(dir.resolve("none")));
        AutoBackup.sweep(dir.resolve("none"));
        for (String n : new String[] {"auto-world-1.zip", "auto-world-2.zip", "auto-world-3.zip.part", "world-9.zip", "mine.part"})
            Files.writeString(dir.resolve(n), n);
        Files.setLastModifiedTime(dir.resolve("auto-world-1.zip"), java.nio.file.attribute.FileTime.fromMillis(1_000_000));
        Files.setLastModifiedTime(dir.resolve("auto-world-2.zip"), java.nio.file.attribute.FileTime.fromMillis(2_000_000));
        assertEquals(2_000_000, AutoBackup.newest(dir));
        AutoBackup.sweep(dir);
        assertFalse(Files.exists(dir.resolve("auto-world-3.zip.part")));
        try (var left = Files.list(dir)) {
            assertEquals(4, left.count(), "nobody else's files go");
        }
    }
}
