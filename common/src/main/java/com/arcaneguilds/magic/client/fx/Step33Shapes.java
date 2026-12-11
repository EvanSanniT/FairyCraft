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
    // Look pass 3 (Evan, Dec 11: "the roars still look like shit, they need to look more breathe like"). A Roar is a
    // breath now, not a solid cone: the mouth keeps exhaling puffs for the first half of the move, each puff is born
    // small and fast at the mouth, slows as it travels, swells, drifts and dissolves, so the stream grows out of the
    // mouth, billows, and its tail breaks away from the mouth and blows out at the end. Each element colours and
    // fills that stream its own way.

    private static final double MOUTH_DROP = .22, MOUTH_Z = .55;
    private static final double[] P = new double[3];
    private static double puffT, puffZ, puffSize, puffA;

    /**
     * Puff {@code i} of {@code n}: false if it is not in the air at {@code age}. Otherwise sets {@link #P} (its
     * centre), {@link #puffT} (0 at the mouth, 1 when it is gone), {@link #puffZ}, {@link #puffSize} and
     * {@link #puffA} (its angle round the stream).
     */
    private static boolean puff(Frame fr, int i, int n, double range, double w, double age, double dur, double rise,
                                double swirl, int salt) {
        double emit = dur * .5, life = dur * .5;
        double born = emit * (i + .8 * h(i, salt)) / n;
        double t = (age - born) / life;
        if (t < 0 || t >= 1) return false;
        double ease = 1 - Math.pow(1 - t, 1.8);
        double z = MOUTH_Z + (range - MOUTH_Z) * ease;
        double a = h(i, salt + 1) * TAU + t * swirl;
        double r = (.05 + (z - MOUTH_Z) * w) * Math.sqrt(h(i, salt + 2)) + .12 * t * Math.sin(age * .8 + i);
        fr.at(Math.cos(a) * r, Math.sin(a) * r - MOUTH_DROP * (1 - ease) + rise * t * t, z, P);
        puffT = t;
        puffZ = z;
        puffA = a;
        puffSize = (.1 + (z - MOUTH_Z) * w * .62) * (.75 + .5 * h(i, salt + 3));
        return true;
    }

    /** Opacity of a puff over its life: pops in at the mouth, thins away at the end. */
    private static float puffAlpha(double t) {
        return (float) (Math.min(1, t * 9) * Math.clamp((1 - t) / .3, 0, 1));
    }

    private static double durationOf(double u, double age) {
        return u > 1e-3 ? Math.max(4, age / u) : 16;
    }

    /** Picks the Roar by element (fire, iron, lightning; anything else breathes the move's tint as fire). */
    public static void roar(FxTarget out, Frame fr, String element, double range, double halfDeg, double u, double age,
                            int tint, int light, boolean low) {
        switch (element) {
            case "iron" -> ironRoar(out, fr, range, halfDeg, u, age, light, low);
            case "lightning" -> lightningRoar(out, fr, range, halfDeg, u, age, light, low);
            default -> fireRoar(out, fr, range, halfDeg, u, age, element.equals("fire") ? -1 : tint, light, low);
        }
    }

    /**
     * Fire Dragon's Roar: a gush of flame breath. Each puff cools as it goes, white-hot at the mouth, then gold,
     * orange and red, and ends as dark smoke that rises; flame tongues stream along the outside and embers fly off.
     * {@code tint} (or -1 for the fire palette) recolours the middle of the ramp for other elements.
     */
    public static void fireRoar(FxTarget out, Frame fr, double range, double halfDeg, double u, double age, int tint,
                                int light, boolean low) {
        double dur = durationOf(u, age), w = Math.tan(Math.toRadians(halfDeg));
        int mid = tint < 0 ? FIRE_MID : tint, edge = tint < 0 ? FIRE_EDGE : Materials.darken(tint, .7f);
        int n = low ? 34 : 72;
        for (int i = 0; i < n; i++) {
            if (!puff(fr, i, n, range, w, age, dur, .9, 1.2, 1)) continue;
            double t = puffT, size = puffSize;
            float alpha = puffAlpha(t);
            double stretch = 1 + (1 - t) * 1.4;
            if (t > .78) {
                // Smoke: swells, darkens and rises once the flame burns out.
                double k = (t - .78) / .22;
                size *= 1 + k * .9;
                POSE.origin(P[0], P[1] + k * .4, P[2]).scale(size).roll(i);
                cel(out, BALL, DRAGON_FIRE, Materials.darken(SMOKE, (float) (1 - k * .3)), light, alpha * .6f, false);
                continue;
            }
            POSE.origin(P[0], P[1], P[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(size, size, size * stretch).roll(age * .3 + i);
            if (t < .14) glow(BALL, alpha, FIRE_CORE, out);
            else if (t < .34) {
                glow(BALL, alpha * .75f, FIRE_HOT, out);
                POSE.scale(size * .8, size * .8, size * stretch * .8);
                cel(out, BALL, DRAGON_FIRE, FIRE_HOT, light, alpha * .7f, false);
            } else cel(out, BALL, DRAGON_FIRE, t < .58 ? mid : edge, light, alpha * .85f, t < .7 && i % 2 == 0);
        }
        // Flame tongues licking along the outside of the stream, pointing the way it blows.
        int tongues = low ? 10 : 24;
        for (int i = 0; i < tongues; i++) {
            if (!puff(fr, i, tongues, range, w * 1.1, age, dur, .7, 1.6, 21)) continue;
            double t = puffT;
            if (t < .12 || t > .8) continue;
            fr.dir(Math.cos(puffA) * .35, Math.sin(puffA) * .35 + .15, 1, B);
            double len = (.5 + .6 * h(i, 25)) * (.5 + (puffZ - MOUTH_Z) * w * .7) * (.8 + .2 * Math.sin(age * 1.6 + i));
            POSE.origin(P[0], P[1], P[2]).aim(B[0], B[1], B[2]).scale(len * .45, len * .45, len * 1.6);
            cel(out, FLAME, DRAGON_FIRE, t < .4 ? FIRE_HOT : i % 2 == 0 ? mid : edge, light, puffAlpha(t), true);
        }
        // Embers spat out of the breath, rising as they cool.
        int embers = low ? 8 : 22;
        for (int i = 0; i < embers; i++) {
            if (!puff(fr, i, embers, range * 1.1, w * 1.5, age, dur, 1.6, 0, 41)) continue;
            double t = puffT;
            POSE.origin(P[0], P[1], P[2]).scale(.05 + .05 * (1 - t)).roll(age * .5 + i);
            glow(SLAB, puffAlpha(t), t < .5 ? FIRE_HOT : mid, out);
        }
        mouthFlash(out, fr, u, FIRE_CORE, FIRE_HOT);
    }

    /**
     * Iron Dragon's Roar: a grinding gale of breath, steel-grey and spinning, that carries iron shards and blades
     * along with it and throws sparks where they scrape.
     */
    public static void ironRoar(FxTarget out, Frame fr, double range, double halfDeg, double u, double age, int light,
                                boolean low) {
        double dur = durationOf(u, age), w = Math.tan(Math.toRadians(halfDeg));
        int n = low ? 30 : 64;
        for (int i = 0; i < n; i++) {
            if (!puff(fr, i, n, range, w, age, dur, .15, 4.5, 51)) continue;
            double t = puffT, size = puffSize * (1 + t * .35);
            POSE.origin(P[0], P[1], P[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(size, size, size * (1 + (1 - t)))
                    .roll(age * .5 + i);
            int lit = t < .2 ? 0xE9EDF4 : i % 3 == 0 ? 0x5E6373 : i % 3 == 1 ? 0x8C93A5 : 0xB4BBCA;
            cel(out, BALL, Materials.IRON, lit, light, puffAlpha(t) * (t < .2 ? .7f : .5f), t > .25 && t < .7 && i % 3 == 0);
        }
        // Iron shards and blades carried in the gale, tumbling as they spin round it.
        int shards = low ? 14 : 34;
        for (int i = 0; i < shards; i++) {
            if (!puff(fr, i, shards, range, w * .9, age, dur, 0, 5.5, 61)) continue;
            double t = puffT;
            if (t < .08) continue;
            fr.dir(-Math.sin(puffA), Math.cos(puffA), 1.2, B);
            double len = (.28 + .4 * h(i, 65)) * (.6 + (puffZ - MOUTH_Z) * w * .4);
            POSE.origin(P[0], P[1], P[2]).aim(B[0], B[1], B[2]).scale(len * .9, len * .9, len).roll(age * .8 + i * 1.3);
            int lit = i % 4 == 0 ? 0xE6ECF4 : i % 4 == 1 ? 0x6D7183 : Materials.IRON.lit();
            cel(out, i % 3 == 0 ? BLADE : SHARD, Materials.IRON, lit, light, puffAlpha(t), true);
        }
        // Sparks where iron grinds on iron, re-struck every other tick.
        int sparks = low ? 6 : 14;
        long beat = (long) (age / 2);
        for (int i = 0; i < sparks; i++) {
            if (!puff(fr, (int) ((beat * 7 + i) % 64), 64, range, w * .8, age, dur, 0, 4.5, 51)) continue;
            double a = h(beat * 31 + i, 52) * TAU;
            fr.dir(Math.cos(a), Math.sin(a), .6, B);
            System.arraycopy(P, 0, A, 0, 3);
            for (int k = 0; k < 3; k++) C[k] = P[k] + B[k] * .35;
            bar(out, A, C, .04, puffAlpha(puffT), i % 2 == 0 ? SPARK : 0xFFFFFF);
        }
        mouthFlash(out, fr, u, 0xEEF2F8, 0xB4BBCA);
    }

    /**
     * Lightning Dragon's Roar: a crackling breath of lightning. Yellow-white plasma billows out of the mouth, bolts
     * jump from billow to billow through the stream and re-strike every other tick, and short forks spit off it.
     */
    public static void lightningRoar(FxTarget out, Frame fr, double range, double halfDeg, double u, double age,
                                     int light, boolean low) {
        double dur = durationOf(u, age), w = Math.tan(Math.toRadians(halfDeg));
        long beat = (long) (age / 2);
        float flicker = (float) (.8 + .2 * h(beat, 60));
        int yellow = Materials.LIGHTNING.lit(), gold = Materials.LIGHTNING.shade();
        int n = low ? 30 : 64;
        int linked = 0;
        for (int i = 0; i < n; i++) {
            if (!puff(fr, i, n, range, w, age, dur, .1, 2.2, 71)) continue;
            double t = puffT, size = puffSize;
            float alpha = puffAlpha(t) * flicker;
            POSE.origin(P[0], P[1], P[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(size, size, size * (1 + (1 - t) * 1.6))
                    .roll(age * .4 + i);
            if (t < .25) glow(BALL, alpha, BOLT_CORE, out);
            else {
                glow(BALL, alpha * .35f, yellow, out);
                POSE.scale(size * .85, size * .85, size * (1 + (1 - t) * 1.6) * .85);
                cel(out, BALL, Materials.LIGHTNING, t < .6 ? yellow : gold, light, alpha * .55f, false);
            }
            // A bolt from this billow to the previous live one, jagged and re-struck with the beat.
            if (linked > 0 && (i + beat) % (low ? 3 : 2) == 0) {
                double mx = (P[0] + D[0]) / 2 + (h(beat * 11 + i, 72) - .5) * .7,
                        my = (P[1] + D[1]) / 2 + (h(beat * 11 + i, 73) - .5) * .7,
                        mz = (P[2] + D[2]) / 2 + (h(beat * 11 + i, 74) - .5) * .7;
                C[0] = mx; C[1] = my; C[2] = mz;
                stroke(out, D, C, .1, yellow, light, alpha);
                stroke(out, C, P, .1, yellow, light, alpha);
            }
            System.arraycopy(P, 0, D, 0, 3);
            linked++;
        }
        // Forks spitting off the outside of the breath.
        int forks = low ? 3 : 8;
        for (int f = 0; f < forks; f++) {
            if (!puff(fr, (int) ((beat * 5 + f * 7) % n), n, range, w, age, dur, .1, 2.2, 71)) continue;
            long seed = beat * 17 + f;
            double a = puffA + (h(seed, 62) - .5);
            double len = .6 + 1.1 * h(seed, 63);
            System.arraycopy(P, 0, A, 0, 3);
            for (int s = 1; s <= 3; s++) {
                double j = (h(seed + s, 64) - .5) * .6;
                fr.dir(Math.cos(a + j), Math.sin(a + j), .5, B);
                for (int k = 0; k < 3; k++) C[k] = A[k] + B[k] * len / 3;
                stroke(out, A, C, .09 * (1 - s * .2), yellow, light, puffAlpha(puffT) * flicker);
                System.arraycopy(C, 0, A, 0, 3);
            }
        }
        // Loose sparks crackling round it.
        int sparks = low ? 6 : 14;
        for (int i = 0; i < sparks; i++) {
            if (!puff(fr, (int) ((beat * 13 + i * 5) % n), n, range, w * 1.4, age, dur, .1, 2.2, 71)) continue;
            POSE.origin(P[0] + (h(beat + i, 65) - .5), P[1] + (h(beat + i, 66) - .5), P[2]).scale(.06).roll(i);
            glow(SLAB, puffAlpha(puffT), BOLT_CORE, out);
        }
        mouthFlash(out, fr, u, BOLT_CORE, yellow);
    }

    /** The glow at the mouth while the breath is still pouring out. */
    private static void mouthFlash(FxTarget out, Frame fr, double u, int core, int halo) {
        if (u > .55) return;
        float a = (float) Math.clamp((.55 - u) / .15, 0, 1);
        fr.at(0, -MOUTH_DROP, MOUTH_Z, A);
        POSE.origin(A[0], A[1], A[2]).scale(.22);
        glow(BALL, .8f * a, core, out);
        POSE.scale(.4);
        glow(BALL, .35f * a, halo, out);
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
