package com.arcaneguilds.magic.client.fx;

/**
 * Ground marks left by impacts: scorch, cracks, frost, splashes, star burns, cuts, rune burns and
 * claw gouges. Flat quads just above the ground, tinted per school, that fade out over their last
 * 30%. A fixed ring of {@link FxBudget#DECALS} marks: a new one replaces the oldest, and a mark on
 * top of the same kind of mark refreshes it instead of stacking. Visual only, never a block change.
 */
public final class Decals {
    public enum Mark {
        SCORCH, CRACK, FROST, SPLASH, STAR, SLASH, RUNE, CLAW;

        static final int COLUMNS = 4, ROWS = 2;
        private static final float INSET = 0.5f / 32;

        float u(boolean right) {
            int col = ordinal() % COLUMNS;
            return (col + (right ? 1 : 0)) / (float) COLUMNS + (right ? -INSET : INSET) / COLUMNS;
        }

        float v(boolean bottom) {
            int row = ordinal() / COLUMNS;
            return (row + (bottom ? 1 : 0)) / (float) ROWS + (bottom ? -INSET : INSET) / ROWS;
        }
    }

    private final int cap;
    private final double[] x, y, z, size, rot, born, life;
    private final int[] rgb;
    private final Mark[] mark;
    private int count, next;

    public Decals() {
        this(FxBudget.DECALS);
    }

    public Decals(int cap) {
        this.cap = cap;
        x = new double[cap];
        y = new double[cap];
        z = new double[cap];
        size = new double[cap];
        rot = new double[cap];
        born = new double[cap];
        life = new double[cap];
        rgb = new int[cap];
        mark = new Mark[cap];
    }

    public int live() {
        return count;
    }

    public void clear() {
        count = 0;
        next = 0;
    }

    /** Leaves a mark at ground height {@code gy}; {@code life} in ticks. */
    public void add(Mark m, double gx, double gy, double gz, double radius, int color, double now, double lifeTicks) {
        if (lifeTicks <= 0) return;
        for (int i = 0; i < count; i++)
            if (mark[i] == m && Math.abs(y[i] - gy) < .1 && Math.hypot(x[i] - gx, z[i] - gz) < radius * .5) {
                born[i] = now;
                size[i] = Math.max(size[i], radius);
                return;
            }
        int i = count < cap ? count++ : next;
        next = (i + 1) % cap;
        x[i] = gx;
        y[i] = gy;
        z[i] = gz;
        size[i] = radius;
        rot[i] = ((Double.hashCode(gx * 31 + gz) & 1023) / 1024.0) * Math.PI * 2;
        born[i] = now;
        life[i] = lifeTicks;
        rgb[i] = color & 0xFFFFFF;
        mark[i] = m;
    }

    /** Drops marks whose time is up. */
    public void tick(double now) {
        for (int i = 0; i < count; ) {
            if (now - born[i] >= life[i]) {
                count--;
                copy(count, i);
                if (next > count) next = 0;
            } else i++;
        }
    }

    private void copy(int from, int to) {
        x[to] = x[from];
        y[to] = y[from];
        z[to] = z[from];
        size[to] = size[from];
        rot[to] = rot[from];
        born[to] = born[from];
        life[to] = life[from];
        rgb[to] = rgb[from];
        mark[to] = mark[from];
    }

    /** Opacity of a mark {@code age} ticks into a {@code life}-tick life: full, then fading over the last 30%. */
    public static float alpha(double age, double life) {
        if (age < 0 || age >= life) return 0;
        double fadeFrom = life * .7;
        return age < fadeFrom ? 1f : (float) (1 - (age - fadeFrom) / (life - fadeFrom));
    }

    /**
     * Writes one quad per mark, relative to the camera at {@code cx, cy, cz}, lifted 0.02 blocks above
     * the ground. {@code light} gives the packed lightmap value at a mark (decals sit in the world's light).
     */
    public void emit(double cx, double cy, double cz, double now, java.util.function.IntUnaryOperator light, MeshFx.Sink out) {
        for (int i = 0; i < count; i++) {
            float a = alpha(now - born[i], life[i]);
            if (a <= 0) continue;
            int argb = Materials.argb(a * .9f, rgb[i]);
            double c = Math.cos(rot[i]) * size[i], s = Math.sin(rot[i]) * size[i];
            float px = (float) (x[i] - cx), py = (float) (y[i] + .02 - cy), pz = (float) (z[i] - cz);
            int l = light.applyAsInt(i);
            Mark m = mark[i];
            float u0 = m.u(false), u1 = m.u(true), v0 = m.v(false), v1 = m.v(true);
            out.vertex(px - (float) (c - s), py, pz - (float) (s + c), argb, u0, v0, l);
            out.vertex(px - (float) (c + s), py, pz + (float) (c - s), argb, u0, v1, l);
            out.vertex(px + (float) (c - s), py, pz + (float) (s + c), argb, u1, v1, l);
            out.vertex(px + (float) (c + s), py, pz - (float) (c - s), argb, u1, v0, l);
        }
    }

    public double x(int i) { return x[i]; }
    public double y(int i) { return y[i]; }
    public double z(int i) { return z[i]; }
}
