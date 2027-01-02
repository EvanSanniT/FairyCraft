package com.arcaneguilds.moderation;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.zip.Deflater;
import java.nio.file.FileVisitResult;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Backups the server makes by itself (Evan, Dec 24 2026), for hosts such as Apex where {@code server/backup.sh} can't
 * be put on a timer. Every {@code hours} (6 by default) the world is saved, saving pauses while the world folder is
 * copied to {@code backups/auto-<world>-<time>.copy}, and then the copy is zipped in the background into
 * {@code backups/auto-<world>-<time>.zip} beside the server; the newest {@code keep} (4 by default) stay. Copying takes
 * a fraction of the time that zipping does, so a crash during a backup costs little. A backup that had to leave
 * something out is called {@code ...-INCOMPLETE.zip}, staff are told, and it never pushes out a good one. {@code /staff backup} makes one now and changes the timing.
 */
public final class AutoBackup {
    private AutoBackup() {}

    private static final Logger LOG = LogUtils.getLogger();
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    private static final String INCOMPLETE = "-INCOMPLETE.zip";
    public static final int DEFAULT_HOURS = 6, DEFAULT_KEEP = 4;

    private static volatile boolean running;
    private static long nextAt;

    public static boolean running() {
        return running;
    }

    public static void started(MinecraftServer server) {
        if (!server.isDedicatedServer()) {
            nextAt = Long.MAX_VALUE;                       // single player: the game's own world backups are enough
            return;
        }
        int hours = Settings.get(server).hours;
        if (!running) sweep(folder(server));
        nextAt = hours <= 0 ? Long.MAX_VALUE
                : ModerationRules.nextBackup(newest(folder(server)), hours, System.currentTimeMillis());
    }

    /** When the newest automatic backup was made, or 0 with none. Counting from it, a server that restarts often still backs up. */
    static long newest(Path dir) {
        long at = 0;
        try (var list = Files.list(dir)) {
            for (Path p : (Iterable<Path>) list::iterator)
                if (ours(p, ".zip") && !ours(p, INCOMPLETE)) at = Math.max(at, Files.getLastModifiedTime(p).toMillis());
        } catch (IOException | java.io.UncheckedIOException e) {
            return at;                                       // no folder yet: no backups yet
        }
        return at;
    }

    /** Half-written backups from a server that stopped in the middle of one: nothing else ever removes them. */
    static void sweep(Path dir) {
        try (var list = Files.list(dir)) {
            for (Path p : (Iterable<Path>) list::iterator) {
                if (ours(p, ".zip.part")) Files.deleteIfExists(p);
                else if (ours(p, ".copy")) delete(p);
            }
        } catch (java.nio.file.NoSuchFileException e) {
            return;
        } catch (IOException | java.io.UncheckedIOException e) {
            LOG.warn("FairyCraft backup: couldn't clear half-written backups ({})", e.toString());
        }
    }

    private static boolean ours(Path p, String ending) {
        String name = p.getFileName().toString();
        return name.startsWith("auto-") && name.endsWith(ending);
    }

    public static void reset() {
        nextAt = 0;
        running = false;
    }

    public static void tick(MinecraftServer server) {
        if (nextAt == 0 || server.getTickCount() % 200 != 0) return;
        if (System.currentTimeMillis() < nextAt) return;
        int hours = Settings.get(server).hours;
        nextAt = hours <= 0 ? Long.MAX_VALUE : System.currentTimeMillis() + hours * ModerationRules.HOUR;
        if (hours > 0) start(server, null);
    }

    static Path folder(MinecraftServer server) {
        return server.getServerDirectory().resolve("backups");
    }

    /** Starts a backup. Returns false if one is running already. */
    public static boolean start(MinecraftServer server, CommandSourceStack asker) {
        if (running) return false;
        running = true;
        broadcast(server, "Backing up the world. You may feel a short pause.");
        Map<ServerLevel, Boolean> wasOff = new HashMap<>();
        for (ServerLevel l : server.getAllLevels()) wasOff.put(l, l.noSave);
        try {
            BlockLog.flush(server);
            server.saveEverything(true, true, true);
            wasOff.keySet().forEach(l -> l.noSave = true);
        } catch (RuntimeException e) {
            LOG.error("FairyCraft backup failed: the world couldn't be saved first", e);
            resume(wasOff);
            finish(server, asker, name(server), new Result(-1, List.of()));
            return true;
        }
        Path world = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        Path dir = folder(server);
        String name = name(server);
        int keep = Settings.get(server).keep;
        CompletableFuture.supplyAsync(() -> {
            var back = new java.util.concurrent.atomic.AtomicBoolean();
            Runnable on = () -> {                            // whatever goes wrong, saving must come back on, once
                if (!back.getAndSet(true)) server.execute(() -> resume(wasOff));
            };
            Path copy = dir.resolve(name.substring(0, name.length() - ".zip".length()) + ".copy");
            try {
                Files.createDirectories(dir);
                var missing = new ArrayList<String>();
                Path from = world;
                if (Files.getFileStore(dir).getUsableSpace() > 2 * size(world)) {
                    copy(world, copy.resolve(world.getFileName().toString()), missing);
                    from = copy.resolve(world.getFileName().toString());
                    on.run();
                } else LOG.warn("FairyCraft backup: too little room for a copy, so saving stays off until the backup is done");
                zip(from, dir.resolve(name), missing);
                on.run();
                Path done = finished(dir, dir.resolve(name), missing, keep);
                return new Result(Files.size(done), missing);
            } catch (Throwable e) {
                LOG.error("FairyCraft backup failed", e);
                return new Result(-1, List.of());
            } finally {
                on.run();
                delete(copy);
            }
        }).thenAccept(result -> server.execute(() -> finish(server, asker, name, result)));
        return true;
    }

    /** How big the backup is (-1 when it failed) and what it had to leave out. */
    record Result(long size, List<String> missing) {}

    private static void resume(Map<ServerLevel, Boolean> wasOff) {
        wasOff.forEach((l, off) -> l.noSave = off);
    }

    /** A complete backup makes room by removing the oldest; one with holes gets a name that says so and removes nothing. */
    static Path finished(Path dir, Path zip, List<String> missing, int keep) throws IOException {
        if (missing.isEmpty()) {
            prune(dir, keep);
            return zip;
        }
        String name = zip.getFileName().toString();
        Path marked = zip.resolveSibling(name.substring(0, name.length() - ".zip".length()) + INCOMPLETE);
        try (var list = Files.list(dir)) {                   // one of these is enough: a file that can't be read must not fill the disk
            for (Path p : (Iterable<Path>) list::iterator) if (ours(p, INCOMPLETE)) Files.deleteIfExists(p);
        }
        return Files.move(zip, marked, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private static String name(MinecraftServer server) {
        return "auto-" + server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName() + "-" + LocalDateTime.now().format(STAMP) + ".zip";
    }

    /** Says how it went; staff hear about a failure or a hole even if nobody asked for the backup. */
    private static void finish(MinecraftServer server, CommandSourceStack asker, String name, Result r) {
        running = false;
        boolean holes = !r.missing.isEmpty();
        String line = r.size < 0 ? "The backup failed; see the server log. The world is still being saved as usual."
                : holes ? "The backup is INCOMPLETE: " + r.missing.size() + (r.missing.size() == 1 ? " file" : " files") + " couldn't be read, such as " + r.missing.getFirst() + ". Older backups were kept; see the server log."
                : "Backup done: " + name + " (" + (r.size / (1024 * 1024)) + " MB).";
        if (asker != null) asker.sendSuccess(() -> Component.literal(line), true);
        else LOG.info("FairyCraft: {}", line);
        if (r.size >= 0 && !holes) broadcast(server, "Backup done.");
        else Moderation.tellStaff(server, Component.literal(line).withStyle(ChatFormatting.RED));
    }

    private static void broadcast(MinecraftServer server, String text) {
        server.getPlayerList().broadcastSystemMessage(Component.literal(text).withStyle(ChatFormatting.GRAY), false);
    }

    /** What to do with each file of the world; throws only when the backup itself can't go on. */
    private interface Each {
        void file(Path f, String name) throws IOException;
    }

    private static final class Unreadable extends IOException {
        Unreadable(IOException why) {
            super(why.toString(), why);
        }
    }

    /**
     * Goes through the world. A file that is gone by the time it is read (a player's save being replaced) is no loss;
     * one that is there but can't be read, and a folder that can't be listed, go into {@code missing}.
     */
    private static void each(Path world, List<String> missing, Each each) throws IOException {
        Files.walkFileTree(world, new java.nio.file.SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path f, BasicFileAttributes about) throws IOException {
                if (!about.isRegularFile() || f.getFileName().toString().equals("session.lock")) return FileVisitResult.CONTINUE;
                try {
                    each.file(f, name(f));
                } catch (Unreadable e) {
                    skipped(f, (IOException) e.getCause());
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path f, IOException e) throws IOException {
                if (f.equals(world)) throw e;
                skipped(f, e);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException e) {
                if (e != null) skipped(dir, e);
                return FileVisitResult.CONTINUE;
            }

            private String name(Path f) {
                return world.relativize(f).toString().replace('\\', '/');
            }

            private void skipped(Path f, IOException e) {
                LOG.warn("FairyCraft backup: skipped {} ({})", f, e.toString());
                if (!(e instanceof java.nio.file.NoSuchFileException)) missing.add(name(f));
            }
        });
    }

    private static java.io.InputStream open(Path f) throws Unreadable {
        try {
            return Files.newInputStream(f);
        } catch (IOException e) {
            throw new Unreadable(e);
        }
    }

    private static long size(Path world) throws IOException {
        long[] sum = {0};
        each(world, new ArrayList<>(), (f, name) -> {
            try {
                sum[0] += Files.size(f);
            } catch (IOException e) {
                throw new Unreadable(e);
            }
        });
        return sum[0];
    }

    static void copy(Path world, Path to, List<String> missing) throws IOException {
        Files.createDirectories(to);
        each(world, missing, (f, name) -> {
            Path out = to.resolve(name);
            Files.createDirectories(out.getParent());
            try (var in = open(f); var os = Files.newOutputStream(out)) {
                copy(in, os);
            }
        });
    }

    static void zip(Path world, Path out, List<String> missing) throws IOException {
        Path tmp = out.resolveSibling(out.getFileName() + ".part");
        try (OutputStream os = Files.newOutputStream(tmp); ZipOutputStream zip = new ZipOutputStream(os)) {
            zip.setLevel(Deflater.BEST_SPEED);              // region files are compressed already
            String root = world.getFileName().toString();
            each(world, missing, (f, name) -> {
                try (var in = open(f)) {
                    zip.putNextEntry(new ZipEntry(root + "/" + name));
                    try {
                        copy(in, zip);
                    } finally {
                        zip.closeEntry();
                    }
                }
            });
        } catch (Throwable e) {
            Files.deleteIfExists(tmp);                       // half a backup only takes up room
            throw e;
        }
        Files.move(tmp, out, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    /** A read error is about this one file; a write error (a full disk) stops the backup. */
    private static void copy(java.io.InputStream in, OutputStream out) throws IOException {
        byte[] some = new byte[1 << 16];
        while (true) {
            int n;
            try {
                n = in.read(some);
            } catch (IOException e) {
                throw new Unreadable(e);
            }
            if (n < 0) return;
            out.write(some, 0, n);
        }
    }

    private static void delete(Path folder) {
        if (!Files.exists(folder)) return;
        try (var all = Files.walk(folder)) {
            for (Path p : (Iterable<Path>) all.sorted(java.util.Comparator.reverseOrder())::iterator) Files.deleteIfExists(p);
        } catch (IOException | java.io.UncheckedIOException e) {
            LOG.warn("FairyCraft backup: couldn't clear {} ({})", folder, e.toString());
        }
    }

    static void prune(Path dir, int keep) throws IOException {
        List<String> ours = new ArrayList<>();
        try (var list = Files.list(dir)) {
            list.map(p -> p.getFileName().toString()).filter(n -> n.startsWith("auto-") && n.endsWith(".zip") && !n.endsWith(INCOMPLETE)).forEach(ours::add);
        }
        for (String old : ModerationRules.oldBackups(ours, keep)) Files.deleteIfExists(dir.resolve(old));
    }

    // ---- staff commands ----

    public static LiteralArgumentBuilder<CommandSourceStack> staffCommands(LiteralArgumentBuilder<CommandSourceStack> staff) {
        return staff.then(Commands.literal("backup")
                .executes(c -> {
                    if (!start(c.getSource().getServer(), c.getSource())) {
                        c.getSource().sendFailure(Component.literal("A backup is running already."));
                        return 0;
                    }
                    c.getSource().sendSuccess(() -> Component.literal("Backup started; it says when it is done."), true);
                    return 1;
                })
                .then(Commands.literal("status").executes(c -> {
                    var s = Settings.get(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal((s.hours <= 0 ? "Automatic backups are off." : "Automatic backups every "
                            + s.hours + " hours") + ", keeping the newest " + s.keep + ", in " + folder(c.getSource().getServer()).toAbsolutePath().normalize()
                            + (running ? ". One is running now." : ".")), false);
                    return 1;
                }))
                .then(Commands.literal("every").then(Commands.argument("hours", IntegerArgumentType.integer(0, 48)).executes(c -> {
                    var server = c.getSource().getServer();
                    var s = Settings.get(server);
                    s.hours = IntegerArgumentType.getInteger(c, "hours");
                    s.setDirty();
                    started(server);
                    c.getSource().sendSuccess(() -> Component.literal(s.hours == 0 ? "Automatic backups are off." : "A backup every " + s.hours + " hours."), true);
                    return 1;
                })))
                .then(Commands.literal("keep").then(Commands.argument("count", IntegerArgumentType.integer(1, 50)).executes(c -> {
                    var s = Settings.get(c.getSource().getServer());
                    s.keep = IntegerArgumentType.getInteger(c, "count");
                    s.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("Keeping the newest " + s.keep + " automatic backups."), true);
                    return 1;
                }))));
    }

    /** The timing, saved with the world. */
    public static final class Settings extends SavedData {
        int hours = DEFAULT_HOURS, keep = DEFAULT_KEEP;

        static final SavedData.Factory<Settings> FACTORY = new SavedData.Factory<>(Settings::new, Settings::load, null);

        static Settings get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_backups");
        }

        static Settings load(CompoundTag tag, HolderLookup.Provider lookup) {
            var s = new Settings();
            if (tag.contains("hours")) s.hours = tag.getInt("hours");
            if (tag.contains("keep")) s.keep = Math.max(1, tag.getInt("keep"));
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.putInt("hours", hours);
            tag.putInt("keep", keep);
            return tag;
        }
    }
}
