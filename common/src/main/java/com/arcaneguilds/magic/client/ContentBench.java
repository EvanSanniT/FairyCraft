package com.arcaneguilds.magic.client;

import com.arcaneguilds.quest.QuestProbe;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Bench pictures of the quest givers at the landmarks, the province stories, the scenes and the Black Dragon; {@code FC_BENCH_CONTENT=1}. */
final class ContentBench {
    private ContentBench() {}

    static final boolean ONLY = "1".equals(System.getenv("FC_BENCH_CONTENT"));

    /** What to do, then how many ticks later to take the picture (null name: none), at the latest when {@code until} holds. */
    private record Step(Runnable act, int ticks, String name, Predicate<ServerPlayer> until) {}

    private static List<Step> steps;
    private static int at = -1, wait;
    private static volatile boolean ready;
    private static volatile Vec3 home;

    static boolean tick(Minecraft mc, Path dir) {
        if (steps == null) steps = plan(mc);
        if (at >= 0) {
            var now = steps.get(at);
            if (now.until != null && wait % 20 == 0) server(mc, p -> ready |= now.until.test(p));
            if (--wait > 0 && !(now.until != null && ready)) return false;
            if (now.name != null) CrateBench.shoot(mc, dir, String.format(Locale.ROOT, "%02d-%s", at, now.name));
        }
        if (++at >= steps.size()) return true;
        ready = false;
        steps.get(at).act.run();
        wait = steps.get(at).ticks;
        return false;
    }

    private static void server(Minecraft mc, Consumer<ServerPlayer> what) {
        var s = mc.getSingleplayerServer();
        if (s != null) s.execute(() -> what.accept(s.getPlayerList().getPlayers().getFirst()));
    }

    private static void run(Minecraft mc, String command) {
        AutoBench.server(mc, command);
    }

    /** Looks at something from {@code far} blocks off, {@code turn} degrees from its front. */
    private static void view(Minecraft mc, ServerPlayer p, Entity e, double far, double turn, double high) {
        double a = Math.toRadians(e.getYRot() + turn);
        double x = e.getX() - Math.sin(a) * far, z = e.getZ() + Math.cos(a) * far, y = e.getY() + high;
        aim(mc, p, new Vec3(x, y, z), e.position().add(0, e.getBbHeight() * .6, 0));
    }

    private static void aim(Minecraft mc, ServerPlayer p, Vec3 from, Vec3 to) {
        double dx = to.x - from.x, dy = to.y - from.y - 1.62, dz = to.z - from.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        p.setGameMode(GameType.SPECTATOR);
        p.teleportTo(p.serverLevel(), from.x, from.y, from.z, yaw, pitch);
        mc.execute(() -> AutoBench.aim(yaw, pitch));
    }

    /** From behind and above the player, over what they are looking at. */
    private static void scene(List<Step> out, Minecraft mc, String quest, String kind, int ticks, String name, double far) {
        out.add(new Step(() -> server(mc, p -> {
            QuestProbe.leave(p);
            QuestProbe.clear(p);
            p.setGameMode(GameType.SURVIVAL);
            p.teleportTo(p.serverLevel(), home.x, home.y, home.z, 0, 0);
            QuestProbe.side(p, quest, kind);
        }), 60, null, null));
        out.add(new Step(() -> {}, ticks, null, null));
        out.add(new Step(() -> server(mc, p -> {
            var middle = QuestProbe.middle(p);
            QuestProbe.pose(p, middle);
            aim(mc, p, middle.add(far * .7, far * .28, far * .7), middle.add(0, .8, 0));
        }), 24, name, null));
    }

    private static void foe(List<Step> out, Minecraft mc, String quest, String name, double far, double turn) {
        out.add(new Step(() -> server(mc, p -> {
            QuestProbe.leave(p);
            QuestProbe.clear(p);
            p.teleportTo(p.serverLevel(), home.x, home.y, home.z, 0, 0);
            var boss = QuestProbe.boss(p, quest);
            boss.setNoAi(true);
            view(mc, p, boss, far, turn, 1.5);
        }), 50, name, null));
    }

    private static void giver(List<Step> out, Minecraft mc, int place, String site, String person, double far, double turn) {
        out.add(new Step(() -> server(mc, p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.teleportTo(p.serverLevel(), home.x + place * 700, home.y, home.z, 0, 0);
        }), 160, null, null));
        out.add(new Step(() -> run(mc, "execute as @p at @s positioned over motion_blocking run fc quest setup site " + site), 40, null, null));
        out.add(new Step(() -> {}, 6000, null, p -> !com.arcaneguilds.quest.QuestWorld.busy()));
        out.add(new Step(() -> server(mc, p -> QuestProbe.person(p, person).ifPresentOrElse(e -> {
            QuestProbe.face(e, e.getYRot());
            view(mc, p, e, far, turn, .6);
        }, () -> com.mojang.logging.LogUtils.getLogger().warn("[FairyCraft bench] {} is missing at {}", person, site))), 100, "giver-" + site, null));
        out.add(new Step(() -> server(mc, p -> QuestProbe.person(p, person).ifPresent(e -> aim(mc, p, e.position().add(58, 44, 58), e.position().add(0, 4, 0)))), 160, "place-" + site, null));
    }

    private static List<Step> plan(Minecraft mc) {
        var out = new ArrayList<Step>();
        out.add(new Step(() -> {
            run(mc, "kill @e[type=armor_stand]");
            run(mc, "difficulty normal");
            run(mc, "time set 5000");
            run(mc, "effect give @a resistance infinite 4 true");
            run(mc, "fc magic set @p fire");
            mc.options.hideGui = true;
            mc.options.guiScale().set(3);
            mc.options.fov().set(70);
            mc.resizeDisplay();
            server(mc, p -> {
                var magic = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.magic(p);
                magic.setProgress(60, 0, 3);
                com.arcaneguilds.core.platform.PlayerStore.INSTANCE.setMagic(p, magic);
                home = QuestProbe.open(p);
                p.teleportTo(p.serverLevel(), home.x, home.y, home.z, 0, 0);
            });
        }, 300, null, null));
        // everybody new, side by side
        for (int row = 0; row < 2; row++) {
            int from = row * 7;
            out.add(new Step(() -> server(mc, p -> {
                QuestProbe.clear(p);
                QuestProbe.lineUp(p, home, from, 7);
                aim(mc, p, home.add(0, .3, 7), home.add(0, 1.2, 0));
            }), 50, "people-" + (row + 1), null));
        }
        out.add(new Step(() -> server(mc, QuestProbe::clear), 5, null, null));
        foe(out, mc, "tenrou/the_black_dragon_descends", "black-dragon", 15, 32);
        foe(out, mc, "land_desierto/the_kiln_heart", "boss-kiln-heart", 5.5, 20);
        foe(out, mc, "land_ashen_wastes/the_shadow_with_teeth", "boss-shadow-with-teeth", 6, 20);
        foe(out, mc, "land_moonlit_glade/the_lady_in_the_moon", "boss-false-moon", 5, 20);
        foe(out, mc, "land_clover_hills/the_hill_stands_up", "boss-twelfth-hill", 8, 25);
        foe(out, mc, "side_rival/the_greatest_duel", "rival", 4.5, 20);
        scene(out, mc, "land_oshibana_woods/the_night_mail", "rescue", 40, "scene-rescue", 9);
        scene(out, mc, "land_oshibana_woods/hold_the_crossing", "hold", 110, "scene-hold", 11);
        scene(out, mc, "land_moonlit_glade/moonfall", "horde", 110, "scene-horde", 11);
        out.add(new Step(() -> server(mc, p -> {
            QuestProbe.leave(p);
            QuestProbe.clear(p);
            p.setGameMode(GameType.SURVIVAL);
            aim(mc, p, home.add(0, 3, 20), home);
            p.setGameMode(GameType.SURVIVAL);
        }), 100, null, null));
        out.add(new Step(() -> server(mc, p -> {
            QuestProbe.discover(p, "worth_woodsea");
            mc.execute(() -> mc.options.hideGui = false);
        }), 30, "discovery", null));
        out.add(new Step(() -> {
            QuestBook.chapter = "land_moonlit_glade";
            mc.setScreen(PlayerMenuScreen.openQuests());
            ClientPayloads.intent("quest_book", "");
        }, 40, "quest-book", null));
        out.add(new Step(() -> {
            mc.setScreen(null);
            mc.options.hideGui = true;
        }, 5, null, null));
        giver(out, mc, 1, "oshibana_station", "railford_signal_keeper", 4.2, 22);
        giver(out, mc, 2, "twilight_ogre", "reformed_debt_collector", 4.2, 22);
        giver(out, mc, 3, "eclipse_gate", "gate_clocksmith", 4.2, 22);
        giver(out, mc, 4, "old_guild_ruins", "old_hall_sweeper", 4.2, 22);
        giver(out, mc, 5, "nirvana", "walking_city_salvager", 4.2, 22);
        giver(out, mc, 6, "sun_village", "flame_altar_apprentice", 4.2, 22);
        giver(out, mc, 7, "sky_labyrinth", "labyrinth_cartographer", 4.2, 22);
        giver(out, mc, 8, "face_canyon", "face_canyon_sentinel", 4.2, 22);
        giver(out, mc, 9, "cube_shadow", "cube_shore_exorcist", 4.2, 22);
        giver(out, mc, 10, "moonlit_shrine", "moon_shrine_novice", 4.2, 22);
        giver(out, mc, 11, "lacrima_mine", "lacrima_vale_foreman", 4.2, 22);
        giver(out, mc, 12, "tenrou_airship", "airship_deserter", 4.2, 22);
        return out;
    }
}
