package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.Step38Shapes;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class Step38LooksTest {
    @Test
    void eachDualModeHasTwoDistinctElementsAndItsOwnPair() {
        var seen = new HashSet<List<String>>();
        for (String id : List.of(
                "arcaneguilds:lightning_flame_mode",
                "arcaneguilds:iron_shadow_mode",
                "arcaneguilds:white_shadow_mode")) {
            String[] pair = Step38Shapes.pair(id);
            assertNotNull(pair, id);
            assertEquals(2, pair.length);
            assertNotEquals(pair[0], pair[1], id + " needs two different colours");
            assertTrue(seen.add(Arrays.asList(pair)), id + " needs its own element pair");
        }
        assertNull(Step38Shapes.pair("arcaneguilds:dragon_force"));
        assertNull(Step38Shapes.pair("arcaneguilds:white_drive"));
    }

    @Test
    void startUpBurstRunsOnlyInsideEruptionWindow() {
        assertFalse(Step38Shapes.burstActive(-1));
        assertTrue(Step38Shapes.burstActive(0));
        assertTrue(Step38Shapes.burstActive(6));
        assertTrue(Step38Shapes.burstActive(Step38Shapes.ERUPT_TICKS));
        assertFalse(Step38Shapes.burstActive(Step38Shapes.ERUPT_TICKS + 0.1));
    }
}
