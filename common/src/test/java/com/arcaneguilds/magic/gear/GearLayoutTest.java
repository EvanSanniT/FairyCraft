package com.arcaneguilds.magic.gear;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GearLayoutTest {
    @Test void neverOverlapTheBookOrRunOffScreen() {
        for (int width = 240; width <= 1024; width++) {
            assertFalse(GearLayout.visible(width, false, true));
            int vanilla = 177 + (width - 376) / 2;
            int left = GearLayout.left(vanilla, width, true);
            if (GearLayout.visible(width, true, false)) {
                assertTrue(left - GearLayout.WIDTH >= vanilla);
                assertTrue(left + 176 <= width);
            } else assertEquals(vanilla, left);
            assertEquals(width >= 268, GearLayout.visible(width, false, false));
        }
        assertTrue(GearLayout.visible(480, true, false));
        assertFalse(GearLayout.visible(360, true, false));
    }
}
