package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestCatalog.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StoryFightsTest {
    /** Seconds until a foe falls to one hit a second worth {@code share} of its health. */
    private static int seconds(double share, double lasts) {
        double left = 1, recent = 0;
        int s = 0;
        while (left > 0 && s < 10_000) {
            double hit = StoryFights.braced(share, recent, 4 / lasts);
            left -= hit;
            recent = (recent + hit) * Math.exp(-1 / 4.0);
            s++;
        }
        return s;
    }

    @Test
    void everyRoleHasItsNumbers() {
        var f = StoryFights.bundled();
        for (Role r : Role.values()) {
            var d = f.dials().get(r);
            assertTrue(d.health() >= 1 && d.damage() >= 1 && d.lasts() > 0 && d.specialEvery() >= 60, r + ": " + d);
        }
        assertTrue(f.dials().get(Role.BOSS).lasts() > f.dials().get(Role.MINIBOSS).lasts()
                && f.dials().get(Role.MINIBOSS).lasts() > f.dials().get(Role.MINION).lasts(), "bosses last longest");
    }

    @Test
    void theFirstChaptersAreSofter() {
        var f = StoryFights.bundled();
        assertEquals(f.easier(), f.ease(1), 1e-9);
        assertEquals(1, f.ease(f.easierUntil()), 1e-9);
        assertEquals(1, f.ease(529), 1e-9);
        assertTrue(f.health(1, Role.BOSS) < f.health(15, Role.BOSS) && f.health(15, Role.BOSS) < f.health(30, Role.BOSS));
    }

    @Test
    void anAngryBossStrikesMoreOften() {
        var f = StoryFights.bundled();
        assertTrue(f.specialEvery(Role.BOSS, .4) < f.specialEvery(Role.BOSS, .6));
        assertEquals(f.specialEvery(Role.MINIBOSS, .6), f.specialEvery(Role.MINIBOSS, .4), "only bosses get angry");
    }

    @Test
    void strongMagicWinsSoonerButNotAtOnce() {
        double before = 0;
        for (double hit = .001; hit < 50; hit *= 1.5) {
            double c = StoryFights.braced(hit, 0, 4 / 90.0);
            assertTrue(c > before && c <= hit, "a bigger hit always does more: " + hit);
            before = c;
        }
        assertTrue(StoryFights.braced(.1, .1, .05) < StoryFights.braced(.1, 0, .05), "and less right after another");
        int weak = seconds(1 / 90.0, 90), strong = seconds(1 / 9.0, 90);
        assertTrue(strong < weak && weak < strong * 4, "ten times the damage: " + strong + " s and " + weak + " s");
        assertTrue(strong > 25, "a boss never falls in a few seconds: " + strong);
    }
}
