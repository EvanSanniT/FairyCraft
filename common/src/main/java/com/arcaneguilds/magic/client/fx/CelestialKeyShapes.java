package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

import java.util.Map;

/**
 * Step 4.17: dedicated cel-shaded spirit silhouettes for all 68 Celestial Spirit key moves so none
 * borrow another school's visual via {@code ItemLooks.BASE}. Every spirit renders a distinct
 * low-poly motif (weapon, creature silhouette, or constellation relic) paired with a glowing
 * celestial key seal. Original procedural geometry only.
 */
public final class CelestialKeyShapes {
    private CelestialKeyShapes() {}

    private static final double TAU = Math.PI * 2;
    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], D = new double[3];

    private static final FxMesh ORB = Primitives.sphere(1, 1);
    private static final FxMesh PRISM = Primitives.prism(6, 1);
    private static final FxMesh OCT = Primitives.prism(8, 1);
    private static final FxMesh TRI = Primitives.prism(3, 1);
    private static final FxMesh RING = Primitives.ring(1, .075, 22, 4);
    private static final FxMesh SLAB = Primitives.slab(1, 1, 1);
    private static final FxMesh LANCE = Primitives.lance(1, .34, 6, .2);
    private static final FxMesh BLADE = Primitives.blade(1, .28, .08);
    private static final FxMesh CRYSTAL = Primitives.crystal(1, .34, 6);
    private static final FxMesh STAR = Primitives.star(4, .34);
    private static final FxMesh STAR6 = Primitives.star(6, .42);
    private static final FxMesh ARC = Primitives.crescent(.72, 1.18, .3, .16, 10);
    private static final FxMesh HORNS = Primitives.slab(.12, .12, 1);

    private static final int GOLD = 0xF4D03F, STAR_WHITE = 0xFFFBE6, NIGHT = 0x1F3A93;

    /** Compact definition of a single Celestial key move's spirit visual. */
    public record KeySpec(String id, String spirit, String mode, Material material, int defaultTint) {}

    public static final Map<String, KeySpec> SPECS = Map.ofEntries(
            // Zodiac keys
            e("aquarius_tidal_wave", "aquarius", "wave", Materials.WATER, 0x4AA8F0),
            e("aquarius_water_spiral", "aquarius", "spiral", Materials.WATER, 0x7AC8F8),
            e("gemini_twin_strike", "gemini", "strike", Materials.CELESTIAL, 0xB8E0F8),
            e("gemini_copy", "gemini", "guard", Materials.CELESTIAL, 0xD8F0FF),
            e("capricorn_goat_kick", "capricorn", "strike", Materials.EARTH, 0xE0D0A8),
            e("capricorn_guard", "capricorn", "guard", Materials.EARTH, 0xC8B888),
            e("taurus_axe_smash", "taurus", "burst", Materials.EARTH, 0xC08A3A),
            e("taurus_rampage", "taurus", "strike", Materials.EARTH, 0xB07A30),
            e("cancer_scissor_cut", "cancer", "strike", Materials.STEEL, 0xE8705A),
            e("cancer_hair_spin", "cancer", "burst", Materials.STEEL, 0xF08A70),
            e("virgo_dig", "virgo", "burst", Materials.EARTH, 0xB89A70),
            e("virgo_chain_bind", "virgo", "bind", Materials.STEEL, 0xC8C8D8),
            e("libra_gravity_change", "libra", "burst", Materials.GRAVITY, 0xA88AD8),
            e("libra_balance", "libra", "guard", Materials.GRAVITY, 0xC8B0F0),
            e("scorpio_sand_buster", "scorpio", "lane", Materials.EARTH, 0xE0C080),
            e("scorpio_tail_sting", "scorpio", "bolt", Materials.EARTH, 0x8AC84A),
            e("sagittarius_arrow_barrage", "sagittarius", "rain", Materials.CELESTIAL, 0xD8A860),
            e("sagittarius_bullseye", "sagittarius", "bolt", Materials.CELESTIAL, 0xE8C080),
            e("pisces_twin_fish", "pisces", "volley", Materials.WATER, 0x5AB0D0),
            e("pisces_whirlpool", "pisces", "burst", Materials.WATER, 0x3A90C0),
            e("ophiuchus_snake_strike", "ophiuchus", "strike", Materials.DEMON, 0x7A9A5A),
            e("ophiuchus_coil", "ophiuchus", "bind", Materials.DEMON, 0x8AAA6A),
            // Silver & other constellation keys
            e("plue_cheer", "plue", "guard", Materials.ICE, 0xF8F0E8),
            e("plue_shiver", "plue", "burst", Materials.ICE, 0xE8F0FF),
            e("lyra_song", "lyra", "guard", Materials.CELESTIAL, 0xF8C8E0),
            e("lyra_lullaby", "lyra", "burst", Materials.CELESTIAL, 0xE8B0D0),
            e("horologium_shelter", "horologium", "guard", Materials.EARTH, 0xD8C8A0),
            e("horologium_chime", "horologium", "burst", Materials.CELESTIAL, 0xE8D8A8),
            e("crux_search", "crux", "burst", Materials.CELESTIAL, 0xF0F0C8),
            e("crux_southern_cross", "crux", "lane", Materials.CELESTIAL, 0xF8F8D8),
            e("pyxis_compass", "pyxis", "bolt", Materials.CELESTIAL, 0xC8E0C8),
            e("pyxis_needle", "pyxis", "lane", Materials.STEEL, 0xD8F0D8),
            e("caelum_beam", "caelum", "lane", Materials.STEEL, 0xC8D8F0),
            e("caelum_blade", "caelum", "strike", Materials.STEEL, 0xB8C8E8),
            e("corvus_feather_storm", "corvus", "volley", Materials.DEMON, 0x4A4060),
            e("corvus_dark_wing", "corvus", "guard", Materials.DEMON, 0x5A5070),
            e("lepus_swift_hop", "lepus", "strike", Materials.WIND, 0xE8D8C8),
            e("delphinus_wave_leap", "delphinus", "burst", Materials.WATER, 0x6AB0F0),
            e("columba_gentle_ward", "columba", "guard", Materials.CELESTIAL, 0xF0F4FF),
            e("grus_wing_slice", "grus", "lane", Materials.WIND, 0xC8E8E0),
            e("lacerta_quick_dart", "lacerta", "bolt", Materials.WIND, 0x90C878),
            e("tucana_beak_strike", "tucana", "strike", Materials.CELESTIAL, 0xF0A848),
            e("sculptor_stone_guard", "sculptor", "wall", Materials.EARTH, 0xB8B8C0),
            e("fornax_hearth_spark", "fornax", "bolt", Materials.PURPLE_FLAME, 0xFF8840),
            e("sagitta_star_arrow", "sagitta", "lane", Materials.CELESTIAL, 0xF0E8A0),
            e("triangulum_prism_beam", "triangulum", "lane", Materials.CELESTIAL, 0xD8E8FF),
            e("apus_breeze_spin", "apus", "burst", Materials.WIND, 0x98E8C8),
            e("norma_true_line", "norma", "lane", Materials.STEEL, 0xD0D8F0),
            e("cygnus_swan_wing", "cygnus", "volley", Materials.WIND, 0xE8F0FF),
            e("cygnus_feather_shield", "cygnus", "guard", Materials.CELESTIAL, 0xF4F8FF),
            e("draco_star_breath", "draco", "lane", Materials.CELESTIAL, 0xFF9858),
            e("draco_scale_guard", "draco", "guard", Materials.EARTH, 0xE0B070),
            e("pegasus_sky_gallop", "pegasus", "strike", Materials.WIND, 0xE0F0FF),
            e("pegasus_gust_hoof", "pegasus", "burst", Materials.WIND, 0xC8E4F8),
            e("orion_belt_volley", "orion", "volley", Materials.CELESTIAL, 0xF8E8A0),
            e("orion_hunters_spear", "orion", "lane", Materials.CELESTIAL, 0xE8D890),
            e("perseus_mirror_shield", "perseus", "guard", Materials.STEEL, 0xE0E8F8),
            e("perseus_hero_slash", "perseus", "strike", Materials.STEEL, 0xD0DCF0),
            e("cassiopeia_starlight_rain", "cassiopeia", "rain", Materials.CELESTIAL, 0xE8D0FF),
            e("cassiopeia_crown_aura", "cassiopeia", "guard", Materials.CELESTIAL, 0xF0D8FF),
            e("andromeda_star_chains", "andromeda", "bind", Materials.CELESTIAL, 0xD8B8F0),
            e("andromeda_nebula_ward", "andromeda", "guard", Materials.CELESTIAL, 0xC8A8E8),
            e("phoenix_ember_wing", "phoenix", "volley", Materials.PURPLE_FLAME, 0xFF8040),
            e("phoenix_ash_mend", "phoenix", "guard", Materials.PURPLE_FLAME, 0xFFB070),
            e("ursa_minor_north_star", "ursa_minor", "bolt", Materials.ICE, 0xD8E8FF),
            e("ursa_minor_cub_charge", "ursa_minor", "strike", Materials.ICE, 0xC0D8F0),
            e("hydra_fang_snap", "hydra", "strike", Materials.DEMON, 0x78B858),
            e("hydra_venom_spray", "hydra", "volley", Materials.DEMON, 0x88C868)
    );

    private static Map.Entry<String, KeySpec> e(String name, String spirit, String mode, Material mat, int tint) {
        String id = "arcaneguilds:" + name;
        return Map.entry(id, new KeySpec(id, spirit, mode, mat, tint));
    }

    public static void draw(FxCanvas c, Frame f, KeySpec spec, boolean tell, double len, double size,
                            double age, double duration, int tint, boolean low) {
        int rgb = tint == 0 ? spec.defaultTint : tint;
        int core = Materials.lighten(rgb, .55f);
        double u = Math.clamp(age / Math.max(1, duration), 0, 1);
        float fade = tell ? (float) (.45 + .55 * u) : (float) Math.clamp(1.3 - u * 1.15, 0, 1);
        if (fade <= .02f) return;

        // Every Celestial key summons a subtle spinning golden gate seal behind/under the hero spirit silhouette.
        drawKeySeal(c, f, spec.mode.equals("guard") || spec.mode.equals("burst") || spec.mode.equals("wall"),
                age, rgb, fade);

        if (tell) {
            drawSpiritIcon(c, f, spec.spirit, spec.material, rgb, core, .25, .95 + .45 * u, .55, age, fade, low);
            return;
        }

        double reach = Math.max(1.8, len);
        double front = Math.max(.8, reach * Math.min(1, u * 1.35));
        double rad = Math.max(1.4, size);

        // Big, unmistakable spirit silhouette centered in the focal plane so every key reads as its spirit.
        double iconZ = switch (spec.mode) {
            case "guard", "wall", "burst" -> .18;
            default -> Math.min(reach * .48, Math.max(1.15, front * .52));
        };
        double iconY = switch (spec.mode) {
            case "guard" -> 1.05;
            case "wall" -> 1.25;
            case "burst" -> 1.25;
            default -> .55;
        };
        double iconScale = "guard".equals(spec.mode) ? 1.15 : 1.55;
        drawSpiritIcon(c, f, spec.spirit, spec.material, rgb, core, iconY, iconScale, iconZ, age, fade, low);

        // Execute the move's distinct spatial effect in the spirit's palette and silhouette.
        switch (spec.mode) {
            case "wave" -> drawWave(c, f, spec.material, rgb, core, front, rad, age, fade, low);
            case "spiral" -> drawSpiral(c, f, spec.material, rgb, core, reach, age, fade, low);
            case "lane" -> drawLane(c, f, spec, rgb, core, reach, age, fade, low);
            case "bolt" -> drawBolt(c, f, spec, rgb, core, front, age, fade, low);
            case "volley" -> drawVolley(c, f, spec, rgb, core, front, age, fade, low);
            case "rain" -> drawRain(c, f, spec, rgb, core, reach, rad, age, fade, low);
            case "burst" -> drawBurst(c, f, spec, rgb, core, rad, age, fade, low);
            case "bind" -> drawBind(c, f, spec, rgb, core, front, age, fade, low);
            case "guard" -> drawGuard(c, f, spec, rgb, core, age, fade, low);
            case "wall" -> drawWall(c, f, spec, rgb, core, Math.max(1.6, size), age, fade);
            default -> drawStrike(c, f, spec, rgb, core, front, age, fade, low);
        }
    }

    /**
     * Step 4.8: a Celestial companion standing beside its mage: its emblem at chest height over its gate seal,
     * fading in as it arrives and flickering when it is hurt. {@code spirit} is the key's spirit (leo, plue, ...).
     */
    public static void companion(FxCanvas c, Frame f, String spirit, int rgb, double age, float fade, boolean hurt) {
        int core = Materials.lighten(rgb, .55f);
        float a = hurt ? fade * (float) (.55 + .45 * Math.abs(Math.sin(age * .9))) : fade;
        drawKeySeal(c, f, true, age, rgb, a * .8f);
        // A Starlight spirit's own body stands here (CompanionFx), so its gate is only the seal.
        if (StarlightFx.id(spirit) < 0)
            drawSpiritIcon(c, f, spirit, Materials.CELESTIAL, rgb, core, 1.05, 1.35, 0, age, a, false);
    }

    private static void drawKeySeal(FxCanvas c, Frame f, boolean ground, double age, int rgb, float fade) {
        if (ground) {
            f.at(0, .05, 0, A);
            f.dir(0, 1, 0, D);
        } else {
            f.at(0, .15, .15, A);
            f.dir(f.f[0], f.f[1], f.f[2], D);
        }
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(age * .06).scale(ground ? .95 : .58);
        MeshFx.glow(RING, POSE, Materials.argb(.52f * fade, GOLD), c.glow());
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(-age * .08).scale(ground ? .72 : .42);
        MeshFx.glow(RING, POSE, Materials.argb(.38f * fade, rgb), c.glow());
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(age * .04).scale(ground ? .56 : .32, ground ? .56 : .32, .02);
        MeshFx.glow(STAR6, POSE, Materials.argb(.18f * fade, STAR_WHITE), c.glow());
    }

    /** Unique cel-shaded spirit emblem/silhouette per Celestial Spirit (40 distinct forms). */
    private static void drawSpiritIcon(FxCanvas c, Frame f, String spirit, Material mat, int rgb, int core,
                                       double oy, double sc, double oz, double age, float fade, boolean low) {
        double bob = .08 * Math.sin(age * .22);
        f.at(0, oy + bob, oz, A);
        int light = c.light();
        switch (spirit) {
            case "aquarius" -> {
                // Golden water urn pouring a glowing ribbon arc.
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(.35).scale(.28 * sc, .38 * sc, .28 * sc);
                cel(c, PRISM, Materials.CELESTIAL, GOLD, light, fade);
                POSE.origin(A[0], A[1] + .3 * sc, A[2]).axes(f.r, f.u, f.f).scale(.18 * sc, .12 * sc, .18 * sc);
                cel(c, RING, Materials.CELESTIAL, STAR_WHITE, light, fade);
                f.at(0, oy + bob - .2, oz + .25, B);
                POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).scale(.36 * sc, .14 * sc, .5 * sc);
                glow(c, ARC, rgb, .75f * fade);
            }
            case "taurus" -> {
                // Muscular black-and-white spotted bull head, snout ring, curved horns, and heavy battle axe.
                POSE.origin(A[0], A[1] - .16 * sc, A[2]).axes(f.r, f.u, f.f).scale(.52 * sc, .44 * sc, .28 * sc);
                cel(c, SLAB, Materials.BEAST, 0x26262E, light, fade);
                POSE.origin(A[0], A[1] + .16 * sc, A[2] + .06 * sc).axes(f.r, f.u, f.f).scale(.36 * sc, .32 * sc, .34 * sc);
                cel(c, OCT, Materials.BONE, 0xF2EFEA, light, fade);
                POSE.origin(A[0], A[1] + .06 * sc, A[2] + .28 * sc).axes(f.r, f.u, f.f).scale(.2 * sc, .14 * sc, .16 * sc);
                cel(c, OCT, Materials.BEAST, 0x3A3030, light, fade);
                // Nose ring.
                POSE.origin(A[0], A[1] + .0 * sc, A[2] + .36 * sc).axes(f.r, f.u, f.f).scale(.1 * sc);
                cel(c, RING, Materials.CELESTIAL, GOLD, light, fade);
                for (int s = -1; s <= 1; s += 2) {
                    f.at(s * .32 * sc, oy + bob + .34 * sc, oz, B);
                    f.dir(s * .82, .62, .12, D);
                    POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(.09 * sc, .09 * sc, .56 * sc);
                    cel(c, CRYSTAL, Materials.BONE, STAR_WHITE, light, fade);
                    f.at(s * .48 * sc, oy + bob - .08 * sc, oz + .14 * sc, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).roll(s * .5).scale(.48 * sc, .38 * sc, .12 * sc);
                    cel(c, ARC, Materials.STEEL, 0xDCE3EE, light, fade);
                }
            }
            case "cancer" -> {
                // Big articulated coral-red crab carapace crest + huge snapping pincer claws with white inner blades.
                double snap = .14 + .16 * Math.sin(age * .45);
                // Crab carapace shield & stalked eyes.
                POSE.origin(A[0], A[1] - .05 * sc, A[2] - .12 * sc).axes(f.r, f.u, f.f).scale(.42 * sc, .3 * sc, .24 * sc);
                cel(c, OCT, Materials.STEEL, 0xDC5545, light, fade);
                for (int s = -1; s <= 1; s += 2) {
                    f.at(s * .16 * sc, oy + bob + .2 * sc, oz - .02 * sc, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).scale(.06 * sc, .16 * sc, .06 * sc);
                    cel(c, SLAB, Materials.STEEL, 0xC84232, light, fade);
                    POSE.origin(B[0], B[1] + .1 * sc, B[2] + .03 * sc).scale(.065 * sc);
                    cel(c, ORB, Materials.CELESTIAL, 0x1A1822, light, fade);
                    // Giant outer coral-red pincer claw (upper curved shell + lower jaw + crisp white shear edge).
                    f.at(s * .52 * sc, oy + bob + .02 * sc, oz + .1 * sc, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).roll(s * (.38 + snap))
                            .scale(.62 * sc, .44 * sc, .22 * sc);
                    cel(c, ARC, Materials.STEEL, 0xE65C4A, light, fade);
                    POSE.origin(B[0], B[1] - .08 * sc, B[2] + .06 * sc).axes(f.r, f.u, f.f).roll(s * (-.22 - snap))
                            .scale(.54 * sc, .28 * sc, .18 * sc);
                    cel(c, ARC, Materials.STEEL, 0xF5F6FA, light, fade);
                    // Thick forearm shell cuff joining claw to carapace.
                    POSE.origin(B[0] - s * .24 * sc, B[1] - .1 * sc, B[2] - .12 * sc).axes(f.r, f.u, f.f)
                            .scale(.24 * sc, .18 * sc, .2 * sc);
                    cel(c, OCT, Materials.STEEL, 0xB83C2E, light, fade);
                }
            }
            case "virgo" -> {
                // Twin orbiting golden chain rings + vertical drill cone.
                for (int k = 0; k < 2; k++) {
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .12 + k * 1.1)
                            .scale((.45 + k * .16) * sc, (.25 + k * .1) * sc, .45 * sc);
                    glow(c, RING, k == 0 ? GOLD : core, .8f * fade);
                }
                f.dir(0, -1, 0, D);
                POSE.origin(A[0], A[1] - .2 * sc, A[2]).aim(D[0], D[1], D[2]).roll(age * .4).scale(.22 * sc, .22 * sc, .65 * sc);
                cel(c, CRYSTAL, mat, rgb, light, fade);
            }
            case "libra" -> {
                // Floating brass balance beam with twin hanging pans.
                double tilt = .22 * Math.sin(age * .18);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(tilt).scale(1.1 * sc, .08 * sc, .08 * sc);
                cel(c, SLAB, Materials.CELESTIAL, GOLD, light, fade);
                for (int s = -1; s <= 1; s += 2) {
                    double py = oy + bob - .28 * sc + s * Math.sin(tilt) * .45 * sc;
                    f.at(s * .52 * sc, py, oz, B);
                    POSE.origin(B[0], B[1], B[2]).aim(0, 1, 0).scale(.26 * sc, .26 * sc, .06 * sc);
                    cel(c, OCT, mat, core, light, fade);
                    glow(c, RING, GOLD, .75f * fade);
                }
            }
            case "scorpio" -> {
                // Arching segmented scorpion tail ending in a glowing stinger.
                int segs = low ? 4 : 6;
                for (int i = 0; i < segs; i++) {
                    double t = i / (double) (segs - 1);
                    double ang = t * 2.1 - .4;
                    f.at(0, oy + bob - .3 * sc + Math.sin(ang) * .68 * sc, oz - Math.cos(ang) * .42 * sc, B);
                    double sz = (.18 - .06 * t) * sc;
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).scale(sz, sz, sz * 1.3);
                    cel(c, OCT, mat, i == segs - 1 ? 0x8AC84A : rgb, light, fade);
                }
            }
            case "sagittarius" -> {
                // Curved golden archer's bow + nocked star arrow pointing forward.
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(Math.PI / 2).scale(.68 * sc, .52 * sc, .16 * sc);
                cel(c, ARC, Materials.CELESTIAL, GOLD, light, fade);
                POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.09 * sc, .09 * sc, 1.05 * sc);
                cel(c, LANCE, Materials.CELESTIAL, STAR_WHITE, light, fade);
                glow(c, STAR, core, .85f * fade);
            }
            case "capricorn" -> {
                // Recognizable horned goat butler silhouette: dark charcoal suit torso, white shirt V + gold tie,
                // sculpted goat head + muzzle + sunglasses visor, and sweeping curved ribbed horns.
                // Suit torso & shoulders.
                POSE.origin(A[0], A[1] - .28 * sc, A[2]).axes(f.r, f.u, f.f).scale(.48 * sc, .54 * sc, .24 * sc);
                cel(c, SLAB, Materials.EARTH, 0x262630, light, fade);
                // Crisp white dress shirt front & dark tie.
                POSE.origin(A[0], A[1] - .18 * sc, A[2] + .13 * sc).axes(f.r, f.u, f.f).scale(.16 * sc, .32 * sc, .04 * sc);
                cel(c, SLAB, Materials.BONE, 0xF4F6FA, light, fade);
                POSE.origin(A[0], A[1] - .22 * sc, A[2] + .155 * sc).axes(f.r, f.u, f.f).scale(.05 * sc, .26 * sc, .03 * sc);
                cel(c, SLAB, Materials.CELESTIAL, GOLD, light, fade);
                // Broad dark suit lapels / shoulders.
                for (int s = -1; s <= 1; s += 2) {
                    f.at(s * .28 * sc, oy + bob - .05 * sc, oz + .05 * sc, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).roll(s * -.22).scale(.18 * sc, .18 * sc, .26 * sc);
                    cel(c, SLAB, Materials.EARTH, 0x343440, light, fade);
                }
                // Goat head & forward-jutting muzzle.
                POSE.origin(A[0], A[1] + .24 * sc, A[2] + .02 * sc).axes(f.r, f.u, f.f).scale(.26 * sc, .26 * sc, .28 * sc);
                cel(c, OCT, Materials.BONE, 0x4A3F36, light, fade);
                POSE.origin(A[0], A[1] + .16 * sc, A[2] + .22 * sc).axes(f.r, f.u, f.f).scale(.16 * sc, .14 * sc, .24 * sc);
                cel(c, OCT, Materials.BONE, 0x5E5044, light, fade);
                // Dark butler sunglasses bar + tiny golden glint.
                POSE.origin(A[0], A[1] + .28 * sc, A[2] + .24 * sc).axes(f.r, f.u, f.f).scale(.26 * sc, .075 * sc, .06 * sc);
                cel(c, SLAB, Materials.STEEL, 0x111118, light, fade);
                // Tall swept curved goat horns arching back & outward above the head.
                for (int s = -1; s <= 1; s += 2) {
                    f.at(s * .24 * sc, oy + bob + .46 * sc, oz - .06 * sc, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).roll(s * .68).scale(.48 * sc, .38 * sc, .14 * sc);
                    cel(c, ARC, Materials.BONE, 0xD8C6A2, light, fade);
                }
            }
            case "gemini" -> {
                // Twin mirrored diamond orbs orbiting one another.
                for (int s = -1; s <= 1; s += 2) {
                    double ang = age * .18 + (s < 0 ? 0 : Math.PI);
                    f.at(Math.cos(ang) * .44 * sc, oy + bob + Math.sin(ang) * .12 * sc, oz + Math.sin(ang) * .25 * sc, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).scale(.22 * sc);
                    cel(c, ORB, mat, s < 0 ? rgb : core, light, fade);
                    glow(c, RING, STAR_WHITE, .7f * fade);
                }
            }
            case "pisces" -> {
                // Twin yin-yang fish crescents chasing in a circle.
                for (int s = -1; s <= 1; s += 2) {
                    double a = age * .2 + (s < 0 ? 0 : Math.PI);
                    f.at(Math.cos(a) * .34 * sc, oy + bob + Math.sin(a) * .34 * sc, oz, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).roll(a + Math.PI / 2).scale(.42 * sc, .28 * sc, .14 * sc);
                    cel(c, ARC, Materials.WATER, s < 0 ? 0x3A90C0 : 0xD8F4FF, light, fade);
                }
            }
            case "ophiuchus", "hydra" -> {
                // Coiled multi-ring serpent body with flaring hood/fangs.
                int heads = "hydra".equals(spirit) ? 3 : 1;
                POSE.origin(A[0], A[1] - .15 * sc, A[2]).axes(f.r, f.u, f.f).roll(age * .1).scale(.45 * sc);
                cel(c, RING, mat, rgb, light, fade);
                for (int h = 0; h < heads; h++) {
                    double hx = (h - (heads - 1) * .5) * .36 * sc;
                    f.at(hx, oy + bob + .18 * sc, oz + .14 * sc, B);
                    POSE.origin(B[0], B[1], B[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.16 * sc, .14 * sc, .44 * sc);
                    cel(c, LANCE, mat, h % 2 == 0 ? rgb : core, light, fade);
                }
            }
            case "plue" -> {
                // Faceted white snowman-dog silhouette with carrot nose cone and happy halo.
                POSE.origin(A[0], A[1] - .18 * sc, A[2]).axes(f.r, f.u, f.f).scale(.22 * sc, .26 * sc, .22 * sc);
                cel(c, ORB, Materials.ICE, 0xF8F8FF, light, fade);
                POSE.origin(A[0], A[1] + .2 * sc, A[2]).axes(f.r, f.u, f.f).scale(.19 * sc);
                cel(c, ORB, Materials.ICE, 0xFFFFFF, light, fade);
                f.at(0, oy + bob + .2 * sc, oz + .22 * sc, B);
                POSE.origin(B[0], B[1], B[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.06 * sc, .06 * sc, .22 * sc);
                cel(c, LANCE, Materials.EARTH, 0xFFA848, light, fade);
            }
            case "lyra" -> {
                // Golden winged harp with glowing vertical strings.
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.48 * sc, .58 * sc, .12 * sc);
                cel(c, RING, Materials.CELESTIAL, GOLD, light, fade);
                for (int i = -1; i <= 1; i++) {
                    f.at(i * .12 * sc, oy + bob, oz, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).scale(.025 * sc, .42 * sc, .025 * sc);
                    glow(c, SLAB, core, .9f * fade);
                }
            }
            case "horologium" -> {
                // Grandfather clock silhouette with swinging pendulum.
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.48 * sc, .9 * sc, .32 * sc);
                cel(c, SLAB, Materials.EARTH, rgb, light, fade);
                POSE.origin(A[0], A[1] + .22 * sc, A[2] + .18 * sc).axes(f.r, f.u, f.f).scale(.2 * sc, .2 * sc, .05 * sc);
                cel(c, OCT, Materials.CELESTIAL, STAR_WHITE, light, fade);
                double swing = Math.sin(age * .28) * .45;
                POSE.origin(A[0] + Math.sin(swing) * .12 * sc, A[1] - .2 * sc, A[2] + .18 * sc)
                        .axes(f.r, f.u, f.f).roll(swing).scale(.04 * sc, .28 * sc, .04 * sc);
                glow(c, SLAB, GOLD, .9f * fade);
            }
            case "crux" -> {
                // Radiant four-pointed Southern Cross emblem.
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.14 * sc, .95 * sc, .1 * sc);
                cel(c, SLAB, Materials.CELESTIAL, core, light, fade);
                POSE.origin(A[0], A[1] + .15 * sc, A[2]).axes(f.r, f.u, f.f).scale(.68 * sc, .14 * sc, .1 * sc);
                cel(c, SLAB, Materials.CELESTIAL, GOLD, light, fade);
                glow(c, STAR, STAR_WHITE, .85f * fade);
            }
            case "pyxis" -> {
                // Floating brass compass rose with spinning red needle.
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.46 * sc, .46 * sc, .08 * sc);
                cel(c, RING, Materials.CELESTIAL, GOLD, light, fade);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .25).scale(.11 * sc, .62 * sc, .07 * sc);
                cel(c, BLADE, Materials.STEEL, 0xFF6060, light, fade);
            }
            case "caelum" -> {
                // Geometric winged celestial cannon / prism blade.
                POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.24 * sc, .24 * sc, .75 * sc);
                cel(c, TRI, Materials.STEEL, rgb, light, fade);
                for (int s = -1; s <= 1; s += 2) {
                    f.at(s * .38 * sc, oy + bob, oz, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).roll(s * .5).scale(.48 * sc, .14 * sc, .16 * sc);
                    cel(c, BLADE, Materials.STEEL, core, light, fade);
                }
            }
            case "cassiopeia" -> {
                // W-shaped floating royal golden crown.
                for (int i = -2; i <= 2; i++) {
                    double h = Math.abs(i) % 2 == 0 ? .36 : .18;
                    f.at(i * .16 * sc, oy + bob + h * sc * .4, oz, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).scale(.09 * sc, h * sc, .09 * sc);
                    cel(c, CRYSTAL, Materials.CELESTIAL, i == 0 ? core : GOLD, light, fade);
                }
                POSE.origin(A[0], A[1] - .05 * sc, A[2]).axes(f.r, f.u, f.f).scale(.44 * sc, .1 * sc, .26 * sc);
                cel(c, RING, Materials.CELESTIAL, GOLD, light, fade);
            }
            case "phoenix", "corvus", "cygnus", "columba", "grus", "apus", "pegasus" -> {
                // Distinct winged spirit silhouettes colored and posed by species.
                boolean dark = "corvus".equals(spirit);
                boolean fiery = "phoenix".equals(spirit);
                double flap = Math.sin(age * .35) * .28;
                double wingSpan = "pegasus".equals(spirit) ? .72 : "cygnus".equals(spirit) ? .82 : .68;
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.18 * sc, .22 * sc, .38 * sc);
                cel(c, LANCE, mat, fiery ? 0xFF7B24 : rgb, light, fade);
                for (int s = -1; s <= 1; s += 2) {
                    f.at(s * .42 * sc, oy + bob + .08 * sc, oz, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).roll(s * (.42 + flap))
                            .scale(wingSpan * sc, .34 * sc, .14 * sc);
                    cel(c, ARC, mat, dark ? 0x3D3252 : fiery ? 0xFFB848 : core, light, fade);
                    if (fiery) glow(c, ARC, 0xFFE480, .7f * fade);
                }
            }
            case "draco" -> {
                // Star dragon snout + twin golden swept horns.
                POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.28 * sc, .22 * sc, .65 * sc);
                cel(c, LANCE, mat, rgb, light, fade);
                for (int s = -1; s <= 1; s += 2) {
                    f.at(s * .24 * sc, oy + bob + .22 * sc, oz - .15, B);
                    f.dir(s * .55, .65, -.55, D);
                    POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(.07 * sc, .07 * sc, .45 * sc);
                    cel(c, CRYSTAL, Materials.CELESTIAL, GOLD, light, fade);
                }
            }
            case "triangulum" -> {
                // Spinning triangular star prism.
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .16).scale(.48 * sc, .48 * sc, .48 * sc);
                cel(c, TRI, Materials.CELESTIAL, core, light, fade);
                glow(c, TRI, rgb, .7f * fade);
            }
            case "norma" -> {
                // Glowing carpenter's L-square constellation tool.
                POSE.origin(A[0] - .2 * sc, A[1], A[2]).axes(f.r, f.u, f.f).scale(.1 * sc, .68 * sc, .08 * sc);
                cel(c, SLAB, Materials.CELESTIAL, GOLD, light, fade);
                POSE.origin(A[0] + .1 * sc, A[1] - .28 * sc, A[2]).axes(f.r, f.u, f.f).scale(.68 * sc, .1 * sc, .08 * sc);
                cel(c, SLAB, Materials.CELESTIAL, core, light, fade);
            }
            case "orion" -> {
                // Famous 3-star Orion's belt + hunter spear.
                for (int i = -1; i <= 1; i++) {
                    f.at(i * .24 * sc, oy + bob + i * .06 * sc, oz, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).roll(age * .1).scale(.2 * sc);
                    glow(c, STAR, i == 0 ? STAR_WHITE : GOLD, .95f * fade);
                }
                POSE.origin(A[0], A[1] - .05 * sc, A[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.09 * sc, .09 * sc, 1.1 * sc);
                cel(c, LANCE, Materials.CELESTIAL, core, light, fade);
            }
            case "perseus" -> {
                // Gleaming octagonal mirror shield + hero blade.
                POSE.origin(A[0] - .22 * sc, A[1], A[2]).axes(f.r, f.u, f.f).scale(.36 * sc, .44 * sc, .09 * sc);
                cel(c, OCT, Materials.STEEL, core, light, fade);
                POSE.origin(A[0] + .28 * sc, A[1], A[2]).axes(f.r, f.u, f.f).roll(-.4).scale(.16 * sc, .85 * sc, .08 * sc);
                cel(c, BLADE, Materials.STEEL, GOLD, light, fade);
            }
            case "andromeda" -> {
                // Interlocking lavender star chains surrounding a glowing nebula core.
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.22 * sc);
                glow(c, ORB, rgb, .85f * fade);
                for (int i = 0; i < 3; i++) {
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .12 + i * 1.05).scale(.52 * sc);
                    cel(c, RING, Materials.CELESTIAL, i % 2 == 0 ? GOLD : core, light, fade);
                }
            }
            case "ursa_minor" -> {
                // Little bear silhouette crowned by a blazing North Star.
                POSE.origin(A[0], A[1] - .08 * sc, A[2]).axes(f.r, f.u, f.f).scale(.32 * sc, .24 * sc, .28 * sc);
                cel(c, ORB, mat, rgb, light, fade);
                for (int s = -1; s <= 1; s += 2) {
                    f.at(s * .2 * sc, oy + bob + .14 * sc, oz, B);
                    POSE.origin(B[0], B[1], B[2]).scale(.09 * sc);
                    cel(c, ORB, mat, core, light, fade);
                }
                f.at(0, oy + bob + .45 * sc, oz, B);
                POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).roll(age * .15).scale(.32 * sc);
                glow(c, STAR, STAR_WHITE, .95f * fade);
            }
            case "sculptor" -> {
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.32 * sc, .68 * sc, .28 * sc);
                cel(c, OCT, Materials.EARTH, rgb, light, fade);
                glow(c, RING, GOLD, .7f * fade);
            }
            case "fornax" -> {
                POSE.origin(A[0], A[1] - .08 * sc, A[2]).axes(f.r, f.u, f.f).scale(.34 * sc, .32 * sc, .34 * sc);
                cel(c, PRISM, Materials.IRON, 0x4A3A3A, light, fade);
                f.at(0, oy + bob + .2 * sc, oz, B);
                glow(c, ORB, rgb, .85f * fade);
                Step33Shapes.risingPuff(c, "fire", rgb, true, B[0], B[1], B[2], .34 * sc, Math.PI, fade);
            }
            case "sagitta" -> {
                POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.12 * sc, .12 * sc, 1.15 * sc);
                cel(c, LANCE, Materials.CELESTIAL, GOLD, light, fade);
                glow(c, STAR, STAR_WHITE, .85f * fade);
            }
            case "lepus" -> {
                POSE.origin(A[0], A[1] - .08 * sc, A[2]).axes(f.r, f.u, f.f).scale(.22 * sc);
                cel(c, ORB, Materials.BONE, rgb, light, fade);
                for (int s = -1; s <= 1; s += 2) {
                    f.at(s * .14 * sc, oy + bob + .26 * sc, oz, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).roll(s * .16).scale(.08 * sc, .36 * sc, .08 * sc);
                    cel(c, CRYSTAL, Materials.BONE, core, light, fade);
                }
            }
            case "delphinus" -> {
                POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.2 * sc, .24 * sc, .75 * sc);
                cel(c, LANCE, Materials.WATER, rgb, light, fade);
                POSE.origin(A[0], A[1] + .18 * sc, A[2] - .1).axes(f.r, f.u, f.f).scale(.07 * sc, .28 * sc, .22 * sc);
                cel(c, BLADE, Materials.WATER, core, light, fade);
            }
            case "lacerta" -> {
                POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.16 * sc, .12 * sc, .82 * sc);
                cel(c, LANCE, mat, rgb, light, fade);
                glow(c, STAR, core, .65f * fade);
            }
            case "tucana" -> {
                POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.2 * sc, .26 * sc, .88 * sc);
                cel(c, CRYSTAL, Materials.CELESTIAL, rgb, light, fade);
                POSE.origin(A[0], A[1] + .06 * sc, A[2] + .18 * sc).scale(.14 * sc);
                cel(c, ORB, Materials.CELESTIAL, NIGHT, light, fade);
            }
            case "leo" -> {
                // Step 4.8: the Lion. A golden mane of blades around a pale face, a star on the brow.
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.34 * sc, .36 * sc, .3 * sc);
                cel(c, OCT, Materials.BEAST, 0xF2E2C0, light, fade);
                for (int i = 0; i < 10; i++) {
                    double t = i * TAU / 10 + age * .01;
                    f.at(Math.cos(t) * .3 * sc, oy + bob + Math.sin(t) * .3 * sc, oz - .06 * sc, B);
                    f.dir(Math.cos(t), Math.sin(t), -.1, D);
                    POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(.1 * sc, .1 * sc, .34 * sc);
                    cel(c, CRYSTAL, Materials.CELESTIAL, i % 2 == 0 ? 0xE8A63A : GOLD, light, fade);
                }
                POSE.origin(A[0], A[1] + .2 * sc, A[2] + .18 * sc).axes(f.r, f.u, f.f).roll(age * .08).scale(.12 * sc);
                glow(c, STAR, STAR_WHITE, .85f * fade);
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.62 * sc);
                glow(c, RING, rgb, .45f * fade);
            }
            case "aries" -> {
                // Step 4.8: the Ram. A soft pink fleece cloud with two curled horns.
                for (int i = 0; i < 6; i++) {
                    double t = i * TAU / 6 + age * .02;
                    f.at(Math.cos(t) * .2 * sc, oy + bob + Math.sin(t) * .14 * sc, oz, B);
                    POSE.origin(B[0], B[1], B[2]).scale(.22 * sc);
                    cel(c, ORB, Materials.CELESTIAL, 0xF8C8DC, light, fade);
                }
                for (int s = -1; s <= 1; s += 2) {
                    f.at(s * .26 * sc, oy + bob + .16 * sc, oz + .06 * sc, B);
                    POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).roll(s * .9).scale(.24 * sc, .24 * sc, .14 * sc);
                    cel(c, ARC, Materials.BONE, 0xEADBC4, light, fade);
                }
            }
            default -> {
                POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .15).scale(.45 * sc);
                cel(c, STAR6, mat, rgb, light, fade);
                glow(c, RING, GOLD, .8f * fade);
            }
        }
    }

    private static void drawWave(FxCanvas c, Frame f, Material mat, int rgb, int core, double front, double rad,
                                 double age, float fade, boolean low) {
        double w = Math.max(2.2, rad * 1.4);
        int ribs = low ? 5 : 9;
        for (int i = 0; i < ribs; i++) {
            double t = ribs == 1 ? .5 : i / (double) (ribs - 1);
            double x = (t - .5) * w * 2;
            double crest = Math.sin(t * Math.PI);
            f.at(x, -.3 + crest * 1.45, front + Math.sin(age * .2 + i) * .22, A);
            POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.62, .95 + .85 * crest, .48);
            cel(c, ARC, mat, i % 2 == 0 ? rgb : core, c.light(), fade * .92f);
        }
    }

    private static void drawSpiral(FxCanvas c, Frame f, Material mat, int rgb, int core, double reach,
                                   double age, float fade, boolean low) {
        int steps = low ? 8 : 14;
        for (int i = 0; i < steps; i++) {
            double t = i / (double) steps;
            double a = t * TAU * 2.2 - age * .35;
            double r = .3 + .38 * Math.sin(t * Math.PI);
            f.at(Math.cos(a) * r, Math.sin(a) * r, .6 + t * reach, A);
            POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(a).scale(.28 + .14 * t);
            cel(c, RING, mat, i % 2 == 0 ? rgb : core, c.light(), fade * .88f);
        }
    }

    private static void drawLane(FxCanvas c, Frame f, KeySpec spec, int rgb, int core, double reach,
                                 double age, float fade, boolean low) {
        f.at(0, 0, .5, A);
        f.at(0, 0, reach, B);
        Trails.layeredBeam(A[0], A[1], A[2], B[0], B[1], B[2], .22 * fade, core, rgb,
                "draco".equals(spec.spirit), (long) age, low ? 4 : 6, c.glow());
        POSE.origin((A[0] + B[0]) / 2, (A[1] + B[1]) / 2, (A[2] + B[2]) / 2).aim(f.f[0], f.f[1], f.f[2])
                .scale(.18 * fade, .18 * fade, reach);
        cel(c, LANCE, spec.material, rgb, c.light(), fade * .85f);
    }

    private static void drawBolt(FxCanvas c, Frame f, KeySpec spec, int rgb, int core, double front,
                                 double age, float fade, boolean low) {
        f.at(0, 0, front, A);
        POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).roll(age * .3).scale(.26, .26, 1.05);
        cel(c, LANCE, spec.material, rgb, c.light(), fade);
        glow(c, STAR, core, .9f * fade);
        if (!low) {
            POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).roll(-age * .25).scale(.45);
            glow(c, RING, GOLD, .7f * fade);
        }
    }

    private static void drawVolley(FxCanvas c, Frame f, KeySpec spec, int rgb, int core, double front,
                                   double age, float fade, boolean low) {
        int count = low ? 4 : 7;
        for (int i = 0; i < count; i++) {
            double ang = (i - (count - 1) * .5) * .32;
            double z = Math.max(.8, front - (i % 3) * .85);
            f.at(Math.sin(ang) * 1.45, Math.sin(age * .25 + i) * .38, z, A);
            POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).roll(age * .2 + i).scale(.2, .12, .72);
            cel(c, BLADE, spec.material, i % 2 == 0 ? rgb : core, c.light(), fade);
        }
    }

    private static void drawRain(FxCanvas c, Frame f, KeySpec spec, int rgb, int core, double reach, double rad,
                                 double age, float fade, boolean low) {
        int count = low ? 5 : 9;
        for (int i = 0; i < count; i++) {
            double ang = i * 2.39996;
            double r = rad * .75 * Math.sqrt((i + .5) / count);
            double drop = (age * .45 + i * .7) % 4.5;
            f.at(Math.cos(ang) * r, 3.6 - drop, reach * .5 + Math.sin(ang) * r, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, -1, 0).scale(.14, .14, .85);
            cel(c, LANCE, spec.material, i % 2 == 0 ? rgb : core, c.light(), fade);
        }
    }

    private static void drawBurst(FxCanvas c, Frame f, KeySpec spec, int rgb, int core, double rad,
                                  double age, float fade, boolean low) {
        double open = Math.min(1, age / 7.0);
        double r = rad * (.35 + .75 * open);
        f.at(0, .14, 0, A);
        f.dir(0, 1, 0, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(age * .14).scale(r);
        glow(c, RING, rgb, .9f * fade);
        int spikes = low ? 5 : 8;
        for (int i = 0; i < spikes; i++) {
            double a = TAU * i / spikes + age * .08;
            f.at(Math.cos(a) * r * .72, .05, Math.sin(a) * r * .72, B);
            f.dir(Math.cos(a) * .45, 1, Math.sin(a) * .45, D);
            POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(.18, .18, .9 * (1 - .35 * open));
            cel(c, CRYSTAL, spec.material, i % 2 == 0 ? rgb : core, c.light(), fade);
        }
    }

    private static void drawBind(FxCanvas c, Frame f, KeySpec spec, int rgb, int core, double front,
                                 double age, float fade, boolean low) {
        int rings = low ? 2 : 4;
        for (int i = 0; i < rings; i++) {
            f.at(0, .2 + i * .35, front, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).roll(age * .18 * (i % 2 == 0 ? 1 : -1)).scale(.75 + .1 * i);
            cel(c, RING, spec.material, i % 2 == 0 ? GOLD : rgb, c.light(), fade);
            glow(c, RING, core, .45f * fade);
        }
    }

    private static void drawGuard(FxCanvas c, Frame f, KeySpec spec, int rgb, int core,
                                  double age, float fade, boolean low) {
        // Subtle open ward ring & whispered translucent tint so the caster/target stays fully visible.
        f.at(0, .18, 0, A);
        POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(age * .06).scale(.76, .88, .76);
        cel(c, RING, spec.material, rgb, c.light(), fade * .58f);
        POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.62, .72, .62);
        glow(c, ORB, rgb, .06f * fade);
        if (!low) {
            for (int i = 0; i < 4; i++) {
                double a = TAU * i / 4 + age * .08;
                f.at(Math.cos(a) * .82, .22 + .18 * Math.sin(age * .2 + i), Math.sin(a) * .82, B);
                POSE.origin(B[0], B[1], B[2]).axes(f.r, f.u, f.f).scale(.12);
                glow(c, STAR, GOLD, .62f * fade);
            }
        }
    }

    private static void drawWall(FxCanvas c, Frame f, KeySpec spec, int rgb, int core, double halfW,
                                 double age, float fade) {
        f.at(0, 1.1, 1.6, A);
        POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(halfW * 2, 2.4, .45);
        cel(c, SLAB, spec.material, rgb, c.light(), fade * .9f);
        POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(halfW * 2.04, 2.44, .12);
        glow(c, SLAB, core, .35f * fade);
    }

    private static void drawStrike(FxCanvas c, Frame f, KeySpec spec, int rgb, int core, double front,
                                   double age, float fade, boolean low) {
        f.at(0, .05, front, A);
        POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(-.55 + age * .18).scale(1.15, .95, .65);
        cel(c, ARC, spec.material, rgb, c.light(), fade);
        glow(c, ARC, core, .52f * fade);
        if (!low) {
            POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(.85 - age * .14).scale(.42);
            glow(c, STAR, STAR_WHITE, .38f * fade);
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
