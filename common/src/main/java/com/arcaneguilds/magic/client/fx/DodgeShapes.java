package com.arcaneguilds.magic.client.fx;

import static com.arcaneguilds.magic.client.fx.SpellMotions.BLADE;
import static com.arcaneguilds.magic.client.fx.SpellMotions.BOX;
import static com.arcaneguilds.magic.client.fx.SpellMotions.GEM;
import static com.arcaneguilds.magic.client.fx.SpellMotions.LINK;
import static com.arcaneguilds.magic.client.fx.SpellMotions.QUILL;
import static com.arcaneguilds.magic.client.fx.SpellMotions.RING;
import static com.arcaneguilds.magic.client.fx.SpellMotions.SPIKE;
import static com.arcaneguilds.magic.client.fx.SpellMotions.STAR4;
import static com.arcaneguilds.magic.client.fx.SpellMotions.accent;
import static com.arcaneguilds.magic.client.fx.SpellMotions.bar;
import static com.arcaneguilds.magic.client.fx.SpellMotions.bolt;
import static com.arcaneguilds.magic.client.fx.SpellMotions.card;
import static com.arcaneguilds.magic.client.fx.SpellMotions.doll;
import static com.arcaneguilds.magic.client.fx.SpellMotions.hard;
import static com.arcaneguilds.magic.client.fx.SpellMotions.letter;
import static com.arcaneguilds.magic.client.fx.SpellMotions.part;
import static com.arcaneguilds.magic.client.fx.SpellMotions.puff;

import java.util.Map;

import com.arcaneguilds.magic.client.fx.ElementFeel.Feel;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/**
 * The movement spells (every school's dodges). They share five ways of moving, but what is left behind is the school's
 * own: a run of water, cracks of lightning, a hand of cards, a word (Evan, Dec 22 2026: movement needs the same feel as
 * the magic). Slayers leave packed flames only, never solid shapes. The frame stands on the ground where the mage set
 * off, Z along the way they went.
 */
public final class DodgeShapes {
    private DodgeShapes() {}

    private static final double TAU = Math.PI * 2;

    /** What each school's movement spells are made of. */
    static final Map<String, String> STYLES = Map.ofEntries(
            Map.entry("fire_dragon_slayer", "dragon_fire"), Map.entry("fire_god_slayer", "god_fire"),
            Map.entry("ice_devil_slayer", "ice"), Map.entry("iron_dragon_slayer", "iron"),
            Map.entry("lightning_dragon_slayer", "lightning"), Map.entry("lightning_god_slayer", "god_lightning"),
            Map.entry("poison_dragon_slayer", "poison"), Map.entry("shadow_dragon_slayer", "dark"),
            Map.entry("sky_dragon_slayer", "wind"), Map.entry("sky_god_slayer", "god_wind"),
            Map.entry("white_dragon_slayer", "white"), Map.entry("fire", "fire"), Map.entry("water", "water"),
            Map.entry("wind", "wind"), Map.entry("ice_make", "ice"), Map.entry("lightning", "lightning"),
            Map.entry("earth", "stone"), Map.entry("titan", "stone"), Map.entry("demon", "gloom"),
            Map.entry("animal_soul", "fur"), Map.entry("beast", "fur"), Map.entry("guns_magic", "brass"),
            Map.entry("arc_of_time", "brass"), Map.entry("arc_of_embodiment", "brass"), Map.entry("sword_magic", "iron"),
            Map.entry("heavenly_body", "white"), Map.entry("gravity_sword", "gloom"), Map.entry("script_magic", "gloom"));

    private static FxTarget out;
    private static Frame fr;
    private static final FxPose AT = new FxPose();
    private static final double[] P = new double[3];

    private static double hash(long i, int salt) {
        return MoveShapes.hash(i, salt);
    }

    /**
     * @param kind dash, blink, slide, glide or back; {@code len} how far they go
     * @param first true for the mage's own first-person view: the trail stops short of their eyes
     */
    public static void draw(FxTarget target, Frame f, String school, String kind, int tint, double len, double age, double life,
                            long seed, boolean low, boolean first) {
        double u = Math.clamp(age / Math.max(1, life), 0, 1);
        if (u >= 1) return;
        out = target;
        fr = f;
        String id = school.substring(school.indexOf(':') + 1);
        SpellMotions.begin(target, f, school, STYLES.getOrDefault(id, "spirit"), tint, age, low, false);
        double go = Math.min(1, u * 2.4) * (first ? .7 : 1), tail = Math.max(0, u * 1.7 - .7), left = Math.min(1, (1 - u) * 2.2);
        boolean blink = kind.equals("blink"), slide = kind.equals("slide");
        double y = slide ? .15 : kind.equals("glide") ? 1.1 : .75;
        if (id.endsWith("_slayer")) {
            flames(len, y, u, go, tail, left, blink, slide, kind.equals("glide"), kind.equals("back"), seed, low, first);
            return;
        }
        Feel feel = id.equals("animal_soul") ? kind.equals("glide") ? Feel.FEATHERS : Feel.FUR
                : ElementFeel.of(school, STYLES.getOrDefault(id, "spirit"));
        if (blink) ends(feel, len, u, age, seed, low, first);
        else trail(feel, tint, len, y, slide, kind.equals("glide"), u, go, tail, left, age, seed, low);
        if (kind.equals("back")) shove(feel, tint, u, left, age, low);
        for (int i = 0; i < (low ? 5 : 12); i++) { // loose bits of the element shaken off along the way
            double t = blink ? first || hash(seed + i, 501) < .5 ? 0 : 1 : hash(seed + i, 501) * go, a = hash(seed + i, 502) * TAU, d = .2 + .6 * u * hash(seed + i, 503);
            fr.at(Math.cos(a) * d, Math.max(.08, y + Math.sin(a) * d * (slide ? .4 : 1)), len * t, P);
            ElementFeel.bit(out, feel, tint, P[0], P[1], P[2], (.17 + .14 * hash(seed + i, 504)) * left, age * .2 + i, .95f, i);
        }
        SpellMotions.end(left);
    }

    /** Slayers: the element packed into pixel flames, like their Roars. */
    private static void flames(double len, double y, double u, double go, double tail, double left, boolean blink, boolean slide,
                               boolean glide, boolean back, long seed, boolean low, boolean first) {
        int n = low ? 8 : 22;
        for (int i = 0; i < n; i++) {
            double t = i / (double) (n - 1), a = hash(seed + i, 511) * TAU, size = (.5 + .3 * hash(i, 512)) * left;
            if (blink) { // gone in a burst at one end, out of another at the other
                if (first && i % 2 == 1) continue;
                double end = i % 2, k = Math.sin(Math.PI * Math.clamp(end == 0 ? u * 1.5 : u * 1.3 - .1, .05, 1)), d = .15 + .8 * u;
                puff(Math.cos(a) * d, .3 + 1.5 * hash(i, 513), len * end + Math.sin(a) * d, .8 * k, a, i);
                continue;
            }
            double z = len * (tail + (go - tail) * t), wide = slide ? .4 : .2;
            double side = glide ? (i % 2 * 2 - 1) * (.35 + .35 * (1 - t)) : Math.cos(a) * wide;
            puff(side, Math.max(.15, y + (glide ? .15 * Math.sin(t * 5) : Math.sin(a) * wide * (slide ? .3 : 1)) + .25 * u), z, size * (.55 + .6 * t), Math.PI, i);
        }
        if (back) for (int i = 0; i < (low ? 4 : 10); i++) { // the blast that threw them
            double a = i * TAU / 10, d = .3 + 1.1 * u;
            puff(Math.cos(a) * d, .7 + Math.sin(a) * d * .7, -.3 * u, .7 * left, a, i);
        }
    }

    /** What stays in the air, or on the ground, along the way. */
    private static void trail(Feel feel, int tint, double len, double y, boolean slide, boolean glide, double u, double go, double tail,
                              double left, double age, long seed, boolean low) {
        double from = len * tail, to = len * go, run = to - from;
        if (run < .1) return;
        switch (feel) {
            case WATER, WIND, FIRE -> { // the element itself runs the whole way: one broad stream, or strands of air
                int strands = feel == Feel.WIND ? low ? 2 : 4 : feel == Feel.FIRE ? 2 : slide ? 2 : 1;
                for (int s = 0; s < strands; s++) {
                    int joints = low ? 6 : 10;
                    for (int i = 0; i < joints; i++) {
                        double t = i / (double) (joints - 1), a = t * (feel == Feel.WIND ? 5 : 3) - age * .3 + s * TAU / strands;
                        double d = (strands == 1 ? .14 : slide ? .3 : .34) * (.4 + .6 * Math.sin(Math.PI * t)), thick = (feel == Feel.WATER ? .3 : feel == Feel.FIRE ? .24 : .2) * left * (.4 + .6 * t);
                        joint(Math.cos(a) * d + (glide ? (s % 2 * 2 - 1) * .3 : 0), Math.max(.12, y + Math.sin(a) * d * (slide ? .3 : 1)), from + run * t, thick);
                    }
                    ElementFeel.rope(out, feel, AT, tint, age, low);
                }
                for (int i = 0; i < (low ? 2 : 5); i++) puff((hash(seed + i, 521) - .5) * .8, .2 + .4 * u, len * hash(seed + i, 522) * go, (.5 + .4 * u) * left, 0, i * 3);
            }
            case ICE -> { // a frozen track with crystals standing up beside it
                int n = low ? 4 : 8;
                for (int i = 0; i < n; i++) {
                    double t = (i + .5) / n;
                    if (t > go) break;
                    double k = left * Math.min(1, (go - t) * 6), x = Math.sin(t * 5) * .12;
                    part(BOX, x, .05, len * t, 0, 0, 1, 0, .62 * k, .06, len / n * 1.02, hard());
                    double lean = i % 2 * 2 - 1, h = (.35 + .35 * hash(seed + i, 523)) * k;
                    part(SPIKE, x + lean * .38, h * .45, len * t, lean * .35, 1, -.3, i, .13 * k, .13 * k, h, i % 3 == 0 ? accent() : hard());
                }
            }
            case LIGHTNING -> {
                for (int s = 0; s < (low ? 1 : 3); s++)
                    bolt((s - 1) * .15, y + (s - 1) * .2, from, (s - 1) * .3, y + (s - 1) * .3, to, .13 * left, s + (int) (seed % 7), s == 1 ? hard() : accent());
            }
            case EARTH -> { // slabs kicked up out of the ground, one after another
                int n = low ? 4 : 8;
                for (int i = 0; i < n; i++) {
                    double t = (i + .3) / n, since = go - t;
                    if (since < 0) break;
                    double h = Math.sin(Math.PI * Math.min(1, u * 1.3 + .1 - t * .25)), side = i % 2 * 2 - 1, k = (.3 + .16 * hash(seed + i, 524)) * left;
                    part(BOX, side * .32, .1 + .45 * Math.max(0, h), len * t, side * .3 + .2, .4, 1, i + u * 3, k, k * .7, k * 1.1, i % 3 == 0 ? accent() : hard());
                    fr.at(side * .3, .15, len * t, P);
                    if (i % 2 == 0) ElementFeel.puff(out, Feel.EARTH, 0xB08C60, P[0], P[1], P[2], (.5 + .5 * u) * left, age, i * 3);
                }
            }
            case GRAVITY -> { // rings of weight closing on the path, dragging it flat
                for (int i = 0; i < (low ? 3 : 5); i++) {
                    double t = (i + .5) / 5, r = (.75 - .4 * u) * (1 - .1 * i);
                    if (t <= go) part(RING, 0, y - .25 * u, len * t, 0, 0, 1, age * .2 + i, r * left, r * .8 * left, .8 * left, i % 2 == 0 ? hard() : accent());
                }
            }
            case STARS -> { // a small constellation, star joined to star
                double px = 0, py = y, pz = 0;
                for (int i = 0; i <= (low ? 3 : 5); i++) {
                    double t = i / 5.0, x = (hash(seed + i, 525) - .5) * .8, h = y + (hash(seed + i, 526) - .4) * .9, z = len * t;
                    if (t > go) break;
                    double k = .3 * left * (1 + .2 * Math.sin(age * .6 + i));
                    part(STAR4, x, h, z, 1, 0, .2, age * .04, k, k, .05, hard());
                    if (i > 0) bar(BOX, px, py, pz, x, h, z, .035 * left, accent());
                    px = x;
                    py = h;
                    pz = z;
                }
            }
            case CARDS -> {
                for (int i = 0; i < (low ? 4 : 9); i++) {
                    double t = (i + .3) / 9;
                    if (t > go) break;
                    double a = i * 1.3 + age * .25;
                    card(Math.cos(a) * .3, y + Math.sin(a) * .3 - .3 * u, len * t, Math.sin(a), .4, 1, a, .62 * left, i);
                }
            }
            case LETTERS -> { // the word is the dash
                String word = glide ? "air" : "slip";
                for (int i = 0; i < word.length(); i++) {
                    double t = (i + .6) / word.length();
                    if (t <= go) sideways(word.charAt(i), 0, y + .1 * Math.sin(age * .4 + i), len * t, .85 * left);
                }
            }
            case RUNES -> {
                String text = "ecriture";
                for (int i = 0; i < (low ? 4 : 8); i++) {
                    double t = (i + .4) / 8, a = i * .9 + age * .15;
                    if (t <= go) sideways(text.charAt(i), Math.cos(a) * .35, y + Math.sin(a) * .35, len * t, .42 * left);
                }
            }
            case SOULS -> { // the dolls carry them
                for (int i = 0; i < (low ? 2 : 4); i++) {
                    double t = Math.max(0, go - i * .16), side = i % 2 * 2 - 1;
                    doll(side * .45, y + .25 * Math.sin(age * .4 + i), len * t, side * .3, 1, .6 * left, i);
                }
                bar(BOX, 0, y, from, 0, y, to, .05 * left, accent());
            }
            case LINKS -> {
                int n = low ? 5 : 10;
                for (int i = 0; i < n; i++) {
                    double t = (i + .5) / n;
                    if (t <= go && t >= tail) part(LINK, 0, y + .12 * Math.sin(t * 7 - age * .5), len * t, i % 2, 1 - i % 2, .1, 0, .26 * left, .26 * left, .5 * left, i % 2 == 0 ? hard() : accent());
                }
            }
            case GUNS -> { // the shot that pushed them, and the shells it threw
                for (int i = 0; i < (low ? 3 : 6); i++) {
                    double t = hash(seed + i, 527) * .8, h = .5 + 1.6 * u - 2.6 * u * u;
                    if (t <= go) part(BOX, (i % 2 * 2 - 1) * (.25 + .5 * u), Math.max(.06, h), len * t, Math.cos(age + i), Math.sin(age + i), .3, 0, .09, .09, .22, hard());
                }
                bar(QUILL, 0, y, to, 0, y, from, .5 * left, accent());
            }
            case CRASH, CRAFT -> { // space cracks behind them, or a path of tiles is imagined under their feet
                boolean tiles = feel == Feel.CRAFT;
                for (int i = 0; i < (low ? 4 : 9); i++) {
                    double t = (i + .4) / 9, k = left * Math.min(1, Math.max(0, go - t) * 6), a = hash(seed + i, 528) * TAU, d = .15 + .8 * u * hash(seed + i, 529);
                    if (t > go) break;
                    if (tiles) part(BOX, i % 2 * .3 - .15, .06 - .25 * Math.max(0, u - .6), len * t, .1, 0, 1, 0, .5 * k, .08, .42 * k, i % 2 == 0 ? hard() : accent());
                    else part(BLADE, Math.cos(a) * d, y + Math.sin(a) * d, len * t, Math.cos(a), Math.sin(a), .8, a + u * 4, .8 * k, 1.4 * k, .6 * k, i % 2 == 0 ? hard() : accent());
                }
            }
            case SIGILS, MEMORY, TIME, BLINK -> { // circles they pass through, or panes of memory
                int n = low ? 2 : 4;
                for (int i = 0; i < n; i++) {
                    double t = (i + .3) / n;
                    if (t > go) break;
                    double r = (.35 + .3 * Math.min(1, (go - t) * 3)) * left;
                    if (feel == Feel.MEMORY) part(BOX, (i % 2 - .5) * .5, y, len * t, .5, 0, 1, 0, .75 * r, 1.3 * r, .05, i % 2 == 0 ? hard() : accent());
                    else {
                        part(RING, 0, y, len * t, 0, 0, 1, age * .15 + i, r, r, .7, hard());
                        part(STAR4, 0, y, len * t, 0, 0, 1, -age * .15, r * .8, r * .8, .05, accent());
                    }
                }
            }
            case SPEED -> { // nothing but lines
                for (int i = 0; i < (low ? 4 : 9); i++) {
                    double a = i * TAU / 9 + 1, d = .25 + .35 * hash(seed + i, 530), b = from + run * .4 * hash(seed + i, 531);
                    bar(QUILL, Math.cos(a) * d, y + .2 + Math.sin(a) * d * 1.4, to, Math.cos(a) * d, y + .2 + Math.sin(a) * d * 1.4, b, .45 * left, i % 2 == 0 ? hard() : accent());
                }
            }
            case FEATHERS -> {
                for (int side = -1; side <= 1; side += 2) for (int i = 0; i < (low ? 2 : 4); i++) {
                    double e = .9 - .3 * i - .8 * Math.sin(Math.min(1, u * 2) * Math.PI);
                    part(BLADE, side * .2, y + .3 - .1 * i, to * .9, side * Math.cos(e), Math.sin(e), -.5 - .2 * i, side * 1.2, 1.2 * left, .7 * left, (1.3 - .2 * i) * left, i % 2 == 0 ? hard() : accent());
                }
            }
            case FUR -> { // hoof and paw prints struck into the ground, dust off each one
                for (int i = 0; i < (low ? 3 : 6); i++) {
                    double t = (i + .3) / 6, side = i % 2 * 2 - 1;
                    if (t > go) break;
                    part(GEM, side * .22, .06, len * t, 0, 0, 1, 0, .2 * left, .06, .28 * left, hard());
                    for (int toe = -1; toe <= 1; toe++) part(GEM, side * .22 + toe * .15, .06, len * t + .26, 0, 0, 1, 0, .08 * left, .05, .1 * left, accent());
                    fr.at(side * .25, .2 + .2 * u, len * t, P);
                    ElementFeel.puff(out, Feel.EARTH, 0xB08C60, P[0], P[1], P[2], (.35 + .5 * u) * left, age, i * 3);
                }
            }
            default -> { // darkness, poison and plain magic: a run of smoke
                int n = low ? 6 : 14;
                for (int i = 0; i < n; i++) {
                    double t = tail + (go - tail) * i / (n - 1), a = hash(seed + i, 532) * TAU;
                    puff(Math.cos(a) * .22, y + Math.sin(a) * .22 + .2 * u, len * t, (.45 + .3 * hash(i, 533)) * left, Math.PI, i);
                }
            }
        }
    }

    /** Blinks leave nothing between: the element gathers and lets go at both ends. */
    private static void ends(Feel feel, double len, double u, double age, long seed, boolean low, boolean first) {
        for (int e = 0; e < (first ? 1 : 2); e++) {
            double k = Math.sin(Math.PI * Math.clamp(e == 0 ? u * 1.6 + .1 : u * 1.25 - .05, 0, 1)), z = len * e, turn = age * .2 * (1 - 2 * e);
            if (k < .06) continue;
            switch (feel) {
                case LIGHTNING -> {
                    for (int i = 0; i < (low ? 2 : 4); i++) {
                        double a = i * TAU / 4 + e;
                        bolt(Math.cos(a) * .3, 2.2, z + Math.sin(a) * .3, Math.cos(a) * .7 * k, .05, z + Math.sin(a) * .7 * k, .14 * k, i + e * 5, i % 2 == 0 ? hard() : accent());
                    }
                }
                case CARDS -> {
                    for (int i = 0; i < (low ? 5 : 11); i++) {
                        double a = i * TAU / 11 * 2 + turn, h = .2 + .16 * i;
                        card(Math.cos(a) * .55 * k, h, z + Math.sin(a) * .55 * k, Math.cos(a), .1, Math.sin(a), 0, .6 * k, i);
                    }
                }
                case STARS -> {
                    part(RING, 0, 1, z, 0, 0, 1, turn, .75 * k, 1.05 * k, .8, hard());
                    part(STAR4, 0, 1, z, 0, 0, 1, -turn, .7 * k, 1.2 * k, .05, accent());
                    part(BOX, 0, .75, z, 0, 1, 0, 0, .1 * k, .1 * k, .5 * k, hard()); // a keyhole of light
                }
                case TIME -> { // a clock face, its hands running back at the start and on at the end
                    part(RING, 0, 1, z, 0, 0, 1, 0, .85 * k, .85 * k, .8, hard());
                    for (int i = 0; i < (low ? 4 : 12); i++) {
                        double a = i * TAU / (low ? 4 : 12);
                        part(BOX, Math.cos(a) * .7 * k, 1 + Math.sin(a) * .7 * k, z, Math.cos(a), Math.sin(a), 0, 0, .05, .05, (i % 3 == 0 ? .2 : .1) * k, accent());
                    }
                    for (int h = 0; h < 2; h++) {
                        double a = turn * (h == 0 ? 3 : .6), l = (h == 0 ? .62 : .42) * k;
                        bar(BOX, 0, 1, z, Math.sin(a) * l, 1 + Math.cos(a) * l, z, .06, accent());
                    }
                }
                case RUNES -> {
                    String word = e == 0 ? "gone" : "here";
                    for (int i = 0; i < 4; i++) letter(word.charAt(i), (1.5 - i) * .42 * k, 1.1 + .1 * Math.sin(age * .4 + i), z, .6 * k, i % 2 == 0 ? hard() : accent());
                    part(RING, 0, .08, z, 0, 1, 0, turn, .8 * k, .8 * k, .7, hard());
                }
                case SOULS -> {
                    for (int i = 0; i < (low ? 2 : 5); i++) {
                        double a = i * TAU / 5 + turn;
                        doll(Math.cos(a) * .7, .4 + .3 * i * k, z + Math.sin(a) * .7, Math.cos(a), Math.sin(a), .55 * k, i);
                    }
                }
                case MEMORY -> { // the mirror they step through
                    part(BOX, 0, 1.05, z, 0, 0, 1, 0, .85 * k, 1.8 * k, .05, hard());
                    for (int side = -1; side <= 1; side += 2) {
                        part(BOX, side * .46 * k, 1.05, z, 0, 0, 1, 0, .09, 1.95 * k, .12, accent());
                        part(BOX, 0, 1.05 + side * .95 * k, z, 0, 0, 1, 0, 1 * k, .09, .12, accent());
                    }
                }
                default -> { // a body of blocks coming apart and back together
                    for (int i = 0; i < (low ? 9 : 20); i++) {
                        double open = e == 0 ? Math.min(1, u * 1.6) : 1 - Math.min(1, u * 1.8), a = hash(seed + i, 541) * TAU, d = open * open * (.5 + .8 * hash(seed + i, 542)), q = .2 * k;
                        part(BOX, (i % 4 - 1.5) * .17 + Math.cos(a) * d, .2 + i / 4 * .36, z + Math.sin(a) * d, Math.sin(a * open), open * .5, 1, 0, q, q, q, i % 3 == 0 ? accent() : hard());
                    }
                }
            }
        }
    }

    /** The push behind a backstep or a vault. */
    private static void shove(Feel feel, int tint, double u, double left, double age, boolean low) {
        double r = .35 + .9 * Math.sqrt(u), k = left * (1 - u);
        part(RING, 0, .7, -.15, 0, 0, 1, age * .1, r, r, .9 * k, accent());
        for (int i = 0; i < (low ? 3 : 7); i++) {
            double a = i * TAU / 7, d = .3 + u;
            fr.at(Math.cos(a) * d, .6 + Math.sin(a) * d * .6, -.2 - .5 * u, P);
            Feel air = ElementFeel.trails(feel) ? feel : Feel.EARTH;
            ElementFeel.puff(out, air, air == feel && feel != Feel.EARTH ? tint : 0xB08C60, P[0], P[1], P[2], (.45 + .4 * u) * left, age, i * 3);
        }
    }

    private static void joint(double x, double y, double z, double r) {
        fr.at(x, y, z, P);
        AT.origin(P[0], P[1], P[2]).axes(fr.r, fr.u, fr.f).scale(1);
        ElementFeel.joint(AT, r);
    }

    private static final Frame SIDE = new Frame();

    /** A letter turned to be read from beside the path, as an onlooker sees a dash. */
    private static void sideways(char c, double x, double y, double z, double k) {
        fr.at(x, y, z, P);
        Frame path = fr;
        SIDE.set(P[0], P[1], P[2], path.f, path.u, new double[] {-path.r[0], -path.r[1], -path.r[2]});
        SpellMotions.frame(SIDE);
        letter(c, 0, 0, 0, k, hard());
        SpellMotions.frame(path);
    }
}
