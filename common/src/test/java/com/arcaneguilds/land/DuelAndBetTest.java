package com.arcaneguilds.land;

import com.arcaneguilds.land.BetPool.Side;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DuelAndBetTest {
    static DuelRules.Challenge ok(long wager) {
        return new DuelRules.Challenge(false, true, true, 5, false, false, false, false, 0, 0, wager, 10_000, 10_000, false);
    }

    @Test
    void duelsAreRefusedForEveryReason() {
        assertNull(DuelRules.refusal(ok(0)), "for fun");
        assertNull(DuelRules.refusal(ok(5000)), "for Jewels");
        assertNotNull(DuelRules.refusal(new DuelRules.Challenge(true, true, true, 0, false, false, false, false, 0, 0, 0, 0, 0, false)));
        assertNotNull(DuelRules.refusal(new DuelRules.Challenge(false, true, false, 5, false, false, false, false, 0, 0, 0, 0, 0, false)));
        assertNotNull(DuelRules.refusal(new DuelRules.Challenge(false, true, true, 40, false, false, false, false, 0, 0, 0, 0, 0, false)), "too far");
        assertNotNull(DuelRules.refusal(new DuelRules.Challenge(false, true, true, 5, true, false, false, false, 0, 0, 0, 0, 0, false)), "busy");
        assertNotNull(DuelRules.refusal(new DuelRules.Challenge(false, true, true, 5, false, true, false, false, 0, 0, 0, 0, 0, false)), "target busy");
        assertNotNull(DuelRules.refusal(new DuelRules.Challenge(false, true, true, 5, false, false, true, false, 0, 0, 0, 0, 0, false)), "creative");
        assertNotNull(DuelRules.refusal(new DuelRules.Challenge(false, true, true, 5, false, false, false, false, 12, 0, 0, 0, 0, false)), "cooldown");
        assertNotNull(DuelRules.refusal(new DuelRules.Challenge(false, true, true, 5, false, false, false, false, 0, 0, 0, 0, 0, true)), "Spirit World");
        assertTrue(DuelRules.refusal(new DuelRules.Challenge(false, true, true, 5, false, false, false, false, 0, 0, 20_000, 10_000, 50_000, false))
                .startsWith("You don't"), "challenger can't cover the stake");
        assertTrue(DuelRules.refusal(new DuelRules.Challenge(false, true, true, 5, false, false, false, false, 0, 0, 20_000, 50_000, 10_000, false))
                .startsWith("That player doesn't"), "target can't cover the stake");
        assertNotNull(DuelRules.refusal(ok(DuelRules.MAX_WAGER + 1)));
    }

    @Test
    void potsAndLines() {
        assertEquals(10_000, DuelRules.pot(5_000));
        assertEquals("3", DuelRules.countdown(3));
        assertEquals("Fight!", DuelRules.countdown(0));
        assertEquals("Ann defeats Bo in a duel and wins 2,000 J!", DuelRules.result("Ann", "Bo", DuelRules.End.DEFEATED, 1000));
        assertTrue(DuelRules.result("Ann", "Bo", DuelRules.End.FORFEIT, 0).startsWith("Bo forfeits"));
        assertTrue(DuelRules.result("Ann", "Bo", DuelRules.End.DRAW, 50).contains("returned"));
    }

    final UUID a = UUID.randomUUID(), b = UUID.randomUUID();
    final UUID x = UUID.randomUUID(), y = UUID.randomUUID(), z = UUID.randomUUID();

    @Test
    void parimutuelPaysWinnersInProportion() {
        BetPool pool = new BetPool(a, b, 5, 100, 0);
        pool.place(x, Side.A, 1000);
        pool.place(y, Side.A, 3000);
        pool.place(z, Side.B, 6000);
        assertEquals(10_000, pool.total());
        assertEquals(9500.0 / 4000, pool.odds(Side.A), 1e-9);
        var s = pool.settle(Side.A);
        assertFalse(s.refunded());
        assertEquals(2375, s.payouts().get(x));
        assertEquals(7125, s.payouts().get(y));
        assertNull(s.payouts().get(z));
        assertEquals(500, s.house());
        long paid = s.payouts().values().stream().mapToLong(Long::longValue).sum();
        assertEquals(10_000, paid + s.house(), "nothing is created or lost");
    }

    @Test
    void roundingNeverOverpays() {
        BetPool pool = new BetPool(a, b, 3, 1, 0);
        pool.place(x, Side.B, 333);
        pool.place(y, Side.B, 333);
        pool.place(z, Side.B, 334);
        pool.place(UUID.randomUUID(), Side.A, 707);
        var s = pool.settle(Side.B);
        long paid = s.payouts().values().stream().mapToLong(Long::longValue).sum();
        assertTrue(paid <= pool.total() * 97 / 100);
        assertEquals(pool.total(), paid + s.house());
    }

    @Test
    void aWinningBetNeverPaysLessThanItself() {
        BetPool pool = new BetPool(a, b, 5, 100, 0);
        pool.place(x, Side.A, 10_000);
        assertEquals(1, pool.odds(Side.A), 1e-9, "alone on the winner");
        pool.place(y, Side.B, 100);
        assertEquals(1, pool.odds(Side.A), 1e-9, "the cut is more than the losers staked");
        var s = pool.settle(Side.A);
        assertEquals(10_000, s.payouts().get(x));
        assertEquals(100, s.house());
    }

    @Test
    void theHouseCutIsSaved() {
        var d = LandData.load(new net.minecraft.nbt.CompoundTag(), null);
        assertEquals(5, d.duelCut(), "older saves");
        d.setDuelCut(12);
        d.hold(x, 500);
        var again = LandData.load(d.save(new net.minecraft.nbt.CompoundTag(), null), null);
        assertEquals(12, again.duelCut());
        assertEquals(500, again.takeEscrow().get(x), "a bet survives a crash");
    }

    @Test
    void nobodyOnTheWinnerOrADrawRefundsEveryone() {
        BetPool pool = new BetPool(a, b, 5, 100, 0);
        pool.place(x, Side.A, 500);
        pool.place(y, Side.A, 700);
        var s = pool.settle(Side.B);
        assertTrue(s.refunded());
        assertEquals(500, s.payouts().get(x));
        assertEquals(0, s.house());
        BetPool draw = new BetPool(a, b, 5, 100, 0);
        draw.place(x, Side.A, 500);
        draw.place(z, Side.B, 900);
        var r = draw.refund();
        assertEquals(900, r.payouts().get(z));
        assertThrows(IllegalStateException.class, () -> draw.settle(Side.A));
    }

    @Test
    void betsAreRefusedForEveryReason() {
        BetPool pool = new BetPool(a, b, 5, 100, 5000);
        assertNull(pool.refusal(x, Side.A, 100, 1000));
        assertNotNull(pool.refusal(x, Side.A, 99, 1000), "minimum");
        assertNotNull(pool.refusal(x, Side.A, 900, 500), "can't afford");
        assertNotNull(pool.refusal(a, Side.B, 100, 1000), "a fighter can't bet against themselves");
        assertNull(pool.refusal(a, Side.A, 100, 1000), "but may back themselves");
        pool.place(x, Side.A, 4000);
        assertNotNull(pool.refusal(x, Side.B, 100, 9000), "no hedging");
        assertNotNull(pool.refusal(x, Side.A, 1100, 9000), "per-player cap");
        pool.close();
        assertNotNull(pool.refusal(y, Side.A, 100, 9000), "closed");
        assertThrows(IllegalStateException.class, () -> pool.place(y, Side.A, 100));
    }
}
