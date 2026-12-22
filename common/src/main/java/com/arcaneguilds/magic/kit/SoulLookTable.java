package com.arcaneguilds.magic.kit;

import com.arcaneguilds.magic.kit.SlayerLookTable.Look;

import java.util.Map;

/** Phase 4 Part 7: the own looks of Animal Soul and Demon spells that used to borrow one, in each creature's own stuff (fur, scale, water, ember...). Same columns as {@link SlayerLookTable}. */
public final class SoulLookTable {
    private SoulLookTable() {}

    private static final String TABLE = """
            @animal_soul fur
            animal_soul_bird                                 flock      1  1.5    0 2 feather
            animal_soul_bird_dive                            dive       1  1.0    0 1 feather
            animal_soul_burrow                               mound      7  1.0    0 1
            animal_soul_cat_claw                             rake       4  1.0   35 0
            animal_soul_feather_shot                         fan        5  1.0   22 3 feather
            animal_soul_fur_guard                            mantle     7  1.2    0 0
            animal_soul_penguin_slide                        comet      1  1.1    0 2 water
            animal_soul_rabbit_kick                          upper      2  1.1    0 1
            bat_full_blood_bite                              jaws       2  1.1    0 0 crimson
            bat_full_night_wings                             mantle     8  1.4    0 1 gloom
            bat_full_sonic_wave                              pulse      5  1.0    0 0 gloom
            bat_night_flap                                   swift      5  1.2    0 2 gloom
            crab_full_bubble_spray                           bubbles   12  1.0    0 0 water
            crab_full_shell_ward                             shield     7  1.1    0 0 shell
            crab_full_side_step                              swift      6  1.0    0 0 shell
            crab_full_snap_rush                              jaws       1  1.3    0 1 shell
            crab_pinch                                       grip       1  1.1    0 0 shell
            deer_antler_rush                                 horns      3  1.0    0 0
            deer_full_calm_coat                              shield     5  1.0    0 0
            deer_full_forest_leap                            spokes     8  1.0    0 0
            deer_full_hoof_kick                              upper      2  1.0    0 2
            deer_full_wind_trail                             helix      3  1.1    0 0
            deer_swift_bound                                 swift      4  1.2    0 1
            dolphin_full_bubble_ring                         foam      14  1.2    0 0 water
            dolphin_full_echo_blast                          pulse      6  1.1    0 0 water
            dolphin_full_tidal_leap                          dive       1  1.2    0 0 water
            dolphin_full_wave_ride                           swift      8  1.4    0 0 water
            dolphin_sonar                                    ring       4  1.0    0 1 water
            dolphin_tail_splash                              whirl      3  1.1    0 1 water
            duck_full_down_coat                              orbit      8  0.9    0 0 feather
            duck_full_feather_toss                           needles    6  0.9    0 2 feather
            duck_full_pond_dive                              dive       1  0.9    0 0 water
            duck_full_quack_wave                             breath    10  0.8   20 2 feather
            duck_wing_flap                                   wingburst  5  1.0    0 1 feather
            fish_full_bubble_pop                             nova      12  0.9    0 0 water
            fish_full_fin_slice                              wave       2  1.1   20 0 water
            fish_full_stream_dash                            serpent    8  0.8  0.6 0 water
            fish_full_water_coat                             foam      10  0.9    0 0 water
            fish_splash_dart                                 flock      3  0.9    0 0 water
            fox_full_mirage                                  mirage     4  1.0    0 1 spirit
            fox_full_nine_flames                             needles    9  0.9    0 0 ember
            fox_full_phantom_fox                             flock      1  1.6    0 1 spirit
            fox_full_spirit_pounce                           jaws       5  1.1    0 1
            fox_illusion                                     mirage     6  1.1    0 1 ember
            fox_impact                                       shards     8  1.2    0 0 spirit
            fox_trick_step                                   swift      6  1.0    0 0 ember
            frog_full_big_leap                               ring       3  1.1    0 2 water
            frog_full_croak_wave                             ring       4  1.2    0 1 scale
            frog_full_lily_pad                               shield     8  1.0    0 0 scale
            frog_full_toxic_skin                             cloud     10  0.9    0 1 poison
            frog_leap                                        swift      5  1.1    0 1 scale
            griffin_full_feather_rain                        rain      14  1.1    0 2 feather
            griffin_full_royal_wings                         mantle     8  1.4    0 1 feather
            griffin_full_storm_talons                        rake       3  1.3  -40 0 spark
            griffin_full_sun_screech                         halo      10  1.2    0 0 white
            griffin_sky_guard                                orbit      6  1.2    0 3 feather
            griffin_wing_gale                                wingburst  9  1.3    0 0 feather
            hawk_full_dive_strike                            wingburst  7  1.1    0 0 feather
            hawk_full_feather_rain                           rain      10  0.9    0 2 feather
            hawk_full_gale_wing                              tornado   12  1.0    0 2 feather
            hawk_full_tailwind                               swift      7  1.0    0 2 feather
            hawk_sharp_eye                                   gaze       5  0.9    0 0 feather
            hawk_swoop                                       wings      5  0.9   65 0 feather
            otter_full_shell_smash                           rain       6  1.2    0 1 shell
            otter_full_slick_fur                             sash      12  1.0    0 0 water
            otter_full_spin_dive                             drill      2  1.0    0 0 water
            otter_full_whirlpool                             whirl      5  1.2    0 0 water
            otter_pebble_toss                                toss       3  0.9    0 0 stone
            otter_river_dash                                 comet      2  1.0    0 1 water
            owl_full_feather_blades                          fan        7  1.0   35 3 feather
            owl_full_moon_dive                               eclipse    8  1.1    0 0 feather
            owl_full_night_flight                            swift      6  1.3    0 2 feather
            owl_full_wise_ward                               shield     9  1.0    0 0 feather
            owl_hoot                                         ring       3  0.9    0 1 feather
            owl_silent_swoop                                 comet      1  1.2    0 2 feather
            pig_full_mud_splash                              bloom      8  0.9    0 0 stone
            pig_full_plump_guard                             shell      8  1.2    0 0
            pig_full_snout_bump                              horns      3  1.0    0 2
            pig_full_squeal                                  spokes    10  0.9    0 0
            pig_trot_charge                                  flock      3  1.1    0 1
            pool_b_animal_soul_burrow_feint                  mound      5  0.9    0 0 stone
            pool_b_animal_soul_feather_screen                ghosts     3  1.0    0 1 feather
            pool_b_animal_soul_migratory_flight              flock      7  1.0    0 0 feather
            pool_b_animal_soul_prowling_leap                 paw        2  1.0   30 0
            pool_b_animal_soul_quill_flick                   needles    8  1.0    0 0 bone
            pool_b_animal_soul_shell_curl                    shell      9  1.0    0 1 shell
            pool_b_animal_soul_spring_heel                   upper      1  1.2    0 1
            pool_b_animal_soul_webbed_sprint                 paw        3  0.9  -30 1 water
            snake_coil                                       coil      12  1.0    0 0 scale
            snake_fang_dart                                  fan        2  1.0    8 0 bone
            snake_full_constrict                             coil      16  1.2    0 0 scale
            snake_full_shed_skin                             sash      14  1.1    0 0 scale
            snake_full_slither_dash                          serpent   12  1.0  1.0 0 scale
            snake_full_venom_spit                            ball       5  1.0    0 0 poison
            squirrel_full_acorn_storm                        toss       9  1.0    0 1
            squirrel_full_cheek_stuff                        orbit      5  0.9    0 0
            squirrel_full_glide                              kite       4  0.9    0 0
            squirrel_full_tree_hop                           spikes     5  0.9    0 0
            squirrel_scurry                                  swift      8  0.8    0 0
            turtle_full_ancient_ward                         shell     10  1.4    0 0 shell
            turtle_full_fortress                             shield     9  1.3    0 0 shell
            turtle_full_shell_bash                           turtle     6  1.3    0 1 shell
            turtle_full_slow_wave                            ring       2  1.3    0 2 shell
            turtle_shell_spin                                turtle     7  1.0    0 0 shell
            @demon gloom
            abyss_flare                                      ball       6  1.1    0 2
            alegria_full_final_laugh                         halo      12  1.2    0 0 spirit
            alegria_full_glee_bomb                           nova      10  1.2    0 1 spirit
            alegria_full_jester_s_dance                      wheel      6  1.1    0 1 spirit
            alegria_laughing_chains                          coil      14  1.0    0 2 spirit
            alegria_mirth_shield                             shield     8  1.0    0 0 spirit
            banshee_chill_mist                               cloud     12  1.1    0 1 spirit
            banshee_full_mourning_rain                       rain      12  0.9    0 3 spirit
            banshee_full_pale_bind                           grip       1  1.1    0 1 spirit
            banshee_full_shriek_wave                         breath    12  0.8   24 2 spirit
            banshee_full_spirit_veil                         sash      12  1.1    0 0 spirit
            banshee_wail                                     ring       4  1.1    0 1 spirit
            dark_pulse                                       nova      12  1.1    0 1
            darkness_stream                                  cannon     3  1.0    0 0
            darkness_wave                                    breath    14  1.0   26 4
            demon_blast                                      nova      14  1.0    0 0
            demon_wall                                       wall       7  1.2    0 0
            demonic_chains                                   chain     10  1.1    0 0
            eclipse_dive                                     eclipse   12  1.1    0 1
            evil_spark                                       bolt       3  1.1    0 0
            gargoyle_dive_crash                              spokes     9  1.2    0 0 stone
            gargoyle_full_granite_fist                       fist       1  1.3    0 0 stone
            gargoyle_full_rubble_storm                       rain      14  1.2    0 5 stone
            gargoyle_full_spire_drop                         rain       7  1.7    0 1 stone
            gargoyle_full_statue_guard                       shield     5  1.4    0 0 stone
            ghoul_chill_claw                                 rake       3  1.0   40 0 bone
            ghoul_full_bone_toss                             toss       5  1.0    0 2 bone
            ghoul_full_crypt_swipe                           paw        1  1.2   60 0 bone
            ghoul_full_dread_gaze                            ring       3  1.2    0 0 bone
            ghoul_full_grave_guard                           shield     3  1.2    0 0 stone
            goblin_full_club_smash                           slam       1  1.1    0 3
            goblin_full_pack_rush                            flock      5  1.1    0 1 scale
            goblin_full_scrap_toss                           toss       5  1.0    0 3 stone
            goblin_full_tough_hide                           mantle     6  1.1    0 0 scale
            goblin_sneak_bite                                jaws       4  0.9    0 0 scale
            gorgon_full_coil_crush                           coil      18  1.3    0 0 scale
            gorgon_full_medusa_eye                           gaze       7  1.2    0 0 scale
            gorgon_full_petrify_wave                         bloom     10  1.0    0 0 stone
            gorgon_full_snake_pit                            spokes     9  1.1    0 0 scale
            gorgon_scale_guard                               shell      9  1.2    0 0 scale
            gorgon_serpent_hair                              serpent    9  0.9  1.2 0 scale
            gremlin_full_jinx_bolt                           fork       3  1.0    0 0 spark
            gremlin_full_scuttle                             swift      7  0.8    0 0 spark
            gremlin_full_static_hop                          bolt       2  0.9    0 1 spark
            gremlin_full_wire_snap                           cage       8  1.0    0 2 spark
            gremlin_spark_pinch                              needles    4  0.9    0 0 spark
            halphas_full_abyss_wing                          mantle     9  1.5    0 1
            halphas_full_black_gale                          wingburst  9  1.3    0 0
            halphas_full_eclipse_talon                       rake       4  1.2  -35 0
            halphas_full_raven_storm                         flock      9  1.1    0 0
            halphas_night_veil                               cloud     14  1.3    0 1
            halphas_shadow_dive                              dive       1  1.2    0 1
            hell_lance                                       spear      1  1.4    0 0 crimson
            hellhound_full_cinder_maw                        jaws       7  1.3    0 1 ember
            hellhound_full_ember_trail                       spikes     8  1.0    0 1 ember
            hellhound_full_flame_pack                        flock      4  1.3    0 1 ember
            hellhound_full_hunt                              swift      8  1.2    0 0 ember
            hellhound_howl                                   ring       4  1.2    0 0 ember
            imp_full_hex_bolt                                seal       5  0.8    0 1 crimson
            imp_full_mischief_swarm                          flock      6  0.9    0 0 crimson
            imp_full_pitchfork_rush                          fork       3  1.2    0 0 crimson
            imp_full_prank_blast                             tornado   10  0.9    0 0 crimson
            imp_spark_hop                                    comet      1  0.9    0 0 crimson
            kobold_full_ember_breath                         breath    12  0.9   22 0 ember
            kobold_full_mine_blast                           pillar     1  1.1    0 0 ember
            kobold_full_pick_strike                          sword      1  0.9   60 1 stone
            kobold_full_stone_pelt                           orbit      7  1.1    0 0 stone
            kobold_torch_swipe                               wave       1  1.1   15 0 ember
            kobold_tunnel_hop                                spokes     7  1.0    0 0 stone
            mephit_ash_hop                                   ghosts     2  0.9    0 1 ember
            mephit_cinder_spit                               ball       4  0.9    0 0 ember
            mephit_full_brimstone_guard                      shield     6  1.2    0 0 ember
            mephit_full_ember_dash                           comet      2  1.1    0 1 ember
            mephit_full_smoke_burst                          cloud     12  1.0    0 1 gloom
            mephit_full_soot_volley                          cloudshot  5  1.0    0 0 gloom
            pool_b_abyssal_counter                           shield     7  1.2    0 0 dark
            pool_b_black_crucible                            bloom      9  1.2    0 0 dark
            pool_b_evil_orb                                  ball       5  1.3    0 1 dark
            pool_b_evil_shower                               needles   10  1.0    0 0 dark
            pool_b_explosion_punch                           fist       1  1.4    0 0 crimson
            pool_b_fiend_step                                ghosts     3  1.0    0 3 dark
            pool_b_hellbrand_tether                          chain      8  1.0    0 1 crimson
            pool_b_nightwing_shear                           slam       1  1.2    0 2 dark
            satan_grip                                       grip       1  1.4    0 1 dark
            shade_fade                                       mirage     3  1.0    0 0 gloom
            shade_full_black_mist                            cloud     10  0.9    0 0 dark
            shade_full_dusk_step                             ghosts     4  1.0    0 1 dark
            shade_full_night_hands                           cage       8  1.1    0 3 dark
            shade_full_umbral_wave                           wave       3  1.2   15 0 dark
            shadow_claw                                      rake       5  1.2   30 0 dark
            sitri_blaze_guard                                orbit      8  1.2    0 3 ember
            sitri_demon_flare                                nova      12  1.2    0 1 ember
            sitri_full_crimson_wings                         wings      7  1.2   75 0 ember
            sitri_full_demon_lord_s_roar                     breath    16  1.1   26 1 ember
            sitri_full_hellfire_rush                         comet      3  1.2    0 1 ember
            sitri_full_inferno_pillar                        pillar     1  1.4    0 2 ember
            sprite_blink_step                                mirage     2  0.9    0 0 spirit
            sprite_full_gloom_lock                           seal       6  1.0    0 0 spirit
            sprite_full_night_swirl                          tornado   14  1.1    0 1 spirit
            sprite_full_shadow_ward                          shield     6  0.9    0 0 spirit
            sprite_full_thorn_volley                         fan        9  0.9   30 0 spirit
            sprite_needle                                    needles    3  0.9    0 0 spirit
            wisp_full_drift_veil                             foam      12  1.0    0 1 spirit
            wisp_full_dusk_flare                             halo      10  1.0    0 0 ember
            wisp_full_ghost_bolt                             flock      1  1.2    0 0 spirit
            wisp_full_lantern_ring                           ring       3  1.0    0 1 ember
            wisp_pale_flame                                  ball       3  1.0    0 0 spirit
            """;

    public static final Map<String, Look> LOOKS = SlayerLookTable.parse(TABLE);
}
