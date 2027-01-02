package com.arcaneguilds.magic.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QuietLogTest {
    private static QuietLog with(String text, int tick) {
        var log = new QuietLog();
        log.add(text, text, 1, tick);
        return log;
    }

    @Test
    void theSameLineTwiceIsOneLine() {
        var log = with("You can't do that here.", 100);
        var old = log.repeated("You can't do that here.", 160);
        assertNotNull(old);
        assertEquals("You can't do that here.", old.shown());
        assertNull(log.repeated("You can't do that here.", 161), "what was replaced is gone");
        assertNull(with("You can't do that here.", 100).repeated("You can't do that here.", 101 + QuietLog.FOR), "long ago is news again");
    }

    @Test
    void aCountThatMovesOnReplacesTheLast() {
        assertNotNull(with("Checkpoint 2/8 · 0:14.20", 10).repeated("Checkpoint 3/8 · 0:21.05", 80));
        assertNotNull(with("Wave 1 of 5", 10).repeated("Wave 2 of 5", 400));
        assertNull(with("Aldo paid you 500 J", 10).repeated("Aldo paid you 300 J", 80), "other amounts are other news");
        assertNull(with("Wave 1 of 5", 10).repeated("Round 2 of 5", 80));
    }

    @Test
    void listsAndAnswersStayWhole() {
        assertNull(with("1. Rush 0/3", 50).repeated("2. Rush 0/3", 50), "lines that come together");
        assertNull(with("", 50).repeated("", 90));
        var log = with("Warps:", 50);
        log.asked(88);
        assertNull(log.repeated("Warps:", 90), "asked for again with a command");
        assertNotNull(log.repeated("Warps:", 88 + QuietLog.ANSWER));
    }

    @Test
    void joiningAgainForgets() {
        var log = with("Welcome back.", 9000);
        assertNull(log.repeated("Welcome back.", 20));
        for (int i = 0; i < 100; i++) log.add("line " + i, i, 1, 30);
        assertNull(log.repeated("line 5", 40), "only the last " + QuietLog.KEEP);
        assertNotNull(log.repeated("line 99", 40));
    }
}
