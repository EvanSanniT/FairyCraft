package com.arcaneguilds.magic.client.fx;

/**
 * L6 hero slice: the three moves rebuilt to final quality, one per kind of move. Ice-Make: Shield
 * (defensive) is a translucent crystal flower that snaps open, shimmers, cracks after a hit and
 * shatters; Purple Rain (single target) is a stream of violet fireballs with gold cores and
 * flickering flame tongues; Soul Extinctor (beam and blast) is a black orb with a violet rim, a
 * black-cored beam and a dome blast. Pure geometry: positions are relative to the camera.
 */
public final class HeroShapes {
    private HeroShapes() {}

    private static final FxPose POSE = new FxPose();
    private static final double[] X = new double[3], Y = new double[3], Z = new double[3];

    /** Ease-out-back from 0 to 1 over {@code ticks}: the snap of the flower opening. */
    public static double snap(double age, double ticks) {
        double u = Math.clamp(age / ticks, 0, 1) - 1;
        return 1 + 2.7 * u * u * u + 1.7 * u * u;
    }

    // ---- Ice-Make: Shield ----

    public static final int PETALS = 12;
    /** Shield ink cracks: dark, thin. */
    public static final int CRACK = 0xFF1B2E44;

    /**
     * The crystal flower in the plane spanned by {@code right} and {@code up}, facing {@code fwd},
     * {@code radius} wide and {@code height} tall. {@code age} in ticks since it opened; {@code cracks}
     * = hits taken (0, 1 or more). Petals alternate two ice tones, with a shimmer sweeping round every
     * 10 ticks and a glowing crystal heart.
     */
    public static void shieldFlower(FxTarget out, double ox, double oy, double oz, double[] right, double[] up,
                                    double[] fwd, double radius, double height, double age, int cracks, int light) {
        double open = snap(age, 3);
        if (open <= 0.01) return;
        Materials.Material mat = Materials.ICE_GLASS;
        double shimmerAngle = (age % 10) / 10 * Math.PI * 2;
        FxMesh petal = Primitives.petal(1, .62, .12);
        for (int i = 0; i < PETALS; i++) {
            double c = (i + .5) * Math.PI * 2 / PETALS;
            double cx = Math.cos(c), cy = Math.sin(c);
            // Petal length reaches the ellipse radius x height at this angle.
            double len = 1 / Math.sqrt((cx / radius) * (cx / radius) + (cy / height) * (cy / height));
            for (int k = 0; k < 3; k++) {
                Y[k] = right[k] * cx + up[k] * cy; // radial
                X[k] = -right[k] * cy + up[k] * cx; // tangent
                Z[k] = fwd[k];
            }
            double s = len * open * (i % 2 == 0 ? 1 : .9);
            double push = (i % 2 == 0 ? .02 : .06);
            POSE.origin(ox + fwd[0] * push, oy + fwd[1] * push, oz + fwd[2] * push).axes(X, Y, Z)
                    .scale(s * .75, s, s * .9);
            int lit = Materials.argb(mat.alpha(), i % 2 == 0 ? mat.lit() : 0x7CD6F2);
            int shade = Materials.argb(mat.alpha(), mat.shade());
            MeshFx.body(petal, POSE, mat.tile(), lit, shade, light, out.translucent());
            MeshFx.outline(petal, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
            double d = Math.abs(Math.IEEEremainder(c - shimmerAngle, Math.PI * 2));
            if (d < .7) MeshFx.glow(petal, POSE, Materials.argb((float) (.35 * (1 - d / .7)), 0xE7FAFF), out.glow());
            if (cracks > 0 && (i * 7 + cracks) % 3 != 0) crack(out, i, cracks, len * open);
        }
        // Crystal heart.
        POSE.origin(ox + fwd[0] * .1, oy + fwd[1] * .1, oz + fwd[2] * .1).axes(right, up, fwd).scale(.16 * open);
        FxMesh heart = Primitives.sphere(1, 1);
        MeshFx.body(heart, POSE, mat.tile(), Materials.argb(1, 0xE7FAFF), Materials.argb(1, mat.lit()), light, out.solid());
        MeshFx.outline(heart, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
        POSE.scale(.26 * open);
        MeshFx.glow(heart, POSE, Materials.argb(.4f, 0xE7FAFF), out.glow());
    }

    private static final double[] CA = new double[3], CB = new double[3];

    // A jagged dark crack running out along one petal (petal frame already in X, Y, Z / POSE origin).
    private static void crack(FxTarget out, int petal, int cracks, double len) {
        double ox = POSE.ox + Z[0] * .09, oy = POSE.oy + Z[1] * .09, oz = POSE.oz + Z[2] * .09;
        double t = .15, side = 0;
        long h = petal * 0x9E3779B97F4A7C15L + cracks;
        for (int seg = 0; seg < 4; seg++) {
            h ^= h << 13;
            h ^= h >>> 7;
            h ^= h << 17;
            double nt = t + .17, ns = Math.clamp(side + ((h >>> 40) % 100 / 100.0 - .5) * .18, -.16, .16);
            for (int k = 0; k < 3; k++) {
                CA[k] = Y[k] * t * len + X[k] * side * len;
                CB[k] = Y[k] * nt * len + X[k] * ns * len;
            }
            Trails.beam(ox + CA[0], oy + CA[1], oz + CA[2], ox + CB[0], oy + CB[1], oz + CB[2], .025,
                    CRACK, out.translucent());
            t = nt;
            side = ns;
        }
    }

    // ---- Purple Rain ----

    /**
     * One violet fireball with a gold core at the head, flying along unit {@code dir}, with three
     * flickering flame tongues streaming back. {@code seed} varies the flicker between bolts.
     */
    public static void purpleBolt(FxTarget out, double hx, double hy, double hz, double[] dir, double age, long seed,
                                  int light) {
        Materials.Material mat = Materials.PURPLE_FLAME;
        FxMesh ball = Primitives.sphere(1, 1);
        double pulse = 1 + .08 * Math.sin(age * 2.3 + seed);
        POSE.origin(hx, hy, hz).aim(dir[0], dir[1], dir[2]).scale(.22 * pulse);
        MeshFx.body(ball, POSE, mat, light, out.solid());
        MeshFx.outline(ball, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
        POSE.scale(.11);
        MeshFx.glow(ball, POSE, Materials.argb(1, 0xFFD087), out.glow());
        POSE.scale(.27 * pulse);
        MeshFx.glow(ball, POSE, Materials.argb(.16f, 0xC77BFF), out.glow());
        FxMesh tongue = Primitives.lance(1, .5, 5, .25);
        for (int i = 0; i < 3; i++) {
            double a = seed * .7 + i * 2.1 + age * .9;
            double len = .6 + .2 * Math.sin(age * 3.1 + i + seed);
            double ox = Math.cos(a) * .08, oy = Math.sin(a) * .08;
            POSE.origin(hx, hy, hz).aim(-dir[0], -dir[1], -dir[2]).roll(a);
            double px = POSE.x[0] * ox + POSE.y[0] * oy, py = POSE.x[1] * ox + POSE.y[1] * oy,
                    pz = POSE.x[2] * ox + POSE.y[2] * oy;
            POSE.origin(hx + px, hy + py, hz + pz).scale(.16, .16, len);
            MeshFx.body(tongue, POSE, mat.tile(), Materials.argb(1, i == 0 ? 0xDC77F0 : mat.lit()),
                    Materials.argb(1, mat.shade()), light, out.solid());
            MeshFx.outline(tongue, POSE, MeshFx.outlineWidth(mat.outline() * .8f, POSE), Materials.INK, out.ink());
        }
    }

    // ---- Soul Extinctor ----

    public static final int DEMON_CORE = 0xFF1A0E24, DEMON_CORE_SHADE = 0xFF0B0610, DEMON_RIM = 0xC77BFF;

    /** The black orb with a violet rim growing between the hands; {@code radius} in blocks. */
    public static void demonOrb(FxTarget out, double cx, double cy, double cz, double radius, double age, int light) {
        if (radius <= 0.01) return;
        FxMesh ball = Primitives.sphere(1, 2);
        POSE.origin(cx, cy, cz).aim(0, 0, 1).roll(age * .2).scale(radius);
        MeshFx.body(ball, POSE, Materials.Tile.DEMON, DEMON_CORE, DEMON_CORE_SHADE, light, out.solid());
        MeshFx.outline(ball, POSE, MeshFx.outlineWidth(.03f, POSE), Materials.INK, out.ink());
        double flicker = .55 + .15 * Math.sin(age * 1.9);
        POSE.scale(radius * 1.28);
        MeshFx.glow(ball, POSE, Materials.argb((float) flicker, DEMON_RIM), out.glow());
        POSE.scale(radius * 1.6);
        MeshFx.glow(ball, POSE, Materials.argb((float) (flicker * .3), 0x9046BC), out.glow());
    }

    private static final double[] DIR = new double[3];

    /** The beam: a black cel core rod inside violet glow layers, thinning as it ends. */
    public static void demonBeam(FxTarget out, double ax, double ay, double az, double bx, double by, double bz,
                                 double age, double life, int light) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < .05) return;
        double fade = Math.clamp(1 - age / life, 0, 1);
        double w = .22 * (.4 + .6 * fade);
        DIR[0] = dx / len;
        DIR[1] = dy / len;
        DIR[2] = dz / len;
        POSE.origin(ax, ay, az).aim(DIR[0], DIR[1], DIR[2]).scale(w * .5, w * .5, len);
        FxMesh rod = Primitives.prism(6, 1);
        MeshFx.body(rod, POSE, Materials.Tile.DEMON, DEMON_CORE, DEMON_CORE_SHADE, light, out.solid());
        MeshFx.outline(rod, POSE, MeshFx.outlineWidth(.02f, POSE), Materials.INK, out.ink());
        Trails.layeredBeam(ax, ay, az, bx, by, bz, w, DEMON_RIM, 0x9046BC, false, 0,
                Math.max(2, (int) Math.min(16, len * 2)), out.glow());
    }

    public static final int DOME_TICKS = 16;

    /**
     * The dome blast at the beam's end: a dark core inside a smoky violet shell with a bright violet
     * rim and an ink line. The shell is translucent and writes depth, so nothing additive washes
     * it out to white against a day sky; it swells, holds, then collapses into the core.
     */
    public static void dome(FxTarget out, double cx, double cy, double cz, double maxRadius, double age, int light) {
        if (age < 0 || age >= DOME_TICKS) return;
        double grow = 1 - Math.pow(1 - Math.min(1, age / 6), 3);
        double collapse = age < 11 ? 1 : Math.max(0, 1 - (age - 11) / 5);
        double shell = maxRadius * grow * (.25 + .75 * collapse);
        double core = maxRadius * .5 * Math.min(1, age / 3) * (age < 9 ? 1 : Math.max(0, 1 - (age - 9) / 7));
        FxMesh ball = Primitives.sphere(1, 2);
        if (core > .02) {
            POSE.origin(cx, cy, cz).aim(0, 0, 1).roll(age * .15).scale(core, core * .85, core);
            MeshFx.body(ball, POSE, Materials.Tile.DEMON, DEMON_CORE, DEMON_CORE_SHADE, light, out.solid());
            MeshFx.outline(ball, POSE, MeshFx.outlineWidth(.035f, POSE), Materials.INK, out.ink());
        }
        if (shell < .05) return;
        float a = (float) (.62 * collapse + .2);
        POSE.origin(cx, cy, cz).aim(0, 0, 1).scale(shell, shell * .8, shell);
        MeshFx.body(ball, POSE, Materials.Tile.WHITE, Materials.argb(a * .75f, 0x7A35B0),
                Materials.argb(a, 0x25093A), MeshFx.FULL_BRIGHT, out.translucent());
        float rim = MeshFx.outlineWidth(.07f, POSE);
        MeshFx.outline(ball, POSE, rim, 0xFF000000 | DEMON_RIM, out.ink());
        MeshFx.outline(ball, POSE, rim + MeshFx.outlineWidth(.045f, POSE), Materials.INK, out.ink());
    }
}
