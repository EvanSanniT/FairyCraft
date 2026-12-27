package com.arcaneguilds.world.edolas.journey;

import org.jetbrains.annotations.Nullable;

/**
 * E3.8: the first-visit journey through Edolas, step by step. Pure, so JUnit can check it.
 * <p>Arrive → find the guild hall → get a charged starter weapon from the barkeep → mine lacrima → meet the black
 * market → use an X-Ball → see the Royal City's plaza → get chased → (optional) run the Capital Parkour → tame a
 * Legion → reach Extalia → settle things with your counterpart.
 * <p>The marker always shows the first step not yet done, but a step done early still counts (taming a Legion
 * before seeing the plaza, say). Each pays a few Lacrima Shards; the whole journey pays {@link #FINISH_SHARDS}
 * more. Progress is a bit mask, one bit per step, kept on the player.
 */
public final class JourneyRules {
    private JourneyRules() {}

    public enum Step {
        ARRIVE("Arrive in Edolas", "Step through the Anima Gate.", null, false),
        GUILD_HALL("Find the guild hall", "The guild hides in the Hollow Woods and moves every few hours. Follow the marker.", "hall", false),
        STARTER("Get a starter weapon", "Talk to the Guild Barkeep inside the hall.", "barkeep", false),
        MINE("Mine lacrima", "Lacrima Ore glows in the highlands and under the islands. Mine one.", "louen", false),
        BLACK_MARKET("Meet the black market", "The dealer trades in shards, in the tunnels under Louen.", "black_market", false),
        X_BALL("Use an X-Ball", "Buy an X-Ball from the dealer and use it: your magic answers for a while.", null, false),
        PLAZA("See the lacrima plaza", "Walk into the Royal City.", "plaza", false),
        CHASED("Get chased", "Carry contraband where a Royal soldier can see it. Then run.", null, false),
        PARKOUR("Run the Capital Parkour (optional)", "Clear the course over the Royal City, or type /journey skip.", "parkour", true),
        LEGION("Tame a Legion", "Feed a wild Legion Refined Cores until it lowers its head. They roost on the sky isles.", "legion", false),
        EXTALIA("Reach Extalia", "The Exstallians' island floats high above the city. Fly or ride up.", "extalia", false),
        COUNTERPART("Meet your counterpart", "Somewhere in Edolas is someone with your face. Listen for rumours.", null, false);

        public final String title, hint;
        /** The landmark the marker points at (see {@code Journey#target}), or null for none. */
        public final @Nullable String landmark;
        public final boolean optional;

        Step(String title, String hint, @Nullable String landmark, boolean optional) {
            this.title = title;
            this.hint = hint;
            this.landmark = landmark;
            this.optional = optional;
        }

        public int bit() {
            return 1 << ordinal();
        }
    }

    public static final int STEP_SHARDS = 2, FINISH_SHARDS = 24;
    /** Charges in the starter Sealed Flame Blade (of its 24). */
    public static final int STARTER_CHARGES = 8;
    /** The marker's pillar is drawn within this many blocks. */
    public static final int MARKER_RANGE = 256;

    public static final int ALL = (1 << Step.values().length) - 1;

    /** The first step not done, or null when the journey is over. */
    public static @Nullable Step current(int done) {
        for (Step s : Step.values()) if ((done & s.bit()) == 0) return s;
        return null;
    }

    public static boolean finished(int done) {
        return (done & ALL) == ALL;
    }

    /** Steps done, for the "4/12" counter. */
    public static int count(int done) {
        return Integer.bitCount(done & ALL);
    }

    /** Marks {@code s} done (and, for tests and staff, every step before it). */
    public static int through(Step s) {
        return (1 << (s.ordinal() + 1)) - 1;
    }

    /** Skipping is only for optional steps, and only when they are current. */
    public static boolean maySkip(int done) {
        Step s = current(done);
        return s != null && s.optional;
    }

    /** A compass word for the marker: the direction from (x, z) to (tx, tz), with +z south. */
    public static String direction(double x, double z, double tx, double tz) {
        double a = Math.toDegrees(Math.atan2(tx - x, -(tz - z)));  // 0 = north, clockwise
        String[] names = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
        return names[(int) Math.floorMod(Math.round(a / 45), 8)];
    }
}
