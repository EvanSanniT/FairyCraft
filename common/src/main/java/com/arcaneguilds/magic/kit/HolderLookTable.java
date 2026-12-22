package com.arcaneguilds.magic.kit;

import com.arcaneguilds.magic.kit.SlayerLookTable.Look;

import java.util.Map;

/** Phase 4 Part 7: the own looks of Celestial Spirit, Card and Guns spells that used to borrow one. Same columns as {@link SlayerLookTable}. */
public final class HolderLookTable {
    private HolderLookTable() {}

    private static final String TABLE = """
            @celestial_spirit spirit
            andromeda_nebula_ward                            sign       7  1.1    0 1
            andromeda_star_chains                            chain      9  1.0    0 0
            apus_breeze_spin                                 whirl      3  1.0    0 0 feather
            aquarius_tidal_wave                              wave       4  1.4   10 0 water
            aquarius_water_spiral                            drill      3  1.1    0 2 water
            caelum_beam                                      cannon     3  0.7    0 0 white
            caelum_blade                                     sword      1  1.1   70 0
            cancer_hair_spin                                 whirl      4  1.0    0 0 shell
            cancer_scissor_cut                               cross      2  1.3   40 0 shell
            capricorn_goat_kick                              upper      1  1.2    0 1 fur
            capricorn_guard                                  mantle     6  1.0    0 0 fur
            cassiopeia_crown_aura                            crown      9  1.1    0 0
            cassiopeia_starlight_rain                        stars     12  1.0    0 0
            celestial_guard                                  sign       6  1.2    0 0 white
            columba_gentle_ward                              shield     6  1.0    0 0 feather
            corvus_dark_wing                                 mantle     8  1.3    0 1 feather
            corvus_feather_storm                             flock      7  1.1    0 0 feather
            crux_search                                      ring       3  1.0    0 1 spark
            crux_southern_cross                              star       4  1.3    0 1
            cygnus_feather_shield                            shield     8  1.1    0 0 feather
            cygnus_swan_wing                                 wings      6  1.1   70 0 feather
            delphinus_wave_leap                              bloom      8  1.1    0 0 water
            double_lucy_kick                                 upper      2  1.1    0 1 white
            draco_scale_guard                                shell      9  1.1    0 0 scale
            draco_star_breath                                breath    14  1.1   22 0 ember
            earth_wave                                       spikes     8  1.1    0 0 stone
            fleuve_detoiles                                  chain     12  1.1    0 0 white
            fornax_hearth_spark                              ball       4  1.0    0 0 ember
            gemini_copy                                      mirage     2  1.2    0 0
            gemini_twin_strike                               fist       2  1.0    0 0
            grus_wing_slice                                  wave       2  1.2   25 0 feather
            horologium_chime                                 ring       4  1.1    0 1 brass
            horologium_shelter                               sign      12  1.3    0 2 brass
            hydra_fang_snap                                  jaws       6  1.1    0 1 scale
            hydra_venom_spray                                breath    12  0.9   20 0 poison
            lacerta_quick_dart                               serpent    8  0.8  0.5 0 scale
            lepus_swift_hop                                  flock      1  1.1    0 1 fur
            libra_balance                                    sign       4  1.0    0 3 brass
            libra_gravity_change                             orbit      9  1.2    0 0 gloom
            lion_brilliance                                  halo      12  1.3    0 0 white
            lucy_kick                                        upper      1  1.0    0 1 white
            lucy_punch                                       fist       1  1.1    0 0 white
            lyra_lullaby                                     stars      8  1.0    0 2
            lyra_song                                        sash      12  1.0    0 0
            norma_true_line                                  star       2  1.1    0 1
            ophiuchus_coil                                   coil      14  1.1    0 0 scale
            ophiuchus_snake_strike                           serpent   10  1.1  0.7 0 scale
            orion_belt_volley                                star       3  1.0   14 0 white
            orion_hunters_spear                              spear      1  1.4    0 3 white
            pegasus_gust_hoof                                bloom      9  1.2    0 0 feather
            pegasus_sky_gallop                               flock      1  1.6    0 1 feather
            perseus_hero_slash                               sword      2  1.2   75 0 white
            perseus_mirror_shield                            shield     7  1.2    0 0 brass
            phoenix_ash_mend                                 heal       8  1.0    0 0 ember
            phoenix_ember_wing                               phoenix    6  1.0    0 0 fire
            pisces_twin_fish                                 flock      2  1.3    0 0 scale
            pisces_whirlpool                                 tornado   12  1.1    0 0 water
            plue_cheer                                       sign       5  0.8    0 1 white
            plue_shiver                                      ring       3  0.9    0 0 ice
            pool_b_aqua_metria                               nova      14  1.2    0 1 ice
            pool_b_celestial_magic_astral_lifeline           galaxy    12  1.0    0 0
            pool_b_celestial_magic_gate_of_falling_starlight stars     16  1.2    0 0 white
            pool_b_celestial_magic_guiding_thread            star       6  0.9    0 1 white
            pool_b_celestial_magic_lantern_constellation     stars     10  1.0    0 1 ember
            pool_b_celestial_magic_silver_parry              halo       8  0.9    0 0 brass
            pool_b_lion_maiden                               paw        3  1.2    0 0 white
            pool_b_spica_hole                                cage       8  1.0    0 0 white
            pool_p8_celestial_magic_comet_tail               star       1  1.5    0 0 white
            pool_p8_celestial_magic_dawn_gate                halo      10  1.0    0 0
            pool_p8_celestial_magic_eclipse_glass            sign       5  1.0    0 4 gloom
            pool_p8_celestial_magic_evening_wish             sign       3  0.9    0 1
            pool_p8_celestial_magic_homeward_star            swift      6  1.1    0 2 white
            pool_p8_celestial_magic_hunters_belt             sign       3  1.1    0 0
            pool_p8_celestial_magic_last_light               star       1  1.1    0 0 gloom
            pool_p8_celestial_magic_moonrise                 sign       7  1.2    0 4 white
            pool_p8_celestial_magic_tidal_star               stars     12  1.1    0 1 water
            pool_p8_gottfried                                cannon     5  1.4    0 2 white
            pyxis_compass                                    sign       8  1.0    0 5 brass
            pyxis_needle                                     needles    1  1.2    0 1 brass
            sagitta_star_arrow                               star       1  1.2    0 2
            sagittarius_arrow_barrage                        rain      14  1.1    0 1 brass
            sagittarius_bullseye                             spear      1  1.2    0 3 brass
            scorpio_sand_buster                              breath    14  1.0   20 0 stone
            scorpio_tail_sting                               chain      8  0.9    0 1 poison
            sculptor_stone_guard                             wall       7  1.1    0 0 stone
            star_shot                                        star       1  1.0    0 0
            taurus_axe_smash                                 slam       1  1.3    0 0 fur
            taurus_rampage                                   horns      2  1.4    0 1 fur
            triangulum_prism_beam                            cannon     3  0.9    0 1 white
            tucana_beak_strike                               jaws       1  1.2    0 0 feather
            urano_metria                                     galaxy    16  1.4    0 0 white
            ursa_minor_cub_charge                            flock      1  1.3    0 1 fur
            ursa_minor_north_star                            star       1  1.3    0 0
            virgo_chain_bind                                 chain     10  1.0    0 0 iron
            virgo_dig                                        bloom      7  1.1    0 0 stone
            wool_shield                                      foam      14  1.1    0 0 fur
            @card_magic spirit
            card_call_card                                   deck       4  0.8    0 1
            card_cinder_burst                                deal       7  1.0    0 0 ember
            card_conversion                                  deck       5  1.0    0 1 feather
            card_ember_flick                                 cards      1  1.0    0 0 ember
            card_flame_fan                                   cards      5  1.0   22 0 ember
            card_flare_deal                                  cards      3  1.0    0 1 ember
            card_frost_deal                                  deal       9  1.0    0 1 ice
            card_full_house                                  cards      5  1.1    0 2
            card_gale_flick                                  cards      1  1.1    0 0 wind
            card_grand_arcana                                deal      14  1.3    0 1 white
            card_gust_shuffle                                deal      10  1.0    0 2 wind
            card_healing_spring                              heal       8  1.0    0 0 water
            card_icicle                                      cards      3  0.9   10 0 ice
            card_lucky_draw                                  deck       1  1.4    0 1 white
            card_magic_bind                                  deck       6  0.9    0 2 gloom
            card_magic_mirror_card                           cards      1  1.2    0 3 white
            card_magic_shield_card                           hand       5  1.1    0 0
            card_mist_veil                                   hand       7  1.0    0 0 water
            card_moonlit_mirage                              mirage     4  1.0    0 0
            card_night_veil                                  deal      11  1.1    0 2 gloom
            card_prayers_fountain                            deal       8  1.1    0 0 water
            card_rain_scatter                                deal      12  1.0    0 1 water
            card_random_throwing                             cards      6  0.9   18 0
            card_royal_flush                                 cards      5  1.2    0 1 white
            card_sleep                                       deck       5  0.9    0 0 gloom
            card_splash_deal                                 deal       6  1.0    0 0 water
            card_squall_cut                                  cards      4  1.0   15 0 wind
            card_star_scatter                                star       5  0.9   20 0
            card_starlight_hand                              cards      4  1.0    0 2 white
            card_static_draw                                 cards      2  1.0    8 0 spark
            card_sunflare                                    deal      10  1.2    0 0 white
            card_suns_strength                               deck       6  1.0    0 0 ember
            card_thunderbolts_fate                           deal       8  1.1    0 1 spark
            card_tidal_pull                                  stars      9  1.0    0 2 water
            card_tide_deal                                   cards      6  1.1    0 1 water
            card_tower_fall                                  pillar     1  1.1    0 0
            card_warm_guard                                  deck       5  1.1    0 2 ember
            card_wind_edge                                   cards      2  1.1   12 0 wind
            card_wish_card                                   sign       5  0.9    0 1
            card_woman_wall                                  hand      12  1.0    0 1
            card_world_deal                                  deal      16  1.2    0 0
            icicle                                           needles    5  1.0   12 1 ice
            pool_b_call_cards                                deal       8  1.0    0 2
            pool_b_card_magic_crown_draw                     cards      1  1.1    0 3
            pool_b_card_magic_cutting_shuffle                cards      7  0.9    0 2
            pool_b_card_magic_face_down_seal                 seal       4  0.9    0 0
            pool_b_card_magic_falling_court                  deal      10  1.4    0 1
            pool_b_card_magic_final_hand                     deal       5  1.4    0 0
            pool_b_card_magic_fourfold_deal                  cards      4  1.0   16 0
            pool_b_card_magic_glass_suit                     deck       7  1.0    0 0 ice
            pool_p8_card_magic_ace_of_spades                 cards      1  0.9    0 3 gloom
            pool_p8_card_magic_bottom_deal                   cards      3  0.9    0 1
            pool_p8_card_magic_cut_the_deck                  deck      10  0.9    0 1
            pool_p8_card_magic_double_down                   cards      2  1.2    0 1
            pool_p8_card_magic_fold                          deck       4  1.0    0 2
            pool_p8_card_magic_house_rules                   cards      6  1.1    0 2
            pool_p8_card_magic_pair_of_hearts                deck       2  1.3    0 0
            pool_p8_card_magic_straight_flush                cards      5  1.0    0 1
            pool_p8_card_magic_three_of_clubs                cards      3  1.1    0 2
            pool_p8_card_magic_wild_suit                     cards      8  1.0   24 0 white
            random_throwing                                  deal       9  1.1    0 0
            sleep_card                                       deck       3  1.1    0 0 gloom
            summoned_lightning                               bolt       3  1.1   12 0 spark
            suns_strength                                    cards      1  1.3    0 3 ember
            the_prayers_fountain                             deal      12  1.2    0 2 water
            wind_edge                                        cards      6  1.2   25 0 wind
            @guns_magic brass
            brass_revolver_quick_six                         shot       6  0.8    0 6
            buckshot_pistol_spray                            shot       8  0.8   12 1
            cinder_pistol_cinder_round                       shot       1  1.0    0 0 ember
            cinder_pistol_flash_powder                       nova      10  1.1    0 0 ember
            ember_carbine_ember_round                        shot       1  1.1    0 0 ember
            ember_carbine_flare_shot                         shot       1  1.1    0 5 ember
            explosion_shot                                   shot       1  1.3    0 5 ember
            freeze_round                                     shot       1  1.0    0 0 ice
            frost_repeater_frost_spray                       shot       7  0.8   12 1 ice
            frost_repeater_ice_lock_round                    shot       1  1.1    0 2 ice
            gale_rifle_tailwind_focus                        swift      6  1.1    0 0 wind
            gale_rifle_wind_piercer                          shot       5  1.0    0 4 wind
            glacier_lance_cold_sight                         shot       1  1.2    0 0 ice
            glacier_lance_frozen_rain                        rain      12  1.1    0 1 ice
            glacier_lance_glacier_lance                      spear      1  1.2    0 0 ice
            hunter_rifle_hawk_shot                           flock      1  0.9    0 0 feather
            hunter_rifle_trail_snare                         cage       7  1.0    0 0
            iron_pistol_snap_shot                            shot       1  0.8    0 0 iron
            oak_musket_heavy_slug                            shot       1  1.0    0 5
            paralyze_bullet                                  shot       2  0.9    0 2 spark
            piercing_shot                                    shot       4  0.9    0 4
            pool_b_bank_shot                                 shot       1  1.0    0 3
            pool_b_concussive_round                          shot       1  1.2    0 5 spirit
            pool_b_counterburst_shot                         shot       3  1.0   10 1
            pool_b_crossfire_round                           shot       2  1.0    0 2
            pool_b_flare_round                               shot       1  0.9    0 0 crimson
            pool_b_full_magazine_salvo                       shot      10  0.8    0 6
            pool_b_pincer_shot                               shot       2  1.0   10 1
            pool_b_scatter_chamber                           shot      12  0.9   20 1
            pool_p8_breach_load                              shot       9  1.1   24 1
            pool_p8_covering_fire                            shot       8  0.9    0 6
            pool_p8_deadeyes_patience                        shot       1  1.2    0 0
            pool_p8_grapnel_round                            chain      9  0.8    0 1
            pool_p8_interceptor_round                        shot       1  0.9    0 0
            pool_p8_needle_round                             needles    1  0.9    0 0
            pool_p8_recoil_vault                             nova       8  0.9    0 0
            pool_p8_six_at_sundown                           shot       6  1.0   14 1 ember
            pool_p8_skipping_bullet                          shot       1  1.2    0 3
            pool_p8_splinter_round                           shot       5  0.9    9 1
            pool_p8_tracer_round                             shot       1  1.0    0 0
            pool_p8_tripwire_volley                          shot       3  0.9    0 6
            rapid_fire                                       shot       7  0.9    0 6
            ricochet                                         shot       2  1.0    0 3
            rifle_pierce_shot                                shot       6  1.0    0 4
            royal_fiore_crown_volley                         shot       5  1.0   12 1 white
            royal_fiore_last_bullet                          shot       1  1.3    0 0 white
            royal_fiore_regal_pierce                         shot       7  1.1    0 4 white
            royal_judgement                                  cannon     4  0.8    0 0 white
            scout_carbine_long_sight                         shot       3  0.8    0 4 spirit
            smoke_round                                      shot       1  1.1    0 5 spirit
            sniper_shot                                      shot       1  1.4    0 0 ember
            spark_revolver_spark_shot                        shot       1  1.0    0 0 spark
            spark_revolver_static_burst                      tesla      6  1.0    0 0 spark
            spark_shot                                       shot       1  1.1    0 2 spark
            starfall_rifle_meteor_volley                     stars     10  1.1    0 0
            starfall_rifle_scope_focus                       sign       8  0.9    0 5 spirit
            starfall_rifle_starfall_shot                     star       1  1.0    0 0 spirit
            storm_musket_static_snare                        cage       8  1.0    0 2 spark
            storm_musket_thunder_slug                        bolt       1  1.2    0 0 spark
            thunderclap_chain_bolt_round                     bolt       2  1.0    8 1 spark
            thunderclap_static_field                         spokes     8  1.1    0 0 spark
            thunderclap_thunderclap                          shot       1  1.2    0 5 spark
            twin_hunter_crossfire                            shot       2  1.1    0 6
            twin_hunter_quick_reload                         orbit      6  0.8    0 3
            twin_vipers_serpent_dance                        coil      14  1.0    0 0 scale
            twin_vipers_venom_spray                          breath    11  0.8   18 0 poison
            twin_vipers_viper_fang                           serpent    8  0.9  0.6 0 poison
            weapon_charged_shot                              shot       1  1.4    0 5
            weapon_fan_shot                                  shot       5  1.0   16 1
            wind_shot                                        shot       3  1.0    0 2 wind
            """;

    public static final Map<String, Look> LOOKS = SlayerLookTable.parse(TABLE);
}
