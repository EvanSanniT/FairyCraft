package com.arcaneguilds.magic.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.util.function.ToIntFunction;

class MenuLayoutTest {
    /** Six pixels a character, like a rough Minecraft font. */
    private static final ToIntFunction<String> W = s -> s.length() * 6;

    @Test
    void frameFitsEveryGuiScale() {
        // 854x480 window at GUI scales 1-4, plus a 1920x1080 window at scale 4.
        int[][] screens = {{854, 480}, {427, 240}, {284, 160}, {213, 120}, {480, 270}};
        for (int[] s : screens) {
            var f = MenuLayout.frame(s[0], s[1]);
            assertTrue(f.w() <= 490 && f.h() <= 260, "Never bigger than the Ledger");
            if (s[0] >= 172) assertTrue(f.x() >= 0 && f.x() + f.w() <= s[0], "Fits across " + s[0]);
            if (s[1] >= 128) assertTrue(f.y() >= 0 && f.y() + f.h() <= s[1], "Fits down " + s[1]);
        }
        assertTrue(MenuLayout.frame(284, 160).compact(), "Scale 3 at 854 wide is compact");
        assertTrue(!MenuLayout.frame(427, 240).compact(), "Scale 2 has room for the model");
    }

    @Test
    void tabWidthsAddUpExactly() {
        for (int total = 100; total < 500; total += 37) {
            int[] w = MenuLayout.tabWidths(total, 5);
            int sum = 0;
            for (int v : w) sum += v;
            assertEquals(total, sum);
            for (int v : w) assertTrue(Math.abs(v - total / 5) <= 1);
        }
        assertEquals(0, MenuLayout.tabWidths(100, 0).length);
    }

    @Test
    void fitShortensWithEllipsis() {
        assertEquals("Records", MenuLayout.fit("Records", 60, W));
        String cut = MenuLayout.fit("Most clashes won in a minute", 60, W);
        assertTrue(W.applyAsInt(cut) <= 60 && cut.endsWith("…"), cut);
        assertEquals("", MenuLayout.fit("Anything", 3, W));
        assertEquals("", MenuLayout.fit(null, 50, W));
    }

    @Test
    void wrapNeverOverflows() {
        String text = "Full transformations that stay up while you have Ethernano unlock from Prestige I.";
        for (int room = 30; room <= 300; room += 15) {
            var lines = MenuLayout.wrap(text, room, W);
            assertTrue(!lines.isEmpty());
            for (String l : lines) assertTrue(W.applyAsInt(l) <= room, "'" + l + "' in " + room);
        }
        assertEquals(1, MenuLayout.wrap("Short line", 300, W).size());
        assertTrue(MenuLayout.wrap("", 100, W).isEmpty());
    }

    @Test
    void statColumnsShareTheRoom() {
        assertEquals(95, MenuLayout.statColumn(200, 10, 40));
        assertEquals(40, MenuLayout.statColumn(50, 10, 40));
    }
}
