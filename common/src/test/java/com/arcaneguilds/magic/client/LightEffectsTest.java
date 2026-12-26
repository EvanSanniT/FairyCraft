package com.arcaneguilds.magic.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LightEffectsTest {
    @Test
    void onlyARunOfSlowSecondsCounts() {
        assertEquals(1, LightEffects.slowAfter(0, 15, 120));
        assertEquals(8, LightEffects.slowAfter(7, 27, 260));
        assertEquals(0, LightEffects.slowAfter(19, 60, 120), "one good second starts the count again");
        assertEquals(0, LightEffects.slowAfter(19, 25, 30), "a game capped at 30 is not a slow computer");
    }
}
