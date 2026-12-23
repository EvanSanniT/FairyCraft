package com.arcaneguilds.magic.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HudMathTest {
    @Test
    void cooldownFormattingMatchesSpec() {
        assertEquals("", HudMath.formatCooldown(0));
        assertEquals("", HudMath.formatCooldown(-5));
        assertEquals("0.1", HudMath.formatCooldown(1));
        assertEquals("0.1", HudMath.formatCooldown(2));
        assertEquals("0.4", HudMath.formatCooldown(8));
        assertEquals("1.8", HudMath.formatCooldown(36));
        assertEquals("3.0", HudMath.formatCooldown(60));
        assertEquals("4s", HudMath.formatCooldown(61));
        assertEquals("4s", HudMath.formatCooldown(80));
        assertEquals("12s", HudMath.formatCooldown(240));
    }

    @Test
    void timerFormattingAndLastTwoSecondsFlash() {
        assertEquals("0s", HudMath.formatTimer(0));
        assertEquals("1.5s", HudMath.formatTimer(30));
        assertEquals("2.0s", HudMath.formatTimer(40));
        assertEquals("5s", HudMath.formatTimer(100));
        assertFalse(HudMath.isTimerFlashing(0));
        assertTrue(HudMath.isTimerFlashing(1));
        assertTrue(HudMath.isTimerFlashing(40));
        assertFalse(HudMath.isTimerFlashing(41));
        assertEquals(40, HudMath.ticksLeftFromDrain(18f, 9f));
        assertEquals(0, HudMath.ticksLeftFromDrain(0f, 9f));
    }

    @Test
    void manaCostPreviewAffordableAndShortfall() {
        var ok = HudMath.manaPreview(50f, 100f, 20, 100);
        assertTrue(ok.affordable());
        assertEquals(50, ok.fillPx());
        assertEquals(30, ok.costStartPx());
        assertEquals(50, ok.costEndPx());

        var low = HudMath.manaPreview(15f, 100f, 40, 100);
        assertFalse(low.affordable());
        assertEquals(15, low.fillPx());
        assertEquals(15, low.costStartPx());
        assertEquals(40, low.costEndPx());

        var free = HudMath.manaPreview(0f, 100f, 0, 100);
        assertTrue(free.affordable());
        assertEquals(0, free.fillPx());
    }

    @Test
    void layoutsClearHotbarOffhandAndScreenEdgesAtAllScales() {
        // Widths 854x480 and 1920x1080 at GUI scales 2, 3, and 4.
        int[][] viewports = {
            {427, 240}, // 854x480 @ scale 2
            {285, 160}, // 854x480 @ scale 3
            {213, 120}, // 854x480 @ scale 4
            {960, 540}, // 1920x1080 @ scale 2
            {640, 360}, // 1920x1080 @ scale 3
            {427, 240}, // 1280x720 @ scale 3
            {320, 240}, // the narrowest screen Minecraft allows
            {480, 270}, // 1920x1080 @ scale 4
        };
        for (int[] vp : viewports) {
            int gw = vp[0], gh = vp[1];
            int cx = gw / 2;
            int hotbarLeft = cx - HudMath.HOTBAR_HALF;
            int hotbarRight = cx + HudMath.HOTBAR_HALF;
            for (int slots : new int[]{2, 4}) {
                var bar = HudMath.layoutSpellBar(gw, gh, slots, false);
                assertTrue(bar.x() >= 0, "bar x >= 0 at " + gw + "x" + gh);
                assertTrue(bar.x() + bar.blockW() <= gw - 2, "bar right fits at " + gw + "x" + gh);
                assertTrue(bar.y0() >= 0, "bar y0 >= 0 at " + gw + "x" + gh);
                if (!bar.stacked()) {
                    assertTrue(bar.x() >= hotbarRight, "side bar clears hotbar right at " + gw + "x" + gh);
                } else {
                    assertTrue(bar.y0() + HudMath.SLOT <= gh - HudMath.ARMOR_ROW_CLEAR,
                            "stacked bar clears vanilla armor/food/hearts at " + gw + "x" + gh);
                }
                int[] dodge = HudMath.dodgePos(bar, gw, gh);
                assertTrue(dodge[0] >= 0 && dodge[0] + 18 <= gw, "dodge fits horizontally at " + gw + "x" + gh);
                if (!bar.stacked() && dodge[0] < bar.x() + bar.blockW())
                    assertTrue(dodge[1] + 18 <= bar.y0() - 28 || dodge[1] == 2, "dodge clears the frame label at " + gw);
                assertTrue(dodge[1] >= 0 && dodge[1] + 18 <= gh, "dodge fits vertically at " + gw + "x" + gh);
            }
            // Slayer left badges must clear offhand slot (cx - 120 .. cx - 98) whenever offhand is populated.
            var left = HudMath.layoutSlayerLeft(gw, gh, true, true, true);
            assertTrue(left.fullX() >= 0, "fullX >= 0 at " + gw + "x" + gh);
            assertTrue(left.ringCx() - 10 >= 0, "ring left >= 0 at " + gw + "x" + gh);
            if (!left.stacked()) {
                assertTrue(left.fullX() + 18 <= hotbarLeft - 29, "Full clears offhand slot at " + gw + "x" + gh);
                assertTrue(left.ringCx() + 10 <= left.fullX(), "Ring clears Full badge at " + gw + "x" + gh);
            } else {
                assertTrue(left.fullY() + 18 <= gh - HudMath.ARMOR_ROW_CLEAR,
                        "stacked left badges clear vanilla bars at " + gw + "x" + gh);
            }
            // Right panels wrap cleanly inside narrow screens.
            int wrap = HudMath.rightPanelWrapWidth(gw, 150);
            assertTrue(wrap + 10 <= gw, "right panel fits inside " + gw);
        }
    }

    @Test
    void blockReasonPriorityAndOptionalKeyLabel() {
        assertEquals(HudMath.BlockReason.COOLDOWN, HudMath.blockReason(10, 0f, 50, false, false));
        assertEquals(HudMath.BlockReason.NO_ITEM, HudMath.blockReason(0, 0f, 50, false, false));
        assertEquals(HudMath.BlockReason.WRONG_FORM, HudMath.blockReason(0, 0f, 50, false, true));
        assertEquals(HudMath.BlockReason.NO_MANA, HudMath.blockReason(0, 10f, 50, true, true));
        assertEquals(HudMath.BlockReason.NONE, HudMath.blockReason(0, 50f, 50, true, true));
        assertEquals("", HudMath.optionalKeyLabel(true, "Not Bound"));
        assertEquals("", HudMath.optionalKeyLabel(false, ""));
        assertEquals("U", HudMath.optionalKeyLabel(false, "U"));
    }
}
