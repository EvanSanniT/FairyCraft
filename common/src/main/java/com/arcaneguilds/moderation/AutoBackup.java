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
 * be put on a timer. Every {@code hours} (6 by default) the world is saved, saving pauses, and the world folder is
 * zipped in the background into {@code backups/auto-<world>-<time>.zip} beside the server; the newest {@code keep}
 * (4 by default) stay. {@code /staff backup} makes one now and changes the timing.
 */
public final class AutoBackup {
    private AutoBackup() {}

    private static final Logger LOG = LogUtils.getLogger();
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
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
                if (ours(p, ".zip")) at = Math.max(at, Files.getLastModifiedTime(p).toMillis());
        } catch (IOException | java.io.UncheckedIOException e) {
            return at;                                       // no folder yet: no backups yet
        }
        return at;
    }

    /** Half-written backups from a server that stopped in the middle of one: nothing else ever removes them. */
    static void sweep(Path dir) {
        try (var list = Files.list(dir)) {
            for (Path p : (Iterable<Path>) list::iterator) if (ours(p, ".zip.part")) Files.deleteIfExists(p);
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
            finish(server, asker, wasOff, name(server), -1);
            return true;
        }
        Path world = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        Path dir = folder(server);
        String name = name(server);
        int keep = Settings.get(server).keep;
        CompletableFuture.supplyAsync(() -> {
            try {
                Files.createDirectories(dir);
                Path out = dir.resolve(name);
                zip(world, out);
                prune(dir, keep);
                return Files.size(out);
            } catch (Throwable e) {                          // whatever went wrong, saving must come back on
                LOG.error("FairyCraft backup failed", e);
                return -1L;
            }
        }).thenAccept(size -> server.execute(() -> finish(server, asker, wasOff, name, size)));
        return true;
    }

    private static String name(MinecraftServer server) {
        return "auto-" + server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName() + "-" + LocalDateTime.now().format(STAMP) + ".zip";
    }

    /** Turns saving back on and says how it went; staff hear about a failure even if nobody asked for the backup. */
    private static void finish(MinecraftServer server, CommandSourceStack asker, Map<ServerLevel, Boolean> wasOff, String name, long size) {
        wasOff.forEach((l, off) -> l.noSave = off);
        running = false;
        String line = size < 0 ? "The backup failed; see the server log. The world is still being saved as usual."
                : "Backup done: " + name + " (" + (size / (1024 * 1024)) + " MB).";
        if (asker != null) asker.sendSuccess(() -> Component.literal(line), true);
        else LOG.info("FairyCraft: {}", line);
        if (size >= 0) broadcast(server, "Backup done.");
        else Moderation.tellStaff(server, Component.literal(line).withStyle(ChatFormatting.RED));
    }

    private static void broadcast(MinecraftServer server, String text) {
        server.getPlayerList().broadcastSystemMessage(Component.literal(text).withStyle(ChatFormatting.GRAY), false);
    }

    static void zip(Path world, Path out) throws IOException {
        Path tmp = out.resolveSibling(out.getFileName() + ".part");
        try (OutputStream os = Files.newOutputStream(tmp); ZipOutputStream zip = new ZipOutputStream(os)) {
            zip.setLevel(Deflater.BEST_SPEED);              // region files are compressed already
            String root = world.getFileName().toString();
            Files.walkFileTree(world, new java.nio.file.SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path f, BasicFileAttributes about) throws IOException {
                    if (!about.isRegularFile() || f.getFileName().toString().equals("session.lock")) return FileVisitResult.CONTINUE;
                    zip.putNextEntry(new ZipEntry(root + "/" + world.relativize(f).toString().replace('\\', '/')));
                    try (var in = Files.newInputStream(f)) {
                        copy(in, zip, f);
                    } catch (java.nio.file.NoSuchFileException | java.nio.file.AccessDeniedException e) {
                        LOG.warn("FairyCraft backup: skipped {} ({})", f, e.toString());
                    }
                    zip.closeEntry();
                    return FileVisitResult.CONTINUE;
                }

                /** A file that went away while the world was being listed (a player's save being replaced) is no reason to stop. */
                @Override
                public FileVisitResult visitFileFailed(Path f, IOException e) throws IOException {
                    if (f.equals(world)) throw e;
                    LOG.warn("FairyCraft backup: skipped {} ({})", f, e.toString());
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException e) {
                    if (e != null) LOG.warn("FairyCraft backup: couldn't list all of {} ({})", dir, e.toString());
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (Throwable e) {
            Files.deleteIfExists(tmp);                       // half a backup only takes up room
            throw e;
        }
        Files.move(tmp, out, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    /** Copies one file; a read error skips the rest of that file, a write error (a full disk) stops the backup. */
    private static void copy(java.io.InputStream in, OutputStream out, Path f) throws IOException {
        byte[] some = new byte[1 << 16];
        while (true) {
            int n;
            try {
                n = in.read(some);
            } catch (IOException e) {
                LOG.warn("FairyCraft backup: skipped part of {} ({})", f, e.toString());
                return;
            }
            if (n < 0) return;
            out.write(some, 0, n);
        }
    }

    static void prune(Path dir, int keep) throws IOException {
        List<String> ours = new ArrayList<>();
        try (var list = Files.list(dir)) {
            list.map(p -> p.getFileName().toString()).filter(n -> n.startsWith("auto-") && n.endsWith(".zip")).forEach(ours::add);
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
