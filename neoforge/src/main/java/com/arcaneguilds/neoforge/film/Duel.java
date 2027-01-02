package com.arcaneguilds.neoforge.film;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.MoveRole;
import com.arcaneguilds.magic.progress.ProgressionConfig;
import com.arcaneguilds.magic.progress.Stats;
import com.arcaneguilds.magic.progress.XpCurve;
import com.arcaneguilds.quest.QuestFoeAi;
import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Real fights for the film: a real mage (level, stat points, Mana, cooldowns) against a real lord of the wild, and a
 * player who reacts late, circles, jumps and misses. Nothing is staged, so the numbers in the video are the game's.
 */
final class Duel {
    private static final Random RANDOM = new Random();
    static boolean on;
    /** The keys held now and where the mouse points; read by the client. */
    static volatile String[] keys = {};
    static volatile Vec3 aim;
    static volatile boolean over;
    private static Mob foe;
    private static long began, nextKeys, nextCast, nextPunch, release, react;
    private static int slot, side = 1;
    private static boolean warned;
    private static float foeLast, selfLast;

    private Duel() {}

    /** mage school level prestige spells: a mage as the game makes one, in survival, with that many spells. */
    static void mage(ServerPlayer p, String school, int level, int prestige, int spells) {
        p.removeAllEffects();
        p.setGameMode(GameType.SURVIVAL);
        var s = School.find(school);
        var d = Casting.state(p);
        d.setProgress(level, XpCurve.xpForLevel(level, prestige, ProgressionConfig.DEFAULT), prestige);
        d.rebind(s);
        d.setProgress(level, XpCurve.xpForLevel(level, prestige, ProgressionConfig.DEFAULT), prestige);
        d.setStats(Stats.allocateFor(level, s, Stats.config()), true, 0);
        var catalog = MagicKits.active();
        var kit = catalog.schools().get(s.id);
        var deck = new ArrayList<MoveDef>(kit.starterMoves().stream().map(catalog::move).toList());
        kit.poolMoves().stream().map(catalog::move).filter(m -> m != null && m.role() != MoveRole.DEFENSIVE && m.damage() > 0
                && !m.signature() && m.requiresItems().isEmpty() && m.form() == null && !LoadoutRules.isFormOnly(m)
                && !LoadoutRules.slotless(m) && !deck.contains(m)).forEach(deck::add);
        var ids = deck.subList(0, Math.min(Math.min(spells, LoadoutRules.slots(d)), deck.size())).stream().map(MoveDef::id).toList();
        d.setLoadout(d.loadout().withLearned(ids));
        boolean ok = LoadoutRules.set(catalog, d, ids);
        Power.syncAttributes(p);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        d.regen(d.maxMana());
        ModNetwork.claim(p);
        ModNetwork.sync(p);
        LogUtils.getLogger().info("[film] mage {} level {} health {} ({}) spells {} {}", school, level, Power.shown(p.getMaxHealth()), p.getMaxHealth(), ids, ok);
    }

    /** The real lord of this land, at the strength the game gives it for the player's rating. */
    static void lord(ServerPlayer p, Vec3 at) throws ReflectiveOperationException {
        var c = Class.forName("com.arcaneguilds.quest.WildLords");
        c.getMethod("stop").invoke(null);
        var pos = BlockPos.containing(at);
        var of = c.getDeclaredMethod("of", ServerLevel.class, BlockPos.class);
        of.setAccessible(true);
        Object lord = of.invoke(null, p.serverLevel(), pos);
        var spawn = c.getDeclaredMethod("spawn", ServerLevel.class, lord.getClass(), BlockPos.class, ServerPlayer.class);
        spawn.setAccessible(true);
        boolean ok = (boolean) spawn.invoke(null, p.serverLevel(), lord, pos, p);
        foe = p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(40), m -> m.getMaxHealth() > 60).stream()
                .max(java.util.Comparator.comparingDouble(m -> m.getMaxHealth())).orElse(null);
        LogUtils.getLogger().info("[film] lord {} {} health {} ({})", ok, lord, foe == null ? "-" : Power.shown(foe.getMaxHealth()), foe == null ? 0 : foe.getMaxHealth());
    }

    static void freeze(boolean still) {
        if (foe != null) foe.setNoAi(still);
    }

    static void start(ServerPlayer p) {
        on = true;
        over = false;
        began = p.serverLevel().getGameTime();
        nextKeys = nextCast = nextPunch = react = 0;
        release = -1;
        slot = 0;
        foeLast = foe == null ? 0 : foe.getHealth();
        selfLast = p.getHealth();
        if (foe != null) {
            foe.setNoAi(false);
            foe.setTarget(p);
            aim = foe.getBoundingBox().getCenter();
        }
    }

    static void stop() {
        on = false;
        keys = new String[0];
    }

    /** Once a server tick while a fight is on. */
    static void tick(ServerPlayer p) {
        if (!on || foe == null) return;
        long now = p.serverLevel().getGameTime(), t = now - began;
        if (Math.abs(foe.getHealth() - foeLast) > .01) {
            LogUtils.getLogger().info("[film] t {} boss -{} left {} of {} ({})", t, Power.shown(foeLast - foe.getHealth()), Power.shown(foe.getHealth()), Power.shown(foe.getMaxHealth()), slot);
            foeLast = foe.getHealth();
        }
        if (p.getHealth() < selfLast - .01) LogUtils.getLogger().info("[film] t {} hero -{} left {} of {}", t, Power.shown(selfLast - p.getHealth()), Power.shown(p.getHealth()), Power.shown(p.getMaxHealth()));
        selfLast = p.getHealth();
        if (!p.isAlive() || !foe.isAlive()) {
            if (!over) LogUtils.getLogger().info("[film] t {} {}", t, p.isAlive() ? "WON" : "LOST");
            over = true;
            keys = new String[0];
            return;
        }
        aim = foe.getBoundingBox().getCenter().add(0, foe.getBbHeight() * .1, 0);
        double gap = foe.position().subtract(p.position()).multiply(1, 0, 1).length() - foe.getBbWidth() / 2;
        boolean sees = p.hasLineOfSight(foe), winding = QuestFoeAi.windingUp(foe) && gap < 12;
        if (winding && !warned) {                 // sees it coming a moment late, and not every time
            warned = true;
            if (RANDOM.nextDouble() < .75) react = now + 5 + RANDOM.nextInt(5);
        } else if (!winding) warned = false;
        if (react > 0 && now >= react) {
            react = 0;
            side = RANDOM.nextBoolean() ? 1 : -1;
            keys = new String[] {"s", side > 0 ? "a" : "d", "sprint", "jump"};
            nextKeys = now + 9;
        } else if (now >= nextKeys) {
            if (RANDOM.nextInt(3) == 0) side = -side;
            String across = side > 0 ? "a" : "d";
            var k = new ArrayList<String>();
            if (gap > 11 || !sees) k.addAll(List.of("w", "sprint"));
            else if (gap < 5) k.add("s");
            else if (RANDOM.nextInt(4) == 0) k.add("w");
            if (gap <= 12 && RANDOM.nextInt(6) > 0) k.add(across);
            if (RANDOM.nextInt(5) == 0) k.add("jump");
            Vec3 home = Film.middle().subtract(p.position()).multiply(1, 0, 1);
            if (home.length() > 11) {             // back towards the open field
                double turn = net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(Math.atan2(-home.x, home.z)) - p.getYRot());
                k.clear();
                if (Math.abs(turn) < 65) k.add("w");
                if (Math.abs(turn) > 115) k.add("s");
                if (turn > 25 && turn < 155) k.add("d");
                if (turn < -25 && turn > -155) k.add("a");
                k.add("sprint");
            }
            keys = k.toArray(String[]::new);
            nextKeys = now + 7 + RANDOM.nextInt(16);
        }
        if (gap < 2.6 && sees && now >= nextPunch) {
            p.attack(foe);
            p.swing(InteractionHand.MAIN_HAND, true);
            nextPunch = now + 13 + RANDOM.nextInt(6);
        }
        if (release >= 0) {
            if (now >= release) {
                Casting.input(p, "release" + slot);
                release = -1;
            }
            return;
        }
        if (now < nextCast || !sees) return;
        var d = Casting.state(p);
        for (int i = 1; i <= 6; i++) {
            int next = (slot + i - 1) % 6 + 1;
            var m = Casting.slotDef(p, d, next);
            if (m == null || !d.canCast(m, now) || gap > Math.max(2.5, Math.max(m.range(), m.radius()))) continue;
            Casting.input(p, "start" + next);
            LogUtils.getLogger().info("[film] t {} cast {}", t, m.id());
            slot = next;
            if (m.charge()) release = now + 14;
            nextCast = now + m.windupTicks() + 10 + RANDOM.nextInt(14);
            return;
        }
    }
}
