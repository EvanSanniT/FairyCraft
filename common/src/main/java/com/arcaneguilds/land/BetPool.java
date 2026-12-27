package com.arcaneguilds.land;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The betting book of a duel event ({@link DuelEvents}, docs/land/README.md). Pure: no game state.
 *
 * <p>Parimutuel: every stake goes into one pot. When the fight ends, the house keeps {@code houseCutPercent} of
 * the pot, but never more than the losers staked, so a winning bet always pays back at least itself. The rest is
 * split among those who backed the winner, in proportion to what they staked. Nobody can
 * lose more than they staked, and the server never pays out more than came in. If nobody backed the winner, or
 * the fight is a draw or is called off, every stake is returned in full.
 */
public final class BetPool {
    /** One fighter in the event. */
    public enum Side { A, B }

    public record Bet(UUID bettor, Side side, long amount) {}

    /** What settling paid: each bettor's total payout and what the house kept. */
    public record Settlement(Map<UUID, Long> payouts, long house, boolean refunded) {}

    private final UUID fighterA, fighterB;
    private final int houseCutPercent;
    private final long minBet, maxBetPerPlayer;
    private final List<Bet> bets = new ArrayList<>();
    private boolean open = true, settled;

    public BetPool(UUID fighterA, UUID fighterB, int houseCutPercent, long minBet, long maxBetPerPlayer) {
        this.fighterA = fighterA;
        this.fighterB = fighterB;
        this.houseCutPercent = Math.max(0, Math.min(50, houseCutPercent));
        this.minBet = Math.max(1, minBet);
        this.maxBetPerPlayer = maxBetPerPlayer <= 0 ? Long.MAX_VALUE : maxBetPerPlayer;
    }

    /** Why this bet can't be taken, or null. {@code balance} is what the bettor can pay right now. */
    public String refusal(UUID bettor, Side side, long amount, long balance) {
        if (settled) return "This fight is over.";
        if (!open) return "Betting has closed for this fight.";
        if (amount < minBet) return "The smallest bet is " + LandRules.jewels(minBet) + ".";
        if (bettor.equals(fighterA) || bettor.equals(fighterB)) {
            UUID backed = side == Side.A ? fighterA : fighterB;
            if (!backed.equals(bettor)) return "Fighters can't bet against themselves.";
        }
        Side other = sideOf(bettor);
        if (other != null && other != side) return "You've already backed the other fighter.";
        if (staked(bettor) + amount > maxBetPerPlayer)
            return "The most one player can stake is " + LandRules.jewels(maxBetPerPlayer) + ".";
        if (balance < amount) return "You don't have " + LandRules.jewels(amount) + ".";
        return null;
    }

    /** Takes a bet that {@link #refusal} allowed. The caller has already collected the stake. */
    public void place(UUID bettor, Side side, long amount) {
        if (!open || settled) throw new IllegalStateException("betting is closed");
        bets.add(new Bet(bettor, side, amount));
    }

    /** Closes betting (when the countdown starts). */
    public void close() {
        open = false;
    }

    public boolean isOpen() {
        return open && !settled;
    }

    public long total(Side side) {
        long t = 0;
        for (Bet b : bets) if (b.side() == side) t += b.amount();
        return t;
    }

    public long total() {
        return total(Side.A) + total(Side.B);
    }

    public long staked(UUID bettor) {
        long t = 0;
        for (Bet b : bets) if (b.bettor().equals(bettor)) t += b.amount();
        return t;
    }

    public Side sideOf(UUID bettor) {
        for (Bet b : bets) if (b.bettor().equals(bettor)) return b.side();
        return null;
    }

    public List<Bet> bets() {
        return Collections.unmodifiableList(bets);
    }

    /**
     * What one Jewel on {@code side} pays back if it wins, before rounding: pot after the house cut over the
     * side's stakes. 0 while nobody has backed the side.
     */
    public double odds(Side side) {
        long s = total(side);
        if (s == 0) return 0;
        return (double) prize(s) / s;
    }

    /** What those who staked {@code winning} on the winner share: the pot less the cut, and at least their own stakes. */
    private long prize(long winning) {
        return Math.max(winning, total() * (100 - houseCutPercent) / 100);
    }

    /**
     * Pays the winners. Shares are rounded down; the few Jewels left over by rounding go to the house, so the
     * payouts never add up to more than the pot.
     */
    public Settlement settle(Side winner) {
        if (settled) throw new IllegalStateException("already settled");
        settled = true;
        open = false;
        long win = total(winner);
        if (win == 0) return refundAll();
        long pot = total();
        long prize = prize(win);
        Map<UUID, Long> pay = new LinkedHashMap<>();
        long paid = 0;
        for (Bet b : bets) {
            if (b.side() != winner) continue;
            long share = java.math.BigInteger.valueOf(b.amount()).multiply(java.math.BigInteger.valueOf(prize))
                    .divide(java.math.BigInteger.valueOf(win)).longValue();
            pay.merge(b.bettor(), share, Long::sum);
            paid += share;
        }
        return new Settlement(pay, pot - paid, false);
    }

    /** A draw or a cancelled fight: everyone gets their stake back and the house keeps nothing. */
    public Settlement refund() {
        if (settled) throw new IllegalStateException("already settled");
        settled = true;
        open = false;
        return refundAll();
    }

    private Settlement refundAll() {
        Map<UUID, Long> pay = new LinkedHashMap<>();
        for (Bet b : bets) pay.merge(b.bettor(), b.amount(), Long::sum);
        return new Settlement(pay, 0, true);
    }
}
