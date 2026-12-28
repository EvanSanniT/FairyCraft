package com.arcaneguilds.quest;

import com.arcaneguilds.quest.PandemoniumRules.Rank;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class PandemoniumRulesTest {
    @Test
    void ahundredMonstersAndNoneTwice() {
        var castle = PandemoniumRules.full();
        assertEquals(PandemoniumRules.TOTAL, PandemoniumRules.left(castle));
        var random = RandomSource.create(4);
        var out = PandemoniumRules.draw(castle, 30, random);
        assertEquals(30, out.size());
        assertEquals(70, PandemoniumRules.left(castle));
        out.addAll(PandemoniumRules.draw(castle, 500, random));
        assertEquals(0, PandemoniumRules.left(castle));
        for (var r : Rank.values()) assertEquals(r.count, Collections.frequency(out, r), r.name());
        assertTrue(PandemoniumRules.draw(castle, 1, random).isEmpty());
    }

    @Test
    void moreAtOnceIsWorthMore() {
        assertEquals(1, PandemoniumRules.times(1));
        assertEquals(PandemoniumRules.MOST, PandemoniumRules.times(100), 1e-9);
        var castle = PandemoniumRules.full();
        double each = 0;
        for (int n = 1; n <= 100; n++) {
            double now = PandemoniumRules.times(n);
            assertTrue(now >= each);
            each = now;
        }
        assertEquals(273 * 3, PandemoniumRules.worth(castle, 100));
        assertTrue(PandemoniumRules.worth(castle, 50) > 10 * PandemoniumRules.worth(castle, 5));
    }

    @Test
    void theBestRunPaysAboutOneAndAHalfBosses() {
        for (int rating : new int[] {20, 100, 300, 600}) {
            int boss = QuestPay.jewel(rating, 6), best = PandemoniumRules.jewel(273 * 3, rating, true);
            assertEquals(1.5, best / (double) boss, .02);
            assertEquals(.25, PandemoniumRules.jewel(273 * 3, rating, false) / (double) best, .01);
        }
        assertEquals(40, PandemoniumRules.materials(273 * 3));
        assertEquals(5, PandemoniumRules.cores(273 * 3));
        assertEquals(0, PandemoniumRules.jewel(0, 100, true));
    }
}
