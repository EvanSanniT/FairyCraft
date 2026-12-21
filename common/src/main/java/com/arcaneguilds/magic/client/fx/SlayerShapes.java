package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

import java.util.Map;

/**
 * Phase 4 Part 6 (Evan, Dec 21 2026): Slayer moves that work like the show get looks to match. Iron Fist is a
 * fist wrapped in the element thrown with a lunge, Wing Attack is two arms of element sweeping out to the sides,
 * Brilliant Flame is a big gathered fireball that bursts wide, Crushing Fang is a wide three-claw swipe and
 * Sword Horn is a horn of element ahead of the head. Lost Magic may look big (Evan's rule). Original geometry only.
 */
public final class SlayerShapes {
    private SlayerShapes() {}

    private static final double TAU = Math.PI * 2;
    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], D = new double[3];

    private static final FxMesh ORB = Primitives.sphere(1, 1);
    private static final FxMesh RING = Primitives.ring(1, .08, 22, 4);
    private static final FxMesh SLAB = Primitives.slab(1, 1, 1);
    private static final FxMesh LANCE = Primitives.lance(1, .36, 6, .2);
    private static final FxMesh ARC = Primitives.crescent(.72, 1.25, .34, .18, 10);
    private static final FxMesh WING = Primitives.crescent(1, 1.45, .42, .16, 14);
    private static final FxMesh HORN = Primitives.lance(1, .42, 8, .1);

    /** kind = how it moves; puff = the Roar pixel-flame palette (see Step33Shapes.risingPuff). */
    public record SlayerSpec(String id, String kind, Material material, String puff, int defaultTint) {}

    public static final Map<String, SlayerSpec> SPECS = Map.ofEntries(
            e("fire_dragons_iron_fist", "dragon_punch", Step33Shapes.DRAGON_FIRE, "fire", 0xFF7544),
            e("crimson_lotus_fire_dragons_fist", "dragon_punch", Step33Shapes.DRAGON_FIRE, "fire", 0xFF4A2A),
            e("lightning_dragons_iron_fist", "dragon_punch", Materials.LIGHTNING, "lightning", 0xFFE14A),
            e("lightning_dragons_breakdown_fist", "dragon_punch", Materials.LIGHTNING, "lightning", 0xFFD02A),
            e("white_dragons_iron_fist", "dragon_punch", Materials.STAR, "white", 0xFFF6D8),
            e("ice_devils_zeroth_destruction_fist", "dragon_punch", Materials.ICE_GLASS, "ice", 0x85C5FF),
            e("fire_dragons_wing_attack", "wing_sweep", Step33Shapes.DRAGON_FIRE, "fire", 0xFF6A2A),
            e("sky_dragons_wing_attack", "wing_sweep", Materials.WIND, "wind", 0xBFFFE9),
            e("white_shadow_dragons_twilight_wing", "wing_sweep", Materials.STAR, "white", 0xE8D8FF),
            e("pool_b_fire_dragons_brilliant_flame", "brilliant_orb", Step33Shapes.DRAGON_FIRE, "fire", 0xFF8A2A),
            e("fire_dragons_crushing_fang", "claw_swipe", Step33Shapes.DRAGON_FIRE, "fire", 0xFF7544),
            e("sky_dragons_crushing_fang", "claw_swipe", Materials.WIND, "wind", 0xAEF9DF),
            e("fire_dragons_sword_horn", "horn_charge", Step33Shapes.DRAGON_FIRE, "fire", 0xFF7544)
    );

    private static Map.Entry<String, SlayerSpec> e(String name, String kind, Material mat, String puff, int tint) {
        String id = "arcaneguilds:" + name;
        return Map.entry(id, new SlayerSpec(id, kind, mat, puff, tint));
    }

    public static void draw(FxCanvas c, Frame f, SlayerSpec spec, boolean tell, double len, double size,
                            double age, double duration, int tint, boolean low) {
        int rgb = tint == 0 ? spec.defaultTint : tint;
        int core = Materials.lighten(rgb, .6f);
        double u = Math.clamp(age / Math.max(1, duration), 0, 1);
        float fade = tell ? (float) (.5 + .5 * u) : (float) Math.clamp(1.35 - u * 1.2, 0, 1);
        if (fade <= .02f) return;
        int light = c.light();
        double reach = Math.max(2.0, len);

        if (tell) {
            // Wind-up: the element gathers in the hands (one fist, or both palms for the two-handed moves).
            boolean twoHands = !spec.kind.equals("dragon_punch") && !spec.kind.equals("horn_charge");
            for (int s = twoHands ? -1 : 1; s <= 1; s += 2) {
                f.at(s * .38, -.05, .35, A);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .3).scale(.18 + .26 * u);
                cel(c, ORB, spec.material, rgb, light, fade);
                glow(c, ORB, core, .55f * fade);
                if (!low) Step33Shapes.risingPuff(c, spec.puff, rgb, true, A[0], A[1] + .15, A[2], .35 + .25 * u,
                        0, fade * .9f);
            }
            if (spec.kind.equals("brilliant_orb")) {
                // Brilliant Flame: both hands feed one growing ball between them.
                f.at(0, .05, .5, A);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(-age * .2).scale(.3 + .7 * u);
                cel(c, ORB, spec.material, rgb, light, fade);
                glow(c, RING, core, .7f * fade);
            }
            return;
        }

        switch (spec.kind) {
            case "dragon_punch" -> {
                // A big cel fist wrapped in the element, thrown along the lunge, with a burst on contact.
                double front = Math.min(reach, .6 + reach * Math.min(1, u * 1.6));
                f.at(0, 0, front, A);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.42, .38, .5);
                cel(c, SLAB, spec.material, rgb, light, fade);
                for (int k = -1; k <= 2; k++) { // knuckles
                    f.at(k * .1 - .05, .12, front + .24, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).scale(.09, .1, .1);
                    cel(c, SLAB, spec.material, core, light, fade);
                }
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.62);
                glow(c, ORB, core, .45f * fade);
                int tongues = low ? 4 : 8;
                for (int i = 0; i < tongues; i++) {
                    double a = age * .3 + i * TAU / tongues;
                    f.at(Math.cos(a) * .3, Math.sin(a) * .3, front - .25, B);
                    f.dir(Math.cos(a) * .4, Math.sin(a) * .4, -1, D);
                    POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).roll(a).scale(.2 * fade, .16 * fade, .8 * fade);
                    cel(c, ARC, spec.material, i % 2 == 0 ? rgb : core, light, fade);
                }
                int trail = low ? 3 : 6;
                for (int i = 1; i <= trail; i++) {
                    f.at(Math.sin(age * .4 + i) * .15, Math.cos(age * .3 + i) * .12, Math.max(.3, front - i * .45), B);
                    Step33Shapes.risingPuff(c, spec.puff, rgb, i % 2 == 1, B[0], B[1], B[2],
                            .55 - i * .05, Math.PI, fade * (1f - i * .1f));
                }
                if (u > .55) impact(c, f, spec, rgb, core, reach, (u - .55) / .45, fade, light, low, 1.6);
            }
            case "wing_sweep" -> {
                // Both arms throw the element out in two huge wings that open from the front to the sides.
                double open = Math.min(1, u * 1.5) * Math.toRadians(70);
                double depth = Math.min(reach, 1.2 + reach * .55 * Math.min(1, u * 1.4));
                for (int s = -1; s <= 1; s += 2) {
                    double yaw = s * open;
                    f.at(Math.sin(yaw) * depth * .6, .1, Math.cos(yaw) * depth * .6, A);
                    f.dir(Math.sin(yaw), 0, Math.cos(yaw), D);
                    POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(s * (.35 - .6 * u))
                            .scale(1.5 + 1.4 * u, .9, 1.1 + .8 * u);
                    cel(c, WING, spec.material, rgb, light, fade * .95f);
                    glow(c, WING, core, .55f * fade);
                    int puffs = low ? 3 : 6;
                    for (int i = 0; i < puffs; i++) {
                        double t = (i + .5) / puffs;
                        double py = yaw * t;
                        f.at(Math.sin(py) * depth * t, .15 + Math.sin(age * .3 + i) * .1, Math.cos(py) * depth * t, B);
                        Step33Shapes.risingPuff(c, spec.puff, rgb, i % 2 == 0, B[0], B[1], B[2], .5 + .2 * t,
                                Math.PI, fade * .9f);
                    }
                }
            }
            case "brilliant_orb" -> {
                // A big fireball thrown from both hands that bursts in a wide blast where it lands.
                double travel = Math.min(1, u / .6);
                double front = Math.max(.6, reach * travel);
                if (u < .62) {
                    f.at(0, 0, front, A);
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .25).scale(1.05);
                    cel(c, ORB, spec.material, rgb, light, fade);
                    POSE.scale(1.35);
                    glow(c, ORB, core, .5f * fade);
                    int puffs = low ? 4 : 8;
                    for (int i = 0; i < puffs; i++) {
                        double a = age * .35 + i * TAU / puffs;
                        f.at(Math.cos(a) * .8, Math.sin(a) * .8, front - .3, B);
                        Step33Shapes.risingPuff(c, spec.puff, rgb, i % 2 == 0, B[0], B[1], B[2], .62, Math.PI, fade);
                    }
                    if (spec.puff.equals("lightning") && !low) {
                        for (int i = 0; i < 3; i++) {
                            double a = age * .9 + i * TAU / 3;
                            f.at(Math.cos(a) * 1.2, Math.sin(a) * 1.2, front, B);
                            POSE.origin(B[0], B[1], B[2]).aim(Math.cos(a), Math.sin(a), 0).scale(.08, .08, .7);
                            glow(c, LANCE, 0xFFF07A, .85f * fade);
                        }
                    }
                } else {
                    impact(c, f, spec, rgb, core, reach, (u - .62) / .38, fade, light, low, Math.max(4, size));
                }
            }
            case "claw_swipe" -> {
                // Three wide claw marks raked across the front.
                double front = Math.min(reach, 1.2 + reach * .5);
                for (int i = -1; i <= 1; i++) {
                    double sweep = (u - .5) * 1.6;
                    f.at(sweep * 1.2 + i * .1, .3 + i * .32, front, A);
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(-.5 + i * .12).scale(2.1, .32, 1.1);
                    cel(c, ARC, spec.material, i == 0 ? core : rgb, light, fade);
                    glow(c, ARC, core, .4f * fade);
                    if (!low) Step33Shapes.risingPuff(c, spec.puff, rgb, true, A[0], A[1], A[2], .45, Math.PI, fade * .8f);
                }
            }
            case "horn_charge" -> {
                // A long horn of element ahead of the head, streaks behind, a launch burst at the end.
                double front = Math.min(reach, .5 + reach * Math.min(1, u * 1.5));
                f.at(0, .35, front, A);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.42, .42, 1.6);
                cel(c, HORN, spec.material, rgb, light, fade);
                glow(c, HORN, core, .5f * fade);
                for (int i = 1; i <= (low ? 3 : 6); i++) {
                    f.at(Math.sin(i * 2.3) * .45, .2 + Math.cos(i * 1.7) * .3, Math.max(.2, front - i * .5), B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).scale(.05, .05, .9);
                    glow(c, LANCE, core, .6f * fade);
                }
                if (u > .6) impact(c, f, spec, rgb, core, reach, (u - .6) / .4, fade, light, low, 1.8);
            }
            default -> { }
        }
    }

    /** Burst where the attack lands: a widening ring on the ground and a crown of element puffs. */
    private static void impact(FxCanvas c, Frame f, SlayerSpec spec, int rgb, int core, double reach, double k,
                               float fade, int light, boolean low, double radius) {
        k = Math.clamp(k, 0, 1);
        float a = fade * (float) (1 - k * .7);
        f.at(0, -.8, reach, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).roll(k * 2).scale(radius * (.35 + .65 * k));
        glow(c, RING, rgb, .85f * a);
        POSE.scale(radius * (.2 + .5 * k));
        glow(c, RING, core, .7f * a);
        f.at(0, 0, reach, B);
        POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).scale(.4 + radius * .25 * (1 - k));
        glow(c, ORB, core, .55f * a);
        int puffs = low ? 5 : 10;
        for (int i = 0; i < puffs; i++) {
            double ang = i * TAU / puffs;
            double r = radius * (.25 + .6 * k);
            f.at(Math.cos(ang) * r, -.5 + k * .6, reach + Math.sin(ang) * r, B);
            Step33Shapes.risingPuff(c, spec.puff, rgb, i % 2 == 0, B[0], B[1], B[2], .5 + .3 * (1 - k), 0, a);
        }
    }

    private static void cel(FxCanvas c, FxMesh mesh, Material mat, int rgb, int light, float alpha) {
        if (alpha <= .02f) return;
        boolean clear = alpha < .98f;
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(alpha, rgb),
                Materials.argb(alpha, Materials.darken(rgb, .55f)), light, clear ? c.translucent() : c.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, c.ink());
    }

    private static void glow(FxCanvas c, FxMesh mesh, int rgb, float alpha) {
        if (alpha > .01f) MeshFx.glow(mesh, POSE, Materials.argb(Math.min(1f, alpha), rgb), c.glow());
    }
}
