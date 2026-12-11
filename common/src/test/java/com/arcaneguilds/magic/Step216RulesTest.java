package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.MoveRole;
import com.arcaneguilds.magic.progress.Mastery;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;

/**
 * Step 2.16 (Evan + Brad's playtest, Dec 10): Homing Shot and Direct Line felt too strong for
 * rookies. They carry rookie limits that come off as the move levels: the cooldown and damage at
 * Level 3, the drawback (weaker turn, self-slow) at Level 5.
 */
class Step216RulesTest {
    private static final String HOMING = "arcaneguilds:homing_shot", LINE = "arcaneguilds:direct_line";

    @Test
    void onlyTheTwoPlaytestMovesCarryRookieLimits() {
        var found = new TreeSet<String>();
        for (MoveDef m : MagicKits.bundled().moves().values())
            for (String k : m.behavior().params().keySet())
                if (k.startsWith("rookie_")) found.add(m.id());
        assertEquals(new TreeSet<>(Set.of(HOMING, LINE)), found);
    }

    @Test
    void homingShotTurnsLessAndWaitsLongerUntilItGrows() {
        MoveDef m = MagicKits.def(HOMING);
        assertEquals(40, Mastery.cooldownTicks(m, 1), "2 s cooldown at Level 1");
        assertEquals(40, Mastery.cooldownTicks(m, 2));
        assertEquals(m.cooldownTicks(), Mastery.cooldownTicks(m, 3), "back to 1 s at Level 3");
        assertEquals(0.5, Mastery.homingTurn(m, 1), 1e-9, "follows the target only halfway");
        assertEquals(0.5, Mastery.homingTurn(m, 4), 1e-9);
        assertEquals(1.0, Mastery.homingTurn(m, 5), 1e-9, "full homing at Level 5");
        assertEquals(1.0, Mastery.rookieDamage(m, 1), 1e-9, "Homing Shot keeps its damage");
    }

    @Test
    void directLineHitsSofterWaitsLongerAndStaggersUntilItGrows() {
        MoveDef m = MagicKits.def(LINE);
        assertEquals(60, Mastery.cooldownTicks(m, 1), "3 s cooldown at Level 1 (2 s once grown, Evan Dec 11)");
        assertEquals(m.cooldownTicks(), Mastery.cooldownTicks(m, 3));
        assertEquals(0.85, Mastery.rookieDamage(m, 2), 1e-9, "less damage before Level 3");
        assertEquals(1.0, Mastery.rookieDamage(m, 3), 1e-9);
        assertEquals(10, Mastery.selfSlowTicks(m, 1), "0.5 s self-slow on landing");
        assertEquals(10, Mastery.selfSlowTicks(m, 4));
        assertEquals(0, Mastery.selfSlowTicks(m, 5), "drawback gone at Level 5");
    }

    @Test
    void rookieDpsSitsBelowTheOtherSingleTargetStarters() {
        // Damage per second over windup + cooldown, Level 1, against the median of the other slot-1 starters.
        var others = new java.util.ArrayList<Double>();
        for (MoveDef m : MagicKits.bundled().moves().values()) {
            if (m.role() != MoveRole.SINGLE_TARGET || m.slot() != 1 || m.damage() <= 0) continue;
            if (m.id().equals(HOMING) || m.id().equals(LINE)) continue;
            if (m.behavior().flag("form_only", false)) continue;
            others.add(dps(m, 1));
        }
        others.sort(Double::compare);
        double median = others.get(others.size() / 2);
        for (String id : new String[] {HOMING, LINE}) {
            MoveDef m = MagicKits.def(id);
            assertTrue(dps(m, 1) < median, id + " rookie DPS " + dps(m, 1) + " < median " + median);
            assertTrue(dps(m, 5) >= dps(m, 1) * 1.5, id + " grows back strongly by Level 5");
        }
    }

    @Test
    void theNextLevelTooltipSaysWhenALimitComesOff() {
        assertTrue(Mastery.nextLevelGain(MagicKits.def(LINE), 2).contains("shorter cooldown"));
        assertTrue(Mastery.nextLevelGain(MagicKits.def(LINE), 2).contains("full damage"));
        assertTrue(Mastery.nextLevelGain(MagicKits.def(HOMING), 4).contains("drawback gone"));
    }

    private static double dps(MoveDef m, int level) {
        double dmg = m.damage() * Mastery.damageMultiplier(level) * Mastery.rookieDamage(m, level);
        return dmg / ((m.windupTicks() + Mastery.cooldownTicks(m, level)) / 20.0);
    }
}
