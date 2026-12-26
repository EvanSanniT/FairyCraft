package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Evan (Dec 26): "when you increase your stats it should affect your magic", tried with real spells. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public final class StatPowerTests {
    @GameTest(template = "empty", batch = "stat-power")
    public static void speedShortensWaitsAndCasts(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var d = Casting.state(p);
        d.rebind(School.HIGH_SPEED);
        MoveDef m = MagicKits.active().moves().values().stream().filter(x -> x.school().equals(School.HIGH_SPEED.id)
                && FairFights.category(x).equals("single_target") && x.cooldownTicks() >= 24)
                .findFirst().orElseThrow();
        for (Stat s : Stat.values()) Stats.setStat(p, s, 0);
        int slow = Casting.displayCooldown(d, m), slowCast = cast(d);
        Stats.setStat(p, Stat.SPEED, 200);
        int fast = Casting.displayCooldown(d, m), fastCast = cast(d);
        h.assertTrue(fast < slow * .8 && fastCast < slowCast, m.id() + ": wait " + slow + " to " + fast + ", cast "
                + slowCast + " to " + fastCast);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    private static int cast(com.arcaneguilds.magic.MagicData d) {
        return Stats.windupTicks(20, d.stat(Stat.FOCUS), d.stat(Stat.SPEED), d.schoolId(), Stats.config());
    }

    @GameTest(template = "empty", batch = "stat-power")
    public static void everyStatThatShouldMakesSpellsHitHarder(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        Casting.state(p).rebind(School.SWORD_MAGIC);
        for (Stat s : Stat.values()) Stats.setStat(p, s, 0);
        float bare = Stats.magicPowerMultiplier(p);
        Stats.setStat(p, Stat.STRENGTH, 100);
        float strong = Stats.magicPowerMultiplier(p);
        Stats.setStat(p, Stat.FOCUS, 100);
        float both = Stats.magicPowerMultiplier(p);
        h.assertTrue(Math.abs(strong - bare - .6f) < .01f, "Strength is a sword mage's main stat: " + bare + " to " + strong);
        h.assertTrue(Math.abs(both - strong - .3f) < .01f, "Focus helps every magic: " + strong + " to " + both);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** A foe just out of reach at Level 1 is hit by the same spell at Prestige III, Level 100. */
    @GameTest(template = "empty", batch = "stat-power", timeoutTicks = 200)
    public static void aStrongMageReachesFurther(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setNoGravity(true);
        p.moveTo(h.absolutePos(new BlockPos(1, 44, 0)).getCenter());  // over the walls around the test
        var d = Casting.state(p);
        d.rebind(School.FIRE);
        MoveDef m = MagicKits.def("arcaneguilds:ember_whip");
        var foe = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(1, 44, 3));
        foe.setNoGravity(true);
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        foe.setHealth(1000);
        // The golem stands a little past the spell's Level 1 reach.
        foe.moveTo(p.getX(), p.getY(), p.getZ() + m.range() * 1.1 + m.behavior().num("width", .6) + foe.getBbWidth() / 2);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, foe.getBoundingBox().getCenter());
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(60, () -> {
            h.assertTrue(foe.getHealth() == 1000, m.id() + " doesn't reach that far at Level 1");
            d.setProgress(100, 0, 3);
            Casting.clear(p);
            p.lookAt(EntityAnchorArgument.Anchor.EYES, foe.getBoundingBox().getCenter());
            Casting.castPoolForTest(p, m);
        });
        h.runAfterDelay(120, () -> {
            h.assertTrue(foe.getHealth() < 1000, m.id() + " reaches further at Prestige III, Level 100");
            Casting.clear(p);
            h.getLevel().getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }
}
