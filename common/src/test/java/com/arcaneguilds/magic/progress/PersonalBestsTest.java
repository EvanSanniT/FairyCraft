package com.arcaneguilds.magic.progress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.MagicData;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;

class PersonalBestsTest {
    @Test
    void firstValueIsSetQuietlyThenBeatingItFlashes() {
        var first = PersonalBests.offer(MagicData.Records.EMPTY, PersonalBests.Kind.BIGGEST_HIT, 120);
        assertTrue(first.improved(), "First hit sets the record");
        assertFalse(first.newBest(), "First value never flashes");
        assertEquals(120f, first.records().biggestHit());
        var beat = PersonalBests.offer(first.records(), PersonalBests.Kind.BIGGEST_HIT, 168);
        assertTrue(beat.improved() && beat.newBest(), "Beating a real best flashes");
        assertEquals(168f, beat.records().biggestHit());
    }

    @Test
    void noiseAndLowerValuesDoNothing() {
        var r = new MagicData.Records(168f, 40f, 5, 2, 30);
        var tiny = PersonalBests.offer(r, PersonalBests.Kind.BIGGEST_HIT, 168.6);
        assertFalse(tiny.improved(), "Must beat the best by at least 1");
        assertEquals(r, tiny.records());
        assertFalse(PersonalBests.offer(r, PersonalBests.Kind.STRONGEST_STRUGGLE, 10).improved());
        assertFalse(PersonalBests.offer(r, PersonalBests.Kind.BIGGEST_HIT, Double.NaN).improved());
        assertFalse(PersonalBests.offer(r, PersonalBests.Kind.BIGGEST_HIT, -5).improved());
        assertFalse(PersonalBests.offer(r, PersonalBests.Kind.BIGGEST_HIT, Double.POSITIVE_INFINITY).improved());
    }

    @Test
    void countersAndLevelsNeverFlash() {
        var r = new MagicData.Records(0f, 0f, 0, 2, 30);
        var boss = PersonalBests.offer(r, PersonalBests.Kind.BOSSES, 1);
        assertTrue(boss.improved() && !boss.newBest());
        assertEquals(3, boss.records().bossesDefeated());
        var lvl = PersonalBests.offer(r, PersonalBests.Kind.HIGHEST_LEVEL, 31);
        assertTrue(lvl.improved() && !lvl.newBest(), "Rank-up has its own moment");
        assertEquals(31, lvl.records().highestLevel());
        assertFalse(PersonalBests.offer(r, PersonalBests.Kind.HIGHEST_LEVEL, 12).improved(), "Highest only");
    }

    @Test
    void clashWindowKeepsOneMinute() {
        var w = new ArrayDeque<Long>();
        assertEquals(1, PersonalBests.clashesInWindow(w, 0));
        assertEquals(2, PersonalBests.clashesInWindow(w, 600));
        assertEquals(3, PersonalBests.clashesInWindow(w, 1199));
        assertEquals(3, PersonalBests.clashesInWindow(w, 1200), "The win at tick 0 left the window");
        assertEquals(1, PersonalBests.clashesInWindow(w, 5000));
        var r = PersonalBests.offer(new MagicData.Records(0f, 0f, 3, 0, 1), PersonalBests.Kind.CLASHES_MINUTE, 4);
        assertTrue(r.improved() && r.newBest());
        assertEquals(4, r.records().mostClashesMinute());
    }

    @Test
    void formatKeepsWholeNumbersWhole() {
        assertEquals("168", PersonalBests.format(168.0));
        assertEquals("46.5", PersonalBests.format(46.5));
        assertEquals("0", PersonalBests.format(0.01));
    }
}
