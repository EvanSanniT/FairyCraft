package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.LedgerEffects.Mesh;
import com.arcaneguilds.magic.client.LedgerEffects.Track;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.arcaneguilds.magic.client.fx.Impacts;
import com.arcaneguilds.magic.client.fx.Warmth;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Evan (Dec 24): every magic should look like it does in the show. Spells that make a thing (a hammer of ice, a stone
 * fist, a snow tiger) show that thing, as a {@link VoxelModel} from {@code tools/art/voxel/conjure.py}, instead of a
 * bundle of loose shapes. The table says which model a spell calls up and how it moves:
 *
 * <pre>
 * fly      leaves the hand and flies to the target; creatures beat their wings
 * spin     flies while turning like a thrown disc
 * run      gallops along the ground to the target
 * thrust   shoots out of the hand, stops at the target and draws back
 * chop     swung over the head and brought down in front of the mage
 * sweep    swung flat from right to left
 * slam     comes down on the target from above, with nobody holding it
 * rise     bursts out of the ground at the target (several: over the whole area)
 * drop     falls out of the sky onto the target (several: over the whole area)
 * stand    a wall in front of the mage
 * around   a ring of them turning round the mage or the spot
 * enclose  closes round the target
 * face     stands upright at the target, looking back at the mage
 * reach    grows out of the mage's shoulder to the target (Titan's own arms)
 * shoot    held at the shoulder, fires what its last column names
 * </pre>
 *
 * A wind-up builds the thing up in the hand. Impacts, sounds, seals and numbers stay as they were.
 */
final class ConjureFx {
    private ConjureFx() {}

    record Line(String model, String motion, double scale, int count, String shot) {}

    private static final Map<String, Line> TABLE = new HashMap<>();
    private static final java.util.Set<String> ALSO = new java.util.HashSet<>();

    // spell                               model            motion   scale  n  shot
    private static final String LINES = """
            ice_make_battle_axe                 ice_axe          sweep    1.6    1
            ice_make_cold_excalibur             ice_sword        chop     1.7    1
            ice_make_eagle                      ice_eagle        fly      1.0    5
            ice_make_hammer                     ice_hammer       slam     1.7    1
            ice_make_ice_geyser                 ice_spikes       rise     1.5    3
            ice_make_ice_impact                 ice_hammer       slam     2.6    1
            ice_make_prison                     ice_cage         enclose  1.25   1
            ice_make_super_freeze_arrow         ice_bow          shoot    1.0    1  ice_arrow
            iced_shell                          ice_coffin       enclose  1.25   1
            pool_b_ice_make_arrows              ice_arrow        fly      1.0    7
            pool_b_ice_make_cocoon              ice_cocoon       stand    1.25   1
            pool_b_ice_make_cold_slicer         ice_crescent     fly      1.3    4
            pool_b_ice_make_crescent_blades     ice_crescent     spin     1.4    2
            pool_b_ice_make_death_scythe        ice_scythe       sweep    1.7    1
            pool_b_ice_make_floor               ice_floor        rise     1.3    1
            pool_b_ice_make_gungnir             ice_gungnir      rise     2.2    1
            pool_b_ice_make_heavy_knights       ice_knight       run      1.0    3
            pool_c_permafrost_stomp             ice_spikes       rise     1.0    7
            pool_p8_ice_make_cannon             ice_cannon       shoot    1.1    1  ice_ball
            pool_p8_ice_make_diamond_cage       ice_diamond      enclose  1.3    1
            pool_p8_ice_make_fishnet            ice_net          rise     1.4    1
            pool_p8_ice_make_knuckle            ice_knuckle      rise     1.0    5
            pool_p8_ice_make_mouse              ice_mouse        run      1.5    3
            pool_p8_ice_make_rampart            ice_rampart      stand    1.15   1
            pool_p8_ice_make_saucer             ice_saucer       spin     2.0    1
            pool_p8_ice_make_snow_tiger         ice_tiger        run      1.1    1
            pool_p8_ice_make_titan_feet         ice_foot         drop     1.3    2
            pool_p8_ice_make_wall               ice_wall         stand    1.0    1

            boulder_throw                       earth_boulder    fly      1.3    1
            iron_rock_fist                      earth_fist       thrust   1.6    1
            iron_rock_powder_explosion          earth_boulder    fly      .6     6
            iron_rock_spikes                    earth_spikes     rise     1.4    1
            iron_rock_wall                      earth_wall       stand    1.05   1
            iron_rock_wall_continuous_formation earth_wall       around   .85    5
            item_earth_basalt_litany            earth_pillar     fly      .7     1
            item_earth_bead_circle              earth_beads      around   2.0    1
            item_earth_earthen_sanctuary        earth_dome       rise     1.2    1
            item_earth_granite_flick            earth_boulder    fly      .45    1
            item_earth_iron_bead_barrage        earth_bead       drop     1.3    9
            item_earth_last_bead                earth_bead       slam     5.0    1
            item_earth_masons_tap               earth_slab       fly      .55    1
            item_earth_pillar_litany            earth_pillar     rise     1.0    3
            item_earth_quarry_shock             earth_spikes     rise     .8     5
            item_earth_slate_shards             earth_spikes     rise     .9     3
            item_earth_stonefall_verse          earth_slab       drop     .8     3
            item_earth_tablet_bulwark           earth_tablet     stand    1.25   3
            pool_b_basalt_enclosure             earth_pillar     stand    .95    5
            pool_b_basalt_half_dome             earth_dome       rise     1.3    1
            pool_b_bedrock_stamp                earth_slab       drop     1.6    1
            pool_b_boulder_coil                 earth_boulder    fly      .7     3
            pool_b_falling_slabs                earth_slab       drop     1.1    6
            pool_b_gravel_bolt                  earth_boulder    fly      .35    5
            pool_b_shale_screen                 earth_tablet     around   .9     5
            pool_b_stone_rib                    earth_spikes     rise     1.0    6
            rock_avalanche                      earth_boulder    drop     .9     9
            rock_mountain                       earth_spikes     rise     2.4    1
            rumbling_mt_fuji                    earth_fuji       rise     1.3    1
            supreme_king_rock_crush             earth_boulder    drop     3.4    1
            talus                               earth_knuckle    rise     1.3    1

            item_wind_cyclone_reap              wind_scythe      sweep    1.9    1
            item_wind_eye_of_the_scythe         wind_scythe      sweep    1.9    1
            item_wind_rising_harvest            wind_scythe      chop     1.7    1
            item_wind_scythe_draft              wind_scythe      spin     1.2    1

            bolt_spear                          bolt_spear       fly      1.4    1
            thunder_palace                      thunder_lacrima  around   1.3    8
            pool_c_thunder_drum                 thunder_drum     around   1.2    4

            arc_of_time_age                     time_glass       enclose  1.0    1
            arc_of_time_decay                   time_hand        rise     1.4    3
            arc_of_time_rewind_strike           time_hand        spin     1.0    2
            arc_of_time_slow_field              time_clock       fly      1.2    3
            arc_of_time_stop                    time_clock       face     1.7    1
            flash_forward                       time_orb         drop     1.0    9
            infinite_sphere                     time_orb         fly      .9     11
            item_arc_of_time_backward_hand      time_clock       around   .7     4
            item_arc_of_time_borrowed_beat      time_pendulum    sweep    1.5    1
            item_arc_of_time_closing_epoch      time_clock       around   1.5    8
            item_arc_of_time_counterclockwise   time_hand        sweep    1.7    1
            item_arc_of_time_dial_reset         time_clock       face     1.2    1
            item_arc_of_time_frozen_chime       time_bell        slam     1.3    1
            item_arc_of_time_lost_hour          time_clock       spin     .9     3
            item_arc_of_time_pendulum_snare     time_pendulum    chop     1.7    1
            item_arc_of_time_repeating_moment   time_orb         fly      1.1    3
            item_arc_of_time_stolen_tick        time_hand        fly      .9     2
            item_arc_of_time_timekeepers_mark   time_hand        rise     1.5    12
            last_ages                           time_clock       around   2.0    6
            parallel_worlds                     time_orb         around   1.6    6
            pool_b_arc_of_time_clockfall        time_clock       drop     1.1    5
            pool_b_arc_of_time_deferred_strike  time_hand        chop     1.7    1
            pool_b_arc_of_time_sandglass_snare  time_glass       enclose  1.2    1

            arc_of_embodiment_chain_beast       chain_beast      run      1.3    1
            arc_of_embodiment_gate_of_spears    ice_gungnir      rise     1.0    7
            arc_of_embodiment_golem_fist        earth_fist       thrust   1.8    1
            arc_of_embodiment_labyrinth         mind_citadel     around   .8     5
            belcusas_the_golden_arm             gold_arm         thrust   2.2    1
            ghosts_of_brittia                   brittia_ghost    fly      1.0    5
            golden_shield                       gold_shield      stand    1.0    1
            iron_maiden                         iron_maiden      enclose  1.1    1
            item_arc_of_embodiment_architects_grasp  gold_arm    thrust   1.6    1
            item_arc_of_embodiment_brass_sentinels   brass_sentinel  run  1.0    4
            item_arc_of_embodiment_engraved_bastion  gold_shield around   1.1    6
            item_arc_of_embodiment_figure_charge     brass_sentinel  run  .8     3
            item_arc_of_embodiment_imagined_citadel  mind_citadel    drop 1.5    1
            item_arc_of_embodiment_seal_bound_beast  chain_beast run      1.0    2
            item_arc_of_embodiment_sketched_fist     gold_arm    thrust   1.2    1
            item_arc_of_embodiment_unwritten_colossus  clay_colossus  rise 1.5   1
            jet_black_sword                     black_sword      sweep    1.8    1
            pool_b_arc_of_embodiment_bronze_chariot  bronze_chariot   run 1.2    1
            pool_b_arc_of_embodiment_colossus_of_glass  glass_colossus   run  1.4  1
            pool_b_arc_of_embodiment_glass_hound     glass_hound run      1.2    1
            pool_b_arc_of_embodiment_marionette_blade  black_sword  drop  .8     6
            pool_b_arc_of_embodiment_paper_drake     paper_drake fly      1.8    1
            pool_b_arc_of_embodiment_phantom_keep    mind_citadel  stand  1.2    1
            tower_of_dingir                     dingir_tower     stand    1.1    1

            item_memory_make_memory_make_layered_echo       memory_tome       fly     .9    3
            item_memory_make_memory_make_mirror_recall      memory_mirror     around  .9    6
            item_memory_make_memory_make_palimpsest_wave    memory_tome       fly     1.2   5
            item_memory_make_memory_make_reflected_thought  memory_mirror     fly     .8    1
            item_memory_make_memory_make_rewritten_guard    memory_tome       around  1.0   4
            item_memory_make_memory_make_last_recollection  memory_swordsman  run     1.4   1
            memory_make_line_of_ancient_master_swordsmen    memory_swordsman  run     1.1   5
            memory_make_mirror_shield                       memory_mirror     stand   1.1   1
            memory_make_shrine_of_turbulent_fang            memory_shrine     enclose 1.3   1
            memory_make_sword_of_frozen_black_lightning     memory_sword      chop    2.0   1
            pool_b_memory_make_echo_of_the_first_blade      memory_sword      sweep   1.6   1
            pool_b_memory_make_footsteps_recalled           memory_swordsman  run     .9    2
            pool_b_memory_make_lessons_in_lightning         bolt_spear        fly     1.0   3
            pool_b_memory_make_mirror_of_yesterday          memory_mirror     fly     1.1   1
            pool_b_memory_make_the_frozen_archive           memory_tome       slam    2.6   1
            pool_b_memory_make_vault_of_a_thousand_echoes   memory_sword      drop    .8    10

            crash                               crash_cubes      enclose  1.0    1
            crash_breaker                       crash_cubes      rise     1.1    5
            crash_collapse                      crash_wall       fly      1.0    1
            crash_fracture_field                crash_cube       drop     1.2    12
            crash_rupture                       crash_cubes      rise     1.2    3
            crash_shatter_shot                  crash_cube       fly      .8     7
            crash_shockwall                     crash_wall       stand    1.1    1
            crash_splinter                      crash_cube       fly      .55    9
            crash_wave                          crash_cubes      rise     .9     7
            item_crash_complete_fracture        crash_cubes      enclose  1.4    1
            item_crash_wardbreaker_crash        crash_cube       around   .9     8
            pool_b_crash_chip_shot              crash_cube       fly      .5     3
            pool_b_crash_rebound_fracture       crash_cube       fly      1.2    2
            pool_b_crash_shard_screen           crash_wall       around   .6     5
            pool_b_crash_thousand_splinters     crash_cube       drop     .6     16
            shatter_line                        crash_cubes      rise     1.0    2

            giant_fist                          own_arm          reach    3.2    1
            giant_grip                          own_palm         reach    3.0    1
            giant_ground_pound                  own_fist         slam     3.4    1
            giant_hammer_fist                   own_fist         slam     3.8    1
            giant_knuckle_rain                  own_fist         drop     2.0    8
            giant_palm                          own_palm         reach    3.6    1
            giant_pebble_flick                  earth_boulder    fly      .6     1
            giant_stomp                         own_foot         drop     3.8    1
            giant_body_wall                     own_guard        stand    1.6    1
            giant_clap                          own_palm         reach    2.6    2
            giant_shadow                        own_shadow       rise     2.6    1
            giant_shoulder_charge               own_body         run      2.0    1
            item_titan_colossus_hold            own_up           rise     2.2    4
            pool_b_giant_knee_guard             own_foot         stand    1.8    1
            pool_b_giant_shoulder_drop          own_body         drop     2.2    1
            item_titan_colossus_uppercut        own_up           rise     3.0    1
            item_titan_full_weight_stomp        own_foot         drop     3.6    1
            item_titan_heel_quake               own_foot         drop     2.8    1
            item_titan_oversized_hook           own_arm          reach    2.8    1
            item_titan_titan_knuckle            own_arm          reach    3.6    1
            item_titan_titans_double_fist       own_arm          reach    2.4    2
            item_titan_titans_falling_palm      own_fist         slam     3.2    1
            item_titan_vambrace_hammer          own_fist         slam     2.6    1
            item_titan_wristband_punch          own_arm          reach    2.4    1
            pool_b_giant_basin_slam             own_fist         slam     3.4    1
            pool_b_giant_double_stomp           own_foot         drop     2.8    2
            pool_b_giant_hammer_sweep           own_club         sweep    3.6    1
            pool_b_giant_heel_tap               own_up           around   1.2    3
            pool_b_giant_overhead_clap          own_fist         slam     3.0    1
            pool_b_giant_wide_palm              own_up           rise     2.4    5

            heavenly_body_comet_rain            star_meteor      drop     .8     9
            heavenly_body_sema                  star_meteor      drop     4.4    1
            heavenly_body_orbit                 star_orb         around   .9     6
            item_heavenly_body_comet_trail      star_meteor      fly      .8     1
            item_heavenly_body_orrery_orbit     star_orb         spin     .8     4
            pool_b_heavenly_body_sema           star_meteor      drop     3.4    1

            high_speed_blur_guard               speed_ghost      around   1.0    4
            item_high_speed_lead_change         speed_ghost      run      1.0    2
            item_high_speed_photo_finish        speed_ghost      run      1.0    4
            item_high_speed_pursuit_lap         speed_ghost      run      1.0    1
            item_high_speed_relay_feint         speed_ghost      run      1.0    3
            pool_b_high_speed_vanishing_lap     speed_ghost      run      1.0    3

            item_script_magic_dark_ecriture_etched_lunge  rapier  thrust  1.4    1
            item_script_magic_dark_ecriture_steel_margin  rapier  sweep   1.4    1
            item_script_magic_jutsu_shiki_boundary_seal   rune_box  enclose  1.1  1
            item_script_magic_jutsu_shiki_closed_clause   rune_box  enclose  1.3  1
            item_script_magic_jutsu_shiki_final_clause    rune_box  enclose  1.5  1
            jutsu_shiki                         rune_box         enclose  1.3    1
            pool_b_jutsu_shiki_binding_clause   rune_box         enclose  1.0    1
            pool_b_jutsu_shiki_closed_circle    rune_box         rise     1.7    1
            pool_c_jutsu_shiki_weight           rune_box         rise     1.5    1
            pool_c_rapier_lunge                 rapier           thrust   1.6    1
            rune_trap                           rune_box         rise     1.1    1

            direct_line_doorway                 path_door        enclose  1.1    1
            direct_line_return_blade            rapier           spin     1.2    1
            direct_line_swap                    path_door        around   .9     2
            item_teleport_crossing_cut          path_door        fly      .8     1
            item_teleport_waystone_intercept    way_stone        slam     1.3    1
            item_teleport_waystone_relay        way_stone        drop     .9     3
            pool_b_direct_line_backtrack        path_door        around   1.0    4
            pool_b_direct_line_false_exit       path_door        around   .9     3
            pool_b_direct_line_jump_cut         rapier           sweep    1.4    1

            anchor_kata                                     gravity_press    drop     1.0    1
            crush_kata                                      gravity_press    drop     1.4    1
            strength_kata                                   gravity_press    drop     1.2    1
            pool_b_sink_kata                                gravity_press    drop     1.5    1
            pool_b_fall_kata                                gravity_press    drop     .9     1
            item_gravity_sword_anchored_point               gravity_press    drop     1.0    1
            rise_kata                                       gravity_rock     rise     1.1    6
            pool_b_feather_kata                             gravity_rock     rise     .8     5
            gravity_well                                    gravity_hole     fly      1.0    1
            pool_b_event_horizon_kata                       gravity_hole     face     1.6    1
            pool_b_orbit_kata                               gravity_rock     spin     .9     4
            heavy_draw                                      sheathed_sword   sweep    1.7    1
            undrawn_slice_kata                              sheathed_sword   sweep    1.5    1
            undrawn_long_sword_style_crawl_kata             sheathed_sword   sweep    1.4    1
            item_gravity_sword_lodestone_sweep              sheathed_sword   sweep    1.7    1
            item_gravity_sword_scabbard_check               sheathed_sword   thrust   1.3    1
            item_gravity_sword_sealed_draw                  sheathed_sword   chop     1.6    1
            pool_b_cleave_kata                              sheathed_sword   chop     1.6    1
            pool_b_pivot_kata                               sheathed_sword   sweep    1.3    1
            pool_b_spiral_kata                              sheathed_sword   sweep    1.9    1
            item_gravity_sword_archenemy_deep_draw          drawn_sword      sweep    2.0    1
            item_gravity_sword_archenemy_falling_crescent   drawn_sword      chop     2.4    1
            item_gravity_sword_archenemy_held_horizon       drawn_sword      sweep    2.2    1
            item_gravity_sword_falling_edge                 sheathed_sword   chop     1.8    1
            baryon_formation                                seith_doll       form     1.0    5 ring
            item_seith_magic_ring_formation                 seith_doll       form     .9     5 ring
            item_seith_magic_doll_encirclement              seith_doll       around   1.0    5
            item_seith_magic_fivefold_volley                seith_doll       fly      1.0    5
            doll_volley                                     seith_doll       fly      .9     5
            doll_switch                                     seith_doll       around   .9     2
            item_seith_magic_orbit_crossfire                seith_doll       form     1.0    5 star
            item_seith_magic_orbit_reversal                 seith_doll       spin     1.0    4
            item_seith_magic_pinwheel_formation             seith_doll       form     1.0    5 cross
            item_seith_magic_twin_spool_guard               seith_doll       around   1.0    2
            item_seith_magic_mask_phalanx                   seith_doll       form     1.0    5 line
            item_seith_magic_marionette_screen              seith_totem      stand    .8     3
            item_seith_magic_totem_interpose                seith_totem      rise     1.0    2
            item_seith_magic_totem_tap                      seith_totem      slam     1.1    1
            line_formation                                  seith_doll       form     1.0    5 line
            pool_b_chevron_formation                        seith_doll       around   .9     3
            pool_b_grand_convergence_formation              seith_doll       form     1.1    8 ring
            pool_b_orbiting_ward                            seith_doll       around   .9     5
            pool_b_pivot_formation                          seith_doll       form     1.0    5 cross
            pool_b_spirit_crossbeam                         seith_doll       form     1.0    4 cross
            pool_b_star_formation                           seith_doll       form     1.0    5 star
            pool_b_totem_pincer                             seith_totem      rise     .9     2
            pool_b_totem_pinwheel                           seith_totem      rise     .8     4
            pool_c_doll_pile_up                             seith_doll       drop     1.1    9
            pool_c_totem_crash                              seith_totem      drop     1.7    1
            totem_guard                                     seith_totem      around   .8     3
            victory_formation                               seith_doll       form     1.0    5 vee
            x_formation                                     seith_doll       form     1.0    5 cross
            five_layered_sacred_song                        staff_planted    +around  1.0    5
            pool_b_eight_layered_magic_circle_lantern_vault staff_planted    +around  1.0    8
            pool_b_four_layered_magic_circle_split_wave     staff_planted    +around  1.0    4
            pool_b_two_layered_magic_circle_prism_screen    staff_planted    +around  1.0    2
            pool_b_six_layered_magic_circle_crown_array     staff_planted    +around  1.0    6
            item_edolas_staves_circle_intercept             staff_planted    +around  .9     3
            item_edolas_staves_spiral_array                 staff_planted    +around  1.0    5
            item_edolas_staves_fivefold_convergence         edolas_staff     fly      1.0    5
            item_edolas_staves_twin_resonance               edolas_staff     spin     1.0    2
            pool_b_staffstorm                               staff_planted    drop     1.1    9
            pool_b_staff_counterspin                        edolas_staff     spin     1.2    1
            skyscraper                                      staff_planted    +rise    1.0    5
            staff_sweep                                     edolas_staff     sweep    1.4    1
            staff_volley                                    edolas_staff     fly      1.0    5
            staff_pivot                                     edolas_staff     spin     .9     1
            card_call_card                                  card_deck        around   .8     5
            card_conversion                                 card_deck        around   .8     4
            card_full_house                                 card_deck        fly      .9     5
            card_grand_arcana                               card_deck        drop     1.3    12
            card_gust_shuffle                               card_wind        around   .9     8
            card_healing_spring                             card_fountain    around   .9     4
            card_lovers                                     card_lovers      face     1.7    1
            card_lucky_draw                                 card_deck        around   .9     3
            card_magic_mirror_card                          card_mirror      face     2.0    1
            card_magic_shield_card                          card_shield      stand    1.0    1
            card_moonlit_mirage                             card_moon        around   .9     5
            card_prayers_fountain                           card_fountain    around   1.2    6
            card_rain_scatter                               card_water       drop     .9     12
            card_random_throwing                            card_deck        fly      .9     7
            card_royal_flush                                card_deck        fly      1.0    5
            card_sleep                                      card_moon        face     1.7    1
            card_star_scatter                               card_star        fly      .9     7
            card_starlight_hand                             card_star        fly      .9     5
            card_storm                                      card_deck        spin     .8     9
            card_sunflare                                   card_sun         around   1.2    8
            card_suns_strength                              card_sun         around   .9     4
            card_tidal_pull                                 card_water       around   1.1    8
            card_tower_fall                                 card_tower       drop     2.6    1
            card_wish_card                                  card_star        around   .9     3
            card_woman_wall                                 card_woman       stand    1.0    3
            card_world_deal                                 card_world       around   1.3    10
            pool_b_call_cards                               card_deck        around   1.0    8
            pool_b_card_magic_crown_draw                    card_crown       fly      1.4    1
            pool_b_card_magic_falling_court                 card_crown       drop     1.1    9
            pool_b_card_magic_final_hand                    card_deck        around   1.3    7
            pool_b_card_magic_fourfold_deal                 card_deck        fly      1.0    4
            pool_p8_card_magic_ace_of_spades                card_spade       fly      1.6    1
            pool_p8_card_magic_bottom_deal                  card_deck        fly      .9     3
            pool_p8_card_magic_cut_the_deck                 card_deck        around   .8     6
            pool_p8_card_magic_diamond_cut                  card_diamond     spin     1.4    1
            pool_p8_card_magic_double_down                  card_deck        fly      1.2    2
            pool_p8_card_magic_fold                         card_deck        around   .7     4
            pool_p8_card_magic_jokers_switch                card_joker       fly      1.5    1
            pool_p8_card_magic_pair_of_hearts               card_heart       around   1.1    2
            pool_p8_card_magic_straight_flush               card_deck        fly      .9     5
            pool_p8_card_magic_three_of_clubs               card_club        fly      1.0    3
            pool_p8_card_magic_wild_suit                    card_deck        fly      .9     6
            random_throwing                                 card_deck        drop     .9     9
            sleep_card                                      card_moon        face     1.8    1
            suns_strength                                   card_sun         fly      1.3    1
            the_prayers_fountain                            card_fountain    around   1.3    8
            thunderbolts_fate                               card_bolt        +drop    1.4    3
            card_thunderbolts_fate                          card_bolt        +around  1.0    4
            """;

    static {
        for (String line : LINES.split("\n")) {
            if (line.isBlank()) continue;
            String[] c = line.trim().split("\\s+");
            TABLE.put("arcaneguilds:" + c[0], new Line(c[1], c[2].replace("+", ""), Double.parseDouble(c[3]), Integer.parseInt(c[4]), c.length > 5 ? c[5] : ""));
            if (c[2].startsWith("+")) ALSO.add("arcaneguilds:" + c[0]);
        }
    }

    /** For tests: every spell that calls something up. */
    static Map<String, Line> table() { return TABLE; }

    static Line of(String move) { return TABLE.get(move); }

    /** The spells ("+" in the table) whose own look is drawn as well. */
    static boolean also(String move) { return ALSO.contains(move); }

    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final PoseStack STACK = new PoseStack();
    private static Mesh mesh;
    private static int tint;
    /** Where the stack stands, camera-relative, and how large the thing on it is. */
    private static Vec3 stands = Vec3.ZERO;
    private static double size;
    private static final org.joml.Matrix4f VIEW = new org.joml.Matrix4f();
    private static double age;
    private static float alpha;
    private static String ownLimb;
    private static Entity caster;
    private static boolean atSelf;

    /** Draws the spell's thing. False when the spell has none, so that its usual look is drawn. */
    static boolean draw(Mesh m, Track t, double u, double len, boolean tell, Vec3 camera, double partialAge) {
        var line = TABLE.get(t.move().id());
        if (line == null) return false;
        double time = Math.max(0, u * t.duration());
        tint = MagicFx.tint(t.move(), Math.round(t.stamp() + time), t.owner());
        Warmth.begin(t.move().school(), stuff(line.model));
        boolean drawn = drawThing(line, m, t, u, len, tell, camera, partialAge);
        if (drawn) Warmth.end(m.canvas(), tint, time, tell ? u : Math.min(1, (1 - u) * 4), LedgerEffects.low());
        return drawn;
    }

    /** What a thing is made of, for the loose bits round it; empty goes by the school. */
    private static String stuff(String model) {
        if (model.startsWith("ice_")) return "ice";
        if (model.startsWith("earth_") || model.equals("gravity_rock")) return "stone";
        if (model.startsWith("bolt_") || model.startsWith("thunder_") || model.equals("card_bolt")) return "lightning";
        if (model.startsWith("wind_")) return "wind";
        return model.equals("star_meteor") || model.equals("card_sun") ? "fire" : "";
    }

    private static boolean drawThing(Line line, Mesh m, Track t, double u, double len, boolean tell, Vec3 camera, double partialAge) {
        var level = Minecraft.getInstance().level;
        Entity owner = level == null ? null : level.getEntity(t.owner());
        // A Titan's own limb is drawn from the caster's own look; a rock of the same kind stands in for its flags, and for
        // the limb itself when the caster has none to make huge.
        boolean limb = OwnLimb.is(line.model);
        ownLimb = limb && OwnLimb.has(owner, line.model) ? line.model : null;
        var model = VoxelModel.get("conjure", !limb ? line.model : OwnLimb.stands(line.model) ? "earth_knuckle" : OwnLimb.swung(line.model) ? "ice_hammer" : "earth_fist");
        if (model == null) return false;
        mesh = m;
        age = partialAge;
        caster = owner;
        // A spell that swings or throws the item in hand takes it out of the hand.
        if (owner != null && (line.model.endsWith("_sword") || line.model.equals("edolas_staff") && line.motion.equals("sweep"))) HeldItems.away(owner.getId());
        // Straight down, or a strike whose effect already starts where it lands.
        boolean vertical = Math.abs(m.forward().y) > .85 || t.phase().equals("strike") && FxPresets.get(t.move()).strikeOriginZ;
        Vec3 fwd = m.forward();
        if (vertical && owner != null) fwd = Vec3.directionFromRotation(0, owner.getYRot());
        float base = line.model.startsWith("ice_") ? .93f : 1;
        if (tell) return windup(line, model, m.origin(), fwd, u, base);
        // Shrinks away over the last fifth, instead of vanishing.
        double out = Math.clamp((1 - u) * 5, 0, 1);
        alpha = (float) (base * Math.min(1, out + .25));
        double k = line.scale * (.4 + .6 * out);
        double floor = owner != null ? owner.getY() - camera.y : m.origin().y - 1.62;
        Vec3 flat = new Vec3(fwd.x, 0, fwd.z);
        flat = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 side = flat.cross(UP);
        Vec3 end = m.origin().add(m.forward().scale(len));
        // The middle of the area: the spot itself, or what a strike that starts at the eye reached.
        boolean reached = !vertical && len > 1.6;
        Vec3 spot = vertical ? m.origin() : reached ? new Vec3(end.x, Math.max(floor, end.y - 1.1), end.z) : m.origin();
        if (reached && Math.abs(spot.y - floor) < 1.2) spot = new Vec3(spot.x, floor, spot.z);
        double spread = Math.max(1.2, vertical || !reached ? t.size() : 1.6);
        // A burst round the mage leaves room for the mage: nothing comes up or down on their own head.
        Vec3 mageAt = owner == null ? null : owner.getPosition(1).subtract(camera);
        atSelf = mageAt != null && Math.hypot(spot.x - mageAt.x, spot.z - mageAt.z) < 1.2;
        if (atSelf && line.count == 1 && switch (line.motion) { case "slam", "drop", "rise" -> true; default -> false; })
            spot = spot.add(flat.scale(1.1 + .35 * line.scale));
        switch (line.motion) {
            case "fly", "spin" -> {
                double go = Math.min(1, u * 1.12);
                for (int i = 0; i < line.count; i++) {
                    double off = i - (line.count - 1) / 2.0, late = Math.abs(off) * .9;
                    double fan = Math.sin(Math.PI * Math.min(1, go * .95 + .05)) * .75 + .12;
                    Vec3 at = m.origin().add(m.forward().scale(Math.max(0, len * go - late)))
                            .add(m.right().scale(off * fan)).add(0, (i % 2 == 0 ? .18 : -.14) * fan * line.count, 0);
                    double grow = Math.min(1, .35 + age * .25);
                    begin(at, m.forward(), k * grow);
                    if (line.motion.equals("spin")) STACK.mulPose(Axis.YP.rotationDegrees((float) (age * 46 + i * 90)));
                    if (model.flags.contains("up")) STACK.mulPose(Axis.XP.rotationDegrees(90));
                    else if (line.model.startsWith("card_")) STACK.mulPose(Axis.YP.rotationDegrees((float) (age * 27 + 60 + i * 50)));
                    else if (line.model.equals("earth_boulder")) STACK.mulPose(Axis.XP.rotationDegrees((float) (-age * 24 + i * 50)));
                    put(model, i);
                    if (i < 5) Warmth.trail(m.canvas(), tint, at.x, at.y, at.z, m.forward().x, m.forward().y, m.forward().z,
                            Math.min(1.1, .55 + .3 * line.scale) * out, len * go, age, i * 5, LedgerEffects.low());
                }
            }
            case "run" -> {
                for (int i = 0; i < line.count; i++) {
                    double off = i - (line.count - 1) / 2.0;
                    double go = Math.clamp(u * 1.2 - Math.abs(off) * .08, 0, 1);
                    Vec3 at = new Vec3(m.origin().x, floor, m.origin().z).add(flat.scale(.6 + Math.max(.6, len - .6) * go - Math.abs(off) * .5))
                            .add(side.scale(off * 1.35));
                    begin(at, flat, k * Math.min(1, .4 + age * .3));
                    put(model, i);
                    Warmth.trail(m.canvas(), tint, at.x, at.y + .3, at.z, flat.x, 0, flat.z, .7 * out, len * go, age, i * 5, LedgerEffects.low());
                }
            }
            case "thrust" -> {
                double go = u < .35 ? ease(u / .35) : 1 - .25 * ease((u - .35) / .65);
                // Through the mage's own eyes it starts small and low, or the first moments are a wall of rock.
                boolean own = LedgerEffects.ownFirstPerson(owner);
                double clear = own ? Math.clamp((len - .6) * go / 5, .3, 1) : 1;
                begin(m.origin().add(m.forward().scale(Math.max(own ? 1.4 : .4, (len - .6) * go))).add(0, own ? -.55 * (1 - clear) : 0, 0), m.forward(), k * clear);
                if (model.flags.contains("up")) STACK.mulPose(Axis.XP.rotationDegrees(90));
                put(model, 0);
            }
            case "chop" -> {
                double swing = ease(Math.min(1, u / .42));
                begin(m.origin().add(flat.scale(.35)).add(0, -.25, 0), flat, k);
                STACK.mulPose(Axis.XP.rotationDegrees((float) (-55 + 160 * swing)));
                put(model, 0);
            }
            case "sweep" -> {
                boolean own = LedgerEffects.ownFirstPerson(owner);
                double swing = ease(Math.min(1, u / (own ? .8 : .5)));
                boolean whirl = t.move().shape().equals("burst");    // all the way round the mage, not just across
                Vec3 mage = owner == null ? m.origin() : owner.position().subtract(camera).add(0, own ? 1.2 : 1.05, 0);
                begin(whirl ? mage : m.origin().add(flat.scale(.25)).add(0, -.35, 0), flat, k);
                // Through the mage's own eyes the swing stays where they look, instead of starting behind them.
                double from = own ? -62 : -115;
                STACK.mulPose(Axis.YP.rotationDegrees((float) (from + (whirl ? 480 : -2 * from) * swing)));
                STACK.mulPose(Axis.XP.rotationDegrees(88));
                put(model, 0);
            }
            case "slam" -> {
                double down = u < .38 ? Math.pow(u / .38, 2.2) : 1;
                Vec3 to = new Vec3(spot.x, floor(spot, floor, vertical), spot.z);
                if (model.flags.contains("up")) {
                    double arm = 25 / 16.0 * line.scale;
                    begin(to.subtract(flat.scale(arm)).add(0, .3 * line.scale, 0), flat, k);
                    STACK.mulPose(Axis.XP.rotationDegrees((float) (-28 + 116 * down)));
                } else begin(to.add(0, .25 * line.scale + 7 * (1 - down), 0), flat, k);
                put(model, 0);
            }
            case "rise" -> {
                for (int i = 0; i < line.count; i++) {
                    Vec3 at = scatter(spot, flat, side, spread, i, line.count);
                    double born = line.count == 1 ? 0 : i * .32 / line.count;
                    double up = Math.clamp((u - born) / .2, 0, 1);
                    if (up <= 0) continue;
                    double pop = up < 1 ? 1.12 * ease(up) : 1 + .12 * Math.max(0, 1 - (u - born - .2) * 8);
                    double fit = line.count == 1 && spread > 2.4 ? line.scale * spread / 3.2 : line.scale;
                    double lift = line.model.equals("gravity_rock") ? (.9 + .3 * (i % 3)) * ease(up) + .9 * u : 0;     // these keep going up
                    begin(new Vec3(at.x, floor(at, floor, vertical) + lift, at.z), turned(flat, i * 70), fit * (.4 + .6 * out) * (line.count == 1 ? 1 : .8 + .1 * (i * 7 % 5)));
                    STACK.scale(1, (float) Math.max(.02, pop), 1);
                    put(model, i);
                }
            }
            case "drop" -> {
                // One great thing comes down for as long as the spell waits before it hits, over the ring where it will land.
                int delay = line.count == 1 ? t.move().behavior().integer("delay_ticks", 0) : 0;
                double wait = delay > 0 ? Math.clamp((double) delay / t.duration(), .1, .7) : .3;
                if (line.model.equals("star_meteor") && line.count == 1)
                    Impacts.ring(spot.x, floor(spot, floor, vertical) + .06, spot.z, spread * (.4 + .6 * Math.min(1, u / wait)), .16, 0xFFD452, (float) (.75 * out), m.canvas().glow());
                for (int i = 0; i < line.count; i++) {
                    Vec3 at = scatter(spot, flat, side, spread, i, line.count);
                    double born = line.count == 1 ? 0 : i * .45 / line.count, fall = Math.clamp((u - born) / wait, 0, 1);
                    if (u < born) continue;
                    double high = 9 * (1 - fall * fall), rest = model.flags.contains("feet") ? 0 : .35 * line.scale;
                    begin(new Vec3(at.x, floor(at, floor, vertical) + high + rest, at.z), turned(flat, model.flags.contains("feet") ? 0 : i * 67), k);
                    if (fall < 1 && !model.flags.contains("feet")) STACK.mulPose(Axis.XP.rotationDegrees((float) (age * 17 + i * 40)));
                    put(model, i);
                }
            }
            case "stand" -> {
                double up = ease(Math.min(1, age / 4));
                double wide = line.scale * Math.max(.7, t.size() / 1.6);
                Vec3 foot = m.origin().add(0, -com.arcaneguilds.magic.IceGuard.HEIGHT, 0);
                foot = new Vec3(foot.x, Math.min(foot.y, floor + .02), foot.z);
                for (int i = 0; i < line.count; i++) {
                    double off = i - (line.count - 1) / 2.0, gap = 2.0 * Math.max(1, t.size()) / line.count;
                    begin(foot.add(side.scale(off * gap)), flat, wide * (line.count > 1 ? .75 : 1) * (.4 + .6 * out));
                    STACK.scale(1, (float) Math.max(.02, up), 1);
                    put(model, i);
                }
            }
            case "around" -> {
                boolean ring = line.count == 1, wall = model.flags.contains("feet");
                double r = ring ? 0 : Math.max(1.8, spread * .8), in = ease(Math.min(1, age / 5));
                Vec3 mid = vertical || !reached ? m.origin() : spot;
                for (int i = 0; i < line.count; i++) {
                    double a = Math.PI * 2 * i / line.count + (wall ? 0 : age * .05);
                    Vec3 dir = new Vec3(Math.sin(a), 0, Math.cos(a));
                    double lift = wall ? 0 : 1.1 + (line.model.equals("thunder_lacrima") ? 2.2 : 0) + .12 * Math.sin(age * .2 + i);
                    begin(mid.add(dir.scale(r * in)).add(0, lift, 0), dir, k * (ring ? Math.max(1, spread / 2.6) * in : 1));
                    if (wall) STACK.scale(1, (float) Math.max(.02, in), 1);
                    if (ring) STACK.mulPose(Axis.YP.rotationDegrees((float) (age * 9)));
                    put(model, i);
                }
            }
            case "form" -> {
                // Bickslow's dolls: they fly out, take up the formation the spell is named after, and fire all at once.
                double go = ease(Math.min(1, u / .3)), far = Math.min(2.4, Math.max(1.1, len * .35)), fire = Math.clamp((u - .34) / .12, 0, 1);
                Vec3 mid = m.origin().add(m.forward().scale(far * go)).add(0, .25 * go, 0), aim = vertical ? spot : end;
                double wide = 1.05 + .06 * line.count;
                for (int i = 0; i < line.count; i++) {
                    double[] p = formation(line.shot, i, line.count, age);
                    Vec3 at = mid.add(side.scale(p[0] * wide * go)).add(0, p[1] * wide * go, 0);
                    begin(at, m.forward(), k * (.5 + .5 * go));
                    put(model, i);
                    if (fire > 0 && out > .3) {
                        Vec3 to = at.add(aim.subtract(at).scale(fire)), from = at.add(m.forward().scale(.3));
                        double thick = .13 * line.scale * out * (1 + .25 * Math.sin(age * 2.2 + i));
                        var glow = m.canvas().glow();
                        com.arcaneguilds.magic.client.fx.Trails.beam(from.x, from.y, from.z, to.x, to.y, to.z, thick * 2.4, 0x6635E08A, glow);
                        com.arcaneguilds.magic.client.fx.Trails.beam(from.x, from.y, from.z, to.x, to.y, to.z, thick, 0xFFD8FFE8, glow);
                    }
                }
            }
            case "enclose" -> {
                double shut = ease(Math.min(1, age / 4));
                Vec3 at = vertical ? m.origin() : end;
                begin(new Vec3(at.x, floor(at.add(0, -1.1, 0), floor, vertical), at.z), flat, k);
                STACK.scale((float) (1.7 - .7 * shut), (float) Math.max(.05, shut), (float) (1.7 - .7 * shut));
                put(model, 0);
            }
            case "reach" -> {
                double go = u < .3 ? ease(u / .3) : 1 - .85 * ease((u - .55) / .4);
                double far = Math.max(1.2, len * go);
                for (int i = 0; i < line.count; i++) {
                    double off = i - (line.count - 1) / 2.0 + (line.count == 1 ? .25 : 0);
                    // The fist swells as it goes; the arm behind it is only as long as it must be.
                    double thick = line.scale * (.45 + .55 * go);
                    // In first person a giant arm would fill the screen: it comes in from below, further out.
                    boolean own = LedgerEffects.ownFirstPerson(owner);
                    double aside = off * (line.count == 1 ? own ? 1 + line.scale * .7 : 1 : line.scale * (own ? .5 : .32));
                    begin(m.origin().add(side.scale(aside)).add(0, own ? -.25 - .16 * line.scale : -.2, 0), m.forward(), 1);
                    STACK.scale((float) thick, (float) thick, (float) (far * 16 / 12));
                    put(model, i);
                }
            }
            case "face" -> {
                double in = ease(Math.min(1, age / 4));
                Vec3 at = vertical ? m.origin().add(0, 1.4, 0) : new Vec3(end.x, Math.max(floor + .85 * line.scale, end.y), end.z);
                begin(at.subtract(flat.scale(-.5)), flat, k * (.5 + .5 * in));
                put(model, 0);
            }
            case "shoot" -> {
                double kick = Math.max(0, 1 - age / 5);
                Vec3 hold = m.origin().add(side.scale(.28)).add(0, -.12, 0).add(flat.scale(.55 - .35 * kick));
                begin(hold, m.forward(), k);
                if (line.model.equals("ice_cannon")) STACK.mulPose(Axis.XP.rotationDegrees((float) (-14 * kick)));
                var arrow = model.bones.get("arrow");
                model.reset();
                if (arrow != null) arrow.visible = false;
                SpiritFx.draw(model, STACK, light(), 0xFFFFFF, alpha, true);
                var shot = VoxelModel.get("conjure", line.shot);
                if (shot != null) {
                    begin(m.origin().add(m.forward().scale(.8 + (len - .8) * Math.min(1, u * 1.15))), m.forward(), k * 1.25);
                    if (shot.flags.contains("up")) STACK.mulPose(Axis.XP.rotationDegrees(90));
                    put(shot, 0);
                }
            }
            default -> { return false; }
        }
        return true;
    }

    /** The ground under an area: its own height when the spell gave one, the mage's floor otherwise. */
    private static double floor(Vec3 at, double floor, boolean given) {
        return given || Math.abs(at.y - floor) > 1.3 ? at.y : floor;
    }

    private static Vec3 scatter(Vec3 spot, Vec3 flat, Vec3 side, double r, int i, int n) {
        if (n == 1 || i == 0 && !atSelf) return spot;
        double a = i * 2.39996, q = r * Math.sqrt((double) i / n) * .95;
        if (atSelf) q = 1.6 + Math.max(.3, r * .95 - 1.6) * Math.sqrt((i + .5) / n);
        return spot.add(flat.scale(Math.cos(a) * q)).add(side.scale(Math.sin(a) * q));
    }

    private static Vec3 turned(Vec3 v, double degrees) {
        return v.yRot((float) Math.toRadians(degrees));
    }

    /** Where doll {@code i} of {@code n} stands in a formation: sideways and up, about -1 to 1. */
    static double[] formation(String shape, int i, int n, double age) {
        double t = n == 1 ? 0 : 2.0 * i / (n - 1) - 1, a = Math.PI * 2 * i / n;
        return switch (shape) {
            case "line" -> new double[]{t * 1.5, 0};
            case "vee" -> new double[]{t * 1.2, 1.5 * Math.abs(t) - .6};
            case "cross" -> n % 2 == 1 && i == n - 1 ? new double[]{0, 0} : new double[]{Math.sin(a = Math.PI / 4 + Math.PI / 2 * i) * 1.2, Math.cos(a)};
            case "star" -> new double[]{Math.sin(a * 2 + age * .03) * 1.15, Math.cos(a * 2 + age * .03) * 1.15};
            default -> new double[]{Math.sin(a + age * .12), Math.cos(a + age * .12)};
        };
    }

    private static double ease(double x) {
        x = Math.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** The thing takes shape in the mage's hands. Things that come out of the ground or sky keep the usual wind-up. */
    private static boolean windup(Line line, VoxelModel model, Vec3 hand, Vec3 fwd, double u, float base) {
        if (switch (line.motion) { case "rise", "drop", "stand", "around", "enclose", "slam", "face", "reach" -> true; default -> false; }) return false;
        double size = Math.min(1, line.scale) * (model.flags.contains("up") ? .45 : .4) * (.25 + .75 * ease(u));
        if (line.motion.equals("shoot")) size *= 2;
        alpha = (float) (base * (.35 + .6 * u));
        begin(hand.add(fwd.scale(.2)), fwd, size);
        if (model.flags.contains("up")) STACK.mulPose(Axis.ZP.rotationDegrees((float) (24 * Math.sin(age * .5))));
        else if (!line.motion.equals("shoot")) STACK.mulPose(Axis.YP.rotationDegrees((float) (age * 18)));
        if (model.flags.contains("feet")) STACK.translate(0, -.6, 0);
        put(model, 0);
        return true;
    }

    /** Stands the stack at a point, facing {@code fwd}, in the model's own space (16 units to a block, y down, front -z). */
    private static void begin(Vec3 at, Vec3 fwd, double scale) {
        while (!STACK.clear()) STACK.popPose();
        mesh.canvas().copyPose(STACK);
        STACK.last().pose().invert(VIEW);
        stands = at;
        size = scale;
        STACK.pushPose();
        STACK.translate(at.x, at.y, at.z);
        double flat = Math.hypot(fwd.x, fwd.z);
        STACK.mulPose(Axis.YP.rotation((float) (Math.atan2(fwd.x, fwd.z) + Math.PI)));
        STACK.mulPose(Axis.XP.rotation((float) Math.atan2(fwd.y, flat)));
        float s = (float) scale;
        STACK.scale(-s, -s, s);
    }

    /** Poses and draws the model at the stack: creatures and buildings by their feet, everything else by its middle or grip. */
    private static void put(VoxelModel model, int i) {
        if (ownLimb != null) {
            STACK.pushPose();
            if (OwnLimb.stands(ownLimb)) STACK.translate(0, -24 / 16.0, 0);
            OwnLimb.draw(STACK, ownLimb, caster, mesh.canvas().light(), alpha, age);
            STACK.popPose();
            return;
        }
        STACK.pushPose();
        STACK.scale(model.scale, model.scale, model.scale);
        if (model.flags.contains("feet")) STACK.translate(0, -24 / 16.0, 0);
        move(model, age + i * 3.7);
        // Bones named kind0, kind1, ... are different things of one sort (five dolls, a deck): each copy shows one.
        int kinds = 0;
        while (model.bones.containsKey("kind" + kinds)) kinds++;
        for (int j = 0; j < kinds; j++) model.bones.get("kind" + j).visible = j == Math.floorMod(i, kinds);
        // Conjured things give off light of their own, so they never go grey in the shade or at night.
        SpiritFx.draw(model, STACK, light(), 0xFFFFFF, alpha, true);
        double reach = Math.clamp(size * model.scale * .62, .15, 2.6);
        if (Warmth.inked() && !LedgerEffects.low() && alpha > .55f)
            model.ink(STACK, VIEW, mesh.canvas(), (float) (Math.clamp(reach * .05, .012, .04) * Math.max(1, stands.length() / 6)));
        Warmth.thing(mesh.canvas(), tint, stands.x, stands.y + (model.flags.contains("feet") ? reach : 0), stands.z, reach, alpha, !model.flags.contains("up"));
        STACK.popPose();
    }

    private static int light() {
        return net.minecraft.client.renderer.LightTexture.pack(15, net.minecraft.client.renderer.LightTexture.sky(mesh.canvas().light()));
    }

    /** Wings beat, legs gallop, tails stream. */
    private static void move(VoxelModel m, double t) {
        m.reset();
        double beat = .75 * Math.sin(t * .85);
        m.turn("wing_r", 0, 0, beat);
        m.turn("wing_l", 0, 0, -beat);
        for (int i = 0; i < 4; i++) m.turn("leg" + i, .95 * Math.sin(t * 1.15 + (i < 2 ? 0 : 2.4) + (i % 2) * .35), 0, 0);
        if (m.bones.containsKey("leg0") && m.bones.containsKey("body") && !m.bones.containsKey("wing_r")) {
            m.turn("body", .1 * Math.sin(t * 1.15), 0, 0);
            m.move("body", 0, -1.2 * Math.abs(Math.sin(t * .6)), 0);
        }
        m.turn("right_leg", .8 * Math.sin(t * .8), 0, 0);
        m.turn("left_leg", -.8 * Math.sin(t * .8), 0, 0);
        for (int i = 0; i < 6; i++) {
            m.turn("tail" + i, .1 * Math.sin(t * .5 - i * .7), .1 * Math.sin(t * .4 - i * .8), 0);
            m.turn("tl" + i, .12 * Math.sin(t * .6 - i * .7), .1 * Math.sin(t * .4 - i), 0);
        }
        m.turn("turn_minute", 0, 0, -t * .5);
        m.turn("turn_hour", 0, 0, -t * .09);
        m.turn("wheel_r", 0, 0, t * .6);
        m.turn("wheel_l", 0, 0, t * .6);
        CastWorn.stir(m, t);
        m.turn("jaw", .25 + .2 * Math.sin(t * .4), 0, 0);
    }
}
