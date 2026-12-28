package com.arcaneguilds.magic.cosmetic;

import com.arcaneguilds.magic.cosmetic.GrowingLooks.Kind;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class GrowingLooksTest {
    @Test
    void theyGrowStepByStepAndStopAtFive() {
        for (var k : Kind.values()) {
            assertEquals(0, k.stage(0));
            int count = 0;
            for (int stage = 1; stage <= GrowingLooks.STAGES; stage++) {
                int next = k.next(count);
                assertTrue(next > count, k + " needs more each time");
                assertEquals(stage - 1, k.stage(next - 1));
                assertEquals(stage, k.stage(count = next));
            }
            assertEquals(0, k.next(count));
            assertEquals(GrowingLooks.STAGES, k.stage(count * 10));
        }
    }

    @Test
    void everyStageHasItsPicturesAndNoCrateHoldsThem() throws Exception {
        for (var k : Kind.values()) {
            assertNotNull(Wardrobe.get(k.id), k.id);
            for (int s = 1; s <= GrowingLooks.STAGES; s++)
                for (String dir : new String[] {"entity", "gui"})
                    assertNotNull(getClass().getResource("/assets/arcaneguilds/textures/" + dir + "/wardrobe/" + k.id + "_" + s + ".png"), k.id + " " + s);
        }
        try (var crates = Files.walk(Path.of(getClass().getResource("/data/arcaneguilds/crates").toURI()))) {
            for (var file : crates.filter(Files::isRegularFile).toList()) {
                String text = Files.readString(file);
                for (var k : Kind.values()) assertFalse(text.contains(k.id), k.id + " must be earned, not bought");
            }
        }
    }
}
