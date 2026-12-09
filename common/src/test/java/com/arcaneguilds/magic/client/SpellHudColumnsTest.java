package com.arcaneguilds.magic.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Step 2.6: the spell HUD keeps one row when it fits and wraps 3-4 slots to two columns when it doesn't. */
class SpellHudColumnsTest {
    @Test
    void oneRowWhenThereIsRoom() {
        for (int n = 1; n <= 4; n++) assertEquals(n, SpellHud.columns(n, 300, 900));
    }

    @Test
    void narrowScreensWrapToTwoColumns() {
        // 2 slots fit right of the hotbar, 4 don't (GUI scale 4 at 720p is 320 wide).
        int x = 300, w = 300 + 2 * (SpellHud.SLOT + SpellHud.GAP);
        assertEquals(2, SpellHud.columns(2, x, w));
        assertEquals(2, SpellHud.columns(3, x, w));
        assertEquals(2, SpellHud.columns(4, x, w));
        assertEquals(3, SpellHud.columns(3, x, w + SpellHud.SLOT + SpellHud.GAP), "3 fit in one row");
    }
}
