package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

import java.util.Map;

/**
 * Phase 4 Part 7: Unique cel-shaded 3D beast silhouettes &amp; motions for every Beast Soul
 * ({@code beast}) spell (147/147 spells, preset id = move id). Built exclusively from the
 * shared toolkit ({@link FxPose}, {@link MeshFx}, {@link Primitives}, {@link Materials},
 * {@link Step33Shapes#risingPuff}, {@link Step41Shapes#crackle}): two-tone cel bodies, dark ink
 * outlines, bright cores, 4 beats (wind-up gathering, release flash, distinct travel/active
 * motion, impact with short linger).
 *
 * <p>No warning circles, no vanilla particles, no terrain edits, modest non-Lost scale,
 * zero per-frame mesh allocations, respects {@code low} quality for Step 3.14 load budgets.
 */
public final class BeastShapes {
    private BeastShapes() {}

    private static final double TAU = Math.PI * 2;
    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], C = new double[3], D = new double[3];

    // Cached low-poly cel primitives (zero per-frame allocation).
    private static final FxMesh CLAW = Primitives.crescent(.48, 1.05, .26, .06, 8);
    private static final FxMesh FANG = Primitives.lance(.85, .17, 5, .12);
    private static final FxMesh HORN = Primitives.lance(1.25, .22, 6, .18);
    private static final FxMesh FIST = Primitives.slab(.68, .62, .72);
    private static final FxMesh BOULDER = Primitives.sphere(.62, 1);
    private static final FxMesh PLATE = Primitives.slab(.78, .92, .14);
    private static final FxMesh TAIL_SEG = Primitives.prism(6, .95);
    private static final FxMesh BLADE = Primitives.blade(1.75, .24, .07);
    private static final FxMesh WING = Primitives.petal(1.25, .52, .06);
    private static final FxMesh SHARD = Primitives.crystal(.65, .22, 4);
    private static final FxMesh RING = Primitives.ring(1, .065, 20, 4);
    private static final FxMesh STAR4 = Primitives.star(4, .36);
    private static final FxMesh ORB = Primitives.sphere(1, 1);
    private static final FxMesh SLAB = Primitives.slab(1, 1, 1);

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
            e("badger_dig_slash", "claw_rake", Materials.EARTH, 0x6A625A, 0xC8A87A, "iron", PoseHint.SLASH, 7, 1.19, 1),
            e("badger_full", "full_erupt", Materials.EARTH, 0x6A625A, 0xC8A87A, "iron", PoseHint.OVERHEAD, 3, 1.01, 3),
            e("badger_full_burrow_rush", "claw_rake", Materials.EARTH, 0x6A625A, 0xC8A87A, "iron", PoseHint.SLASH, 7, 1.01, 2),
            e("badger_full_claw_flurry", "claw_rake", Materials.EARTH, 0x6A625A, 0xC8A87A, "iron", PoseHint.SLASH, 4, 0.97, 1),
            e("badger_full_earth_toss", "boulder_hurl", Materials.EARTH, 0x6A625A, 0xC8A87A, "iron", PoseHint.OVERHEAD, 7, 1.06, 3),
            e("badger_full_stubborn_hide", "hide_plates", Materials.EARTH, 0x6A625A, 0xC8A87A, "iron", PoseHint.GUARD, 3, 0.92, 2),
            e("badger_partial", "partial_shift", Materials.EARTH, 0x6A625A, 0xC8A87A, "iron", PoseHint.CHARGE, 4, 1.01, 0),
            e("beast_arm_bear", "fist_slam", Materials.BEAST, 0x7A5230, 0xE6C27A, "iron", PoseHint.OVERHEAD, 3, 1.19, 2),
            e("beast_arm_black_bull", "fist_slam", Materials.BEAST, 0x3A3030, 0xE6C27A, "iron", PoseHint.OVERHEAD, 6, 1.19, 1),
            e("beast_arm_claw", "claw_rake", Materials.BEAST, 0x7A5230, 0xE6C27A, "iron", PoseHint.SLASH, 3, 1.06, 3),
            e("beast_arm_horn_charge", "horn_charge", Materials.BEAST, 0x7A5230, 0xE6C27A, "iron", PoseHint.THRUST, 4, 1.1, 3),
            e("beast_arm_iron_bull", "partial_shift", Materials.BEAST, 0x7A5230, 0xE6C27A, "iron", PoseHint.CHARGE, 5, 1.15, 3),
            e("beast_arm_jet_black_sword", "beast_blade", Materials.BEAST, 0x7A5230, 0xE6C27A, "iron", PoseHint.SLASH, 6, 1.01, 3),
            e("beast_arm_pounce", "beast_leap", Materials.BEAST, 0x7A5230, 0xE6C27A, "iron", PoseHint.EVADE, 7, 0.97, 1),
            e("beast_arm_scale_bull", "fist_slam", Materials.BEAST, 0x7A5230, 0xE6C27A, "iron", PoseHint.OVERHEAD, 6, 1.01, 0),
            e("beast_arm_shell", "hide_plates", Materials.BEAST, 0x7A5230, 0xE6C27A, "iron", PoseHint.GUARD, 4, 1.1, 1),
            e("beast_arm_stone_bull", "fist_slam", Materials.BEAST, 0x7A5230, 0xE6C27A, "iron", PoseHint.OVERHEAD, 5, 1.06, 2),
            e("beast_arm_tail_sweep", "tail_sweep", Materials.BEAST, 0x7A5230, 0xE6C27A, "iron", PoseHint.SLASH, 3, 1.06, 1),
            e("beast_pounce", "beast_leap", Materials.BEAST, 0xC88A4A, 0xE6C27A, "iron", PoseHint.EVADE, 5, 1.1, 3),
            e("beast_soul_charge", "beast_leap", Materials.BEAST, 0x8A5A32, 0xE6C27A, "iron", PoseHint.EVADE, 3, 0.97, 1),
            e("beast_soul_full", "full_erupt", Materials.BEAST, 0x6B4A2A, 0xE6C27A, "iron", PoseHint.OVERHEAD, 7, 1.19, 1),
            e("beast_soul_iron_hide", "hide_plates", Materials.BEAST, 0x9AA0A8, 0xE6C27A, "iron", PoseHint.GUARD, 4, 1.06, 0),
            e("beast_soul_lizardman", "full_erupt", Materials.BEAST, 0x7A5230, 0xE6C27A, "iron", PoseHint.OVERHEAD, 3, 1.1, 1),
            e("beast_soul_rampage", "horn_charge", Materials.BEAST, 0x6B4A2A, 0xE6C27A, "iron", PoseHint.THRUST, 6, 1.06, 0),
            e("beast_soul_roar", "howl_wave", Materials.BEAST, 0xC88A4A, 0xE6C27A, "iron", PoseHint.OVERHEAD, 4, 0.97, 3),
            e("bison_full", "full_erupt", Materials.BEAST, 0x5A4230, 0xD8A860, "iron", PoseHint.OVERHEAD, 7, 1.1, 3),
            e("bison_full_ground_tremor", "fist_slam", Materials.BEAST, 0x5A4230, 0xD8A860, "iron", PoseHint.OVERHEAD, 6, 0.97, 1),
            e("bison_full_herd_charge", "horn_charge", Materials.BEAST, 0x5A4230, 0xD8A860, "iron", PoseHint.THRUST, 7, 1.06, 0),
            e("bison_full_horn_toss", "horn_charge", Materials.BEAST, 0x5A4230, 0xD8A860, "iron", PoseHint.THRUST, 4, 0.92, 0),
            e("bison_full_iron_coat", "hide_plates", Materials.BEAST, 0x5A4230, 0xD8A860, "iron", PoseHint.GUARD, 7, 0.92, 2),
            e("bison_heavy_hide", "hide_plates", Materials.BEAST, 0x5A4230, 0xD8A860, "iron", PoseHint.GUARD, 3, 1.15, 3),
            e("bison_partial", "partial_shift", Materials.BEAST, 0x5A4230, 0xD8A860, "iron", PoseHint.CHARGE, 4, 1.15, 2),
            e("bison_stamp", "fist_slam", Materials.BEAST, 0x5A4230, 0xD8A860, "iron", PoseHint.OVERHEAD, 3, 1.15, 1),
            e("boar_full", "full_erupt", Materials.BEAST, 0x8A5A3A, 0xF0DEC0, "iron", PoseHint.OVERHEAD, 7, 0.92, 1),
            e("boar_full_gore", "horn_charge", Materials.BEAST, 0x8A5A3A, 0xF0DEC0, "iron", PoseHint.THRUST, 3, 1.1, 0),
            e("boar_full_mud_wallow", "thorn_snare", Materials.BEAST, 0x8A5A3A, 0xF0DEC0, "iron", PoseHint.GUARD, 6, 1.01, 2),
            e("boar_full_root_up", "thorn_snare", Materials.BEAST, 0x8A5A3A, 0xF0DEC0, "iron", PoseHint.GUARD, 6, 1.01, 1),
            e("boar_full_stampede", "horn_charge", Materials.BEAST, 0x8A5A3A, 0xF0DEC0, "iron", PoseHint.THRUST, 5, 1.19, 1),
            e("boar_partial", "partial_shift", Materials.BEAST, 0x8A5A3A, 0xF0DEC0, "iron", PoseHint.CHARGE, 5, 1.01, 2),
            e("boar_thick_hide", "hide_plates", Materials.BEAST, 0x8A5A3A, 0xF0DEC0, "iron", PoseHint.GUARD, 3, 1.19, 0),
            e("croc_full", "full_erupt", Materials.LIZARD, 0x4A7A48, 0xA8E078, "ice", PoseHint.OVERHEAD, 6, 1.06, 2),
            e("croc_full_death_roll", "tail_sweep", Materials.LIZARD, 0x4A7A48, 0xA8E078, "ice", PoseHint.SLASH, 6, 1.1, 1),
            e("croc_full_swamp_lunge", "beast_leap", Materials.LIZARD, 0x4A7A48, 0xA8E078, "ice", PoseHint.EVADE, 4, 0.97, 1),
            e("croc_full_tail_sweep", "tail_sweep", Materials.LIZARD, 0x4A7A48, 0xA8E078, "ice", PoseHint.SLASH, 3, 0.92, 2),
            e("croc_full_thick_scales", "hide_plates", Materials.LIZARD, 0x4A7A48, 0xA8E078, "ice", PoseHint.GUARD, 7, 1.01, 3),
            e("croc_jaw_snap", "jaw_snap", Materials.LIZARD, 0x4A7A48, 0xA8E078, "ice", PoseHint.THRUST, 6, 0.97, 1),
            e("croc_partial", "partial_shift", Materials.LIZARD, 0x4A7A48, 0xA8E078, "ice", PoseHint.CHARGE, 4, 1.15, 3),
            e("croc_scale_hide", "hide_plates", Materials.LIZARD, 0x4A7A48, 0xA8E078, "ice", PoseHint.GUARD, 3, 1.01, 1),
            e("feral_vault", "beast_leap", Materials.BEAST, 0xC88A4A, 0xFFF0C8, "wind", PoseHint.EVADE, 3, 0.97, 3),
            e("forest_vulcan_full", "full_erupt", Materials.LIZARD, 0x6A9A4A, 0xB8F080, "wind", PoseHint.OVERHEAD, 6, 0.97, 2),
            e("forest_vulcan_full_root_snare", "thorn_snare", Materials.LIZARD, 0x6A9A4A, 0xB8F080, "wind", PoseHint.GUARD, 7, 1.01, 3),
            e("forest_vulcan_full_thorn_hide", "horn_charge", Materials.LIZARD, 0x6A9A4A, 0xB8F080, "wind", PoseHint.THRUST, 7, 0.92, 2),
            e("forest_vulcan_full_timber_fall", "boulder_hurl", Materials.LIZARD, 0x6A9A4A, 0xB8F080, "wind", PoseHint.OVERHEAD, 4, 0.92, 2),
            e("forest_vulcan_full_wild_howl", "howl_wave", Materials.LIZARD, 0x6A9A4A, 0xB8F080, "wind", PoseHint.OVERHEAD, 5, 1.06, 3),
            e("forest_vulcan_partial", "partial_shift", Materials.LIZARD, 0x6A9A4A, 0xB8F080, "wind", PoseHint.CHARGE, 5, 0.97, 1),
            e("forest_vulcan_rage", "hide_plates", Materials.LIZARD, 0x6A9A4A, 0xB8F080, "wind", PoseHint.GUARD, 5, 0.92, 3),
            e("forest_vulcan_tree_slam", "fist_slam", Materials.LIZARD, 0x6A9A4A, 0xB8F080, "wind", PoseHint.OVERHEAD, 7, 1.15, 1),
            e("goat_full", "full_erupt", Materials.BEAST, 0xC8C0B4, 0xFFF4E0, "white", PoseHint.OVERHEAD, 5, 1.19, 2),
            e("goat_full_cliff_leap", "wing_dive", Materials.BEAST, 0xC8C0B4, 0xFFF4E0, "white", PoseHint.OVERHEAD, 5, 1.01, 1),
            e("goat_full_ram_charge", "horn_charge", Materials.BEAST, 0xC8C0B4, 0xFFF4E0, "white", PoseHint.THRUST, 7, 0.97, 0),
            e("goat_full_rock_kick", "fist_slam", Materials.BEAST, 0xC8C0B4, 0xFFF4E0, "white", PoseHint.OVERHEAD, 3, 0.92, 0),
            e("goat_full_wool_guard", "hide_plates", Materials.BEAST, 0xC8C0B4, 0xFFF4E0, "white", PoseHint.GUARD, 5, 1.15, 2),
            e("goat_horn_butt", "horn_charge", Materials.BEAST, 0xC8C0B4, 0xFFF4E0, "white", PoseHint.THRUST, 5, 1.15, 2),
            e("goat_partial", "partial_shift", Materials.BEAST, 0xC8C0B4, 0xFFF4E0, "white", PoseHint.CHARGE, 3, 0.97, 3),
            e("gorilla_full", "full_erupt", Materials.BEAST, 0x3A3A3A, 0xC0C8D4, "iron", PoseHint.OVERHEAD, 4, 1.15, 2),
            e("gorilla_full_jungle_slam", "fist_slam", Materials.BEAST, 0x3A3A3A, 0xC0C8D4, "iron", PoseHint.OVERHEAD, 5, 1.1, 0),
            e("gorilla_full_knuckle_rush", "fist_slam", Materials.BEAST, 0x3A3A3A, 0xC0C8D4, "iron", PoseHint.OVERHEAD, 4, 0.92, 0),
            e("gorilla_full_rock_hurl", "boulder_hurl", Materials.BEAST, 0x3A3A3A, 0xC0C8D4, "iron", PoseHint.OVERHEAD, 4, 1.06, 1),
            e("gorilla_full_silverback", "hide_plates", Materials.BEAST, 0x3A3A3A, 0xC0C8D4, "iron", PoseHint.GUARD, 3, 1.06, 0),
            e("gorilla_grapple", "fist_slam", Materials.BEAST, 0x3A3A3A, 0xC0C8D4, "iron", PoseHint.OVERHEAD, 3, 1.15, 3),
            e("gorilla_partial", "partial_shift", Materials.BEAST, 0x3A3A3A, 0xC0C8D4, "iron", PoseHint.CHARGE, 4, 1.1, 1),
            e("hyena_full", "full_erupt", Materials.BEAST, 0xA88A58, 0xF0C878, "shadow", PoseHint.OVERHEAD, 4, 0.97, 2),
            e("hyena_full_bone_crunch", "jaw_snap", Materials.BEAST, 0xA88A58, 0xF0C878, "shadow", PoseHint.THRUST, 3, 1.06, 2),
            e("hyena_full_cackle_wave", "howl_wave", Materials.BEAST, 0xA88A58, 0xF0C878, "shadow", PoseHint.OVERHEAD, 5, 1.1, 3),
            e("hyena_full_fleet_paws", "beast_leap", Materials.BEAST, 0xA88A58, 0xF0C878, "shadow", PoseHint.EVADE, 6, 1.06, 1),
            e("hyena_full_pack_lunge", "beast_leap", Materials.BEAST, 0xA88A58, 0xF0C878, "shadow", PoseHint.EVADE, 3, 0.92, 0),
            e("hyena_partial", "partial_shift", Materials.BEAST, 0xA88A58, 0xF0C878, "shadow", PoseHint.CHARGE, 6, 1.01, 1),
            e("hyena_snap_bite", "jaw_snap", Materials.BEAST, 0xA88A58, 0xF0C878, "shadow", PoseHint.THRUST, 5, 1.06, 3),
            e("jackal_full", "full_erupt", Materials.BEAST, 0xC89858, 0xFFE098, "fire", PoseHint.OVERHEAD, 3, 1.01, 0),
            e("jackal_full_desert_step", "beast_leap", Materials.BEAST, 0xC89858, 0xFFE098, "fire", PoseHint.EVADE, 3, 0.97, 0),
            e("jackal_full_howl", "howl_wave", Materials.BEAST, 0xC89858, 0xFFE098, "fire", PoseHint.OVERHEAD, 7, 0.97, 3),
            e("jackal_full_sand_dash", "beast_leap", Materials.BEAST, 0xC89858, 0xFFE098, "fire", PoseHint.EVADE, 3, 1.15, 1),
            e("jackal_full_snap_volley", "jaw_snap", Materials.BEAST, 0xC89858, 0xFFE098, "fire", PoseHint.THRUST, 6, 1.1, 3),
            e("jackal_partial", "partial_shift", Materials.BEAST, 0xC89858, 0xFFE098, "fire", PoseHint.CHARGE, 4, 1.01, 1),
            e("jackal_quick_fang", "jaw_snap", Materials.BEAST, 0xC89858, 0xFFE098, "fire", PoseHint.THRUST, 5, 1.15, 0),
            e("lynx_full", "full_erupt", Materials.ANIMAL, 0xC8B098, 0xB8ECFF, "ice", PoseHint.OVERHEAD, 5, 1.01, 2),
            e("lynx_full_claw_dance", "claw_rake", Materials.ANIMAL, 0xC8B098, 0xB8ECFF, "ice", PoseHint.SLASH, 7, 1.15, 3),
            e("lynx_full_frost_fur", "hide_plates", Materials.ANIMAL, 0xC8B098, 0xB8ECFF, "ice", PoseHint.GUARD, 4, 1.1, 1),
            e("lynx_full_keen_lock", "hide_plates", Materials.ANIMAL, 0xC8B098, 0xB8ECFF, "ice", PoseHint.GUARD, 7, 1.19, 1),
            e("lynx_full_snow_leap", "wing_dive", Materials.ANIMAL, 0xC8B098, 0xB8ECFF, "ice", PoseHint.OVERHEAD, 3, 1.1, 2),
            e("lynx_partial", "partial_shift", Materials.ANIMAL, 0xC8B098, 0xB8ECFF, "ice", PoseHint.CHARGE, 3, 1.1, 3),
            e("lynx_pounce", "beast_leap", Materials.ANIMAL, 0xC8B098, 0xB8ECFF, "ice", PoseHint.EVADE, 4, 1.19, 3),
            e("lynx_silent_paw", "hide_plates", Materials.ANIMAL, 0xC8B098, 0xB8ECFF, "ice", PoseHint.GUARD, 6, 1.15, 0),
            e("pool_b_beast_arm_barbed_claw", "claw_rake", Materials.BEAST, 0xE0E8FF, 0xE8C068, "iron", PoseHint.SLASH, 3, 0.92, 2),
            e("pool_b_beast_arm_battering_ram", "horn_charge", Materials.BEAST, 0xE0E8FF, 0xE8C068, "iron", PoseHint.THRUST, 7, 0.92, 0),
            e("pool_b_beast_arm_behemoth_slam", "fist_slam", Materials.BEAST, 0xE0E8FF, 0xE8C068, "iron", PoseHint.OVERHEAD, 3, 1.1, 2),
            e("pool_b_beast_arm_hammer_horn", "horn_charge", Materials.BEAST, 0xE0E8FF, 0xE8C068, "iron", PoseHint.THRUST, 4, 1.15, 1),
            e("pool_b_beast_arm_pincer_throw", "jaw_snap", Materials.BEAST, 0xE0E8FF, 0xE8C068, "iron", PoseHint.THRUST, 7, 1.15, 0),
            e("pool_b_beast_arm_scale_mantle", "hide_plates", Materials.BEAST, 0xE0E8FF, 0xE8C068, "iron", PoseHint.GUARD, 4, 0.97, 1),
            e("pool_b_beast_arm_tusk_parry", "horn_charge", Materials.BEAST, 0xE0E8FF, 0xE8C068, "iron", PoseHint.THRUST, 5, 1.01, 2),
            e("pool_b_beast_arm_twin_antlers", "horn_charge", Materials.BEAST, 0xE0E8FF, 0xE8C068, "iron", PoseHint.THRUST, 4, 1.1, 3),
            e("rhino_armour_plate", "hide_plates", Materials.IRON, 0x8A8A90, 0xDCE4F0, "iron", PoseHint.GUARD, 7, 1.19, 0),
            e("rhino_full", "full_erupt", Materials.IRON, 0x8A8A90, 0xDCE4F0, "iron", PoseHint.OVERHEAD, 7, 1.06, 0),
            e("rhino_full_horn_toss", "horn_charge", Materials.IRON, 0x8A8A90, 0xDCE4F0, "iron", PoseHint.THRUST, 4, 1.19, 1),
            e("rhino_full_iron_hide_wall", "hide_plates", Materials.IRON, 0x8A8A90, 0xDCE4F0, "iron", PoseHint.GUARD, 7, 1.1, 1),
            e("rhino_full_juggernaut", "horn_charge", Materials.IRON, 0x8A8A90, 0xDCE4F0, "iron", PoseHint.THRUST, 5, 1.1, 2),
            e("rhino_full_quake_stomp", "fist_slam", Materials.IRON, 0x8A8A90, 0xDCE4F0, "iron", PoseHint.OVERHEAD, 5, 1.01, 3),
            e("rhino_partial", "partial_shift", Materials.IRON, 0x8A8A90, 0xDCE4F0, "iron", PoseHint.CHARGE, 4, 1.1, 3),
            e("sand_beast_dune_crush", "sand_vortex", Materials.EARTH, 0xD8B878, 0xFFF0C0, "fire", PoseHint.CHARGE, 6, 0.92, 3),
            e("sand_beast_full", "full_erupt", Materials.EARTH, 0xD8B878, 0xFFF0C0, "fire", PoseHint.OVERHEAD, 5, 1.1, 2),
            e("sand_beast_full_heavy_slam", "fist_slam", Materials.EARTH, 0xD8B878, 0xFFF0C0, "fire", PoseHint.OVERHEAD, 6, 1.06, 2),
            e("sand_beast_full_quicksand", "sand_vortex", Materials.EARTH, 0xD8B878, 0xFFF0C0, "fire", PoseHint.CHARGE, 5, 1.01, 0),
            e("sand_beast_full_sand_armour", "hide_plates", Materials.EARTH, 0xD8B878, 0xFFF0C0, "fire", PoseHint.GUARD, 3, 1.1, 3),
            e("sand_beast_full_sand_pillar", "sand_vortex", Materials.EARTH, 0xD8B878, 0xFFF0C0, "fire", PoseHint.CHARGE, 7, 1.15, 3),
            e("sand_beast_grit_storm", "sand_vortex", Materials.EARTH, 0xD8B878, 0xFFF0C0, "fire", PoseHint.CHARGE, 7, 1.1, 2),
            e("sand_beast_partial", "partial_shift", Materials.EARTH, 0xD8B878, 0xFFF0C0, "fire", PoseHint.CHARGE, 7, 0.92, 3),
            e("vulcan_boulder_toss", "boulder_hurl", Materials.BEAST, 0xE8E0D0, 0xA8E0FF, "ice", PoseHint.OVERHEAD, 3, 1.06, 3),
            e("vulcan_chest_pound", "howl_wave", Materials.BEAST, 0xE8E0D0, 0xA8E0FF, "ice", PoseHint.OVERHEAD, 5, 1.06, 3),
            e("vulcan_full", "full_erupt", Materials.BEAST, 0xE8E0D0, 0xA8E0FF, "ice", PoseHint.OVERHEAD, 7, 1.15, 3),
            e("vulcan_full_ape_leap", "wing_dive", Materials.BEAST, 0xE8E0D0, 0xA8E0FF, "ice", PoseHint.OVERHEAD, 3, 1.1, 0),
            e("vulcan_full_avalanche_slam", "boulder_hurl", Materials.BEAST, 0xE8E0D0, 0xA8E0FF, "ice", PoseHint.OVERHEAD, 5, 1.15, 0),
            e("vulcan_full_rampage", "horn_charge", Materials.BEAST, 0xE8E0D0, 0xA8E0FF, "ice", PoseHint.THRUST, 6, 1.06, 0),
            e("vulcan_full_thunder_clap", "howl_wave", Materials.BEAST, 0xE8E0D0, 0xA8E0FF, "ice", PoseHint.OVERHEAD, 4, 1.15, 0),
            e("vulcan_partial", "partial_shift", Materials.BEAST, 0xE8E0D0, 0xA8E0FF, "ice", PoseHint.CHARGE, 3, 1.15, 0),
            e("weretiger_full", "full_erupt", Materials.BEAST, 0xE8A040, 0xFFE8A0, "fire", PoseHint.OVERHEAD, 7, 1.06, 0),
            e("weretiger_full_fang_storm", "jaw_snap", Materials.BEAST, 0xE8A040, 0xFFE8A0, "fire", PoseHint.THRUST, 6, 0.92, 0),
            e("weretiger_full_king_of_beasts", "howl_wave", Materials.BEAST, 0xE8A040, 0xFFE8A0, "fire", PoseHint.OVERHEAD, 3, 0.97, 2),
            e("weretiger_full_maul", "claw_rake", Materials.BEAST, 0xE8A040, 0xFFE8A0, "fire", PoseHint.SLASH, 3, 1.15, 0),
            e("weretiger_full_stalk", "hide_plates", Materials.BEAST, 0xE8A040, 0xFFE8A0, "fire", PoseHint.GUARD, 7, 1.19, 3),
            e("weretiger_partial", "partial_shift", Materials.BEAST, 0xE8A040, 0xFFE8A0, "fire", PoseHint.CHARGE, 5, 0.92, 3),
            e("weretiger_pounce", "beast_leap", Materials.BEAST, 0xE8A040, 0xFFE8A0, "fire", PoseHint.EVADE, 6, 1.1, 0),
            e("weretiger_tiger_roar", "howl_wave", Materials.BEAST, 0xE8A040, 0xFFE8A0, "fire", PoseHint.OVERHEAD, 3, 1.01, 0),
            e("wolf_full", "full_erupt", Materials.BEAST, 0x9A9AA8, 0xDDE8FF, "white", PoseHint.OVERHEAD, 3, 1.19, 3),
            e("wolf_full_hunt_dash", "beast_leap", Materials.BEAST, 0x9A9AA8, 0xDDE8FF, "white", PoseHint.EVADE, 5, 1.1, 3),
            e("wolf_full_lone_fang", "jaw_snap", Materials.BEAST, 0x9A9AA8, 0xDDE8FF, "white", PoseHint.THRUST, 5, 1.1, 0),
            e("wolf_full_moon_howl", "howl_wave", Materials.BEAST, 0x9A9AA8, 0xDDE8FF, "white", PoseHint.OVERHEAD, 7, 1.01, 1),
            e("wolf_full_rend", "claw_rake", Materials.BEAST, 0x9A9AA8, 0xDDE8FF, "white", PoseHint.SLASH, 4, 0.97, 1),
            e("wolf_pack_howl", "howl_wave", Materials.BEAST, 0x9A9AA8, 0xDDE8FF, "white", PoseHint.OVERHEAD, 7, 1.01, 3),
            e("wolf_partial", "partial_shift", Materials.BEAST, 0x9A9AA8, 0xDDE8FF, "white", PoseHint.CHARGE, 6, 0.97, 0),
            e("wyvern_full", "full_erupt", Materials.LIZARD, 0x4A8A6A, 0x90F0A0, "wind", PoseHint.OVERHEAD, 4, 1.1, 3),
            e("wyvern_full_poison_breath", "venom_breath", Materials.LIZARD, 0x4A8A6A, 0x90F0A0, "wind", PoseHint.CHARGE, 7, 1.19, 3),
            e("wyvern_full_scale_armour", "hide_plates", Materials.LIZARD, 0x4A8A6A, 0x90F0A0, "wind", PoseHint.GUARD, 6, 1.06, 3),
            e("wyvern_full_sky_dive", "wing_dive", Materials.LIZARD, 0x4A8A6A, 0x90F0A0, "wind", PoseHint.OVERHEAD, 4, 0.97, 3),
            e("wyvern_full_wing_storm", "wing_dive", Materials.LIZARD, 0x4A8A6A, 0x90F0A0, "wind", PoseHint.OVERHEAD, 5, 1.1, 3),
            e("wyvern_gust_wings", "wing_dive", Materials.LIZARD, 0x4A8A6A, 0x90F0A0, "wind", PoseHint.OVERHEAD, 5, 1.1, 3),
            e("wyvern_partial", "partial_shift", Materials.LIZARD, 0x4A8A6A, 0x90F0A0, "wind", PoseHint.CHARGE, 5, 1.1, 0),
            e("wyvern_venom_bite", "jaw_snap", Materials.LIZARD, 0x4A8A6A, 0x90F0A0, "wind", PoseHint.THRUST, 4, 1.1, 3)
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
        int core = Materials.lighten(lit, .52f);
        double u = Math.clamp(age / Math.max(1, duration), 0, 1);
        float fade = tell ? (float) (.55 + .45 * u) : (float) Math.clamp(1.38 - u * 1.25, 0, 1);
        if (fade <= .02f) return;
        double reach = Math.max(2.4, Math.min(len, 13.0));
        double sc = spec.scale;

        // Beat 1: Wind-up (gathering primal shards + emerging beast silhouette, NO warning circles).
        if (tell) {
            windup(c, f, spec, lit, accent, core, u, age, fade, sc, low);
            return;
        }

        // Beat 2: Release primal flash at hand/caster.
        if (u < .24) {
            double flash = 1.0 - u / .24;
            f.at(0, 0, .82, A);
            f.dir(0, 0, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(age * .35).scale((.4 + .55 * (1 - flash)) * sc);
            glow(STAR4, (float) (flash * .85), core, c);
            if (!low) {
                POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(-age * .2).scale((.3 + .6 * (1 - flash)) * sc);
                MeshFx.glow(RING, POSE, Materials.argb((float) (flash * .62), accent), c.glow());
            }
        }

        // Beat 3: Distinct per-spell travel / active silhouette & motion.
        switch (spec.kind) {
            case "claw_rake" -> clawRake(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "jaw_snap" -> jawSnap(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "horn_charge" -> hornCharge(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "howl_wave" -> howlWave(c, f, spec, lit, accent, core, size, u, age, fade, sc, low);
            case "venom_breath" -> venomBreath(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "wing_dive" -> wingDive(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "tail_sweep" -> tailSweep(c, f, spec, lit, accent, core, size, u, age, fade, sc, low);
            case "boulder_hurl" -> boulderHurl(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "sand_vortex" -> sandVortex(c, f, spec, lit, accent, core, size, u, age, fade, sc, low);
            case "thorn_snare" -> thornSnare(c, f, spec, lit, accent, core, size, u, age, fade, sc, low);
            case "hide_plates" -> hidePlates(c, f, spec, lit, accent, core, u, age, fade, sc, low);
            case "beast_blade" -> beastBlade(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "fist_slam" -> fistSlam(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
            case "partial_shift" -> shiftBurst(c, f, spec, lit, accent, core, u, age, fade, sc, low, false);
            case "full_erupt" -> shiftBurst(c, f, spec, lit, accent, core, u, age, fade, sc, low, true);
            default -> beastLeap(c, f, spec, lit, accent, core, reach, u, age, fade, sc, low);
        }
    }

    // ---- Beat 1: Wind-up ----

    private static void windup(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                               double u, double age, float fade, double sc, boolean low) {
        int n = low ? 2 : Math.min(5, Math.max(2, s.count / 2 + 1));
        for (int i = 0; i < n; i++) {
            double ang = age * .38 + i * TAU / n;
            double r = (1.3 - .75 * u) * sc;
            f.at(Math.cos(ang) * r, Math.sin(ang) * r * .65 + .1, .85 + .25 * u, A);
            f.dir(-Math.cos(ang) * .25, -Math.sin(ang) * .25, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale((.26 + .22 * u) * sc);
            cel(c, s.pose == PoseHint.GUARD ? SHARD : FANG, s.material, i % 2 == 0 ? core : accent, fade, true);
        }
        // Emerging beast silhouette hint
        f.at(0, s.pose == PoseHint.OVERHEAD ? .65 : .08, 1.0, B);
        f.dir(0, 0, 1, D);
        double rev = (.45 + .55 * u) * sc;
        POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).roll(age * .08).scale(rev * .75);
        cel(c, s.pose == PoseHint.GUARD ? PLATE : s.pose == PoseHint.OVERHEAD ? FIST : CLAW,
                s.material, lit, fade * .85f, true);
        if (!low) {
            Step33Shapes.risingPuff(c, s.puff, lit, true, B[0], B[1], B[2], .22 + .18 * u, age * .3, fade * .68f);
        }
    }

    // ---- Beat 4: Impact + pixel linger ----

    private static void impact(FxCanvas c, Frame f, Spec s, double z, double u, int lit, int accent,
                               int core, double radius, boolean low) {
        if (u < .32) return;
        double p = Math.clamp((u - .32) / .68, 0, 1);
        float alpha = (float) Math.clamp(1.15 - p * 1.15, 0, 1);
        f.at(0, .05, z, A);
        f.dir(0, 1, 0, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(radius * (.45 + .65 * p));
        glow(RING, alpha * .65f, lit, c);
        POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).roll(p * 1.1).scale(radius * (.35 + .45 * p));
        glow(STAR4, alpha * .7f, core, c);
        int chunks = low ? 2 : 4;
        for (int i = 0; i < chunks; i++) {
            double ang = i * TAU / chunks + s.variant * .55;
            double d = radius * (.25 + .75 * p);
            f.at(Math.cos(ang) * d, .1 + Math.sin(p * Math.PI) * .65, z + Math.sin(ang) * d * .6, B);
            f.dir(Math.cos(ang), .4, Math.sin(ang), D);
            POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).roll(p * 2.5 + i).scale(.36 * s.scale);
            cel(c, SHARD, s.material, i % 2 == 0 ? lit : accent, alpha, true);
        }
        Step33Shapes.risingPuff(c, s.puff, lit, true, A[0], A[1] + .18, A[2], (.4 + .45 * p) * s.scale, p * 4, alpha * .85f);
    }

    // ---- 16 Distinct Beast Archetypes ----

    private static void clawRake(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                 double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach, 1.0 + reach * .72 * Math.min(1, u * 1.7));
        int claws = low ? 2 : Math.min(4, Math.max(3, s.count % 2 + 3));
        double tilt = (s.variant % 2 == 0 ? .45 : -.45);
        for (int i = 0; i < claws; i++) {
            double off = (i - (claws - 1) * .5) * .36 * sc;
            f.at(off, .12 + off * .25, front - Math.abs(i - 1.5) * .16, A);
            f.dir(0, 0, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(tilt + i * .08).scale((1.15 + (i == 1 ? .22 : 0)) * sc);
            cel(c, CLAW, s.material, i % 2 == 0 ? lit : accent, fade, true);
            glow(CLAW, fade * .45f, core, c);
        }
        impact(c, f, s, front, u, lit, accent, core, 1.55 * sc, low);
    }

    private static void jawSnap(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach, 1.1 + reach * .62 * Math.min(1, u * 1.8));
        double bite = Math.abs(Math.cos(Math.min(1, u * 2.1) * Math.PI * .5));
        double gap = (.62 * bite + .06) * sc;
        int teeth = low ? 3 : 5;
        for (int jaw = -1; jaw <= 1; jaw += 2) {
            for (int i = 0; i < teeth; i++) {
                double x = (i - (teeth - 1) * .5) * .3 * sc;
                double arc = Math.cos((i - (teeth - 1) * .5) * .45) * .22;
                f.at(x, jaw * gap, front + arc, A);
                f.dir(0, -jaw, .28, D);
                POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale((.58 + (i == 0 || i == teeth - 1 ? .25 : 0)) * sc);
                cel(c, FANG, Materials.BONE, jaw > 0 ? core : accent, fade, true);
            }
            f.at(0, jaw * (gap + .22 * sc), front - .1, B);
            POSE.origin(B[0], B[1], B[2]).aim(f.f[0], f.f[1], f.f[2]).scale(1.25 * sc, .2 * sc, .45 * sc);
            cel(c, SLAB, s.material, lit, fade, true);
        }
        impact(c, f, s, front, u, lit, accent, core, 1.7 * sc, low);
    }

    private static void hornCharge(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach, 1.2 + reach * .72 * Math.min(1, u * 1.65));
        for (int side = -1; side <= 1; side += 2) {
            f.at(side * .58 * sc, .18, front - .15, A);
            f.dir(side * -.24, .18, .95, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(1.25 * sc);
            cel(c, HORN, Materials.BONE, lit, fade, true);
            glow(HORN, fade * .38f, accent, c);
        }
        // Central brow plate & shock cone
        f.at(0, .1, front - .35, B);
        POSE.origin(B[0], B[1], B[2]).aim(f.f[0], f.f[1], f.f[2]).scale(.78 * sc, .48 * sc, .55 * sc);
        cel(c, SLAB, s.material, accent, fade, true);
        if (!low) {
            f.at(0, .1, front - .85, C);
            POSE.origin(C[0], C[1], C[2]).aim(f.f[0], f.f[1], f.f[2]).roll(age * .35).scale((.85 + u * .65) * sc);
            glow(RING, fade * .52f, core, c);
        }
        impact(c, f, s, front, u, lit, accent, core, 1.9 * sc, low);
    }

    private static void howlWave(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                 double size, double u, double age, float fade, double sc, boolean low) {
        int rings = low ? 2 : 3;
        double maxR = Math.max(2.2, Math.min(4.8, size * .95));
        for (int i = 0; i < rings; i++) {
            double t = Math.clamp((u * 1.25) - i * .18, 0, 1);
            if (t <= 0) continue;
            f.at(0, .45 + i * .18, .9 + t * maxR * .65, A);
            f.dir(0, .15, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale((.65 + t * maxR * .75) * sc);
            glow(RING, (float) ((1 - t * .55) * fade * .8), i == 0 ? core : lit, c);
        }
        // Floating sound fang shards radiating forward
        int shards = low ? 2 : 4;
        for (int i = 0; i < shards; i++) {
            double ang = (i - (shards - 1) * .5) * .42;
            double z = 1.0 + u * 2.8;
            f.at(Math.sin(ang) * z * .65, .4 + Math.cos(ang * 2) * .25, z, B);
            f.dir(Math.sin(ang), 0, 1, D);
            POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(.45 * sc);
            cel(c, SHARD, s.material, accent, fade * .9f, true);
        }
        Step33Shapes.risingPuff(c, s.puff, lit, true, A[0], A[1], A[2], .48 * sc, age * .25, fade * .78f);
    }

    private static void venomBreath(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                    double reach, double u, double age, float fade, double sc, boolean low) {
        int puffs = low ? 3 : 6;
        double front = Math.min(reach, 1.0 + reach * Math.min(1, u * 1.45));
        for (int i = 0; i < puffs; i++) {
            double t = (i + 1) / (double) puffs;
            double z = .7 + front * t;
            double spr = (.18 + t * .65) * sc;
            double x = Math.sin(age * .45 + i * 1.3) * spr;
            double y = Math.cos(age * .35 + i * 1.7) * spr * .5;
            f.at(x, y, z, A);
            Step33Shapes.risingPuff(c, s.puff, i % 2 == 0 ? lit : accent, i % 2 == 0,
                    A[0], A[1], A[2], (.32 + t * .52) * sc, age * .25 + i, fade * .9f);
            if (!low && i % 2 == 0) {
                POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).roll(age * .3 + i).scale(.34 * sc);
                cel(c, SHARD, s.material, accent, fade * .85f, true);
            }
        }
        impact(c, f, s, front, u, lit, accent, core, 1.8 * sc, low);
    }

    private static void wingDive(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                 double reach, double u, double age, float fade, double sc, boolean low) {
        double drop = Math.min(1, u * 1.9);
        double front = Math.min(reach, 1.2 + reach * .6 * drop);
        double y = 1.65 - drop * 1.8;
        double flap = Math.sin(age * .65) * .38;
        for (int side = -1; side <= 1; side += 2) {
            f.at(side * .88 * sc, y, front, A);
            f.dir(side * .85, flap, .45, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(side * .35).scale(1.45 * sc);
            cel(c, WING, s.material, side > 0 ? lit : accent, fade, true);
            glow(WING, fade * .38f, core, c);
        }
        impact(c, f, s, front, u, lit, accent, core, 1.95 * sc, low);
    }

    private static void tailSweep(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                  double size, double u, double age, float fade, double sc, boolean low) {
        double sweep = -1.7 + 3.4 * Math.min(1, u * 1.65);
        int segs = low ? 4 : 6;
        double radius = Math.max(1.8, Math.min(3.8, size * .75));
        for (int i = 0; i < segs; i++) {
            double t = (i + 1) / (double) segs;
            double ang = sweep - (1 - t) * .55;
            double r = radius * t;
            f.at(Math.sin(ang) * r, -.1, Math.cos(ang) * r + .4, A);
            f.dir(Math.cos(ang), 0, -Math.sin(ang), D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale((.26 - t * .08) * sc, (.2 - t * .05) * sc, .58 * sc);
            cel(c, TAIL_SEG, s.material, i == segs - 1 ? accent : lit, fade, true);
        }
        impact(c, f, s, radius * .85, u, lit, accent, core, 1.85 * sc, low);
    }

    private static void boulderHurl(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                    double reach, double u, double age, float fade, double sc, boolean low) {
        double t = Math.min(1, u * 1.55);
        double front = Math.min(reach, .9 + reach * .78 * t);
        double arcY = Math.sin(t * Math.PI) * 1.55 * sc;
        f.at(0, arcY, front, A);
        POSE.origin(A[0], A[1], A[2]).aim(f.f[0], f.f[1], f.f[2]).roll(age * .4).scale((1.05 + .2 * s.variant * .2) * sc);
        cel(c, BOULDER, s.material, lit, fade, true);
        if (!low) {
            for (int i = 0; i < 2; i++) {
                f.at((i == 0 ? -.45 : .45) * sc, arcY - .25, Math.max(.4, front - .75 - i * .4), B);
                POSE.origin(B[0], B[1], B[2]).aim(f.f[0], f.f[1], f.f[2]).roll(age * .6 + i).scale(.36 * sc);
                cel(c, SHARD, s.material, accent, fade * .85f, true);
            }
        }
        impact(c, f, s, front, u, lit, accent, core, 2.05 * sc, low);
    }

    private static void sandVortex(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double size, double u, double age, float fade, double sc, boolean low) {
        int layers = low ? 3 : 5;
        double baseZ = Math.min(4.2, Math.max(2.0, size * .8));
        for (int i = 0; i < layers; i++) {
            double h = i / (double) Math.max(1, layers - 1);
            double r = (.48 + h * 1.15) * sc;
            f.at(0, -.45 + h * 2.1 * sc, baseZ, A);
            f.dir(0, 1, 0, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(age * (.5 - h * .15)).scale(r);
            glow(RING, fade * (.72f - (float) h * .2f), i % 2 == 0 ? lit : accent, c);
            if (!low) {
                double ang = age * .55 + i * 1.4;
                Step33Shapes.risingPuff(c, s.puff, lit, i % 2 == 0,
                        A[0] + Math.cos(ang) * r * .7, A[1], A[2] + Math.sin(ang) * r * .7,
                        (.34 + h * .25) * sc, age * .25 + i, fade * .85f);
            }
        }
    }

    private static void thornSnare(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double size, double u, double age, float fade, double sc, boolean low) {
        int vines = low ? 4 : 6;
        double rad = Math.max(1.2, Math.min(2.6, size * .55));
        for (int i = 0; i < vines; i++) {
            double ang = i * TAU / vines + age * .12;
            double grow = Math.min(1, u * 2.0);
            f.at(Math.cos(ang) * rad, -.6 + grow * .65, Math.sin(ang) * rad + 1.1, A);
            f.dir(-Math.cos(ang) * .35, 1, -Math.sin(ang) * .35, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.95 * grow * sc);
            cel(c, HORN, s.material, i % 2 == 0 ? lit : accent, fade, true);
        }
    }

    private static void hidePlates(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double u, double age, float fade, double sc, boolean low) {
        int plates = low ? 3 : Math.min(5, Math.max(3, s.count));
        double rad = 1.05 * sc;
        for (int i = 0; i < plates; i++) {
            double ang = i * TAU / plates + age * .22;
            f.at(Math.cos(ang) * rad, .08 + Math.sin(age * .35 + i) * .08, Math.sin(ang) * rad, A);
            f.dir(Math.cos(ang), 0, Math.sin(ang), D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.72 * sc);
            cel(c, PLATE, s.material, i % 2 == 0 ? lit : accent, fade * .95f, true);
            if (!low) glow(PLATE, fade * .22f, core, c);
        }
    }

    private static void beastBlade(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach, 1.0 + reach * .75 * Math.min(1, u * 1.75));
        f.at(0, .06, front, A);
        f.dir(0, 0, 1, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(age * .35).scale(1.25 * sc);
        cel(c, BLADE, s.material, lit, fade, true);
        glow(BLADE, fade * .48f, accent, c);
        impact(c, f, s, front, u, lit, accent, core, 1.65 * sc, low);
    }

    private static void fistSlam(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                 double reach, double u, double age, float fade, double sc, boolean low) {
        double slam = Math.min(1, u * 2.0);
        double front = Math.min(reach * .85, 2.4);
        double y = 1.25 - slam * 1.55;
        f.at(0, y, front, A);
        f.dir(0, -.35, .92, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(1.38 * sc);
        cel(c, FIST, s.material, lit, fade, true);
        glow(FIST, fade * .35f, accent, c);
        if (slam > .65) {
            double r = (.7 + (u - .3) * 2.4) * sc;
            f.at(0, -.45, front, B);
            f.dir(0, 1, 0, D);
            POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(r);
            glow(RING, fade * .72f, accent, c);
        }
        impact(c, f, s, front, u, lit, accent, core, 2.0 * sc, low);
    }

    private static void shiftBurst(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                   double u, double age, float fade, double sc, boolean low, boolean full) {
        int count = low ? 3 : (full ? 6 : 4);
        double rad = (full ? 1.55 : 1.0) * sc * (.6 + .55 * u);
        for (int i = 0; i < count; i++) {
            double ang = i * TAU / count + age * .28;
            f.at(Math.cos(ang) * rad, -.1 + u * (full ? 1.25 : .55), Math.sin(ang) * rad, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).roll(ang).scale((full ? .65 : .42) * sc);
            cel(c, full ? CLAW : SHARD, s.material, i % 2 == 0 ? lit : accent, fade, true);
        }
        f.at(0, -.35 + u * .9, 0, B);
        f.dir(0, 1, 0, D);
        POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(rad * .95);
        glow(RING, fade * (full ? .78f : .58f), core, c);
        if (!low) {
            Step33Shapes.risingPuff(c, s.puff, lit, true, B[0], B[1], B[2], (full ? .62 : .38) * sc, age * .22, fade * .82f);
        }
    }

    private static void beastLeap(FxCanvas c, Frame f, Spec s, int lit, int accent, int core,
                                  double reach, double u, double age, float fade, double sc, boolean low) {
        double front = Math.min(reach * .8, 1.0 + reach * .5 * Math.min(1, u * 1.65));
        double arc = Math.sin(Math.min(1, u * 1.4) * Math.PI) * .9 * sc;
        for (int side = -1; side <= 1; side += 2) {
            f.at(side * .48 * sc, arc, front - .3, A);
            f.dir(0, -.15, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(side * .35).scale(.95 * sc);
            cel(c, CLAW, s.material, side > 0 ? lit : accent, fade, true);
        }
        if (!low) {
            f.at(0, arc - .2, Math.max(.2, front - .9), B);
            f.dir(0, 0, 1, D);
            POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale((.8 + .5 * u) * sc);
            glow(RING, fade * .52f, core, c);
        }
        impact(c, f, s, front, u, lit, accent, core, 1.55 * sc, low);
    }

    // ---- Low-level cel/outline/glow helpers ----

    /** The star meshes are as thick as they are wide: scaled evenly they show up as white boxes and panes, not sparkles. */
    private static void thin(FxMesh mesh) {
        if (mesh == STAR4) POSE.sz = Math.min(POSE.sz, .1 * POSE.sx);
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
