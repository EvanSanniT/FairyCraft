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
