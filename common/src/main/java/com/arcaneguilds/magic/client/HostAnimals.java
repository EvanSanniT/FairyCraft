package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.Impacts;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.Materials.Tile;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.arcaneguilds.magic.client.fx.Primitives;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * The two Spirit World hosts the Starlight kit has no body for (Brad, Dec 21: "just animals"): the Head Gardener is a
 * hedgehog and the Banquet Steward a penguin. {@link HostFx} draws them; the spirits summoned by magic are
 * {@link SpiritFx}. Rig units are blocks at scale 1: +X the host's right, +Y up, +Z the way it faces.
 */
final class HostAnimals {
    private HostAnimals() {}

    private static final FxPose POSE = new FxPose();
    private static final MoveShapes.Frame FR = new MoveShapes.Frame();
    private static final double[] R = new double[3], U = new double[3], F = new double[3], A = new double[3],
            D = new double[3], W = new double[3], N = new double[3], L = new double[3];
    private static final FxMesh BALL = Primitives.sphere(1, 2), ORB = Primitives.sphere(1, 1),
            HORN = Primitives.crystal(1, .3, 6), SLAB = Primitives.slab(1, 1, 1), PANEL = panelMesh();

    /** Animation inputs for the figure being drawn. */
    private static double S = 1, AGE, WALK, AMT, ATT;
    private static float ALPHA = 1;
    private static boolean HURT;
    private static int EYE;
    /** The head centre of the figure being drawn. */
    private static final double[] HEAD = new double[3];

    private static final Map<Long, Material> MATS = new HashMap<>();

    /** A flat cloth panel along +z, width on x, thin on y, slightly wider at the hem. */
    private static FxMesh panelMesh() {
        var b = new FxMesh.Builder();
        double[][] v = {{-.4, 0}, {.4, 0}, {.5, 1}, {-.5, 1}};
        int[] top = new int[4], bot = new int[4];
        for (int i = 0; i < 4; i++) {
            top[i] = b.vertex(v[i][0], .5, v[i][1]);
            bot[i] = b.vertex(v[i][0], -.5, v[i][1]);
        }
        b.face(top[0], top[1], top[2]).face(top[0], top[2], top[3]).face(bot[0], bot[2], bot[1]).face(bot[0], bot[3], bot[2]);
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            b.face(top[i], bot[i], bot[j]).face(top[i], bot[j], top[j]);
        }
        return b.build();
    }

    private static Material m(Tile tile, int rgb) {
        long k = ((long) tile.ordinal() << 32) | (rgb & 0xFFFFFFL);
        return MATS.computeIfAbsent(k, x -> new Material("spirit_" + tile.name().toLowerCase() + "_" + Integer.toHexString(rgb),
                tile, rgb, Materials.darken(rgb, .55f), Materials.lighten(rgb, .45f), 1f, .018f));
    }

    // Shared palette.
    private static final int GOLD_RGB = 0xE6B84E;
    private static final Material GOLD = m(Tile.FILIGREE, GOLD_RGB), DARK = m(Tile.CHITIN, 0x2E2A36),
            MOUTH = m(Tile.PORCELAIN, 0x8E3A4A), BLUSH = m(Tile.PORCELAIN, 0xF4A6B4),
            SILVER_TRAY = m(Tile.STEEL, 0xE4E8F0);

    private static double TOP;

    /**
     * The Head Gardener (HostFx role 12) and the Banquet Steward (13). Returns the height above the feet, in blocks,
     * where the host's halo should sit.
     */
    static double keeper(FxCanvas c, Vec3 feet, double yawDeg, double age, int role, int colour) {
        AGE = age;
        WALK = 0;
        AMT = 0;
        ATT = 0;
        ALPHA = 1f;
        HURT = false;
        EYE = colour;
        S = 1.2;
        Vec3 at = feet.add(0, (.06 + .04 * Math.sin(age * .05)) * S, 0);
        frame(at, yawDeg, S);
        TOP = 1.2;
        if (role == 12) keeperHedgehog(c, colour);
        else keeperPenguin(c, colour);
        return TOP * S;
    }

    /**
     * A cute creature head at HEAD: a big round skull, a muzzle with a dark nose, large glossy eyes with
     * catch-lights and a touch of blush. Ears: 0 round, 1 pointed, 2 floppy, 3 none.
     */
    private static void beastHead(FxCanvas c, Material fur, Material muzzle, double r, double snout, int ears) {
        double hx = HEAD[0], hy = HEAD[1], hz = HEAD[2];
        blob(c, fur, hx, hy, hz, r, r * .95, r * .95, 0, 0, 1);
        double mz = hz + r * (.55 + snout * .5);
        if (snout > 0) {
            blob(c, muzzle, hx, hy - r * .32, mz, r * .5, r * .38, r * (.42 + snout * .55), 0, -.15, 1);
            flat(c, DARK, hx, hy - r * .18, hz + r * (.92 + snout * 1.02), r * .14, r * .1, r * .08, 0, .2, 1);
        }
        flat(c, MOUTH, hx, hy - r * .5, hz + r * (.8 + snout * .9), r * .08, r * .035, r * .03, 0, -.3, 1);
        eyesAt(c, HEAD, r * .42, r * .12, r * .78, r * .17, EYE);
        for (int s = -1; s <= 1; s += 2) {
            flat(c, BLUSH, hx + s * r * .6, hy - r * .22, hz + r * .66, r * .14, r * .07, r * .04, s * .6, 0, 1);
            if (ears == 0) {
                blob(c, fur, hx + s * r * .62, hy + r * .68, hz - r * .1, r * .28, r * .28, r * .14, 0, 0, 1);
                flat(c, BLUSH, hx + s * r * .62, hy + r * .68, hz + r * .02, r * .15, r * .15, r * .05, 0, 0, 1);
            } else if (ears == 1) {
                spike(c, fur, hx + s * r * .5, hy + r * .6, hz - r * .05, s * .35, 1, -.1, r * .75, r * .24);
                spike(c, BLUSH, hx + s * r * .5, hy + r * .64, hz + r * .03, s * .35, 1, -.1, r * .5, r * .12);
            } else if (ears == 2) {
                blob(c, fur, hx + s * r * .88, hy + r * .05, hz - r * .05, r * .2, r * .5, r * .15, s * .5, -1, 0);
            }
        }
        TOP = Math.max(TOP, hy + r * (ears < 2 ? 1.5 : 1.1));
    }

    /** The Head Gardener: a round hedgehog in a wide straw hat with a little watering can. */
    private static void keeperHedgehog(FxCanvas c, int col) {
        Material spines = m(Tile.FUR, 0x8A6A4A), face = m(Tile.FLEECE, 0xF2DFC4), straw = m(Tile.FLEECE, 0xE6C978),
                can = m(Tile.FILIGREE, 0x7FB6C8);
        blob(c, face, 0, .38, .05, .32, .32, .34, 0, 0, 1);
        for (int k = 0; k < 22; k++) {                                                         // the spines
            double a = k * 2.399, u = (k + .5) / 22.0, ry = 1 - u * 1.3;
            double rr = Math.sqrt(Math.max(0, 1 - ry * ry)), dx = Math.cos(a) * rr, dz = -Math.abs(Math.sin(a)) * rr - .2;
            if (ry < -.3) continue;
            spike(c, spines, dx * .28, .42 + ry * .26, dz * .26, dx, ry + .3, dz, .2, .07);
        }
        for (int s = -1; s <= 1; s += 2) blob(c, face, s * .16, .05, .2, .07, .05, .09, 0, 0, 1);
        HEAD[0] = 0; HEAD[1] = .55; HEAD[2] = .22;
        beastHead(c, face, face, .2, .28, 0);
        blob(c, straw, 0, HEAD[1] + .2, HEAD[2] - .02, .38, .38, .03, 0, 1, 0);               // hat brim
        blob(c, straw, 0, HEAD[1] + .28, HEAD[2] - .02, .16, .16, .1, 0, 1, 0);
        hem(c, HEAD[1] + .24, .165, .025, 0x6E8C5A, ALPHA);
        gball(c, .12, HEAD[1] + .28, HEAD[2] + .1, .04, 1f, col);
        blob(c, can, .34, .2, .2, .1, .1, .12, 0, 1, 0);                                       // watering can
        cap(c, can, new double[] {.34, .22, .3}, new double[] {.36, .36, .46}, .02);
        for (int k = 0; k < 3; k++)
            gball(c, .36, .3 - ((AGE * .03 + k * .33) % 1) * .3, .5, .02, .7f, 0x9AD8FF);
        TOP = HEAD[1] + .45;
    }

    /** The Banquet Steward: a dapper penguin in a tall gold-trimmed collar, balancing a tray of goblets. */
    private static void keeperPenguin(FxCanvas c, int col) {
        Material back = m(Tile.FEATHERS, 0x2E3450), front = m(Tile.FLEECE, 0xFBF8F2), collar = m(Tile.BROCADE, col);
        double sway = .06 * Math.sin(AGE * .06);
        blob(c, back, 0, .55, 0, .3, .28, .5, sway, 1, 0);
        blob(c, front, 0, .5, .12, .22, .18, .4, sway, 1, .2);
        for (int s = -1; s <= 1; s += 2) blob(c, GOLD, s * .1, .03, .14, .08, .03, .12, 0, 0, 1);   // feet
        sheet(c, back, -.28, .7, 0, -.4, -1, .1, 0, 0, 1, .4, .1);                                 // left flipper
        double[] hand = {.38, .8, .22};
        cap(c, back, new double[] {.26, .75, .02}, hand, .05);
        blob(c, SILVER_TRAY, hand[0], hand[1] + .05, hand[2], .2, .2, .015, 0, 1, 0);                // the tray
        for (int k = 0; k < 3; k++) {
            double a = k * Math.PI * 2 / 3;
            double gx = hand[0] + Math.cos(a) * .1, gz = hand[2] + Math.sin(a) * .1;
            cap(c, GOLD, new double[] {gx, hand[1] + .06, gz}, new double[] {gx, hand[1] + .14, gz}, .01);
            blob(c, GOLD, gx, hand[1] + .17, gz, .03, .04, .03, 0, 1, 0);
            gball(c, gx, hand[1] + .2, gz, .02, .8f, 0xC23A5A);
        }
        blob(c, collar, 0, 1.0, -.02, .26, .24, .1, 0, 1, 0);                                   // tall collar
        for (int s = -1; s <= 1; s += 2) spike(c, collar, s * .12, 1.0, -.08, s * .3, 1, -.4, .2, .09);
        hem(c, .96, .24, .02, GOLD_RGB, ALPHA);
        flat(c, collar, 0, .92, .27, .06, .035, .03, 0, 0, 1);                                  // bow tie
        HEAD[0] = 0; HEAD[1] = 1.2; HEAD[2] = .02;
        beastHead(c, back, front, .22, 0, 3);
        spike(c, GOLD, 0, HEAD[1] - .06, HEAD[2] + .2, 0, -.2, 1, .1, .035);                     // beak
        TOP = HEAD[1] + .4;
    }

    /** Like {@link #blob} but without the ink rim: for small features painted on a face. */
    private static void flat(FxCanvas c, Material mat, double x, double y, double z, double rx, double ry, double rz,
                             double dx, double dy, double dz) {
        FR.at(x, y, z, A);
        FR.dir(dx, dy, dz, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(rx * S, ry * S, rz * S);
        int lit = HURT ? Materials.lighten(mix(mat.lit(), 0xFF4A4A, .45f), .1f) : mat.lit();
        MeshFx.body(BALL, POSE, mat.tile(), Materials.argb(ALPHA, lit), Materials.argb(ALPHA, lit), c.light(),
                ALPHA < .999f ? c.translucent() : c.solid());
    }

    /** A creature's eyes: glossy dark beads with a white catch-light, ringed with the key's light. */
    private static void eyesAt(FxCanvas c, double[] head, double x, double y, double z, double r, int rgb) {
        Material bead = m(Tile.PORCELAIN, mix(rgb, 0x120E22, .7f));
        for (int s = -1; s <= 1; s += 2) {
            double ex = head[0] + s * x, ey = head[1] + y, ez = head[2] + z;
            blob(c, bead, ex, ey, ez, r * 1.15, r * 1.35, r * .9, s * .4, 0, 1);
            gball(c, ex - s * r * .35, ey + r * .45, ez + r * .75, r * .42, 1f, 0xFFFFFF);
            gball(c, ex, ey, ez, r * 1.9, .3f, rgb);
        }
    }

    private static void paint(FxCanvas c, FxMesh mesh, Material mat) {
        int lit = HURT ? Materials.lighten(mix(mat.lit(), 0xFF4A4A, .45f), .1f) : mat.lit();
        int shade = HURT ? Materials.darken(lit, .55f) : mat.shade();
        boolean clear = ALPHA < .999f;
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(ALPHA, lit), Materials.argb(ALPHA, shade), c.light(),
                clear ? c.translucent() : c.solid());
        if (ALPHA > .5f) MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, c.ink());
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static void blob(FxCanvas c, Material m, double x, double y, double z, double rx, double ry, double rz,
                             double dx, double dy, double dz) {
        FR.at(x, y, z, A);
        FR.dir(dx, dy, dz, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(rx * S, ry * S, rz * S);
        paint(c, BALL, m);
    }

    private static void cap(FxCanvas c, Material m, double[] a, double[] b, double r) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-5) return;
        blob(c, m, (a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2, r, r, len / 2 + r * .45, dx, dy, dz);
    }

    private static void spike(FxCanvas c, Material m, double x, double y, double z, double dx, double dy, double dz,
                              double len, double r) {
        FR.at(x, y, z, A);
        FR.dir(dx, dy, dz, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(r * S / .3, r * S / .3, len * S);
        paint(c, HORN, m);
    }

    private static void slab(FxCanvas c, Material m, double x, double y, double z, double w, double h, double d) {
        FR.at(x, y, z, A);
        FR.dir(0, 0, 1, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(w * S, h * S, d * S);
        paint(c, SLAB, m);
    }

    /**
     * A flat sheet (wing, fin, feather, cloth) from (x, y, z), running along (lx, ly, lz) for {@code len}, its width
     * along (wx, wy, wz) as near as that can be square to the length.
     */
    private static void sheet(FxCanvas c, Material m, double x, double y, double z, double lx, double ly, double lz,
                              double wx, double wy, double wz, double len, double width) {
        FR.at(x, y, z, A);
        FR.dir(lx, ly, lz, L);
        FR.dir(wx, wy, wz, W);
        if (unit(L) < 1e-9) return;
        double k = W[0] * L[0] + W[1] * L[1] + W[2] * L[2];
        for (int i = 0; i < 3; i++) W[i] -= k * L[i];
        if (unit(W) < 1e-6) {
            W[0] = -L[2];
            W[1] = 0;
            W[2] = L[0];
            if (unit(W) < 1e-6) { W[0] = 1; W[1] = 0; W[2] = 0; }
        }
        N[0] = L[1] * W[2] - L[2] * W[1];
        N[1] = L[2] * W[0] - L[0] * W[2];
        N[2] = L[0] * W[1] - L[1] * W[0];
        POSE.origin(A[0], A[1], A[2]).axes(W, N, L).scale(width * S, THICK * S, len * S);
        paint(c, PANEL, m);
    }

    /** How thick {@link #sheet} draws: thin cloth by default, wings a little fuller so they read side-on. */
    private static double THICK = .035;

    private static double unit(double[] v) {
        double l = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (l > 1e-9) for (int i = 0; i < 3; i++) v[i] /= l;
        return l;
    }

    private static void gball(FxCanvas c, double x, double y, double z, double r, float alpha, int rgb) {
        if (alpha * ALPHA <= .01f) return;
        FR.at(x, y, z, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(r * S);
        MeshFx.glow(ORB, POSE, Materials.argb(Math.min(1f, alpha * ALPHA), rgb), c.glow());
    }

    private static void hem(FxCanvas c, double y, double r, double tube, int rgb, float a) {
        FR.at(0, y, 0, A);
        Impacts.ring(A[0], A[1], A[2], r * S, tube * S, rgb, a, c.glow());
    }

    private static void frame(Vec3 at, double yawDeg, double s) {
        double yaw = Math.toRadians(yawDeg);
        F[0] = -Math.sin(yaw) * s;
        F[1] = 0;
        F[2] = Math.cos(yaw) * s;
        R[0] = -Math.cos(yaw) * s;
        R[1] = 0;
        R[2] = -Math.sin(yaw) * s;
        U[0] = 0;
        U[1] = s;
        U[2] = 0;
        FR.set(at.x, at.y, at.z, R, U, F);
    }
}
