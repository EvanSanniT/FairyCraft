package com.arcaneguilds.world.tartaros;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.world.BuildLayout;
import org.junit.jupiter.api.Test;

/** T1.4: the gate bosses' titles, health, Curses, marks and seals, and their arenas in the Cube's layout. */
class GateBossRulesTest {
    @Test
    void titlesAreDescriptive() {
        assertEquals(GateBossRules.KINDS, GateBossRules.TITLES.size());
        assertEquals("Bomb Demon", GateBossRules.title(GateBossRules.BOMB));
        assertEquals("Underworld King", GateBossRules.title(GateBossRules.KING));
        assertTrue(GateBossRules.devilSlayer("arcaneguilds:ice_devil_slayer"));
        assertFalse(GateBossRules.devilSlayer("arcaneguilds:fire_dragon_slayer"));
        assertFalse(GateBossRules.devilSlayer(null));
    }

    @Test
    void healthGrowsWithTheParty() {
        double one = GateBossRules.health(0, 1);
        assertEquals(one, GateBossRules.health(0, 0));
        assertEquals(one, GateBossRules.health(0, 4), 1e-9, "built for four: a smaller party meets the same demon");
        assertEquals(one * 1.5, GateBossRules.health(0, 6), 1e-9);
        double before = 0;
        for (var s : ClimbRules.STAGES) {
            assertTrue(GateBossRules.health(s.kind(), 4) > before, "each fight is longer than the last: " + s);
            before = GateBossRules.health(s.kind(), 4);
        }
        assertTrue(GateBossRules.health(GateBossRules.KING, 1) > 1.5 * one, "the King is the hardest");
        assertTrue(GateBossRules.enraged(50, 100));
        assertFalse(GateBossRules.enraged(51, 100));
    }

    @Test
    void cursesAreMarkedLongEnoughToDodge() {
        for (int k = 0; k < GateBossRules.KINDS; k++) {
            assertFalse(GateBossRules.curses(k).isEmpty());
            for (var c : GateBossRules.curses(k)) {
                assertTrue(GateBossRules.windup(c, true) >= 18, "even enraged, 0.9 s to step out: " + c);
                assertTrue(c.share() > .2 && c.share() < .5, "a common Curse hurts, but never takes half a life: " + c);
                assertTrue(GateBossRules.circles(c, 6) >= 6, "a circle under everyone: " + c);
                assertFalse(c.name().isBlank());
            }
            assertTrue(GateBossRules.gap(k, true) < GateBossRules.gap(k, false));
        }
        var c = GateBossRules.curses(0).get(0);
        assertEquals(6f, GateBossRules.damage(c, 20), 1e-6);
        assertEquals(2f, GateBossRules.damage(c, 1), 1e-6, "never below a heart");
    }

    /** Whether a point takes a signature's beat ({@code mask}, {@code turn}, {@code light}: what that casting drew). */
    private static boolean struck(GateBossRules.Curse c, double x, double z, int mask, double turn, double[][] light) {
        return switch (c.shape()) {
            case CIRCLE -> GateBossRules.inCircle(x, z, c.a());
            case RING -> GateBossRules.inRing(x, z, c.a(), c.b());
            case SECTORS -> (mask & 1 << GateBossRules.sector(x, z)) != 0;
            case LINE -> {
                boolean in = false;
                for (int i = 0; i < c.count(); i++)
                    in |= GateBossRules.inLine(x, z, turn + i * Math.PI * 2 / c.count(), c.a(), c.b());
                yield in;
            }
            case HAVENS -> {
                for (double[] h : light) if (GateBossRules.inCircle(x - h[0], z - h[1], c.a())) yield false;
                yield true;
            }
        };
    }

    /** From anywhere in the arena there is time to reach safe ground, and from there to the next beat's, at a sprint. */
    @Test
    void everySignatureCanBeDodged() {
        for (int k = 0; k < GateBossRules.KINDS; k++) {
            var sig = GateBossRules.signature(k);
            boolean king = k == GateBossRules.KING;
            assertTrue(sig.beats().get(0).share() > 1, "it strikes for a whole life: " + sig.name());
            assertTrue(sig.beats().get(0).windup() >= 60, "after a long warning: " + sig.name());
            double half = king ? GateBossRules.CROWN_RADIUS : GateBossRules.CHAMBER_HALF, step = king ? 1 : .4;
            for (long seed = 0; seed < 24; seed++) {
                java.util.List<double[]> from = new java.util.ArrayList<>();
                for (double x = -half; x <= half; x += step) for (double z = -half; z <= half; z += step)
                    if (!king || Math.hypot(x, z) <= half) from.add(new double[]{x, z});
                var ground = from;
                int mask = 0;
                double turn = seed * .13;
                int n = 0;
                for (var c : sig.beats()) {
                    if (c.shape() == GateBossRules.Shape.SECTORS)
                        mask = mask != 0 ? ~mask & 255 : GateBossRules.signatureSectors(seed, c.count());
                    if (c.shape() == GateBossRules.Shape.LINE && n > 0) turn += Math.PI / 4;
                    double[][] light = GateBossRules.havenSpots(seed * 31 + n, GateBossRules.signatureHavens(c, 4),
                            GateBossRules.CHAMBER_HAVEN_NEAR, GateBossRules.CHAMBER_HAVEN_FAR);
                    java.util.List<double[]> safe = new java.util.ArrayList<>();
                    for (double[] p : ground) if (!struck(c, p[0], p[1], mask, turn, light)) safe.add(p);
                    assertFalse(safe.isEmpty(), "somewhere is safe: " + c);
                    double reach = 5.6 * (c.windup() - 8) / 20.0;             // a sprint, after 0.4 s to see it
                    for (double[] p : from) {
                        double best = 1e9;
                        for (double[] q : safe) best = Math.min(best, Math.hypot(p[0] - q[0], p[1] - q[1]));
                        assertTrue(best <= reach, sig.name() + ", " + c.name() + ": " + best + " blocks to go, " + reach + " possible");
                    }
                    from = safe;
                    n++;
                }
            }
        }
    }

    @Test
    void signaturesComeEveryFewCurses() {
        assertFalse(GateBossRules.signatureDue(2, 0, false));
        assertTrue(GateBossRules.signatureDue(3, 0, false));
        assertFalse(GateBossRules.signatureDue(4, 1, false));
        assertTrue(GateBossRules.signatureDue(4, 1, true) && GateBossRules.signatureDue(5, 1, false));
    }

    @Test
    void cursesHurtStrongMagesToo() {
        float life = 400, raw = 1.15f * life;
        assertEquals(raw * .7f, GateBossRules.curseLands(raw, raw * .1f, life), .01, "Defense and gear take off three tenths at most");
        assertEquals(life * .9f, GateBossRules.curseLands(raw, raw, life), .01, "and one blow never ends a full life");
    }

    @Test
    void soldiersAndCaptains() {
        for (int k = 0; k < GateBossRules.KINDS; k++) {
            assertFalse(GuardRules.troop(k).soldier().isBlank() || GuardRules.troop(k).captain().isBlank());
            assertTrue(GuardRules.health(k, true, 4) > 5 * GuardRules.health(k, false, 4), "a Captain is a fight of its own");
            assertTrue(GuardRules.health(k, true, 6) < GateBossRules.health(k, 6), "but less than the demon");
        }
        assertTrue(GuardRules.wave(1) < GuardRules.wave(6) && GuardRules.most(6) <= 10);
        assertFalse(GuardRules.captainDue(0, .9));
        assertTrue(GuardRules.captainDue(0, .6));
        assertFalse(GuardRules.captainDue(1, .6));
        assertTrue(GuardRules.captainDue(1, .3));
        assertFalse(GuardRules.captainDue(2, .1));
    }

    @Test
    void marks() {
        assertTrue(GateBossRules.inCircle(1, 1, 1.5));
        assertFalse(GateBossRules.inCircle(2, 0, 1.5));
        assertTrue(GateBossRules.inRing(4, 0, 3, 5));
        assertFalse(GateBossRules.inRing(1, 0, 3, 5), "safe inside the ring");
        assertFalse(GateBossRules.inRing(6, 0, 3, 5), "and outside it");
        assertTrue(GateBossRules.inLine(5, .5, 0, 10, 1));
        assertFalse(GateBossRules.inLine(5, 1.5, 0, 10, 1));
        assertFalse(GateBossRules.inLine(-3, 0, 0, 10, 1), "a line runs one way");
        assertTrue(GateBossRules.inLine(0, 5, Math.PI / 2, 10, 1), "aimed along +z");
        assertEquals(0, GateBossRules.sector(5, 0));
        assertEquals(2, GateBossRules.sector(0, 5));
        assertEquals(4, GateBossRules.sector(-5, 0));
        assertEquals(6, GateBossRules.sector(0, -5));
        for (long seed = 0; seed < 200; seed++)
            for (int n = 1; n <= 7; n++) {
                int m = GateBossRules.sectors(seed, n);
                assertEquals(n, Integer.bitCount(m));
                assertTrue(m < 256);
            }
        assertEquals(7, Integer.bitCount(GateBossRules.sectors(1, 9)), "never all eight: somewhere is always safe");
    }

    @Test
    void sealsAndRewards() {
        assertFalse(GateBossRules.kingAwaits(0b01111));
        assertTrue(GateBossRules.kingAwaits(0b11111));
        assertTrue(GateBossRules.hasSeal(0b100, 2));
        assertTrue(GateBossRules.reward(0, true) > GateBossRules.reward(0, false));
        assertTrue(GateBossRules.reward(GateBossRules.KING, true) > GateBossRules.reward(0, true));
        assertTrue(GateBossRules.sealsLine(0b1).startsWith("■ Bomb Demon"));
        assertTrue(GateBossRules.inChamber(6, -1, -6));
        assertFalse(GateBossRules.inChamber(7, -1, 0), "the wall");
        assertFalse(GateBossRules.inChamber(0, -10, 0), "the floor below");
        assertTrue(GateBossRules.onCrown(20, 0, 10));
    }

    @Test
    void everyArenaIsInTheCube() throws Exception {
        var l = BuildLayout.parse(TartarosRulesTest.json());
        var nine = l.spot("floor_2");
        for (int k = 0; k < GateBossRules.GATES; k++) {
            var s = l.spot("keeper_" + k);
            assertNotNull(s, "keeper_" + k);
            assertEquals(nine.getY() + 1, s.getY(), "on the Nine Gates' daises (a step up)");
            for (int j = 0; j < k; j++) {
                var o = l.spot("keeper_" + j);
                assertTrue(Math.abs(o.getX() - s.getX()) > 14 || Math.abs(o.getZ() - s.getZ()) > 14, "arenas never overlap");
            }
        }
        var crown = l.spot("crown");
        assertEquals(l.spot("floor_5").getY(), crown.getY(), "the King's arena is the roof");
        assertTrue(crown.getY() > l.spot("keeper_0").getY() + 20);
    }

    @Test
    void nineGatesAndTheirKeepers() {
        for (int g = 1; g <= GateBossRules.GATES; g++) {
            int k = GateBossRules.keeperOf(g);
            assertNotEquals(GateBossRules.KING, k, "no gate is the King's");
            assertEquals(g, GateBossRules.gate(k));
            assertEquals("keeper_" + (g - 1), GateBossRules.spot(k));
        }
        assertEquals("crown", GateBossRules.spot(GateBossRules.KING));
        assertEquals(GateBossRules.FROST, GateBossRules.keeperOf(6));
        assertEquals(GateBossRules.NECRO, GateBossRules.keeperOf(9));
        assertEquals("Necromancer Demon", GateBossRules.title(GateBossRules.NECRO));
        assertTrue(GateBossRules.kingAwaits(0b11111), "the King still asks for the first five seals only");
        int nine = 0;
        for (int g = 1; g <= 9; g++) nine |= 1 << GateBossRules.keeperOf(g);
        assertFalse(GateBossRules.hasSeal(nine, GateBossRules.KING));
        String line = GateBossRules.sealsLine(nine);
        assertTrue(line.indexOf("Frost Demon") > line.indexOf("Many-Armed Demon") && line.endsWith("□ Underworld King"),
                "seals listed in gate order, the King last: " + line);
    }

    // ---- T1.6, the finale ----

    @Test
    void theFinaleOpensByPhase() {
        assertEquals(0, GateBossRules.phase(100, 100));
        assertEquals(1, GateBossRules.phase(60, 100));
        assertEquals(2, GateBossRules.phase(30, 100));
        assertNull(GateBossRules.special(0, 0, 9, 0), "nothing special before two thirds");
        assertSame(GateBossRules.ALEGRIA, GateBossRules.special(1, 0, 0, 0), "Alegria opens phase one at once");
        assertSame(GateBossRules.MEMENTO_MORI, GateBossRules.special(2, 1, 0, 1), "Memento Mori opens phase two at once");
        assertSame(GateBossRules.MEMENTO_MORI, GateBossRules.special(2, 0, 0, 0), "a burst straight past both opens the last");
        assertNull(GateBossRules.special(1, 1, 1, 1), "then it waits a few Curses");
        assertSame(GateBossRules.ALEGRIA, GateBossRules.special(1, 1, GateBossRules.SPECIAL_EVERY - 1, 1));
        assertSame(GateBossRules.ALEGRIA, GateBossRules.special(2, 2, 9, 2), "both open: they alternate");
        assertSame(GateBossRules.MEMENTO_MORI, GateBossRules.special(2, 2, 9, 3));
    }

    @Test
    void theFinaleWarningsNeverShorten() {
        assertEquals(GateBossRules.MEMENTO_MORI.windup(), GateBossRules.windup(GateBossRules.MEMENTO_MORI, true));
        assertEquals(GateBossRules.ALEGRIA.windup(), GateBossRules.windup(GateBossRules.ALEGRIA, true));
        assertTrue(GateBossRules.MEMENTO_MORI.windup() >= 80, "time to cross the Crown");
        assertTrue(GateBossRules.finale(GateBossRules.ALEGRIA));
        assertFalse(GateBossRules.finale(GateBossRules.curses(GateBossRules.KING).get(0)));
    }

    @Test
    void alegriaLeavesSomeoneFree() {
        assertEquals(1, GateBossRules.trapCount(1));
        assertEquals(1, GateBossRules.trapCount(2));
        assertEquals(1, GateBossRules.trapCount(3));
        assertEquals(4, GateBossRules.trapCount(8));
        for (int n = 2; n < 20; n++) assertTrue(GateBossRules.trapCount(n) < n);
        assertTrue(GateBossRules.FREE_TICKS < GateBossRules.TRAP_TICKS, "a friend is quicker than waiting");
        assertEquals(1f, GateBossRules.drain(10));
        assertEquals(1.6f, GateBossRules.drain(40), 1e-6);
        float held = GateBossRules.drain(20) * (GateBossRules.TRAP_TICKS / GateBossRules.DRAIN_EVERY);
        assertTrue(held < 20, "the walls alone don't kill a full-health player: " + held);
    }

    @Test
    void mementoMoriLeavesReachableLight() {
        assertEquals(3, GateBossRules.havens(1));
        assertEquals(3, GateBossRules.havens(4));
        assertEquals(4, GateBossRules.havens(5));
        for (long seed = 0; seed < 50; seed++) {
            double[][] h = GateBossRules.havenSpots(seed, 3);
            for (double[] p : h) {
                double r = Math.hypot(p[0], p[1]);
                assertTrue(r >= GateBossRules.HAVEN_NEAR - 1e-9 && r <= GateBossRules.HAVEN_FAR + 1e-9, "on the Crown: " + r);
            }
            // anywhere on the Crown, some haven is near enough to sprint to (5.6 blocks a second) within the warning
            double reach = 5.6 * GateBossRules.MEMENTO_MORI.windup() / 20.0 * .9;
            for (int a = 0; a < 36; a++)
                for (double r = 0; r <= GateBossRules.CROWN_RADIUS; r += 2) {
                    double x = Math.cos(a * Math.PI / 18) * r, z = Math.sin(a * Math.PI / 18) * r, best = 1e9;
                    for (double[] p : h) best = Math.min(best, Math.hypot(x - p[0], z - p[1]) - GateBossRules.MEMENTO_MORI.a());
                    assertTrue(best <= reach, "a haven within reach of " + x + "," + z + ": " + best);
                }
        }
        assertArrayEquals(GateBossRules.havenSpots(7, 3)[1], GateBossRules.havenSpots(7, 3)[1], "same seed, same havens");
    }
}
