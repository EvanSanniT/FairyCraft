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
    private static final int INK = 0x130D1A, ICE = 0x9FE8FF, FULL_BRIGHT = 0xF000F0;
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
     * reads as a whole-body transformation, not a few cones at the feet (round 3: the aura round the body and the
     * skin marks are drawn on the player model by PowerUpSkin),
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
                int elemTint = dragonElementTint(school, tint);
                int elemEdge = dragonElementEdge(school, elemTint);
                int core = Materials.lighten(elemTint, .72f);
                eruption(c, frame, erupt, elemTint, core, Look.LIGHT, low);
                eruptCircle(c, frame, age, elemTint, core, 1.05, 8, low);
                dragonScales(c, frame, limbs, school, elemTint, elemEdge, age, low);
                dragonElementAccent(c, frame, school, elemTint, elemEdge, core, age, low);
                if (limbs != null) eyes(c, frame, limbs, core, elemTint, age);
                motes(c, frame, age, core, low ? 5 : 12, school.contains("lightning") || school.contains("white"));
            }
            case "arcaneguilds:white_drive" -> {
                eruption(c, frame, erupt, tint, WHITE, Look.LIGHT, low);
                eruptCircle(c, frame, age, GOLD, WHITE, 1.0, 12, low);
                rays(c, frame, age, low ? 6 : 12);
                halo(c, frame, age);
                drive(c, frame, age, tint, low ? 4 : 9, false);
                if (limbs != null) eyes(c, frame, limbs, GOLD, WHITE, age);
                motes(c, frame, age, GOLD, low ? 6 : 14, true);
            }
            case "arcaneguilds:shadow_drive" -> {
                eruption(c, frame, erupt, tint, tint, Look.SMOKE, low);
                pool(c, frame, age, tint);
                eruptCircle(c, frame, age, tint, Materials.lighten(tint, .4f), .95, 6, low);
                smoke(c, frame, age, tint, low ? 6 : 14);
                drive(c, frame, age, tint, low ? 4 : 8, true);
                if (limbs != null) eyes(c, frame, limbs, SHADOW_EYE, 0xFFD6F4, age);
            }
            case "arcaneguilds:demonization" -> {
                eruption(c, frame, erupt, tint, ICE_WHITE, Look.LIGHT, low);
                frost(c, frame, age, low ? 3 : 7);
                eruptCircle(c, frame, age, tint, ICE_WHITE, 1.0, 6, low);
                if (limbs != null) {
                    gauntlet(c, frame, limbs, age, tint);
                    eyes(c, frame, limbs, ICE_WHITE, tint, age);
                }
                shards(c, frame, age, low ? 4 : 7);
                motes(c, frame, age, ICE_WHITE, low ? 4 : 9, false);
            }
            case "arcaneguilds:god_slayer_state" -> {
                boolean sky = school.endsWith("sky_god_slayer"), lightning = school.endsWith("lightning_god_slayer");
                int core = Materials.lighten(tint, .58f);
                eruption(c, frame, erupt, tint, core, Look.GOD, low);
                eruptCircle(c, frame, age, tint, core, 1.1, 7, low);
                godHalo(c, frame, school, tint, core, age, low);
                godShoulderFlames(c, frame, tint, core, age, low);
                if (sky) wind(c, frame, age, tint, low ? 5 : 10);
                if (lightning) bolts(c, frame, age, tint, low ? 3 : 6);
                if (limbs != null) eyes(c, frame, limbs, tint, core, age);
                motes(c, frame, age, tint, low ? 4 : 10, lightning);
            }
            default -> {}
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

    private static double windX, windZ, erupt = 1e9;

    /**
     * Set by the player layer before {@link #draw}: the body-frame wind (blocks a tick, +x right, +z forward, already
     * reversed so flames trail behind) and ticks since the power-up's eruption began.
     */
    public static void motion(double wx, double wz, double eruptAge) {
        double l = Math.sqrt(wx * wx + wz * wz), cap = .35;
        windX = l > cap ? wx * cap / l : wx;
        windZ = l > cap ? wz * cap / l : wz;
        erupt = eruptAge;
    }

    /** One flame piece in the given look, at {@code at} pointing along {@code dir}. */
    private static void tongue(FxCanvas c, Look look, double[] at, double[] dir, double w, double len, double roll,
                               int tint, int core, float alpha, boolean hot) {
        if (len < .02 || alpha <= .01f) return;
        POSE.origin(at[0], at[1], at[2]).aim(dir[0], dir[1], dir[2]).roll(roll).scale(w, w, len);
        switch (look) {
            case CEL -> {
                MeshFx.body(TONGUE, POSE, FLAME.tile(), Materials.argb(alpha, hot ? core : tint),
                        Materials.argb(alpha, Materials.darken(tint, .55f)), c.light(),
                        alpha > .97f ? c.solid() : c.translucent());
                MeshFx.outline(TONGUE, POSE, MeshFx.outlineWidth(.022f, POSE), Materials.argb(alpha, INK), c.ink());
                POSE.scale(w * .45, w * .45, len * .7);
                glow(c, TONGUE, core, alpha * .8f);
            }
            case LIGHT -> {
                glow(c, TONGUE, tint, alpha * .7f);
                POSE.scale(w * .45, w * .45, len * .8);
                glow(c, TONGUE, core, alpha * .9f);
            }
            case SMOKE, GOD -> {
                // Round 3 + Step 4.17: dark god-fire has a bold obsidian-black flame heart edged sharply in the god
                // element's color so it reads unmistakably in both daylight and night.
                POSE.scale(w * 1.32, w * 1.32, len);
                glow(c, TONGUE, tint, alpha * (look == Look.GOD ? .82f : .5f));
                POSE.scale(w * .68, w * .68, len * .86);
                MeshFx.body(TONGUE, POSE, Materials.DEMON.tile(), Materials.argb(Math.min(1f, alpha * .9f), 0x0A060E),
                        Materials.argb(Math.min(1f, alpha * .9f), 0x050308), FULL_BRIGHT, c.translucent());
                if (look == Look.GOD) {
                    MeshFx.outline(TONGUE, POSE, MeshFx.outlineWidth(.022f, POSE),
                            Materials.argb(alpha * .88f, tint), c.ink());
                    POSE.scale(w * .24, w * .24, len * .58);
                    glow(c, TONGUE, core, alpha * .55f);
                }
            }
        }
    }



    /**
     * Pick 1 (Evan, Dec 13): the eruption, the first second of a power-up. A column of the power-up's flames shoots
     * up round the mage, a flash fills the body, and two shockwaves race out along the ground, then it all settles
     * into the held aura. The server holds spells back until it ends (PowerUps.ERUPT_TICKS).
     */
    private static void eruption(FxCanvas c, Frame f, double e, int tint, int core, Look look, boolean low) {
        if (e < 0 || e > 32) return;
        double rise = 1 - Math.pow(1 - Math.min(1, e / 6), 3);
        float fade = (float) (e < 18 ? 1 : 1 - (e - 18) / 14);
        int n = low ? 8 : 16;
        for (int i = 0; i < n; i++) {
            double a = TAU * i / n + e * .08, r = .35 + .25 * MoveShapes.hash(i, 91) + .12 * Math.sin(e * .5 + i);
            f.at(Math.cos(a) * r, 0, Math.sin(a) * r, A);
            f.dir(Math.cos(a) * .12, 1, Math.sin(a) * .12, DIR);
            double len = (2.2 + 1.4 * MoveShapes.hash(i, 92)) * rise * (.85 + .15 * Math.sin(e * 2.3 + i));
            tongue(c, look, A, DIR, .34, len, a + e * .2, tint, core, fade * .7f, i % 2 == 0);
        }
        // The flash through the body.
        f.at(0, 1.1, 0, A);
        // Brief and body-sized: a big lasting flash read as an egg shell round the mage on the bench.
        POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.4 + e * .04, .85 + e * .03, .32 + e * .04);
        glow(c, ORB, core, (float) Math.max(0, .45 * (1 - e / 6)));
        // Two shockwaves along the ground.
        f.dir(0, 1, 0, DIR);
        for (int k = 0; k < 2; k++) {
            double w = e - k * 4;
            if (w < 0 || w > 16) continue;
            f.at(0, .05, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).scale(.6 + 3.6 * w / 16);
            glow(c, RING, k == 0 ? tint : core, (float) (1 - w / 16));
        }
    }

    private static float fade = 1;

    /**
     * Round 3 (Evan, Dec 13): the power circle only flashes under the feet during the eruption, growing out and
     * fading; held all the time it read as standing on a spell circle.
     */
    private static void eruptCircle(FxCanvas c, Frame f, double age, int tint, int light, double radius, int runes,
                                    boolean low) {
        if (erupt < 0 || erupt > 36) return;
        double open = 1 - Math.pow(1 - Math.min(1, erupt / 8), 3);
        fade = (float) (erupt < 20 ? 1 : 1 - (erupt - 20) / 16);
        circle(c, f, age, tint, light, radius * (.4 + .9 * open), runes, low);
        fade = 1;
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
        for (int side = -1; side <= 1; side += 2) eye(c, f, limbs, side, rgb, bloom, age);
    }

    /** One eye, {@code side} -1 for the mage's right. A narrow slit: a round bloom read as cartoon "googly" eyes on the bench. */
    static void eye(FxCanvas c, Frame f, float[] limbs, int side, int rgb, int bloom, double age) {
        float flicker = (float) (.85 + .15 * Math.sin(age * .9));
        limb(f, limbs, MoveShapes.HEAD, side * 2.0, -3.5, -4.12, A);
        POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.085, .028, .012);
        glow(c, BAR, rgb, flicker);
        POSE.scale(.05, .014, .014);
        glow(c, BAR, bloom, flicker);
    }

    /** Elemental Dragon Force palette (Step 4.17). */
    private static int dragonElementTint(String school, int fallback) {
        if (school.contains("fire")) return 0xFF7B24;
        if (school.contains("iron")) return 0xA8B8CA;
        if (school.contains("sky")) return 0x72E4C0;
        if (school.contains("lightning")) return 0xFFD43B;
        if (school.contains("poison")) return 0x9CE04B;
        if (school.contains("white")) return 0xFFF2C2;
        if (school.contains("shadow")) return 0x7C48B8;
        return fallback;
    }

    private static int dragonElementEdge(String school, int tint) {
        if (school.contains("fire")) return 0xFFE380;
        if (school.contains("iron")) return 0xE2ECF5;
        if (school.contains("sky")) return 0xD8FFF0;
        if (school.contains("lightning")) return 0xC6A2FF;
        if (school.contains("poison")) return 0x3A6E26;
        if (school.contains("white")) return 0xFFD966;
        if (school.contains("shadow")) return 0x260F40;
        return Materials.lighten(tint, .45f);
    }

    /** Cel-shaded overlapping dragon scale plates on forearms, shoulders, and cheeks in the Slayer's element colors. */
    private static void dragonScales(FxCanvas c, Frame f, float[] limbs, String school,
                                     int tint, int edge, double age, boolean low) {
        float pulse = (float) (.85 + .15 * Math.sin(age * .22));
        boolean metal = school.contains("iron");
        Materials.Material mat = metal ? Materials.IRON : school.contains("shadow") ? Materials.DEMON : Step33Shapes.DRAGON_FIRE;
        if (limbs != null) {
            for (int side = -1; side <= 1; side += 2) {
                int arm = side < 0 ? MoveShapes.LEFT_ARM : MoveShapes.RIGHT_ARM;
                int rows = low ? 2 : 4;
                for (int r = 0; r < rows; r++) {
                    double y = 1.6 + r * 2.2;
                    limb(f, limbs, arm, side * 1.65, y, -2.25, A);
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(side * (.3 + r * .08))
                            .scale(.105, .088, .032);
                    MeshFx.body(PLATE, POSE, mat.tile(),
                            Materials.argb(1, r % 2 == 0 ? tint : Materials.darken(tint, .72f)),
                            Materials.argb(1, Materials.darken(tint, .45f)), c.light(), c.solid());
                    MeshFx.outline(PLATE, POSE, MeshFx.outlineWidth(.014f, POSE), Materials.INK, c.ink());
                }
                // Cheek scales framing the eyes.
                for (int k = 0; k < 2; k++) {
                    limb(f, limbs, MoveShapes.HEAD, side * (2.6 + k * 1.05), -1.8 + k * 1.15, -4.22, A);
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(side * .55).scale(.068, .054, .02);
                    MeshFx.body(PLATE, POSE, mat.tile(), Materials.argb(1, tint),
                            Materials.argb(1, Materials.darken(tint, .5f)), c.light(), c.solid());
                    MeshFx.outline(PLATE, POSE, MeshFx.outlineWidth(.01f, POSE), Materials.INK, c.ink());
                }
                // Shoulder crest fin flaring slightly outward outside the aura silhouette.
                limb(f, limbs, arm, side * 2.35, -.4, .22, A);
                f.dir(side * .78, .62, -.22, DIR);
                POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(side * .35).scale(.072, .048, .25);
                MeshFx.body(CRYSTAL, POSE, mat.tile(), Materials.argb(1, edge),
                        Materials.argb(1, tint), c.light(), c.solid());
                MeshFx.outline(CRYSTAL, POSE, MeshFx.outlineWidth(.014f, POSE), Materials.INK, c.ink());
            }
        } else {
            for (int side = -1; side <= 1; side += 2) {
                f.at(side * .34, 1.38, -.08, A);
                f.dir(side * .72, .68, -.2, DIR);
                POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).scale(.09, .06, .3);
                MeshFx.body(PLATE, POSE, mat.tile(), Materials.argb(pulse, tint),
                        Materials.argb(pulse, Materials.darken(tint, .45f)), c.light(), c.solid());
                MeshFx.outline(PLATE, POSE, MeshFx.outlineWidth(.016f, POSE), Materials.INK, c.ink());
            }
        }
    }

    /** Per-element Dragon Force signature accents around shoulders and back. */
    private static void dragonElementAccent(FxCanvas c, Frame f, String school,
                                            int tint, int edge, int core, double age, boolean low) {
        if (school.contains("lightning")) {
            bolts(c, f, age, edge, low ? 2 : 4);
            return;
        }
        if (school.contains("sky")) {
            int n = low ? 3 : 6;
            for (int i = 0; i < n; i++) {
                double t = frac(age / 20 + i / (double) n);
                double a = TAU * t * 1.4 + i * 1.2, r = .62 + .22 * t;
                f.at(Math.cos(a) * r, .15 + 1.85 * t, Math.sin(a) * r, A);
                f.dir(-Math.sin(a), .35, Math.cos(a), DIR);
                float alpha = (float) Math.sin(Math.PI * t) * .8f;
                POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(a).scale(.45 * (1 - .25 * t));
                MeshFx.glow(ARC, POSE, Materials.argb(alpha, edge), c.glow());
            }
            return;
        }
        if (school.contains("iron")) {
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < (low ? 2 : 3); i++) {
                    f.at(side * (.36 + i * .08), 1.32 - i * .22, -.22, A);
                    f.dir(side * .55, .45 - i * .12, -.7, DIR);
                    POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).scale(.05, .09, .36);
                    solid(c, CRYSTAL, Materials.IRON, tint, .96f);
                }
            }
            return;
        }
        if (school.contains("white")) {
            int n = low ? 4 : 8;
            for (int i = 0; i < n; i++) {
                double a = TAU * i / n + age * .025;
                double len = .55 + .22 * Math.sin(age * .25 + i * 1.8);
                f.at(Math.cos(a) * .2, 1.4 + Math.sin(a) * .2, -.26, A);
                f.dir(Math.cos(a), Math.sin(a), -.2, DIR);
                POSE.origin(A[0] + DIR[0] * len * .45, A[1] + DIR[1] * len * .45, A[2] + DIR[2] * len * .45)
                        .aim(DIR[0], DIR[1], DIR[2]).scale(.028, .028, len);
                glow(c, BAR, i % 2 == 0 ? core : edge, .62f);
            }
            return;
        }
        // Fire, Poison, Shadow: twin curling elemental shoulder plumes.
        int n = low ? 3 : 6;
        for (int i = 0; i < n; i++) {
            double side = i % 2 == 0 ? -1 : 1;
            double t = frac(age / 16 + i / (double) n);
            f.at(side * (.32 + .18 * t), 1.25 + .95 * t, -.18 - .12 * t, A);
            f.dir(side * .25, 1, -.18, DIR);
            double len = (.38 + .25 * (1 - t));
            tongue(c, school.contains("shadow") ? Look.SMOKE : Look.CEL, A, DIR, .14 * (1 - .35 * t), len,
                    age * .15 + i, tint, core, (float) Math.sin(Math.PI * t) * .85f, i % 2 == 0);
        }
    }

    /**
     * Step 4.17: God Slayer's halo of the god element, tilted behind the head/shoulders: an obsidian-black cel ring
     * edged in the god element's color, adorned with black flames (Fire), crackling black thunder arcs (Lightning),
     * or twin swirling black wind crescents (Sky).
     */
    private static void godHalo(FxCanvas c, Frame f, String school, int tint, int core, double age, boolean low) {
        boolean sky = school.endsWith("sky_god_slayer"), lightning = school.endsWith("lightning_god_slayer");
        f.at(0, 1.98, -.32, A);
        f.dir(0, .18, 1, DIR);
        float pulse = (float) (.85 + .15 * Math.sin(age * .24));
        // Outer dark cel halo ring with bright god-element ink rim.
        POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(age * .035).scale(.56);
        darkEdge(c, RING, tint, .96f * pulse, .036f);
        POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(-age * .05).scale(.47);
        glow(c, RING, core, .78f * pulse);
        // Inner counter-rotating dark star sigil.
        POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(-age * .04).scale(.36, .36, .018);
        MeshFx.body(STAR, POSE, Materials.DEMON.tile(), Materials.argb(.72f, 0x0A060E),
                Materials.argb(.72f, 0x050308), FULL_BRIGHT, c.translucent());
        MeshFx.outline(STAR, POSE, MeshFx.outlineWidth(.018f, POSE), Materials.argb(.9f * pulse, tint), c.ink());

        if (lightning) {
            int arcs = low ? 4 : 6;
            long step = (long) Math.floor(age / 3);
            for (int i = 0; i < arcs; i++) {
                double a = TAU * i / arcs + age * .04;
                double j = (MoveShapes.hash(step * 13 + i, 9) - .5) * .28;
                f.at(Math.cos(a) * .48, 1.98 + Math.sin(a) * .48, -.32, B);
                f.dir(Math.cos(a + j), Math.sin(a + j), -.08, DIR);
                POSE.origin(B[0], B[1], B[2]).aim(DIR[0], DIR[1], DIR[2]).roll(a).scale(.05, .05, .42 + .18 * Math.abs(j));
                darkEdge(c, CRYSTAL, tint, .98f, .022f);
                glow(c, BAR, core, .82f * pulse);
            }
        } else if (sky) {
            for (int side = -1; side <= 1; side += 2) {
                double a = age * .09 + (side < 0 ? 0 : Math.PI);
                f.at(Math.cos(a) * .62, 1.98 + Math.sin(a) * .62, -.30, B);
                f.dir(-Math.sin(a), Math.cos(a), 0, DIR);
                POSE.origin(B[0], B[1], B[2]).aim(DIR[0], DIR[1], DIR[2]).roll(a).scale(.48);
                darkEdge(c, ARC, tint, .92f * pulse, .028f);
                glow(c, ARC, core, .5f * pulse);
            }
        } else {
            // Fire God Slayer: crown of jagged black flames radiating off the halo.
            int spikes = low ? 6 : 10;
            for (int i = 0; i < spikes; i++) {
                double a = TAU * i / spikes + age * .03;
                double flicker = .82 + .32 * Math.sin(age * .45 + i * 1.9);
                f.at(Math.cos(a) * .54, 1.98 + Math.sin(a) * .54, -.32, B);
                f.dir(Math.cos(a), Math.sin(a), -.06, DIR);
                tongue(c, Look.GOD, B, DIR, .13, .42 * flicker, a, tint, core, .92f * pulse, i % 2 == 0);
            }
        }
    }

    /** Persistent low-profile black flames hugging the God Slayer's shoulders even after eruption ends. */
    private static void godShoulderFlames(FxCanvas c, Frame f, int tint, int core, double age, boolean low) {
        int n = low ? 4 : 8;
        for (int i = 0; i < n; i++) {
            double side = i % 2 == 0 ? -1 : 1;
            double t = frac(age / 14 + i / (double) n);
            f.at(side * (.3 + .22 * t), 1.38 + .85 * t, -.12 - .12 * t, A);
            f.dir(side * .28, 1, -.15, DIR);
            tongue(c, Look.GOD, A, DIR, .16 * (1 - .25 * t), .45 + .22 * (1 - t), age * .12 + i,
                    tint, core, (float) Math.sin(Math.PI * t) * .95f, i % 2 == 0);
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
        MeshFx.glow(mesh, POSE, Materials.argb(alpha * fade, rgb), c.glow());
    }
}
