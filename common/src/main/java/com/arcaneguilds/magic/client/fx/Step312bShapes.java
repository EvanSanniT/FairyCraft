package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/** Cel-shaded shapes for step 3.12b: movement spell trails and the Dark Écriture / Astral Body form spells. */
public final class Step312bShapes {
    private Step312bShapes() {}

    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3];
    private static final FxMesh SLAB = Primitives.slab(1, 1, 1), SPIKE = Primitives.crystal(1, .45, 4),
            METEOR = Primitives.sphere(2, 1), RING = Primitives.ring(1, .08, 20, 4);

    private static void cel(FxTarget out, FxMesh mesh, Material mat, int lit, int light, float alpha) {
        boolean clear = alpha < .999f;
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(alpha, lit), Materials.argb(alpha, Materials.darken(lit, .55f)),
                light, clear ? out.translucent() : out.solid());
        if (alpha > .5f) MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
    }

    private static void glow(FxMesh mesh, float alpha, int rgb, FxTarget out) {
        if (alpha > .01f) MeshFx.glow(mesh, POSE, Materials.argb(Math.min(1f, alpha), rgb), out.glow());
    }

    /** Crisp movement-spell trail: a tapered ribbon along the dash or a pair of warp rings at both ends. */
    public static void dodgeTrail(FxTarget out, double[] from, double[] to, double age, double duration,
                                  String style, int rgb, int light) {
        double u = Math.min(1, age / Math.max(1, duration));
        float fade = (float) Math.max(0, 1 - Math.max(0, u - .2) / .8);
        if (fade <= .02f) return;
        double dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < .25) return;
        int lit = Materials.lighten(rgb, .35f);
        if ("blink".equals(style)) {
            for (double t : new double[] {0.0, 1.0}) {
                double r = (.35 + u * .55) * (t > .5 ? 1.15 : .85);
                POSE.origin(from[0] + dx * t, from[1] + dy * t - .6, from[2] + dz * t)
                        .aim(0, 1, 0).scale(r, 1, r);
                glow(RING, .8f * fade, lit, out);
            }
            POSE.origin(from[0], from[1] - .1, from[2]).aim(dx, dy, dz).scale(.09 * fade, .09 * fade, len);
            glow(SLAB, .45f * fade, rgb, out);
            return;
        }
        if ("slide".equals(style)) {
            POSE.origin(from[0] + dx * .5, from[1] - .85, from[2] + dz * .5)
                    .aim(dx, 0, dz).scale(.65, .06, Math.max(1.2, len));
            cel(out, SLAB, Materials.WIND, rgb, light, .82f * fade);
            glow(SLAB, .35f * fade, lit, out);
            return;
        }
        if ("glide".equals(style)) {
            for (int side = -1; side <= 1; side += 2) {
                double rx = -dz / len * side * .4, rz = dx / len * side * .4;
                POSE.origin(from[0] + rx, from[1] - .15, from[2] + rz).aim(dx, dy + .15, dz)
                        .scale(.14 * fade, .035, len);
                cel(out, SLAB, Step218Shapes.FEATHER, side < 0 ? rgb : lit, light, fade);
            }
            return;
        }
        if ("back".equals(style)) {
            POSE.origin(from[0], from[1] - .4, from[2]).aim(dx, dy, dz).scale(.45, .45, 1.1);
            glow(RING, .7f * fade, lit, out);
        }
        // Default dash / back ribbon.
        POSE.origin(from[0] + dx * .5, from[1] - .2, from[2] + dz * .5).aim(dx, dy, dz)
                .scale(.18 * fade, .05 * fade, len);
        cel(out, SLAB, Materials.WIND, rgb, light, .85f * fade);
        POSE.origin(from[0] + dx * .5, from[1] - .2, from[2] + dz * .5).aim(dx, dy, dz)
                .scale(.28 * fade, .08 * fade, len);
        glow(SLAB, .45f * fade, lit, out);
    }

    /**
     * Evan (Dec 15, review): the dodges looked like flat lines. Every movement spell now leaves fading afterimages
     * of the mage (like Dash-Slash) and sheds Roar-style pixel puffs in its element along the path. Small for
     * normal magic, a little bigger for Lost Magic. {@code from}/{@code to} are the track points (about hip height).
     */
    public static void dodgeFlair(FxCanvas canvas, double[] from, double[] to, double u, String element, boolean lost,
                                  int rgb, boolean low) {
        double prog = Math.clamp(u, 0, 1);
        float fade = (float) Math.max(0, 1 - Math.max(0, prog - .25) / .75);
        if (fade <= .02f) return;
        // Three ghost silhouettes of the mage in the school's colour (no white-hot core, so schools stay apart).
        double dx = to[0] - from[0], dz = to[2] - from[2];
        int ghost = Materials.lighten(rgb, .15f);
        for (int i = 0; i < 3; i++) {
            double t = .2 + .25 * i;
            double gx = from[0] + dx * t, gy = from[1] - .85, gz = from[2] + dz * t;
            float alpha = fade * (.16f + .1f * i);
            POSE.origin(gx, gy + .95, gz).aim(dx, 0, dz).scale(.5, .72, .25);
            glow(SLAB, alpha, ghost, canvas);
            POSE.origin(gx, gy + 1.6, gz).aim(dx, 0, dz).scale(.4, .4, .4);
            glow(SLAB, alpha, ghost, canvas);
            POSE.origin(gx, gy + .35, gz).aim(dx, 0, dz).scale(.42, .6, .22);
            glow(SLAB, alpha * .8f, ghost, canvas);
        }
        String palette = puffPalette(element);
        int n = low ? 3 : lost ? 8 : 6;
        double size = lost ? .36 : .27;
        for (int i = 0; i < n; i++) {
            double t = n == 1 ? 0 : (double) i / (n - 1);
            double wob = Math.sin(i * 2.3 + prog * 6) * .12;
            Step33Shapes.risingPuff(canvas, palette, rgb, i % 2 == 0,
                    from[0] + (to[0] - from[0]) * t + wob, from[1] - .35 + prog * (.4 + .1 * i),
                    from[2] + (to[2] - from[2]) * t - wob, size * (1 - .4 * t), Math.PI, fade * (1 - .35f * (float) t));
        }
    }

    /** The Roar puff palette for a move element; elements with no palette are shaded from the move's tint. */
    static String puffPalette(String element) {
        if (element == null) return "wind";
        return switch (element) {
            case "fire" -> "fire";
            case "ice" -> "ice";
            case "lightning" -> "lightning";
            case "dark", "shadow" -> "dark";
            case "light" -> "white";
            case "celestial" -> "gold";
            case "iron", "earth", "physical", "gravity" -> "iron";
            case "poison" -> "poison";
            default -> "wind";
        };
    }

    /** True Heavenly Body Magic: Sema: falling celestial meteor boulder with fiery golden corona rings. */
    public static void sema(FxTarget out, Frame fr, double radius, double age, double delay,
                            int rgb, int light) {
        double drop = Math.min(1, age / Math.max(1, delay));
        double post = Math.max(0, age - delay);
        float fade = (float) Math.max(0, 1 - post / 14.0);
        if (fade <= .02f) return;
        fr.at(0, .06, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(Math.max(1.2, radius * (0.4 + 0.6 * drop)), 1,
                Math.max(1.2, radius * (0.4 + 0.6 * drop)));
        glow(RING, .75f * fade, Materials.lighten(rgb, .4f), out);
        double y = (1 - drop * drop) * 8.5 + 1.1;
        fr.at(0, y, 0, B);
        double size = Math.min(2.2, radius * .42) * (age < delay ? 1.0 : 1.0 + post * .05);
        POSE.origin(B[0], B[1], B[2]).aim(Math.cos(age * .2), 0, Math.sin(age * .2)).scale(size);
        cel(out, METEOR, Materials.EARTH, 0x4E4266, light, fade);
        POSE.origin(B[0], B[1], B[2]).aim(0, 1, 0).scale(size * 1.35);
        glow(METEOR, .45f * fade, rgb, out);
    }

    /** Bind Snake: twisting dark-star coils wrapping tightly around the target spot. */
    public static void bindSnake(FxTarget out, Frame fr, double age, double duration, int rgb, int light) {
        double u = Math.min(1, age / Math.max(1, duration));
        float fade = (float) Math.max(0, 1 - Math.max(0, u - .7) / .3);
        if (fade <= .02f) return;
        for (int i = 0; i < 4; i++) {
            double y = .25 + i * .38, a = age * .25 + i * 1.3;
            fr.at(Math.cos(a) * .45, y, Math.sin(a) * .45, A);
            fr.dir(-Math.sin(a), .25, Math.cos(a), B);
            POSE.origin(A[0], A[1], A[2]).aim(B[0], B[1], B[2]).scale(.12, .12, .55);
            cel(out, SPIKE, Materials.DEMON, i % 2 == 0 ? rgb : Materials.lighten(rgb, .3f), light, fade);
        }
    }
}
