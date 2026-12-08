package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/**
 * Step 2.1: cel-shaded low-poly 3D shapes with dark ink outlines, glow accents and trails for the
 * four Misc magics ({@code high_speed}, {@code teleport}, {@code titan}, {@code sensory_link}).
 * Pure allocation-free geometry on the shared {@link MeshFx} toolkit.
 */
public final class Step21Shapes {
    private Step21Shapes() {}

    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], C = new double[3], Z = new double[3];
    private static final double[] RIB = new double[Trails.TRAIL_POINTS * 3];

    private static void norm(double[] v) {
        double l = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (l < 1e-9) return;
        v[0] /= l;
        v[1] /= l;
        v[2] /= l;
    }

    private static void cel(FxTarget out, FxMesh mesh, Materials.Material mat, int lit, int light, boolean clear) {
        float a = clear ? mat.alpha() : 1;
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(a, lit), Materials.argb(a, mat.shade()), light,
                clear ? out.translucent() : out.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
    }

    private static void tail(FxTarget out, double[] h, double[] dir, double back, double width, int rgb, float alpha) {
        if (back < .05) return;
        int n = Trails.TRAIL_POINTS;
        for (int i = 0; i < n; i++)
            for (int k = 0; k < 3; k++) RIB[i * 3 + k] = h[k] - dir[k] * back * i / (n - 1);
        Trails.ribbon(RIB, n, width, rgb, alpha, out.glow());
    }

    // ---- 1. High Speed (Jet) ----

    public static void falconHeavenward(FxTarget out, Frame fr, boolean tell, double reach,
                                        double age, double duration, int tintRgb, int light) {
        if (tell) {
            double u = Math.min(1, age / Math.max(1, duration));
            FxMesh streak = Primitives.crystal(1, .35, 4);
            for (int i = 0; i < 4; i++) {
                double y = -.85 + (i % 2) * .25, x = (i < 2 ? -.35 : .35);
                double z = .4 - u * .9;
                fr.at(x, y, z, A);
                POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.06, .06, .35);
                MeshFx.glow(streak, POSE, Materials.argb((float) (.5 + .35 * u), tintRgb), out.glow());
            }
            return;
        }
        double u = Math.min(1, age / Math.max(1, duration));
        double dash = HeroShapes.snap(age, 3) * Math.max(1.8, Math.min(reach, 4.5));
        float fade = (float) Math.max(0, 1 - Math.max(0, u - .55) / .45);
        if (fade <= .02f) return;

        // Twin swept falcon wings along dash vector + upturned crescent kick at tip.
        FxMesh wing = Primitives.blade(1.15, .32, .05);
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .42, .05, dash * .65, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1] + .18, fr.f[2]).roll(side * .65).scale(1.0);
            cel(out, wing, Materials.HIGH_SPEED, tintRgb, light, true);
            for (int k = 0; k < 3; k++) Z[k] = fr.f[k];
            tail(out, A, Z, Math.min(dash * .8, 2.8), .22, tintRgb, .75f * fade);
        }
        fr.at(0, .3, dash, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.u[0], fr.u[1], fr.u[2]).scale(.85, .85, .55);
        cel(out, Primitives.crescent(.95, Math.PI * .55, .28, .08, 12), Materials.HIGH_SPEED, 0xE8FFF8, light, true);
        FxMesh ring = Primitives.ring(1, .07, 20, 4);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1] + .45, fr.f[2]).scale(.4 + .9 * u);
        MeshFx.glow(ring, POSE, Materials.argb(.65f * fade, tintRgb), out.glow());
    }

    public static void highSpeedRush(FxTarget out, Frame fr, boolean tell, double reach, double width,
                                     double age, double duration, int tintRgb, int light) {
        double len = Math.max(2.0, reach);
        if (tell) {
            for (int side = -1; side <= 1; side += 2) {
                fr.at(side * width * .85, -.6, 0, A);
                fr.at(side * width * .85, -.6, len, B);
                Trails.beam(A[0], A[1], A[2], B[0], B[1], B[2], .05, Materials.argb(.45f, tintRgb), out.glow());
            }
            return;
        }
        double u = Math.min(1, age / Math.max(1, duration));
        float fade = (float) Math.max(0, 1 - Math.max(0, u - .6) / .4);
        if (fade <= .02f) return;

        // Three sonic chevrons spaced along the rush corridor + twin speed rails.
        FxMesh chevron = Primitives.lance(1.0, .28, 6, .18);
        for (int i = 0; i < 3; i++) {
            double z = len * ((i + 1) / 3.2) * HeroShapes.snap(age, 4);
            fr.at(0, 0, z, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(width * .9, width * .75, 1.35);
            cel(out, chevron, Materials.HIGH_SPEED, tintRgb, light, true);
            FxMesh sonic = Primitives.ring(1, .06, 20, 4);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(width * (.7 + .45 * u));
            MeshFx.glow(sonic, POSE, Materials.argb(.6f * fade, 0xE8FFF8), out.glow());
        }
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * width * .75, .15, len * HeroShapes.snap(age, 4), A);
            for (int k = 0; k < 3; k++) Z[k] = fr.f[k];
            tail(out, A, Z, len * .85, .18, tintRgb, .72f * fade);
        }
    }

    // ---- 2. Teleport (Mest) ----

    public static void directLine(FxTarget out, Frame fr, double[] from, double[] to, boolean tell,
                                  double age, double duration, int tintRgb, int light) {
        double u = Math.min(1, age / Math.max(1, duration));
        if (tell) {
            fr.at(0, .1, .55, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(age * .4).scale(.14, .14, .34);
            cel(out, Primitives.crystal(1, .55, 6), Materials.TELEPORT, tintRgb, light, true);
            return;
        }
        float fade = (float) Math.max(0, 1 - Math.max(0, u - .5) / .5);
        if (fade <= .02f) return;

        // Departure warp prism + arrival warp ring + snapping spatial line + dagger slash.
        FxMesh ring = Primitives.ring(1, .08, 24, 4);
        POSE.origin(from[0], from[1], from[2]).axes(fr.r, fr.u, fr.f).scale(.75 * (1 - u * .4));
        MeshFx.glow(ring, POSE, Materials.argb(.7f * fade, tintRgb), out.glow());
        POSE.origin(to[0], to[1], to[2]).axes(fr.r, fr.u, fr.f).scale(.55 + .55 * HeroShapes.snap(age, 3));
        MeshFx.glow(ring, POSE, Materials.argb(.85f * fade, 0xEBF5FB), out.glow());
        Trails.beam(from[0], from[1], from[2], to[0], to[1], to[2], .07 * fade, Materials.argb(.75f * fade, tintRgb), out.glow());

        POSE.origin(to[0], to[1], to[2]).axes(fr.r, fr.u, fr.f).roll(.7).scale(.85);
        cel(out, Primitives.crescent(.8, Math.PI * .5, .22, .06, 12), Materials.TELEPORT, 0xEBF5FB, light, true);
    }

    public static void directLineRescue(FxTarget out, Frame fr, double[] from, double[] to, boolean tell,
                                        double age, double duration, int tintRgb, int light) {
        double u = Math.min(1, age / Math.max(1, duration));
        if (tell) {
            fr.at(0, 0, 2.0, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.f, fr.u).scale(.8 + .25 * Math.sin(age * .5));
            MeshFx.glow(Primitives.ring(1, .06, 24, 4), POSE, Materials.argb(.65f, tintRgb), out.glow());
            return;
        }
        float fade = (float) Math.max(0, 1 - Math.max(0, u - .5) / .5);
        if (fade <= .02f) return;
        FxMesh ring = Primitives.ring(1, .07, 6, 4);
        for (int k = 0; k < 2; k++) {
            double[] pt = k == 0 ? from : to;
            for (int row = 0; row < 2; row++) {
                POSE.origin(pt[0], pt[1] - .4 + row * .8, pt[2]).aim(0, 1, 0).roll(age * .12 * (row == 0 ? 1 : -1))
                        .scale(.85 + .2 * u);
                MeshFx.glow(ring, POSE, Materials.argb(.65f * fade, row == 0 ? tintRgb : 0xEBF5FB), out.glow());
            }
        }
        Trails.beam(from[0], from[1], from[2], to[0], to[1], to[2], .09 * fade,
                Materials.argb(.6f * fade, 0xEBF5FB), out.glow());
    }

    // ---- 3. Titan (Makarov): Partial Limb Enlargement ONLY ----

    public static void giantFist(FxTarget out, Frame fr, boolean tell, double reach,
                                 double age, double duration, int tintRgb, int light) {
        double u = Math.min(1, age / Math.max(1, duration));
        if (tell) {
            // Growing oversized gauntlet pulling back at right shoulder.
            double s = .35 + .45 * u;
            fr.at(.55, -.05, -.15, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.45 * s, .45 * s, .75 * s);
            cel(out, Primitives.slab(1, 1, 1), Materials.TITAN, tintRgb, light, false);
            return;
        }
        double snap = HeroShapes.snap(age, 3);
        double punchReach = Math.max(1.8, Math.min(reach, 5.2)) * snap;
        float fade = (float) Math.max(0, 1 - Math.max(0, u - .65) / .35);
        if (fade <= .02f) return;

        // Forearm shaft from right shoulder into oversized cel fist block + gold knuckle trim.
        fr.at(.38, -.05, punchReach * .48, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.68, .68, punchReach * .82);
        cel(out, Primitives.slab(1, 1, 1), Materials.TITAN, tintRgb, light, false);

        fr.at(.25, -.04, punchReach, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(1.05, .95, 1.05);
        cel(out, Primitives.slab(1, 1, 1), Materials.TITAN, tintRgb, light, false);

        fr.at(.25, -.04, punchReach + .56, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.85, .52, .16);
        cel(out, Primitives.slab(1, 1, 1), Materials.TITAN, 0xF4D03F, light, false);

        FxMesh ring = Primitives.ring(1, .08, 20, 4);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.75 + 1.1 * u);
        MeshFx.glow(ring, POSE, Materials.argb(.68f * fade, 0xFEF9E7), out.glow());
    }

    public static void giantStomp(FxTarget out, Frame fr, double radius, boolean tell,
                                  double age, double duration, int tintRgb, int light) {
        double u = Math.min(1, age / Math.max(1, duration));
        if (tell) {
            fr.at(0, .06, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(radius * (.65 + .35 * u));
            MeshFx.glow(Primitives.ring(1, .05, 28, 4), POSE, Materials.argb(.55f, tintRgb), out.glow());
            return;
        }
        float fade = (float) Math.max(0, 1 - Math.max(0, u - .55) / .45);
        if (fade <= .02f) return;

        // Giant cel boot slamming from +2.6 down onto y=0.35 + shockwave ring to exact radius.
        double drop = 2.6 * (1 - HeroShapes.snap(age, 3));
        fr.at(0, .6 + drop, .2, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(1.05, 1.25, 1.45);
        cel(out, Primitives.slab(1, 1, 1), Materials.TITAN, tintRgb, light, false);
        fr.at(0, .15 + drop, .45, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(1.2, .45, 1.85);
        cel(out, Primitives.slab(1, 1, 1), Materials.TITAN, 0xF4D03F, light, false);

        double waveR = Math.max(.4, radius * HeroShapes.snap(age, 5));
        fr.at(0, .12, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(waveR, waveR, 1);
        MeshFx.glow(Primitives.ring(1, .11, 32, 4), POSE, Materials.argb(.78f * fade, tintRgb), out.glow());
        POSE.scale(waveR * .72, waveR * .72, 1);
        MeshFx.glow(Primitives.ring(1, .06, 28, 4), POSE, Materials.argb(.55f * fade, 0xFEF9E7), out.glow());
    }

    // ---- 4. Sensory Link (Meredy) ----

    public static void maguiltySodomTell(FxTarget out, Frame fr, double u, double age, int tintRgb, int light) {
        FxMesh sword = Primitives.blade(1.1, .15, .04);
        for (int i = -1; i <= 1; i++) {
            double a = i * .45 + Math.sin(age * .25) * .06;
            fr.at(i * .28, .08 + Math.abs(i) * .1, .38, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(a).scale(.85);
            cel(out, sword, Materials.SENSORY_TEAL, tintRgb, light, true);
        }
    }

    public static void maguiltySodom(FxTarget out, Frame fr, double len, double s, double age, int tintRgb, int light) {
        FxMesh sword = Primitives.blade(1.4, .18, .04);
        double z = len * s;
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .28 * (1 - s * .65), Math.sin(age * .35 + side) * .06, z, A);
            for (int k = 0; k < 3; k++) Z[k] = fr.f[k];
            norm(Z);
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).roll(side * .5 + age * .15).scale(1.0);
            cel(out, sword, Materials.SENSORY_TEAL, tintRgb, light, true);
            MeshFx.glow(sword, POSE, Materials.argb(.32f, 0xE8FFFF), out.glow());
            tail(out, A, Z, Math.min(z, 2.2), .18, 0x8E44AD, .7f);
        }
    }

    public static void maguiltyRays(FxTarget out, Frame fr, double radius, boolean tell,
                                    double age, double duration, int tintRgb, int light) {
        if (tell) {
            fr.at(0, .06, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(radius);
            MeshFx.glow(Primitives.ring(1, .06, 28, 4), POSE, Materials.argb(.55f, tintRgb), out.glow());
            return;
        }
        // Overhead summoning sigil drops 3 waves of golden blades across the aimed disk.
        fr.at(0, 5.2, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).roll(age * .15).scale(radius * .78);
        MeshFx.glow(Primitives.ring(1, .08, 24, 4), POSE, Materials.argb(.7f, tintRgb), out.glow());

        FxMesh blade = Primitives.blade(1.2, .14, .035);
        int rays = 10;
        for (int i = 0; i < rays; i++) {
            double ang = i * 2 * Math.PI / rays + .4;
            double r = radius * (.22 + .72 * ((i * 37 % 10) / 10.0));
            double fallT = (age + (i % 3) * 3.0) % 10.0;
            double fallU = fallT / 10.0;
            double x = Math.cos(ang) * r, z = Math.sin(ang) * r;
            double y = 5.0 * (1 - fallU);
            fr.at(x, y, z, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, -1, .15).roll(ang).scale(1.0);
            cel(out, blade, Materials.SENSORY_RAY, tintRgb, light, true);
            if (fallU > .72) {
                fr.at(x, .08, z, B);
                POSE.origin(B[0], B[1], B[2]).aim(0, 1, 0).scale(.35 + .4 * (fallU - .72));
                MeshFx.glow(Primitives.ring(1, .05, 12, 4), POSE, Materials.argb(.65f, tintRgb), out.glow());
            }
        }
    }
}
