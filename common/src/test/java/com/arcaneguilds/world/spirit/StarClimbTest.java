package com.arcaneguilds.world.spirit;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/** Every jump of the twelve Star Climbs can be made, by the game's own movement numbers, from a standstill. */
class StarClimbTest {
    /** Half a stone plus the .3 a player's feet may hang over. */
    private static final double HALF = .8;

    /** How far past the edge a sprinting jump carries after {@code run} blocks, landing {@code dy} higher. */
    private static double reach(double run, int dy) {
        double best = -1;
        for (int wait = 1; wait < 24; wait++) {
            double x = 0, v = 0;
            for (int i = 0; i < wait; i++) {
                v += .1274;
                x += v;
                v *= .546;
            }
            if (x > run) break;
            v += .3274;
            double y = 0, vy = .42;
            for (int t = 0; t < 60; t++) {
                x += v;
                y += vy;
                v = v * (t == 0 ? .546 : .91) + .02548;
                vy = (vy - .08) * .98;
                if (vy < 0 && y >= dy && y + vy <= dy) {
                    best = Math.max(best, x + v * Math.min(1, (y - dy) / -vy) - run);
                    break;
                }
            }
        }
        return best;
    }

    @Test
    void theNumbersMatchTheGame() {
        assertTrue(reach(1.6, 0) > 3 - .6, "a 3-block gap from one block is a known jump");
        assertTrue(reach(1.6, 0) < 5 - .6, "a 5-block gap is not");
    }

    @Test
    void everyJumpCanBeMade() throws Exception {
        var layout = SpiritLayoutTest.real();
        for (int k = 0; k < 12; k++) {
            String id = ZodiacRules.IDS.get(k);
            var c = StarClimb.read(layout, id);
            assertTrue(c.stones().size() > 24, id + " has a real course: " + c.stones().size());
            assertEquals(3, c.rests().size(), id);
            int hard = 0;
            for (int i = 1; i < c.stones().size(); i++) {
                BlockPos a = c.stones().get(i - 1), b = c.stones().get(i);
                double dx = b.getX() - a.getX(), dz = b.getZ() - a.getZ(), d = Math.hypot(dx, dz), lean = Math.max(Math.abs(dx), Math.abs(dz)) / d;
                double wideA = c.rests().contains(i - 1) ? 1 : 0, wideB = c.rests().contains(i) ? 1 : i == c.last() ? 2.5 : 0;
                double gap = d - (2 * HALF + wideA + wideB) / lean, far = reach(2 * (HALF + wideA) / lean, b.getY() - a.getY());
                assertTrue(gap < far * .95, id + " jump " + i + ": " + gap + " of " + far);
                if (gap > far * .7) hard++;
                assertEquals(i, c.under(b.getX() + .5, b.getY(), b.getZ() + .5), id + " knows its stone " + i);
            }
            assertTrue(hard >= 5, id + " asks for real jumps: " + hard);
            assertEquals(c.stones().get(0).getY(), layout.spot(id + "_arrive").getY(), "the plate is on the isle's ground");
        }
    }
}
