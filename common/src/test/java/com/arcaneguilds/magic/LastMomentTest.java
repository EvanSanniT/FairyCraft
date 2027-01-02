package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.MoveDef;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** A last-moment dodge only counts against a spell that would have hit (launch audit, Jan 2 2027). */
class LastMomentTest {
    private static final Vec3 EYE = new Vec3(0, 1.6, 0), MIDDLE = new Vec3(0, 1, 0), LOOK = new Vec3(0, 0, 1);

    private static boolean covers(String move, double x, double y, double z) {
        MoveDef m = MagicKits.bundled().moves().get("arcaneguilds:" + move);
        assertNotNull(m, move);
        return Casting.covers(m, MIDDLE, EYE, LOOK, new Vec3(x, y, z));
    }

    @Test
    void aBoltHasToComeClose() {
        assertTrue(covers("black_lightning_ball", 0, 1.2, 15));
        assertTrue(covers("black_lightning_ball", 1.2, 1.2, 15));
        assertFalse(covers("black_lightning_ball", 5, 1.2, 15), "five blocks beside the line");
        assertFalse(covers("black_lightning_ball", 0, 1.2, -5), "behind the mage");
        assertFalse(covers("black_lightning_ball", 0, 1.2, 40), "too far");
    }

    @Test
    void aBreathCoversItsConeAndABurstItsCircle() {
        assertTrue(covers("fire_dragons_roar", 3, 1.2, 10));
        assertFalse(covers("fire_dragons_roar", 9, 1.2, 9));
        assertTrue(covers("holy_nova", 0, 1, -3.5), "a burst reaches behind the mage");
        assertFalse(covers("holy_nova", 0, 1, 8));
    }
}
