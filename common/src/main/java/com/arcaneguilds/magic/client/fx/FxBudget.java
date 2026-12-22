package com.arcaneguilds.magic.client.fx;

/**
 * The client particle budget from docs/magic/look-update.md: caps per cast, per player and in
 * total, detail by distance, and the player's "Magic effects" setting. Plain Java so the caps
 * are unit-tested. The pool in {@link FxParticles} asks it before every spawn.
 */
public final class FxBudget {
    public static final int PER_CAST = 60, PER_CAST_HEAVY = 90, PER_PLAYER = 150, TOTAL = 600;
    public static final int SHAPES = 40, FACES_PER_SHAPE = FxModel.MAX_FACES, DECALS = 32;
    public static final double FULL_DETAIL = 24, REDUCED_DETAIL = 48, RANGE = 64;

    /** The player's "Magic effects" setting. It only changes their own screen. */
    public enum Level {
        FULL(1),
        BALANCED(.5),
        MINIMAL(0);

        public final double particles;

        Level(double particles) {
            this.particles = particles;
        }

        /** The next lighter setting, then back to the fullest. */
        public Level next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    private Level level = Level.FULL;
    private double vanilla = 1;
    private boolean reducedMotion;

    public FxBudget level(Level level) {
        this.level = level;
        return this;
    }

    public Level level() {
        return level;
    }

    /** Scale from the vanilla Particles option: all 1, decreased 0.5, minimal 0.25. */
    public FxBudget vanilla(double factor) {
        vanilla = factor;
        return this;
    }

    public FxBudget reducedMotion(boolean on) {
        reducedMotion = on;
        return this;
    }

    /** Share of particles kept at this distance: all to 24 blocks, 30% to 48, none beyond. */
    public static double detail(double distance) {
        if (distance <= FULL_DETAIL) return 1;
        if (distance <= REDUCED_DETAIL) return .3;
        return 0;
    }

    /** Shapes and seals draw to 64 blocks; nothing past that. */
    public static boolean inRange(double distance) {
        return distance <= RANGE;
    }

    /**
     * How many of {@code requested} particles a cast may add now. Casts that are yours or aimed at
     * you ({@code priority}) keep full detail at any distance; the setting still applies.
     */
    public int allowed(int requested, double distance, boolean priority, boolean heavy, int castSoFar) {
        double share = (priority ? 1 : detail(distance)) * level.particles * vanilla * (reducedMotion ? .5 : 1);
        int n = (int) Math.round(requested * share);
        if (requested > 0 && share > 0 && n == 0 && distance <= FULL_DETAIL) n = 1;
        int cap = (heavy ? PER_CAST_HEAVY : PER_CAST) - castSoFar;
        return Math.max(0, Math.min(n, cap));
    }

    /** Ground decals last 10 s, 5 s on Balanced. */
    public int decalTicks() {
        return level == Level.FULL ? 200 : 100;
    }
}
