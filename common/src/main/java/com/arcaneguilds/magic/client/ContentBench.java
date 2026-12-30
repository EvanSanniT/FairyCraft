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

    static final boolean ONLY = "1".equals(System.getenv("FC_BENCH_CONTENT"))
            || "1".equals(System.getenv("FC_BENCH_PILOT"))
            || "1".equals(System.getenv("FC_BENCH_SKINPACK"));
    private static final boolean PILOT_ONLY = "1".equals(System.getenv("FC_BENCH_PILOT"));
    private static final boolean SKINPACK_ONLY = "1".equals(System.getenv("FC_BENCH_SKINPACK"));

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
            if (mc.screen != null && !"quest-book".equals(now.name)) mc.setScreen(null);   // the first join asks for a magic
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
        out.add(new Step(() -> {}, 1600, null, p -> !com.arcaneguilds.quest.QuestWorld.busy()));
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
        if (SKINPACK_ONLY) return skinpackPlan(mc, out);
        if (PILOT_ONLY) return pilotPlan(mc, out);
        // everybody new, side by side
        int residents = com.arcaneguilds.quest.QuestCatalog.bundled().npcs().size();
        for (int row = 0; row * 5 < residents; row++) {
            int from = row * 5;
            out.add(new Step(() -> server(mc, p -> {
                QuestProbe.clear(p);
                QuestProbe.lineUp(p, home, from, 5);
                aim(mc, p, home.add(0, .3, 5), home.add(0, 1.2, 0));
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
        // FC_BENCH_SITES picks other landmarks: site=person,site=person
        String sites = System.getenv().getOrDefault("FC_BENCH_SITES", "face_canyon=face_canyon_sentinel,cube_shadow=cube_shore_exorcist,"
                + "moonlit_shrine=moon_shrine_novice,lacrima_mine=lacrima_vale_foreman,sun_village=flame_altar_apprentice");
        int place = 0;
        for (String pair : sites.split(",")) giver(out, mc, -++place, pair.split("=")[0], pair.split("=")[1], 4.2, 22);
        return out;
    }

    /** Deterministic six-actor visual review pilot + collision comparisons (FC_BENCH_PILOT=1). */
    private static List<Step> pilotPlan(Minecraft mc, List<Step> out) {
        final String TAG = System.getenv().getOrDefault("FC_BENCH_TAG", "before");
        // Full 6-actor pilot lineup + Duke's Hired Guard for captain comparison.
        Runnable spawnLineupNoNames = () -> server(mc, p -> {
            QuestProbe.clear(p);
            double[] xs = {-4.5, -3.0, -1.5, 0.0, 1.5, 3.0, 4.5};
            QuestProbe.pilotNpc(p, "guild_master", home.add(xs[0], 0, 0), 0, false);
            QuestProbe.pilotNpc(p, "s_class_trial_proctor", home.add(xs[1], 0, 0), 0, false);
            QuestProbe.pilotNpc(p, "celestial_mage_ally", home.add(xs[2], 0, 0), 0, false);
            QuestProbe.pilotNpc(p, "author_son", home.add(xs[3], 0, 0), 0, false);
            QuestProbe.pilotFoe(p, "daybreak/slip_past_the_patrol", 1, home.add(xs[4], 0, 0), 0, false);
            QuestProbe.pilotFoe(p, "daybreak/captain_of_the_hired", 1, home.add(xs[5], 0, 0), 0, false);
            QuestProbe.pilotFoe(p, "daybreak/the_dukes_guard", 2, home.add(xs[6], 0, 0), 0, false);
        });
        out.add(new Step(spawnLineupNoNames, 20, null, null));
        out.add(new Step(() -> server(mc, p -> aim(mc, p, home.add(0, .2, 6.2), home.add(0, 1.1, 0))), 30, TAG + "-pilot-lineup-front", null));
        out.add(new Step(() -> server(mc, p -> aim(mc, p, home.add(4.5, .5, 4.8), home.add(0, 1.1, 0))), 24, TAG + "-pilot-lineup-3q", null));
        out.add(new Step(() -> server(mc, p -> aim(mc, p, home.add(0, .2, -6.2), home.add(0, 1.1, 0))), 24, TAG + "-pilot-lineup-back", null));
        out.add(new Step(() -> server(mc, p -> aim(mc, p, home.add(0, .4, 10.0), home.add(0, 1.1, 0))), 24, TAG + "-pilot-lineup-10m", null));

        // Guild Master vs S-Class Trial Proctor (close pair, no tags).
        out.add(new Step(() -> server(mc, p -> {
            QuestProbe.clear(p);
            QuestProbe.pilotNpc(p, "guild_master", home.add(-0.9, 0, 0), 0, false);
            QuestProbe.pilotNpc(p, "s_class_trial_proctor", home.add(0.9, 0, 0), 0, false);
            aim(mc, p, home.add(0, .0, 3.2), home.add(0, 1.05, 0));
        }), 30, TAG + "-guild-pair-front", null));
        out.add(new Step(() -> server(mc, p -> aim(mc, p, home.add(2.6, .2, 2.0), home.add(0, 1.05, 0))), 24, TAG + "-guild-pair-3q", null));
        out.add(new Step(() -> server(mc, p -> aim(mc, p, home.add(0, .0, -3.2), home.add(0, 1.05, 0))), 24, TAG + "-guild-pair-back", null));

        // Key Bearer (celestial_mage_ally) & Author's Son (author_son) close-up pair.
        out.add(new Step(() -> server(mc, p -> {
            QuestProbe.clear(p);
            QuestProbe.pilotNpc(p, "celestial_mage_ally", home.add(-0.9, 0, 0), 0, false);
            QuestProbe.pilotNpc(p, "author_son", home.add(0.9, 0, 0), 0, false);
            aim(mc, p, home.add(0, .0, 3.0), home.add(0, 1.05, 0));
        }), 30, TAG + "-npc-pair-front", null));
        out.add(new Step(() -> server(mc, p -> aim(mc, p, home.add(-2.4, .2, 2.1), home.add(0, 1.05, 0))), 24, TAG + "-npc-pair-3q", null));
        out.add(new Step(() -> server(mc, p -> aim(mc, p, home.add(0, .0, -3.0), home.add(0, 1.05, 0))), 24, TAG + "-npc-pair-back", null));

        // Daybreak trio: Mansion Guard vs Mansion Captain vs Duke's Hired Guard (idle + swinging + crouch).
        out.add(new Step(() -> server(mc, p -> {
            QuestProbe.clear(p);
            QuestProbe.pilotFoe(p, "daybreak/slip_past_the_patrol", 1, home.add(-1.5, 0, 0), 0, false);
            QuestProbe.pilotFoe(p, "daybreak/captain_of_the_hired", 1, home.add(0.0, 0, 0), 0, false);
            QuestProbe.pilotFoe(p, "daybreak/the_dukes_guard", 2, home.add(1.5, 0, 0), 0, false);
            aim(mc, p, home.add(0, .0, 3.8), home.add(0, 1.05, 0));
        }), 30, TAG + "-daybreak-front", null));
        out.add(new Step(() -> server(mc, p -> aim(mc, p, home.add(2.9, .2, 2.6), home.add(0, 1.05, 0))), 24, TAG + "-daybreak-3q", null));
        out.add(new Step(() -> server(mc, p -> aim(mc, p, home.add(0, .0, -3.8), home.add(0, 1.05, 0))), 24, TAG + "-daybreak-back", null));
        out.add(new Step(() -> server(mc, p -> {
            for (var m : p.serverLevel().getEntitiesOfClass(com.arcaneguilds.quest.StoryMage.class, p.getBoundingBox().inflate(12))) {
                m.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            }
            aim(mc, p, home.add(2.6, .2, 2.8), home.add(0, 1.05, 0));
        }), 3, TAG + "-daybreak-attack", null));

        // Concrete collision check: all 4 ogre_collector users side by side.
        out.add(new Step(() -> server(mc, p -> {
            QuestProbe.clear(p);
            QuestProbe.pilotNpc(p, "black_market_broker", home.add(-2.4, 0, 0), 0, false);
            QuestProbe.pilotFoe(p, "x791/debts_to_twilight_ogre", 1, home.add(-0.8, 0, 0), 0, false);
            QuestProbe.pilotFoe(p, "x791/debts_to_twilight_ogre", 2, home.add(0.8, 0, 0), 0, false);
            QuestProbe.pilotFoe(p, "x791/collectors_at_the_door", 2, home.add(2.4, 0, 0), 0, false);
            aim(mc, p, home.add(0, .2, 4.6), home.add(0, 1.1, 0));
        }), 30, TAG + "-ogre-collision-front", null));

        // With name tags visible + Night lighting.
        out.add(new Step(() -> server(mc, p -> {
            QuestProbe.clear(p);
            double[] xs = {-4.5, -3.0, -1.5, 0.0, 1.5, 3.0, 4.5};
            QuestProbe.pilotNpc(p, "guild_master", home.add(xs[0], 0, 0), 0, true);
            QuestProbe.pilotNpc(p, "s_class_trial_proctor", home.add(xs[1], 0, 0), 0, true);
            QuestProbe.pilotNpc(p, "celestial_mage_ally", home.add(xs[2], 0, 0), 0, true);
            QuestProbe.pilotNpc(p, "author_son", home.add(xs[3], 0, 0), 0, true);
            QuestProbe.pilotFoe(p, "daybreak/slip_past_the_patrol", 1, home.add(xs[4], 0, 0), 0, true);
            QuestProbe.pilotFoe(p, "daybreak/captain_of_the_hired", 1, home.add(xs[5], 0, 0), 0, true);
            QuestProbe.pilotFoe(p, "daybreak/the_dukes_guard", 2, home.add(xs[6], 0, 0), 0, true);
            aim(mc, p, home.add(0, .2, 6.2), home.add(0, 1.2, 0));
            mc.execute(() -> mc.options.hideGui = false);
        }), 30, TAG + "-pilot-lineup-names", null));
        out.add(new Step(() -> {
            mc.options.hideGui = true;
            run(mc, "time set 18000");
        }, 30, TAG + "-pilot-lineup-night", null));
        out.add(new Step(() -> run(mc, "time set 5000"), 5, null, null));
        return out;
    }

    /** Captures all mapped residents and story fighters for local resource-pack verification (FC_BENCH_SKINPACK=1). */
    private static List<Step> skinpackPlan(Minecraft mc, List<Step> out) {
        String[] res = {
                "guild_master", "celestial_mage_ally", "spirit_world_herald", "council_watcher", "forest_saint",
                "guild_barkeep", "last_council_survivor", "guild_alliance_envoy", "guide_tenrou", "guide_x791",
                "resort_captive", "crocus_palace_guard", "guild_trainer", "guild_scout", "guild_quartermaster",
                "job_board_clerk", "lost_exceed_scout", "worried_boy", "mansion_maid", "seven_years_caretaker",
                "reformed_debt_collector", "galuna_village_chief"
        };
        for (int i = 0; i < res.length; i += 5) {
            final int from = i, count = Math.min(5, res.length - i), row = i / 5 + 1;
            out.add(new Step(() -> server(mc, p -> {
                QuestProbe.clear(p);
                for (int k = 0; k < count; k++) {
                    double x = (k - (count - 1) / 2.0) * 1.65;
                    QuestProbe.pilotNpc(p, res[from + k], home.add(x, 0, 0), 0, false);
                }
                aim(mc, p, home.add(0, .2, 5.4), home.add(0, 1.05, 0));
            }), 30, "fullpack-res-" + row, null));
        }

        record Foe(String quest, int task) {}
        List<Foe> foes = List.of(
                new Foe("daybreak/slip_past_the_patrol", 1),
                new Foe("daybreak/the_library_vault", 2),
                new Foe("eisenwald/shadows_on_the_platform", 1),
                new Foe("eisenwald/shadows_on_the_platform", 2),
                new Foe("eisenwald/reaper_of_eisenwald", 1),
                new Foe("galuna_island/stop_the_revival", 2),
                new Foe("phantom_lord/wounds_in_the_guild", 1),
                new Foe("phantom_lord/the_walking_guild", 2),
                new Foe("phantom_lord/element_of_water", 1),
                new Foe("phantom_lord/element_of_fire", 1),
                new Foe("phantom_lord/phantom_lord_master", 2),
                new Foe("phantom_lord/phantom_lord_master", 3),
                new Foe("loke/spirits_trial", 1),
                new Foe("tower_of_heaven/cells_of_the_tower", 2),
                new Foe("tower_of_heaven/the_towers_holy_mage", 1),
                new Foe("battle_of_fairy_tail/runes_across_town", 2),
                new Foe("battle_of_fairy_tail/eyes_of_stone", 1),
                new Foe("battle_of_fairy_tail/souls_in_the_square", 1),
                new Foe("battle_of_fairy_tail/lightning_heir", 2),
                new Foe("oracion_seis/ambush_in_worth_woodsea", 1),
                new Foe("oracion_seis/ambush_in_worth_woodsea", 2),
                new Foe("oracion_seis/girl_from_the_hidden_guild", 2),
                new Foe("oracion_seis/nirvana_awakens", 1),
                new Foe("oracion_seis/breaking_the_six_prayers", 1),
                new Foe("oracion_seis/the_last_prayer", 1),
                new Foe("edolas_story/escape_from_the_royal_city", 1),
                new Foe("tenrou/eight_paths_of_tenrou", 2),
                new Foe("tenrou/the_dark_guild_lands", 1),
                new Foe("tenrou/the_dark_guild_lands", 2),
                new Foe("tenrou/kin_of_purgatory", 1),
                new Foe("tenrou/grimoires_master", 1),
                new Foe("x791/debts_to_twilight_ogre", 1),
                new Foe("x791/collectors_at_the_door", 1),
                new Foe("x791/home_from_tenrou", 1),
                new Foe("grand_magic_games/day_one_hidden", 2),
                new Foe("grand_magic_games/day_two_chariot", 2),
                new Foe("grand_magic_games/day_three_pandemonium", 1),
                new Foe("grand_magic_games/day_four_naval_battle", 2),
                new Foe("grand_magic_games/day_four_naval_battle", 3),
                new Foe("grand_magic_games/day_five_last_team", 2),
                new Foe("grand_magic_games/the_eclipse_gate", 2),
                new Foe("sun_village/shadows_of_succubus_eye", 2),
                new Foe("tartaros/guard_the_old_councillors", 1),
                new Foe("tartaros/guard_the_old_councillors", 2)
        );
        for (int i = 0; i < foes.size(); i += 5) {
            final int from = i, count = Math.min(5, foes.size() - i), row = i / 5 + 1;
            out.add(new Step(() -> server(mc, p -> {
                QuestProbe.clear(p);
                for (int k = 0; k < count; k++) {
                    double x = (k - (count - 1) / 2.0) * 1.75;
                    var f = foes.get(from + k);
                    QuestProbe.pilotFoe(p, f.quest(), f.task(), home.add(x, 0, 0), 0, false);
                }
                aim(mc, p, home.add(0, .25, 6.2), home.add(0, 1.15, 0));
            }), 30, "fullpack-foe-" + row, null));
        }
        return out;
    }
}
