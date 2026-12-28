package com.arcaneguilds.magic.client.fx;

/**
 * Magic seals (CircleRenderer): a school's three seal layers as flat quads in hand, ground or
 * target space. The outer ring and middle polygon counter-spin, the emblem stays upright so the
 * school reads from 15 blocks. Casts spin in with a small overshoot and then pulse; failed casts
 * fizzle out over 8 ticks. A faint additive copy gives the seal its glow.
 */
public final class Seals {
    private Seals() {}

    public enum Mode {
        CAST,
        FIZZLE
    }

    public static final int SPIN_IN = 5, FIZZLE = 8;
    static final int COLUMNS = 8, ROWS = 16;
    /** The colourless sheet: the same circles in the same places, then those of the spell styles. */
    public static final int PLAIN_ROWS = 20, STYLES = 42;
    private static final double[] U = new double[3], V = new double[3];

    /** Scale of a casting seal at {@code age} ticks: overshoots to 1.1, settles at 1, then pulses. */
    public static double castScale(double age) {
        if (age < SPIN_IN) {
            double t = age / SPIN_IN, c = 1.70158;
            double e = 1 + (c + 1) * Math.pow(t - 1, 3) + c * Math.pow(t - 1, 2);
            return Math.max(0, e);
        }
        return 1 + 0.04 * Math.sin((age - SPIN_IN) * 0.45);
    }

    /** Opacity of a fizzling seal: flickers and fades to nothing at {@link #FIZZLE} ticks. */
    public static double fizzleAlpha(double age) {
        if (age >= FIZZLE) return 0;
        double fade = 1 - age / FIZZLE;
        return ((int) (age * 2.5) % 2 == 0 ? 1 : .35) * fade;
    }

    /**
     * Draws a seal centred at (cx, cy, cz) camera-relative, facing {@code normal}. {@code up}
     * orients the emblem (world up for wall seals, the caster's facing for ground seals).
     */
    public static void draw(SchoolFx school, double cx, double cy, double cz, double[] normal, double[] up,
                            double radius, double age, Mode mode, MeshFx.Sink seal, MeshFx.Sink glow) {
        draw(school.ordinal(), cx, cy, cz, normal, up, radius, age, 0, mode, seal, glow);
    }

    /**
     * Wind-up-aware seal rendering: fast spells (&lt;= 4t) spin in before release; long spells (&gt;= 10t)
     * keep building scale pulse and inner glow until {@code windupTicks} completes. {@code row} is
     * the circle's row on the sheet, see {@link SchoolFx#seal}.
     */
    public static void draw(int row, double cx, double cy, double cz, double[] normal, double[] up,
                            double radius, double age, int windupTicks, Mode mode, MeshFx.Sink seal, MeshFx.Sink glow) {
        draw(row, ROWS, 0xFFFFFF, 0xFFFFFF, cx, cy, cz, normal, up, radius, age, windupTicks, mode, seal, glow);
    }

    /** A circle of the colourless sheet with its lines in {@code rgb} and its emblem in {@code emblem}. */
    public static void plain(int row, int rgb, int emblem, double cx, double cy, double cz, double[] normal, double[] up,
                             double radius, double age, int windupTicks, Mode mode, MeshFx.Sink seal, MeshFx.Sink glow) {
        draw(row, PLAIN_ROWS, rgb, emblem, cx, cy, cz, normal, up, radius, age, windupTicks, mode, seal, glow);
    }

    private static void draw(int row, int rows, int rgb, int emblem, double cx, double cy, double cz, double[] normal, double[] up,
                             double radius, double age, int windupTicks, Mode mode, MeshFx.Sink seal, MeshFx.Sink glow) {
        basis(normal, up);
        double scale, alpha, spin, chargeGlow = 0;
        if (mode == Mode.CAST) {
            double spinIn = windupTicks > 0 ? Math.min(SPIN_IN, Math.max(1.5, windupTicks * 0.75)) : SPIN_IN;
            if (age < spinIn) {
                double t = Math.max(0, age) / spinIn, c = 1.70158;
                scale = Math.max(0, 1 + (c + 1) * Math.pow(t - 1, 3) + c * Math.pow(t - 1, 2));
                spin = (1 - t) * Math.PI;
            } else {
                double prog = windupTicks > spinIn ? Math.clamp((age - spinIn) / (windupTicks - spinIn), 0, 1) : 0;
                double pulseAmp = 0.04 + 0.06 * prog;
                double pulseRate = 0.45 + 0.35 * prog;
                scale = 1 + 0.08 * prog + pulseAmp * Math.sin((age - spinIn) * pulseRate);
                spin = prog * prog * 0.9;
                chargeGlow = 0.35 * prog;
            }
            double fadeIn = windupTicks > 0 ? Math.min(2.0, Math.max(1.0, windupTicks * 0.4)) : 2.0;
            alpha = Math.min(1, Math.max(0, age) / fadeIn + .35);
        } else {
            scale = 1 - age / (FIZZLE * 2.0);
            alpha = fizzleAlpha(age);
            spin = age * 0.3;
        }
        if (scale <= 0 || alpha <= 0) return;
        double r = radius * scale;
        double[] angles = {spin + age * 0.06, -spin - age * 0.09, 0};
        float glowBoost = (float) Math.min(0.85, alpha * (.35 + chargeGlow));
        for (int layer = 0; layer < 3; layer++) {
            int tile = row * 3 + layer;
            int a = Materials.argb((float) alpha, layer == 2 ? emblem : rgb);
            quad(seal, cx, cy, cz, r, angles[layer], tile, rows, a);
            if (layer != 1) quad(glow, cx, cy, cz, r * 1.02, angles[layer], tile, rows, Materials.argb(glowBoost, layer == 2 ? emblem : rgb));
        }
    }

    private static void quad(MeshFx.Sink out, double cx, double cy, double cz, double r, double angle, int tile, int rows, int argb) {
        double c = Math.cos(angle) * r, s = Math.sin(angle) * r;
        // Rotated in-plane axes.
        double ax = U[0] * c + V[0] * s, ay = U[1] * c + V[1] * s, az = U[2] * c + V[2] * s;
        double bx = V[0] * c - U[0] * s, by = V[1] * c - U[1] * s, bz = V[2] * c - U[2] * s;
        float u0 = (float) ((tile % COLUMNS) + .002) / COLUMNS, u1 = (float) ((tile % COLUMNS) + .998) / COLUMNS;
        float v0 = (float) ((tile / COLUMNS) + .002) / rows, v1 = (float) ((tile / COLUMNS) + .998) / rows;
        out.vertex((float) (cx - ax - bx), (float) (cy - ay - by), (float) (cz - az - bz), argb, u0, v1, MeshFx.FULL_BRIGHT);
        out.vertex((float) (cx + ax - bx), (float) (cy + ay - by), (float) (cz + az - bz), argb, u1, v1, MeshFx.FULL_BRIGHT);
        out.vertex((float) (cx + ax + bx), (float) (cy + ay + by), (float) (cz + az + bz), argb, u1, v0, MeshFx.FULL_BRIGHT);
        out.vertex((float) (cx - ax + bx), (float) (cy - ay + by), (float) (cz - az + bz), argb, u0, v0, MeshFx.FULL_BRIGHT);
    }

    // U = image right, V = image up, both in the seal plane.
    private static void basis(double[] n, double[] up) {
        double d = up[0] * n[0] + up[1] * n[1] + up[2] * n[2];
        double vx = up[0] - n[0] * d, vy = up[1] - n[1] * d, vz = up[2] - n[2] * d;
        double l = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (l < 1e-6) { // up is parallel to the normal: pick any in-plane direction
            vx = Math.abs(n[0]) < .9 ? 1 : 0;
            vy = 0;
            vz = Math.abs(n[0]) < .9 ? 0 : 1;
            d = vx * n[0] + vz * n[2];
            vx -= n[0] * d;
            vy -= n[1] * d;
            vz -= n[2] * d;
            l = Math.sqrt(vx * vx + vy * vy + vz * vz);
        }
        V[0] = vx / l;
        V[1] = vy / l;
        V[2] = vz / l;
        // U = V x n, so the image is not mirrored when seen from the side the normal points to.
        U[0] = V[1] * n[2] - V[2] * n[1];
        U[1] = V[2] * n[0] - V[0] * n[2];
        U[2] = V[0] * n[1] - V[1] * n[0];
    }
}
