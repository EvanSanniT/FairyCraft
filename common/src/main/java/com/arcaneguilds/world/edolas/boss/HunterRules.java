package com.arcaneguilds.world.edolas.boss;

import com.arcaneguilds.world.edolas.arms.ArmRules.Form;

/**
 * E4.1: the numbers behind the Fairy Hunter, the roaming boss on a Legion. Pure, so JUnit can check them.
 * <ul>
 *   <li><b>Where:</b> it patrols the sky band around Extalia while a player is near, and flies out to anyone at
 *   {@link #ANSWERS_STARS} or more Wanted stars anywhere in Edolas.</li>
 *   <li><b>How it fights:</b> it circles its quarry on its Legion and swoops in for a spear thrust every
 *   {@link #SWOOP_EVERY} ticks. Kill the Legion and it fights on foot.</li>
 *   <li><b>Spear forms, one per health third:</b> fire and ice in turn (breath cones), then anti-magic (X-Balls stop
 *   working within {@link #ANTI_MAGIC_RADIUS}), then the ultimate form (blade-wall thrusts).</li>
 * </ul>
 */
public final class HunterRules {
    private HunterRules() {}

    /** Wanted stars that bring the Fairy Hunter out to a player wherever they are in Edolas. */
    public static final int ANSWERS_STARS = 4;
    /** Blocks above Extalia's centre that its patrol keeps to, how far out it ranges, and how near wakes it. */
    public static final int PATROL_HEIGHT = 24, PATROL_RADIUS = 160, PATROL_WAKE = 96;
    /** How far below the patrol height a player still counts as in the sky band. */
    public static final int BAND_BELOW = 60;
    /** Called out by stars, it arrives this far from its quarry, this high above them. */
    public static final int ARRIVE_DISTANCE = 40, ARRIVE_HEIGHT = 20;
    /** With nobody this near for {@link BossRules#GIVE_UP_TICKS}, it flies home (no defeat, no cooldown). */
    public static final int WATCH = 96;

    // ---- flight ----

    public static final double CIRCLE_RADIUS = 9, CIRCLE_HEIGHT = 6, CIRCLE_TURN = 0.035;
    public static final double CRUISE = 0.55, SWOOP_SPEED = 0.95;
    public static final int SWOOP_EVERY = 140, SWOOP_TICKS = 45;
    /** The Legion it rides: health, and the tag that keeps it from being tamed mid-fight. */
    public static final int MOUNT_HEALTH = 80;
    public static final String MOUNT_TAG = "arcaneguilds.hunter_mount";

    /** Whether the hunter is diving at its quarry {@code t} ticks into a chase (the end of each cycle). */
    public static boolean swooping(int t) {
        return t > 0 && t % SWOOP_EVERY >= SWOOP_EVERY - SWOOP_TICKS;
    }

    // ---- the spear ----

    /** Spear reach, and ticks between two thrusts. */
    public static final double REACH = 4.0;
    public static final int THRUST_COOLDOWN = 20;

    /** The form for a phase; in the first phase it switches between fire and ice each use. */
    public static Form form(int phase, int uses) {
        return switch (Math.clamp(phase, 0, 2)) {
            case 0 -> uses % 2 == 0 ? Form.FIRE : Form.ICE;
            case 1 -> Form.ANTI_MAGIC;
            default -> Form.ULTIMATE;
        };
    }

    /** Breath: range, half-angle (degrees), damage, and ticks of burning / Slowness. */
    public static final double BREATH_RANGE = 12, BREATH_HALF_ANGLE = 35;
    public static final int FIRE_DAMAGE = 6, FIRE_SECONDS = 5, ICE_DAMAGE = 4, ICE_SLOW_TICKS = 80;
    /** Anti-magic: the thrust's damage, and the range in which X-Balls stop working. */
    public static final int ANTI_MAGIC_DAMAGE = 7;
    public static final double ANTI_MAGIC_RADIUS = 20;
    /** Ultimate: blade walls per thrust and the thrust's own damage. */
    public static final int ULTIMATE_WALLS = 3, ULTIMATE_DAMAGE = 10;

    /** Whether an X-Ball fails at squared distance {@code d2} from a hunter in {@code phase}. */
    public static boolean suppresses(int phase, double d2) {
        return form(phase, 0) == Form.ANTI_MAGIC && d2 <= ANTI_MAGIC_RADIUS * ANTI_MAGIC_RADIUS;
    }

    /** True when the offset (dx, dy, dz) is within {@code range} and {@code halfAngle} degrees of the unit look (lx, ly, lz). */
    public static boolean inCone(double dx, double dy, double dz, double lx, double ly, double lz, double range, double halfAngle) {
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d > range) return false;
        if (d < 1e-6) return true;
        double cos = (dx * lx + dy * ly + dz * lz) / d;
        return cos >= Math.cos(Math.toRadians(halfAngle));
    }
}
