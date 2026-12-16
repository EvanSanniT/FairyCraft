package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.world.spirit.GardenRules;
import com.arcaneguilds.world.spirit.SilverGarden;
import com.arcaneguilds.world.spirit.SpiritBuilds;
import com.arcaneguilds.world.spirit.SpiritWorld;
import com.arcaneguilds.world.spirit.ZodiacHost;
import com.arcaneguilds.world.spirit.ZodiacIsles;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step S1.5: the Silver Garden's chores and silver keys, the star bridge, and the Banquet Terrace's feast. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class SilverGardenTests {
    private static ServerPlayer visitor(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(p).school = School.CELESTIAL_SPIRIT;
        SpiritWorld.enter(p);
        return p;
    }

    private static BlockPos spot(ServerPlayer p, String name) {
        return SpiritBuilds.layout(p.server).spot(name);
    }

    private static void standAt(ServerPlayer p, BlockPos at) {
        p.teleportTo(p.serverLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
    }

    @GameTest(template = "empty", batch = "garden", timeoutTicks = 200)
    public static void theStarBridgeWalksFromThePlazaToTheGarden(GameTestHelper h) {
        var p = visitor(h);
        var level = p.serverLevel();
        var arrive = spot(p, "garden_arrive");
        h.assertTrue(arrive != null, "the garden has an arrival point");
        // walk the centre line from the plaza's south rim to the garden: floor all the way, headroom all the way
        for (int z = 14; z <= arrive.getZ(); z++) {
            var at = new BlockPos(0, arrive.getY(), z);
            h.assertFalse(level.getBlockState(at.below()).isAir(), "floor under " + at);
            h.assertTrue(level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                    && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty(), "room to walk at " + at);
        }
        standAt(p, arrive);
        h.runAfterDelay(60, () -> {
            var g = ZodiacIsles.host(ZodiacHost.GARDENER);
            var s = ZodiacIsles.host(ZodiacHost.STEWARD);
            h.assertTrue(g != null && s != null, "the Head Gardener and the Banquet Steward appear");
            h.assertTrue(g.getCustomName().getString().equals(GardenRules.GARDENER), "a title: " + g.getCustomName().getString());
            h.assertTrue(s.getCustomName().getString().equals(GardenRules.STEWARD), "a title: " + s.getCustomName().getString());
            h.assertTrue(g.position().distanceTo(spot(p, "gardener").getBottomCenter()) < 1.5, "the gardener by the fountain");
            SpiritWorld.leave(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "garden", timeoutTicks = 400)
    public static void tendingTheDaysChoresPaysAndTheFourthDayBringsAKey(GameTestHelper h) {
        var p = visitor(h);
        var extra = PlayerStore.INSTANCE.extra(p);
        extra.putInt("arcaneguilds.garden_misses", GardenRules.PITY);      // three dry days: today is certain
        extra.remove("arcaneguilds.garden_paid");
        var todo = SilverGarden.today(p);
        h.assertTrue(todo.size() == GardenRules.CHORES, "six chores: " + todo);
        var d = PlayerStore.INSTANCE.magic(p);
        long xp = d.level() * 1_000_000_000_000L + d.xp();
        int before = d.collection().arsenal().size();
        p.setShiftKeyDown(true);
        for (int k = 0; k < todo.size(); k++) {
            var s = spot(p, "tend_" + todo.get(k));
            h.runAfterDelay(2 + k * 40, () -> {
                standAt(p, s);
                p.setShiftKeyDown(true);
            });
        }
        h.runAfterDelay(2 + todo.size() * 40 + 10, () -> {
            h.assertTrue(Integer.bitCount(SilverGarden.doneMask(p)) == GardenRules.CHORES, "every chore tended: " + SilverGarden.doneMask(p));
            h.assertTrue(SilverGarden.paidToday(p), "paid for today");
            h.assertTrue(d.level() * 1_000_000_000_000L + d.xp() > xp, "chores pay XP");
            h.assertTrue(d.collection().arsenal().size() == before + 1, "the fourth day brings a silver key: " + d.collection().arsenal());
            h.assertTrue(extra.getInt("arcaneguilds.garden_misses") == 0, "and resets the count");
            p.setShiftKeyDown(false);
            SpiritWorld.leave(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "garden", timeoutTicks = 100)
    public static void theFeastBoostsTrainingOncePerStay(GameTestHelper h) {
        var p = visitor(h);
        PlayerStore.INSTANCE.extra(p).remove("arcaneguilds.feast_stay");
        h.assertTrue(SilverGarden.xpBoost(p) == 1.0 || SilverGarden.xpBoost(p) == GardenRules.FEAST_BOOST, "a boost is 1 or the feast's");
        PlayerStore.INSTANCE.extra(p).remove("arcaneguilds.feast_until");
        h.assertTrue(SilverGarden.xpBoost(p) == 1.0, "no feast, no boost");
        h.assertTrue(SilverGarden.feast(p), "the steward serves the feast");
        h.assertTrue(SilverGarden.xpBoost(p) == GardenRules.FEAST_BOOST, "the feast boosts XP");
        h.assertTrue(Progression.xpBoost.applyAsDouble(p) == GardenRules.FEAST_BOOST, "and progression uses it");
        h.assertFalse(SilverGarden.feast(p), "only once per stay");
        SpiritWorld.leave(p);
        h.runAfterDelay(3, () -> SpiritWorld.enter(p));          // a later stay (stays are told apart by game time)
        h.runAfterDelay(5, () -> {
            h.assertTrue(SilverGarden.feast(p), "a new stay, a new feast");
            PlayerStore.INSTANCE.extra(p).remove("arcaneguilds.feast_until");
            SpiritWorld.leave(p);
            h.succeed();
        });
    }
}
