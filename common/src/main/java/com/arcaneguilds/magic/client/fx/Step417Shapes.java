package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

import java.util.Map;

/**
 * Step 4.17: dedicated cel-shaded looks for the remaining non-unique spell presets across
 * Fire, Earth, Sky Dragon Slayer, Card, Sensory Link, Edolas Staves, Titan, Beast, Animal Soul,
 * Water, Wind, Lightning, White Dragon Slayer, Heavenly Body, Script Magic, Ice Devil Slayer,
 * High Speed, Teleport, Shadow Dragon Slayer, Guns, Seith Magic, and Sword Magic.
 * Original procedural geometry only.
 */
public final class Step417Shapes {
    private Step417Shapes() {}

    private static final double TAU = Math.PI * 2;
    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], D = new double[3];

    private static final FxMesh ORB = Primitives.sphere(1, 1);
    private static final FxMesh PRISM = Primitives.prism(6, 1);
    private static final FxMesh OCT = Primitives.prism(8, 1);
    private static final FxMesh RING = Primitives.ring(1, .08, 22, 4);
    private static final FxMesh SLAB = Primitives.slab(1, 1, 1);
    private static final FxMesh LANCE = Primitives.lance(1, .36, 6, .2);
    private static final FxMesh BLADE = Primitives.blade(1, .28, .08);
    private static final FxMesh CRYSTAL = Primitives.crystal(1, .36, 6);
    private static final FxMesh STAR = Primitives.star(4, .34);
    private static final FxMesh STAR5 = Primitives.star(5, .42);
    private static final FxMesh ARC = Primitives.crescent(.72, 1.25, .34, .18, 10);

    public record SpellSpec(String id, String kind, Material material, int defaultTint) {}

    public static final Map<String, SpellSpec> SPECS = Map.ofEntries(
            // Fire / Earth (formerly purple_rain)
            e("fire_blast", "heavy_fire_orb", Materials.PURPLE_FLAME, 0xFF7A1E),
            e("blue_fire", "cold_fire_bolt", Step33Shapes.DRAGON_FIRE, 0x1F6BFF),
            e("talus", "boulder_hurl", Materials.EARTH, 0x8B6B4A),
            // Sky Dragon Slayer
            e("sky_dragons_wing_attack", "wind_wings", Materials.WIND, 0xBFFFE9),
            e("sky_dragons_claw", "triple_claw", Materials.WIND, 0xAEF9DF),
            e("vernier", "speed_arrows", Materials.WIND, 0xE2FFE8),
            e("troia", "calm_rings", Materials.WATER, 0xAFF7E4),
            // Card / Sensory / Edolas
            e("wind_edge", "card_gale", Materials.CARD, 0xBDE8D0),
            e("maguilty_lash", "ribbon_lash", Materials.SENSORY_TEAL, 0x3FC7B0),
            e("the_prayers_fountain", "fountain", Materials.WATER, 0x3A8FE0),
            e("mist_veil", "mist_rings", Materials.EDOLAS, 0xC8D0E0),
            // Titan / Earth / Beast / Animal Soul
            e("giant_palm", "giant_palm", Materials.TITAN, 0xE0C090),
            e("giant_grip", "giant_grip", Materials.TITAN, 0xE0C090),
            e("rock_avalanche", "boulder_ring", Materials.EARTH, 0x8B6B4A),
            e("beast_arm_bear", "paw_slam", Materials.BEAST, 0x7A5230),
            e("animal_soul_rabbit", "rabbit_hop", Materials.ANIMAL, 0xF2E6D8),
            // Water / Wind
            e("water_cane", "water_helix", Materials.WATER, 0x3A8FE0),
            e("water_nebula", "twin_vortex", Materials.WATER, 0x3A8FE0),
            e("magic_wind_palm", "gale_ring", Materials.WIND, 0xBDE8D0),
            e("storm_bringer", "cyclone_lane", Materials.WIND, 0xBDE8D0),
            // Lightning
            e("lightning_magic_chain_bolt", "chain_bolt", Materials.LIGHTNING, 0xFFE14A),
            e("lightning_body", "electric_dash", Materials.LIGHTNING, 0xFFE14A),
            // White Dragon Slayer / Heavenly Body
            e("holy_ray", "holy_beams", Materials.STAR, 0xFFF4C8),
            e("holy_nova", "holy_dome", Materials.STAR, 0xFFF4C8),
            e("meteor", "comet_aura", Materials.STAR, 0xF5E6A0),
            e("pleiades", "seven_stars", Materials.STAR, 0x9CD4FF),
            // Script / Ice Devil
            e("dark_ecriture_wings", "rune_wings", Materials.RUNE, 0x3A1A4A),
            e("dark_ecriture_fear", "fear_slash", Materials.RUNE, 0x5A2A6A),
            e("ice_devils_zeroth_destruction_fist", "devil_ice_fist", Materials.ICE_GLASS, 0x85C5FF),
            // High Speed / Teleport
            e("high_speed_kick_barrage", "kick_flurry", Materials.HIGH_SPEED, 0xFFB050),
            e("high_speed_afterimage", "afterimage", Materials.HIGH_SPEED, 0xFFB050),
            e("direct_line_recall", "twin_portal", Materials.TELEPORT, 0xC9B3FF),
            e("direct_line_drop", "drop_portal", Materials.TELEPORT, 0xC9B3FF),
            // Shadow Dragon Slayer
            e("shadow_dragons_slash", "shadow_crescent", Materials.DEMON, 0x8054B3),
            e("waxwing_flash", "shadow_feathers", Materials.DEMON, 0x8054B3),
            // Guns / Seith / Sword Magic
            e("spark_shot", "spark_cone", Materials.GUN, 0xFFC94A),
            e("paralyze_bullet", "needle_round", Materials.GUN, 0xF5E07A),
            e("human_possession", "soul_tether", Materials.SEITH, 0x5ACF9A),
            e("victory_formation", "totem_v", Materials.SEITH, 0x5ACF9A),
            e("heavens_wheel_pentagram_sword", "pentagram_swords", Materials.STEEL, 0xE8E0FF),
            e("heavens_wheel_circle_sword", "circle_swords", Materials.STEEL, 0xD8DDE6)
    );

    private static Map.Entry<String, SpellSpec> e(String name, String kind, Material mat, int tint) {
        String id = "arcaneguilds:" + name;
        return Map.entry(id, new SpellSpec(id, kind, mat, tint));
    }

    public static void draw(FxCanvas c, Frame f, SpellSpec spec, boolean tell, double len, double size,
                            double age, double duration, int tint, boolean low) {
        int rgb = tint == 0 ? spec.defaultTint : tint;
        int core = Materials.lighten(rgb, .58f);
        double u = Math.clamp(age / Math.max(1, duration), 0, 1);
        float fade = tell ? (float) (.45 + .55 * u) : (float) Math.clamp(1.3 - u * 1.15, 0, 1);
        if (fade <= .02f) return;

        double reach = Math.max(2.0, len);
        double front = Math.max(.9, reach * Math.min(1, u * 1.3));
        double rad = Math.max(1.5, size);
        int light = c.light();

        if (tell) {
            f.at(0, .05, .45, A);
            POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .14).scale(.35 + .45 * u);
            glow(c, RING, rgb, .75f * fade);
            POSE.scale(.22 + .32 * u);
            cel(c, STAR, spec.material, core, light, fade * .85f);
            return;
        }

        switch (spec.kind) {
            case "heavy_fire_orb" -> {
                f.at(0, 0, front, A);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .25).scale(.68 + .18 * u);
                cel(c, ORB, Step33Shapes.DRAGON_FIRE, rgb, light, fade);
                glow(c, ORB, 0xFFE27A, .62f * fade);
                f.at(0, 0, Math.max(.5, front - 1.2), B);
                Step33Shapes.risingPuff(c, "fire", rgb, true, B[0], B[1], B[2], .65, Math.PI, fade * .9f);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(-age * .2).scale(.95);
                glow(c, RING, 0xFFAC38, .75f * fade);
            }
            case "cold_fire_bolt" -> {
                // Blue Fire: roaring cobalt-to-azure cel flame tongues with dark ink outlines and pixel flame puffs
                // streaming back along the bolt path (never ice shards or crystals).
                int deep = 0x123C9E, vivid = 0x1F6BFF, bright = 0x45A8FF, coreBlue = 0xC8F0FF;
                int segs = low ? 5 : 8;
                double[] trail = new double[3 * segs];
                for (int i = 0; i < segs; i++) {
                    double t = i / (double) (segs - 1);
                    double z = Math.max(.4, front * t);
                    double sway = Math.sin(age * .45 - t * 4.5) * .12 * (1 - t);
                    f.at(sway, Math.cos(age * .35 - t * 3.5) * .08 * (1 - t), z, A);
                    trail[i * 3] = A[0];
                    trail[i * 3 + 1] = A[1];
                    trail[i * 3 + 2] = A[2];
                }
                Trails.ribbon(trail, segs, .62 * fade, deep, .58f * fade, c.glow());
                Trails.ribbon(trail, segs, .38 * fade, vivid, .82f * fade, c.glow());
                Trails.ribbon(trail, segs, .18 * fade, coreBlue, .92f * fade, c.glow());

                // Roaring cluster of layered blue pixel flame billows at the bolt head (no round ball or ice shard).
                f.at(0, 0, front, A);
                Step33Shapes.risingPuff(c, "blue_fire", vivid, true, A[0], A[1], A[2], .78, Math.PI, fade);
                for (int i = 0; i < 3; i++) {
                    double a = age * .35 + i * TAU / 3;
                    f.at(Math.cos(a) * .16, Math.sin(a) * .16, Math.max(.35, front - .12 - i * .16), B);
                    Step33Shapes.risingPuff(c, "blue_fire", bright, i == 0, B[0], B[1], B[2],
                            .62 - i * .08, Math.PI + Math.sin(a) * .35, fade);
                }

                // Inked cel flame tongues licking backward around the fiery head.
                int tongues = low ? 4 : 7;
                for (int i = 0; i < tongues; i++) {
                    double a = age * .18 + i * TAU / tongues;
                    double radOff = .16 + .12 * Math.sin(age * .5 + i * 2.1);
                    double back = front - .18 - (i % 3) * .28;
                    f.at(Math.cos(a) * radOff, Math.sin(a) * radOff, Math.max(.35, back), B);
                    f.dir(Math.cos(a) * .5, Math.sin(a) * .5, -1, D);
                    POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).roll(a + Math.sin(age * .4 + i) * .3)
                            .scale(.22 * fade, .18 * fade, (.72 + .24 * (i % 2)) * fade);
                    MeshFx.body(ARC, POSE, Step33Shapes.DRAGON_FIRE.tile(),
                            Materials.argb(fade, i % 2 == 0 ? vivid : bright),
                            Materials.argb(fade, deep), light, fade > .96f ? c.solid() : c.translucent());
                    MeshFx.outline(ARC, POSE, MeshFx.outlineWidth(.026f, POSE), Materials.INK, c.ink());
                }

                // Pixel flame billows trailing behind the bolt.
                int puffs = low ? 4 : 7;
                for (int i = 0; i < puffs; i++) {
                    double frac = i / (double) puffs;
                    double pz = Math.max(.35, front - .35 - frac * Math.min(front, 2.8));
                    f.at(Math.sin(age * .3 + i * 2.4) * .24, Math.cos(age * .25 + i * 1.9) * .18, pz, B);
                    Step33Shapes.risingPuff(c, "blue_fire", vivid, i % 2 == 0, B[0], B[1], B[2],
                            .52 + .18 * (1 - frac), Math.PI, fade * (.95f - .3f * (float) frac));
                }
            }
            case "boulder_hurl" -> {
                f.at(0, .1, front, A);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .22).scale(.58, .52, .62);
                cel(c, PRISM, Materials.EARTH, rgb, light, fade);
                POSE.origin(A[0], -.8, A[2]).aim(0, 1, 0).scale(.9 + .4 * u);
                glow(c, RING, 0xE0B87A, .5f * fade);
            }
            case "wind_wings" -> {
                for (int s = -1; s <= 1; s += 2) {
                    f.at(s * (.85 + .8 * u), .15, Math.min(reach, 1.3 + front * .4), A);
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(s * (.55 - .95 * u))
                            .scale(1.15 + .55 * u, .75, 1.25 + .4 * u);
                    cel(c, ARC, Materials.WIND, rgb, light, fade * .92f);
                    glow(c, ARC, core, .65f * fade);
                }
            }
            case "triple_claw" -> {
                for (int i = -1; i <= 1; i++) {
                    f.at(i * .42, i * .16, front, A);
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(-.4 + i * .14).scale(.95, .28, .85);
                    cel(c, ARC, Materials.WIND, i == 0 ? core : rgb, light, fade);
                }
            }
            case "speed_arrows" -> {
                int n = low ? 3 : 5;
                for (int i = 0; i < n; i++) {
                    double a = age * .18 + i * TAU / n;
                    f.at(Math.cos(a) * .9, .1 + Math.sin(age * .2 + i) * .25, Math.sin(a) * .9, A);
                    POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(.2, .2, .72);
                    cel(c, LANCE, spec.material, i % 2 == 0 ? core : rgb, light, fade * .95f);
                }
                glowRing(c, f, 0, .06, 0, 1.15, age * .1, rgb, .78f * fade);
            }
            case "calm_rings" -> {
                for (int i = 0; i < 3; i++) {
                    glowRing(c, f, 0, .08 + i * .45, 0, .95 + .18 * Math.sin(age * .15 + i),
                            age * (i % 2 == 0 ? .08 : -.08), i % 2 == 0 ? rgb : core, .78f * fade);
                }
            }
            case "card_gale" -> {
                int cards = low ? 4 : 7;
                for (int i = 0; i < cards; i++) {
                    double z = Math.max(.6, front - i * .6);
                    double ang = age * .35 + i * 1.1;
                    f.at(Math.cos(ang) * .72, Math.sin(ang) * .32, z, A);
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(ang).scale(.28, .06, .42);
                    cel(c, SLAB, Materials.CARD, i % 2 == 0 ? 0xE74C3C : 0x2E86DE, light, fade);
                }
                f.at(0, 0, front, A);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .2).scale(1.1);
                cel(c, ARC, Materials.WIND, rgb, light, fade * .85f);
            }
            case "ribbon_lash" -> {
                int segs = low ? 7 : 11;
                double[] pts = new double[3 * segs];
                for (int i = 0; i < segs; i++) {
                    double t = i / (double) (segs - 1);
                    f.at(Math.sin(t * TAU * 1.5 - age * .4) * .48, Math.cos(t * TAU - age * .3) * .22, t * reach, A);
                    pts[i * 3] = A[0]; pts[i * 3 + 1] = A[1]; pts[i * 3 + 2] = A[2];
                }
                Trails.ribbon(pts, segs, .35 * fade, rgb, .85f * fade, c.glow());
                Trails.ribbon(pts, segs, .14 * fade, 0xFF9EE8, .95f * fade, c.glow());
            }
            case "fountain" -> {
                int jets = low ? 5 : 9;
                for (int i = 0; i < jets; i++) {
                    double a = TAU * i / jets + age * .08;
                    f.at(Math.cos(a) * .45, .1 + u * 2.4, Math.sin(a) * .45, A);
                    f.dir(Math.cos(a) * .4, 1, Math.sin(a) * .4, D);
                    POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.16, .16, 1.35);
                    cel(c, LANCE, Materials.WATER, i % 2 == 0 ? rgb : core, light, fade * .88f);
                }
                glowRing(c, f, 0, .1, 0, rad * (.5 + .5 * u), age * .1, core, .8f * fade);
            }
            case "mist_rings" -> {
                for (int i = 0; i < (low ? 3 : 5); i++) {
                    f.at(0, .15 + i * .3, 0, A);
                    POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).roll(age * .06 * (i % 2 == 0 ? 1 : -1))
                            .scale(rad * (.6 + .18 * i));
                    cel(c, RING, Materials.EDOLAS, rgb, light, fade * .62f);
                }
            }
            case "giant_palm" -> {
                f.at(0, 0, front, A);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(1.55, 1.65, .36);
                cel(c, SLAB, Materials.TITAN, rgb, light, fade);
                for (int i = -2; i <= 2; i++) {
                    f.at(i * .32, .95, front, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).scale(.22, .68 - Math.abs(i) * .08, .3);
                    cel(c, SLAB, Materials.TITAN, core, light, fade);
                }
                glowRing(c, f, 0, 0, front - .3, 1.8 * u + .4, age * .12, core, .7f * fade);
            }
            case "giant_grip" -> {
                for (int s = -1; s <= 1; s += 2) {
                    double gap = 1.45 - 1.0 * Math.min(1, u * 1.4);
                    f.at(s * gap, 0, front, A);
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(s * .35).scale(.55, 1.35, 1.15);
                    cel(c, SLAB, Materials.TITAN, rgb, light, fade);
                    glow(c, RING, core, .45f * fade);
                }
            }
            case "boulder_ring" -> {
                int count = low ? 5 : 9;
                for (int i = 0; i < count; i++) {
                    double a = TAU * i / count + age * .04;
                    double r = rad * (.35 + .75 * u);
                    f.at(Math.cos(a) * r, .3 + .5 * Math.sin(u * Math.PI), Math.sin(a) * r, A);
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .2 + i).scale(.48, .42, .52);
                    cel(c, PRISM, Materials.EARTH, i % 2 == 0 ? rgb : Materials.darken(rgb, .78f), light, fade);
                }
            }
            case "paw_slam" -> {
                f.at(0, .1, 1.4, A);
                POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(1.15, .95, .36);
                cel(c, OCT, Materials.BEAST, rgb, light, fade);
                for (int i = -1; i <= 1; i++) {
                    f.at(i * .52, .35, 2.0, B);
                    POSE.origin(B[0], B[1], B[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.16, .16, .85);
                    cel(c, CRYSTAL, Materials.BONE, 0xFFF2D8, light, fade);
                }
                glowRing(c, f, 0, .06, 1.4, rad * (.5 + .7 * u), age * .1, 0xFFE0B2, .75f * fade);
            }
            case "rabbit_hop" -> {
                glowRing(c, f, 0, .08, 0, rad * (.4 + .8 * u), age * .15, core, .82f * fade);
                int puffs = low ? 4 : 7;
                for (int i = 0; i < puffs; i++) {
                    double a = TAU * i / puffs;
                    f.at(Math.cos(a) * rad * .6 * u, .25 + .4 * Math.sin(u * Math.PI), Math.sin(a) * rad * .6 * u, A);
                    POSE.origin(A[0], A[1], A[2]).scale(.28 * (1 - .4 * u));
                    cel(c, ORB, Materials.ANIMAL, rgb, light, fade * .85f);
                }
            }
            case "water_helix" -> { // one whip of running water, coiling down the lane
                int joints = low ? 10 : 18;
                for (int i = 0; i < joints; i++) {
                    double t = i / (double) (joints - 1), a = t * TAU * 2.5 - age * .35, r = .15 + .35 * Math.sin(Math.PI * t);
                    f.at(Math.cos(a) * r, Math.sin(a) * r, .5 + t * reach * Math.min(1, u * 2.5), A);
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(1);
                    ElementFeel.joint(POSE, .26 * fade);
                }
                ElementFeel.rope(c, ElementFeel.Feel.WATER, POSE, rgb, age, low);
            }
            case "twin_vortex" -> { // two whirlpools standing up out of the ground, wider towards the top
                for (int s = -1; s <= 1; s += 2) {
                    int turns = low ? 3 : 5;
                    for (int i = 0; i < turns; i++) {
                        f.at(s * .9 + Math.sin(age * .2 + i) * .1, .15 + i * .42, 0, A);
                        double r = .4 + .2 * i;
                        POSE.origin(A[0], A[1], A[2]).aim(Math.sin(age * .3 + i) * .18, 1, Math.cos(age * .3 + i) * .18).roll(age * .3 * s + i).scale(r, r, 1);
                        ElementFeel.stream(c, ElementFeel.Feel.WATER, POSE, ElementFeel.Flow.LOOP, 0, 1, .2 * fade, .17 * fade, rgb, i % 2 == 0, age * s, i + s, low);
                    }
                }
            }
            case "gale_ring" -> {
                f.at(0, 0, front, A);
                POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).roll(age * .28).scale(.9 + 1.4 * u);
                cel(c, RING, Materials.WIND, rgb, light, fade * .88f);
                glow(c, RING, core, .75f * fade);
            }
            case "cyclone_lane" -> { // a tunnel of turning air that opens out down the lane
                int rings = low ? 5 : 8;
                for (int i = 0; i < rings; i++) {
                    double t = i / (double) rings, r = .35 + .95 * t;
                    f.at(Math.sin(age * .3 + i) * .25, 0, .5 + t * reach, A);
                    f.dir(Math.sin(age * .4 + i * .8) * .25, Math.cos(age * .4 + i * .8) * .25, 1, D);
                    POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(age * .35 + i).scale(r, r, 1);
                    ElementFeel.stream(c, ElementFeel.Feel.WIND, POSE, ElementFeel.Flow.LOOP, 0, 1, .24 * fade, .24 * fade, rgb, i % 2 == 0, age, i, low);
                }
            }
            case "chain_bolt" -> {
                int segs = low ? 5 : 8;
                double px = 0, py = 0, pz = .4;
                for (int i = 1; i <= segs; i++) {
                    double t = i / (double) segs;
                    double nx = (MoveShapes.hash((long) age + i * 7, 3) - .5) * 1.4;
                    double ny = (MoveShapes.hash((long) age + i * 11, 5) - .5) * .9;
                    double nz = .4 + t * reach;
                    f.at(px, py, pz, A);
                    f.at(nx, ny, nz, B);
                    Trails.layeredBeam(A[0], A[1], A[2], B[0], B[1], B[2], .09, 0xFFFFFF, rgb, true, (long) age + i, 3, c.glow());
                    px = nx; py = ny; pz = nz;
                }
            }
            case "electric_dash" -> {
                f.at(0, 0, .3, A);
                f.at(0, 0, reach, B);
                Trails.layeredBeam(A[0], A[1], A[2], B[0], B[1], B[2], .22 * fade, 0xFFFFFF, rgb, true, (long) age, 5, c.glow());
                glowRing(c, f, 0, 0, front, .75, age * .4, 0xBCA0FF, .85f * fade);
            }
            case "holy_beams" -> {
                int n = low ? 3 : 6;
                for (int i = 0; i < n; i++) {
                    double a = TAU * i / n;
                    double r = rad * .6;
                    f.at(Math.cos(a) * r, 4.5, Math.sin(a) * r + reach * .35, A);
                    f.at(Math.cos(a) * r, -.5, Math.sin(a) * r + reach * .35, B);
                    Trails.layeredBeam(A[0], A[1], A[2], B[0], B[1], B[2], .22 * fade, 0xFFFFFF, rgb, false, i, 2, c.glow());
                }
            }
            case "holy_dome" -> {
                double r = rad * (.45 + .85 * u);
                f.at(0, .2, 0, A);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(r);
                glow(c, ORB, core, .4f * fade);
                glowRing(c, f, 0, .1, 0, r * 1.1, age * .1, rgb, .9f * fade);
            }
            case "comet_aura" -> {
                for (int i = 0; i < 3; i++) {
                    glowRing(c, f, 0, .6, 0, .85 + .15 * i, age * (.2 + .06 * i), i == 0 ? 0xFFFFFF : rgb, .75f * fade);
                }
                f.at(0, .7, -.4, A);
                POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.4, .4, 1.35);
                glow(c, LANCE, rgb, .65f * fade);
            }
            case "seven_stars" -> {
                for (int i = 0; i < 7; i++) {
                    double a = TAU * i / 7 + age * .05;
                    f.at(Math.cos(a) * rad * .7, 3.8 - u * 3.4, reach * .45 + Math.sin(a) * rad * .7, A);
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .2 + i).scale(.36);
                    glow(c, STAR, i % 2 == 0 ? 0xFFFFFF : rgb, .92f * fade);
                }
            }
            case "rune_wings" -> {
                for (int s = -1; s <= 1; s += 2) {
                    f.at(s * .75, .55, -.25, A);
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(s * (.4 + .2 * Math.sin(age * .25)))
                            .scale(1.1, .68, .18);
                    cel(c, ARC, Materials.RUNE, rgb, light, fade * .92f);
                    glow(c, ARC, 0xC68BFF, .55f * fade);
                }
            }
            case "fear_slash" -> {
                f.at(0, .1, front, A);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .15).scale(.95);
                cel(c, STAR5, Materials.RUNE, rgb, light, fade);
                glow(c, RING, 0xE07CFF, .75f * fade);
            }
            case "devil_ice_fist" -> {
                f.at(0, .05, front, A);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.85, .85, 1.35);
                cel(c, OCT, Materials.ICE_GLASS, 0x16243E, light, fade);
                POSE.scale(1.02, 1.02, 1.5);
                glow(c, OCT, rgb, .58f * fade);
                for (int i = 0; i < (low ? 3 : 6); i++) {
                    double a = TAU * i / 6;
                    f.at(Math.cos(a) * .65, Math.sin(a) * .65, front + .4, B);
                    f.dir(Math.cos(a), Math.sin(a), .6, D);
                    POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(.12, .12, .55);
                    cel(c, CRYSTAL, Materials.ICE, 0xCFF6FF, light, fade);
                }
            }
            case "kick_flurry" -> {
                int kicks = low ? 3 : 6;
                for (int i = 0; i < kicks; i++) {
                    f.at((i % 2 == 0 ? -1 : 1) * .42, -.2 + (i % 3) * .25, Math.max(.6, front - i * .35), A);
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(i * .7 + age * .3).scale(.75, .22, .45);
                    cel(c, ARC, Materials.HIGH_SPEED, i % 2 == 0 ? core : rgb, light, fade);
                }
            }
            case "afterimage" -> {
                for (int i = 1; i <= 3; i++) {
                    f.at((i - 2) * .45, .35, -i * .38, A);
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.26, .85, .18);
                    glow(c, SLAB, i % 2 == 0 ? core : rgb, (.52f - i * .1f) * fade);
                }
            }
            case "twin_portal", "drop_portal" -> {
                boolean drop = "drop_portal".equals(spec.kind);
                if (drop) {
                    glowRing(c, f, 0, 2.8, reach * .45, 1.35, age * .15, rgb, .9f * fade);
                    glowRing(c, f, 0, 2.8 - 2.6 * u, reach * .45, .65 + .95 * u, -age * .2, core, .82f * fade);
                } else {
                    glowRing(c, f, 0, .4, .2, 1.05, age * .2, rgb, .85f * fade);
                    glowRing(c, f, 0, .4, 2.4, 1.05, -age * .2, core, .85f * fade);
                }
            }
            case "shadow_crescent" -> {
                f.at(0, 0, front, A);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(-.5 + age * .12).scale(1.45, .65, .75);
                cel(c, ARC, Materials.DEMON, 0x160A24, light, fade);
                glow(c, ARC, rgb, .75f * fade);
            }
            case "shadow_feathers" -> {
                int n = low ? 4 : 8;
                for (int i = 0; i < n; i++) {
                    double a = TAU * i / n + age * .25;
                    f.at(Math.cos(a) * .95, Math.sin(a) * .55, Math.max(.5, front - (i % 3) * .4), A);
                    POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).roll(a).scale(.14, .06, .75);
                    cel(c, BLADE, Materials.DEMON, i % 2 == 0 ? 0x1B0D2E : rgb, light, fade);
                }
            }
            case "spark_cone" -> {
                int n = low ? 4 : 7;
                for (int i = 0; i < n; i++) {
                    double ang = (i - (n - 1) * .5) * .22;
                    f.at(Math.sin(ang) * front * .4, 0, Math.cos(ang) * front * .6, A);
                    POSE.origin(A[0], A[1], A[2]).aim(Math.sin(ang), 0, Math.cos(ang)).scale(.2, .2, 1.05);
                    glow(c, LANCE, i % 2 == 0 ? 0xFFF7D6 : rgb, .95f * fade);
                    f.at(0, 0, .2, B);
                    Trails.layeredBeam(B[0], B[1], B[2], A[0], A[1], A[2], .14 * fade, 0xFFF7D6, rgb, false, 0, 1, c.glow());
                }
            }
            case "needle_round" -> {
                f.at(0, 0, front, A);
                POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.18, .18, 1.5);
                cel(c, LANCE, Materials.GUN, rgb, light, fade);
                f.at(0, 0, Math.max(.2, front - 2.4), B);
                Trails.layeredBeam(B[0], B[1], B[2], A[0], A[1], A[2], .22 * fade, 0xFFF7D6, 0xD8B5FF, false, 0, 1, c.glow());
                glowRing(c, f, 0, 0, Math.max(.6, front - .8), .45, age * .4, 0xD8B5FF, .88f * fade);
            }
            case "soul_tether" -> {
                f.at(0, 0, .4, A);
                f.at(0, 0, reach, B);
                Trails.layeredBeam(A[0], A[1], A[2], B[0], B[1], B[2], .14 * fade, 0xD4FFE9, rgb, false, 0, 2, c.glow());
                glowRing(c, f, 0, 0, reach, .72, age * .25, rgb, .9f * fade);
            }
            case "totem_v" -> {
                for (int i = -2; i <= 2; i++) {
                    f.at(i * .55, Math.sin(age * .2 + i) * .12, Math.max(.5, front - Math.abs(i) * .55), A);
                    POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.22, .32, .52);
                    cel(c, PRISM, Materials.SEITH, i == 0 ? core : rgb, light, fade);
                }
            }
            case "pentagram_swords" -> {
                glowRing(c, f, 0, .35, 1.1, 1.25, age * .12, rgb, .78f * fade);
                for (int i = 0; i < 5; i++) {
                    double a = TAU * i / 5 + age * .12;
                    f.at(Math.cos(a) * 1.1, .35 + Math.sin(a) * 1.1, 1.1 + u * 2.5, A);
                    POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).roll(a).scale(.14, .06, 1.15);
                    cel(c, BLADE, Materials.STEEL, i % 2 == 0 ? 0xFFFFFF : rgb, light, fade);
                }
            }
            case "circle_swords" -> {
                int n = low ? 5 : 8;
                for (int i = 0; i < n; i++) {
                    double a = TAU * i / n + age * .22;
                    f.at(Math.cos(a) * 1.15, .15 + Math.sin(a) * .45, front * .4 + Math.sin(a) * .55, A);
                    POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).roll(a).scale(.13, .06, .95);
                    cel(c, BLADE, Materials.STEEL, 0xFFFFFF, light, fade);
                }
            }
            default -> {
                f.at(0, 0, front, A);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.65);
                cel(c, ORB, spec.material, rgb, light, fade);
            }
        }
    }

    private static void glowRing(FxCanvas c, Frame f, double x, double y, double z, double scale, double roll,
                                 int rgb, float alpha) {
        f.at(x, y, z, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).roll(roll).scale(scale);
        glow(c, RING, rgb, alpha);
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
