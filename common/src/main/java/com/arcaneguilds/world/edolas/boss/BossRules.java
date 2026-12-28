package com.arcaneguilds.world.edolas.boss;

import com.arcaneguilds.world.edolas.arms.ArmRules.Kind;
import org.jetbrains.annotations.Nullable;

/**
 * E3.7: the numbers behind the first four bosses, the Royal Army's captains. Pure, so JUnit can check them.
 * <ul>
 *   <li>Each boss waits at an arena anchor and wakes when a player comes near. Its health grows with the players
 *   around it when it wakes, so three players with E2 gear can beat it but a crowd doesn't trivialise it.</li>
 *   <li>Health thirds are its phases; each phase runs its mechanic more often (and the Panther Captain's reach
 *   grows).</li>
 *   <li>Every player who dealt at least {@link #SHARE} of its health gets the drop. Mechanics hit players and mobs,
 *   never blocks.</li>
 * </ul>
 */
public final class BossRules {
    private BossRules() {}

    public enum Arena {
        CITY_STREETS("the Royal City's streets"),
        E_LAND("E-Land"),
        PALACE("the Royal palace"),
        LACRIMA_ISLE("the Lacrima Isle"),
        /** E4.1: no arena; the Fairy Hunter patrols the sky around Extalia and answers the most Wanted. */
        SKY_BAND("the sky band around Extalia");

        public final String where;

        Arena(String where) {
            this.where = where;
        }
    }

    public enum Boss {
        ROSE_CAPTAIN("rose_captain", "Thorn Captain", Arena.CITY_STREETS, 260, 8, 8, Kind.ROSE_SWORD),
        CONDUCTOR("conductor", "The Conductor", Arena.E_LAND, 240, 7, 6, Kind.CONDUCTORS_BATON),
        CHIEF_OF_STAFF("chief_of_staff", "Lord Steward", Arena.PALACE, 220, 6, 10, null),
        PANTHER_CAPTAIN("panther_captain", "Ironclaw Captain", Arena.LACRIMA_ISLE, 320, 10, 12, Kind.SHIFTING_GREATSWORD),
        /** E4.1: the roaming boss, on a Legion. */
        FAIRY_HUNTER("fairy_hunter_boss", "The Crimson Huntress", Arena.SKY_BAND, 360, 9, 12, Kind.TEN_FORM_SPEAR);

        public final String id, title;
        public final Arena arena;
        public final int health, attack, armour;
        /** The legendary it gives, or null for the Chief of Staff (a Tier III engine blueprint instead). */
        public final @Nullable Kind drop;

        Boss(String id, String title, Arena arena, int health, int attack, int armour, @Nullable Kind drop) {
            this.id = id;
            this.title = title;
            this.arena = arena;
            this.health = health;
            this.attack = attack;
            this.armour = armour;
            this.drop = drop;
        }

        public static @Nullable Boss byId(String id) {
            for (Boss b : values()) if (b.id.equals(id)) return b;
            return null;
        }
    }

    /** Ticks after a defeat before the boss can wake again at its arena. */
    public static final int RESPAWN_TICKS = 20 * 60 * 30;
    /** A player this close to an anchor wakes its boss. */
    public static final int WAKE = 32;
    /** The boss walks back when it strays this far from its anchor, and is put back at twice this. */
    public static final int LEASH = 32;
    /** With nobody within {@link #LEASH} + 16 for this long, the boss goes back to waiting (no defeat). */
    public static final int GIVE_UP_TICKS = 20 * 30;
    /** Share of the boss's health a player must deal to earn the drop. */
    public static final float SHARE = 0.05f;
    /** Extra health per player beyond the first, and the most players counted. */
    public static final double PER_PLAYER = 0.6;
    public static final int MAX_PLAYERS = 8;

    public static double health(Boss b, int players) {
        int n = Math.clamp(players, 1, MAX_PLAYERS);
        return b.health * (1 + PER_PLAYER * (n - 1));
    }

    /** 0 above two thirds of health, 1 above one third, else 2. */
    public static int phase(float health, float max) {
        if (max <= 0) return 0;
        float f = health / max;
        return f > 2 / 3f ? 0 : f > 1 / 3f ? 1 : 2;
    }

    /** Ticks between two uses of the boss's mechanic in a phase. */
    public static int period(Boss b, int phase) {
        int p = Math.clamp(phase, 0, 2);
        return switch (b) {
            case ROSE_CAPTAIN -> new int[]{160, 130, 100}[p];
            case CONDUCTOR -> new int[]{200, 170, 140}[p];
            case CHIEF_OF_STAFF -> new int[]{240, 200, 160}[p];
            case PANTHER_CAPTAIN -> new int[]{160, 130, 100}[p];
            case FAIRY_HUNTER -> new int[]{120, 105, 90}[p];
        };
    }

    public static boolean earned(float dealt, float max) {
        return max > 0 && dealt >= SHARE * max;
    }

    // ---- Rose Captain: "softening" waves ----

    /** Blocks a wave spreads a tick, how far it goes, and how thick its edge is. */
    public static final double WAVE_SPEED = 0.5, WAVE_MAX = 16, WAVE_BAND = 1.25;
    /** Ticks of Slowness II, Weakness and Softened from a wave. */
    public static final int SOFTEN_TICKS = 100;

    public static double waveRadius(int age) {
        return Math.min(WAVE_MAX, age * WAVE_SPEED);
    }

    public static int waveLife() {
        return (int) Math.ceil(WAVE_MAX / WAVE_SPEED) + 1;
    }

    /** A wave catches whoever stands on the ground at its edge; jumping over it dodges. */
    public static boolean waveHits(double distance, double radius, boolean onGround) {
        return onGround && Math.abs(distance - radius) <= WAVE_BAND;
    }

    // ---- The Conductor: runaway carts ----

    public static final int CART_LIFE = 100, CART_DAMAGE = 6;
    public static final double CART_SPEED = 0.55, CART_TURN = 0.15, CART_GRAB = 24;

    public static int carts(int phase) {
        return 2 + Math.clamp(phase, 0, 2);
    }

    // ---- Chief of Staff: countermand ----

    public static final double COUNTERMAND_RADIUS = 18;
    /** Royal soldiers called in each time the Chief of Staff enters a new phase. */
    public static final int REINFORCEMENTS = 2;

    // ---- Panther Captain: growing reach and slices ----

    public static double reach(int phase) {
        return 3 + 1.5 * Math.clamp(phase, 0, 2);
    }

    public static int slices(int phase) {
        return 1 + Math.clamp(phase, 0, 2);
    }

    /** A slice's length, half-width, warning ticks (drawn but harmless), whole life, and damage every few ticks. */
    public static final double SLICE_LENGTH = 14, SLICE_HALF_WIDTH = 0.8;
    public static final int SLICE_WARN = 20, SLICE_LIFE = 80, SLICE_DAMAGE = 5, SLICE_HIT_EVERY = 10;
    /** Degrees between neighbouring slices in a volley. */
    public static final double SLICE_SPREAD = 35;

    /** True when (px, pz) is within the slice from (ax, az) along the unit direction (dx, dz). */
    public static boolean inSlice(double ax, double az, double dx, double dz, double px, double pz) {
        double rx = px - ax, rz = pz - az;
        double along = rx * dx + rz * dz;
        if (along < 0 || along > SLICE_LENGTH) return false;
        double across = Math.abs(rx * dz - rz * dx);
        return across <= SLICE_HALF_WIDTH;
    }
}
