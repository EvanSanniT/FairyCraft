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
import com.arcaneguilds.world.tartaros.GateBossRules;
import net.minecraft.world.phys.Vec3;

/**
 * Tartaros T1.4: the gate demons' bodies, our own designs, cel-shaded with ink outlines like every figure in the fx
 * pass, in their own skins (Materials.Tile.HIDE to FILIGREE, painted by tools/art/tartaros/make_demon_skins.py).
 *
 * <p>Every demon shares one rig: clawed digitigrade legs, a layered torso with chest, belly, shoulder plates and a
 * ridged spine, a horned head with a brow, a jaw of teeth and burning eyes, jointed arms with clawed fingers. Each
 * keeper then has its own build and marks:
 * <ul>
 *   <li>Bomb Demon: a cracked ember hide, a furnace in its chest, fuse horns with lit tips, a belt of bombs and orbs
 *       of fire round its hands, a great bomb swelling overhead while it marks.</li>
 *   <li>Storm Demon: lean, slate hide veined with light, a crest of spikes, a tail tipped with a spark, arcs between
 *       its horns and a ring of storm overhead.</li>
 *   <li>Winged Demon: bone-white and long-limbed, a masked face, great wings in two rows of feathers on bone arms.</li>
 *   <li>Soul-Eater: a ragged shroud and hood over bare sinew, a glowing maw in its chest ringed with teeth, shades
 *       circling it and a soul lantern on a chain.</li>
 *   <li>Many-Armed Demon: chitin-armoured, broad, six arms each holding a blade, four eyes, an iron collar.</li>
 *   <li>Underworld King: the tallest, a dark mantle trimmed in gold over armoured hide, great swept horns, a spiked
 *       gold crown, a long tail and a burning ring behind its head.</li>
 * </ul>
 * It rears up and spreads its arms while it marks a Curse, and its eyes and glows run red-hot once enraged.
 */
final class DemonFx {
    private DemonFx() {}

    private static final FxPose POSE = new FxPose();
    private static final MoveShapes.Frame FR = new MoveShapes.Frame();
    private static final double[] R = new double[3], U = {0, 1, 0}, F = new double[3], A = new double[3], D = new double[3];
    private static final FxMesh BALL = Primitives.sphere(1, 2), ORB = Primitives.sphere(1, 1),
            HORN = Primitives.crystal(1, .3, 6), BLADE = Primitives.blade(1, .22, .05),
            RING = Primitives.ring(1, .05, 28, 4),
            ROBE = Primitives.prism(10, .4), RAG = feather();

    /** A flat feather (or rag): along +z, width on x, thin on y. */
    private static FxMesh feather() {
        var b = new FxMesh.Builder();
        double[][] v = {{0, 0, 0}, {-.5, 0, .3}, {-.42, 0, .78}, {-.15, 0, .92}, {0, 0, 1}, {.15, 0, .92}, {.42, 0, .78}, {.5, 0, .3}};
        int n = v.length;
        int[] top = new int[n], bot = new int[n];
        for (int i = 0; i < n; i++) {
            top[i] = b.vertex(v[i][0], .5, v[i][2]);
            bot[i] = b.vertex(v[i][0], -.5, v[i][2]);
        }
        for (int i = 1; i < n - 1; i++) b.face(top[0], top[i], top[i + 1]).face(bot[0], bot[i + 1], bot[i]);
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            b.face(top[i], bot[i], bot[j]).face(top[i], bot[j], top[j]);
        }
        return b.build();
    }
    private static double S = 1;

    /** One kind's look: skin tile and colour, armour, horn, accent glow, and the bone of its teeth and claws. */
    private record Look(Material skin, Material plate, Material horn, Material bone, Material cloth, double scale) {}

    private static final Look[] LOOKS = new Look[GateBossRules.KINDS];

    private static Material m(String id, Tile tile, int lit, float shadeBy, float outline) {
        return new Material("gate_demon_" + id, tile, lit, Materials.darken(lit, shadeBy), 0xFFFFFF, 1f, outline);
    }

    private static Look look(int kind) {
        if (LOOKS[kind] != null) return LOOKS[kind];
        Material bone = m("bone", Tile.BONE, 0xEDE3C8, .55f, .015f);
        Material horn = m("horn", Tile.CHITIN, 0x2A2026, .45f, .02f);
        LOOKS[kind] = switch (kind) {
            case GateBossRules.BOMB -> new Look(m("bomb_skin", Tile.EMBER, 0x9A4220, .45f, .02f),
                    m("bomb_plate", Tile.CHITIN, 0x3A2420, .5f, .02f), m("bomb_horn", Tile.CHITIN, 0x231512, .45f, .02f),
                    bone, null, 1.5);
            case GateBossRules.STORM -> new Look(m("storm_skin", Tile.STORMHIDE, 0x4A6A8C, .45f, .02f),
                    m("storm_plate", Tile.CHITIN, 0x26364A, .5f, .02f), horn, bone, null, 1.45);
            case GateBossRules.WINGED -> new Look(m("wing_skin", Tile.BONE, 0xE4DAC2, .6f, .02f),
                    m("wing_plate", Tile.CHITIN, 0xB9AC90, .55f, .02f), m("wing_horn", Tile.CHITIN, 0x3A3430, .45f, .02f),
                    bone, m("wing_feather", Tile.FEATHERS, 0xF2ECDD, .6f, .015f), 1.45);
            case GateBossRules.SOUL -> new Look(m("soul_skin", Tile.SINEW, 0x2F6A60, .45f, .02f),
                    m("soul_plate", Tile.CHITIN, 0x1C2E2C, .5f, .02f), horn, bone,
                    m("soul_shroud", Tile.SHROUD, 0x1E2C2E, .5f, .02f), 1.5);
            case GateBossRules.ARMS -> new Look(m("arms_skin", Tile.HIDE, 0x5C5C6E, .45f, .02f),
                    m("arms_plate", Tile.CHITIN, 0x7A7A8E, .5f, .02f), horn, bone, null, 1.55);
            case GateBossRules.FROST -> new Look(m("frost_skin", Tile.ICE, 0x7FA8D0, .5f, .02f),
                    m("frost_plate", Tile.CHITIN, 0xD8EEFF, .6f, .02f), m("frost_horn", Tile.ICE, 0xBFE8FF, .55f, .02f),
                    bone, null, 1.5);
            case GateBossRules.THORN -> new Look(m("thorn_skin", Tile.HIDE, 0x5A2630, .45f, .02f),
                    m("thorn_plate", Tile.CHITIN, 0x341418, .5f, .02f), m("thorn_horn", Tile.CHITIN, 0x24100F, .45f, .02f),
                    bone, m("thorn_vine", Tile.SHROUD, 0x3E6A2C, .5f, .015f), 1.5);
            case GateBossRules.PLAGUE -> new Look(m("plague_skin", Tile.SINEW, 0x667E3C, .45f, .02f),
                    m("plague_plate", Tile.CHITIN, 0x3A4626, .5f, .02f), m("plague_horn", Tile.BONE, 0xC9C39A, .5f, .02f),
                    bone, m("plague_rags", Tile.SHROUD, 0x4A5230, .5f, .02f), 1.45);
            case GateBossRules.NECRO -> new Look(m("necro_skin", Tile.BONE, 0xD6CCB2, .55f, .02f),
                    m("necro_plate", Tile.CHITIN, 0x2C2444, .5f, .02f), m("necro_horn", Tile.CHITIN, 0x1A1426, .45f, .02f),
                    bone, m("necro_robe", Tile.SHROUD, 0x2A2240, .5f, .02f), 1.6);
            default -> new Look(m("king_skin", Tile.HIDE, 0x6A1A26, .4f, .02f),
                    m("king_plate", Tile.CHITIN, 0x2A1418, .5f, .02f), m("king_horn", Tile.CHITIN, 0x140C10, .4f, .02f),
                    bone, m("king_mantle", Tile.SHROUD, 0x22101A, .5f, .02f), 1.95);
        };
        return LOOKS[kind];
    }

    private static final Material GOLD = m("gold", Tile.FILIGREE, 0xE0B04A, .55f, .015f),
            IRON = m("iron", Tile.IRON, 0x8C8C9C, .55f, .015f),
            BOMB = m("bomb", Tile.IRON, 0x2A2A30, .5f, .02f);

    static void draw(FxCanvas c, Vec3 feet, double yawDeg, double age, int kind, boolean marking, boolean enraged,
                     boolean hurt) {
        Look l = look(kind);
        S = l.scale();
        frame(feet, yawDeg, S);
        int glow = GateBossRules.COLOURS[kind];
        int eye = enraged ? 0xFF3A1A : glow;
        float hot = hurt ? 1f : enraged ? .95f : .8f;
        boolean king = kind == GateBossRules.KING, winged = kind == GateBossRules.WINGED, soul = kind == GateBossRules.SOUL,
                arms = kind == GateBossRules.ARMS, storm = kind == GateBossRules.STORM, bomb = kind == GateBossRules.BOMB,
                frost = kind == GateBossRules.FROST, thorn = kind == GateBossRules.THORN,
                plague = kind == GateBossRules.PLAGUE, necro = kind == GateBossRules.NECRO;
        double breathe = .03 * Math.sin(age * .08);
        double rear = marking ? .16 : 0, lean = marking ? -.04 : .16;
        double bulk = arms ? 1.18 : plague ? 1.12 : storm || necro ? .86 : winged ? .9 : 1;   // broad or lean

        // ---- legs: thigh, shin, ankle, a clawed foot ----
        for (int side = -1; side <= 1; side += 2) {
            double sx = side * .3 * bulk;
            double[] hip = {sx, 1.0, 0}, knee = {side * .36 * bulk, .6, .2}, ankle = {side * .34 * bulk, .24, -.12};
            cap(c, l.skin(), hip, knee, .17 * bulk);
            cap(c, l.skin(), knee, ankle, .12 * bulk);
            blob(c, l.plate(), knee[0], knee[1] + .02, knee[2] + .06, .11 * bulk, .1, .1, 0, 0, 1);          // knee guard
            spike(c, l.horn(), knee[0], knee[1], knee[2] + .08, 0, .3, 1, .22, .05);
            cap(c, l.skin(), ankle, new double[] {side * .34 * bulk, .07, .1}, .09);
            blob(c, l.skin(), side * .34 * bulk, .07, .16, .13, .07, .2, 0, 0, 1);
            for (int t = -1; t <= 1; t++)
                spike(c, l.bone(), side * .34 * bulk + t * .07, .05, .34, t * .25, -.25, 1, .2, .035);
            spike(c, l.bone(), side * .34 * bulk, .1, -.18, 0, -.3, -1, .16, .03);                     // dewclaw
        }

        // ---- the torso: pelvis, belly, chest, pecs, shoulder plates, a ridged spine ----
        double chestY = 1.6 + breathe + rear;
        blob(c, l.plate(), 0, 1.0, 0, .36 * bulk, .16, .27, 0, 0, 1);                                    // hips
        blob(c, l.skin(), 0, 1.24, lean * .3 + .02, .3 * bulk, .2, .24, 0, 1, lean);                     // belly
        blob(c, l.skin(), 0, chestY, lean * .55, .52 * bulk, .4, .36, 0, .3, lean);                       // chest
        for (int side = -1; side <= 1; side += 2) {
            blob(c, l.skin(), side * .22 * bulk, chestY + .02, .25 + lean * .55, .2 * bulk, .17, .12, side * .3, 0, 1);   // pecs
            blob(c, l.plate(), side * .5 * bulk, chestY + .26, lean * .4, .24, .16, .24, side, .6, 0);   // pauldron
            for (int k = 0; k < (king || arms ? 3 : 2); k++)
                spike(c, l.horn(), side * (.55 + k * .06) * bulk, chestY + .36, (k - .5) * .14 + lean * .4,
                        side * .55, 1, -.1, .32 - k * .06, .06);
        }
        for (int k = 0; k < 5; k++)                                                                        // spine ridge
            spike(c, l.horn(), 0, 1.15 + k * .2 + rear * k * .25, -.22 - (k == 2 ? .06 : 0) + lean * .3 * k / 4,
                    0, .5, -1, .22 + (k % 2) * .08, .05);
        if (!bomb && !soul && !plague && !necro) {                                                        // belly plates
            for (int k = 0; k < 3; k++)
                blob(c, l.plate(), 0, 1.16 + k * .12, .2 + lean * .3, .17 * bulk - k * .02, .05, .06, 0, 0, 1);
        }

        // ---- the head: neck, skull, brow, jaw and teeth, eyes, horns ----
        double hy = 2.12 + breathe + rear * 1.4, hz = .24 + lean;
        cap(c, l.skin(), new double[] {0, chestY + .3, lean * .5}, new double[] {0, hy - .12, hz - .08}, .13);
        blob(c, l.skin(), 0, hy, hz, .24, .23, .27, 0, 0, 1);                                                // cranium
        blob(c, l.plate(), 0, hy + .09, hz + .12, .25, .07, .14, 0, -.2, 1);                                 // brow
        double jawOpen = marking ? .12 : .03 + .02 * Math.sin(age * .11);
        blob(c, l.skin(), 0, hy - .15 - jawOpen, hz + .14, .19, .08, .18, 0, -.3, 1);                        // jaw
        for (int t = -2; t <= 2; t++) {
            if (t == 0) continue;
            spike(c, l.bone(), t * .06, hy - .06, hz + .28, 0, -1, .2, .09 + (Math.abs(t) == 2 ? .04 : 0), .022);   // fangs
            spike(c, l.bone(), t * .06, hy - .2 - jawOpen, hz + .28, 0, 1, .2, .06, .018);
        }
        if (jawOpen > .06) glowBall(c, 0, hy - .1 - jawOpen / 2, hz + .22, .08, .9f, eye);                   // a lit throat
        int eyes = arms ? 2 : 1;
        for (int row = 0; row < eyes; row++)
            for (int side = -1; side <= 1; side += 2) {
                double ex = side * (.1 + row * .03), ey = hy + .03 - row * .1;
                glowBall(c, ex, ey, hz + .26 - row * .02, .05 - row * .012, 1f, eye);
                glowBall(c, ex, ey, hz + .25, .09 - row * .02, .25f, eye);                                    // a halo
            }
        if (winged) {                                                                                         // a bone mask
            blob(c, l.bone(), 0, hy + .02, hz + .2, .2, .2, .08, 0, 0, 1);
            spike(c, l.bone(), 0, hy - .04, hz + .27, 0, -.6, 1, .32, .07);                                // the beak
        }
        if (soul || necro) blob(c, l.cloth(), 0, hy + .06, hz - .04, .33, .33, .34, 0, .2, 1);             // the hood
        for (int side = -1; side <= 1; side += 2) {
            double len = king ? 1.05 : storm ? .45 : arms ? .5 : .7;
            double[] dir = king ? new double[] {side * .8, .55, -.5} : bomb ? new double[] {side * .3, 1, .25}
                    : new double[] {side * .55, .8, -.35};
            curvedHorn(c, l.horn(), side * .15, hy + .15, hz - .02, dir, len, king ? .12 : .085, side, king);
            if (bomb) glowBall(c, side * .15 + dir[0] * len * .9, hy + .15 + dir[1] * len * .9, hz + dir[2] * len * .9,
                    .06 + .015 * Math.sin(age * .6 + side), hot, 0xFFC04A);                                   // lit fuses
        }
        if (storm) {                                                                                          // the crest
            for (int k = -3; k <= 3; k++)
                spike(c, l.horn(), k * .07, hy + .2, hz - .1 - Math.abs(k) * .05, k * .12, 1, -.5, .5 - Math.abs(k) * .06, .04);
        }

        // ---- arms: shoulder, elbow, forearm, hand, three claws (six arms for the Many-Armed Demon) ----
        int pairs = arms ? 3 : 1;
        for (int k = 0; k < pairs; k++) {
            double y0 = chestY + .2 - k * .26;
            double swing = Math.sin(age * .1 + k * 1.3) * .2 + (marking ? .55 : 0);
            for (int side = -1; side <= 1; side += 2) {
                double reach = (.72 + k * .1) * bulk;
                double[] sh = {side * .5 * bulk, y0, lean * .4};
                double[] el = {side * reach, y0 - .38 + swing * .35, .18 + swing * .3};
                double[] wr = {side * (reach + .1), y0 - .86 + swing, .42 + swing * .45};
                cap(c, l.skin(), sh, el, .13 * (k == 0 ? 1 : .85) * bulk);
                cap(c, l.skin(), el, wr, .1 * (k == 0 ? 1 : .85) * bulk);
                spike(c, l.horn(), el[0], el[1], el[2] - .06, side * .3, -.2, -1, .2, .045);               // elbow spur
                blob(c, l.plate(), (el[0] + wr[0]) / 2, (el[1] + wr[1]) / 2, (el[2] + wr[2]) / 2 + .03,
                        .1, .1, .17, wr[0] - el[0], wr[1] - el[1], wr[2] - el[2]);                         // bracer
                blob(c, l.skin(), wr[0], wr[1] - .05, wr[2] + .04, .1, .08, .11, 0, -1, .3);                 // hand
                for (int f = -1; f <= 1; f++)
                    spike(c, l.bone(), wr[0] + f * .05, wr[1] - .1, wr[2] + .08, f * .2, -1, .6, .2, .028);
                if (arms) {                                                                                  // a blade
                    FR.at(wr[0], wr[1] - .08, wr[2] + .1, A);
                    FR.dir(side * .15, -.25 + (k - 1) * .3, 1, D);
                    POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(S * .9, S * .9, S * (.95 - k * .1));
                    MeshFx.body(BLADE, POSE, IRON, c.light(), c.solid());
                    MeshFx.outline(BLADE, POSE, MeshFx.outlineWidth(IRON.outline(), POSE), Materials.INK, c.ink());
                }
            }
        }

        // ---- tails ----
        if (bomb || storm || king) {
            double[] prev = {0, 1.02, -.22};
            int segs = king ? 6 : 5;
            for (int k = 1; k <= segs; k++) {
                double t = k / (double) segs, sway = Math.sin(age * .07 - k * .6) * .25 * t;
                double[] next = {sway, 1.0 - t * .75 + t * t * .3, -.22 - t * (king ? 1.6 : 1.2)};
                cap(c, l.skin(), prev, next, .1 * (1 - t * .7));
                if (k % 2 == 0) spike(c, l.horn(), next[0], next[1] + .05, next[2], 0, 1, -.4, .14, .03);
                prev = next;
            }
            if (storm) glowBall(c, prev[0], prev[1], prev[2], .12 + .03 * Math.sin(age * .9), 1f, 0xE9FBFF);
            else spike(c, l.horn(), prev[0], prev[1], prev[2], 0, -.3, -1, .3, .06);
        }

        // ---- each keeper's own marks ----
        switch (kind) {
            case GateBossRules.BOMB -> {
                glowBall(c, 0, chestY + .02, .3 + lean * .55, .15 + .02 * Math.sin(age * .2), hot, 0xFF8A2A);   // furnace
                glowBall(c, 0, chestY + .02, .32 + lean * .55, .25, .3f, 0xFF5A1F);
                for (int k = 0; k < 6; k++) {                                                                // belt of bombs
                    double a = k * Math.PI / 3 + .3;
                    blob(c, BOMB, Math.sin(a) * .36, 1.08, Math.cos(a) * .28, .09, .09, .09, 0, 0, 1);
                    glowBall(c, Math.sin(a) * .36, 1.19, Math.cos(a) * .28, .025, hot, 0xFFC04A);
                }
                for (int k = 0; k < 4; k++) {                                                                // orbs of fire
                    double a = age * .09 + k * Math.PI / 2, r = marking ? 1.35 : 1.05;
                    glowBall(c, Math.cos(a) * r, 1.3 + .3 * Math.sin(age * .13 + k), Math.sin(a) * r + .2,
                            marking ? .2 : .14, hot, k % 2 == 0 ? 0xFFB347 : 0xFF5A1F);
                }
                if (marking) {
                    glowBall(c, 0, hy + 1 + .1 * Math.sin(age * .3), hz - .2, .36 + .05 * Math.sin(age * .6), .95f, 0xFFD27A);
                    glowBall(c, 0, hy + 1, hz - .2, .55, .25f, 0xFF7A2E);
                }
            }
            case GateBossRules.STORM -> {
                FR.at(0, hy + .8, hz - .2, A);
                Impacts.ring(A[0], A[1], A[2], (.75 + .1 * Math.sin(age * .5)) * S, .045 * S, glow, hot, c.glow());
                for (int k = 0; k < 4; k++) {                                                              // arcs and sparks
                    double a = age * .7 + k * 1.6;
                    glowBall(c, Math.cos(a) * .75, hy + .8 + .1 * Math.sin(age * 1.3 + k), hz - .2 + Math.sin(a) * .75,
                            .07, 1f, 0xE9FBFF);
                }
                if ((int) (age / 3) % 3 != 0) arc(c, -.45, hy + .55, hz - .2, .45, hy + .55, hz - .2, age, glow);
                for (int k = 0; k < 6; k++) {
                    double a = age * .2 + k;
                    glowBall(c, Math.sin(a * 1.7) * .5, 1 + (k % 3) * .4, Math.cos(a) * .4, .03, .9f, 0xBFEFFF);
                }
            }
            case GateBossRules.WINGED -> {
                double beat = Math.sin(age * (marking ? .32 : .1)) * .3;
                for (int side = -1; side <= 1; side += 2) {
                    double[] root = {side * .32, chestY + .22, -.28};
                    double[] elbow = {side * 1.1, chestY + .75 + beat * .6, -.6};
                    double[] tip = {side * 2.1, chestY + .55 + beat, -.5};
                    cap(c, l.plate(), root, elbow, .07);
                    cap(c, l.plate(), elbow, tip, .05);
                    spike(c, l.horn(), tip[0], tip[1], tip[2], side, .2, 0, .3, .05);
                    for (int f = 0; f < 8; f++) {                                                         // long feathers
                        double t = f / 7.0;
                        double fx = elbow[0] + (tip[0] - elbow[0]) * t, fy = elbow[1] + (tip[1] - elbow[1]) * t;
                        double fz = elbow[2] + (tip[2] - elbow[2]) * t;
                        feather(c, l.cloth(), fx, fy, fz, side * (.2 + t * .6), -1, -.15, 1.5 - t * .5, .26);
                    }
                    for (int f = 0; f < 5; f++) {                                                         // coverts
                        double t = f / 4.0;
                        feather(c, l.skin(), root[0] + (elbow[0] - root[0]) * t, root[1] + (elbow[1] - root[1]) * t,
                                root[2] + (elbow[2] - root[2]) * t, side * .3, -1, -.1, .75, .22);
                    }
                }
            }
            case GateBossRules.SOUL -> {
                // the shroud hanging from the shoulders in ragged strips
                for (int k = 0; k < 9; k++) {
                    double a = Math.PI * (.15 + k * .085) * 2 - Math.PI * .65;
                    double sway = Math.sin(age * .06 + k) * .12;
                    feather(c, l.cloth(), Math.sin(a) * .5, chestY + .3, Math.cos(a) * .38 - .05,
                            Math.sin(a) * .25 + sway, -1, Math.cos(a) * .2 - .15, 1.3 + (k % 3) * .2, .3);
                }
                glowBall(c, 0, chestY - .05, .34 + lean * .55, marking ? .3 : .2, hot, glow);              // the maw
                glowBall(c, 0, chestY - .05, .36 + lean * .55, .4, .22f, glow);
                for (int t = 0; t < 10; t++) {                                                               // ringed with teeth
                    double a = t * Math.PI / 5;
                    spike(c, l.bone(), Math.cos(a) * .26, chestY - .05 + Math.sin(a) * .26, .36 + lean * .55,
                            -Math.cos(a), -Math.sin(a), .5, .12, .025);
                }
                for (int k = 0; k < 6; k++) {                                                                // shades
                    double a = age * .05 + k * Math.PI / 3, r = 1.3;
                    double sx = Math.cos(a) * r, sy = 1 + .4 * Math.sin(age * .07 + k), sz = Math.sin(a) * r;
                    glowBall(c, sx, sy, sz, .1, .65f, glow);
                    glowBall(c, sx - Math.cos(a + .3) * .2, sy - .15, sz - Math.sin(a + .3) * .2, .06, .35f, glow);
                }
                double lx = .95, ly = .95 + .05 * Math.sin(age * .1);                                       // soul lantern
                for (int k = 0; k < 4; k++) blob(c, IRON, lx, ly + .2 + k * .1, .45, .02, .045, .02, 0, 1, 0);
                glowBall(c, lx, ly, .45, .13, .95f, 0xB6FFF0);
                blob(c, IRON, lx, ly + .14, .45, .1, .03, .1, 0, 0, 1);
            }
            case GateBossRules.ARMS -> {
                FR.at(0, chestY + .36, lean * .5, A);                                                       // iron collar
                Impacts.ring(A[0], A[1], A[2], .34 * S, .07 * S, 0x8C8C9C, .9f, c.glow());
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI / 4;
                    spike(c, IRON, Math.cos(a) * .34, chestY + .36, Math.sin(a) * .34 + lean * .5, Math.cos(a), .4, Math.sin(a), .16, .035);
                }
            }
            case GateBossRules.FROST -> {
                for (int side = -1; side <= 1; side += 2)                                                     // ice shards
                    for (int k = 0; k < 4; k++)
                        spike(c, l.horn(), side * (.3 + k * .08), chestY + .3 - k * .12, -.2 - k * .04, side * (.4 + k * .1), 1, -.6,
                                .45 - k * .07, .07);
                for (int k = 0; k < 7; k++) {                                                                   // a crown of icicles
                    double a = k * Math.PI * 2 / 7;
                    spike(c, l.horn(), Math.cos(a) * .2, hy + .18, hz - .02 + Math.sin(a) * .2, Math.cos(a) * .2, 1,
                            Math.sin(a) * .2, k % 2 == 0 ? .3 : .2, .035);
                }
                glowBall(c, 0, hy - .12, hz + .32, marking ? .14 : .07, .8f, 0xDFF6FF);                       // frost breath
                for (int k = 0; k < 6; k++) {                                                                   // hail circling
                    double a = age * .06 + k * Math.PI / 3, r = marking ? 1.4 : 1.1;
                    glowBall(c, Math.cos(a) * r, 1.2 + .4 * Math.sin(age * .09 + k), Math.sin(a) * r, .07, .9f, 0xE8F8FF);
                }
            }
            case GateBossRules.THORN -> {
                for (int side = -1; side <= 1; side += 2)                                                     // vines up the limbs
                    for (int k = 0; k < 6; k++) {
                        double t = k / 5.0, a = t * Math.PI * 3 + side;
                        double[] p = {side * (.3 + .15 * Math.cos(a)), .2 + t * 1.6, .15 * Math.sin(a)};
                        double[] q = {side * (.3 + .15 * Math.cos(a + .9)), .2 + (t + .18) * 1.6, .15 * Math.sin(a + .9)};
                        cap(c, l.cloth(), p, q, .04);
                        spike(c, l.horn(), q[0], q[1], q[2], side, .3, .4, .12, .02);
                    }
                for (int k = 0; k < 10; k++) {                                                                  // thorns on the back
                    double a = (k - 4.5) * .3;
                    spike(c, l.horn(), Math.sin(a) * .4, chestY - .2 + (k % 3) * .2, -.25, Math.sin(a), .5, -1, .24, .04);
                }
                for (int k = 0; k < 3; k++)                                                                     // roses
                    glowBall(c, (k - 1) * .3, chestY + .35 - Math.abs(k - 1) * .08, .1, .06, .95f, 0xE0405E);
                for (int k = 0; k < 8; k++) {                                                                   // roots into the dais
                    double a = k * Math.PI / 4;
                    cap(c, l.cloth(), new double[] {Math.cos(a) * .3, .08, Math.sin(a) * .3},
                            new double[] {Math.cos(a) * 1.1, .03, Math.sin(a) * 1.1}, .05);
                }
            }
            case GateBossRules.PLAGUE -> {
                blob(c, l.skin(), 0, 1.26, .12 + lean * .3, .38, .3, .32, 0, 0, 1);                           // a swollen belly
                for (int k = 0; k < 7; k++) {                                                                   // boils
                    double a = k * 1.7, y = 1.1 + (k % 4) * .2;
                    glowBall(c, Math.sin(a) * .34, y, .22 + Math.cos(a) * .15, .05, hot, glow);
                }
                for (int k = 0; k < 7; k++) {                                                                   // rags
                    double a = Math.PI * (k - 3) * .12;
                    feather(c, l.cloth(), Math.sin(a) * .45, chestY + .25, -.15 + Math.cos(a) * .1,
                            Math.sin(a) * .3, -1, -.2, 1.1 + (k % 2) * .25, .26);
                }
                spike(c, l.horn(), 0, hy - .04, hz + .25, 0, -.4, 1, .38, .08);                                 // a beaked mask
                double cx = -.95, cy = .9 + .1 * Math.sin(age * .12);                                           // a censer
                for (int k = 0; k < 4; k++) blob(c, IRON, cx, cy + .2 + k * .1, .45, .02, .045, .02, 0, 1, 0);
                blob(c, IRON, cx, cy, .45, .12, .1, .12, 0, 1, 0);
                for (int k = 0; k < 5; k++) {                                                                   // its smoke
                    double t = ((age * .03 + k * .2) % 1.0);
                    glowBall(c, cx + Math.sin(age * .1 + k) * .2 * t, cy + .2 + t * 1.2, .45, .08 + t * .1, .6f * (1 - (float) t), glow);
                }
            }
            case GateBossRules.NECRO -> {
                FR.at(0, .05, -.05, A);                                                                          // a long robe
                FR.dir(0, 1, 0, D);
                POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.62 * S, .5 * S, 1.6 * S);
                MeshFx.body(ROBE, POSE, l.cloth(), c.light(), c.solid());
                MeshFx.outline(ROBE, POSE, MeshFx.outlineWidth(l.cloth().outline(), POSE), Materials.INK, c.ink());
                for (int k = 0; k < 4; k++)                                                                     // ribs
                    for (int side = -1; side <= 1; side += 2)
                        cap(c, l.bone(), new double[] {side * .04, chestY + .15 - k * .1, .3 + lean * .5},
                                new double[] {side * .26, chestY + .1 - k * .1, .2 + lean * .5}, .025);
                glowBall(c, 0, chestY - .05, .22 + lean * .5, .09, hot, glow);                                  // a heart of grave-light
                double sx = .95;                                                                                 // the staff
                cap(c, l.horn(), new double[] {sx, .05, .35}, new double[] {sx, 2.35, .35}, .035);
                blob(c, l.bone(), sx, 2.48, .35, .13, .14, .14, 0, 0, 1);                                        // its skull
                for (int side = -1; side <= 1; side += 2) glowBall(c, sx + side * .045, 2.5, .47, .03, 1f, glow);
                FR.at(sx, 2.48, .35, A);
                Impacts.ring(A[0], A[1], A[2], .22 * S, .02 * S, glow, hot, c.glow());
                for (int k = 0; k < 4; k++) {                                                                   // wandering skulls
                    double a = age * .04 + k * Math.PI / 2, r = marking ? 1.5 : 1.2;
                    double x = Math.cos(a) * r, y = 1.6 + .3 * Math.sin(age * .08 + k), z = Math.sin(a) * r;
                    blob(c, l.bone(), x, y, z, .1, .1, .11, -Math.sin(a), 0, Math.cos(a));
                    glowBall(c, x, y, z, .16, .25f, glow);
                }
                blob(c, l.plate(), -.75, 1.5 + .06 * Math.sin(age * .07), .45, .18, .04, .13, 0, 1, .3);         // a floating grimoire
                glowBall(c, -.75, 1.56 + .06 * Math.sin(age * .07), .45, .07, .8f, glow);
            }
            default -> {
                // the King: a mantle, gold trim, a spiked crown, the burning ring
                FR.at(0, .05, -.12, A);
                FR.dir(0, 1, 0, D);
                POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.7 * S, .55 * S, 1.85 * S);
                MeshFx.body(ROBE, POSE, l.cloth(), c.light(), c.solid());
                MeshFx.outline(ROBE, POSE, MeshFx.outlineWidth(l.cloth().outline(), POSE), Materials.INK, c.ink());
                for (int side = -1; side <= 1; side += 2) {
                    blob(c, GOLD, side * .52, chestY + .32, lean * .4, .17, .05, .2, side, .5, 0);
                    feather(c, l.cloth(), side * .5, chestY + .3, -.2, side * .35, -1, -.3, 1.75, .55);    // cape wings
                }
                FR.at(0, .1, -.12, A);
                Impacts.ring(A[0], A[1], A[2], .72 * S, .05 * S, 0xE0B04A, .9f, c.glow());
                FR.at(0, hy + .17, hz - .02, A);
                Impacts.ring(A[0], A[1], A[2], .22 * S, .04 * S, 0xE0B04A, 1f, c.glow());
                for (int k = 0; k < 9; k++) {
                    double a = k * Math.PI * 2 / 9;
                    spike(c, GOLD, Math.cos(a) * .22, hy + .17, hz - .02 + Math.sin(a) * .22, Math.cos(a) * .25, 1,
                            Math.sin(a) * .25, k % 2 == 0 ? .34 : .22, .04);
                }
                glowBall(c, 0, hy + .3, hz + .2, .05, 1f, eye);                                             // a crown jewel
                FR.at(0, hy + .6, hz - .45, A);
                FR.dir(0, 0, 1, D);
                POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.85 * S).roll(age * .02);
                MeshFx.glow(RING, POSE, Materials.argb(hot, glow), c.glow());
                POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.62 * S).roll(-age * .03);
                MeshFx.glow(RING, POSE, Materials.argb(hot * .7f, 0xFF9A3A), c.glow());
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI / 4 + age * .02;
                    glowBall(c, Math.cos(a) * .85, hy + .6 + Math.sin(a) * .85, hz - .45, .05, hot, 0xFF9A3A);
                }
            }
        }

        // the Curse sigil on the floor while it marks one, and a dim aura at the feet always
        FR.at(0, .06, 0, A);
        if (marking) {
            Impacts.ring(A[0], A[1], A[2], (1.25 + .15 * Math.sin(age * .4)) * S, .07 * S, eye, .85f, c.glow());
            Impacts.ring(A[0], A[1], A[2], .8 * S, .04 * S, eye, .6f, c.glow());
        } else {
            Impacts.ring(A[0], A[1], A[2], .9 * S, .04 * S, glow, .35f, c.glow());
        }
    }

    // ---- helpers ----

    /** A horn of three tapering segments that curls as it goes (outward, then back for the King). */
    private static void curvedHorn(FxCanvas c, Material m, double x, double y, double z, double[] dir, double len,
                                   double r, int side, boolean sweep) {
        double dx = dir[0], dy = dir[1], dz = dir[2];
        for (int k = 0; k < 3; k++) {
            double seg = len / 3;
            double n = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double nx = x + dx / n * seg, ny = y + dy / n * seg, nz = z + dz / n * seg;
            if (k < 2) cap(c, m, new double[] {x, y, z}, new double[] {nx, ny, nz}, r * (1 - k * .3));
            else spike(c, m, x, y, z, dx, dy, dz, seg * 1.3, r * .5);
            x = nx;
            y = ny;
            z = nz;
            // curl: up and back, and for the King sweeping wide
            dy -= sweep ? .1 : .3;
            dz -= .25;
            dx += side * (sweep ? .35 : .1);
        }
    }

    /** A jagged arc of light between two points, re-forking every few ticks. */
    private static void arc(FxCanvas c, double ax, double ay, double az, double bx, double by, double bz, double age, int rgb) {
        long seed = (long) (age / 3);
        double px = ax, py = ay, pz = az;
        for (int k = 1; k <= 5; k++) {
            double t = k / 5.0;
            double j = k == 5 ? 0 : (((seed * 31 + k * 17) % 7) - 3) * .04;
            double nx = ax + (bx - ax) * t, ny = ay + (by - ay) * t + j * 2, nz = az + (bz - az) * t + j;
            FR.at((px + nx) / 2, (py + ny) / 2, (pz + nz) / 2, A);
            FR.dir(nx - px, ny - py, nz - pz, D);
            double len = Math.sqrt((nx - px) * (nx - px) + (ny - py) * (ny - py) + (nz - pz) * (nz - pz));
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.025 * S, .025 * S, len * S / 2 + .01);
            MeshFx.glow(ORB, POSE, Materials.argb(1f, 0xE9FBFF), c.glow());
            px = nx;
            py = ny;
            pz = nz;
        }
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

    private static void feather(FxCanvas c, Material m, double x, double y, double z, double dx, double dy, double dz,
                                double len, double width) {
        FR.at(x, y, z, A);
        FR.dir(dx, dy, dz, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(flatRoll(D)).scale(width * S, .05 * S, len * S);
        MeshFx.body(RAG, POSE, m, c.light(), c.solid());
        MeshFx.outline(RAG, POSE, MeshFx.outlineWidth(m.outline(), POSE), Materials.INK, c.ink());
    }

    private static final double[] W = new double[3];

    /**
     * The roll that turns a flat part aimed along {@code d} so its width runs across the body (the demon's right),
     * not edge-on to whoever faces it. Mirrors FxPose.aim's choice of axes.
     */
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
        double yx = zy * rz, yy = zz * rx - zx * rz, yz = -zy * rx;      // y = z x x (x has no y part)
        FR.dir(1, 0, 0, W);                                              // the demon's right, in the world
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
