# Spell audit fixes

Titles, IDs and acquisition entries are retained. The gameplay patches live in [the generator](../../../tools/data/spell_audit_fixes.py). The item and pool generators apply those corrections before writing each move.

Starter cooldowns still use the existing kit limits. The Python audit uses the same reach and power formulas as the data generator. The move's own preset, tint, seal and aliases remain available for Gemini's visual review.

For Celestial moves tied to a specific spirit, Taurus, Aries's Wool Shield and Virgo's Spica Hole now check for their matching drawn Arsenal key. Leo and Aquarius's older bound inventory keys work when held in either hand or when their matching Arsenal key is drawn. Armour spells verify the drawn item through release. Take Over partial spells check the active partial form as well as the drawn soul.

Projectiles used for explosive shots now burst through the spell hit system. Bank Shot ricochets once off a solid face within its existing reach budget. Chain Bolt and Chain Bolt Round arc to one visible secondary target. Rain waves split the listed damage. New walls and shields use the shared tap and hold sizes and transient hitboxes. Single-target volleys can land every projectile.

## Move changes

| Move | School | Updated gameplay or element | Cost / cooldown |
| --- | --- | --- | --- |
| `animal_soul_feather_shot` | animal_soul | dash/strike → projectile/bolt, `speed=2.2`, `width=0.3`, `count=3`, `spread_rad=0.13`, `reset_immunity=True`, `max_hits_per_target=3`, range 10 → 18 | 8/20t → 8/45t |
| `arc_shield` | lightning | burst/burst → shield/shield, `hits=2`, `reflect=True`, radius 3.5 → 1.6, max_targets 6 → 1 | 10/20t → 10/31t |
| `card_magic_shield_card` | card_magic | burst/burst → shield/shield, `hits=1`, `reflect=True`, radius 3.5 → 1.6, max_targets 6 → 1 | 10/20t → 10/19t |
| `crash_shatter_shot` | crash | burst/burst → projectile/bolt, `speed=1.7`, `width=0.4`, `projectile_blast_radius=2.2`, range 0 → 16, radius 4 → 2.2, max_targets 5 → 4 | 6/25t → 6/26t |
| `demon_wall` | demon | burst/burst → shield/shield, `hits=2`, `reflect=False`, radius 3.5 → 1.6, max_targets 6 → 1 | 10/20t → 10/24t |
| `demonic_chains` | demon | `pin=True` | 10/20t → 10/25t |
| `direct_line_ambush` | teleport | projectile/bolt → blink/strike, `kind=behind`, `behind_offset=1.4`, `stun_ticks=6`, range 16 → 17 | 9/20t → 9/20t |
| `ember_carbine_flare_shot` | guns_magic | delayed_burst/burst → projectile/bolt, `speed=2.0`, `width=0.4`, `burn_ticks=45`, `projectile_blast_radius=2.0`, radius 2.5 → 2.0, max_targets 6 → 4 | 9/30t → 9/25t |
| `explosion_shot` | guns_magic | burst/burst → projectile/bolt, `speed=2.0`, `width=0.4`, `projectile_blast_radius=2.2`, max_targets 6 → 4 | 10/20t → 10/20t |
| `fire_gods_ash_rain` | fire_god_slayer | burst/burst → rain/rain, `waves=4`, `wave_interval_ticks=6`, `reset_immunity=True`, `burn_ticks=35`, range 0 → 14, radius 4 → 3.5 | 6/28t → 6/30t |
| `fire_gods_pyre_guard` | fire_god_slayer | dash/strike → aura/armor, `duration_ticks=55`, `spell_cut=0.6`, `thorns=2`, damage 13 → 0, range 8 → 0 | 6/26t → 6/26t |
| `frost_repeater_ice_lock_round` | guns_magic | `stun_ticks=20` | 9/30t → 9/33t |
| `giant_body_wall` | titan | burst/burst → shield/shield, `hits=3`, `reflect=False`, radius 3.5 → 1.6, max_targets 6 → 1 | 10/20t → 10/36t |
| `giant_ground_pound` | titan | projectile/bolt → burst/burst, `centered_on_caster=True`, `knockback=0.7`, `slow_ticks=20`, range 18 → 0, radius 0 → 3.1, max_targets 6 → 5 | 10/24t → 10/23t |
| `giant_knuckle_rain` | titan | strike/strike → rain/rain, `waves=3`, `wave_interval_ticks=7`, `reset_immunity=True`, `knockback=0.35`, range 8 → 14, radius 0 → 3.5, max_targets 3 → 5 | 9/20t → 9/21t |
| `ground_shattering_wave` | edolas_staves | element earth → arcane | 8/20t → 8/20t |
| `heavenly_body_bind_snake` | heavenly_body | element dark → celestial | 10/24t → 10/24t |
| `heavenly_body_comet_rain` | heavenly_body | element dark → celestial | 10/20t → 10/20t |
| `heavenly_body_corona` | heavenly_body | element dark → celestial | 9/20t → 9/20t |
| `heavenly_body_eclipse` | heavenly_body | element dark → celestial | 11/20t → 11/20t |
| `heavenly_body_nebula_veil` | heavenly_body | element dark → celestial | 11/20t → 11/20t |
| `heavenly_body_orbit` | heavenly_body | element dark → celestial | 11/20t → 11/20t |
| `heavenly_body_shooting_star` | heavenly_body | element dark → celestial | 8/20t → 8/20t |
| `heavenly_body_singularity` | heavenly_body | element dark → celestial | 8/20t → 8/20t |
| `heavenly_body_star_lance` | heavenly_body | element dark → celestial | 8/20t → 8/20t |
| `high_speed_cross_dash` | high_speed | rain/rain → dash/lane, `pierce=True`, `width=0.7`, `rush_speed=1.7`, `knockback=0.5`, range 16 → 13, radius 3.0 → 0.7, max_targets 6 → 3 | 10/20t → 10/20t |
| `ice_devils_rime_rain` | ice_devil_slayer | lane/lane → rain/rain, `waves=3`, `wave_interval_ticks=5`, `reset_immunity=True`, `effects=slowness:35:1`, range 24 → 16, radius 0 → 3, max_targets 4 → 5 | 9/31t → 9/31t |
| `ice_make_super_freeze_arrow` | ice_make | dash/strike → projectile/bolt, `speed=2.4`, `width=0.39`, `stun_ticks=12`, `effects=slowness:40:1`, range 14 → 22 | 8/20t → 8/22t |
| `illusion_magic` | edolas_staves | element earth → arcane | 8/20t → 8/20t |
| `iron_dragons_scrap_rain` | iron_dragon_slayer | cone/cone → rain/rain, `waves=4`, `wave_interval_ticks=4`, `reset_immunity=True`, `armor_piercing=True`, range 12 → 16, radius 3 → 2.8, max_targets 4 → 5 | 6/26t → 6/29t |
| `item_edolas_staves_array_overload` | edolas_staves | element earth → arcane | 9/17t → 9/17t |
| `item_edolas_staves_circle_intercept` | edolas_staves | element earth → arcane | 10/19t → 10/19t |
| `item_edolas_staves_false_horizon` | edolas_staves | element earth → arcane | 9/20t → 9/20t |
| `item_edolas_staves_fivefold_convergence` | edolas_staves | element earth → arcane | 6/20t → 6/20t |
| `item_edolas_staves_fork_pulse` | edolas_staves | element earth → arcane | 10/20t → 10/20t |
| `item_edolas_staves_lacrima_choir` | edolas_staves | element earth → arcane | 9/16t → 9/16t |
| `item_edolas_staves_linked_circles` | edolas_staves | element earth → arcane | 11/27t → 11/27t |
| `item_edolas_staves_mirage_pulse` | edolas_staves | element earth → arcane | 8/19t → 8/19t |
| `item_edolas_staves_reed_pulse` | edolas_staves | element earth → arcane | 9/23t → 9/23t |
| `item_edolas_staves_resonant_chord` | edolas_staves | element earth → arcane | 9/19t → 9/19t |
| `item_edolas_staves_spiral_array` | edolas_staves | element earth → arcane | 9/20t → 9/20t |
| `item_edolas_staves_twin_resonance` | edolas_staves | element earth → arcane | 11/20t → 11/20t |
| `item_gravity_sword_downforce_guard` | gravity_sword | bind/strike → aura/armor, `duration_ticks=55`, `melee_cut=0.55`, damage 4 → 0, range 18 → 0 | 8/19t → 8/14t |
| `item_heavenly_body_aphelion_flash` | heavenly_body | element dark → celestial | 9/18t → 9/18t |
| `item_heavenly_body_comet_trail` | heavenly_body | element dark → celestial | 8/19t → 8/19t |
| `item_heavenly_body_conjunction_beam` | heavenly_body | element dark → celestial | 8/17t → 8/17t |
| `item_heavenly_body_constellation_gate` | heavenly_body | element dark → celestial | 6/20t → 6/20t |
| `item_heavenly_body_dark_starfall` | heavenly_body | element dark → celestial | 7/18t → 7/18t |
| `item_heavenly_body_first_star` | heavenly_body | element dark → celestial | 10/21t → 10/21t |
| `item_heavenly_body_meridian_ray` | heavenly_body | element dark → celestial | 8/22t → 8/22t |
| `item_heavenly_body_orrery_orbit` | heavenly_body | element dark → celestial | 7/20t → 7/20t |
| `item_heavenly_body_perihelion_lance` | heavenly_body | element dark → celestial | 8/16t → 8/16t |
| `item_heavenly_body_seven_star_meridian` | heavenly_body | element dark → celestial | 8/16t → 8/16t |
| `item_heavenly_body_zenith_guard` | heavenly_body | element dark → celestial | 9/20t → 9/20t |
| `item_heavenly_body_zenith_sweep` | heavenly_body | element dark → celestial | 10/22t → 10/22t |
| `item_iron_dragon_slayer_chain_lash` | iron_dragon_slayer | strike/strike → bind/strike, `duration_ticks=26`, `interval_ticks=26`, `width=0.6`, `pin=True`, range 5 → 12 | 6/26t → 7/33t |
| `item_iron_dragon_slayer_rivet_shot` | iron_dragon_slayer | strike/strike → projectile/bolt, `speed=2.7`, `width=0.3`, `pierce=True`, `armor_piercing=True`, range 5 → 18, max_targets 1 → 4 | 7/27t → 8/44t |
| `item_script_magic_dark_ecriture_binding_point` | script_magic | `pin=True` | 10/20t → 10/24t |
| `item_sensory_link_resonance_rain` | sensory_link | projectile/bolt → rain/rain, `waves=3`, `wave_interval_ticks=6`, `reset_immunity=True`, `effects=weakness:35:0`, range 24 → 18, radius 0 → 2.6, max_targets 3 → 5 | 9/22t → 9/23t |
| `item_titan_broad_guard` | titan | burst/burst → aura/armor, `duration_ticks=65`, `melee_cut=0.45`, `other_cut=0.35`, radius 3.5 → 0, max_targets 6 → 1 | 10/22t → 10/18t |
| `lightning_dragons_static_guard` | lightning_dragon_slayer | strike/strike → aura/armor, `duration_ticks=65`, `projectile_cut=0.5`, `thorns=2`, damage 16 → 0, range 5 → 0 | 6/24t → 6/24t |
| `lightning_gods_thunder_rain` | lightning_god_slayer | lane/lane → rain/rain, `waves=3`, `wave_interval_ticks=5`, `reset_immunity=True`, `stun_ticks=5`, range 12 → 16, radius 2 → 3, max_targets 3 → 5 | 7/22t → 7/28t |
| `lightning_magic_chain_bolt` | lightning | `chain_lightning=True` | 9/20t → 9/20t |
| `lynx_full_keen_lock` | beast | `stun_ticks=14` | 8/30t → 8/31t |
| `maguilty_rain` | sensory_link | delayed_burst/burst → rain/rain, `waves=3`, `wave_interval_ticks=5`, `reset_immunity=True`, `effects=slowness:25:0`, range 12 → 16, max_targets 6 → 5 | 10/20t → 10/21t |
| `memory_make_shadow_bind` | memory_make | `duration_ticks=30`, `interval_ticks=30`, `width=0.6`, `pin=True` | 5/32t → 5/32t |
| `open_gate_taurus` | celestial_spirit | `drawn_key=arcaneguilds:key_taurus`, exact drawn Arsenal key replaces inherited item focus | 11/20t → 11/20t |
| `poison_dragons_venom_rain` | poison_dragon_slayer | burst/burst → rain/rain, `waves=4`, `wave_interval_ticks=6`, `reset_immunity=True`, `effects=poison:70:0`, range 0 → 14, radius 4 → 3.5 | 6/30t → 7/31t |
| `pool_b_abyssal_counter` | demon | lane/lane → shield/shield, `hits=2`, `reflect=True`, damage 12 → 0, range 22 → 0, radius 0 → 1.6 | 9/21t → 9/35t |
| `pool_b_animal_soul_quill_flick` | animal_soul | strike/strike → projectile/bolt, `speed=2.6`, `width=0.3`, `count=3`, `spread_rad=0.13`, `reset_immunity=True`, `max_hits_per_target=3`, range 10 → 16 | 8/21t → 9/48t |
| `pool_b_animal_soul_shell_curl` | animal_soul | lane/lane → aura/armor, `duration_ticks=55`, `melee_cut=0.7`, damage 12 → 0, range 22 → 0 | 9/21t → 9/16t |
| `pool_b_arc_of_embodiment_glass_hound` | arc_of_embodiment | strike/strike → projectile/bolt, `speed=1.6`, `width=0.55`, `homing=True`, range 5 → 18 | 6/23t → 6/31t |
| `pool_b_arc_of_embodiment_phantom_keep` | arc_of_embodiment | aura/armor → wall/wall, `kind=rock_wall`, radius 0 → 1.6 | 5/36t → 8/45t |
| `pool_b_arc_of_time_aftershock_loop` | arc_of_time | dash/strike → lane/lane, `follow_up_delay=14`, `follow_up_damage=5`, `width=0.9`, range 6 → 16, radius 0 → 0.9, max_targets 1 → 4 | 6/27t → 7/37t |
| `pool_b_arc_of_time_stolen_tempo` | arc_of_time | strike/strike → bind/strike, `duration_ticks=45`, `interval_ticks=45`, `pin=False`, `slow_fraction=0.65`, range 5 → 18 | 6/25t → 6/31t |
| `pool_b_bank_shot` | guns_magic | dash/strike → projectile/bolt, `speed=2.8`, `width=0.22`, `ricochets=1`, `per_tick_fx=True`, range 14 → 26, max_targets 4 → 1 | 8/21t → 8/13t |
| `pool_b_basalt_enclosure` | earth | burst/burst → wall/wall, `kind=pillar_ring`, `pillar_count=6`, damage 15.0 → 0, radius 3.0 → 1.6, max_targets 6 → 1 | 10/23t → 10/36t |
| `pool_b_black_crucible` | demon | burst/burst → delayed_burst/burst, `delay_ticks=14`, `area_radius=3.5`, `stun_ticks=8`, range 16 → 14, radius 3.0 → 3.5 | 11/33t → 11/33t |
| `pool_b_brackish_coil` | water | dash/strike → bind/strike, `duration_ticks=30`, `interval_ticks=30`, `width=0.65`, range 14 → 16, max_targets 4 → 1 | 8/21t → 8/17t |
| `pool_b_counterburst_shot` | guns_magic | burst/burst → projectile/bolt, `speed=2.2`, `width=0.45`, `knockback=0.6`, `projectile_blast_radius=1.7`, range 18 → 16, radius 2.2 → 1.7, max_targets 6 → 4 | 10/22t → 10/22t |
| `pool_b_crash_chip_shot` | crash | dash/strike → projectile/bolt, `speed=2.8`, `width=0.28`, `armor_piercing=True`, range 8 → 20 | 6/25t → 6/25t |
| `pool_b_driftwater_lance` | water | `speed=2.7`, `width=0.32`, `knockback=0.35`, range 24 → 22 | 9/20t → 9/18t |
| `pool_b_eight_layered_magic_circle_lantern_vault` | edolas_staves | element earth → arcane | 10/23t → 10/23t |
| `pool_b_firebreak_guard` | fire | burst/burst → aura/armor, `duration_ticks=65`, `projectile_cut=0.55`, radius 3.5 → 0, max_targets 6 → 1 | 10/22t → 10/14t |
| `pool_b_floodgate_spiral` | water | burst/burst → lane/lane, `width=1.3`, `knockback=0.7`, range 16 → 18, radius 2.8 → 1.3 | 11/23t → 11/27t |
| `pool_b_four_layered_magic_circle_split_wave` | edolas_staves | element earth → arcane | 10/22t → 10/22t |
| `pool_b_giant_double_stomp` | titan | projectile/bolt → rain/rain, `waves=2`, `wave_interval_ticks=8`, `knockback=0.3`, `fx_height=1.0`, `reset_immunity=True`, range 18 → 10, radius 0 → 3.4, max_targets 6 → 5 | 10/24t → 10/23t |
| `pool_b_giant_knee_guard` | titan | burst/burst → aura/armor, `duration_ticks=60`, `melee_cut=0.55`, `projectile_cut=0.2`, radius 3.5 → 0, max_targets 6 → 1 | 10/22t → 10/16t |
| `pool_b_heavenly_body_celestial_meridian` | heavenly_body | element dark → celestial | 9/21t → 9/21t |
| `pool_b_heavenly_body_lagrange_ward` | heavenly_body | element dark → celestial | 11/20t → 11/20t |
| `pool_b_heavenly_body_perihelion` | heavenly_body | element dark → celestial | 8/20t → 8/20t |
| `pool_b_heavenly_body_red_giant` | heavenly_body | element dark → celestial | 8/20t → 8/20t |
| `pool_b_heavenly_body_sema` | heavenly_body | element dark → celestial | 10/24t → 10/24t |
| `pool_b_heavenly_body_star_needle` | heavenly_body | element dark → celestial | 8/19t → 8/19t |
| `pool_b_heavenly_body_umbra` | heavenly_body | element dark → celestial | 8/19t → 8/19t |
| `pool_b_heavenly_body_zodiac_arc` | heavenly_body | element dark → celestial | 8/20t → 8/20t |
| `pool_b_hellbrand_tether` | demon | `duration_ticks=36`, `interval_ticks=12`, `burn_ticks=24`, range 18 → 17 | 8/21t → 8/25t |
| `pool_b_high_speed_figure_eight` | high_speed | projectile/bolt → dash/strike, `width=0.55`, `rush_speed=1.9`, `momentum_ticks=8`, `knockback=0.65`, `stop_offset=1.2`, range 20 → 11 | 8/18t → 6/10t |
| `pool_b_ice_devils_zeroth_chain` | ice_devil_slayer | strike/strike → bind/strike, `duration_ticks=24`, `interval_ticks=24`, `width=0.6`, `pin=True`, range 5 → 12 | 7/23t → 7/29t |
| `pool_b_jutsu_shiki_binding_clause` | script_magic | `pin=True` | 10/21t → 10/25t |
| `pool_b_lacrima_crescent` | edolas_staves | element earth → arcane | 9/21t → 9/21t |
| `pool_b_lightning_dragons_chain_fang` | lightning_dragon_slayer | strike/strike → bind/strike, `duration_ticks=22`, `interval_ticks=22`, `width=0.6`, `pin=True`, range 5 → 12 | 5/26t → 6/29t |
| `pool_b_mirage_needle` | edolas_staves | element earth → arcane | 9/19t → 9/19t |
| `pool_b_pincer_shot` | guns_magic | bind/strike → projectile/bolt, `speed=2.5`, `width=0.28`, `count=3`, `spread_rad=0.16`, `stun_ticks=9`, `max_hits_per_target=3`, range 18 → 22 | 8/21t → 6/25t |
| `pool_b_requip_shield_march` | sword_magic | burst/burst → aura/armor, `duration_ticks=65`, `projectile_cut=0.55`, `self_effects=speed:65:0`, radius 3.5 → 0, max_targets 6 → 1 | 10/22t → 10/16t |
| `pool_b_riptide_spiral` | water | `centered_on_caster=True`, `knockback=0.6`, `effects=slowness:25:0`, range 16 → 0, radius 2.8 → 3.4, max_targets 6 → 5 | 11/21t → 11/21t |
| `pool_b_six_layered_magic_circle_crown_array` | edolas_staves | element earth → arcane | 12/30t → 12/30t |
| `pool_b_spica_hole` | celestial_spirit | `drawn_key=arcaneguilds:key_virgo`, exact drawn Arsenal key replaces inherited item focus | 8/21t → 8/21t |
| `pool_b_spirit_crossbeam` | seith_magic | projectile/bolt → lane/lane, `width=0.5`, `pierce=True`, range 20 → 22, radius 0 → 0.5, max_targets 1 → 5 | 8/19t → 8/13t |
| `pool_b_staff_counterspin` | edolas_staves | element earth → arcane | 8/21t → 8/21t |
| `pool_b_staffstorm` | edolas_staves | element earth → arcane | 9/18t → 9/18t |
| `pool_b_two_layered_magic_circle_prism_screen` | edolas_staves | element earth → arcane | 10/22t → 10/22t |
| `purple_fog` | edolas_staves | element earth → arcane | 10/20t → 10/20t |
| `requip_spear_rain` | sword_magic | strike/strike → rain/rain, `waves=4`, `wave_interval_ticks=4`, `reset_immunity=True`, `armor_piercing=True`, range 8 → 16, radius 0 → 3, max_targets 3 → 5 | 9/20t → 9/22t |
| `seven_layered_seal` | edolas_staves | element earth → arcane | 9/20t → 9/20t |
| `shadow_dragons_night_rain` | shadow_dragon_slayer | lane/lane → rain/rain, `waves=3`, `wave_interval_ticks=6`, `reset_immunity=True`, `effects=blindness:35:0`, range 24 → 14, radius 0 → 3.5, max_targets 3 → 5 | 8/32t → 8/32t |
| `shadow_dragons_shade_wall` | shadow_dragon_slayer | blink/shield → shield/shield, `hits=2`, `reflect=False`, range 6 → 0, radius 0 → 1.6, max_targets 0 → 1 | 6/26t → 7/34t |
| `sky_gods_healing_wind` | sky_god_slayer | dash/strike → aura/armor, `duration_ticks=45`, `heal_hp=6`, `heal_ally=True`, damage 13 → 0 | 6/26t → 6/26t |
| `sky_pillar` | edolas_staves | element earth → arcane | 12/30t → 12/30t |
| `sleep_magic` | edolas_staves | element earth → arcane | 10/20t → 10/20t |
| `spark_shot` | guns_magic | burst/burst → projectile/bolt, `speed=2.6`, `width=0.35`, `stun_ticks=5`, `projectile_blast_radius=2.2`, max_targets 6 → 4 | 10/20t → 10/20t |
| `sprite_full_gloom_lock` | demon | `stun_ticks=16` | 8/30t → 8/32t |
| `staff_sweep` | edolas_staves | element earth → arcane | 9/20t → 9/20t |
| `staff_volley` | edolas_staves | element earth → arcane | 9/20t → 9/20t |
| `three_layered_magic_circle_mist_lance` | edolas_staves | element earth → arcane | 9/20t → 9/20t |
| `thunderclap_chain_bolt_round` | guns_magic | `chain_lightning=True` | 9/20t → 9/20t |
| `white_dragons_light_rain` | white_dragon_slayer | lane/lane → rain/rain, `waves=3`, `wave_interval_ticks=5`, `reset_immunity=True`, `stigma_ticks=50`, range 24 → 16, radius 0 → 3, max_targets 4 → 5 | 9/34t → 9/34t |
| `wool_shield` | celestial_spirit | burst/burst → shield/shield, `hits=2`, `reflect=False`, `drawn_key=arcaneguilds:key_aries`, radius 3.5 → 1.6, max_targets 6 → 1, exact drawn Arsenal key replaces inherited item focus | 10/20t → 10/24t |

## Canon and title readings

Purple Rain is the canon purple flame volley. Sacred Song is an offensive layered-circle technique. Target Lock is homing aim. Sagittarius's Arrow Barrage drops an arrow rain. Shield Bash attacks with a shield, and Turtle's Shell Guard is a protective transformation. Shelter from the Rain describes a protective spell.
