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
import com.arcaneguilds.world.spirit.ZodiacHost;
import net.minecraft.world.phys.Vec3;

/**
 * Spirit World hosts (S1.4, S1.5; detail pass): the twelve Keepers of the Zodiac Isles, the Head Gardener and the
 * Banquet Steward. Our own designs, cel-shaded with ink outlines like every fx figure, in their own cloth and skin
 * (Materials.Tile.BROCADE to PORCELAIN, painted by tools/art/spirit/make_host_skins.py).
 *
 * <p>Every keeper shares one rig: a long silk under-robe, an open brocade over-robe with gold hems, a sash with
 * hanging tails, a capelet and gold epaulettes, bell sleeves, porcelain hands and a calm porcelain face with eyes of
 * light under a deep hood, and the halo of twelve beads with its own sign's bead lit. Each then wears or holds its
 * sign: the Ram's curled horns and fleece, the Bull's forward horns, the Twins' two orbiting masks, the Crab's shell
 * pauldrons and pincers, the Lion's mane, the Maiden's flower crown and wheat sheaf, the Scales held aloft, the
 * Scorpion's segmented tail over the shoulder, the Archer's bow and quiver, the Sea-Goat's swept horns and fish
 * tail, the Water-Bearer's urn pouring light, and the Fishes circling the waist. The Gardener has a wide straw hat,
 * apron, trowel and watering can; the Steward a tall collar, a tray of goblets and a cloth over the arm.
 */
final class HostFx {
    private HostFx() {}

    private static final FxPose POSE = new FxPose();
    private static final MoveShapes.Frame FR = new MoveShapes.Frame();
    private static final double[] R = new double[3], U = {0, 1, 0}, F = new double[3], A = new double[3], D = new double[3];
    private static final FxMesh BALL = Primitives.sphere(1, 2), ORB = Primitives.sphere(1, 1),
            HORN = Primitives.crystal(1, .3, 6), RING = Primitives.ring(1, .05, 28, 4),
            ROBE = Primitives.prism(12, .38), PANEL = panel();
    private static double S = 1;

    /** A flat cloth panel along +z, width on x, thin on y, slightly wider at the hem. */
    private static FxMesh panel() {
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

    /** One host's cloth: under-robe, over-robe, a second over-robe colour (the Twins), and its accent. */
    private record Look(Material robe, Material over, Material over2, Material trim, Material accent, int colour) {}

    private static final Look[] LOOKS = new Look[ZodiacHost.ROLES];
    private static final Material GOLD = m("gold", Tile.FILIGREE, 0xE6B84E, .55f, .015f),
            SKIN = m("skin", Tile.PORCELAIN, 0xF4E9DD, .7f, .012f),
            WOOL = m("wool", Tile.FLEECE, 0xF3EDE0, .62f, .015f),
            HORNS = m("horn", Tile.BONE, 0xE9DDC2, .55f, .015f),
            DARK_HORN = m("dark_horn", Tile.CHITIN, 0x4A3A30, .5f, .015f),
            STRAW = m("straw", Tile.FLEECE, 0xE6C978, .6f, .015f),
            LINEN = m("linen", Tile.SILK, 0xF6F2EA, .72f, .012f),
            SILVER = m("silver", Tile.STEEL, 0xD8DEE8, .55f, .012f),
            WOOD = m("wood", Tile.EARTH, 0x8A5A34, .55f, .015f),
            CLAY = m("clay", Tile.FILIGREE, 0x7FB6C8, .55f, .015f),
            NIGHT = m("night", Tile.PORCELAIN, 0x3E4486, .6f, .015f);

    private static Material m(String id, Tile tile, int lit, float shadeBy, float outline) {
        return new Material("zodiac_host_" + id, tile, lit, Materials.darken(lit, shadeBy), 0xFFFFFF, 1f, outline);
    }

    private static Look look(int role) {
        if (LOOKS[role] != null) return LOOKS[role];
        int col = ZodiacHost.colour(role);
        int deep = Materials.darken(col, .42f), mid = Materials.darken(col, .7f);
        Material robe = m("robe_" + role, Tile.SILK, deep, .55f, .02f);
        Material over = m("over_" + role, Tile.BROCADE, mid, .55f, .02f);
        Material over2 = role == 2 ? m("over2_" + role, Tile.BROCADE, Materials.darken(col, .3f), .55f, .02f) : over;
        Material accent = switch (role) {
            case 3 -> m("shell_" + role, Tile.CHITIN, col, .5f, .015f);
            case 7 -> m("tail_" + role, Tile.CHITIN, 0xE0B050, .5f, .015f);             // amber against the violet
            case 9, 11 -> m("scales_" + role, Tile.SCALES, col, .5f, .015f);
            case 4 -> m("mane_" + role, Tile.FLEECE, 0xF0A84A, .55f, .015f);
            default -> m("accent_" + role, Tile.SILK, col, .55f, .015f);
        };
        if (role == ZodiacHost.GARDENER) {
            robe = m("robe_" + role, Tile.SILK, 0x6E8C5A, .55f, .02f);
            over = over2 = m("over_" + role, Tile.BROCADE, 0x9DB07E, .55f, .02f);
        }
        return LOOKS[role] = new Look(robe, over, over2, GOLD, accent, col);
    }

    static void draw(FxCanvas c, Vec3 feet, double yawDeg, double age, int role) {
        Look l = look(role);
        S = role == 1 ? 1.22 : role == ZodiacHost.GARDENER ? 1.05 : 1.15;
        frame(feet, yawDeg, S);
        int col = l.colour();
        double h = .1 + .06 * Math.sin(age * .05);                       // they hover a hand's breadth up
        double sway = .03 * Math.sin(age * .04);

        // ---- the under-robe, the open over-robe and its hems ----
        FR.at(0, .05 + h, 0, A);
        FR.dir(0, 1, 0, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.62 * S, .62 * S, 1.62 * S);
        MeshFx.body(ROBE, POSE, l.robe(), c.light(), c.solid());
        MeshFx.outline(ROBE, POSE, MeshFx.outlineWidth(l.robe().outline(), POSE), Materials.INK, c.ink());
        for (int side = -1; side <= 1; side += 2) {
            Material o = side < 0 ? l.over() : l.over2();
            panel(c, o, side * .2, 1.6 + h, .2, side * .14 + sway * side, -1, .1, 1.5, .3);          // front panels
            panel(c, o, side * .36, 1.62 + h, -.04, side * .22, -1, -.05, 1.52, .32);                // sides
            panel(c, l.trim(), side * .1, 1.55 + h, .27, side * .12 + sway * side, -1, .14, 1.42, .05); // gold edge
        }
        panel(c, l.over(), 0, 1.66 + h, -.22, 0, -1, -.16, 1.6, .72);                                  // the back
        hem(c, .14 + h, .66, .06, l.trim().lit(), .95f);
        hem(c, .3 + h, .6, .035, col, .8f);

        // ---- torso, sash, capelet, epaulettes ----
        blob(c, l.over(), 0, 1.48 + h, .02, .34, .3, .24, 0, 0, 1);
        hem(c, 1.17 + h, .37, .05, l.trim().lit(), .95f);
        blob(c, l.trim(), 0, 1.17 + h, .33, .08, .07, .05, 0, 0, 1);                                   // the knot
        for (int side = -1; side <= 1; side += 2)
            panel(c, l.accent(), side * .05, 1.13 + h, .35, side * .1, -1, .12 + sway, .55, .1);          // sash tails
        Material cape = role == 0 || role == 1 ? WOOL : role == 4 ? l.accent() : l.over();
        blob(c, cape, 0, 1.8 + h, -.02, .44, .14, .31, 0, .2, 1);                                         // capelet
        for (int side = -1; side <= 1; side += 2) {
            if (role == 3) {                                                                                // shell pauldrons
                blob(c, l.accent(), side * .4, 1.8 + h, 0, .22, .15, .24, side, .5, 0);
                pincer(c, l.accent(), side * .46, 1.94 + h, .02, side, age);
            } else {
                blob(c, l.trim(), side * .38, 1.79 + h, 0, .14, .07, .15, side, .4, 0);
                for (int k = -1; k <= 1; k++)                                                               // fringe
                    spike(c, l.trim(), side * .5, 1.75 + h, k * .07, side * .3, -1, 0, .12, .018);
            }
        }

        // ---- arms: sleeves widening to bell cuffs, porcelain hands, each pose by what the host holds ----
        double[] left = handAt(role, -1, age, h), right = handAt(role, 1, age, h);
        arm(c, l, -1, left, h);
        arm(c, l, 1, right, h);

        // ---- neck, face, hood ----
        double hy = 2.14 + h;
        cap(c, SKIN, new double[] {0, 1.86 + h, 0}, new double[] {0, hy - .1, .02}, .07);
        blob(c, SKIN, 0, hy, .03, .16, .2, .17, 0, 0, 1);
        for (int side = -1; side <= 1; side += 2) {
            glowBall(c, side * .06, hy + .02, .19, .028, 1f, 0xFFF6DA);                                     // eyes of light
            glowBall(c, side * .06, hy + .02, .18, .05, .3f, col);
            blob(c, SKIN, side * .07, hy + .07, .17, .045, .012, .02, 0, 0, 1);                            // brows
        }
        blob(c, SKIN, 0, hy - .03, .2, .025, .045, .03, 0, -.3, 1);                                         // nose
        glowBall(c, 0, hy + .13, .17, .03, 1f, col);                                                        // brow jewel
        boolean hooded = role != 4 && role != ZodiacHost.GARDENER && role != 5;
        if (hooded) {
            blob(c, l.over(), 0, hy + .05, -.06, .22, .25, .22, 0, .1, 1);                                  // hood
            for (int side = -1; side <= 1; side += 2)
                cap(c, l.trim(), new double[] {side * .17, hy - .12, .1}, new double[] {side * .14, hy + .2, .1}, .022);
            cap(c, l.trim(), new double[] {-.14, hy + .22, .09}, new double[] {.14, hy + .22, .09}, .022);
        }

        sign(c, l, role, age, h, hy, left, right);

        // ---- halo of twelve beads, and stars at the feet ----
        if (role < 12) {
            FR.at(0, 2.42 + h, -.32, A);
            FR.dir(0, 0, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.6 * S).roll(age * .01);
            MeshFx.glow(RING, POSE, Materials.argb(.9f, GOLD.lit()), c.glow());
            for (int k = 0; k < 12; k++) {
                double a = k * Math.PI / 6 + age * .01;
                glowBall(c, Math.cos(a) * .6, 2.42 + h + Math.sin(a) * .6, -.32, k == role ? .085 : .045,
                        k == role ? 1f : .7f, k == role ? col : 0xFFE6B0);
            }
        }
        for (int k = 0; k < 5; k++) {
            double a = age * .03 + k * Math.PI * 2 / 5;
            glowBall(c, Math.cos(a) * .95, .35 + h + .25 * Math.sin(age * .07 + k), Math.sin(a) * .95, .055, .85f,
                    k % 2 == 0 ? col : 0xFFF2C8);
        }
    }

    /** Where each hand rests: clasped at the waist, unless the host holds something. */
    private static double[] handAt(int role, int side, double age, double h) {
        double bob = .02 * Math.sin(age * .06 + side);
        boolean raised = (role == 6 && side > 0) || (role == 10 && side > 0) || (role == 13 && side < 0)
                || (role == 8 && side < 0) || (role == 5 && side < 0) || (role == 12);
        if (!raised) return new double[] {side * .14, 1.12 + h + bob, .36};
        return switch (role) {
            case 6 -> new double[] {.5, 1.92 + h + bob, .3};             // the Scales, held up
            case 10 -> new double[] {.34, 2.0 + h, .05};                 // steadying the urn on the shoulder
            case 13 -> new double[] {-.46, 1.34 + h + bob, .42};          // the tray
            case 8 -> new double[] {-.5, 1.5 + h, .38};                   // the bow hand
            case 5 -> new double[] {-.36, 1.36 + h + bob, .36};           // the sheaf
            default -> new double[] {side * .46, 1.12 + h + bob, .32};    // the Gardener's tools
        };
    }

    private static void arm(FxCanvas c, Look l, int side, double[] hand, double h) {
        double[] sh = {side * .38, 1.74 + h, 0};
        double[] el = {side * .5, (sh[1] + hand[1]) / 2 - .06, (hand[2] + sh[2]) / 2 - .04};
        cap(c, l.over(), sh, el, .1);
        double[] wr = {hand[0] * .92 + el[0] * .08, hand[1] + .02, hand[2] - .05};
        cap(c, l.over(), el, wr, .11);
        double dx = wr[0] - el[0], dy = wr[1] - el[1], dz = wr[2] - el[2];
        blob(c, l.over(), wr[0], wr[1], wr[2], .14, .14, .09, dx, dy, dz);                               // bell cuff
        ring(c, wr[0] + dx * .12, wr[1] + dy * .12, wr[2] + dz * .12, .13, .012, l.trim().lit(), dx, dy, dz);   // gold cuff
        blob(c, SKIN, hand[0], hand[1], hand[2], .065, .075, .06, dx, dy, dz);
    }

    /** Each host's own sign: horns, mane, held things, companions. */
    private static void sign(FxCanvas c, Look l, int role, double age, double h, double hy, double[] lh, double[] rh) {
        int col = l.colour();
        switch (role) {
            case 0 -> {                                                                   // the Ram: curled horns, fleece
                blob(c, WOOL, 0, 1.9 + h, .02, .3, .1, .25, 0, .2, 1);
                for (int side = -1; side <= 1; side += 2) ramHorn(c, side, hy, HORNS);
            }
            case 1 -> {                                                                   // the Bull: forward horns, nose ring
                blob(c, WOOL, 0, 1.9 + h, .0, .36, .12, .28, 0, .2, 1);
                for (int side = -1; side <= 1; side += 2) {
                    cap(c, HORNS, new double[] {side * .15, hy + .14, .02}, new double[] {side * .38, hy + .2, .06}, .055);
                    cap(c, HORNS, new double[] {side * .38, hy + .2, .06}, new double[] {side * .48, hy + .36, .18}, .04);
                    spike(c, HORNS, side * .48, hy + .36, .18, side * .1, .8, .5, .16, .025);
                }
                ring(c, 0, hy - .08, .2, .045, .012, GOLD.lit(), 0, 1, 0);
            }
            case 2 -> {                                                                   // the Twins: two masks orbiting
                for (int k = 0; k < 2; k++) {
                    double a = age * .03 + k * Math.PI;
                    double x = Math.cos(a) * .72, z = Math.sin(a) * .72, y = hy - .05 + .08 * Math.sin(age * .05 + k * 2);
                    Material mask = k == 0 ? SKIN : NIGHT;
                    blob(c, mask, x, y, z, .13, .16, .06, x, 0, z);
                    double nx = x / .72, nz = z / .72;
                    for (int side = -1; side <= 1; side += 2)
                        glowBall(c, x + nx * .05 - nz * side * .05, y + .03, z + nz * .05 + nx * side * .05, .022, 1f,
                                k == 0 ? 0x3A2A10 : 0xFFF2B0);
                }
            }
            case 3 -> { }                                                                 // the Crab: done with the pauldrons
            case 4 -> {                                                                   // the Lion: a great mane
                for (int k = 0; k < 16; k++) {
                    double a = k * Math.PI * 2 / 16;
                    double dx = Math.cos(a), dy = Math.sin(a);
                    spike(c, l.accent(), dx * .1, hy + .04 + dy * .1, -.02, dx, dy, -.35, .36 + (k % 2) * .08, .075);
                }
                blob(c, l.accent(), 0, hy + .02, -.08, .27, .28, .2, 0, 0, 1);
                for (int side = -1; side <= 1; side += 2)                                 // ears
                    blob(c, l.accent(), side * .15, hy + .2, .02, .05, .06, .03, 0, 0, 1);
            }
            case 5 -> {                                                                   // the Maiden: flower crown, wheat
                blob(c, l.over(), 0, hy + .06, -.08, .19, .21, .19, 0, .1, 1);            // braided hair
                cap(c, l.over(), new double[] {0, hy - .05, -.2}, new double[] {0, 1.55 + h, -.28}, .07);
                for (int k = 0; k < 9; k++) {
                    double a = k * Math.PI * 2 / 9 + .2;
                    glowBall(c, Math.cos(a) * .19, hy + .17, Math.sin(a) * .19 + .02, .035, .95f, k % 2 == 0 ? 0xFFFFFF : 0xF8B8D0);
                }
                for (int k = -2; k <= 2; k++) {                                         // the sheaf
                    double[] top = {lh[0] + k * .04, lh[1] + .5, lh[2] + .02 + Math.abs(k) * .01};
                    cap(c, STRAW, new double[] {lh[0], lh[1] - .2, lh[2]}, top, .012);
                    blob(c, STRAW, top[0], top[1], top[2], .025, .07, .025, k * .1, 1, 0);
                }
            }
            case 6 -> {                                                                   // the Scales, held aloft
                double tip = .08 * Math.sin(age * .04);
                double[] post = {rh[0], rh[1] + .42, rh[2]};
                cap(c, GOLD, new double[] {rh[0], rh[1] - .08, rh[2]}, post, .02);
                double[] lA = {post[0] - .3, post[1] + tip, post[2]}, rA = {post[0] + .3, post[1] - tip, post[2]};
                cap(c, GOLD, lA, rA, .016);
                glowBall(c, post[0], post[1] + .04, post[2], .04, 1f, col);
                for (double[] end : new double[][] {lA, rA}) {
                    double[] pan = {end[0], end[1] - .3, end[2]};
                    for (int k = -1; k <= 1; k += 2)
                        cap(c, GOLD, end, new double[] {pan[0] + k * .08, pan[1], pan[2]}, .005);
                    ring(c, pan[0], pan[1], pan[2], .1, .012, GOLD.lit(), 0, 1, 0);
                    blob(c, GOLD, pan[0], pan[1] - .02, pan[2], .1, .025, .1, 0, 1, 0);
                }
            }
            case 7 -> {                                                                   // the Scorpion: a tail over the shoulder
                double px = 0, py = 1.2 + h, pz = -.28;
                for (int k = 0; k < 9; k++) {
                    double t = (k + 1) / 9.0, a = t * Math.PI * .95;
                    double nx = .26 * t, ny = 1.2 + h + Math.sin(a) * 1.15, nz = -.28 - Math.sin(a) * .25 + (1 - Math.cos(a)) * .22;
                    double r = .1 - k * .007;
                    blob(c, l.accent(), nx, ny, nz, r, r * .8, r, nx - px, ny - py, nz - pz);
                    px = nx;
                    py = ny;
                    pz = nz;
                }
                spike(c, l.accent(), px, py, pz, .1, -.6, 1, .24, .04);
                glowBall(c, px + .02, py - .13, pz + .22, .035, 1f, col);
            }
            case 8 -> {                                                                   // the Archer: bow and quiver
                double bx = lh[0] - .03, by = lh[1], bz = lh[2] + .04;
                double[] prev = null;
                for (int k = -4; k <= 4; k++) {
                    double t = k / 4.0;
                    double[] p = {bx - .02, by + t * .62, bz + .14 * (1 - t * t)};
                    if (prev != null) cap(c, WOOD, prev, p, .022 - Math.abs(t) * .006);
                    prev = p;
                }
                FR.at(bx - .02, by, bz, A);
                FR.dir(0, 1, 0, D);
                POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.006 * S, .006 * S, .62 * S);
                MeshFx.glow(ORB, POSE, Materials.argb(.9f, 0xFFF2C8), c.glow());           // the string, faintly lit
                cap(c, WOOD, new double[] {-.18, 1.25 + h, -.27}, new double[] {.16, 1.85 + h, -.3}, .07);
                for (int k = 0; k < 3; k++)
                    panel(c, l.accent(), .14 + k * .03, 1.84 + h, -.29 - k * .02, .25, 1, -.1, .2, .05);
            }
            case 9 -> {                                                                   // the Sea-Goat: swept horns, fish tail
                for (int side = -1; side <= 1; side += 2) {
                    double[] a = {side * .1, hy + .16, 0}, b = {side * .16, hy + .34, -.14}, d = {side * .2, hy + .38, -.36};
                    cap(c, DARK_HORN, a, b, .05);
                    cap(c, DARK_HORN, b, d, .038);
                    spike(c, DARK_HORN, d[0], d[1], d[2], side * .05, -.3, -1, .2, .025);
                }
                double wag = .2 * Math.sin(age * .05);
                double[] base = {0, .3 + h, -.45}, mid = {wag * .5, .25 + h, -.85}, end = {wag, .45 + h, -1.15};
                cap(c, l.accent(), base, mid, .13);
                cap(c, l.accent(), mid, end, .08);
                for (int side = -1; side <= 1; side += 2)
                    panel(c, l.accent(), end[0], end[1], end[2], side * .7 + wag, .6, -.5, .32, .16);
            }
            case 10 -> {                                                                  // the Water-Bearer: an urn pouring light
                double ux = .36, uy = 2.08 + h, uz = -.02;
                blob(c, CLAY, ux, uy, uz, .15, .17, .15, .5, 1, 0);
                cap(c, CLAY, new double[] {ux + .05, uy + .12, uz}, new double[] {ux + .16, uy + .2, uz + .08}, .05);
                ring(c, ux + .17, uy + .21, uz + .09, .06, .015, GOLD.lit(), .5, .4, .4);
                for (int k = 0; k < 10; k++) {
                    double t = ((age * .05 + k / 10.0) % 1.0);
                    double x = ux + .2 + t * .25, y = uy + .2 - t * t * 2.1, z = uz + .12 + t * .2;
                    glowBall(c, x, y, z, .05 + .02 * t, .85f - (float) t * .4f, k % 3 == 0 ? 0xFFFFFF : col);
                }
            }
            case 11 -> {                                                                  // the Fishes, circling
                for (int k = 0; k < 2; k++) {
                    double dir = k == 0 ? 1 : -1;
                    double a = age * .03 * dir + k * Math.PI, y = 1.05 + h + .1 * Math.sin(age * .06 + k);
                    double x = Math.cos(a) * .75, z = Math.sin(a) * .75;
                    double tx = -Math.sin(a) * dir, tz = Math.cos(a) * dir;
                    blob(c, l.accent(), x, y, z, .07, .09, .17, tx, 0, tz);
                    panel(c, l.accent(), x - tx * .15, y, z - tz * .15, -tx, .2 * Math.sin(age * .3 + k), -tz, .16, .14);
                    glowBall(c, x + tx * .12 - tz * .05, y + .03, z + tz * .12 + tx * .05, .018, 1f, 0x102040);
                }
                ring(c, 0, 1.05 + h, 0, .75, .008, col, 0, 1, 0);
            }
            case ZodiacHost.GARDENER -> {                                                // straw hat, apron, trowel, can
                blob(c, STRAW, 0, hy + .14, .0, .5, .04, .5, 0, 1, 0);
                blob(c, STRAW, 0, hy + .2, -.01, .19, .12, .19, 0, 1, 0);
                ring(c, 0, hy + .17, 0, .2, .02, 0x6E8C5A, 0, 1, 0);
                panel(c, LINEN, 0, 1.4 + h, .3, 0, -1, .1, .95, .42);
                cap(c, WOOD, new double[] {rh[0], rh[1], rh[2]}, new double[] {rh[0], rh[1] - .16, rh[2] + .04}, .025);
                spike(c, SILVER, rh[0], rh[1] - .16, rh[2] + .04, 0, -1, .3, .2, .06);
                blob(c, SILVER, lh[0], lh[1] - .18, lh[2], .12, .13, .1, 0, 1, 0);
                spike(c, SILVER, lh[0], lh[1] - .14, lh[2] + .06, -.4, .3, 1, .3, .03);
                cap(c, SILVER, new double[] {lh[0], lh[1] - .02, lh[2] - .08}, new double[] {lh[0], lh[1] + .02, lh[2] + .06}, .015);
            }
            case ZodiacHost.STEWARD -> {                                                 // tall collar, tray, cloth
                for (int side = -1; side <= 1; side += 2)
                    panel(c, l.trim(), side * .12, 1.88 + h, -.08, side * .4, 1, -.3, .36, .2);
                blob(c, SILVER, lh[0], lh[1] + .04, lh[2], .3, .02, .22, 0, 1, 0);
                for (int k = -1; k <= 1; k += 2) {
                    double gx = lh[0] + k * .12, gy = lh[1] + .06, gz = lh[2];
                    cap(c, GOLD, new double[] {gx, gy, gz}, new double[] {gx, gy + .12, gz}, .012);
                    blob(c, GOLD, gx, gy + .17, gz, .05, .05, .05, 0, 1, 0);
                    glowBall(c, gx, gy + .2, gz, .035, .8f, 0xC0304A);
                }
                panel(c, LINEN, rh[0] + .03, rh[1] + .05, rh[2] - .05, 0, -1, .1, .4, .14);
            }
            default -> { }
        }
    }

    /** A ram's horn: a spiral curling back, down and forward by the cheek. */
    private static void ramHorn(FxCanvas c, int side, double hy, Material m) {
        double[] prev = {side * .14, hy + .15, 0};
        for (int k = 1; k <= 9; k++) {
            double t = k / 9.0 * Math.PI * 1.7, r = .17 * (1 - k / 14.0);
            double[] p = {side * (.18 + .03 * k), hy + .02 + Math.cos(t) * r, -.04 - Math.sin(t) * r + k * .006};
            cap(c, m, prev, p, .06 - k * .004);
            prev = p;
        }
    }

    /** A crab's pincer, opening and closing above the shoulder. */
    private static void pincer(FxCanvas c, Material m, double x, double y, double z, int side, double age) {
        double open = .25 + .15 * Math.sin(age * .08 + side);
        cap(c, m, new double[] {x, y, z}, new double[] {x + side * .1, y + .14, z + .05}, .05);
        spike(c, m, x + side * .1, y + .14, z + .05, side * .3, 1, open, .2, .045);
        spike(c, m, x + side * .1, y + .14, z + .05, side * .3, 1, -open, .17, .04);
    }

    // ---- helpers (rig units, scaled by S) ----

    private static void hem(FxCanvas c, double y, double r, double tube, int rgb, float a) {
        FR.at(0, y, 0, A);
        Impacts.ring(A[0], A[1], A[2], r * S, tube * S, rgb, a, c.glow());
    }

    /** A thin ring (solid gold look, drawn as glow) around the axis (ax, ay, az). */
    private static void ring(FxCanvas c, double x, double y, double z, double r, double tube, int rgb, double ax, double ay, double az) {
        FR.at(x, y, z, A);
        FR.dir(ax, ay, az, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(r * S, r * S, Math.max(tube, .01) * S * 4);
        MeshFx.glow(RING, POSE, Materials.argb(.95f, rgb), c.glow());
    }

    private static void glowBall(FxCanvas c, double x, double y, double z, double r, float alpha, int rgb) {
        FR.at(x, y, z, A);
        POSE.origin(A[0], A[1], A[2]).scale(r * S);
        MeshFx.glow(ORB, POSE, Materials.argb(alpha, rgb), c.glow());
    }

    private static void blob(FxCanvas c, Material m, double x, double y, double z, double rx, double ry, double rz,
                             double dx, double dy, double dz) {
        FR.at(x, y, z, A);
        FR.dir(dx, dy, dz, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(rx * S, ry * S, rz * S);
        MeshFx.body(BALL, POSE, m, c.light(), c.solid());
        MeshFx.outline(BALL, POSE, MeshFx.outlineWidth(m.outline(), POSE), Materials.INK, c.ink());
    }

    private static void cap(FxCanvas c, Material m, double[] a, double[] b, double r) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        blob(c, m, (a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2, r, r, len / 2 + r * .45, dx, dy, dz);
    }

    private static void spike(FxCanvas c, Material m, double x, double y, double z, double dx, double dy, double dz,
                              double len, double r) {
        FR.at(x, y, z, A);
        FR.dir(dx, dy, dz, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(r * S / .3, r * S / .3, len * S);
        MeshFx.body(HORN, POSE, m, c.light(), c.solid());
        MeshFx.outline(HORN, POSE, MeshFx.outlineWidth(m.outline(), POSE), Materials.INK, c.ink());
    }

    /** A flat cloth panel hanging from (x, y, z) along (dx, dy, dz), its width across the body. */
    private static void panel(FxCanvas c, Material m, double x, double y, double z, double dx, double dy, double dz,
                              double len, double width) {
        FR.at(x, y, z, A);
        FR.dir(dx, dy, dz, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(flatRoll(D)).scale(width * S, .035 * S, len * S);
        MeshFx.body(PANEL, POSE, m, c.light(), c.solid());
        MeshFx.outline(PANEL, POSE, MeshFx.outlineWidth(m.outline(), POSE), Materials.INK, c.ink());
    }

    private static final double[] W = new double[3];

    /** The roll that turns a flat part so its width runs across the body (see DemonFx.flatRoll). */
    private static double flatRoll(double[] d) {
        double l = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
        if (l < 1e-9) return 0;
        double zx = d[0] / l, zy = d[1] / l, zz = d[2] / l;
        double rx = zz, rz = -zx, rl = Math.sqrt(rx * rx + rz * rz);
        if (rl < 1e-6) {
            rx = 1;
            rz = 0;
            rl = 1;
        }
        rx /= rl;
        rz /= rl;
        double yx = zy * rz, yy = zz * rx - zx * rz, yz = -zy * rx;
        FR.dir(1, 0, 0, W);
        return Math.atan2(W[0] * yx + W[1] * yy + W[2] * yz, W[0] * rx + W[2] * rz);
    }

    private static void frame(Vec3 at, double yawDeg, double s) {
        double yaw = Math.toRadians(yawDeg);
        F[0] = -Math.sin(yaw) * s;
        F[1] = 0;
        F[2] = Math.cos(yaw) * s;
        R[0] = -Math.cos(yaw) * s;
        R[1] = 0;
        R[2] = -Math.sin(yaw) * s;
        U[1] = s;
        FR.set(at.x, at.y, at.z, R, U, F);
    }
}
