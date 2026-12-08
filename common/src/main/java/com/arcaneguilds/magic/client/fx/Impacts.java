package com.arcaneguilds.magic.client.fx;

/**
 * The rest of the L4 impact toolkit, all client side and allocation free: shockwave rings on the
 * ground, the hit flash on a struck target with its status tint, the hit pause clock and the
 * camera shake. Game code feeds it hits and reads back what to draw; nothing here touches the
 * server or real time.
 */
public final class Impacts {
    private Impacts() {}

    // ---- Status tints: frost crust, purple flicker, sparks, on the hit flash ----

    public enum Status {
        /** A plain white flash for 2 ticks. */
        NONE(0xFFFFFF, 2, false),
        /** A pale blue crust that lingers and fades. */
        FROST(0xBFEFFF, 12, false),
        /** A purple flicker. */
        BURN(0xC77BFF, 10, true),
        /** A bright yellow flicker. */
        SHOCK(0xFFF09B, 8, true),
        /** A dark violet pulse. */
        CURSE(0x9046BC, 10, true);

        public final int rgb, ticks;
        public final boolean flicker;

        Status(int rgb, int ticks, boolean flicker) {
            this.rgb = rgb;
            this.ticks = ticks;
            this.flicker = flicker;
        }

        public static Status of(SchoolFx school) {
            return switch (school) {
                case ICE_MAKE, DYNAMIC_ICE_MAKE -> FROST;
                case FIRE, SOLID_SCRIPT -> BURN;
                case LIGHTNING, HEAVENLY_BODY -> SHOCK;
                case DEMON, SEITH_MAGIC, SCRIPT_MAGIC, SENSORY_LINK -> CURSE;
                default -> NONE;
            };
        }
    }

    /**
     * Strength of the overlay {@code age} ticks after a hit: white-hot for the first 2 ticks (any
     * status), then the status tint fading out, flickering on odd ticks for burn and shock.
     */
    public static float flashAlpha(Status s, double age) {
        if (age < 0) return 0;
        if (age < 2) return .85f;
        if (age >= s.ticks || s == Status.NONE) return 0;
        float a = (float) (.6 * (1 - (age - 2) / (s.ticks - 2)));
        if (s.flicker && ((int) age & 1) == 1) a *= .25f;
        return a;
    }

    /** Overlay colour at {@code age}: white first, then the status tint. */
    public static int flashRgb(Status s, double age) {
        return age < 2 ? 0xFFFFFF : s.rgb;
    }

    // ---- Shockwave rings ----

    public static final int RING_TICKS = 10, RING_SEGMENTS = 32;

    /** Radius of a ring {@code age} ticks old growing to {@code max}: fast, then easing out. */
    public static double ringRadius(double age, double max) {
        double t = Math.clamp(age / RING_TICKS, 0, 1);
        return max * (1 - (1 - t) * (1 - t) * (1 - t));
    }

    public static float ringAlpha(double age) {
        double t = age / RING_TICKS;
        return t < 0 || t >= 1 ? 0 : (float) (1 - t);
    }

    /**
     * One flat ring on the ground, relative to the camera: an annulus of {@link #RING_SEGMENTS}
     * quads, {@code width} wide, bright on its leading edge and clear on its inner edge.
     */
    public static void ring(double x, double y, double z, double radius, double width, int rgb, float alpha,
                            MeshFx.Sink out) {
        if (alpha <= 0 || radius <= 0) return;
        double inner = Math.max(0, radius - width);
        int outerC = Materials.argb(alpha, rgb), innerC = Materials.argb(0, rgb);
        float u = Materials.Tile.WHITE.u(.5f), v = Materials.Tile.WHITE.v(.5f);
        float fy = (float) (y + .04);
        for (int i = 0; i < RING_SEGMENTS; i++) {
            double a0 = i * Math.PI * 2 / RING_SEGMENTS, a1 = (i + 1) * Math.PI * 2 / RING_SEGMENTS;
            double c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
            out.vertex((float) (x + c0 * inner), fy, (float) (z + s0 * inner), innerC, u, v, MeshFx.FULL_BRIGHT);
            out.vertex((float) (x + c0 * radius), fy, (float) (z + s0 * radius), outerC, u, v, MeshFx.FULL_BRIGHT);
            out.vertex((float) (x + c1 * radius), fy, (float) (z + s1 * radius), outerC, u, v, MeshFx.FULL_BRIGHT);
            out.vertex((float) (x + c1 * inner), fy, (float) (z + s1 * inner), innerC, u, v, MeshFx.FULL_BRIGHT);
        }
    }

    // ---- Hit pause: a 2-3 tick freeze of magic effects, never of server time ----

    public static final class Pause {
        private int left;

        /** Starts or extends a freeze; never longer than 3 ticks. */
        public void hit(int ticks) {
            left = Math.max(left, Math.min(3, ticks));
        }

        /** Call once per client tick; true while effects should hold still this tick. */
        public boolean frozen() {
            if (left <= 0) return false;
            left--;
            return true;
        }

        public boolean active() {
            return left > 0;
        }

        public void clear() {
            left = 0;
        }
    }

    // ---- Camera shake: at most 0.3 degrees for 4 ticks, heavy hits within 6 blocks ----

    public static final class Shake {
        public static final double MAX_DEGREES = .3, RANGE = 6;
        public static final int TICKS = 4;
        private double strength;
        private double start = -100;

        /** A heavy impact {@code distance} blocks from the camera at fx time {@code now}. */
        public void hit(double distance, double now) {
            if (distance >= RANGE) return;
            double s = 1 - distance / RANGE;
            if (now - start < TICKS && strength > s) return;
            strength = s;
            start = now;
        }

        /** Yaw and pitch offsets in degrees at fx time {@code now} (0 when idle). */
        public void offset(double now, double[] out) {
            double t = now - start;
            if (t < 0 || t >= TICKS) {
                out[0] = 0;
                out[1] = 0;
                return;
            }
            double amp = MAX_DEGREES * strength * (1 - t / TICKS);
            out[0] = amp * Math.sin(t * 7.3);
            out[1] = amp * Math.cos(t * 9.1) * .7;
        }

        public void clear() {
            start = -100;
        }
    }
}
