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
 * Evan (Dec 20): "it needs to actually look like the spirit". Every Celestial spirit gets a whole body of its own,
 * cel-shaded with ink outlines like every FairyCraft figure, and it walks, flies or swims and swings when it strikes.
 * Our own designs, drawn from the constellations and their old myths (never the anime's characters): the Lion is a
 * lion-headed knight, the Bull a horned axe-bearer, the Archer a centaur, the Sea-Goat a goat with a fish's tail, the
 * Water-Bearer pours from an urn over a column of water, the small southern constellations are the things they are
 * named for (a clock, a compass, a chisel, a furnace, a carpenter's square) brought to life.
 *
 * <p>Every spirit shares the celestial signs: eyes of light in its key's colour, a slow ring of star motes and a gold
 * star on its chest or brow. Rig units are blocks at scale 1: +X the spirit's right, +Y up, +Z the way it faces, feet
 * at the origin.
 */
final class SpiritFx {
    private SpiritFx() {}

    private static final FxPose POSE = new FxPose();
    private static final MoveShapes.Frame FR = new MoveShapes.Frame();
    private static final double[] R = new double[3], U = new double[3], F = new double[3], A = new double[3],
            D = new double[3], W = new double[3], N = new double[3], L = new double[3];
    private static final FxMesh BALL = Primitives.sphere(1, 2), ORB = Primitives.sphere(1, 1),
            HORN = Primitives.crystal(1, .3, 6), RING = Primitives.ring(1, .05, 28, 4), ROBE = Primitives.prism(12, .38),
            SLAB = Primitives.slab(1, 1, 1), STAR = Primitives.star(5, .45), PANEL = panelMesh(),
            TRI = Primitives.prism(3, 1);

    /** Animation inputs for the figure being drawn. */
    private static double S = 1, AGE, WALK, AMT, ATT;
    private static float ALPHA = 1;
    private static boolean HURT;
    private static int EYE;
    /** Rig points filled by the body helpers: hands, head centre, and a quadruped's or bird's head. */
    private static final double[] LH = new double[3], RH = new double[3], HEAD = new double[3];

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
    private static final int GOLD_RGB = 0xE6B84E, STARLIGHT = 0xFFF2C8;
    private static final Material GOLD = m(Tile.FILIGREE, GOLD_RGB), SKIN = m(Tile.PORCELAIN, 0xF2DCC8),
            HORNS = m(Tile.BONE, 0xEADFC6), STEELM = m(Tile.STEEL, 0xD8DEE8), DARK = m(Tile.CHITIN, 0x2E2A36),
            EYE_WHITE = m(Tile.PORCELAIN, 0xFBF8F4), MOUTH = m(Tile.PORCELAIN, 0x8E3A4A),
            BLUSH = m(Tile.PORCELAIN, 0xF4A6B4), SILVER_TRAY = m(Tile.STEEL, 0xE4E8F0);

    /** The face being drawn: its brow colour and expression (see {@link #animeFace}); reset for every spirit. */
    private static Material BROW = DARK;
    private static int MOOD;
    private static boolean FACE_DONE;

    // ---------------------------------------------------------------- entry

    /** Draws one spirit with its feet at {@code feet} (camera relative). */
    static void draw(FxCanvas c, String spirit, Vec3 feet, double yawDeg, double age, double walkPos, double walkAmt,
                     double attack, float alpha, boolean hurt, int eye) {
        draw(c, spirit, feet, yawDeg, age, walkPos, walkAmt, attack, alpha, hurt, eye, false);
    }

    /** Draws one spirit, switching Horologium to its open glass shelter casing around the summoner when sheltering. */
    static void draw(FxCanvas c, String spirit, Vec3 feet, double yawDeg, double age, double walkPos, double walkAmt,
                     double attack, float alpha, boolean hurt, int eye, boolean shelter) {
        AGE = age;
        WALK = walkPos;
        AMT = Math.min(1, walkAmt * 1.6);
        ATT = attack;
        ALPHA = alpha;
        HURT = hurt;
        EYE = eye;
        BROW = DARK;
        MOOD = 0;
        FACE_DONE = false;
        if (shelter && "horologium".equals(spirit)) {
            S = 1.0;
            frame(feet, yawDeg, 1.0);
            horologiumShelter(c);
            motes(c);
            return;
        }
        S = scale(spirit);
        frame(feet, yawDeg, S);
        switch (spirit) {
            case "leo" -> leo(c);
            case "aries" -> aries(c);
            case "aquarius" -> aquarius(c);
            case "gemini" -> gemini(c);
            case "capricorn" -> capricorn(c);
            case "taurus" -> taurus(c);
            case "cancer" -> cancer(c);
            case "virgo" -> virgo(c);
            case "libra" -> libra(c);
            case "scorpio" -> scorpio(c);
            case "sagittarius" -> sagittarius(c);
            case "pisces" -> pisces(c);
            case "plue" -> plue(c);
            case "lyra" -> lyra(c);
            case "horologium" -> horologium(c);
            case "crux" -> crux(c);
            case "pyxis" -> pyxis(c);
            case "caelum" -> caelum(c);
            case "ophiuchus" -> ophiuchus(c);
            case "corvus" -> corvus(c);
            case "lepus" -> lepus(c);
            case "delphinus" -> delphinus(c);
            case "columba" -> columba(c);
            case "grus" -> grus(c);
            case "lacerta" -> lacerta(c);
            case "tucana" -> tucana(c);
            case "sculptor" -> sculptor(c);
            case "fornax" -> fornax(c);
            case "sagitta" -> sagitta(c);
            case "triangulum" -> triangulum(c);
            case "apus" -> apus(c);
            case "norma" -> norma(c);
            case "cygnus" -> cygnus(c);
            case "draco" -> draco(c);
            case "pegasus" -> pegasus(c);
            case "orion" -> orion(c);
            case "perseus" -> perseus(c);
            case "cassiopeia" -> cassiopeia(c);
            case "andromeda" -> andromeda(c);
            case "phoenix" -> phoenix(c);
            case "ursa_minor" -> ursaMinor(c);
            case "hydra" -> hydra(c);
            default -> orb(c);
        }
        motes(c);
    }

    /** How big each spirit stands (1 = a tall person). */
    static double scale(String spirit) {
        return switch (spirit) {
            case "taurus", "sagittarius", "pegasus" -> 1.12;
            case "leo", "capricorn", "orion", "aquarius", "draco", "hydra" -> 1.04;
            case "lepus", "columba", "tucana", "apus" -> .6;
            case "plue" -> .75;
            case "gemini", "ursa_minor", "lacerta", "corvus", "sagitta", "pyxis", "norma" -> .75;
            default -> .95;
        };
    }

    // ---------------------------------------------------------------- the twelve Zodiac spirits

    /** The Lion: a lion-headed knight in a long navy coat, gold pauldrons, fists wrapped in light. */
    private static void leo(FxCanvas c) {
        Material coat = m(Tile.BROCADE, 0x23284A), trim = GOLD, fur = m(Tile.FLEECE, 0xE9A23B),
                pelt = m(Tile.FUR, 0xD9A55A);
        legs(c, m(Tile.SILK, 0x1C1F38), m(Tile.STEEL, 0x3A3550), .93, .12, .085);
        torso(c, coat, trim, 1.15, .95, 1.55);
        for (int s = -1; s <= 1; s += 2) panel(c, coat, s * .14, 1.0, -.08, s * .12, -1, -.25, .78, .24);   // coat tails
        pauldrons(c, trim, 1.55, .36);
        restHands(1.55, .36);
        arms(c, coat, pelt, 1.55, .36, .085);
        for (double[] h : new double[][] {LH, RH}) {
            gball(c, h[0], h[1], h[2], .13, .55f, 0xFFD35A);
            gball(c, h[0], h[1], h[2], .07, 1f, 0xFFF4C0);
        }
        neckHead(1.55, .26);
        // Lion head: muzzle, ears, a great mane of spikes round the face.
        blob(c, pelt, HEAD[0], HEAD[1], HEAD[2], .17, .19, .17, 0, 0, 1);
        blob(c, pelt, HEAD[0], HEAD[1] - .07, HEAD[2] + .15, .1, .08, .09, 0, 0, 1);
        blob(c, DARK, HEAD[0], HEAD[1] - .02, HEAD[2] + .23, .035, .025, .02, 0, 0, 1);
        for (int k = 0; k < 14; k++) {
            double a = k * Math.PI * 2 / 14;
            double dx = Math.cos(a), dy = Math.sin(a);
            spike(c, fur, HEAD[0] + dx * .13, HEAD[1] + dy * .14, HEAD[2] - .04, dx, dy - .15, -.55, .3, .06);
        }
        for (int s = -1; s <= 1; s += 2) blob(c, pelt, s * .12, HEAD[1] + .17, HEAD[2] + .02, .045, .05, .025, 0, 0, 1);
        eyes(c, .07, .05, .155, EYE);
        chestStar(c, 1.42, .2);
    }

    /** The Ram: a shepherdess in a fleece capelet and long dress, curled horns, a crook, wool cloud at her feet. */
    private static void aries(FxCanvas c) {
        Material wool = m(Tile.FLEECE, 0xF7EEE4), dress = m(Tile.SILK, 0xF4B7C8), hair = m(Tile.FLEECE, 0xF6CFD9);
        robe(c, dress, GOLD, 1.0, .5);
        torso(c, dress, GOLD, .95, 1.0, 1.52);
        blob(c, wool, 0, 1.52, .0, .34, .13, .26, 0, .2, 1);                                    // capelet
        for (int k = 0; k < 7; k++) {
            double a = k * Math.PI * 2 / 7 + AGE * .01;
            blob(c, wool, Math.cos(a) * .55, .14 + .04 * Math.sin(AGE * .08 + k), Math.sin(a) * .55, .16, .11, .16, 0, 1, 0);
        }
        restHands(1.52, .3);
        LH[0] = -.34; LH[1] = 1.15; LH[2] = .28;                                               // the crook hand
        arms(c, dress, SKIN, 1.52, .3, .065);
        cap(c, m(Tile.EARTH, 0x9A6B3E), new double[] {-.36, .1, .3}, new double[] {-.34, 1.95, .3}, .028);
        crook(c, -.34, 1.95, .3);
        neckHead(1.52, .25);
        face(c, SKIN, .15);
        hairLong(c, hair, .15, .55);
        for (int s = -1; s <= 1; s += 2) ramHorn(c, s, HEAD[1], HEAD[2], m(Tile.BONE, 0xE8D7BC));
        eyes(c, .055, .02, .14, EYE);
        chestStar(c, 1.36, .16);
    }

    /** The Water-Bearer: a robed figure whose hem becomes a turning column of water, an urn pouring at her shoulder. */
    private static void aquarius(FxCanvas c) {
        Material robeM = m(Tile.SILK, 0x2E7CA8), over = m(Tile.BROCADE, 0x6FC3D9), hair = m(Tile.SILK, 0x2B5FA0),
                water = Materials.WATER, urn = m(Tile.FILIGREE, 0xC9A14A);
        double h = .25 + .05 * Math.sin(AGE * .06);
        for (int k = 0; k < 6; k++) {                                                          // the water column
            double t = k / 5.0, a = AGE * .12 + k * 1.1;
            blob(c, water, Math.cos(a) * .06, h * .2 + t * (.9 + h * .6), Math.sin(a) * .06, .3 - t * .08, .17, .3 - t * .08,
                    Math.sin(a) * .3, 1, Math.cos(a) * .3);
        }
        hem(c, .06, .55 + .05 * Math.sin(AGE * .1), .12, 0x9AE8F7, .6f * ALPHA);
        torso(c, robeM, GOLD, .95, 1.02 + h * .5, 1.55 + h * .5);
        double sy = 1.55 + h * .5;
        for (int s = -1; s <= 1; s += 2) panel(c, over, s * .17, sy, .16, s * .12, -1, .1, .6, .2);
        restHands(sy, .3);
        RH[0] = .34; RH[1] = sy + .3; RH[2] = -.02;                                            // steadying the urn
        if (ATT > 0) { RH[1] = sy + .3 - .2 * Math.sin(ATT * Math.PI); RH[2] = .25 * Math.sin(ATT * Math.PI); }
        arms(c, robeM, SKIN, sy, .3, .065);
        // The urn on her right shoulder, tipped forward, pouring a ribbon of water.
        double ux = .38, uy = sy + .42, uz = .0;
        blob(c, urn, ux, uy, uz, .17, .2, .17, .3, .2, 1);
        gring(c, ux + .05, uy + .12, uz + .1, .1, .02, GOLD_RGB, 1f, .3, .6, .7);
        for (int k = 0; k < 8; k++) {
            double t = k / 7.0, wob = .04 * Math.sin(AGE * .3 - k);
            gball(c, ux + .12 + t * .12 + wob, uy + .05 - t * t * 1.0, uz + .2 + t * .7, .07 - t * .02, .7f, 0x7CCBFF);
        }
        neckHead(sy, .25);
        face(c, SKIN, .15);
        hairLong(c, hair, .15, .7);
        for (int k = 0; k < 3; k++) gball(c, -.12 + k * .12, HEAD[1] + .16, HEAD[2] + .05, .025, 1f, 0x9AE8F7);
        eyes(c, .055, .02, .14, EYE);
        chestStar(c, sy - .14, .16);
    }

    /** The Twins: two small star sprites, gold and silver, circling each other hand in hand. */
    private static void gemini(FxCanvas c) {
        double spin = AGE * .05;
        double ox = FR.ox, oy = FR.oy, oz = FR.oz;
        double[] r = FR.r.clone(), u = FR.u.clone(), f = FR.f.clone();
        for (int t = 0; t < 2; t++) {
            double a = spin + t * Math.PI;
            double px = Math.cos(a) * .42, pz = Math.sin(a) * .42, py = .25 + .1 * Math.sin(AGE * .1 + t * 2);
            FR.at(px, py, pz, A);
            FR.set(A[0], A[1], A[2], r, u, f);
            Material suit = m(Tile.SILK, t == 0 ? 0xF2C14E : 0x9DB8E8), trim = t == 0 ? m(Tile.FILIGREE, 0xFFF0B0) : STEELM;
            robe(c, suit, trim, .62, .38);
            torso(c, suit, trim, .7, .65, 1.05);
            restHands(1.05, .22);
            (t == 0 ? RH : LH)[0] = (t == 0 ? 1 : -1) * .3;
            arms(c, suit, SKIN, 1.05, .22, .05);
            neckHead(1.05, .22);
            face(c, SKIN, .16);
            for (int k = 0; k < 5; k++) {                                                      // star crown
                double b = k * Math.PI * 2 / 5 + AGE * .02;
                spike(c, trim, HEAD[0] + Math.cos(b) * .1, HEAD[1] + .12, HEAD[2] + Math.sin(b) * .1,
                        Math.cos(b) * .5, 1, Math.sin(b) * .5, .14, .03);
            }
            eyes(c, .055, .02, .15, t == 0 ? 0xFFE08A : 0xBFD8FF);
            FR.set(ox, oy, oz, r, u, f);
        }
        for (int k = 0; k < 10; k++) {                                                         // the orbit trail
            double a = spin - k * .18;
            gball(c, Math.cos(a) * .42, .7, Math.sin(a) * .42, .03, .5f * (1 - k / 10f), STARLIGHT);
        }
    }

    /** The Sea-Goat: a goat-headed fighter whose legs end in a curling fish tail; he swims through the air. */
    private static void capricorn(FxCanvas c) {
        Material hide = m(Tile.FUR, 0x6D6A5E), scales = m(Tile.SCALES, 0x2F7D74), vest = m(Tile.BROCADE, 0x1E2A2A);
        double h = .35 + .06 * Math.sin(AGE * .07);
        double[] prev = {0, 1.0 + h, -.02};
        for (int k = 1; k <= 6; k++) {                                                         // the tail, curling back
            double t = k / 6.0, sw = .25 * Math.sin(AGE * .12 - k * .7) * (.4 + t);
            double[] p = {sw, 1.0 + h - t * .75 + t * t * .55, -t * .75};
            cap(c, scales, prev, p, .2 - t * .14);
            prev = p;
        }
        fin(c, scales, prev[0], prev[1], prev[2], .28);
        torso(c, vest, GOLD, 1.1, 1.05 + h, 1.6 + h);
        blob(c, hide, 0, 1.45 + h, .08, .24, .17, .12, 0, 0, 1);
        double sy = 1.6 + h;
        pauldrons(c, GOLD, sy, .36);
        restHands(sy, .36);
        arms(c, vest, hide, sy, .36, .09);
        for (int s = -1; s <= 1; s += 2) {                                                     // hoof-knuckled fists
            double[] hd = s < 0 ? LH : RH;
            blob(c, DARK, hd[0], hd[1] - .03, hd[2] + .03, .08, .05, .08, 0, 0, 1);
        }
        neckHead(sy, .24);
        blob(c, hide, HEAD[0], HEAD[1], HEAD[2] + .02, .13, .15, .16, 0, -.3, 1);              // long goat face
        blob(c, hide, HEAD[0], HEAD[1] - .1, HEAD[2] + .16, .08, .07, .1, 0, -.4, 1);
        spike(c, m(Tile.FLEECE, 0xDAD3C4), HEAD[0], HEAD[1] - .16, HEAD[2] + .12, 0, -1, .2, .2, .05);   // beard
        for (int s = -1; s <= 1; s += 2) {
            spike(c, DARK, s * .08, HEAD[1] + .12, HEAD[2] - .02, s * .25, .65, -.75, .42, .045); // swept horns
            spike(c, hide, s * .14, HEAD[1] + .03, HEAD[2] - .02, s, .1, -.3, .14, .035);       // ears
        }
        eyes(c, .065, .03, .14, EYE);
        chestStar(c, sy - .15, .21);
    }

    /** The Bull: a towering horned warrior in black-and-white hide with a gold nose ring and a double axe. */
    private static void taurus(FxCanvas c) {
        Material hide = m(Tile.FUR, 0xEEE8DC), patch = m(Tile.FUR, 0x2B2626), belt = m(Tile.EARTH, 0x6B4A2E);
        legs(c, patch, DARK, .9, .15, .12);
        torso(c, hide, GOLD, 1.45, .92, 1.6);
        blob(c, patch, .12, 1.3, .14, .14, .16, .08, 0, 0, 1);
        blob(c, patch, -.18, 1.05, .12, .1, .1, .07, 0, 0, 1);
        hem(c, .95, .32, .07, 0x6B4A2E, ALPHA);
        restHands(1.6, .46);
        // Both hands on the haft, raised high on a swing.
        double lift = Math.sin(ATT * Math.PI);
        RH[0] = .3; RH[1] = 1.2 + lift * .7; RH[2] = .35 + lift * .2;
        LH[0] = .05; LH[1] = 1.05 + lift * .55; LH[2] = .38 + lift * .15;
        arms(c, hide, hide, 1.6, .46, .12);
        double[] top = {RH[0] - .05, RH[1] + .65 - lift * .2, RH[2] - .25 + lift * .45};
        double[] low = {LH[0] - .05, LH[1] - .45, LH[2] + .1};
        cap(c, belt, low, top, .04);
        for (int s = -1; s <= 1; s += 2)                                                       // double axe head
            panel(c, STEELM, top[0], top[1] - .05, top[2], s * 1, .15, 0, .38, .45);
        neckHead(1.6, .26);
        blob(c, hide, HEAD[0], HEAD[1], HEAD[2] + .04, .2, .18, .18, 0, 0, 1);
        blob(c, patch, HEAD[0], HEAD[1] - .06, HEAD[2] + .2, .13, .09, .07, 0, 0, 1);         // muzzle
        gring(c, HEAD[0], HEAD[1] - .12, HEAD[2] + .26, .045, .012, GOLD_RGB, 1f, 0, 1, 0);
        for (int s = -1; s <= 1; s += 2) {
            cap(c, HORNS, new double[] {s * .16, HEAD[1] + .12, HEAD[2]}, new double[] {s * .36, HEAD[1] + .18, HEAD[2] + .06}, .055);
            spike(c, HORNS, s * .36, HEAD[1] + .18, HEAD[2] + .06, s * .2, .8, .5, .2, .03);
        }
        eyes(c, .085, .04, .19, EYE);
        chestStar(c, 1.42, .26);
    }

    /** The Crab: a knight in red shell plate, a crab helm with eye stalks, pincer gauntlets, legs folded on its back. */
    private static void cancer(FxCanvas c) {
        Material shell = m(Tile.CHITIN, 0xC8462F), pale = m(Tile.CHITIN, 0xF1C39A), under = m(Tile.SILK, 0x3A2430);
        legs(c, under, shell, .93, .13, .09);
        torso(c, shell, pale, 1.15, .95, 1.55);
        blob(c, shell, 0, 1.4, -.12, .36, .26, .2, 0, .2, 1);                                  // carapace back
        for (int s = -1; s <= 1; s += 2)
            for (int k = 0; k < 3; k++) {                                                      // folded legs
                double w = Math.sin(AGE * .1 + k + s) * .1;
                spike(c, shell, s * .2, 1.45 - k * .12, -.25, s * .9, .3 + w, -.4, .38, .04);
            }
        pauldrons(c, shell, 1.55, .38);
        restHands(1.55, .38);
        arms(c, shell, shell, 1.55, .38, .09);
        for (int s = -1; s <= 1; s += 2) {                                                     // pincers
            double[] hd = s < 0 ? LH : RH;
            double open = .25 + .2 * Math.sin(AGE * .15 + s) + ATT * .4;
            blob(c, shell, hd[0], hd[1], hd[2] + .05, .12, .1, .16, 0, 0, 1);
            spike(c, pale, hd[0], hd[1] + .04, hd[2] + .15, 0, open, 1, .24, .05);
            spike(c, shell, hd[0], hd[1] - .04, hd[2] + .15, 0, -open * .6, 1, .2, .045);
        }
        neckHead(1.55, .24);
        blob(c, shell, HEAD[0], HEAD[1], HEAD[2], .17, .15, .17, 0, 0, 1);                     // helm
        blob(c, DARK, HEAD[0], HEAD[1] - .02, HEAD[2] + .14, .12, .04, .04, 0, 0, 1);         // visor slit
        for (int s = -1; s <= 1; s += 2) {
            cap(c, shell, new double[] {s * .07, HEAD[1] + .12, HEAD[2] + .06}, new double[] {s * .11, HEAD[1] + .28, HEAD[2] + .1}, .025);
            gball(c, s * .11, HEAD[1] + .3, HEAD[2] + .1, .04, 1f, EYE);
        }
        chestStar(c, 1.42, .21);
    }

    /** The Maiden: a long white-and-green dress, a flower crown, a sheaf of wheat; she rises from below to strike. */
    private static void virgo(FxCanvas c) {
        Material dress = m(Tile.SILK, 0xF4F1EA), sash = m(Tile.SILK, 0x6E9E5A), hair = m(Tile.SILK, 0xC79B5B),
                wheat = m(Tile.FLEECE, 0xE8C15A);
        robe(c, dress, m(Tile.SILK, 0x9CC48A), 1.0, .48);
        torso(c, dress, GOLD, .92, 1.0, 1.52);
        hem(c, 1.02, .24, .06, 0x6E9E5A, ALPHA);
        for (int s = -1; s <= 1; s += 2) panel(c, sash, s * .06, 1.0, .2, s * .08, -1, .1, .45, .09);
        restHands(1.52, .29);
        LH[0] = -.22; LH[1] = 1.2; LH[2] = .3;
        arms(c, dress, SKIN, 1.52, .29, .062);
        for (int k = -2; k <= 2; k++) {                                                        // the sheaf
            double a = k * .12;
            cap(c, m(Tile.FLEECE, 0xC9A65A), new double[] {-.24, .95, .32}, new double[] {-.24 + a * .8, 1.6, .32 + a * .3}, .015);
            blob(c, wheat, -.24 + a * .9, 1.66, .32 + a * .34, .03, .08, .03, a, 1, 0);
        }
        neckHead(1.52, .25);
        face(c, SKIN, .15);
        hairLong(c, hair, .15, .65);
        for (int k = 0; k < 8; k++) {                                                          // flower crown
            double a = k * Math.PI * 2 / 8;
            gball(c, HEAD[0] + Math.cos(a) * .15, HEAD[1] + .1, HEAD[2] + Math.sin(a) * .15, .035, 1f,
                    k % 2 == 0 ? 0xF6F2EA : 0xF2A8C0);
        }
        eyes(c, .055, .02, .14, EYE);
        chestStar(c, 1.36, .16);
    }

    /** The Scales: a blindfolded judge in violet and gold who holds the balance up; the pans swing with the fight. */
    private static void libra(FxCanvas c) {
        Material robeM = m(Tile.BROCADE, 0x5A3A82), trim = GOLD, hair = m(Tile.SILK, 0x2A2238);
        robe(c, robeM, trim, 1.0, .5);
        torso(c, robeM, trim, 1.0, 1.0, 1.55);
        for (int s = -1; s <= 1; s += 2) panel(c, trim, s * .1, 1.55, .2, s * .05, -1, .12, 1.4, .05);
        pauldrons(c, trim, 1.55, .32);
        restHands(1.55, .32);
        RH[0] = .4; RH[1] = 1.95; RH[2] = .25;
        arms(c, robeM, SKIN, 1.55, .32, .07);
        double tilt = .25 * Math.sin(AGE * .05) + ATT * .4;
        double[] beam = {RH[0], RH[1] + .15, RH[2]};
        cap(c, GOLD, new double[] {RH[0], RH[1], RH[2]}, beam, .02);
        for (int s = -1; s <= 1; s += 2) {
            double ex = beam[0] + s * .38, ey = beam[1] + s * tilt * .3;
            cap(c, GOLD, beam, new double[] {ex, ey, beam[2]}, .02);
            for (int k = -1; k <= 1; k += 2)
                cap(c, GOLD, new double[] {ex, ey, beam[2]}, new double[] {ex + k * .1, ey - .32, beam[2]}, .008);
            blob(c, GOLD, ex, ey - .34, beam[2], .14, .03, .14, 0, 1, 0);
            gball(c, ex, ey - .3, beam[2], .07, .8f, s < 0 ? 0xD7B8FF : 0xFFE6A0);
        }
        neckHead(1.55, .25);
        face(c, SKIN, .15);
        hairLong(c, hair, .15, .5);
        blob(c, m(Tile.SILK, 0xF4F1EA), HEAD[0], HEAD[1] + .03, HEAD[2] + .02, .165, .045, .165, 0, 0, 1);  // blindfold
        for (int s = -1; s <= 1; s += 2) panel(c, m(Tile.SILK, 0xF4F1EA), s * .04, HEAD[1] + .03, HEAD[2] - .15, s * .2, -1, -.4, .3, .05);
        gball(c, 0, HEAD[1] + .03, HEAD[2] + .17, .04, 1f, EYE);                               // the sight behind the cloth
        chestStar(c, 1.4, .17);
    }

    /** The Scorpion: a desert warrior in sand wraps, a segmented tail arched over its head with a glowing sting. */
    private static void scorpio(FxCanvas c) {
        Material wrap = m(Tile.SILK, 0xC9A26A), plate = m(Tile.CHITIN, 0x8A3A2A), dark = m(Tile.CHITIN, 0x3A1E1A);
        legs(c, wrap, dark, .93, .13, .085);
        torso(c, wrap, plate, 1.05, .95, 1.55);
        blob(c, plate, 0, 1.4, .1, .26, .17, .1, 0, 0, 1);
        for (int s = -1; s <= 1; s += 2) panel(c, wrap, s * .1, 1.65, -.1, s * .35, -1, -.3, .8, .2);   // flowing scarf
        restHands(1.55, .34);
        if (ATT > 0) { LH[2] += .3 * Math.sin(ATT * Math.PI); LH[1] += .2 * Math.sin(ATT * Math.PI); }
        arms(c, wrap, wrap, 1.55, .34, .075);
        double strike = Math.sin(ATT * Math.PI);
        double[] prev = {0, 1.0, -.2};
        for (int k = 1; k <= 8; k++) {                                                         // the tail
            double t = k / 8.0, a = t * Math.PI * (1.05 + strike * .3);
            double[] p = {.05 * Math.sin(AGE * .1 + k), 1.0 + Math.sin(a) * 1.05,
                    -.2 - Math.sin(a) * .25 + (1 - Math.cos(a)) * .35 * Math.min(1, t * 2) + strike * t * .3};
            cap(c, k % 2 == 0 ? plate : dark, prev, p, .09 - t * .04);
            prev = p;
        }
        spike(c, plate, prev[0], prev[1], prev[2], 0, -.4, 1, .25, .05);
        gball(c, prev[0], prev[1] - .03, prev[2] + .2, .07, .9f, 0xFF7A3A);
        neckHead(1.55, .24);
        face(c, m(Tile.PORCELAIN, 0xD9B48E), .15);
        blob(c, wrap, HEAD[0], HEAD[1] + .03, HEAD[2] - .02, .165, .16, .165, 0, .2, 1);       // head wrap
        blob(c, wrap, HEAD[0], HEAD[1] - .1, HEAD[2] + .08, .14, .06, .1, 0, 0, 1);            // face veil
        eyes(c, .055, .03, .145, EYE);
        chestStar(c, 1.42, .2);
    }

    /** The Archer: a centaur with a chestnut horse body, a green leather jerkin and a drawn bow. */
    private static void sagittarius(FxCanvas c) {
        Material coat = m(Tile.FUR, 0x8A5232), jerkin = m(Tile.BROCADE, 0x3F6A3A), hair = m(Tile.SILK, 0x4A2E1E),
                tail = m(Tile.FLEECE, 0x3A2416);
        horse(c, coat, DARK, tail, 1.0, .0, false);
        // Human torso rising from the horse's shoulders.
        double by = .95, bz = .35;
        blob(c, jerkin, 0, by + .35, bz + .05, .25, .28, .18, 0, 1, .2);
        blob(c, jerkin, 0, by + .62, bz + .08, .3, .2, .19, 0, 1, .1);
        hem(c, by + .15, .24, .05, GOLD_RGB, ALPHA);
        double sy = by + .78;
        // The bow: left arm out front holding it, right hand drawing back to the cheek.
        double draw = .5 + .5 * Math.sin(ATT * Math.PI);
        LH[0] = -.08; LH[1] = sy - .02; LH[2] = bz + .65;
        RH[0] = .1; RH[1] = sy + .02; RH[2] = bz + .65 - .5 * draw;
        armsAt(c, jerkin, SKIN, sy, .3, .07, bz);
        double[] top = {LH[0], LH[1] + .55, LH[2] - .12}, bot = {LH[0], LH[1] - .55, LH[2] - .12};
        cap(c, m(Tile.EARTH, 0x6B4A2E), new double[] {LH[0], LH[1], LH[2] + .04}, top, .025);
        cap(c, m(Tile.EARTH, 0x6B4A2E), new double[] {LH[0], LH[1], LH[2] + .04}, bot, .025);
        cap(c, GOLD, top, RH, .006);
        cap(c, GOLD, bot, RH, .006);
        cap(c, STEELM, RH, new double[] {LH[0], LH[1], LH[2] + .2}, .012);                    // the arrow
        gball(c, LH[0], LH[1], LH[2] + .22, .05, .9f, EYE);
        blob(c, m(Tile.EARTH, 0x6B4A2E), -.12, sy, bz - .2, .07, .3, .07, .3, 1, -.3);         // quiver
        HEAD[0] = 0; HEAD[1] = sy + .25; HEAD[2] = bz + .1;
        cap(c, SKIN, new double[] {0, sy, bz + .08}, HEAD, .055);
        face(c, SKIN, .15);
        hairShort(c, hair, .15);
        eyes(c, .055, .02, .14, EYE);
        chestStar(c, sy - .12, .2 + bz);
    }

    /** The Fishes: two great fish, one dusk-blue and one pearl, circling each other tied by a ribbon of light. */
    private static void pisces(FxCanvas c) {
        for (int t = 0; t < 2; t++) {
            double a = AGE * .06 + t * Math.PI, rr = .6;
            double x = Math.cos(a) * rr, z = Math.sin(a) * rr, y = 1.0 + .25 * Math.sin(AGE * .09 + t * 2);
            fish(c, m(Tile.SCALES, t == 0 ? 0x3C4C9A : 0xEDE6F2), m(Tile.MEMBRANE, t == 0 ? 0x7A8AE8 : 0xF2B8CF),
                    x, y, z, -Math.sin(a), 0, Math.cos(a), 1.35 + ATT * .2, AGE * .3 + t);
        }
        for (int k = 0; k < 9; k++) {
            double a = AGE * .06 + k * Math.PI / 8;
            gball(c, Math.cos(a) * .6, 1.0 + .25 * Math.sin(AGE * .09 + k * .7), Math.sin(a) * .6, .025, .6f, 0xF7E6FF);
        }
    }

    // ---------------------------------------------------------------- Spirit World keepers

    private static double TOP;

    /**
     * The fourteen Spirit World hosts (HostFx roles 0-13) as animals in the anime style (Brad, Dec 21: "just animals
     * and not so much human like", and only the ones in the Spirit World): the twelve Keepers of the Zodiac Isles,
     * the Head Gardener and the Banquet Steward. Each is its sign's creature with big glossy eyes lit in its colour.
     * Returns the height above the feet, in blocks, where the keeper's halo should sit.
     */
    static double keeper(FxCanvas c, Vec3 feet, double yawDeg, double age, int role, int colour) {
        AGE = age;
        WALK = 0;
        AMT = 0;
        ATT = 0;
        ALPHA = 1f;
        HURT = false;
        EYE = colour;
        BROW = DARK;
        MOOD = 0;
        FACE_DONE = false;
        S = role == 1 || role == 8 ? 1.1 : role == 12 || role == 13 ? 1.2 : 1.3;
        Vec3 at = feet.add(0, (.06 + .04 * Math.sin(age * .05)) * S, 0);
        frame(at, yawDeg, S);
        TOP = 1.2;
        switch (role) {
            case 0 -> keeperRam(c, colour);
            case 1 -> keeperBull(c, colour);
            case 2 -> keeperTwins(c, at, yawDeg, colour);
            case 3 -> keeperCrab(c, colour);
            case 4 -> keeperLion(c, colour);
            case 5 -> keeperDoe(c, colour);
            case 6 -> keeperOwl(c, colour);
            case 7 -> keeperScorpion(c, colour);
            case 8 -> keeperHorse(c, colour);
            case 9 -> keeperSeaGoat(c, colour);
            case 10 -> keeperOtter(c, colour);
            case 11 -> keeperFishes(c, colour);
            case 12 -> keeperHedgehog(c, colour);
            default -> keeperPenguin(c, colour);
        }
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

    /** A wagging tail from {@code from}, {@code len} back and rising by {@code up}; returns where its tip ends. */
    private static double[] tail(FxCanvas c, Material m, double[] from, double len, double r, double up, double wag) {
        double[] prev = from.clone();
        for (int k = 1; k <= 5; k++) {
            double t = k / 5.0;
            double[] p = {from[0] + Math.sin(AGE * wag - k * .6) * .12 * t, from[1] + up * t * t * len, from[2] - t * len};
            cap(c, m, prev, p, r * (1 - t * .35));
            prev = p;
        }
        return prev;
    }

    /** Keeper of the Ram: a fluffy cream lamb with curled horns and wool puffs tinted in its colour. */
    private static void keeperRam(FxCanvas c, int col) {
        Material wool = m(Tile.FLEECE, 0xFBF5EC), tint = m(Tile.FLEECE, mix(col, 0xFFFFFF, .7f)),
                face = m(Tile.FLEECE, 0xF3E6E0);
        quad(c, wool, tint, .7, .5, .18, .3);
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI * 2 / 8;
            blob(c, k % 2 == 0 ? wool : tint, Math.cos(a) * .25, .56 + Math.sin(a) * .09, Math.sin(a) * .22 - .02,
                    .13, .12, .13, 0, 1, 0);
        }
        beastHead(c, face, face, .2, .12, 2);
        blob(c, wool, HEAD[0], HEAD[1] + .17, HEAD[2] - .02, .14, .12, .08, 0, 1, 0);
        for (int s = -1; s <= 1; s += 2) ramHorn(c, s, HEAD[1], HEAD[2], HORNS);
        chestStar(c, .62, .38);
    }

    /** Keeper of the Bull: a big cheerful auburn bull with a cream muzzle, gold nose ring and a cowbell. */
    private static void keeperBull(FxCanvas c, int col) {
        Material hide = m(Tile.FUR, 0xA65A32), cream = m(Tile.FUR, 0xF1DEC0), forelock = m(Tile.FLEECE, 0x6E3A1E);
        quad(c, hide, cream, 1.15, .74, .28, .4);
        double[] tip = tail(c, hide, new double[] {0, .9, -.58}, .55, .035, -.3, .07);
        blob(c, forelock, tip[0], tip[1], tip[2], .06, .09, .06, 0, 1, 0);
        for (int s = -1; s <= 1; s += 2)
            blob(c, m(Tile.FLEECE, col), s * .1, HEAD[1] - .24, HEAD[2] - .14, .12, .06, .1, s * .5, .3, 1); // neckerchief
        blob(c, GOLD, 0, HEAD[1] - .34, HEAD[2] - .06, .07, .08, .06, 0, -1, .2);                             // cowbell
        beastHead(c, hide, cream, .28, .25, 0);
        gring(c, HEAD[0], HEAD[1] - .2, HEAD[2] + .44, .05, .012, GOLD_RGB, 1f, 0, 1, 0);
        blob(c, forelock, HEAD[0], HEAD[1] + .22, HEAD[2] + .06, .12, .07, .1, 0, .5, 1);
        for (int s = -1; s <= 1; s += 2) {
            cap(c, HORNS, new double[] {s * .2, HEAD[1] + .14, HEAD[2]}, new double[] {s * .4, HEAD[1] + .2, HEAD[2] + .06}, .06);
            spike(c, HORNS, s * .4, HEAD[1] + .2, HEAD[2] + .06, s * .2, .8, .5, .2, .035);
        }
        chestStar(c, HEAD[1] + .2, HEAD[2] + .26);
    }

    /** Keeper of the Twins: two little foxes, one gold and one silver, circling each other's star-tipped tails. */
    private static void keeperTwins(FxCanvas c, Vec3 at, double yawDeg, int col) {
        double spin = AGE * .02;
        for (int t = 0; t < 2; t++) {
            double a = spin + t * Math.PI, x = Math.cos(a) * .4, z = Math.sin(a) * .4;
            frame(at, yawDeg, S);
            Vec3 p = at.add(R[0] * x + F[0] * z, 0, R[2] * x + F[2] * z);
            frame(p, yawDeg + Math.toDegrees(Math.sin(AGE * .03 + t * 2)) * .4, S);
            Material fur = m(Tile.FUR, t == 0 ? 0xF2B24E : 0xC9D6F2), white = m(Tile.FLEECE, 0xFBF8F2);
            quad(c, fur, white, .46, .32, .12, .16);
            double[] tip = tail(c, fur, new double[] {0, .36, -.22}, .4, .07, .5, .12);
            blob(c, white, tip[0], tip[1], tip[2], .07, .08, .07, 0, 1, 0);
            gball(c, tip[0], tip[1] + .07, tip[2], .05, 1f, t == 0 ? 0xFFE08A : 0xBFD8FF);
            beastHead(c, fur, white, .17, .22, 1);
        }
        frame(at, yawDeg, S);
        for (int k = 0; k < 10; k++) {
            double a = spin * 2.5 - k * .2;
            gball(c, Math.cos(a) * .5, .95, Math.sin(a) * .5, .03, .5f * (1 - k / 10f), col);
        }
    }

    /** Keeper of the Crab: a round crab in its colour with big snipping claws and bead eyes on stalks. */
    private static void keeperCrab(FxCanvas c, int col) {
        Material shell = m(Tile.CHITIN, mix(0xE0604A, col, .2f)), pale = m(Tile.CHITIN, 0xF4D7B8);
        double y = .45;
        blob(c, shell, 0, y, 0, .44, .34, .22, 0, 1, 0);
        blob(c, pale, 0, y - .1, .04, .36, .28, .12, 0, 1, 0);
        for (int s = -1; s <= 1; s += 2)
            for (int k = 0; k < 3; k++) {
                double sw = .04 * Math.sin(AGE * .1 + k + s), z = .12 - k * .16;
                double[] hip = {s * .36, y - .04, z}, knee = {s * .62, y + .12 + sw, z}, foot = {s * .74, .02, z + sw};
                cap(c, shell, hip, knee, .045);
                cap(c, shell, knee, foot, .035);
            }
        for (int s = -1; s <= 1; s += 2) {
            double open = .3 + .2 * Math.sin(AGE * .2 + s);
            double[] sh = {s * .3, y + .02, .26}, el = {s * .52, y + .18, .42}, cl = {s * .4, y + .3, .62};
            cap(c, shell, sh, el, .06);
            cap(c, shell, el, cl, .07);
            blob(c, shell, cl[0], cl[1], cl[2], .13, .11, .15, 0, .2, 1);
            spike(c, pale, cl[0], cl[1] + .05, cl[2] + .12, -s * .2, open, 1, .2, .05);
            spike(c, shell, cl[0], cl[1] - .04, cl[2] + .12, -s * .2, -open * .6, 1, .17, .045);
        }
        for (int s = -1; s <= 1; s += 2)
            cap(c, shell, new double[] {s * .12, y + .16, .26}, new double[] {s * .16, y + .38, .3}, .025);
        eyesAt(c, new double[] {0, y + .38, .3}, .16, 0, .02, .06, EYE);
        flat(c, MOUTH, 0, y + .02, .36, .06, .025, .02, 0, 0, 1);
        flat(c, BLUSH, -.2, y + .06, .3, .05, .025, .02, -.4, 0, 1);
        flat(c, BLUSH, .2, y + .06, .3, .05, .025, .02, .4, 0, 1);
        chestStar(c, y + .22, .05);
        TOP = y + .55;
    }

    /** Keeper of the Lion: a golden lion with a great flame-orange mane. */
    private static void keeperLion(FxCanvas c, int col) {
        Material fur = m(Tile.FUR, 0xE9A847), belly = m(Tile.FLEECE, 0xF6DDB0), mane = m(Tile.FLEECE, 0xD0662A);
        quad(c, fur, belly, .95, .62, .22, .3);
        double[] tip = tail(c, fur, new double[] {0, .72, -.46}, .7, .045, .35, .08);
        blob(c, mane, tip[0], tip[1], tip[2], .08, .1, .08, 0, 1, -.3);
        blob(c, mane, HEAD[0], HEAD[1] + .02, HEAD[2] - .1, .34, .34, .22, 0, 0, 1);
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI * 2 / 12, dx = Math.cos(a), dy = Math.sin(a);
            spike(c, mane, HEAD[0] + dx * .26, HEAD[1] + .02 + dy * .26, HEAD[2] - .12, dx, dy, -.35, .2, .08);
        }
        beastHead(c, fur, belly, .24, .15, 0);
        chestStar(c, HEAD[1] - .3, HEAD[2] + .05);
        TOP = Math.max(TOP, HEAD[1] + .5);
    }

    /** Keeper of the Maiden: a gentle white doe with soft gold spots and a crown of flowers. */
    private static void keeperDoe(FxCanvas c, int col) {
        Material fur = m(Tile.FUR, 0xF3EDE4), belly = m(Tile.FLEECE, 0xFBF8F2), spot = m(Tile.FLEECE, 0xE8C98A);
        quad(c, fur, belly, .85, .78, .13, .22);
        for (int k = 0; k < 6; k++)
            flat(c, spot, (k % 2 == 0 ? -.16 : .16), .95 - (k % 3) * .04, .25 - k * .09, .05, .04, .05, 0, 1, 0);
        double[] tip = tail(c, fur, new double[] {0, .92, -.42}, .15, .05, .6, .2);
        blob(c, belly, tip[0], tip[1], tip[2], .06, .06, .05, 0, 1, 0);
        beastHead(c, fur, belly, .18, .32, 1);
        for (int k = 0; k < 9; k++) {
            double a = k * Math.PI * 2 / 9;
            gball(c, HEAD[0] + Math.cos(a) * .15, HEAD[1] + .13, HEAD[2] + Math.sin(a) * .13, .035, 1f,
                    k % 3 == 0 ? 0xF6F2EA : k % 3 == 1 ? 0xF2A8C0 : col);
        }
        chestStar(c, HEAD[1] - .28, HEAD[2] + .05);
    }

    /** Keeper of the Scales: a round owl with tufted ears holding a golden balance whose pans gently sway. */
    private static void keeperOwl(FxCanvas c, int col) {
        Material body = m(Tile.FEATHERS, mix(col, 0x6E5A8A, .5f)), wing = m(Tile.FEATHERS, mix(col, 0xFFFFFF, .25f)),
                disc = m(Tile.FLEECE, 0xF4EEE6);
        double y = 1.0 + .06 * Math.sin(AGE * .06);
        blob(c, body, 0, y, 0, .3, .28, .36, 0, 1, 0);                                         // round body
        blob(c, disc, 0, y - .06, .16, .2, .24, .14, 0, 0, 1);                                  // breast
        double flap = .2 * Math.sin(AGE * .15);
        for (int s = -1; s <= 1; s += 2)
            wing(c, wing, s * .26, y + .12, 0, s * Math.cos(.9 + flap), -Math.sin(.9 + flap) * .2 - .8, -.2, .36, .2);
        for (int s = -1; s <= 1; s += 2) spike(c, GOLD, s * .08, y - .38, .08, 0, -1, .3, .08, .03); // talons
        HEAD[0] = 0; HEAD[1] = y + .5; HEAD[2] = .02;
        blob(c, body, 0, HEAD[1], HEAD[2], .25, .23, .22, 0, 0, 1);
        for (int s = -1; s <= 1; s += 2) {
            flat(c, disc, s * .095, HEAD[1] - .01, HEAD[2] + .17, .11, .12, .05, s * .3, 0, 1);  // facial disc
            spike(c, wing, s * .15, HEAD[1] + .17, HEAD[2] - .02, s * .3, 1, 0, .15, .05);        // ear tufts
            flat(c, BLUSH, s * .15, HEAD[1] - .09, HEAD[2] + .17, .035, .018, .015, s * .4, 0, 1);
        }
        eyesAt(c, HEAD, .095, .01, .22, .05, EYE);
        spike(c, GOLD, 0, HEAD[1] - .06, HEAD[2] + .22, 0, -.6, 1, .08, .03);
        double tilt = .2 * Math.sin(AGE * .04);
        double[] beam = {0, y - .55, .35};
        cap(c, GOLD, new double[] {0, y - .2, .3}, beam, .02);
        for (int s = -1; s <= 1; s += 2) {
            double ex = s * .4, ey = beam[1] + s * tilt * .3;
            cap(c, GOLD, beam, new double[] {ex, ey, beam[2]}, .02);
            for (int k = -1; k <= 1; k += 2)
                cap(c, GOLD, new double[] {ex, ey, beam[2]}, new double[] {ex + k * .1, ey - .3, beam[2]}, .008);
            blob(c, GOLD, ex, ey - .32, beam[2], .14, .14, .03, 0, 1, 0);
            gball(c, ex, ey - .27, beam[2], .07, .8f, s < 0 ? col : 0xFFE6A0);
        }
        chestStar(c, y + .1, .3);
        TOP = HEAD[1] + .35;
    }

    /** Keeper of the Scorpion: an amber scorpion with broad pincers and a segmented tail arched over a glowing sting. */
    private static void keeperScorpion(FxCanvas c, int col) {
        Material plate = m(Tile.CHITIN, 0xE0B050), dark = m(Tile.CHITIN, mix(col, 0x3A2030, .4f));
        double y = .3;
        for (int k = 0; k < 4; k++)
            blob(c, k % 2 == 0 ? plate : dark, 0, y, .3 - k * .2, .26 - k * .02, .14, .14, 0, 0, 1);
        for (int s = -1; s <= 1; s += 2)
            for (int k = 0; k < 4; k++) {
                double z = .25 - k * .17, sw = .03 * Math.sin(AGE * .1 + k + s);
                double[] hip = {s * .22, y, z}, knee = {s * .45, y + .12 + sw, z}, foot = {s * .56, .02, z + sw};
                cap(c, dark, hip, knee, .03);
                cap(c, dark, knee, foot, .025);
            }
        for (int s = -1; s <= 1; s += 2) {
            double open = .3 + .2 * Math.sin(AGE * .2 + s);
            double[] sh = {s * .2, y + .02, .4}, cl = {s * .32, y + .1, .78};
            cap(c, plate, sh, cl, .05);
            blob(c, plate, cl[0], cl[1], cl[2], .1, .08, .12, 0, 0, 1);
            spike(c, plate, cl[0], cl[1] + .03, cl[2] + .1, -s * .2, open, 1, .16, .04);
            spike(c, dark, cl[0], cl[1] - .03, cl[2] + .1, -s * .2, -open * .5, 1, .14, .035);
        }
        double[] prev = {0, y + .05, -.32};
        for (int k = 1; k <= 7; k++) {
            double t = k / 7.0, a = t * Math.PI * .95;
            double[] p = {.04 * Math.sin(AGE * .1 + k), y + .05 + Math.sin(a) * .85, -.32 - Math.sin(a) * .2 + (1 - Math.cos(a)) * .22};
            cap(c, k % 2 == 0 ? plate : dark, prev, p, .08 - t * .035);
            prev = p;
        }
        spike(c, dark, prev[0], prev[1], prev[2], 0, -.4, 1, .2, .045);
        gball(c, prev[0], prev[1] - .03, prev[2] + .17, .07, .9f, col);
        HEAD[0] = 0; HEAD[1] = y + .1; HEAD[2] = .46;
        eyesAt(c, HEAD, .085, .02, 0, .045, EYE);
        flat(c, MOUTH, 0, y + .02, .58, .035, .015, .015, 0, 0, 1);
        chestStar(c, y + .16, .1);
        TOP = y + 1.05;
    }

    /** Keeper of the Archer: a chestnut horse with a saddle in its colour, a quiver, and a bow of light over its back. */
    private static void keeperHorse(FxCanvas c, int col) {
        Material coat = m(Tile.FUR, 0x8A5232), mane = m(Tile.FLEECE, 0x3A2416), saddle = m(Tile.BROCADE, col);
        horse(c, coat, DARK, mane, 1.0, 0, false);
        blob(c, saddle, 0, 1.17, -.05, .26, .3, .06, 0, 1, 0);
        hem(c, 1.13, .26, .03, GOLD_RGB, ALPHA);
        blob(c, m(Tile.EARTH, 0x6B4A2E), .26, 1.05, -.3, .06, .06, .22, .2, 1, -.4);
        for (int k = -1; k <= 1; k++)
            cap(c, STEELM, new double[] {.28 + k * .02, 1.25, -.38}, new double[] {.3 + k * .03, 1.38, -.45}, .01);
        double h = .95;                                                                         // neck and cute head
        HEAD[0] = 0; HEAD[1] = h + .7; HEAD[2] = .62;
        cap(c, coat, new double[] {0, h + .2, .35}, HEAD, .14);
        for (int k = 0; k < 5; k++) spike(c, mane, 0, h + .3 + k * .08, .34 + k * .05, 0, .3, -1, .2, .05);
        beastHead(c, coat, m(Tile.FUR, 0xC48A62), .2, .35, 1);
        blob(c, mane, HEAD[0], HEAD[1] + .17, HEAD[2] + .07, .09, .06, .08, 0, .5, 1);       // forelock
        double by = 1.75, bz = -.15;                                                           // the bow of light
        for (int side = -1; side <= 1; side += 2)
            for (int k = 0; k < 6; k++) {
                double t = k / 5.0;
                gball(c, 0, by + side * t * .4, bz + Math.cos(t * Math.PI / 2) * .1, .035, .9f, 0xFFE08A);
            }
        cap(c, GOLD, new double[] {0, by + .4, bz}, new double[] {0, by - .4, bz}, .006);
        chestStar(c, 1.0, .45);
        TOP = Math.max(TOP, by + .5);
    }

    /** Keeper of the Sea-Goat: a white goat with swept horns and a beard, its hindquarters curling into a fish tail. */
    private static void keeperSeaGoat(FxCanvas c, int col) {
        Material hide = m(Tile.FUR, 0xEAE4D6), muzzle = m(Tile.FLEECE, 0xF7F2EA), scales = m(Tile.SCALES, mix(col, 0x2F9D94, .7f));
        double by = .85 + .06 * Math.sin(AGE * .07);
        blob(c, hide, 0, by, .1, .25, .25, .32, 0, 0, 1);
        for (int s = -1; s <= 1; s += 2) {
            double sw = Math.sin(AGE * .1 + (s < 0 ? 0 : Math.PI)) * .15;
            double[] top = {s * .14, by - .1, .25}, hoof = {s * .14, by - .5, .32 + sw};
            cap(c, hide, top, hoof, .06);
            blob(c, DARK, hoof[0], hoof[1], hoof[2], .06, .05, .07, 0, 0, 1);
        }
        double[] prev = {0, by, -.1};
        for (int k = 1; k <= 6; k++) {
            double t = k / 6.0, sw = .2 * Math.sin(AGE * .1 - k * .7) * (.4 + t);
            double[] p = {sw, by - t * .6 + t * t * .55, -.1 - t * .75};
            cap(c, scales, prev, p, .22 - t * .15);
            prev = p;
        }
        fin(c, scales, prev[0], prev[1], prev[2], .28);
        HEAD[0] = 0; HEAD[1] = by + .4; HEAD[2] = .42;
        cap(c, hide, new double[] {0, by + .1, .25}, HEAD, .11);
        beastHead(c, hide, muzzle, .19, .3, 2);
        spike(c, muzzle, HEAD[0], HEAD[1] - .2, HEAD[2] + .17, 0, -1, .2, .16, .04);
        for (int s = -1; s <= 1; s += 2)
            spike(c, DARK, s * .07, HEAD[1] + .14, HEAD[2] - .02, s * .25, .65, -.75, .4, .045);
        chestStar(c, by + .05, .38);
        TOP = Math.max(TOP, HEAD[1] + .5);
    }

    /** Keeper of the Water-Bearer: a river otter on a turning column of water, an urn on its shoulder pouring light. */
    private static void keeperOtter(FxCanvas c, int col) {
        Material fur = m(Tile.FUR, 0x8A5A3C), belly = m(Tile.FLEECE, 0xF0DCC0), urn = m(Tile.FILIGREE, mix(col, GOLD_RGB, .5f));
        for (int k = 0; k < 4; k++) {
            double t = k / 3.0, a = AGE * .08 + k * 1.1;
            blob(c, Materials.WATER, Math.cos(a) * .05, .08 + t * .5, Math.sin(a) * .05, .3 - t * .08, .3 - t * .08, .13,
                    Math.sin(a) * .3, 1, Math.cos(a) * .3);
        }
        double by = 1.0;
        blob(c, fur, 0, by, 0, .22, .2, .32, 0, 1, .1);
        blob(c, belly, 0, by - .02, .12, .15, .1, .25, 0, 1, .1);
        double[] tip = tail(c, fur, new double[] {0, by - .25, -.15}, .45, .07, -.2, .08);
        blob(c, fur, tip[0], tip[1], tip[2], .07, .03, .12, 0, 0, 1);
        double ux = .24, uy = by + .42, uz = -.02;
        cap(c, fur, new double[] {.16, by + .2, .04}, new double[] {ux, uy - .1, .05}, .05);
        cap(c, fur, new double[] {-.16, by + .2, .04}, new double[] {-.1, by + .05, .18}, .05);
        blob(c, urn, ux, uy, uz, .15, .17, .15, .3, .2, 1);
        gring(c, ux + .05, uy + .1, uz + .09, .09, .02, GOLD_RGB, 1f, .3, .6, .7);
        for (int k = 0; k < 8; k++) {
            double t = k / 7.0, wob = .03 * Math.sin(AGE * .3 - k);
            gball(c, ux + .1 + t * .12 + wob, uy + .05 - t * t * 1.1, uz + .18 + t * .55, .07 - t * .02, .7f, col);
        }
        HEAD[0] = 0; HEAD[1] = by + .44; HEAD[2] = .04;
        beastHead(c, fur, belly, .19, .12, 0);
        for (int s = -1; s <= 1; s += 2)
            for (int k = -1; k <= 1; k += 2)
                cap(c, belly, new double[] {s * .07, HEAD[1] - .07, HEAD[2] + .21},
                        new double[] {s * .2, HEAD[1] - .07 + k * .02, HEAD[2] + .18}, .006);
        chestStar(c, by + .1, .23);
    }

    /** Keeper of the Fishes: two plump koi, one in its colour and one in pearl, circling a ribbon of light. */
    private static void keeperFishes(FxCanvas c, int col) {
        for (int t = 0; t < 2; t++) {
            double a = AGE * .03 + t * Math.PI, rr = .5;
            double x = Math.cos(a) * rr, z = Math.sin(a) * rr, y = 1.0 + .15 * Math.sin(AGE * .06 + t * 2);
            fish(c, m(Tile.SCALES, t == 0 ? col : 0xF6EEF2), m(Tile.MEMBRANE, t == 0 ? mix(col, 0xFFFFFF, .4f) : 0xF7B48A),
                    x, y, z, -Math.sin(a), 0, Math.cos(a), 1.0, AGE * .25 + t);
        }
        for (int k = 0; k < 12; k++) {
            double a = AGE * .03 + k * Math.PI / 6;
            gball(c, Math.cos(a) * .5, 1.0 + .15 * Math.sin(AGE * .06 + k), Math.sin(a) * .5, .025, .6f, 0xF7E6FF);
        }
        TOP = 1.55;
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

    // ---------------------------------------------------------------- silver keys

    /** The Little Dog: a round white pup with fluffy ears and a star-tipped tail. */
    private static void plue(FxCanvas c) {
        Material fur = m(Tile.FLEECE, 0xF8F6F2), belly = m(Tile.FLEECE, 0xEDEBFA);
        quad(c, fur, belly, .55, .48, .22, .3);
        blob(c, fur, HEAD[0], HEAD[1], HEAD[2], .25, .22, .22, 0, 0, 1);
        blob(c, belly, HEAD[0], HEAD[1] - .07, HEAD[2] + .17, .11, .08, .08, 0, 0, 1);
        blob(c, DARK, HEAD[0], HEAD[1] - .03, HEAD[2] + .25, .035, .03, .03, 0, 0, 1);
        for (int s = -1; s <= 1; s += 2) blob(c, fur, HEAD[0] + s * .22, HEAD[1] + .02, HEAD[2] - .03, .07, .15, .1, s * .3, -1, 0);
        eyesAt(c, HEAD, .09, .05, .19, .035, EYE);
        double wag = Math.sin(AGE * .5) * .5;
        spike(c, fur, 0, .55, -.27, wag, .9, -.4, .2, .05);
        gball(c, wag * .2, .76, -.35, .06, 1f, STARLIGHT);
    }

    /** The Harp: a bard in sky-blue robes playing a lyre whose strings shine; notes drift up when she strikes. */
    private static void lyra(FxCanvas c) {
        Material robeM = m(Tile.SILK, 0x7FB4E6), over = m(Tile.BROCADE, 0xF4F1EA), hair = m(Tile.SILK, 0xF0D07A);
        robe(c, robeM, GOLD, 1.0, .46);
        torso(c, over, GOLD, .92, 1.0, 1.52);
        restHands(1.52, .29);
        LH[0] = -.16; LH[1] = 1.3; LH[2] = .3;
        RH[0] = .1; RH[1] = 1.22 + .05 * Math.sin(AGE * .4); RH[2] = .34;
        arms(c, over, SKIN, 1.52, .29, .062);
        // The lyre: two curved horns on a base, five strings of light.
        double lx = -.06, ly = 1.05, lz = .38;
        blob(c, GOLD, lx, ly, lz, .14, .03, .04, 1, 0, 0);
        for (int s = -1; s <= 1; s += 2) {
            cap(c, GOLD, new double[] {lx + s * .12, ly, lz}, new double[] {lx + s * .2, ly + .25, lz}, .02);
            cap(c, GOLD, new double[] {lx + s * .2, ly + .25, lz}, new double[] {lx + s * .12, ly + .45, lz}, .02);
        }
        cap(c, GOLD, new double[] {lx - .14, ly + .42, lz}, new double[] {lx + .14, ly + .42, lz}, .015);
        for (int k = -2; k <= 2; k++) cap(c, GOLD, new double[] {lx + k * .04, ly + .02, lz}, new double[] {lx + k * .04, ly + .41, lz}, .004);
        for (int k = 0; k < 4; k++) {
            double t = ((AGE * .02 + k * .25) % 1.0);
            gball(c, lx + .3 * Math.sin(t * 6 + k), ly + .5 + t * 1.2, lz, .04, (float) (1 - t), 0xBFE4FF);
        }
        neckHead(1.52, .25);
        face(c, SKIN, .15);
        hairLong(c, hair, .15, .5);
        eyes(c, .055, .02, .14, EYE);
        chestStar(c, 1.36, .16);
    }

    /** The Clock: a floating pendulum clock with brass arms, its hands turning and its pendulum swinging. */
    private static void horologium(FxCanvas c) {
        Material wood = m(Tile.EARTH, 0x6E4426), brass = GOLD, face = m(Tile.PORCELAIN, 0xF6EEDC);
        double h = .2 + .06 * Math.sin(AGE * .06);
        slab(c, wood, 0, 1.0 + h, 0, .55, 1.4, .34);
        blob(c, wood, 0, 1.78 + h, 0, .32, .22, .2, 0, 0, 1);
        blob(c, face, 0, 1.45 + h, .17, .22, .22, .03, 0, 0, 1);
        gring(c, 0, 1.45 + h, .18, .23, .02, GOLD_RGB, 1f, 0, 0, 1);
        double ah = AGE * .02, am = AGE * .2;
        cap(c, DARK, new double[] {0, 1.45 + h, .21}, new double[] {Math.sin(ah) * .12, 1.45 + h + Math.cos(ah) * .12, .21}, .015);
        cap(c, DARK, new double[] {0, 1.45 + h, .21}, new double[] {Math.sin(am) * .18, 1.45 + h + Math.cos(am) * .18, .21}, .01);
        double sw = Math.sin(AGE * .2) * .35;
        double[] piv = {0, 1.15 + h, .18}, bob = {Math.sin(sw) * .45, 1.15 + h - Math.cos(sw) * .45, .18};
        cap(c, brass, piv, bob, .012);
        blob(c, brass, bob[0], bob[1], bob[2], .08, .08, .02, 0, 0, 1);
        for (int s = -1; s <= 1; s += 2) {
            double[] sh = {s * .3, 1.45 + h, 0};
            double reach = s > 0 ? Math.sin(ATT * Math.PI) * .4 : 0;
            double[] hd = {s * .55, 1.05 + h + reach * .5, .15 + reach};
            cap(c, brass, sh, hd, .035);
            blob(c, brass, hd[0], hd[1], hd[2], .06, .06, .06, 0, 0, 1);
        }
        gball(c, -.1, 1.82 + h, .19, .035, 1f, EYE);
        gball(c, .1, 1.82 + h, .19, .035, 1f, EYE);
        chestStar(c, 1.95 + h, .1);
    }

    /** Sheltering Horologium: full-size wooden grandfather clock standing around the summoner with a clear glass door. */
    private static void horologiumShelter(FxCanvas c) {
        Material wood = m(Tile.EARTH, 0x6E4426), brass = GOLD, face = m(Tile.PORCELAIN, 0xF6EEDC);
        // Base pedestal and open back/side casing framing the summoner inside.
        slab(c, wood, 0, .04, -.02, 1.18, .08, .92);
        slab(c, brass, 0, .09, -.02, 1.08, .03, .84);
        slab(c, wood, 0, 1.12, -.38, 1.06, 2.08, .12);
        slab(c, wood, -.47, 1.12, -.01, .12, 2.08, .86);
        slab(c, wood, .47, 1.12, -.01, .12, 2.08, .86);
        // Brass door rails framing the clear front glass pane.
        slab(c, brass, -.41, 1.08, .39, .05, 1.96, .05);
        slab(c, brass, .41, 1.08, .39, .05, 1.96, .05);
        slab(c, brass, 0, .14, .39, .86, .05, .05);
        slab(c, brass, 0, 2.04, .39, .86, .05, .05);
        // Upper clock hood and dial above the summoner's head.
        slab(c, wood, 0, 2.15, -.01, 1.24, .14, .94);
        slab(c, wood, 0, 2.50, -.02, .88, .58, .72);
        blob(c, wood, 0, 2.84, -.02, .42, .22, .32, 0, 0, 1);
        blob(c, face, 0, 2.50, .35, .25, .25, .035, 0, 0, 1);
        gring(c, 0, 2.50, .37, .26, .025, GOLD_RGB, 1f, 0, 0, 1);
        double ah = AGE * .02, am = AGE * .2;
        cap(c, DARK, new double[] {0, 2.50, .395}, new double[] {Math.sin(ah) * .13, 2.50 + Math.cos(ah) * .13, .395}, .015);
        cap(c, DARK, new double[] {0, 2.50, .395}, new double[] {Math.sin(am) * .19, 2.50 + Math.cos(am) * .19, .395}, .01);
        // Pendulum kept low in the lower window so the summoner inside remains clear.
        double sw = Math.sin(AGE * .2) * .3;
        double[] piv = {0, .70, .30}, bob = {Math.sin(sw) * .35, .70 - Math.cos(sw) * .35, .30};
        cap(c, brass, piv, bob, .012);
        blob(c, brass, bob[0], bob[1], bob[2], .07, .07, .02, 0, 0, 1);
        // Outer brass clock arms, eyes, and crown star.
        for (int s = -1; s <= 1; s += 2) {
            double[] sh = {s * .55, 1.68, -.02};
            double[] hd = {s * .80, 1.24, .14};
            cap(c, brass, sh, hd, .04);
            blob(c, brass, hd[0], hd[1], hd[2], .065, .065, .065, 0, 0, 1);
        }
        gball(c, -.12, 2.86, .28, .04, 1f, EYE);
        gball(c, .12, 2.86, .28, .04, 1f, EYE);
        chestStar(c, 3.04, .12);
        // Translucent front glass door (no bubble) showing the summoner inside.
        FR.at(0, 1.09, .40, A);
        FR.dir(0, 0, 1, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.76, 1.84, .02);
        MeshFx.body(SLAB, POSE, Tile.ICE, Materials.argb(.17f * ALPHA, 0xDCEEFF),
                Materials.argb(.11f * ALPHA, 0x9BC4E6), c.light(), c.translucent());
    }

    /** The Southern Cross: a great floating stone cross set with its five stars, a pair of stone hands at its sides. */
    private static void crux(FxCanvas c) {
        Material stone = m(Tile.EARTH, 0x8E8A9C), dark = m(Tile.EARTH, 0x4E4A5C);
        double h = .3 + .06 * Math.sin(AGE * .05);
        slab(c, stone, 0, 1.1 + h, 0, .3, 1.7, .26);
        slab(c, stone, 0, 1.45 + h, 0, 1.05, .28, .24);
        slab(c, dark, 0, .25 + h, 0, .42, .18, .34);
        double[][] stars = {{0, 1.85}, {0, .55}, {-.42, 1.45}, {.42, 1.45}, {.12, 1.2}};
        for (int k = 0; k < stars.length; k++)
            gball(c, stars[k][0], stars[k][1] + h, .15, k == 4 ? .05 : .08, 1f, k == 4 ? STARLIGHT : EYE);
        for (int s = -1; s <= 1; s += 2) {
            double reach = s > 0 ? Math.sin(ATT * Math.PI) * .4 : 0;
            blob(c, stone, s * .75, 1.2 + h + .05 * Math.sin(AGE * .08 + s), .1 + reach, .1, .13, .08, 0, 0, 1);
        }
        gring(c, 0, 1.45 + h, -.15, .55, .02, GOLD_RGB, .7f, 0, 0, 1);
    }

    /** The Compass: a floating mariner's compass in turning gimbal rings, its needle swinging to the foe. */
    private static void pyxis(FxCanvas c) {
        double h = .8 + .08 * Math.sin(AGE * .07);
        blob(c, GOLD, 0, h, 0, .3, .07, .3, 0, 1, 0);
        blob(c, m(Tile.PORCELAIN, 0xF6EEDC), 0, h + .05, 0, .26, .02, .26, 0, 1, 0);
        double needle = Math.sin(AGE * .1) * .3;
        double nx = Math.sin(needle), nz = Math.cos(needle);
        spike(c, m(Tile.CHITIN, 0xC8462F), 0, h + .08, 0, nx, 0, nz, .24, .03);
        spike(c, STEELM, 0, h + .08, 0, -nx, 0, -nz, .24, .03);
        gring(c, 0, h, 0, .42, .02, GOLD_RGB, 1f, Math.sin(AGE * .04), 0, Math.cos(AGE * .04));
        gring(c, 0, h, 0, .5, .02, GOLD_RGB, .8f, 0, Math.cos(AGE * .05), Math.sin(AGE * .05));
        for (int s = -1; s <= 1; s += 2) {                                                     // little wings
            sheet(c, m(Tile.FEATHERS, 0xF4F1EA), s * .28, h + .05, 0, s, .3 + .3 * Math.sin(AGE * .4), 0, 0, 0, 1, .4, .22);
        }
        gball(c, 0, h + .12, 0, .05, 1f, EYE);
    }

    /** The Chisel: a floating star-crystal core ringed by engraver's blades that fly out when it strikes. */
    private static void caelum(FxCanvas c) {
        double h = 1.15 + .08 * Math.sin(AGE * .07);
        blob(c, m(Tile.ICE, 0xBFD9F2), 0, h, 0, .22, .22, .22, 0, 1, 0);
        gball(c, 0, h, 0, .13, 1f, EYE);
        double out = .45 + Math.sin(ATT * Math.PI) * .35;
        for (int k = 0; k < 4; k++) {
            double a = AGE * .08 + k * Math.PI / 2;
            double x = Math.cos(a) * out, z = Math.sin(a) * out;
            spike(c, STEELM, x, h, z, Math.cos(a), 0, Math.sin(a), .32, .05);
            blob(c, m(Tile.EARTH, 0x6E4426), x, h, z, .05, .05, .12, -Math.cos(a), 0, -Math.sin(a));
        }
        gring(c, 0, h, 0, .5, .015, GOLD_RGB, .7f, 0, 1, 0);
    }

    /** The Serpent-Bearer: a hooded healer with a staff and a great serpent coiled about the shoulders. */
    private static void ophiuchus(FxCanvas c) {
        Material robeM = m(Tile.SILK, 0x3E5A4A), over = m(Tile.BROCADE, 0x7A8C5A), snake = m(Tile.SCALES, 0x4FA36A),
                belly = m(Tile.SCALES, 0xE6D28A);
        robe(c, robeM, GOLD, 1.0, .5);
        torso(c, over, GOLD, 1.0, 1.0, 1.55);
        restHands(1.55, .32);
        LH[0] = -.38; LH[1] = 1.2; LH[2] = .2;
        arms(c, over, SKIN, 1.55, .32, .07);
        cap(c, m(Tile.EARTH, 0x8A5A34), new double[] {-.4, .05, .22}, new double[] {-.38, 2.05, .2}, .03);
        gball(c, -.38, 2.1, .2, .07, 1f, 0x9AF2B0);
        // The serpent: coils round the shoulders and lifts its head over the right shoulder at the foe.
        double strike = Math.sin(ATT * Math.PI);
        double[] prev = null;
        for (int k = 0; k <= 16; k++) {
            double t = k / 16.0, a = t * Math.PI * 2.2 + .5;
            double[] p = t < .8
                    ? new double[] {Math.cos(a) * .36, 1.5 + t * .15 + .03 * Math.sin(AGE * .2 + k), Math.sin(a) * .26}
                    : new double[] {.3 + (t - .8) * .5, 1.75 + (t - .8) * 1.2, .1 + (t - .8) * (1.5 + strike * 2.5)};
            if (prev != null) cap(c, k % 3 == 0 ? belly : snake, prev, p, .07 - t * .02);
            prev = p;
        }
        blob(c, snake, prev[0], prev[1], prev[2] + .05, .07, .05, .1, 0, 0, 1);
        for (int s = -1; s <= 1; s += 2) gball(c, prev[0] + s * .04, prev[1] + .03, prev[2] + .1, .018, 1f, EYE);
        neckHead(1.55, .25);
        face(c, SKIN, .15);
        blob(c, over, HEAD[0], HEAD[1] + .04, HEAD[2] - .05, .2, .22, .2, 0, .1, 1);            // hood
        eyes(c, .055, .02, .14, EYE);
        chestStar(c, 1.4, .17);
    }

    /** The Crow: a big black bird with a silver sheen, hovering and diving. */
    private static void corvus(FxCanvas c) {
        bird(c, m(Tile.FEATHERS, 0x24222E), m(Tile.FEATHERS, 0x3A3850), 1.0, 1.4, .35);
        beak(c, DARK, .2, .05);
        for (int k = 0; k < 4; k++)
            sheet(c, m(Tile.FEATHERS, 0x24222E), 0, HEADY - .2, -.35, k * .06 - .09, -.3, -1, 1, 0, 0, .4, .1);
    }

    // ---------------------------------------------------------------- bronze keys

    private static void lepus(FxCanvas c) {
        Material fur = m(Tile.FUR, 0xC9B6A0), pale = m(Tile.FLEECE, 0xF4EEE6);
        double hop = Math.abs(Math.sin(WALK * .5)) * .25 * AMT;
        FR.at(0, hop, 0, A);
        FR.set(A[0], A[1], A[2], FR.r, FR.u, FR.f);
        quad(c, fur, pale, .6, .4, .2, .26);
        blob(c, fur, HEAD[0], HEAD[1], HEAD[2], .17, .16, .2, 0, 0, 1);
        for (int s = -1; s <= 1; s += 2) {
            spike(c, fur, HEAD[0] + s * .07, HEAD[1] + .1, HEAD[2] - .05, s * .15, 1, -.25 - .1 * Math.sin(AGE * .1 + s), .45, .06);
        }
        blob(c, pale, 0, .5, -.32, .1, .1, .1, 0, 0, 1);
        eyesAt(c, HEAD, .1, .03, .14, .03, EYE);
    }

    private static void delphinus(FxCanvas c) {
        double a = AGE * .07;
        double x = Math.cos(a) * .7, z = Math.sin(a) * .7, y = .9 + .55 * Math.sin(a * 2);
        double dy = Math.cos(a * 2) * .8;
        fish(c, m(Tile.BELLY, 0x6F9FC8), m(Tile.MEMBRANE, 0x4E7FA8), x, y, z, -Math.sin(a), dy, Math.cos(a), 1.8, AGE * .4);
        hem(c, .05, .7, .1, 0x9AE8F7, .5f * ALPHA);
    }

    private static void columba(FxCanvas c) {
        bird(c, m(Tile.FEATHERS, 0xF6F4F0), m(Tile.FEATHERS, 0xE4E6F2), 1.0, 1.3, .3);
        beak(c, m(Tile.BONE, 0xE8B890), .1, .035);
        cap(c, m(Tile.SILK, 0x6E9E5A), new double[] {HEADX, HEADY - .05, HEADZ + .14}, new double[] {HEADX + .15, HEADY - .08, HEADZ + .2}, .015);
        for (int k = 0; k < 3; k++) blob(c, m(Tile.SILK, 0x8EBE6A), HEADX + .06 + k * .04, HEADY - .07, HEADZ + .17 + k * .01, .025, .01, .035, 1, 0, 0);
    }

    private static void grus(FxCanvas c) {
        Material body = m(Tile.FEATHERS, 0xC9CED8), dark = m(Tile.FEATHERS, 0x3A3E48);
        for (int s = -1; s <= 1; s += 2) {                                                     // long legs
            double sw = Math.sin(WALK * .6662 + (s < 0 ? Math.PI : 0)) * .4 * AMT;
            cap(c, DARK, new double[] {s * .08, .95, 0}, new double[] {s * .08, .05, sw * .4}, .022);
        }
        blob(c, body, 0, 1.1, 0, .22, .2, .38, 0, .15, 1);
        for (int s = -1; s <= 1; s += 2) sheet(c, body, s * .18, 1.18, -.05, s * .3, -.1, -1, 0, 1, 0, .5, .22);
        sheet(c, dark, 0, 1.12, -.3, 0, -.2, -1, 1, 0, 0, .3, .25);
        double[] prev = {0, 1.2, .3};
        for (int k = 1; k <= 4; k++) {
            double[] p = {0, 1.2 + k * .14, .3 + Math.sin(k * .5) * .12};
            cap(c, k < 2 ? body : m(Tile.FEATHERS, 0xF4F4F4), prev, p, .045);
            prev = p;
        }
        HEADX = 0; HEADY = prev[1] + .04; HEADZ = prev[2] + .03;
        blob(c, m(Tile.FEATHERS, 0xF4F4F4), HEADX, HEADY, HEADZ, .07, .07, .09, 0, 0, 1);
        gball(c, HEADX, HEADY + .06, HEADZ, .03, 1f, 0xE0403A);
        spike(c, m(Tile.BONE, 0xD8C490), HEADX, HEADY, HEADZ + .07, 0, -.05 - .4 * Math.sin(ATT * Math.PI), 1, .22, .025);
        eyesAt(c, new double[] {HEADX, HEADY, HEADZ}, .045, .02, .07, .018, EYE);
    }

    private static void lacerta(FxCanvas c) {
        Material scales = m(Tile.SCALES, 0x5FA34A), belly = m(Tile.SCALES, 0xD8E0A0);
        quad(c, scales, belly, .8, .3, .16, .24);
        blob(c, scales, HEAD[0], HEAD[1], HEAD[2] + .05, .14, .1, .22, 0, 0, 1);
        double[] prev = {0, .3, -.4};
        for (int k = 1; k <= 5; k++) {
            double[] p = {Math.sin(AGE * .2 - k * .6) * .1 * k / 5, .28 - k * .04, -.4 - k * .14};
            cap(c, scales, prev, p, .08 - k * .012);
            prev = p;
        }
        for (int k = 0; k < 4; k++) spike(c, m(Tile.SCALES, 0xE8B33A), 0, .45 - k * .01, .25 - k * .15, 0, 1, -.2, .1, .03);
        eyesAt(c, HEAD, .09, .05, .1, .03, EYE);
    }

    private static void tucana(FxCanvas c) {
        bird(c, m(Tile.FEATHERS, 0x1E1E26), m(Tile.FEATHERS, 0x2A2A34), 1.0, 1.25, .3);
        blob(c, m(Tile.FEATHERS, 0xF4F0E0), HEADX, HEADY - .05, HEADZ + .05, .09, .08, .06, 0, 0, 1);
        blob(c, m(Tile.FILIGREE, 0xF29A2E), HEADX, HEADY - .01, HEADZ + .22, .07, .08, .2, 0, -.2, 1);
        spike(c, DARK, HEADX, HEADY - .03, HEADZ + .38, 0, -.3, 1, .08, .04);
    }

    private static void sculptor(FxCanvas c) {
        Material stone = m(Tile.EARTH, 0xB8B2A6), dark = m(Tile.EARTH, 0x6E6A62), apron = m(Tile.SILK, 0x8A6A4A);
        legs(c, stone, dark, .85, .15, .11);
        torso(c, stone, dark, 1.35, .88, 1.5);
        panel(c, apron, 0, 1.3, .24, 0, -1, .1, .6, .35);
        restHands(1.5, .42);
        double lift = Math.sin(ATT * Math.PI);
        RH[1] += .5 * lift; RH[2] += .3;
        LH[2] += .3; LH[1] += .15;
        arms(c, stone, stone, 1.5, .42, .11);
        cap(c, m(Tile.EARTH, 0x8A5A34), RH, new double[] {RH[0], RH[1] + .3, RH[2] + .1}, .03);
        slab(c, dark, RH[0], RH[1] + .35, RH[2] + .1, .2, .14, .14);
        spike(c, STEELM, LH[0], LH[1], LH[2] + .05, 0, -.3, 1, .3, .03);
        neckHead(1.5, .2);
        slab(c, stone, HEAD[0], HEAD[1], HEAD[2], .28, .28, .26);
        for (int k = 0; k < 4; k++) blob(c, dark, -.1 + k * .07, HEAD[1] + .1, HEAD[2] + .13, .03, .02, .01, 0, 0, 1);
        eyes(c, .06, .02, .14, EYE);
        chestStar(c, 1.35, .24);
    }

    private static void fornax(FxCanvas c) {
        Material iron = m(Tile.IRON, 0x5A5560), rust = m(Tile.IRON, 0x8A5A3A);
        legs(c, iron, rust, .7, .2, .14);
        slab(c, iron, 0, 1.15, 0, .85, .9, .6);
        slab(c, rust, 0, 1.62, 0, .9, .1, .62);
        double glow = .6 + .4 * Math.sin(AGE * .2) + ATT;
        slab(c, DARK, 0, 1.05, .3, .45, .35, .05);
        gball(c, 0, 1.05, .32, .22, (float) Math.min(1, glow * .7), 0xFF7A2A);
        gball(c, 0, 1.05, .33, .1, 1f, 0xFFE07A);
        for (int s = -1; s <= 1; s += 2) {
            double[] sh = {s * .48, 1.4, 0};
            double reach = s > 0 ? Math.sin(ATT * Math.PI) * .5 : 0;
            double[] hd = {s * .6, .9 + reach * .4, .25 + reach};
            cap(c, iron, sh, hd, .1);
            slab(c, rust, hd[0], hd[1], hd[2], .2, .2, .2);
        }
        cap(c, rust, new double[] {.2, 1.65, -.1}, new double[] {.2, 2.05, -.1}, .08);         // chimney
        for (int k = 0; k < 3; k++) {
            double t = (AGE * .03 + k / 3.0) % 1.0;
            gball(c, .2 + .1 * Math.sin(t * 5), 2.1 + t * .8, -.1, .08 + t * .1, (float) (.4 * (1 - t)), 0x8A8A8A);
        }
        gball(c, -.15, 1.45, .31, .04, 1f, EYE);
        gball(c, .0, 1.45, .31, .04, 1f, EYE);
    }

    private static void sagitta(FxCanvas c) {
        double h = 1.1 + .1 * Math.sin(AGE * .08), spin = AGE * .15;
        double lunge = Math.sin(ATT * Math.PI) * .6;
        cap(c, m(Tile.EARTH, 0xC9A26A), new double[] {0, h, -.6 + lunge}, new double[] {0, h, .5 + lunge}, .04);
        spike(c, m(Tile.ICE, 0xE6F2FF), 0, h, .45 + lunge, 0, 0, 1, .35, .09);
        for (int k = 0; k < 3; k++) {
            double a = spin + k * Math.PI * 2 / 3;
            sheet(c, m(Tile.FEATHERS, 0xF4F1EA), 0, h, -.5 + lunge, Math.cos(a), Math.sin(a), 0, 0, 0, -1, .18, .3);
        }
        gball(c, 0, h, .8 + lunge, .08, .9f, EYE);
    }

    private static void triangulum(FxCanvas c) {
        double h = 1.15 + .08 * Math.sin(AGE * .06);
        FR.at(0, h, -.1, A);
        FR.dir(0, 0, 1, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(AGE * .04).scale(.42 * S, .42 * S, .2 * S);
        paint(c, TRI, m(Tile.ICE, 0xA8E0F0));
        gball(c, 0, h + .1, 0, .12, 1f, EYE);
        for (int k = 0; k < 3; k++) {
            double a = -AGE * .07 + k * Math.PI * 2 / 3, r = .7 + Math.sin(ATT * Math.PI) * .4;
            FR.at(Math.cos(a) * r, h + .1 * Math.sin(AGE * .1 + k), Math.sin(a) * r, A);
            FR.dir(Math.cos(a), 0, Math.sin(a), D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(AGE * .1 + k).scale(.12 * S, .12 * S, .06 * S);
            paint(c, TRI, GOLD);
        }
    }

    private static void apus(FxCanvas c) {
        bird(c, m(Tile.FEATHERS, 0x3EA870), m(Tile.FEATHERS, 0xE8A23A), 1.0, 1.35, .3);
        beak(c, m(Tile.BONE, 0x2A2A34), .09, .03);
        for (int k = -2; k <= 2; k++) {                                                        // long tail plumes
            double sw = .2 * Math.sin(AGE * .1 + k);
            sheet(c, m(Tile.FEATHERS, k % 2 == 0 ? 0xF2C84A : 0xE05A6A), k * .05, HEADY - .25, -.3, k * .25 + sw, -.6, -1,
                    1, 0, 0, .9, .08);
        }
        for (int k = 0; k < 3; k++) spike(c, m(Tile.FEATHERS, 0x3AB0E0), HEADX + (k - 1) * .04, HEADY + .08, HEADZ - .03, (k - 1) * .3, 1, -.4, .14, .02);
    }

    private static void norma(FxCanvas c) {
        double h = 1.0 + .08 * Math.sin(AGE * .07), tilt = .2 * Math.sin(AGE * .04) + ATT * .8;
        FR.at(0, h, 0, A);
        Material wood = m(Tile.EARTH, 0xC99A5A);
        double ct = Math.cos(tilt), st = Math.sin(tilt);
        slab(c, wood, -.3 * ct, h - .3 * st, 0, .7, .1, .06);
        slab(c, wood, -.6 * ct + .35 * st, h + .35 * ct - .3 * st, 0, .1, .7, .06);
        for (int k = 0; k < 6; k++) blob(c, DARK, -.55 * ct + k * .1 * ct, h - .55 * st + k * .1 * st + .04, .035, .006, .02, .005, 0, 0, 1);
        slab(c, m(Tile.ICE, 0xA8F0C0), .25, h + .25, 0, .4, .1, .08);                          // the level, its bubble
        gball(c, .25 + .1 * Math.sin(AGE * .05), h + .27, .03, .035, 1f, EYE);
        gring(c, -.3, h + .1, 0, .55, .015, GOLD_RGB, .6f, 0, 0, 1);
    }

    // ---------------------------------------------------------------- uncommon keys

    private static void cygnus(FxCanvas c) {
        Material white = m(Tile.FEATHERS, 0xF8F8F6);
        bird(c, white, white, 1.15, 1.2, .22);
        double[] prev = {0, HEADY - .1, HEADZ - .1};
        HEADY += .3; HEADZ += .05;
        cap(c, white, prev, new double[] {HEADX, HEADY, HEADZ}, .05);
        blob(c, white, HEADX, HEADY, HEADZ, .07, .07, .1, 0, 0, 1);
        spike(c, m(Tile.FILIGREE, 0xE88A3A), HEADX, HEADY - .01, HEADZ + .08, 0, -.3, 1, .12, .03);
        eyesAt(c, new double[] {HEADX, HEADY, HEADZ}, .045, .02, .07, .018, EYE);
    }

    private static void draco(FxCanvas c) {
        Material scales = m(Tile.SCALES, 0x3E7A4A), belly = m(Tile.BELLY, 0xE6C86A), wing = m(Tile.MEMBRANE, 0x6AAA7A);
        quad(c, scales, belly, .95, .62, .3, .32);
        for (int s = -1; s <= 1; s += 2) {
            double flap = .45 * Math.sin(AGE * .2) + .7;
            wing(c, wing, s * .2, .8, .1, s, flap, -.35, .7, .5);
        }
        blob(c, scales, HEAD[0], HEAD[1] + .05, HEAD[2] + .08, .15, .13, .26, 0, -.1, 1);
        for (int s = -1; s <= 1; s += 2) spike(c, HORNS, s * .08, HEAD[1] + .15, HEAD[2] - .02, s * .2, .5, -1, .3, .035);
        double[] prev = {0, .62, -.47};
        for (int k = 1; k <= 6; k++) {
            double[] p = {Math.sin(AGE * .15 - k * .5) * .12 * k / 6, .62 - k * .06, -.47 - k * .15};
            cap(c, scales, prev, p, .1 - k * .013);
            prev = p;
        }
        spike(c, belly, prev[0], prev[1], prev[2], 0, 0, -1, .15, .06);
        if (ATT > 0) for (int k = 0; k < 4; k++) gball(c, HEAD[0], HEAD[1], HEAD[2] + .35 + k * .25 * ATT, .08 + k * .04, (float) (ATT * .8), 0xFFB04A);
        eyesAt(c, HEAD, .07, .08, .2, .03, EYE);
    }

    private static void pegasus(FxCanvas c) {
        Material coat = m(Tile.FUR, 0xF6F4F0), mane = m(Tile.FLEECE, 0xBFD8F2), wing = m(Tile.FEATHERS, 0xF8F8F6);
        horse(c, coat, m(Tile.BONE, 0xD8C49A), mane, 1.0, .1, true);
        for (int s = -1; s <= 1; s += 2) {
            double flap = .45 * Math.sin(AGE * .15) + .8;
            wing(c, wing, s * .22, 1.15, .25, s, flap, -.3, .75, .45);
            wing(c, wing, s * .22, 1.12, .05, s * .8, flap * .8, -.5, .55, .35);
        }
    }

    private static void orion(FxCanvas c) {
        Material tunic = m(Tile.BROCADE, 0x6A3A2A), pelt = m(Tile.FUR, 0xC9963A), hair = m(Tile.SILK, 0x2A1E16);
        legs(c, m(Tile.SILK, 0x4A3A2A), m(Tile.EARTH, 0x5A3E2A), .93, .13, .09);
        torso(c, tunic, GOLD, 1.2, .95, 1.57);
        for (int k = -1; k <= 1; k++) gball(c, k * .1, 1.0, .22, .04, 1f, 0xBFD8FF);         // the belt of three stars
        blob(c, pelt, -.2, 1.62, -.02, .28, .14, .22, -.4, .3, 1);                              // pelt over one shoulder
        panel(c, pelt, -.25, 1.62, -.1, -.1, -1, -.3, .8, .35);
        restHands(1.57, .38);
        double lift = Math.sin(ATT * Math.PI);
        RH[1] += .55 * lift; RH[2] += .15 + .2 * lift;
        arms(c, tunic, SKIN, 1.57, .38, .085);
        double[] tip = {RH[0] + .05, RH[1] + .65 - lift * .3, RH[2] - .2 + lift * .7};
        cap(c, m(Tile.EARTH, 0x7A5232), RH, tip, .05);
        blob(c, m(Tile.EARTH, 0x7A5232), tip[0], tip[1], tip[2], .1, .1, .14, tip[0] - RH[0], tip[1] - RH[1], tip[2] - RH[2]);
        neckHead(1.57, .25);
        face(c, SKIN, .15);
        hairShort(c, hair, .15);
        blob(c, hair, HEAD[0], HEAD[1] - .12, HEAD[2] + .08, .12, .07, .08, 0, 0, 1);           // beard
        eyes(c, .055, .02, .14, EYE);
        chestStar(c, 1.42, .23);
    }

    private static void perseus(FxCanvas c) {
        Material tunic = m(Tile.SILK, 0x2F5A9A), bronze = m(Tile.FILIGREE, 0xC08A3A), hair = m(Tile.SILK, 0x6A4A2A);
        legs(c, m(Tile.SILK, 0xE8DCC4), bronze, .93, .12, .08);
        torso(c, tunic, bronze, 1.05, .95, 1.55);
        panel(c, m(Tile.SILK, 0xA83A3A), 0, 1.6, -.2, 0, -1, -.3, 1.1, .5);                     // cape
        restHands(1.55, .34);
        LH[0] = -.3; LH[1] = 1.3; LH[2] = .35;
        double cut = Math.sin(ATT * Math.PI);
        RH[1] += .3 * cut; RH[2] += .2 + .3 * cut;
        arms(c, tunic, SKIN, 1.55, .34, .07);
        double[] tip = {RH[0] - .2 * cut, RH[1] + .65 - cut * .5, RH[2] + .1 + cut * .5};
        cap(c, STEELM, RH, tip, .025);
        blob(c, bronze, RH[0], RH[1] + .05, RH[2], .08, .02, .03, 1, 0, 0);
        blob(c, bronze, LH[0] - .02, LH[1], LH[2] + .06, .3, .3, .04, 0, 0, 1);                // round mirror shield
        blob(c, m(Tile.ICE, 0xD8F0FF), LH[0] - .02, LH[1], LH[2] + .09, .24, .24, .02, 0, 0, 1);
        neckHead(1.55, .25);
        face(c, SKIN, .15);
        blob(c, bronze, HEAD[0], HEAD[1] + .06, HEAD[2] - .02, .17, .14, .17, 0, .1, 1);       // helm
        for (int s = -1; s <= 1; s += 2)                                                       // its little wings
            sheet(c, m(Tile.FEATHERS, 0xF4F1EA), s * .16, HEAD[1] + .08, HEAD[2] - .02, s, .6, -.4, 0, 0, -1, .22, .12);
        eyes(c, .055, .02, .14, EYE);
        chestStar(c, 1.42, .2);
    }

    private static void cassiopeia(FxCanvas c) {
        Material gown = m(Tile.BROCADE, 0x7A2A5A), trim = GOLD, hair = m(Tile.SILK, 0x1E1A2A);
        robe(c, gown, trim, 1.0, .55);
        torso(c, gown, trim, .95, 1.0, 1.52);
        panel(c, m(Tile.SILK, 0x3A1A4A), 0, 1.6, -.2, 0, -1, -.35, 1.45, .6);                   // royal mantle
        restHands(1.52, .3);
        RH[0] = .3; RH[1] = 1.4; RH[2] = .3;
        arms(c, gown, SKIN, 1.52, .3, .065);
        blob(c, trim, RH[0], RH[1] + .15, RH[2] + .02, .1, .12, .02, 0, 0, 1);                 // hand mirror
        gball(c, RH[0], RH[1] + .15, RH[2] + .04, .07, .8f, 0xF2D0FF);
        neckHead(1.52, .25);
        face(c, SKIN, .15);
        hairLong(c, hair, .15, .6);
        double[][] w = {{-.14, .14}, {-.07, .06}, {0, .14}, {.07, .06}, {.14, .14}};            // crown: the W of five stars
        for (double[] p : w) {
            spike(c, trim, p[0], HEAD[1] + .12, HEAD[2] + .02, p[0], 1, 0, p[1] + .04, .025);
            gball(c, p[0] * 1.15, HEAD[1] + .14 + p[1], HEAD[2] + .02, .03, 1f, STARLIGHT);
        }
        eyes(c, .055, .02, .14, EYE);
        chestStar(c, 1.36, .16);
    }

    private static void andromeda(FxCanvas c) {
        Material gown = m(Tile.SILK, 0xDCE8F6), hair = m(Tile.SILK, 0xA83A2A);
        robe(c, gown, m(Tile.SILK, 0x8AB0E0), 1.0, .48);
        torso(c, gown, GOLD, .92, 1.0, 1.52);
        restHands(1.52, .29);
        double cast = Math.sin(ATT * Math.PI);
        LH[2] += .2 + .4 * cast; RH[2] += .2 + .4 * cast; LH[1] += .2 * cast; RH[1] += .2 * cast;
        arms(c, gown, SKIN, 1.52, .29, .062);
        for (int s = -1; s <= 1; s += 2) {                                                     // broken chains of light
            double[] hd = s < 0 ? LH : RH;
            gring(c, hd[0], hd[1] + .06, hd[2] - .04, .06, .02, GOLD_RGB, 1f, 0, 1, 0);
            for (int k = 1; k <= 6; k++) {
                double t = k / 6.0;
                gring(c, hd[0] + s * t * .15, hd[1] - t * .5 + .05 * Math.sin(AGE * .1 + k), hd[2] - t * .3, .04, .012,
                        0xBFD8FF, (float) (1 - t * .7), k % 2, 0, (k + 1) % 2);
            }
        }
        neckHead(1.52, .25);
        face(c, SKIN, .15);
        hairLong(c, hair, .15, .7);
        eyes(c, .055, .02, .14, EYE);
        chestStar(c, 1.36, .16);
    }

    private static void phoenix(FxCanvas c) {
        Material flame = m(Tile.EMBER, 0xF26A2A), gold = m(Tile.FEATHERS, 0xF2C84A);
        bird(c, flame, gold, 1.15, 1.45, .25);
        beak(c, GOLD, .1, .035);
        for (int k = 0; k < 5; k++) {
            double t = (AGE * .05 + k / 5.0) % 1.0;
            gball(c, Math.sin(k * 2.1) * .2, HEADY - .3 - t * .6, -.3 - t * .7, .12 * (1 - t) + .04, (float) (.8 * (1 - t)), k % 2 == 0 ? 0xFFB04A : 0xFF6A2A);
        }
        for (int k = 0; k < 3; k++) spike(c, gold, HEADX + (k - 1) * .05, HEADY + .08, HEADZ - .04, (k - 1) * .3, 1, -.5, .2, .025);
        gball(c, 0, HEADY - .25, 0, .45, .25f, 0xFF8A3A);
    }

    private static void ursaMinor(FxCanvas c) {
        Material fur = m(Tile.FUR, 0x7A5A44), muzzle = m(Tile.FLEECE, 0xD8C0A0);
        quad(c, fur, fur, .75, .55, .24, .36);
        blob(c, fur, HEAD[0], HEAD[1], HEAD[2], .22, .2, .2, 0, 0, 1);
        blob(c, muzzle, HEAD[0], HEAD[1] - .06, HEAD[2] + .17, .1, .08, .08, 0, 0, 1);
        blob(c, DARK, HEAD[0], HEAD[1] - .02, HEAD[2] + .24, .04, .03, .03, 0, 0, 1);
        for (int s = -1; s <= 1; s += 2) blob(c, fur, HEAD[0] + s * .15, HEAD[1] + .17, HEAD[2] - .02, .07, .07, .04, 0, 0, 1);
        gball(c, HEAD[0], HEAD[1] + .14, HEAD[2] + .15, .045, 1f, STARLIGHT);                 // the pole star on its brow
        eyesAt(c, HEAD, .09, .05, .17, .03, EYE);
    }

    private static void hydra(FxCanvas c) {
        Material scales = m(Tile.SCALES, 0x2E6A7A), belly = m(Tile.BELLY, 0x9AD0C0);
        hem(c, .05, .75, .2, 0x4FA9D2, .6f * ALPHA);
        for (int k = 0; k < 6; k++) {
            double a = AGE * .1 + k;
            blob(c, Materials.WATER, Math.cos(a) * .5, .1, Math.sin(a) * .5, .25, .08, .25, 0, 1, 0);
        }
        blob(c, scales, 0, .45, 0, .45, .35, .45, 0, 1, 0);
        for (int h = -1; h <= 1; h++) {
            double strike = h == 0 ? Math.sin(ATT * Math.PI) : 0;
            double[] prev = {h * .2, .6, 0};
            for (int k = 1; k <= 6; k++) {
                double t = k / 6.0;
                double[] p = {h * (.2 + t * .45) + .06 * Math.sin(AGE * .12 + k + h), .6 + t * 1.3 - strike * t * .3,
                        .1 * Math.sin(AGE * .1 + k * .7 + h) + strike * t * .9};
                cap(c, k % 2 == 0 ? belly : scales, prev, p, .12 - t * .05);
                prev = p;
            }
            blob(c, scales, prev[0], prev[1], prev[2] + .08, .1, .08, .15, 0, -.1, 1);
            eyesAt(c, prev, .05, .04, .14, .022, EYE);
        }
    }

    /** Anything not listed (a future key): a bright orb with a ring. */
    private static void orb(FxCanvas c) {
        gball(c, 0, 1.2, 0, .25, 1f, EYE);
        gring(c, 0, 1.2, 0, .45, .02, GOLD_RGB, .8f, 0, 1, 0);
    }

    // ---------------------------------------------------------------- body plans

    /** Two legs that step with the walk. */
    private static void legs(FxCanvas c, Material leg, Material boot, double hipY, double spread, double thick) {
        for (int s = -1; s <= 1; s += 2) {
            double sw = Math.cos(WALK * .6662 + (s < 0 ? Math.PI : 0)) * .6 * AMT;
            double half = (hipY - .05) / 2;
            double bend = Math.max(0, -sw) * .7 + .06;
            double[] hip = {s * spread, hipY + bob(), 0};
            double[] knee = {s * spread, hip[1] - half * Math.cos(sw), half * Math.sin(sw)};
            double a2 = sw - bend;
            double[] foot = {s * spread, knee[1] - half * Math.cos(a2), knee[2] + half * Math.sin(a2)};
            cap(c, leg, hip, knee, thick);
            cap(c, leg, knee, foot, thick * .85);
            blob(c, boot, foot[0], foot[1] + .03, foot[2] + .06, thick * 1.05, thick * .7, thick * 1.6, 0, 0, 1);
        }
    }

    private static double bob() {
        return Math.abs(Math.cos(WALK * .6662)) * .04 * AMT;
    }

    /** A long skirt or robe from the waist to the ground, swaying a little. */
    private static void robe(FxCanvas c, Material cloth, Material hemM, double waist, double width) {
        FR.at(0, .04, 0, A);
        FR.dir(.04 * Math.sin(AGE * .05), 1, -.08 * AMT, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(width * S, width * .85 * S, (waist + .1) * S);
        paint(c, ROBE, cloth);
        hem(c, .08, width * .96, .05, hemM.lit(), .9f * ALPHA);
    }

    /** Hips, belly and chest; a belt at the waist. */
    private static void torso(FxCanvas c, Material top, Material trim, double bulk, double waist, double shoulder) {
        double b = bob(), mid = (waist + shoulder) / 2;
        blob(c, top, 0, waist + b, 0, .19 * bulk, .12, .14 * bulk, 0, 1, 0);
        blob(c, top, 0, mid + b, .01, .2 * bulk, (shoulder - waist) * .38, .15 * bulk, 0, 1, 0);
        blob(c, top, 0, shoulder - .12 + b, .02, .26 * bulk, .17, .17 * bulk, 0, 1, 0);
        hem(c, waist + .06 + b, .2 * bulk, .045, trim.lit(), .9f * ALPHA);
    }

    private static void pauldrons(FxCanvas c, Material m, double shoulder, double x) {
        for (int s = -1; s <= 1; s += 2) blob(c, m, s * x, shoulder + bob(), 0, .14, .08, .15, s, .5, 0);
    }

    /** The hands' rest places, swinging with the walk; the right hand strikes forward on an attack. */
    private static void restHands(double shoulder, double x) {
        double b = bob();
        for (int s = -1; s <= 1; s += 2) {
            double sw = -Math.cos(WALK * .6662 + (s < 0 ? Math.PI : 0)) * .28 * AMT;
            double[] h = s < 0 ? LH : RH;
            h[0] = s * (x + .05);
            h[1] = shoulder - .58 + b;
            h[2] = .04 + sw;
        }
        if (ATT > 0) {
            double k = Math.sin(ATT * Math.PI);
            RH[0] = RH[0] * (1 - k) + .12 * k;
            RH[1] = RH[1] * (1 - k) + (shoulder - .05) * k;
            RH[2] = RH[2] * (1 - k) + .72 * k;
        }
    }

    private static void arms(FxCanvas c, Material sleeve, Material hand, double shoulder, double x, double thick) {
        armsAt(c, sleeve, hand, shoulder, x, thick, 0);
    }

    private static void armsAt(FxCanvas c, Material sleeve, Material hand, double shoulder, double x, double thick,
                               double z) {
        double b = bob();
        for (int s = -1; s <= 1; s += 2) {
            double[] h = s < 0 ? LH : RH;
            double[] sh = {s * x, shoulder - .03 + b, z};
            double[] el = {(sh[0] + h[0]) / 2 + s * .07, (sh[1] + h[1]) / 2 - .02, (sh[2] + h[2]) / 2 - .06};
            blob(c, sleeve, sh[0], sh[1], sh[2], thick * 1.25, thick * 1.2, thick * 1.25, 0, 1, 0);
            cap(c, sleeve, sh, el, thick);
            cap(c, sleeve, el, h, thick * .85);
            blob(c, hand, h[0], h[1], h[2], thick * .95, thick * 1.05, thick * .95, 0, 0, 1);
        }
    }

    private static void neckHead(double shoulder, double up) {
        HEAD[0] = 0;
        HEAD[1] = shoulder + up + bob();
        HEAD[2] = .02;
    }

    private static void face(FxCanvas c, Material skin, double r) {
        animeFace(c, skin, BROW, r, MOOD);
    }

    /**
     * An anime face (Brad, Dec 21: "make them look better"): a rounded skull over a tapered chin, large eyes with ink
     * lashes, an iris in the key's light with a pupil and a bright catch-light, brows, a small mouth and a little blush.
     * {@code mood}: 0 calm, 1 smiling (eyes closed in happy arcs), 2 fierce (brows down), 3 shy (blush, eyes low).
     */
    private static void animeFace(FxCanvas c, Material skin, Material brow, double r, int mood) {
        double hx = HEAD[0], hy = HEAD[1], hz = HEAD[2];
        cap(c, skin, new double[] {hx, hy - r - .12, hz - .02}, new double[] {hx, hy - r * .5, hz}, r * .34);
        blob(c, skin, hx, hy + r * .06, hz - r * .04, r * .98, r * 1.0, r * .96, 0, 0, 1);         // skull
        blob(c, skin, hx, hy - r * .42, hz + r * .2, r * .66, r * .6, r * .68, 0, -.35, 1);        // cheeks and chin
        double ez = hz + r * .8, ey = hy - r * .12;
        int iris = mix(EYE, 0x1A1430, .35f), deep = mix(EYE, 0x120E22, .72f);
        for (int s = -1; s <= 1; s += 2) {
            double ex = hx + s * r * .4;
            if (mood == 1) {                                                                    // happy closed arcs
                cap(c, DARK, new double[] {ex - r * .17, ey - r * .02, ez}, new double[] {ex, ey + r * .08, ez + r * .03},
                        r * .035);
                cap(c, DARK, new double[] {ex, ey + r * .08, ez + r * .03}, new double[] {ex + r * .17, ey - r * .02, ez},
                        r * .035);
            } else {
                double look = mood == 3 ? -r * .05 : 0;
                flat(c, EYE_WHITE, ex, ey, ez, r * .2, r * .25, r * .07, s * .3, 0, 1);
                flat(c, m(Tile.PORCELAIN, iris), ex - s * r * .02, ey - r * .03 + look, ez + r * .045, r * .15, r * .2,
                        r * .05, s * .3, 0, 1);
                flat(c, m(Tile.PORCELAIN, deep), ex - s * r * .02, ey - r * .05 + look, ez + r * .07, r * .075, r * .11,
                        r * .04, s * .3, 0, 1);
                gball(c, ex - s * r * .07, ey + r * .06 + look, ez + r * .1, r * .055, 1f, 0xFFFFFF);
                gball(c, ex + s * r * .04, ey - r * .1 + look, ez + r * .1, r * .028, .9f, 0xFFFFFF);
                gball(c, ex, ey - r * .04, ez + r * .06, r * .16, .22f, EYE);                // the key's light
                // Upper lash line, thick at the outer corner, and a flick.
                cap(c, DARK, new double[] {ex + s * r * .2, ey + r * .14, ez + r * .03},
                        new double[] {ex - s * r * .17, ey + r * .2, ez + r * .06}, r * .045);
                cap(c, DARK, new double[] {ex + s * r * .2, ey + r * .14, ez + r * .03},
                        new double[] {ex + s * r * .3, ey + r * .2, ez - r * .02}, r * .03);
            }
            double tilt = mood == 2 ? -.12 : mood == 3 ? .06 : 0;                             // brows
            cap(c, brow, new double[] {ex - s * r * .16, ey + r * (.4 + tilt), ez + r * .04},
                    new double[] {ex + s * r * .18, ey + r * (.44 - tilt * .5), ez}, r * .035);
            if (mood == 3 || mood == 1)
                flat(c, BLUSH, ex + s * r * .05, ey - r * .34, ez - r * .02, r * .12, r * .05, r * .03, s * .5, 0, 1);
        }
        if (mood == 1) {                                                                       // open smile
            flat(c, MOUTH, hx, hy - r * .58, hz + r * .8, r * .12, r * .07, r * .04, 0, -.2, 1);
        } else {
            cap(c, MOUTH, new double[] {hx - r * .08, hy - r * .58, hz + r * .8},
                    new double[] {hx + r * .08, hy - r * (mood == 2 ? .6 : .57), hz + r * .8}, r * .02);
        }
        FACE_DONE = true;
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

    /** Hair styles for {@link #hairStyle}. */
    private static final int BOB = 0, LONG = 1, PONY = 2, SPIKY = 3, MANE = 4, BUNS = 5, SWEPT = 6, BRAID = 7;

    /**
     * Anime hair over the skull: a crown that frames the face, a fringe of soft points over the brow, side locks, then
     * the style's own shape behind. Strands sway with the walk.
     */
    private static void hairStyle(FxCanvas c, Material hair, double r, int style, double len) {
        double hx = HEAD[0], hy = HEAD[1], hz = HEAD[2], sway = .05 * Math.sin(AGE * .05) + .12 * AMT;
        blob(c, hair, hx, hy + r * .3, hz - r * .2, r * 1.08, r * .92, r * 1.04, 0, .25, 1);           // crown
        blob(c, hair, hx, hy + r * .05, hz - r * .45, r * .98, r * .95, r * .75, 0, 0, 1);              // back of head
        if (style == MANE || style == SWEPT) {
            for (int k = -3; k <= 3; k++)                                                          // swept-back points
                spike(c, hair, hx + k * r * .26, hy + r * (.75 - Math.abs(k) * .08), hz + r * .5,
                        k * .25, .55, -1, r * (1.3 - Math.abs(k) * .1), r * .28);
            for (int s = -1; s <= 1; s += 2)
                spike(c, hair, hx + s * r * .45, hy + r * .55, hz + r * .72, s * .55, -.6, .2, r * .55, r * .14);
        } else {
            for (int k = -2; k <= 2; k++)                                                          // the fringe
                spike(c, hair, hx + k * r * .28, hy + r * .62, hz + r * .62, k * .22, -1, .38,
                        r * (.62 - Math.abs(k) * .06), r * .2);
        }
        if (style == SPIKY || style == MANE)
            for (int k = 0; k < 7; k++) {
                double a = -1.2 + k * .4;
                spike(c, hair, hx + Math.sin(a) * r * .6, hy + r * .55 + Math.cos(a) * r * .3, hz - r * .35,
                        Math.sin(a) * .9, .7 + Math.cos(a) * .4, -.6, r * (style == MANE ? 1.35 : .9), r * .3);
            }
        for (int s = -1; s <= 1; s += 2)                                                           // side locks
            spike(c, hair, hx + s * r * .86, hy + r * .1, hz + r * .2, s * .12, -1, .1,
                    r * (style == SPIKY || style == MANE || style == SWEPT ? .7 : 1.15), r * .2);
        switch (style) {
            case LONG -> {
                panel(c, hair, hx, hy + r * .35, hz - r * .78, .04 * Math.sin(AGE * .05), -1, -.25 - sway, len, r * 2.1);
                for (int s = -1; s <= 1; s += 2)
                    panel(c, hair, hx + s * r * .72, hy, hz - r * .35, s * .15, -1, -.15 - sway, len * .8, r * .8);
            }
            case BOB -> {
                for (int s = -1; s <= 1; s += 2)
                    blob(c, hair, hx + s * r * .62, hy - r * .35, hz - r * .2, r * .5, r * .62, r * .72, s * .2, -1, 0);
                blob(c, hair, hx, hy - r * .3, hz - r * .55, r * .95, r * .65, r * .6, 0, -1, 0);
            }
            case PONY -> {
                double[] prev = {hx, hy + r * .7, hz - r * .8};
                blob(c, GOLD, prev[0], prev[1], prev[2], r * .16, r * .16, r * .12, 0, 0, 1);
                for (int k = 1; k <= 5; k++) {
                    double[] p = {hx + Math.sin(AGE * .06 + k) * r * .12, hy + r * .7 - k * len * .2,
                            hz - r * .9 - k * r * (.25 + sway) + k * k * r * .02};
                    cap(c, hair, prev, p, r * (.3 - k * .035));
                    prev = p;
                }
            }
            case BUNS -> {
                for (int s = -1; s <= 1; s += 2) {
                    blob(c, hair, hx + s * r * .72, hy + r * .78, hz - r * .2, r * .36, r * .36, r * .36, 0, 0, 1);
                    panel(c, hair, hx + s * r * .8, hy + r * .6, hz - r * .35, s * .2, -1, -.2 - sway, len, r * .45);
                }
            }
            case BRAID -> {
                double[] prev = {hx, hy - r * .2, hz - r * .8};
                for (int k = 1; k <= 7; k++) {
                    double[] p = {hx + Math.sin(AGE * .05 + k * .7) * r * .1, hy - r * .2 - k * len * .14,
                            hz - r * .95 - k * r * sway * .5};
                    blob(c, hair, p[0], p[1], p[2], r * .2, r * .17, r * .2, 0, 1, 0);
                    prev = p;
                }
                blob(c, GOLD, prev[0], prev[1] - r * .15, prev[2], r * .12, r * .08, r * .12, 0, 1, 0);
            }
            case SWEPT -> {
                for (int k = -1; k <= 1; k++)
                    spike(c, hair, hx + k * r * .4, hy + r * .2, hz - r * .8, k * .2, -.5, -1, r * .9, r * .3);
            }
            default -> { }
        }
    }

    private static void hairLong(FxCanvas c, Material hair, double r, double len) {
        hairStyle(c, hair, r, LONG, len);
    }

    private static void hairShort(FxCanvas c, Material hair, double r) {
        hairStyle(c, hair, r, SPIKY, 0);
    }

    private static void eyes(FxCanvas c, double x, double y, double z, int rgb) {
        if (FACE_DONE) return;                                                                 // the anime face has its own
        eyesAt(c, HEAD, x, y, z, .028, rgb);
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

    /** The celestial sign every spirit wears: a small gold star with its key's light. */
    private static void chestStar(FxCanvas c, double y, double z) {
        FR.at(0, y + bob(), z, A);
        FR.dir(0, 0, 1, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(AGE * .02).scale(.06 * S, .06 * S, .02 * S);
        paint(c, STAR, GOLD);
        gball(c, 0, y + bob(), z + .02, .05, .5f, EYE);
    }

    /** A slow ring of star motes round the spirit's feet. */
    private static void motes(FxCanvas c) {
        for (int k = 0; k < 5; k++) {
            double a = AGE * .03 + k * Math.PI * 2 / 5;
            gball(c, Math.cos(a) * .8, .3 + .2 * Math.sin(AGE * .07 + k), Math.sin(a) * .8, .04, .8f,
                    k % 2 == 0 ? EYE : STARLIGHT);
        }
    }

    private static void ramHorn(FxCanvas c, int side, double hy, double hz, Material m) {
        double[] prev = {side * .1, hy + .1, hz};
        for (int k = 1; k <= 7; k++) {
            double a = k * .85;
            double[] p = {side * (.13 + .1 * (1 - Math.cos(a)) * .9), hy + .1 + Math.sin(a) * .11 - k * .01,
                    hz - .03 - Math.sin(a * .5) * .1};
            cap(c, m, prev, p, .045 - k * .004);
            prev = p;
        }
    }

    private static void crook(FxCanvas c, double x, double y, double z) {
        Material wood = m(Tile.EARTH, 0x9A6B3E);
        double[] prev = {x, y, z};
        for (int k = 1; k <= 5; k++) {
            double a = k * .6;
            double[] p = {x, y + Math.sin(a) * .13, z + (1 - Math.cos(a)) * .13};
            cap(c, wood, prev, p, .025);
            prev = p;
        }
    }

    private static void fin(FxCanvas c, Material m, double x, double y, double z, double size) {
        double sw = .3 * Math.sin(AGE * .12);
        for (int s = -1; s <= 1; s += 2) sheet(c, m, x, y, z, s * .8 + sw, .2 * s, -1, 0, 1, 0, size * 1.3, size);
    }

    /** A fish swimming along (dx, dy, dz) at (x, y, z): body, flicking tail, fins. */
    private static void fish(FxCanvas c, Material body, Material fins, double x, double y, double z, double dx,
                             double dy, double dz, double size, double phase) {
        double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= l;
        dy /= l;
        dz /= l;
        blob(c, body, x, y, z, .16 * size, .2 * size, .38 * size, dx, dy, dz);
        double tx = x - dx * .4 * size, ty = y - dy * .4 * size, tz = z - dz * .4 * size;
        double flick = .5 * Math.sin(phase);
        sheet(c, fins, tx, ty, tz, -dx + flick * dz, -dy, -dz - flick * dx, 0, 1, 0, .3 * size, .32 * size);
        sheet(c, fins, x, y + .18 * size, z, -dx * .5, .8, -dz * .5, dx, 0, dz, .18 * size, .22 * size);
        eyesAt(c, new double[] {x + dx * .26 * size, y + .04 * size, z + dz * .26 * size}, .07 * size, 0, 0, .025, EYE);
    }

    /** A four-legged body: trunk, legs stepping in diagonal pairs, a neck reaching to HEAD. */
    private static void quad(FxCanvas c, Material fur, Material belly, double len, double h, double leg, double w) {
        double b = Math.abs(Math.cos(WALK * .6662)) * .03 * AMT;
        blob(c, fur, 0, h + b, 0, w, h * .42, len / 2, 0, 0, 1);
        blob(c, belly, 0, h - h * .18 + b, .02, w * .8, h * .3, len * .42, 0, 0, 1);
        for (int fz = -1; fz <= 1; fz += 2)
            for (int s = -1; s <= 1; s += 2) {
                double sw = Math.cos(WALK * .6662 + (s * fz < 0 ? Math.PI : 0)) * .5 * AMT;
                double[] top = {s * w * .7, h - h * .1 + b, fz * len * .33};
                double[] foot = {s * w * .7, .03, fz * len * .33 + Math.sin(sw) * h * .6};
                cap(c, fur, top, foot, leg * .45);
                blob(c, belly, foot[0], foot[1] + .03, foot[2] + .03, leg * .5, leg * .3, leg * .6, 0, 0, 1);
            }
        double lunge = Math.sin(ATT * Math.PI) * .25;
        HEAD[0] = 0;
        HEAD[1] = h + h * .45 + b;
        HEAD[2] = len / 2 + .08 + lunge;
        cap(c, fur, new double[] {0, h + b, len * .38}, HEAD, w * .55);
    }

    /** A horse body for the Archer and the winged horse. */
    private static void horse(FxCanvas c, Material coat, Material hoof, Material mane, double size, double lift,
                              boolean head) {
        double h = .95 + lift, len = 1.2;
        double b = Math.abs(Math.cos(WALK * .6662)) * .04 * AMT;
        blob(c, coat, 0, h + b, -.1, .3, .27, len / 2, 0, 0, 1);
        for (int fz = -1; fz <= 1; fz += 2)
            for (int s = -1; s <= 1; s += 2) {
                double sw = Math.cos(WALK * .6662 + (s * fz < 0 ? Math.PI : 0)) * .55 * AMT;
                double[] top = {s * .18, h - .1 + b, -.1 + fz * .42};
                double[] knee = {s * .18, h * .5 + lift * .5, -.1 + fz * .42 + Math.sin(sw) * .25};
                double[] foot = {s * .18, .05 + lift, -.1 + fz * .42 + Math.sin(sw) * .4 - (fz < 0 ? .05 : 0)};
                cap(c, coat, top, knee, .08);
                cap(c, coat, knee, foot, .055);
                blob(c, hoof, foot[0], foot[1], foot[2], .07, .05, .08, 0, 0, 1);
            }
        double[] prev = {0, h + .1, -.7};
        for (int k = 1; k <= 4; k++) {                                                         // tail
            double[] p = {Math.sin(AGE * .1 + k) * .06, h + .05 - k * .14, -.72 - k * .06};
            cap(c, mane, prev, p, .07 - k * .01);
            prev = p;
        }
        if (!head) return;
        double[] neck = {0, h + .55 + b, .58}, top = {0, h + .2 + b, .35};
        cap(c, coat, top, neck, .14);
        blob(c, coat, 0, neck[1] + .02, neck[2] + .14, .11, .12, .24, 0, -.5, 1);
        for (int k = 0; k < 5; k++)
            spike(c, mane, 0, h + .3 + k * .07 + b, .38 + k * .06, 0, .3, -1, .2, .04);
        for (int s = -1; s <= 1; s += 2) spike(c, coat, s * .06, neck[1] + .14, neck[2] + .02, s * .2, 1, -.2, .12, .03);
        eyesAt(c, new double[] {0, neck[1] + .06, neck[2] + .1}, .09, 0, .05, .025, EYE);
    }

    private static double HEADX, HEADY, HEADZ;

    /** A hovering bird: body, flapping wings, fanned tail; HEADX/Y/Z is its head. */
    private static void bird(FxCanvas c, Material body, Material wing, double size, double y, double flapSpeed) {
        double hy = y + .1 * Math.sin(AGE * .1);
        double dive = Math.sin(ATT * Math.PI) * .3;
        blob(c, body, 0, hy - dive, dive, .2 * size, .2 * size, .34 * size, 0, -.15 - dive, 1);
        double flap = .55 + Math.sin(AGE * flapSpeed) * .6;            // wings held up in a V, beating
        for (int s = -1; s <= 1; s += 2) {
            double[] root = {s * .14 * size, hy + .06 - dive, .04 + dive};
            double ex = s * Math.cos(flap) * .4 * size, ey = Math.sin(flap) * .4 * size;
            wing(c, wing, root[0], root[1], root[2], s * Math.cos(flap), Math.sin(flap), -.3, .42 * size, .36 * size);
            double tip = flap * .7;
            wing(c, wing, root[0] + ex, root[1] + ey, root[2] - .1, s * Math.cos(tip), Math.sin(tip), -.45, .36 * size,
                    .28 * size);
        }
        sheet(c, wing, 0, hy - .02 - dive, -.28 * size + dive, 0, -.15, -1, 1, 0, 0, .3 * size, .26 * size);
        HEADX = 0;
        HEADY = hy + .17 * size - dive;
        HEADZ = .3 * size + dive * 1.5;
        blob(c, body, HEADX, HEADY, HEADZ, .12 * size, .12 * size, .13 * size, 0, 0, 1);
        eyesAt(c, new double[] {HEADX, HEADY, HEADZ}, .075 * size, .03, .08 * size, .022, EYE);
    }

    private static void beak(FxCanvas c, Material m, double len, double r) {
        spike(c, m, HEADX, HEADY - .02, HEADZ + .1, 0, -.15, 1, len + .05, r);
    }

    // ---------------------------------------------------------------- drawing helpers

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

    /** A flat cloth panel hanging from (x, y, z) along (dx, dy, dz), its width across the body. */
    private static void panel(FxCanvas c, Material m, double x, double y, double z, double dx, double dy, double dz,
                              double len, double width) {
        sheet(c, m, x, y, z, dx, dy, dz, 1, 0, 0, len, width);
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

    private static void wing(FxCanvas c, Material m, double x, double y, double z, double lx, double ly, double lz,
                             double len, double width) {
        THICK = .075;
        sheet(c, m, x, y, z, lx, ly, lz, 0, .35, -1, len, width);
        THICK = .035;
    }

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

    private static void gring(FxCanvas c, double x, double y, double z, double r, double tube, int rgb, float alpha,
                              double ax, double ay, double az) {
        FR.at(x, y, z, A);
        FR.dir(ax, ay, az, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(r * S, r * S, Math.max(tube, .01) * S * 4);
        MeshFx.glow(RING, POSE, Materials.argb(Math.min(1f, alpha * ALPHA), rgb), c.glow());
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
