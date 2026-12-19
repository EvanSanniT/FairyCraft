package com.arcaneguilds.world.tartaros;

/**
 * Pure rules for Tartaros (docs/tartaros/PLAN.md, step T1.1), kept free of game classes so they can be unit-tested.
 * Unlike the Spirit World, Tartaros is a place of battle: damage is real and death is real. Only the void is
 * softened: anyone who falls is dragged back to the landing ledge, hurt.
 */
public final class TartarosRules {
    private TartarosRules() {}

    /**
     * The mage level needed to go in without staff help. Any prestige also counts (levels restart at each prestige).
     * Phase 4 step 4.15 puts the Cube behind the Tartaros story chapter (Prestige V, a party of 4) and retunes it.
     */
    public static final int MIN_LEVEL = 40;
    /** Below this height a falling player is caught by the Cube's chains. */
    public static final int RESCUE_Y = 40;
    /** What being caught costs, in health points (half hearts). */
    public static final float RESCUE_COST = 6f;

    public static final String CLOSED = "The Cube is sealed. Staff have closed Tartaros for now.",
            NO_MAGIC = "Only mages can find the Cube. Choose your magic first.",
            ALREADY_THERE = "You are already inside the Cube.",
            NOT_THERE = "You are not in Tartaros.";

    public static String tooWeak(int level) {
        return "The Cube would swallow you whole. Reach mage level " + MIN_LEVEL + " first (you are level " + level
                + "). Bring a party: Tartaros is built for one.";
    }

    /** Why a player can't go in, or null if they may. Staff pass every check but "already there". */
    public static String entryRefusal(boolean staff, boolean hasMagic, int level, boolean open, boolean inside) {
        return entryRefusal(staff, hasMagic, level, 0, open, inside);
    }

    /** As above; a mage who has prestiged at least once may go in at any level (levels restart at each prestige). */
    public static String entryRefusal(boolean staff, boolean hasMagic, int level, int prestige, boolean open,
            boolean inside) {
        if (inside) return ALREADY_THERE;
        if (staff) return null;
        if (!open) return CLOSED;
        if (!hasMagic) return NO_MAGIC;
        if (prestige <= 0 && level < MIN_LEVEL) return tooWeak(level);
        return null;
    }

    /** The Cube's floors, bottom to top (the same list as {@code floors} in tartaros/layout.json). */
    public static final java.util.List<String> FLOOR_NAMES = java.util.List.of("The Gate Hall", "The Rebirth Hall",
            "The Nine Gates", "The Shade's Room", "Throne of the Book", "The Crown");

    /**
     * Which floor a player standing at feet height {@code y} is on, given each floor's walking height (ascending):
     * the highest floor whose walking height they have reached. -1 below the first.
     */
    public static int floorAt(double y, int[] floorY) {
        int at = -1;
        for (int i = 0; i < floorY.length; i++) if (y >= floorY[i] - 0.5) at = i;
        return at;
    }

    /** The subtitle shown on reaching a floor, e.g. "Floor 3 of 6". The Crown is the roof. */
    public static String floorLine(int floor) {
        return floor == FLOOR_NAMES.size() - 1 ? "The roof of the Cube" : "Floor " + (floor + 1) + " of " + (FLOOR_NAMES.size() - 1);
    }

    /** How much a rescue hurts: never enough to kill, always leaves at least one heart. */
    public static float rescueDamage(float health) {
        return Math.max(0f, Math.min(RESCUE_COST, health - 2f));
    }

    // ---- Barrier Particle clouds (T1.3) ----

    /** A cloud is an ellipsoid round its centre: this wide across, this tall. */
    public static final double CLOUD_RADIUS = 4.5, CLOUD_HALF_HEIGHT = 2.5;
    /** How far a cloud wanders from its spot, and how long one lap takes. */
    public static final double CLOUD_DRIFT = 2.5;
    public static final int CLOUD_LAP_TICKS = 1600;
    /** Each half-second pulse inside a cloud burns this share of full Ethernano (about 20 s to empty). */
    public static final float CLOUD_DRAIN = 0.025f, CLOUD_DRAIN_MIN = 2f;
    /** Half-second pulses a Dragon Slayer must crouch in a cloud to breathe it all in (3 seconds). */
    public static final int INHALE_PULSES = 6;
    /** A cleared cloud gathers again after five minutes. */
    public static final int CLOUD_RETURN_TICKS = 6000;
    /** What a slayer pays: Ethernano gone, and a sickness this long (ticks). */
    public static final int SICK_TICKS = 400;
    /** The reward for clearing a cloud, in progression XP. */
    public static final long INHALE_XP = 400;

    public static final String CLOUD_WARNING = "Barrier Particles! Your Ethernano is draining away.";
    public static final String CLOUD_HINT = "A Dragon Slayer could breathe this in. Crouch in the cloud to try.";

    /** Where cloud {@code index} has drifted to at {@code gameTime}: an offset (dx, dz) on a slow circle. */
    public static double[] drift(int index, long gameTime) {
        int lap = CLOUD_LAP_TICKS + index * 137;
        double a = 2 * Math.PI * ((gameTime + index * 211L) % lap) / lap + index;
        return new double[] {CLOUD_DRIFT * Math.cos(a), CLOUD_DRIFT * Math.sin(a)};
    }

    /** Whether a point at (dx, dy, dz) from a cloud's centre is inside it. */
    public static boolean inCloud(double dx, double dy, double dz) {
        return (dx * dx + dz * dz) / (CLOUD_RADIUS * CLOUD_RADIUS) + (dy * dy) / (CLOUD_HALF_HEIGHT * CLOUD_HALF_HEIGHT) <= 1;
    }

    /** Ethernano burned per pulse for a mage with this much at full. */
    public static float cloudDrain(float maxMana) {
        return Math.max(CLOUD_DRAIN_MIN, maxMana * CLOUD_DRAIN);
    }

    /** Any Dragon Slayer, of any element, can breathe in a cloud. God and Devil Slayers can't. */
    public static boolean canInhale(String schoolId) {
        return schoolId != null && schoolId.endsWith("_dragon_slayer");
    }

    /** A Poison Dragon Slayer is at home in poison: the clouds can't sicken them, and inhaling costs no sickness. */
    public static boolean shrugsOffPoison(String schoolId) {
        return schoolId != null && (schoolId.equals("poison_dragon_slayer") || schoolId.endsWith(":poison_dragon_slayer"));
    }

    /** The action-bar line while breathing a cloud in. */
    public static String inhaleLine(int pulses) {
        int done = Math.min(pulses, INHALE_PULSES);
        return "Breathing in the Barrier Particles " + "■".repeat(done) + "□".repeat(INHALE_PULSES - done);
    }
}
