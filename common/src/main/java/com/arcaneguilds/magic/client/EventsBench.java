package com.arcaneguilds.magic.client;

import com.arcaneguilds.quest.FaceCountdown;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** Bench pictures of the Face countdown and the mastery trials (steps 4.14 and 4.15); {@code FC_BENCH_EVENTS=1}. */
final class EventsBench {
    private EventsBench() {}

    static final boolean ONLY = "1".equals(System.getenv("FC_BENCH_EVENTS"));

    /** What to do, then how many ticks later to take the picture (null name: none). */
    private record Step(Runnable act, int ticks, String name) {}

    private static List<Step> steps;
    private static int at = -1, wait;
    private static Vec3 home, warden;

    /** One client tick; true once every picture is taken. */
    static boolean tick(Minecraft mc, Path dir) {
        if (steps == null) {
            home = mc.player.position();
            steps = plan(mc);
        }
        if (at >= 0 && --wait > 0) return false;
        if (at >= 0 && steps.get(at).name != null) shoot(mc, dir, steps.get(at).name);
        if (++at >= steps.size()) return true;
        steps.get(at).act.run();
        wait = steps.get(at).ticks;
        return false;
    }

    private static List<Step> plan(Minecraft mc) {
        if ("menu".equals(System.getenv("FC_BENCH_EVENTS_SET"))) return List.of(
                new Step(() -> {
                    // The buttons run as the player, so the bench player needs operator too.
                    var server = mc.getSingleplayerServer();
                    var me = mc.player.getGameProfile();
                    server.execute(() -> server.getPlayerList().op(me));
                    AutoBench.server(mc, "staff school fire_dragon_slayer @p");
                }, 20, null),
                new Step(() -> AutoBench.server(mc, "staff level 100 @p"), 20, null),
                new Step(() -> AutoBench.server(mc, "staff quest start hakobe/a_worried_son @p"), 20, null),
                new Step(() -> AutoBench.server(mc, "execute as @p run staff"), 40, "staff-quests-now"),
                new Step(() -> ClientPayloads.intent("staff_view", "quests|hakobe|"), 30, "staff-quests-chapter"),
                new Step(() -> ClientPayloads.intent("staff_view", "quests|missing|"), 30, "staff-quests-missing"),
                new Step(() -> ClientPayloads.intent("staff_view", "player||"), 30, "staff-player"),
                new Step(() -> ClientPayloads.intent("staff_view", "player|stats|"), 30, "staff-stats"),
                new Step(() -> ClientPayloads.intent("staff_view", "give||"), 30, "staff-give-spells"),
                new Step(() -> ClientPayloads.intent("staff_view", "give|items|"), 30, "staff-give-items"),
                new Step(() -> ClientPayloads.intent("staff_view", "tests||"), 30, "staff-tests"),
                new Step(() -> ClientPayloads.intent("staff_view", "world|events|"), 30, "staff-world"),
                new Step(() -> ClientPayloads.intent("staff_run", "quests|hakobe||staff quest next"), 30, "staff-quest-next"));
        return List.of(
                new Step(() -> {
                    mc.options.hideGui = true;
                    AutoBench.server(mc, "kill @e[type=armor_stand]");
                    AutoBench.server(mc, "difficulty normal");      // the bench world is peaceful: no monsters at all
                    AutoBench.server(mc, "gamemode survival @a");
                    AutoBench.server(mc, "effect give @a minecraft:resistance infinite 4 true");
                    AutoBench.server(mc, "execute as @a at @s run fc faces start");
                }, 40, null),
                new Step(() -> {
                    AutoBench.server(mc, "gamemode spectator @a");
                    mc.getSingleplayerServer().execute(() ->
                            warden = FaceCountdown.wardens().stream().findFirst().map(Mob::position).orElse(home));
                }, 20, null),
                new Step(() -> look(mc, warden.add(0, 1.5, 11), 180, -8), 60, "face-front"),
                new Step(() -> look(mc, warden.add(9, 2, 7), 138, -6), 40, "face-side"),
                new Step(() -> {
                    mc.options.hideGui = false;
                    AutoBench.server(mc, "time set 18000");
                    look(mc, warden.add(-4, 1, 20), 190, -6);
                }, 60, "face-night-hud"),
                new Step(() -> {
                    AutoBench.server(mc, "execute as @a at @s run fc faces stop");
                    AutoBench.server(mc, "time set 6000");
                    look(mc, home, 0, 2);
                    AutoBench.server(mc, "gamemode survival @a");
                }, 40, null),
                new Step(() -> AutoBench.server(mc, "execute as @a at @s run trial start long_dash"), 90, "trial-long-dash"),
                new Step(() -> trial(mc, "moving_targets"), 110, "trial-moving-targets"),
                new Step(() -> trial(mc, "against_the_clock"), 90, "trial-against-the-clock"),
                new Step(() -> trial(mc, "hold_the_line"), 300, "trial-hold-the-line"),
                new Step(() -> AutoBench.server(mc, "execute as @a run trial leave"), 10, null));
    }

    private static void trial(Minecraft mc, String id) {
        AutoBench.server(mc, "execute as @a run trial leave");
        AutoBench.server(mc, "execute as @a at @s run trial start " + id);
    }

    private static void look(Minecraft mc, Vec3 from, float yaw, float pitch) {
        AutoBench.server(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %.0f %.0f", from.x, from.y, from.z, yaw, pitch));
    }

    private static void shoot(Minecraft mc, Path dir, String name) {
        try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(dir);
            image.writeToFile(dir.resolve(name + ".png").toFile());
        } catch (IOException e) {
            com.mojang.logging.LogUtils.getLogger().warn("[FairyCraft bench] could not save {}: {}", name, e.toString());
        }
    }
}
