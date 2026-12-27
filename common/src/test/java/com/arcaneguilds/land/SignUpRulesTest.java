package com.arcaneguilds.land;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class SignUpRulesTest {
    @Test
    void theWordsCountHoweverTheyAreTyped() {
        for (String line : new String[] {"event join", " Event  JOIN ", "\"event join\"", "event join!"})
            assertEquals(SignUpRules.JOIN, SignUpRules.said(line), line);
        for (String line : new String[] {"how do I event join", "event", "join", "", null})
            assertNotEquals(SignUpRules.JOIN, SignUpRules.said(line), line);
    }

    /** Everyone who signed up before round 1, and nobody after. */
    private static int rounds(int names) {
        int done = 0;
        while (names >= 2) {
            names -= 2;
            done++;
            if (SignUpRules.over(done, names)) break;
        }
        return done;
    }

    @Test
    void anOddNameSitsOutAndFiveRoundsIsTheMost() {
        assertEquals(1, rounds(2));
        assertEquals(1, rounds(3));
        assertEquals(3, rounds(7));
        assertEquals(5, rounds(10));
        assertEquals(5, rounds(11));
        assertEquals(5, rounds(40));
    }
}
