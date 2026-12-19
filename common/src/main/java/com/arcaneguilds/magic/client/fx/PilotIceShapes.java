package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/**
 * Step 4.1 Pilot — Hero-quality cel-shaded visuals for {@code Ice-Make: Lance} and
 * {@code Ice-Make: Snow Dragon}, implementing all five beats from {@code vfx-specs.md}:
 * big geometric seal, real wind-up, multi-part cel-shaded ice shapes with dark ink outlines,
 * chunky crystal debris, ground frost decals, explosive shatter impact, and lingering cold mist.
 * Visual only: zero terrain edits, zero vanilla particles, cached procedural primitives.
 */
public final class PilotIceShapes {
    private PilotIceShapes() {}

    private static final double TAU = Math.PI * 2;
    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], C = new double[3], D = new double[3],
            Z = new double[3];
    private static final double[] RIB = new double[Trails.TRAIL_POINTS * 3];

    // Cached low-poly cel primitives (zero per-frame mesh allocations).
    private static final FxMesh LANCE_HEAD = Primitives.lance(1.55, .17, 6, .22);
    private static final FxMesh LANCE_SHAFT = Primitives.crystal(.95, .085, 6);
    private static final FxMesh LANCE_COLLAR = Primitives.prism(6, .16);
    private static final FxMesh SHARD = Primitives.crystal(1, .38, 5);
    private static final FxMesh DEBRIS_CHUNK = Primitives.prism(5, .65);
    private static final FxMesh RING = Primitives.ring(1, .065, 28, 4);
    private static final FxMesh STAR6 = Primitives.star(6, .42);
    private static final FxMesh STAR4 = Primitives.star(4, .32);
    private static final FxMesh ORB = Primitives.sphere(1, 1);
    private static final FxMesh SLAB = Primitives.slab(1, 1, 1);
    private static final FxMesh DRAGON_SNOUT = Primitives.lance(1.45, .42, 6, .25);
    private static final FxMesh DRAGON_JAW = Primitives.lance(1.1, .28, 5, .28);
    private static final FxMesh DRAGON_HORN = Primitives.crystal(1.15, .13, 5);
    private static final FxMesh DRAGON_FIN = Primitives.blade(1.15, .42, .08);
    private static final FxMesh DRAGON_SEG = Primitives.prism(6, .88);

    // Gray (ice_make) and Lyon (dynamic_ice_make) palettes from visual-style-guide.md §3.
    private static final int ICE_CORE = 0xE7FAFF, ICE_LIT = 0x65DAFF, ICE_MID = 0x3EB8F0, ICE_EDGE = 0x1B5E8C;
    private static final int LYON_CORE = 0xF0FBFF, LYON_LIT = 0xA9CCE3, LYON_MID = 0x6CA8D4, LYON_EDGE = 0x2E4053;

    // ---- Shared Ice-Make Seal, Frost Decal, Crystal Debris & Mist ----

    /** Dramatic counter-rotating double geometric ice-make hex seal with crisp ink rim. */
    public static void iceSeal(FxCanvas c, Frame fr, double x, double y, double z, boolean ground,
                               double radius, double age, int lit, int core, int edge, float alpha) {
        if (alpha <= .02f) return;
        fr.at(x, y, z, A);
        if (ground) fr.dir(0, 1, 0, D);
        else fr.dir(fr.f[0], fr.f[1], fr.f[2], D);

        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(age * .06).scale(radius);
        MeshFx.body(RING, POSE, Materials.ICE.tile(), Materials.argb(alpha * .82f, lit),
                Materials.argb(alpha * .82f, edge), MeshFx.FULL_BRIGHT, c.translucent());
        if (alpha >= .52f)
            MeshFx.outline(RING, POSE, MeshFx.outlineWidth(.026f, POSE), Materials.INK, c.ink());
        MeshFx.glow(RING, POSE, Materials.argb(alpha * .65f, lit), c.glow());

        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(-age * .09).scale(radius * .74);
        MeshFx.glow(RING, POSE, Materials.argb(alpha * .78f, core), c.glow());

        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(age * .045)
                .scale(radius * .68, radius * .68, .022);
        MeshFx.body(STAR6, POSE, Materials.ICE_GLASS.tile(), Materials.argb(alpha * .48f, lit),
                Materials.argb(alpha * .48f, edge), MeshFx.FULL_BRIGHT, c.translucent());
        if (alpha >= .52f)
            MeshFx.outline(STAR6, POSE, MeshFx.outlineWidth(.018f, POSE), Materials.argb(1, edge), c.ink());
        MeshFx.glow(STAR6, POSE, Materials.argb(alpha * .52f, core), c.glow());

        // Six perimeter frost diamond nodes around the outer ring.
        for (int i = 0; i < 6; i++) {
            double ang = age * .055 + i * TAU / 6;
            double nx = Math.cos(ang) * radius * .92, ny = Math.sin(ang) * radius * .92;
            if (ground) fr.at(x + nx, y + .02, z + ny, B);
            else fr.at(x + nx, y + ny, z, B);
            POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).roll(ang).scale(radius * .12, radius * .12, .05);
            MeshFx.glow(STAR4, POSE, Materials.argb(alpha * .88f, core), c.glow());
        }
    }

    /** Visual-only crystalline frost crust decal on the ground underneath the impact zone (never modifies blocks). */
    public static void frostDecal(FxCanvas c, Frame fr, double x, double groundY, double z,
                                  double radius, double age, int lit, int core, int edge, float alpha) {
        if (alpha <= .02f) return;
        fr.at(x, groundY + .035, z, A);
        fr.dir(0, 1, 0, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(0.35).scale(radius, radius, .025);
        MeshFx.body(STAR6, POSE, Materials.ICE.tile(), Materials.argb(alpha * .7f, lit),
                Materials.argb(alpha * .7f, edge), c.light(), c.translucent());
        if (alpha >= .52f)
            MeshFx.outline(STAR6, POSE, MeshFx.outlineWidth(.022f, POSE), Materials.argb(1, edge), c.ink());
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(0.9).scale(radius * .78);
        MeshFx.glow(RING, POSE, Materials.argb(alpha * .45f, core), c.glow());
        // Six radial frost crack spines etched outward along the ground plane.
        for (int i = 0; i < 6; i++) {
            double ang = i * TAU / 6 + .18;
            fr.at(x + Math.cos(ang) * radius * .55, groundY + .04, z + Math.sin(ang) * radius * .55, B);
            POSE.origin(B[0], B[1], B[2]).aim(Math.cos(ang), 0, Math.sin(ang))
                    .scale(.055 * radius, .02, radius * .65);
            MeshFx.body(SLAB, POSE, Materials.ICE_GLASS.tile(), Materials.argb(alpha * .78f, core),
                    Materials.argb(alpha * .78f, lit), MeshFx.FULL_BRIGHT, c.translucent());
        }
        // Subtle lingering edge ring shimmer.
        POSE.origin(A[0], A[1] + .02, A[2]).aim(D[0], D[1], D[2]).roll(-age * .03).scale(radius * 1.05);
        MeshFx.glow(RING, POSE, Materials.argb(alpha * .32f, lit), c.glow());
    }

    /** Chunky tumbling cel-shaded ice crystal debris scattering out from a shatter point. */
    public static void crystalDebris(FxCanvas c, Frame fr, double ox, double oy, double oz, double groundY,
                                     double t, int count, double spread, int lit, int edge, float alpha) {
        if (alpha <= .02f || t < 0) return;
        for (int i = 0; i < count; i++) {
            double ang = i * 2.39996 + MoveShapes.hash(i, 17) * .6;
            double speed = spread * (.55 + .7 * MoveShapes.hash(i, 23));
            double vy0 = .32 + .42 * MoveShapes.hash(i, 29);
            double px = ox + Math.cos(ang) * speed * t;
            double pz = oz + Math.sin(ang) * speed * t;
            double rawY = oy + vy0 * t - .085 * t * t;
            double py = Math.max(groundY + .08, rawY);
            double sz = (.11 + .12 * MoveShapes.hash(i, 31)) * Math.max(.25, 1 - t * .045);
            fr.at(px, py, pz, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f)
                    .roll(ang + t * (.35 + .25 * MoveShapes.hash(i, 37)))
                    .scale(sz, sz * 1.35, sz);
            MeshFx.body(i % 2 == 0 ? SHARD : DEBRIS_CHUNK, POSE, Materials.ICE.tile(),
                    Materials.argb(alpha, i % 3 == 0 ? ICE_CORE : lit),
                    Materials.argb(alpha, edge), c.light(), alpha > .96f ? c.solid() : c.translucent());
            if (alpha >= .45f)
                MeshFx.outline(i % 2 == 0 ? SHARD : DEBRIS_CHUNK, POSE, MeshFx.outlineWidth(.02f, POSE),
                        Materials.INK, c.ink());
        }
    }

    /** Cold billowing frost mist hugging the shatter zone. */
    public static void frostMist(FxCanvas c, Frame fr, double ox, double groundY, double oz,
                                 double radius, double age, int count, int lit, float alpha) {
        if (alpha <= .02f) return;
        for (int i = 0; i < count; i++) {
            double ang = i * 2.39996 + age * .04;
            double r = radius * (.25 + .65 * MoveShapes.hash(i, 53));
            double driftY = .15 + .55 * ((age * .06 + MoveShapes.hash(i, 59)) % 1);
            fr.at(ox + Math.cos(ang) * r, groundY + driftY, oz + Math.sin(ang) * r, A);
            Step33Shapes.risingPuff(c, "ice", lit, i % 2 == 0, A[0], A[1], A[2],
                    .42 + .24 * MoveShapes.hash(i, 61), Math.PI, alpha * .72f);
        }
    }

    private static void ribbonBack(FxTarget out, double[] head, double[] dir, double back, double width,
                                   int rgb, float alpha) {
        if (back < .05) return;
        int n = Trails.TRAIL_POINTS;
        for (int i = 0; i < n; i++)
            for (int k = 0; k < 3; k++) RIB[i * 3 + k] = head[k] - dir[k] * back * i / (n - 1);
        Trails.ribbon(RIB, n, width, rgb, alpha, out.glow());
    }

    private static void norm(double[] v) {
        double l = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (l < 1e-9) return;
        v[0] /= l; v[1] /= l; v[2] /= l;
    }

    // ---- 1. Ice-Make: Lance (Hero Quality) ----

    /** Wind-up beat: big vertical Ice-Make seal, 10 spiraling ice shards, growing frost core, converging lance tips. */
    public static void lanceTell(FxCanvas c, Frame fr, double u, double age, boolean low) {
        double open = 1 - Math.pow(1 - Math.min(1, u * 1.4), 3);
        float sealAlpha = (float) Math.clamp(.35 + .65 * u, 0, 1);
        iceSeal(c, fr, 0, 0, .28, false, 1.15 * open + .2, age, ICE_LIT, ICE_CORE, ICE_EDGE, sealAlpha);

        // Ten angular crystal shards spiraling tightly toward the hands.
        int shards = low ? 6 : 10;
        for (int i = 0; i < shards; i++) {
            double ang = age * .38 + i * TAU / shards;
            double rad = (.92 * (1 - u * .78)) + .12;
            fr.at(Math.cos(ang) * rad, Math.sin(ang) * rad, .22 + (i % 3) * .12, A);
            fr.dir(-Math.cos(ang) * .8, -Math.sin(ang) * .8, .55, Z);
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).roll(ang)
                    .scale(.08 + .03 * u, .08 + .03 * u, .26 + .16 * u);
            MeshFx.body(SHARD, POSE, Materials.ICE.tile(),
                    Materials.argb(1, i % 2 == 0 ? ICE_CORE : ICE_LIT),
                    Materials.argb(1, ICE_EDGE), c.light(), c.solid());
            MeshFx.outline(SHARD, POSE, MeshFx.outlineWidth(.022f, POSE), Materials.INK, c.ink());
        }

        // Three mini lance tips forming ahead of the seal so the player reads the 3-lance spread before release.
        for (int k = -1; k <= 1; k++) {
            double spread = .62 * k * open;
            double lift = (k == 0 ? .28 : -.04) * open;
            fr.at(spread, lift, .38 + .25 * u, B);
            POSE.origin(B[0], B[1], B[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(k * .65)
                    .scale(.35 + .45 * u, .35 + .45 * u, .45 + .4 * u);
            MeshFx.body(LANCE_HEAD, POSE, Materials.ICE_GLASS.tile(),
                    Materials.argb(.65f + .3f * (float) u, ICE_LIT),
                    Materials.argb(.65f + .3f * (float) u, ICE_EDGE), c.light(), c.translucent());
            MeshFx.outline(LANCE_HEAD, POSE, MeshFx.outlineWidth(.022f, POSE), Materials.INK, c.ink());
        }

        // Frost core pulsing between the hands + rising cold mist curl.
        fr.at(0, 0, .25, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.14 + .24 * u);
        MeshFx.glow(ORB, POSE, Materials.argb((float) (.35 + .5 * u), ICE_CORE), c.glow());
        Step33Shapes.risingPuff(c, "ice", ICE_LIT, true, A[0], A[1], A[2], .28 + .18 * u, Math.PI, (float) (.45 + .35 * u));
    }

    /** Release, travel, shatter impact, crystal debris, frost decal & lingering mist for Ice-Make: Lance. */
    public static void lances(FxCanvas c, Frame fr, double len, double s, double age, boolean low) {
        double reach = Math.max(3.5, len);
        double groundY = -1.42;

        // Lingering big seal at Gray's hands fading over the first half of flight.
        float sealFade = (float) Math.clamp(1.15 - s * 1.65, 0, 1);
        if (sealFade > .05f)
            iceSeal(c, fr, 0, 0, .25, false, 1.35, age, ICE_LIT, ICE_CORE, ICE_EDGE, sealFade);

        // Travel phase (0..0.72): three bold multi-part cel-shaded crystal lances converging sharply on target.
        double travelU = Math.min(1, s / .68);
        if (s < .76) {
            float lanceAlpha = s > .64 ? (float) Math.clamp((.76 - s) / .12, 0, 1) : 1f;
            double z = reach * travelU;
            fr.at(0, 0, reach, B);
            for (int k = -1; k <= 1; k++) {
                double spread = 1.05 * k * (1 - travelU * .92);
                double lift = (k == 0 ? .48 : -.06) * (1 - travelU * .92);
                fr.at(spread, lift, Math.max(.35, z - Math.abs(k) * .32), A);
                for (int i = 0; i < 3; i++) Z[i] = B[i] - A[i];
                norm(Z);

                // Multi-part spearhead + flared crossguard collar + tapered faceted rear shaft.
                POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).roll(k * .65).scale(1.18);
                MeshFx.body(LANCE_HEAD, POSE, Materials.ICE_GLASS.tile(),
                        Materials.argb(lanceAlpha, ICE_LIT), Materials.argb(lanceAlpha, ICE_EDGE),
                        c.light(), lanceAlpha > .96f ? c.solid() : c.translucent());
                MeshFx.outline(LANCE_HEAD, POSE, MeshFx.outlineWidth(.03f, POSE), Materials.INK, c.ink());
                POSE.scale(.82, .82, 1.12);
                MeshFx.glow(LANCE_HEAD, POSE, Materials.argb(.46f * lanceAlpha, ICE_CORE), c.glow());

                // Collar flange & rear crystal shaft.
                double cx = A[0] - Z[0] * .28, cy = A[1] - Z[1] * .28, cz = A[2] - Z[2] * .28;
                POSE.origin(cx, cy, cz).aim(Z[0], Z[1], Z[2]).roll(k * .65).scale(.26, .26, .14);
                MeshFx.body(LANCE_COLLAR, POSE, Materials.ICE.tile(),
                        Materials.argb(lanceAlpha, ICE_CORE), Materials.argb(lanceAlpha, ICE_EDGE),
                        c.light(), c.solid());
                MeshFx.outline(LANCE_COLLAR, POSE, MeshFx.outlineWidth(.024f, POSE), Materials.INK, c.ink());

                double sx = A[0] - Z[0] * 1.15, sy = A[1] - Z[1] * 1.15, sz = A[2] - Z[2] * 1.15;
                POSE.origin(sx, sy, sz).aim(Z[0], Z[1], Z[2]).roll(k * .65 + .52).scale(1.0);
                MeshFx.body(LANCE_SHAFT, POSE, Materials.ICE.tile(),
                        Materials.argb(lanceAlpha, ICE_MID), Materials.argb(lanceAlpha, ICE_EDGE),
                        c.light(), c.solid());
                MeshFx.outline(LANCE_SHAFT, POSE, MeshFx.outlineWidth(.024f, POSE), Materials.INK, c.ink());

                // Thick two-layer frost ribbon trail (reads sharply from 15 blocks away).
                double tailLen = Math.min(z + .9, 2.8);
                ribbonBack(c, A, Z, tailLen, .34 * lanceAlpha, ICE_LIT, .58f * lanceAlpha);
                ribbonBack(c, A, Z, tailLen * .88, .15 * lanceAlpha, ICE_CORE, .9f * lanceAlpha);

                if (!low) {
                    Step33Shapes.risingPuff(c, "ice", ICE_LIT, k == 0, sx, sy, sz,
                            .34 * lanceAlpha, Math.PI, .72f * lanceAlpha);
                }
            }
        }

        // Impact & linger phase (s >= 0.52): shatter starburst, frost ring, crystal debris, frost decal, mist!
        if (s >= .52) {
            double impU = Math.clamp((s - .52) / .48, 0, 1);
            double impAge = impU * 14.0;
            float decalFade = (float) Math.clamp(1.15 - impU * .55, .58, 1);
            float debrisFade = (float) Math.clamp(1.2 - impU * .68, .5, 1);
            float mistFade = (float) Math.clamp(1.15 - impU * .55, .55, 1);

            frostDecal(c, fr, 0, groundY, reach, 1.55 + .45 * Math.min(1, impU * 2), age,
                    ICE_LIT, ICE_CORE, ICE_EDGE, decalFade);

            // Sharp shatter starburst & expanding ground shockwave ring.
            if (impU < .55) {
                float flashA = (float) (1 - impU / .55);
                fr.at(0, 0, reach, A);
                POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(impAge * .22)
                        .scale(.8 + 2.2 * impU, .8 + 2.2 * impU, .08);
                MeshFx.glow(STAR6, POSE, Materials.argb(.92f * flashA, ICE_CORE), c.glow());
                fr.at(0, groundY + .06, reach, A);
                fr.dir(0, 1, 0, D);
                POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(impAge * .08).scale(.55 + 2.4 * impU);
                MeshFx.glow(RING, POSE, Materials.argb(.85f * flashA, ICE_LIT), c.glow());
            }

            crystalDebris(c, fr, 0, .05, reach, groundY, impAge * .72, low ? 7 : 12, .24,
                    ICE_LIT, ICE_EDGE, debrisFade);
            frostMist(c, fr, 0, groundY, reach, 1.35 + .4 * impU, age, low ? 5 : 9, ICE_LIT, mistFade);
        }
    }

    // ---- 2. Ice-Make: Snow Dragon (Hero Quality) ----

    /** Wind-up beat: huge ground seal, glowing lane marker, and emerging roaring ice dragon head at the hands. */
    public static void snowDragonTell(FxCanvas c, Frame fr, double range, double u, double age, boolean low) {
        double open = 1 - Math.pow(1 - Math.min(1, u * 1.3), 3);
        float alpha = (float) Math.clamp(.35 + .65 * u, 0, 1);

        // Big ground magic seal under the caster + vertical summoning gate right in front of the hands.
        iceSeal(c, fr, 0, -1.42, .45, true, 2.05 * open + .25, age, LYON_LIT, LYON_CORE, LYON_EDGE, alpha);
        iceSeal(c, fr, 0, .1, .55, false, 1.25 * open + .2, -age, LYON_LIT, LYON_CORE, LYON_EDGE, alpha * .92f);

        // Lane marker matching exact 1.6-block hit half-width.
        MoveShapes.laneMarker(c, fr, 1.6, .85, Math.max(8, range), -1.4, LYON_LIT, (float) (.32 + .48 * u));

        // Emerging sculpted ice dragon head peeking out of the summoning gate.
        drawDragonHead(c, fr, 0, .12, .45 + .55 * u, 0, .55 + .48 * u, .25 + .2 * u, age, alpha);

        // Swirling snow crystals gathering into the mouth.
        int flakes = low ? 5 : 9;
        for (int i = 0; i < flakes; i++) {
            double ang = age * .35 + i * TAU / flakes;
            double r = 1.25 * (1 - u * .65) + .18;
            fr.at(Math.cos(ang) * r, .1 + Math.sin(ang) * r * .75, .65 + .2 * Math.sin(i), A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(ang).scale(.09, .09, .28);
            MeshFx.body(SHARD, POSE, Materials.LYON_ICE.tile(),
                    Materials.argb(alpha, i % 2 == 0 ? LYON_CORE : LYON_LIT),
                    Materials.argb(alpha, LYON_EDGE), c.light(), c.translucent());
            MeshFx.outline(SHARD, POSE, MeshFx.outlineWidth(.02f, POSE), Materials.INK, c.ink());
        }
    }

    /** Release, travel, shatter crash, crystal debris, frost decals & lingering mist for Ice-Make: Snow Dragon. */
    public static void snowDragon(FxCanvas c, Frame fr, double headZ, double len, double age, double duration,
                                  boolean low) {
        double reach = Math.max(6, len);
        double groundY = -1.42;
        double u = Math.clamp(age / Math.max(1, duration), 0, 1);

        // Persistent caster ground seal + lane frost wake fading smoothly (no dark outline below .52 alpha).
        float sealFade = (float) Math.clamp(1.15 - u * 1.35, 0, 1);
        if (sealFade > .05f) {
            iceSeal(c, fr, 0, groundY, .45, true, 2.2, age, LYON_LIT, LYON_CORE, LYON_EDGE, sealFade);
            iceSeal(c, fr, 0, .1, .55, false, 1.35, -age, LYON_LIT, LYON_CORE, LYON_EDGE, sealFade * .8f);
        }

        // Frost trail decal left along the lane behind the dragon (visual only).
        double covered = Math.min(reach, Math.max(1.5, headZ));
        frostDecal(c, fr, 0, groundY, covered * .5, Math.min(2.4, 1.45 + covered * .06), age,
                LYON_LIT, LYON_CORE, LYON_EDGE, Math.max(.42f, sealFade * .85f));

        // Serpentine charging ice dragon body & sculpted head (fade cleanly into shatter crash).
        if (u < .86) {
            float dragonA = u > .72 ? (float) Math.clamp((.86 - u) / .14, 0, 1) : 1f;
            double hz = Math.min(reach, Math.max(1.1, headZ));
            double hx = Math.sin(hz * .62 - age * .3) * .82;
            double hy = .22 + Math.cos(hz * .54 + age * .22) * .42;
            double dx = Math.cos(hz * .62 - age * .3) * .48;
            drawDragonHead(c, fr, hx, hy, hz, dx, 1.24, .28 + .1 * Math.sin(age * .45), age, dragonA);

            // Swept crystalline dragon wing-fins flaring back and outward from the shoulders.
            double neckZ = Math.max(.45, hz - .95);
            double neckX = Math.sin(neckZ * .62 - age * .3) * .82;
            double neckY = .22 + Math.cos(neckZ * .54 + age * .22) * .42;
            double flap = Math.sin(age * .4) * .18;
            for (int side = -1; side <= 1; side += 2) {
                fr.at(neckX + side * .38, neckY + .24, neckZ, B);
                fr.dir(side * (.88 + flap * .25), .62 + flap * .3, -.78, D);
                POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).roll(side * .35)
                        .scale(1.12, 1.35, 1.65);
                MeshFx.body(DRAGON_FIN, POSE, Materials.LYON_ICE.tile(),
                        Materials.argb(dragonA * .95f, LYON_CORE), Materials.argb(dragonA * .95f, LYON_MID),
                        c.light(), dragonA > .95f ? c.solid() : c.translucent());
                if (dragonA >= .45f)
                    MeshFx.outline(DRAGON_FIN, POSE, MeshFx.outlineWidth(.024f, POSE), Materials.INK, c.ink());
                // Secondary lower wing feather blade.
                fr.dir(side * .96, .18 + flap * .2, -.88, D);
                POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).roll(side * .25)
                        .scale(.85, .95, 1.25);
                MeshFx.body(DRAGON_FIN, POSE, Materials.LYON_ICE.tile(),
                        Materials.argb(dragonA * .9f, LYON_LIT), Materials.argb(dragonA * .9f, LYON_EDGE),
                        c.light(), c.translucent());
            }

            // 10 seamlessly overlapping undulating serpentine segments tapering to a pointed tail crystal.
            int segs = low ? 7 : 10;
            fr.at(hx, hy, hz - .18, C);
            double[] prev = {C[0], C[1], C[2]};
            for (int i = 1; i <= segs; i++) {
                double t = i / (double) segs;
                double zz = Math.max(.2, hz - .25 - i * .62);
                double sx = Math.sin(zz * .62 - age * .3) * .82;
                double sy = .22 + Math.cos(zz * .54 + age * .22) * .42;
                double r = Math.max(.14, .48 * (1 - t * .66));
                fr.at(sx, sy, zz, B);

                // Overlap each tapered segment along the spline tangent so the body reads continuously.
                for (int k = 0; k < 3; k++) Z[k] = prev[k] - B[k];
                double segLen = Math.sqrt(Z[0] * Z[0] + Z[1] * Z[1] + Z[2] * Z[2]);
                if (segLen > .04) {
                    boolean tail = i == segs;
                    POSE.origin(B[0], B[1], B[2])
                            .aim(Z[0], Z[1], Z[2]).roll(i * .48)
                            .scale(tail ? r * 1.15 : r * 1.04, tail ? r * 1.15 : r * .94, segLen * (tail ? 1.55 : 1.26));
                    FxMesh segMesh = tail ? SHARD : DRAGON_SEG;
                    MeshFx.body(segMesh, POSE, Materials.LYON_ICE.tile(),
                            Materials.argb(dragonA, i % 2 == 0 ? LYON_LIT : LYON_MID),
                            Materials.argb(dragonA, LYON_EDGE), c.light(),
                            dragonA > .95f ? c.solid() : c.translucent());
                    if (dragonA >= .45f)
                        MeshFx.outline(segMesh, POSE, MeshFx.outlineWidth(.024f, POSE), Materials.INK, c.ink());
                }

                // Tall swept-back dorsal crystal ridge spine standing proudly upright along the back.
                fr.at(sx, sy + r * .72, zz, D);
                fr.dir(0, .86, -.52, Z);
                POSE.origin(D[0], D[1], D[2]).aim(Z[0], Z[1], Z[2])
                        .scale(.52 * (1 - t * .42), .55 * (1 - t * .38), .72 * (1 - t * .35));
                MeshFx.body(DRAGON_FIN, POSE, Materials.LYON_ICE.tile(),
                        Materials.argb(dragonA, LYON_CORE), Materials.argb(dragonA, LYON_MID),
                        c.light(), dragonA > .95f ? c.solid() : c.translucent());
                if (dragonA >= .45f)
                    MeshFx.outline(DRAGON_FIN, POSE, MeshFx.outlineWidth(.018f, POSE), Materials.INK, c.ink());

                if (!low && i % 2 == 0) {
                    Step33Shapes.risingPuff(c, "ice", LYON_LIT, i % 4 == 0, B[0], B[1], B[2],
                            .54 * (1 - t * .35) * dragonA, Math.PI, .65f * dragonA);
                }
                prev = new double[] {B[0], B[1], B[2]};
            }
        }

        // Crash shatter impact, crystal debris, wide frost decal & lingering cold mist at the end of the lane!
        if (u >= .56) {
            double impU = Math.clamp((u - .56) / .44, 0, 1);
            double impAge = impU * 14.0;
            float decalFade = (float) Math.clamp(1.15 - impU * .55, .58, 1);
            float debrisFade = (float) Math.clamp(1.2 - impU * .68, .5, 1);
            float mistFade = (float) Math.clamp(1.15 - impU * .55, .55, 1);
            double impZ = Math.min(reach, headZ);

            frostDecal(c, fr, 0, groundY, impZ, 2.35 + .75 * Math.min(1, impU * 1.8), age,
                    LYON_LIT, LYON_CORE, LYON_EDGE, decalFade);

            if (impU < .55) {
                float flashA = (float) (1 - impU / .55);
                fr.at(0, .15, impZ, A);
                POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(impAge * .22)
                        .scale(1.1 + 2.8 * impU, 1.1 + 2.8 * impU, .1);
                MeshFx.glow(STAR6, POSE, Materials.argb(.9f * flashA, LYON_CORE), c.glow());
                fr.at(0, groundY + .08, impZ, A);
                fr.dir(0, 1, 0, D);
                POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(-impAge * .08).scale(.9 + 3.4 * impU);
                MeshFx.glow(RING, POSE, Materials.argb(.88f * flashA, LYON_LIT), c.glow());
            }

            crystalDebris(c, fr, 0, .25, impZ, groundY, impAge * .75, low ? 9 : 16, .3,
                    LYON_LIT, LYON_EDGE, debrisFade);
            frostMist(c, fr, 0, groundY, impZ, 2.25 + .55 * impU, age, low ? 6 : 11, LYON_LIT, mistFade);
        }
    }

    /** Multi-part cel-shaded dragon head: upper snout, open roaring lower jaw, fangs, swept horns & glowing eyes. */
    private static void drawDragonHead(FxCanvas c, Frame fr, double x, double y, double z,
                                       double yawBias, double scale, double jawOpen, double age, float alpha) {
        if (alpha <= .02f) return;
        fr.at(x, y, z, A);
        fr.dir(yawBias, .04, 1, D);
        norm(D);

        // Upper snout crest.
        POSE.origin(A[0], A[1] + .08 * scale, A[2]).aim(D[0], D[1], D[2]).scale(scale);
        MeshFx.body(DRAGON_SNOUT, POSE, Materials.LYON_ICE.tile(),
                Materials.argb(alpha, LYON_CORE), Materials.argb(alpha, LYON_EDGE),
                c.light(), alpha > .95f ? c.solid() : c.translucent());
        if (alpha >= .45f)
            MeshFx.outline(DRAGON_SNOUT, POSE, MeshFx.outlineWidth(.032f, POSE), Materials.INK, c.ink());
        POSE.scale(scale * .84, scale * .84, scale * 1.05);
        MeshFx.glow(DRAGON_SNOUT, POSE, Materials.argb(.32f * alpha, LYON_CORE), c.glow());

        // Hinged roaring lower jaw tilted downward + glowing breath core in the maw.
        double roar = Math.max(.26, jawOpen + .12);
        fr.at(x, y - (.12 + roar * .42) * scale, z - .06 * scale, B);
        fr.dir(yawBias, -roar * .85, 1, D);
        norm(D);
        POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(scale * .95);
        MeshFx.body(DRAGON_JAW, POSE, Materials.LYON_ICE.tile(),
                Materials.argb(alpha, LYON_LIT), Materials.argb(alpha, LYON_EDGE),
                c.light(), alpha > .95f ? c.solid() : c.translucent());
        if (alpha >= .45f)
            MeshFx.outline(DRAGON_JAW, POSE, MeshFx.outlineWidth(.026f, POSE), Materials.INK, c.ink());
        fr.at(x, y - .06 * scale, z + .24 * scale, B);
        POSE.origin(B[0], B[1], B[2]).axes(fr.r, fr.u, fr.f).scale(.18 * scale, .12 * scale, .22 * scale);
        MeshFx.glow(ORB, POSE, Materials.argb(alpha * .78f, ICE_CORE), c.glow());

        // Swept twin curved crystalline horns + sharp razor fangs + glowing eyes.
        for (int s = -1; s <= 1; s += 2) {
            fr.at(x + s * .28 * scale, y + .28 * scale, z - .32 * scale, B);
            fr.dir(s * .55, .62, -.85, D);
            POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(scale * .95);
            MeshFx.body(DRAGON_HORN, POSE, Materials.LYON_ICE.tile(),
                    Materials.argb(alpha, LYON_CORE), Materials.argb(alpha, LYON_MID),
                    c.light(), alpha > .95f ? c.solid() : c.translucent());
            if (alpha >= .45f)
                MeshFx.outline(DRAGON_HORN, POSE, MeshFx.outlineWidth(.024f, POSE), Materials.INK, c.ink());

            // Razor upper fang peeking forward under the snout.
            fr.at(x + s * .23 * scale, y - .08 * scale, z + .62 * scale, B);
            fr.dir(s * .12, -1, .35, D);
            POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(.12 * scale, .12 * scale, .34 * scale);
            MeshFx.body(SHARD, POSE, Materials.ICE.tile(),
                    Materials.argb(alpha, ICE_CORE), Materials.argb(alpha, LYON_LIT),
                    MeshFx.FULL_BRIGHT, alpha > .95f ? c.solid() : c.translucent());
            if (alpha >= .45f)
                MeshFx.outline(SHARD, POSE, MeshFx.outlineWidth(.014f, POSE), Materials.INK, c.ink());

            // Glowing pale-cyan dragon eye.
            fr.at(x + s * .26 * scale, y + .16 * scale, z + .14 * scale, B);
            POSE.origin(B[0], B[1], B[2]).axes(fr.r, fr.u, fr.f).scale(.1 * scale, .06 * scale, .1 * scale);
            MeshFx.glow(ORB, POSE, Materials.argb(alpha * (.85f + .15f * (float) Math.sin(age * .5)), 0xFFFFFF), c.glow());
        }
    }
}
