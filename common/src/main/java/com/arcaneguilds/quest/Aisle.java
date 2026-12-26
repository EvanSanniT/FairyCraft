package com.arcaneguilds.quest;

/**
 * Where somebody is inside a railway carriage (Evan, Dec 26 2026: "should be able to walk around in the train"), and how they
 * walk there. The people stay passengers, so the train carries them however fast it goes; only their place in it moves. All
 * lengths are blocks from the carriage's middle: {@code along} forwards, {@code side} to the left window.
 */
final class Aisle {
    /** Half of the aisle between the seats, how far it goes to an end that is closed, and where the next carriage begins. */
    static final double WIDE = .45, END = 4.4, JOINT = 5.75;
    /** What the carriages are apart, middle to middle. */
    static final double APART = 11.5;
    static final double SPEED = .15;
    /** The seats are this far from the middle; each row is two blocks from the next. */
    static final double BENCH = 1.2;
    private static final int[] ROWS = {0, 2, -2, 4, -4};

    double along, side;
    /** The seat they are on, or -1 while they stand. */
    int seat = -1;
    /** Whether they took a step this tick. */
    boolean walking;
    /** On the client: for how long one's own idea of it has not been checked with the server's. */
    int apart;

    static double along(int seat) {
        return ROWS[seat / 2 % ROWS.length];
    }

    static double side(int seat) {
        return seat % 2 == 0 ? BENCH : -BENCH;
    }

    void sit(int seat) {
        this.seat = seat;
        along = along(seat);
        side = side(seat);
        walking = false;
    }

    /** The seat beside a place in the aisle on one side of it, or -1 when no row is near enough. */
    static int beside(double along, boolean left) {
        for (int i = left ? 0 : 1; i < RailCar.SEATS; i += 2) if (Math.abs(along(i) - along) < .7) return i;
        return -1;
    }

    /**
     * One tick of walking with {@code a} forwards and {@code s} to the left, each from -1 to 1 along the carriage. Pushing
     * towards a free seat sits down, moving any other way gets up again.
     *
     * @param taken  the seats other people are on, a bit for each
     * @param before whether the carriage in front can be walked into, {@code behind} the one at the back
     * @return 1 when they walked into the carriage in front, -1 for the one behind, else 0
     */
    int step(double a, double s, int taken, boolean before, boolean behind) {
        double much = Math.hypot(a, s);
        walking = false;
        if (much < .2) return 0;
        if (much > 1) {
            a /= much;
            s /= much;
        }
        boolean across = Math.abs(s) > Math.abs(a) * 1.2;
        if (seat >= 0) {
            if (across && s > 0 == side > 0) return 0;                      // pushing on into the window
            side = Math.signum(side) * WIDE;
            seat = -1;
        }
        if (across && Math.abs(side) > WIDE - .01 && s > 0 == side > 0) {
            int to = beside(along, s > 0);
            if (to >= 0 && (taken >> to & 1) == 0) sit(to);
            return 0;
        }
        walking = true;
        side = Math.clamp(side + s * SPEED, -WIDE, WIDE);
        along = Math.clamp(along + a * SPEED, behind ? -JOINT - .5 : -END, before ? JOINT + .5 : END);
        if (along > JOINT) {
            along -= APART;
            return 1;
        }
        if (along < -JOINT) {
            along += APART;
            return -1;
        }
        return 0;
    }
}
