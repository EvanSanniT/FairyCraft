package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/**
 * Step 1.4: bespoke cel-shaded low-poly 3D shapes with ink outlines and glow accents for all 18 new
 * starter moves (9 remaining starting schools). Pure geometry using the shared {@link MeshFx}
 * toolkit; reaches and radii match the server's hit boxes.
 */
public final class Step14Shapes {
    private Step14Shapes() {}

    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], C = new double[3], D = new double[3],
            X = new double[3], Y = new double[3], Z = new double[3];
    private static final double[] UP = {0, 1, 0};
    private static final double[] RIB = new double[Trails.TRAIL_POINTS * 3];
    private static final double[] T0 = new double[3], T1 = new double[3];

    private static void norm(double[] v) {
        double l = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (l < 1e-9) return;
        v[0] /= l;
        v[1] /= l;
        v[2] /= l;
    }

    private static void cross(double[] a, double[] b, double[] out) {
        double x = a[1] * b[2] - a[2] * b[1], y = a[2] * b[0] - a[0] * b[2], z = a[0] * b[1] - a[1] * b[0];
        out[0] = x;
        out[1] = y;
        out[2] = z;
    }

    private static void cel(FxTarget out, FxMesh mesh, Materials.Material mat, int lit, int light, boolean clear) {
        float a = clear ? mat.alpha() : 1;
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(a, lit), Materials.argb(a, mat.shade()), light,
                clear ? out.translucent() : out.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
    }

    private static void beam(FxTarget out, double[] a, double[] b, double width, int argb) {
        Trails.beam(a[0], a[1], a[2], b[0], b[1], b[2], width, argb, out.glow());
    }

    private static void tail(FxTarget out, double[] h, double[] dir, double back, double width, int rgb, float alpha) {
        if (back < .05) return;
        int n = Trails.TRAIL_POINTS;
        for (int i = 0; i < n; i++)
            for (int k = 0; k < 3; k++) RIB[i * 3 + k] = h[k] - dir[k] * back * i / (n - 1);
        Trails.ribbon(RIB, n, width, rgb, alpha, out.glow());
    }

    // ---- 1. Celestial Spirit (Lucy) ----

    /** Vertical golden gate opening alongside the caster during tell / spirit summon. */
    public static void celestialGate(FxTarget out, Frame fr, double u, double age, int glowRgb, int light) {
        double open = Math.min(1, u * 1.4);
        FxMesh pillar = Primitives.slab(1, 1, 1);
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .55 * open, .9, .5, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.1, 1.8 * open, .1);
            cel(out, pillar, Materials.CELESTIAL, Materials.CELESTIAL.lit(), light, false);
        }
        fr.at(0, 1.8 * open, .5, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(1.25 * open, .12, .12);
        cel(out, pillar, Materials.CELESTIAL, 0xFFF8E1, light, false);
        FxMesh ring = Primitives.ring(1, .05, 24, 4);
        fr.at(0, .9, .52, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(age * .18).scale(.55 * open);
        MeshFx.glow(ring, POSE, Materials.argb(.65f, glowRgb), out.glow());
    }

    /** Leo (Regulus Impact): a golden lion-spirit projectile leaping from the gate to the target. */
    public static void leoStrike(FxTarget out, double[] start, double[] target, double u, double age, int light) {
        for (int k = 0; k < 3; k++) Z[k] = target[k] - start[k];
        double len = Math.sqrt(Z[0] * Z[0] + Z[1] * Z[1] + Z[2] * Z[2]);
        if (len < .05) return;
        norm(Z);
        for (int k = 0; k < 3; k++) A[k] = start[k] + (target[k] - start[k]) * Math.min(1, u);
        // Lion core + radiating golden mane blades.
        FxMesh core = Primitives.sphere(1, 1);
        POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).roll(age * .25).scale(.36);
        MeshFx.body(core, POSE, Materials.Tile.FLARE, 0xFFF8E1, 0xD4A428, MeshFx.FULL_BRIGHT, out.solid());
        MeshFx.outline(core, POSE, MeshFx.outlineWidth(.024f, POSE), Materials.INK, out.ink());
        POSE.scale(.62);
        MeshFx.glow(core, POSE, Materials.argb(.45f, 0xF4D03F), out.glow());
        FxMesh mane = Primitives.crystal(1, .45, 4);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + age * .2;
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).roll(a).scale(.14, .14, .55);
            cel(out, mane, Materials.CELESTIAL, 0xFFF8E1, light, false);
        }
        tail(out, A, Z, Math.min(len * u, 2.5), .28, 0xF4D03F, .85f);
    }

    /** Aquarius: a spirit torso holding a glowing urn sweeps wide curling water waves across radius. */
    public static void aquariusWave(FxTarget out, Frame fr, double radius, double age, double life, int light) {
        double rise = HeroShapes.snap(age, 4), fade = age > life - 6 ? Math.max(0, (life - age) / 6) : 1;
        if (rise * fade < .03) return;
        // Spirit silhouette above an urn at the wave base.
        FxMesh body = Primitives.crystal(1, .5, 6);
        fr.at(0, 1.35 * rise, 0, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.32, .85 * rise, .28);
        cel(out, body, Materials.WATER, 0x7CCBFF, light, true);
        FxMesh urn = Primitives.sphere(1, 1);
        fr.at(0, .95 * rise, .38, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(.26 * rise);
        cel(out, urn, Materials.CELESTIAL, 0xF4D03F, light, false);

        // Giant curling water crescent blades fanning out across radius.
        FxMesh wave = Primitives.crescent(1, .95, .42, .22, 8);
        double reach = radius * Math.min(1, .35 + age * .07);
        for (int row = 0; row < 3; row++) {
            double z = .6 + reach * (row + 1) / 3.0;
            fr.at(0, .42 + row * .12, z, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f)
                    .scale(radius * (.55 + row * .18), 1.0 * fade, 1.2 + row * .3);
            cel(out, wave, Materials.WATER, 0x7CCBFF, light, true);
            MeshFx.glow(wave, POSE, Materials.argb(.3f * (float) fade, 0xAAFCF0), out.glow());
        }
    }

    // ---- 2. Solid Script (Levy) ----

    /** 3D cel-shaded block strokes spelling short uppercase words (FIRE, GUARD) centered at frame. */
    private static void drawWord(FxTarget out, String word, Frame fr, double size, Materials.Material mat,
                                 int lit, int glowRgb, float glowAlpha, int shown, int light, boolean clear,
                                 double depthScale) {
        FxMesh slab = Primitives.slab(1, 1, 1);
        double step = size * 1.18, x0 = -(word.length() - 1) * step * .5;
        for (int i = 0; i < Math.min(shown, word.length()); i++) {
            drawGlyph(out, slab, word.charAt(i), fr, x0 + i * step, size, mat, lit, glowRgb, glowAlpha, light,
                    clear, depthScale);
        }
    }

    private static void drawGlyph(FxTarget out, FxMesh slab, char ch, Frame fr, double cx, double size,
                                  Materials.Material mat, int lit, int glowRgb, float glowAlpha, int light,
                                  boolean clear, double depthScale) {
        double h = size * .85, w = size * .62, t = size * .18;
        switch (ch) {
            case 'F' -> {
                glyphBar(out, slab, fr, cx - w * .3, 0, 0, t, h, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx, h * .4, 0, w, t, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx - w * .08, 0, 0, w * .75, t, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
            }
            case 'I' -> glyphBar(out, slab, fr, cx, 0, 0, t, h, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
            case 'R' -> {
                glyphBar(out, slab, fr, cx - w * .3, 0, 0, t, h, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx, h * .4, 0, w, t, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx, 0, 0, w, t, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx + w * .3, h * .2, 0, t, h * .45, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx + w * .25, -h * .22, 0, t, h * .45, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
            }
            case 'E' -> {
                glyphBar(out, slab, fr, cx - w * .3, 0, 0, t, h, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                for (double y : new double[] {h * .4, 0, -h * .4})
                    glyphBar(out, slab, fr, cx, y, 0, w, t, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
            }
            case 'G' -> {
                glyphBar(out, slab, fr, cx - w * .3, 0, 0, t, h, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx, h * .4, 0, w, t, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx, -h * .4, 0, w, t, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx + w * .3, -h * .2, 0, t, h * .45, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
            }
            case 'U' -> {
                glyphBar(out, slab, fr, cx - w * .3, .05 * h, 0, t, h * .9, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx + w * .3, .05 * h, 0, t, h * .9, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx, -h * .4, 0, w, t, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
            }
            case 'A' -> {
                glyphBar(out, slab, fr, cx - w * .3, 0, 0, t, h, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx + w * .3, 0, 0, t, h, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx, h * .4, 0, w, t, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx, 0, 0, w, t, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
            }
            case 'D' -> {
                glyphBar(out, slab, fr, cx - w * .3, 0, 0, t, h, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx + w * .28, 0, 0, t, h * .76, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx, h * .4, 0, w * .85, t, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
                glyphBar(out, slab, fr, cx, -h * .4, 0, w * .85, t, light, mat, lit, glowRgb, glowAlpha, clear, depthScale);
            }
        }
    }

    private static void glyphBar(FxTarget out, FxMesh slab, Frame fr, double lx, double ly, double lz,
                                 double sx, double sy, int light, Materials.Material mat, int lit,
                                 int glowRgb, float glowAlpha, boolean clear, double depthScale) {
        double sz = Math.min(sx, sy) * depthScale;
        fr.at(lx, ly, lz, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(sx, sy, sz);
        cel(out, slab, mat, lit, light, clear);
        if (glowAlpha > 0) {
            POSE.scale(sx * 1.18, sy * 1.18, sz * 1.1);
            MeshFx.glow(slab, POSE, Materials.argb(glowAlpha, glowRgb), out.glow());
        }
    }

    public static void scriptFire(FxTarget out, Frame fr, boolean tell, double z, double u, double age, int light) {
        scriptWord(out, fr, tell, z, u, age, light, "FIRE", 0xFF8A2A);
    }

    /** Step 2.7: Solid Script writes the word of the move (FIRE, IRON, ...) in its own colour. */
    public static void scriptWord(FxTarget out, Frame fr, boolean tell, double z, double u, double age, int light,
                                  String word, int rgb) {
        if (tell) {
            int shown = 1 + Math.min(word.length() - 1, (int) (u * word.length()));
            drawWord(out, word, fr, .45, Materials.SCRIPT_BLUE, 0xFFFFFF, 0x5DADE2, .45f, shown, light, false, .95);
            return;
        }
        fr.at(0, 0, z, A);
        Frame at = new Frame().set(A[0], A[1], A[2], fr.r, fr.u, fr.f);
        drawWord(out, word, at, .52, Materials.PURPLE_FLAME.tinted(0xFF000000 | rgb), 0xFF000000 | rgb,
                lighter(rgb), .65f, word.length(), MeshFx.FULL_BRIGHT, false, .95);
        fr.dir(0, 0, 1, Z);
        norm(Z);
        tail(out, A, Z, Math.min(z, 2.0), .32, rgb, .75f);
    }

    private static int lighter(int rgb) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        return ((r + (255 - r) / 2) << 16) | ((g + (255 - g) / 2) << 8) | (b + (255 - b) / 2);
    }

    public static void scriptGuard(FxTarget out, Frame fr, double halfWidth, double height, double age,
                                   double life, int light) {
        if (age >= life) return;
        double rise = HeroShapes.snap(age, 3), fade = age > life - 8 ? Math.max(0, (life - age) / 8) : 1;
        if (rise * fade < .03) return;
        FxMesh pane = Primitives.slab(1, 1, 1);
        fr.at(0, height * .5 * rise, 0, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(halfWidth * 2, height * rise, .16);
        MeshFx.body(pane, POSE, Materials.Tile.RUNE, Materials.argb(.38f * (float) fade, 0x5DADE2),
                Materials.argb(.5f * (float) fade, 0x1B2631), light, out.translucent());
        MeshFx.outline(pane, POSE, MeshFx.outlineWidth(.024f, POSE), Materials.INK, out.ink());
        Frame mid = new Frame().set(A[0], A[1], A[2], fr.r, fr.u, fr.f);
        drawWord(out, "GUARD", mid, Math.min(.72, halfWidth * .35) * rise, Materials.SCRIPT_BLUE, 0xFDFEFE,
                0x5DADE2, .55f * (float) fade, 5, MeshFx.FULL_BRIGHT, true, 2.2);
    }

    // ---- 3. Script Magic: Freed Justine ----

    public static void ecriturePain(FxTarget out, Frame fr, boolean tell, double age, double life, int light) {
        if (tell) {
            FxMesh blade = Primitives.crescent(.7, 1.1, .16, .06, 6);
            fr.at(0, 0, .4, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(age * .4).scale(.75);
            cel(out, blade, Materials.RUNE, 0xE8D7FF, MeshFx.FULL_BRIGHT, false);
            return;
        }
        double pulse = .55 + .45 * Math.abs(Math.sin(age * Math.PI / 15));
        double fade = age > life - 6 ? Math.max(0, (life - age) / 6) : 1;
        FxMesh ring = Primitives.ring(1, .05, 24, 4);
        fr.at(0, .95, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.u[0], fr.u[1], fr.u[2]).roll(age * .15).scale(.95);
        cel(out, ring, Materials.RUNE, 0xE8D7FF, MeshFx.FULL_BRIGHT, true);
        POSE.scale(1.08);
        MeshFx.glow(ring, POSE, Materials.argb(.55f * (float) (pulse * fade), 0x8E44AD), out.glow());
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + age * .12;
            fr.at(Math.cos(a) * .9, .55, Math.sin(a) * .9, B);
            fr.at(Math.cos(a + .5) * .9, 1.45, Math.sin(a + .5) * .9, C);
            beam(out, B, C, .12, Materials.argb(.85f * (float) (pulse * fade), 0xE8D7FF));
        }
    }

    public static void ecritureReflection(FxTarget out, Frame fr, double radius, double age, double life, int light) {
        if (age >= life) return;
        double fade = age > life - 6 ? Math.max(0, (life - age) / 6) : 1;
        double snap = HeroShapes.snap(age, 2);
        FxMesh slab = Primitives.slab(1, 1, 1);
        fr.at(0, 0, 0, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(radius * 2 * snap, 2 * com.arcaneguilds.magic.IceGuard.HEIGHT * snap, .08);
        MeshFx.body(slab, POSE, Materials.Tile.RUNE, Materials.argb(.42f * (float) fade, 0x8E44AD),
                Materials.argb(.58f * (float) fade, 0x1B1036), light, out.translucent());
        MeshFx.outline(slab, POSE, MeshFx.outlineWidth(.022f, POSE), Materials.INK, out.ink());
        FxMesh ring = Primitives.ring(1, .05, 24, 4);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(-age * .2).scale(.85 * snap);
        MeshFx.glow(ring, POSE, Materials.argb(.75f * (float) fade, 0xE8D7FF), out.glow());
        // Crossed diagonal rune bars signaling attack reflection.
        for (int s = -1; s <= 1; s += 2) {
            fr.at(s * .65 * snap, .65 * snap, .03, B);
            fr.at(-s * .65 * snap, -.65 * snap, .03, C);
            beam(out, B, C, .1, Materials.argb(.9f * (float) fade, 0xE8D7FF));
        }
    }

    // ---- 4. Animal Soul (Lisanna) ----

    /** Pink-cream cat ears + swaying tail mounted cleanly on the player torso. */
    public static void catBody(FxTarget out, Frame fr, double age, int light) {
        FxMesh ear = Primitives.crystal(1, .6, 4);
        for (int s = -1; s <= 1; s += 2) {
            fr.at(s * .16, 1.88, 0, A);
            fr.dir(s * .35, 1, .15, Z);
            norm(Z);
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).scale(.08, .08, .22);
            cel(out, ear, Materials.ANIMAL, 0xF5B7B1, light, false);
        }
        double[] prev = fr.at(0, .78, -.16, T0);
        for (int i = 1; i <= 5; i++) {
            double t = i / 5.0, sway = Math.sin(age * .28 + t * 2.4) * .24 * t;
            double[] p = fr.at(sway, .78 + .35 * t, -.16 - .65 * t, i % 2 == 0 ? T0 : T1);
            MoveShapes.rod(out, prev, p, .05, .04, Materials.ANIMAL, 0xF5B7B1, light, false);
            prev = p;
        }
    }

    /** Retractable pink-white cat claw blades extending along the forearm. */
    public static void catArm(FxTarget out, double[] elbow, double[] fist, double[] up, double age, int light) {
        for (int k = 0; k < 3; k++) Z[k] = fist[k] - elbow[k];
        double len = Math.sqrt(Z[0] * Z[0] + Z[1] * Z[1] + Z[2] * Z[2]);
        if (len < 1e-3) return;
        norm(Z);
        cross(up, Z, X);
        norm(X);
        FxMesh claw = Primitives.blade(.26, .06, .02);
        for (int i = -1; i <= 1; i++) {
            for (int k = 0; k < 3; k++) A[k] = fist[k] + X[k] * i * .06 + Z[k] * .06;
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).scale(1);
            cel(out, claw, Materials.ANIMAL, 0xFFFFFF, light, false);
        }
    }

    public static void catSlash(FxTarget out, double[] start, double[] target, double age, int light) {
        double hold = age > 8 ? Math.max(0, (12 - age) / 4) : 1;
        if (hold <= 0) return;
        for (int k = 0; k < 3; k++) Z[k] = target[k] - start[k];
        double len = Math.sqrt(Z[0] * Z[0] + Z[1] * Z[1] + Z[2] * Z[2]);
        if (len > .1) {
            norm(Z);
            tail(out, target, Z, Math.min(len, 3.0), .24, 0xF5B7B1, (float) (.5 * hold));
        }
        // Three parallel claw slash arcs across the target (readable from front & side).
        for (int i = -1; i <= 1; i++) {
            double yOff = i * .26;
            A[0] = target[0] - .55; A[1] = target[1] + .4 + yOff; A[2] = target[2] - .35;
            B[0] = target[0] + .55; B[1] = target[1] - .4 + yOff; B[2] = target[2] + .35;
            beam(out, A, B, .18, Materials.argb(.65f * (float) hold, 0xF5B7B1));
            beam(out, A, B, .07, Materials.argb(.95f * (float) hold, 0xFFFFFF));
        }
    }

    /** Plump navy-white cel-shaded penguin suit, flippers, and yellow-orange beak on the wearer. */
    public static void penguinBody(FxTarget out, Frame fr, double age, int light) {
        FxMesh round = Primitives.sphere(1, 1);
        fr.at(0, 1.05, 0, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.55, .62, .5);
        cel(out, round, Materials.PENGUIN, Materials.PENGUIN.lit(), light, false);
        fr.at(0, 1.0, .28, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.4, .48, .3);
        cel(out, round, Materials.PENGUIN, 0xFFFFFF, light, false);
        FxMesh flipper = Primitives.blade(.42, .16, .04);
        double flap = Math.sin(age * .35) * .25;
        for (int s = -1; s <= 1; s += 2) {
            fr.at(s * .52, 1.12, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.r[0] * s * .45 - fr.u[0] * (.75 + flap),
                    fr.r[1] * s * .45 - fr.u[1] * (.75 + flap),
                    fr.r[2] * s * .45 - fr.u[2] * (.75 + flap)).scale(1);
            cel(out, flipper, Materials.PENGUIN, Materials.PENGUIN.lit(), light, false);
        }
        FxMesh beak = Primitives.crystal(1, .5, 4);
        fr.at(0, 1.56, .28, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.12, .08, .25);
        cel(out, beak, Materials.CELESTIAL, 0xF5B041, light, false);
    }

    public static void penguinSlam(FxTarget out, Frame fr, double radius, double delay, double age, double life,
                                   int light) {
        if (age < delay) {
            double lift = Math.sin(age / delay * Math.PI) * 1.4;
            fr.at(0, lift, 0, D);
            Frame hop = new Frame().set(D[0], D[1], D[2], fr.r, fr.u, fr.f);
            penguinBody(out, hop, age, light);
            return;
        }
        double after = age - delay, fade = Math.max(0, 1 - after / Math.max(1, life - delay));
        if (fade <= 0) return;
        double wave = radius * Math.min(1, .3 + after / 5);
        FxMesh ring = Primitives.ring(1, .08, 32, 4);
        fr.at(0, .1, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.u[0], fr.u[1], fr.u[2]).scale(wave);
        cel(out, ring, Materials.ANIMAL, 0xFFFFFF, MeshFx.FULL_BRIGHT, true);
        POSE.scale(wave * 1.08);
        MeshFx.glow(ring, POSE, Materials.argb(.65f * (float) fade, 0xF5B7B1), out.glow());
        FxMesh chunk = Primitives.slab(1, 1, 1);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            fr.at(Math.cos(a) * wave * .85, .25 * fade, Math.sin(a) * wave * .85, B);
            POSE.origin(B[0], B[1], B[2]).aim(Math.cos(a), .4, Math.sin(a)).scale(.26, .18, .22);
            cel(out, chunk, Materials.ANIMAL, 0xFFFFFF, light, false);
        }
    }

    // ---- 5. Seith Magic (Bickslow) ----

    private static void doll(FxTarget out, double cx, double cy, double cz, double[] r, double[] u, double[] f,
                             double scale, int light) {
        FxMesh slab = Primitives.slab(1, 1, 1);
        POSE.origin(cx, cy, cz).axes(r, u, f).scale(.34 * scale, .48 * scale, .26 * scale);
        cel(out, slab, Materials.SEITH, 0x3D2A24, light, false);
        FxMesh eye = Primitives.sphere(1, 0);
        for (int s = -1; s <= 1; s += 2) {
            POSE.origin(cx + r[0] * s * .08 * scale + f[0] * .14 * scale,
                    cy + u[1] * .08 * scale,
                    cz + r[2] * s * .08 * scale + f[2] * .14 * scale).aim(0, 0, 1).scale(.055 * scale);
            MeshFx.glow(eye, POSE, 0xFFD4FFE9, out.glow());
        }
    }

    public static void lineFormation(FxTarget out, Frame fr, boolean tell, double z, double u, double age, int light) {
        int stack = 5;
        for (int i = 0; i < stack; i++) {
            double lift = tell ? (i - 2) * .36 * Math.min(1, u * 1.3) : (i - 2) * .36;
            fr.at(0, lift, .35, A);
            doll(out, A[0], A[1], A[2], fr.r, fr.u, fr.f, .85, light);
        }
        if (tell) return;
        fr.at(0, 0, z, A);
        fr.dir(0, 0, 1, Z);
        norm(Z);
        FxMesh blade = Primitives.crescent(.85, 1.05, .28, .09, 8);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(Math.PI / 2).scale(1);
        cel(out, blade, Materials.SEITH, 0xD4FFE9, MeshFx.FULL_BRIGHT, true);
        POSE.scale(1.15);
        MeshFx.glow(blade, POSE, Materials.argb(.55f, 0x1ABC9C), out.glow());
        tail(out, A, Z, Math.min(z, 2.4), .3, 0x1ABC9C, .8f);
    }

    public static void xFormation(FxTarget out, Frame fr, double radius, double age, double life, int light) {
        if (age >= life) return;
        double fade = age > life - 6 ? Math.max(0, (life - age) / 6) : 1;
        double snap = HeroShapes.snap(age, 3);
        double[][] c = new double[4][3];
        // The X spans the solid wall (Ice-Make: Shield size: narrow on a tap, wide when held).
        double w = radius * .85 * snap, h = .9 * com.arcaneguilds.magic.IceGuard.HEIGHT * snap;
        fr.at(-w, h, 0, c[0]);
        fr.at(w, -h, 0, c[1]);
        fr.at(w, h, 0, c[2]);
        fr.at(-w, -h, 0, c[3]);
        beam(out, c[0], c[1], .16, Materials.argb(.8f * (float) fade, 0x1ABC9C));
        beam(out, c[2], c[3], .16, Materials.argb(.8f * (float) fade, 0xD4FFE9));
        for (int i = 0; i < 4; i++) doll(out, c[i][0], c[i][1], c[i][2], fr.r, fr.u, fr.f, .9 * fade, light);
        fr.at(0, 0, 0, A);
        doll(out, A[0], A[1], A[2], fr.r, fr.u, fr.f, .95 * fade, light);
    }

    // ---- 6. Edolas Staves (Mystogan) ----

    public static void groundWave(FxTarget out, Frame fr, boolean tell, double u, double age, double life, int light) {
        if (tell) {
            MoveShapes.groundCracks(out, fr, u, 13L, 0x9B59B6);
            return;
        }
        double fade = age > life - 4 ? Math.max(0, (life - age) / 4) : 1;
        FxMesh ring = Primitives.ring(1, .09, 24, 4);
        for (int i = 0; i < 3; i++) {
            double h = .4 + i * .95 + (age * .14 % 1.0);
            fr.at(0, Math.min(3.1, h), 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.u[0], fr.u[1], fr.u[2]).scale((1.35 - i * .22) * fade);
            cel(out, ring, Materials.EDOLAS, 0x9B59B6, MeshFx.FULL_BRIGHT, true);
            MeshFx.glow(ring, POSE, Materials.argb(.45f * (float) fade, 0xF2F3F4), out.glow());
        }
    }

    public static void sacredSong(FxTarget out, Frame fr, double radius, boolean tell, double u, double age, int light) {
        sacredSong(out, fr, radius, tell, u, age, light, 0x9B59B6);
    }

    /** Step 2.7: the accent colour follows the move's fx.tint (Water Nebula blue, Stink Flame green). */
    public static void sacredSong(FxTarget out, Frame fr, double radius, boolean tell, double u, double age, int light, int accent) {
        FxMesh ring = Primitives.ring(1, .06, 28, 4);
        int litTop = tell ? 1 + (int) (u * 5) : 5;
        for (int i = 0; i < 5; i++) {
            double r = radius * (.45 + i * .12), y = 5.4 - i * .85;
            double spin = (i % 2 == 0 ? 1 : -1) * age * .15;
            fr.at(0, y, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.u[0], fr.u[1], fr.u[2]).roll(spin).scale(r);
            cel(out, ring, Materials.EDOLAS, i < litTop ? 0xF2F3F4 : accent, MeshFx.FULL_BRIGHT, true);
            POSE.scale(r * 1.08);
            MeshFx.glow(ring, POSE, Materials.argb(i < litTop ? .65f : .25f, accent), out.glow());
        }
        if (tell) return;
        fr.at(0, 5.6, 0, A);
        fr.at(0, .05, 0, B);
        beam(out, A, B, .95, Materials.argb(.55f, accent));
        beam(out, A, B, .4, Materials.argb(.95f, 0xF2F3F4));
        fr.at(0, .1, 0, C);
        POSE.origin(C[0], C[1], C[2]).aim(fr.u[0], fr.u[1], fr.u[2]).scale(radius);
        MeshFx.glow(ring, POSE, Materials.argb(.55f, 0xF2F3F4), out.glow());
    }

    // ---- 7. Dynamic Ice-Make (Lyon) ----

    public static void iceEagles(FxTarget out, double[] start, double[] target, boolean tell, double u,
                                 double age, int light) {
        FxMesh body = Primitives.crystal(1, .45, 5), wing = Primitives.blade(.55, .24, .03);
        for (int k = 0; k < 3; k++) Z[k] = target[k] - start[k];
        double dist = Math.sqrt(Z[0] * Z[0] + Z[1] * Z[1] + Z[2] * Z[2]);
        if (dist < .05) norm(Z); else norm(Z);
        cross(UP, Z, X);
        norm(X);
        cross(Z, X, Y);
        int count = tell ? 6 : 6;
        for (int i = 0; i < count; i++) {
            double ang = i * Math.PI / 3 + age * .18;
            double s = tell ? .05 : Math.clamp(u - i * .04, 0, 1);
            double arc = tell ? .55 : Math.sin(s * Math.PI) * 1.1;
            for (int k = 0; k < 3; k++) {
                A[k] = start[k] + (target[k] - start[k]) * s
                        + (X[k] * Math.cos(ang) + Y[k] * Math.sin(ang)) * arc;
            }
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).scale(.16, .16, .42);
            cel(out, body, Materials.LYON_ICE, 0xF0FBFF, light, true);
            double flap = Math.sin(age * .85 + i) * .55;
            for (int side = -1; side <= 1; side += 2) {
                POSE.origin(A[0], A[1], A[2]).aim(X[0] * side + Y[0] * flap - Z[0] * .2,
                        X[1] * side + Y[1] * flap - Z[1] * .2,
                        X[2] * side + Y[2] * flap - Z[2] * .2).scale(.85);
                cel(out, wing, Materials.LYON_ICE, 0xA9CCE3, light, true);
            }
        }
    }

    public static void snowDragon(FxTarget out, Frame fr, double headZ, double age, int light) {
        FxMesh horn = Primitives.crystal(1, .5, 4), seg = Primitives.sphere(1, 1);
        double hx = Math.sin(headZ * .35 - age * .3) * .45;
        fr.at(hx, 0, headZ, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.36, .32, .85);
        cel(out, horn, Materials.LYON_ICE, 0xF0FBFF, light, true);
        POSE.scale(.46, .42, 1.0);
        MeshFx.glow(horn, POSE, Materials.argb(.35f, 0xF0FBFF), out.glow());
        double[] prev = {A[0], A[1], A[2]};
        for (int i = 1; i <= 8; i++) {
            double zz = Math.max(0, headZ - i * .55);
            double sx = Math.sin(zz * .35 - age * .3) * .45;
            double sy = Math.cos(zz * .4 + age * .2) * .16;
            double[] cur = fr.at(sx, sy, zz, i % 2 == 0 ? T0 : T1);
            MoveShapes.rod(out, prev, cur, .28 - i * .02, .24 - i * .02, Materials.LYON_ICE, 0xA9CCE3, light, true);
            if (i % 2 == 1) {
                POSE.origin(cur[0], cur[1], cur[2]).axes(fr.r, fr.u, fr.f).scale(.22 - i * .01);
                cel(out, seg, Materials.LYON_ICE, 0xF0FBFF, light, true);
            }
            prev = cur;
        }
    }

    // ---- 8. Gravity Sword (Kagura) ----

    public static void sliceKata(FxTarget out, double[] start, double[] target, boolean tell, double age, int light) {
        if (tell) {
            FxMesh ring = Primitives.ring(1, .04, 24, 4);
            POSE.origin(start[0], start[1] - 1.3, start[2]).aim(0, 1, 0).scale(.85);
            MeshFx.glow(ring, POSE, Materials.argb(.65f, 0x7D3C98), out.glow());
            return;
        }
        double fade = age > 8 ? Math.max(0, (12 - age) / 4) : 1;
        if (fade <= 0) return;
        for (int k = 0; k < 3; k++) Z[k] = target[k] - start[k];
        if (Math.sqrt(Z[0] * Z[0] + Z[1] * Z[1] + Z[2] * Z[2]) < .05) { Z[0] = 0; Z[1] = 0; Z[2] = 1; }
        else norm(Z);
        cross(UP, Z, X);
        norm(X);
        cross(Z, X, Y);
        // Bold cel-shaded katana crescent slash arc + luminous steel/violet wave across the target.
        FxMesh blade = Primitives.crescent(.85, 1.35, .24, .06, 10);
        for (int k = 0; k < 3; k++) {
            T0[k] = X[k] * .65 + Y[k] * .65;
            T1[k] = -X[k] * .65 + Y[k] * .65;
            A[k] = target[k] + (X[k] * 1.15 + Y[k] * .9 + Z[k] * .45);
            B[k] = target[k] - (X[k] * 1.15 + Y[k] * .9 + Z[k] * .45);
        }
        norm(T0);
        POSE.origin(target[0], target[1], target[2]).axes(T0, Z, Y).scale(1.1);
        cel(out, blade, Materials.GRAVITY, 0xF5EEF8, MeshFx.FULL_BRIGHT, true);
        POSE.scale(1.22);
        MeshFx.glow(blade, POSE, Materials.argb(.65f * (float) fade, 0x7D3C98), out.glow());
        beam(out, A, B, .36, Materials.argb(.75f * (float) fade, 0x4A235A));
        beam(out, A, B, .13, Materials.argb(.95f * (float) fade, 0xF5EEF8));
    }

    public static void gravityChange(FxTarget out, Frame fr, double radius, double age, double life, int light) {
        if (age >= life) return;
        double fade = age > life - 8 ? Math.max(0, (life - age) / 8) : 1;
        FxMesh ring = Primitives.ring(1, .09, 32, 4);
        for (int k = 0; k < 2; k++) {
            double h = k == 0 ? .12 : 1.4 - (age * .12 % 1.2);
            fr.at(0, h, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.u[0], fr.u[1], fr.u[2]).scale(radius * (1 - k * .15));
            cel(out, ring, Materials.GRAVITY, 0x7D3C98, light, true);
            MeshFx.glow(ring, POSE, Materials.argb(.4f * (float) fade, 0xF5EEF8), out.glow());
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + age * .04, rr = radius * .68;
            double top = 2.6 - (age * .25 + i * .4) % 2.1;
            fr.at(Math.cos(a) * rr, top, Math.sin(a) * rr, B);
            fr.at(Math.cos(a) * rr, Math.max(.08, top - 1.0), Math.sin(a) * rr, C);
            beam(out, B, C, .12, Materials.argb(.75f * (float) fade, 0x7D3C98));
        }
    }

    // ---- 9. Heavenly Body (Jellal) ----

    public static void altairis(FxTarget out, Frame fr, boolean tell, double z, double age, int light) {
        double r = tell ? .22 + Math.min(.28, age * .035) : .48;
        fr.at(0, tell ? .75 : 0, z, A);
        FxMesh ball = Primitives.sphere(1, 1);
        POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).roll(age * .25).scale(r);
        MeshFx.body(ball, POSE, Materials.Tile.DEMON, 0xFF1B1F3A, 0xFF050814, MeshFx.FULL_BRIGHT, out.solid());
        MeshFx.outline(ball, POSE, MeshFx.outlineWidth(.026f, POSE), 0xFFF7DC6F, out.ink());
        FxMesh ring = Primitives.ring(1, .055, 24, 4);
        POSE.origin(A[0], A[1], A[2]).aim(fr.u[0] + fr.r[0] * .45, fr.u[1] + fr.r[1] * .45,
                fr.u[2] + fr.r[2] * .45).roll(age * .35).scale(r * 1.48);
        MeshFx.glow(ring, POSE, Materials.argb(.75f, 0xF7DC6F), out.glow());
        if (!tell) {
            fr.dir(0, 0, 1, Z);
            norm(Z);
            tail(out, A, Z, Math.min(z, 2.4), .24, 0x5B2C6F, .78f);
        }
    }

    // Big Dipper (7 points normalized inside -1..1).
    private static final double[][] DIPPER = {
        {-.85, -.25}, {-.50, -.15}, {-.18, -.05}, {.18, .08},
        {.22, .45}, {.72, .48}, {.78, .06}
    };

    public static void grandChariot(FxTarget out, Frame fr, double radius, double age, double fireAt, int light) {
        boolean fired = age >= fireAt;
        double after = age - fireAt, fade = fired ? Math.max(0, 1 - after / 14) : 1;
        if (fade <= 0) return;
        FxMesh star = Primitives.sphere(1, 0);
        FxMesh gndRing = Primitives.ring(1, .06, 16, 4);
        double[] sky = new double[3], gnd = new double[3], prev = null;
        for (int i = 0; i < 7; i++) {
            double gx = DIPPER[i][0] * radius * .85, gz = DIPPER[i][1] * radius * .85;
            fr.at(gx, 6.2, gz, sky);
            POSE.origin(sky[0], sky[1], sky[2]).aim(0, 0, 1).scale(.22 * (fired ? fade : 1));
            cel(out, star, Materials.STAR, 0xFFFFFF, MeshFx.FULL_BRIGHT, false);
            POSE.scale(.45 * (fired ? fade : 1));
            MeshFx.glow(star, POSE, Materials.argb(.75f * (float) fade, 0xF7DC6F), out.glow());
            fr.at(gx, .08, gz, gnd);
            POSE.origin(gnd[0], gnd[1], gnd[2]).aim(fr.u[0], fr.u[1], fr.u[2]).scale(.45 * fade);
            MeshFx.glow(gndRing, POSE, Materials.argb(.65f * (float) fade, 0xD6EAF8), out.glow());
            if (prev != null) beam(out, prev, sky, .05, Materials.argb(.55f * (float) fade, 0xD6EAF8));
            prev = sky.clone();
            if (fired && after >= i * .5 && after < i * .5 + 8) {
                beam(out, sky, gnd, .32, Materials.argb(.5f * (float) fade, 0xF7DC6F));
                beam(out, sky, gnd, .14, Materials.argb(.95f * (float) fade, 0xFFFFFF));
            }
        }
    }

    /**
     * Evan (Dec 18): Rainbow Fire: Stink Flame must be an AoE from ground level. Yellow flames burst up round the
     * aimed spot (Purple Net's flame ring in Romeo's yellow), with a stinking haze rolling low over the ground.
     */
    public static void stinkFlame(FxTarget out, Frame fr, double radius, double age, double life, int light) {
        if (age >= life) return;
        KitShapes.purpleNet(out, fr, radius, age, life, light, 0xE8D23A, 0x8DB600);
        double fade = age > life - 10 ? Math.max(0, (life - age) / 10) : Math.min(1, age / 4);
        FxMesh puff = Primitives.sphere(1, 1);
        for (int i = 0; i < 14; i++) {
            double a = MoveShapes.hash(i, 3) * Math.PI * 2, r = Math.sqrt(MoveShapes.hash(i, 5)) * radius * .85;
            double rise = (age * .045 + MoveShapes.hash(i, 7)) % 1.0, y = .15 + rise * 1.4;
            fr.at(Math.cos(a) * r, y, Math.sin(a) * r, A);
            double size = (.35 + .4 * rise) * (.8 + .4 * MoveShapes.hash(i, 9));
            POSE.origin(A[0], A[1], A[2]).aim(fr.u[0], fr.u[1], fr.u[2]).scale(size);
            MeshFx.glow(puff, POSE, Materials.argb((float) (.42 * fade * (1 - rise)), i % 3 == 0 ? 0xC9D33A : 0x9CB84A),
                    out.glow());
        }
    }

    /**
     * Evan (Dec 18): Gravity's "Strength" Kata should look like gravity, not a boot. A dark meteor drops on the aimed
     * spot under a gravity seal, then the ground caves in under Gravity Change's crush.
     */
    public static void gravityMeteor(FxTarget out, Frame fr, double radius, double age, double fireAt, double life,
                                     int light) {
        if (age >= life) return;
        if (age < fireAt) {
            double k = age / fireAt, h = 9 * (1 - k) * (1 - k) + .6;
            float seal = (float) Math.min(1, age / 4);
            for (int i = 0; i < 32; i++) {
                double a0 = i * Math.PI / 16 + age * .05, a1 = (i + 1) * Math.PI / 16 + age * .05;
                fr.at(Math.cos(a0) * radius, .07, Math.sin(a0) * radius, A);
                fr.at(Math.cos(a1) * radius, .07, Math.sin(a1) * radius, B);
                beam(out, A, B, .1, Materials.argb(.8f * seal, 0x9B59B6));
                fr.at(Math.cos(a0) * radius * .55, .07, Math.sin(a0) * radius * .55, A);
                fr.at(Math.cos(a1) * radius * .55, .07, Math.sin(a1) * radius * .55, B);
                beam(out, A, B, .06, Materials.argb(.6f * seal, 0xF5EEF8));
            }
            FxMesh rock = Primitives.sphere(1, 1);
            double size = .45 + radius * .18;
            fr.at(0, h, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.u[0], fr.u[1], fr.u[2]).roll(age * .4).scale(size);
            cel(out, rock, Materials.GRAVITY, Materials.GRAVITY.lit(), MeshFx.FULL_BRIGHT, false);
            POSE.scale(size * 1.6);
            MeshFx.glow(rock, POSE, Materials.argb(.55f, 0x9B59B6), out.glow());
            fr.at(0, h + 3.5, 0, B);
            beam(out, A, B, size * 1.1, Materials.argb(.45f, 0x7D3C98));
            beam(out, A, B, size * .45, Materials.argb(.8f, 0xF5EEF8));
            return;
        }
        double after = age - fireAt;
        gravityChange(out, fr, radius, after, life - fireAt, light);
        if (after < 8) {
            FxMesh ring = Primitives.ring(1, .08, 28, 4);
            fr.at(0, .1, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.u[0], fr.u[1], fr.u[2]).scale(radius * (.4 + after * .14));
            MeshFx.glow(ring, POSE, Materials.argb((float) (.9 * (1 - after / 8)), 0xF5EEF8), out.glow());
        }
    }

    /**
     * Evan (Dec 18): Open Gate: Taurus used Aquarius's water wave. Taurus now comes out of his own gate: a bull
     * spirit in brown and white with gold horns swings his great axe down, and the blow tears a line of earth shock
     * forward across the lane.
     */
    public static void taurusRampage(FxTarget out, Frame fr, double reach, double age, double life, int light) {
        if (age >= life) return;
        double rise = HeroShapes.snap(age, 4), fade = age > life - 6 ? Math.max(0, (life - age) / 6) : 1;
        if (rise * fade < .03) return;
        // The bull: a stout body, a white muzzle and two gold horns.
        FxMesh body = Primitives.crystal(1, .6, 6);
        fr.at(0, 1.15 * rise, .2, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.5, .95 * rise, .4);
        cel(out, body, Materials.EARTH, 0x8B5A2B, light, false);
        FxMesh head = Primitives.sphere(1, 1);
        fr.at(0, 2.1 * rise, .35, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.3 * rise);
        cel(out, head, Materials.CELESTIAL, 0xFFF8E1, light, false);
        FxMesh horn = Primitives.crystal(1, .35, 4);
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .32 * rise, 2.3 * rise, .35, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.r[0] * side + fr.u[0] * .7, fr.r[1] * side + fr.u[1] * .7,
                    fr.r[2] * side + fr.u[2] * .7).scale(.07, .07, .38 * rise);
            cel(out, horn, Materials.CELESTIAL, 0xF4D03F, light, false);
        }
        // The axe swings from overhead down in front of him over the first 6 ticks.
        double swing = Math.min(1, age / 6.0), ang = (1 - swing) * 1.9;
        double hy = 1.6 + Math.cos(ang) * 1.6, hz = .5 + Math.sin(ang) * 1.6;
        fr.at(.45, 1.6, .5, B);
        fr.at(.45, hy * rise, hz, C);
        beam(out, B, C, .09, Materials.argb(.95f, 0x6E4A24));
        FxMesh blade = Primitives.crescent(1, .9, .45, .2, 8);
        POSE.origin(C[0], C[1], C[2]).axes(fr.r, fr.u, fr.f).roll(ang).scale(.75, .75, .35);
        cel(out, blade, Materials.STEEL, 0xE8E8E8, light, false);
        MeshFx.glow(blade, POSE, Materials.argb(.35f * (float) fade, 0xF4D03F), out.glow());
        // The blow: a crack of earth shock racing forward with rocks kicked up along it.
        if (swing < 1) return;
        double run = Math.min(reach, (age - 6) * 1.6);
        FxMesh rock = Primitives.crystal(1, .7, 5);
        int n = (int) Math.max(1, run / .8);
        for (int i = 0; i < n; i++) {
            double z = 1.4 + i * .8, side = (MoveShapes.hash(i, 11) - .5) * .9;
            double h = (.25 + .45 * MoveShapes.hash(i, 13)) * fade * Math.max(0, 1 - (run - z) / 6);
            if (h < .03) continue;
            fr.at(side, h * .5, z, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(MoveShapes.hash(i, 17) * 3).scale(.22, h, .22);
            cel(out, rock, Materials.EARTH, 0xA0703A, light, false);
        }
        fr.at(0, .08, 1.2, A);
        fr.at(0, .08, 1.2 + run, B);
        beam(out, A, B, .28, Materials.argb(.6f * (float) fade, 0xF4D03F));
        beam(out, A, B, .1, Materials.argb(.9f * (float) fade, 0xFFF8E1));
    }
}
