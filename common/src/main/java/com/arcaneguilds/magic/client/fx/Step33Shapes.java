package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/**
 * Step 3.3 look pass (Evan, Dec 11: "the roars look awful, they do not look elemental at all; they need to be way
 * more detailed and look like their element"). Each Dragon Slayer Roar is drawn in its own element:
 * <ul>
 *   <li>Fire: a torrent of rolling flame, white-hot at the core, orange billows, red licks at the edge, embers
 *       thrown out and smoke left at the tail;</li>
 *   <li>Iron: a spinning gale packed with iron shards and blades that grind sparks off each other;</li>
 *   <li>Lightning: a white-hot beam wrapped in spiralling bolts that fork outward, with pulsing rings.</li>
 * </ul>
 * Plus element fists (flame-wrapped, lightning-wrapped) and Iron Dragon's Club, an iron pillar arm. Frames follow
 * the presets they replace: origin at the cast point, +Z along the cast. Cel bodies with ink outlines and glow
 * cores, no allocation per frame; {@code low} halves the particle-like parts for the reduced effects setting.
 */
public final class Step33Shapes {
    private Step33Shapes() {}

    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], C = new double[3], D = new double[3];
    private static final double TAU = Math.PI * 2;

    public static final Materials.Material DRAGON_FIRE = new Materials.Material(
            "dragon_fire", Materials.Tile.FLAME, 0xFF8A2B, 0xB8321A, 0xFFE9A0, 1f, .03f);
    private static final int FIRE_CORE = 0xFFF6C8, FIRE_HOT = 0xFFD45A, FIRE_MID = 0xFF8A2B, FIRE_EDGE = 0xD8381A,
            SMOKE = 0x3A3036, BOLT_CORE = 0xFFFFFF, SPARK = 0xFFC46B;

    private static final FxMesh BALL = Primitives.sphere(1, 1), SLAB = Primitives.slab(1, 1, 1),
            FLAME = Primitives.lance(1, .3, 6, .2), SHARD = Primitives.crystal(1, .28, 4),
            BLADE = Primitives.blade(1, .34, .07), THIN_RING = Primitives.ring(1, .04, 24, 4),
            RING = Primitives.ring(1, .09, 24, 4), SHAFT = Primitives.prism(8, 1), STUD = Primitives.prism(6, .4);

    // ---- helpers ----

    private static void cel(FxTarget out, FxMesh mesh, Materials.Material mat, int lit, int light, float alpha,
                            boolean ink) {
        float a = Math.min(alpha, mat.alpha());
        if (a <= .02f) return;
        boolean clear = a < .999f;
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(a, lit), Materials.argb(a, Materials.darken(lit, .55f)), light,
                clear ? out.translucent() : out.solid());
        if (ink && a > .4f) MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
    }

    private static void glow(FxMesh mesh, float alpha, int rgb, FxTarget out) {
        if (alpha > .01f) MeshFx.glow(mesh, POSE, Materials.argb(Math.min(1f, alpha), rgb), out.glow());
    }

    /** A glowing bar from a to b. */
    private static void bar(FxTarget out, double[] a, double[] b, double width, float alpha, int rgb) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4) return;
        POSE.origin((a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2).aim(dx, dy, dz).scale(width, width, len);
        glow(SLAB, alpha, rgb, out);
    }

    /** A glowing cone along the cast from z0 (radius r0) to z1 (radius r1). */
    private static void cone(FxTarget out, Frame fr, double z0, double z1, double r0, double r1, float alpha, int rgb) {
        if (z1 - z0 < .05 || r1 < .02) return;
        fr.at(0, 0, z1, A);
        double taper = Math.clamp(r0 / r1, .02, 1);
        POSE.origin(A[0], A[1], A[2]).aim(-fr.f[0], -fr.f[1], -fr.f[2]).scale(r1, r1, z1 - z0);
        glow(Primitives.prism(10, taper), alpha, rgb, out);
    }

    /** A coloured (alpha-blended, so it keeps its colour in daylight) cone along the cast. */
    private static void celCone(FxTarget out, Frame fr, double z0, double z1, double r0, double r1,
                                Materials.Material mat, int lit, int light, float alpha) {
        if (z1 - z0 < .05 || r1 < .02) return;
        fr.at(0, 0, z1, A);
        double taper = Math.clamp(r0 / r1, .02, 1);
        POSE.origin(A[0], A[1], A[2]).aim(-fr.f[0], -fr.f[1], -fr.f[2]).scale(r1, r1, z1 - z0);
        cel(out, Primitives.prism(10, taper), mat, lit, light, alpha, false);
    }

    /** A solid inked bar from a to b (a lightning stroke) with a white-hot glow core. */
    private static void stroke(FxTarget out, double[] a, double[] b, double width, int lit, int light, float alpha) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4 || alpha <= .02f) return;
        POSE.origin((a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2).aim(dx, dy, dz).scale(width, width, len);
        cel(out, SLAB, Materials.LIGHTNING, lit, light, alpha, true);
        bar(out, a, b, width * .4, alpha, BOLT_CORE);
    }

    private static double h(long i, int salt) {
        return MoveShapes.hash(i, salt);
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    /** How far the breath reaches, where its tail is, and how strongly it still shows, at progress u. */
    private static double front(double range, double u) {
        return range * Math.min(1, .12 + u * 2.6);
    }

    private static double tail(double front, double u) {
        return front * Math.clamp((u - .55) / .45, 0, .95);
    }

    private static float fade(double u) {
        return (float) Math.clamp((1 - u) / .25, 0, 1);
    }

    // ---- Roars ----

    /** Picks the Roar by element (fire, iron, lightning; anything else draws as fire tinted). */
    public static void roar(FxTarget out, Frame fr, String element, double range, double halfDeg, double u, double age,
                            int tint, int light, boolean low) {
        switch (element) {
            case "iron" -> ironRoar(out, fr, range, halfDeg, u, age, light, low);
            case "lightning" -> lightningRoar(out, fr, range, halfDeg, u, age, light, low);
            default -> fireRoar(out, fr, range, halfDeg, u, age, tint, light, low);
        }
    }

    /** Fire Dragon's Roar: a torrent of rolling flame from the mouth. */
    public static void fireRoar(FxTarget out, Frame fr, double range, double halfDeg, double u, double age, int tint,
                                int light, boolean low) {
        double front = front(range, u), tail = tail(front, u), w = Math.tan(Math.toRadians(halfDeg));
        float fade = fade(u);
        double flick = .9 + .1 * Math.sin(age * 1.7);
        // The torrent's body: a white-hot core inside a gold and an orange sheath.
        celCone(out, fr, tail, front, .15 + tail * w * .5, front * w * .62 * flick, DRAGON_FIRE, FIRE_MID, light, .6f * fade);
        celCone(out, fr, tail, front, .2 + tail * w * .7, front * w * .9, DRAGON_FIRE, FIRE_EDGE, light, .28f * fade);
        cone(out, fr, tail, front, .08 + tail * w * .15, front * w * .22 * flick, .55f * fade, FIRE_CORE);
        cone(out, fr, tail, front, .12 + tail * w * .3, front * w * .42 * flick, .3f * fade, FIRE_HOT);
        // Rolling billows that tumble forward and spiral out, hotter towards the middle.
        int puffs = low ? 14 : 30;
        for (int i = 0; i < puffs; i++) {
            double k = frac(h(i, 1) + age * .085);
            double z = tail + (front - tail) * k;
            if (z < .3) continue;
            double edge = .2 + .8 * h(i, 2);
            double a = h(i, 3) * TAU + age * .22 + z * .35;
            double r = z * w * .75 * edge;
            fr.at(Math.cos(a) * r, Math.sin(a) * r, z, A);
            double size = (.16 + .3 * h(i, 4)) * (.45 + z * w * .75) * (.85 + .15 * Math.sin(age * .9 + i));
            float alpha = fade * (float) Math.min(1, (1 - k) * 3 + .2);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(size, size, size * 1.25).roll(age * .2 + i);
            if (edge < .45) glow(BALL, alpha * .8f, FIRE_HOT, out);
            else cel(out, BALL, DRAGON_FIRE, edge < .75 ? FIRE_MID : FIRE_EDGE, light, alpha, edge > .75);
        }
        // Flame licks curling off the edge: petals pointing out and forward.
        int licks = low ? 6 : 14;
        for (int i = 0; i < licks; i++) {
            double k = frac(h(i, 11) + age * .07);
            double z = tail + (front - tail) * (.25 + .75 * k);
            double a = h(i, 12) * TAU + age * .3;
            double r = z * w * .85;
            fr.at(Math.cos(a) * r, Math.sin(a) * r, z, A);
            fr.dir(Math.cos(a) * .8, Math.sin(a) * .8 + .2, 1, B);
            double len = (.5 + .7 * h(i, 13)) * (.6 + z * w * .5) * (.8 + .2 * Math.sin(age * 1.3 + i));
            POSE.origin(A[0], A[1], A[2]).aim(B[0], B[1], B[2]).scale(len * .7, len * .7, len * 1.4);
            cel(out, FLAME, DRAGON_FIRE, i % 3 == 0 ? FIRE_HOT : FIRE_EDGE, light, fade * (float) (1 - k * .6), true);
        }
        // Embers thrown out past the flames, rising as they cool.
        int embers = low ? 8 : 20;
        for (int i = 0; i < embers; i++) {
            double k = frac(h(i, 21) + age * .06);
            double z = front * (.2 + .8 * h(i, 22)) * Math.min(1, u * 3);
            double a = h(i, 23) * TAU;
            double r = z * w * (1 + .7 * k);
            fr.at(Math.cos(a) * r, Math.sin(a) * r + k * 1.2, z + k * .6, A);
            POSE.origin(A[0], A[1], A[2]).scale(.05 + .05 * (1 - k)).roll(i);
            glow(SLAB, fade * (float) (1 - k), k < .4 ? FIRE_HOT : FIRE_MID, out);
        }
        // Smoke left curling at the tail as the breath ends.
        if (u > .45) {
            float s = (float) Math.clamp((u - .45) / .2, 0, 1) * fade;
            int smokes = low ? 3 : 7;
            for (int i = 0; i < smokes; i++) {
                double k = h(i, 31);
                double z = tail + (front - tail) * k * .7;
                fr.at((h(i, 32) - .5) * z * w, z * w * .3 + (u - .45) * 2.2, z, A);
                double size = (.35 + .4 * h(i, 33)) * (.6 + z * w * .5);
                POSE.origin(A[0], A[1], A[2]).scale(size);
                cel(out, BALL, DRAGON_FIRE, SMOKE, light, s * .55f, false);
            }
        }
        // Flash at the mouth and a heat ring at the front.
        fr.at(0, 0, .25, A);
        POSE.origin(A[0], A[1], A[2]).scale(.45 * (1 - u * .7));
        glow(BALL, .7f * fade, FIRE_CORE, out);
        fr.at(0, 0, front, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(front * w * .85);
        glow(RING, .6f * fade, FIRE_HOT, out);
    }

    /** Iron Dragon's Roar: a spinning gale full of iron shards. */
    public static void ironRoar(FxTarget out, Frame fr, double range, double halfDeg, double u, double age, int light,
                                boolean low) {
        double front = front(range, u), tail = tail(front, u), w = Math.tan(Math.toRadians(halfDeg));
        float fade = fade(u);
        // The gale itself: pale grey air spiralling round a dark core.
        celCone(out, fr, tail, front, .1 + tail * w * .3, front * w * .5, Materials.IRON, 0x7F8698, light, .38f * fade);
        celCone(out, fr, tail, front, .14 + tail * w * .7, front * w * .95, Materials.IRON, 0xB8BFCE, light, .16f * fade);
        for (int k = 0; k < 4; k++) {
            double z = tail + (front - tail) * frac(k / 4.0 + age * .1);
            double r = Math.max(.15, z * w * .9);
            fr.at(0, 0, z, A);
            fr.dir(.25 * Math.sin(age * .4 + k), .25 * Math.cos(age * .4 + k), 1, B);
            POSE.origin(A[0], A[1], A[2]).aim(B[0], B[1], B[2]).scale(r).roll(age * .6 + k);
            cel(out, THIN_RING, Materials.IRON, 0xC9CEDC, light, .6f * fade, false);
        }
        // Iron shards and blades whirled in the vortex, tumbling as they fly.
        int shards = low ? 16 : 36;
        for (int i = 0; i < shards; i++) {
            double k = frac(h(i, 41) + age * .11);
            double z = tail + (front - tail) * k;
            if (z < .4) continue;
            double a = h(i, 42) * TAU + age * .55 + z * .9;
            double r = z * w * (.25 + .7 * h(i, 43));
            fr.at(Math.cos(a) * r, Math.sin(a) * r, z, A);
            fr.dir(-Math.sin(a), Math.cos(a), .9, B);
            double len = (.3 + .45 * h(i, 44)) * (.6 + z * w * .45);
            POSE.origin(A[0], A[1], A[2]).aim(B[0], B[1], B[2]).scale(len * .9, len * .9, len).roll(age * .7 + i * 1.3);
            int lit = i % 4 == 0 ? 0xE6ECF4 : i % 4 == 1 ? 0x6D7183 : Materials.IRON.lit();
            cel(out, i % 3 == 0 ? BLADE : SHARD, Materials.IRON, lit, light, fade * (float) Math.min(1, (1 - k) * 4), true);
        }
        // Sparks where iron grinds on iron: short hot streaks.
        int sparks = low ? 5 : 12;
        long beat = (long) (age / 2);
        for (int i = 0; i < sparks; i++) {
            double z = tail + (front - tail) * h(beat * 31 + i, 51);
            double a = h(beat * 31 + i, 52) * TAU;
            double r = z * w * .7 * h(beat * 31 + i, 53);
            fr.at(Math.cos(a) * r, Math.sin(a) * r, z, A);
            fr.at(Math.cos(a + .5) * r * 1.15, Math.sin(a + .5) * r * 1.15, z + .35, B);
            bar(out, A, B, .04, fade, i % 2 == 0 ? SPARK : 0xFFFFFF);
        }
        // Iron flakes bursting from the mouth and a dull shock ring at the front.
        fr.at(0, 0, .3, A);
        POSE.origin(A[0], A[1], A[2]).scale(.4 * (1 - u * .7));
        glow(BALL, .35f * fade, 0xDDE3EE, out);
        fr.at(0, 0, front, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(front * w * .9);
        cel(out, RING, Materials.IRON, 0x9AA3B5, light, .7f * fade, true);
    }

    /** Lightning Dragon's Roar: a white-hot beam wrapped in spiralling, forking bolts. */
    public static void lightningRoar(FxTarget out, Frame fr, double range, double halfDeg, double u, double age,
                                     int light, boolean low) {
        double front = front(range, u), tail = tail(front, u), w = Math.tan(Math.toRadians(halfDeg));
        float fade = fade(u);
        long beat = (long) (age / 2);
        float flicker = (float) (.75 + .25 * h(beat, 60));
        int yellow = Materials.LIGHTNING.lit(), gold = Materials.LIGHTNING.shade();
        // The beam: a white core inside a thick yellow glow.
        celCone(out, fr, tail, front, .12 + tail * w * .3, front * w * .42, Materials.LIGHTNING, yellow, light, .55f * fade);
        celCone(out, fr, tail, front, .16 + tail * w * .6, front * w * .8, Materials.LIGHTNING, gold, light, .18f * fade);
        cone(out, fr, tail, front, .06 + tail * w * .08, front * w * .12, .6f * fade * flicker, BOLT_CORE);
        cone(out, fr, tail, front, .1 + tail * w * .2, front * w * .28, .25f * fade * flicker, yellow);
        // Bolts spiralling round the beam, re-striking every other tick.
        int bolts = low ? 3 : 6, segs = 9;
        for (int b = 0; b < bolts; b++) {
            double base = b * TAU / bolts + age * .35;
            prevBolt(fr, base, 0, segs, tail, front, w, beat, b, A);
            for (int s = 1; s <= segs; s++) {
                prevBolt(fr, base, s, segs, tail, front, w, beat, b, B);
                stroke(out, A, B, .16, yellow, light, fade);
                System.arraycopy(B, 0, A, 0, 3);
            }
        }
        // Forks jumping off the beam.
        int forks = low ? 3 : 8;
        for (int f = 0; f < forks; f++) {
            long seed = beat * 17 + f;
            double z = tail + (front - tail) * (.15 + .8 * h(seed, 61));
            double a = h(seed, 62) * TAU;
            double r0 = z * w * .3, len = .6 + 1.1 * h(seed, 63);
            fr.at(Math.cos(a) * r0, Math.sin(a) * r0, z, A);
            for (int s = 1; s <= 3; s++) {
                double r = r0 + len * s / 3, j = (h(seed + s, 64) - .5) * .5;
                fr.at(Math.cos(a + j) * r, Math.sin(a + j) * r, z + .25 * s, B);
                stroke(out, A, B, .1 * (1 - s * .2), yellow, light, fade);
                System.arraycopy(B, 0, A, 0, 3);
            }
        }
        // Rings of charge racing down the beam, and crackling sparks.
        for (int k = 0; k < 3; k++) {
            double z = tail + (front - tail) * frac(k / 3.0 + age * .16);
            fr.at(0, 0, z, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(Math.max(.2, z * w * .6));
            cel(out, THIN_RING, Materials.LIGHTNING, yellow, light, .8f * fade, false);
        }
        int sparks = low ? 6 : 14;
        for (int i = 0; i < sparks; i++) {
            long seed = beat * 13 + i;
            double z = front * h(seed, 65) * Math.min(1, u * 3);
            double a = h(seed, 66) * TAU, r = z * w * (.6 + .6 * h(seed, 67));
            fr.at(Math.cos(a) * r, Math.sin(a) * r, z, A);
            POSE.origin(A[0], A[1], A[2]).scale(.06).roll(i);
            glow(SLAB, fade, BOLT_CORE, out);
        }
        fr.at(0, 0, .25, A);
        POSE.origin(A[0], A[1], A[2]).scale(.45 * (1 - u * .6) * flicker);
        glow(BALL, .7f * fade, BOLT_CORE, out);
        fr.at(0, 0, front, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(front * w * .7);
        cel(out, RING, Materials.LIGHTNING, yellow, light, .8f * fade, true);
    }

    /** Point {@code s} of {@code segs} along bolt {@code b}: spiralling round the beam, jagged per strike. */
    private static void prevBolt(Frame fr, double base, int s, int segs, double tail, double front, double w,
                                 long beat, int b, double[] out) {
        double k = s / (double) segs;
        double z = tail + (front - tail) * k;
        double a = base + k * 2.6 + (s > 0 && s < segs ? (h(beat * 7 + b * 31 + s, 68) - .5) * .9 : 0);
        double r = Math.max(.1, z * w * (.45 + .2 * h(beat * 7 + b * 31 + s, 69)));
        fr.at(Math.cos(a) * r, Math.sin(a) * r, z, out);
    }

    // ---- Fists and the club ----

    /**
     * Fire Dragon's Iron Fist, Lightning Dragon's Breakdown Fist and Jaw: the mage's fist punches out wrapped in
     * its element. Frame as {@code giant_fist}: right shoulder at x .38, +Z forward.
     */
    public static void dragonFist(FxTarget out, Frame fr, String element, boolean tell, double reach, double age,
                                  double duration, int tint, int light, boolean low) {
        boolean bolt = element.equals("lightning");
        Materials.Material mat = bolt ? Materials.LIGHTNING : DRAGON_FIRE;
        double u = Math.min(1, age / Math.max(1, duration));
        if (tell) {
            // The fist pulled back at the shoulder, catching its element.
            double s = .5 + .5 * u;
            fr.at(.42, -.1, -.1, A);
            fistAt(out, mat, tint, light, A, fr.f, .32 * s);
            wrap(out, fr, bolt, A, .4 * s, age, u, light, low, 1f);
            return;
        }
        double snap = HeroShapes.snap(age, 3);
        double punch = Math.max(1.2, Math.min(reach, 4.5)) * snap;
        float fade = (float) Math.clamp(1 - Math.max(0, u - .6) / .4, 0, 1);
        if (fade <= .02f) return;
        // Arm streak from the shoulder and the fist at the end.
        fr.at(.38, -.1, 0, A);
        fr.at(.3, -.06, punch, B);
        if (bolt) stroke(out, A, B, .22, Materials.LIGHTNING.lit(), light, .6f * fade);
        else {
            POSE.origin((A[0] + B[0]) / 2, (A[1] + B[1]) / 2, (A[2] + B[2]) / 2).aim(B[0] - A[0], B[1] - A[1], B[2] - A[2])
                    .scale(.3, .3, Math.max(.05, punch));
            cel(out, FLAME, DRAGON_FIRE, FIRE_MID, light, .55f * fade, false);
        }
        fistAt(out, mat, tint, light, B, fr.f, .38);
        wrap(out, fr, bolt, B, .55, age, u, light, low, fade);
        // Impact burst at the knuckles.
        double hit = Math.clamp((age - 2) / 6, 0, 1);
        if (hit > 0 && hit < 1) {
            fr.at(.3, -.06, punch + .3, C);
            POSE.origin(C[0], C[1], C[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.4 + 1.6 * hit);
            glow(RING, (float) (1 - hit), bolt ? BOLT_CORE : FIRE_HOT, out);
            POSE.origin(C[0], C[1], C[2]).scale(.5 * (1 - hit));
            glow(BALL, (float) (1 - hit), bolt ? BOLT_CORE : FIRE_CORE, out);
        }
    }

    private static void fistAt(FxTarget out, Materials.Material mat, int tint, int light, double[] at, double[] fwd,
                               double s) {
        POSE.origin(at[0], at[1], at[2]).aim(fwd[0], fwd[1], fwd[2]).scale(s, s * .85, s * 1.1);
        cel(out, BALL, mat, tint, light, 1f, true);
        POSE.origin(at[0], at[1], at[2]).scale(s * 1.5);
        glow(BALL, .35f, mat.glow(), out);
    }

    /** Flames streaming back off the fist, or arcs crackling round it. */
    private static void wrap(FxTarget out, Frame fr, boolean bolt, double[] at, double size, double age, double u,
                             int light, boolean low, float fade) {
        if (bolt) {
            long beat = (long) (age / 2);
            int arcs = low ? 4 : 8;
            for (int i = 0; i < arcs; i++) {
                long seed = beat * 11 + i;
                double a = h(seed, 71) * TAU;
                System.arraycopy(at, 0, A, 0, 3);
                for (int s = 1; s <= 3; s++) {
                    double r = size * (.5 + .45 * s), j = (h(seed + s, 72) - .5) * 1.2;
                    double[] d = fr.dir(Math.cos(a + j) * r, Math.sin(a + j) * r, -.25 * s, D);
                    B[0] = at[0] + d[0];
                    B[1] = at[1] + d[1];
                    B[2] = at[2] + d[2];
                    stroke(out, A, B, .09, Materials.LIGHTNING.lit(), light, fade);
                    System.arraycopy(B, 0, A, 0, 3);
                }
            }
            return;
        }
        int flames = low ? 6 : 14;
        for (int i = 0; i < flames; i++) {
            double k = frac(h(i, 81) + age * .12);
            double a = h(i, 82) * TAU + age * .2;
            double r = size * (.35 + .4 * h(i, 83));
            double[] d = fr.dir(Math.cos(a) * r, Math.sin(a) * r + .15 * k, -k * 1.2 * size * 2, D);
            C[0] = at[0] + d[0];
            C[1] = at[1] + d[1];
            C[2] = at[2] + d[2];
            fr.dir(Math.cos(a) * .4, Math.sin(a) * .4 + .3, -1, B);
            double len = size * (1.2 + 1.2 * h(i, 84)) * (1 - k * .4);
            POSE.origin(C[0], C[1], C[2]).aim(B[0], B[1], B[2]).scale(len * .5, len * .5, len * 1.3);
            cel(out, FLAME, DRAGON_FIRE, k < .35 ? FIRE_HOT : i % 2 == 0 ? FIRE_MID : FIRE_EDGE, light,
                    fade * (float) (1 - k * .7), true);
        }
    }

    /**
     * Iron Dragon's Club: the arm becomes an iron pillar that shoots out along the lane, banded and riveted, with a
     * blunt head. Frame as {@code giant_fist}.
     */
    public static void ironClub(FxTarget out, Frame fr, boolean tell, double reach, double age, double duration,
                                int tint, int light) {
        var mat = Materials.IRON;
        double u = Math.min(1, age / Math.max(1, duration));
        if (tell) {
            // Iron plates closing over the forearm.
            double s = .4 + .6 * u;
            fr.at(.42, -.1, -.1, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.26 * s, .26 * s, .7 * s);
            cel(out, SHAFT, mat, tint, light, 1f, true);
            return;
        }
        double snap = HeroShapes.snap(age, 3);
        double len = Math.max(1.5, reach) * snap;
        float fade = (float) Math.clamp(1 - Math.max(0, u - .6) / .4, 0, 1);
        if (fade <= .02f) return;
        // The pillar: an octagonal iron shaft from the shoulder.
        fr.at(.38, -.1, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.24, .24, len);
        cel(out, SHAFT, mat, tint, light, fade, true);
        // Dark bands and rivets every 0.8 blocks.
        for (double z = .6; z < len - .4; z += .8) {
            fr.at(.38, -.1, z, B);
            POSE.origin(B[0], B[1], B[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.29, .29, .12);
            cel(out, SHAFT, mat, 0x5C5E6E, light, fade, true);
            for (int i = 0; i < 4; i++) {
                double a = i * TAU / 4 + Math.PI / 4;
                fr.at(.38 + Math.cos(a) * .29, -.1 + Math.sin(a) * .29, z + .06, C);
                fr.dir(Math.cos(a), Math.sin(a), 0, D);
                POSE.origin(C[0], C[1], C[2]).aim(D[0], D[1], D[2]).scale(.05, .05, .06);
                cel(out, STUD, mat, 0xDEE5F5, light, fade, false);
            }
        }
        // The blunt head, wider than the shaft, with a hot glint on its face.
        fr.at(.38, -.1, len, B);
        POSE.origin(B[0], B[1], B[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.42, .42, .5);
        cel(out, SHAFT, mat, 0xC9CEDC, light, fade, true);
        fr.at(.38, -.1, len + .5, C);
        POSE.origin(C[0], C[1], C[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.36, .36, .02);
        glow(SHAFT, .5f * fade, 0xFFFFFF, out);
        // Dust and a shock ring where the head lands.
        double hit = Math.clamp((age - 2) / 6, 0, 1);
        if (hit > 0 && hit < 1) {
            POSE.origin(C[0], C[1], C[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.5 + 1.5 * hit);
            glow(RING, (float) (1 - hit) * .8f, 0xDDE3EE, out);
            for (int i = 0; i < 5; i++) {
                double a = i * TAU / 5;
                fr.at(.38 + Math.cos(a) * hit * 1.1, -.1 + Math.sin(a) * hit * 1.1, len + .5, D);
                POSE.origin(D[0], D[1], D[2]).scale(.15 + .25 * hit);
                glow(BALL, (float) (1 - hit) * .35f, 0xC8C3B8, out);
            }
        }
    }
}
