package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

import java.util.Map;

/**
 * Phase 4 Part 7: Unique cel-shaded 3D forged weapon &amp; armour looks for every Requip
 * ({@code sword_magic}) spell (76/76 spells, preset id = move id). Built exclusively from the
 * shared toolkit ({@link FxPose}, {@link MeshFx}, {@link Primitives}, {@link Materials},
 * {@link Step33Shapes#risingPuff}): two-tone cel bodies, dark ink outlines, glowing cores,
 * 4 beats (wind-up gathering, release flash, distinct travel/active silhouette, impact + linger).
 *
 * <p>No warning circles, no vanilla particles, no terrain edits, modest non-Lost scale,
 * zero per-frame mesh allocations, respects {@code low} quality for Step 3.14 load budgets.
 */
public final class RequipShapes {
    private RequipShapes() {}

    private static final double TAU = Math.PI * 2;
    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], C = new double[3], D = new double[3];

    // Cached forged weapon & armour low-poly cel primitives (zero per-frame allocation).
    private static final FxMesh SWORD_BLADE = Primitives.blade(1.45, .17, .055);
    private static final FxMesh GREAT_BLADE = Primitives.blade(2.0, .34, .09);
    private static final FxMesh GUARD = Primitives.slab(.42, .08, .09);
    private static final FxMesh HILT = Primitives.prism(6, .9);
    private static final FxMesh SPEAR_HEAD = Primitives.lance(1.1, .14, 6, .18);
    private static final FxMesh SHAFT = Primitives.prism(6, .95);
    private static final FxMesh AXE_HEAD = Primitives.crescent(.52, 1.05, .36, .08, 7);
    private static final FxMesh MACE_HEAD = Primitives.sphere(.42, 1);
    private static final FxMesh SPIKE = Primitives.lance(.65, .14, 4, .1);
    private static final FxMesh KITE_SHIELD = Primitives.slab(.78, 1.12, .12);
    private static final FxMesh SHIELD_BOSS = Primitives.star(4, .36);
    private static final FxMesh CRESCENT = Primitives.crescent(1.0, 1.25, .28, .07, 10);
    private static final FxMesh PETAL = Primitives.petal(.65, .28, .04);
    private static final FxMesh RING = Primitives.ring(1, .06, 20, 4);
    private static final FxMesh STAR5 = Primitives.star(5, .42);
    private static final FxMesh STAR4 = Primitives.star(4, .3);
    private static final FxMesh SHARD = Primitives.crystal(.65, .2, 4);
    private static final FxMesh ORB = Primitives.sphere(1, 1);
    private static final FxMesh SLAB = Primitives.slab(1, 1, 1);
    private static final FxMesh FEATHER = Primitives.petal(.85, .22, .04);

    public enum PoseHint { SLASH, THRUST, OVERHEAD, CHARGE, GUARD, EVADE }

    public record Spec(
            String id,
            String kind,
            Material material,
            int primary,
            int accent,
            String puff,
            PoseHint pose,
            int count,
            double scale,
            int variant
    ) {}

    public static final Map<String, Spec> SPECS = Map.ofEntries(
            // ---- Heaven's Wheel (5) ----
            e("heavens_wheel_circle_sword", "halo_ring", Materials.STEEL, 0xD8DDE6, 0xC0392B, "iron", PoseHint.CHARGE, 8, 1.0, 0),
            e("heavens_wheel_sword_storm", "sword_cascade", Materials.STEEL, 0xC9CFD9, 0xE7F0FF, "iron", PoseHint.SLASH, 10, 1.0, 0),
            e("heavens_wheel_pentagram_sword", "pentagram_lock", Materials.STEEL, 0xE8E0FF, 0xF7DC6F, "white", PoseHint.OVERHEAD, 5, 1.05, 0),
            e("heavens_wheel_blumenblatt", "petal_bloom", Materials.STEEL, 0xEEF4FF, 0xC0392B, "white", PoseHint.SLASH, 6, 1.05, 0),
            e("trinity_sword", "delta_thrust", Materials.STEEL, 0xE6E9F0, 0xFFE680, "white", PoseHint.THRUST, 3, 1.15, 0),

            // ---- Black Wing (3) ----
            e("black_wing_moon_flash", "wing_slash", Materials.DEMON, 0x4A3A6A, 0xC8A2FF, "shadow", PoseHint.SLASH, 2, 1.05, 0),
            e("armor_black_wing_moon_flash", "wing_slash", Materials.DEMON, 0x3B2E52, 0xFFE8A0, "shadow", PoseHint.SLASH, 3, 1.12, 1),
            e("black_wing_dive", "meteor_dive", Materials.DEMON, 0x4A3A6A, 0x9B6CE0, "shadow", PoseHint.OVERHEAD, 4, 1.05, 0),

            // ---- Armadura Fairy (4) ----
            e("armadura_fairy_blade_rain", "blade_rain", Materials.STEEL, 0xFFD0E8, 0xFFFFFF, "white", PoseHint.OVERHEAD, 8, 1.0, 0),
            e("armadura_fairy_twin_swords", "helix_twins", Materials.STEEL, 0xFFC0E0, 0xFFE9F4, "white", PoseHint.THRUST, 2, 1.1, 0),
            e("armadura_fairy_glow_charge", "winged_charge", Materials.STAR, 0xFFE0F0, 0xFFFFFF, "white", PoseHint.THRUST, 3, 1.08, 0),
            e("armadura_fairy_shield", "crystal_ward", Materials.STAR, 0xFFD8EC, 0xFFFFFF, "white", PoseHint.GUARD, 4, 1.0, 0),

            // ---- Nakagami (4) ----
            e("nakagami_heavens_divide", "sky_cleave", Materials.STAR, 0xD8D0F8, 0xF7DC6F, "white", PoseHint.OVERHEAD, 1, 1.25, 0),
            e("nakagami_starlight", "star_glaive", Materials.STAR, 0xE8E0FF, 0xFFF09B, "white", PoseHint.THRUST, 1, 1.2, 0),
            e("nakagami_magic_sever", "crescent_sever", Materials.RUNE, 0xC8C0F0, 0xFFFFFF, "shadow", PoseHint.SLASH, 2, 1.1, 0),
            e("nakagami_robe_guard", "shield_wall", Materials.RUNE, 0xE0D8FF, 0xF7DC6F, "white", PoseHint.GUARD, 5, 1.1, 0),

            // ---- Ataraxia (3) ----
            e("ataraxia_calm_thrust", "star_glaive", Materials.STEEL, 0x9AD0E0, 0xFFFFFF, "ice", PoseHint.THRUST, 2, 1.0, 1),
            e("ataraxia_quiet_rain", "blade_rain", Materials.STEEL, 0xA0D8E8, 0xE7FAFF, "ice", PoseHint.OVERHEAD, 7, 0.95, 1),
            e("ataraxia_stillness", "shield_wall", Materials.ICE_GLASS, 0xB0E0F0, 0xFFFFFF, "ice", PoseHint.GUARD, 4, 1.0, 1),

            // ---- Purgatory (3) ----
            e("purgatory_hell_spike", "spike_lane", Materials.IRON, 0x5A4A5A, 0xD8432A, "shadow", PoseHint.THRUST, 4, 1.15, 0),
            e("purgatory_mace_quake", "hammer_slam", Materials.IRON, 0x7A6A70, 0xFF6B35, "shadow", PoseHint.OVERHEAD, 1, 1.12, 0),
            e("purgatory_thorn_ring", "radial_blades", Materials.IRON, 0x6A5A6A, 0xC0392B, "shadow", PoseHint.CHARGE, 8, 1.05, 0),

            // ---- Adamantine (2) ----
            e("adamantine_barrier", "shield_wall", Materials.IRON, 0xB8C2D0, 0xFFFFFF, "iron", PoseHint.GUARD, 3, 1.12, 2),
            e("adamantine_shield_bash", "shield_bash", Materials.IRON, 0xC9CFD9, 0xFFE680, "iron", PoseHint.THRUST, 2, 1.08, 0),

            // ---- Flame Empress (2) ----
            e("flame_empress_blaze_cleave", "element_wave", Step33Shapes.DRAGON_FIRE, 0xFF6A2A, 0xFFE775, "fire", PoseHint.SLASH, 2, 1.08, 0),
            e("flame_empress_heat_guard", "element_wave", Step33Shapes.DRAGON_FIRE, 0xFF8A3A, 0xFFD45A, "fire", PoseHint.GUARD, 4, 0.95, 1),

            // ---- Sea Empress (2) ----
            e("sea_empress_tidal_slash", "spike_lane", Materials.WATER, 0x3A9AD9, 0xAAFCF0, "ice", PoseHint.SLASH, 3, 1.05, 1),
            e("sea_empress_undertow_guard", "shield_wall", Materials.WATER, 0x4AB0E8, 0xAAFCF0, "ice", PoseHint.GUARD, 4, 1.0, 3),

            // ---- Lightning Empress (2) ----
            e("lightning_empress_thunder_spear", "spike_lane", Materials.LIGHTNING, 0xF2E65A, 0xFFFFFF, "lightning", PoseHint.THRUST, 2, 1.1, 2),
            e("lightning_empress_spear_volley", "element_wave", Materials.LIGHTNING, 0xF5D76E, 0xBCA0FF, "lightning", PoseHint.OVERHEAD, 6, 1.0, 2),

            // ---- Morning Star (3) ----
            e("photon_slicer", "cross_cut", Materials.STAR, 0xFFF2B0, 0xFFFFFF, "white", PoseHint.SLASH, 2, 1.08, 0),
            e("morning_star_twin_glow", "helix_twins", Materials.STAR, 0xFFF2B0, 0xF4D03F, "white", PoseHint.THRUST, 2, 1.0, 1),
            e("morning_star_light_burst", "radial_blades", Materials.STAR, 0xFFE680, 0xFFFFFF, "white", PoseHint.CHARGE, 8, 1.05, 1),

            // ---- Clear Heart & Benizakura (5) ----
            e("clear_heart_crimson_sakura", "element_wave", Materials.STEEL, 0xE85A7A, 0xFFD6E0, "fire", PoseHint.SLASH, 6, 1.0, 3),
            e("clear_heart_twin_blade_dance", "cross_cut", Materials.STEEL, 0xF07A90, 0xFFFFFF, "white", PoseHint.SLASH, 2, 1.05, 1),
            e("clear_heart_focus", "crystal_ward", Materials.ANIMAL, 0xFFB0C0, 0xFFFFFF, "white", PoseHint.GUARD, 5, 0.9, 1),
            e("benizakura_crimson_draw", "crescent_sever", Materials.STEEL, 0xE04058, 0xFFD0D8, "fire", PoseHint.SLASH, 1, 1.15, 1),
            e("benizakura_focus_edge", "crystal_ward", Materials.STEEL, 0xF06070, 0xFFFFFF, "fire", PoseHint.GUARD, 3, 0.9, 2),

            // ---- Heart Kreuz, Piercing, Rabbit, Giant's, Wind God (6) ----
            e("heart_kreuz_cross_cut", "cross_cut", Materials.STEEL, 0xD0D6E0, 0xC0392B, "iron", PoseHint.SLASH, 2, 1.05, 2),
            e("piercing_lance_thrust", "star_glaive", Materials.STEEL, 0xC0C8D4, 0xFFFFFF, "iron", PoseHint.THRUST, 1, 1.1, 2),
            e("rabbit_quick_slash", "wing_slash", Materials.ANIMAL, 0xE88898, 0xFFFFFF, "white", PoseHint.SLASH, 2, 0.95, 2),
            e("giants_de_malevo_lance", "star_glaive", Materials.CELESTIAL, 0xE8C050, 0xFFF3C4, "iron", PoseHint.THRUST, 1, 1.25, 3),
            e("giants_titan_brace", "crystal_ward", Materials.CELESTIAL, 0xD8A840, 0xFFF09B, "iron", PoseHint.GUARD, 4, 1.05, 3),
            e("wind_god_sword", "sky_cleave", Materials.WIND, 0x98E8C0, 0xE0FFAF, "wind", PoseHint.SLASH, 1, 1.12, 1),
            e("wind_god_gale_ward", "shield_wall", Materials.WIND, 0xB0F0D0, 0xE0FFAF, "wind", PoseHint.GUARD, 4, 1.0, 4),

            // ---- Thousand Arms, Seduction, Robe of Yūen (6) ----
            e("thousand_arms_multi_guard", "shield_wall", Materials.CELESTIAL, 0xE0B078, 0xFFF3C4, "iron", PoseHint.GUARD, 6, 1.05, 5),
            e("thousand_arms_scattering_of_spirits", "radial_blades", Materials.CELESTIAL, 0xD89860, 0xFFF8E1, "fire", PoseHint.CHARGE, 8, 1.0, 2),
            e("seduction_sonic_slash", "crescent_sever", Materials.CELESTIAL, 0xE8B858, 0xFFFFFF, "white", PoseHint.SLASH, 2, 1.0, 2),
            e("seduction_swift_step", "crystal_ward", Materials.CELESTIAL, 0xF0C868, 0xFFF8E1, "white", PoseHint.GUARD, 4, 0.85, 4),
            e("robe_of_yuen_elastic_slash", "crescent_sever", Materials.RUNE, 0xD890C8, 0xFFE8FA, "shadow", PoseHint.SLASH, 2, 1.05, 3),
            e("robe_of_yuen_silk_snare", "blade_whip", Materials.RUNE, 0xC878B8, 0xF8D0F0, "shadow", PoseHint.CHARGE, 6, 1.0, 1),

            // ---- Named Weapons (3) ----
            e("iron_crusher_ground_break", "hammer_slam", Materials.IRON, 0x9AA2B0, 0xFFE8A0, "iron", PoseHint.OVERHEAD, 1, 1.15, 1),
            e("knight_halberd_cleave", "axe_sweep", Materials.STEEL, 0xB8C0CC, 0xC0392B, "iron", PoseHint.SLASH, 1, 1.15, 0),
            e("tempered_pike_long_thrust", "star_glaive", Materials.STEEL, 0xB0C0D0, 0xFFFFFF, "iron", PoseHint.THRUST, 1, 1.15, 4),

            // ---- Core Requip Arsenal & Dodges (10) ----
            e("requip_axe_cleave", "axe_sweep", Materials.IRON, 0xC4CCD8, 0xC0392B, "iron", PoseHint.SLASH, 1, 1.1, 1),
            e("requip_blade_wheel", "saw_wheel", Materials.STEEL, 0xD4DCE8, 0xC0392B, "iron", PoseHint.OVERHEAD, 8, 1.05, 0),
            e("requip_guard_shield", "shield_wall", Materials.STEEL, 0xCFD8E4, 0xC0392B, "iron", PoseHint.GUARD, 1, 1.08, 6),
            e("requip_hammer_fall", "hammer_slam", Materials.IRON, 0xB4BCC8, 0xFFE680, "iron", PoseHint.OVERHEAD, 1, 1.2, 2),
            e("requip_spear_rain", "blade_rain", Materials.STEEL, 0xCCD4E0, 0xFFFFFF, "iron", PoseHint.OVERHEAD, 9, 0.98, 2),
            e("requip_sword_storm", "sword_cascade", Materials.STEEL, 0xD2DAE6, 0xC0392B, "iron", PoseHint.SLASH, 8, 1.08, 1),
            e("requip_twin_blades", "cross_cut", Materials.STEEL, 0xDCE4F0, 0xC0392B, "iron", PoseHint.SLASH, 2, 1.05, 3),
            e("requip_whip_lash", "blade_whip", Materials.STEEL, 0xC8D0DC, 0xE74C3C, "iron", PoseHint.SLASH, 7, 1.0, 0),
            e("speed_armor_evade", "evade_parry", Materials.STEEL, 0xE07A68, 0xFFFFFF, "white", PoseHint.EVADE, 2, 0.9, 0),
            e("parry_step", "evade_parry", Materials.STEEL, 0xD8E2EE, 0xC0392B, "iron", PoseHint.EVADE, 1, 0.85, 1),

            // ---- Pool B Requip (8) ----
            e("pool_b_requip_bladed_pinwheel", "saw_wheel", Materials.STEEL, 0xE0E8FF, 0xC0392B, "iron", PoseHint.SLASH, 6, 1.0, 1),
            e("pool_b_requip_buckler_check", "shield_bash", Materials.STEEL, 0xE0E8FF, 0xC0392B, "iron", PoseHint.THRUST, 1, 0.95, 1),
            e("pool_b_requip_crossguard", "crystal_ward", Materials.STEEL, 0xE0E8FF, 0xC0392B, "iron", PoseHint.GUARD, 2, 0.95, 5),
            e("pool_b_requip_falling_arsenal", "sword_cascade", Materials.STEEL, 0xE0E8FF, 0xF7DC6F, "iron", PoseHint.OVERHEAD, 7, 1.02, 2),
            e("pool_b_requip_greatsword_descent", "hammer_slam", Materials.STEEL, 0xE0E8FF, 0xC0392B, "iron", PoseHint.OVERHEAD, 1, 1.2, 3),
            e("pool_b_requip_halberd_hook", "axe_sweep", Materials.STEEL, 0xE0E8FF, 0xC0392B, "iron", PoseHint.SLASH, 1, 1.08, 2),
            e("pool_b_requip_sabre_feint", "sabre_feint", Materials.STEEL, 0xE0E8FF, 0xC0392B, "iron", PoseHint.SLASH, 2, 1.0, 0),
            e("pool_b_requip_shield_march", "shield_wall", Materials.STEEL, 0xE0E8FF, 0xC0392B, "iron", PoseHint.GUARD, 3, 1.0, 7),

            // ---- Shared Melee Weapon Arts (4) ----
            e("weapon_cleave", "sabre_feint", Materials.STEEL, 0xDCE4F0, 0xC0392B, "iron", PoseHint.SLASH, 3, 1.05, 1),
            e("weapon_dash_slash", "sabre_feint", Materials.STEEL, 0xE6ECF4, 0xFFE680, "white", PoseHint.THRUST, 2, 1.0, 2),
            e("weapon_lunge", "sabre_feint", Materials.STEEL, 0xD2DAE6, 0xFFFFFF, "iron", PoseHint.THRUST, 1, 1.05, 3),
            e("weapon_slam", "hammer_slam", Materials.IRON, 0xC8D0DC, 0xFFE680, "iron", PoseHint.OVERHEAD, 1, 1.05, 4),

            // ---- Part 8 Requip Pool (11 unique; pool_p8_requip_dagger_recall left for Claude) ----
            e("pool_p8_requip_banner_of_the_knight", "knight_banner", Materials.CELESTIAL, 0xE8C868, 0xC0392B, "white", PoseHint.OVERHEAD, 3, 1.05, 0),
            e("pool_p8_requip_chain_flail", "chain_flail", Materials.IRON, 0x6E7684, 0xD84A38, "iron", PoseHint.SLASH, 7, 1.08, 0),
            e("pool_p8_requip_draw_cut", "iaido_draw", Materials.STEEL, 0xDCE6F8, 0x6C5CE7, "white", PoseHint.GUARD, 2, 1.0, 0),
            e("pool_p8_requip_estoc", "estoc_pierce", Materials.STEEL, 0xEBF2FF, 0x74C0FC, "white", PoseHint.THRUST, 4, 1.08, 0),
            e("pool_p8_requip_executioners_sword", "executioner_cleave", Materials.IRON, 0x58606E, 0xC0392B, "shadow", PoseHint.OVERHEAD, 1, 1.22, 0),
            e("pool_p8_requip_jousting_lance", "joust_lance", Materials.STEEL, 0xF5EFE0, 0xC0392B, "white", PoseHint.THRUST, 3, 1.15, 0),
            e("pool_p8_requip_pavise", "pavise_wall", Materials.IRON, 0x9AA6B8, 0xC0392B, "iron", PoseHint.GUARD, 3, 1.12, 0),
            e("pool_p8_requip_rapier_salute", "rapier_salute", Materials.STEEL, 0xF0F4FA, 0xF4D03F, "white", PoseHint.THRUST, 2, 1.0, 0),
            e("pool_p8_requip_swordbreaker", "swordbreaker_parry", Materials.IRON, 0x7C8492, 0xF5B041, "iron", PoseHint.GUARD, 3, 1.0, 0),
            e("pool_p8_requip_twin_scabbards", "twin_scabbards", Materials.STEEL, 0x4E6A8E, 0xF4D03F, "iron", PoseHint.GUARD, 2, 1.0, 0),
            e("pool_p8_requip_vaulting_staff", "vault_staff", Materials.STEEL, 0xB8D0C8, 0x58D68D, "wind", PoseHint.EVADE, 2, 1.05, 0)
    );

    private static Map.Entry<String, Spec> e(String slug, String kind, Material mat, int primary, int accent,
                                             String puff, PoseHint pose, int count, double scale, int variant) {
        String id = "arcaneguilds:" + slug;
        return Map.entry(id, new Spec(id, kind, mat, primary, accent, puff, pose, count, scale, variant));
    }

    public static void draw(FxCanvas c, Frame f, Spec spec, boolean tell, double len, double size,
                            double age, double duration, int tint, boolean low) {
        int lit = tint == 0 ? spec.primary : tint;
        int accent = spec.accent;
        int core = Materials.lighten(lit, .55f);
        double u = Math.clamp(age / Math.max(1, duration), 0, 1);
        float fade = tell ? (float) (.55 + .45 * u) : (float) Math.clamp(1.38 - u * 1.25, 0, 1);
        if (fade <= .02f) return;
        double reach = Math.max(2.5, Math.min(len, 14.0));
        double sc = spec.scale;

        // Beat 1: Wind-up (gathering forge sparks + partial blade reveal, NO warning circles).
        if (tell) {
            drawWindup(c, f, spec, lit, accent, core, u, age, fade, sc, low);
            return;
        }

        // Beat 2: Release forge-flash at hand/source.
        if (u < .24) {
            double flash = 1.0 - u / .24;
            f.at(0, 0, .85, A);
            f.dir(0, 0, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(age * .4).scale((.45 + .5 * (1 - flash)) * sc);
            glow(STAR4, (float) (flash * .9), core, c);
            if (!low) {
                POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(-age * .25).scale((.3 + .65 * (1 - flash)) * sc);
                MeshFx.glow(RING, POSE, Materials.argb((float) (flash * .7), accent), c.glow());
            }
        }

        // Beat 3: Distinct per-spell travel / active silhouette & motion.
        switch (spec.kind) {
            case "halo_ring" -> haloRing(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "sword_cascade" -> swordCascade(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "pentagram_lock" -> pentagramLock(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "petal_bloom" -> petalBloom(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "delta_thrust" -> deltaThrust(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "wing_slash" -> wingSlash(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "meteor_dive" -> meteorDive(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "blade_rain" -> bladeRain(c, f, spec, lit, accent, core, reach, size, u, age, fade, sc, low);
            case "helix_twins" -> helixTwins(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "winged_charge" -> wingedCharge(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "crystal_ward" -> crystalWard(c, f, spec, lit, accent, core, u, age, fade, sc, low);
            case "sky_cleave" -> skyCleave(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "star_glaive" -> starGlaive(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "crescent_sever" -> crescentSever(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "shield_wall" -> shieldWall(c, f, spec, lit, accent, core, u, age, fade, sc, low);
            case "shield_bash" -> shieldBash(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "spike_lane" -> spikeLane(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "hammer_slam" -> hammerSlam(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "radial_blades" -> radialBlades(c, f, spec, lit, accent, core, size, u, age, fade, sc, low);
            case "cross_cut" -> crossCut(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "axe_sweep" -> axeSweep(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "saw_wheel" -> sawWheel(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "blade_whip" -> bladeWhip(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "element_wave" -> elementWave(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "evade_parry" -> evadeParry(c, f, spec, lit, accent, core, u, age, fade, sc, low);
            case "knight_banner" -> knightBanner(c, f, spec, lit, accent, core, u, age, fade, sc, low);
            case "chain_flail" -> chainFlail(c, f, spec, lit, accent, core, size, u, age, fade, sc, low);
            case "iaido_draw" -> iaidoDraw(c, f, spec, lit, accent, core, u, age, fade, sc, low);
            case "estoc_pierce" -> estocPierce(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "executioner_cleave" -> executionerCleave(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "joust_lance" -> joustLance(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "pavise_wall" -> paviseWall(c, f, spec, lit, accent, core, u, age, fade, sc, low);
            case "rapier_salute" -> rapierSalute(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "swordbreaker_parry" -> swordbreakerParry(c, f, spec, lit, accent, core, u, age, fade, sc, low);
            case "twin_scabbards" -> twinScabbards(c, f, spec, lit, accent, core, u, age, fade, sc, low);
            case "vault_staff" -> vaultStaff(c, f, spec, lit, accent, core, u, age, fade, sc, low);
            default -> sabreFeint(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
        }
    }

    // ---- Beat 1: Wind-up (no warning circles) ----

    private static void drawWindup(FxCanvas c, Frame f, Spec spec, int lit, int accent, int core,
                                   double u, double age, float fade, double sc, boolean low) {
        int n = low ? 2 : Math.min(5, Math.max(2, spec.count / 2 + 1));
        for (int i = 0; i < n; i++) {
            double ang = age * .35 + i * TAU / n;
            double r = (1.35 - .8 * u) * sc;
            double x = Math.cos(ang) * r;
            double y = Math.sin(ang) * r * .7 + .1;
            f.at(x, y, .9 + .25 * u, A);
            f.dir(-Math.cos(ang) * .3, -Math.sin(ang) * .3, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale((.28 + .2 * u) * sc);
            cel(c, SHARD, spec.material, core, fade, true);
            glow(SHARD, fade * .55f, accent, c);
        }
        // Emerging weapon silhouette right in front of the caster's pose.
        f.at(0, spec.pose == PoseHint.OVERHEAD ? .85 : .05, 1.0, A);
        f.dir(0, spec.pose == PoseHint.OVERHEAD ? -.4 : 0, 1, D);
        double reveal = (.45 + .55 * u) * sc;
        if (spec.pose == PoseHint.GUARD) {
            drawShield(c, A, D, 0, reveal * .85, spec.material, lit, accent, fade * .85f);
        } else {
            drawSword(c, A, D, age * .1, reveal * .8, spec.material, lit, accent, fade * .85f, false);
        }
        if (!low) {
            f.at(0, 0, .9, B);
            Step33Shapes.risingPuff(c, spec.puff, lit, true, B[0], B[1], B[2], .22 + .18 * u, age * .3, fade * .7f);
        }
    }

    // ---- Shared forged geometry helpers ----

    private static void drawSword(FxCanvas c, double[] pos, double[] dir, double roll, double s,
                                  Material mat, int lit, int accent, float alpha, boolean great) {
        FxMesh blade = great ? GREAT_BLADE : SWORD_BLADE;
        POSE.origin(pos[0], pos[1], pos[2]).aim(dir[0], dir[1], dir[2]).roll(roll).scale(s);
        cel(c, blade, mat, lit, alpha, true);
        glow(blade, alpha * .28f, Materials.lighten(lit, .6f), c);
        // Crossguard + hilt behind the blade base
        double back = great ? .62 * s : .48 * s;
        double hx = pos[0] - dir[0] * back, hy = pos[1] - dir[1] * back, hz = pos[2] - dir[2] * back;
        POSE.origin(hx, hy, hz).aim(dir[0], dir[1], dir[2]).roll(roll).scale(s * (great ? 1.2 : 1.0));
        cel(c, GUARD, Materials.IRON, accent, alpha, true);
        double gx = pos[0] - dir[0] * (back + .22 * s), gy = pos[1] - dir[1] * (back + .22 * s), gz = pos[2] - dir[2] * (back + .22 * s);
        POSE.origin(gx, gy, gz).aim(dir[0], dir[1], dir[2]).roll(roll).scale(.06 * s, .06 * s, .34 * s);
        cel(c, HILT, Materials.IRON, Materials.darken(accent, .65f), alpha, false);
    }

    private static void drawSpear(FxCanvas c, double[] pos, double[] dir, double roll, double s,
                                  Material mat, int lit, int accent, float alpha, double shaftLen) {
        POSE.origin(pos[0], pos[1], pos[2]).aim(dir[0], dir[1], dir[2]).roll(roll).scale(s);
        cel(c, SPEAR_HEAD, mat, lit, alpha, true);
        glow(SPEAR_HEAD, alpha * .35f, Materials.lighten(lit, .6f), c);
        double back = shaftLen * .5 * s;
        POSE.origin(pos[0] - dir[0] * back, pos[1] - dir[1] * back, pos[2] - dir[2] * back)
                .aim(dir[0], dir[1], dir[2]).roll(roll).scale(.055 * s, .055 * s, shaftLen * s);
        cel(c, SHAFT, Materials.IRON, accent, alpha, true);
    }

    private static void drawShield(FxCanvas c, double[] pos, double[] dir, double roll, double s,
                                   Material mat, int lit, int accent, float alpha) {
        POSE.origin(pos[0], pos[1], pos[2]).aim(dir[0], dir[1], dir[2]).roll(roll).scale(s);
        cel(c, KITE_SHIELD, mat, lit, alpha, true);
        glow(KITE_SHIELD, alpha * .22f, Materials.lighten(lit, .55f), c);
        POSE.origin(pos[0] + dir[0] * .09 * s, pos[1] + dir[1] * .09 * s, pos[2] + dir[2] * .09 * s)
                .aim(dir[0], dir[1], dir[2]).roll(roll).scale(.45 * s, .45 * s, .08 * s);
        cel(c, SHIELD_BOSS, mat, accent, alpha, true);
        glow(SHIELD_BOSS, alpha * .5f, accent, c);
    }

    private static void impactBurst(FxCanvas c, Frame f, Spec spec, double z, double u, int lit, int accent,
                                    int core, double radius, boolean low) {
        if (u < .45) return;
        double iu = Math.clamp((u - .45) / .55, 0, 1);
        float ia = (float) Math.clamp(1.2 - iu * 1.15, 0, 1);
        f.at(0, 0, z, A);
        f.dir(0, 0, 1, D);
        // Starburst + crisp expanding ring
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(iu * .8).scale(radius * (.35 + .7 * iu));
        glow(STAR4, ia * .9f, core, c);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(-iu * .5).scale(radius * (.25 + .9 * iu));
        cel(c, RING, spec.material, accent, ia * .85f, true);
        // Scattered steel/spark debris shards
        int shards = low ? 2 : 5;
        for (int i = 0; i < shards; i++) {
            double ang = i * TAU / shards + spec.variant * .7;
            double dist = radius * (.2 + .95 * iu);
            f.at(Math.cos(ang) * dist, Math.sin(ang) * dist * .7 - iu * iu * .5, z + Math.sin(ang * 2) * .3, B);
            f.dir(Math.cos(ang), Math.sin(ang), .2, C);
            POSE.origin(B[0], B[1], B[2]).aim(C[0], C[1], C[2]).scale((.28 + .1 * (1 - iu)) * spec.scale);
            cel(c, SHARD, spec.material, i % 2 == 0 ? lit : accent, ia, true);
        }
        // Soft pixel linger puff
        Step33Shapes.risingPuff(c, spec.puff, lit, true, A[0], A[1], A[2],
                radius * (.25 + .35 * iu), iu * 1.5, ia * .75f);
    }

    // ---- 26 distinct Requip archetypes ----

    private static void haloRing(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                 double reach, double u, double age, float fade, double sc, boolean low) {
        int n = low ? Math.max(4, s.count / 2) : s.count;
        double front = reach * Math.min(1, Math.max(0, (u - .18) * 1.55));
        double ringR = (1.9 - .9 * Math.min(1, u * 1.4)) * sc;
        for (int i = 0; i < n; i++) {
            double ang = i * TAU / n + age * .12;
            double x = Math.cos(ang) * ringR, y = Math.sin(ang) * ringR + .25;
            double z = u < .2 ? 1.1 : 1.1 + front;
            f.at(x, y, z, A);
            f.dir(-x * .15, -y * .15, 1, D);
            drawSword(c, A, D, ang, .85 * sc, s.material, lit, accent, fade, false);
        }
        f.at(0, .25, 1.0, A);
        f.dir(0, 0, 1, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(-age * .15).scale(ringR * 1.05);
        glow(RING, fade * .5f, accent, c);
        impactBurst(c, f, s, Math.min(reach, 1.1 + front), u, lit, accent, core, 1.6 * sc, low);
    }

    private static void swordCascade(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                     double reach, double u, double age, float fade, double sc, boolean low) {
        int n = low ? Math.max(4, s.count / 2) : s.count;
        for (int i = 0; i < n; i++) {
            double lag = i * .06;
            double lu = Math.clamp((u - lag) / (1 - lag * .6), 0, 1);
            double spread = (i - (n - 1) * .5) * .36;
            double arcY = (s.variant == 2 ? 2.4 - lu * 2.8 : Math.sin(lu * Math.PI) * .9 + (i % 3 - 1) * .38);
            double z = Math.max(.8, reach * lu);
            f.at(spread * sc, arcY * sc, z, A);
            f.dir(spread * .04, s.variant == 2 ? -.5 : Math.cos(lu * Math.PI) * .2, 1, D);
            drawSword(c, A, D, i * .7 + age * .08, (.82 + (i % 2) * .18) * sc, s.material, lit, accent, fade, s.variant == 2 && i == 0);
        }
        impactBurst(c, f, s, reach * Math.min(1, u * 1.35), u, lit, accent, core, 1.8 * sc, low);
    }

    private static void pentagramLock(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                      double reach, double u, double age, float fade, double sc, boolean low) {
        double z = Math.min(reach, 1.6 + reach * .62);
        f.at(0, .1, z, A);
        f.dir(0, 0, 1, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(age * .09).scale(2.0 * sc, 2.0 * sc, .08);
        cel(c, STAR5, s.material, accent, fade * .85f, true);
        glow(STAR5, fade * .7f, core, c);
        int n = low ? 3 : 5;
        for (int i = 0; i < n; i++) {
            double ang = i * TAU / n + age * .09;
            double rad = (2.1 - 1.3 * Math.min(1, u * 1.5)) * sc;
            f.at(Math.cos(ang) * rad, Math.sin(ang) * rad + .1, z, B);
            f.dir(-Math.cos(ang), -Math.sin(ang), .1, D);
            drawSword(c, B, D, ang, .95 * sc, s.material, lit, accent, fade, false);
        }
        impactBurst(c, f, s, z, u, lit, accent, core, 2.1 * sc, low);
    }

    private static void petalBloom(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double reach, double u, double age, float fade, double sc, boolean low) {
        // Evan, Dec 11: Blumenblatt is six blades. They make the inner ring; the petals open around them.
        int n = s.count;
        double front = reach * Math.min(1, u * 1.35);
        for (int ring = 0; ring < (low ? 1 : 2); ring++) {
            double r = (.7 + (ring == 0 ? 1.5 : 2.5) * u) * sc;
            for (int i = 0; i < n; i++) {
                double ang = i * TAU / n + age * (ring == 0 ? .18 : -.14);
                f.at(Math.cos(ang) * r, Math.sin(ang) * r * .75 + .15, Math.min(reach, front * (.6 + .4 * ring)), A);
                f.dir(-Math.sin(ang) * .4, Math.cos(ang) * .4, 1, D);
                if (ring == 0) drawSword(c, A, D, ang, .78 * sc, s.material, lit, accent, fade, false);
                else {
                    POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(ang).scale(.85 * sc);
                    cel(c, PETAL, s.material, i % 2 == 0 ? core : accent, fade, true);
                }
            }
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 2.0 * sc, low);
    }

    private static void deltaThrust(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                    double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach, .9 + reach * Math.min(1, u * 1.6));
        double[][] offs = {{0, .45}, {-.58, -.28}, {.58, -.28}};
        for (int i = 0; i < 3; i++) {
            f.at(offs[i][0] * sc, offs[i][1] * sc, front - (i == 0 ? 0 : .45), A);
            f.dir(0, 0, 1, D);
            drawSword(c, A, D, i * .5 + age * .06, (i == 0 ? 1.12 : .92) * sc, s.material, lit, accent, fade, i == 0);
        }
        if (!low) {
            f.at(0, 0, front - .8, B);
            f.dir(0, 0, 1, D);
            POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(1.1 * sc);
            glow(RING, fade * .65f, core, c);
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 1.9 * sc, low);
    }

    private static void wingSlash(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                  double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach, 1.1 + reach * Math.min(1, u * 1.55));
        double swing = -1.1 + 2.2 * Math.min(1, u * 1.8);
        // Sweeping crescent slash
        f.at(0, .05, front, A);
        f.dir(Math.sin(swing * .4), 0, Math.cos(swing * .4), D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(s.variant == 1 ? .45 : -.35).scale(1.9 * sc, 1.9 * sc, 1.2 * sc);
        cel(c, CRESCENT, s.material, lit, fade, true);
        glow(CRESCENT, fade * .55f, accent, c);
        // Twin feather wing arcs trailing on both sides
        int feathers = low ? 2 : 4;
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < feathers; i++) {
                double t = (i + .5) / feathers;
                f.at(side * (.65 + 1.35 * t) * sc, (.25 + Math.sin(t * Math.PI) * .65) * sc, front - .5 - t * 1.1, B);
                f.dir(side * .5, .15, -.85, D);
                POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).roll(side * .5).scale((.9 + .35 * t) * sc);
                cel(c, FEATHER, s.material, i % 2 == 0 ? lit : accent, fade * .92f, true);
            }
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 1.7 * sc, low);
    }

    private static void meteorDive(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double reach, double u, double age, float fade, double sc, boolean low) {
        double z = Math.min(reach, reach * .72);
        double drop = Math.max(0, 1 - u * 1.9) * 3.8;
        f.at(0, drop + .1, z, A);
        f.dir(0, -.92, .38, D);
        drawSword(c, A, D, age * .25, 1.15 * sc, s.material, lit, accent, fade, true);
        int feathers = low ? 3 : 6;
        for (int i = 0; i < feathers; i++) {
            double ang = i * TAU / feathers + age * .2;
            f.at(Math.cos(ang) * (1.2 + u * 1.2) * sc, drop * .5 + .2, z + Math.sin(ang) * .8, B);
            f.dir(Math.cos(ang), .4, Math.sin(ang), D);
            POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(.85 * sc);
            cel(c, FEATHER, s.material, accent, fade, true);
        }
        impactBurst(c, f, s, z, u, lit, accent, core, 2.2 * sc, low);
    }

    private static void bladeRain(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                  double reach, double size, double u, double age, float fade, double sc, boolean low) {
        double z = Math.min(reach, reach * .75);
        double rad = Math.max(2.0, Math.min(4.2, size));
        int n = low ? Math.max(4, s.count / 2) : s.count;
        for (int i = 0; i < n; i++) {
            double frac = (u * 1.45 - (i % 3) * .16);
            double fy = 4.2 - Math.clamp(frac, 0, 1) * 4.6;
            double ang = i * 2.39996;
            double rr = rad * Math.sqrt((i + .5) / n);
            f.at(Math.cos(ang) * rr, fy, z + Math.sin(ang) * rr, A);
            f.dir(0, -1, 0, D);
            if (s.variant == 2) drawSpear(c, A, D, ang, .85 * sc, s.material, lit, accent, fade, 1.4);
            else drawSword(c, A, D, ang, .8 * sc, s.material, lit, accent, fade, false);
        }
        f.at(0, 4.1, z, A);
        f.dir(0, 1, 0, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(age * .06).scale(rad * .82);
        glow(RING, fade * .5f, accent, c);
        impactBurst(c, f, s, z, u, lit, accent, core, 2.0 * sc, low);
    }

    private static void helixTwins(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach, .9 + reach * Math.min(1, u * 1.55));
        for (int side = -1; side <= 1; side += 2) {
            double phase = age * .48 + (side > 0 ? 0 : Math.PI);
            double r = .52 * sc;
            f.at(Math.cos(phase) * r, Math.sin(phase) * r, front, A);
            f.dir(-Math.sin(phase) * .18, Math.cos(phase) * .18, 1, D);
            drawSword(c, A, D, phase, 1.0 * sc, s.material, side > 0 ? lit : accent, core, fade, false);
            if (!low) {
                for (int t = 1; t <= 3; t++) {
                    double back = front - t * .55;
                    if (back < .5) break;
                    double p2 = phase - t * .55;
                    f.at(Math.cos(p2) * r, Math.sin(p2) * r, back, B);
                    POSE.origin(B[0], B[1], B[2]).aim(f.f[0], f.f[1], f.f[2]).scale((.22 - t * .04) * sc);
                    glow(ORB, fade * (.7f - t * .15f), side > 0 ? core : accent, c);
                }
            }
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 1.65 * sc, low);
    }

    private static void wingedCharge(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                     double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach, .9 + reach * Math.min(1, u * 1.7));
        f.at(0, 0, front, A);
        f.dir(0, 0, 1, D);
        drawSpear(c, A, D, age * .15, 1.15 * sc, s.material, lit, accent, fade, 1.9);
        for (int side = -1; side <= 1; side += 2) {
            f.at(side * .85 * sc, .25 * sc, front - .7, B);
            f.dir(side * .35, .15, 1, D);
            POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).roll(side * .4).scale(1.15 * sc);
            cel(c, CRESCENT, s.material, accent, fade, true);
            glow(CRESCENT, fade * .5f, core, c);
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 1.8 * sc, low);
    }

    private static void crystalWard(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                    double u, double age, float fade, double sc, boolean low) {
        int n = low ? Math.max(2, s.count / 2) : s.count;
        double rad = 1.25 * sc;
        for (int i = 0; i < n; i++) {
            double ang = i * TAU / n + age * .14;
            f.at(Math.cos(ang) * rad, .2 + Math.sin(age * .15 + i) * .15, Math.sin(ang) * rad, A);
            f.dir(Math.cos(ang), 0, Math.sin(ang), D);
            if (s.variant == 2 || s.variant == 5) {
                drawSword(c, A, D, Math.PI * .5, .62 * sc, s.material, lit, accent, fade * .9f, false);
            } else {
                drawShield(c, A, D, ang * .3, .62 * sc, s.material, lit, accent, fade * .9f);
            }
        }
        f.at(0, -.3, 0, A);
        f.dir(0, 1, 0, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(age * .1).scale(rad * 1.1);
        glow(RING, fade * .48f, core, c);
    }

    private static void skyCleave(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                  double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach, reach * .92);
        // Colossal vertical cel blade slash + trailing energy plane
        f.at(0, .35, front * .55, A);
        f.dir(0, 0, 1, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(s.variant == 1 ? .6 : 0)
                .scale(.14 * sc, 1.9 * sc * Math.min(1, u * 2.2), front * .85);
        cel(c, SLAB, s.material, lit, fade * .88f, true);
        glow(SLAB, fade * .55f, core, c);
        f.at(0, .35, Math.min(reach, .9 + reach * Math.min(1, u * 1.5)), B);
        f.dir(0, -.25, 1, D);
        drawSword(c, B, D, s.variant == 1 ? .6 : 0, 1.28 * sc, s.material, core, accent, fade, true);
        if (!low) {
            Step33Shapes.risingPuff(c, s.puff, lit, true, B[0], B[1], B[2], .6 * sc, age * .2, fade * .7f);
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 2.2 * sc, low);
    }

    private static void starGlaive(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach, .9 + reach * Math.min(1, u * 1.7));
        f.at(0, 0, front, A);
        f.dir(0, 0, 1, D);
        drawSpear(c, A, D, age * .22, 1.18 * sc, s.material, lit, accent, fade, 2.3 + (s.variant == 4 ? 1.2 : 0));
        int rings = low ? 1 : 3;
        for (int i = 0; i < rings; i++) {
            double z = Math.max(.6, front - .8 - i * 1.3);
            f.at(0, 0, z, B);
            POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).roll(age * .2 + i).scale((.55 + i * .22) * sc);
            glow(RING, fade * (.72f - i * .16f), i == 0 ? core : accent, c);
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 1.85 * sc, low);
    }

    private static void crescentSever(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                      double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach, 1.1 + reach * Math.min(1, u * 1.65));
        int blades = low ? 1 : s.count;
        for (int i = 0; i < blades; i++) {
            double z = front - i * .65;
            double roll = (s.variant == 1 ? -.18 : s.variant == 3 ? .65 : .15) + i * .55;
            f.at(0, 0, Math.max(.8, z), A);
            f.dir(0, 0, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(roll).scale((2.05 - i * .25) * sc);
            cel(c, CRESCENT, s.material, i == 0 ? lit : accent, fade, true);
            glow(CRESCENT, fade * .52f, core, c);
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 1.75 * sc, low);
    }

    private static void shieldWall(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double u, double age, float fade, double sc, boolean low) {
        int n = low ? Math.min(3, s.count) : s.count;
        double pop = Math.min(1, u * 3.0);
        for (int i = 0; i < n; i++) {
            double frac = n == 1 ? 0 : (i / (double) (n - 1) - .5);
            double ang = frac * (n >= 4 ? 1.55 : .95);
            double dist = (n == 1 ? 1.55 : 1.75) * sc;
            f.at(Math.sin(ang) * dist, -.05 + (i % 2) * .08, Math.cos(ang) * dist, A);
            f.dir(Math.sin(ang), 0, Math.cos(ang), D);
            drawShield(c, A, D, 0, (.85 + .22 * pop) * sc, s.material, lit, accent, fade);
        }
        f.at(0, -.05, 1.65 * sc, B);
        f.dir(0, 0, 1, D);
        POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).roll(age * .06).scale(1.4 * sc);
        glow(RING, fade * .42f, core, c);
    }

    private static void shieldBash(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach * .85, .85 + reach * .72 * Math.min(1, u * 1.9));
        f.at(0, -.05, front, A);
        f.dir(0, 0, 1, D);
        drawShield(c, A, D, 0, 1.15 * sc, s.material, lit, accent, fade);
        if (!low && s.count > 1) {
            f.at(0, -.05, front - .35, B);
            drawShield(c, B, D, Math.PI * .25, .95 * sc, s.material, accent, core, fade * .75f);
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 1.85 * sc, low);
    }

    private static void spikeLane(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                  double reach, double u, double age, float fade, double sc, boolean low) {
        int count = low ? 3 : 5;
        double front = Math.min(reach, reach * Math.min(1, u * 1.6));
        for (int i = 0; i < count; i++) {
            double z = 1.2 + (front - 1.2) * (i / (double) Math.max(1, count - 1));
            double rise = Math.clamp((u * 2.1 - i * .18), 0, 1);
            if (rise <= .05) continue;
            f.at((i % 2 == 0 ? 1 : -1) * .18, -.55 + rise * .75, z, A);
            f.dir(0, .65, .75, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale((.95 + rise * .55) * sc);
            cel(c, SPIKE, s.material, i == count - 1 ? core : lit, fade, true);
            glow(SPIKE, fade * .42f, accent, c);
            if (s.variant == 2 && !low && i > 0) {
                f.at(0, 0, z - .9, B);
                Step41Shapes.crackle(c, B, A, (long) age + i * 5L, fade * .85f, low);
            }
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 1.9 * sc, low);
    }

    private static void hammerSlam(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double reach, double u, double age, float fade, double sc, boolean low) {
        double z = Math.min(reach, Math.max(2.0, reach * .58));
        double swing = Math.min(1, u * 2.1);
        double pitch = -1.35 + swing * 2.1;
        double y = Math.cos(pitch) * 1.8 - .2;
        f.at(0, y, z, A);
        f.dir(0, Math.sin(pitch) * .9, Math.cos(pitch) * .45 + .2, D);
        if (s.variant == 3) {
            // Greatsword descent variant
            drawSword(c, A, D, 0, 1.38 * sc, s.material, lit, accent, fade, true);
        } else {
            // Giant war-hammer / mace head + spikes + shaft
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale((1.15 + .2 * swing) * sc);
            cel(c, MACE_HEAD, s.material, lit, fade, true);
            glow(MACE_HEAD, fade * .35f, accent, c);
            POSE.origin(A[0], A[1] + .55 * sc, A[2]).aim(0, 1, 0).scale(.09 * sc, .09 * sc, 2.0 * sc);
            cel(c, SHAFT, Materials.IRON, accent, fade, true);
            int spikes = low ? 3 : 6;
            for (int i = 0; i < spikes; i++) {
                double ang = i * TAU / spikes + age * .08;
                f.at(Math.cos(ang) * .42 * sc, y + .05, z + Math.sin(ang) * .42 * sc, B);
                f.dir(Math.cos(ang), 0, Math.sin(ang), C);
                POSE.origin(B[0], B[1], B[2]).aim(C[0], C[1], C[2]).scale(.65 * sc);
                cel(c, SPIKE, Materials.IRON, accent, fade, true);
            }
        }
        impactBurst(c, f, s, z, u, lit, accent, core, 2.3 * sc, low);
    }

    private static void radialBlades(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                     double size, double u, double age, float fade, double sc, boolean low) {
        int n = low ? 4 : s.count;
        double r = (.7 + Math.max(2.6, size) * Math.min(1, u * 1.45)) * sc;
        for (int i = 0; i < n; i++) {
            double ang = i * TAU / n + age * .1;
            f.at(Math.cos(ang) * r, .15 + Math.sin(ang * 2) * .25, Math.sin(ang) * r, A);
            f.dir(Math.cos(ang), 0, Math.sin(ang), D);
            drawSword(c, A, D, ang, .92 * sc, s.material, i % 2 == 0 ? lit : accent, core, fade, false);
        }
        f.at(0, .05, 0, A);
        f.dir(0, 1, 0, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(r);
        glow(RING, fade * .5f, accent, c);
    }

    private static void crossCut(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                 double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach, 1.0 + reach * Math.min(1, u * 1.65));
        for (int side = -1; side <= 1; side += 2) {
            f.at(side * .25 * (1 - Math.min(1, u * 2.0)), 0, front, A);
            f.dir(0, 0, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(side * .78).scale(1.85 * sc);
            cel(c, CRESCENT, s.material, side > 0 ? lit : accent, fade, true);
            glow(CRESCENT, fade * .5f, core, c);
            if (!low) {
                f.at(side * .55 * sc, side * -.35 * sc, front - .35, B);
                drawSword(c, B, D, side * .78, .9 * sc, s.material, lit, accent, fade, false);
            }
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 1.85 * sc, low);
    }

    private static void axeSweep(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                 double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach * .6, 2.2);
        double ang = -1.6 + 3.2 * Math.min(1, u * 1.65);
        double x = Math.sin(ang) * front, z = Math.cos(ang) * front + .8;
        f.at(x, .1, z, A);
        f.dir(Math.sin(ang), 0, Math.cos(ang), D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(1.57).scale(1.65 * sc);
        cel(c, AXE_HEAD, s.material, lit, fade, true);
        glow(AXE_HEAD, fade * .42f, accent, c);
        f.at(x * .5, .1, z * .5 + .4, B);
        f.dir(x, 0, z - .8, D);
        POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(.08 * sc, .08 * sc, front * 1.15);
        cel(c, SHAFT, Materials.IRON, accent, fade, true);
        impactBurst(c, f, s, Math.max(1.8, front), u, lit, accent, core, 2.0 * sc, low);
    }

    private static void sawWheel(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                 double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach, 1.2 + reach * Math.min(1, u * 1.45));
        int n = low ? 4 : s.count;
        double wheelR = 1.25 * sc;
        for (int i = 0; i < n; i++) {
            double ang = i * TAU / n + age * .55;
            f.at(0, Math.sin(ang) * wheelR + .25, front + Math.cos(ang) * wheelR, A);
            f.dir(0, Math.cos(ang), -Math.sin(ang), D);
            drawSword(c, A, D, 1.57, .78 * sc, s.material, lit, accent, fade, false);
        }
        f.at(0, .25, front, B);
        f.dir(1, 0, 0, D);
        POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(wheelR * .95);
        glow(RING, fade * .58f, accent, c);
        impactBurst(c, f, s, front, u, lit, accent, core, 1.9 * sc, low);
    }

    private static void bladeWhip(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                  double reach, double u, double age, float fade, double sc, boolean low) {
        int segs = low ? 5 : Math.max(6, s.count);
        double front = Math.min(reach, reach * Math.min(1, u * 1.65));
        for (int i = 0; i < segs; i++) {
            double t = (i + 1) / (double) segs;
            double x = Math.sin(t * Math.PI * 2.2 - age * .5) * (.75 * t + .2) * sc;
            double y = Math.cos(t * Math.PI * 1.4 - age * .35) * .35 * sc;
            double z = .6 + (front - .6) * t;
            f.at(x, y, z, A);
            f.dir(Math.cos(t * Math.PI * 2.2) * .35, 0, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(i * .7).scale((.26 + .16 * t) * sc);
            cel(c, i == segs - 1 ? SPEAR_HEAD : SHARD, s.material, i == segs - 1 ? core : lit, fade, true);
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 1.6 * sc, low);
    }

    private static void elementWave(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                    double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach, 1.0 + reach * Math.min(1, u * 1.55));
        if (s.pose == PoseHint.GUARD) {
            crystalWard(c, f, s, lit, accent, core, u, age, fade, sc, low);
        } else {
            f.at(0, 0, front, A);
            f.dir(0, 0, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(s.variant == 3 ? .5 : 0).scale(1.65 * sc);
            cel(c, CRESCENT, s.material, lit, fade, true);
            glow(CRESCENT, fade * .48f, core, c);
            int n = low ? 2 : Math.min(5, s.count);
            for (int i = 0; i < n; i++) {
                double spread = (i - (n - 1) * .5) * .55 * sc;
                f.at(spread, Math.sin(age * .4 + i) * .25, Math.max(.7, front - i * .35), B);
                if (s.variant == 3) {
                    POSE.origin(B[0], B[1], B[2]).aim(f.f[0], f.f[1], f.f[2]).roll(age * .35 + i).scale(.95 * sc);
                    cel(c, PETAL, s.material, i % 2 == 0 ? lit : accent, fade, true);
                } else {
                    Step33Shapes.risingPuff(c, s.puff, lit, i % 2 == 0, B[0], B[1], B[2], .48 * sc, age * .25, fade * .9f);
                }
                if (s.variant == 2 && !low && i > 0) {
                    f.at(0, .1, Math.max(.5, front - 1.2), C);
                    Step41Shapes.crackle(c, C, B, (long) age + i * 3L, fade * .8f, low);
                }
            }
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 1.75 * sc, low);
    }

    private static void evadeParry(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double u, double age, float fade, double sc, boolean low) {
        for (int i = 0; i < (low ? 1 : 2); i++) {
            f.at((i == 0 ? -.4 : .4) * sc, .05, .9 - i * .5, A);
            f.dir(0, .1, 1, D);
            drawSword(c, A, D, i == 0 ? -.6 : .6, .72 * sc, s.material, lit, accent, fade * .85f, false);
        }
        f.at(0, -.25, -.4 * u, B);
        f.dir(0, 0, 1, D);
        POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale((.85 + .6 * u) * sc);
        glow(RING, fade * .58f, core, c);
    }

    private static void sabreFeint(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach * .85, 1.1 + reach * .6 * Math.min(1, u * 1.75));
        int arcs = low ? 1 : Math.min(2, s.count);
        for (int i = 0; i < arcs; i++) {
            f.at((i == 0 ? -.18 : .22) * sc, .05, front - i * .35, A);
            f.dir(0, 0, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll((i == 0 ? .55 : -.65) + s.variant * .25).scale(1.5 * sc);
            cel(c, CRESCENT, s.material, i == 0 ? lit : accent, fade, true);
            glow(CRESCENT, fade * .48f, core, c);
        }
        f.at(0, .05, front, B);
        f.dir(0, 0, 1, D);
        drawSword(c, B, D, .3 + s.variant * .4, .95 * sc, s.material, lit, accent, fade, false);
        impactBurst(c, f, s, front, u, lit, accent, core, 1.5 * sc, low);
    }

    // ---- Part 8 Requip unique silhouettes (11 spells; dagger_recall left for Claude) ----

    /** Tall planted knight standard with fluttering swallowtail pennant, cross finial, and rally rings. */
    private static void knightBanner(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                     double u, double age, float fade, double sc, boolean low) {
        double drop = Math.min(1.0, u * 2.4);
        double py = -.85 + (1 - drop) * 1.2;
        f.at(.55 * sc, py + 1.35 * sc, .75, A);
        f.dir(0, 1, 0, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.07 * sc, .07 * sc, 2.7 * sc);
        cel(c, SHAFT, Materials.IRON, lit, fade, true);
        // Gold cross finial at peak
        f.at(.55 * sc, py + 2.7 * sc, .75, B);
        POSE.origin(B[0], B[1], B[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.45 * sc);
        cel(c, STAR4, s.material, core, fade, true);
        glow(STAR4, fade * .6f, lit, c);
        // Two-segment fluttering crimson pennant banner
        for (int seg = 0; seg < 2; seg++) {
            double flutter = Math.sin(age * .45 - seg * 1.1) * (.08 + seg * .07);
            f.at((.55 + .48 + seg * .55) * sc, py + 2.05 * sc, .75 + flutter, C);
            POSE.origin(C[0], C[1], C[2]).aim(f.f[0], f.f[1], f.f[2]).roll(flutter * 1.2).scale((.58 - seg * .12) * sc, (.42 - seg * .06) * sc, .05 * sc);
            cel(c, SLAB, Materials.STEEL, seg == 0 ? accent : lit, fade, true);
        }
        // Rising rally ring expanding around allies (no warning circle: vertical crest shimmer).
        double r = (1.1 + u * 2.2) * sc;
        f.at(0, -.55 + u * .9, 0, B);
        f.dir(0, 1, 0, D);
        POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(r);
        glow(RING, fade * .48f, lit, c);
        if (!low) {
            Step33Shapes.risingPuff(c, s.puff, lit, true, B[0], B[1], B[2], .42 * sc, age * .2, fade * .75f);
        }
    }

    /** Spiked iron flail head sweeping out along the outer edge of its radius on chain links. */
    private static void chainFlail(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double size, double u, double age, float fade, double sc, boolean low) {
        double orbit = Math.max(2.6, Math.min(4.8, size * .85));
        double sweep = u * TAU * 1.35;
        double hx = Math.cos(sweep) * orbit, hz = Math.sin(sweep) * orbit;
        int links = low ? 4 : Math.max(6, s.count);
        for (int i = 1; i < links; i++) {
            double t = i / (double) links;
            f.at(hx * t, .15 + Math.sin(t * Math.PI) * -.15, hz * t, A);
            f.dir(hx, 0, hz, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(i * .9).scale(.14 * sc, .14 * sc, .28 * sc);
            cel(c, RING, s.material, i % 2 == 0 ? lit : Materials.darken(lit, .72f), fade, true);
        }
        f.at(hx, .15, hz, B);
        f.dir(hx, 0, hz, D);
        POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).roll(age * .45).scale(.95 * sc);
        cel(c, MACE_HEAD, s.material, lit, fade, true);
        glow(MACE_HEAD, fade * .4f, accent, c);
        int spikes = low ? 3 : 6;
        for (int i = 0; i < spikes; i++) {
            double ang = i * TAU / spikes + age * .3;
            f.dir(Math.cos(ang), Math.sin(ang) * .45, Math.sin(ang), D);
            POSE.origin(B[0] + D[0] * .32 * sc, B[1] + D[1] * .32 * sc, B[2] + D[2] * .32 * sc)
                    .aim(D[0], D[1], D[2]).scale(.62 * sc);
            cel(c, SPIKE, Materials.IRON, accent, fade, true);
        }
        if (!low && u > .35) {
            Step33Shapes.risingPuff(c, s.puff, accent, false, B[0], B[1], B[2], .48 * sc, age * .25, fade * .8f);
        }
    }

    /** Iaido scabbard stance with a gleaming coiled draw-cut crescent ready to counter melee hits. */
    private static void iaidoDraw(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                  double u, double age, float fade, double sc, boolean low) {
        // Slanted sheath resting across the hip/left side
        f.at(-.52 * sc, -.15, .55, A);
        f.dir(-.35, -.12, .92, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.12 * sc, .08 * sc, 1.55 * sc);
        cel(c, SLAB, Materials.IRON, accent, fade, true);
        // Quick silver draw flash snapping diagonally across the front
        double slash = Math.min(1.0, u * 2.1);
        f.at(-.25 + .6 * slash, -.05 + .15 * slash, 1.05, B);
        f.dir(0, 0, 1, D);
        POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).roll(-.55 + slash * .4).scale((1.15 + .45 * slash) * sc);
        cel(c, CRESCENT, s.material, lit, fade * .95f, true);
        glow(CRESCENT, fade * .55f, core, c);
        if (!low) {
            f.at(-.3 * sc, -.05, .8, C);
            POSE.origin(C[0], C[1], C[2]).aim(f.f[0], f.f[1], f.f[2]).roll(age * .2).scale(.45 * sc);
            glow(STAR4, fade * .68f, core, c);
        }
    }

    /** Needle-rigid diamond estoc driving straight forward through shattered guard rings. */
    private static void estocPierce(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                    double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach * 1.15, 1.2 + reach * Math.min(1, u * 1.85));
        f.at(0, .05, front, A);
        f.dir(0, 0, 1, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.08 * sc, .08 * sc, 2.5 * sc);
        cel(c, SPEAR_HEAD, s.material, lit, fade, true);
        glow(SPEAR_HEAD, fade * .5f, core, c);
        // Shattering armor ring shards flying outward where it breaks guard
        int rings = low ? 2 : 3;
        for (int i = 0; i < rings; i++) {
            double z = 1.0 + i * (front - 1.0) / Math.max(1, rings);
            f.at(0, .05, z, B);
            POSE.origin(B[0], B[1], B[2]).aim(f.f[0], f.f[1], f.f[2]).roll(age * .3 + i).scale((.45 + u * .55) * sc);
            glow(RING, fade * (.55f - i * .1f), accent, c);
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 1.55 * sc, low);
    }

    /** Massive broad flat-tipped executioner greatsword chopping vertically down into stone dust. */
    private static void executionerCleave(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                          double reach, double u, double age, float fade, double sc, boolean low) {
        double swing = Math.min(1.0, u * 2.2);
        double pitch = -1.25 + swing * 2.45;
        double front = Math.min(reach, 2.5);
        f.at(0, Math.cos(pitch) * 1.35 * sc + .3, front * .75 + Math.sin(pitch) * .9 * sc, A);
        f.dir(0, -Math.sin(pitch), Math.cos(pitch), D);
        drawSword(c, A, D, 1.57, 1.45 * sc, s.material, lit, accent, fade, true);
        // Heavy crimson edge glow & downward impact slab
        if (swing > .7) {
            double hit = Math.min(1.0, (u - .25) / .65);
            f.at(0, -.55, front, B);
            f.dir(0, 1, 0, D);
            POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale((.8 + hit * 1.8) * sc);
            glow(RING, (float) ((1 - hit * .6) * fade * .65), accent, c);
            if (!low) {
                for (int i = -1; i <= 1; i++) {
                    f.at(i * .65 * sc, -.35 + hit * .35, front, C);
                    Step33Shapes.risingPuff(c, s.puff, accent, i == 0, C[0], C[1], C[2], .52 * sc, age * .25, fade * .85f);
                }
            }
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 2.2 * sc, low);
    }

    /** Conical tournament vamplate + long striped jousting lance charging straight ahead with wind cones. */
    private static void joustLance(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach, 1.6 + reach * .65 * Math.min(1, u * 1.6));
        f.at(0, .05, front, A);
        f.dir(0, 0, 1, D);
        drawSpear(c, A, D, 0, 1.45 * sc, s.material, lit, accent, fade, 2.6);
        // Conical crimson/gold vamplate guard ring behind tip
        f.at(0, .05, Math.max(.8, front - 1.5 * sc), B);
        POSE.origin(B[0], B[1], B[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.58 * sc, .58 * sc, .32 * sc);
        cel(c, MACE_HEAD, Materials.IRON, accent, fade, true);
        if (!low) {
            for (int i = 0; i < 2; i++) {
                f.at(0, .05, Math.max(.9, front - .8 - i * .9), C);
                POSE.origin(C[0], C[1], C[2]).aim(f.f[0], f.f[1], f.f[2]).roll(age * .4 + i).scale((.65 + i * .3) * sc);
                glow(RING, fade * (.52f - i * .15f), core, c);
            }
        }
        impactBurst(c, f, s, front, u, lit, accent, core, 1.8 * sc, low);
    }

    /** Tall rounded siege pavise tower shield with cross-bracing and 3 glowing pip gems matching hits: 3. */
    private static void paviseWall(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double u, double age, float fade, double sc, boolean low) {
        double rise = Math.min(1.0, u * 2.5);
        f.at(0, -.15 + (1 - rise) * -.45, 1.25, A);
        f.dir(0, 0, 1, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(1.38 * sc, 1.55 * sc, 1.15 * sc);
        cel(c, KITE_SHIELD, s.material, lit, fade, true);
        // Vertical iron rib & crimson heraldic chevron bar
        f.at(0, -.15, 1.38, B);
        POSE.origin(B[0], B[1], B[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.14 * sc, 1.55 * sc, .08 * sc);
        cel(c, SLAB, Materials.IRON, accent, fade, true);
        f.at(0, .05, 1.4, B);
        POSE.origin(B[0], B[1], B[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.82 * sc, .14 * sc, .08 * sc);
        cel(c, SLAB, Materials.IRON, accent, fade, true);
        // Three floating shield-pip gems above the top rim (hits: 3)
        for (int i = -1; i <= 1; i++) {
            f.at(i * .42 * sc, .98 * sc + Math.sin(age * .35 + i) * .06, 1.25, C);
            POSE.origin(C[0], C[1], C[2]).aim(f.f[0], f.f[1], f.f[2]).roll(age * .25).scale(.22 * sc);
            cel(c, SHARD, Materials.STAR, core, fade, true);
            glow(SHARD, fade * .6f, lit, c);
        }
    }

    /** Ornate swept-hilt rapier executing a salute arc then a laser-thin Z-feint pinpoint thrust. */
    private static void rapierSalute(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                     double reach, double u, double age, float fade, double sc, boolean low) {
        double phase = Math.min(1.0, u * 1.9);
        double front = Math.min(reach, 1.2 + reach * .72 * phase);
        double flick = phase < .4 ? Math.sin(phase / .4 * Math.PI) * .45 : 0;
        f.at(flick * .5, .1 + flick * .4, front, A);
        f.dir(-flick * .25, flick * .2, 1, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.05 * sc, .05 * sc, 2.35 * sc);
        cel(c, SPEAR_HEAD, s.material, lit, fade, true);
        // Bell guard cup in gold
        f.at(flick * .5 - D[0] * .9, .1 + flick * .4 - D[1] * .9, Math.max(.7, front - .95), B);
        POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(.28 * sc);
        cel(c, ORB, Materials.CELESTIAL, accent, fade, true);
        // Pinpoint tip spark
        f.at(flick * .5, .1 + flick * .4, front + .6, C);
        POSE.origin(C[0], C[1], C[2]).aim(f.f[0], f.f[1], f.f[2]).roll(age * .45).scale(.48 * sc);
        glow(STAR4, fade * .85f, core, c);
        if (!low) impactBurst(c, f, s, front, u, lit, accent, core, 1.25 * sc, false);
    }

    /** Heavy notched parrying dagger/swordbreaker angled diagonally to catch incoming blades. */
    private static void swordbreakerParry(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                          double u, double age, float fade, double sc, boolean low) {
        f.at(.1, .08, 1.15, A);
        f.dir(-.42, .55, .72, D);
        drawSword(c, A, D, .4, 1.1 * sc, s.material, lit, accent, fade, false);
        // Comb-like catching notches along the blade spine
        for (int i = 0; i < (low ? 2 : 3); i++) {
            double t = -.35 + i * .35;
            f.at(.1 + t * .28, .08 + t * .32, 1.15 + t * .3, B);
            POSE.origin(B[0], B[1], B[2]).aim(f.r[0], f.r[1], f.r[2]).scale(.18 * sc, .08 * sc, .08 * sc);
            cel(c, SLAB, Materials.IRON, accent, fade, true);
        }
        // Deflection sparks radiating off the notched edge
        double pulse = .55 + .45 * Math.sin(age * .7);
        f.at(.0, .2, 1.25, C);
        POSE.origin(C[0], C[1], C[2]).aim(f.f[0], f.f[1], f.f[2]).roll(age * .4).scale((.6 + .35 * pulse) * sc);
        glow(STAR5, fade * .55f, accent, c);
    }

    /** Two floating crossed scabbard sheaths flanking the shoulders that snap inward to intercept shots. */
    private static void twinScabbards(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                      double u, double age, float fade, double sc, boolean low) {
        double snap = Math.sin(u * Math.PI) * .28;
        for (int side = -1; side <= 1; side += 2) {
            f.at(side * (.78 - snap) * sc, .12 + Math.sin(age * .35 + side) * .08, .92, A);
            f.dir(side * -.25, .15, .95, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.16 * sc, .11 * sc, 1.65 * sc);
            cel(c, SLAB, s.material, lit, fade, true);
            // Gold chape tip cap
            f.at(side * (.78 - snap) * sc + D[0] * .78 * sc, .12 + D[1] * .78 * sc, .92 + D[2] * .78 * sc, B);
            POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(.2 * sc);
            cel(c, SHARD, Materials.CELESTIAL, accent, fade, true);
            if (!low) glow(SHARD, fade * .48f, core, c);
        }
    }

    /** Tall iron-shod quarterstaff planting diagonally beneath the caster's vault with green wind rings. */
    private static void vaultStaff(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double u, double age, float fade, double sc, boolean low) {
        double tilt = -.45 + u * .9;
        f.at(0, -.35 + u * .5, .45 - u * .65, A);
        f.dir(0, Math.cos(tilt), Math.sin(tilt), D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.075 * sc, .075 * sc, 2.4 * sc);
        cel(c, SHAFT, s.material, lit, fade, true);
        // Iron ferrules on both ends
        for (int end = -1; end <= 1; end += 2) {
            POSE.origin(A[0] + D[0] * end * 1.1 * sc, A[1] + D[1] * end * 1.1 * sc, A[2] + D[2] * end * 1.1 * sc)
                    .aim(D[0], D[1], D[2]).scale(.14 * sc);
            cel(c, ORB, Materials.IRON, accent, fade, true);
        }
        // Upward spring rings propelling the dodge vault
        for (int i = 0; i < (low ? 1 : 2); i++) {
            f.at(0, -.7 + u * (.9 + i * .45), -.2 * i, B);
            f.dir(0, 1, 0, D);
            POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale((.7 + u * .8 - i * .15) * sc);
            glow(RING, fade * (.55f - i * .18f), accent, c);
        }
    }

    // ---- Low-level cel/outline/glow helpers ----

    /** The star meshes are as thick as they are wide: scaled evenly they show up as white boxes and panes, not sparkles. */
    private static void thin(FxMesh mesh) {
        if (mesh == STAR4 || mesh == STAR5) POSE.sz = Math.min(POSE.sz, .1 * POSE.sx);
    }

    private static void cel(FxCanvas c, FxMesh mesh, Material mat, int rgb, float alpha, boolean ink) {
        thin(mesh);
        float a = Math.min(alpha, mat.alpha());
        if (a <= .02f) return;
        boolean clear = a < .999f;
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(a, rgb),
                Materials.argb(a, Materials.darken(rgb, .56f)), c.light(),
                clear ? c.translucent() : c.solid());
        if (ink && a > .42f) {
            MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, c.ink());
        }
    }

    private static void glow(FxMesh mesh, float alpha, int rgb, FxCanvas c) {
        thin(mesh);
        if (alpha > .015f) MeshFx.glow(mesh, POSE, Materials.argb(Math.min(1f, alpha), rgb), c.glow());
    }
}
