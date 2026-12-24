package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.MoveDef;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Evan (Dec 23): attack and defense spells come back sooner as a mage progresses; docs/magic/balance/cooldown-growth.md. */
class CooldownGrowthTest {
    private static final Set<String> GROWS = Set.of("poke", "single_target", "area", "finisher", "shield/wall", "support");

    private static int wait(MoveDef m, int prestige, int level) {
        return FairFights.grownCooldown(m, m.cooldownTicks(), prestige, level);
    }

    @Test
    void theWaitOnlyEverGetsShorter() {
        for (var m : MagicKits.bundled().moves().values()) {
            int last = wait(m, 0, 1);
            assertEquals(FairFights.applyCooldownFloor(m, m.cooldownTicks()), last, m.id() + " starts as before");
            for (int prestige = 0; prestige <= 10; prestige++)
                for (int level : new int[]{1, 25, 50, 75, 100}) {
                    int now = wait(m, prestige, level);
                    assertTrue(now <= last, m.id() + " got slower at Prestige " + prestige + ", Level " + level);
                    last = now;
                }
        }
    }

    @Test
    void holdsDodgesAndFormsKeepTheirWait() {
        for (var m : MagicKits.bundled().moves().values()) {
            if (GROWS.contains(FairFights.category(m))) continue;
            assertEquals(wait(m, 0, 1), wait(m, 10, 100), m.id());
        }
    }

    @Test
    void aSlowNeverComesBackBeforeItRanOut() {
        for (var m : MagicKits.bundled().moves().values()) {
            if (FairFights.isCooldownExempt(m) || FairFights.holdTicks(m) <= 0) continue;
            double times = FairFights.isHardHold(m) ? 3 : FairFights.SLOW_COOLDOWN;
            assertTrue(wait(m, 10, 100) >= FairFights.holdTicks(m) * times, m.id());
        }
    }

    @Test
    void secondOriginReleaseStaysAtNinetySeconds() {
        var m = MagicKits.bundled().move("arcaneguilds:second_origin_release");
        assertEquals(1800, wait(m, 10, 100));
    }

    @Test
    void anAreaSpellGoesFromThreeSecondsToOneAndAHalf() {
        var m = MagicKits.bundled().moves().values().stream()
                .filter(x -> FairFights.category(x).equals("area") && wait(x, 0, 1) == 60 && FairFights.holdTicks(x) == 0).findFirst().orElseThrow();
        assertTrue(wait(m, 0, 100) <= 44, "a full first run is already felt");
        assertTrue(wait(m, 3, 100) <= 34);
        assertTrue(wait(m, 10, 100) >= 27);
    }
}
