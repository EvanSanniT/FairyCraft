package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/** Lost Magic meshes. Radius and timing come from the move and its release track. */
public final class Step36Shapes {
    private Step36Shapes() {}

    private static final double TAU = Math.PI * 2;
    private static final FxPose POSE = new FxPose();
    private static final double[] AT = new double[3], DIR = new double[3];
    private static final FxMesh CUBE = Primitives.slab(1, 1, 1), PILLAR = Primitives.prism(6, 1),
            CRYSTAL = Primitives.lance(1, .38, 6, .28), ORB = Primitives.sphere(1, 1),
            RING = Primitives.ring(1, .075, 24, 4), ARC = Primitives.crescent(.8, 1.12, .32, .18, 8);

    public static void draw(FxTarget out, Frame frame, String id, boolean tell, boolean low, double reach,
                            double radius, double age, double phase, int tint, int edge, int light) {
        float fade = (float) Math.clamp((1 - phase) * 4, 0, 1);
        double snap = HeroShapes.snap(age, 4);
        double z = tell ? .65 : reach;
        int count = low ? 5 : 9;
        if (tell) {
            place(frame, .28, -.08, z);
            POSE.roll(age * .15).scale(.32 + .18 * phase);
            glow(out, RING, edge, .8f);
        }
        switch (id) {
            case "crash" -> {
                double at = tell ? .65 : Math.max(.4, z * snap);
                for (int n = 0; n < count; n++) {
                    double angle = n * TAU / count + age * .18;
                    double r = .17 + snap * .69;
                    place(frame, Math.cos(angle) * r, Math.sin(angle) * r - .1, at - (n % 3) * .12);
                    POSE.roll(angle).scale(.26 + .11 * (n % 3), .22, .38);
                    solid(out, CUBE, Materials.RUNE, tint, edge, light, fade);
                }
                place(frame, 0, -.1, at);
                POSE.roll(age * .17).scale(.37 + snap * .65);
                glow(out, RING, edge, fade * .75f);
            }
            case "crash_fist" -> {
                double at = tell ? .63 : Math.max(.45, z * snap);
                place(frame, .14, -.19, at - .41);
                POSE.roll(.22).scale(.54, .42, .88);
                solid(out, PILLAR, Materials.RUNE, tint, edge, light, fade);
                for (int n = 0; n < 4; n++) {
                    place(frame, (n - 1.5) * .22 + .1, -.13 + .04 * (n % 2), at + .05);
                    POSE.roll(.2).scale(.24, .34, .51);
                    solid(out, CUBE, Materials.RUNE, tint, edge, light, fade);
                }
                place(frame, .14, -.16, at + .39);
                POSE.roll(age * .16).scale(.5 + snap * .33);
                glow(out, RING, edge, fade * .68f);
            }
            case "shatter_line" -> {
                double at = tell ? .65 : Math.max(.4, z * snap);
                for (int n = 0; n < count; n++) {
                    double angle = n * TAU / count + age * .13;
                    place(frame, Math.cos(angle) * .37, Math.sin(angle) * .37, at - n * .25);
                    POSE.roll(angle).scale(.27 + .08 * (n % 3), .29, .49);
                    solid(out, CUBE, Materials.RUNE, tint, edge, light, fade);
                }
            }
            case "crash_wave", "burning_earth_dance", "frozen_earth_rendition" -> {
                boolean lane = id.equals("frozen_earth_rendition");
                boolean fire = id.equals("burning_earth_dance");
                double r = tell ? .6 : Math.max(.45, radius) * snap;
                for (int n = 0; n < count; n++) {
                    double angle = n * TAU / count + age * .12;
                    place(frame, lane ? (n % 2 == 0 ? .44 : -.44) : Math.cos(angle) * r,
                            lane ? -.2 + n % 3 * .23 : .2,
                            lane ? Math.max(.25, z * snap - n * .42) : Math.sin(angle) * r);
                    aim(frame, lane ? .15 : Math.cos(angle) * .45, 1, lane ? .5 : Math.sin(angle) * .45);
                    POSE.scale(.52, .42, id.equals("crash_wave") ? .55 : 1.18);
                    solid(out, id.equals("crash_wave") ? CUBE : CRYSTAL,
                            lane ? Materials.ICE : fire ? Materials.PURPLE_FLAME : Materials.RUNE, tint, edge, light, fade);
                }
            }
            case "memory_copy" -> {
                for (int n = 0; n < 3; n++) {
                    place(frame, (n - 1) * .36, -.12, z * (tell ? 1 : snap) - n * .16);
                    POSE.roll((n - 1) * .42 + .35).scale(.66, 1.02, .28);
                    solid(out, ARC, Materials.RUNE, tint, edge, light, fade * (1 - n * .18f));
                    glow(out, ARC, edge, fade * (.72f - n * .13f));
                }
                place(frame, 0, -.12, z * (tell ? 1 : snap));
                POSE.scale(.27 + .13 * snap);
                glow(out, ORB, edge, fade * .83f);
            }
            case "night_of_falling_stars", "flash_forward" -> {
                boolean time = id.equals("flash_forward");
                double descent = time ? Math.clamp(age / 20, 0, 1) : Math.clamp(age / 10, 0, 1);
                double r = tell ? .44 : radius * .72;
                for (int n = 0; n < (time ? (low ? 3 : 5) : count); n++) {
                    double angle = n * 2.4 + age * (low ? .025 : .12);
                    double y = tell ? .08 : .2 + (time ? 3.8 : 6.3) * (1 - descent) + n % 3 * .21;
                    place(frame, Math.cos(angle) * r, y, (tell ? z : 0) + Math.sin(angle) * r);
                    if (!time) aim(frame, .17, -1, .1);
                    POSE.roll(angle).scale(time ? .32 : .49, .36, time ? .32 : .81);
                    solid(out, time ? ORB : CRYSTAL, time ? Materials.STAR : Materials.SENSORY_RAY,
                            tint, edge, light, fade);
                    glow(out, RING, edge, fade * .63f);
                }
            }
            case "restore", "luminous_minutes", "second_origin_release" -> {
                double center = tell ? .65 : id.equals("restore") ? Math.max(1, z * snap) : 0;
                if (id.equals("restore") && !tell) rewind(out, frame, z, age, phase, tint, edge, light, fade, low);
                for (int n = 0; n < 3; n++) {
                    place(frame, 0, .2 + .34 * n, center);
                    aim(frame, .15 * Math.sin(age * .14 + n), id.equals("restore") ? .72 : 1, .24);
                    POSE.roll(age * .06 + n).scale(.55 + n * .23);
                    glow(out, RING, n == 1 ? tint : edge, fade * .83f);
                    place(frame, Math.cos(age * .13 + n * 2) * .67, .2 + .34 * n, center);
                    POSE.roll(age * .1).scale(.21, .32, .25);
                    solid(out, CRYSTAL, Materials.STAR, tint, edge, light, fade);
                }
            }
            case "belcusas_the_golden_arm" -> {
                // Evan (Dec 13): a glowing golden arm with rune bands, not planks. It reaches out of a gold
                // circle: upper arm, banded bracer, then a big fist with knuckles at the target.
                double reach = Math.max(.6, z * snap);
                double armLen = Math.max(.4, reach - .55);
                place(frame, .3, -.23, .35);
                POSE.roll(age * .1).scale(.62);
                glow(out, RING, edge, fade * .9f);
                place(frame, .3, -.23, .35 + armLen / 2);
                aim(frame, 0, 0, 1);
                POSE.scale(.34, .34, armLen);
                solid(out, PILLAR, GOLD, tint, edge, light, fade);
                for (int n = 1; n <= 3; n++) {
                    place(frame, .3, -.23, .35 + armLen * n / 4);
                    POSE.roll(age * .2 * (n % 2 == 0 ? 1 : -1)).scale(.4);
                    glow(out, RING, edge, fade * (.55f + .15f * (float) Math.sin(age * .3 + n)));
                }
                place(frame, .3, -.23, reach);
                POSE.scale(.58, .5, .5);
                solid(out, CUBE, GOLD, tint, edge, light, fade);
                for (int k = 0; k < 4; k++) {
                    place(frame, .3 + (k - 1.5) * .14, -.06, reach + .27);
                    POSE.scale(.12, .14, .12);
                    solid(out, CUBE, GOLD, tint, edge, light, fade);
                }
                place(frame, .3, -.23, reach + .3);
                POSE.roll(-age * .25).scale(.45 + .5 * snap);
                glow(out, RING, edge, fade * .7f * (float) (1 - snap * .5));
            }
            case "tower_of_dingir" -> {
                // Gold pillars with glowing rune bands and a bright cap; a gold ring joins their feet.
                double rise = Math.max(.15, snap);
                place(frame, 0, -.9, 0);
                aim(frame, 0, 1, 0);
                POSE.roll(age * .05).scale(radius + .25);
                glow(out, RING, edge, fade * .8f);
                for (int n = 0; n < 8; n++) {
                    double angle = n * TAU / 8;
                    double px = radius * Math.cos(angle), pz = radius * Math.sin(angle);
                    place(frame, px, -.95 + rise * .95, pz);
                    aim(frame, 0, 1, 0);
                    POSE.roll(angle).scale(.43, .43, 1.95 * rise);
                    solid(out, PILLAR, GOLD, tint, edge, light, fade);
                    for (int band = 0; band < (low ? 1 : 3); band++) {
                        place(frame, px, -.95 + rise * (.5 + band * .6), pz);
                        aim(frame, 0, 1, 0);
                        POSE.roll(age * .15 + band).scale(.3);
                        glow(out, RING, edge, fade * (.5f + .2f * (float) Math.sin(age * .25 + n + band)));
                    }
                    place(frame, px, -.95 + rise * 1.95 + .12, pz);
                    aim(frame, 0, 1, 0);
                    POSE.scale(.24, .24, .36);
                    solid(out, CRYSTAL, GOLD, 0xFFF1B8, edge, light, fade);
                }
            }
            case "embodied_beast" -> {
                // A painted beast: ink-dark fur, a golden mane and horns, glowing eyes and a long tail.
                double prowl = low ? 0 : .17 * Math.cos(age * .16);
                double cz = tell ? z : 0;
                place(frame, 0, .94 + prowl, cz);
                POSE.scale(.73, .6, 1.35);
                solid(out, ORB, Materials.BEAST, INK_FUR, edge, light, fade);
                place(frame, 0, 1.18 + prowl, cz + .78);
                POSE.scale(.51, .45, .63);
                solid(out, ORB, Materials.BEAST, INK_FUR, edge, light, fade);
                for (int k = 0; k < (low ? 5 : 9); k++) {
                    double angle = k * TAU / (low ? 5 : 9);
                    place(frame, Math.cos(angle) * .42, 1.2 + prowl + Math.sin(angle) * .38, cz + .55);
                    aim(frame, Math.cos(angle), Math.sin(angle), -.35);
                    POSE.scale(.16, .16, .42);
                    solid(out, CRYSTAL, GOLD, tint, edge, light, fade);
                }
                for (int side : new int[] {-1, 1}) {
                    place(frame, side * .22, 1.52 + prowl, cz + .9);
                    aim(frame, side * .45, .85, .3);
                    POSE.scale(.12, .12, .45);
                    solid(out, CRYSTAL, GOLD, 0xFFF1B8, edge, light, fade);
                    place(frame, side * .15, 1.26 + prowl, cz + 1.1);
                    POSE.scale(.06);
                    glow(out, ORB, 0xFFF1B8, fade);
                    for (int leg : new int[] {-1, 1}) {
                        place(frame, side * .43, .42, cz + leg * .52);
                        aim(frame, 0, 1, 0);
                        POSE.scale(.22, .24, .71);
                        solid(out, PILLAR, Materials.BEAST, INK_FUR, edge, light, fade);
                    }
                }
                for (int k = 0; k < 3; k++) {
                    double sway = Math.sin(age * .2 + k * .7) * .25;
                    place(frame, sway, 1.0 + prowl + k * .14, cz - .95 - k * .3);
                    aim(frame, sway, .4, -1);
                    POSE.scale(.1 - k * .02, .1 - k * .02, .38);
                    solid(out, PILLAR, Materials.BEAST, INK_FUR, edge, light, fade);
                }
                place(frame, 0, .1, cz);
                aim(frame, 0, 1, 0);
                POSE.roll(age * .08).scale(1.1);
                glow(out, RING, edge, fade * .55f);
            }
            case "iron_maiden" -> {
                double center = tell ? z : 0;
                for (int side = -1; side <= 1; side += 2) {
                    place(frame, side * (.81 - snap * .39), 0, center);
                    aim(frame, 0, 1, 0);
                    POSE.roll(side * .45 * (1 - snap)).scale(.71, .58, 1.95);
                    solid(out, PILLAR, Materials.IRON, tint, edge, light, fade);
                    place(frame, side * (.76 - snap * .44), 1.01, center);
                    aim(frame, 0, 1, 0);
                    POSE.scale(.78, .65, .41);
                    solid(out, CRYSTAL, Materials.IRON, tint, edge, light, fade);
                }
                for (int stripe = -1; stripe <= 1; stripe++) {
                    place(frame, 0, stripe * .53, center);
                    aim(frame, 0, 1, .11);
                    POSE.scale(.71 + .18 * (1 - snap));
                    glow(out, RING, edge, fade * .7f);
                }
            }
            default -> { }
        }
    }

    /** Arc of Embodiment's gold: a bright flare tile so it reads as glowing metal, not wood. */
    private static final Materials.Material GOLD = Materials.CELESTIAL;
    private static final int INK_FUR = 0x2B2238;

    /**
     * Evan (Dec 13): Restore lands with a rewind shimmer on the ally: a clock ring whose hands sweep backwards and
     * sparks that fall upward, as if time runs back. Visual only.
     */
    private static void rewind(FxTarget out, Frame frame, double z, double age, double phase, int tint, int edge,
                               int light, float fade, boolean low) {
        double back = -age * .45;
        for (int n = 0; n < 2; n++) {
            place(frame, 0, .1 + n * .9, z);
            aim(frame, 0, 1, 0);
            POSE.roll(back * (n == 0 ? 1 : -1)).scale(.7 - n * .12);
            glow(out, RING, n == 0 ? edge : tint, fade * .85f);
        }
        for (int hand = 0; hand < 2; hand++) {
            double a = back * (hand == 0 ? 1 : 1 / 12.0);
            double len = hand == 0 ? .55 : .38;
            place(frame, Math.cos(a) * len / 2, .55, z + Math.sin(a) * len / 2);
            aim(frame, Math.cos(a), 0, Math.sin(a));
            POSE.scale(.05, .05, len);
            solid(out, PILLAR, Materials.STAR, tint, edge, light, fade);
        }
        for (int k = 0; k < (low ? 4 : 8); k++) {
            double a = k * 2.4 + age * .1, rise = (age * .06 + k * .13) % 1.6;
            place(frame, Math.cos(a) * .45, 1.7 - rise, z + Math.sin(a) * .45);
            POSE.scale(.06);
            glow(out, ORB, edge, fade * (float) (1 - rise / 1.6));
        }
    }

    private static void place(Frame frame, double x, double y, double z) {
        frame.at(x, y, z, AT);
        POSE.origin(AT[0], AT[1], AT[2]).axes(frame.r, frame.u, frame.f);
    }

    private static void aim(Frame frame, double x, double y, double z) {
        frame.dir(x, y, z, DIR);
        POSE.aim(DIR[0], DIR[1], DIR[2]);
    }

    private static void solid(FxTarget out, FxMesh mesh, Materials.Material mat, int rgb, int edge, int light,
                              float fade) {
        if (fade <= .02f) return;
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(fade, rgb),
                Materials.argb(fade, Materials.darken(rgb, .5f)), light,
                fade < .99f ? out.translucent() : out.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(.035f, POSE), Materials.INK, out.ink());
        glow(out, mesh, edge, fade * .18f);
    }

    private static void glow(FxTarget out, FxMesh mesh, int edge, float opacity) {
        if (opacity > .01f) MeshFx.glow(mesh, POSE, Materials.argb(opacity, edge), out.glow());
    }
}
