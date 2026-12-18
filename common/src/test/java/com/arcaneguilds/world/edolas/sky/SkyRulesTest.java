package com.arcaneguilds.world.edolas.sky;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SkyRulesTest {
    final SkyShape island = SkyShape.of(118, 72, 7177);

    @Test
    void centreIsFlatAndDeep() {
        assertEquals(0, island.top(0, 0));
        assertTrue(island.bottom(0, 0) <= -60, "the underside hangs well below the centre");
        for (int d = 0; d < island.flat(); d += 7) assertEquals(0, island.top(d, 0), "flat out to the building ring");
    }

    @Test
    void outsideIsEmptyAndEdgeWobbles() {
        assertEquals(SkyShape.NONE, island.top(200, 0));
        assertEquals(SkyShape.NONE, island.bottom(0, -200));
        double lo = Double.MAX_VALUE, hi = 0;
        for (int i = 0; i < 360; i++) {
            double e = island.edge(Math.cos(Math.toRadians(i)), Math.sin(Math.toRadians(i)));
            lo = Math.min(lo, e);
            hi = Math.max(hi, e);
        }
        assertTrue(lo >= 118 * 0.8 && hi <= 118 * 1.2, "edge stays within 20% of the radius");
        assertTrue(hi - lo > 5, "edge isn't a plain circle");
    }

    @Test
    void everyColumnHasRock() {
        for (int x = -140; x <= 140; x += 3)
            for (int z = -140; z <= 140; z += 3) {
                int top = island.top(x, z);
                if (top == SkyShape.NONE) continue;
                assertTrue(top <= 0 && top >= -3);
                assertTrue(island.bottom(x, z) <= top - 2, "at least three blocks thick at " + x + "," + z);
            }
    }

    @Test
    void shapeIsStable() {
        var again = SkyShape.of(118, 72, 7177);
        assertEquals(island.bottom(31, -40), again.bottom(31, -40));
        assertEquals(island.pick(5, 9, 400), again.pick(5, 9, 400));
        int p = island.pick(12, -3, 400);
        assertTrue(p >= 0 && p < 400);
    }

    @Test
    void questRunsInOrder() {
        int st = ExileRules.NEW;
        var t = ExileRules.talk(st);
        assertEquals(ExileRules.SEEK_CRYSTAL, t.next());
        st = t.next();
        assertEquals(st, ExileRules.talk(st).next(), "talking again doesn't skip the crystal");
        assertEquals(st, ExileRules.ledgerRead(st), "the ledger doesn't count before the crystal");
        st = ExileRules.crystalReached(st);
        assertEquals(ExileRules.CRYSTAL_SEEN, st);
        st = ExileRules.talk(st).next();
        assertEquals(ExileRules.SEEK_LEDGER, st);
        st = ExileRules.ledgerRead(st);
        assertEquals(ExileRules.LEDGER_READ, st);
        t = ExileRules.talk(st);
        assertTrue(t.reward());
        assertEquals(ExileRules.DONE, t.next());
        assertFalse(ExileRules.talk(ExileRules.DONE).reward(), "the reward comes once");
    }

    @Test
    void linesUseTitlesNotNames() {
        for (int st = ExileRules.NEW; st <= ExileRules.DONE; st++) {
            for (String line : ExileRules.talk(st).lines()) assertFalse(line.isBlank());
            assertFalse(ExileRules.goal(st).isBlank());
        }
    }

    @Test
    void airshipRouteCirclesThenDescends() {
        var c = new net.minecraft.world.phys.Vec3(0, 200, 0);
        var r = AirshipRules.route(c, 118);
        assertEquals(AirshipRules.RING_POINTS * AirshipRules.LAPS + 2, r.size());
        for (int i = 0; i < r.size() - 1; i++) {
            var p = r.get(i);
            assertTrue(p.y > 200 + 20, "the ring flies above the rooftops");
            assertEquals(118 + AirshipRules.RING_OUT, Math.hypot(p.x, p.z), 0.5, "the ring stays outside the island");
        }
        assertTrue(r.get(r.size() - 1).y < 200 - 72, "the last leg drops below the island's underside");
        assertTrue(AirshipRules.launch(r).distanceTo(r.get(0)) > 10);
    }

    @Test
    void airshipSteersTowardItsTarget() {
        var pos = net.minecraft.world.phys.Vec3.ZERO;
        // Facing +z (yaw 0), target straight ahead: no turn, full throttle when slow.
        var ahead = AirshipRules.steer(0, 0, pos, new net.minecraft.world.phys.Vec3(0, 0, 50));
        assertEquals(0, ahead.strafe(), 1e-6);
        assertEquals(1, ahead.forward());
        // Target to the -x side: yaw must grow (forward is (-sin, cos)), so strafe is negative.
        var left = AirshipRules.steer(0, 0, pos, new net.minecraft.world.phys.Vec3(-50, 0, 0));
        assertTrue(left.strafe() < 0);
        var right = AirshipRules.steer(0, 0, pos, new net.minecraft.world.phys.Vec3(50, 0, 0));
        assertTrue(right.strafe() > 0);
        // Above: climb (negative pitch); at cruise: coast.
        assertTrue(AirshipRules.steer(0, 0, pos, new net.minecraft.world.phys.Vec3(0, 20, 30)).pitch() < 0);
        assertEquals(0, AirshipRules.steer(0, AirshipRules.CRUISE + 0.01, pos, new net.minecraft.world.phys.Vec3(0, 0, 50)).forward());
        assertTrue(AirshipRules.reached(pos, new net.minecraft.world.phys.Vec3(3, 1, 3)));
        assertFalse(AirshipRules.reached(pos, new net.minecraft.world.phys.Vec3(30, 0, 0)));
    }
}
