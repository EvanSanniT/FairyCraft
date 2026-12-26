package com.arcaneguilds.magic.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ActionBarDodgeTest {
    @Test
    void staysPutWithoutChatBesideIt() {
        assertArrayEquals(new int[] {0, 0}, ActionBarDodge.shift(640, 182, 332, 0));
        assertArrayEquals(new int[] {0, 0}, ActionBarDodge.shift(640, 182, 332, 18), "two lines end below the message");
        assertArrayEquals(new int[] {0, 0}, ActionBarDodge.shift(960, 182, 332, 90), "a wide screen has room for both");
    }

    @Test
    void movesRightOfTheChat() {
        int[] by = ActionBarDodge.shift(640, 182, 332, 36);
        assertTrue(by[1] == 0 && (640 - 182) / 2 + by[0] > 332, "clear of the chat");
        assertTrue((640 - 182) / 2 + by[0] + 182 <= 640, "still on the screen");
    }

    @Test
    void goesAboveTheChatOnANarrowScreen() {
        int[] by = ActionBarDodge.shift(427, 182, 332, 36);
        assertTrue(by[0] == 0 && 68 - by[1] - 7 >= 40 + 36, "above the top line");
    }
}
