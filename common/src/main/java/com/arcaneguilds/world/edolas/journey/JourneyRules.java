package com.arcaneguilds.world.edolas.journey;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * E3.8: the first-visit journey through Edolas, step by step. Pure, so JUnit can check it.
 * <p>Arrive → find the guild hall → get a charged starter weapon from the barkeep → mine lacrima → see the Royal
 * City's plaza → get chased → (optional) run the Capital Parkour → meet the black market, which deals only with those
 * who finished it → use an X-Ball → tame a Legion → reach Extalia → settle things with your counterpart.
 * <p>The marker always shows the first step not yet done, but a step done early still counts (taming a Legion
 * before seeing the plaza, say). Each pays a few Lacrima Shards; the whole journey pays {@link #FINISH_SHARDS}
 * more. Progress is a bit mask, one bit per step, kept on the player.
 */
public final class JourneyRules {
    private JourneyRules() {}

    public enum Step {
        ARRIVE("Arrive in Edolas", "Step through the Rift Gate.", null, false),
        GUILD_HALL("Find the guild hall", "The guild hides in the Hollow Woods and moves every few hours. Follow the marker.", "hall", false),
        STARTER("Get a starter weapon", "Talk to the Guild Barkeep inside the hall.", "barkeep", false),
        MINE("Mine lacrima", "Lacrima Ore glows in the highlands and under the islands. Mine one.", "louen", false),
        BLACK_MARKET("Meet the black market", "The dealer in the tunnels under Louen trades in shards, with those who finished the Capital Parkour.", "black_market", false),
        X_BALL("Use an X-Ball", "Buy an X-Ball from the dealer and use it: your magic answers for a while.", null, false),
        PLAZA("See the lacrima plaza", "Walk into the Royal City.", "plaza", false),
        CHASED("Get chased", "Carry contraband where a Royal soldier can see it. Then run.", null, false),
        PARKOUR("Run the Capital Parkour (optional)", "Clear the course over the Royal City, or type /journey skip. The black market needs it done.", "parkour", true),
        LEGION("Tame a Legion", "Feed a wild Legion Refined Cores until it lowers its head. They roost on the sky isles.", "legion", false),
        EXTALIA("Reach Extalia", "The Exstallians' island floats high above the city. Fly or ride up.", "extalia", false),
        COUNTERPART("Meet your Rift Double", "Somewhere in Edolas is someone with your face. Listen for rumours.", null, false);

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

    /** The order they come in. Not the enum's own: that is each step's bit in saved games, so it never changes. */
    static final List<Step> ORDER = List.of(Step.ARRIVE, Step.GUILD_HALL, Step.STARTER, Step.MINE, Step.PLAZA, Step.CHASED, Step.PARKOUR,
            Step.BLACK_MARKET, Step.X_BALL, Step.LEGION, Step.EXTALIA, Step.COUNTERPART);

    public static final int ALL = (1 << Step.values().length) - 1;

    /** The first step not done, or null when the journey is over. */
    public static @Nullable Step current(int done) {
        for (Step s : ORDER) if ((done & s.bit()) == 0) return s;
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
        return before(s) | s.bit();
    }

    /** Every step that comes before {@code s}. */
    public static int before(Step s) {
        int done = 0;
        for (Step x : ORDER) {
            if (x == s) break;
            done |= x.bit();
        }
        return done;
    }

    /** What skipping {@code s} passes over: the black market's steps go with the parkour, since its dealer wants the course finished. */
    public static int skipped(Step s) {
        return s == Step.PARKOUR ? s.bit() | Step.BLACK_MARKET.bit() | Step.X_BALL.bit() : s.bit();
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
