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

    /** The keepers' trials: eight games on the lawn and round the isle ({@link StarTrial}), and four climbs. */
    public enum Kind {
        RUSH("The Ram's Rush", 0),
        VIGIL("The Bull's Stand", 40 * 20),
        /** The sign's Star Climb ({@link StarClimb}), with a rule of the keeper's own; the time is the one to beat. */
        CLIMB("Star Climb", 180 * 20),
        TIDE("The Crab's Tide", 0),
        ECHO("The Maiden's Echo", 0),
        SCALES("The Great Scales", 45 * 20),
        ARCHER("The Archer's Eye", 50 * 20),
        BEARER("The Water-Bearer's Round", 60 * 20),
        FISHES("Two Fishes", 75 * 20);

        public final String label;
        /** How long it lasts at most, or 0 if it ends by itself. */
        public final int ticks;

        Kind(String label, int ticks) {
            this.label = label;
            this.ticks = ticks;
        }
    }

    private static final Kind[] KINDS = {Kind.RUSH, Kind.VIGIL, Kind.CLIMB, Kind.TIDE, Kind.CLIMB, Kind.ECHO, Kind.SCALES, Kind.CLIMB,
            Kind.ARCHER, Kind.CLIMB, Kind.BEARER, Kind.FISHES};

    /** Which trial each isle sets, in sign order. */
    public static Kind kind(int sign) {
        return KINDS[sign];
    }

    public static final int MOTES = 8;
    /** How close (blocks, from the player's middle) a star must be to gather it. */
    public static final double GATHER_RANGE = 1.45;
    /** Vigil: a star falls this often, lands this long after its warning ring, and hits within this radius. */
    public static final int STRIKE_EVERY = 24, STRIKE_DELAY = 22;
    public static final double STRIKE_RADIUS = 1.6, LAWN_RADIUS = 6.5;
    /** XP for a sign's first mark. Later clears only improve the best time. */
    public static final long MARK_XP = 800;
    /** XP for the first time a mage reaches an isle's crown. */
    public static final long CROWN_XP = 300;

    public static int index(String id) {
        return IDS.indexOf(id == null ? "" : id.toLowerCase(java.util.Locale.ROOT));
    }

    public static String sign(int i) {
        return SkyChart.SIGNS.get(i);
    }

    /** What the host says on greeting a player, with the rules of its trial. */
    public static String greeting(int sign) {
        String isle = "the Isle of " + sign(sign);
        return "Welcome to " + isle + ". " + switch (kind(sign)) {
            case RUSH -> "Twelve stars will light, one after another. Charge to each before it burns out. Miss three, and it's over.";
            case VIGIL -> "Stand on the lawn for " + seconds(Kind.VIGIL.ticks) + " seconds while the stars fall, faster and faster. "
                    + "Step out of each ring before it lands. Three hits end it.";
            case TIDE -> "Waves will cross the lawn from every side. Jump each one. Three wet feet, and it's over.";
            case ECHO -> "Six stars will sing. Watch, then stand on them in the same order. Each verse is one star longer.";
            case SCALES -> "You are the weight on the scales. Stand under the pan that rises and keep them level for "
                    + seconds(Kind.SCALES.ticks) + " seconds.";
            case ARCHER -> "No bow, only your eye. Find each star in the sky and hold your gaze on it until it breaks. Twelve, in "
                    + seconds(Kind.ARCHER.ticks) + " seconds.";
            case BEARER -> "Take starlight from the middle of the lawn and fill the four basins. Walk: running and jumping spill it.";
            case FISHES -> "Two fish of light swim round the lawn. Catch one, then the other before the first slips away. Five pairs.";
            case CLIMB -> "My trial is the climb. Start on the gold plate and reach the crown within " + time(Kind.CLIMB.ticks) + ". " + climbRule(sign);
        };
    }

    /** What is special about a climbing sign's climb. */
    public static String climbRule(int sign) {
        return switch (sign) {
            case 2 -> "Between the first two platforms the stones come and go in turns, like twins.";
            case 4 -> "The Lion forgives three falls, no more.";
            case 7 -> "Don't linger: the sting finds whoever stands on a stone for more than " + STING / 20.0 + " seconds.";
            case 9 -> "It is the highest of the twelve.";
            default -> "";
        };
    }

    /** Falls the Lion forgives, and how long the Scorpion lets you stand on one stone. */
    public static final int PRIDE = 3, STING = 50;
    /** The Twins' stones: every this many ticks the other half comes, and both stand for a moment. */
    public static final int TWIN_TURN = 50, TWIN_BOTH = 14;

    /** Whether a twin stone stands at a moment: odd and even stones take turns, with an overlap to cross in. */
    public static boolean twinStands(int stone, long now) {
        long into = Math.floorMod(now + (stone % 2 == 0 ? 0 : TWIN_TURN), 2L * TWIN_TURN);
        return into < TWIN_TURN + TWIN_BOTH;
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
