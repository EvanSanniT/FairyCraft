package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.Materials.Tile;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/**
 * Step 3.9c souls (Evan, Dec 14: "give each soul their own body, be creative"). Every soul's full form gets a whole
 * body of its own instead of borrowing Satan Soul's, Beast Soul's or the Harpy's: its own head (horns, ears, beaks,
 * snake hair, a jester's hat...), its own body (wings, tails, shells, fur, plates, flames, cloaks...) and its own
 * forearm (claws, talons, flippers, stone fists...). A soul's partial form wears the same forearm and head, small.
 *
 * <p>Looks are named {@code arcaneguilds:soul_<slug>} (full) and {@code arcaneguilds:soul_<slug>_partial} through
 * the form's behavior "look". Frames are the form layer's: the head in the root frame with the captured limbs (null
 * puts the head in its rest place), the body in the torso frame (origin at the feet, +Y up, +Z the way the body
 * faces, units in blocks), the arm from elbow to fist. Model head points are in model pixels: +X is the player's
 * left, -Y up from the neck, -Z out of the face.
 */
public final class SoulShapes {
    private SoulShapes() {}

    public static final String PREFIX = "arcaneguilds:soul_", PARTIAL = "_partial";

    /** Every soul this class draws, in bench order: Demon, Beast, then Animal Soul. */
    public static final String[] SLUGS = {"sitri", "halphas", "alegria", "gorgon", "imp", "gargoyle", "hellhound",
            "shade", "goblin", "gremlin", "wisp", "ghoul", "kobold", "banshee", "mephit", "sprite",
            "weretiger", "vulcan", "forest_vulcan", "wyvern", "boar", "wolf", "gorilla", "rhino",
            "badger", "hyena", "goat", "jackal", "sand_beast", "lynx", "bison", "croc",
            "griffin", "fox", "owl", "dolphin", "squirrel", "frog", "bat", "turtle",
            "fish", "pig", "crab", "duck", "snake", "hawk", "otter", "deer"};

    public static boolean is(String preset) {
        return preset != null && preset.startsWith(PREFIX);
    }

    public static boolean partial(String preset) {
        return preset.endsWith(PARTIAL);
    }

    static String slug(String preset) {
        String s = preset.substring(PREFIX.length());
        return s.endsWith(PARTIAL) ? s.substring(0, s.length() - PARTIAL.length()) : s;
    }

    private static final FxPose POSE = new FxPose();
    private static final Frame BIG = new Frame();
    private static final FxMesh.Plate SHEET = new FxMesh.Plate();
    private static final double TAU = Math.PI * 2;
    private static final double[] UX = {1, 0, 0}, UY = {0, 1, 0}, UZ = {0, 0, 1};
    // Scratch, reused on the render thread. Body code uses A-D; helpers use their own.
    private static final double[] A = new double[3], B = new double[3], C = new double[3], D = new double[3],
            H0 = new double[3], H1 = new double[3], H2 = new double[3], M0 = new double[3], S0 = new double[3],
            S1 = new double[3], SD = new double[3], R = new double[3], U = new double[3], F = new double[3],
            TIP = new double[3], TDIR = new double[3], W0 = new double[3], WW = new double[3],
            AZ = new double[3], AX = new double[3], AY = new double[3], AP = new double[3], AQ = new double[3];
    private static final double[][] TAIL = new double[2][3], WE = new double[2][3];
    /** Wing bone tips after {@link #batWings}: [side 0 = right, 1 = left][bone]. */
    private static final double[][][] WT = new double[2][3][3];

    private static final FxMesh SLAB = Primitives.slab(1, 1, 1), SPIKE = Primitives.crystal(1, .45, 4),
            CONE = Primitives.crystal(1, .5, 6), FLAME = Primitives.lance(1, .3, 6, .2), BALL = Primitives.sphere(1, 1),
            TUFT = Primitives.petal(1, .9, .38), HEX = Primitives.prism(6, 1), LEAF = Primitives.petal(1, .55, .08);

    private static Material mat(String id, Tile tile, int lit, float outline) {
        return new Material("soul_" + id, tile, lit, Materials.darken(lit, .58f), Materials.lighten(lit, .45f), 1f,
                outline);
    }

    private static final Material FUR = mat("fur", Tile.FUR, 0xA98C80, .03f), SCALE = mat("scale", Tile.SCALES,
            0x6A8A4A, .025f), STONE = mat("stone", Tile.EARTH, 0x8A8A90, .035f), SKIN = mat("skin", Tile.BELLY,
            0x6AB0E0, .022f), PLATE = mat("plate", Tile.PLATES, 0x8A8A90, .03f), FIRE = mat("fire", Tile.FLAME,
            0xFF8A3A, .025f), HIDE = mat("hide", Tile.DEMON, 0x9046BC, .03f), CLOTH = mat("cloth", Tile.CARD,
            0xE870B0, .02f), BONE = Materials.BONE, FEATHER = Step218Shapes.FEATHER, IRON = Materials.IRON,
            WATER = Materials.WATER, MEMBRANE = mat("membrane", Tile.MEMBRANE, 0x6AAA7A, .02f);

    // ---- drawing helpers ----

    private static void cel(FxTarget out, FxMesh mesh, Material mat, int lit, int light, float alpha) {
        boolean clear = alpha < .999f;
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(alpha, lit), Materials.argb(alpha, Materials.darken(lit, .55f)),
                light, clear ? out.translucent() : out.solid());
        if (alpha > .5f) MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
    }

    private static void cel(FxTarget out, FxMesh mesh, Material mat, int lit, int light) {
        cel(out, mesh, mat, lit, light, 1f);
    }

    private static void glow(FxTarget out, FxMesh mesh, float alpha, int rgb) {
        if (alpha > .01f) MeshFx.glow(mesh, POSE, Materials.argb(Math.min(1f, alpha), rgb), out.glow());
    }

    private static double norm(double[] v) {
        double l = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (l > 1e-9) for (int k = 0; k < 3; k++) v[k] /= l;
        return l;
    }

    private static void cross(double[] a, double[] b, double[] out) {
        double x = a[1] * b[2] - a[2] * b[1], y = a[2] * b[0] - a[0] * b[2], z = a[0] * b[1] - a[1] * b[0];
        out[0] = x;
        out[1] = y;
        out[2] = z;
    }

    /** A tapered rod between two points, shaded from its own colour (MoveShapes.rod shades from the material's). */
    private static void rod(FxTarget out, double[] a, double[] b, double radius, double tip, Material mat, int lit,
                            int light, float alpha) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4) return;
        POSE.origin(a[0], a[1], a[2]).aim(dx, dy, dz).scale(radius, radius, len);
        cel(out, Primitives.prism(5, Math.max(tip, .002) / radius), mat, lit, light, alpha);
    }

    /** {@code fr} scaled by {@code s} about the local point (px, py, pz), so a part grows round its own root. */
    private static Frame scaled(Frame fr, double s, double px, double py, double pz) {
        for (int k = 0; k < 3; k++) {
            R[k] = fr.r[k] * s;
            U[k] = fr.u[k] * s;
            F[k] = fr.f[k] * s;
        }
        fr.at(px * (1 - s), py * (1 - s), pz * (1 - s), S0);
        return BIG.set(S0[0], S0[1], S0[2], R, U, F);
    }

    /** A mesh at local (x, y, z) aimed along local (dx, dy, dz): based there (crystals, flames) or centred (slabs). */
    private static void part(FxTarget out, Frame fr, FxMesh mesh, double x, double y, double z, double dx, double dy,
                             double dz, double w, double h, double d, Material mat, int lit, int light, float alpha) {
        fr.at(x, y, z, S0);
        fr.dir(dx, dy, dz, S1);
        POSE.origin(S0[0], S0[1], S0[2]).aim(S1[0], S1[1], S1[2]).scale(w, h, d);
        cel(out, mesh, mat, lit, light, alpha);
    }

    private static void part(FxTarget out, Frame fr, FxMesh mesh, double x, double y, double z, double dx, double dy,
                             double dz, double w, double h, double d, Material mat, int lit, int light) {
        part(out, fr, mesh, x, y, z, dx, dy, dz, w, h, d, mat, lit, light, 1f);
    }

    private static void partGlow(FxTarget out, Frame fr, FxMesh mesh, double x, double y, double z, double dx,
                                 double dy, double dz, double w, double h, double d, int rgb, float alpha) {
        fr.at(x, y, z, S0);
        fr.dir(dx, dy, dz, S1);
        POSE.origin(S0[0], S0[1], S0[2]).aim(S1[0], S1[1], S1[2]).scale(w, h, d);
        glow(out, mesh, alpha, rgb);
    }

    /** A plate centred at local (x, y, z) facing local (dx, dy, dz). */
    private static void plate(FxTarget out, Frame fr, double x, double y, double z, double dx, double dy, double dz,
                              double w, double h, double d, Material mat, int lit, int light) {
        part(out, fr, SLAB, x, y, z, dx, dy, dz, w, h, d, mat, lit, light);
    }

    /** A based mesh from point a to point b. */
    private static void span(FxTarget out, FxMesh mesh, double[] a, double[] b, double w, double h, Material mat,
                             int lit, int light) {
        for (int k = 0; k < 3; k++) SD[k] = b[k] - a[k];
        double l = Math.sqrt(SD[0] * SD[0] + SD[1] * SD[1] + SD[2] * SD[2]);
        if (l < 1e-5) return;
        POSE.origin(a[0], a[1], a[2]).aim(SD[0], SD[1], SD[2]).scale(w, h, l);
        cel(out, mesh, mat, lit, light);
    }

    /** A sphere of radius r at a point. */
    private static void ball(FxTarget out, double[] at, double rx, double ry, double rz, Material mat, int lit,
                             int light, float alpha) {
        POSE.origin(at[0], at[1], at[2]).aim(0, 0, 1).scale(rx, ry, rz);
        cel(out, BALL, mat, lit, light, alpha);
    }

    private static void ball(FxTarget out, Frame fr, double x, double y, double z, double r, Material mat, int lit,
                             int light) {
        fr.at(x, y, z, S0);
        ball(out, S0, r, r, r, mat, lit, light, 1f);
    }

    // ---- head helpers (model pixels) ----

    private static double[] hp(Frame fr, float[] limbs, double x, double y, double z, double[] out) {
        return limbs != null ? MoveShapes.hornPoint(fr, limbs, x, y, z, out) : fr.at(-x / 16, 1.38 - y / 16, -z / 16, out);
    }

    private static void hrod(FxTarget out, Frame fr, float[] limbs, double ax, double ay, double az, double bx,
                             double by, double bz, double r0, double r1, Material mat, int lit, int light) {
        hp(fr, limbs, ax, ay, az, H0);
        hp(fr, limbs, bx, by, bz, H1);
        rod(out, H0, H1, r0, r1, mat, lit, light, 1f);
    }

    private static void hspan(FxTarget out, Frame fr, float[] limbs, FxMesh mesh, double ax, double ay, double az,
                              double bx, double by, double bz, double w, double h, Material mat, int lit, int light) {
        hp(fr, limbs, ax, ay, az, H0);
        hp(fr, limbs, bx, by, bz, H1);
        span(out, mesh, H0, H1, w, h, mat, lit, light);
    }

    /** A centred slab from head point a to head point b (brows, bands). */
    private static void hslab(FxTarget out, Frame fr, float[] limbs, double ax, double ay, double az, double bx,
                              double by, double bz, double w, double h, Material mat, int lit, int light) {
        hp(fr, limbs, ax, ay, az, H0);
        hp(fr, limbs, bx, by, bz, H1);
        for (int k = 0; k < 3; k++) {
            SD[k] = H1[k] - H0[k];
            H2[k] = (H0[k] + H1[k]) / 2;
        }
        double l = Math.sqrt(SD[0] * SD[0] + SD[1] * SD[1] + SD[2] * SD[2]);
        if (l < 1e-5) return;
        POSE.origin(H2[0], H2[1], H2[2]).aim(SD[0], SD[1], SD[2]).scale(w, h, l);
        cel(out, SLAB, mat, lit, light);
    }

    private static void hball(FxTarget out, Frame fr, float[] limbs, double x, double y, double z, double r,
                              Material mat, int lit, int light) {
        hp(fr, limbs, x, y, z, H0);
        ball(out, H0, r, r, r, mat, lit, light, 1f);
    }

    private static void hglow(FxTarget out, Frame fr, float[] limbs, double x, double y, double z, double r, int rgb,
                              float alpha) {
        hp(fr, limbs, x, y, z, H0);
        POSE.origin(H0[0], H0[1], H0[2]).aim(0, 0, 1).scale(r);
        glow(out, BALL, alpha, rgb);
    }

    /** Glowing eyes over the player's own, {@code w} by {@code h} blocks. */
    private static void eyes(FxTarget out, Frame fr, float[] limbs, int rgb, double w, double h) {
        for (int side = -1; side <= 1; side += 2) {
            hp(fr, limbs, -side * 1.8, -4.4, -4.3, H0);
            hp(fr, limbs, -side * 1.8, -4.4, -6, H1);
            for (int k = 0; k < 3; k++) SD[k] = H1[k] - H0[k];
            POSE.origin(H0[0], H0[1], H0[2]).aim(SD[0], SD[1], SD[2]).scale(w, h, .02);
            glow(out, SLAB, .95f, rgb);
        }
    }

    /** A pointed ear from (bx, by, bz) to (tx, ty, tz), with an inner ear and an optional dark tip. */
    private static void ear(FxTarget out, Frame fr, float[] limbs, double bx, double by, double bz, double tx,
                            double ty, double tz, double w, Material mat, int lit, int inner, int tipLit, int light) {
        hspan(out, fr, limbs, SPIKE, bx, by, bz, tx, ty, tz, w, w * .55, mat, lit, light);
        hspan(out, fr, limbs, SPIKE, bx, by + .2, bz - .5, bx + (tx - bx) * .7, by + (ty - by) * .7, bz - .5
                + (tz - bz) * .7, w * .55, w * .3, mat, inner, light);
        if (tipLit != lit) {
            double k = .62;
            hspan(out, fr, limbs, SPIKE, bx + (tx - bx) * k, by + (ty - by) * k, bz + (tz - bz) * k, tx, ty, tz,
                    w * .5, w * .32, mat, tipLit, light);
        }
    }

    // ---- body helpers ----

    /** Bat wings (membrane between three bones), the demon's grown or shrunk round the shoulder blades. */
    private static void batWings(FxTarget out, Frame fr0, double age, boolean flying, double size, double flapScale,
                                 Material bone, int boneLit, Material skin, int memLit, int memEdge, float alpha,
                                 int light) {
        Frame fr = scaled(fr0, size, 0, 1.38, -.2);
        double flap = (flying ? .6 * Math.sin(age * .55) : .25 * Math.sin(age * .15)) * flapScale;
        double open = flying ? .35 : 0;
        for (int side = -1; side <= 1; side += 2) {
            int s = side > 0 ? 0 : 1;
            fr.at(side * .2, 1.35, -.2, W0);
            for (int b = 0; b < 3; b++) {
                double spread = .55 + open + b * (.35 + open), lift = .65 - b * .45 + flap * (1 + b * .3);
                fr.at(side * (.3 + spread), 1.35 + lift, -.35 - .25 * b - .1 * Math.abs(flap), WT[s][b]);
                rod(out, W0, WT[s][b], (.05 - b * .008) * Math.sqrt(size), .012, bone, boneLit, light, 1f);
            }
            fr.at(side * .25, .95, -.25, WW);
            membrane(out, W0, WT[s][0], WT[s][1], skin, memLit, memEdge, alpha, light);
            membrane(out, W0, WT[s][1], WT[s][2], skin, memLit, memEdge, alpha, light);
            membrane(out, W0, WT[s][2], WW, skin, memLit, memEdge, alpha, light);
        }
    }

    /** Satan Soul's wings on their own, for Demon Wing Burst: at a point of the frame, held at one moment of the beat. */
    static void demonWings(FxTarget out, Frame f, double x, double y, double z, double size, double beat) {
        double[] at = new double[3];
        f.at(x, y, z, at);
        Frame fr = new Frame();
        fr.set(at[0], at[1], at[2], f.r, f.u, f.f);
        // batWings flaps as .6 * sin(age * .55): asked for the age that gives this beat.
        batWings(out, fr, Math.asin(Math.clamp(beat, -1, 1)) / .55, true, size, 1, HIDE, 0x4A2468, HIDE, 0x8A3FC0, 0xC98AF0, .9f, MeshFx.FULL_BRIGHT);
    }

    private static void membrane(FxTarget out, double[] a, double[] b, double[] c, Material skin, int lit, int edge,
                                 float alpha, int light) {
        for (int k = 0; k < 3; k++) M0[k] = (b[k] + c[k]) / 2 * .96 + a[k] * .04;
        POSE.origin(0, 0, 0).axes(UX, UY, UZ).scale(1);
        FxMesh m = SHEET.set(a, b, M0, c, .02);
        MeshFx.body(m, POSE, skin.tile(), Materials.argb(alpha, lit), Materials.argb(Math.min(1f, alpha + .07f), edge),
                light, alpha < .999f ? out.translucent() : out.solid());
        MeshFx.outline(m, POSE, MeshFx.outlineWidth(.02f, POSE), Materials.INK, out.ink());
    }

    /** Feathered wings: the bird's, grown round the shoulder blades and recoloured. Elbows end in WE. */
    private static void featherWings(FxTarget out, Frame fr0, double age, boolean flying, double size, int lit,
                                     int tipLit, int coverLit, int light) {
        Frame fr = scaled(fr0, size, 0, 1.38, -.18);
        double flap = flying ? .55 * Math.sin(age * .6) : .08 * Math.sin(age * .12);
        double open = flying ? 1 : .35, k = Math.sqrt(size);
        for (int side = -1; side <= 1; side += 2) {
            double[] elbow = WE[side > 0 ? 0 : 1];
            fr.at(side * .18, 1.38, -.18, W0);
            fr.at(side * (.25 + .45 * open), 1.5 + flap * .6, -.3 - .1 * (1 - open), elbow);
            fr.at(side * (.3 + 1.05 * open), 1.42 + flap * 1.2 - .35 * (1 - open), -.42 - .25 * (1 - open), WW);
            rod(out, W0, elbow, .045, .035, FEATHER, coverLit, light, 1f);
            rod(out, elbow, WW, .035, .012, FEATHER, coverLit, light, 1f);
            for (int i = 0; i < 9; i++) {
                double t = (i + .5) / 9, u = t * 2;
                for (int c = 0; c < 3; c++)
                    S0[c] = u < 1 ? W0[c] + (elbow[c] - W0[c]) * u : elbow[c] + (WW[c] - elbow[c]) * (u - 1);
                double len = (.32 + .42 * t * open + .1 * (1 - open)) * k;
                fr.dir(side * (.15 + .55 * t) * open, -(1 - .45 * t * open) + flap * .25 * t, -.45 - .25 * t, S1);
                norm(S1);
                POSE.origin(S0[0] + S1[0] * len / 2, S0[1] + S1[1] * len / 2, S0[2] + S1[2] * len / 2)
                        .aim(S1[0], S1[1], S1[2]).scale((.16 - .03 * t) * k, .028, len);
                cel(out, SLAB, FEATHER, t > .7 ? tipLit : lit, light);
                // A row of short coverts over the long feathers.
                if (i % 2 == 0) {
                    double cl = len * .45;
                    POSE.origin(S0[0] + S1[0] * cl / 2, S0[1] + S1[1] * cl / 2 + .02, S0[2] + S1[2] * cl / 2)
                            .aim(S1[0], S1[1], S1[2]).scale((.18 - .03 * t) * k, .03, cl);
                    cel(out, SLAB, FEATHER, coverLit, light);
                }
            }
        }
    }

    /** A swaying chain back from local (0, y0, z0); leaves its tip in TIP and its last direction in TDIR. */
    private static void tail(FxTarget out, Frame fr, double age, int segs, double y0, double z0, double len,
                             double drop, double lift, double r0, double r1, double sway, Material mat, int litA,
                             int litB, int light) {
        double[] prev = fr.at(0, y0, z0, TAIL[0]);
        for (int i = 1; i <= segs; i++) {
            double t = (double) i / segs, sw = Math.sin(age * .2 + t * 2.5) * sway * t;
            double[] p = fr.at(sw, y0 - drop * t + lift * t * t, z0 - len * t, TAIL[i % 2]);
            double ra = r0 + (r1 - r0) * (i - 1) / segs, rb = r0 + (r1 - r0) * i / segs;
            rod(out, prev, p, ra, Math.max(.004, rb), mat, i % 2 == 0 ? litA : litB, light, 1f);
            if (i == segs) {
                for (int k = 0; k < 3; k++) {
                    TDIR[k] = p[k] - prev[k];
                    TIP[k] = p[k];
                }
            }
            prev = p;
        }
        norm(TDIR);
    }

    private static void tipSpade(FxTarget out, double size, Material mat, int lit, int light) {
        POSE.origin(TIP[0], TIP[1], TIP[2]).aim(TDIR[0], TDIR[1], TDIR[2]).roll(Math.PI / 4).scale(size, size, .03);
        cel(out, SLAB, mat, lit, light);
    }

    private static void tipSpike(FxTarget out, double len, double w, Material mat, int lit, int light) {
        POSE.origin(TIP[0], TIP[1], TIP[2]).aim(TDIR[0], TDIR[1], TDIR[2]).scale(w, w, len);
        cel(out, SPIKE, mat, lit, light);
    }

    private static void flameAt(FxTarget out, double[] at, double dx, double dy, double dz, double len, int lit,
                                int glowRgb, float alpha, int light) {
        POSE.origin(at[0], at[1], at[2]).aim(dx, dy, dz).scale(len * .32, len * .32, len);
        cel(out, FLAME, FIRE, lit, light, alpha);
        glow(out, FLAME, alpha * .35f, glowRgb);
    }

    /** Flames licking up round the body, like Satan Soul's but in the soul's own colours and height. */
    private static void flameRing(FxTarget out, Frame fr, double age, int n, double radius, double y0, double height,
                                  double size, int colA, int colB, int glowRgb, int light) {
        for (int i = 0; i < n; i++) {
            double k = (age * .04 + (double) i / n) % 1, a = i * 2.4 + age * .03;
            double r = radius + .05 * Math.sin(age * .3 + i);
            fr.at(Math.sin(a) * r, y0 + k * height, Math.cos(a) * r * .7, A);
            fr.dir(-Math.sin(a) * .15, 1, -Math.cos(a) * .1, B);
            double len = (.4 + .25 * Math.sin(i * 1.7 + age * .2)) * size;
            flameAt(out, A, B[0], B[1], B[2], len, i % 2 == 0 ? colA : colB, glowRgb,
                    (float) Math.min(1, Math.sin(k * Math.PI) * 1.6), light);
        }
    }

    /** Pixel flames rising off the body, the Roars' sprites (Evan's favourite look, Dec 13), kept few and small. */
    private static void puffs(FxTarget out, Frame fr, double age, String element, int tint, int n, double radius,
                              double y0, double height, double size) {
        for (int i = 0; i < n; i++) {
            double t = (age / (26 + 7 * MoveShapes.hash(i, 5)) + MoveShapes.hash(i, 6)) % 1;
            double a = i * 2.39996 + age * .02;
            fr.at(Math.cos(a) * radius, y0 + height * t, Math.sin(a) * radius * .7, S0);
            float alpha = (float) Math.clamp(Math.min(t / .15, (1 - t) / .35), 0, 1) * .85f;
            Step33Shapes.risingPuff(out, element, tint, false, S0[0], S0[1], S0[2],
                    size * (.7 + .4 * Math.sin(Math.PI * t)), Math.PI + (MoveShapes.hash(i, 10) - .5) * .4, alpha);
        }
    }

    private static void tuft(FxTarget out, Frame fr, double x, double y, double z, double dx, double dy, double dz,
                             double sx, double sy, double sz, int lit, int light) {
        fr.at(x, y, z, S0);
        fr.dir(dx, dy, dz, S1);
        norm(S1);
        POSE.origin(S0[0], S0[1], S0[2]).aim(S1[0], S1[1], S1[2]).scale(sx, sy, sz);
        cel(out, TUFT, FUR, lit, light);
    }

    /** Rows of fur tufts over the shoulders and upper back, with ruffs at the shoulders. */
    private static void mantle(FxTarget out, Frame fr, double age, int rows, double width, double size, int lit,
                               int alt, int light) {
        double breathe = .02 * Math.sin(age * .12);
        for (int row = 0; row < rows; row++) {
            double y = 1.52 - row * .17 + breathe;
            for (int col = -2; col <= 2; col++) {
                double x = (col * .17 + (row % 2) * .08) * width;
                tuft(out, fr, x, y, -.12 - row * .02, x * .8, -1, -.5, .28 * size, .25 * size, .36 * size,
                        (row + col) % 2 == 0 ? lit : alt, light);
            }
        }
        for (int side = -1; side <= 1; side += 2)
            tuft(out, fr, side * .42 * width, 1.52 + breathe, 0, side, .35, 0, .34 * size, .3 * size, .28 * size, lit,
                    light);
    }

    /** A fur collar across the chest. */
    private static void collar(FxTarget out, Frame fr, double y, double size, int lit, int alt, int light) {
        for (int col = -2; col <= 2; col++) {
            double x = col * .1 * size;
            tuft(out, fr, x, y - Math.abs(col) * .03, .15, x * 1.5, -1, .7, .2 * size, .17 * size, .27 * size,
                    col % 2 == 0 ? lit : alt, light);
        }
    }

    /** A puffy tail of fur balls along a curve, fattest in the middle, with a tip colour. */
    private static void bushy(FxTarget out, Frame fr, double age, double yaw, double y0, double len, double rise,
                              double droop, double width, int n, int lit, int tipLit, int light) {
        double sy = Math.sin(yaw), cy = Math.cos(yaw);
        for (int i = 0; i < n; i++) {
            double t = (i + .5) / n, sw = .07 * Math.sin(age * .15 + t * 3 + yaw * 4) * t;
            double h = len * t;
            fr.at(sy * h + sw * cy, y0 - droop * t + rise * t * t, -.18 - cy * h, S0);
            double r = width * (.55 + .7 * Math.sin(Math.PI * Math.min(1, t * 1.1)));
            ball(out, S0, r, r, r, FUR, t > .78 ? tipLit : lit, light, 1f);
        }
    }

    /** A ridge of spines down the back, from yTop to yBot. */
    private static void spines(FxTarget out, Frame fr, int n, double yTop, double yBot, double z, double len, double w,
                               Material mat, int lit, int alt, int light) {
        for (int i = 0; i < n; i++) {
            double t = n == 1 ? 0 : (double) i / (n - 1), y = yTop + (yBot - yTop) * t;
            double l = len * (1 - .45 * Math.abs(t - .35));
            part(out, fr, SPIKE, 0, y, z, 0, .55, -1, w, w * .5, l, mat, i % 2 == 0 ? lit : alt, light);
        }
    }

    /** Dark translucent wisps trailing down and back (the Shade's legs, the Gorgon's...). */
    private static void wisps(FxTarget out, Frame fr, double age, int n, double y0, double radius, double len, int rgb,
                              float alpha, int light) {
        for (int i = 0; i < n; i++) {
            double a = (i + .5) / n * TAU, sw = .1 * Math.sin(age * .17 + i * 1.3);
            fr.at(Math.sin(a) * radius, y0, Math.cos(a) * radius * .7, A);
            fr.at(Math.sin(a) * radius * 1.3 + sw, y0 - len * .55, Math.cos(a) * radius - .15, B);
            fr.at(Math.sin(a) * radius * 1.1 - sw, y0 - len, Math.cos(a) * radius * .6 - .3 - sw, C);
            rod(out, A, B, .08, .05, HIDE, rgb, light, alpha);
            rod(out, B, C, .05, .006, HIDE, rgb, light, alpha);
        }
    }

    // ---- arm helpers ----

    private static double armBasis(double[] elbow, double[] fist, double[] up) {
        for (int k = 0; k < 3; k++) AZ[k] = fist[k] - elbow[k];
        double len = norm(AZ);
        if (len < 1e-3) return 0;
        cross(up, AZ, AX);
        if (norm(AX) < 1e-6) return 0;
        cross(AZ, AX, AY);
        return len;
    }

    /** A point on the forearm: t along it, x to the side, y up off it. */
    private static double[] ap(double[] elbow, double len, double t, double x, double y, double[] out) {
        for (int k = 0; k < 3; k++) out[k] = elbow[k] + AZ[k] * len * t + AX[k] * x + AY[k] * y;
        return out;
    }

    private static void armFur(FxTarget out, double[] elbow, double len, int rows, double size, int lit, int alt,
                               int light) {
        for (int i = 0; i < rows; i++)
            for (int s = -1; s <= 1; s++) {
                ap(elbow, len, .1 + i * .22, s * .11 * size, .14 * size, AP);
                POSE.origin(AP[0], AP[1], AP[2]).aim(AZ[0] + AY[0] * .5, AZ[1] + AY[1] * .5, AZ[2] + AY[2] * .5)
                        .scale(.13 * size, .12 * size, .18 * size);
                cel(out, TUFT, FUR, (i + s) % 2 == 0 ? lit : alt, light);
            }
    }

    private static void claws(FxTarget out, double[] fist, int n, double len, double w, double spread, double hook,
                              Material mat, int lit, int light) {
        for (int i = 0; i < n; i++) {
            double s = n == 1 ? 0 : i - (n - 1) / 2.0;
            for (int k = 0; k < 3; k++) AP[k] = fist[k] + AX[k] * s * spread + AZ[k] * .08;
            POSE.origin(AP[0], AP[1], AP[2]).aim(AZ[0] - AY[0] * hook, AZ[1] - AY[1] * hook, AZ[2] - AY[2] * hook)
                    .scale(w, w, len + (s == 0 ? .03 : 0));
            cel(out, SPIKE, mat, lit, light);
        }
    }

    /** Overlapping plates along the top of the forearm. */
    private static void bracer(FxTarget out, double[] elbow, double len, int n, double w, double h, Material mat,
                               int lit, int alt, int light) {
        for (int i = 0; i < n; i++) {
            ap(elbow, len, .18 + i * (.7 / Math.max(1, n - 1)) * .9, 0, .13, AP);
            POSE.origin(AP[0], AP[1], AP[2]).axes(AX, AY, AZ).scale(w, h, .2);
            cel(out, SLAB, mat, i % 2 == 0 ? lit : alt, light);
        }
    }

    private static void armFeathers(FxTarget out, double[] elbow, double len, int lit, int tipLit, int light) {
        for (int i = 0; i < 4; i++) {
            ap(elbow, len, .15 + i * .2, 0, .08, AP);
            for (int k = 0; k < 3; k++) AQ[k] = -AZ[k] * .5 + AY[k] * .6 - AX[k] * .2;
            norm(AQ);
            double fl = .3 + i * .03;
            POSE.origin(AP[0] + AQ[0] * fl / 2, AP[1] + AQ[1] * fl / 2, AP[2] + AQ[2] * fl / 2)
                    .aim(AQ[0], AQ[1], AQ[2]).scale(.1, .026, fl);
            cel(out, SLAB, FEATHER, i % 2 == 0 ? lit : tipLit, light);
        }
    }

    private static void fist(FxTarget out, double[] fist, double r, Material mat, int lit, int light) {
        for (int k = 0; k < 3; k++) AP[k] = fist[k] + AZ[k] * .03;
        POSE.origin(AP[0], AP[1], AP[2]).axes(AX, AY, AZ).scale(r, r * .85, r);
        cel(out, BALL, mat, lit, light);
    }

    // ================================================================================================
    // Entry points
    // ================================================================================================

    /** The soul's head: horns, ears, beaks, hair, hats. Drawn in the root frame. */
    public static void head(FxTarget out, Frame fr, float[] limbs, String preset, double age, int light) {
        switch (slug(preset)) {
            case "sitri" -> {
                // Great horns sweeping back, glowing hot at the points, and a crown of small flames.
                for (int side = -1; side <= 1; side += 2) {
                    hrod(out, fr, limbs, -side * 3.2, -7.4, 1, -side * 6.2, -9.6, 4, .075, .055, HIDE, 0x5A1410, light);
                    hrod(out, fr, limbs, -side * 6.2, -9.6, 4, -side * 7.4, -13.4, 7.8, .055, .008, HIDE, 0xFFB070,
                            light);
                }
                for (int i = -2; i <= 2; i++) {
                    hp(fr, limbs, i * 1.3, -8.3, .5, H2);
                    hp(fr, limbs, i * 1.6, -12, 2.4, H1);
                    double l = .22 + .06 * Math.sin(age * .4 + i * 2) - Math.abs(i) * .03;
                    flameAt(out, H2, H1[0] - H2[0], H1[1] - H2[1], H1[2] - H2[2], l, i % 2 == 0 ? 0xFFB040 : 0xE0502A,
                            0xFFD080, .95f, light);
                }
                eyes(out, fr, limbs, 0xFFD27A, .06, .028);
            }
            case "halphas" -> {
                // A raven's beak over the face, a swept crest of black feathers and violet eyes.
                hspan(out, fr, limbs, SPIKE, 0, -3.2, -4.2, 0, -2.2, -9.2, .16, .12, HIDE, 0x1A1420, light);
                for (int i = -2; i <= 2; i++)
                    hspan(out, fr, limbs, SPIKE, i * 1.1, -8, .5, i * 2, -10.8 + Math.abs(i) * .6, 8.5 - Math.abs(i),
                            .11, .04, FEATHER, Math.abs(i) == 1 ? 0x5A3A8A : 0x2A2238, light);
                for (int side = -1; side <= 1; side += 2)
                    hspan(out, fr, limbs, SPIKE, -side * 3.6, -6, 1, -side * 6.2, -6.6, 6.2, .09, .04, FEATHER, 0x2A2238,
                            light);
                eyes(out, fr, limbs, 0xC890FF, .06, .03);
            }
            case "alegria" -> {
                // A jester's hat: three floppy points, pink and white, each with a gold bell.
                for (int i = -1; i <= 1; i++) {
                    double sw = .8 * Math.sin(age * .12 + i * 1.7);
                    double bx = i * 2.4, tx = i * 9 + sw, ty = i == 0 ? -15.5 : -11, tz = i == 0 ? 4 + sw : 2;
                    hrod(out, fr, limbs, bx, -8.2, 0, (bx + tx) / 2 + i * 1.5, (ty - 8.2) / 2 - 2.5, tz / 2, .11, .07,
                            CLOTH, i == 0 ? 0xF8F0F8 : 0xE870B0, light);
                    hrod(out, fr, limbs, (bx + tx) / 2 + i * 1.5, (ty - 8.2) / 2 - 2.5, tz / 2, tx, ty, tz, .07, .02,
                            CLOTH, i == 0 ? 0xE870B0 : 0x6A2A8A, light);
                    hp(fr, limbs, tx, ty + 1, tz, H2);
                    ball(out, H2, .055, .055, .055, IRON, 0xF0C040, light, 1f);
                }
                hrod(out, fr, limbs, -4.4, -7.6, 0, 4.4, -7.6, 0, .08, .08, CLOTH, 0x2A1030, light);
                // A white half-mask with a pink diamond under each eye.
                for (int side = -1; side <= 1; side += 2) {
                    hp(fr, limbs, -side * 1.8, -4.6, -4.4, H0);
                    hp(fr, limbs, -side * 1.8, -4.6, -6, H1);
                    for (int k = 0; k < 3; k++) SD[k] = H1[k] - H0[k];
                    POSE.origin(H0[0], H0[1], H0[2]).aim(SD[0], SD[1], SD[2]).scale(.14, .08, .02);
                    cel(out, SLAB, CLOTH, 0xF8F0F8, light);
                    hp(fr, limbs, -side * 1.8, -2.8, -4.4, H0);
                    POSE.origin(H0[0], H0[1], H0[2]).aim(SD[0], SD[1], SD[2]).roll(Math.PI / 4).scale(.035, .035, .02);
                    glow(out, SLAB, .9f, 0xFF70C0);
                }
                eyes(out, fr, limbs, 0xFFB0E0, .05, .022);
            }
            case "gorgon" -> {
                // Snake hair: eight snakes curling up and out from the scalp, each with a head and two eye glints.
                for (int i = 0; i < 8; i++) {
                    double a = (i + .5) / 8 * TAU, sx = Math.sin(a), sz = Math.cos(a);
                    double w1 = Math.sin(age * .16 + i * 1.9), w2 = Math.cos(age * .13 + i * 2.3);
                    double bx = sx * 3.2, bz = sz * 2.8 + 1, by = -7.6;
                    double mx = sx * 6 + w1, my = -10.5 + w2, mz = sz * 5 + 2;
                    double tx = sx * 7.5 + w2 * 1.5, ty = -13 - w1, tz = sz * 6.5 + 1;
                    int lit = i % 2 == 0 ? 0x6A8A4A : 0x8AAA4A;
                    hrod(out, fr, limbs, bx, by, bz, mx, my, mz, .045, .04, SCALE, lit, light);
                    hrod(out, fr, limbs, mx, my, mz, tx, ty, tz, .04, .03, SCALE, 0x4E6A34, light);
                    hp(fr, limbs, tx, ty, tz, H2);
                    hp(fr, limbs, tx * 1.08, ty - 1, tz * .9 - 1, H1);
                    for (int k = 0; k < 3; k++) SD[k] = H1[k] - H2[k];
                    POSE.origin(H2[0], H2[1], H2[2]).aim(SD[0], SD[1], SD[2]).scale(.06, .045, .1);
                    cel(out, BALL, SCALE, lit, light);
                    POSE.origin(H2[0] + SD[0] * .7, H2[1] + SD[1] * .7 + .02, H2[2] + SD[2] * .7).aim(0, 0, 1).scale(.018);
                    glow(out, BALL, .95f, 0xF0FF60);
                }
                eyes(out, fr, limbs, 0xE8FF60, .07, .03);
            }
            case "imp" -> {
                // Short straight horns, big pointed ears out to the sides and a cheeky yellow stare.
                for (int side = -1; side <= 1; side += 2) {
                    hspan(out, fr, limbs, SPIKE, -side * 2.2, -8, -1.4, -side * 2.8, -11.6, -1.4, .06, .06, HIDE, 0x7A1A14,
                            light);
                    ear(out, fr, limbs, -side * 4, -4.8, 0, -side * 9.5, -6.5, 1.2, .1, HIDE, 0xC04A3A, 0xF08070,
                            0xC04A3A, light);
                }
                eyes(out, fr, limbs, 0xFFE040, .055, .03);
            }
            case "gargoyle" -> {
                // Stubby stone horns curling forward, a heavy stone brow and ember eyes.
                for (int side = -1; side <= 1; side += 2) {
                    hrod(out, fr, limbs, -side * 3, -7.6, 0, -side * 5.4, -10, 1.5, .08, .06, STONE, 0x6A6A70, light);
                    hrod(out, fr, limbs, -side * 5.4, -10, 1.5, -side * 5.6, -11.6, -1.2, .06, .01, STONE, 0x8A8A90, light);
                }
                hslab(out, fr, limbs, -4.4, -5.6, -4.6, 4.4, -5.6, -4.6, .12, .06, STONE, 0x7A7A80, light);
                eyes(out, fr, limbs, 0xFF9A3A, .06, .026);
            }
            case "hellhound" -> {
                // Dog ears laid back, a mane of flames over the crown, ember eyes.
                for (int side = -1; side <= 1; side += 2)
                    ear(out, fr, limbs, -side * 2.8, -7.8, 1, -side * 4.4, -11.4, 4.4, .11, FUR, 0x2A1A18, 0x6A2A1A,
                            0x2A1A18, light);
                for (int i = 0; i < 4; i++) {
                    hp(fr, limbs, 0, -8.2, -1 + i * 1.8, H2);
                    hp(fr, limbs, 0, -11, 2 + i * 2.4, H1);
                    flameAt(out, H2, H1[0] - H2[0], H1[1] - H2[1], H1[2] - H2[2],
                            .24 + .06 * Math.sin(age * .45 + i * 1.6), i % 2 == 0 ? 0xFF8A2A : 0xFFC050, 0xFFB060, .95f,
                            light);
                }
                eyes(out, fr, limbs, 0xFF5A2A, .065, .024);
            }
            case "shade" -> {
                // A tattered hood of shadow round the head; only two white eyes show.
                for (int i = 0; i < 9; i++) {
                    double a = -Math.PI * .62 + i / 8.0 * Math.PI * 1.24, sx = Math.sin(a), sz = Math.cos(a);
                    double sw = .4 * Math.sin(age * .2 + i);
                    hrod(out, fr, limbs, sx * 4.8, -9, sz * 4.8, sx * 6 + sw, 1.5, sz * 5.6 + 1, .11, .03, HIDE, 0x1E1E2C,
                            light);
                }
                hball(out, fr, limbs, 0, -8.6, .8, .2, HIDE, 0x2A2A3A, light);
                eyes(out, fr, limbs, 0xF4F4FF, .07, .035);
            }
            case "weretiger" -> {
                // Round tiger ears, white cheek ruffs and amber eyes.
                for (int side = -1; side <= 1; side += 2) {
                    hp(fr, limbs, -side * 3.2, -9, .5, H2);
                    ball(out, H2, .085, .09, .04, FUR, 0xE8A040, light, 1f);
                    hp(fr, limbs, -side * 3.2, -9, -.3, H2);
                    ball(out, H2, .05, .055, .02, FUR, 0x2A1A10, light, 1f);
                    for (int i = 0; i < 3; i++)
                        hspan(out, fr, limbs, SPIKE, -side * 4, -2.5 + i * 1.2, -2, -side * 6.6, -1.6 + i * 1.6, -.5,
                                .09, .04, FUR, i == 1 ? 0xF4EEE0 : 0xE8E0D0, light);
                }
                // Black stripes over the brow.
                for (int i = -1; i <= 1; i++)
                    hspan(out, fr, limbs, SPIKE, i * 1.6, -8.1, -4.3, i * 2.2, -6.6, -4.3, .05, .02, FUR, 0x2A1A10, light);
                eyes(out, fr, limbs, 0xFFC040, .06, .026);
            }
            case "vulcan" -> {
                // A white crest of hair, a heavy brow, small round ears.
                for (int i = 0; i < 4; i++)
                    hspan(out, fr, limbs, SPIKE, 0, -8, -2.5 + i * 1.8, 0, -11.6 + i * .6, -1.5 + i * 2.6, .14, .07, FUR,
                            i % 2 == 0 ? 0xF4EEE0 : 0xD8D0C0, light);
                hslab(out, fr, limbs, -4.5, -5.4, -4.7, 4.5, -5.4, -4.7, .14, .08, FUR, 0xB8B0A0, light);
                for (int side = -1; side <= 1; side += 2) {
                    hp(fr, limbs, -side * 4.4, -4.5, 0, H2);
                    ball(out, H2, .04, .065, .065, FUR, 0xC8B8A8, light, 1f);
                }
                eyes(out, fr, limbs, 0xFFE8A0, .05, .022);
            }
            case "forest_vulcan" -> {
                // A crown of leaves and a twig or two, a bark brow.
                for (int i = 0; i < 7; i++) {
                    double a = (i + .5) / 7 * TAU;
                    hp(fr, limbs, Math.sin(a) * 3.4, -8.2, Math.cos(a) * 3.2, H2);
                    hp(fr, limbs, Math.sin(a) * 6.5, -11.5 + Math.sin(age * .1 + i) * .4, Math.cos(a) * 6, H1);
                    for (int k = 0; k < 3; k++) SD[k] = H1[k] - H2[k];
                    POSE.origin(H2[0], H2[1], H2[2]).aim(SD[0], SD[1], SD[2]).scale(.16, .02, .26);
                    cel(out, LEAF, FUR, i % 2 == 0 ? 0x6A9A4A : 0x8ABA5A, light);
                }
                for (int side = -1; side <= 1; side += 2)
                    hrod(out, fr, limbs, -side * 2.5, -8, 1, -side * 4.5, -12.5, 2.5, .035, .01, STONE, 0x6A4A2A, light);
                hslab(out, fr, limbs, -4.5, -5.4, -4.7, 4.5, -5.4, -4.7, .12, .08, STONE, 0x6A4A2A, light);
                eyes(out, fr, limbs, 0xC8FF80, .05, .022);
            }
            case "wyvern" -> {
                // Two long swept horns, a frill of spines down the back of the head and slit yellow eyes.
                for (int side = -1; side <= 1; side += 2) {
                    hrod(out, fr, limbs, -side * 2.6, -7.8, -1, -side * 3.8, -10, 4, .06, .04, BONE, 0xD8D0B0, light);
                    hrod(out, fr, limbs, -side * 3.8, -10, 4, -side * 4.2, -10.8, 9.5, .04, .006, BONE, 0xD8D0B0, light);
                    hspan(out, fr, limbs, SPIKE, -side * 4.2, -3, 1, -side * 7.5, -4, 4, .1, .02, MEMBRANE, 0x4A8A6A,
                            light);
                }
                for (int i = 0; i < 4; i++)
                    hspan(out, fr, limbs, SPIKE, 0, -8 + i * 1.8, 2 + i * .6, 0, -10.2 + i * 1.6, 4.8 + i * .9,
                            .07, .03, SCALE, i % 2 == 0 ? 0x2E5A44 : 0x4A8A6A, light);
                eyes(out, fr, limbs, 0xFFE040, .04, .03);
            }
            case "boar" -> {
                // Tusks curling up out of the jaw, a pink snout, small bristled ears.
                for (int side = -1; side <= 1; side += 2) {
                    hrod(out, fr, limbs, -side * 2.4, -1.2, -4.2, -side * 3.6, -2, -6.4, .04, .03, BONE, 0xF0E8D0, light);
                    hrod(out, fr, limbs, -side * 3.6, -2, -6.4, -side * 3.4, -4.6, -6.8, .03, .006, BONE, 0xF0E8D0, light);
                    ear(out, fr, limbs, -side * 3, -7.8, 0, -side * 5.4, -10, -.5, .09, FUR, 0x8A5A3A, 0xD89080,
                            0x8A5A3A, light);
                }
                hp(fr, limbs, 0, -2.6, -4.6, H2);
                hp(fr, limbs, 0, -2.6, -6, H1);
                for (int k = 0; k < 3; k++) SD[k] = H1[k] - H2[k];
                POSE.origin(H2[0], H2[1], H2[2]).aim(SD[0], SD[1], SD[2]).scale(.11, .08, .07);
                cel(out, BALL, SKIN, 0xD89080, light);
                eyes(out, fr, limbs, 0xFF7040, .045, .024);
            }
            case "wolf" -> {
                // Tall pointed ears and ice-blue eyes.
                for (int side = -1; side <= 1; side += 2)
                    ear(out, fr, limbs, -side * 2.8, -7.8, 0, -side * 3.6, -12.6, 1.2, .12, FUR, 0x9A9AA8, 0xE8C8C8,
                            0x5A5A68, light);
                eyes(out, fr, limbs, 0x9AE8FF, .06, .026);
            }
            case "gorilla" -> {
                // A heavy black brow and a low crest.
                hslab(out, fr, limbs, -4.6, -5.4, -4.8, 4.6, -5.4, -4.8, .16, .1, FUR, 0x2A2A2A, light);
                hspan(out, fr, limbs, SPIKE, 0, -8, -1, 0, -10, 2.4, .2, .1, FUR, 0x3A3A3A, light);
                for (int side = -1; side <= 1; side += 2) {
                    hp(fr, limbs, -side * 4.4, -4.5, 0, H2);
                    ball(out, H2, .035, .055, .055, SKIN, 0x4A4040, light, 1f);
                }
                eyes(out, fr, limbs, 0xFFB040, .05, .022);
            }
            case "rhino" -> {
                // A great horn off the nose and a smaller one behind it, plated brow.
                hspan(out, fr, limbs, CONE, 0, -2.6, -4.4, 0, -8.8, -9.4, .16, .16, BONE, 0xC8C0B0, light);
                hspan(out, fr, limbs, CONE, 0, -6.4, -4.4, 0, -9.6, -6.4, .1, .1, BONE, 0xB0A898, light);
                hslab(out, fr, limbs, -4.5, -5.6, -4.6, 4.5, -5.6, -4.6, .12, .07, PLATE, 0x6A6A70, light);
                for (int side = -1; side <= 1; side += 2)
                    ear(out, fr, limbs, -side * 3.4, -7.8, 1, -side * 5.6, -9.8, 2, .08, PLATE, 0x8A8A90, 0xC8A8A8,
                            0x8A8A90, light);
                eyes(out, fr, limbs, 0xFFD080, .045, .022);
            }
            case "griffin" -> {
                // An eagle's golden beak, a white crest swept back and gold eyes.
                hspan(out, fr, limbs, SPIKE, 0, -3.4, -4.2, 0, -2, -8.2, .14, .1, BONE, 0xF0B030, light);
                for (int i = -2; i <= 2; i++)
                    hspan(out, fr, limbs, SPIKE, i * 1.2, -8, -1 + Math.abs(i), i * 2.2, -11.2 + Math.abs(i) * .7,
                            8 - Math.abs(i), .12, .04, FEATHER, i == 0 ? 0xE8C060 : 0xF8F2E6, light);
                eyes(out, fr, limbs, 0xFFD040, .055, .028);
            }
            case "fox" -> {
                // Big fox ears with white insides and black tips, amber eyes and a foxfire spark over the brow.
                for (int side = -1; side <= 1; side += 2)
                    ear(out, fr, limbs, -side * 2.6, -7.8, .5, -side * 4.8, -12.8, 1.4, .15, FUR, 0xE8804A, 0xF8EEE0,
                            0x2A1A18, light);
                hp(fr, limbs, 0, -12 + Math.sin(age * .2) * .6, -3, H2);
                flameAt(out, H2, 0, 1, 0, .16, 0x70E0FF, 0xB0F4FF, .9f, light);
                eyes(out, fr, limbs, 0xFFB040, .06, .024);
            }
            case "owl" -> {
                // Feather ear tufts, a pale facial disc, big round eyes and a hooked beak.
                for (int side = -1; side <= 1; side += 2)
                    for (int i = 0; i < 2; i++)
                        hspan(out, fr, limbs, SPIKE, -side * (2.6 + i), -7.8, -2 + i, -side * (5 + i * 1.2), -12 + i,
                                -1 + i * 1.5, .1, .035, FEATHER, i == 0 ? 0x6A5040 : 0xA88A6A, light);
                for (int i = 0; i < 12; i++) {
                    double a = (i + .5) / 12 * TAU;
                    hspan(out, fr, limbs, SPIKE, Math.sin(a) * 3, -4.2 + Math.cos(a) * 3, -4.3, Math.sin(a) * 5,
                            -4.2 + Math.cos(a) * 5, -4.8, .09, .03, FEATHER, i % 2 == 0 ? 0xF4ECDC : 0xD8C8B0, light);
                }
                hspan(out, fr, limbs, SPIKE, 0, -3.6, -4.4, 0, -1.6, -6.2, .07, .05, BONE, 0x3A2A20, light);
                for (int side = -1; side <= 1; side += 2) hglow(out, fr, limbs, -side * 1.9, -4.6, -4.5, .06, 0xFFD040, .9f);
                eyes(out, fr, limbs, 0x2A1A10, .025, .025);
            }
            case "dolphin" -> {
                // Swept fins at the temples, a smooth crest and sea-blue eyes.
                for (int side = -1; side <= 1; side += 2)
                    hspan(out, fr, limbs, SPIKE, -side * 4, -5, 0, -side * 7, -6, 4.5, .14, .025, SKIN, 0x4A90C0, light);
                hspan(out, fr, limbs, SPIKE, 0, -8, -1, 0, -10.4, 4, .18, .03, SKIN, 0x6AB0E0, light);
                eyes(out, fr, limbs, 0x70F0FF, .055, .026);
            }
            case "squirrel" -> {
                // Small ears with long fur tufts and puffed cheeks.
                for (int side = -1; side <= 1; side += 2) {
                    ear(out, fr, limbs, -side * 2.6, -7.8, .5, -side * 3.6, -10.8, 1, .1, FUR, 0xB07A4A, 0xF0D0B0,
                            0xB07A4A, light);
                    hspan(out, fr, limbs, SPIKE, -side * 3.6, -10.6, 1, -side * 4.4, -13.4, 1.8, .04, .02, FUR, 0x6A4A2A,
                            light);
                    hp(fr, limbs, -side * 3.3, -2.4, -3.4, H2);
                    ball(out, H2, .085, .07, .075, FUR, 0xF0D8B8, light, 1f);
                }
                eyes(out, fr, limbs, 0x2A1A10, .045, .04);
            }
            case "frog" -> {
                // Big bulging eyes on top of the head, gold with black slits, and a pulsing throat.
                for (int side = -1; side <= 1; side += 2) {
                    hp(fr, limbs, -side * 2.6, -8.6, -2.2, H2);
                    ball(out, H2, .11, .1, .1, SKIN, 0x6AB04A, light, 1f);
                    hp(fr, limbs, -side * 2.6, -8.8, -3.7, H2);
                    ball(out, H2, .07, .065, .035, SKIN, 0xF0D040, light, 1f);
                    hp(fr, limbs, -side * 2.6, -8.8, -4.3, H2);
                    POSE.origin(H2[0], H2[1], H2[2]).aim(0, 0, 1).scale(.012, .05, .012);
                    cel(out, BALL, SKIN, 0x101010, light);
                }
                double puff = .085 + .03 * Math.max(0, Math.sin(age * .25));
                hp(fr, limbs, 0, -.4, -3.6, H2);
                ball(out, H2, puff * 1.2, puff, puff, SKIN, 0xF0E890, light, .9f);
            }
            case "bat" -> {
                // Huge bat ears, small white fangs, red eyes.
                for (int side = -1; side <= 1; side += 2) {
                    ear(out, fr, limbs, -side * 2.4, -7.8, 0, -side * 6.4, -14.4, .6, .2, FUR, 0x4A3A5A, 0xC89090,
                            0x2A2030, light);
                    hspan(out, fr, limbs, SPIKE, -side * 1, -1.4, -4.3, -side * 1, .4, -4.5, .025, .025, BONE, 0xF8F4EC,
                            light);
                }
                eyes(out, fr, limbs, 0xFF3A4A, .05, .028);
            }
            case "turtle" -> {
                // A scaled brow ridge and calm sea-green eyes.
                for (int i = -2; i <= 2; i++) {
                    hp(fr, limbs, i * 1.7, -8.2, -1 + Math.abs(i) * .3, H2);
                    hp(fr, limbs, i * 1.7, -8.6, -1 + Math.abs(i) * .3, H1);
                    for (int k = 0; k < 3; k++) SD[k] = H1[k] - H2[k];
                    POSE.origin(H2[0], H2[1], H2[2]).aim(SD[0], SD[1], SD[2]).scale(.07, .07, .03);
                    cel(out, HEX, PLATE, i % 2 == 0 ? 0x4A8A5A : 0x6AAA6A, light);
                }
                eyes(out, fr, limbs, 0x80FFD0, .05, .026);
            }
            // ---- Step 3.10 Demon heads ----
            case "goblin" -> {
                for (int side = -1; side <= 1; side += 2) {
                    ear(out, fr, limbs, -side * 4, -4.6, 0, -side * 9.8, -5.8, 1.4, .09, SKIN, 0x6A9A4A, 0x9AC87A,
                            0x4A7A3A, light);
                    hspan(out, fr, limbs, SPIKE, -side * 1.8, -7.8, -2, -side * 2.2, -10.2, -2.5, .04, .04, BONE,
                            0xD8D0B0, light);
                }
                eyes(out, fr, limbs, 0xE8D030, .05, .025);
            }
            case "gremlin" -> {
                for (int side = -1; side <= 1; side += 2) {
                    ear(out, fr, limbs, -side * 4, -5, 0, -side * 9.2, -8, 1, .11, SKIN, 0x5878A8, 0x88A8D8,
                            0x385888, light);
                    hrod(out, fr, limbs, -side * 1.6, -8, -1, -side * 2.6, -11.4, -2, .025, .008, IRON, 0x70E8FF,
                            light);
                    hglow(out, fr, limbs, -side * 2.6, -11.4, -2, .035, 0x70E8FF, .9f);
                }
                eyes(out, fr, limbs, 0x70E8FF, .055, .028);
            }
            case "wisp" -> {
                for (int i = -1; i <= 1; i++) {
                    hp(fr, limbs, i * 2, -8.2, 0, H2);
                    flameAt(out, H2, 0, 1, 0, .2 + .04 * Math.sin(age * .35 + i), 0x88C8E8, 0xD0F4FF, .85f, light);
                }
                eyes(out, fr, limbs, 0xD0F8FF, .065, .03);
            }
            case "ghoul" -> {
                hslab(out, fr, limbs, -4.4, -5.4, -4.6, 4.4, -5.4, -4.6, .12, .07, BONE, 0x889488, light);
                for (int i = -1; i <= 1; i++)
                    hspan(out, fr, limbs, SPIKE, i * 1.4, -1.2, -4.4, i * 1.4, .2, -4.6, .025, .025, BONE, 0xD8E0D0,
                            light);
                eyes(out, fr, limbs, 0x90FF90, .055, .024);
            }
            case "kobold" -> {
                for (int side = -1; side <= 1; side += 2) {
                    hrod(out, fr, limbs, -side * 2.6, -7.8, 0, -side * 4.6, -10.8, 3, .065, .04, PLATE, 0xB06A4A,
                            light);
                    hrod(out, fr, limbs, -side * 4.6, -10.8, 3, -side * 5.2, -12, 5.5, .04, .01, PLATE, 0xD88A60, light);
                    ear(out, fr, limbs, -side * 3.8, -5.5, .5, -side * 7.2, -6.5, 2, .08, HIDE, 0x8A5038, 0xC88060,
                            0x6A3A28, light);
                }
                eyes(out, fr, limbs, 0xFFB040, .055, .024);
            }
            case "banshee" -> {
                for (int i = -2; i <= 2; i++) {
                    double sw = .4 * Math.sin(age * .18 + i);
                    hrod(out, fr, limbs, i * 1.6, -8.2, .5, i * 2.6 + sw, -2, 4.8, .08, .02, CLOTH, 0xA8B8E0, light);
                }
                hslab(out, fr, limbs, -4.2, -6.2, -4.5, 4.2, -6.2, -4.5, .1, .05, CLOTH, 0xD8E4FF, light);
                eyes(out, fr, limbs, 0xB0E8FF, .06, .03);
            }
            case "mephit" -> {
                for (int side = -1; side <= 1; side += 2) {
                    hrod(out, fr, limbs, -side * 2.4, -7.8, -.5, -side * 4, -11.2, 2, .055, .012, HIDE, 0xD85830,
                            light);
                    ear(out, fr, limbs, -side * 3.8, -5, 0, -side * 7.4, -6.2, 1.5, .08, HIDE, 0x5A2A20, 0xE86838,
                            0x5A2A20, light);
                }
                eyes(out, fr, limbs, 0xFF8830, .055, .026);
            }
            case "sprite" -> {
                for (int side = -1; side <= 1; side += 2) {
                    hrod(out, fr, limbs, -side * 2, -8, -1, -side * 3.6, -11.6, 1.8, .05, .008, HIDE, 0x7A4898, light);
                    ear(out, fr, limbs, -side * 3.8, -5.2, 0, -side * 8.4, -7.8, 1.2, .08, HIDE, 0x7A4898, 0xC890E8,
                            0x4A2A60, light);
                }
                eyes(out, fr, limbs, 0xF070FF, .055, .026);
            }
            // ---- Step 3.10 Beast heads ----
            case "badger" -> {
                hspan(out, fr, limbs, SPIKE, 0, -8, -4.2, 0, -8.8, 3, .14, .06, FUR, 0xF0ECE4, light);
                for (int side = -1; side <= 1; side += 2) {
                    hspan(out, fr, limbs, SPIKE, -side * 2, -7.8, -4, -side * 2.4, -8.4, 2.5, .09, .05, FUR, 0x2A2624,
                            light);
                    hp(fr, limbs, -side * 3.4, -8.2, .4, H2);
                    ball(out, H2, .065, .07, .035, FUR, 0x6A625A, light, 1f);
                }
                eyes(out, fr, limbs, 0xE0A040, .05, .022);
            }
            case "hyena" -> {
                for (int side = -1; side <= 1; side += 2) {
                    hp(fr, limbs, -side * 3, -9.4, .5, H2);
                    ball(out, H2, .085, .1, .04, FUR, 0xA88A58, light, 1f);
                }
                for (int i = 0; i < 3; i++)
                    hspan(out, fr, limbs, SPIKE, 0, -8, -2 + i * 2, 0, -10.8, 0 + i * 2, .11, .05, FUR, 0x3A2E24,
                            light);
                eyes(out, fr, limbs, 0xFFE040, .055, .024);
            }
            case "goat" -> {
                for (int side = -1; side <= 1; side += 2) {
                    hrod(out, fr, limbs, -side * 2.6, -7.8, 0, -side * 5.2, -10.4, 2.5, .065, .045, BONE, 0x9A8E7E,
                            light);
                    hrod(out, fr, limbs, -side * 5.2, -10.4, 2.5, -side * 5.8, -8.2, 4.8, .045, .015, BONE, 0xB8AA98,
                            light);
                    ear(out, fr, limbs, -side * 4, -5.2, 0, -side * 7.2, -4, 1, .08, FUR, 0xC8C0B4, 0xE8C8C0, 0xC8C0B4,
                            light);
                }
                eyes(out, fr, limbs, 0xF0D060, .065, .02);
            }
            case "jackal" -> {
                for (int side = -1; side <= 1; side += 2)
                    ear(out, fr, limbs, -side * 2.6, -7.8, 0, -side * 3.8, -13, .8, .11, FUR, 0xC89858, 0xF0D8B0,
                            0x3A2818, light);
                eyes(out, fr, limbs, 0xFFD040, .055, .024);
            }
            case "sand_beast" -> {
                for (int side = -1; side <= 1; side += 2) {
                    hrod(out, fr, limbs, -side * 3, -7.6, -.5, -side * 5.6, -10.2, 1.5, .08, .05, STONE, 0xD8B878,
                            light);
                    hrod(out, fr, limbs, -side * 5.6, -10.2, 1.5, -side * 6, -11.6, -.5, .05, .012, STONE, 0xB09058,
                            light);
                }
                hslab(out, fr, limbs, -4.4, -5.6, -4.7, 4.4, -5.6, -4.7, .14, .08, STONE, 0xC8A868, light);
                eyes(out, fr, limbs, 0xFFE070, .06, .026);
            }
            case "lynx" -> {
                for (int side = -1; side <= 1; side += 2) {
                    ear(out, fr, limbs, -side * 2.8, -7.8, .4, -side * 4.4, -12, 1, .12, FUR, 0xC8B098, 0xF4EEE4,
                            0x2A2018, light);
                    hspan(out, fr, limbs, SPIKE, -side * 4.4, -12, 1, -side * 5, -14.2, 1.4, .035, .02, FUR, 0x2A2018,
                            light);
                    hspan(out, fr, limbs, SPIKE, -side * 4, -2.6, -1.5, -side * 6.8, -1.8, 0, .1, .04, FUR, 0xF4EEE4,
                            light);
                }
                eyes(out, fr, limbs, 0x90E8FF, .055, .026);
            }
            case "bison" -> {
                for (int side = -1; side <= 1; side += 2) {
                    hrod(out, fr, limbs, -side * 3.6, -7.2, -.5, -side * 7, -8, -1.5, .075, .05, BONE, 0x3A322A, light);
                    hrod(out, fr, limbs, -side * 7, -8, -1.5, -side * 6.6, -11.4, -2.5, .05, .01, BONE, 0xC8C0B0,
                            light);
                }
                hslab(out, fr, limbs, -4.8, -6.4, -4.8, 4.8, -6.4, -4.8, .18, .12, FUR, 0x5A4230, light);
                eyes(out, fr, limbs, 0xFFB850, .05, .022);
            }
            case "croc" -> {
                for (int i = -1; i <= 1; i++)
                    hspan(out, fr, limbs, SPIKE, i * 1.8, -8, -3, i * 1.8, -9.2, 2.5, .08, .04, SCALE, 0x4A7A48,
                            light);
                hslab(out, fr, limbs, -4.4, -5.6, -4.7, 4.4, -5.6, -4.7, .12, .06, SCALE, 0x3A6238, light);
                eyes(out, fr, limbs, 0xFFE040, .045, .03);
            }
            // ---- Step 3.10 Animal Soul heads ----
            case "fish" -> {
                for (int i = 0; i < 3; i++)
                    hspan(out, fr, limbs, SPIKE, 0, -8, -2 + i * 1.8, 0, -11.2 + i * .5, -.5 + i * 2.2, .12, .03,
                            SKIN, i % 2 == 0 ? 0x58B0E0 : 0x88D0F8, light);
                for (int side = -1; side <= 1; side += 2)
                    hspan(out, fr, limbs, SPIKE, -side * 4.2, -4.5, 0, -side * 7.2, -5.2, 3, .12, .025, SKIN, 0x88D0F8,
                            light);
                eyes(out, fr, limbs, 0x80F0FF, .055, .028);
            }
            case "pig" -> {
                hp(fr, limbs, 0, -2.8, -4.6, H2);
                hp(fr, limbs, 0, -2.8, -6.2, H1);
                for (int k = 0; k < 3; k++) SD[k] = H1[k] - H2[k];
                POSE.origin(H2[0], H2[1], H2[2]).aim(SD[0], SD[1], SD[2]).scale(.12, .09, .08);
                cel(out, BALL, SKIN, 0xE8A8A8, light);
                for (int side = -1; side <= 1; side += 2)
                    ear(out, fr, limbs, -side * 3.2, -7.8, -.5, -side * 5.8, -6.6, -2.8, .1, SKIN, 0xE8A8A8, 0xF8C8C8,
                            0xE8A8A8, light);
                eyes(out, fr, limbs, 0x2A1A18, .045, .03);
            }
            case "crab" -> {
                for (int side = -1; side <= 1; side += 2) {
                    hrod(out, fr, limbs, -side * 2.2, -7.8, -2.2, -side * 3, -10.8, -2.6, .035, .03, PLATE, 0xD85840,
                            light);
                    hp(fr, limbs, -side * 3, -11, -2.6, H2);
                    ball(out, H2, .055, .055, .055, PLATE, 0x201818, light, 1f);
                }
                hslab(out, fr, limbs, -4.4, -7.6, -3.8, 4.4, -7.6, -3.8, .12, .06, PLATE, 0xD85840, light);
                eyes(out, fr, limbs, 0xFFE060, .04, .022);
            }
            case "duck" -> {
                hspan(out, fr, limbs, SLAB, 0, -2.6, -4.2, 0, -2.6, -7.6, .16, .05, BONE, 0xF0A030, light);
                for (int i = 0; i < 3; i++)
                    hspan(out, fr, limbs, SPIKE, 0, -8, -1 + i * 1.2, 0, -10.4, 1 + i * 1.4, .09, .03, FEATHER,
                            0xE8D860, light);
                eyes(out, fr, limbs, 0x201810, .045, .035);
            }
            case "snake" -> {
                hslab(out, fr, limbs, -4.3, -5.6, -4.6, 4.3, -5.6, -4.6, .1, .05, SCALE, 0x589858, light);
                for (int side = -1; side <= 1; side += 2)
                    hspan(out, fr, limbs, SPIKE, -side * 1.1, -1.4, -4.4, -side * 1.1, .2, -4.6, .022, .022, BONE,
                            0xF8F4EC, light);
                eyes(out, fr, limbs, 0xE8FF40, .04, .03);
            }
            case "hawk" -> {
                hspan(out, fr, limbs, SPIKE, 0, -3.4, -4.2, 0, -1.8, -7.6, .12, .09, BONE, 0x4A3A2A, light);
                for (int side = -1; side <= 1; side += 2)
                    hspan(out, fr, limbs, SPIKE, -side * 3.4, -6.2, -2, -side * 5.8, -7.6, 4, .1, .035, FEATHER,
                            0x8A6A4A, light);
                eyes(out, fr, limbs, 0xFFC830, .055, .026);
            }
            case "otter" -> {
                for (int side = -1; side <= 1; side += 2) {
                    hp(fr, limbs, -side * 3.8, -7.8, .4, H2);
                    ball(out, H2, .06, .065, .035, FUR, 0x8A6848, light, 1f);
                    for (int i = -1; i <= 1; i++)
                        hrod(out, fr, limbs, -side * 2.2, -2.4 + i * .5, -4.4, -side * 6.4, -2 + i * .9, -4.2,
                                .012, .006, BONE, 0xF4ECE0, light);
                }
                eyes(out, fr, limbs, 0x201810, .045, .035);
            }
            case "deer" -> {
                for (int side = -1; side <= 1; side += 2) {
                    hrod(out, fr, limbs, -side * 2.2, -8, 0, -side * 4.8, -13.5, .5, .035, .022, BONE, 0xD8C8A8,
                            light);
                    hrod(out, fr, limbs, -side * 3.5, -10.8, .2, -side * 2.2, -13.2, -1.6, .022, .008, BONE, 0xE8DCC0,
                            light);
                    hrod(out, fr, limbs, -side * 4.2, -12, .4, -side * 6.4, -14.4, 1, .022, .008, BONE, 0xE8DCC0,
                            light);
                    ear(out, fr, limbs, -side * 3.8, -6.5, .5, -side * 7.6, -7.6, 1.5, .09, FUR, 0xB08050, 0xF0D8C0,
                            0xB08050, light);
                }
                eyes(out, fr, limbs, 0x4A2E1A, .05, .032);
            }
            default -> {}
        }
    }

    /** The soul's body, in the torso frame. */
    public static void body(FxTarget out, Frame fr, String preset, double age, boolean flying, int light) {
        switch (slug(preset)) {
            case "sitri" -> sitri(out, fr, age, flying, light);
            case "halphas" -> halphas(out, fr, age, flying, light);
            case "alegria" -> alegria(out, fr, age, flying, light);
            case "gorgon" -> gorgon(out, fr, age, light);
            case "imp" -> imp(out, fr, age, flying, light);
            case "gargoyle" -> gargoyle(out, fr, age, flying, light);
            case "hellhound" -> hellhound(out, fr, age, light);
            case "shade" -> shade(out, fr, age, light);
            case "weretiger" -> weretiger(out, fr, age, light);
            case "vulcan" -> vulcan(out, fr, age, light, false);
            case "forest_vulcan" -> vulcan(out, fr, age, light, true);
            case "wyvern" -> wyvern(out, fr, age, flying, light);
            case "boar" -> boar(out, fr, age, light);
            case "wolf" -> wolf(out, fr, age, light);
            case "gorilla" -> gorilla(out, fr, age, light);
            case "rhino" -> rhino(out, fr, age, light);
            case "griffin" -> griffin(out, fr, age, flying, light);
            case "fox" -> fox(out, fr, age, light);
            case "owl" -> owl(out, fr, age, flying, light);
            case "dolphin" -> dolphin(out, fr, age, light);
            case "squirrel" -> squirrel(out, fr, age, light);
            case "frog" -> frog(out, fr, age, light);
            case "bat" -> bat(out, fr, age, flying, light);
            case "turtle" -> turtle(out, fr, age, light);
            case "goblin" -> goblin(out, fr, age, light);
            case "gremlin" -> gremlin(out, fr, age, flying, light);
            case "wisp" -> wisp(out, fr, age, light);
            case "ghoul" -> ghoul(out, fr, age, light);
            case "kobold" -> kobold(out, fr, age, light);
            case "banshee" -> banshee(out, fr, age, light);
            case "mephit" -> mephit(out, fr, age, flying, light);
            case "sprite" -> sprite(out, fr, age, flying, light);
            case "badger" -> badger(out, fr, age, light);
            case "hyena" -> hyena(out, fr, age, light);
            case "goat" -> goat(out, fr, age, light);
            case "jackal" -> jackal(out, fr, age, light);
            case "sand_beast" -> sandBeast(out, fr, age, light);
            case "lynx" -> lynx(out, fr, age, light);
            case "bison" -> bison(out, fr, age, light);
            case "croc" -> croc(out, fr, age, light);
            case "fish" -> fish(out, fr, age, light);
            case "pig" -> pig(out, fr, age, light);
            case "crab" -> crab(out, fr, age, light);
            case "duck" -> duck(out, fr, age, flying, light);
            case "snake" -> snake(out, fr, age, light);
            case "hawk" -> hawk(out, fr, age, flying, light);
            case "otter" -> otter(out, fr, age, light);
            case "deer" -> deer(out, fr, age, light);
            default -> {}
        }
    }

    /** The soul's forearm, elbow to fist, with {@code up} the arm's up. */
    public static void arm(FxTarget out, double[] elbow, double[] fist, double[] up, String preset, double age,
                           int light) {
        double len = armBasis(elbow, fist, up);
        if (len == 0) return;
        switch (slug(preset)) {
            case "sitri" -> {
                bracer(out, elbow, len, 3, .16, .05, HIDE, 0x8A1E10, 0x5A1410, light);
                claws(out, fist, 3, .22, .06, .1, .3, BONE, 0xFFE0C0, light);
                for (int i = 0; i < 2; i++) {
                    ap(elbow, len, .3 + i * .35, 0, .16, AQ);
                    flameAt(out, AQ, -AZ[0] * .6 + AY[0], -AZ[1] * .6 + AY[1], -AZ[2] * .6 + AY[2],
                            .2 + .05 * Math.sin(age * .4 + i), i == 0 ? 0xFF9A3A : 0xE0502A, 0xFFD080, .9f, light);
                }
            }
            case "halphas" -> {
                armFeathers(out, elbow, len, 0x2A2238, 0x5A3A8A, light);
                claws(out, fist, 3, .2, .045, .07, .35, HIDE, 0x1A1420, light);
            }
            case "alegria" -> {
                for (int i = 0; i < 6; i++) {
                    double a = i / 6.0 * TAU;
                    ap(elbow, len, .82, Math.cos(a) * .09, Math.sin(a) * .09, AP);
                    POSE.origin(AP[0], AP[1], AP[2]).aim(AX[0] * Math.cos(a) + AY[0] * Math.sin(a),
                            AX[1] * Math.cos(a) + AY[1] * Math.sin(a), AX[2] * Math.cos(a) + AY[2] * Math.sin(a))
                            .scale(.045, .045, .1);
                    cel(out, SPIKE, CLOTH, i % 2 == 0 ? 0xE870B0 : 0xF8F0F8, light);
                }
                claws(out, fist, 3, .17, .04, .07, .25, HIDE, 0xE870B0, light);
            }
            case "gorgon" -> {
                bracer(out, elbow, len, 4, .14, .04, SCALE, 0x6A8A4A, 0x4E6A34, light);
                claws(out, fist, 3, .2, .045, .08, .4, BONE, 0xE0E0A0, light);
            }
            case "imp" -> claws(out, fist, 3, .15, .035, .07, .45, HIDE, 0x7A1A14, light);
            case "gargoyle" -> {
                bracer(out, elbow, len, 3, .2, .08, STONE, 0x7A7A80, 0x6A6A70, light);
                fist(out, fist, .14, STONE, 0x8A8A90, light);
                claws(out, fist, 3, .12, .045, .08, .2, STONE, 0x5A5A60, light);
            }
            case "hellhound" -> {
                armFur(out, elbow, len, 4, 1, 0x2A1A18, 0x40241A, light);
                claws(out, fist, 3, .2, .05, .09, .3, BONE, 0xFF9A3A, light);
            }
            case "shade" -> {
                for (int i = 0; i < 3; i++) {
                    ap(elbow, len, .2 + i * .3, 0, 0, AP);
                    POSE.origin(AP[0], AP[1], AP[2]).axes(AX, AY, AZ).scale(.13 - i * .02, .13 - i * .02, .16);
                    cel(out, BALL, HIDE, 0x1E1E2C, light, .75f);
                }
                claws(out, fist, 4, .3, .025, .055, .2, HIDE, 0x3A3A50, light);
            }
            case "weretiger" -> {
                armFur(out, elbow, len, 4, 1.05, 0xE8A040, 0xD89030, light);
                for (int i = 0; i < 3; i++) {
                    ap(elbow, len, .2 + i * .25, 0, .17, AP);
                    POSE.origin(AP[0], AP[1], AP[2]).axes(AX, AY, AZ).scale(.24, .03, .04);
                    cel(out, SLAB, FUR, 0x2A1A10, light);
                }
                claws(out, fist, 3, .26, .065, .1, .3, BONE, 0xF4EEE0, light);
            }
            case "vulcan" -> {
                armFur(out, elbow, len, 4, 1.3, 0xF4EEE0, 0xD8D0C0, light);
                fist(out, fist, .15, SKIN, 0x8A8078, light);
            }
            case "forest_vulcan" -> {
                bracer(out, elbow, len, 3, .18, .06, STONE, 0x6A4A2A, 0x5A3A20, light);
                armFur(out, elbow, len, 2, 1.1, 0x6A9A4A, 0x4A7A3A, light);
                fist(out, fist, .14, STONE, 0x7A5A3A, light);
                ap(elbow, len, .5, .1, .14, AP);
                POSE.origin(AP[0], AP[1], AP[2]).aim(AY[0] - AZ[0] * .4, AY[1] - AZ[1] * .4, AY[2] - AZ[2] * .4)
                        .scale(.12, .02, .2);
                cel(out, LEAF, FUR, 0x8ABA5A, light);
            }
            case "wyvern" -> {
                bracer(out, elbow, len, 4, .15, .04, SCALE, 0x4A8A6A, 0x2E5A44, light);
                claws(out, fist, 3, .22, .05, .08, .4, BONE, 0xD8D0B0, light);
            }
            case "boar" -> {
                armFur(out, elbow, len, 3, .95, 0x8A5A3A, 0x6A4028, light);
                fist(out, fist, .12, PLATE, 0x3A2A20, light);
            }
            case "wolf" -> {
                armFur(out, elbow, len, 4, 1, 0x9A9AA8, 0xC8C8D0, light);
                claws(out, fist, 3, .2, .05, .08, .35, BONE, 0xF0ECE0, light);
            }
            case "gorilla" -> {
                armFur(out, elbow, len, 4, 1.25, 0x2A2A2A, 0x3A3A3A, light);
                fist(out, fist, .17, SKIN, 0x3A3434, light);
                for (int i = -1; i <= 1; i++) {
                    for (int k = 0; k < 3; k++) AQ[k] = fist[k] + AZ[k] * .17 + AX[k] * i * .08 + AY[k] * .03;
                    ball(out, AQ, .05, .05, .05, SKIN, 0x4A4444, light, 1f);
                }
            }
            case "rhino" -> {
                bracer(out, elbow, len, 3, .2, .07, PLATE, 0x8A8A90, 0x6A6A70, light);
                fist(out, fist, .13, PLATE, 0x7A7A80, light);
            }
            case "griffin" -> {
                armFeathers(out, elbow, len, 0xE8C060, 0xF8F2E6, light);
                claws(out, fist, 3, .22, .05, .07, .4, BONE, 0xF0B030, light);
            }
            case "fox" -> {
                armFur(out, elbow, len, 3, .9, 0xE8804A, 0xD87038, light);
                fist(out, fist, .1, FUR, 0x2A1A18, light);
                claws(out, fist, 3, .14, .035, .06, .3, BONE, 0xF0ECE0, light);
            }
            case "owl" -> {
                armFeathers(out, elbow, len, 0xA88A6A, 0xF0E6D0, light);
                claws(out, fist, 3, .2, .045, .07, .45, HIDE, 0x3A2A20, light);
            }
            case "dolphin" -> {
                bracer(out, elbow, len, 2, .14, .04, SKIN, 0x6AB0E0, 0x4A90C0, light);
                // A swept fin off the back of the forearm and a paddle hand.
                ap(elbow, len, .45, 0, .1, AP);
                POSE.origin(AP[0], AP[1], AP[2]).aim(AY[0] - AZ[0] * .7, AY[1] - AZ[1] * .7, AY[2] - AZ[2] * .7)
                        .scale(.12, .025, .24);
                cel(out, SPIKE, SKIN, 0x4A90C0, light);
                for (int k = 0; k < 3; k++) AQ[k] = fist[k] + AZ[k] * .08;
                POSE.origin(AQ[0], AQ[1], AQ[2]).axes(AX, AY, AZ).scale(.16, .035, .2);
                cel(out, BALL, SKIN, 0x6AB0E0, light);
            }
            case "squirrel" -> {
                armFur(out, elbow, len, 3, .85, 0xB07A4A, 0xF0D0B0, light);
                claws(out, fist, 4, .1, .025, .05, .4, BONE, 0x3A2A20, light);
            }
            case "frog" -> {
                // A webbed hand: a broad flat web with sticky round finger pads.
                for (int k = 0; k < 3; k++) AQ[k] = fist[k] + AZ[k] * .09;
                POSE.origin(AQ[0], AQ[1], AQ[2]).axes(AX, AY, AZ).scale(.2, .025, .18);
                cel(out, SLAB, SKIN, 0x8AC86A, light);
                for (int i = -1; i <= 1; i++) {
                    for (int k = 0; k < 3; k++) AQ[k] = fist[k] + AZ[k] * .2 + AX[k] * i * .09;
                    ball(out, AQ, .04, .03, .04, SKIN, 0xF0D040, light, 1f);
                }
                for (int i = 0; i < 3; i++) {
                    ap(elbow, len, .2 + i * .28, (i - 1) * .05, .12, AP);
                    ball(out, AP, .035, .02, .035, SKIN, 0x2A5A2A, light, 1f);
                }
            }
            case "bat" -> {
                // A small wing flap off the forearm and a hooked thumb claw.
                ap(elbow, len, .05, 0, .02, AP);
                ap(elbow, len, .85, 0, .05, AQ);
                for (int k = 0; k < 3; k++) H2[k] = elbow[k] + AZ[k] * len * .3 - AY[k] * .3 - AX[k] * .05;
                membrane(out, AP, AQ, H2, MEMBRANE, 0x5A4A6A, 0x2A2030, .9f, light);
                claws(out, fist, 1, .16, .04, 0, .7, BONE, 0xE8E0D0, light);
                claws(out, fist, 3, .1, .03, .07, .3, HIDE, 0x2A2030, light);
            }
            case "turtle" -> {
                bracer(out, elbow, len, 2, .2, .06, PLATE, 0x4A8A5A, 0x3A6A48, light);
                for (int i = 0; i < 2; i++) {
                    ap(elbow, len, .25 + i * .45, 0, .17, AP);
                    POSE.origin(AP[0], AP[1], AP[2]).axes(AX, AZ, AY).scale(.07, .07, .03);
                    cel(out, HEX, PLATE, 0xC8C080, light);
                }
                claws(out, fist, 3, .1, .04, .07, .3, BONE, 0xD8D0B0, light);
            }
            // ---- Step 3.10 forearms ----
            case "goblin" -> {
                bracer(out, elbow, len, 2, .13, .04, SKIN, 0x6A9A4A, 0x4A7A3A, light);
                claws(out, fist, 3, .14, .035, .06, .35, BONE, 0xD8D0B0, light);
            }
            case "gremlin" -> {
                bracer(out, elbow, len, 2, .12, .04, IRON, 0x5878A8, 0x70E8FF, light);
                claws(out, fist, 3, .13, .03, .06, .35, IRON, 0x70E8FF, light);
            }
            case "wisp" -> {
                for (int i = 0; i < 3; i++) {
                    ap(elbow, len, .2 + i * .3, 0, 0, AP);
                    POSE.origin(AP[0], AP[1], AP[2]).axes(AX, AY, AZ).scale(.11, .11, .14);
                    cel(out, BALL, WATER, 0x88C8E8, light, .7f);
                }
                claws(out, fist, 3, .16, .03, .06, .25, WATER, 0xD0F4FF, light);
            }
            case "ghoul" -> {
                bracer(out, elbow, len, 3, .13, .04, BONE, 0x788878, 0x586858, light);
                claws(out, fist, 3, .22, .035, .07, .4, BONE, 0xD8E0D0, light);
            }
            case "kobold" -> {
                bracer(out, elbow, len, 3, .15, .05, PLATE, 0xB06A4A, 0x8A4A30, light);
                fist(out, fist, .12, PLATE, 0x8A4A30, light);
                claws(out, fist, 3, .14, .04, .07, .35, BONE, 0xE0C8A0, light);
            }
            case "banshee" -> {
                bracer(out, elbow, len, 3, .12, .035, CLOTH, 0xA8B8E0, 0xD8E4FF, light);
                claws(out, fist, 4, .24, .025, .05, .2, CLOTH, 0xD8E4FF, light);
            }
            case "mephit" -> {
                bracer(out, elbow, len, 3, .13, .04, HIDE, 0x5A2A20, 0xD85830, light);
                claws(out, fist, 3, .16, .035, .065, .35, BONE, 0xFF9040, light);
            }
            case "sprite" -> {
                bracer(out, elbow, len, 2, .12, .035, HIDE, 0x7A4898, 0x4A2A60, light);
                claws(out, fist, 3, .18, .028, .06, .35, HIDE, 0xC890E8, light);
            }
            case "badger" -> {
                armFur(out, elbow, len, 3, .95, 0x6A625A, 0xF0ECE4, light);
                claws(out, fist, 4, .22, .045, .07, .3, BONE, 0xE8E0D0, light);
            }
            case "hyena" -> {
                armFur(out, elbow, len, 3, .95, 0xA88A58, 0x3A2E24, light);
                claws(out, fist, 3, .16, .04, .07, .35, BONE, 0xE8E0D0, light);
            }
            case "goat" -> {
                armFur(out, elbow, len, 3, .95, 0xC8C0B4, 0xEAE2D6, light);
                fist(out, fist, .11, PLATE, 0x3A322A, light);
            }
            case "jackal" -> {
                armFur(out, elbow, len, 3, .9, 0xC89858, 0xE8C890, light);
                claws(out, fist, 3, .16, .04, .065, .35, BONE, 0xF0ECE0, light);
            }
            case "sand_beast" -> {
                bracer(out, elbow, len, 3, .18, .06, STONE, 0xD8B878, 0xB09058, light);
                fist(out, fist, .14, STONE, 0xC8A868, light);
            }
            case "lynx" -> {
                armFur(out, elbow, len, 4, 1.0, 0xC8B098, 0xF4EEE4, light);
                claws(out, fist, 3, .19, .045, .08, .35, BONE, 0xF8F4EC, light);
            }
            case "bison" -> {
                armFur(out, elbow, len, 4, 1.2, 0x5A4230, 0x3A281A, light);
                fist(out, fist, .15, PLATE, 0x2A2018, light);
            }
            case "croc" -> {
                bracer(out, elbow, len, 4, .16, .05, SCALE, 0x4A7A48, 0x3A6238, light);
                claws(out, fist, 3, .18, .045, .08, .35, BONE, 0xE0D8B8, light);
            }
            case "fish" -> {
                bracer(out, elbow, len, 2, .13, .04, SKIN, 0x58B0E0, 0x88D0F8, light);
                ap(elbow, len, .45, 0, .1, AP);
                POSE.origin(AP[0], AP[1], AP[2]).aim(AY[0] - AZ[0] * .7, AY[1] - AZ[1] * .7, AY[2] - AZ[2] * .7)
                        .scale(.1, .02, .2);
                cel(out, SPIKE, SKIN, 0x88D0F8, light);
            }
            case "pig" -> {
                bracer(out, elbow, len, 2, .14, .04, SKIN, 0xE8A8A8, 0xD88888, light);
                fist(out, fist, .11, PLATE, 0x4A3A3A, light);
            }
            case "crab" -> {
                bracer(out, elbow, len, 2, .18, .06, PLATE, 0xD85840, 0xB83828, light);
                for (int side = -1; side <= 1; side += 2) {
                    for (int k = 0; k < 3; k++) AQ[k] = fist[k] + AZ[k] * .12 + AX[k] * side * .06;
                    POSE.origin(AQ[0], AQ[1], AQ[2]).aim(AZ[0] - AX[0] * side * .3, AZ[1], AZ[2] - AX[2] * side * .3)
                            .scale(.08, .06, .22);
                    cel(out, SPIKE, PLATE, 0xE86848, light);
                }
            }
            case "duck" -> {
                armFeathers(out, elbow, len, 0xE8D860, 0xF8F0A0, light);
                for (int k = 0; k < 3; k++) AQ[k] = fist[k] + AZ[k] * .08;
                POSE.origin(AQ[0], AQ[1], AQ[2]).axes(AX, AY, AZ).scale(.15, .025, .15);
                cel(out, SLAB, BONE, 0xF0A030, light);
            }
            case "snake" -> {
                bracer(out, elbow, len, 4, .13, .04, SCALE, 0x589858, 0x3A703A, light);
                claws(out, fist, 2, .18, .035, .06, .4, BONE, 0xF8F4EC, light);
            }
            case "hawk" -> {
                armFeathers(out, elbow, len, 0x8A6A4A, 0xE8D8B8, light);
                claws(out, fist, 3, .19, .045, .07, .45, BONE, 0x3A2A20, light);
            }
            case "otter" -> {
                armFur(out, elbow, len, 3, .85, 0x8A6848, 0xD8C0A0, light);
                claws(out, fist, 3, .12, .03, .06, .3, BONE, 0x3A2A20, light);
            }
            case "deer" -> {
                armFur(out, elbow, len, 3, .85, 0xB08050, 0xE8D0B0, light);
                fist(out, fist, .1, PLATE, 0x3A281A, light);
            }
            default -> MoveShapes.demonHand(out, elbow, fist, up, age, light);
        }
    }

    // ================================================================================================
    // Bodies
    // ================================================================================================

    private static void sitri(FxTarget out, Frame fr, double age, boolean flying, int light) {
        // Great crimson wings, each bone tip burning.
        batWings(out, fr, age, flying, 1.5, 1, HIDE, 0x5A1410, HIDE, 0xC8402A, 0x6A1410, .86f, light);
        for (int s = 0; s < 2; s++)
            for (int b = 0; b < 3; b++)
                flameAt(out, WT[s][b], 0, 1, -.2, .26 + .05 * Math.sin(age * .5 + b + s * 3), b % 2 == 0 ? 0xFFB040
                        : 0xE0502A, 0xFFD080, .95f, light);
        // Spiked shoulder plates and a chest plate with a burning V.
        for (int side = -1; side <= 1; side += 2) {
            plate(out, fr, side * .31, 1.42, 0, side * .5, 1, 0, .26, .28, .07, HIDE, 0x8A1E10, light);
            for (int s = 0; s < 3; s++)
                part(out, fr, SPIKE, side * (.27 + s * .06), 1.5, -.06 + s * .06, side * (.5 + s * .2), 1, -.1, .05,
                        .05, .22 - s * .03, BONE, 0x3A0A08, light);
            partGlow(out, fr, SLAB, side * .08, 1.22, .17, side * .5, .9, .4, .04, .2, .02, 0xFFA040,
                    (float) (.7 + .25 * Math.sin(age * .2)));
        }
        plate(out, fr, 0, 1.15, .15, 0, 0, 1, .36, .3, .04, HIDE, 0x5A1410, light);
        // Flames from the shoulders and the small of the back, and a few pixel flames.
        flameRing(out, fr, age, 8, .3, .9, .8, .9, 0xFF8A2A, 0xE0502A, 0xFFC060, light);
        puffs(out, fr, age, "fire", 0, 4, .35, 1.2, 1.3, .22);
        tail(out, fr, age, 5, .95, -.18, .6, .55, .35, .065, .02, .18, HIDE, 0x8A1E10, 0x5A1410, light);
        flameAt(out, TIP, TDIR[0], TDIR[1] + .6, TDIR[2], .3, 0xFFB040, 0xFFD080, .95f, light);
    }

    private static void halphas(FxTarget out, Frame fr, double age, boolean flying, int light) {
        // Black raven wings with a violet sheen, a feather mantle and long tail plumes.
        featherWings(out, fr, age, flying, 1.55, 0x2A2238, 0x5A3A8A, 0x1A1420, light);
        for (int layer = 0; layer < 2; layer++)
            for (int i = 0; i < 10; i++) {
                double a = (i + .5 * layer) / 10 * TAU, sx = Math.sin(a), sz = Math.cos(a);
                part(out, fr, SLAB, sx * (.22 + layer * .04), 1.42 - layer * .14, sz * (.13 + layer * .03), sx * .45,
                        -1, sz * .45, .1, .026, .32 + layer * .06, FEATHER, layer == 0 ? 0x3A2A5A : 0x1A1420, light);
            }
        for (int i = 0; i < 7; i++) {
            double s = (i - 3) / 3.0, sway = .08 * Math.sin(age * .18 + i);
            fr.at(s * .07, .86, -.14, A);
            fr.dir(s * .4 + sway, -.6, -1, B);
            norm(B);
            double len = .95 - .22 * Math.abs(s);
            POSE.origin(A[0] + B[0] * len / 2, A[1] + B[1] * len / 2, A[2] + B[2] * len / 2).aim(B[0], B[1], B[2])
                    .scale(.12, .026, len);
            cel(out, SLAB, FEATHER, Math.abs(s) > .6 ? 0x5A3A8A : 0x2A2238, light);
        }
        // A violet rune on the chest and dark pixel flames.
        plate(out, fr, 0, 1.15, .15, 0, 0, 1, .32, .28, .04, HIDE, 0x1A1420, light);
        fr.at(0, 1.18, .18, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(Math.PI / 4).scale(.08, .08, .02);
        glow(out, SLAB, (float) (.6 + .3 * Math.sin(age * .2)), 0xC890FF);
        puffs(out, fr, age, "dark", 0, 3, .35, 1.1, 1.2, .2);
    }

    private static void alegria(FxTarget out, Frame fr, double age, boolean flying, int light) {
        // A pointed jester's ruff, pink and white, with a gold bell on every other point.
        for (int i = 0; i < 12; i++) {
            double a = (i + .5) / 12 * TAU, sx = Math.sin(a), sz = Math.cos(a);
            part(out, fr, SPIKE, sx * .2, 1.47, sz * .13, sx, -.25, sz * .8, .1, .04, .24, CLOTH,
                    i % 2 == 0 ? 0xE870B0 : 0xF8F0F8, light);
            if (i % 2 == 0) {
                fr.at(sx * .43, 1.4, sz * .3, A);
                ball(out, A, .035, .035, .035, IRON, 0xF0C040, light, 1f);
            }
        }
        // Harlequin diamonds down the chest.
        for (int i = 0; i < 3; i++) {
            fr.at(0, 1.3 - i * .17, .15, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(Math.PI / 4).scale(.11, .11, .03);
            cel(out, SLAB, CLOTH, i == 1 ? 0x2A1030 : 0xE870B0, light);
        }
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .16, 1.13, .14, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(Math.PI / 4).scale(.07, .07, .025);
            cel(out, SLAB, CLOTH, 0xF8F0F8, light);
        }
        // Small pink wings, ribbons streaming from the waist and a heart-tipped tail.
        batWings(out, fr, age, flying, .85, 1.3, HIDE, 0x6A2A8A, CLOTH, 0xF0A0D0, 0xB04A8A, .82f, light);
        for (int i = 0; i < 5; i++) {
            double x = (i - 2) * .1, sw = .12 * Math.sin(age * .2 + i * 1.3);
            fr.at(x, .78, -.15, A);
            fr.at(x * 1.6 + sw, .4, -.38 - Math.abs(sw), B);
            fr.at(x * 2 - sw, .08, -.5, C);
            int lit = switch (i % 3) { case 0 -> 0xE870B0; case 1 -> 0xF0C040; default -> 0x7AD0F0; };
            rod(out, A, B, .035, .03, CLOTH, lit, light, 1f);
            rod(out, B, C, .03, .008, CLOTH, lit, light, 1f);
        }
        tail(out, fr, age, 5, .9, -.18, .55, .5, .4, .04, .015, .22, HIDE, 0x6A2A8A, 0x8A3AAA, light);
        tipSpade(out, .12, CLOTH, 0xFF70C0, light);
        // Confetti sparkles drifting round her.
        for (int i = 0; i < 6; i++) {
            double t = (age * .02 + i / 6.0) % 1, a = i * 2.1 + age * .04;
            fr.at(Math.sin(a) * .55, .4 + t * 1.6, Math.cos(a) * .4, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(age * .1 + i).scale(.035, .035, .01);
            glow(out, SLAB, (float) Math.sin(Math.PI * t) * .9f, i % 2 == 0 ? 0xFF90D0 : 0xFFE070);
        }
    }

    private static void gorgon(FxTarget out, Frame fr, double age, int light) {
        // Scale plates over the shoulders and chest.
        for (int side = -1; side <= 1; side += 2) {
            for (int s = 0; s < 3; s++)
                plate(out, fr, side * (.24 + s * .05), 1.46 - s * .07, 0, side * (.4 + s * .3), 1, 0, .16, .16, .04,
                        SCALE, s % 2 == 0 ? 0x6A8A4A : 0x4E6A34, light);
        }
        for (int row = 0; row < 3; row++)
            for (int col = -1; col <= 1; col++)
                plate(out, fr, col * .11 + (row % 2) * .05, 1.3 - row * .14, .15, 0, -.2, 1, .1, .1, .03, SCALE,
                        (row + col) % 2 == 0 ? 0x8AAA4A : 0x6A8A4A, light);
        // A serpent's tail: thick from the waist, sweeping down to the ground and curling round behind.
        double[] prev = fr.at(0, .82, -.12, TAIL[0]);
        for (int i = 1; i <= 10; i++) {
            double t = i / 10.0, sw = Math.sin(age * .12 + t * 4) * .25 * t;
            double y = Math.max(.08, .82 - 1.6 * t), z = -.12 - .9 * Math.sin(t * 2.2), x = sw + .5 * t * t;
            double[] p = fr.at(x, y, z, TAIL[i % 2]);
            rod(out, prev, p, .15 - .011 * (i - 1), .15 - .011 * i, SCALE, i % 2 == 0 ? 0x6A8A4A : 0xB8B060, light, 1f);
            prev = p;
        }
        // Green venom wisps.
        puffs(out, fr, age, "poison", 0, 3, .4, .3, 1.3, .18);
    }

    private static void imp(FxTarget out, Frame fr, double age, boolean flying, int light) {
        // Tiny fast-beating wings, a whip tail with an arrowhead and a pitchfork slung across the back.
        batWings(out, fr, age, flying, .58, 2.2, HIDE, 0x5A1A14, HIDE, 0xC04A3A, 0x7A1A14, .9f, light);
        tail(out, fr, age, 6, .9, -.16, .7, .45, .55, .03, .012, .3, HIDE, 0xC04A3A, 0x9A3A2A, light);
        tipSpike(out, .14, .09, HIDE, 0x7A1A14, light);
        fr.at(.32, .55, -.24, A);
        fr.at(-.36, 1.75, -.24, B);
        rod(out, A, B, .025, .025, IRON, 0x3A2A20, light, 1f);
        for (int i = -1; i <= 1; i++) {
            fr.at(-.36 - i * .07 + .05, 1.75 + i * .07 + .05, -.24, C);
            fr.at(-.46 - i * .07, 1.93 + i * .07, -.24, D);
            rod(out, C, D, .02, .006, IRON, 0xB8B8C8, light, 1f);
        }
        // Little sparks hopping off the shoulders.
        for (int i = 0; i < 4; i++) {
            double t = (age * .06 + i * .25) % 1;
            fr.at((i % 2 == 0 ? .3 : -.3) + .1 * Math.sin(i * 2 + age * .1), 1.5 + t * .5, -.05, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(age * .3).scale(.03, .03, .01);
            glow(out, SLAB, (float) Math.sin(Math.PI * t), 0xFFC040);
        }
    }

    private static void gargoyle(FxTarget out, Frame fr, double age, boolean flying, int light) {
        // Stiff stone wings that barely move, heavy stone plates with glowing cracks, a stone tail.
        batWings(out, fr, age, flying, 1.15, .35, STONE, 0x5A5A60, STONE, 0x8A8A90, 0x5A5A60, 1f, light);
        for (int side = -1; side <= 1; side += 2) {
            plate(out, fr, side * .32, 1.44, 0, side * .35, 1, 0, .3, .32, .1, STONE, 0x7A7A80, light);
            plate(out, fr, side * .38, 1.32, 0, side, .1, 0, .22, .24, .08, STONE, 0x6A6A70, light);
        }
        plate(out, fr, 0, 1.18, .15, 0, 0, 1, .4, .36, .06, STONE, 0x8A8A90, light);
        plate(out, fr, 0, .95, .14, 0, -.1, 1, .32, .14, .05, STONE, 0x7A7A80, light);
        float pulse = (float) (.55 + .3 * Math.sin(age * .15));
        partGlow(out, fr, SLAB, -.05, 1.2, .19, .3, 1, .2, .02, .26, .02, 0xFF9A3A, pulse);
        partGlow(out, fr, SLAB, .06, 1.12, .19, -.6, 1, .2, .02, .16, .02, 0xFF9A3A, pulse);
        partGlow(out, fr, SLAB, .32, 1.42, .1, .2, 1, .3, .02, .14, .02, 0xFF9A3A, pulse);
        tail(out, fr, age, 4, .9, -.16, .55, .7, .3, .07, .03, .05, STONE, 0x7A7A80, 0x6A6A70, light);
        tipSpike(out, .16, .1, STONE, 0x5A5A60, light);
    }

    private static void hellhound(FxTarget out, Frame fr, double age, int light) {
        // A black fur mantle, a spiked iron collar and a mane of flames down the spine.
        mantle(out, fr, age, 3, 1, .95, 0x2A1A18, 0x40241A, light);
        for (int i = 0; i < 10; i++) {
            double a = (i + .5) / 10 * TAU, sx = Math.sin(a), sz = Math.cos(a);
            part(out, fr, SPIKE, sx * .24, 1.5, sz * .17, sx, .1, sz, .05, .05, .1, IRON, 0xB8B8C8, light);
        }
        for (int i = 0; i < 5; i++) {
            fr.at(0, 1.45 - i * .15, -.24, A);
            flameAt(out, A, 0, .7, -1, .28 + .07 * Math.sin(age * .5 + i * 1.3), i % 2 == 0 ? 0xFF8A2A : 0xFFC050,
                    0xFFB060, .95f, light);
        }
        // A tail of fire.
        tail(out, fr, age, 4, .9, -.16, .45, .1, .45, .06, .03, .2, FUR, 0x2A1A18, 0x40241A, light);
        for (int i = 0; i < 3; i++)
            flameAt(out, TIP, TDIR[0] + (i - 1) * .3, TDIR[1] + .5, TDIR[2], .22 + .05 * Math.sin(age * .5 + i),
                    i == 1 ? 0xFFC050 : 0xFF6A2A, 0xFFB060, .95f, light);
        puffs(out, fr, age, "fire", 0, 3, .3, .2, 1, .18);
    }

    private static void shade(FxTarget out, Frame fr, double age, int light) {
        // A tattered cloak of shadow hanging from the shoulders to the ground, wisps for feet, dark mist rising.
        for (int i = 0; i < 12; i++) {
            double a = (i + .5) / 12 * TAU, sx = Math.sin(a), sz = Math.cos(a);
            double sw = .06 * Math.sin(age * .18 + i * 1.7), len = 1.2 + .15 * Math.sin(i * 2.3);
            fr.at(sx * .27, 1.5, sz * .18, A);
            fr.at(sx * (.42 + sw), 1.5 - len, sz * .3 - .06 + sw, B);
            for (int k = 0; k < 3; k++) SD[k] = B[k] - A[k];
            double l = norm(SD);
            POSE.origin((A[0] + B[0]) / 2, (A[1] + B[1]) / 2, (A[2] + B[2]) / 2).aim(SD[0], SD[1], SD[2])
                    .scale(.18, .02, l);
            if (sz > .5) continue; // open at the front
            cel(out, SLAB, HIDE, i % 2 == 0 ? 0x1E1E2C : 0x2A2A3A, light, .82f);
        }
        wisps(out, fr, age, 5, .3, .2, .5, 0x1E1E2C, .7f, light);
        puffs(out, fr, age, "dark", 0, 5, .35, .1, 1.6, .22);
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .2, 1.48, .02, A);
            ball(out, A, .17, .12, .16, HIDE, 0x2A2A3A, light, .85f);
        }
    }

    private static void weretiger(FxTarget out, Frame fr, double age, int light) {
        // An orange mantle striped in black, a white chest ruff and a long striped tail.
        mantle(out, fr, age, 3, 1.05, 1.05, 0xE8A040, 0xD89030, light);
        for (int i = 0; i < 4; i++)
            for (int side = -1; side <= 1; side += 2)
                part(out, fr, SPIKE, side * .1, 1.5 - i * .17, -.24 - i * .02, side, -.3, -.4, .06, .03, .22, FUR,
                        0x2A1A10, light);
        collar(out, fr, 1.42, 1.1, 0xF4EEE0, 0xE8E0D0, light);
        tail(out, fr, age, 8, .9, -.16, .95, .6, .55, .07, .04, .25, FUR, 0x2A1A10, 0xE8A040, light);
        tipSpike(out, .12, .09, FUR, 0x2A1A10, light);
        // Gold pixel embers: the King of Beasts.
        puffs(out, fr, age, "gold", 0, 3, .38, .4, 1.3, .16);
    }

    private static void vulcan(FxTarget out, Frame fr, double age, int light, boolean forest) {
        int fur = forest ? 0x4A7A3A : 0xF4EEE0, alt = forest ? 0x6A9A4A : 0xD8D0C0;
        // A great shaggy mantle and hunched shoulder humps.
        mantle(out, fr, age, 4, 1.15, 1.25, fur, alt, light);
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .34, 1.5, -.04, A);
            ball(out, A, .2, .17, .2, FUR, fur, light, 1f);
        }
        // A bare chest.
        for (int side = -1; side <= 1; side += 2)
            plate(out, fr, side * .1, 1.2, .14, side * .2, 0, 1, .18, .2, .05, SKIN, forest ? 0x6A5A40 : 0x8A8078, light);
        if (!forest) {
            // Shaggy fur down the back and a few strands swinging.
            for (int i = 0; i < 6; i++) {
                double sw = .05 * Math.sin(age * .2 + i);
                tuft(out, fr, (i - 2.5) * .09 + sw, .95, -.2, 0, -1, -.3, .16, .14, .3, i % 2 == 0 ? fur : alt, light);
            }
            return;
        }
        // Forest: bark plates on the shoulders, vines round the body, leaves and flowers growing out of it.
        for (int side = -1; side <= 1; side += 2)
            plate(out, fr, side * .36, 1.56, 0, side * .4, 1, 0, .24, .2, .06, STONE, 0x6A4A2A, light);
        double[] prev = fr.at(.25, .7, 0, TAIL[0]);
        for (int i = 1; i <= 16; i++) {
            double a = i * .55, y = .7 + i * .055;
            double[] p = fr.at(Math.cos(a) * .27, y, Math.sin(a) * .2, TAIL[i % 2]);
            rod(out, prev, p, .025, .025, FUR, 0x3A6A2A, light, 1f);
            if (i % 3 == 0) {
                POSE.origin(p[0], p[1], p[2]).aim(Math.cos(a), .4, Math.sin(a)).scale(.08, .015, .12);
                cel(out, LEAF, FUR, 0x8ABA5A, light);
            }
            prev = p;
        }
        for (int i = 0; i < 4; i++) {
            fr.at((i - 1.5) * .18, 1.62, -.08 + (i % 2) * .1, A);
            ball(out, A, .04, .04, .04, CLOTH, i % 2 == 0 ? 0xF0A0C0 : 0xF8E070, light, 1f);
        }
        for (int i = 0; i < 6; i++) {
            double t = (age * .01 + i / 6.0) % 1;
            fr.at(Math.sin(i * 2.4) * .45, 1.6 - t * 1.5, Math.cos(i * 2.4) * .35, A);
            POSE.origin(A[0], A[1], A[2]).aim(Math.sin(age * .1 + i), .3, Math.cos(age * .1 + i)).scale(.05, .01, .08);
            cel(out, LEAF, FUR, 0x8ABA5A, light, (float) Math.sin(Math.PI * t));
        }
    }

    private static void wyvern(FxTarget out, Frame fr, double age, boolean flying, int light) {
        // Green membrane wings, a ridge of spines from neck to tail, a pale scaled belly and a barbed tail.
        batWings(out, fr, age, flying, 1.45, 1, SCALE, 0x2E5A44, MEMBRANE, 0x6AAA7A, 0x2E5A44, .88f, light);
        spines(out, fr, 6, 1.55, .85, -.2, .2, .07, SCALE, 0x2E5A44, 0x4A8A6A, light);
        for (int i = 0; i < 4; i++)
            plate(out, fr, 0, 1.33 - i * .15, .15, 0, -.15, 1, .26 - i * .02, .12, .04, SCALE, i % 2 == 0 ? 0xC8D8A0
                    : 0xB0C890, light);
        for (int side = -1; side <= 1; side += 2)
            plate(out, fr, side * .31, 1.44, 0, side * .5, 1, 0, .22, .22, .05, SCALE, 0x4A8A6A, light);
        tail(out, fr, age, 8, .9, -.16, 1.1, .7, .55, .09, .03, .3, SCALE, 0x4A8A6A, 0x2E5A44, light);
        tipSpike(out, .2, .13, BONE, 0xD8D0B0, light);
        POSE.origin(TIP[0], TIP[1], TIP[2]).aim(0, 0, 1).scale(.06);
        glow(out, BALL, (float) (.6 + .3 * Math.sin(age * .3)), 0xA0FF60);
        puffs(out, fr, age, "poison", 0, 2, .3, 1.3, .6, .15);
    }

    private static void boar(FxTarget out, Frame fr, double age, int light) {
        // A short brown mantle, thick hide on the shoulders, a ridge of dark bristles and a curly tail.
        mantle(out, fr, age, 2, 1, .95, 0x8A5A3A, 0x6A4028, light);
        for (int side = -1; side <= 1; side += 2)
            plate(out, fr, side * .33, 1.42, 0, side * .4, 1, 0, .28, .26, .08, PLATE, 0x6A4A30, light);
        spines(out, fr, 8, 1.62, .9, -.2, .2, .05, FUR, 0x2A1A10, 0x3A2A1A, light);
        double[] prev = fr.at(0, .85, -.18, TAIL[0]);
        for (int i = 1; i <= 7; i++) {
            double a = i * .9 + Math.sin(age * .3) * .3;
            double[] p = fr.at(Math.sin(a) * .06, .85 + Math.cos(a) * .06 - .01 * i, -.2 - .02 * i, TAIL[i % 2]);
            rod(out, prev, p, .028, .02, SKIN, 0xD89080, light, 1f);
            prev = p;
        }
        // Mud splats on the hide.
        for (int i = 0; i < 4; i++) {
            fr.at((i - 1.5) * .15, .9 + (i % 2) * .25, .15, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(i).scale(.06, .045, .02);
            cel(out, BALL, SKIN, 0x5A3A20, light);
        }
    }

    private static void wolf(FxTarget out, Frame fr, double age, int light) {
        // A thick grey neck ruff, a mantle, a bushy drooping tail and a pale crescent on the chest.
        mantle(out, fr, age, 2, 1, 1, 0x9A9AA8, 0x7A7A88, light);
        for (int i = 0; i < 10; i++) {
            double a = (i + .5) / 10 * TAU, sx = Math.sin(a), sz = Math.cos(a);
            tuft(out, fr, sx * .26, 1.5, sz * .18, sx, -.6, sz, .22, .2, .3, i % 2 == 0 ? 0xC8C8D0 : 0xE8E8F0, light);
        }
        bushy(out, fr, age, 0, .85, .75, .15, .55, .13, 7, 0x9A9AA8, 0xF0F0F4, light);
        fr.at(0, 1.18, .17, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.07, .07, .02);
        glow(out, BALL, .75f, 0xE0F0FF);
        fr.at(.03, 1.2, .18, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.06, .065, .025);
        cel(out, BALL, FUR, 0x7A7A88, light);
    }

    private static void gorilla(FxTarget out, Frame fr, double age, int light) {
        // Huge black shoulders, a silver back, bare chest plates.
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .36, 1.48, -.02, A);
            ball(out, A, .24, .2, .22, FUR, 0x2A2A2A, light, 1f);
            fr.at(side * .2, 1.62, -.06, A);
            ball(out, A, .16, .12, .15, FUR, 0x3A3A3A, light, 1f);
        }
        for (int row = 0; row < 4; row++)
            for (int col = -1; col <= 1; col++)
                tuft(out, fr, col * .15 + (row % 2) * .06, 1.45 - row * .17, -.2, col * .4, -1, -.5, .26, .22, .3,
                        (row + col) % 2 == 0 ? 0xC8C8D0 : 0xA8A8B0, light);
        for (int side = -1; side <= 1; side += 2)
            plate(out, fr, side * .11, 1.22, .15, side * .25, 0, 1, .2, .18, .05, SKIN, 0x3A3434, light);
        collar(out, fr, 1.45, 1.15, 0x2A2A2A, 0x3A3A3A, light);
    }

    private static void rhino(FxTarget out, Frame fr, double age, int light) {
        // Overlapping armour plates of thick hide: shoulders, chest, back, and a small tufted tail.
        for (int side = -1; side <= 1; side += 2)
            for (int s = 0; s < 3; s++)
                plate(out, fr, side * (.3 + s * .04), 1.48 - s * .1, -.02, side * (.35 + s * .3), 1, 0, .28 - s * .03,
                        .26, .08, PLATE, s % 2 == 0 ? 0x8A8A90 : 0x6A6A70, light);
        for (int row = 0; row < 3; row++) {
            plate(out, fr, 0, 1.32 - row * .19, .15, 0, -.25, 1, .38 - row * .03, .2, .06, PLATE, row % 2 == 0
                    ? 0x7A7A80 : 0x9A9AA0, light);
            plate(out, fr, 0, 1.4 - row * .22, -.18, 0, -.25, -1, .42, .24, .07, PLATE, row % 2 == 0 ? 0x6A6A70
                    : 0x8A8A90, light);
        }
        tail(out, fr, age, 3, .9, -.2, .25, .3, .1, .03, .02, .12, PLATE, 0x6A6A70, 0x7A7A80, light);
        ball(out, TIP, .05, .07, .05, FUR, 0x3A3A3A, light, 1f);
    }

    private static void griffin(FxTarget out, Frame fr, double age, boolean flying, int light) {
        // Great golden eagle wings, a white feather mantle, a feathered chest and a lion's tufted tail.
        featherWings(out, fr, age, flying, 1.65, 0xE8C060, 0x8A5A2A, 0xC9A27A, light);
        for (int layer = 0; layer < 2; layer++)
            for (int i = 0; i < 12; i++) {
                double a = (i + .5 * layer) / 12 * TAU, sx = Math.sin(a), sz = Math.cos(a);
                part(out, fr, SLAB, sx * (.21 + layer * .04), 1.42 - layer * .14, sz * (.13 + layer * .03), sx * .45,
                        -1, sz * .45, .1, .026, .3 + layer * .06, FEATHER, layer == 0 ? 0xF8F2E6 : 0xE8C060, light);
            }
        tail(out, fr, age, 6, .88, -.16, .8, .55, .5, .045, .03, .25, FUR, 0xD8A860, 0xC89850, light);
        for (int i = 0; i < 3; i++) {
            fr.dir((i - 1) * .5, .3, -1, B);
            POSE.origin(TIP[0], TIP[1], TIP[2]).aim(B[0], B[1], B[2]).scale(.08, .07, .14);
            cel(out, TUFT, FUR, 0x6A4A2A, light);
        }
    }

    private static void fox(FxTarget out, Frame fr, double age, int light) {
        // Nine tails fanned out behind, a white chest ruff, and foxfire orbiting.
        for (int i = 0; i < 9; i++) {
            double th = (i - 4) / 4.0 * 1.25, sx = Math.sin(th), cy = Math.cos(th);
            for (int j = 0; j < 6; j++) {
                double t = (j + .5) / 6, sw = .05 * Math.sin(age * .15 + t * 3 + i);
                fr.at(sx * (.75 * t) + sw * cy, .85 + cy * .85 * t - .12 * t * (1 - t), -.2 - .4 * t + .15 * t * t, A);
                double r = .085 * (.6 + .7 * Math.sin(Math.PI * Math.min(1, t * 1.1)));
                ball(out, A, r, r, r, FUR, t > .78 ? 0xF8F2E6 : (i % 2 == 0 ? 0xE8804A : 0xD87038), light, 1f);
            }
        }
        collar(out, fr, 1.42, 1, 0xF8F2E6, 0xEEE4D4, light);
        for (int side = -1; side <= 1; side += 2)
            tuft(out, fr, side * .4, 1.52, 0, side, .35, 0, .28, .24, .24, 0xE8804A, light);
        for (int i = 0; i < 3; i++) {
            double a = age * .06 + i * TAU / 3;
            fr.at(Math.sin(a) * .65, 1.0 + .25 * Math.sin(age * .1 + i * 2), Math.cos(a) * .5, A);
            flameAt(out, A, 0, 1, 0, .2 + .04 * Math.sin(age * .5 + i), 0x70E0FF, 0xB0F4FF, .9f, light);
            POSE.origin(A[0], A[1] + .05, A[2]).aim(0, 0, 1).scale(.08);
            glow(out, BALL, .35f, 0x70E0FF);
        }
    }

    private static void owl(FxTarget out, Frame fr, double age, boolean flying, int light) {
        // Soft brown wings, a pale speckled chest and a short fan of tail feathers.
        featherWings(out, fr, age, flying, 1.45, 0xA88A6A, 0xF0E6D0, 0x6A5040, light);
        for (int layer = 0; layer < 3; layer++)
            for (int i = -2; i <= 2; i++) {
                double x = i * .08 + (layer % 2) * .04;
                part(out, fr, SLAB, x, 1.38 - layer * .16, .15, x, -1, .35, .1, .026, .22, FEATHER, 0xF4ECDC, light);
                fr.at(x, 1.3 - layer * .16, .17, A);
                ball(out, A, .022, .014, .014, FEATHER, 0x6A5040, light, 1f);
            }
        for (int i = 0; i < 5; i++) {
            double s = (i - 2) / 2.0;
            fr.at(s * .06, .86, -.14, A);
            fr.dir(s * .5, -.5, -1, B);
            norm(B);
            POSE.origin(A[0] + B[0] * .2, A[1] + B[1] * .2, A[2] + B[2] * .2).aim(B[0], B[1], B[2])
                    .scale(.12, .026, .4);
            cel(out, SLAB, FEATHER, i % 2 == 0 ? 0xA88A6A : 0xF0E6D0, light);
        }
    }

    private static void dolphin(FxTarget out, Frame fr, double age, int light) {
        // A tall dorsal fin, smooth blue back plates over a pale belly, a fluked tail and bubbles round the body.
        part(out, fr, SPIKE, 0, 1.3, -.18, 0, .8, -1, .32, .05, .45, SKIN, 0x4A90C0, light);
        for (int side = -1; side <= 1; side += 2)
            plate(out, fr, side * .3, 1.44, 0, side * .4, 1, 0, .24, .22, .05, SKIN, 0x6AB0E0, light);
        plate(out, fr, 0, 1.15, .15, 0, -.1, 1, .32, .4, .04, SKIN, 0xE8F4F8, light);
        tail(out, fr, age, 5, .9, -.16, .7, .45, .2, .09, .04, .12, SKIN, 0x6AB0E0, 0x4A90C0, light);
        for (int side = -1; side <= 1; side += 2) {
            fr.dir(side, -.1, -.6, B);
            POSE.origin(TIP[0], TIP[1], TIP[2]).aim(B[0], B[1], B[2]).scale(.16, .03, .3);
            cel(out, SPIKE, SKIN, 0x4A90C0, light);
        }
        for (int i = 0; i < 6; i++) {
            double t = (age * .02 + i / 6.0) % 1, a = i * 2.4 + age * .03;
            fr.at(Math.sin(a) * .5, .2 + t * 1.8, Math.cos(a) * .38, A);
            double r = .03 + .03 * MoveShapes.hash(i, 3);
            ball(out, A, r, r, r, WATER, 0xC8F0FF, light, (float) (.75 * Math.sin(Math.PI * t)));
        }
    }

    private static void squirrel(FxTarget out, Frame fr, double age, int light) {
        // A huge bushy tail curling up the back past the head, glide flaps at the sides and two acorns at the belt.
        for (int i = 0; i < 9; i++) {
            double t = (i + .5) / 9, sw = .04 * Math.sin(age * .18 + t * 3);
            double y = .8 + 1.35 * t, z = -.22 - .38 * Math.sin(Math.PI * t * .85) + .25 * t * t;
            fr.at(sw, y, z, A);
            double r = .12 * (.7 + .6 * Math.sin(Math.PI * Math.min(1, t * 1.1)));
            ball(out, A, r * 1.1, r, r, FUR, t > .8 ? 0xF0D0B0 : (i % 2 == 0 ? 0xB07A4A : 0xC08A5A), light, 1f);
        }
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .22, 1.42, 0, A);
            fr.at(side * .42, 1.2, -.02, B);
            fr.at(side * .2, .72, 0, C);
            fr.at(side * .36, .78, -.02, D);
            membrane(out, A, B, D, MEMBRANE, 0xB07A4A, 0x6A4A2A, .9f, light);
            membrane(out, A, D, C, MEMBRANE, 0xC08A5A, 0x6A4A2A, .9f, light);
        }
        collar(out, fr, 1.4, .8, 0xF0D0B0, 0xE8C8A0, light);
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .14, .7, .15, A);
            ball(out, A, .05, .06, .05, STONE, 0x8A5A2A, light, 1f);
            fr.at(side * .14, .76, .15, A);
            ball(out, A, .055, .025, .055, STONE, 0x5A3A1A, light, 1f);
        }
    }

    private static void frog(FxTarget out, Frame fr, double age, int light) {
        // Green skin with dark spots and two glowing poison glands, a pale belly and big webbed feet.
        for (int side = -1; side <= 1; side += 2)
            plate(out, fr, side * .3, 1.44, 0, side * .4, 1, 0, .24, .22, .05, SKIN, 0x6AB04A, light);
        plate(out, fr, 0, 1.1, .15, 0, -.1, 1, .32, .4, .04, SKIN, 0xE8E8A0, light);
        for (int i = 0; i < 7; i++) {
            fr.at(Math.sin(i * 2.4) * .2, 1.05 + (i % 4) * .14, -.17, A);
            POSE.origin(A[0], A[1], A[2]).aim(-fr.f[0], -fr.f[1], -fr.f[2]).scale(.05, .05, .02);
            cel(out, BALL, SKIN, 0x2A5A2A, light);
        }
        float pulse = (float) (.6 + .3 * Math.sin(age * .2));
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .3, 1.5, -.04, A);
            ball(out, A, .05, .04, .05, SKIN, 0xB0F060, light, 1f);
            POSE.origin(A[0], A[1] + .02, A[2]).aim(0, 0, 1).scale(.06);
            glow(out, BALL, pulse * .6f, 0xB0FF60);
            // Webbed feet.
            fr.at(side * .12, .02, .12, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.18, .02, .22);
            cel(out, BALL, SKIN, 0x6AB04A, light);
        }
        puffs(out, fr, age, "poison", 0, 2, .35, .2, .9, .14);
    }

    private static void bat(FxTarget out, Frame fr, double age, boolean flying, int light) {
        // Leathery wings with a claw on every bone, a dark fur collar.
        batWings(out, fr, age, flying, 1.35, 1.2, HIDE, 0x2A2030, MEMBRANE, 0x5A4A6A, 0x2A2030, .9f, light);
        for (int s = 0; s < 2; s++)
            for (int b = 0; b < 3; b++) {
                POSE.origin(WT[s][b][0], WT[s][b][1], WT[s][b][2]).aim(fr.u[0], fr.u[1], fr.u[2]).scale(.03, .03, .08);
                cel(out, SPIKE, BONE, 0xE8E0D0, light);
            }
        mantle(out, fr, age, 2, .9, .85, 0x4A3A5A, 0x3A2A4A, light);
        collar(out, fr, 1.42, .9, 0x6A5A7A, 0x4A3A5A, light);
    }

    private static void turtle(FxTarget out, Frame fr, double age, int light) {
        // A great domed shell on the back, scute plates over it, a rim, and a plastron over the chest.
        fr.at(0, 1.08, -.3, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.42, .52, .2);
        cel(out, BALL, PLATE, 0x3A6A48, light);
        for (int i = 0; i < 7; i++) {
            double x = i == 0 ? 0 : Math.sin(i * TAU / 6) * .22, y = i == 0 ? 0 : Math.cos(i * TAU / 6) * .3;
            double z = i == 0 ? -.2 : -.15;
            fr.at(x, 1.08 + y, -.3 + z * (i == 0 ? 1 : .9), A);
            fr.dir(x * 1.2, y * .9, -1, B);
            POSE.origin(A[0], A[1], A[2]).aim(B[0], B[1], B[2]).scale(.11, .11, .03);
            cel(out, HEX, PLATE, i == 0 ? 0x6AAA6A : 0x5A9A5A, light);
        }
        for (int i = 0; i < 12; i++) {
            double a = i / 12.0 * TAU;
            fr.at(Math.sin(a) * .42, 1.08 + Math.cos(a) * .52, -.27, A);
            fr.dir(Math.sin(a), Math.cos(a), 0, B);
            POSE.origin(A[0], A[1], A[2]).aim(B[0], B[1], B[2]).scale(.08, .04, .06);
            cel(out, SLAB, PLATE, 0xC8C080, light);
        }
        for (int row = 0; row < 3; row++)
            for (int col = -1; col <= 1; col += 2)
                plate(out, fr, col * .08, 1.32 - row * .2, .15, 0, -.1, 1, .14, .17, .04, PLATE, 0xD8D090, light);
        tail(out, fr, age, 2, .78, -.3, .2, .12, 0, .05, .02, .1, SKIN, 0x6AAA6A, 0x5A9A5A, light);
    }

    // ---- Step 3.10 Demon bodies ----

    private static void goblin(FxTarget out, Frame fr, double age, int light) {
        for (int side = -1; side <= 1; side += 2)
            plate(out, fr, side * .3, 1.44, 0, side * .4, 1, 0, .24, .22, .05, PLATE, 0x5A402A, light);
        tail(out, fr, age, 4, .82, -.16, .5, .15, .1, .04, .015, .15, SKIN, 0x6A9A4A, 0x4A7A3A, light);
        tipSpike(out, .1, .04, SKIN, 0x4A7A3A, light);
    }

    private static void gremlin(FxTarget out, Frame fr, double age, boolean flying, int light) {
        batWings(out, fr, age, flying, .85, 1.3, HIDE, 0x385888, MEMBRANE, 0x5878A8, 0x284068, .85f, light);
        tail(out, fr, age, 4, .84, -.16, .5, .25, .15, .03, .012, .2, IRON, 0x5878A8, 0x70E8FF, light);
        tipSpike(out, .12, .035, IRON, 0x70E8FF, light);
    }

    private static void wisp(FxTarget out, Frame fr, double age, int light) {
        for (int i = 0; i < 4; i++) {
            double a = age * .07 + i * TAU / 4;
            fr.at(Math.sin(a) * .55, 1.15 + .2 * Math.sin(age * .12 + i), Math.cos(a) * .45, A);
            flameAt(out, A, 0, 1, 0, .22 + .04 * Math.sin(age * .4 + i), 0x88C8E8, 0xD0F4FF, .85f, light);
        }
        wisps(out, fr, age, 4, .85, .36, .65, 0x88C8E8, .7f, light);
    }

    private static void ghoul(FxTarget out, Frame fr, double age, int light) {
        for (int row = 0; row < 3; row++)
            for (int side = -1; side <= 1; side += 2)
                plate(out, fr, side * .12, 1.32 - row * .16, .16, side * .3, 0, 1, .18, .05, .04, BONE, 0xD8E0D0,
                        light);
        mantle(out, fr, age, 2, .9, .8, 0x586858, 0x384838, light);
    }

    private static void kobold(FxTarget out, Frame fr, double age, int light) {
        spines(out, fr, 4, 1.35, .85, -.16, .14, .06, PLATE, 0xB06A4A, 0x8A4A30, light);
        tail(out, fr, age, 4, .82, -.16, .55, .15, .1, .06, .02, .12, PLATE, 0xB06A4A, 0x8A4A30, light);
    }

    private static void banshee(FxTarget out, Frame fr, double age, int light) {
        mantle(out, fr, age, 3, 1.05, .95, 0xA8B8E0, 0x7888B0, light);
        wisps(out, fr, age, 5, .9, .4, .75, 0xB0E8FF, .72f, light);
    }

    private static void mephit(FxTarget out, Frame fr, double age, boolean flying, int light) {
        batWings(out, fr, age, flying, 1.0, 1.1, HIDE, 0x5A2A20, MEMBRANE, 0xD85830, 0x5A2A20, .86f, light);
        tail(out, fr, age, 4, .84, -.16, .55, .2, .12, .035, .012, .18, HIDE, 0x5A2A20, 0xD85830, light);
        flameAt(out, TIP, TDIR[0], TDIR[1], TDIR[2], .22, 0xFF8830, 0xFFD070, .9f, light);
    }

    private static void sprite(FxTarget out, Frame fr, double age, boolean flying, int light) {
        batWings(out, fr, age, flying, 1.1, 1.2, HIDE, 0x4A2A60, MEMBRANE, 0x9868C0, 0x4A2A60, .74f, light);
        collar(out, fr, 1.42, .8, 0x7A4898, 0x4A2A60, light);
        wisps(out, fr, age, 3, .9, .36, .65, 0xC890E8, .72f, light);
    }

    // ---- Step 3.10 Beast bodies ----

    private static void badger(FxTarget out, Frame fr, double age, int light) {
        // A grey-and-black digging coat with the white stripe running down the back, and a short brush tail.
        mantle(out, fr, age, 2, .95, .95, 0x6A625A, 0x4A443E, light);
        for (int side = -1; side <= 1; side += 2)
            plate(out, fr, side * .32, 1.44, 0, side * .4, 1, 0, .26, .24, .07, FUR, 0x2A2624, light);
        for (int i = 0; i < 5; i++)
            plate(out, fr, 0, 1.5 - i * .16, -.2 - i * .01, 0, .3, -1, .1, .15, .03, FUR, 0xF0ECE4, light);
        collar(out, fr, 1.4, .9, 0xF0ECE4, 0x2A2624, light);
        bushy(out, fr, age, 0, .82, .3, .05, .1, .08, 4, 0x6A625A, 0x2A2624, light);
    }

    private static void hyena(FxTarget out, Frame fr, double age, int light) {
        // A spotted sandy coat, a bristling dark mane down the spine and a dark-tipped bushy tail.
        mantle(out, fr, age, 2, 1, .9, 0xA88A58, 0x98784A, light);
        for (int i = 0; i < 9; i++) {
            fr.at(Math.sin(i * 2.4) * .26, 1.0 + (i % 4) * .14, (i % 2 == 0 ? .16 : -.2), A);
            ball(out, A, .045, .045, .025, FUR, 0x3A2E24, light, 1f);
        }
        collar(out, fr, 1.42, .95, 0xA88A58, 0x3A2E24, light);
        spines(out, fr, 6, 1.62, .9, -.18, .2, .06, FUR, 0x3A2E24, 0x5A4A38, light);
        bushy(out, fr, age, 0, .82, .55, .15, .45, .09, 5, 0xA88A58, 0x2A2018, light);
    }

    private static void goat(FxTarget out, Frame fr, double age, int light) {
        // A thick white fleece in round woolly puffs over the shoulders and back, a little upturned tail.
        for (int row = 0; row < 3; row++)
            for (int i = 0; i < 6; i++) {
                double a = (i + .5 * row) / 6 * Math.PI * 1.3 - Math.PI * .65 + Math.PI;
                fr.at(Math.sin(a) * .28, 1.5 - row * .2 + .02 * Math.sin(age * .1 + i), Math.cos(a) * .2, A);
                double r = .1 - row * .01;
                ball(out, A, r, r * .9, r, FUR, (row + i) % 2 == 0 ? 0xF4EEE4 : 0xE0D8CC, light, 1f);
            }
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .34, 1.5, 0, A);
            ball(out, A, .13, .12, .13, FUR, 0xF4EEE4, light, 1f);
        }
        collar(out, fr, 1.42, .95, 0xEAE2D6, 0xC8C0B4, light);
        tail(out, fr, age, 2, .86, -.2, .1, -.1, .1, .05, .03, .1, FUR, 0xEAE2D6, 0xC8C0B4, light);
    }

    private static void jackal(FxTarget out, Frame fr, double age, int light) {
        // A desert guardian: a broad collar of gold and lapis plates, a sandy mantle and a long black-tipped tail.
        for (int i = 0; i < 11; i++) {
            double a = Math.PI * .15 + i / 10.0 * Math.PI * .7 - Math.PI * .5;
            for (int ring = 0; ring < 2; ring++) {
                double r = .2 + ring * .07;
                fr.at(Math.sin(a) * r * 1.3, 1.44 - ring * .06, .1 + Math.cos(a) * r * .5, A);
                POSE.origin(A[0], A[1], A[2]).aim(fr.f[0] + fr.u[0] * .6, fr.f[1] + fr.u[1] * .6,
                        fr.f[2] + fr.u[2] * .6).scale(.07, .06, .02);
                cel(out, SLAB, PLATE, (i + ring) % 2 == 0 ? 0xF0C040 : 0x2A58A8, light);
            }
        }
        mantle(out, fr, age, 2, .9, .85, 0xC89858, 0xB08048, light);
        bushy(out, fr, age, 0, .82, .65, .1, .4, .08, 6, 0xC89858, 0x1A1410, light);
        // A gold band on the tail.
        fr.at(0, .7, -.45, A);
        ball(out, A, .07, .04, .07, PLATE, 0xF0C040, light, 1f);
    }

    private static void sandBeast(FxTarget out, Frame fr, double age, int light) {
        // Sandstone plates and spines, with sand forever pouring off the shoulders and swirling round the legs.
        for (int side = -1; side <= 1; side += 2) {
            plate(out, fr, side * .32, 1.44, 0, side * .4, 1, 0, .3, .27, .08, STONE, 0xD8B878, light);
            plate(out, fr, side * .36, 1.3, 0, side, .1, 0, .2, .2, .07, STONE, 0xB09058, light);
        }
        plate(out, fr, 0, 1.18, .15, 0, 0, 1, .36, .3, .05, STONE, 0xC8A868, light);
        spines(out, fr, 6, 1.6, .84, -.2, .2, .09, STONE, 0xB09058, 0xD8B878, light);
        tail(out, fr, age, 4, .8, -.18, .55, .1, .08, .08, .03, .1, STONE, 0xD8B878, 0xB09058, light);
        for (int i = 0; i < 14; i++) {
            double t = (age * .03 + i / 14.0) % 1, a = i * 2.4 + age * .05;
            double r = .35 + .15 * Math.sin(i);
            fr.at(Math.sin(a) * r, i % 2 == 0 ? 1.45 - t * 1.4 : .1 + t * .5, Math.cos(a) * r * .7, A);
            double sz = .025 + .015 * MoveShapes.hash(i, 4);
            ball(out, A, sz, sz, sz, STONE, i % 3 == 0 ? 0xE8D098 : 0xD8B878, light, (float) Math.sin(Math.PI * t));
        }
    }

    private static void lynx(FxTarget out, Frame fr, double age, int light) {
        // A thick spotted winter coat, a big pale neck ruff and a stubby black-tipped tail.
        mantle(out, fr, age, 3, 1, 1, 0xC8B098, 0xB89C80, light);
        for (int i = 0; i < 8; i++) {
            fr.at(Math.sin(i * 2.1) * .3, 1.18 + (i % 4) * .1, -.24, A);
            ball(out, A, .035, .035, .02, FUR, 0x5A4030, light, 1f);
        }
        for (int i = 0; i < 10; i++) {
            double a = (i + .5) / 10 * TAU, sx = Math.sin(a), sz = Math.cos(a);
            tuft(out, fr, sx * .26, 1.48, sz * .18, sx, -.5, sz, .22, .2, .28, i % 2 == 0 ? 0xF4EEE4 : 0xE4DACC,
                    light);
        }
        tail(out, fr, age, 2, .84, -.18, .2, .05, .05, .07, .05, .08, FUR, 0xC8B098, 0xC8B098, light);
        ball(out, TIP, .06, .06, .06, FUR, 0x2A2018, light, 1f);
    }

    private static void bison(FxTarget out, Frame fr, double age, int light) {
        // A huge shaggy hump over the shoulders, a heavy fur beard on the chest, lean flanks and a tufted tail.
        for (int i = 0; i < 7; i++) {
            double a = (i - 3) / 3.0;
            fr.at(a * .3, 1.62 - Math.abs(a) * .12, -.12, A);
            ball(out, A, .2 - Math.abs(a) * .04, .18, .2, FUR, i % 2 == 0 ? 0x5A4230 : 0x4A3424, light, 1f);
        }
        fr.at(0, 1.75, -.18, A);
        ball(out, A, .22, .16, .2, FUR, 0x4A3424, light, 1f);
        for (int i = -2; i <= 2; i++)
            tuft(out, fr, i * .08, 1.3, .17, i * .3, -1, .4, .14, .12, .4, i % 2 == 0 ? 0x3A281A : 0x5A4230, light);
        for (int side = -1; side <= 1; side += 2)
            tuft(out, fr, side * .4, 1.52, 0, side, .3, 0, .32, .28, .3, 0x5A4230, light);
        tail(out, fr, age, 4, .82, -.18, .5, .2, .05, .035, .02, .12, FUR, 0x7A5A40, 0x5A4230, light);
        ball(out, TIP, .05, .08, .05, FUR, 0x2A2018, light, 1f);
    }

    private static void croc(FxTarget out, Frame fr, double age, int light) {
        // Rows of armoured bony scutes down the back, a pale ridged belly, and a long heavy tail with a ridge.
        for (int row = 0; row < 5; row++)
            for (int col = -1; col <= 1; col++) {
                double y = 1.48 - row * .15, x = col * .12;
                plate(out, fr, x, y, -.19, x, .2, -1, .1, .12, .04, SCALE, (row + col) % 2 == 0 ? 0x3A6238 : 0x4A7A48,
                        light);
                part(out, fr, SPIKE, x, y, -.21, 0, .4, -1, .04, .03, .06, SCALE, 0x2A4A28, light);
            }
        for (int i = 0; i < 4; i++)
            plate(out, fr, 0, 1.33 - i * .14, .15, 0, -.15, 1, .28, .1, .04, SCALE, i % 2 == 0 ? 0xD8D8A0 : 0xC8C890,
                    light);
        for (int side = -1; side <= 1; side += 2)
            plate(out, fr, side * .31, 1.44, 0, side * .5, 1, 0, .22, .22, .06, SCALE, 0x4A7A48, light);
        tail(out, fr, age, 7, .8, -.2, 1.05, .7, .45, .12, .03, .2, SCALE, 0x4A7A48, 0x3A6238, light);
    }

    // ---- Step 3.10 Animal Soul bodies ----

    private static void fish(FxTarget out, Frame fr, double age, int light) {
        // Shimmering scale plates, a tall spined dorsal fin, side fins, a forked tail and bubbles.
        for (int i = 0; i < 5; i++)
            part(out, fr, SPIKE, 0, 1.5 - i * .1, -.18, 0, .9, -.6 - i * .1, .22, .035, .34 - i * .04, SKIN,
                    i % 2 == 0 ? 0x58B0E0 : 0x88D0F8, light);
        for (int row = 0; row < 3; row++)
            for (int col = -1; col <= 1; col++)
                plate(out, fr, col * .11 + (row % 2) * .05, 1.3 - row * .15, .15, 0, -.2, 1, .1, .1, .03, SKIN,
                        (row + col) % 2 == 0 ? 0x88D0F8 : 0xC8F0FF, light);
        for (int side = -1; side <= 1; side += 2)
            part(out, fr, SPIKE, side * .3, 1.2, -.05, side, -.3, -.6, .14, .025, .28 + .03 * Math.sin(age * .3), SKIN,
                    0x88D0F8, light);
        tail(out, fr, age, 4, .86, -.16, .55, .35, .18, .08, .03, .12, SKIN, 0x58B0E0, 0x88D0F8, light);
        for (int side = -1; side <= 1; side += 2) {
            fr.dir(side * .7, .6, -.6, B);
            POSE.origin(TIP[0], TIP[1], TIP[2]).aim(B[0], B[1], B[2]).scale(.12, .025, .26);
            cel(out, SPIKE, SKIN, 0x88D0F8, light);
        }
        for (int i = 0; i < 5; i++) {
            double t = (age * .025 + i / 5.0) % 1, a = i * 2.6 + age * .02;
            fr.at(Math.sin(a) * .45, .5 + t * 1.5, Math.cos(a) * .35, A);
            double r = .025 + .025 * MoveShapes.hash(i, 3);
            ball(out, A, r, r, r, WATER, 0xC8F0FF, light, (float) (.75 * Math.sin(Math.PI * t)));
        }
    }

    private static void pig(FxTarget out, Frame fr, double age, int light) {
        // A round pink belly, pink shoulder pads, a little curly tail and a cheerful dusting of mud.
        fr.at(0, 1.0, .12, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.26, .28, .14);
        cel(out, BALL, SKIN, 0xF8C8C8, light);
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .32, 1.46, 0, A);
            ball(out, A, .13, .1, .13, SKIN, 0xF0B0B0, light, 1f);
        }
        double[] prev = fr.at(0, .88, -.18, TAIL[0]);
        for (int i = 1; i <= 8; i++) {
            double a = i * .95 + Math.sin(age * .3) * .3;
            double[] p = fr.at(Math.sin(a) * .06, .9 + Math.cos(a) * .06 + .008 * i, -.2 - .02 * i, TAIL[i % 2]);
            rod(out, prev, p, .025, .02, SKIN, 0xE8A0A0, light, 1f);
            prev = p;
        }
        for (int i = 0; i < 4; i++) {
            fr.at((i - 1.5) * .14, .75 + (i % 2) * .3, .16, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(i).scale(.05, .035, .02);
            cel(out, BALL, SKIN, 0x7A5030, light);
        }
    }

    private static void crab(FxTarget out, Frame fr, double age, int light) {
        fr.at(0, 1.1, -.28, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.4, .44, .18);
        cel(out, BALL, PLATE, 0xD85840, light);
        for (int i = -1; i <= 1; i += 2)
            for (int j = 0; j < 2; j++)
                part(out, fr, SPIKE, i * .32, 1.05 - j * .2, -.24, i, -.3, -.3, .06, .05, .26, PLATE, 0xB83828,
                        light);
    }

    private static void duck(FxTarget out, Frame fr, double age, boolean flying, int light) {
        featherWings(out, fr, age, flying, .95, 0xE8D860, 0xF8F0A0, 0xC8B040, light);
        for (int i = -1; i <= 1; i++)
            part(out, fr, SLAB, i * .08, .86, -.14, i * .4, -.4, -1, .1, .024, .28, FEATHER, 0xE8D860, light);
    }

    private static void snake(FxTarget out, Frame fr, double age, int light) {
        // A cobra's hood flaring up behind the head, a banded belly and a long tail coiled on the ground.
        for (int i = 0; i < 9; i++) {
            double a = (i - 4) / 4.0 * 1.2;
            fr.at(Math.sin(a) * .12, 1.5, -.18, A);
            fr.at(Math.sin(a) * .42, 1.85 - Math.abs(a) * .2, -.22, B);
            fr.at(Math.sin(a) * .16, 2.05 - Math.abs(a) * .3, -.24, C);
            membrane(out, A, B, C, SCALE, i % 2 == 0 ? 0x589858 : 0x4A884A, 0x2A502A, 1f, light);
        }
        partGlow(out, fr, SLAB, 0, 1.75, -.26, 0, 0, -1, .1, .06, .01, 0xF0E060, .8f);
        for (int i = 0; i < 5; i++)
            plate(out, fr, 0, 1.33 - i * .12, .15, 0, -.15, 1, .26, .07, .03, SCALE, i % 2 == 0 ? 0xD8D060 : 0xB8B048,
                    light);
        double[] prev = fr.at(0, .82, -.15, TAIL[0]);
        for (int i = 1; i <= 12; i++) {
            double t = i / 12.0, a = t * 5 + age * .05;
            double r = .45 - .2 * t;
            double[] p = i < 4 ? fr.at(0, .82 - .25 * i, -.15 - .1 * i, TAIL[i % 2])
                    : fr.at(Math.sin(a) * r, .06 + .03 * Math.sin(a * 2), -.45 + Math.cos(a) * r, TAIL[i % 2]);
            rod(out, prev, p, .1 - .006 * i, .1 - .006 * (i + 1), SCALE, i % 2 == 0 ? 0x589858 : 0x3A703A, light, 1f);
            prev = p;
        }
    }

    private static void hawk(FxTarget out, Frame fr, double age, boolean flying, int light) {
        featherWings(out, fr, age, flying, 1.15, 0x8A6A4A, 0xE8D8B8, 0x5A4028, light);
        for (int i = -2; i <= 2; i++)
            part(out, fr, SLAB, i * .06, .86, -.14, i * .35, -.45, -1, .1, .024, .36, FEATHER,
                    i % 2 == 0 ? 0x8A6A4A : 0xE8D8B8, light);
    }

    private static void otter(FxTarget out, Frame fr, double age, int light) {
        // A sleek wet brown coat, a pale chest, a thick flat paddle tail, a shell at the belt and dripping water.
        mantle(out, fr, age, 2, .9, .8, 0x8A6848, 0x7A5A3C, light);
        collar(out, fr, 1.4, .85, 0xD8C0A0, 0xE8D4B8, light);
        plate(out, fr, 0, 1.15, .15, 0, -.1, 1, .3, .34, .04, FUR, 0xD8C0A0, light);
        tail(out, fr, age, 3, .82, -.16, .35, .4, .2, .08, .07, .12, FUR, 0x8A6848, 0x6A4E34, light);
        POSE.origin(TIP[0], TIP[1], TIP[2]).aim(TDIR[0], TDIR[1], TDIR[2]).scale(.16, .04, .3);
        cel(out, BALL, FUR, 0x6A4E34, light);
        fr.at(.14, .72, .16, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.07, .06, .03);
        cel(out, BALL, PLATE, 0xF0D8C8, light);
        for (int i = 0; i < 5; i++) {
            double t = (age * .04 + i / 5.0) % 1;
            fr.at(Math.sin(i * 2.3) * .3, 1.4 - t * 1.3, Math.cos(i * 2.3) * .2, A);
            ball(out, A, .02, .03, .02, WATER, 0x9AD8FF, light, (float) (.8 * Math.sin(Math.PI * t)));
        }
    }

    private static void deer(FxTarget out, Frame fr, double age, int light) {
        collar(out, fr, 1.4, .9, 0xE8D0B0, 0xB08050, light);
        fr.at(0, .86, -.18, A);
        ball(out, A, .08, .09, .08, FUR, 0xF8F4EC, light, 1f);
    }
}
