package com.arcaneguilds.magic.client;

import com.arcaneguilds.pet.PetKind;

/**
 * How the pets move, as in docs/crates/preview.html: x and z turns are written as there (y up, the front towards +z)
 * and flipped for the game's models by {@link #turn} and {@link #move}. Lengths are sixteenths of a block.
 */
final class PetPose {
    private PetPose() {}

    /** One moment of one pet. */
    static final class Moment {
        /** Seconds, for breathing and swaying. */
        double time;
        /** Steps taken, in radians, and how much it is walking, 0 to 1. */
        double walk, moving;
        /** How far into the standing-still animation it is, 0 to 1, and seconds since that began. */
        double idle, since;
        /** 0 to 1 through its trick, or negative. */
        double trick = -1;
        boolean night, rain;
    }

    private static VoxelModel m;

    private static void turn(String bone, double x, double y, double z) {
        m.turn(bone, x, -y, -z);
    }

    private static void move(String bone, double x, double y, double z) {
        m.move(bone, x, -y, -z);
    }

    private static void scale(String bone, double x, double y, double z) {
        var b = m.bones.get(bone);
        if (b == null) return;
        b.part.xScale *= (float) x;
        b.part.yScale *= (float) y;
        b.part.zScale *= (float) z;
    }

    private static void show(String bone, boolean on) {
        var b = m.bones.get(bone);
        if (b != null) b.visible = on;
    }

    private static void legs(double phase, double amount) {
        for (int i = 0; i < 4; i++) turn("leg" + i, Math.sin(phase + (i % 3 == 0 ? Math.PI : 0)) * amount, 0, 0);
    }

    static void pose(VoxelModel model, PetKind kind, Moment n) {
        m = model;
        m.reset();
        double t = n.time, a = n.idle, s = n.since, k = n.trick, w = n.moving, step = n.walk;
        boolean trick = k >= 0 && k < 1, shut = !trick && (t + kind.ordinal()) % 3.7 < .13;
        switch (kind) {
            case CAT -> {
                legs(step, .6 * w);
                turn("tail1", 0, 0, Math.sin(t * 2) * .35);
                turn("tail2", 0, 0, Math.sin(t * 2 - .8) * .5);
                turn("head", 0, 0, Math.sin(t * .9) * .06);
                for (int i = 0; i < 4; i++) scale("leg" + i, 1, 1 - .7 * a, 1);
                move("g", 0, -2.9 * a + Math.abs(Math.sin(step)) * .5 * w, 0);
                move("head", 0, -1.2 * a, 0);
                turn("head", .16 * a, 0, 0);
                scale("g", 1, 1 + Math.sin(s * 2.6) * .022 * a, 1);
                turn("tail1", 1.1 * a, 0, 1.1 * a);
                turn("tail2", 1.5 * a, 0, 0);
                shut |= a > .6;
                show("yarn", trick);
                if (trick) {
                    turn("leg1", -Math.max(0, Math.sin(k * Math.PI * 6)) * 1.3, 0, 0);
                    move("yarn", 4 + Math.abs(Math.sin(k * Math.PI * 3)) * 6, 0, 0);
                    turn("yarn", 0, 0, -k * 14);
                }
            }
            case SPROUT -> {
                legs(step, .7 * w);
                double hop = Math.abs(Math.sin(t * 2.4)) * .6 * (1 - w) + Math.abs(Math.sin(step)) * 1.4 * w;
                move("b", 0, hop - 1.9 * a, 0);
                turn("b", 0, 0, Math.sin(s * 2.2) * .1 * a + Math.sin(step) * .1 * w);
                scale("b", 1, 1 - Math.abs(Math.cos(t * 2.4)) * .03, 1);
                for (int i = 0; i < 4; i++) scale("leg" + i, 1, 1 - .75 * a, 1);
                double droop = n.rain ? -.35 : n.night ? .55 : 0;
                for (int i = 0; i < 2; i++) {
                    int q = i == 0 ? 1 : -1;
                    turn("leaf" + i, 0, 0, q * (droop + Math.sin(t * 2.4) * .1 + (.3 + Math.sin(s * 5) * .12) * a));
                    scale("leaf" + i, 1 + .14 * a, 1 + .14 * a, 1 + .14 * a);
                }
                shut |= a > .6;
                double open = !trick ? 0 : k < .2 ? k * 6 : k < .25 ? 1.2 : k < .9 ? 1 : (1 - k) * 10;
                show("flower", open > .01);
                scale("flower", open, open, open);
            }
            case RABBIT -> {
                for (int i = 0; i < 2; i++) {
                    turn("ear" + i, -.12 + Math.sin(t * 1.7 + i) * .12 - .35 * w * Math.abs(Math.sin(step * .5)), 0, 0);
                    turn("foot" + i, .55 * a + .5 * w * Math.sin(step), 0, 0);
                    if (a > 0 && s % 2.4 < 1.2 == (i == 0)) turn("ear" + i, Math.max(0, Math.sin(s * 9)) * .35 * a, 0, 0);
                }
                turn("head", .38 * a + Math.sin(s * 1.5) * .05 * a, 0, Math.sin(t * .8) * .05 + Math.sin(s * 1.1) * .14 * a);
                double hop = Math.max(0, Math.sin(t * 2.2));
                move("g", 0, (hop > .85 ? (hop - .85) * 8 : 0) * (1 - a) * (1 - w) + 1.35 * a + Math.abs(Math.sin(step * .5)) * 4 * w, 0);
                turn("g", -.55 * a - Math.cos(step) * .12 * w, 0, 0);
                if (trick) {
                    move("g", 0, Math.sin(k * Math.PI) * 13, 0);
                    turn("g", -Math.cos(k * Math.PI) * .35, 0, 0);
                }
            }
            case SNAIL -> {
                for (int i = 0; i < 2; i++) {
                    turn("stalk" + i, Math.sin(t * 1.3 + i * 2) * .14, 0, 0);
                    scale("stalk" + i, 1, 1 - .5 * a, 1);
                }
                turn("neck", Math.sin(t * .9) * .05 + .06 * w * Math.sin(step), 0, 0);
                move("neck", 0, 0, -2 * a);
                scale("neck", 1, 1 - .2 * a, 1);
                scale("g", 1, 1, 1 + .05 * w * Math.sin(step));
                turn("shell", 0, 0, Math.sin(s * 2) * .05 * a + .04 * w * Math.sin(step * .5));
                for (int i = 0; i < 7; i++) {
                    double grow = 1 + .13 * a * Math.max(0, Math.sin(s * 3 - i * .9)) + (trick ? .22 * Math.max(0, Math.sin(k * 18 - i * 1.1)) : 0);
                    scale("crystal" + i, grow, grow, grow);
                }
                shut |= a > .6;
            }
            case FOX -> {
                legs(step, .75 * w);
                move("g", 0, -1.1 * a + Math.abs(Math.sin(step)) * .8 * w, 0);
                turn("g", .3 * a, 0, 0);
                for (int i = 0; i < 4; i++) {
                    turn("leg" + i, -.3 * a, 0, 0);
                    if (i < 2) scale("leg" + i, 1, 1 - .43 * a, 1);
                }
                turn("head", -.42 * a, Math.sin(t * .7) * .18 * (1 - w), 0);
                turn("tail0", .5 * a - .3 * w, 0, Math.sin(t * 2) * .3 + Math.sin(s * 11) * .42 * a);
                turn("tail1", 0, 0, Math.sin(t * 2 - .7) * .3 + Math.sin(s * 11 - .8) * .3 * a);
            }
            case OWL -> {
                move("b", 0, (1 + Math.sin(t * 2) * 1.1) * (1 - a) - 3.4 * a, 0);
                double flap = .15 + Math.sin(t * (9 + 5 * w)) * (.38 + .2 * w);
                for (int i = 0; i < 2; i++) turn("wing" + i, 0, 0, (i == 0 ? -1 : 1) * flap * (1 - a) + (i == 0 ? 1 : -1) * 1.05 * a);
                turn("b", .25 * w, Math.sin(s * 2.6) * .14 * a, Math.sin(s * 1.3) * .07 * a);
                show("page", a > .35);
                scale("page", Math.max(.01, a), Math.max(.01, a), Math.max(.01, a));
                boolean plane = trick && k > .12 && k < .88;
                show("plane", plane);
                show("b", !plane);
                if (plane) {
                    double u = (k - .12) / .76 * Math.PI * 2;
                    move("plane", Math.sin(u) * 13, 3 + (1 - Math.cos(u)) * 6, (1 - Math.cos(u)) * 4);
                    turn("plane", 0, u + Math.PI / 2, -.5);
                }
            }
            case DRAKE -> {
                legs(step, .6 * w);
                turn("g", 0, 0, Math.sin(step) * .09 * w);
                turn("tail1", 0, 0, Math.sin(t * 1.8) * .3 + Math.sin(s * 3) * .25 * a);
                turn("head", 0, 0, Math.sin(t) * .05);
                double p = s % 1.5;
                scale("g", 1 + Math.sin(s * 4.2) * .025 * a, 1 - Math.sin(s * 4.2) * .02 * a, 1);
                turn("head", (p < .9 ? -.26 : -.12) * a, 0, 0);
                move("head", 0, (p < .9 ? p * .5 : 0) * a, 0);
                double flap = .35 + Math.sin(t * (3 + 5 * w)) * .3;
                for (int i = 0; i < 2; i++) turn("wing" + i, 0, 0, (i == 0 ? -1 : 1) * flap * (1 - a) + (i == 0 ? 1 : -1) * .35 * a);
                shut |= a > .5 && p > .9;
                if (trick) {
                    turn("head", k < .35 ? -k * 1.2 : k < .9 ? .12 : 0, 0, 0);
                    shut |= k > .3 && k < .75;
                }
            }
            case JELLY -> {
                move("b", 0, Math.sin(t * 1.6) * 1.5, 0);
                turn("b", .22 * w, a > 0 ? CrateFx.ease((float) (s / 4.6)) * Math.PI * 2 : 0, 0);
                double puff = 1 + Math.sin(s * 4) * .035 * a;
                scale("b", puff, 1 + Math.sin(t * 3.2) * .03, puff);
                int[][] v = {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}, {0, -1}, {0, 1}, {-1, 0}, {1, 0}};
                for (int i = 0; i < 8; i++) {
                    for (int j = 0; j < 4; j++)
                        turn("ribbon" + i + (char) ('a' + j), Math.sin(t * 2 - j * .8 + i) * .16 + .2 * w, 0, Math.cos(t * 1.7 - j * .7 + i) * .13);
                    turn("ribbon" + i + "a", -v[i][1] * .5 * a, 0, v[i][0] * .5 * a);
                }
                for (int i = 0; i < 3; i++) {
                    double q = k * 1.35 - i * .12, u = i * 2.1 + q * 2;
                    boolean on = trick && q > 0 && q < 1.2;
                    show("mini" + i, on);
                    if (!on) continue;
                    move("mini" + i, Math.sin(u) * (8 + q * 8), q * 30, Math.cos(u) * (8 + q * 8));
                    double size = Math.clamp(Math.min(q * 6, (1.2 - q) * 4), .01, 1);
                    scale("mini" + i, size, size, size);
                }
            }
            case PUP -> {
                legs(step, .7 * w);
                move("g", 0, Math.abs(Math.sin(step)) * .8 * w - 1.4 * a, 0);
                turn("g", -.22 * a, 0, 0);
                for (int i = 2; i < 4; i++) turn("leg" + i, -1.1 * a, 0, 0);
                for (int i = 0; i < 2; i++) turn("leg" + i, .22 * a, 0, 0);
                turn("tail1", 0, 0, Math.sin(t * (7 + 5 * w)) * (.35 + .25 * a));
                turn("head", .15 * a, 0, Math.sin(t * .8) * .06 + Math.sin(s * 1.4) * .22 * a);
                for (int i = 0; i < 2; i++) turn("ear" + i, 0, 0, (i == 0 ? 1 : -1) * Math.abs(Math.sin(step)) * .5 * w);
                if (trick) {       // chases its own tail, then falls over
                    double spin = Math.min(1, k / .7);
                    turn("g", 0, CrateFx.ease((float) spin) * Math.PI * 6, k < .7 ? .12 : Math.sin(Math.min(1, (k - .7) / .1) * Math.PI / 2) * 1.5 * Math.min(1, (1 - k) * 10));
                    legs(k * 60, k < .7 ? .8 : .2);
                    shut |= k > .75 && k < .92;
                }
            }
            case GOLEM -> {
                for (int i = 0; i < 2; i++) {
                    int q = i == 0 ? 1 : -1;
                    turn("leg" + i, q * Math.sin(step * .6) * .7 * w, 0, 0);
                    turn("arm" + i, -q * Math.sin(step * .6) * .6 * w + Math.sin(t * 1.3 + i) * .05, 0, 0);
                    scale("leg" + i, 1, 1 - .6 * a, 1);
                }
                move("b", 0, -1.7 * a + Math.abs(Math.sin(step * .6)) * .5 * w + Math.sin(s * 1.6) * .15 * a, 0);
                turn("b", 0, 0, Math.sin(step * .6) * .08 * w);
                turn("head", .12 * a, Math.sin(t * .6) * .22 * (1 - a), 0);
                double beat = 1 + Math.max(0, Math.sin(t * 2.6)) * .16;
                scale("core", beat, beat, 1);
                scale("sprig", 1, 1 + .5 * a, 1);
                shut |= a > .6;
                if (trick) {       // drums on its chest and slams the ground
                    double up = k < .6 ? .5 : k < .75 ? .5 + (k - .6) * 16 : Math.max(0, 2.9 - (k - .75) * 30);
                    for (int i = 0; i < 2; i++) turn("arm" + i, -up - (k < .6 ? Math.max(0, Math.sin(k * 60 + i * Math.PI)) * .7 : 0), 0, (i == 0 ? 1 : -1) * (k < .6 ? .5 : 0));
                    if (k > .84) move("b", 0, -Math.max(0, 1 - (k - .84) * 12) * 1.6, 0);
                }
            }
            case MIMIC -> {
                double hop = Math.abs(Math.sin(step * .7)) * w;
                legs(step * .7, .5 * w);
                move("b", 0, hop * 3.2 - 1.2 * a, 0);
                turn("b", Math.sin(step * 1.4) * .08 * w, 0, 0);
                double jaw = .06 * Math.sin(t * 1.8) - hop * .3 + .33 * a - (a > 0 && s % 1.6 > 1.2 ? .14 * a : 0);
                turn("lid", trick ? -Math.abs(Math.sin(k * Math.PI * 3)) * .75 : jaw, 0, 0);
                show("tongue", a < .6);
                turn("tongue", Math.sin(t * 2.2) * .05, Math.sin(t * 1.4) * .1, 0);
                for (int i = 0; i < 3; i++) {
                    double u = k * 1.5 - i * .16;
                    boolean on = trick && u > 0 && u < 1;
                    show("coin" + i, on);
                    if (on) {
                        move("coin" + i, (i - 1) * 9 * u, Math.sin(u * Math.PI) * 15 - u * 4, 7 * u);
                        turn("coin" + i, 0, u * 14, 0);
                    }
                }
                shut |= a > .6;
            }
            case LAMB -> {
                move("b", 0, (1.2 + Math.sin(t * 1.5) * 1.1) * (1 - a) - 4.2 * a, 0);
                turn("b", .1 * w, 0, Math.sin(t * .9) * .05);
                double puff = 1 + Math.sin(s * 2) * .03 * a;
                scale("b", puff, puff, puff);
                for (int i = 0; i < 4; i++) turn("leg" + i, Math.sin(t * 3 + i * 1.6) * (.15 + .5 * w) * (1 - a) + (i < 2 ? -1.3 : 1.3) * a, 0, 0);
                for (int i = 0; i < 2; i++) turn("ear" + i, 0, 0, (i == 0 ? 1 : -1) * Math.sin(t * 1.9) * .15);
                turn("head", .3 * a, 0, Math.sin(t * .8) * .06);
                move("head", 0, -1.2 * a, 0);
                shut |= a > .6;
                if (trick) {       // jumps a fence that isn't there, three times
                    double u = k * 3 % 1;
                    move("b", 0, Math.sin(u * Math.PI) * 11, 0);
                    turn("b", -Math.cos(u * Math.PI) * .55, 0, 0);
                }
            }
            case TURTLE -> {
                for (int i = 0; i < 4; i++) turn("leg" + i, 0, Math.sin(step + (i % 3 == 0 ? Math.PI : 0)) * .7 * w, 0);
                turn("g", 0, 0, Math.sin(step) * .06 * w);
                move("head", 0, Math.sin(t * 1.1) * .25, -4.4 * a);
                scale("head", 1 - .15 * a, 1 - .15 * a, 1);
                turn("head", 0, Math.sin(t * .7) * .25 * (1 - a) * (1 - w), 0);
                turn("tail1", 0, 0, Math.sin(t * 3) * .3);
                move("g", 0, Math.sin(s * 1.6) * .12 * a - .4 * a, 0);
                shut |= a > .5 && s % 2.4 > .9;
                show("bubble", trick);
                if (trick) {       // blows a bubble bigger than itself and lets it go
                    double grow = k < .5 ? k * 3 : 1.5, rise = Math.max(0, k - .5) * 2;
                    if (k > .96) grow = .01;
                    move("bubble", Math.sin(rise * 5) * 2, 3 + rise * 17, 10 + grow * 1.7);
                    scale("bubble", grow, grow, grow);
                    turn("head", -.3 * Math.min(1, k * 4), 0, 0);
                }
            }
            case PENGUIN -> {
                double waddle = Math.sin(step * .9);
                turn("b", .28 * a, 0, waddle * .2 * w + Math.sin(t * 1.2) * .02);
                for (int i = 0; i < 2; i++) {
                    int q = i == 0 ? 1 : -1;
                    turn("leg" + i, q * waddle * .5 * w, 0, 0);
                    turn("wing" + i, 0, 0, -q * (.12 + .45 * w + (trick ? .5 * Math.abs(Math.sin(k * 30)) : 0)));
                }
                turn("head", .3 * a + Math.sin(s * 1.5) * .06 * a, Math.sin(t * .7) * .3 * (1 - a) * (1 - w), 0);
                turn("bag", waddle * .2 * w, 0, 0);
                shut |= a > .6;
                show("letter", trick && k > .15);
                if (trick && k > .15) {       // sends a letter off
                    double u = (k - .15) / .85;
                    move("letter", Math.sin(u * 9) * 3 * u, u * u * 26, u * 10);
                    turn("letter", Math.sin(u * 14) * .4, u * 9, 0);
                    double size = Math.clamp(Math.min(u * 8, (1 - u) * 6), .01, 1);
                    scale("letter", size, size, size);
                }
            }
            case BAT -> {
                double beat = Math.sin(t * (7 + 5 * w));
                move("b", 0, (beat * -.9 + Math.sin(t * 1.3)) * (1 - a) + 3 * a, 0);
                for (int i = 0; i < 2; i++) {
                    int q = i == 0 ? -1 : 1;
                    turn("wing" + i, 0, q * 1.1 * a, q * (beat * .55 + .1) * (1 - a));
                    turn("tip" + i, 0, q * 1.7 * a, q * (Math.sin(t * (7 + 5 * w) - .9) * .5) * (1 - a));
                    turn("ear" + i, 0, 0, -q * Math.sin(t * 2.3) * .08);
                }
                turn("b", .25 * w, 0, Math.PI * CrateFx.ease((float) a) + Math.sin(s * 1.2) * .08 * a);      // sleeps hanging from nothing
                show("moon", n.night && a < .05);
                move("moon", 0, Math.sin(t * 1.4) * .5, 0);
                turn("moon", 0, t * 1.2, 0);
                shut |= a > .6;
                if (trick) {
                    turn("b", 0, 0, CrateFx.ease((float) k) * Math.PI * 4);
                    move("b", Math.sin(k * Math.PI * 2) * 8, Math.sin(k * Math.PI) * 7, 0);
                }
            }
            case CHICKEN -> {
                for (int i = 0; i < 2; i++) {
                    int q = i == 0 ? 1 : -1;
                    turn("leg" + i, q * Math.sin(step) * .8 * w, 0, 0);
                    scale("leg" + i, 1, 1 - .85 * a, 1);
                    turn("wing" + i, 0, 0, -q * (trick ? Math.abs(Math.sin(k * 45)) * 1.3 : Math.max(0, Math.sin(t * .9) - .93) * 9));
                }
                move("b", 0, -2.4 * a + Math.abs(Math.sin(step)) * .4 * w + (trick ? Math.abs(Math.sin(k * Math.PI * 4)) * 4 : 0), 0);
                move("head", 0, 0, Math.sin(step * 2) * .7 * w);
                double peck = !trick && a < .05 && w < .1 && t % 4.2 < .7 ? Math.abs(Math.sin(t % 4.2 / .7 * Math.PI * 2)) : 0;
                turn("head", peck * 1.1 + .2 * a, 0, Math.sin(t * .8) * .08);
                turn("tail1", Math.sin(t * 2) * .08, 0, 0);
                shut |= a > .6;
                show("crown", trick && k > .2);
                if (trick && k > .2) move("crown", 0, 13.1 + Math.abs(Math.sin(k * Math.PI * 4)) * 4 + Math.max(0, .45 - k) * 40, 3.2);
            }
        }
        show("lid0", shut);
        show("lid1", shut);
    }
}
