package com.arcaneguilds.magic.client;

import static dev.architectury.event.events.client.ClientCommandRegistrationEvent.literal;

import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.MoveDef;
import com.mojang.blaze3d.platform.InputConstants;

import dev.architectury.event.events.client.ClientCommandRegistrationEvent;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/** Local clock and framebuffer capture for the optional gallery datapack. */
final class LookBench {
    private static final long[] TIMES = {6000, 12500, 18000};
    private static final String[] BEATS = {"circle", "wind-up", "release", "impact", "linger"};
    private static final KeyMapping CAPTURE =
            new KeyMapping(
                    "key.arcaneguilds.bench_capture",
                    InputConstants.Type.KEYSYM,
                    295,
                    "key.categories.arcaneguilds");
    private static final net.minecraft.world.phys.Vec3 GALLERY_ORIGIN =
            new net.minecraft.world.phys.Vec3(.5, 0, .5);
    private static MoveDef move;
    private static List<MoveDef> catalogMoves = List.of();
    private static int catalogIndex;
    private static LookScenes.Scene scene;
    private static int age, speed = 1, subtick, light, shot = -1, settle;
    private static boolean paused, all, rendered, previousHud;
    private static Path output;
    private static net.minecraft.world.phys.Vec3 origin = GALLERY_ORIGIN;

    static boolean gallery() {
        var level = Minecraft.getInstance().level;
        return level != null
                && level.dimension().location().toString().equals("arcaneguilds:look_gallery");
    }

    static boolean active() {
        return (move != null || scene != null) && (gallery() || AutoBench.running());
    }

    static MoveDef move() {
        return move;
    }

    private static List<MoveDef> allMoves() {
        return MagicKits.active().moves().values().stream()
                .sorted(java.util.Comparator.comparing(MoveDef::id))
                .toList();
    }

    /** A look-update scene (L2+) instead of a legacy move, or null. */
    static LookScenes.Scene scene() {
        return scene;
    }

    /** Feet of the bench caster; the gallery's stand, or the unattended run's spawn. */
    static net.minecraft.world.phys.Vec3 origin() {
        return origin;
    }

    static void origin(net.minecraft.world.phys.Vec3 feet) {
        origin = feet;
    }

    private static String moveSlug(MoveDef m) {
        String id = m.id();
        return id.substring(id.indexOf(':') + 1).toLowerCase(Locale.ROOT);
    }

    private static String subject() {
        return scene != null ? scene.name().toLowerCase(Locale.ROOT) : moveSlug(move);
    }

    private static int length() {
        return scene != null ? LookScenes.duration(scene) : move.windupTicks() + BenchTimeline.duration(move) + 10;
    }

    /** The beat being captured (0 to 4), or -1 while the scene plays freely. */
    static int beat() {
        return shot < 0 ? -1 : shot % 5;
    }

    static int age() {
        return age;
    }

    static void rendered() {
        rendered = true;
    }

    /** The scene changed the world: the next capture must wait for a frame drawn after this. */
    static void redraw() {
        redrawAfter(1);
    }

    static void redrawAfter(int ticks) {
        rendered = false;
        settle = Math.max(settle, ticks);
    }

    static void init() {
        KeyMappingRegistry.register(CAPTURE);
        ClientCommandRegistrationEvent.EVENT.register(
                (dispatcher, ctx) -> {
                    var root = literal("vfx");
                    for (MoveDef m : allMoves()) {
                        root.then(
                                literal(moveSlug(m))
                                        .executes(
                                                c -> {
                                                    move = m;
                                                    scene = null;
                                                    begin(false);
                                                    return 1;
                                                }));
                    }
                    root.then(
                            literal("all")
                                    .executes(
                                            c -> {
                                                catalogMoves = allMoves();
                                                catalogIndex = 0;
                                                move = catalogMoves.isEmpty() ? null : catalogMoves.getFirst();
                                                scene = null;
                                                begin(true);
                                                return 1;
                                            }));
                    for (LookScenes.Scene sc : LookScenes.Scene.values()) {
                        root.then(
                                literal(sc.name().toLowerCase(Locale.ROOT))
                                        .executes(
                                                c -> {
                                                    show(sc, null);
                                                    return 1;
                                                }));
                    }
                    root.then(
                            literal("pause")
                                    .executes(
                                            c -> {
                                                stopCapture();
                                                paused = !paused;
                                                return 1;
                                            }));
                    root.then(
                            literal("step")
                                    .executes(
                                            c -> {
                                                stopCapture();
                                                paused = true;
                                                advance();
                                                return 1;
                                            }));
                    root.then(
                            literal("quarter")
                                    .executes(
                                            c -> {
                                                stopCapture();
                                                speed = 4;
                                                paused = false;
                                                return 1;
                                            }));
                    root.then(
                            literal("play")
                                    .executes(
                                            c -> {
                                                stopCapture();
                                                speed = 1;
                                                paused = false;
                                                return 1;
                                            }));
                    root.then(
                            literal("stop")
                                    .executes(
                                            c -> {
                                                reset();
                                                return 1;
                                            }));
                    for (int i = 0; i < TIMES.length; i++) {
                        final int preset = i;
                        root.then(
                                literal(new String[] {"day", "dusk", "night"}[i])
                                        .executes(
                                                c -> {
                                                    stopCapture();
                                                    light = preset;
                                                    return 1;
                                                }));
                    }
                    for (String view : new String[] {"caster", "side", "ten"}) {
                        root.then(
                                literal(view)
                                        .executes(
                                                c -> {
                                                    var player = Minecraft.getInstance().player;
                                                    player.connection.sendCommand(
                                                            "function fc_bench:" + view);
                                                    return 1;
                                                }));
                    }
                    dispatcher.register(literal("fc").then(root.requires(c -> gallery())));
                });
    }

    private static void advance() {
        if (move != null || scene != null) age = (age + 1) % length();
    }

    // Bench only: capture with the HUD showing (for the spell HUD shots).
    static boolean keepHud;

    /** Plays a scene and captures its five beats by day and night into {@code dir} (or a new folder). */
    static void show(LookScenes.Scene sc, Path dir) {
        if (sc != scene) LookScenes.resetPeaks();
        scene = sc;
        move = null;
        begin(false);
        if (dir != null) output = dir;
    }

    /** Captures every move into {@code dir}. */
    static void catalog(Path dir) {
        catalog(dir, move -> true);
    }

    static void catalog(Path dir, Predicate<MoveDef> include) {
        scene = null;
        catalogMoves = allMoves().stream().filter(include).toList();
        if (catalogMoves.isEmpty()) return;
        catalogIndex = 0;
        move = catalogMoves.getFirst();
        begin(true);
        output = dir;
    }

    static boolean capturing() {
        return shot >= 0 || film;
    }

    // Release playtest films (Evan, Dec 18): every frame of every move, by day, for MP4 clips.
    private static boolean film;
    private static int frame;

    /** Records every tick of each move into {@code dir/<move>/f0000.png ...}. */
    static void film(Path dir, Predicate<MoveDef> include) {
        reset();
        catalogMoves = allMoves().stream().filter(include).toList();
        if (catalogMoves.isEmpty()) return;
        catalogIndex = 0;
        move = catalogMoves.getFirst();
        var mc = Minecraft.getInstance();
        previousHud = mc.options.hideGui;
        mc.options.hideGui = true;
        output = dir;
        film = true;
        all = true;
        startFilm();
    }

    private static void startFilm() {
        frame = 0;
        age = 0;
        light = 0;
        settle = 20;
        rendered = false;
    }

    private static void tickFilm(Minecraft mc) {
        if (!rendered || --settle > 0) return;
        Path dir = output.resolve(moveSlug(move));
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(dir);
            image.writeToFile(dir.resolve(String.format(Locale.ROOT, "f%04d.png", frame)).toFile());
        } catch (IOException e) {
            film = false;
            reset();
            return;
        }
        if (++frame >= length()) {
            if (catalogIndex + 1 >= catalogMoves.size()) {
                film = false;
                mc.options.hideGui = previousHud;
                move = null;
                age = 0;
                return;
            }
            move = catalogMoves.get(++catalogIndex);
            startFilm();
            return;
        }
        age = frame;
        settle = 1;
        rendered = false;
    }

    private static void stopCapture() {
        if (shot >= 0) Minecraft.getInstance().options.hideGui = previousHud;
        shot = -1;
    }

    static void reset() {
        stopCapture();
        film = false;
        move = null;
        scene = null;
        paused = false;
        speed = 1;
    }

    private static void begin(boolean catalog) {
        stopCapture();
        var mc = Minecraft.getInstance();
        output =
                mc.gameDirectory
                        .toPath()
                        .resolve("screenshots/fairycraft-bench")
                        .resolve(Long.toString(System.currentTimeMillis()));
        previousHud = mc.options.hideGui;
        mc.options.hideGui = !keepHud;
        all = catalog;
        shot = 0;
        selectShot();
    }

    private static void selectShot() {
        age = scene != null ? LookScenes.sample(scene, shot % 5) : BenchTimeline.sample(move, shot % 5);
        light = shot < 5 ? 0 : 2;
        settle = shot % 5 == 0 ? 20 : 2;
        rendered = false;
    }

    static void tick(Minecraft mc) {
        if (!active()) {
            if (move != null || scene != null) reset();
            return;
        }
        if (CAPTURE.consumeClick()) begin(false);
        mc.level.setDayTime(TIMES[light]);
        if (scene != null) LookScenes.tick(scene, origin);
        if (mc.screen != null) {
            rendered = false;
            return;
        }
        if (film) {
            tickFilm(mc);
            return;
        }
        if (shot < 0) {
            if (!paused && ++subtick >= speed) {
                subtick = 0;
                advance();
            }
            return;
        }
        if (!rendered || --settle > 0) return;
        String file =
                subject()
                        + "-"
                        + (light == 0 ? "day" : "night")
                        + "-"
                        + BEATS[shot % 5]
                        + ".png";
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(output);
            image.writeToFile(output.resolve(file).toFile());
        } catch (IOException e) {
            mc.player.displayClientMessage(
                    Component.translatable("arcaneguilds.bench.error", e.getMessage()), false);
            reset();
            return;
        }
        if (++shot == 10) {
            if (scene != null || !all || catalogIndex + 1 >= catalogMoves.size()) {
                stopCapture();
                paused = false;
                age = 0;
                mc.player.displayClientMessage(
                        Component.translatable("arcaneguilds.bench.saved", output.toString()),
                        false);
                return;
            }
            shot = 0;
            move = catalogMoves.get(++catalogIndex);
        }
        selectShot();
    }
}
