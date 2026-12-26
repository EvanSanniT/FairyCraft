package com.arcaneguilds.magic.progress;

import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.balance.FairFights;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Evan (Dec 26): "when you increase your stats it should affect your magic"; docs/magic/balance/stats-that-power-magic.md. */
class StatPowerTest {
    private static final StatsConfig CFG = StatsConfig.DEFAULT;

    private static float spell(Stat only, int points, String school) {
        return StatPower.spell(s -> s == only ? points : 0, 0, school, CFG);
    }

    @Test
    void everyStatHelpsEveryMagicAndNeverStops() {
        for (String school : MagicKits.bundled().schools().keySet()) {
            for (Stat s : Stat.values()) {
                assertFalse(StatPower.next(s, 100, school, CFG).isBlank(), school + " " + s);
                assertTrue(spell(s, 2000, school) >= spell(s, 1000, school), school + " " + s);
            }
            assertTrue(StatPower.haste(2000, school) > StatPower.haste(1000, school) + .5, school);
        }
        assertEquals(1.3f, spell(Stat.STRENGTH, 100, "arcaneguilds:fire"), 1e-4f);
        assertEquals(1.3f, spell(Stat.FOCUS, 100, "arcaneguilds:fire"), 1e-4f);
        assertEquals(1.6f, spell(Stat.MAGIC_POWER, 100, "arcaneguilds:fire"), 1e-4f);
    }

    @Test
    void theMainStatHelpsMore() {
        assertEquals(Stat.SPEED, StatPower.main("arcaneguilds:high_speed"));
        assertEquals(Stat.STRENGTH, StatPower.main("arcaneguilds:sword_magic"));
        assertEquals(Stat.MAGIC_POWER, StatPower.main("arcaneguilds:fire"));
        assertEquals(1.2, StatPower.haste(100, "arcaneguilds:high_speed"), 1e-9);
        assertEquals(1.1, StatPower.haste(100, "arcaneguilds:fire"), 1e-9);
        assertEquals(1.6f, spell(Stat.STRENGTH, 100, "arcaneguilds:sword_magic"), 1e-4f);
        assertEquals(1.2f, spell(Stat.DEFENSE, 100, "arcaneguilds:beast"), 1e-4f);
        assertEquals(1f, spell(Stat.DEFENSE, 100, "arcaneguilds:fire"), 1e-4f);
    }

    @Test
    void aFasterMageWaitsLessButHoldsAndDodgesStay() {
        var catalog = MagicKits.bundled();
        for (var m : catalog.moves().values()) {
            int slow = FairFights.grownCooldown(m, m.cooldownTicks(), 0, 100, 1);
            int fast = FairFights.grownCooldown(m, m.cooldownTicks(), 0, 100, 1.5);
            switch (FairFights.category(m)) {
                case "hold", "dodge", "teleport", "form" -> assertEquals(slow, fast, m.id());
                default -> assertTrue(fast <= slow, m.id());
            }
        }
        var punch = catalog.moves().values().stream().filter(m -> FairFights.category(m).equals("single_target")
                && m.cooldownTicks() >= 30).findFirst().orElseThrow();
        assertTrue(FairFights.grownCooldown(punch, punch.cooldownTicks(), 0, 1, 1.5) < punch.cooldownTicks(), "from Level 1 on");
        assertTrue(Stats.windupTicks(20, 0, 100, "arcaneguilds:high_speed", CFG) < Stats.windupTicks(20, 0, 100, "arcaneguilds:fire", CFG));
    }

    @Test
    void attacksReachFurtherButNothingElseDoes() {
        for (var m : MagicKits.bundled().moves().values()) {
            assertEquals(1, FairFights.rangeGrowth(m, 0, 1), 1e-9, m.id());
            double end = FairFights.rangeGrowth(m, 1000, 100);
            assertTrue(end <= 1 + FairFights.RANGE_GROWTH, m.id());
            boolean attack = switch (FairFights.category(m)) {
                case "poke", "single_target", "area", "finisher" -> m.damage() > 0 && m.range() > 0;
                default -> false;
            };
            assertEquals(attack, end > 1.2, m.id());
            assertEquals(m.radius(), FairFights.grown(m, 3, 100).radius(), m.id() + " keeps its size");
        }
    }

    /** Two mages who grew the usual way meet as strong as before; a build of one's own still counts. */
    @Test
    void theUsualBuildIsEvenedOutBetweenPlayers() {
        for (var school : MagicKits.bundled().schools().values())
            for (int[] at : new int[][] {{1, 0}, {50, 0}, {100, 0}, {100, 3}, {100, 10}}) {
                double even = StatPower.even(school.id(), school.statWeights(), school.role(), at[0], at[1], CFG);
                assertTrue(even > .4 && even <= 1.0001, school.id() + " " + even);
            }
    }
}
