package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.MoveDef;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Evan (Jan 1 2027): no magic may be spammed without a pause; docs/magic/balance/catch-your-breath.md. */
class BreathTest {
    private static MoveDef move(String id) { return MagicKits.bundled().move("arcaneguilds:" + id); }

    private static final String[] ATTACKS = {"iron_dragons_club", "iron_dragons_sword", "iron_dragons_lance", "iron_dragons_drill"};

    @Test
    void fourAttacksInARowThenABreath() {
        var d = new MagicData();
        int gap = MagicData.CAST_GAP, cast = 0;
        long now = 1000;
        // Mashing as fast as the shared gap allows, with every spell ready.
        for (int i = 0; i < 200 / gap; i++, now += gap) {
            var m = move(ATTACKS[i % 4]);
            if (d.breathLeft(m, now) > 0) continue;
            d.breathe(m, now);
            cast++;
        }
        double rest = FairFights.breathTicks(d.prestige(), d.level());
        assertTrue(cast >= 4, "a full chain goes off");
        assertTrue(cast <= 4 + 200 / rest + 1, cast + " attacks in ten seconds of mashing");
    }

    @Test
    void breathComesBackAndNeverStopsADefence() {
        var d = new MagicData();
        var club = move("iron_dragons_club");
        for (int i = 0; i < 4; i++) d.breathe(club, 100);
        assertTrue(d.breathLeft(club, 100) > MagicData.CAST_GAP, "out of breath");
        assertEquals(0, d.breathLeft(move("iron_dragons_scales"), 100), "armour still works");
        assertEquals(0, d.breathLeft(move("iron_shunt"), 100), "so does a dodge");
        assertEquals(0, d.breathLeft(club, 100 + d.breathLeft(club, 100)), "the HUD's wait is the real one");
        assertEquals(0, d.breathLeft(club, 100 + 400));
    }

    @Test
    void farMagesBreatheFaster() {
        assertTrue(FairFights.breathTicks(3, 100) < FairFights.breathTicks(0, 1));
        assertTrue(FairFights.breathTicks(50, 100) > MagicData.CAST_GAP * 1.5, "but never endlessly");
    }

    @Test
    void noGuardIsEverUpForGood() {
        for (var m : MagicKits.bundled().moves().values()) {
            int up = FairFights.guardTicks(m);
            if (up <= 0) continue;
            for (int prestige : new int[] {0, 3, 10}) {
                int wait = FairFights.grownCooldown(m, m.cooldownTicks(), prestige, 100, 1.5);
                assertTrue(wait >= up * FairFights.GUARD_COOLDOWN, m.id() + " lasts " + up + " and is back after " + wait);
            }
        }
    }
}
