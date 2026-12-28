package com.arcaneguilds.quest;

import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossPartsTest {
    private static final double W = 1, H = 2.6;

    /** What somebody standing at {@code from} hits when they aim straight at {@code part}; the boss stands at 0 and looks south. */
    private static int aim(BossParts.Boss boss, boolean[] broken, int part, Vec3 from) {
        var at = boss.parts().get(part).at(Vec3.ZERO, W, H, 0);
        return BossParts.aimed(boss, broken, Vec3.ZERO, W, H, 0, from, at.subtract(from));
    }

    @Test
    void everyPartCanBeAimedAtFromItsOwnSide() {
        for (var e : BossParts.all().entrySet()) {
            var boss = e.getValue();
            assertEquals(1, boss.parts().stream().filter(BossParts.Part::core).count(), e.getKey());
            for (int i = 0; i < boss.parts().size(); i++) {
                boolean back = boss.parts().get(i).front() < 0;
                assertEquals(i, aim(boss, new boolean[2], i, new Vec3(0, 1.6, back ? -8 : 8)), e.getKey() + " part " + i);
                if (back) assertNotEquals(i, aim(boss, new boolean[2], i, new Vec3(0, 1.6, 8)), "the body hides its back");
                var broken = new boolean[2];
                broken[i] = true;
                assertNotEquals(i, aim(boss, broken, i, new Vec3(0, 1.6, back ? -8 : 8)), "a broken part is gone");
            }
        }
    }

    @Test
    void lookingAwayHitsNoPart() {
        var boss = BossParts.of("hakobe/the_ape_king");
        assertEquals(-1, BossParts.aimed(boss, new boolean[2], Vec3.ZERO, W, H, 0, new Vec3(0, 1.6, 8), new Vec3(0, 0, 1)));
        assertEquals(-1, BossParts.aimed(boss, new boolean[2], Vec3.ZERO, W, H, 0, new Vec3(0, 1.6, 8), new Vec3(0, -.2, -1)));
    }

    @Test
    void twoDifferentTwistsAndHarderOnesPayMore() {
        var seen = new HashSet<BossTwists>();
        var random = RandomSource.create(7);
        for (int i = 0; i < 400; i++) {
            var t = BossTwists.roll(random);
            assertEquals(2, new HashSet<>(t).size());
            assertEquals(t, BossTwists.read(BossTwists.save(t)));
            seen.addAll(t);
        }
        assertEquals(BossTwists.values().length, seen.size());
        var easy = List.of(BossTwists.FROZEN_FLOOR, BossTwists.FEATHERWEIGHT);
        var hard = List.of(BossTwists.GLASS, BossTwists.STARFALL);
        assertTrue(BossTwists.pay(1, hard) > BossTwists.pay(1, easy) && BossTwists.pay(3, easy) > BossTwists.pay(1, easy));
        assertTrue(BossTwists.coreChance(3, hard) <= .5);
    }

    @Test
    void theCannonChargesOnceAndTwiceOnNightmare() {
        assertTrue(JupiterCannon.below(0, 0) > .5 && JupiterCannon.below(1, 2) < 0 && JupiterCannon.below(1, 3) > 0 && JupiterCannon.below(2, 3) < 0);
        assertEquals(3, JupiterCannon.cores(1));
        assertEquals(5, JupiterCannon.cores(4));
    }
}
