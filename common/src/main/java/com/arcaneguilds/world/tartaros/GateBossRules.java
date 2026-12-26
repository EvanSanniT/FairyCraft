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
 *   <li>They are raid bosses: health is set for a party of {@link #PARTY} near their strongest, and grows with each
 *       player past that ({@link #health}). A smaller party meets the same demon.</li>
 *   <li>Every few Curses a demon calls its {@link Signature}: a long warning, then nearly a whole life's worth of
 *       damage to whoever isn't on the safe ground.</li>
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
    /** Health for a party of {@link #PARTY}, rising along the climb (ClimbRules.STAGES), the King far ahead. */
    private static final double[] HEALTH = {14_000, 15_000, 16_000, 17_000, 18_000, 55_000, 19_000, 20_000, 22_000, 24_000};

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
    /** The party the Cube is built for; each player past it adds {@link #PARTY_HEALTH} of base health. */
    public static final int PARTY = 4;
    public static final double PARTY_HEALTH = 0.25;
    /** Seconds a demon means to last at least: damage faster than that counts for less and less, so nobody melts one. */
    public static final double KEEPER_LASTS = 35, KING_LASTS = 80;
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
        return HEALTH[kind] * (1 + PARTY_HEALTH * Math.max(0, players - PARTY));
    }

    public static double lasts(int kind) {
        return kind == KING ? KING_LASTS : KEEPER_LASTS;
    }

    public static boolean enraged(double health, double max) {
        return health <= max * ENRAGE_AT;
    }

    // ---- attacks ----

    /** The shapes a Curse can take on the ground. HAVENS is the reverse of the rest: its marks are the only safe
     *  ground, and everything else on the arena is hit (Memento Mori). */
    public enum Shape { CIRCLE, RING, LINE, SECTORS, HAVENS }

    /**
     * One Curse: its description, shape, warning ticks, share of the target's maximum health, and size: radius for a
     * circle; inner and outer radius for a ring; length and half-width for a line; for sectors, how many of eight.
     * {@code count} is how many marks (circles per target, lines fanned round the aim).
     */
    public record Curse(String name, Shape shape, int windup, double share, double a, double b, int count) {}

    private static final List<List<Curse>> CURSES = List.of(
            List.of(new Curse("detonation marks", Shape.CIRCLE, 30, .30, 2.2, 0, 3),
                    new Curse("a body blast", Shape.CIRCLE, 26, .45, 4.5, 0, 0),
                    new Curse("a chain of blasts", Shape.LINE, 28, .33, 12, 1.4, 1)),
            List.of(new Curse("forked lightning", Shape.LINE, 24, .30, 13, 1.1, 3),
                    new Curse("a storm wall", Shape.RING, 30, .38, 3.5, 7, 0),
                    new Curse("thunderheads", Shape.CIRCLE, 26, .30, 1.8, 0, 4)),
            List.of(new Curse("a diving strike", Shape.CIRCLE, 26, .42, 2.8, 0, 1),
                    new Curse("a blade-feather fan", Shape.SECTORS, 26, .33, 0, 0, 3),
                    new Curse("a downdraft", Shape.RING, 28, .30, 2, 6.5, 0)),
            List.of(new Curse("a soul-drinking ring", Shape.RING, 30, .33, 3, 7.5, 0),
                    new Curse("the maw", Shape.CIRCLE, 28, .45, 3.5, 0, 0),
                    new Curse("hungering shades", Shape.CIRCLE, 26, .27, 1.8, 0, 2)),
            List.of(new Curse("sweeping arms", Shape.SECTORS, 26, .36, 0, 0, 3),
                    new Curse("crossing blades", Shape.LINE, 24, .33, 13, 1.2, 2),
                    new Curse("grasping arms", Shape.SECTORS, 30, .36, 0, 0, 5)),
            List.of(new Curse("the King's sentence", Shape.LINE, 26, .33, 26, 1.6, 4),
                    new Curse("a ring of judgement", Shape.RING, 30, .39, 5, 12, 0),
                    new Curse("falling curses", Shape.CIRCLE, 28, .30, 2.6, 0, 3),
                    new Curse("the crushing sky", Shape.SECTORS, 32, .42, 0, 0, 5)),
            List.of(new Curse("ice lances", Shape.LINE, 26, .30, 13, 1.1, 3),
                    new Curse("a frozen ring", Shape.RING, 30, .36, 2.5, 7, 0),
                    new Curse("hailstones", Shape.CIRCLE, 24, .27, 1.7, 0, 4)),
            List.of(new Curse("bursting thorns", Shape.CIRCLE, 28, .33, 2.4, 0, 3),
                    new Curse("a briar wall", Shape.RING, 30, .36, 3, 6.5, 0),
                    new Curse("lashing vines", Shape.SECTORS, 26, .33, 0, 0, 3)),
            List.of(new Curse("plague clouds", Shape.CIRCLE, 30, .30, 3.2, 0, 2),
                    new Curse("a blighted pool", Shape.CIRCLE, 32, .39, 4.2, 0, 0),
                    new Curse("spat bile", Shape.LINE, 24, .30, 12, 1.2, 2)),
            List.of(new Curse("grasping dead", Shape.CIRCLE, 26, .30, 2, 0, 3),
                    new Curse("a ring of graves", Shape.RING, 30, .36, 3.5, 7.5, 0),
                    new Curse("the reaping", Shape.SECTORS, 30, .39, 0, 0, 4),
                    new Curse("bone spears", Shape.LINE, 24, .30, 13, 1, 4)));

    public static List<Curse> curses(int kind) {
        return CURSES.get(kind);
    }

    /** Pause between Curses, in ticks. The King is quicker. */
    public static int gap(int kind, boolean enraged) {
        int base = kind == KING ? 30 : 38;
        return (int) Math.round(base * (enraged ? ENRAGED_GAP : 1));
    }

    public static int windup(Curse c, boolean enraged) {
        if (finale(c)) return c.windup();                 // the finale's warnings never shorten: they are the test
        return (int) Math.round(c.windup() * (enraged ? ENRAGED_WINDUP : 1));
    }

    /** How many circles a Curse marks: at least one under every player, so in a party nobody can stand still. */
    public static int circles(Curse c, int players) {
        return Math.clamp(Math.max(c.count(), players), 1, MOST_CIRCLES);
    }

    public static final int MOST_CIRCLES = 10;

    /** Damage of a Curse to a target with this maximum health. Never below 2 (a heart). */
    public static float damage(Curse c, double targetMaxHealth) {
        return (float) Math.max(2, c.share() * targetMaxHealth);
    }

    // ---- signature attacks ----

    /** An outer edge that takes in the whole arena. */
    public static final double EVERYWHERE = 99;

    /**
     * A demon's great attack: one long warning, then its beats land one after another round the arena's middle. A second
     * SECTORS beat strikes what the first spared; a second LINE beat is turned by half a corner. {@code hint} tells the
     * party where to stand.
     */
    public record Signature(String name, String hint, List<Curse> beats) {}

    /** What a first beat takes, and what the ones that follow it take. */
    private static final double GREAT = 1.15, AFTER = .75;

    private static Curse beat(String name, Shape shape, int windup, double share, double a, double b, int count) {
        return new Curse(name, shape, windup, share, a, b, count);
    }

    private static final List<Signature> SIGNATURES = List.of(
            new Signature("the great detonation", "Get into the light!", List.of(
                    beat("the great detonation", Shape.HAVENS, 80, GREAT, 2.2, 0, 2))),
            new Signature("the eye of the storm", "Stand close to the demon, then run out!", List.of(
                    beat("the eye of the storm", Shape.RING, 70, GREAT, 3.4, EVERYWHERE, 0),
                    beat("the eye closes", Shape.CIRCLE, 28, AFTER, 4.2, 0, 0))),
            new Signature("the great dive", "Run to the edge, then back to the middle!", List.of(
                    beat("the great dive", Shape.CIRCLE, 64, GREAT, 5.4, 0, 0),
                    beat("the backwash", Shape.RING, 30, AFTER, 3.8, EVERYWHERE, 0))),
            new Signature("a feast of souls", "Find the gap in the red!", List.of(
                    beat("a feast of souls", Shape.SECTORS, 70, GREAT, 0, 0, 6))),
            new Signature("a hundred arms", "Find a gap, then cross into the ground just struck!", List.of(
                    beat("a hundred arms", Shape.SECTORS, 66, GREAT, 0, 0, 4),
                    beat("a hundred more", Shape.SECTORS, 30, AFTER, 0, 0, 4))),
            new Signature("the King's judgement", "In close, then away, then find the gap!", List.of(
                    beat("the King's judgement", Shape.RING, 80, GREAT, 5, EVERYWHERE, 0),
                    beat("the second judgement", Shape.CIRCLE, 36, AFTER, 7.5, 0, 0),
                    beat("the last judgement", Shape.SECTORS, 44, AFTER, 0, 0, 4))),
            new Signature("the deep freeze", "Get into the light!", List.of(
                    beat("the deep freeze", Shape.HAVENS, 80, GREAT, 2.2, 0, 2))),
            new Signature("a strangling garden", "Stand between the vines, then step across!", List.of(
                    beat("a strangling garden", Shape.LINE, 66, GREAT, EVERYWHERE, 1.8, 4),
                    beat("the garden turns", Shape.LINE, 30, AFTER, EVERYWHERE, 1.8, 4))),
            new Signature("a black miasma", "Get into the light, then find it again!", List.of(
                    beat("a black miasma", Shape.HAVENS, 80, GREAT, 2.2, 0, 2),
                    beat("the miasma turns", Shape.HAVENS, 56, AFTER, 2.2, 0, 2))),
            new Signature("the open grave", "In close, then out, then in again!", List.of(
                    beat("the open grave", Shape.RING, 70, GREAT, 3.4, EVERYWHERE, 0),
                    beat("the grave gives", Shape.CIRCLE, 28, AFTER, 4.2, 0, 0),
                    beat("the grave takes", Shape.RING, 32, AFTER, 3.4, EVERYWHERE, 0))));

    public static Signature signature(int kind) {
        return SIGNATURES.get(kind);
    }

    /** Curses between signatures, and before the first. */
    public static final int SIGNATURE_EVERY = 5, SIGNATURE_EVERY_ENRAGED = 4, FIRST_SIGNATURE = 3;

    /** Whether the next attack is the signature: {@code since} Curses since the last, {@code cast} signatures so far. */
    public static boolean signatureDue(int since, int cast, boolean enraged) {
        return since >= (cast == 0 ? FIRST_SIGNATURE : enraged ? SIGNATURE_EVERY_ENRAGED : SIGNATURE_EVERY);
    }

    /** A signature's sectors: half of them means every other one, so safe ground is never far, even from the Crown's rim. */
    public static int signatureSectors(long seed, int count) {
        return count == 4 ? (seed & 1) == 0 ? 0b01010101 : 0b10101010 : sectors(seed, count);
    }

    /** Safe circles in a signature: its own count, and one more for every three players past the first. */
    public static int signatureHavens(Curse c, int players) {
        return c.count() + Math.max(0, players - 1) / 3;
    }

    /** A signature's safe circles stand this far from the middle of a chamber or hall arena. */
    public static final double CHAMBER_HAVEN_NEAR = 3, CHAMBER_HAVEN_FAR = 4.4;

    // ---- what a Curse does to a strong mage (Power.scaleIncoming) ----

    /**
     * Curses are not halved as other monsters' blows are, and Defense, armour and a tank's calling together take off at
     * most {@link #CURSE_MITIGATION}, so they hurt a maxed mage as they hurt anyone. One Curse alone never takes more
     * than {@link #CURSE_MOST} of a full life: a mage in full health always gets a second chance.
     */
    public static final double CURSE_MITIGATION = .3, CURSE_MOST = .9;

    public static float curseLands(float raw, float softened, float maxHealth) {
        return Math.min(Math.max(softened, raw * (float) (1 - CURSE_MITIGATION)), maxHealth * (float) CURSE_MOST);
    }

    // ---- T1.6, the finale on the Crown ----
    //
    // The King fights in three phases by health. Below ALEGRIA_AT the Cube wakes as a living thing (Alegria): marked
    // players who fail to step out are swallowed by walls of flesh that rise round them, held there and drained until
    // an ally pulls them out (crouching beside them) or the walls let go. Below MEMENTO_AT it adds Memento Mori: a
    // long warning, then everything on the Crown is unmade except a few circles of light. Each phase opens with its
    // curse at once; after that one of them replaces every SPECIAL_EVERY-th Curse. (The Spirit King's pact, S1.6, will
    // free trapped players: GateDemon.free is its hook.)

    public static final double ALEGRIA_AT = 2 / 3.0, MEMENTO_AT = 1 / 3.0;
    /** Alegria: a circle under each chosen player; whoever is still in it when it lands is trapped. */
    public static final Curse ALEGRIA = new Curse("Alegria", Shape.CIRCLE, 40, .15, 2.4, 0, 0);
    /** Memento Mori: {@code count} havens of radius {@code a}; the rest of the Crown takes {@code share}. */
    public static final Curse MEMENTO_MORI = new Curse("Memento Mori", Shape.HAVENS, 90, 1.15, 3.2, 0, 3);
    public static final int SPECIAL_EVERY = 4;
    /** How long the walls hold someone; how long an ally must crouch beside them to pull them free; ticks between drains. */
    public static final int TRAP_TICKS = 200, FREE_TICKS = 40, DRAIN_EVERY = 20;
    /** Share of maximum health each drain takes; how near an ally must crouch. */
    public static final double DRAIN_SHARE = .04, FREE_REACH = 2.5;
    /** Havens stand between these distances from the Crown's centre. */
    public static final double HAVEN_NEAR = 8, HAVEN_FAR = 15;

    public static boolean finale(Curse c) {
        return c == ALEGRIA || c == MEMENTO_MORI;
    }

    /** 0 the opening, 1 after Alegria wakes, 2 after Memento Mori joins. */
    public static int phase(double health, double max) {
        return health <= max * MEMENTO_AT ? 2 : health <= max * ALEGRIA_AT ? 1 : 0;
    }

    /**
     * The finale Curse the King casts next instead of its usual one, or null. {@code opened} is the highest phase
     * already announced; {@code since} is how many Curses it has cast since its last finale Curse; {@code specials}
     * how many finale Curses so far (they alternate once both are open).
     */
    public static Curse special(int phase, int opened, int since, int specials) {
        if (phase > opened) return phase == 2 ? MEMENTO_MORI : ALEGRIA;
        if (phase == 0 || since < SPECIAL_EVERY - 1) return null;
        return phase == 2 && specials % 2 == 1 ? MEMENTO_MORI : ALEGRIA;
    }

    /** How many players Alegria reaches for: everyone alone, otherwise half (rounded down) so someone stays free. */
    public static int trapCount(int players) {
        return players <= 1 ? 1 : players / 2;
    }

    /** How many havens Memento Mori leaves: three, and one more for every four players past the fourth. */
    public static int havens(int players) {
        return MEMENTO_MORI.count() + Math.max(0, players - 1) / 4;
    }

    /** Haven centres as {x, z} offsets from the Crown's centre: spread evenly round it at varied distance. */
    public static double[][] havenSpots(long seed, int count) {
        return havenSpots(seed, count, HAVEN_NEAR, HAVEN_FAR);
    }

    public static double[][] havenSpots(long seed, int count, double near, double far) {
        var rng = new java.util.SplittableRandom(seed);
        double turn = rng.nextDouble() * Math.PI * 2;
        double[][] out = new double[count][];
        for (int i = 0; i < count; i++) {
            double a = turn + i * Math.PI * 2 / count + (rng.nextDouble() - .5) * .5;
            double r = near + rng.nextDouble() * (far - near);
            out[i] = new double[]{Math.cos(a) * r, Math.sin(a) * r};
        }
        return out;
    }

    /** Damage of one drain while trapped. Never below 1 (half a heart). */
    public static float drain(double targetMaxHealth) {
        return (float) Math.max(1, DRAIN_SHARE * targetMaxHealth);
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
