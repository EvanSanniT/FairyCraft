package com.arcaneguilds.world.spirit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Step S1.7, the gate ritual: pure rules. A Celestial Spirit mage who holds a gold Zodiac key opens the Celestial
 * gate where they stand: a golden circle, {@link #CHANNEL_TICKS} of standing still, and then they go through, with
 * up to {@link #MAX_GUESTS} others standing in the circle as their guests. Guests go home when their host does.
 * (Numbers are Claude's.)
 */
public final class GateRitualRules {
    private GateRitualRules() {}

    /** Ticks of channelling, the half-width the mage may shift, the circle guests stand in, and how many may come. */
    public static final int CHANNEL_TICKS = 100;
    public static final double HOLD_RADIUS = 1.2, CIRCLE_RADIUS = 3.5;
    public static final int MAX_GUESTS = 4;
    /** Ticks after a finished ritual before the same mage can open another (so the gate isn't a ferry). */
    public static final int COOLDOWN_TICKS = 20 * 120;
    /**
     * A Celestial Gate block holds the gate half-open: the ritual there takes {@link #GATE_CHANNEL_TICKS}, the mage may
     * move anywhere inside the circle, and there is no cooldown (the block, not the mage, bears the strain).
     */
    public static final int GATE_CHANNEL_TICKS = 60;
    public static final String SEALED = "The gate is sealed. Only a Celestial Spirit mage with a gold key can open it.";

    public static final String NO_KEY = "The gate opens only to a gold Zodiac key. Earn one first.";
    public static final String BUSY = "You're already opening the gate.";
    public static final String MOVED = "The circle breaks: you stepped out of it.";
    public static final String HURT = "The circle breaks: you were struck.";

    /** The Arsenal ids of the twelve gold Zodiac keys, in sign order. */
    public static final List<String> GOLD_KEYS = ZodiacRules.IDS.stream().map(id -> "arcaneguilds:key_" + id).toList();

    /** The sign (0 to 11) of the first gold key in an Arsenal, or -1 if it holds none. */
    public static int goldKey(List<String> arsenal) {
        for (int i = 0; i < GOLD_KEYS.size(); i++) if (arsenal.contains(GOLD_KEYS.get(i))) return i;
        return -1;
    }

    /** Why a mage can't start the ritual now (null if they can). The usual entry refusal is checked first. */
    public static String refusal(String entryRefusal, boolean staff, int goldKey, boolean busy, long now, long readyAt) {
        return refusal(entryRefusal, staff, goldKey, false, busy, now, readyAt);
    }

    /** As above; a mage whose story leads there ({@code summoned}) needs no key and never waits. */
    public static String refusal(String entryRefusal, boolean staff, int goldKey, boolean summoned, boolean busy, long now, long readyAt) {
        if (entryRefusal != null) return entryRefusal;
        if (staff) return null;
        if (busy) return BUSY;
        if (summoned) return null;
        if (goldKey < 0) return NO_KEY;
        if (now < readyAt) return "The gate is still settling. Try again in " + Math.max(1, (readyAt - now + 19) / 20) + " s.";
        return null;
    }

    public static boolean holds(double dx, double dz) {
        return dx * dx + dz * dz <= HOLD_RADIUS * HOLD_RADIUS;
    }

    /** Whether the mage still holds the ritual: tight at their own circle, anywhere in it at a gate block. */
    public static boolean holds(double dx, double dz, boolean atGate) {
        double r = atGate ? CIRCLE_RADIUS : HOLD_RADIUS;
        return dx * dx + dz * dz <= r * r;
    }

    /** Why a mage can't open a gate block now (null if they can). No cooldown: see {@link #GATE_CHANNEL_TICKS}. */
    public static String gateRefusal(String entryRefusal, boolean staff, boolean celestial, int goldKey, boolean busy) {
        return gateRefusal(entryRefusal, staff, celestial, goldKey, false, busy);
    }

    public static String gateRefusal(String entryRefusal, boolean staff, boolean celestial, int goldKey, boolean summoned, boolean busy) {
        if (entryRefusal != null && !staff && !celestial) return SEALED;
        if (entryRefusal != null) return entryRefusal;
        if (staff) return null;
        if (busy) return BUSY;
        if (goldKey < 0 && !summoned) return NO_KEY;
        return null;
    }

    public static boolean inCircle(double dx, double dy, double dz) {
        return dx * dx + dz * dz <= CIRCLE_RADIUS * CIRCLE_RADIUS && Math.abs(dy) < 2.5;
    }

    /** A candidate guest: an index and how far from the centre. */
    public record Near(int index, double distance) {}

    /** The guests who come: the nearest {@link #MAX_GUESTS} of those in the circle, by index. */
    public static List<Integer> guests(List<Near> inCircle) {
        List<Near> sorted = new ArrayList<>(inCircle);
        sorted.sort(Comparator.comparingDouble(Near::distance));
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < Math.min(MAX_GUESTS, sorted.size()); i++) out.add(sorted.get(i).index());
        return out;
    }

    /** "Opening the gate of the Lion ■■■□□". */
    public static String progressLine(int sign, int ticks) {
        return progressLine(sign, ticks, CHANNEL_TICKS);
    }

    public static String progressLine(int sign, int ticks, int total) {
        int filled = Math.min(10, ticks * 10 / Math.max(1, total));
        return "Opening the gate of " + gateName(sign) + " " + "■".repeat(filled) + "□".repeat(10 - filled);
    }

    /** "the Lion", from the keeper's title. */
    public static String gateName(int sign) {
        if (sign < 0) return "the Spirit King";
        String t = ZodiacRules.TITLES.get(sign);                   // "Keeper of the Lion"
        return t.startsWith("Keeper of ") ? t.substring("Keeper of ".length()) : t;
    }
}
