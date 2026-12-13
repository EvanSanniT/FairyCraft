package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/** Body overlays and held auras for the H slot. All shapes are original procedural meshes. */
public final class Step37Shapes {
    private Step37Shapes() {}

    private static final double TAU = Math.PI * 2;
    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], DIR = new double[3];
    private static final FxMesh PLATE = Primitives.prism(5, 1), FLARE = Primitives.lance(1, .36, 6, .15),
            ORB = Primitives.sphere(1, 1), RING = Primitives.ring(1, .07, 26, 4),
            ARC = Primitives.crescent(.8, 1.12, .32, .18, 8);
    private static final int INK = 0x130D1A, ICE = 0x9FE8FF;
    // The same hooked marks used by the Mirror Demon. Segments run over face, chest and shoulder.
    private static final double[][] MARKS = {
            {-.24, 1.90, .242, -.12, 1.80, .262, .018}, {-.12, 1.80, .262, -.16, 1.66, .262, .018},
            {-.24, 1.72, .242, -.10, 1.60, .262, .016},
            {-.14, 1.50, .135, -.06, 1.28, .135, .024}, {-.06, 1.28, .135, .10, 1.12, .135, .022},
            {-.06, 1.28, .135, -.18, 1.04, .135, .022}, {.10, 1.12, .135, .06, .90, .135, .018},
            {-.26, 1.46, .115, -.42, 1.40, .06, .02}, {-.42, 1.40, .06, -.46, 1.22, .10, .018}
    };

    /**
     * Evan (Dec 13: "these power ups look like shit, they need to be improved on a lot"). Each power-up now
     * reads as a whole-body transformation, not a few cones at the feet: a glowing aura shell round the body,
     * outlined cel flames (or smoke, or black god-fire) that leave the shoulders, back, arms and legs and climb
     * off the body, glowing eyes, a power circle turning under the feet and motes rising round the mage, plus
     * each power-up's own signature: Dragon Force's scales, White Drive's halo and light rays, Shadow Drive's
     * smoke and shadow pool, Demonization's marks, ice gauntlet and orbiting ice, and God's Wrath's black flame,
     * black lightning or black wind. All shapes are original procedural meshes.
     */
    public static void draw(FxCanvas c, Frame frame, float[] limbs, String preset, String school,
                            double age, int tint, boolean low) {
        switch (preset) {
            case "arcaneguilds:dragon_force" -> {
                int core = Materials.lighten(tint, .72f);
                shell(c, frame, age, tint, .17f);
                circle(c, frame, age, tint, core, 1.05, 8, low);
                flames(c, frame, age, tint, core, low ? 8 : 16, .82, .3, Look.CEL);
                if (limbs != null) {
                    scales(c, frame, limbs, tint);
                    eyes(c, frame, limbs, core, core, age);
                }
                motes(c, frame, age, core, low ? 5 : 12, false);
            }
            case "arcaneguilds:white_drive" -> {
                shell(c, frame, age, WHITE, .26f);
                circle(c, frame, age, GOLD, WHITE, 1.0, 12, low);
                rays(c, frame, age, low ? 6 : 12);
                halo(c, frame, age);
                flames(c, frame, age, tint, WHITE, low ? 6 : 12, .7, .22, Look.LIGHT);
                drive(c, frame, age, tint, low ? 4 : 9, false);
                if (limbs != null) eyes(c, frame, limbs, GOLD, WHITE, age);
                motes(c, frame, age, GOLD, low ? 6 : 14, true);
            }
            case "arcaneguilds:shadow_drive" -> {
                pool(c, frame, age, tint);
                shell(c, frame, age, tint, .1f);
                circle(c, frame, age, tint, Materials.lighten(tint, .4f), .95, 6, low);
                flames(c, frame, age, tint, tint, low ? 7 : 14, .8, .32, Look.SMOKE);
                smoke(c, frame, age, tint, low ? 6 : 14);
                drive(c, frame, age, tint, low ? 4 : 8, true);
                if (limbs != null) eyes(c, frame, limbs, SHADOW_EYE, 0xFFD6F4, age);
            }
            case "arcaneguilds:demonization" -> {
                shell(c, frame, age, tint, .13f);
                frost(c, frame, age, low ? 3 : 7);
                circle(c, frame, age, tint, ICE_WHITE, 1.0, 6, low);
                flames(c, frame, age, tint, tint, low ? 5 : 10, .7, .26, Look.GOD);
                devilMarks(c, frame, limbs, 1, age);
                if (limbs != null) {
                    gauntlet(c, frame, limbs, age, tint);
                    eyes(c, frame, limbs, ICE_WHITE, tint, age);
                }
                shards(c, frame, age, low ? 4 : 7);
                motes(c, frame, age, ICE_WHITE, low ? 4 : 9, false);
            }
            case "arcaneguilds:god_slayer_state" -> {
                boolean sky = school.endsWith("sky_god_slayer"), lightning = school.endsWith("lightning_god_slayer");
                shell(c, frame, age, tint, .12f);
                circle(c, frame, age, tint, Materials.lighten(tint, .5f), 1.1, 7, low);
                flames(c, frame, age, tint, tint, low ? (sky || lightning ? 4 : 8) : (sky || lightning ? 8 : 16),
                        .9, .32, Look.GOD);
                if (sky) wind(c, frame, age, tint, low ? 5 : 10);
                if (lightning) bolts(c, frame, age, tint, low ? 3 : 6);
                if (limbs != null) eyes(c, frame, limbs, tint, Materials.lighten(tint, .6f), age);
                motes(c, frame, age, tint, low ? 4 : 10, false);
            }
            default -> {
                shell(c, frame, age, tint, .14f);
                flames(c, frame, age, tint, Materials.lighten(tint, .7f), low ? 5 : 10, .7, .26, Look.CEL);
            }
        }
    }

    private enum Look { CEL, LIGHT, SMOKE, GOD }

    private static final int WHITE = 0xFFFDF2, GOLD = 0xFFD86B, ICE_WHITE = 0xE9FBFF, SHADOW_EYE = 0xE05CFF;
    private static final FxMesh TONGUE = Primitives.lance(1, .5, 5, .25), CRYSTAL = Primitives.crystal(1, .32, 6),
            STAR = Primitives.star(8, .42), SPARK = Primitives.star(4, .3), BAR = Primitives.slab(1, 1, 1);
    private static final Materials.Material FLAME = Materials.PURPLE_FLAME;

    /** Where the aura's flames leave the body: shoulders, upper back, elbows, hips, knees, the crown. */
    private static final double[][] EMIT = {
            {.28, 1.42, -.02}, {-.28, 1.42, -.02}, {.12, 1.3, -.17}, {-.12, 1.3, -.17}, {.4, 1.02, 0},
            {-.4, 1.02, 0}, {.2, .8, -.05}, {-.2, .8, -.05}, {.12, .38, .02}, {-.12, .38, .02}, {0, 1.95, -.05},
            {0, 1.05, -.2}, {.24, 1.2, .1}, {-.24, 1.2, .1}, {.1, .1, -.1}, {-.1, .1, .1}};

    /** A soft glow round the whole body, in two layers, breathing. */
    private static void shell(FxCanvas c, Frame f, double age, int tint, float alpha) {
        float breath = (float) (.82 + .18 * Math.sin(age * .2));
        f.at(0, .98, 0, A);
        POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.5, 1.06, .34);
        glow(c, ORB, tint, alpha * breath);
        POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.66, 1.24, .48);
        glow(c, ORB, tint, alpha * .45f * breath);
    }

    /**
     * The aura's flames: each tongue is born on the body, swells as it climbs and leans back off it, then thins
     * out; they are staggered so the aura never pulses as one. CEL and LIGHT are bright outlined flames with a
     * hot core (LIGHT without ink, so it reads as light); SMOKE and GOD are black, with the tint on the edge and
     * a thin glowing core (Shadow Drive's smoke, God Slayer black fire).
     */
    private static void flames(FxCanvas c, Frame f, double age, int tint, int core, int n, double size,
                               double width, Look look) {
        for (int i = 0; i < n; i++) {
            double[] e = EMIT[i % EMIT.length];
            double seed = MoveShapes.hash(i, 11), period = 13 + 9 * MoveShapes.hash(i, 12);
            double t = frac(age / period + seed);
            double ox = e[0], oz = e[2], ol = Math.max(.05, Math.sqrt(ox * ox + oz * oz));
            double sway = .09 * Math.sin(age * .23 + i * 1.7);
            double x = e[0] + ox / ol * .1 * t + sway * t + (MoveShapes.hash(i, 13) - .5) * .08;
            double y = e[1] + .55 * t;
            double z = e[2] + oz / ol * .1 * t - .12 * t;
            f.at(x, y, z, A);
            f.dir(ox / ol * .32 + sway, 1, oz / ol * .32 - .22, DIR);
            double life = Math.sin(Math.PI * t);
            double len = size * (.45 + .75 * MoveShapes.hash(i, 14)) * (.3 + .7 * life);
            double w = width * (1.1 - .7 * t);
            float alpha = (float) Math.min(1, life * 1.6);
            POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(i * 1.3 + age * .05).scale(w, w, len);
            switch (look) {
                case CEL -> {
                    MeshFx.body(TONGUE, POSE, FLAME.tile(), Materials.argb(alpha, i % 3 == 0 ? core : tint),
                            Materials.argb(alpha, Materials.darken(tint, .55f)), c.light(),
                            alpha > .97f ? c.solid() : c.translucent());
                    MeshFx.outline(TONGUE, POSE, MeshFx.outlineWidth(.022f, POSE), Materials.argb(alpha, INK & 0xFFFFFF), c.ink());
                    POSE.scale(w * .45, w * .45, len * .7);
                    glow(c, TONGUE, core, alpha * .8f);
                }
                case LIGHT -> {
                    glow(c, TONGUE, tint, alpha * .7f);
                    POSE.scale(w * .45, w * .45, len * .8);
                    glow(c, TONGUE, core, alpha * .9f);
                }
                case SMOKE, GOD -> {
                    MeshFx.body(TONGUE, POSE, Materials.DEMON.tile(), Materials.argb(alpha, INK),
                            Materials.argb(alpha, 0x09070C), c.light(), alpha > .97f ? c.solid() : c.translucent());
                    MeshFx.outline(TONGUE, POSE, MeshFx.outlineWidth(look == Look.GOD ? .03f : .02f, POSE),
                            Materials.argb(alpha * .9f, tint), c.ink());
                    if (look == Look.GOD) {
                        POSE.scale(w * .3, w * .3, len * .75);
                        glow(c, TONGUE, core, alpha * .75f);
                    }
                }
            }
        }
    }

    /** A power circle turning under the feet: two rings, a star and runes riding the outer ring. */
    private static void circle(FxCanvas c, Frame f, double age, int tint, int light, double radius, int runes,
                               boolean low) {
        f.dir(0, 1, 0, DIR);
        f.at(0, .04, 0, A);
        float pulse = (float) (.75 + .25 * Math.sin(age * .18));
        POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(age * .05).scale(radius);
        glow(c, RING, tint, .85f * pulse);
        POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(-age * .08).scale(radius * .74);
        glow(c, RING, light, .6f * pulse);
        POSE.origin(A[0], A[1] + .01, A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(age * .03).scale(radius * .62, radius * .62, .01);
        glow(c, STAR, tint, .3f * pulse);
        if (low) runes = Math.max(3, runes / 2);
        for (int i = 0; i < runes; i++) {
            double a = TAU * i / runes - age * .05;
            f.at(Math.cos(a) * radius * .87, .06, Math.sin(a) * radius * .87, B);
            POSE.origin(B[0], B[1], B[2]).aim(DIR[0], DIR[1], DIR[2]).roll(a).scale(.07, .07, .01);
            glow(c, SPARK, light, .9f * pulse);
        }
    }

    /** Small lights rising round the body and fading (embers, sparkles, frost). */
    private static void motes(FxCanvas c, Frame f, double age, int rgb, int n, boolean sparkle) {
        for (int i = 0; i < n; i++) {
            double t = frac(age / (28 + 14 * MoveShapes.hash(i, 21)) + MoveShapes.hash(i, 22));
            double a = TAU * MoveShapes.hash(i, 23) + age * .015, r = .4 + .45 * MoveShapes.hash(i, 24);
            f.at(Math.cos(a) * r, .1 + 2.2 * t, Math.sin(a) * r, A);
            float alpha = (float) Math.sin(Math.PI * t);
            if (sparkle) {
                f.dir(0, 0, 1, DIR);
                POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(age * .2 + i).scale(.07 * (1 - .4 * t), .07 * (1 - .4 * t), .01);
                glow(c, SPARK, rgb, alpha);
            } else {
                POSE.origin(A[0], A[1], A[2]).scale(.035 * (1.2 - .5 * t));
                glow(c, ORB, rgb, alpha);
            }
        }
    }

    /** Glowing eyes on the face, with a soft bloom round each. */
    private static void eyes(FxCanvas c, Frame f, float[] limbs, int rgb, int bloom, double age) {
        float flicker = (float) (.85 + .15 * Math.sin(age * .9));
        for (int side = -1; side <= 1; side += 2) {
            // A narrow glowing slit over each eye (a round bloom read as cartoon "googly" eyes on the bench).
            limb(f, limbs, MoveShapes.HEAD, side * 2.0, -3.5, -4.12, A);
            POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.085, .028, .012);
            glow(c, BAR, rgb, flicker);
            POSE.scale(.05, .014, .014);
            glow(c, BAR, bloom, flicker);
        }
    }

    /** White Drive: a gold halo standing behind the head. */
    private static void halo(FxCanvas c, Frame f, double age) {
        f.at(0, 1.98, -.26, A);
        f.dir(0, 0, 1, DIR);
        float pulse = (float) (.8 + .2 * Math.sin(age * .25));
        POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(age * .04).scale(.34);
        glow(c, RING, GOLD, pulse);
        POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(-age * .06).scale(.27);
        glow(c, RING, WHITE, .8f * pulse);
        POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(age * .02).scale(.2, .2, .01);
        glow(c, STAR, GOLD, .35f * pulse);
    }

    /** White Drive: rays of light fanning out from behind the upper back, each pulsing in length. */
    private static void rays(FxCanvas c, Frame f, double age, int n) {
        for (int i = 0; i < n; i++) {
            double a = TAU * i / n + age * .012;
            double len = .75 + .4 * (.5 + .5 * Math.sin(age * .21 + i * 2.3));
            f.at(Math.cos(a) * .18, 1.4 + Math.sin(a) * .18, -.24, A);
            f.dir(Math.cos(a), Math.sin(a), -.18, DIR);
            POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).scale(.035, .035, len);
            POSE.origin(A[0] + DIR[0] * len * .5, A[1] + DIR[1] * len * .5, A[2] + DIR[2] * len * .5);
            glow(c, BAR, i % 2 == 0 ? WHITE : GOLD, .55f);
        }
    }

    /** Shadow Drive: a pool of shadow on the ground, its edge rippling. */
    private static void pool(FxCanvas c, Frame f, double age, int tint) {
        f.at(0, .02, 0, A);
        f.dir(0, 1, 0, DIR);
        double r = .9 + .05 * Math.sin(age * .17);
        POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(age * .02).scale(r, r, .02);
        darkEdge(c, Primitives.prism(18, 1), tint, .8f, .02f);
    }

    /** Shadow Drive: balls of smoke rolling up off the body and swelling as they fade. */
    private static void smoke(FxCanvas c, Frame f, double age, int tint, int n) {
        for (int i = 0; i < n; i++) {
            double t = frac(age / (22 + 10 * MoveShapes.hash(i, 31)) + MoveShapes.hash(i, 32));
            double a = TAU * MoveShapes.hash(i, 33), r = .25 + .3 * t;
            f.at(Math.cos(a) * r, .3 + 1.9 * t, Math.sin(a) * r - .2 * t, A);
            // Small, soft and stretched upward so they read as smoke, not bubbles (bench check, Dec 13).
            double size = .06 + .1 * t;
            float alpha = (float) (Math.sin(Math.PI * t) * .55);
            POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(i).scale(size, size * 1.6, size);
            MeshFx.body(ORB, POSE, Materials.DEMON.tile(), Materials.argb(alpha, Materials.darken(tint, .3f)),
                    Materials.argb(alpha, INK), c.light(), c.translucent());
        }
    }

    /** Demonization: cold mist creeping out along the ground. */
    private static void frost(FxCanvas c, Frame f, double age, int n) {
        for (int i = 0; i < n; i++) {
            double t = frac(age / 30 + MoveShapes.hash(i, 41));
            double a = TAU * MoveShapes.hash(i, 42) + t * .4, r = .2 + .9 * t;
            f.at(Math.cos(a) * r, .1 + .1 * t, Math.sin(a) * r, A);
            POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.22 + .25 * t, .09, .22 + .25 * t);
            glow(c, ORB, ICE_WHITE, (float) (Math.sin(Math.PI * t) * .35));
        }
    }

    /** Demonization: black ice crystals grown along the marked arm, edged in ice blue. */
    private static void gauntlet(FxCanvas c, Frame f, float[] limbs, double age, int tint) {
        for (int n = 0; n < 5; n++) {
            double y = 2.5 + n * 1.8;
            limb(f, limbs, MoveShapes.LEFT_ARM, 2.4, y, (n % 2 == 0 ? -1 : 1) * .8, A);
            limb(f, limbs, MoveShapes.LEFT_ARM, 6.5, y + 1.6, (n % 2 == 0 ? -1.6 : 1.6), B);
            double len = .2 + .05 * (n % 3);
            POSE.origin(A[0], A[1], A[2]).aim(B[0] - A[0], B[1] - A[1], B[2] - A[2]).roll(n).scale(.08, .08, len);
            darkEdge(c, CRYSTAL, tint, .95f, .018f);
            POSE.scale(.04, .04, len * .9);
            glow(c, CRYSTAL, tint, .45f + .1f * (float) Math.sin(age * .3 + n));
        }
    }

    /** Demonization: ice shards orbiting the body, bobbing. */
    private static void shards(FxCanvas c, Frame f, double age, int n) {
        for (int i = 0; i < n; i++) {
            double a = TAU * i / n + age * .05, bob = .12 * Math.sin(age * .12 + i * 1.9);
            f.at(Math.cos(a) * .82, .7 + (i % 3) * .38 + bob, Math.sin(a) * .82, A);
            f.dir(Math.cos(a) * .3, 1, Math.sin(a) * .3, DIR);
            POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(age * .1 + i).scale(.07, .07, .24);
            solid(c, CRYSTAL, Materials.ICE_GLASS, ICE_WHITE, .9f);
            glow(c, CRYSTAL, 0x9FE8FF, .35f);
        }
    }

    /** Sky God's Wrath: black wind arcs spiralling up round the body. */
    private static void wind(FxCanvas c, Frame f, double age, int tint, int n) {
        for (int i = 0; i < n; i++) {
            double t = frac(age / 24 + i / (double) n);
            double a = TAU * t * 1.5 + i * 1.1, r = .62 + .2 * t;
            f.at(Math.cos(a) * r, .1 + 2.0 * t, Math.sin(a) * r, A);
            f.dir(-Math.sin(a), .35, Math.cos(a), DIR);
            float alpha = (float) Math.sin(Math.PI * t);
            POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(a).scale(.55 * (1 - .3 * t));
            MeshFx.body(ARC, POSE, Materials.DEMON.tile(), Materials.argb(alpha, INK), Materials.argb(alpha, 0x09070C),
                    c.light(), c.translucent());
            MeshFx.outline(ARC, POSE, MeshFx.outlineWidth(.025f, POSE), Materials.argb(alpha, tint), c.ink());
        }
    }

    /** Lightning God's Wrath: black lightning forking off the body, redrawn every few ticks. */
    private static void bolts(FxCanvas c, Frame f, double age, int tint, int n) {
        long flash = (long) Math.floor(age / 3);
        for (int i = 0; i < n; i++) {
            long seed = flash * 31 + i;
            if (MoveShapes.hash(seed, 51) < .25) continue;
            double[] e = EMIT[(int) (MoveShapes.hash(seed, 52) * EMIT.length)];
            double ox = e[0], oy = e[1], oz = e[2];
            double ang = TAU * MoveShapes.hash(seed, 53);
            for (int k = 0; k < 4; k++) {
                double nx = ox + Math.cos(ang) * .22 + (MoveShapes.hash(seed, 60 + k) - .5) * .25;
                double ny = oy + (MoveShapes.hash(seed, 70 + k) - .35) * .3;
                double nz = oz + Math.sin(ang) * .22 + (MoveShapes.hash(seed, 80 + k) - .5) * .25;
                f.at(ox, oy, oz, A);
                f.at(nx, ny, nz, B);
                double dx = B[0] - A[0], dy = B[1] - A[1], dz = B[2] - A[2];
                double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                POSE.origin((A[0] + B[0]) / 2, (A[1] + B[1]) / 2, (A[2] + B[2]) / 2).aim(dx, dy, dz)
                        .scale(.035, .035, len * 1.1);
                darkEdge(c, BAR, tint, 1f, .02f);
                POSE.scale(.014, .014, len * 1.1);
                glow(c, BAR, Materials.lighten(tint, .5f), .7f);
                ox = nx;
                oy = ny;
                oz = nz;
            }
        }
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    private static void scales(FxCanvas c, Frame frame, float[] limbs, int tint) {
        for (int side = -1; side <= 1; side += 2) {
            int arm = side < 0 ? MoveShapes.LEFT_ARM : MoveShapes.RIGHT_ARM;
            MoveShapes.limbPoint(limbs, arm, 0, 1, -2.8, A);
            MoveShapes.limbPoint(limbs, arm, 0, 9, -2.8, B);
            for (int n = 0; n < 5; n++) {
                double t = n / 5.0;
                frame.at(A[0] + (B[0] - A[0]) * t + side * (.02 + .02 * (n % 2)),
                        A[1] + (B[1] - A[1]) * t, A[2] + (B[2] - A[2]) * t, DIR);
                POSE.origin(DIR[0], DIR[1], DIR[2]).axes(frame.r, frame.u, frame.f)
                        .roll(side * .23).scale(.112, .12, .046);
                solid(c, PLATE, Materials.IRON, tint, .95f);
                glow(c, PLATE, tint, .23f);
            }
            for (int n = 0; n < 3; n++) {
                limb(frame, limbs, MoveShapes.HEAD, side * (2.9 + .27 * n), -5.3 + n * 1.35, -4.7, A);
                POSE.origin(A[0], A[1], A[2]).axes(frame.r, frame.u, frame.f).roll(side * .3).scale(.068, .077, .031);
                solid(c, PLATE, Materials.IRON, tint, 1f);
                glow(c, PLATE, tint, .34f);
            }
        }
    }

    /** Reused by TeacherFx for round two. Player cheek marks use the captured head transform. */
    public static void devilMarks(FxCanvas c, Frame frame, float[] limbs, double scale, double age) {
        float pulse = (float) (.62 + .17 * Math.sin(age * .16));
        for (int i = 0; i < MARKS.length; i++) {
            double[] k = MARKS[i];
            if (limbs != null && i < 3) {
                limb(frame, limbs, -16 * k[0], -16 * (k[1] - 1.48), -4.85, A);
                limb(frame, limbs, -16 * k[3], -16 * (k[4] - 1.48), -4.85, B);
            } else {
                double forward = limbs == null ? 0 : .04;
                frame.at(k[0], k[1], k[2] + forward, A);
                frame.at(k[3], k[4], k[5] + forward, B);
            }
            double dx = B[0] - A[0], dy = B[1] - A[1], dz = B[2] - A[2];
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double thick = k[6] * scale;
            POSE.origin((A[0] + B[0]) / 2, (A[1] + B[1]) / 2, (A[2] + B[2]) / 2)
                    .aim(dx, dy, dz).scale(thick, thick, length * 1.08);
            darkEdge(c, PLATE, ICE, pulse, (float) thick * .35f);
        }
    }

    private static void limb(Frame frame, float[] limbs, int part, double x, double y, double z, double[] result) {
        MoveShapes.limbPoint(limbs, part, x, y, z, result);
        frame.at(result[0], result[1], result[2], result);
    }

    private static void limb(Frame frame, float[] limbs, double x, double y, double z, double[] result) {
        limb(frame, limbs, MoveShapes.HEAD, x, y, z, result);
    }

    private static void drive(FxCanvas c, Frame f, double age, int tint, int count, boolean shadow) {
        for (int i = 0; i < count; i++) {
            double phase = (age / 16 + i * .21) % 1, side = i % 2 == 0 ? -1 : 1;
            f.at(side * (.2 + .42 * phase), .45 + i % 3 * .32 + phase * .28, -.25 - phase * .92, A);
            f.dir(side * .28, .15, -1, DIR);
            POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(age * .045 + i * .53)
                    .scale(.4 - .16 * phase, .3, shadow ? .5 : .83);
            if (shadow) {
                solid(c, ORB, Materials.DEMON, INK, (float) (.88 - .43 * phase));
                MeshFx.outline(ORB, POSE, MeshFx.outlineWidth(.009f, POSE),
                        Materials.argb((float) (.54 * (1 - phase * .65)), tint), c.ink());
            } else glow(c, FLARE, tint, (float) (.84 * (1 - phase * .62)));
        }
    }

    private static void darkEdge(FxCanvas c, FxMesh mesh, int edge, float alpha, float width) {
        MeshFx.body(mesh, POSE, Materials.DEMON.tile(), Materials.argb(1, INK), Materials.argb(1, 0x09070C),
                c.light(), c.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(width, POSE), Materials.argb(alpha, edge), c.ink());
    }

    private static void solid(FxCanvas c, FxMesh mesh, Materials.Material material, int rgb, float alpha) {
        MeshFx.body(mesh, POSE, material.tile(), Materials.argb(alpha, rgb), Materials.argb(alpha, Materials.darken(rgb, .54f)),
                c.light(), alpha > .97f ? c.solid() : c.translucent());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(.025f, POSE), Materials.INK, c.ink());
    }

    private static void glow(FxCanvas c, FxMesh mesh, int rgb, float alpha) {
        MeshFx.glow(mesh, POSE, Materials.argb(alpha, rgb), c.glow());
    }
}
