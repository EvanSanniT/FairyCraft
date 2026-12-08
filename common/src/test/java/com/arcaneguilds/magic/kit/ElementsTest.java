package com.arcaneguilds.magic.kit;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ElementsTest {
    @Test
    void elementalAdvantagesResolveInsideTwentyFivePercentWindow() {
        // Equal damage: Fire beats Ice (6*1.5 - 6 = 3).
        var fireVsIce = Elements.resolveClash(6f, "fire", 6f, "ice");
        assertEquals(3f, fireVsIce.remainingA(), 1e-4f);
        assertEquals(0f, fireVsIce.remainingB(), 1e-4f);

        // Equal damage: Water beats Fire, Ice beats Water, Lightning beats Water.
        assertEquals(3f, Elements.resolveClash(6f, "water", 6f, "fire").remainingA(), 1e-4f);
        assertEquals(3f, Elements.resolveClash(6f, "ice", 6f, "water").remainingA(), 1e-4f);
        assertEquals(3f, Elements.resolveClash(6f, "lightning", 6f, "water").remainingA(), 1e-4f);

        // Within 25%: disadvantaged 6 vs advantaged 5 -> 5*1.5=7.5 beats 6 with 1.5 left.
        var upset = Elements.resolveClash(6f, "fire", 5f, "water");
        assertEquals(0f, upset.remainingA(), 1e-4f);
        assertEquals(1.5f, upset.remainingB(), 1e-4f);

        // Reverse order stays symmetric.
        var flipped = Elements.resolveClash(5f, "water", 6f, "fire");
        assertEquals(1.5f, flipped.remainingA(), 1e-4f);
        assertEquals(0f, flipped.remainingB(), 1e-4f);
    }

    @Test
    void outsideWindowOrNeutralMatchupUsesRawDamageOnly() {
        // Outside 25% window (10 vs 6 => 40% gap): stronger raw damage wins even at element disadvantage.
        var blowout = Elements.resolveClash(10f, "fire", 6f, "water");
        assertEquals(4f, blowout.remainingA(), 1e-4f);
        assertEquals(0f, blowout.remainingB(), 1e-4f);

        // Neutral matchup: equal bursts both; unequal stronger keeps diff.
        var equal = Elements.resolveClash(6f, "fire", 6f, "lightning");
        assertEquals(0f, equal.remainingA(), 1e-4f);
        assertEquals(0f, equal.remainingB(), 1e-4f);

        var stronger = Elements.resolveClash(6f, "fire", 5f, "lightning");
        assertEquals(1f, stronger.remainingA(), 1e-4f);
        assertEquals(0f, stronger.remainingB(), 1e-4f);
    }
}
