package com.arcaneguilds.world.tartaros;

import java.util.List;

/**
 * The floor climb in a party's Cube run (Evan, Dec 19): pure rules. Every floor has a fight. A floor's demons rise one
 * after another, by themselves, as soon as the party reaches them; when its last demon falls, the whole party is lifted
 * to the next floor. {@code /tartaros enter} and {@code /tartaros run} both start a run; the shared Cube keeps its walk-in keepers.
 *
 * <p>The nine keepers and the King are spread over the six levels. On the Nine Gates the fights stay in the keepers' own
 * chambers; on the other floors they are held on an open arena in the hall (spots {@code arena_<floor>} in
 * tartaros/layout.json). Gates 1 to 5 are all on the way, so the King's five seals are won by the time the Crown is
 * reached. (Which demon goes on which floor, and the pauses, are Claude's.)
 */
public final class ClimbRules {
    private ClimbRules() {}

    /** One fight of the climb: the floor it's on, the demon, and the layout spot it rises at. */
    public record Stage(int floor, int kind, String spot) {
        /** Where the party is set down for this fight. */
        public String entry() {
            if (spot.equals("crown")) return "floor_5";
            if (spot.startsWith("keeper_")) return "keeper_entry_" + spot.substring("keeper_".length());
            return spot + "_entry";
        }
    }

    public static final List<Stage> STAGES = List.of(
            new Stage(0, GateBossRules.BOMB, "arena_0"),
            new Stage(0, GateBossRules.STORM, "arena_0"),
            new Stage(1, GateBossRules.WINGED, "arena_1"),
            new Stage(1, GateBossRules.SOUL, "arena_1"),
            new Stage(2, GateBossRules.ARMS, GateBossRules.spot(GateBossRules.ARMS)),
            new Stage(2, GateBossRules.FROST, GateBossRules.spot(GateBossRules.FROST)),
            new Stage(2, GateBossRules.THORN, GateBossRules.spot(GateBossRules.THORN)),
            new Stage(3, GateBossRules.PLAGUE, "arena_3"),
            new Stage(4, GateBossRules.NECRO, "arena_4"),
            new Stage(5, GateBossRules.KING, "crown"));

    /** The break between fights, counted down on screen (Brad, Dec 26: 10 seconds between each boss and floor). */
    public static final int BREAK_TICKS = 20 * 10;
    /** Ticks from the party stepping into the Gate Hall, or a demon falling on the same arena, to the next demon rising. */
    public static final int RISE_TICKS = BREAK_TICKS;
    /** Ticks between a floor (or a chamber) being cleared and the party being lifted on. */
    public static final int LIFT_TICKS = BREAK_TICKS;
    /** Ticks from being lifted to a new arena to its demon rising: a moment to find your feet. */
    public static final int ARRIVE_TICKS = 20 * 3;
    /** How long a fallen member is out of a fight before the Cube pulls them back; and once the whole party is down. */
    public static final int FALLEN_TICKS = 20 * 30, WIPED_TICKS = 20 * 10;
    /** A fallen member who hasn't come back by then is left out until they return by themselves. */
    public static final int FALLEN_LAPSE_TICKS = 20 * 60 * 5;

    /** Whole seconds left on a countdown. */
    public static int seconds(long left) {
        return (int) Math.max(0, (left + 19) / 20);
    }

    public static boolean done(int stage) {
        return stage >= STAGES.size();
    }

    public static Stage stage(int stage) {
        return done(stage) ? null : STAGES.get(stage);
    }

    /** Whether the party must be moved before the next fight: it is on another arena. */
    public static boolean liftsAfter(int stage) {
        return !done(stage + 1) && !STAGES.get(stage).spot().equals(STAGES.get(stage + 1).spot());
    }

    /** Whether the next fight is on a higher floor (rather than the next chamber of the same floor). */
    public static boolean floorClearedAfter(int stage) {
        return done(stage + 1) || STAGES.get(stage).floor() != STAGES.get(stage + 1).floor();
    }

    /** How many demons are still to come on this stage's floor after it. */
    public static int leftOnFloor(int stage) {
        int n = 0;
        for (int i = stage + 1; i < STAGES.size() && STAGES.get(i).floor() == STAGES.get(stage).floor(); i++) n++;
        return n;
    }

    /** A line for {@code /tartaros run status}. */
    public static String statusLine(int stage, boolean fighting) {
        if (done(stage)) return "Your party has conquered the Cube.";
        Stage s = STAGES.get(stage);
        return TartarosRules.FLOOR_NAMES.get(s.floor()) + ": " + (fighting ? "fighting the " : "next, the ")
                + GateBossRules.title(s.kind()) + " (fight " + (stage + 1) + " of " + STAGES.size() + ").";
    }
}
