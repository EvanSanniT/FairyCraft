package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.CrateBench.Step;
import com.arcaneguilds.quest.Pandemonium;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Bench pictures of the Pandemonium dungeon and its page; {@code FC_BENCH_PANDEMONIUM=1}. */
final class PandemoniumBench {
    private PandemoniumBench() {}

    static final boolean ONLY = "1".equals(System.getenv("FC_BENCH_PANDEMONIUM"));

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
        out.add(new Step(() -> server(mc, Pandemonium::open), 20, "page-gate"));
        out.add(new Step(() -> {
            mc.setScreen(null);
            server(mc, Pandemonium::enter);
        }, 420, "page-inside"));
        out.add(new Step(() -> {
            mc.setScreen(null);
            mc.options.hideGui = true;
            look(mc, 31, 14, 9, 0, 12);
        }, 40, "hall-gallery"));
        out.add(new Step(() -> look(mc, 31, 3, 26, 0, -8), 20, "hall-floor"));
        out.add(new Step(() -> look(mc, 31, 5, 31, 30, -55), 20, "hall-vault"));
        out.add(new Step(() -> {
            mc.options.hideGui = false;
            server(mc, p -> {
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(p.serverLevel(), Math.floor(p.getX() / 1024 + .5) * 1024 + 31, 66, 27, 0, 5);
                Pandemonium.pick(p, 100);
            });
        }, 25, "pick"));
        out.add(new Step(() -> {}, 70, "fight-1"));
        out.add(new Step(() -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK), 60, "fight-2"));
        out.add(new Step(() -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            look(mc, 31, 11, 12, 0, 25);
        }, 30, "fight-above"));
        return out;
    }
}
