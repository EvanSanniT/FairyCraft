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
            e("fire_dragons_sword_horn", "horn_charge", Step33Shapes.DRAGON_FIRE, "fire", 0xFF7544),
            e("poison_dragons_sharp_horn", "horn_charge", Materials.LIZARD, "poison", 0x99C84E)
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
        double reach = Math.max(2.0, len);

        if (tell) {
            // Wind-up: small pixel flames gather in the fist (or both palms); Brilliant Flame grows one ball between them.
            boolean twoHands = !spec.kind.equals("dragon_punch") && !spec.kind.equals("horn_charge");
            for (int s = twoHands ? -1 : 1; s <= 1; s += 2) {
                f.at(s * .42, -.2, .7, A);
                if (!low || s == 1) Step33Shapes.risingPuff(c, spec.puff, rgb, true, A[0], A[1], A[2], .16 + .16 * u,
                        0, fade);
                if (!low) Step33Shapes.risingPuff(c, spec.puff, rgb, false, A[0], A[1] + .12, A[2], .12 + .1 * u,
                        Math.sin(age * .5) * .3, fade * .8f);
            }
            if (spec.kind.equals("brilliant_orb")) {
                f.at(0, -.05, 1.1, A);
                ball(c, f, spec, rgb, core, A, .12 + .3 * u, age, fade, low ? 4 : 7);
            }
            return;
        }

        switch (spec.kind) {
            case "dragon_punch" -> {
                // A fist of packed element flames driven along the lunge, a flame tail behind it, a starburst on contact.
                double front = Math.min(reach, .8 + reach * Math.min(1, u * 1.8));
                f.at(0, -.1, front, A);
                ball(c, f, spec, rgb, core, A, .38, age, fade, low ? 4 : 7);
                int trail = low ? 3 : 7;
                for (int i = 1; i <= trail; i++) {
                    double back = front - i * .32;
                    if (back < .4) break;
                    f.at(Math.sin(age * .5 + i) * .1, -.1 + Math.cos(age * .4 + i) * .08, back, B);
                    Step33Shapes.risingPuff(c, spec.puff, rgb, i % 2 == 0, B[0], B[1], B[2], .5 - i * .045,
                            Math.PI / 2, fade * (1f - i * .09f));
                }
                if (spec.puff.equals("lightning") && !low) {
                    f.at(.3, -.25, .5, B);
                    Step41Shapes.crackle(c, B, A, (long) age / 2, fade, low);
                }
                if (u > .45) starburst(c, f, spec, rgb, core, front, (u - .45) / .55, low, 2.2);
            }
            case "wing_sweep" -> {
                // Two arms of flame sweep out from the hands to both sides, growing toward the tips: a wide wingspan.
                double open = Math.min(1, u * 1.6) * Math.toRadians(75);
                int n = low ? 7 : 14;
                for (int s = -1; s <= 1; s += 2) {
                    for (int i = 0; i <= n; i++) {
                        double t = i / (double) n;
                        double yaw = s * open * t;
                        double r = .8 + (reach * .85) * t;
                        double lift = Math.sin(Math.PI * t) * .7 - .1;
                        f.at(Math.sin(yaw) * r, lift, Math.cos(yaw) * r, B);
                        Step33Shapes.risingPuff(c, spec.puff, rgb, i % 3 != 1, B[0], B[1], B[2], .35 + .55 * t,
                                s * (.6 + .6 * t), fade * (float) (.7 + .3 * t));
                    }
                    // A soft glowing wing membrane under the flames.
                    double yaw = s * open * .6;
                    f.at(Math.sin(yaw) * reach * .5, .25, Math.cos(yaw) * reach * .5, A);
                    f.dir(Math.sin(yaw), 0, Math.cos(yaw), D);
                    POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(s * .4).scale(2.4 + 1.6 * u, 1, 1.6 + u);
                    glow(c, WING, core, .3f * fade);
                }
                if (spec.puff.equals("white") && !low) { // Twilight: dark flames threaded through the white
                    for (int i = 0; i < 6; i++) {
                        double a = (i - 2.5) / 2.5 * open;
                        f.at(Math.sin(a) * reach * .7, .35, Math.cos(a) * reach * .7, B);
                        Step33Shapes.risingPuff(c, "dark", rgb, true, B[0], B[1], B[2], .55, 0, fade * .8f);
                    }
                }
            }
            case "brilliant_orb" -> {
                // A big ball of packed flames hurled forward, then a huge blast that fills the area where it lands.
                double travel = Math.min(1, u / .55);
                double front = Math.max(1.1, reach * travel);
                if (u < .58) {
                    f.at(0, -.05, front, A);
                    ball(c, f, spec, rgb, core, A, .85, age, 1f, low ? 6 : 12);
                    for (int i = 1; i <= (low ? 2 : 5); i++) {
                        f.at(Math.sin(age * .3 + i) * .3, Math.cos(age * .3 + i) * .3, front - .7 - i * .45, B);
                        Step33Shapes.risingPuff(c, spec.puff, rgb, i % 2 == 0, B[0], B[1], B[2], .7 - i * .08,
                                Math.PI / 2, 1f - i * .14f);
                    }
                    if (spec.puff.equals("lightning") && !low) {
                        for (int i = 0; i < 3; i++) {
                            double a = age * .9 + i * TAU / 3;
                            f.at(Math.cos(a) * 1.4, Math.sin(a) * 1.4, front, B);
                            Step41Shapes.crackle(c, A, B, (long) age + i * 7L, .9f, low);
                        }
                    }
                } else {
                    blast(c, f, spec, rgb, core, reach, (u - .58) / .42, low, Math.max(4.5, size));
                }
            }
            case "claw_swipe" -> {
                // Three claw rakes torn diagonally across the front, drawn on as the swipe passes.
                double front = Math.min(reach, 1.6 + reach * .35);
                double drawn = Math.min(1, u * 2.2);
                int n = low ? 5 : 9;
                for (int line = -1; line <= 1; line++) {
                    for (int i = 0; i <= n; i++) {
                        double t = i / (double) n;
                        if (t > drawn) break;
                        double x = (t - .5) * 3.4 + line * .2;
                        double y = 1.1 - t * 2.0 + line * .5;
                        double z = front + Math.sin(Math.PI * t) * .4;
                        f.at(x, y, z, B);
                        Step33Shapes.risingPuff(c, spec.puff, rgb, line == 0, B[0], B[1], B[2],
                                .28 + .32 * Math.sin(Math.PI * t), 2.2, fade);
                    }
                }
                if (u > .5) starburst(c, f, spec, rgb, core, front, (u - .5) / .5, low, 1.6);
            }
            case "horn_charge" -> {
                // A cone of flame like a horn ahead of the head, flames streaming back past the body, a launch burst.
                double front = Math.min(reach, .9 + reach * Math.min(1, u * 1.5));
                int n = low ? 4 : 8;
                for (int i = 0; i < n; i++) {
                    double t = i / (double) (n - 1);
                    double r = .45 * (1 - t);
                    double a = age * .4 + i * 2.1;
                    f.at(Math.cos(a) * r, .2 + Math.sin(a) * r, front - 1.6 + t * 1.6, B);
                    Step33Shapes.risingPuff(c, spec.puff, rgb, t < .5, B[0], B[1], B[2], .55 - .35 * t, -Math.PI / 2,
                            fade);
                }
                f.at(0, .2, front - .6, A);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.3, .3, 1.4);
                glow(c, HORN, core, .55f * fade);
                for (int i = 1; i <= (low ? 3 : 6); i++) {
                    f.at(Math.sin(i * 2.3) * .5, .1 + Math.cos(i * 1.7) * .35, Math.max(.3, front - 1.6 - i * .4), B);
                    Step33Shapes.risingPuff(c, spec.puff, rgb, false, B[0], B[1], B[2], .3, Math.PI / 2, fade * .7f);
                }
                if (u > .6) starburst(c, f, spec, rgb, core, front, (u - .6) / .4, low, 1.8);
            }
            default -> { }
        }
    }

    /** A ball made of packed flames turning around a bright core. */
    private static void ball(FxCanvas c, Frame f, SlayerSpec spec, int rgb, int core, double[] at, double r,
                             double age, float alpha, int n) {
        POSE.origin(at[0], at[1], at[2]).axes(f.r, f.u, f.f).scale(r * .8);
        glow(c, ORB, core, .75f * alpha);
        POSE.scale(r * 1.25);
        glow(c, ORB, rgb, .3f * alpha);
        Step33Shapes.risingPuff(c, spec.puff, rgb, true, at[0], at[1], at[2], r * 1.3, 0, alpha);
        for (int i = 0; i < n; i++) {
            double a = age * .3 + i * TAU / n;
            double el = (i % 3 - 1) * .7;
            f.dir(Math.cos(a) * Math.cos(el), Math.sin(el), Math.sin(a) * Math.cos(el), D);
            Step33Shapes.risingPuff(c, spec.puff, rgb, i % 2 == 0, at[0] + D[0] * r * .7, at[1] + D[1] * r * .7,
                    at[2] + D[2] * r * .7, r * .9, a, alpha);
        }
    }

    /** Contact burst: flames thrown out in a star around the hit point, facing the caster, and a shock ring. */
    private static void starburst(FxCanvas c, Frame f, SlayerSpec spec, int rgb, int core, double at, double k,
                                  boolean low, double radius) {
        k = Math.clamp(k, 0, 1);
        float a = (float) Math.clamp(1.15 - k, 0, 1);
        f.at(0, -.1, at, A);
        POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).roll(k * 2).scale(radius * (.3 + .7 * k));
        glow(c, RING, core, .9f * a);
        POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.3 + radius * .3 * (1 - k));
        glow(c, ORB, core, .7f * a);
        int n = low ? 6 : 12;
        for (int i = 0; i < n; i++) {
            double ang = i * TAU / n;
            double r = radius * (.2 + .7 * k);
            f.at(Math.cos(ang) * r, -.1 + Math.sin(ang) * r, at + .2, B);
            Step33Shapes.risingPuff(c, spec.puff, rgb, i % 2 == 0, B[0], B[1], B[2], .55 - .2 * k, ang - Math.PI / 2, a);
        }
    }

    /** Brilliant Flame landing: a wide dome of flames and two ground rings filling the blast radius. */
    private static void blast(FxCanvas c, Frame f, SlayerSpec spec, int rgb, int core, double at, double k,
                              boolean low, double radius) {
        k = Math.clamp(k, 0, 1);
        float a = (float) Math.clamp(1.3 - k * 1.1, 0, 1);
        f.at(0, -1.2, at, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).roll(k * 2).scale(radius * (.4 + .6 * k));
        glow(c, RING, rgb, .9f * a);
        POSE.scale(radius * (.25 + .5 * k));
        glow(c, RING, core, .8f * a);
        f.at(0, -.3, at, B);
        POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).scale(.8 + radius * .35 * (1 - k * .6));
        glow(c, ORB, core, .45f * a);
        Step33Shapes.risingPuff(c, spec.puff, rgb, true, B[0], B[1] + .3, B[2], 1.4 + k, 0, a);
        int rings = low ? 1 : 2;
        for (int ring = 0; ring < rings; ring++) {
            int n = low ? 8 : (ring == 0 ? 16 : 10);
            double rr = radius * (ring == 0 ? .3 + .7 * k : .2 + .4 * k);
            double y = ring == 0 ? -1 + k * .4 : -.2 + k * 1.2;
            for (int i = 0; i < n; i++) {
                double ang = i * TAU / n + ring * .3;
                f.at(Math.cos(ang) * rr, y, at + Math.sin(ang) * rr, B);
                Step33Shapes.risingPuff(c, spec.puff, rgb, i % 2 == 0, B[0], B[1], B[2],
                        (ring == 0 ? .75 : .95) * (1 - k * .3), 0, a);
            }
        }
        if (spec.puff.equals("lightning") && !low) {
            f.at(0, -.3, at, B);
            for (int i = 0; i < 4; i++) {
                double ang = i * TAU / 4 + k;
                f.at(Math.cos(ang) * radius * .8 * k, -1, at + Math.sin(ang) * radius * .8 * k, D);
                Step41Shapes.crackle(c, B, D, i * 13L + (long) (k * 6), a, low);
            }
        }
    }

    private static void glow(FxCanvas c, FxMesh mesh, int rgb, float alpha) {
        if (alpha > .01f) MeshFx.glow(mesh, POSE, Materials.argb(Math.min(1f, alpha), rgb), c.glow());
    }
}
