package com.arcaneguilds.world.spirit;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Step S1.4, the twelve Zodiac Isles: pure rules (no Minecraft state), so they can be unit tested.
 *
 * <p>Each isle has a host with a descriptive title and a trial. Clearing a trial earns that sign's star mark, kept with
 * the player; Phase 4's Star Dress will ask for the mark of its sign.
 */
public final class ZodiacRules {
    private ZodiacRules() {}

    /** Isle ids, in the order of the plaza shrines and the sky's figures ({@link SkyChart#SIGNS}). */
    public static final List<String> IDS = List.of("aries", "taurus", "gemini", "cancer", "leo", "virgo", "libra",
            "scorpio", "sagittarius", "capricorn", "aquarius", "pisces");

    /** The hosts' titles: what each keeps, never who they are. */
    public static final List<String> TITLES = List.of("Keeper of the Ram", "Keeper of the Bull", "Keeper of the Twins",
            "Keeper of the Crab", "Keeper of the Lion", "Keeper of the Maiden", "Keeper of the Scales",
            "Keeper of the Scorpion", "Keeper of the Archer", "Keeper of the Sea-Goat", "Keeper of the Water-Bearer",
            "Keeper of the Fishes");

    /** Sign colours (for the hosts, motes and text), matching the isles' glass. */
    public static final int[] COLOURS = {0xF39AC0, 0x86D84A, 0xF2D14B, 0x7CC6F0, 0xF59A3C, 0x5FAE4A, 0xF5A6C9,
            0xA55BD6, 0xD35BC9, 0x9C6B45, 0x3FC1C9, 0x4A6FD8};

    /** The three kinds of trial. */
    public enum Kind {
        /** Gather the isle's eight stars, in any order, before time runs out. */
        CHASE("Star Chase", 90 * 20),
        /** The stars light one at a time, round the ground and up the stepping stones: follow them in order. */
        PATH("Star Path", 80 * 20),
        /** Hold the lawn while falling stars strike where you stand; three hits and the vigil is broken. */
        VIGIL("Falling-Star Vigil", 40 * 20);

        public final String label;
        public final int ticks;

        Kind(String label, int ticks) {
            this.label = label;
            this.ticks = ticks;
        }
    }

    /** Which trial each isle sets, in sign order: chase, vigil and path in turn. */
    public static Kind kind(int sign) {
        return switch (sign % 3) {
            case 0 -> Kind.CHASE;
            case 1 -> Kind.VIGIL;
            default -> Kind.PATH;
        };
    }

    public static final int MOTES = 8;
    /** How close (blocks, from the player's middle) a star must be to gather it. */
    public static final double GATHER_RANGE = 1.45;
    /** Vigil: a star falls this often, lands this long after its warning ring, and hits within this radius. */
    public static final int STRIKE_EVERY = 28, STRIKE_DELAY = 22;
    public static final double STRIKE_RADIUS = 1.6, LAWN_RADIUS = 6.5;
    public static final int MAX_HITS = 2;
    /** XP for a sign's first mark. Later clears only improve the best time. */
    public static final long MARK_XP = 800;

    public static int index(String id) {
        return IDS.indexOf(id == null ? "" : id.toLowerCase(java.util.Locale.ROOT));
    }

    public static String sign(int i) {
        return SkyChart.SIGNS.get(i);
    }

    /** What the host says on greeting a player, with the rules of its trial. */
    public static String greeting(int sign) {
        String isle = "the Isle of " + sign(sign);
        return switch (kind(sign)) {
            case CHASE -> "Welcome to " + isle + ". Eight stars have fallen here. Gather them all within "
                    + seconds(Kind.CHASE.ticks) + " seconds and I will set this sign's mark on you.";
            case PATH -> "Welcome to " + isle + ". The stars will light one by one, along the ground and up the stones. "
                    + "Follow them, in order, within " + seconds(Kind.PATH.ticks) + " seconds.";
            case VIGIL -> "Welcome to " + isle + ". Stand on the lawn for " + seconds(Kind.VIGIL.ticks)
                    + " seconds while the stars fall. Step out of a ring before it lands. Three hits, or leaving the lawn, ends it.";
        };
    }

    public static int seconds(int ticks) {
        return Math.round(ticks / 20f);
    }

    /** True if a vigil strike landing at (dx, dz) from the player hits them. */
    public static boolean struck(double dx, double dz) {
        return dx * dx + dz * dz <= STRIKE_RADIUS * STRIKE_RADIUS;
    }

    /** True if a point at (dx, dz) from the lawn's centre is still on the lawn. */
    public static boolean onLawn(double dx, double dz) {
        return dx * dx + dz * dz <= LAWN_RADIUS * LAWN_RADIUS;
    }

    /** True if a player's middle at (dx, dy, dz) from a star is close enough to gather it. */
    public static boolean gathers(double dx, double dy, double dz) {
        return dx * dx + dy * dy + dz * dz <= GATHER_RANGE * GATHER_RANGE;
    }

    // ---- star marks, saved as a sorted, comma-separated list of isle ids ----

    public static Set<String> parseMarks(String saved) {
        Set<String> out = new TreeSet<>();
        if (saved == null) return out;
        for (String s : saved.split(",")) {
            String id = s.trim();
            if (IDS.contains(id)) out.add(id);
        }
        return out;
    }

    public static String formatMarks(Set<String> marks) {
        return String.join(",", new TreeSet<>(marks));
    }

    /** "Marks: Aries, Leo (2 of 12)". */
    public static String marksLine(Set<String> marks) {
        if (marks.isEmpty()) return "No star marks yet. Each Zodiac Isle's keeper gives one for its trial.";
        StringBuilder sb = new StringBuilder("Star marks: ");
        boolean first = true;
        for (int i = 0; i < IDS.size(); i++) {
            if (!marks.contains(IDS.get(i))) continue;
            if (!first) sb.append(", ");
            sb.append(sign(i));
            first = false;
        }
        return sb.append(" (").append(marks.size()).append(" of 12)").toString();
    }

    /** "1:07.5" from ticks. */
    public static String time(long ticks) {
        long tenths = ticks / 2;
        return String.format(java.util.Locale.ROOT, "%d:%02d.%d", tenths / 600, (tenths / 10) % 60, tenths % 10);
    }
}
