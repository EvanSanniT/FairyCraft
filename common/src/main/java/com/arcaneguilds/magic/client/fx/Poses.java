package com.arcaneguilds.magic.client.fx;

/**
 * Cast poses (style guide: fist-on-palm, palm thrust, overhead raise, two-hand charge, sword slash).
 * Each pose has a wind-up held during the tell and a release struck when the spell fires; the
 * model's own arm angles blend in and out around them. Angles are vanilla model-part radians for
 * the right and left arm: x (negative raises the arm forward), y (turn), z (out to the side).
 */
public final class Poses {
    private Poses() {}

    public enum Pose {
        /** Ice-Make: right fist pressed into the left palm in front of the chest, then both hands thrust. */
        FIST_ON_PALM(new float[] {-1.35f, -.55f, .1f, -1.3f, .6f, -.1f}, new float[] {-1.6f, -.15f, 0, -1.6f, .15f, 0}),
        /** One hand cocked back at the shoulder, then driven straight out. */
        PALM_THRUST(new float[] {-.9f, .45f, .25f, -.35f, 0, -.15f}, new float[] {-1.62f, -.08f, 0, -.5f, .1f, -.1f}),
        /** Both arms raised high, then brought down hard. */
        OVERHEAD(new float[] {-2.95f, .1f, -.2f, -2.95f, -.1f, .2f}, new float[] {-.95f, -.2f, 0, -.95f, .2f, 0}),
        /** Hands cupped at the sides gathering power, then both pushed forward together. */
        TWO_HAND_CHARGE(new float[] {-.75f, .75f, .45f, -.75f, -.75f, -.45f}, new float[] {-1.55f, -.22f, 0, -1.55f, .22f, 0}),
        /** Right arm raised behind, then swept across the body. */
        SWORD_SLASH(new float[] {-2.6f, .85f, .5f, -.4f, 0, -.2f}, new float[] {-1.15f, -.95f, -.2f, -.6f, .2f, -.1f});

        final float[] windup, release;

        Pose(float[] windup, float[] release) {
            this.windup = windup;
            this.release = release;
        }
    }

    /** Ticks to ease into the wind-up, to snap to the release, to hold it, and to ease back out. */
    public static final double EASE_IN = 3, SNAP = 1.5, HOLD = 6, EASE_OUT = 5;

    /**
     * Arm angles at fx time {@code now} for a cast whose tell began at {@code windupStart} and that
     * fired at {@code releaseStart} (NaN while still in the tell). Writes six angles to {@code out}
     * and returns their weight against the model's own pose: 0 means leave the arms alone.
     */
    public static double angles(Pose p, double now, double windupStart, double releaseStart, float[] out) {
        return angles(p, now, windupStart, releaseStart, 0, out);
    }

    public static double angles(Pose p, double now, double windupStart, double releaseStart, int windupTicks, float[] out) {
        if (!Double.isNaN(releaseStart) && now >= releaseStart) {
            double t = now - releaseStart;
            if (t >= HOLD + EASE_OUT) return 0;
            double snap = Math.min(1, t / SNAP);
            for (int i = 0; i < 6; i++) out[i] = (float) (p.windup[i] + (p.release[i] - p.windup[i]) * snap);
            return t < HOLD ? 1 : 1 - (t - HOLD) / EASE_OUT;
        }
        double t = now - windupStart;
        if (Double.isNaN(windupStart) || t < 0) return 0;
        // Scale ease-in for fast wind-ups (<= 2t) so the pose reaches full form before release,
        // and intensify tremble gently near the end of long wind-ups.
        double easeIn = windupTicks > 0 ? Math.min(EASE_IN, Math.max(1.0, windupTicks * 0.7)) : EASE_IN;
        double prog = windupTicks > 0 ? Math.clamp(t / windupTicks, 0, 1) : 0;
        float wobble = (float) (Math.sin(t * (1.7 + prog * 1.4)) * (.03 + prog * .025));
        for (int i = 0; i < 6; i++) out[i] = p.windup[i] + (i % 3 == 0 ? wobble : 0);
        double w = Math.min(1, t / easeIn);
        return w * w * (3 - 2 * w);
    }

    /** {@code own + (pose - own) * weight}, for one angle. */
    public static float blend(float own, float pose, double weight) {
        return (float) (own + (pose - own) * weight);
    }
}
