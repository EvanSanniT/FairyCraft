package com.arcaneguilds.magic.client.fx;

/**
 * Our own magic particles: original 16x16 sprites (tools/art/fx/make_particles.py) tinted per
 * school, in a fixed pool of {@value FxBudget#TOTAL} slots that is never reallocated. Each one
 * follows a fixed arc (velocity, gravity, drag) with no block collision, and fades out. Over a
 * cap the oldest, farthest particle gives way, but yours and those aimed at you are kept.
 *
 * <p>Plain Java: the game ticks it, and {@link #emit} writes camera-facing quads.
 */
public final class FxParticles {
    /** Sprite kinds in sheet order with their frame counts. Glowing kinds draw additive. */
    public enum Sprite {
        GLINT(2, true), FLAKE(1, false), SHARD(1, false), FLAME(4, false), EMBER(2, true),
        RUNE(2, true), CHIP(1, false), PUFF(4, false), SPARK(2, true), WISP(4, false),
        STAR(2, true), CARD(2, false), RING(3, true), DROP(1, false), STREAK(2, true),
        ZED(1, false), NOTE(1, false), LEAF(1, false), MOON(1, false), BOLT(1, false), PAGE(1, false), LAMP(1, false),
        PETAL(2, false), FEATHER(1, false), HEART(1, false), BUBBLE(1, false), COIN(2, false), CONFETTI(2, false), BUTTERFLY(2, false), BLADE(1, false), CLOUD(1, false);

        public final int frames;
        public final boolean glow;
        int first;

        Sprite(int frames, boolean glow) {
            this.frames = frames;
            this.glow = glow;
        }

        static {
            int k = 0;
            for (Sprite s : values()) {
                s.first = k;
                k += s.frames;
            }
        }

        public static final int COLUMNS = 16, ROWS = 4;
        private static final float INSET = 0.25f / 16;

        /** Where a frame is on the sheet. */
        public int tile(int frame) {
            return first + frame;
        }

        float u(int frame, boolean right) {
            int k = first + frame;
            return ((k % COLUMNS) + (right ? 1 - INSET : INSET)) / COLUMNS;
        }

        float v(int frame, boolean bottom) {
            int k = first + frame;
            return ((k / COLUMNS) + (bottom ? 1 - INSET : INSET)) / ROWS;
        }
    }

    private final FxBudget budget;
    private final int max;
    final double[] x, y, z, vx, vy, vz;
    private final float[] gravity, drag, size;
    final int[] age, life, owner, color;
    private final long[] cast;
    private final byte[] sprite;
    private final boolean[] priority;
    private int live;
    private double camX, camY, camZ;
    private long seed = 0x9E3779B97F4A7C15L;

    public FxParticles(FxBudget budget) {
        this(budget, FxBudget.TOTAL);
    }

    FxParticles(FxBudget budget, int max) {
        this.budget = budget;
        this.max = max;
        x = new double[max];
        y = new double[max];
        z = new double[max];
        vx = new double[max];
        vy = new double[max];
        vz = new double[max];
        gravity = new float[max];
        drag = new float[max];
        size = new float[max];
        age = new int[max];
        life = new int[max];
        owner = new int[max];
        color = new int[max];
        cast = new long[max];
        sprite = new byte[max];
        priority = new boolean[max];
    }

    public FxBudget budget() {
        return budget;
    }

    public int live() {
        return live;
    }

    public int liveFrom(int player) {
        int n = 0;
        for (int i = 0; i < live; i++) if (owner[i] == player) n++;
        return n;
    }

    public int liveFromCast(int player, long castId) {
        int n = 0;
        for (int i = 0; i < live; i++) if (owner[i] == player && cast[i] == castId) n++;
        return n;
    }

    /** Where the camera is, so "farthest" means farthest from this player. */
    public void camera(double x, double y, double z) {
        camX = x;
        camY = y;
        camZ = z;
    }

    public void clear() {
        live = 0;
    }

    private double random() {
        seed ^= seed << 13;
        seed ^= seed >>> 7;
        seed ^= seed << 17;
        return (seed >>> 11) * 0x1.0p-53;
    }

    /** How a burst moves and looks. Immutable; make one per effect and reuse it. */
    public record Style(SchoolFx school, double speed, double spread, double up, float gravity, float drag,
                        float size, int minLife, int maxLife, Sprite only, int rgb) {
        /** The school's own sprites and colours. */
        public Style(SchoolFx school, double speed, double spread, double up, float gravity, float drag,
                     float size, int minLife, int maxLife) {
            this(school, speed, spread, up, gravity, drag, size, minLife, maxLife, null, -1);
        }
    }

    /**
     * Spawns up to {@code requested} particles at a point, pushed along (dx, dy, dz) with random
     * spread. {@code distance} is from the camera; returns how many were added.
     */
    public int burst(Style s, int requested, double px, double py, double pz, double dx, double dy, double dz,
                     double distance, int player, long castId, boolean mine, boolean heavy) {
        return burst(s, requested, px, py, pz, dx, dy, dz, distance, player, castId, mine, heavy, -1);
    }

    /** The colours of a mage's spell style, for every particle until it is set back to null. */
    private SpellPaint paint;

    public void paint(SpellPaint paint) {
        this.paint = paint;
    }

    /** Zero-allocation per-move tint override ({@code rgbOverride >= 0}) on top of {@link Style}. */
    public int burst(Style s, int requested, double px, double py, double pz, double dx, double dy, double dz,
                     double distance, int player, long castId, boolean mine, boolean heavy, int rgbOverride) {
        int n = budget.allowed(requested, distance, mine, heavy, liveFromCast(player, castId));
        int added = 0;
        double dl = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dl > 1e-9) {
            dx /= dl;
            dy /= dl;
            dz /= dl;
        }
        for (int k = 0; k < n; k++) {
            int slot = slotFor(player, mine, distance);
            if (slot < 0) break;
            double rx = random() * 2 - 1, ry = random() * 2 - 1, rz = random() * 2 - 1;
            double sp = s.speed() * (0.6 + 0.8 * random());
            x[slot] = px;
            y[slot] = py;
            z[slot] = pz;
            vx[slot] = (dx + rx * s.spread()) * sp;
            vy[slot] = (dy + ry * s.spread() + s.up()) * sp;
            vz[slot] = (dz + rz * s.spread()) * sp;
            gravity[slot] = s.gravity();
            drag[slot] = s.drag();
            size[slot] = (float) (s.size() * (0.75 + 0.5 * random()));
            age[slot] = 0;
            life[slot] = s.minLife() + (int) (random() * (s.maxLife() - s.minLife() + 1));
            owner[slot] = player;
            cast[slot] = castId;
            Sprite sp2 = s.only() != null ? s.only() : s.school().sprite(k);
            sprite[slot] = (byte) sp2.ordinal();
            color[slot] = rgbOverride >= 0 ? rgbOverride : s.rgb() >= 0 ? s.rgb() : s.school().tint(sp2, k);
            if (paint != null) color[slot] = paint.apply(color[slot]) & 0xFFFFFF;
            priority[slot] = mine;
            added++;
        }
        return added;
    }

    // A free slot, or the one to give up: the player's oldest over the per-player cap, else the
    // oldest and farthest non-priority particle. -1 when the newcomer should not be drawn.
    private int slotFor(int player, boolean mine, double distance) {
        if (liveFrom(player) >= FxBudget.PER_PLAYER) return victim(player, true);
        if (live < max) return live++;
        int v = victim(player, false);
        if (v < 0 || (priority[v] && !mine)) return -1;
        return v;
    }

    private int victim(int player, boolean samePlayer) {
        int best = -1;
        double bestScore = -1;
        for (int i = 0; i < live; i++) {
            if (samePlayer && owner[i] != player) continue;
            double ex = x[i] - camX, ey = y[i] - camY, ez = z[i] - camZ;
            double d2 = ex * ex + ey * ey + ez * ez;
            double score = (priority[i] ? 0 : 1e9) + age[i] * 1000.0 / Math.max(1, life[i]) + Math.sqrt(d2);
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }

    /** One client tick: move, age and drop finished particles. */
    public void tick() {
        for (int i = 0; i < live; ) {
            if (++age[i] >= life[i]) {
                remove(i);
                continue;
            }
            vx[i] *= drag[i];
            vy[i] = vy[i] * drag[i] - gravity[i];
            vz[i] *= drag[i];
            x[i] += vx[i];
            y[i] += vy[i];
            z[i] += vz[i];
            i++;
        }
    }

    private void remove(int i) {
        int last = --live;
        if (i == last) return;
        x[i] = x[last];
        y[i] = y[last];
        z[i] = z[last];
        vx[i] = vx[last];
        vy[i] = vy[last];
        vz[i] = vz[last];
        gravity[i] = gravity[last];
        drag[i] = drag[last];
        size[i] = size[last];
        age[i] = age[last];
        life[i] = life[last];
        owner[i] = owner[last];
        color[i] = color[last];
        cast[i] = cast[last];
        sprite[i] = sprite[last];
        priority[i] = priority[last];
    }

    /** How big (half its width, per block of distance) a sprite may look: a spark at your nose must not hide the spell. */
    private static final double NEAR = .045;

    /**
     * Writes camera-facing quads. Positions are world positions; {@code cx, cy, cz} is the camera,
     * {@code right} and {@code up} its unit screen axes. Glowing sprites go to {@code glow}.
     */
    public void emit(double cx, double cy, double cz, double[] right, double[] up, float partial,
                     MeshFx.Sink sprites, MeshFx.Sink glow) {
        for (int i = 0; i < live; i++) {
            double px = x[i] + vx[i] * partial - cx, py = y[i] + vy[i] * partial - cy, pz = z[i] + vz[i] * partial - cz;
            double away = Math.sqrt(px * px + py * py + pz * pz);
            if (away > FxBudget.RANGE) continue;
            Sprite s = Sprite.values()[sprite[i]];
            float t = (age[i] + partial) / life[i];
            int frame = s.frames == 1 ? 0 : s == Sprite.FLAME || s == Sprite.WISP || s.ordinal() >= Sprite.PETAL.ordinal()
                    ? (age[i] / 2) % s.frames : Math.min(s.frames - 1, (int) (t * s.frames));
            float alpha = t < 0.7f ? 1f : Math.max(0f, (1 - t) / 0.3f);
            int argb = Materials.argb(alpha, color[i]);
            double h = Math.min(size[i] / 2, away * NEAR);
            double ax = (right[0] + up[0]) * h, ay = (right[1] + up[1]) * h, az = (right[2] + up[2]) * h;
            double bx = (right[0] - up[0]) * h, by = (right[1] - up[1]) * h, bz = (right[2] - up[2]) * h;
            MeshFx.Sink out = s.glow ? glow : sprites;
            float u0 = s.u(frame, false), u1 = s.u(frame, true), v0 = s.v(frame, false), v1 = s.v(frame, true);
            out.vertex((float) (px - ax), (float) (py - ay), (float) (pz - az), argb, u0, v1, MeshFx.FULL_BRIGHT);
            out.vertex((float) (px + bx), (float) (py + by), (float) (pz + bz), argb, u1, v1, MeshFx.FULL_BRIGHT);
            out.vertex((float) (px + ax), (float) (py + ay), (float) (pz + az), argb, u1, v0, MeshFx.FULL_BRIGHT);
            out.vertex((float) (px - bx), (float) (py - by), (float) (pz - bz), argb, u0, v0, MeshFx.FULL_BRIGHT);
        }
    }
}
