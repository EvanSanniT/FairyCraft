package com.arcaneguilds.magic.client.fx;

import static com.arcaneguilds.magic.client.fx.SpellMotions.BOX;
import static com.arcaneguilds.magic.client.fx.SpellMotions.BLADE;
import static com.arcaneguilds.magic.client.fx.SpellMotions.CRES;
import static com.arcaneguilds.magic.client.fx.SpellMotions.GEM;
import static com.arcaneguilds.magic.client.fx.SpellMotions.LINK;
import static com.arcaneguilds.magic.client.fx.SpellMotions.ORB;
import static com.arcaneguilds.magic.client.fx.SpellMotions.QUILL;
import static com.arcaneguilds.magic.client.fx.SpellMotions.RING;
import static com.arcaneguilds.magic.client.fx.SpellMotions.ROD;
import static com.arcaneguilds.magic.client.fx.SpellMotions.SPIKE;
import static com.arcaneguilds.magic.client.fx.SpellMotions.STAR4;
import static com.arcaneguilds.magic.client.fx.SpellMotions.THIN_CRES;
import static com.arcaneguilds.magic.client.fx.SpellMotions.accent;
import static com.arcaneguilds.magic.client.fx.SpellMotions.bar;
import static com.arcaneguilds.magic.client.fx.SpellMotions.card;
import static com.arcaneguilds.magic.client.fx.SpellMotions.doll;
import static com.arcaneguilds.magic.client.fx.SpellMotions.hard;
import static com.arcaneguilds.magic.client.fx.SpellMotions.letter;
import static com.arcaneguilds.magic.client.fx.SpellMotions.part;
import static com.arcaneguilds.magic.client.fx.SpellMotions.plate;

import java.util.Set;

import com.arcaneguilds.magic.client.fx.ElementFeel.Feel;
import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/**
 * The movement forms, made of the same parts and elements as the spells (Evan, Dec 22 2026: do for the forms what was
 * done for the magic, "give them a feel for what they are"). Held forms are drawn in the mage's own frame: feet at the
 * origin, X to their right, Z the way they face. Taps are drawn from where the mage set off, Z along the way they went.
 */
public final class FormShapes {
    private FormShapes() {}

    private static final double TAU = Math.PI * 2;

    /** Held forms drawn whole by this class. The others only get their element's loose bits from {@link #extras}. */
    public static final Set<String> HELD = Set.of("earth_slide", "flight_armor", "card", "low_gravity", "meteor",
            "ecriture_wings", "dolls", "ride");
    public static final Set<String> TAPS = Set.of("recoil", "vault", "link", "script_dash", "leap", "demon_burst", "star", "blink",
            "exceed_happy", "exceed_carla", "exceed_pantherlily", "exceed_lector", "exceed_frosch", "exceed_volt", "exceed_nox");

    private static final Material PEBBLE = new Material("form_pebble", Materials.Tile.EARTH, 0xA88B6C, 0x5D4934, 0xFFE0B2, 1f, .024f),
            INKED = new Material("form_ink", Materials.Tile.RUNE, 0x5B2E86, 0x1C0B2E, 0xE8D7FF, 1f, .022f),
            RED = new Material("form_card_red", Materials.Tile.CARD, 0xE0483E, 0x9A2230, 0xFFFFFF, 1f, .016f),
            WOOD = new Material("form_staff", Materials.Tile.HIDE, 0x8A5A36, 0x54331C, 0xC99A6A, 1f, .022f),
            STEEL = Materials.STEEL, GOLD = SpellMotions.GOLD, HOLY = SpellMotions.HOLY;

    private static final double[] P = new double[3];
    private static final Frame SIDE = new Frame();

    private static double hash(long i, int salt) {
        return MoveShapes.hash(i, salt);
    }

    private static double frac(double t) {
        return t - Math.floor(t);
    }

    private static FxTarget out;
    private static Frame fr;

    private static void begin(FxTarget target, Frame f, String school, String style, int rgb, double age, boolean low, boolean runs) {
        out = target;
        fr = f;
        SpellMotions.begin(target, f, "arcaneguilds:" + school, style, rgb, age, low, runs);
    }

    private static void bit(Feel feel, int tint, double x, double y, double z, double size, double angle, double alpha, int i) {
        fr.at(x, y, z, P);
        ElementFeel.bit(out, feel, tint, P[0], P[1], P[2], size, angle, (float) alpha, i);
    }

    /** One loose bit of a school's element at a point in the pass's own space, for the forms drawn elsewhere. */
    public static void bit(FxTarget target, String school, String style, int tint, double x, double y, double z, double size, double angle, float alpha, int i) {
        ElementFeel.bit(target, ElementFeel.of("arcaneguilds:" + school, style), tint, x, y, z, size, angle, alpha, i);
    }

    /** A puff of dust kicked up off the ground. */
    public static void dust(FxTarget target, double x, double y, double z, double size, int i) {
        ElementFeel.puff(target, Feel.EARTH, 0xB08C60, x, y, z, size, i, 3 * i);
    }

    // ---- Held forms ----

    /**
     * @param moving 0 standing still to 1 at full speed
     * @param first true for the mage's own first-person view: nothing may hang in front of their eyes
     */
    public static void held(FxTarget target, Frame f, String kind, double age, double moving, boolean low, boolean first) {
        double in = Math.min(1, age / 6);
        switch (kind) {
            case "low_gravity" -> lowGravity(target, f, age, in, low, first);
            case "meteor" -> meteor(target, f, age, in, moving, low, first);
            case "ecriture_wings" -> wings(target, f, age, in, moving, low);
            case "card" -> cardGlide(target, f, age, in, moving, low);
            case "earth_slide" -> earthSlide(target, f, age, in, moving, low);
            case "dolls" -> dolls(target, f, age, in, moving, low, first);
            case "flight_armor" -> flightArmor(target, f, age, in, moving, low);
            case "ride" -> windRide(target, f, age, in, moving, low, first);
            default -> {
                return;
            }
        }
        // Flight Armor's air lines are its own: loose ones could not follow the way it flies.
        SpellMotions.end(kind.equals("flight_armor") ? 0 : first ? .5 * in : in);
    }

    /** The element's own bits round a form that is drawn elsewhere: snow and mist, or spray. */
    public static void extras(FxTarget target, Frame f, String kind, double age, double moving, boolean low, boolean first) {
        switch (kind) {
            case "ice", "devil_ice" -> {
                begin(target, f, "ice_make", "ice", 0x9FD8F6, age, low, false);
                spot(0, .2, 0, .9);
                spot(.5, .4, -.6, .8);
                spot(-.5, .4, -.6, .8);
                for (int i = 0; i < (low ? 2 : 5); i++) {
                    double t = frac(age / 26 + i * .2);
                    f.at((hash(i, 301) - .5) * 1.2, .1 + .35 * t, -.5 - 1.6 * t * moving, P);
                    ElementFeel.puff(target, Feel.ICE, 0x9FD8F6, P[0], P[1], P[2], (.35 + .5 * t) * Math.sin(Math.PI * t) + .05, age, 3 * i);
                }
            }
            case "surf" -> {
                begin(target, f, "water", "water", 0x2F8FE8, age, low, true);
                part(RING, 0, .12, 0, .08 * Math.sin(age * .17), 1, .08 * Math.cos(age * .13), 0, .5, .5, 1, hard());
                spot(-.5, .5, -.7, .7);
                spot(.5, .5, -.7, .7);
                spot(0, .9, -.6, .6);
            }
            default -> {
                return;
            }
        }
        SpellMotions.end(first ? .5 : 1);
    }

    private static final FxPose SPOT = new FxPose();

    private static void spot(double x, double y, double z, double reach) {
        fr.at(x, y, z, P);
        SPOT.origin(P[0], P[1], P[2]).scale(1);
        ElementFeel.spot(SPOT, 0, reach);
    }

    /** Low Gravity: the ground lets go. Broken rock and pebbles drift up round the mage inside slow orbits of violet pull. */
    private static void lowGravity(FxTarget target, Frame f, double age, double in, boolean low, boolean first) {
        begin(target, f, "gravity", "", 0x9B59D0, age, low, false);
        for (int i = 0; i < (low ? 5 : 11); i++) {
            double t = frac(age / 95 + hash(i, 311)), a = i * 2.4 + age * .018, r = .72 + .5 * hash(i, 312);
            double y = 2.3 * t - .05, k = (.12 + .16 * hash(i, 313)) * Math.min(1, 4 * Math.min(t, 1 - t)) * in;
            if (first && y > 1.1) continue;
            part(GEM, Math.cos(a) * r, y, Math.sin(a) * r, Math.sin(age * .04 + i), Math.cos(age * .03 + i * 2), .4, 0, k, k * .72, k * .9,
                    i % 4 == 3 ? hard() : PEBBLE);
        }
        for (int i = 0; i < 3; i++) { // three arcs circling at their own height and tilt
            double a = age * (.07 + .02 * i) + i * 2.1, r = (.98 - .12 * i) * in, y = .25 + .55 * i;
            if (first && y > 1) continue;
            part(THIN_CRES, Math.sin(a) * r, y + .1 * Math.sin(a), Math.cos(a) * r, Math.sin(a), .1, Math.cos(a), 0, r, .7, r, i == 1 ? accent() : hard());
        }
        for (int i = 0; i < (low ? 3 : 8); i++) { // dust falling upward
            double t = frac(age / 40 + hash(i, 314)), a = hash(i, 315) * TAU;
            bit(Feel.SPEED, 0xC79BFF, Math.cos(a) * .85, 2.0 * t, Math.sin(a) * .85, .34 * Math.sin(Math.PI * t), Math.PI / 2, .75, i);
        }
    }

    /** Meteor: the mage is the head of a comet. Starlight burns up off them at rest and streams far behind in flight. */
    private static void meteor(FxTarget target, Frame f, double age, double in, double moving, boolean low, boolean first) {
        begin(target, f, "heavenly_body", "", 0xFFD25A, age, low, false);
        double up = 1 - moving;
        int n = low ? 8 : 20;
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n + .24, x = Math.cos(a) * .5, y = .95 + Math.sin(a) * .8, flick = .8 + .3 * Math.sin(age * .9 + i * 2.3);
            if (first && (y > .8 || moving < .3)) continue;
            double back = -.1 - .3 * moving, l = (.55 + .35 * up + 2.1 * moving * (.6 + .5 * hash(i, 321))) * flick * in;
            // At rest the light rises from the body's sides like a flame, in flight it is swept straight back.
            double y0 = y * moving + (.25 + 1.1 * hash(i, 322)) * up, z0 = back + up * Math.sin(a) * .42;
            // The tail draws together behind them, like a comet's.
            part(QUILL, x, y0, z0, x * (.25 * up - .22 * moving), up * 1.1 - (y - .95) * .22 * moving, -moving, i, .5, .5, l,
                    i % 3 == 0 ? HOLY : i % 3 == 1 ? hard() : Materials.STAR);
        }
        if (moving > .2 && !first) for (int i = 0; i < 2; i++) { // the bow of the comet, pushed ahead of them
            double k = (.85 + .25 * i) * moving * (.95 + .06 * Math.sin(age * .8 + i));
            part(THIN_CRES, 0, .95, .72 - .16 * i, 0, 0, 1, Math.PI / 2 * i, .75 * k, 1, .75 * k, i == 0 ? HOLY : hard());
        }
        for (int i = 0; i < 3; i++) { // starlight wheeling under the soles
            double a = -age * .16 + i * TAU / 3, r = .55 * in;
            part(CRES, Math.sin(a) * r, -.08, Math.cos(a) * r, Math.sin(a), 0, Math.cos(a), 0, r, .4, r, i == 0 ? HOLY : hard());
        }
        for (int i = 0; i < (low ? 3 : 7); i++) { // little stars shed down the tail
            double t = frac(age * .035 + i / 7.0), k = .22 * (1 - .6 * t) * in, a = i * 2.4;
            double z = -.5 - (.6 + 3.4 * moving) * t;
            part(STAR4, Math.cos(a) * (.3 + .35 * t), .8 + Math.sin(a) * .5 + up * t, z, 0, .1, -1, age * .12 + i, k, k, k * .25, i % 2 == 0 ? HOLY : hard());
        }
    }

    /** Dark Écriture: Wings: rows of violet feathers, each one a stroke of the script, with runes written past the tips. */
    private static void wings(FxTarget target, Frame f, double age, double in, double moving, boolean low) {
        begin(target, f, "script_magic", "", 0x9B4FD8, age, low, false);
        double flap = .16 * Math.sin(age * (.13 + .17 * moving)), open = .35 + .65 * in;
        int n = low ? 5 : 8;
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < n; i++) { // the long feathers, from the leading edge down
                double t = i / (n - 1.0), e = 1.0 - 1.75 * t + flap * (1.2 - t), l = (1.75 - .8 * t) * open;
                part(BLADE, side * .14, 1.4 - .22 * t, -.2 - .03 * i, side * Math.cos(e), Math.sin(e), -.28 - .15 * t, side * 1.2, 1.35, .8, l,
                        i % 2 == 0 ? INKED : hard());
            }
            for (int i = 0; i < (low ? 0 : 5); i++) { // short coverts laid over their roots
                double t = i / 4.0, e = .95 - 1.4 * t + flap * (1.2 - t);
                part(BLADE, side * .14, 1.4 - .16 * t, -.15, side * Math.cos(e), Math.sin(e), -.2, side * 1.2, 1.2, .8, (.85 - .3 * t) * open, accent());
            }
            for (int i = 0; i < (low ? 1 : 3); i++) { // runes breaking off the tips
                double t = frac(age / 34 + i / 3.0 + (side > 0 ? .17 : 0)), e = .9 - .7 * i + flap;
                letter((char) ('a' + (int) (hash(i + (long) (age / 34 + i / 3.0 + (side > 0 ? .17 : 0)) * 5, 331) * 26)), side * (.2 + Math.cos(e) * 1.75), 1.35 + Math.sin(e) * 1.6 + .2 * t,
                        -.6 - (.3 + 1.2 * moving) * t, .3 * Math.sin(Math.PI * t) * in, accent());
            }
        }
    }

    /** Card Glide: the mage surfs a card as long as they are, with the rest of the deck fluttering after them. */
    private static void cardGlide(FxTarget target, Frame f, double age, double in, double moving, boolean low) {
        begin(target, f, "card_magic", "", 0xE0483E, age, low, false);
        double sway = .07 * Math.sin(age * .18), y = -.08 + .03 * Math.sin(age * .15), lean = Math.PI / 2 - .1 * moving + sway * .5;
        double yaw = sway;
        plate(BOX, 0, y, .05, yaw, lean, 1.08 * in, 1.7 * in, .05, Materials.CARD);
        plate(BOX, 0, y, .05, yaw, lean, .92 * in, 1.52 * in, .062, RED);
        plate(BOX, 0, y, .05, yaw, lean, .8 * in, 1.4 * in, .074, Materials.CARD);
        plate(GEM, 0, y, .05, yaw, lean, .3 * in, .46 * in, .055, RED);
        for (int i = 0; i < 2; i++) plate(GEM, i == 0 ? .28 : -.28, y, i == 0 ? .6 : -.5, yaw, lean, .08 * in, .12 * in, .055, RED);
        int n = low ? 3 : 7;
        for (int i = 0; i < n; i++) {
            double t = (i + 1.0) / n, a = age * .16 - i * .75, d = .75 + (.5 + 1.9 * moving) * t;
            // Each card follows the one before it, turning over as it goes.
            card(Math.sin(a) * (.35 + .25 * t), .15 + .5 * t + .2 * Math.cos(a), -d, Math.sin(age * .14 + i), .9 * Math.cos(age * .11 + i), .5, Math.sin(a) * .5,
                    (.5 - .2 * t) * in, i);
        }
    }

    /** Earth Slide: a slab torn out of the ground, breaking new rock up in front of it and rolling rubble behind. */
    private static void earthSlide(FxTarget target, Frame f, double age, double in, double moving, boolean low) {
        begin(target, f, "earth", "stone", 0xC8925A, age, low, false);
        double shake = .02 * Math.sin(age * 1.7) * moving;
        plate(BOX, 0, .0 + shake, .05, .06, Math.PI / 2 - .1, 1.15 * in, 1.55 * in, .22, Materials.EARTH);
        plate(BOX, .14, -.02 + shake, -.15, -.35, Math.PI / 2 - .06, .95 * in, 1.2 * in, .2, PEBBLE);
        for (int i = 0; i < (low ? 4 : 9); i++) { // its broken edge
            double a = i * TAU / 9 + .3, k = (.17 + .13 * hash(i, 341)) * in;
            part(GEM, Math.sin(a) * .62, .02 + shake, .05 + Math.cos(a) * .82, Math.sin(a), .3, Math.cos(a), i, k, k, k * 1.2, i % 2 == 0 ? Materials.EARTH : PEBBLE);
        }
        for (int i = 0; i < (low ? 3 : 7); i++) { // rock heaved up ahead, taller in the middle
            double q = low ? i / 2.0 * 2 - 1 : i / 3.0 - 1, pop = .65 + .35 * Math.sin(age * .7 + i * 2.1), h = (.75 - .35 * Math.abs(q)) * pop * (.35 + .65 * moving) * in;
            part(SPIKE, q * .75, -.1, .95 - .35 * q * q, q * .35, 1, .55, i, 1.7 * h + .3, 1.7 * h + .3, h, i % 2 == 0 ? Materials.EARTH : PEBBLE);
        }
        if (moving < .05) return;
        for (int i = 0; i < (low ? 3 : 8); i++) { // rubble bouncing along behind
            double t = frac(age / 16 + hash(i, 342)), k = (.1 + .12 * hash(i, 343)) * (1 - .6 * t) * moving;
            part(GEM, (hash(i, 344) - .5) * 1.5 * (1 + .4 * t), .1 + .55 * Math.abs(Math.sin(t * Math.PI * 1.6)) * (1 - t), -.8 - 1.9 * t, Math.sin(age * .5 + i), Math.cos(age * .5 + i), .2, 0, k, k, k,
                    i % 2 == 0 ? PEBBLE : Materials.EARTH);
        }
        for (int i = 0; i < (low ? 2 : 6); i++) {
            double t = frac(age / 14 + i / 6.0);
            fr.at((i % 2 == 0 ? .5 : -.5) * (1 + .5 * t), .12 + .35 * t, -.7 - 1.7 * t, P);
            ElementFeel.puff(out, Feel.EARTH, 0xB08C60, P[0], P[1], P[2], (.45 + .5 * t) * Math.sin(Math.PI * Math.min(1, t + .15)) * moving, age, 3 * i);
        }
    }

    /** Doll Ride: three of the mage's totem dolls carry them on their heads, two more fly at their sides, all watching ahead. */
    private static void dolls(FxTarget target, Frame f, double age, double in, double moving, boolean low, boolean first) {
        begin(target, f, "seith_magic", "", 0x1ABC9C, age, low, false);
        for (int i = 0; i < 3; i++) {
            double a = i * TAU / 3 + Math.PI, r = .4;
            doll(Math.sin(a) * r, -.3 + .035 * Math.sin(age * .3 + i * 2), Math.cos(a) * r, Math.sin(age * .1 + i) * .2, 1, .74 * in, i);
        }
        if (first) return;
        for (int side = -1; side <= 1; side += 2) {
            double bob = Math.sin(age * .16 + side) * .12;
            doll(side * (.95 + .06 * Math.sin(age * .11)), 1.15 + bob, -.25 - .2 * moving, -side * .25 + Math.sin(age * .07 + side) * .3, 1, .72 * in, side + 2);
            for (int i = 0; i < (low ? 1 : 4); i++) { // the soul inside trailing out behind
                double t = frac(age / 18 + i / 4.0);
                bit(Feel.SOULS, 0x4FE8C4, side * .95 + .08 * Math.sin(age * .3 + i), 1.1 + bob + .25 * t, -.5 - (.4 + 1.1 * moving) * t, .42 * (1 - .7 * t), 0, .8 * (1 - t), i);
            }
        }
    }

    /** Flight Armor: plates of steel feathers swept back from the hips and heels, cutting the air into long clean lines. */
    private static void flightArmor(FxTarget target, Frame f, double age, double in, double moving, boolean low) {
        begin(target, f, "high_speed", "", 0xE6ECF4, age, low, false);
        double beat = .07 * Math.sin(age * .4);
        for (int side = -1; side <= 1; side += 2) {
            part(GEM, side * .25, 1.02, -.13, side, 0, -.4, 0, .11 * in, .15 * in, .09 * in, GOLD);
            for (int i = 0; i < 4; i++) { // the hip wings
                double t = i / 3.0;
                part(BLADE, side * .25, 1.04 - .05 * i, -.14, side * (.75 - .1 * i), .55 - .5 * t + beat - .15 * moving, -.75 - .25 * moving, side * 1.25, 1.15, .9, (1.15 - .22 * i) * in, i % 2 == 0 ? STEEL : HOLY);
            }
            for (int i = 0; i < 3; i++) // the heel wings
                part(BLADE, side * .2, .2, -.12, side * (.5 - .08 * i), .75 - .4 * i + beat, -.8, side * 1.25, .85, .7, (.62 - .12 * i) * in, i == 0 ? GOLD : STEEL);
        }
        if (moving < .05) return;
        for (int i = 0; i < (low ? 3 : 7); i++) { // air sliced off the feathers
            double t = frac(age / 9 + hash(i, 351)), side = i % 2 == 0 ? 1 : -1;
            double l = (.9 + .9 * hash(i, 352)) * moving * Math.sin(Math.PI * t);
            part(QUILL, side * (.35 + .55 * hash(i, 353)), .25 + 1.35 * hash(i, 354), -.7 - 1.7 * t, 0, 0, -1, 0, .4, .4, l, i % 3 == 0 ? GOLD : HOLY);
        }
    }

    /** Wind Ride: standing on a small whirlwind of running air, with leaves and curls caught in it. */
    private static void windRide(FxTarget target, Frame f, double age, double in, double moving, boolean low, boolean first) {
        begin(target, f, "wind", "wind", 0xBFF5D0, age, low, true);
        int n = low ? 3 : 5;
        for (int i = 0; i < n; i++) { // the funnel, wider with height, each turn leaning its own way
            double t = i / (n - 1.0), r = (.3 + .5 * t) * in, w = age * (.2 + .2 * moving) + i * 1.3;
            part(RING, .06 * Math.sin(w), -.02 + .85 * t, .06 * Math.cos(w) - .15 * t * moving, .2 * Math.sin(w), 1, .2 * Math.cos(w), 0, r, r, 1, i % 2 == 0 ? hard() : accent());
        }
        for (int i = 0; i < (first || low ? 0 : 3); i++) { // gusts curling up past the shoulders
            double a = age * .3 + i * TAU / 3, r = .85;
            part(THIN_CRES, Math.sin(a) * r, 1.15 + .3 * i - .15, Math.cos(a) * r, Math.sin(a), .25, Math.cos(a), 0, r, 1, r, hard());
        }
        if (moving > .1) for (int side = -1; side <= 1; side += 2)
            part(QUILL, side * .5, .35, -.5, side * .12, .06, -1, 0, .9, .9, 1.7 * moving, accent());
    }

    // ---- Taps ----

    /** @param len how far the mage went along the frame, {@code rise} how much higher they came down */
    public static void tap(FxTarget target, Frame f, String kind, double len, double rise, double age, double life, long seed, boolean low) {
        double u = Math.clamp(age / life, 0, 1), left = Math.min(1, (1 - u) * 2.5);
        if (u >= 1) return;
        switch (kind) {
            case "recoil" -> recoil(target, f, len, age, u, left, seed, low);
            case "vault" -> vault(target, f, len, age, u, left, low);
            case "link" -> link(target, f, len, rise, age, u, left, low);
            case "script_dash" -> scriptDash(target, f, len, rise, age, u, low);
            case "leap" -> leap(target, f, len, rise, age, u, left, seed, low);
            case "demon_burst" -> demonBurst(target, f, len, rise, age, u, left, seed, low);
            case "star" -> starStep(target, f, len, rise, age, u, left, low);
            case "blink" -> blink(target, f, len, rise, age, u, left, seed, low);
            case "exceed_happy" -> exceed(target, f, Feel.WIND, 0x5CA8EE, len, rise, age, u, left, seed, low);
            case "exceed_carla" -> exceed(target, f, Feel.FEATHERS, 0xF2A8C4, len, rise, age, u, left, seed, low);
            case "exceed_pantherlily" -> exceed(target, f, Feel.EARTH, 0xA7A9B8, len, rise, age, u, left, seed, low);
            case "exceed_lector" -> exceed(target, f, Feel.STARS, 0xF4D03F, len, rise, age, u, left, seed, low);
            case "exceed_frosch" -> exceed(target, f, Feel.POISON, 0x6CD06C, len, rise, age, u, left, seed, low);
            case "exceed_volt" -> exceed(target, f, Feel.LIGHTNING, 0xFFE25A, len, rise, age, u, left, seed, low);
            case "exceed_nox" -> exceed(target, f, Feel.DARK, 0x8E44AD, len, rise, age, u, left, seed, low);
            default -> {
                return;
            }
        }
        SpellMotions.end(left);
    }

    /** Recoil Jump: both barrels into the ground behind. A muzzle flash, spent shells spinning out and gun smoke. */
    private static void recoil(FxTarget target, Frame f, double len, double age, double u, double left, long seed, boolean low) {
        begin(target, f, "guns_magic", "", 0xFFB347, age, low, false);
        double flash = Math.max(0, 1 - age / 5), burst = Math.min(1, age / 1.5);
        for (int i = 0; i < (low ? 5 : 9) && flash > 0; i++) {
            double a = i * TAU / 9, w = i % 2 == 0 ? .35 : .6;
            part(QUILL, 0, .55, -.25, Math.cos(a) * w, -.55 + Math.sin(a) * w * .5, -1, 0, 1.7 * flash, 1.7 * flash, (i % 2 == 0 ? 1.7 : 1.0) * burst * (.4 + .6 * flash), i % 3 == 0 ? HOLY : i % 3 == 1 ? hard() : RED);
        }
        part(ORB, 0, .5, -.3, 0, 0, 1, 0, .3 * flash, .3 * flash, .3 * flash, HOLY);
        for (int i = 0; i < 2; i++) { // the pressure of the shot, opening behind the jump
            double t = Math.clamp(u * 1.8 - .3 * i, 0, 1);
            if (t > 0 && t < 1) part(RING, 0, .5 + .35 * i, -.1 + i * .9, 0, .35, 1, 0, .25 + .8 * t, .25 + .8 * t, 1 - t, i == 0 ? HOLY : hard());
        }
        for (int i = 0; i < (low ? 2 : 4); i++) { // brass
            double side = i % 2 == 0 ? 1 : -1, d = .3 + (.9 + .5 * hash(seed + i, 361)) * u, y = .9 + 1.5 * u - 3.2 * u * u;
            if (y > .03) part(ROD, side * d, y, -.1 - .3 * u * i, Math.sin(age * .8 + i), Math.cos(age * .8 + i), .3, 0, .075, .075, .2, GOLD);
        }
        for (int i = 0; i < (low ? 3 : 8); i++) {
            double t = Math.min(1, u * 1.2), a = hash(seed + i, 362) * TAU, d = .25 + .9 * t * hash(seed + i, 363);
            bit(Feel.GUNS, 0xBCBCC6, Math.cos(a) * d, .2 + .3 * hash(seed + i, 364) + .5 * t, -.5 - .9 * t + Math.sin(a) * d * .6, .4 + .8 * t, 0, .6 * (1 - u), i);
        }
    }

    /** Staff Vault: the staff is planted, bends under the mage and swings them over it. */
    private static void vault(FxTarget target, Frame f, double len, double age, double u, double left, boolean low) {
        begin(target, f, "edolas_staves", "", 0x9B59B6, age, low, false);
        double swing = Math.min(1, u * 1.5), e = -.75 + 1.75 * swing, l = 2.1 * Math.min(1, age + .4), bend = .3 * Math.sin(Math.PI * swing), z0 = .45;
        double mz = z0 + Math.sin(e) * l * .5 - bend, my = Math.cos(e) * l * .5, tz = z0 + Math.sin(e) * l, ty = Math.cos(e) * l;
        bar(BOX, 0, 0, z0, 0, my, mz, .09 * left, WOOD);
        bar(BOX, 0, my, mz, 0, ty, tz, .09 * left, WOOD);
        part(RING, 0, ty, tz, 1, 0, 0, 0, .24 * left, .24 * left, 1.2 * left, GOLD);
        part(ORB, 0, ty, tz, 0, 1, 0, 0, .15 * left, .15 * left, .15 * left, hard());
        for (int i = 0; i < 3; i++) { // the sigil it was planted in, opening outward
            double t = Math.clamp(u * 1.5 - .16 * i, 0, 1);
            if (t > 0 && t < 1) part(RING, 0, .05 + .1 * i, z0, 0, 1, 0, 0, .2 + .85 * t, .2 + .85 * t, 1.1 * (1 - t), i % 2 == 0 ? hard() : accent());
        }
        int n = low ? 4 : 8;
        for (int i = 0; i < n; i++) { // the arc its head drew
            double t = i / (double) n, q = -.75 + 1.75 * swing * t, k = t * left;
            part(QUILL, 0, Math.cos(q) * l, z0 + Math.sin(q) * l, 0, Math.sin(q), -Math.cos(q), 0, .8 * k, .8 * k, .5 * k, i % 2 == 0 ? hard() : accent());
        }
    }

    /** Link Dash: a chain of feeling thrown ahead, pulled taut and reeled in. */
    private static void link(FxTarget target, Frame f, double len, double rise, double age, double u, double left, boolean low) {
        begin(target, f, "sensory_link", "", 0x1FC7A6, age, low, false);
        double head = Math.min(1, u * 4), tail = Math.max(0, u * 1.7 - .55), slack = .35 * Math.max(0, 1 - u * 4);
        int n = Math.clamp((int) (len * (low ? 1.6 : 3.2)), 4, 26);
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            if (t > head || t < tail) continue;
            double beat = Math.max(0, 1 - Math.abs(frac(age * .13) - t) * 6); // a heartbeat running along it
            double k = (.17 + .07 * beat) * left;
            part(LINK, Math.sin(t * 9 + age) * slack, .95 + rise * t + Math.cos(t * 7 + age) * slack, len * t, i % 2 == 0 ? 1 : 0, i % 2 == 0 ? 0 : 1, 0, 0, k, k * 1.35, k, beat > .4 ? HOLY : i % 2 == 0 ? hard() : accent());
        }
        double close = 1 - Math.min(1, u * 1.6);
        for (int i = 0; i < 2; i++) // the far end closes round the spot, the near end lets go
            part(RING, 0, .55 + .7 * i + rise, len, 0, 1, 0, 0, (.38 + .8 * close) * left, (.38 + .8 * close) * left, left, i == 0 ? hard() : accent());
        double t = Math.min(1, u * 2);
        if (t < 1) part(RING, 0, .95, 0, 0, 0, 1, 0, .25 + .7 * t, .25 + .7 * t, 1 - t, accent());
    }

    /** Solid Script: Dash: the word itself, standing along the way they went, breaking up from the back. */
    private static void scriptDash(FxTarget target, Frame f, double len, double rise, double age, double u, boolean low) {
        // Written along the path, so the letters read from the side: the frame turned a quarter.
        for (int i = 0; i < 3; i++) {
            SIDE.r[i] = f.f[i];
            SIDE.u[i] = f.u[i];
            SIDE.f[i] = -f.r[i];
        }
        SIDE.ox = f.ox;
        SIDE.oy = f.oy;
        SIDE.oz = f.oz;
        begin(target, SIDE, "solid_script", "", 0x3E9BE0, age, low, false);
        String word = "dash";
        double step = Math.max(.75, len / 4), size = Math.min(1.25, step * 1.05);
        for (int i = 0; i < 4; i++) {
            double born = i * .1, gone = .5 + i * .12, k = Math.min(1, (u - born) * 9) * Math.clamp((gone + .15 - u) / .15, 0, 1);
            if (k <= 0) continue;
            double x = step * (i + .5), t = (i + .5) / 4;
            letter(word.charAt(i), x, .85 + rise * t, 0, size * k, i % 2 == 0 ? hard() : HOLY);
        }
        double head = Math.min(1, u * 2.5), tail = Math.max(0, u * 1.8 - .7);
        for (int i = 0; i < 3; i++) // the stroke under the word
            bar(BOX, len * tail, .12 + i * .1 + rise * tail, (i - 1) * .12, len * head, .12 + i * .1 + rise * head, (i - 1) * .12, .07 * (1 - .4 * (i & 1)) * (1 - u) + .015, i == 1 ? HOLY : hard());
    }

    /** Beast Leap: claws dig in, the ground tears, and the beast comes down on what is ahead. */
    private static void leap(FxTarget target, Frame f, double len, double rise, double age, double u, double left, long seed, boolean low) {
        begin(target, f, "beast_soul", "fur", 0xD9A066, age, low, false);
        for (int i = -1; i <= 1; i++) // gouges where they pushed off
            part(QUILL, i * .24, .03, .45, i * .12, .02, -1, 0, 1.3 * left, .3, 1.5 * Math.min(1, age / 2), PEBBLE);
        for (int i = 0; i < (low ? 4 : 9); i++) { // clods thrown back
            double a = (hash(seed + i, 371) - .5) * 2, t = u, y = .1 + (1.4 + hash(seed + i, 372)) * t - 3.4 * t * t, k = (.09 + .12 * hash(seed + i, 373)) * left;
            if (y > -.05) part(GEM, a * (.3 + .8 * t), y, -.2 - (1 + hash(seed + i, 374)) * t, Math.sin(age * .5 + i), Math.cos(age * .4 + i), .3, 0, k, k, k, i % 2 == 0 ? PEBBLE : Materials.EARTH);
        }
        for (int i = 0; i < (low ? 2 : 6); i++) {
            fr.at((i - 2.5) * .3, .15 + .3 * u, -.3 - .8 * u, P);
            ElementFeel.puff(out, Feel.EARTH, 0xB08C60, P[0], P[1], P[2], (.5 + .7 * u) * left, age, 3 * i);
        }
        double go = Math.min(1, u * 1.9);
        for (int side = -1; side <= 1; side += 2) // both forepaws reaching ahead, claws out
            for (int i = 0; i < 3; i++) {
                double y = .95 + rise * go + .8 * Math.sin(Math.PI * Math.min(1, go)) - .25 * go;
                part(SPIKE, side * .42 + (i - 1) * .13, y, len * go + .25, -side * .12, -.15 - .6 * u, 1, 0, .75 * left, .75 * left, .7 * left, Materials.BONE);
                part(QUILL, side * .42 + (i - 1) * .13, y, len * go + .1, 0, -.12, -1, 0, .7 * left, .7 * left, (.3 + Math.min(1.9, len * .5)) * Math.min(1, u * 4) * left, i == 1 ? accent() : hard());
            }
    }

    /** Demon Wing Burst: Satan Soul's wings snap open for one beat, and dark flame tears off the path they cut. */
    private static void demonBurst(FxTarget target, Frame f, double len, double rise, double age, double u, double left, long seed, boolean low) {
        begin(target, f, "demon", "", 0xB04AE8, age, low, false);
        double go = Math.min(1, u * 1.9), tail = Math.max(0, u * 1.6 - .6);
        // The wings go with the mage and fold away as the push runs out.
        double open = Math.min(1, age / 2) * Math.clamp((.8 - u) * 4, 0, 1), y = rise * go + .7 * Math.sin(Math.PI * go);
        if (open > .05) SoulShapes.demonWings(target, f, 0, y, len * go, 1.15 * open, 1.05 - 2.1 * Math.sin(Math.min(1, u * 2.2) * Math.PI / 2));
        for (int i = 0; i < 3; i++) { // the gusts of the beat, rolling out behind the spot they left
            double t = Math.clamp(u * 1.9 - .22 * i, 0, 1);
            if (t > 0 && t < 1) part(RING, 0, .35 + .3 * i, -.2 - .7 * t, 0, .5, 1, 0, .35 + 1.1 * t, .35 + 1.1 * t, 1 - t, i == 1 ? accent() : hard());
        }
        for (int side = -1; side <= 1; side += 2) // two torn lines off the wing tips
            if (go - tail > .05) bar(QUILL, side * .55, .95 + y, len * go, side * .8, .9 + rise * tail, len * tail, .5 * left, hard());
        for (int i = 0; i < (low ? 6 : 16); i++) {
            double t = hash(seed + i, 411) * go, a = hash(seed + i, 412) * TAU, d = .2 + .8 * u * hash(seed + i, 413);
            bit(Feel.DARK, 0xB04AE8, Math.cos(a) * d, .8 + rise * t + Math.sin(a) * d + .5 * u, len * t, (.24 + .18 * hash(seed + i, 414)) * left, 0, .9, i);
        }
    }

    /** Star Step: they go out as one star, a constellation draws itself between, and they come back as another. */
    private static void starStep(FxTarget target, Frame f, double len, double rise, double age, double u, double left, boolean low) {
        begin(target, f, "celestial_spirit", "", 0xF4D03F, age, low, false);
        int n = low ? 4 : 6;
        double px = 0, py = 1, pz = 0;
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, lit = Math.clamp((u * 2.6 - t) * 5, 0, 1) * left, end = i == 0 || i == n ? 1 : 0;
            double x = end == 1 ? 0 : (hash(i, 381) - .5) * 1.1, y = 1 + rise * t + (end == 1 ? 0 : (hash(i, 382) - .3) * 1.1), z = len * t;
            if (lit > 0) {
                double k = (end == 1 ? .75 * (1 + .25 * Math.sin(age * .8)) : .24) * lit;
                part(STAR4, x, y, z, 1, 0, .001, end == 1 ? 0 : i, k, k, k * .2, end == 1 ? HOLY : hard());
                part(STAR4, x, y, z, 0, 0, 1, end == 1 ? Math.PI / 4 : i, k * .8, k * .8, k * .16, hard());
                if (i > 0) bar(BOX, px, py, pz, x, y, z, .035 * lit, Materials.STAR);
            }
            px = x;
            py = y;
            pz = z;
        }
    }

    /** Teleport: the body comes apart in blocks of light at one end and is put back together at the other. */
    private static void blink(FxTarget target, Frame f, double len, double rise, double age, double u, double left, long seed, boolean low) {
        begin(target, f, "teleport", "", 0x4FA8F0, age, low, false);
        double gone = Math.min(1, u * 1.5), come = Math.min(1, u * 2);
        int step = low ? 2 : 1;
        for (int i = 0; i < 24; i += step) {
            // A mage in blocks: legs, a wider chest and a head.
            int row = i / 4, col = i % 4;
            double wide = row == 5 ? .13 : row >= 3 ? .24 : .15, y = .16 + row * .3, x = (col - 1.5) * wide;
            double a = hash(seed + i, 391) * TAU, d = hash(seed + i, 392), k = .2 * (1 - gone);
            double out1 = gone * gone * (.7 + d);
            part(BOX, x + Math.cos(a) * out1, y + (d - .3) * out1, Math.sin(a) * out1, Math.sin(a * gone), gone * d, 1, 0, k, k, k, i % 3 == 0 ? HOLY : hard());
            double back = (1 - come) * (1 - come) * (.8 + d), q = .2 * Math.sin(Math.PI * Math.min(1, u * 1.15 + .04));
            part(BOX, x + Math.cos(a) * back, y + rise + (d - .3) * back, len + Math.sin(a) * back, Math.sin(a * (1 - come)), (1 - come) * d, 1, 0, q, q, q, i % 3 == 1 ? HOLY : hard());
        }
        for (int i = 0; i < 2; i++) { // the slit in space at each end
            double k = Math.sin(Math.PI * Math.clamp(i == 0 ? u * 1.7 : u * 1.4 - .15, 0, 1));
            if (k > .05) part(STAR4, 0, 1 + rise * i, len * i, 0, 0, 1, 0, .3 * k, 1.7 * k, .05, HOLY);
        }
    }

    /** An Exceed's burst: one hard beat of white wings, and that cat's own trail (gusts, petals of down, dust, sparks, bubbles). */
    private static void exceed(FxTarget target, Frame f, Feel feel, int tint, double len, double rise, double age, double u, double left, long seed, boolean low) {
        begin(target, f, "animal_soul", "feather", tint, age, low, false);
        double beat = Math.sin(Math.min(1, u * 2.4) * Math.PI / 2), gone = Math.clamp((.75 - u) * 4, 0, 1);
        if (gone > 0) for (int side = -1; side <= 1; side += 2) for (int i = 0; i < (low ? 3 : 5); i++) {
            double t = i / 4.0, e = 1.15 - .5 * t - 1.7 * beat;
            part(BLADE, side * .15, 1.2 - .1 * i, -.1, side * Math.cos(e), Math.sin(e), -.35 - .3 * t, side * 1.2, 1.3 * gone, .8 * gone, (1.35 - .5 * t) * gone, i % 2 == 0 ? HOLY : accent());
        }
        double go = Math.min(1, u * 1.9), tail = Math.max(0, u * 1.6 - .6);
        for (int i = 0; i < 3; i++) { // the path they cut
            double y0 = .7 + rise * tail + .25 * i, x = (i - 1) * .3;
            if (go - tail > .05) bar(QUILL, x, .7 + rise * go + .25 * i, len * go, x, y0, len * tail, .55 * left, i == 1 ? HOLY : hard());
        }
        for (int i = 0; i < (low ? 6 : 16); i++) {
            double t = hash(seed + i, 401) * go, a = hash(seed + i, 402) * TAU, d = .25 + .7 * u * hash(seed + i, 403);
            bit(feel, tint, Math.cos(a) * d, .8 + rise * t + Math.sin(a) * d, len * t, (.2 + .16 * hash(seed + i, 404)) * left, age * .2 + i, .95, i);
        }
        if (feel == Feel.EARTH || feel == Feel.WIND) for (int i = 0; i < (low ? 3 : 7); i++) { // kicked off the ground
            double a = i * TAU / 7, d = .3 + 1.1 * u;
            fr.at(Math.cos(a) * d, .12 + .2 * u, Math.sin(a) * d, P);
            ElementFeel.puff(out, feel, feel == Feel.EARTH ? 0xB08C60 : tint, P[0], P[1], P[2], (.5 + .4 * u) * left, age, 3 * i);
        }
    }
}
