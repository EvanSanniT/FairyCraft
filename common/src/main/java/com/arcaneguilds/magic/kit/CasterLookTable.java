package com.arcaneguilds.magic.kit;

import com.arcaneguilds.magic.kit.SlayerLookTable.Look;

import java.util.Map;

/** Phase 4 Part 7: the own looks of the last twenty schools' spells that used to borrow one or drew only plain rods. Same columns as {@link SlayerLookTable}. */
public final class CasterLookTable {
    private CasterLookTable() {}

    private static final String TABLE = """
            @arc_of_embodiment brass
            arc_of_embodiment_chain_beast                    coil      13  1.2    0 0
            arc_of_embodiment_gate_of_spears                 spikes     8  1.1    0 0
            arc_of_embodiment_golem_fist                     fist       1  1.5    0 0 stone
            arc_of_embodiment_labyrinth                      cage       9  1.2    0 1
            ghosts_of_brittia                                ghosts     4  1.0    0 0 spirit
            golden_shield                                    shield     8  1.2    0 0
            item_arc_of_embodiment_architects_grasp          grip       1  1.3    0 0
            item_arc_of_embodiment_brass_sentinels           totems     4  1.2    0 0
            item_arc_of_embodiment_cast_iron_ring            halo       6  1.0    0 0 iron
            item_arc_of_embodiment_engraved_bastion          gate       6  1.1    0 1
            item_arc_of_embodiment_figure_charge             dolls      3  1.2    0 0
            item_arc_of_embodiment_golden_imprint            seal       5  1.0    0 0
            item_arc_of_embodiment_imagined_citadel          gate       5  1.2    0 0 white
            item_arc_of_embodiment_ivory_guard               shell      8  1.1    0 0 bone
            item_arc_of_embodiment_moulded_talons            rake       4  1.2   30 0
            item_arc_of_embodiment_seal_bound_beast          jaws       6  1.2    0 1
            item_arc_of_embodiment_sketched_fist             fist       1  1.1    0 0 spirit
            item_arc_of_embodiment_unwritten_colossus        slam       1  1.5    0 0 stone
            jet_black_sword                                  sword      1  1.3   75 0 gloom
            pegasus_wings                                    wings      7  1.2   70 0 feather
            pool_b_arc_of_embodiment_brass_mantis            cross      2  1.3   50 0
            pool_b_arc_of_embodiment_bronze_chariot          wheel      8  1.2    0 1
            pool_b_arc_of_embodiment_colossus_of_glass       comet      1  1.4    0 0 ice
            pool_b_arc_of_embodiment_glass_hound             flock      1  1.4    0 1 ice
            pool_b_arc_of_embodiment_marionette_blade        nova      10  1.1    0 0
            pool_b_arc_of_embodiment_paper_drake             serpent    9  1.1  0.6 1 bone
            pool_b_arc_of_embodiment_phantom_keep            wall       7  1.2    0 0 spirit
            pool_b_arc_of_embodiment_serpent_ring            whirl      4  1.2    0 0 scale
            @arc_of_time brass
            arc_of_time_age                                  tornado    4  0.9    0 0
            arc_of_time_decay                                sinking    1  1.1    0 0 gloom
            arc_of_time_rewind_strike                        helix      2  1.0    0 0
            arc_of_time_slow_field                           circles    5  1.2    0 1
            arc_of_time_stop                                 sign      12  1.1    0 2
            infinite_sphere                                  shell     10  1.1    0 0 white
            item_arc_of_time_backward_hand                   sign      12  1.0    0 2 spirit
            item_arc_of_time_borrowed_beat                   pulse      4  0.9    0 0
            item_arc_of_time_closing_epoch                   array      4  1.2    0 0
            item_arc_of_time_counterclockwise                wheel      8  1.0    0 0
            item_arc_of_time_dial_reset                      seal       6  1.0    0 0 white
            item_arc_of_time_falling_sand                    breath    11  0.9   18 0 stone
            item_arc_of_time_frozen_chime                    shards     8  1.0    0 0 ice
            item_arc_of_time_lost_hour                       mirage     3  1.0    0 0
            item_arc_of_time_pendulum_snare                  cage       8  1.0    0 2
            item_arc_of_time_repeating_moment                fist       3  0.9    0 0 spirit
            item_arc_of_time_stolen_tick                     needles    2  1.0    0 0
            item_arc_of_time_timekeepers_mark                array      1  1.0    0 1
            last_ages                                        array      6  1.3    0 1
            parallel_worlds                                  cage       7  1.1    0 0 spirit
            pool_b_arc_of_time_aftershock_loop               spikes     7  1.0    0 0
            pool_b_arc_of_time_borrowed_second               ghosts     3  1.0    0 0
            pool_b_arc_of_time_clockfall                     ring       4  1.2    0 1
            pool_b_arc_of_time_deferred_strike               cross      2  1.1   40 0
            pool_b_arc_of_time_sandglass_snare               tornado    3  0.8    0 0 stone
            pool_b_arc_of_time_stalled_horizon               wave       3  1.3    0 0
            pool_b_arc_of_time_stolen_tempo                  circles    3  1.0    0 0
            pool_b_arc_of_time_unspent_hour                  shield     6  1.1    0 0
            @crash spirit
            crash_breaker                                    nova      12  1.2    0 0
            crash_collapse                                   gate       5  1.2    0 0
            crash_fracture_field                             spokes     9  1.2    0 0
            crash_quake_step                                 ring       3  1.0    0 2
            crash_rupture                                    bloom      8  1.1    0 0
            crash_shatter_shot                               ball       5  1.1    0 0
            crash_shockwall                                  wall       6  1.1    0 0
            crash_splinter                                   needles    7  1.0   12 1
            item_crash_aftershock_fists                      volley     7  1.1    0 0
            item_crash_bracer_break                          comet      1  1.1    0 0
            item_crash_breakers_cross                        cross      2  1.2   45 0
            item_crash_casting_fracture                      seal       4  1.0    0 0
            item_crash_complete_fracture                     shards    12  1.4    0 1
            item_crash_faultline_punch                       fist       1  1.2    0 0
            item_crash_fracture_echo                         pulse      4  1.1    0 0
            item_crash_hairline_fracture                     bolt       1  0.8    0 0
            item_crash_impact_knuckle                        upper      1  1.1    0 0
            item_crash_magic_rebound                         helix      2  1.0    0 0
            item_crash_maul_crash                            slam       1  1.3    0 0
            item_crash_wardbreaker_crash                     orbit      7  1.1    0 0
            pool_b_crash_buckle                              comet      2  1.1    0 1
            pool_b_crash_chip_shot                           fan        5  0.9   14 1
            pool_b_crash_fault_line                          spikes     7  1.0    0 0
            pool_b_crash_rebound_fracture                    ball       4  1.0    0 1
            pool_b_crash_shard_screen                        shell      9  1.1    0 0
            pool_b_crash_split_horizon                       wave       2  1.3   10 0
            pool_b_crash_thousand_splinters                  nova      18  1.0    0 1
            pool_b_crash_wedge_blow                          drill      2  1.0    0 0
            @earth stone
            boulder_throw                                    toss       1  1.4    0 0
            iron_rock_fist                                   fist       1  1.3    0 0 iron
            iron_rock_powder_explosion                       ball       6  1.2    0 0
            iron_rock_wall_continuous_formation              wall       9  1.2    0 0 iron
            item_earth_basalt_litany                         circles    3  1.0    0 0
            item_earth_bead_circle                           orbit     10  1.1    0 0
            item_earth_earthen_sanctuary                     shell      9  1.2    0 0
            item_earth_granite_flick                         toss       2  0.8    0 0
            item_earth_iron_bead_barrage                     nova      12  0.9    0 0 iron
            item_earth_last_bead                             ball       3  1.4    0 1
            item_earth_masons_tap                            needles    2  1.0    0 1
            item_earth_pillar_litany                         gate       4  1.2    0 0
            item_earth_quarry_shock                          spikes     6  1.0    0 1
            item_earth_slate_shards                          shards     9  1.1    0 0
            item_earth_stonefall_verse                       toss       5  1.1    0 0
            item_earth_tablet_bulwark                        orbit      5  1.4    0 0
            pool_b_basalt_enclosure                          cage       8  1.2    0 0
            pool_b_basalt_half_dome                          shell      7  1.3    0 1
            pool_b_bedrock_stamp                             ring       4  1.2    0 2
            pool_b_boulder_coil                              serpent    9  1.1  0.4 0
            pool_b_falling_slabs                             slam       1  1.3    0 0
            pool_b_gravel_bolt                               needles    8  0.9    8 1
            pool_b_shale_screen                              wall       6  1.0    0 0
            pool_b_stone_rib                                 maw        8  1.1    0 0
            quicksand_grip                                   grip       1  1.2    0 1
            rock_mountain                                    pillar     1  1.3    0 0
            rumbling_mt_fuji                                 pillar     1  1.5    0 1
            supreme_king_rock_crush                          rain      10  1.4    0 5
            @edolas_staves spirit
            illusion_magic                                   mirage     4  1.1    0 0
            item_edolas_staves_array_overload                circles    6  1.3    0 0
            item_edolas_staves_circle_intercept              array      3  1.0    0 2
            item_edolas_staves_false_horizon                 wave       2  1.2    0 0
            item_edolas_staves_fivefold_convergence          circles    5  1.0   30 2
            item_edolas_staves_fork_pulse                    fork       3  1.0    0 0
            item_edolas_staves_lacrima_choir                 ball       6  1.0    0 0
            item_edolas_staves_linked_circles                circles    4  1.0    0 1
            item_edolas_staves_mirage_pulse                  ghosts     3  1.1    0 0
            item_edolas_staves_reed_pulse                    pulse      3  1.0    0 0
            item_edolas_staves_resonant_chord                pulse      6  1.1    0 0
            item_edolas_staves_spiral_array                  array      5  1.0    0 1
            item_edolas_staves_twin_resonance                circles    2  1.1    0 0
            pool_b_eight_layered_magic_circle_lantern_vault  array      8  1.0    0 2 ember
            pool_b_four_layered_magic_circle_split_wave      array      4  1.1    0 1
            pool_b_lacrima_crescent                          wave       1  1.4   25 0
            pool_b_mirage_needle                             needles    3  1.1    6 0
            pool_b_six_layered_magic_circle_crown_array      circles    6  1.0    0 1
            pool_b_staff_counterspin                         wheel      5  1.1    0 0
            pool_b_staffstorm                                tornado    6  1.1    0 0
            pool_b_two_layered_magic_circle_prism_screen     array      2  1.0    0 0 white
            purple_fog                                       cloud     13  1.2    0 1 gloom
            seven_layered_seal                               circles    7  1.1    0 0
            sky_pillar                                       cannon     4  1.1    0 0
            skyscraper                                       pillar     1  1.5    0 2
            sleep_magic                                      cloud      9  1.0    0 0
            staff_sweep                                      whirl      3  1.2    0 0
            staff_volley                                     needles    6  1.0   12 2
            three_layered_magic_circle_mist_lance            circles    3  1.1    0 0 water
            @fire fire
            pool_c_cinder_shrapnel                           toss     4  1.4  0  0  ember
            pool_c_smokescreen_kick                          upper    1  1.1  0  1  stone
            pool_c_ashfall                                   rain     14  1.1  0  0  stone
            ember_whip                                       tail       9  1.0   80 0
            fire_pillar                                      pillar     1  1.2    0 0
            firewall_sweep                                   wall       8  1.2    0 0
            flame_coil                                       coil      13  1.0    0 0
            heat_haze                                        cloud     10  1.1    0 0
            item_fire_bellows_punch                          fist       1  1.3    0 0
            item_fire_braziers_last_coal                     ball       6  1.3    0 2
            item_fire_burner_screen                          orbit      7  1.1    0 0
            item_fire_cinder_fan                             fan        6  1.0   24 1
            item_fire_ember_knuckle                          upper      1  1.1    0 0
            item_fire_flint_spark                            ball       2  0.7    0 0
            item_fire_iridescent_firewheel                   wheel      7  1.1    0 0 prism
            item_fire_lantern_flare                          halo       9  1.1    0 0
            item_fire_prismflare                             nova      12  1.1    0 1 prism
            item_fire_violet_emberfall                       toss       4  1.1    0 0 ember
            item_fire_violet_furnace                         breath    13  1.0   18 1 ember
            item_fire_wicklash                               chain      9  1.0    0 1
            orange_fire                                      breath    12  1.0   20 0 ember
            pool_b_blue_ember_rake                           rake       4  1.1   30 0 ember
            pool_b_cinder_crest                              bloom      9  1.2    0 0
            pool_b_crimson_firestorm                         tornado    7  1.3    0 0 crimson
            pool_b_firebreak_guard                           shield     7  1.2    0 0
            pool_b_furnace_punch                             palm       1  1.2    0 0
            pool_b_incandescent_halo                         wheel     10  1.0    0 1
            pool_b_violet_wake                               comet      3  1.1    0 1 ember
            pool_b_wickline                                  needles    5  1.0    6 0
            rainbow_fire_stink_flame                         cloud     15  1.2    0 1 poison
            searing_brand                                    seal       4  1.1    0 0
            yellow_fire                                      helix      3  1.1    0 0 ember
            @gravity_sword gloom
            anchor_kata                                      cage       8  1.0    0 0
            bind_kata                                        chain      9  1.0    0 0
            crush_kata                                       palm       1  1.3    0 0
            gravity_well                                     sinking    1  1.3    0 0
            heavy_draw                                       sash      12  1.2    0 0
            item_gravity_sword_anchored_point                spokes     6  0.9    0 0
            item_gravity_sword_archenemy_deep_draw           sword      2  1.2   70 0
            item_gravity_sword_archenemy_falling_crescent    rain       9  1.1    0 1
            item_gravity_sword_archenemy_held_horizon        wave       1  1.4    0 0
            item_gravity_sword_archenemy_severed_gravity     wave       3  1.3   20 0
            item_gravity_sword_downforce_guard               orbit      8  1.0    0 3
            item_gravity_sword_drawn_weight                  pulse      5  1.0    0 0
            item_gravity_sword_falling_edge                  ring       3  1.1    0 0
            item_gravity_sword_lodestone_sweep               whirl      3  1.1    0 0
            item_gravity_sword_scabbard_check                spear      1  0.9    0 0
            item_gravity_sword_sealed_draw                   sword      1  1.4   85 0
            item_gravity_sword_weighted_draw                 sword      1  1.1   50 1
            pool_b_cleave_kata                               cross      2  1.2   25 0
            pool_b_event_horizon_kata                        eclipse    9  1.3    0 0
            pool_b_fall_kata                                 dive       1  1.2    0 0
            pool_b_feather_kata                              fan        5  1.0   16 3
            pool_b_orbit_kata                                wheel      6  1.1    0 0
            pool_b_pivot_kata                                helix      2  1.1    0 0
            pool_b_sink_kata                                 maw        7  1.1    0 0
            pool_b_spiral_kata                               drill      3  1.1    0 0
            rise_kata                                        upper      1  1.1    0 2
            strength_kata                                    drop       1  1.2    0 0
            undrawn_long_sword_style_crawl_kata              mound      7  1.1    0 0
            weightless_step                                  ghosts     3  1.0    0 0
            @heavenly_body white
            heavenly_body_comet_rain                         stars     14  1.2    0 0
            heavenly_body_corona                             ball       6  1.2    0 1
            heavenly_body_eclipse                            ball       5  1.3    0 0 gloom
            heavenly_body_nebula_veil                        galaxy    14  1.1    0 0 spirit
            heavenly_body_orbit                              stars      9  1.1    0 1
            heavenly_body_shooting_star                      star       1  1.4    0 0
            heavenly_body_singularity                        comet      1  1.2    0 0 gloom
            heavenly_body_star_lance                         star       1  1.3    0 2
            item_heavenly_body_aphelion_flash                star       2  1.1    8 0
            item_heavenly_body_comet_trail                   comet      2  1.2    0 1
            item_heavenly_body_conjunction_beam              star       3  1.0   16 0
            item_heavenly_body_constellation_gate            star       5  1.1    0 1
            item_heavenly_body_dark_starfall                 star       4  1.2   12 0 gloom
            item_heavenly_body_first_star                    star       1  0.9    0 0
            item_heavenly_body_meridian_ray                  cannon     3  0.7    0 0
            item_heavenly_body_orrery_orbit                  helix      3  1.1    0 1
            item_heavenly_body_perihelion_lance              spear      1  1.3    0 2
            item_heavenly_body_seven_star_meridian           star       7  1.3    0 1
            item_heavenly_body_zenith_guard                  sign       8  1.1    0 0
            item_heavenly_body_zenith_sweep                  whirl      4  1.2    0 0
            pool_b_heavenly_body_celestial_meridian          halo      11  1.2    0 0
            pool_b_heavenly_body_lagrange_ward               sign       5  1.1    0 1
            pool_b_heavenly_body_perihelion                  comet      3  1.2    0 1 fire
            pool_b_heavenly_body_red_giant                   ball       7  1.6    0 0 crimson
            pool_b_heavenly_body_star_needle                 sign       6  1.0    0 4
            pool_b_heavenly_body_sema                        stars     14  1.3    0 3 ember
            pool_b_heavenly_body_umbra                       breath    12  1.0   20 0 dark
            pool_b_heavenly_body_zodiac_arc                  star       6  1.2    0 1 spirit
            @high_speed wind
            high_speed_blur_guard                            mirage     4  1.0    0 0
            high_speed_comet_drop                            comet      1  1.2    0 0
            high_speed_cross_dash                            cross      2  1.3   45 0
            high_speed_gale_strike                           helix      2  1.0    0 0
            high_speed_relay_rush                            fist       5  0.8    0 0
            high_speed_shock_step                            pulse      3  1.0    0 0
            high_speed_sonic_heel                            upper      1  1.1    0 1
            high_speed_whirlwind_kick                        tornado    5  1.1    0 0
            item_high_speed_baton_pass                       needles    2  1.1    4 0
            item_high_speed_corner_cut                       wave       2  1.0   35 0
            item_high_speed_cutback                          sword      1  0.9   65 0
            item_high_speed_flying_start                     dive       1  1.0    0 0
            item_high_speed_lead_change                      ghosts     2  1.0    0 0
            item_high_speed_photo_finish                     ghosts     6  1.2    0 0 white
            item_high_speed_pursuit_lap                      flock      1  1.2    0 1
            item_high_speed_quick_heel                       upper      1  0.9    0 0
            item_high_speed_relay_feint                      ghosts     3  1.0    0 0
            item_high_speed_spike_launch                     spear      1  1.0    0 0
            item_high_speed_split_second                     rake       2  1.1   20 0
            item_high_speed_stride_check                     fist       1  1.0    0 0
            pool_b_high_speed_burst_tackle                   nova       9  1.0    0 0
            pool_b_high_speed_figure_eight                   serpent    8  0.9  0.9 0
            pool_b_high_speed_heel_reversal                  wheel      5  1.0    0 0
            pool_b_high_speed_lateral_cut                    rake       3  1.1   80 0
            pool_b_high_speed_slip_turn                      helix      3  0.9    0 0
            pool_b_high_speed_stride_break                   spikes     6  0.9    0 0
            pool_b_high_speed_switchback                     bolt       2  1.0   10 0
            pool_b_high_speed_vanishing_lap                  ghosts     4  1.1    0 1
            @ice_make ice
            pool_c_bare_knuckle_rush                         fist     4  0.8  0  0  bone
            pool_c_cold_shoulder                             comet    1  1.2  0  0
            pool_c_permafrost_stomp                          nova     12  1.1  0  0
            ice_make_battle_axe                              sword      1  1.2   60 3
            ice_make_cold_excalibur                          sword      1  1.5   80 0
            ice_make_hammer                                  slam       1  1.4    0 3
            ice_make_ice_geyser                              spikes     9  1.3    0 0
            ice_make_ice_impact                              drop       1  1.3    0 0
            ice_make_prison                                  cage       9  1.2    0 0
            ice_make_super_freeze_arrow                      star       1  1.2    0 2
            iced_shell                                       shell     10  1.4    0 1
            pool_b_ice_make_arrows                           needles    7  1.1   12 0
            pool_b_ice_make_cocoon                           shell      8  1.1    0 0
            pool_b_ice_make_cold_slicer                      wave       3  1.1   15 0
            pool_b_ice_make_crescent_blades                  fan        4  1.1   20 0
            pool_b_ice_make_death_scythe                     wave       1  1.5   30 0
            pool_b_ice_make_floor                            spokes     9  1.2    0 0
            pool_b_ice_make_gungnir                          spear      1  1.7    0 0
            pool_b_ice_make_heavy_knights                    ghosts     3  1.5    0 0
            pool_p8_ice_make_clone                           ghosts     2  1.0    0 3
            pool_p8_ice_make_cannon                          ball       4  1.4    0 0
            pool_p8_ice_make_diamond_cage                    cage       6  1.1    0 1
            pool_p8_ice_make_fishnet                         cage      12  1.0    0 2
            pool_p8_ice_make_hedgehog                        shell      9  1.2    0 1
            pool_p8_ice_make_knuckle                         fist       1  1.3    0 0
            pool_p8_ice_make_mouse                           flock      3  0.8    0 1
            pool_p8_ice_make_rampart                         wall       9  1.3    0 0
            pool_p8_ice_make_saucer                          wheel      8  1.0    0 0
            pool_p8_ice_make_snow_tiger                      flock      1  1.7    0 1
            pool_p8_ice_make_titan_feet                      palm       1  1.4    0 0
            pool_p8_ice_make_wall                            wall       7  1.1    0 2
            @lightning lightning
            pool_c_thunder_drum                              ring     5  1.1  0  0
            pool_c_magnet_toss                               toss     5  1.4  0  3  iron
            pool_c_static_palm                               fist     1  1.1  0  0
            arc_shield                                       shield     7  1.1    0 0
            bolt_spear                                       spear      1  1.3    0 0
            item_lightning_coil_arc                          helix      2  1.0    0 1
            item_lightning_coil_snap                         ring       3  1.0    0 0
            item_lightning_copper_spark                      ball       2  0.8    0 0
            item_lightning_forked_strike                     fork       3  1.1    0 0
            item_lightning_live_circuit                      bolt       3  0.9   10 0
            item_lightning_pulse_grounding                   spokes     6  1.0    0 0
            item_lightning_relay_bolt                        bolt       1  1.0    0 0
            item_lightning_relay_convergence                 bolt       5  1.0   18 0
            item_lightning_relay_discharge                   ball       5  1.2    0 1
            item_lightning_static_feedback                   pulse      4  1.0    0 0
            item_lightning_storm_channel                     cannon     4  0.9    0 1
            item_lightning_thunder_resonance                 pulse      6  1.1    0 0
            overcharge                                       cannon     3  1.2    0 1
            pool_b_branching_current                         spokes    10  1.2    0 0
            pool_b_conductor_line                            bolt       1  1.3    0 0
            pool_b_forked_flash                              bolt       2  1.2   14 1
            pool_b_grounded_circuit                          spikes     7  1.0    0 0
            pool_b_lightning_magic_sky_circuit               circles    4  1.1    0 0
            pool_b_magnetic_arc                              wave       2  1.2   20 0
            pool_b_static_needle                             needles    3  1.0    4 0
            pool_b_thunderhead_mantle                        tesla      7  1.1    0 0
            spark_lance                                      drill      2  1.0    0 0
            static_net                                       cage       9  1.1    0 2
            storm_cell                                       ball       6  1.4    0 0
            thunder_crack                                    bolt       2  1.4    6 0
            thunder_snare                                    coil      12  1.0    0 0
            @memory_make spirit
            item_memory_make_memory_make_burning_refrain     bloom      9  1.1    0 0 ember
            item_memory_make_memory_make_constellation_recall star       5  1.0    0 1
            item_memory_make_memory_make_flash_note          needles    1  1.2    0 1
            item_memory_make_memory_make_kept_spark          ball       3  0.8    0 0 spark
            item_memory_make_memory_make_last_recollection   circles    5  1.2    0 0
            item_memory_make_memory_make_layered_echo        pulse      4  1.0    0 0
            item_memory_make_memory_make_mirror_recall       mirage     4  1.0    0 0
            item_memory_make_memory_make_palimpsest_wave     wave       4  1.1   10 0
            item_memory_make_memory_make_reflected_thought   helix      2  1.0    0 0
            item_memory_make_memory_make_rewritten_guard     runes      7  1.0    0 0
            item_memory_make_memory_make_unforgotten_flame   comet      2  1.2    0 1 ember
            item_memory_make_memory_make_winter_memory       shards     8  1.1    0 0 ice
            memory_make_blade_of_flashing_lightning          tesla      8  1.2    0 0 spark
            memory_make_colorful_slashing_attack_flames      wave       3  1.3   25 0 ember
            memory_make_line_of_ancient_master_swordsmen     ghosts     6  1.2    0 0
            memory_make_mirror_shield                        shield     8  1.2    0 0
            memory_make_shadow_bind                          cage       8  1.1    0 3 gloom
            memory_make_showering_ancient_wisdom             needles   12  1.1   12 1
            memory_make_shrine_of_turbulent_fang             gate       5  1.2    0 2
            memory_make_sword_of_frozen_black_lightning      sword      1  1.3   75 0 black_ice
            pool_b_memory_make_echo_of_the_first_blade       sword      2  1.1   60 0
            pool_b_memory_make_footsteps_recalled            ghosts     4  0.9    0 0
            pool_b_memory_make_lessons_in_lightning          bolt       2  1.1   10 0 spark
            pool_b_memory_make_mirror_of_yesterday           circles    2  1.2    0 1
            pool_b_memory_make_remembered_parry              orbit      6  1.0    0 3
            pool_b_memory_make_repeated_barrage              fist       5  0.9    0 0
            pool_b_memory_make_the_frozen_archive            spikes     8  1.1    0 0 ice
            pool_b_memory_make_vault_of_a_thousand_echoes    rain      16  1.0    0 1
            @script_magic gloom
            pool_c_rapier_lunge                              sword    1  1.1  0  0  iron
            pool_c_jutsu_shiki_weight                        array    5  1.2  0  0
            pool_c_winged_dive                               dive     1  1.2  0  1
            dark_ecriture_ruin                               cannon     4  1.0    0 2
            dark_ecriture_shield                             runes      9  1.1    0 0
            dark_ecriture_silence                            seal       5  1.1    0 0
            dark_ecriture_sleep                              runes      6  1.0    0 0
            dark_ecriture_slow                               word       0  1.0    0 1
            dark_ecriture_suffering                          array      5  1.1    0 1
            item_script_magic_dark_ecriture_binding_point    chain      8  1.0    0 2
            item_script_magic_dark_ecriture_blot             ball       6  1.0    0 0
            item_script_magic_dark_ecriture_dark_margin      wave       1  1.2   85 0
            item_script_magic_dark_ecriture_erasure          wave       3  1.2    0 0
            item_script_magic_dark_ecriture_etched_lunge     spear      1  1.1    0 0
            item_script_magic_dark_ecriture_redaction        cannon     2  0.8    0 0
            item_script_magic_dark_ecriture_score            rake       3  1.1   25 0
            item_script_magic_dark_ecriture_smudge           cloudshot  5  1.1    0 0
            item_script_magic_dark_ecriture_steel_margin     sword      1  1.0   70 0
            item_script_magic_jutsu_shiki_boundary_seal      runes      8  1.1    0 0 spirit
            item_script_magic_jutsu_shiki_closed_clause      cage       7  1.0    0 0 spirit
            item_script_magic_jutsu_shiki_final_clause       word       0  1.2    0 0 spirit
            jutsu_shiki                                      circles    3  1.1    0 0 spirit
            pool_b_dark_ecriture_black_edict                 array      4  1.2    0 0
            pool_b_dark_ecriture_countermark                 seal       6  1.2    0 1
            pool_b_dark_ecriture_numbness                    word       0  0.9    0 0
            pool_b_dark_ecriture_panic                       word       0  1.1    0 2
            pool_b_dark_ecriture_severance                   cross      2  1.3   40 0
            pool_b_dark_ecriture_thorn_script                spikes     8  1.0    0 0
            pool_b_jutsu_shiki_binding_clause                runes     10  0.9    0 1 spirit
            pool_b_jutsu_shiki_closed_circle                 array      3  1.0    0 1 spirit
            rune_trap                                        array      1  1.2    0 1 spirit
            @seith_magic spirit
            pool_c_totem_crash                               drop     4  1.1  0  1  brass
            pool_c_doll_pile_up                              drop     8  1.0  0  2
            pool_c_splinter_volley                           needles  5  1.2  0  0  bone
            baryon_formation                                 dolls      5  1.3    0 2
            crumble                                          dolls      4  1.1    0 1
            doll_volley                                      dolls      6  0.9    0 0
            figure_eyes                                      gaze       5  1.0    0 0
            item_seith_magic_doll_encirclement               dolls      5  1.0    0 2
            item_seith_magic_fivefold_volley                 dolls      5  1.0    0 1
            item_seith_magic_marionette_screen               totems     5  1.0    0 0
            item_seith_magic_mask_phalanx                    dolls      6  1.1    0 1
            item_seith_magic_orbit_crossfire                 dolls      3  1.1    0 1
            item_seith_magic_orbit_reversal                  dolls      3  1.0    0 2
            item_seith_magic_pinwheel_formation              dolls      4  1.2    0 2
            item_seith_magic_ring_formation                  dolls      7  0.9    0 2
            item_seith_magic_spool_lash                      chain      9  0.9    0 1
            item_seith_magic_totem_interpose                 totems     6  1.1    0 1
            item_seith_magic_totem_tap                       dolls      1  1.2    0 0
            item_seith_magic_twin_spool_guard                totems     2  1.3    0 0
            pool_b_chevron_formation                         totems     3  1.2    0 0
            pool_b_grand_convergence_formation               dolls      8  1.2    0 1
            pool_b_orbiting_ward                             totems     7  0.9    0 0
            pool_b_pivot_formation                           dolls      3  1.2    0 0
            pool_b_spirit_crossbeam                          dolls      2  1.2    0 1
            pool_b_star_formation                            dolls      5  1.1    0 0
            pool_b_totem_pincer                              totems     4  1.1    0 2
            pool_b_totem_pinwheel                            totems     6  1.0    0 2
            puppet_chain                                     chain     10  1.0    0 0
            soul_lantern                                     cannon     3  0.8    0 0
            spirit_lance                                     spear      1  1.2    0 2
            totem_guard                                      totems     9  1.0    0 1
            @sensory_link spirit
            item_sensory_link_gilded_chorus                  pulse      5  1.0    0 0 brass
            item_sensory_link_gilded_spindle                 drill      2  0.9    0 0 brass
            item_sensory_link_linked_reprieve                heal       8  1.0    0 0
            item_sensory_link_maguilty_weave                 helix      4  1.0    0 0
            item_sensory_link_rebound_thread                 bolt       1  0.9    0 0
            item_sensory_link_resonance_rain                 rain      13  1.0    0 3
            item_sensory_link_resonant_blades                fan        4  1.1   16 0
            item_sensory_link_second_pulse                   pulse      2  1.2    0 0
            item_sensory_link_severed_signal                 wave       1  1.1   40 0
            item_sensory_link_shared_echo                    pulse      3  1.1    0 0
            item_sensory_link_spun_ward                      sash      14  1.1    0 0
            item_sensory_link_thread_prick                   needles    2  0.9    0 0
            link_snare                                       chain     10  1.0    0 0
            maguilty_bloom                                   ball       6  1.1    0 0
            maguilty_chain                                   chain     12  1.1    0 1
            maguilty_pulse                                   rain      11  1.2    0 0
            maguilty_rain                                    rain      16  1.0    0 1
            maguilty_ward                                    shell      9  1.1    0 0
            pool_b_maguilty_convergence                      star       5  1.0   20 0
            pool_b_maguilty_crosslink                        cross      2  1.1   45 0
            pool_b_maguilty_echo_needle                      orbit      6  1.0    0 3
            pool_b_maguilty_empathy_ward                     galaxy    11  1.0    0 0
            pool_b_maguilty_heartline                        sign       6  1.0    0 1
            pool_b_maguilty_second_pulse                     fist       2  1.0    0 0
            pool_b_maguilty_suture                           coil      12  1.0    0 0
            pool_b_maguilty_tangle                           cage       9  1.0    0 2
            sensory_link                                     chain      8  1.2    0 2
            shared_wound                                     rake       3  1.2  -30 0
            three_spread_sensory_link                        fork       3  1.2    0 0
            @solid_script spirit
            item_solid_script_solid_script_cross_out         word       0  1.0    0 1
            item_solid_script_solid_script_double_line       word       0  1.0    0 0
            item_solid_script_solid_script_edge              word       0 1.05    0 0
            item_solid_script_solid_script_fold              word       0  1.1    0 0
            item_solid_script_solid_script_full_stop         word       0  1.2    0 1
            item_solid_script_solid_script_read_ahead        word       0  0.9    0 0
            item_solid_script_solid_script_scratch           word       0  0.9    0 2
            item_solid_script_solid_script_seal              word       0  1.1    0 1
            item_solid_script_solid_script_splinter          word       0 0.95    0 2
            item_solid_script_solid_script_stamp             word       0  1.3    0 1
            item_solid_script_solid_script_stitch            word       0  1.0    0 2
            item_solid_script_solid_script_visor             word       0 1.15    0 0
            pool_b_solid_script_anchor                       word       0  1.2    0 1 iron
            pool_b_solid_script_bastion                      wall       7  1.2    0 0 stone
            pool_b_solid_script_break                        word       0  1.2    0 0 stone
            pool_b_solid_script_carriage                     word       0  1.0    0 0 brass
            pool_b_solid_script_echo                         runes      9  1.0    0 0
            pool_b_solid_script_prism                        word       0  1.1    0 0 prism
            pool_b_solid_script_shutter                      runes      7  1.2    0 2
            pool_b_solid_script_step                         word       0 1.25    0 0
            solid_script_bullet                              word       0  1.0    0 2 brass
            solid_script_drill                               word       0  1.1    0 0 iron
            solid_script_hole                                word       0  1.2    0 1 dark
            solid_script_iron                                word       0  1.3    0 0 iron
            solid_script_oil                                 word       0  1.3    0 0 dark
            solid_script_shine                               word       0  1.0    0 0 white
            solid_script_silent                              word       0  1.0    0 1 dark
            solid_script_storm                               word       0  1.1    0 0 god_wind
            solid_script_thunder                             word       0  1.0    0 0 lightning
            solid_script_water                               word       0  1.1    0 0 water
            @sword_magic iron
            pool_p8_requip_dagger_recall                     needles    1  1.3    0 3
            @teleport spirit
            direct_line_ambush                               ghosts     2  1.1    0 1
            direct_line_blink_strike                         ghosts     3  1.1    0 1
            direct_line_doorway                              gate       3  1.1    0 0
            direct_line_escape                               ghosts     3  0.9    0 3
            direct_line_pitfall                              maw        7  1.0    0 0
            direct_line_return_blade                         sword      1  1.1   70 0
            direct_line_scatter                              stars     12  1.0    0 0
            direct_line_swap                                 circles    2  1.1    0 1
            item_teleport_bearing_rescue                     ghosts     2  0.9    0 3
            item_teleport_blank_margin                       ring       3  1.0    0 0
            item_teleport_compass_reversal                   wheel      4  1.0    0 0
            item_teleport_crossing_cut                       cross      2  1.1   45 0
            item_teleport_map_fold                           seal       4  1.1    0 0
            item_teleport_marker_step                        ghosts     1  1.0    0 1
            item_teleport_redrawn_route                      star       3  0.9    0 1
            item_teleport_short_detour                       helix      2  0.9    0 0
            item_teleport_waystone_flank                     ghosts     3  1.0    0 1
            item_teleport_waystone_intercept                 fist       1  1.1    0 0
            item_teleport_waystone_recall                    circles    3  0.9    0 1
            item_teleport_waystone_relay                     star       4  1.0    0 1
            pool_b_direct_line_backtrack                     array      2  1.0    0 1
            pool_b_direct_line_blink                         ghosts     1  0.9    0 3
            pool_b_direct_line_false_exit                    ghosts     4  1.0    0 3
            pool_b_direct_line_far_side                      star       1  1.1    0 0
            pool_b_direct_line_intercept                     wave       1  1.2    0 0
            pool_b_direct_line_jump_cut                      rake       2  1.1   40 0
            pool_b_direct_line_pinpoint                      needles    1  1.2    0 1
            pool_b_direct_line_relay                         star       5  0.9    0 1
            @titan stone
            giant_body_wall                                  wall       6  1.4    0 0
            giant_clap                                       fork       2  1.4    0 0
            giant_ground_pound                               ring       5  1.4    0 2
            giant_hammer_fist                                palm       1  1.5    0 0
            giant_knuckle_rain                               rain       9  1.5    0 5
            giant_pebble_flick                               toss       1  1.0    0 0
            giant_shadow                                     sinking    1  1.5    0 0 gloom
            giant_shoulder_charge                            comet      1  1.5    0 0
            item_titan_braced_step                           mound      6  1.2    0 0
            item_titan_broad_guard                           statue     6  1.2    0 0
            item_titan_colossus_hold                         grip       1  1.4    0 1
            item_titan_colossus_uppercut                     upper      1  1.5    0 0
            item_titan_full_weight_stomp                     slam       1  1.6    0 0
            item_titan_heel_quake                            spokes     8  1.2    0 0
            item_titan_oversized_hook                        fist       1  1.4   60 0
            item_titan_titan_knuckle                         fist       1  1.6    0 0
            item_titan_titans_double_fist                    fist       2  1.3    0 0
            item_titan_titans_falling_palm                   palm       1  1.3    0 0
            item_titan_vambrace_hammer                       slam       1  1.2    0 3
            item_titan_wristband_punch                       fist       1  1.3    0 0 brass
            pool_b_giant_basin_slam                          bloom      8  1.3    0 0
            pool_b_giant_double_stomp                        palm       2  1.3    0 0
            pool_b_giant_hammer_sweep                        tail       6  1.2   90 0
            pool_b_giant_heel_tap                            ring       2  1.0    0 2
            pool_b_giant_knee_guard                          shield     6  1.3    0 0
            pool_b_giant_overhead_clap                       paw        2  1.3    0 0
            pool_b_giant_shoulder_drop                       dive       1  1.4    0 0
            pool_b_giant_wide_palm                           nova      10  1.3    0 0
            @water water
            item_water_backwater_catch                       chain     10  1.0    0 1
            item_water_breakwater_ring                       ring       4  1.2    0 1
            item_water_cloudburst_needles                    rain      14  1.0    0 1
            item_water_dolls_downpour                        breath    12  1.0   18 0
            item_water_droplet_dart                          needles    2  1.0    0 0
            item_water_ebb_shears                            cross      2  1.2   45 0
            item_water_flood_veil                            wall       7  1.1    0 0
            item_water_rainwoven_wings                       wingburst  8  1.1    0 0
            item_water_reed_current                          helix      3  1.0    0 0
            item_water_runoff_spiral                         whirl      4  1.1    0 0
            item_water_shelter_from_the_rain                 shell      9  1.2    0 0
            item_water_undercurrent_lash                     tail       9  1.0   80 0
            pool_b_brackish_coil                             coil      14  1.0    0 0
            pool_b_driftwater_lance                          spear      1  1.2    0 0
            pool_b_floodgate_spiral                          drill      3  1.3    0 2
            pool_b_foam_screen                               foam      14  1.2    0 0
            pool_b_riptide_spiral                            tornado    9  1.1    0 0
            pool_b_tidewall_break                            bloom      9  1.3    0 0
            pool_b_undertow_lash                             serpent   10  1.0  0.6 0
            pool_b_water_mantle                              mantle     8  1.1    0 0
            sierra                                           comet      3  1.4    0 1
            tidal_sweep                                      wingburst 10  1.4    0 1
            water_bubbles                                    bubbles   12  1.1    0 0
            water_claw                                       rake       4  1.2   30 0
            water_cyclone                                    tornado   12  1.3    0 0
            water_dome                                       shell     11  1.3    0 0
            water_jigsaw                                     wheel      9  1.1    0 0
            water_ray                                        cannon     3  0.9    0 0
            @wind wind
            pool_c_gale_shrapnel                             shards   6  1.0  0  0  stone
            pool_c_pressure_drop                             palm     6  1.1  0  0
            pool_c_tailwind_kick                             upper    1  1.2  0  1
            cyclone_snare                                    tornado    6  0.9    0 0
            downdraft                                        dive       1  1.1    0 0
            emera_baram                                      nova      14  1.4    0 1
            gale_lance                                       spear      1  1.3    0 2
            item_wind_chime_cut                              whirl      2  1.0    0 0
            item_wind_crosswind_chime                        pulse      4  1.0    0 0
            item_wind_cyclone_reap                           whirl      4  1.2    0 0
            item_wind_eye_of_the_scythe                      galaxy    12  1.2    0 0
            item_wind_fan_shear                              fan        5  1.1   22 0
            item_wind_folding_gale                           wave       2  1.1  -20 0
            item_wind_rising_harvest                         upper      1  1.2    0 2
            item_wind_scythe_draft                           wave       1  1.4   35 0
            item_wind_slipstream_step                        ghosts     3  1.0    0 0
            item_wind_streamer_flick                         sash      12  1.4    0 0
            item_wind_whistling_dart                         needles    2  1.0    0 0
            item_wind_windbreak_sweep                        wave       3  1.2    5 0
            pool_b_crosswind_sweep                           breath    12  1.0   26 0
            pool_b_draft_parry                               halo       8  0.9    0 0
            pool_b_gust_meridian                             spokes     8  1.1    0 0
            pool_b_kitewind_blade                            cross      2  1.0   30 0
            pool_b_rising_jetstream                          pillar     1  1.2    0 2
            pool_b_squall_fold                               helix      3  1.1    0 0
            pool_b_wind_funnel                               drill      3  1.2    0 2
            pool_b_wind_wall                                 wall       7  1.2    0 0
            razor_gust                                       rake       4  1.2   15 0
            tailwind_veil                                    mantle     7  1.4    0 0
            vacuum_burst                                     ball       7  1.2    0 1
            wind_barrier                                     orbit      9  1.2    0 0
            """;

    public static final Map<String, Look> LOOKS = SlayerLookTable.parse(TABLE);
}
