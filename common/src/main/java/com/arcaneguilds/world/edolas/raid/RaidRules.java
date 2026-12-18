package com.arcaneguilds.world.edolas.raid;

/**
 * E4.2: the numbers behind the Dorma Anim raid. Pure, so JUnit can check them.
 * <ul>
 *   <li><b>Who can hurt it:</b> only slayer damage (a Dragon Slayer's hits, E1.3). Everyone else has a job: clear
 *   the Royal adds, man the hangar's turrets (their shots break its lacrima shield, which even slayers can't get
 *   through), and keep the Sky Skiffs fuelled with the shards that lacrima nodes give.</li>
 *   <li><b>Phases:</b> the palace hangar until half health, then {@link Phase#BLACK_SKY}: it climbs above the
 *   hangar, the sky goes dark, and every so often it drains a charge from every lacrima item of everyone in the
 *   arena. Lacrima nodes (entities, never terrain) float around it; break one to recharge your held item.</li>
 *   <li><b>Lockout:</b> rewards once a week a player (the raid can be joined again, for nothing).</li>
 * </ul>
 */
public final class RaidRules {
    private RaidRules() {}

    public enum Phase {
        HANGAR, BLACK_SKY;

        public static Phase of(float health, float max) {
            return max > 0 && health / max <= BLACK_SKY_AT ? BLACK_SKY : HANGAR;
        }
    }

    /** Players the raid is made for, and below which it won't start unless staff force it. */
    public static final int MIN_PLAYERS = 10, MAX_PLAYERS = 20;
    /** Health for {@link #MIN_PLAYERS} players; each player beyond adds {@link #PER_PLAYER} of it. */
    public static final int HEALTH = 1500;
    public static final double PER_PLAYER = 0.08;
    /** Share of health at which the Black Sky begins. */
    public static final float BLACK_SKY_AT = 0.5f;
    /** Blocks around the hangar anchor that count as the arena (for rewards, the drain and the dark). */
    public static final int ARENA = 72;
    /** How high above the hangar it hovers in the Black Sky. */
    public static final int SKY_HEIGHT = 30;

    public static double health(int players) {
        int n = Math.clamp(players, MIN_PLAYERS, MAX_PLAYERS);
        return HEALTH * (1 + PER_PLAYER * (n - MIN_PLAYERS));
    }

    // ---- the shield ----

    /** Ticks between shields, and the turret hits that break one. */
    public static final int SHIELD_EVERY = 20 * 25, SHIELD_HITS = 6;

    /** Turret hits needed to break the shield for {@code players} raiders (one more for every five past ten). */
    public static int shieldHits(int players) {
        return SHIELD_HITS + Math.max(0, Math.clamp(players, MIN_PLAYERS, MAX_PLAYERS) - MIN_PLAYERS) / 5;
    }

    // ---- turrets ----

    /** Ticks between two shots of a manned turret, its range, and the damage a shot does to an add. */
    public static final int TURRET_COOLDOWN = 20;
    public static final double TURRET_RANGE = 64;
    public static final int TURRET_ADD_DAMAGE = 8;
    public static final int TURRETS = 4;

    // ---- its attacks ----

    /** Ticks between two attacks, per phase. */
    public static int period(Phase phase) {
        return phase == Phase.HANGAR ? 70 : 55;
    }

    /** Stomp: radius and damage. Cannon: length, half-width, damage. */
    public static final double STOMP_RADIUS = 8, CANNON_LENGTH = 48, CANNON_HALF_WIDTH = 1.4;
    public static final int STOMP_DAMAGE = 8, CANNON_DAMAGE = 10;
    /** Royal soldiers it calls in every few attacks in the hangar, at most this many at once. */
    public static final int ADDS = 3, ADDS_EVERY = 4, MAX_ADDS = 9;

    /** True when (px, py, pz) is within the cannon beam fired from (ax, ay, az) along the unit (dx, dy, dz). */
    public static boolean inBeam(double ax, double ay, double az, double dx, double dy, double dz, double px, double py, double pz) {
        double rx = px - ax, ry = py - ay, rz = pz - az;
        double along = rx * dx + ry * dy + rz * dz;
        if (along < 0 || along > CANNON_LENGTH) return false;
        double cx = rx - along * dx, cy = ry - along * dy, cz = rz - along * dz;
        return cx * cx + cy * cy + cz * cz <= CANNON_HALF_WIDTH * CANNON_HALF_WIDTH;
    }

    // ---- the Black Sky ----

    /** Ticks between drains, and the charges each drain takes from every lacrima item a raider carries. */
    public static final int DRAIN_EVERY = 20 * 8, DRAIN = 2;
    /** Lacrima nodes kept around it, the hits that break one, what it restores and the shards it drops (skiff fuel). */
    public static final int NODES = 6, NODE_HITS = 3, NODE_CHARGES = 8, NODE_SHARDS = 2;
    /** Ticks before a broken node is replaced. */
    public static final int NODE_RESPAWN = 20 * 10;

    public static int drained(int charges) {
        return Math.max(0, charges - DRAIN);
    }

    public static int recharged(int charges, int max) {
        return Math.min(max, charges + NODE_CHARGES);
    }

    // ---- the lockout ----

    public static final long WEEK_MS = 7L * 24 * 60 * 60 * 1000;
    /** Weeks start on Monday 00:00 UTC (the epoch was a Thursday). */
    private static final long MONDAY_OFFSET_MS = 4L * 24 * 60 * 60 * 1000;

    public static long week(long epochMillis) {
        return Math.floorDiv(epochMillis - MONDAY_OFFSET_MS, WEEK_MS);
    }

    /** Whether a player who last claimed in week {@code claimed} (-1 if never) is still locked out in {@code now}. */
    public static boolean lockedOut(long claimed, long now) {
        return claimed >= 0 && claimed >= now;
    }

    public static final String TITLE = "Kingslayer";
}
