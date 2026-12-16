package com.arcaneguilds.world.tartaros;

import java.util.List;

/**
 * Step T1.4, the gate bosses: pure rules. Nine demons keep the Nine Gates (the last four added in the T1.4 follow-up:
 * Frost, Thorn, Plague and the Necromancer in the middle chamber); the Underworld King waits on the Crown for whoever
 * holds the seals of the first five gates (unchanged, so seals already won still count).
 *
 * <ul>
 *   <li>Every attack is a <b>Curse</b>: marked on the ground first, then it lands. It goes through shields and magic
 *       guards and can't be clashed (it is not a spell), so the only answer is to be elsewhere.</li>
 *   <li>A Curse takes a share of the target's own maximum health, so it is fair at any level.</li>
 *   <li>Devil Slayers deal {@link #DEVIL_SLAYER_BONUS} times damage to these demons.</li>
 *   <li>Health grows with each extra player in the arena ({@link #health}).</li>
 *   <li>Below half health a demon is enraged: shorter warnings, shorter pauses.</li>
 * </ul>
 * Attack names are descriptions, not move names (they are not moves a player can learn).
 */
public final class GateBossRules {
    private GateBossRules() {}

    /** Kinds 0 to 4 keep gates 1 to 5 and 6 to 9 keep gates 6 to 9; kind 5 is the King (so seal bits never move). */
    public static final int BOMB = 0, STORM = 1, WINGED = 2, SOUL = 3, ARMS = 4, KING = 5, FROST = 6, THORN = 7,
            PLAGUE = 8, NECRO = 9, KINDS = 10;
    /** How many gates have keepers, and how many seals the King asks for (gates 1 to 5). */
    public static final int GATES = 9, KING_SEALS = 5;
    public static final List<String> TITLES = List.of("Bomb Demon", "Storm Demon", "Winged Demon", "Soul-Eater",
            "Many-Armed Demon", "Underworld King", "Frost Demon", "Thorn Demon", "Plague Demon", "Necromancer Demon");
    public static final int[] COLOURS = {0xFF7A2E, 0x6FD3FF, 0xE9E2D0, 0x7FFFD9, 0xB9B9C9, 0xD2152B, 0xA8E6FF,
            0xE0405E, 0x9AD94F, 0x9B7BFF};
    private static final double[] HEALTH = {520, 520, 480, 560, 600, 1100, 560, 580, 560, 640};

    /** The gate a keeper holds (1 to 9), or 0 for the King. */
    public static int gate(int kind) {
        return kind == KING ? 0 : kind < KING ? kind + 1 : kind;
    }

    /** The keeper of a gate (1 to 9). */
    public static int keeperOf(int gate) {
        return gate <= 5 ? gate - 1 : gate;
    }

    /** The layout spot a demon rises at. */
    public static String spot(int kind) {
        return kind == KING ? "crown" : "keeper_" + (gate(kind) - 1);
    }

    /** Keepers that hold their dais rather than walk the chamber. */
    public static boolean holdsDais(int kind) {
        return kind == SOUL || kind == ARMS || kind == THORN || kind == NECRO;
    }

    public static final double DEVIL_SLAYER_BONUS = 1.25;
    /** The most health the game lets a mob have (its attribute's cap is 1024). */
    public static final double HEALTH_CAP = 1000;
    /** Each extra player in the arena adds this share of base health. */
    public static final double PARTY_HEALTH = 0.5;
    public static final double ENRAGE_AT = 0.5, ENRAGED_WINDUP = 0.75, ENRAGED_GAP = 0.7;
    /** Ticks a chamber stays empty after its keeper falls; ticks a fight lasts with nobody in the arena. */
    public static final int RESPAWN_TICKS = 20 * 60 * 5, EMPTY_TICKS = 20 * 20;
    public static final long FIRST_XP = 2500, REPEAT_XP = 500, KING_FIRST_XP = 8000, KING_REPEAT_XP = 1500;
    /** Half-size of a chamber's floor (its walls are 7 blocks from the centre); the Crown's arena radius. */
    public static final double CHAMBER_HALF = 6.4, CROWN_RADIUS = 23.5;

    public static String title(int kind) {
        return TITLES.get(Math.floorMod(kind, KINDS));
    }

    public static boolean devilSlayer(String schoolId) {
        return schoolId != null && schoolId.endsWith("_devil_slayer");
    }

    public static double health(int kind, int players) {
        return HEALTH[kind] * (1 + PARTY_HEALTH * Math.max(0, players - 1));
    }

    public static boolean enraged(double health, double max) {
        return health <= max * ENRAGE_AT;
    }

    // ---- attacks ----

    /** The shapes a Curse can take on the ground. */
    public enum Shape { CIRCLE, RING, LINE, SECTORS }

    /**
     * One Curse: its description, shape, warning ticks, share of the target's maximum health, and size: radius for a
     * circle; inner and outer radius for a ring; length and half-width for a line; for sectors, how many of eight.
     * {@code count} is how many marks (circles per target, lines fanned round the aim).
     */
    public record Curse(String name, Shape shape, int windup, double share, double a, double b, int count) {}

    private static final List<List<Curse>> CURSES = List.of(
            List.of(new Curse("detonation marks", Shape.CIRCLE, 30, .2, 2.2, 0, 3),
                    new Curse("a body blast", Shape.CIRCLE, 26, .3, 4.5, 0, 0),
                    new Curse("a chain of blasts", Shape.LINE, 28, .22, 12, 1.4, 1)),
            List.of(new Curse("forked lightning", Shape.LINE, 24, .2, 13, 1.1, 3),
                    new Curse("a storm wall", Shape.RING, 30, .25, 3.5, 7, 0),
                    new Curse("thunderheads", Shape.CIRCLE, 26, .2, 1.8, 0, 4)),
            List.of(new Curse("a diving strike", Shape.CIRCLE, 26, .28, 2.8, 0, 1),
                    new Curse("a blade-feather fan", Shape.SECTORS, 26, .22, 0, 0, 3),
                    new Curse("a downdraft", Shape.RING, 28, .2, 2, 6.5, 0)),
            List.of(new Curse("a soul-drinking ring", Shape.RING, 30, .22, 3, 7.5, 0),
                    new Curse("the maw", Shape.CIRCLE, 28, .3, 3.5, 0, 0),
                    new Curse("hungering shades", Shape.CIRCLE, 26, .18, 1.8, 0, 2)),
            List.of(new Curse("sweeping arms", Shape.SECTORS, 26, .24, 0, 0, 3),
                    new Curse("crossing blades", Shape.LINE, 24, .22, 13, 1.2, 2),
                    new Curse("grasping arms", Shape.SECTORS, 30, .24, 0, 0, 5)),
            List.of(new Curse("the King's sentence", Shape.LINE, 26, .22, 26, 1.6, 4),
                    new Curse("a ring of judgement", Shape.RING, 30, .26, 5, 12, 0),
                    new Curse("falling curses", Shape.CIRCLE, 28, .2, 2.6, 0, 3),
                    new Curse("the crushing sky", Shape.SECTORS, 32, .28, 0, 0, 5)),
            List.of(new Curse("ice lances", Shape.LINE, 26, .2, 13, 1.1, 3),
                    new Curse("a frozen ring", Shape.RING, 30, .24, 2.5, 7, 0),
                    new Curse("hailstones", Shape.CIRCLE, 24, .18, 1.7, 0, 4)),
            List.of(new Curse("bursting thorns", Shape.CIRCLE, 28, .22, 2.4, 0, 3),
                    new Curse("a briar wall", Shape.RING, 30, .24, 3, 6.5, 0),
                    new Curse("lashing vines", Shape.SECTORS, 26, .22, 0, 0, 3)),
            List.of(new Curse("plague clouds", Shape.CIRCLE, 30, .2, 3.2, 0, 2),
                    new Curse("a blighted pool", Shape.CIRCLE, 32, .26, 4.2, 0, 0),
                    new Curse("spat bile", Shape.LINE, 24, .2, 12, 1.2, 2)),
            List.of(new Curse("grasping dead", Shape.CIRCLE, 26, .2, 2, 0, 3),
                    new Curse("a ring of graves", Shape.RING, 30, .24, 3.5, 7.5, 0),
                    new Curse("the reaping", Shape.SECTORS, 30, .26, 0, 0, 4),
                    new Curse("bone spears", Shape.LINE, 24, .2, 13, 1, 4)));

    public static List<Curse> curses(int kind) {
        return CURSES.get(kind);
    }

    /** Pause between Curses, in ticks. The King is quicker. */
    public static int gap(int kind, boolean enraged) {
        int base = kind == KING ? 30 : 38;
        return (int) Math.round(base * (enraged ? ENRAGED_GAP : 1));
    }

    public static int windup(Curse c, boolean enraged) {
        return (int) Math.round(c.windup() * (enraged ? ENRAGED_WINDUP : 1));
    }

    /** Damage of a Curse to a target with this maximum health. Never below 2 (a heart). */
    public static float damage(Curse c, double targetMaxHealth) {
        return (float) Math.max(2, c.share() * targetMaxHealth);
    }

    // ---- geometry (all in the horizontal plane, relative to the mark's centre) ----

    public static boolean inCircle(double dx, double dz, double r) {
        return dx * dx + dz * dz <= r * r;
    }

    public static boolean inRing(double dx, double dz, double inner, double outer) {
        double d = dx * dx + dz * dz;
        return d >= inner * inner && d <= outer * outer;
    }

    /** Inside a line from the origin along angle {@code yawRad} (0 = +x), {@code length} long, {@code half} wide each side. */
    public static boolean inLine(double dx, double dz, double yawRad, double length, double half) {
        double ux = Math.cos(yawRad), uz = Math.sin(yawRad);
        double along = dx * ux + dz * uz, across = -dx * uz + dz * ux;
        return along >= -half && along <= length && Math.abs(across) <= half;
    }

    /** Which of eight sectors (0 = centred on +x, counting toward +z) a point lies in. */
    public static int sector(double dx, double dz) {
        double a = Math.atan2(dz, dx);
        return Math.floorMod((int) Math.round(a / (Math.PI / 4)), 8);
    }

    /** {@code count} distinct sectors of eight, as a bit mask, from a seed; never all eight. */
    public static int sectors(long seed, int count) {
        count = Math.clamp(count, 1, 7);
        var rng = new java.util.SplittableRandom(seed);
        int mask = 0;
        while (Integer.bitCount(mask) < count) mask |= 1 << rng.nextInt(8);
        return mask;
    }

    // ---- seals ----

    /** A bit per kind beaten: bits 0 to 4 and 6 to 9 for the keepers, bit 5 for the King. */
    public static boolean hasSeal(int seals, int kind) {
        return (seals & 1 << kind) != 0;
    }

    public static boolean kingAwaits(int seals) {
        return (seals & 0b11111) == 0b11111;
    }

    public static long reward(int kind, boolean first) {
        if (kind == KING) return first ? KING_FIRST_XP : KING_REPEAT_XP;
        return first ? FIRST_XP : REPEAT_XP;
    }

    /** The seals in gate order (1 to 9), then the King. */
    public static String sealsLine(int seals) {
        StringBuilder b = new StringBuilder();
        for (int g = 1; g <= GATES + 1; g++) {
            int k = g <= GATES ? keeperOf(g) : KING;
            if (b.length() > 0) b.append("  ");
            b.append(hasSeal(seals, k) ? "■ " : "□ ").append(title(k));
        }
        return b.toString();
    }

    /** Is a point inside a gate chamber's floor (feet within {@link #CHAMBER_HALF} of its centre, same storey)? */
    public static boolean inChamber(double dx, double dy, double dz) {
        return Math.abs(dx) <= CHAMBER_HALF && Math.abs(dz) <= CHAMBER_HALF && dy > -1.5 && dy < 9;
    }

    public static boolean onCrown(double dx, double dy, double dz) {
        return dx * dx + dz * dz <= CROWN_RADIUS * CROWN_RADIUS && dy > -1.5 && dy < 12;
    }
}
