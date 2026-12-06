package com.arcaneguilds.magic.client;

import static dev.architectury.event.events.client.ClientCommandRegistrationEvent.literal;

import com.arcaneguilds.magic.Move;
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
import java.util.Locale;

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
    private static Move move;
    private static int age, speed = 1, subtick, light, shot = -1, settle;
    private static boolean paused, all, rendered, previousHud;
    private static Path output;

    static boolean gallery() {
        var level = Minecraft.getInstance().level;
        return level != null
                && level.dimension().location().toString().equals("arcaneguilds:look_gallery");
    }

    static boolean active() {
        return move != null && gallery();
    }

    static Move move() {
        return move;
    }

    static int age() {
        return age;
    }

    static void rendered() {
        rendered = true;
    }

    static void init() {
        KeyMappingRegistry.register(CAPTURE);
        ClientCommandRegistrationEvent.EVENT.register(
                (dispatcher, ctx) -> {
                    var root = literal("vfx");
                    for (Move m : Move.values()) {
                        root.then(
                                literal(m.name().toLowerCase(Locale.ROOT))
                                        .executes(
                                                c -> {
                                                    move = m;
                                                    begin(false);
                                                    return 1;
                                                }));
                    }
                    root.then(
                            literal("all")
                                    .executes(
                                            c -> {
                                                move = Move.values()[0];
                                                begin(true);
                                                return 1;
                                            }));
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
                    dispatcher.register(literal("fc").requires(c -> gallery()).then(root));
                });
    }

    private static void advance() {
        if (move != null) age = (age + 1) % (move.tell + BenchTimeline.duration(move) + 10);
    }

    private static void stopCapture() {
        if (shot >= 0) Minecraft.getInstance().options.hideGui = previousHud;
        shot = -1;
    }

    static void reset() {
        stopCapture();
        move = null;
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
        mc.options.hideGui = true;
        all = catalog;
        shot = 0;
        selectShot();
    }

    private static void selectShot() {
        age = BenchTimeline.sample(move, shot % 5);
        light = shot < 5 ? 0 : 2;
        settle = shot % 5 == 0 ? 20 : 2;
        rendered = false;
    }

    static void tick(Minecraft mc) {
        if (!active()) {
            if (move != null) reset();
            return;
        }
        if (CAPTURE.consumeClick()) begin(false);
        mc.level.setDayTime(TIMES[light]);
        if (mc.screen != null) {
            rendered = false;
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
                move.name().toLowerCase(Locale.ROOT)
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
            if (!all || move.ordinal() + 1 == Move.values().length) {
                stopCapture();
                paused = false;
                age = 0;
                mc.player.displayClientMessage(
                        Component.translatable("arcaneguilds.bench.saved", output.toString()),
                        false);
                return;
            }
            shot = 0;
            move = Move.values()[move.ordinal() + 1];
        }
        selectShot();
    }
}
