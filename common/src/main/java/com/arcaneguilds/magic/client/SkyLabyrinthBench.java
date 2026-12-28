package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.CrateBench.Step;
import com.arcaneguilds.quest.SkyLabyrinth;
import com.arcaneguilds.quest.SkyLabyrinthRules.Room;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Bench pictures of the Sky Labyrinth and its page; {@code FC_BENCH_LABYRINTH=1}. */
final class SkyLabyrinthBench {
    private SkyLabyrinthBench() {}

    static final boolean ONLY = "1".equals(System.getenv("FC_BENCH_LABYRINTH"));

    private static List<Step> steps;
    private static int at = -1, wait;

    static boolean tick(Minecraft mc, Path dir) {
        if (steps == null) steps = plan(mc);
        if (at >= 0 && --wait > 0) return false;
        if (at >= 0 && steps.get(at).name() != null) CrateBench.shoot(mc, dir, steps.get(at).name());
        if (++at >= steps.size()) return true;
        steps.get(at).act().run();
        wait = steps.get(at).ticks();
        return false;
    }

    private static void server(Minecraft mc, Consumer<ServerPlayer> what) {
        var s = mc.getSingleplayerServer();
        s.execute(() -> what.accept(s.getPlayerList().getPlayers().getFirst()));
    }

    private static void look(Minecraft mc, double dx, double dy, double dz, float yaw, float pitch) {
        server(mc, p -> {
            p.setGameMode(GameType.SPECTATOR);
            double x = Math.floor(p.getX() / 1024 + .5) * 1024;
            p.teleportTo(p.serverLevel(), x + dx, 64 + dy, dz, yaw, pitch);
        });
    }

    private static List<Step> plan(Minecraft mc) {
        var out = new ArrayList<Step>();
        out.add(new Step(() -> {
            AutoBench.server(mc, "difficulty normal");
            AutoBench.server(mc, "gamemode survival @a");
            AutoBench.server(mc, "effect give @a night_vision infinite 0 true");
            AutoBench.server(mc, "effect give @a resistance infinite 4 true");
            AutoBench.server(mc, "fc magic set @p fire");
            AutoBench.server(mc, "clear @a");
            server(mc, p -> {
                var magic = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.magic(p);
                magic.setProgress(60, 0, 1);
                com.arcaneguilds.core.platform.PlayerStore.INSTANCE.setMagic(p, magic);
            });
            mc.options.guiScale().set(3);
            mc.options.fov().set(80);
            mc.resizeDisplay();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }, 60, null));
        out.add(new Step(() -> server(mc, SkyLabyrinth::open), 20, "page"));
        out.add(new Step(() -> {
            mc.setScreen(null);
            server(mc, SkyLabyrinth::enter);
        }, 420, "hall"));
        out.add(new Step(() -> server(mc, p -> p.setGameMode(GameType.SPECTATOR)), 5, null));
        out.add(new Step(() -> look(mc, 48, 23, 56, 180, 0), 25, "hall-doors"));
        out.add(new Step(() -> server(mc, p -> p.setGameMode(GameType.SURVIVAL)), 5, null));
        for (var room : Room.values()) {
            out.add(new Step(() -> server(mc, p -> SkyLabyrinth.test(p, room, 2)), room.fight() ? 130 : room == Room.FALLING ? 160 : 90, "room-" + room.name().toLowerCase(Locale.ROOT)));
        }
        out.add(new Step(() -> {
            mc.options.hideGui = true;
            look(mc, 48, 62, -20, 0, 38);
        }, 40, "above"));
        out.add(new Step(() -> look(mc, 96, 30, 96, 135, 10), 30, "beside"));
        out.add(new Step(() -> look(mc, 92, 40, 30, 60, 35), 30, "race-above"));
        return out;
    }
}
