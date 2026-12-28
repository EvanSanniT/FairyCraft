package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.ArmourUpgrades;
import com.arcaneguilds.magic.client.CrateBench.Step;
import com.arcaneguilds.magic.gear.FairyArmourItem;
import com.arcaneguilds.magic.gear.GearSlots;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import com.arcaneguilds.quest.BossFights;
import com.arcaneguilds.quest.BossRematches;
import com.arcaneguilds.quest.BossTwists;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.StoryBattles;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Bench pictures of boss parts, the rematch window, twists, the Jupiter cannon and upgraded armour; {@code FC_BENCH_BOSS=1}. */
final class BossFightBench {
    private BossFightBench() {}

    static final boolean ONLY = "1".equals(System.getenv("FC_BENCH_BOSS"));
    private static final String APE = "hakobe/the_ape_king", REAPER = "eisenwald/reaper_of_eisenwald", MASTER = "phantom_lord/phantom_lord_master";

    /** {@code FC_BENCH_BOSS_SET=fights} leaves out the armour and the pages. */
    private static final boolean FIGHTS = "fights".equals(System.getenv("FC_BENCH_BOSS_SET"));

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
        if (s != null) s.execute(() -> what.accept(s.getPlayerList().getPlayers().get(0)));
    }

    private static void boss(ServerPlayer p, Consumer<Mob> what) {
        for (var e : p.serverLevel().getAllEntities()) if (e instanceof Mob m && m.isAlive() && BossFights.fighting(m)) what.accept(m);
    }

    private static void finish(ServerPlayer p, String quest) {
        var q = QuestCatalog.active().quest(quest);
        for (var req : q.requires()) {
            var r = QuestCatalog.active().quest(req);
            Quests.start(p, r);
            Quests.forceComplete(p, r);
        }
        Quests.start(p, q);
        Quests.forceComplete(p, q);
    }

    /** Puts the camera {@code far} blocks from the boss, {@code turn} degrees off its front, looking at it. */
    private static void view(Minecraft mc, double far, double turn, double high) {
        server(mc, p -> boss(p, m -> {
            m.setNoAi(true);
            double a = Math.toRadians(m.yBodyRot + turn);
            double x = m.getX() - Math.sin(a) * far, z = m.getZ() + Math.cos(a) * far, y = m.getY() + high;
            double dy = m.getY() + m.getBbHeight() * .55 - y - 1.62;
            float yaw = (float) Math.toDegrees(Math.atan2(x - m.getX(), m.getZ() - z)), pitch = (float) -Math.toDegrees(Math.atan2(dy, far));
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), x, y, z, yaw, pitch);
            mc.execute(() -> AutoBench.aim(yaw, pitch));
        }));
    }

    private static void fight(List<Step> out, Minecraft mc, String quest, List<BossTwists> twists) {
        out.add(new Step(() -> server(mc, p -> {
            StoryBattles.leave(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            BossFights.set(p, quest, twists);
            BossRematches.start(p, quest, 1);
        }), 260, null));
        out.add(new Step(() -> server(mc, p -> p.setGameMode(net.minecraft.world.level.GameType.CREATIVE)), 60, null));
    }

    private static void wear(Minecraft mc, String set, int level, ArmourUpgrades.Power power) {
        server(mc, p -> {
            for (Slot slot : Slot.values()) {
                GearSlots.ready(p).setItem(slot.ordinal(), ArmourUpgrades.set(FairyArmourItem.stack(slot, "arcaneguilds:" + set), level, power));
                if (!GearSlots.shown(p, slot)) GearSlots.toggleShown(p, slot);
            }
        });
    }

    private static List<Step> plan(Minecraft mc) {
        var out = new ArrayList<Step>();
        out.add(new Step(() -> {
            AutoBench.server(mc, "kill @e[type=armor_stand]");
            AutoBench.server(mc, "gamemode creative @a");
            AutoBench.server(mc, "time set 6000");
            AutoBench.server(mc, "difficulty normal");
            AutoBench.server(mc, "fc magic set @p fire");
            mc.options.guiScale().set(2);
            mc.resizeDisplay();
            mc.options.hideGui = false;
        }, 40, null));
        // armour first, in front of the wearer
        Object[][] looks = {{"crocus_royal_guard_armour", 0, null, "plain"}, {"crocus_royal_guard_armour", 5, ArmourUpgrades.Power.GUARD, "five"},
                {"crocus_royal_guard_armour", 10, ArmourUpgrades.Power.FURY, "ten-fury"}, {"guild_uniform", 10, ArmourUpgrades.Power.FLOW, "ten-flow"},
                {"sun_village_giant_furs", 10, ArmourUpgrades.Power.GUARD, "ten-guard"}};
        if (!FIGHTS) for (var l : looks) out.add(new Step(() -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            AutoBench.aim(20, 8);
            wear(mc, (String) l[0], (Integer) l[1], (ArmourUpgrades.Power) l[2]);
        }, 60, "armour-" + l[3]));
        out.add(new Step(() -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK), 20, "armour-back"));
        out.add(new Step(() -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            wear(mc, "crocus_royal_guard_armour", 6, ArmourUpgrades.Power.FURY);
            server(mc, p -> {
                for (var f : ArmourUpgrades.Family.values()) {
                    p.getInventory().add(new ItemStack(f.basic(), 40));
                    p.getInventory().add(new ItemStack(f.core(), 3));
                }
                for (String q : new String[] {APE, REAPER, MASTER}) finish(p, q);
            });
        }, 30, null));
        if (!FIGHTS) for (int[] s : new int[][] {{1280, 720, 2}, {1280, 720, 3}, {740, 480, 2}}) {
            out.add(new Step(() -> {
                mc.setScreen(null);
                mc.getWindow().setWindowed(s[0], s[1]);
                mc.options.guiScale().set(s[2]);
                mc.resizeDisplay();
            }, 20, null));
            out.add(new Step(() -> mc.setScreen(PlayerMenuScreen.openArmour(Slot.CHEST, false)), 10, "page-list-" + s[0] + "-" + s[2]));
            out.add(new Step(() -> mc.setScreen(PlayerMenuScreen.openArmour(Slot.CHEST, true)), 10, "page-up-" + s[0] + "-" + s[2]));
            out.add(new Step(() -> server(mc, p -> {
                BossFights.set(p, MASTER, List.of(BossTwists.STARFALL, BossTwists.MIRROR_MAGIC));
                BossRematches.openWindow(p, "phantom_summit");
            }), 20, "window-" + s[0] + "-" + s[2]));
        }
        out.add(new Step(() -> {
            mc.setScreen(null);
            mc.getWindow().setWindowed(1280, 720);
            mc.options.guiScale().set(2);
            mc.resizeDisplay();
        }, 20, null));
        fight(out, mc, APE, List.of(BossTwists.STARFALL, BossTwists.FURY));
        out.add(new Step(() -> view(mc, 7, 15, .5), 30, "ape-front"));
        out.add(new Step(() -> view(mc, 6, -60, .5), 16, "ape-side"));
        out.add(new Step(() -> view(mc, 11, 20, 2), 26, "ape-star-1"));
        for (int i = 2; i < 7; i++) out.add(new Step(() -> {}, 9, "ape-star-" + i));
        fight(out, mc, REAPER, List.of(BossTwists.FROZEN_FLOOR, BossTwists.GLASS));
        out.add(new Step(() -> view(mc, 5, 20, .3), 30, "reaper-front"));
        out.add(new Step(() -> view(mc, 5, 180, .3), 16, "reaper-back"));
        fight(out, mc, MASTER, List.of(BossTwists.FEATHERWEIGHT, BossTwists.GLASS));
        out.add(new Step(() -> view(mc, 5, 15, .3), 30, "master-front"));
        out.add(new Step(() -> summit(mc), 20, "cannon-idle"));
        out.add(new Step(() -> server(mc, p -> boss(p, m -> m.setHealth(m.getMaxHealth() * .5f))), 40, "cannon-start"));
        out.add(new Step(() -> {}, 230, "cannon-half"));
        out.add(new Step(() -> {}, 190, "cannon-full"));
        out.add(new Step(() -> {}, 46, "cannon-fire"));
        for (int i = 0; i < 4; i++) out.add(new Step(() -> {}, 4, "cannon-fire-" + i));
        return out;
    }

    private static void summit(Minecraft mc) {
        server(mc, p -> {
            var b = StoryBattles.battleOf(p.getUUID());
            if (b == null) return;
            var from = b.origin;
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), from.getX() + 47, from.getY() + 11, from.getZ() + 60, 180, 10);
            mc.execute(() -> AutoBench.aim(180, 10));
        });
    }
}
