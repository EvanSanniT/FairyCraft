package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/**
 * Fire Dragon's Wing Attack: two sweeping arcs of cel-shaded flame swung from both arms that cross
 * sharply in front of the Slayer and launch forward along the lane, shedding fire feathers and sparks.
 * Original procedural geometry only.
 */
public final class WingAttackShapes {
    private WingAttackShapes() {}

    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3];
    private static final int ARC_SEGMENTS = 12;
    private static final double[] RIBBON_L = new double[3 * (ARC_SEGMENTS + 1)];
    private static final double[] RIBBON_R = new double[3 * (ARC_SEGMENTS + 1)];
    private static final FxMesh WING_ARC = Primitives.crescent(.72, 1.38, .44, .18, 12);
    private static final FxMesh FEATHER = Primitives.lance(1, .28, 5, .2);
    private static final FxMesh RING = Primitives.ring(1, .07, 24, 4);
    private static final FxMesh FLARE = Primitives.star(4, .34);

    private static final int CORE = 0xFFF7C8, HOT = 0xFFD24A, ORANGE = 0xFF7B1F, DEEP = 0xB82914;

    public static void draw(FxCanvas c, Frame f, boolean tell, double len, double age, double duration,
                            int rgb, boolean low) {
        int main = rgb == 0 ? ORANGE : rgb;
        int shade = Materials.darken(main, .55f);
        int light = c.light();
        if (tell) {
            double u = Math.min(1, age / Math.max(1, duration));
            float glowAlpha = (float) (.45 + .45 * u);
            for (int side = -1; side <= 1; side += 2) {
                double sx = side * (.68 + .55 * u), sy = -.12 + .18 * u, sz = .1 - .25 * u;
                f.at(sx, sy, sz, A);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f)
                        .roll(side * (.55 + .45 * u)).scale(.45 + .4 * u, .42 + .32 * u, .55 + .35 * u);
                MeshFx.body(WING_ARC, POSE, Step33Shapes.DRAGON_FIRE.tile(),
                        Materials.argb(.9f, main), Materials.argb(.9f, shade), light, c.translucent());
                MeshFx.outline(WING_ARC, POSE, MeshFx.outlineWidth(.024f, POSE), Materials.INK, c.ink());
                MeshFx.glow(WING_ARC, POSE, Materials.argb(glowAlpha * .6f, HOT), c.glow());
                int puffs = low ? 2 : 4;
                for (int i = 0; i < puffs; i++) {
                    double frac = (age * .15 + i / (double) puffs) % 1;
                    f.at(sx + side * (.15 + .35 * frac), sy + .25 * frac, sz + .15 * frac, B);
                    Step33Shapes.risingPuff(c, "fire", main, i == 0, B[0], B[1], B[2], .22 + .14 * u,
                            Math.PI + side * .45, (float) ((1 - frac) * .9));
                }
            }
            return;
        }

        double progress = Math.clamp(age / Math.max(1, duration), 0, 1);
        float fade = (float) Math.clamp(1.35 - progress * 1.15, 0, 1);
        if (fade <= .02f) return;

        // Sweep phase: arms swing inward from ±2.1 wide to cross in an X right in front of the Slayer,
        // then blast straight forward down the lane as twin crossing wing arcs.
        double swing = Math.min(1, age / 5.5);
        double ease = 1 - Math.pow(1 - swing, 3);
        double crossZ = Math.max(1.2, Math.min(len, 1.4 + len * Math.max(0, (age - 1.0) / Math.max(1, duration - 1.5))));

        for (int side = -1; side <= 1; side += 2) {
            double[] ribbon = side < 0 ? RIBBON_L : RIBBON_R;
            for (int k = 0; k <= ARC_SEGMENTS; k++) {
                double t = k / (double) ARC_SEGMENTS;
                // Each wing sweeps from wide outside shoulder inward across the center line into the opposite side.
                double sweepAng = side * (1.28 - ease * 1.85) + side * (t - .5) * 1.15;
                double arcR = 1.65 + 1.15 * Math.sin(t * Math.PI) * (.55 + .45 * ease);
                double px = Math.sin(sweepAng) * arcR + side * (.55 - 1.05 * ease);
                double py = -.18 + .55 * Math.sin(t * Math.PI) + side * (.22 * (t - .5));
                double pz = .4 + crossZ * (.32 + .68 * t) + Math.cos(sweepAng) * .45;
                f.at(px, py, pz, A);
                ribbon[k * 3] = A[0];
                ribbon[k * 3 + 1] = A[1];
                ribbon[k * 3 + 2] = A[2];
            }
            Trails.ribbon(ribbon, ARC_SEGMENTS + 1, .95 * fade, DEEP, .42f * fade, c.glow());
            Trails.ribbon(ribbon, ARC_SEGMENTS + 1, .62 * fade, main, .72f * fade, c.glow());
            Trails.ribbon(ribbon, ARC_SEGMENTS + 1, .28 * fade, CORE, .95f * fade, c.glow());

            // Cel-shaded wing crescent leading the flame arc.
            double headX = side * (.95 - 1.25 * ease);
            double headY = .02 + side * .12 * ease;
            double headZ = Math.max(.9, crossZ);
            f.at(headX, headY, headZ, A);
            POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f)
                    .roll(side * (.65 - 1.25 * ease))
                    .scale(1.05 + .45 * ease, .92 + .25 * ease, 1.35 + .55 * ease);
            MeshFx.body(WING_ARC, POSE, Step33Shapes.DRAGON_FIRE.tile(),
                    Materials.argb(fade, main), Materials.argb(fade, shade), light,
                    fade > .95f ? c.solid() : c.translucent());
            MeshFx.outline(WING_ARC, POSE, MeshFx.outlineWidth(.026f, POSE), Materials.INK, c.ink());
            POSE.scale(.72 + .3 * ease, .62, 1.05 + .35 * ease);
            MeshFx.glow(WING_ARC, POSE, Materials.argb(.75f * fade, HOT), c.glow());

            // Flame wing feathers fanning out along each sweeping blade.
            int feathers = low ? 3 : 6;
            for (int i = 0; i < feathers; i++) {
                double frac = (i + .5) / feathers;
                int idx = Math.min(ARC_SEGMENTS, (int) (frac * ARC_SEGMENTS)) * 3;
                double fx = ribbon[idx], fy = ribbon[idx + 1], fz = ribbon[idx + 2];
                f.dir(side * (.65 - .35 * frac), .25 * (i % 2 == 0 ? 1 : -1), -.75, B);
                POSE.origin(fx, fy, fz).aim(B[0], B[1], B[2]).roll(age * .15 + i).scale(.18 * fade, .18 * fade, .95 * fade);
                MeshFx.body(FEATHER, POSE, Step33Shapes.DRAGON_FIRE.tile(),
                        Materials.argb(fade, i % 2 == 0 ? HOT : main),
                        Materials.argb(fade, DEEP), light, c.translucent());
                MeshFx.outline(FEATHER, POSE, MeshFx.outlineWidth(.018f, POSE), Materials.INK, c.ink());
                Step33Shapes.risingPuff(c, "fire", main, i % 3 == 0, fx, fy, fz,
                        .32 + .18 * (i % 2), Math.PI, fade * .88f);
            }
        }

        // Fiery X-cross impact burst right where the two wings cross in front of the Slayer.
        if (swing >= .55) {
            double burstU = Math.clamp((swing - .55) / .45 + progress * .45, 0, 1);
            float burstA = (float) Math.max(0, 1 - burstU) * fade;
            f.at(0, .05, Math.min(len, 2.2 + crossZ * .25), A);
            POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .22).scale(.65 + 1.85 * burstU);
            MeshFx.glow(RING, POSE, Materials.argb(.85f * burstA, HOT), c.glow());
            POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(-age * .18).scale(1.1 + 1.4 * burstU, 1.1 + 1.4 * burstU, .05);
            MeshFx.glow(FLARE, POSE, Materials.argb(.72f * burstA, CORE), c.glow());
        }
    }
}
