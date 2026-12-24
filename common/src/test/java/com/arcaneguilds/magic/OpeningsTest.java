package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.magic.kit.MoveDef;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Movement spells, holds and slows open a foe up for the next attack. */
class OpeningsTest {
    private static MoveDef first(java.util.function.Predicate<MoveDef> test) {
        return MagicKits.bundled().moves().values().stream().filter(test)
                .min(java.util.Comparator.comparing(MoveDef::id)).orElseThrow();
    }

    private static final MoveDef ATTACK = first(Openings::uses);
    private static final MoveDef OTHER = first(m -> Openings.uses(m) && !m.id().equals(ATTACK.id()));
    private static final MoveDef HOLD = first(m -> m.damage() > 0 && FairFights.isHardHold(m)
            && FairFights.opens(m) == FairFights.Opening.CONTROL);

    @Test
    void theNextAttackHitsHarderOnce() {
        var s = new Openings.State();
        s.open(FairFights.Opening.MOVEMENT, 100);
        double more = FairFights.openingDamage(FairFights.Opening.MOVEMENT);
        assertTrue(more > 1);

        s.prepare(ATTACK, 110);
        assertEquals(more, s.damage(ATTACK, 110));
        assertEquals(1, s.damage(OTHER, 110));
        s.spend(ATTACK);
        assertEquals(Openings.Snapshot.NONE, s.snapshot(111));

        s.prepare(OTHER, 120);
        assertEquals(1, s.damage(OTHER, 120));
        // Late hits of the opened spell keep the bonus until it is cast again.
        assertEquals(more, s.damage(ATTACK, 130));
        s.prepare(ATTACK, 140);
        assertEquals(1, s.damage(ATTACK, 140));
    }

    @Test
    void openingsRunOutAndHoldsNeverUseThem() {
        var s = new Openings.State();
        s.open(FairFights.Opening.CONTROL, 0);
        s.prepare(HOLD, 5);
        s.spend(HOLD);
        assertEquals(1, s.damage(HOLD, 5));
        assertTrue(s.snapshot(6).percent() > 0);
        s.prepare(ATTACK, FairFights.openingTicks());
        assertEquals(1, s.damage(ATTACK, FairFights.openingTicks()));
    }

    @Test
    void aSmallerOpeningNeverReplacesABiggerOne() {
        var s = new Openings.State();
        s.open(FairFights.Opening.MOVEMENT, 0);
        s.open(FairFights.Opening.CONTROL, 10);
        assertEquals(Math.round((FairFights.openingDamage(FairFights.Opening.MOVEMENT) - 1) * 100), s.snapshot(11).percent());
    }
}
