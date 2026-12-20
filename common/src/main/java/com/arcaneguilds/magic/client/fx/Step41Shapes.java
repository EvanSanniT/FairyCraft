package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/**
 * Step 4.1 hero visuals for Fire, Gravity, Titan, and school-specific Take Over presets
 * ({@code beast_takeover}, {@code animal_soul_takeover}, {@code demon_takeover}).
 * Original procedural low-poly geometry with cel shading, dark ink outlines (skipped on
 * fading translucent geometry), zero vanilla particles, zero terrain changes, and
 * reduced-motion ({@code low}) scaling.
 */
public final class Step41Shapes {
    private Step41Shapes() {}

    private static final double TAU = Math.PI * 2;
    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], C = new double[3], D = new double[3],
            Z = new double[3];
    private static final double[] RIB = new double[Trails.TRAIL_POINTS * 3];

    // Cached low-poly primitives.
    private static final FxMesh ORB = Primitives.sphere(1, 1);
    private static final FxMesh LANCE = Primitives.lance(1.2, .32, 6, .24);
    private static final FxMesh CRYSTAL = Primitives.crystal(1, .38, 5);
    private static final FxMesh PRISM = Primitives.prism(5, .72);
    private static final FxMesh SLAB = Primitives.slab(1, 1, 1);
    private static final FxMesh RING = Primitives.ring(1, .075, 26, 4);
    private static final FxMesh THIN_RING = Primitives.ring(1, .048, 24, 4);
    private static final FxMesh STAR4 = Primitives.star(4, .34);
    private static final FxMesh STAR6 = Primitives.star(6, .4);
    private static final FxMesh ARC = Primitives.crescent(.85, 1.32, .32, .12, 10);
    private static final FxMesh BLADE = Primitives.blade(1.15, .36, .08);

    private static void norm(double[] v) {
        double l = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (l < 1e-9) return;
        v[0] /= l; v[1] /= l; v[2] /= l;
    }

    private static void ribbonBack(FxTarget out, double[] head, double[] dir, double back, double width,
                                   int rgb, float alpha) {
        if (back < .05 || alpha <= .02f) return;
        int n = Trails.TRAIL_POINTS;
        for (int i = 0; i < n; i++)
            for (int k = 0; k < 3; k++) RIB[i * 3 + k] = head[k] - dir[k] * back * i / (n - 1);
        Trails.ribbon(RIB, n, width, rgb, alpha, out.glow());
    }

    private static void celInk(FxCanvas c, FxMesh m, Material mat, int lit, int shade, float alpha, float outline) {
        MeshFx.body(m, POSE, mat.tile(), Materials.argb(alpha, lit), Materials.argb(alpha, shade),
                c.light(), alpha > .96f ? c.solid() : c.translucent());
        if (alpha >= .48f)
            MeshFx.outline(m, POSE, MeshFx.outlineWidth(outline, POSE), Materials.INK, c.ink());
    }

    private static void beam(FxTarget out, double[] a, double[] b, double width, int argb) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4) return;
        RIB[0] = a[0]; RIB[1] = a[1]; RIB[2] = a[2];
        RIB[3] = b[0]; RIB[4] = b[1]; RIB[5] = b[2];
        Trails.ribbon(RIB, 2, width, argb & 0xFFFFFF, ((argb >>> 24) & 0xFF) / 255f, out.glow());
    }

    // ---- 1. Fire Family ----

    /** Purple Rain: staggered arcing volley of 5 purple flame bullets with thick trails & licking flame tongues. */
    public static void purpleRain(FxCanvas c, Frame fr, boolean tell, double len, double s, double age,
                                  int tintRgb, boolean low) {
        int vivid = tintRgb == 0 ? 0xB04BFF : tintRgb;
        int deep = 0x5B189A, hot = 0xFFE299, mag = 0xEA6CFF;
        if (tell) {
            for (int i = 0; i < (low ? 3 : 5); i++) {
                double a = (i - 2) * .36;
                fr.at(Math.sin(a) * .72, .25 + Math.cos(a) * .22, .35 + (i % 2) * .12, A);
                POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(age * .25 + i).scale(.14 + .1 * s);
                celInk(c, ORB, Materials.PURPLE_FLAME, mag, deep, (float) Math.clamp(.5 + .5 * s, 0, 1), .024f);
                MeshFx.glow(ORB, POSE, Materials.argb(.75f, hot), c.glow());
            }
            return;
        }
        double reach = Math.max(4, len);
        int count = low ? 3 : 5;
        float fade = (float) Math.clamp(1.25 - s * .65, 0, 1);
        for (int i = 0; i < count; i++) {
            double idx = count == 1 ? 0 : (i - (count - 1) * .5);
            double lag = i * .085;
            double p = Math.clamp((s - lag * .45) / (1 - lag * .25), 0, 1.05);
            if (p <= .02 || p >= 1.02) continue;
            double z = reach * Math.min(1, p);
            double side = idx * .78 * Math.sin(p * Math.PI * .92);
            double arcY = (.55 + Math.abs(idx) * .28) * Math.sin(p * Math.PI) - .12 * p;
            fr.at(side, arcY, z, A);
            fr.dir(idx * .18 * Math.cos(p * Math.PI), Math.cos(p * Math.PI) * .35, 1, D);
            norm(D);

            // Teardrop cel-shaded purple fireball + glowing hot gold nose core + trailing flame wisps.
            double pulse = 1 + .1 * Math.sin(age * 1.4 + i * 2.1);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.28 * pulse, .28 * pulse, .48 * pulse);
            celInk(c, LANCE, Materials.PURPLE_FLAME, i % 2 == 0 ? vivid : mag, deep, fade, .026f);
            POSE.origin(A[0] + D[0] * .12, A[1] + D[1] * .12, A[2] + D[2] * .12).scale(.14 * pulse);
            MeshFx.glow(ORB, POSE, Materials.argb(.95f * fade, hot), c.glow());

            // Two licking flame fins behind each bullet.
            for (int f = -1; f <= 1; f += 2) {
                POSE.origin(A[0] - D[0] * .28, A[1] - D[1] * .28, A[2] - D[2] * .28)
                        .aim(-D[0], -D[1], -D[2]).roll(age * .4 + i + f * 1.4)
                        .scale(.14, .1, .58 + .15 * Math.sin(age * 2 + i));
                celInk(c, CRYSTAL, Materials.PURPLE_FLAME, f > 0 ? mag : vivid, deep, fade * .9f, .018f);
            }

            // Thick dual-layer flame ribbon so every bullet in the volley reads cleanly from 20+ blocks.
            double back = Math.min(z + .4, 2.3);
            ribbonBack(c, A, D, back, .34 * fade, vivid, .68f * fade);
            ribbonBack(c, A, D, back * .85, .14 * fade, hot, .92f * fade);

            if (!low) {
                Step33Shapes.risingPuff(c, "wind", vivid, i % 2 == 0, A[0] - D[0] * .4, A[1], A[2] - D[2] * .4,
                        .34, Math.PI, .72f * fade);
            }
        }
        // Impact splash & sticky purple flame licks at the target.
        if (s >= .55) {
            double impU = Math.clamp((s - .55) / .45, 0, 1);
            float impA = (float) (1 - impU * .65);
            fr.at(0, -.15, reach, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(age * .22).scale(.65 + 1.4 * impU);
            MeshFx.glow(STAR6, POSE, Materials.argb(.8f * impA, hot), c.glow());
            fr.at(0, -1.35, reach, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(.6 + 1.9 * impU);
            MeshFx.glow(RING, POSE, Materials.argb(.75f * impA, vivid), c.glow());
            for (int i = 0; i < (low ? 3 : 6); i++) {
                double a = i * TAU / (low ? 3 : 6) + age * .08;
                fr.at(Math.cos(a) * .75, .1 + .55 * Math.sin(impU * Math.PI + i), reach + Math.sin(a) * .65, B);
                Step33Shapes.risingPuff(c, "wind", vivid, i % 2 == 0, B[0], B[1], B[2], .42, Math.PI, impA * .82f);
            }
        }
    }

    /** Fire Blast: real layered roaring fire (white-yellow core, orange & red flickering flame licks, embers — NO solid shell!). */
    public static void fireBlast(FxCanvas c, Frame fr, boolean tell, double len, double s, double age,
                                 int tintRgb, boolean low) {
        int orange = 0xFF6E12, red = 0xC9210A, gold = 0xFFD84D, core = 0xFFFCE0;
        if (tell) {
            double open = .35 + .65 * s;
            float a = (float) (.5 + .5 * s);
            fr.at(0, .05, .5, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.26 * open);
            MeshFx.glow(ORB, POSE, Materials.argb(a * .95f, core), c.glow());
            Step33Shapes.risingPuff(c, "fire", orange, true, A[0], A[1], A[2], .68 * open, Math.PI, a);
            Step33Shapes.risingPuff(c, "wind", red, false, A[0], A[1] + .1, A[2] - .1, .52 * open, Math.PI, a * .85f);
            POSE.scale(.68 * open);
            MeshFx.glow(THIN_RING, POSE, Materials.argb(.65f * a, gold), c.glow());
            return;
        }
        double reach = Math.max(4, len);
        double front = Math.min(reach, Math.max(1.8, reach * Math.min(1, s * 1.45)));
        float fade = (float) Math.clamp(1.28 - s * .9, 0, 1);
        fr.at(0, 0, front, A);
        fr.dir(0, 0, 1, D);

        // Hot incandescent white-yellow core (tight glow only — zero oversized sphere shell or ink outline!).
        double flicker = 1 + .15 * Math.sin(age * 2.1);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.26 * flicker);
        MeshFx.glow(ORB, POSE, Materials.argb(.95f * fade, core), c.glow());
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.44 * flicker);
        MeshFx.glow(ORB, POSE, Materials.argb(.48f * fade, gold), c.glow());

        // Layered tapering fire ribbon trail: bright gold core -> fiery orange -> deep red outer wash.
        double back = Math.min(front + .5, 4.0);
        ribbonBack(c, A, D, back, 1.05 * fade, red, .52f * fade);
        ribbonBack(c, A, D, back * .92, .68 * fade, orange, .74f * fade);
        ribbonBack(c, A, D, back * .75, .28 * fade, gold, .92f * fade);

        // Roaring layered pixel flame licks swirling around the core & tapering backward (orange inner, red outer).
        Step33Shapes.risingPuff(c, "fire", orange, true, A[0], A[1], A[2], 1.24 * flicker, Math.PI, fade);
        for (int k = 0; k < 3; k++) {
            double ca = age * .48 + k * TAU / 3;
            fr.at(Math.cos(ca) * .26, Math.sin(ca) * .26, Math.max(.35, front - .12 - k * .14), B);
            Step33Shapes.risingPuff(c, k == 2 ? "wind" : "fire", k == 2 ? red : orange, k == 0,
                    B[0], B[1], B[2], 1.05 * flicker, Math.PI + Math.sin(ca) * .22, fade);
        }
        int licks = low ? 7 : 12;
        for (int i = 0; i < licks; i++) {
            double frac = i / (double) licks;
            double spin = age * .42 + i * 2.39996;
            double spread = (.22 + .36 * frac) * (1 - frac * .32);
            double pz = Math.max(.35, front - frac * Math.min(front, 3.6));
            double px = Math.cos(spin) * spread + Math.sin(age * .9 + i) * .12;
            double py = Math.sin(spin) * spread + frac * .22;
            fr.at(px, py, pz, B);
            double sz = (1.02 - frac * .52) * (.85 + .25 * Math.sin(age * 1.4 + i * 1.7));
            // Inner orange flame billows near head, transitioning to deep flickering red licks further back.
            if (i % 3 == 0) {
                Step33Shapes.risingPuff(c, "wind", red, i % 2 == 0, B[0], B[1], B[2], sz * 1.05,
                        Math.PI + Math.sin(spin) * .28, fade * (.92f - .28f * (float) frac));
            } else {
                Step33Shapes.risingPuff(c, "fire", i % 2 == 0 ? orange : gold, i % 2 == 0, B[0], B[1], B[2], sz,
                        Math.PI + Math.cos(spin) * .22, fade * (.95f - .25f * (float) frac));
            }
        }

        // Flying glowing embers peeling upward and backward off the blaze.
        int embers = low ? 4 : 8;
        for (int i = 0; i < embers; i++) {
            double ef = ((age * .12 + MoveShapes.hash(i, 31)) % 1.0);
            double ang = i * 2.39996 + age * .18;
            double ez = Math.max(.4, front - .35 - ef * 3.4);
            double ex = Math.cos(ang) * (.35 + ef * .85);
            double ey = Math.sin(ang) * (.28 + ef * .6) + ef * .55;
            fr.at(ex, ey, ez, B);
            POSE.origin(B[0], B[1], B[2]).axes(fr.r, fr.u, fr.f).scale(.085 * (1 - ef * .4));
            MeshFx.glow(ORB, POSE, Materials.argb(fade * (1 - (float) ef * .5f), i % 2 == 0 ? core : orange), c.glow());
        }

        // Heavy detonation burst on impact.
        if (s >= .52) {
            double impU = Math.clamp((s - .52) / .48, 0, 1);
            float flashA = (float) (1 - impU);
            fr.at(0, 0, reach, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(impU * 1.4).scale(1.15 + 2.5 * impU);
            MeshFx.glow(STAR6, POSE, Materials.argb(.9f * flashA, core), c.glow());
            fr.at(0, -1.35, reach, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(.9 + 3.1 * impU);
            MeshFx.glow(RING, POSE, Materials.argb(.82f * flashA, orange), c.glow());
        }
    }

    /** Blue Fire cold-frost impact overlay — keeps PR #143 blue pixel flame puffs completely intact! */
    public static void blueFireFrost(FxCanvas c, Frame fr, double len, double s, double age, boolean low) {
        if (s < .5) return;
        double reach = Math.max(4, len);
        double impU = Math.clamp((s - .5) / .5, 0, 1);
        float fade = (float) Math.clamp(1.2 - impU * .75, .35, 1);
        int frostLit = 0x7CEBFF, frostCore = 0xEAFBFF, frostEdge = 0x1A6EB8;
        PilotIceShapes.frostDecal(c, fr, 0, -1.4, reach, 1.3 + .65 * Math.min(1, impU * 1.8), age,
                frostLit, frostCore, frostEdge, fade * .85f);
        PilotIceShapes.frostMist(c, fr, 0, -1.4, reach, 1.1 + .5 * impU, age, low ? 3 : 6, frostLit, fade * .75f);
        for (int i = 0; i < (low ? 3 : 6); i++) {
            double a = i * TAU / (low ? 3 : 6) + impU * .8;
            double r = .55 + impU * .9;
            fr.at(Math.cos(a) * r, -.55 + Math.sin(impU * Math.PI) * .9, reach + Math.sin(a) * r, B);
            POSE.origin(B[0], B[1], B[2]).axes(fr.r, fr.u, fr.f).roll(a + age * .2).scale(.11, .16, .11);
            celInk(c, CRYSTAL, Materials.ICE, frostCore, frostEdge, fade, .016f);
        }
    }

    private static final int[] RAINBOW = {
        0xFF2B2B, 0xFF7D1A, 0xFFE633, 0x35D94A, 0x26A8FF, 0x4E4DFF, 0xC642FF
    };

    private static int rainbowColor(double t) {
        double p = ((t % 1.0) + 1.0) % 1.0 * RAINBOW.length;
        int i0 = ((int) p) % RAINBOW.length, i1 = (i0 + 1) % RAINBOW.length;
        float f = (float) (p - Math.floor(p));
        int c0 = RAINBOW[i0], c1 = RAINBOW[i1];
        int r = (int) (((c0 >> 16) & 0xFF) * (1 - f) + ((c1 >> 16) & 0xFF) * f);
        int g = (int) (((c0 >> 8) & 0xFF) * (1 - f) + ((c1 >> 8) & 0xFF) * f);
        int b = (int) ((c0 & 0xFF) * (1 - f) + (c1 & 0xFF) * f);
        return (r << 16) | (g << 8) | b;
    }

    /**
     * Rainbow Fire: Stink Flame — vibrant flames cycling continuously through all rainbow colours
     * around the ground ring, with the stink as a thin, wispy yellow-green haze drifting on top.
     */
    public static void stinkFlame(FxCanvas c, Frame fr, double radius, double age, double life, boolean low) {
        if (age > life) return;
        double rise = HeroShapes.snap(age, 4);
        double fade = age > life - 8 ? Math.max(.35, (life - age) / 8) : Math.min(1, age / 3);

        // Segmented rainbow glowing ground ring.
        int segs = low ? 14 : 21;
        for (int i = 0; i < segs; i++) {
            double a0 = i * TAU / segs, a1 = (i + 1) * TAU / segs;
            int rgb = rainbowColor(i / (double) segs + age * .07);
            fr.at(Math.cos(a0) * radius, .07, Math.sin(a0) * radius, A);
            fr.at(Math.cos(a1) * radius, .07, Math.sin(a1) * radius, B);
            beam(c, A, B, .2 * rise, Materials.argb((float) (.88 * fade), rgb));
        }

        // Layered flickering rainbow pixel flames ringing the perimeter (no solid yellow spikes!).
        int n = low ? 12 : 18;
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n + age * .025;
            double hueShift = i / (double) n + age * .075;
            int baseRgb = rainbowColor(hueShift);
            int tipRgb = rainbowColor(hueShift + .12);
            double flicker = .82 + .32 * Math.sin(age * .85 + i * 1.9);
            double bx = Math.cos(a) * radius * .92, bz = Math.sin(a) * radius * .92;
            // Hot pale base puff + vivid mid flame + flickering rainbow tip.
            fr.at(bx, .28 * rise, bz, A);
            Step33Shapes.risingPuff(c, "wind", 0xFFF6C8, i % 2 == 0, A[0], A[1], A[2], .48 * rise, Math.PI, (float) (.78 * fade));
            fr.at(bx, (.68 + .15 * flicker) * rise, bz, A);
            Step33Shapes.risingPuff(c, "wind", baseRgb, i % 2 == 0, A[0], A[1], A[2], .78 * rise * flicker, Math.PI, (float) fade);
            fr.at(bx, (1.28 + .22 * flicker) * rise, bz, A);
            Step33Shapes.risingPuff(c, "wind", tipRgb, i % 3 == 0, A[0], A[1], A[2], .56 * rise * flicker,
                    Math.PI + Math.sin(age * .7 + i) * .22, (float) (.9 * fade));
        }

        // Thin, wispy stink haze drifting gently ON TOP of the rainbow flames (secondary read, never poison blobs).
        int wisps = low ? 4 : 7;
        for (int i = 0; i < wisps; i++) {
            double a = MoveShapes.hash(i, 3) * TAU + age * .04;
            double r = Math.sqrt(MoveShapes.hash(i, 5)) * radius * .72;
            double wave = (age * .045 + MoveShapes.hash(i, 7)) % 1.0;
            double y = 1.72 + wave * .92;
            fr.at(Math.cos(a) * r, y, Math.sin(a) * r, B);
            Step33Shapes.risingPuff(c, "wind", 0xC6E05A, false, B[0], B[1], B[2],
                    (.55 + .22 * wave) * rise, Math.PI, (float) (.26 * fade * (1 - wave * .45)));
        }
    }

    /** Lightning Flame Dragon's Brilliant Flame: roaring layered fire fused with crackling cyan-gold lightning (no urchin shell!). */
    public static void lightningFlameBrilliant(FxCanvas c, Frame fr, boolean tell, double len, double s,
                                               double age, boolean low) {
        int fire = 0xFF7D1A, red = 0xCC220A, gold = 0xFFE35C, core = 0xFFFCE0, bolt = 0x9CEBFF;
        if (tell) {
            double open = .35 + .65 * s;
            float a = (float) (.5 + .5 * s);
            fr.at(0, 0, .5, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.28 * open);
            MeshFx.glow(ORB, POSE, Materials.argb(a, core), c.glow());
            Step33Shapes.risingPuff(c, "fire", fire, true, A[0], A[1], A[2], .68 * open, Math.PI, a);
            fr.at(.32, .3, .5, B);
            crackle(c, A, B, (long) (age * 1.5), .5f + .5f * (float) s, low);
            return;
        }
        double reach = Math.max(5, len);
        double front = Math.min(reach, Math.max(1.8, reach * Math.min(1, s * 1.38)));
        float fade = (float) Math.clamp(1.25 - s * .85, 0, 1);
        double flicker = 1 + .16 * Math.sin(age * 2.2);
        fr.at(0, 0, front, A);
        fr.dir(0, 0, 1, D);

        // Hot white-yellow core + layered orange & deep red roaring flame licks (zero oversized ball/spikes).
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.26 * flicker);
        MeshFx.glow(ORB, POSE, Materials.argb(.95f * fade, core), c.glow());
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.42 * flicker);
        MeshFx.glow(ORB, POSE, Materials.argb(.48f * fade, gold), c.glow());
        Step33Shapes.risingPuff(c, "fire", fire, true, A[0], A[1], A[2], 1.18 * flicker, Math.PI, fade);
        for (int k = 0; k < 3; k++) {
            double ca = age * .5 + k * TAU / 3;
            fr.at(Math.cos(ca) * .22, Math.sin(ca) * .22, Math.max(.35, front - .15 - k * .12), B);
            Step33Shapes.risingPuff(c, k == 0 ? "wind" : "fire", k == 0 ? red : fire, k % 2 == 0,
                    B[0], B[1], B[2], .96 * flicker, Math.PI + Math.sin(ca) * .2, fade);
        }

        int licks = low ? 6 : 10;
        for (int i = 0; i < licks; i++) {
            double frac = i / (double) licks;
            double spin = age * .48 + i * 2.39996;
            double pz = Math.max(.35, front - frac * Math.min(front, 3.4));
            fr.at(Math.cos(spin) * (.22 + .3 * frac), Math.sin(spin) * (.22 + .3 * frac), pz, B);
            double sz = (0.98 - frac * .48) * flicker;
            if (i % 3 == 0) {
                Step33Shapes.risingPuff(c, "wind", red, false, B[0], B[1], B[2], sz, Math.PI, fade * (.9f - .25f * (float) frac));
            } else {
                Step33Shapes.risingPuff(c, "fire", i % 2 == 0 ? fire : gold, i % 2 == 0, B[0], B[1], B[2], sz,
                        Math.PI, fade * (.94f - .24f * (float) frac));
            }
        }

        // Embers + crackling cyan-gold lightning arcs curling around the blazing flame core.
        for (int i = 0; i < (low ? 3 : 6); i++) {
            double ef = ((age * .14 + MoveShapes.hash(i, 41)) % 1.0);
            double ang = i * 2.39996 + age * .25;
            fr.at(Math.cos(ang) * (.38 + ef * .75), Math.sin(ang) * (.3 + ef * .6) + ef * .4,
                    Math.max(.4, front - .3 - ef * 3.0), B);
            POSE.origin(B[0], B[1], B[2]).axes(fr.r, fr.u, fr.f).scale(.085 * (1 - ef * .35));
            MeshFx.glow(ORB, POSE, Materials.argb(fade * (1 - (float) ef * .45f), i % 2 == 0 ? bolt : core), c.glow());
        }
        // Evan (Dec 19): the lightning read as gold rods. Now thin, white-hot jagged bolts with a cyan halo and
        // forks, no ink outline, re-struck every 2 ticks so they flicker like real lightning around the fire.
        long step = (long) (age / 2);
        int arcs = low ? 3 : 5;
        for (int i = 0; i < arcs; i++) {
            if (MoveShapes.hash(step * 7 + i, 91) < .2) continue;   // a bolt now and then skips a strike
            double ang = TAU * MoveShapes.hash(step * 7 + i, 92) + i * TAU / arcs;
            double r0 = .3 + .25 * MoveShapes.hash(step * 7 + i, 93);
            fr.at(Math.cos(ang) * r0, Math.sin(ang) * r0, front + .2, B);
            double back = 1.2 + 2.0 * MoveShapes.hash(step * 7 + i, 94);
            fr.at(Math.cos(ang + .7) * (r0 + .45), Math.sin(ang + .7) * (r0 + .45), Math.max(.4, front - back), C);
            crackle(c, B, C, step * 7 + i, fade, low);
        }
        ribbonBack(c, A, D, Math.min(front + .4, 3.6), .92 * fade, red, .48f * fade);
        ribbonBack(c, A, D, Math.min(front + .4, 3.3), .58 * fade, fire, .72f * fade);
        ribbonBack(c, A, D, Math.min(front + .4, 2.8), .22 * fade, gold, .92f * fade);
    }

    private static final double[] BOLT_PTS = new double[13 * 3], BOLT_SIDE = new double[3], BOLT_UP = new double[3];

    /**
     * A real lightning bolt from {@code from} to {@code to}: a sharp zig-zag of thin white-hot glow segments inside a
     * wider cyan halo, with one or two short forks. Glow only (no ink outline), so it reads as light, not a rod.
     */
    static void crackle(FxCanvas c, double[] from, double[] to, long seed, float alpha, boolean low) {
        double dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < .15 || alpha <= .02f) return;
        // Two directions across the bolt for the zig-zag.
        BOLT_SIDE[0] = dz; BOLT_SIDE[1] = 0; BOLT_SIDE[2] = -dx;
        double sl = Math.sqrt(BOLT_SIDE[0] * BOLT_SIDE[0] + BOLT_SIDE[2] * BOLT_SIDE[2]);
        if (sl < 1e-6) { BOLT_SIDE[0] = 1; sl = 1; }
        for (int k = 0; k < 3; k++) BOLT_SIDE[k] /= sl;
        BOLT_UP[0] = (dy * BOLT_SIDE[2] - dz * BOLT_SIDE[1]) / len;
        BOLT_UP[1] = (dz * BOLT_SIDE[0] - dx * BOLT_SIDE[2]) / len;
        BOLT_UP[2] = (dx * BOLT_SIDE[1] - dy * BOLT_SIDE[0]) / len;
        int n = Math.clamp((int) (len * 3.2), 4, low ? 8 : 12);
        double amp = Math.min(.32, .08 + len * .06);
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            double env = i == 0 || i == n ? 0 : 1;   // sharp kinks all along, pinned at both ends
            double ox = (MoveShapes.hash(seed * 31 + i, 1) - .5) * 2 * amp * env;
            double oy = (MoveShapes.hash(seed * 31 + i, 2) - .5) * 2 * amp * env;
            for (int k = 0; k < 3; k++)
                BOLT_PTS[i * 3 + k] = from[k] + (to[k] - from[k]) * t + BOLT_SIDE[k] * ox + BOLT_UP[k] * oy;
        }
        int core = 0xFFFFFF, halo = 0x7FE6FF, deep = 0x3D8BFF;
        for (int i = 0; i < n; i++) {
            segment(c, BOLT_PTS, i, i + 1, .11, Materials.argb(.22f * alpha, deep));
            segment(c, BOLT_PTS, i, i + 1, .045, Materials.argb(.75f * alpha, halo));
            segment(c, BOLT_PTS, i, i + 1, .018, Materials.argb(alpha, core));
        }
        int forks = low ? 1 : 2;
        for (int f = 0; f < forks; f++) {
            int at = 1 + (int) (MoveShapes.hash(seed, 40 + f) * (n - 1));
            double fl = .25 + .35 * MoveShapes.hash(seed, 50 + f);
            double sx = (f == 0 ? 1 : -1) * fl, sy = (MoveShapes.hash(seed, 60 + f) - .5) * fl;
            for (int k = 0; k < 3; k++) {
                A[k] = BOLT_PTS[at * 3 + k];
                B[k] = A[k] + (to[k] - from[k]) / len * fl * .5 + BOLT_SIDE[k] * sx + BOLT_UP[k] * sy;
            }
            bar(c, A, B, .03, Materials.argb(.6f * alpha, halo));
            bar(c, A, B, .012, Materials.argb(.9f * alpha, core));
        }
        // A small white-hot flash where the bolt lands.
        POSE.origin(to[0], to[1], to[2]).aim(dx, dy, dz).scale(.09);
        MeshFx.glow(ORB, POSE, Materials.argb(.8f * alpha, core), c.glow());
    }

    private static void segment(FxCanvas c, double[] pts, int i, int j, double width, int argb) {
        for (int k = 0; k < 3; k++) {
            C[k] = pts[i * 3 + k];
            D[k] = pts[j * 3 + k];
        }
        bar(c, C, D, width, argb);
    }

    private static void bar(FxCanvas c, double[] a, double[] b, double width, int argb) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4) return;
        POSE.origin((a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2).aim(dx, dy, dz).scale(width, width, len + width);
        MeshFx.glow(SLAB, POSE, argb, c.glow());
    }

    // ---- 2. Gravity Family ----

    /**
     * Gravity Change: dark-purple crushing dome pressing DOWN over the area, ground rings pulling
     * INWARD toward the center, and debris/stones slammed downward (NO sideways white cones!).
     */
    public static void gravityChange(FxCanvas c, Frame fr, double radius, double age, double life, boolean low) {
        if (age > life) return;
        double u = Math.clamp(age / Math.max(1, life), 0, 1);
        float fade = (float) Math.clamp(1.22 - u * .65, .42, 1);
        int deep = 0x260A4A, mid = 0x521C8C, vivid = 0x8F47DB, rim = 0xC696FF;

        // 1. Dark-purple translucent dome pressing DOWN from above (cel translucent pass — NOT bright white additive!).
        double press = 1 - Math.pow(1 - Math.min(1, u * 1.45), 2);
        double domeH = 3.1 - 1.35 * press;
        int levels = low ? 3 : 5;
        for (int k = 0; k < levels; k++) {
            double t = k / (double) Math.max(1, levels - 1);
            double h = .1 + t * domeH;
            double rr = radius * Math.cos(t * Math.PI * .46);
            if (rr < .35) continue;
            fr.at(0, h, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(rr);
            MeshFx.body(RING, POSE, Materials.GRAVITY.tile(),
                    Materials.argb(fade * (float) (.44 + .22 * (1 - t)), k == levels - 1 ? deep : mid),
                    Materials.argb(fade * (float) (.44 + .22 * (1 - t)), deep),
                    MeshFx.FULL_BRIGHT, c.translucent());
        }
        // Dark-purple dome cap shell hovering above and pushing straight down.
        fr.at(0, domeH * .38, 0, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(radius * .92, domeH * .68, radius * .92);
        MeshFx.body(ORB, POSE, Materials.GRAVITY.tile(),
                Materials.argb(fade * .24f, mid), Materials.argb(fade * .32f, deep),
                MeshFx.FULL_BRIGHT, c.translucent());

        // 2. Ground rings PULLING INWARD toward the center + radial inward pull arrows!
        fr.at(0, .06, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).roll(-age * .05).scale(radius);
        celInk(c, RING, Materials.GRAVITY, deep, 0x110324, fade * .92f, .028f);
        for (int k = 0; k < 2; k++) {
            double cycle = (age * .09 + k * .5) % 1.0; // 0 (edge) -> 1 (center) = PULLING INWARD
            double rr = Math.max(.35, radius * (1 - cycle * .88));
            fr.at(0, .09, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(rr);
            MeshFx.body(THIN_RING, POSE, Materials.GRAVITY.tile(),
                    Materials.argb(fade * (float) (.78 * (1 - cycle * .3)), vivid),
                    Materials.argb(fade * (float) (.78 * (1 - cycle * .3)), deep),
                    MeshFx.FULL_BRIGHT, c.translucent());
        }
        int pulls = low ? 5 : 8;
        for (int i = 0; i < pulls; i++) {
            double a = i * TAU / pulls - age * .03;
            double cycle = (age * .12 + i * .13) % 1.0;
            double rOuter = radius * (.95 - cycle * .52);
            double rInner = Math.max(.25, rOuter - .75);
            fr.at(Math.cos(a) * rOuter, .11, Math.sin(a) * rOuter, B);
            fr.at(Math.cos(a) * rInner, .09, Math.sin(a) * rInner, C);
            beam(c, B, C, .12, Materials.argb(fade * .78f, rim));
        }

        // 3. Downward dark-purple pressure streaks & fractured rocks SLAMMED down to the ground!
        int rocks = low ? 5 : 9;
        for (int i = 0; i < rocks; i++) {
            double a = i * 2.39996 + age * .02;
            double rr = radius * (.3 + .52 * MoveShapes.hash(i, 11));
            double startY = 1.6 + 1.35 * MoveShapes.hash(i, 13);
            double slam = Math.min(1, u * 1.55 + MoveShapes.hash(i, 19) * .25);
            double y = Math.max(.14, startY * (1 - slam * slam));
            double sz = .18 + .15 * MoveShapes.hash(i, 17);
            fr.at(Math.cos(a) * rr, y, Math.sin(a) * rr, B);
            POSE.origin(B[0], B[1], B[2]).axes(fr.r, fr.u, fr.f).roll(a).scale(sz, sz * (1 - slam * .25), sz * .85);
            celInk(c, PRISM, Materials.EARTH, i % 3 == 0 ? 0x6E568A : 0x5A4C66, deep, fade, .022f);
            // Vertical dark-violet crushing line directly above each falling stone pushing it down.
            fr.at(Math.cos(a) * rr, y + .15, Math.sin(a) * rr, B);
            fr.at(Math.cos(a) * rr, Math.min(domeH + .3, y + 1.45), Math.sin(a) * rr, C);
            beam(c, B, C, .09, Materials.argb(fade * .65f, vivid));
        }
    }

    /** Undrawn Slice Kata: massive black-violet katana crescent slash with gravity halo & pulled-in rock slivers. */
    public static void sliceKata(FxCanvas c, Frame fr, double[] start, double[] target, boolean tell,
                                 double age, boolean low) {
        if (tell) {
            POSE.origin(start[0], start[1] - .4, start[2]).aim(0, 1, 0).roll(age * .2).scale(.85);
            MeshFx.glow(RING, POSE, Materials.argb(.78f, 0x9B4DFF), c.glow());
            return;
        }
        float fade = (float) Math.clamp(1.25 - age / 13.0, .35, 1);
        int vivid = 0x9B4DFF, deep = 0x240C42, pale = 0xF7EEFF;

        // Gravity distortion halo encircling the target cut plane.
        POSE.origin(target[0], target[1], target[2]).axes(fr.r, fr.u, fr.f).roll(age * .15).scale(1.65);
        MeshFx.glow(THIN_RING, POSE, Materials.argb(.72f * fade, vivid), c.glow());

        // Dramatic wide sweeping cel-shaded katana crescent slash arc across the target.
        POSE.origin(target[0], target[1] + .1, target[2]).axes(fr.r, fr.u, fr.f).roll(-.52 + age * .04)
                .scale(2.15, 2.0, .48);
        celInk(c, ARC, Materials.GRAVITY, vivid, deep, fade, .03f);
        POSE.scale(1.92, 1.82, .25);
        MeshFx.glow(ARC, POSE, Materials.argb(.92f * fade, pale), c.glow());

        // Crisp diagonal razor slash streak & cross-cut echo.
        for (int k = 0; k < 2; k++) {
            double ang = k == 0 ? .62 : -.38;
            double sx = Math.cos(ang) * 2.1, sy = Math.sin(ang) * 1.45;
            fr.at(target[0] - sx - fr.ox, target[1] - sy - fr.oy, target[2] - fr.oz, A);
            fr.at(target[0] + sx - fr.ox, target[1] + sy - fr.oy, target[2] - fr.oz, B);
            beam(c, A, B, k == 0 ? .42 * fade : .18 * fade, Materials.argb((int) (210 * fade), k == 0 ? vivid : pale));
            beam(c, A, B, k == 0 ? .14 * fade : .06 * fade, Materials.argb((int) (245 * fade), 0xFFFFFF));
        }

        // Floating rock slivers pulled toward the cut line.
        int n = low ? 4 : 7;
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n + age * .12;
            double pull = Math.max(.35, 1.65 - age * .08);
            POSE.origin(target[0] + Math.cos(a) * pull, target[1] + Math.sin(a) * pull * .8, target[2] + (i % 3 - 1) * .3)
                    .axes(fr.r, fr.u, fr.f).roll(a * 2 + age * .25).scale(.14, .22, .12);
            celInk(c, CRYSTAL, Materials.GRAVITY, 0x8F7CA3, deep, fade, .018f);
        }
    }

    /** Flight Kata (split off direct_line): zero-gravity violet updraft rings, slipstream & lifting rock pebbles! */
    public static void flightKata(FxCanvas c, Frame fr, boolean tell, double len, double s, double age, boolean low) {
        int vivid = 0x9B4DFF, pale = 0xF3E6FF, deep = 0x2E1054;
        if (tell) {
            fr.at(0, -1.25, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).roll(age * .22).scale(.85 + .55 * s);
            MeshFx.glow(RING, POSE, Materials.argb(.85f, vivid), c.glow());
            return;
        }
        double reach = Math.max(4, len);
        float fade = (float) Math.clamp(1.25 - s * .75, .35, 1);
        double front = reach * Math.min(1, s * 1.25);
        for (int i = 0; i < (low ? 3 : 5); i++) {
            double z = Math.max(.3, front - i * 1.35);
            fr.at(0, 0, z, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(age * .2 + i * .7).scale(.68 + i * .16);
            MeshFx.glow(RING, POSE, Materials.argb(fade * (.85f - i * .12f), i % 2 == 0 ? pale : vivid), c.glow());
        }
        fr.at(0, 0, front, A);
        fr.dir(0, 0, 1, D);
        ribbonBack(c, A, D, Math.min(front + .4, 4.2), .48 * fade, vivid, .72f * fade);
        ribbonBack(c, A, D, Math.min(front + .4, 3.6), .18 * fade, pale, .92f * fade);
        for (int i = 0; i < (low ? 4 : 8); i++) {
            double a = i * 2.39996 + age * .18;
            double z = Math.max(.4, front * (i / 8.0));
            double lift = .35 + ((age * .12 + i * .2) % 1.4);
            fr.at(Math.cos(a) * .95, -1.2 + lift, z, B);
            POSE.origin(B[0], B[1], B[2]).axes(fr.r, fr.u, fr.f).roll(a + age * .2).scale(.14, .16, .14);
            celInk(c, PRISM, Materials.GRAVITY, 0x9C84BA, deep, fade, .016f);
        }
    }

    // ---- 3. Titan Giant Stomp (upgraded with cracks, stone debris & dust) ----

    public static void giantStomp(FxCanvas c, Frame fr, double radius, boolean tell,
                                  double age, double duration, int tintRgb, boolean low) {
        double u = Math.min(1, age / Math.max(1, duration));
        int rgb = tintRgb == 0 ? 0xD35400 : tintRgb;
        if (tell) {
            fr.at(0, .06, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(radius * (.65 + .35 * u));
            MeshFx.glow(THIN_RING, POSE, Materials.argb(.65f, rgb), c.glow());
            return;
        }
        float fade = (float) Math.clamp(1.25 - Math.max(0, u - .45) / .55, .35, 1);
        double drop = 2.8 * (1 - HeroShapes.snap(age, 3));
        // Giant cel boot slamming down.
        fr.at(0, .62 + drop, .2, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(1.12, 1.32, 1.5);
        celInk(c, SLAB, Materials.TITAN, rgb, 0x6E2C00, fade, .036f);
        fr.at(0, .14 + drop, .48, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(1.28, .44, 1.9);
        celInk(c, SLAB, Materials.TITAN, 0xF4D03F, 0x9A7D0A, fade, .03f);

        // Shockwave rings expanding to exact hit radius.
        double waveR = Math.max(.6, radius * HeroShapes.snap(age, 5));
        fr.at(0, .1, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(waveR);
        MeshFx.glow(RING, POSE, Materials.argb(.85f * fade, rgb), c.glow());
        POSE.scale(waveR * .68);
        MeshFx.glow(THIN_RING, POSE, Materials.argb(.72f * fade, 0xFEF9E7), c.glow());

        // Eight radial cel-shaded ground crack spokes + flying stone debris + dust puffs!
        int spokes = low ? 5 : 8;
        for (int i = 0; i < spokes; i++) {
            double a = i * TAU / spokes + .14;
            fr.at(Math.cos(a) * waveR * .5, .045, Math.sin(a) * waveR * .5, B);
            POSE.origin(B[0], B[1], B[2]).aim(Math.cos(a), 0, Math.sin(a)).scale(.08, .025, waveR * .85);
            celInk(c, SLAB, Materials.EARTH, 0x5C3A21, 0x2E1A0E, fade, .016f);
        }
        int rocks = low ? 6 : 11;
        for (int i = 0; i < rocks; i++) {
            double a = i * 2.39996;
            double sp = radius * (.4 + .45 * MoveShapes.hash(i, 21)) * Math.min(1, u * 1.4);
            double py = Math.max(.14, Math.sin(Math.min(1, u * 1.2) * Math.PI) * (1.2 + .9 * MoveShapes.hash(i, 23)));
            fr.at(Math.cos(a) * sp, py, Math.sin(a) * sp, B);
            POSE.origin(B[0], B[1], B[2]).axes(fr.r, fr.u, fr.f).roll(a + age * .35).scale(.22, .24, .22);
            celInk(c, PRISM, Materials.EARTH, 0x9E7652, 0x4A321F, fade, .022f);
        }
        if (!low) {
            for (int i = 0; i < 6; i++) {
                double a = i * TAU / 6 + .3;
                fr.at(Math.cos(a) * waveR * .62, .25, Math.sin(a) * waveR * .62, B);
                Step33Shapes.risingPuff(c, "wind", 0xC89E74, i % 2 == 0, B[0], B[1], B[2], .68, Math.PI, fade * .72f);
            }
        }
    }

    // ---- 4. School-specific Take Over bursts (split off shared beast_arm!) ----

    /** Beast Soul takeover burst (34 moves): primal amber roar ring, sweeping claw arcs & dust burst. */
    public static void beastTakeover(FxCanvas c, Frame fr, double age, boolean low) {
        double u = Math.clamp(age / 16.0, 0, 1);
        float fade = (float) Math.clamp(1.2 - u * .65, .35, 1);
        int amber = 0xD4883C, dark = 0x5E3214, cream = 0xFFE4B5;
        fr.at(0, -.9, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(1.1 + 1.4 * u);
        MeshFx.glow(RING, POSE, Materials.argb(.85f * fade, amber), c.glow());
        for (int s = -1; s <= 1; s += 2) {
            fr.at(s * .65, .1, .55, B);
            POSE.origin(B[0], B[1], B[2]).axes(fr.r, fr.u, fr.f).roll(s * .68).scale(1.15, .95, .35);
            celInk(c, ARC, Materials.BEAST, s > 0 ? cream : amber, dark, fade, .028f);
        }
        for (int i = 0; i < (low ? 3 : 6); i++) {
            double a = i * TAU / (low ? 3 : 6) + age * .08;
            fr.at(Math.cos(a) * (1.1 + u * .6), -.2 + u * .8, Math.sin(a) * (1.1 + u * .6), B);
            Step33Shapes.risingPuff(c, "wind", amber, i % 2 == 0, B[0], B[1], B[2], .52, Math.PI, fade * .72f);
        }
    }

    /** Animal Soul takeover burst (33 moves): mint/cream feather-and-paw swirl & agile halo rings. */
    public static void animalSoulTakeover(FxCanvas c, Frame fr, double age, boolean low) {
        double u = Math.clamp(age / 16.0, 0, 1);
        float fade = (float) Math.clamp(1.2 - u * .65, .35, 1);
        int mint = 0x7CE6B8, cream = 0xFFF6E0, deep = 0x2E6E52;
        for (int k = 0; k < 2; k++) {
            fr.at(0, -.7 + k * 1.15 + Math.sin(age * .2 + k) * .15, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).roll(age * .2 * (k == 0 ? 1 : -1)).scale(.95 + .85 * u);
            MeshFx.glow(THIN_RING, POSE, Materials.argb(.85f * fade, k == 0 ? mint : cream), c.glow());
        }
        int petals = low ? 5 : 8;
        for (int i = 0; i < petals; i++) {
            double a = i * TAU / petals + age * .22;
            double r = .95 + .55 * u;
            fr.at(Math.cos(a) * r, -.25 + Math.sin(age * .3 + i) * .55, Math.sin(a) * r, B);
            POSE.origin(B[0], B[1], B[2]).aim(Math.cos(a), .4, Math.sin(a)).scale(.45, .55, .65);
            celInk(c, BLADE, Materials.ANIMAL, i % 2 == 0 ? cream : mint, deep, fade, .02f);
        }
    }

    /** Demon / Satan Soul takeover burst (32 moves): ominous crimson-violet flare crown & rising dark wisps. */
    public static void demonTakeover(FxCanvas c, Frame fr, double age, boolean low) {
        double u = Math.clamp(age / 16.0, 0, 1);
        float fade = (float) Math.clamp(1.2 - u * .65, .35, 1);
        int crim = 0xD92B6B, viol = 0x5A1C7A, dark = 0x1A0626;
        fr.at(0, -.9, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(1.2 + 1.5 * u);
        celInk(c, RING, Materials.DEMON, viol, dark, fade * .82f, .028f);
        MeshFx.glow(RING, POSE, Materials.argb(.78f * fade, crim), c.glow());
        fr.at(0, .95, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).roll(-age * .15).scale(.95);
        MeshFx.glow(THIN_RING, POSE, Materials.argb(.72f * fade, crim), c.glow());
        int spikes = low ? 5 : 8;
        for (int i = 0; i < spikes; i++) {
            double a = i * TAU / spikes + age * .08;
            fr.at(Math.cos(a) * (1.0 + .35 * u), -.3 + .7 * u, Math.sin(a) * (1.0 + .35 * u), B);
            POSE.origin(B[0], B[1], B[2]).aim(Math.cos(a) * .35, 1, Math.sin(a) * .35).scale(.22, .22, 1.15);
            celInk(c, CRYSTAL, Materials.DEMON, i % 2 == 0 ? crim : viol, dark, fade, .024f);
        }
        if (!low) {
            for (int i = 0; i < 6; i++) {
                double a = i * TAU / 6 + age * .12;
                fr.at(Math.cos(a) * 1.1, .1 + u * .9, Math.sin(a) * 1.1, B);
                Step33Shapes.risingPuff(c, "dark", crim, i % 2 == 0, B[0], B[1], B[2], .58, Math.PI, fade * .78f);
            }
        }
    }

    // ---- 5. Bat: Swarm & Alegria: Carnival canon looks ----

    /** Bat: Swarm — flocking swarm of articulated flapping winged cel-shaded bats fanning across the lane! */
    public static void batSwarm(FxCanvas c, Frame fr, boolean tell, double len, double s, double age, boolean low) {
        int wing = 0x3A2850, body = 0x241836, eye = 0xFF5FA8, trail = 0x8F6BC4;
        if (tell) {
            // Pulsing echolocation crescent wave rings + 3 fluttering bat silhouettes rising from hands.
            for (int k = 0; k < 2; k++) {
                fr.at(0, .05, .38 + k * .28 + s * .35, A);
                POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.45 + k * .28 + s * .22);
                MeshFx.glow(THIN_RING, POSE, Materials.argb((float) (.65 * (1 - k * .28)), trail), c.glow());
            }
            for (int i = 0; i < 3; i++) {
                double a = (i - 1) * .55;
                fr.at(Math.sin(a) * .55, .15 + s * .22 + Math.sin(age * .6 + i) * .08, .55, B);
                drawBat(c, fr, B[0], B[1], B[2], .68, age * 1.3 + i * 2.1, body, wing, eye, (float) (.55 + .45 * s));
            }
            return;
        }
        double reach = Math.max(4, len);
        int count = low ? 5 : 9;
        float fade = (float) Math.clamp(1.25 - Math.max(0, s - .72) / .28, .32, 1);

        // Flocking bat swarm arching forward, then swirling around the target on impact/linger.
        for (int i = 0; i < count; i++) {
            double phase = i * 2.39996;
            double lag = (i % 4) * .065;
            double p = Math.clamp((s - lag * .35) / (1 - lag * .25), 0, 1);
            double x, y, z;
            if (s < .68) {
                z = Math.max(.4, reach * Math.min(1, p * 1.35));
                x = Math.sin(phase + age * .18) * (1.25 * Math.sin(p * Math.PI * .9) + .22);
                y = .15 + Math.cos(phase * 1.3 + age * .22) * .72 + Math.sin(p * Math.PI) * .35;
            } else {
                double swirlU = (s - .68) / .32;
                double ang = phase + age * .28;
                double rad = .95 + .85 * Math.sin(swirlU * Math.PI);
                z = reach + Math.sin(ang) * rad * .75;
                x = Math.cos(ang) * rad;
                y = -.15 + Math.sin(swirlU * Math.PI) * .95 + Math.cos(ang * 2) * .28;
            }
            fr.at(x, y, z, A);
            double sz = .78 + .28 * MoveShapes.hash(i, 41);
            drawBat(c, fr, A[0], A[1], A[2], sz, age * 1.45 + i * 1.9, body, wing, eye, fade);

            // Subtle dark violet slipstream behind each bat so the flock reads cleanly at range.
            fr.dir(0, 0, 1, D);
            ribbonBack(c, A, D, 1.35, .14 * fade, trail, .52f * fade);
        }

        // Fluttering dark shadow puffs & magenta bite pop at target on impact/linger.
        if (s >= .56) {
            double impU = Math.clamp((s - .56) / .44, 0, 1);
            float impA = (float) (1 - impU * .55);
            fr.at(0, -1.25, reach, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(.85 + 1.65 * impU);
            MeshFx.glow(THIN_RING, POSE, Materials.argb(.68f * impA, trail), c.glow());
            for (int i = 0; i < (low ? 3 : 6); i++) {
                double a = i * TAU / (low ? 3 : 6) + age * .1;
                fr.at(Math.cos(a) * (1.0 + impU * .65), -.25 + impU * .95, reach + Math.sin(a) * .9, B);
                Step33Shapes.risingPuff(c, "dark", wing, i % 2 == 0, B[0], B[1], B[2], .44, Math.PI, impA * .72f);
            }
        }
    }

    /** Single articulated cel-shaded flapping winged bat with pointed ears & glowing magenta eyes. */
    private static void drawBat(FxCanvas c, Frame fr, double x, double y, double z,
                                double scale, double flapPhase, int bodyRgb, int wingRgb, int eyeRgb, float alpha) {
        if (alpha <= .04f) return;
        double flap = Math.sin(flapPhase) * .68;
        // Faceted dark body core.
        POSE.origin(x, y, z).axes(fr.r, fr.u, fr.f).scale(.19 * scale, .16 * scale, .32 * scale);
        celInk(c, ORB, Materials.DEMON, bodyRgb, 0x120A1E, alpha, .022f);
        // Pointed bat ears + glowing pinpoint eyes.
        for (int s = -1; s <= 1; s += 2) {
            POSE.origin(x + fr.r[0] * s * .11 * scale + fr.u[0] * .16 * scale + fr.f[0] * .12 * scale,
                        y + fr.r[1] * s * .11 * scale + fr.u[1] * .16 * scale + fr.f[1] * .12 * scale,
                        z + fr.r[2] * s * .11 * scale + fr.u[2] * .16 * scale + fr.f[2] * .12 * scale)
                    .aim(fr.u[0] + fr.r[0] * s * .35, fr.u[1] + fr.r[1] * s * .35, fr.u[2] + fr.r[2] * s * .35)
                    .scale(.08 * scale, .08 * scale, .18 * scale);
            celInk(c, CRYSTAL, Materials.DEMON, bodyRgb, 0x120A1E, alpha, .014f);

            POSE.origin(x + fr.r[0] * s * .07 * scale + fr.u[0] * .05 * scale + fr.f[0] * .24 * scale,
                        y + fr.r[1] * s * .07 * scale + fr.u[1] * .05 * scale + fr.f[1] * .24 * scale,
                        z + fr.r[2] * s * .07 * scale + fr.u[2] * .05 * scale + fr.f[2] * .24 * scale)
                    .axes(fr.r, fr.u, fr.f).scale(.045 * scale);
            MeshFx.glow(ORB, POSE, Materials.argb(alpha, eyeRgb), c.glow());

            // Articulated flapping wing membrane (swept out horizontally, tilted by flap angle).
            double wy = flap * .75 + .18;
            double wx = s * (1.0 - Math.abs(flap) * .28);
            double wz = -.22;
            POSE.origin(x + fr.r[0] * s * .18 * scale, y + fr.r[1] * s * .18 * scale, z + fr.r[2] * s * .18 * scale)
                    .aim(fr.r[0] * wx + fr.u[0] * wy + fr.f[0] * wz,
                         fr.r[1] * wx + fr.u[1] * wy + fr.f[1] * wz,
                         fr.r[2] * wx + fr.u[2] * wy + fr.f[2] * wz)
                    .roll(s * .35).scale(.68 * scale, .32 * scale, .78 * scale);
            celInk(c, BLADE, Materials.DEMON, wingRgb, 0x180D2B, alpha, .02f);
            // Outer scalloped wing tip angled slightly backward & down.
            POSE.origin(x + (fr.r[0] * wx + fr.u[0] * wy + fr.f[0] * wz) * .56 * scale,
                        y + (fr.r[1] * wx + fr.u[1] * wy + fr.f[1] * wz) * .56 * scale,
                        z + (fr.r[2] * wx + fr.u[2] * wy + fr.f[2] * wz) * .56 * scale)
                    .aim(fr.r[0] * s * .85 + fr.u[0] * (wy - .42) - fr.f[0] * .48,
                         fr.r[1] * s * .85 + fr.u[1] * (wy - .42) - fr.f[1] * .48,
                         fr.r[2] * s * .85 + fr.u[2] * (wy - .42) - fr.f[2] * .48)
                    .roll(s * .2).scale(.48 * scale, .26 * scale, .56 * scale);
            celInk(c, BLADE, Materials.DEMON, bodyRgb, 0x120A1E, alpha, .018f);
        }
    }

    /**
     * Alegria: Carnival — canon Tartaros Alegria Curse look: dark plum/crimson writhing organic
     * tendrils curling up from a gaping cursed ground maw, studded with blinking rose-gold curse
     * eyes and churning dark-magenta miasma (NO generic spikes or plain white ring!).
     */
    public static void alegriaCarnival(FxCanvas c, Frame fr, double radius, boolean tell,
                                       double age, double duration, boolean low) {
        int flesh = 0x8F285D, plum = 0x3A1347, deep = 0x1A0626, rose = 0xE870B0, eyeCore = 0xFFF0C2;
        double u = Math.clamp(age / Math.max(1, duration), 0, 1);
        if (tell) {
            double open = .35 + .65 * u;
            fr.at(0, .06, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).roll(age * .06).scale(radius * open);
            celInk(c, RING, Materials.DEMON, plum, deep, (float) (.5 + .45 * u), .028f);
            MeshFx.glow(THIN_RING, POSE, Materials.argb(.72f * (float) u, rose), c.glow());
            for (int i = 0; i < 3; i++) {
                double a = i * TAU / 3 + age * .05;
                fr.at(Math.cos(a) * radius * .52 * open, .14, Math.sin(a) * radius * .52 * open, B);
                drawCurseEye(c, fr, B[0], B[1], B[2], .48 * open, age + i, rose, eyeCore, (float) u);
            }
            return;
        }
        float fade = (float) Math.clamp(1.3 - Math.max(0, u - .58) / .42, .42, 1);
        double grow = Math.min(1, age / 5.5);

        // Cursed organic ground pool / contracting containment rings (plum + magenta, NOT white!).
        fr.at(0, .06, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).roll(age * .05).scale(radius);
        celInk(c, RING, Materials.DEMON, plum, deep, fade * .92f, .03f);
        MeshFx.glow(THIN_RING, POSE, Materials.argb(.72f * fade, rose), c.glow());
        POSE.origin(A[0], A[1] + .03, A[2]).aim(0, 1, 0).roll(-age * .08).scale(radius * .62, radius * .62, .025);
        celInk(c, STAR6, Materials.DEMON, deep, 0x0E0317, fade * .85f, .02f);

        // Six sinuous writhing organic Alegria tendrils (4 overlapping undulating segments each).
        int tendrils = low ? 4 : 6;
        for (int t = 0; t < tendrils; t++) {
            double baseA = t * TAU / tendrils + age * .035;
            double baseR = radius * .66;
            double bx = Math.cos(baseA) * baseR, bz = Math.sin(baseA) * baseR;
            double prevX = bx, prevY = .08, prevZ = bz;
            for (int seg = 1; seg <= 4; seg++) {
                double f = seg / 4.0;
                double curl = Math.sin(age * .24 + t * 1.6 + seg * 1.1) * (.48 * f);
                double inward = baseR * (1 - f * .42) + curl;
                double twistA = baseA + Math.sin(age * .18 + seg * .8 + t) * .28 * f;
                double nx = Math.cos(twistA) * inward;
                double nz = Math.sin(twistA) * inward;
                double ny = (f * 2.55 + Math.cos(age * .2 + t + seg) * .18) * grow;
                fr.at(prevX, prevY, prevZ, A);
                fr.at(nx, ny, nz, B);
                for (int k = 0; k < 3; k++) Z[k] = B[k] - A[k];
                double segLen = Math.sqrt(Z[0] * Z[0] + Z[1] * Z[1] + Z[2] * Z[2]);
                double thick = (.34 * (1 - f * .58)) * grow;
                if (segLen > .04 && thick > .04) {
                    POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).roll(seg * .4 + t)
                            .scale(thick, thick * .92, segLen * 1.24);
                    celInk(c, seg == 4 ? LANCE : PRISM, Materials.DEMON,
                            seg % 2 == 0 ? flesh : plum, deep, fade, .026f);
                }
                prevX = nx; prevY = ny; prevZ = nz;
            }
        }

        // Five blinking Alegria Curse eyes peering between the writhing tendrils.
        int eyes = low ? 3 : 5;
        for (int i = 0; i < eyes; i++) {
            double a = i * TAU / eyes + .32 + age * .04;
            double rr = radius * (.44 + .26 * (i % 2));
            double ey = (.78 + .65 * MoveShapes.hash(i, 67)) * grow;
            fr.at(Math.cos(a) * rr, ey, Math.sin(a) * rr, B);
            drawCurseEye(c, fr, B[0], B[1], B[2], .55 + .18 * (i % 2), age + i * 2.3, rose, eyeCore, fade);
        }

        // Churning dark-magenta Alegria curse miasma billowing low over the maw.
        int puffs = low ? 6 : 12;
        for (int i = 0; i < puffs; i++) {
            double a = i * 2.39996 + age * .06;
            double r = Math.sqrt(MoveShapes.hash(i, 71)) * radius * .78;
            double rise = (age * .06 + MoveShapes.hash(i, 73)) % 1.0;
            fr.at(Math.cos(a) * r, .18 + rise * 1.35, Math.sin(a) * r, B);
            Step33Shapes.risingPuff(c, "dark", i % 2 == 0 ? rose : plum, i % 3 == 0,
                    B[0], B[1], B[2], .62 + .24 * rise, Math.PI, fade * (.72f - .2f * (float) rise));
        }
    }

    /** Blinking Alegria Curse eye: dark plum lid, glowing rose iris, vertical pale-gold slit pupil. */
    private static void drawCurseEye(FxCanvas c, Frame fr, double x, double y, double z,
                                     double scale, double t, int irisRgb, int pupilRgb, float alpha) {
        double blink = Math.max(.22, .68 + .32 * Math.sin(t * .25));
        POSE.origin(x, y, z).axes(fr.r, fr.u, fr.f).scale(.36 * scale, .22 * scale * blink, .12 * scale);
        celInk(c, ORB, Materials.DEMON, 0x260A36, 0x100317, alpha, .022f);
        POSE.origin(x, y, z).axes(fr.r, fr.u, fr.f).scale(.24 * scale, .16 * scale * blink, .15 * scale);
        MeshFx.glow(ORB, POSE, Materials.argb(alpha * .92f, irisRgb), c.glow());
        POSE.origin(x, y, z).axes(fr.r, fr.u, fr.f).scale(.06 * scale, .15 * scale * blink, .17 * scale);
        MeshFx.glow(ORB, POSE, Materials.argb(alpha, pupilRgb), c.glow());
    }
}
