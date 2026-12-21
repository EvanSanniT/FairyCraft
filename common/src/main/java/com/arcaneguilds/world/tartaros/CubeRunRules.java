package com.arcaneguilds.world.tartaros;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Step T1.8, Cube runs (party instancing): pure rules. Besides the shared Cube (staff {@code /tartaros send}, or {@code /tartaros enter} when every copy is taken)
 * (instance 0), Tartaros holds {@link #MAX_RUNS} private copies of the Cube, side by side along x,
 * {@link #SPACING} blocks apart. A party leader's {@code /tartaros run} claims a free copy; the leader goes in at
 * once and invites the players near them, who join with a click. Each copy has its own gate bosses and Barrier
 * clouds. A run ends when no member has been inside for {@link #EMPTY_GRACE_TICKS}. (Numbers are Claude's.)
 */
public final class CubeRunRules {
    private CubeRunRules() {}

    /** Blocks between copies of the Cube along x: far past view and simulation distance, inside one region file row. */
    public static final int SPACING = 1024;
    /** Private copies (instances 1 to MAX_RUNS). */
    public static final int MAX_RUNS = 8;
    /** Party size, leader included. */
    public static final int MAX_PARTY = 6;
    /** Players this close to the leader are invited when the run starts. */
    public static final double INVITE_RADIUS = 8;
    /** How long an invitation stands. */
    public static final int INVITE_TICKS = 20 * 60;
    /** A run with nobody inside for this long ends, and its copy is freed. */
    public static final int EMPTY_GRACE_TICKS = 20 * 30;

    public static final String NO_ROOM = "Every copy of the Cube is taken by another party. Try again soon.";
    /** {@code /tartaros enter} when every copy is taken: in to the shared Cube, whose keepers wait in their chambers. */
    public static final String SHARED_FALLBACK = "Every copy of the Cube is taken, so you enter the shared Cube. Its keepers "
            + "wake when you walk into their chambers on the Nine Gates.";
    public static final String NOT_INVITED = "That party hasn't invited you, or its invitation has run out.";
    public static final String FULL = "That party is full.";
    public static final String NO_RUN = "There is no such run.";
    public static final String LEAD_FIRST = "Only the party's leader can invite.";

    /** The copy an x position falls in (0 is the shared Cube); anything beyond the copies counts as 0. */
    public static int instanceAt(double x) {
        int k = (int) Math.floor((x + SPACING / 2.0) / SPACING);
        return k < 0 || k > MAX_RUNS ? 0 : k;
    }

    /** How far a copy is moved along x from the shared Cube. */
    public static int offsetX(int instance) {
        return instance * SPACING;
    }

    /** The first copy (1 to MAX_RUNS) that no run claims and nobody is in, or -1. {@code busy[k]} for k = 0..MAX_RUNS. */
    public static int freeSlot(boolean[] busy) {
        for (int k = 1; k <= MAX_RUNS && k < busy.length; k++) if (!busy[k]) return k;
        return -1;
    }

    /** A player near the leader: an index and a distance. */
    public record Near(int index, double distance) {}

    /** Who is invited: those within {@link #INVITE_RADIUS}, nearest first, leaving room for the leader. */
    public static List<Integer> invitees(List<Near> near) {
        List<Near> sorted = new ArrayList<>();
        for (Near n : near) if (n.distance() <= INVITE_RADIUS) sorted.add(n);
        sorted.sort(Comparator.comparingDouble(Near::distance));
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < Math.min(MAX_PARTY - 1, sorted.size()); i++) out.add(sorted.get(i).index());
        return out;
    }

    /** Why a player can't join a run now (null if they can): members may always come back; others need an invitation. */
    public static String joinRefusal(boolean member, boolean invited, long now, long invitedUntil, int members) {
        if (member) return null;
        if (!invited || now > invitedUntil) return NOT_INVITED;
        if (members >= MAX_PARTY) return FULL;
        return null;
    }

    /** Whether a run should end: nobody inside since {@code emptySince} (or -1 if someone is inside). */
    public static boolean over(long emptySince, long now) {
        return emptySince >= 0 && now - emptySince >= EMPTY_GRACE_TICKS;
    }
}
