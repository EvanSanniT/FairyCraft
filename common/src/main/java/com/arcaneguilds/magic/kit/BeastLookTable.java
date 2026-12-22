package com.arcaneguilds.magic.kit;

import com.arcaneguilds.magic.kit.SlayerLookTable.Look;

import java.util.Map;

/**
 * Phase 4 Part 7: the own looks of the Beast Soul spells, each beast in its own stuff (fur, scale, horn, stone, sand...).
 * Same columns as {@link SlayerLookTable}. Transformations keep the shared Take Over burst: the beast's body is their look.
 */
public final class BeastLookTable {
    private BeastLookTable() {}

    private static final String TABLE = """
            @beast fur
            badger_dig_slash                                 rake       5  1.0  -30 0 stone
            badger_full_burrow_rush                          mound      8  1.1    0 1 stone
            badger_full_claw_flurry                          rake       3  0.9   60 0 stone
            badger_full_earth_toss                           rain       6  1.4    0 5 stone
            badger_full_stubborn_hide                        mantle     6  1.1    0 0 stone
            beast_arm_bear                                   paw        4  1.5    0 0
            beast_arm_black_bull                             fist       1  1.4    0 3 gloom
            beast_arm_claw                                   rake       4  1.2   35 0
            beast_arm_horn_charge                            horns      1  1.1    0 0 bone
            beast_arm_jet_black_sword                        sword      1  1.2   80 0 gloom
            beast_arm_pounce                                 paw        3  1.2    0 1
            beast_arm_scale_bull                             fist       1  1.3    0 3 scale
            beast_arm_shell                                  shell      8  1.1    0 0 shell
            beast_arm_stone_bull                             fist       1  1.4    0 3 stone
            beast_arm_tail_sweep                             whirl      2  1.2    0 0
            beast_pounce                                     swift      5  1.1    0 1
            beast_soul_charge                                dive       1  1.2    0 0
            beast_soul_iron_hide                             mantle     8  1.2    0 0 iron
            beast_soul_rampage                               horns      2  1.4    0 0
            beast_soul_roar                                  ring       5  1.3    0 1
            bison_full_ground_tremor                         ring       4  1.2    0 2 stone
            bison_full_herd_charge                           flock      4  1.2    0 0
            bison_full_horn_toss                             horns      1  1.3    0 0
            bison_full_iron_coat                             shield     7  1.2    0 0 iron
            bison_heavy_hide                                 shell      7  1.2    0 0
            bison_stamp                                      slam       1  1.2    0 0 stone
            boar_full_gore                                   horns      1  1.1    0 1 bone
            boar_full_mud_wallow                             foam      12  1.0    0 0 stone
            boar_full_root_up                                spokes     7  1.0    0 0 stone
            boar_full_stampede                               flock      5  1.1    0 0
            boar_thick_hide                                  mantle     6  1.0    0 0
            croc_full_death_roll                             drill      3  1.2    0 1 scale
            croc_full_swamp_lunge                            serpent    9  1.1  0.5 0 scale
            croc_full_tail_sweep                             whirl      3  1.2    0 0 scale
            croc_full_thick_scales                           wall       7  1.1    0 0 scale
            croc_jaw_snap                                    jaws       7  1.2    0 1 scale
            croc_scale_hide                                  shell      9  1.0    0 0 scale
            feral_vault                                      swift      4  1.0    0 2 feather
            forest_vulcan_full_root_snare                    spikes     7  1.0    0 0 scale
            forest_vulcan_full_thorn_hide                    orbit      7  1.1    0 0 scale
            forest_vulcan_full_timber_fall                   rain       5  1.7    0 1 scale
            forest_vulcan_full_wild_howl                     ring       4  1.1    0 0 scale
            forest_vulcan_rage                               crown      9  1.2    0 0 scale
            forest_vulcan_tree_slam                          pillar     1  1.0    0 0 scale
            goat_full_cliff_leap                             drop       1  1.0    0 0 stone
            goat_full_ram_charge                             horns      2  1.3    0 2
            goat_full_rock_kick                              volley     6  1.0    0 0 stone
            goat_full_wool_guard                             foam      14  1.2    0 0
            goat_horn_butt                                   horns      1  0.9    0 0
            gorilla_full_jungle_slam                         slam       2  1.3    0 0
            gorilla_full_knuckle_rush                        fist       4  0.8    0 3
            gorilla_full_rock_hurl                           toss       1  1.1    0 0 stone
            gorilla_full_silverback                          crown      8  1.2    0 0
            gorilla_grapple                                  grip       1  1.2    0 0
            hyena_full_bone_crunch                           jaws       6  1.2    0 0 bone
            hyena_full_cackle_wave                           ring       5  1.1    0 0 gloom
            hyena_full_fleet_paws                            swift      6  1.2    0 0
            hyena_full_pack_lunge                            flock      3  1.1    0 0
            hyena_snap_bite                                  jaws       4  1.1    0 0
            jackal_full_desert_step                          mirage     4  1.1    0 0 stone
            jackal_full_howl                                 halo       9  1.1    0 0 ember
            jackal_full_sand_dash                            ghosts     3  1.1    0 0 stone
            jackal_full_snap_volley                          needles    5  1.0    0 0 bone
            jackal_quick_fang                                fan        2  1.1   10 0 bone
            lynx_full_claw_dance                             cross      2  1.3   45 0
            lynx_full_frost_fur                              orbit      6  1.1    0 0 ice
            lynx_full_keen_lock                              gaze       4  1.0    0 0
            lynx_full_snow_leap                              nova      11  1.1    0 0 ice
            lynx_pounce                                      paw        3  1.0    0 1
            lynx_silent_paw                                  cloud      9  0.9    0 0 gloom
            pool_b_beast_arm_barbed_claw                     rake       5  1.1   20 0 bone
            pool_b_beast_arm_battering_ram                   fist       1  1.6    0 3
            pool_b_beast_arm_behemoth_slam                   palm       1  1.4    0 0
            pool_b_beast_arm_hammer_horn                     slam       1  1.1    0 0 bone
            pool_b_beast_arm_pincer_throw                    grip       1  1.1    0 0 shell
            pool_b_beast_arm_scale_mantle                    mantle     9  1.1    0 0 scale
            pool_b_beast_arm_tusk_parry                      halo       6  0.9    0 0 bone
            pool_b_beast_arm_twin_antlers                    horns      3  1.2    0 0 bone
            rhino_armour_plate                               mantle     7  1.1    0 0 iron
            rhino_full_horn_toss                             horns      1  1.2    0 0 iron
            rhino_full_iron_hide_wall                        shield     9  1.3    0 0 iron
            rhino_full_juggernaut                            horns      2  1.6    0 1 iron
            rhino_full_quake_stomp                           spokes     9  1.1    0 0 stone
            sand_beast_dune_crush                            maw        7  1.2    0 0 stone
            sand_beast_full_heavy_slam                       slam       1  1.3    0 1 stone
            sand_beast_full_quicksand                        sinking    1  1.2    0 0 stone
            sand_beast_full_sand_armour                      shell      8  1.1    0 0 stone
            sand_beast_full_sand_pillar                      spikes     7  1.2    0 0 stone
            sand_beast_grit_storm                            whirl      4  1.2    0 0 stone
            vulcan_boulder_toss                              toss       1  1.3    0 0 ice
            vulcan_chest_pound                               statue     1  1.0    0 0
            vulcan_full_ape_leap                             drop       1  1.2    0 0
            vulcan_full_avalanche_slam                       volley     8  1.1    0 0 ice
            vulcan_full_rampage                              fist       5  0.9    0 3
            vulcan_full_thunder_clap                         palm       2  1.2    0 0 spark
            weretiger_full_fang_storm                        needles    8  1.1    0 0 bone
            weretiger_full_king_of_beasts                    halo      12  1.4    0 0 ember
            weretiger_full_maul                              paw        4  1.4    0 0 ember
            weretiger_full_stalk                             mirage     5  1.0    0 0
            weretiger_pounce                                 flock      1  1.5    0 0
            weretiger_tiger_roar                             ring       5  1.2    0 0 ember
            wolf_full_hunt_dash                              flock      3  1.2    0 0 spirit
            wolf_full_lone_fang                              jaws       1  1.4    0 0 bone
            wolf_full_moon_howl                              eclipse    1  1.1    0 0 white
            wolf_full_rend                                   rake       4  1.1  -45 0
            wolf_pack_howl                                   halo       7  1.1    0 0
            wyvern_full_poison_breath                        breath    13  1.1   18 0 poison
            wyvern_full_scale_armour                         shell     10  1.1    0 0 scale
            wyvern_full_sky_dive                             wingburst  8  1.5    0 0 scale
            wyvern_full_wing_storm                           wings      7  1.2   70 0 scale
            wyvern_gust_wings                                wingburst  9  1.2    0 0 feather
            wyvern_venom_bite                                jaws       5  1.1    0 2 poison
            """;

    public static final Map<String, Look> LOOKS = SlayerLookTable.parse(TABLE);
}
