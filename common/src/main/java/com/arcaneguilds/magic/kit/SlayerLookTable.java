package com.arcaneguilds.magic.kit;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Phase 4 Part 7: the own look of every Slayer spell that used to borrow one, and nothing else (no numbers, no
 * behaviour). One line per spell: move, motion, count, size, angle in degrees (a serpent's sway), variant and, for
 * dual modes and special colours, a style other than the school's. Drawn by {@code client/fx/SpellMotions}.
 * Looks that were already a spell's own (the Roars, Iron Fist, Wing Attack, Holy Nova...) and the shared dodge
 * steps are not listed.
 */
public final class SlayerLookTable {
    private SlayerLookTable() {}

    public record Look(String id, String school, String kind, int count, double scale, double angle, int variant,
                       String style) {}

    // Lines starting with @ name the school and its own style.
    private static final String TABLE = """
            @fire_dragon_slayer fire
            crimson_lotus_exploding_flame_blade              sword      2  1.1   70 0 crimson
            fire_dragons_claw                                upper      1  1.0    0 0
            fire_dragons_flame_elbow                         comet      1  0.9    0 0
            fire_dragons_freestyle                           fist       4  0.7    0 0
            fire_dragons_grip_strike                         grip       1  1.0    0 0
            hidden_fire_form_crimson_lotus_phoenix_blade     phoenix    7  1.3    0 0 crimson
            item_fire_dragon_slayer_burning_backfist         fist       1  0.9   40 1
            item_fire_dragon_slayer_dragonfire_cross         cross      2  1.2   45 0
            item_fire_dragon_slayer_firewyrm_pounce          serpent    9  1.0  0.5 0
            item_fire_dragon_slayer_flamewing_rush           wings      6  1.0   70 0
            item_fire_dragon_slayer_flare_fang               jaws       5  1.0    0 0
            item_fire_dragon_slayer_furnace_kicker           upper      2  1.1    0 1
            item_fire_dragon_slayer_kiln_claw                rake       3  1.0   35 0
            item_fire_dragon_slayer_ruby_scale_burst         fan        9  0.8   50 1 crimson
            item_fire_dragon_slayer_scarlet_afterburn        ghosts     3  1.0    0 0 crimson
            item_fire_dragon_slayer_scarlet_furnace_slash    wave       2  1.2   20 0 crimson
            item_fire_dragon_slayer_scorchwheel              wheel      6  1.0    0 0
            item_fire_dragon_slayer_soot_fang                spear      1  0.9    0 1
            lightning_flame_dragons_crimson_bolt_dive        pillar     1  1.4    0 1 fire_lightning
            lightning_flame_dragons_thunder_fist             fist       1  1.2    0 2 fire_lightning
            pool_b_crimson_lotus_caldera_burst               ball       6  1.3    0 2 crimson
            pool_b_fire_dragons_backfist                     tail       7  0.9   80 1
            pool_b_fire_dragons_blazing_dive                 dive       1  1.1    0 0
            pool_b_fire_dragons_ember_jaws                   jaws       7  1.4    0 1
            pool_b_fire_dragons_furnace_tail                 tail      10  1.2  100 0
            pool_b_fire_dragons_kiln_breath                  breath    14  0.8   14 0
            pool_b_fire_dragons_scorch_step                  spikes     6  0.8    0 1
            @fire_god_slayer god_fire
            fire_gods_ash_rain                               rain      12  1.0    0 0
            fire_gods_black_claw                             rake       4  1.1  -35 0
            fire_gods_black_spiral                           helix      3  1.0    0 0
            fire_gods_burning_fang                           jaws       5  1.1    0 0
            fire_gods_cinder_dive                            dive       1  1.1    0 1
            fire_gods_ember_wall                             wall       7  1.1    0 0
            fire_gods_funeral_pyre                           breath    16  1.1   24 2
            fire_gods_pyre_guard                             orbit      5  0.9    0 0
            item_fire_god_slayer_black_flame_offering        bloom      7  1.1    0 0
            item_fire_god_slayer_black_incense_veil          mantle     5  1.0    0 0
            item_fire_god_slayer_charred_needle              spear      1  1.1    0 0
            item_fire_god_slayer_crown_of_soot               shards     8  1.0    0 1
            item_fire_god_slayer_dying_censer                flail      7  1.0   60 0
            item_fire_god_slayer_incense_pyre                ball       4  0.8    0 1
            item_fire_god_slayer_obsidian_pyre               spikes     7  1.1    0 0
            item_fire_god_slayer_onyx_fang                   fan        3  1.3   18 0
            item_fire_god_slayer_sable_spark                 needles    6  0.8    8 0
            item_fire_god_slayer_shrine_pyre                 gate       2  1.1    0 0
            item_fire_god_slayer_sootfall_ring               ring       2  1.0    0 0
            item_fire_god_slayer_toll_of_ash                 slam       1  1.1    0 2
            pool_b_fire_gods_ash_cloak                       mantle     7  1.2    0 1
            pool_b_fire_gods_black_brand                     seal       4  0.9    0 0
            pool_b_fire_gods_cauterizing_ring                whirl      4  1.0    0 0
            pool_b_fire_gods_coalstorm                       tornado   14  1.0    0 0
            pool_b_fire_gods_obsidian_wake                   wave       3  1.0   90 0
            pool_b_fire_gods_pitchflame_cage                 cage       7  1.0    0 0
            pool_b_fire_gods_soot_spear                      spear      3  0.9   10 0
            pool_b_fire_gods_sunless_furnace                 eclipse   10  1.1    0 0
            @ice_devil_slayer ice
            glittering_ice                                   nova      12  0.9    0 0
            ice_devils_black_ice_lance                       spear      1  1.3    0 0 black_ice
            ice_devils_cold_grip                             grip       1  1.0    0 0
            ice_devils_frost_fang                            jaws       5  1.0    0 0
            ice_devils_frozen_field                          spikes     9  1.0    0 0
            ice_devils_rime_rain                             rain      12  1.0    0 1
            ice_devils_zeroth_destruction_bow                volley     9  1.0   60 0
            ice_devils_zeroth_spear                          spear      1  1.6    0 2
            ice_devils_zeroth_wall                           wall       6  1.2    0 1
            item_ice_devil_slayer_absolute_rime              shards     9  1.1    0 0
            item_ice_devil_slayer_banishment_frost           seal       6  1.0    0 0
            item_ice_devil_slayer_exorcists_slice            cross      2  1.0   45 0
            item_ice_devil_slayer_frostbound_exorcism        cage       6  1.0    0 0
            item_ice_devil_slayer_frozen_edge_guard          orbit      5  1.0    0 3
            item_ice_devil_slayer_frozen_rune_lance          drill      3  1.0    0 0
            item_ice_devil_slayer_glacial_seal               bloom      8  1.0    0 0
            item_ice_devil_slayer_hoarfrost_cut              wave       1  1.4    0 0
            item_ice_devil_slayer_pale_devils_fang           fan        2  1.4   12 0
            item_ice_devil_slayer_pale_edge_sweep            whirl      2  1.3    0 0
            item_ice_devil_slayer_rime_incision              rake       2  1.0   60 0
            item_ice_devil_slayer_tablet_of_rime             slam       1  1.0    0 1
            pool_b_ice_devils_black_glacier                  spikes     5  1.6    0 1 black_ice
            pool_b_ice_devils_dark_hail                      needles    9  1.0   12 1 black_ice
            pool_b_ice_devils_frost_seal                     coil      12  1.0    0 0
            pool_b_ice_devils_hollow_guard                   shell      8  1.0    0 0
            pool_b_ice_devils_rime_crescent                  wave       3  0.9   25 0
            pool_b_ice_devils_zeroth_chain                   chain      9  1.0    0 0
            pool_b_ice_devils_zeroth_hook                    chain      7  1.0    0 1
            pool_b_ice_devils_zeroth_whiteout                tornado   14  1.0    0 1
            @iron_dragon_slayer iron
            iron_dragons_chain                               coil      12  1.1    0 2
            iron_dragons_drill                               drill      4  1.2    0 0
            iron_dragons_hard_fist                           fist       1  1.2    0 0
            iron_dragons_lance                               spear      1  1.2    0 0
            iron_dragons_lance_demon_logs                    needles   10  1.5   14 1
            iron_dragons_scrap_rain                          rain      12  1.0    0 5
            iron_dragons_spike_wall                          wall       6  1.1    0 2
            iron_dragons_sword                               sword      1  1.2   65 0
            iron_shadow_dragons_club                         tail       6  1.3   40 2 iron_shadow
            iron_shadow_dragons_shade_lance                  spear      3  1.0    9 0 iron_shadow
            iron_shadow_dragons_sinking_blade                sinking    1  1.2    0 0 iron_shadow
            item_iron_dragon_slayer_barbed_iron_club         slam       1  1.0    0 3
            item_iron_dragon_slayer_chain_lash               flail      8  1.0   75 1
            item_iron_dragon_slayer_forged_harpoon           chain      8  1.0    0 2
            item_iron_dragon_slayer_ironjaw_hammer           slam       1  1.2    0 1
            item_iron_dragon_slayer_ironjaw_strike           jaws       5  1.1    0 0
            item_iron_dragon_slayer_rivet_guard              orbit      8  0.7    0 0
            item_iron_dragon_slayer_rivet_shot               ball       4  0.6    0 1
            item_iron_dragon_slayer_steel_scale_blade        rake       3  1.1   20 0
            item_iron_dragon_slayer_steel_scale_rampart      gate       3  1.2    0 1
            item_iron_dragon_slayer_tempered_fangs           fan        4  1.1   24 0
            item_iron_dragon_slayer_tempered_needle_volley   cage      10  0.9    0 1
            item_iron_dragon_slayer_token_spike              spikes     5  1.0    0 0
            karma_demon_iron_god_sword                       sword      1  2.0   80 1
            pool_b_iron_dragons_anvil_drop                   drop       1  1.2    0 0
            pool_b_iron_dragons_caltrop_ring                 fan       11  0.6   50 2
            pool_b_iron_dragons_chain_vise                   coil      14  1.1    0 1
            pool_b_iron_dragons_foot_blade                   upper      1  1.2    0 2
            pool_b_iron_dragons_foundry_rush                 comet      2  1.0    0 1
            pool_b_iron_dragons_hammer_heel                  slam       1  1.0    0 0
            pool_b_iron_dragons_ironclad_guard               shell      9  1.0    0 1
            pool_b_iron_dragons_rivet_volley                 breath    14  0.9   22 1
            @lightning_dragon_slayer lightning
            item_lightning_dragon_slayer_channelled_fang     spear      1  1.0    0 2
            item_lightning_dragon_slayer_conductors_pounce   dive       1  1.0    0 0
            item_lightning_dragon_slayer_copper_fang         fan        2  1.2   14 0
            item_lightning_dragon_slayer_current_bite        jaws       5  0.9    0 0
            item_lightning_dragon_slayer_dragon_channel      serpent   10  1.0  0.7 1
            item_lightning_dragon_slayer_fulgurite_spark     spikes     5  1.0    0 0
            item_lightning_dragon_slayer_hornstrike          fork       3  1.1    0 0
            item_lightning_dragon_slayer_red_current_fang    rake       3  0.9  -30 0 fire_lightning
            item_lightning_dragon_slayer_rolling_static      wheel      5  0.9    0 1
            item_lightning_dragon_slayer_serpentine_bolt     bolt       1  1.4    0 1
            item_lightning_dragon_slayer_surgeclaw_reversal  whirl      3  1.0    0 0
            item_lightning_dragon_slayer_thundercoil_roar    breath    14  1.0   24 2
            lightning_dragons_heavenward_halberd             orbit      4  1.2    0 3
            lightning_dragons_iron_hammer                    slam       1  1.2    0 1
            lightning_dragons_jaw                            jaws       7  1.4    0 1
            lightning_dragons_static_guard                   tesla      6  1.0    0 0
            lightning_dragons_storm_field                    spokes     7  1.0    0 0
            lightning_dragons_thunder_claw                   rake       4  1.2   35 0
            megaton_red_lightning                            ball       6  1.4    0 2 fire_lightning
            pool_b_lightning_dragons_arc_step                ghosts     3  1.0    0 0
            pool_b_lightning_dragons_chain_fang              chain      9  0.9    0 0
            pool_b_lightning_dragons_circuit_break           shards     8  1.0    0 0
            pool_b_lightning_dragons_coil_rush               helix      2  1.0    0 1
            pool_b_lightning_dragons_flash_gauntlet          fist       3  0.8    0 0
            pool_b_lightning_dragons_spark_talon             upper      2  1.0    0 0
            pool_b_lightning_dragons_tempest_ascent          tornado   12  1.0    0 0
            pool_b_lightning_dragons_thunderwing             wings      6  1.0   75 0
            raging_bolt                                      bolt       3  1.6    0 0
            roaring_thunder                                  bolt       5  1.1    8 0
            @lightning_god_slayer god_lightning
            black_lightning_cannon_120mm                     cannon     3  1.0    0 0
            black_lightning_ball                             ball       5  1.0    0 0
            item_lightning_god_slayer_black_circuit_break    shards     9  1.0    0 0
            item_lightning_god_slayer_black_copper_spark     needles    5  0.9    6 0
            item_lightning_god_slayer_black_current_guard    tesla      5  1.0    0 0
            item_lightning_god_slayer_black_static_barrage   fist       5  0.7    0 0
            item_lightning_god_slayer_grounded_oath          slam       1  1.0    0 2
            item_lightning_god_slayer_insulator_break        drill      3  0.9    0 0
            item_lightning_god_slayer_ionised_shrine         gate       2  1.1    0 0
            item_lightning_god_slayer_obsidian_conduit       spikes     7  1.0    0 0
            item_lightning_god_slayer_obsidian_thunderhead   cloudshot  5  1.0    0 0
            item_lightning_god_slayer_shrine_arc             bolt       2  1.4   12 0
            item_lightning_god_slayer_temple_thunderbolt     spear      1  1.2    0 2
            item_lightning_god_slayer_thunder_shrine_salvo   fan        7  0.9   40 0
            lightning_gods_black_dive                        dive       1  1.1    0 1
            lightning_gods_black_spear                       spear      1  1.5    0 0
            lightning_gods_charged_particle_cannon           cannon     5  1.5    0 1
            lightning_gods_dark_arc                          wave       1  1.4  -20 0
            lightning_gods_judgment                          breath    14  1.1   24 1
            lightning_gods_static_ward                       shell      8  1.0    0 0
            lightning_gods_storm_cage                        cage       8  1.0    0 2
            lightning_gods_thunder_rain                      rain       8  1.0    0 4
            pool_b_lightning_gods_black_prong                fork       3  1.2    0 0
            pool_b_lightning_gods_black_sheet_lightning      bolt       6  1.0   14 1
            pool_b_lightning_gods_eclipse_circuit            whirl      4  1.3    0 0
            pool_b_lightning_gods_grounding_coil             coil      12  1.0    0 0
            pool_b_lightning_gods_midnight_capacitor         comet      3  1.0    0 1
            pool_b_lightning_gods_obsidian_bolt              bolt       1  2.0    0 0
            pool_b_lightning_gods_thunder_vault              breath    12  1.2   24 3
            pool_b_lightning_gods_thunderwheel               wheel      8  1.2    0 1
            @poison_dragon_slayer poison
            item_poison_dragon_slayer_coiled_venom           coil      12  0.9    0 0
            item_poison_dragon_slayer_corrosive_coil         helix      2  0.9    0 0
            item_poison_dragon_slayer_flask_spill            flask      6  1.0    0 0
            item_poison_dragon_slayer_fume_curtain           gate       4  1.0    0 2
            item_poison_dragon_slayer_lacrima_venom_fang     spear      1  0.9    0 0
            item_poison_dragon_slayer_serpent_cloudburst     cloud     12  1.0    0 1
            item_poison_dragon_slayer_sheathed_fang          sword      1  0.9   55 0
            item_poison_dragon_slayer_spitting_claw          ball       5  0.7    0 2
            item_poison_dragon_slayer_toxin_rake             rake       4  0.9   30 0
            item_poison_dragon_slayer_toxin_resonance        pulse      4  1.0    0 0
            item_poison_dragon_slayer_venom_coil             serpent    8  0.8  0.4 0
            item_poison_dragon_slayer_venom_prick            needles    4  0.8    5 0
            poison_dragons_fang_thrust                       fan        2  1.3    8 0
            poison_dragons_jaw                               jaws       7  1.3    0 1
            poison_dragons_rot_burst                         ring       3  1.0    0 0
            poison_dragons_spiral_jaw                        drill      3  1.1    0 1
            poison_dragons_toxic_wall                        wall       7  1.0    0 0
            poison_dragons_twin_fang                         jaws       1  1.6    0 0
            poison_dragons_twin_wings                        wingburst  7  1.0    0 0
            poison_dragons_venom_rain                        rain      12  1.0    0 3
            pool_b_poison_dragons_corrosive_bite             jaws       4  1.0    0 2
            pool_b_poison_dragons_fang_scatter               fan        8  0.7   45 0
            pool_b_poison_dragons_miasma_mantle              mantle     6  1.1    0 1
            pool_b_poison_dragons_noxious_coil               serpent   11  1.0  0.8 1
            pool_b_poison_dragons_numbing_scratch            rake       2  0.8  -45 0
            pool_b_poison_dragons_venom_barb                 tail       9  1.1   60 3
            pool_b_poison_dragons_venom_eclipse              eclipse   10  1.0    0 0
            pool_b_poison_dragons_viper_wheel                wheel      6  1.1    0 2
            @shadow_dragon_slayer dark
            item_shadow_dragon_slayer_blackwing_slice        wings      5  1.1   60 1
            item_shadow_dragon_slayer_clasp_ambush           sinking    2  1.0    0 1
            item_shadow_dragon_slayer_dusk_bind              coil      12  1.0    0 0
            item_shadow_dragon_slayer_eclipse_step           ghosts     4  1.0    0 1
            item_shadow_dragon_slayer_fade_step              ghosts     2  1.0    0 0
            item_shadow_dragon_slayer_lacrima_eclipse_fang   spear      1  1.0    0 1
            item_shadow_dragon_slayer_lightless_roar         breath    14  1.0   24 2
            item_shadow_dragon_slayer_midnight_wings         wings      7  1.2   80 0
            item_shadow_dragon_slayer_shadowcoil_rush        helix      3  0.9    0 0
            item_shadow_dragon_slayer_sootglass_slash        wave       1  1.2   30 0
            item_shadow_dragon_slayer_umbral_tail_sweep      whirl      3  1.1    0 1
            item_shadow_dragon_slayer_umbral_wing_rush       comet      2  1.0    0 2
            pool_b_shadow_dragons_blackout_mantle            mantle     7  1.1    0 0
            pool_b_shadow_dragons_double_silhouette          ghosts     2  1.2    0 2
            pool_b_shadow_dragons_dusk_talon                 rake       3  0.9   50 0
            pool_b_shadow_dragons_ink_snare                  cage       8  1.0    0 3
            pool_b_shadow_dragons_nightfold                  serpent   11  1.1  0.6 1
            pool_b_shadow_dragons_sable_hook                 chain      7  1.0    0 1
            pool_b_shadow_dragons_starless_maw               maw        9  1.1    0 0
            pool_b_shadow_dragons_veiled_strike              fist       1  1.0    0 1
            shadow_dragons_dark_claw                         rake       4  1.2  -40 0
            shadow_dragons_eclipse                           eclipse   12  1.2    0 1
            shadow_dragons_fang                              fan        3  1.1   12 0
            shadow_dragons_grasp                             grip       1  1.2    0 1
            shadow_dragons_hollow_roar                       breath    12  1.2   24 4
            shadow_dragons_night_rain                        rain      12  1.0    0 2
            shadow_dragons_shade_wall                        shield     7  1.0    0 0
            shadow_dragons_umbra_dive                        dive       1  1.1    0 1
            shadow_step                                      ghosts     3  1.0    0 3
            white_shadow_dragons_dusk_fang                   cross      2  1.1   45 1 white_dark
            white_shadow_dragons_eclipse_burst               nova      14  1.1    0 1 white_dark
            white_shadow_dragons_rough_silk                  breath    14  1.1   24 0 white_dark
            @sky_dragon_slayer wind
            armor                                            shell      7  0.9    0 0
            arms                                             orbit      4  1.0    0 0
            item_sky_dragon_slayer_azure_wing_sweep          wingburst  7  1.1    0 1
            item_sky_dragon_slayer_chime_mending             heal       6  0.8    0 1
            item_sky_dragon_slayer_clearwind_breath          breath    12  0.7   14 2
            item_sky_dragon_slayer_dragons_uplift            upper      2  1.1    0 0
            item_sky_dragon_slayer_feather_lift              needles    7  1.0   12 2
            item_sky_dragon_slayer_flute_wake                wave       3  0.9    0 1
            item_sky_dragon_slayer_kiteguard                 kite       4  1.0    0 0
            item_sky_dragon_slayer_restoring_draft           tornado   12  0.9    0 2
            item_sky_dragon_slayer_restoring_note            ring       3  1.0    0 1
            item_sky_dragon_slayer_sky_scale_blessing        orbit      7  0.8    0 0
            item_sky_dragon_slayer_skywake_burst             comet      3  1.1    0 1
            item_sky_dragon_slayer_tailwind_pulse            pulse      4  1.0    0 0
            leading_sky_arrow                                spear      1  1.1    0 3
            milky_way                                        galaxy    16  1.1    0 0
            pool_b_deus_corona                               crown      8  1.0    0 0
            pool_b_deus_eques                                orbit      5  1.1    0 3
            pool_b_sky_dragons_crosswind_step                cross      2  1.0   30 0
            pool_b_sky_dragons_healing_skyway                heal       8  1.1    0 0
            pool_b_sky_dragons_shelter_current               shield     6  1.0    0 0
            pool_b_sky_dragons_slipstream_relay              helix      2  1.0    0 0
            pool_b_sky_dragons_spiral_talon                  whirl      4  1.0    0 0
            pool_b_sky_dragons_updraft_kick                  upper      1  1.2    0 1
            shattering_light_sky_drill                       drill      5  1.7    0 2
            sky_dragons_wave_wind                            ring       2  1.2    0 2
            @sky_god_slayer god_wind
            god_slayer_heal                                  heal       6  1.0    0 0
            heavenly_gods_boreas                             cannon     4  1.1    0 2
            heavenly_gods_dance                              tornado   16  1.2    0 0
            item_sky_god_slayer_black_chime_heal             heal       5  0.8    0 1
            item_sky_god_slayer_black_feather_dart           needles    5  1.0    6 2
            item_sky_god_slayer_black_gale_benediction       wingburst  7  1.0    0 0
            item_sky_god_slayer_black_wind_renewal           heal       8  1.1    0 2
            item_sky_god_slayer_inkwind_slash                wave       2  1.1   35 0
            item_sky_god_slayer_midnight_updraft             tornado   12  0.9    0 0
            item_sky_god_slayer_onyx_skyburst                nova      12  1.0    0 0
            item_sky_god_slayer_sash_renewal                 sash      12  1.0    0 0
            item_sky_god_slayer_shrine_dance                 whirl      4  1.1    0 0
            item_sky_god_slayer_shrine_tempest               ball       6  1.0    0 0
            item_sky_god_slayer_shrine_updraft               gate       2  1.0    0 0
            item_sky_god_slayer_tempest_offering             bloom      8  1.1    0 0
            pool_b_sky_gods_ashen_wing                       wings      6  1.0   60 1
            pool_b_sky_gods_black_draft                      comet      2  1.0    0 1
            pool_b_sky_gods_black_rainsquall                 rain      12  1.0    0 1
            pool_b_sky_gods_downburst_palm                   palm       5  1.2    0 0
            pool_b_sky_gods_hollow_typhoon                   ring       3  1.1    0 2
            pool_b_sky_gods_night_current                    serpent   10  1.0  0.6 0
            pool_b_sky_gods_sable_updraft                    upper      2  1.1    0 0
            pool_b_sky_gods_sealed_vent                      cage       7  1.0    0 2
            sky_gods_black_gale                              helix      3  1.1    0 0
            sky_gods_dark_breeze                             whirl      3  1.2    0 1
            sky_gods_feather                                 fan        7  1.0   40 3
            sky_gods_healing_wind                            galaxy    12  1.0    0 1
            sky_gods_spiral                                  drill      3  1.0    0 2
            sky_gods_storm_crown                             crown      9  1.1    0 1
            sky_gods_tempest_wall                            wall       7  1.1    0 0
            sky_gods_wind_lance                              spear      1  1.3    0 2
            @white_dragon_slayer white
            item_white_dragon_slayer_bright_rake             rake       3  1.0   25 0
            item_white_dragon_slayer_chalk_fang              fan        2  1.1   10 0
            item_white_dragon_slayer_full_spectrum_roar      breath    14  1.1   24 2 prism
            item_white_dragon_slayer_lacrima_stigma          seal       4  1.0    0 0
            item_white_dragon_slayer_marked_talon            cross      2  1.0   35 0
            item_white_dragon_slayer_prism_fang_ray          cannon     2  0.7    0 2 prism
            item_white_dragon_slayer_radiant_nova            nova      14  1.1    0 1
            item_white_dragon_slayer_shard_halo              halo       8  1.0    0 0
            item_white_dragon_slayer_stigma_pounce           dive       1  1.0    0 0
            item_white_dragon_slayer_sunlit_talon            upper      2  1.0    0 0
            item_white_dragon_slayer_white_afterimage        ghosts     4  1.0    0 0
            item_white_dragon_slayer_white_dawn_fang         jaws       5  1.0    0 0
            pool_b_white_dragons_daybreak_pillar             pillar     1  1.3    0 2
            pool_b_white_dragons_dazzling_wing               wings      7  1.1   75 0
            pool_b_white_dragons_gleam_step                  needles    7  0.9   10 0
            pool_b_white_dragons_halo_scatter                halo       8  1.1    0 0
            pool_b_white_dragons_ivory_guard                 shell      8  1.0    0 0
            pool_b_white_dragons_radiant_claw                rake       4  1.2  -35 0
            pool_b_white_dragons_stigma_burst                seal       6  1.4    0 1
            pool_b_white_dragons_sunlit_brand                fist       1  1.1    0 0
            white_dragons_brilliance                         bloom      9  1.2    0 0
            white_dragons_dawn_dive                          dive       1  1.1    0 1
            white_dragons_halo                               comet      3  1.1    0 1
            white_dragons_holy_breath                        breath    12  0.7   14 0
            white_dragons_holy_lance                         spear      1  1.5    0 3
            white_dragons_light_rain                         rain      12  1.0    0 1
            white_dragons_radiant_wall                       wall       7  1.2    0 0
            """;

    /** Preset id (= move id) to look, in table order. */
    public static final Map<String, Look> LOOKS = parse(TABLE);

    static Map<String, Look> parse(String table) {
        var looks = new LinkedHashMap<String, Look>();
        String school = "", style = "";
        for (String line : table.strip().split("\n")) {
            String[] p = line.strip().split(" +");
            if (p[0].startsWith("@")) {
                school = "arcaneguilds:" + p[0].substring(1);
                style = p[1];
                continue;
            }
            String id = "arcaneguilds:" + p[0];
            looks.put(id, new Look(id, school, p[1], Integer.parseInt(p[2]), Double.parseDouble(p[3]),
                    Double.parseDouble(p[4]), Integer.parseInt(p[5]), p.length > 6 ? p[6] : style));
        }
        return java.util.Collections.unmodifiableMap(looks);
    }
}
