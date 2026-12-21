# Fair fights, v3 — Phase 4 Part 4

Every runtime rule below is enforced in `common/src/main/java/com/arcaneguilds/magic/balance/FairFights.java`, applied **after Mastery, prestige, and server multipliers** so nothing drops under its floor. Move JSON starter limits (`<= 20t` for `KitRules`), reach (`SpellReach.java`), shield sizes (`1/2/3 s`), flat power-up drain (`9 Mana/s`), and teleport `2 s` cooldowns stay intact. **No damage caps and no level squeeze.**

## Rules implemented
- **Shared cast gap:** `0.4 s` (`8` ticks, `MagicData.CAST_GAP = 8`) between any two spell casts. Weapon Arts swings keep their own timing.
- **HUD cooldown ring:** `ModNetwork` syncs `max(move cooldown left, shared cast gap left)` and the floored total cooldown so players see exact readiness.
- **No stun-locks:**
  - Hard holds (stun, bind, freeze, root, pin) get a **6 s (`120t`) floor** AND **cooldown >= 3× hold duration**.
  - Soft holds (slow, levitation, launch) also enforce **cooldown >= 3× hold duration**.
  - **1.5 s (`30t`) post-hold free window** after any hold expires or breaks (players, mobs, and quest bosses); rejects any follow-up hold from any caster or spirit and emits a faint shimmer (`hold_free`).
  - **PvP 3-hit break:** holds strictly longer than `2 s` (`40t`) break early when the held player takes `3` attacker hits (`Casting.onHeldHit`), triggering the 1.5 s free window.
- **Role cooldown floors (after Mastery, prestige, server multipliers):**
  - Pokes / quick shots (`damage <= 8 && cost <= 7`, or non-damage utility): **1 s (`20t`)**
  - Single-target damage: **2 s (`40t`)**
  - Area (`aoe`, `rain`, `cone`, `burst`, `delayed_burst`): **4 s (`80t`)**
  - Hard holds: **6 s (`120t`)** and `>= 3× hold duration`
  - Hard-to-dodge + hard-hitting (`hitscan`, `homing`, instant `lane` shot with `damage >= 12`): **3 s (`60t`)** single-target / **5 s (`100t`)** area
  - Finishers (`signature` or `ladder_prestige > 0`): **10 s (`200t`)**
  - Shields, walls, dodges, teleports, and held forms keep today's cooldown rules.
- **Range check:** `0` spells exceed `SpellReach.maxReach(m)`.
- **Quest boss party scaling:** `1.0x / 1.7x / 2.3x / 2.8x` health for 1–4 nearby party members (`Quests.scale`), plus the same `1.5 s` post-hold free window.

## Summary of spells raised at runtime
- **Total spells raised:** 1397 / 1,799
- finisher floor 10 s: 35
- hold floor 6 s: 120
- area floor 4 s: 454
- single-target floor 2 s: 773
- poke floor 1 s: 15
- `3x hold` rule active: 128
- `hard-to-dodge + high damage` top-of-band floor: 124

## Equal-level bot sparring report (`SparringSim`)
MATCHUPS=703 OVER_70=338 (38 schools × 37 opponents / 2 × 10 matches = **7,030 duels**, `HP=120`, `Mana=120`, `regen=7/s`, real `FairFights` floors, `0.4 s` cast gap, `1.5 s` free window, `3-hit` break).

> **Note for Evan's review:** The sparring bot picks each school's top 4 non-item/non-form spells and trades casts in place (no shields, walls, dashes, items, or Weapon Arts). Low-damage control/tank schools (`earth`, `edolas_staves`, `lightning`, `wind`) lose heavily to fast single-target DPS schools (`arc_of_time`, `fire`, `fire_dragon_slayer`, `ice_make`, `teleport`, `memory_make`). No global damage cap was applied — the offending high-DPS and long-hold spells are listed below for per-spell review.

### School win rates
| School | Wins | Matches | Win % | Top 4 spells |
| --- | ---: | ---: | ---: | --- |
| `animal_soul` | 156 | 370 | 42.2% | `animal_soul_burrow,animal_soul_bird,animal_soul_cat_claw,pool_b_animal_soul_burrow_feint` |
| `arc_of_embodiment` | 246 | 370 | 66.5% | `jet_black_sword,pool_b_arc_of_embodiment_paper_drake,pegasus_wings,arc_of_embodiment_gate_of_spears` |
| `arc_of_time` | 265 | 370 | 71.6% | `arc_of_time_rewind_strike,pool_b_arc_of_time_unspent_hour,arc_of_time_age,pool_b_arc_of_time_deferred_strike` |
| `beast` | 207 | 370 | 55.9% | `beast_arm_stone_bull,beast_arm_black_bull,beast_arm_scale_bull,pool_b_beast_arm_hammer_horn` |
| `card_magic` | 149 | 370 | 40.3% | `explosion_cards,pool_b_card_magic_crown_draw,summoned_lightning,wind_edge` |
| `celestial_spirit` | 147 | 370 | 39.7% | `lucy_kick,open_gate_leo,pool_b_celestial_magic_guiding_thread,urano_metria` |
| `crash` | 200 | 370 | 54.1% | `pool_b_crash_wedge_blow,pool_b_crash_buckle,pool_b_crash_fault_line,pool_b_crash_rebound_fracture` |
| `demon` | 140 | 370 | 37.8% | `demonic_chains,hell_lance,pool_b_explosion_punch,pool_b_fiend_step` |
| `earth` | 9 | 370 | 2.4% | `quicksand_grip,iron_rock_spikes,iron_rock_powder_explosion,pool_b_basalt_half_dome` |
| `edolas_staves` | 28 | 370 | 7.6% | `ground_shattering_wave,illusion_magic,pool_b_staff_counterspin,pool_b_six_layered_magic_circle_crown_array` |
| `fire` | 257 | 370 | 69.5% | `ember_whip,pool_b_blue_ember_rake,fire_blast,fire_pillar` |
| `fire_dragon_slayer` | 257 | 370 | 69.5% | `fire_dragons_freestyle,pool_b_fire_dragons_blazing_dive,crimson_lotus_fire_dragons_fist,fire_dragons_iron_fist` |
| `fire_god_slayer` | 190 | 370 | 51.4% | `fire_gods_black_spiral,pool_b_fire_gods_obsidian_wake,fire_gods_black_claw,fire_gods_burning_fang` |
| `gravity_sword` | 219 | 370 | 59.2% | `flight_kata,undrawn_long_sword_style_crawl_kata,pool_b_cleave_kata,pool_b_pivot_kata` |
| `guns_magic` | 196 | 370 | 53.0% | `freeze_round,pool_b_crossfire_round,ricochet,homing_shot` |
| `heavenly_body` | 143 | 370 | 38.6% | `altairis,heavenly_body_singularity,pool_b_heavenly_body_perihelion,pool_b_heavenly_body_zodiac_arc` |
| `high_speed` | 200 | 370 | 54.1% | `high_speed_gale_strike,high_speed_kick_barrage,high_speed_shock_step,pool_b_high_speed_lateral_cut` |
| `ice_devil_slayer` | 240 | 370 | 64.9% | `ice_devils_black_ice_lance,pool_b_ice_devils_zeroth_hook,ice_devils_frost_fang,ice_devils_zeroth_destruction_fist` |
| `ice_make` | 243 | 370 | 65.7% | `ice_make_cold_excalibur,pool_b_ice_make_cold_slicer,ice_make_super_freeze_arrow,ice_make_battle_axe` |
| `iron_dragon_slayer` | 232 | 370 | 62.7% | `iron_dragons_lance,iron_dragons_sword,iron_shadow_dragons_shade_lance,pool_b_iron_dragons_foot_blade` |
| `lightning` | 52 | 370 | 14.1% | `overcharge,pool_b_magnetic_arc,yuri_lightning_magic,lightning_body` |
| `lightning_dragon_slayer` | 244 | 370 | 65.9% | `lightning_dragons_breakdown_fist,lightning_dragons_iron_hammer,pool_b_lightning_dragons_circuit_break,pool_b_lightning_dragons_thunderwing` |
| `lightning_god_slayer` | 200 | 370 | 54.1% | `lightning_gods_dark_arc,pool_b_lightning_gods_obsidian_bolt,black_lightning_ball,lightning_gods_black_dive` |
| `memory_make` | 249 | 370 | 67.3% | `memory_make_sword_of_frozen_black_lightning,pool_b_memory_make_echo_of_the_first_blade,memory_make_line_of_ancient_master_swordsmen,memory_make_shrine_of_turbulent_fang` |
| `poison_dragon_slayer` | 230 | 370 | 62.2% | `pool_b_poison_dragons_fang_scatter,pool_b_poison_dragons_corrosive_bite,poison_dragons_fang_thrust,poison_dragons_sharp_horn` |
| `script_magic` | 108 | 370 | 29.2% | `pool_b_jutsu_shiki_binding_clause,dark_ecriture_silence,dark_ecriture_slow,pool_b_dark_ecriture_numbness` |
| `seith_magic` | 97 | 370 | 26.2% | `line_formation,spirit_lance,crumble,human_possession` |
| `sensory_link` | 138 | 370 | 37.3% | `maguilty_sodom,maguilty_lash,pool_b_maguilty_crosslink,pool_b_maguilty_echo_needle` |
| `shadow_dragon_slayer` | 244 | 370 | 65.9% | `pool_b_shadow_dragons_sable_hook,shadow_dragons_hollow_roar,pool_b_shadow_dragons_double_silhouette,shadow_dragons_umbra_dive` |
| `sky_dragon_slayer` | 235 | 370 | 63.5% | `arms,pool_b_sky_dragons_crosswind_step,leading_sky_arrow,pool_b_sky_dragons_shelter_current` |
| `sky_god_slayer` | 233 | 370 | 63.0% | `pool_b_sky_gods_sable_updraft,sky_gods_wind_lance,pool_b_sky_gods_ashen_wing,pool_b_sky_gods_night_current` |
| `solid_script` | 182 | 370 | 49.2% | `pool_b_solid_script_anchor,pool_b_solid_script_prism,solid_script_iron,solid_script_oil` |
| `sword_magic` | 229 | 370 | 61.9% | `heavens_wheel_pentagram_sword,pool_b_requip_halberd_hook,pool_b_requip_sabre_feint,requip_twin_blades` |
| `teleport` | 341 | 370 | 92.2% | `direct_line_ambush,direct_line_drop,direct_line_return_blade,pool_b_direct_line_far_side` |
| `titan` | 170 | 370 | 45.9% | `giant_fist,giant_shadow,pool_b_giant_shoulder_drop,giant_grip` |
| `water` | 106 | 370 | 28.6% | `water_ray,water_lock,water_claw,pool_b_driftwater_lance` |
| `white_dragon_slayer` | 181 | 370 | 48.9% | `white_dragons_dawn_dive,pool_b_white_dragons_dazzling_wing,pool_b_white_dragons_gleam_step,pool_b_white_dragons_radiant_claw` |
| `wind` | 67 | 370 | 18.1% | `gale_lance,pool_b_wind_funnel,cyclone_snare,storm_shred` |

### Top damage spells (total across 7,030 duels)
| Spell | Total damage |
| --- | ---: |
| `arcaneguilds:ice_make_cold_excalibur` | 15456.0 |
| `arcaneguilds:pool_b_ice_make_cold_slicer` | 15358.0 |
| `arcaneguilds:ground_shattering_wave` | 15336.0 |
| `arcaneguilds:line_formation` | 14688.0 |
| `arcaneguilds:pool_b_blue_ember_rake` | 14014.0 |
| `arcaneguilds:ember_whip` | 13958.0 |
| `arcaneguilds:pool_b_poison_dragons_fang_scatter` | 13175.0 |
| `arcaneguilds:beast_arm_stone_bull` | 13072.0 |
| `arcaneguilds:direct_line_ambush` | 12866.0 |
| `arcaneguilds:pool_b_shadow_dragons_sable_hook` | 12665.0 |
| `arcaneguilds:crumble` | 12660.0 |
| `arcaneguilds:sky_gods_wind_lance` | 12597.0 |
| `arcaneguilds:pool_b_sky_dragons_crosswind_step` | 12597.0 |
| `arcaneguilds:pool_b_ice_devils_zeroth_hook` | 12512.0 |
| `arcaneguilds:pool_b_arc_of_time_unspent_hour` | 12444.0 |

### Top hold-time spells (total ticks across 7,030 duels)
| Spell | Total hold ticks |
| --- | ---: |
| `arcaneguilds:demonic_chains` | 23900 |
| `arcaneguilds:pool_b_jutsu_shiki_binding_clause` | 21900 |
| `arcaneguilds:spirit_lance` | 18160 |
| `arcaneguilds:fire_pillar` | 17680 |
| `arcaneguilds:ricochet` | 17040 |
| `arcaneguilds:ice_make_super_freeze_arrow` | 16520 |
| `arcaneguilds:giant_grip` | 15280 |
| `arcaneguilds:cyclone_snare` | 14800 |
| `arcaneguilds:water_lock` | 14160 |
| `arcaneguilds:illusion_magic` | 12560 |
| `arcaneguilds:iron_rock_spikes` | 12168 |
| `arcaneguilds:pool_b_staff_counterspin` | 10200 |
| `arcaneguilds:pool_b_direct_line_far_side` | 7400 |
| `arcaneguilds:ice_make_battle_axe` | 7240 |
| `arcaneguilds:direct_line_drop` | 6960 |

### Sample matchups over 70% win rate
- arcaneguilds:animal_soul vs arcaneguilds:arc_of_time: 2-8-0 (80%)
- arcaneguilds:animal_soul vs arcaneguilds:earth: 10-0-0 (100%)
- arcaneguilds:animal_soul vs arcaneguilds:edolas_staves: 9-1-0 (90%)
- arcaneguilds:animal_soul vs arcaneguilds:fire_dragon_slayer: 2-8-0 (80%)
- arcaneguilds:animal_soul vs arcaneguilds:high_speed: 2-8-0 (80%)
- arcaneguilds:animal_soul vs arcaneguilds:ice_devil_slayer: 1-9-0 (90%)
- arcaneguilds:animal_soul vs arcaneguilds:ice_make: 2-8-0 (80%)
- arcaneguilds:animal_soul vs arcaneguilds:iron_dragon_slayer: 2-8-0 (80%)
- arcaneguilds:animal_soul vs arcaneguilds:lightning: 10-0-0 (100%)
- arcaneguilds:animal_soul vs arcaneguilds:lightning_dragon_slayer: 2-8-0 (80%)
- arcaneguilds:animal_soul vs arcaneguilds:memory_make: 0-10-0 (100%)
- arcaneguilds:animal_soul vs arcaneguilds:script_magic: 8-2-0 (80%)
- arcaneguilds:animal_soul vs arcaneguilds:sky_god_slayer: 1-9-0 (90%)
- arcaneguilds:animal_soul vs arcaneguilds:sword_magic: 2-8-0 (80%)
- arcaneguilds:animal_soul vs arcaneguilds:teleport: 0-10-0 (100%)
- arcaneguilds:animal_soul vs arcaneguilds:water: 8-2-0 (80%)
- arcaneguilds:animal_soul vs arcaneguilds:wind: 8-2-0 (80%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:card_magic: 9-1-0 (90%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:celestial_spirit: 9-1-0 (90%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:crash: 8-2-0 (80%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:demon: 8-2-0 (80%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:earth: 10-0-0 (100%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:edolas_staves: 10-0-0 (100%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:guns_magic: 9-1-0 (90%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:heavenly_body: 9-1-0 (90%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:lightning: 10-0-0 (100%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:script_magic: 10-0-0 (100%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:seith_magic: 9-1-0 (90%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:sensory_link: 9-1-0 (90%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:shadow_dragon_slayer: 8-2-0 (80%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:teleport: 1-9-0 (90%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:water: 8-2-0 (80%)
- arcaneguilds:arc_of_embodiment vs arcaneguilds:wind: 9-1-0 (90%)
- arcaneguilds:arc_of_time vs arcaneguilds:card_magic: 8-2-0 (80%)
- arcaneguilds:arc_of_time vs arcaneguilds:celestial_spirit: 10-0-0 (100%)
- arcaneguilds:arc_of_time vs arcaneguilds:earth: 10-0-0 (100%)
- arcaneguilds:arc_of_time vs arcaneguilds:edolas_staves: 10-0-0 (100%)
- arcaneguilds:arc_of_time vs arcaneguilds:guns_magic: 8-2-0 (80%)
- arcaneguilds:arc_of_time vs arcaneguilds:heavenly_body: 9-1-0 (90%)
- arcaneguilds:arc_of_time vs arcaneguilds:high_speed: 9-1-0 (90%)

## Every spell whose runtime cooldown rises (old → new)
| Spell | School | Old (t / s) | New floor (t / s) | Hold (t) | Reason |
| --- | --- | ---: | ---: | ---: | --- |
| `arcaneguilds:abyss_flare` | `demon` | 24t (1.20s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:adamantine_shield_bash` | `sword_magic` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:alegria_full_carnival` | `demon` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:alegria_full_final_laugh` | `demon` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:alegria_full_glee_bomb` | `demon` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:alegria_full_jester_s_dance` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:alegria_laughing_chains` | `demon` | 30t (1.50s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:altairis` | `heavenly_body` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:anchor_kata` | `gravity_sword` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 2 s; 3x hold (100t -> 300t) |
| `arcaneguilds:andromeda_star_chains` | `celestial_spirit` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:animal_soul_bird` | `animal_soul` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:animal_soul_bird_dive` | `animal_soul` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:animal_soul_burrow` | `animal_soul` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:animal_soul_cat_claw` | `animal_soul` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:animal_soul_penguin` | `animal_soul` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:animal_soul_penguin_slide` | `animal_soul` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:animal_soul_rabbit` | `animal_soul` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:animal_soul_rabbit_kick` | `animal_soul` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 2 s; 3x hold (30t -> 90t) |
| `arcaneguilds:apus_breeze_spin` | `celestial_spirit` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:aquarius_tidal_wave` | `celestial_spirit` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:aquarius_water_spiral` | `celestial_spirit` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:arc_of_embodiment_chain_beast` | `arc_of_embodiment` | 32t (1.60s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:arc_of_embodiment_gate_of_spears` | `arc_of_embodiment` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:arc_of_embodiment_golem_fist` | `arc_of_embodiment` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:arc_of_embodiment_labyrinth` | `arc_of_embodiment` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:arc_of_time_age` | `arc_of_time` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:arc_of_time_decay` | `arc_of_time` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:arc_of_time_rewind_strike` | `arc_of_time` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:arc_of_time_slow_field` | `arc_of_time` | 31t (1.55s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:arc_of_time_stop` | `arc_of_time` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:armadura_fairy_blade_rain` | `sword_magic` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:armadura_fairy_glow_charge` | `sword_magic` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:armadura_fairy_twin_swords` | `sword_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:armor_black_wing_moon_flash` | `sword_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:arms` | `sky_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:ataraxia_calm_thrust` | `sword_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:ataraxia_quiet_rain` | `sword_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:badger_dig_slash` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:badger_full_burrow_rush` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:badger_full_claw_flurry` | `beast` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:badger_full_earth_toss` | `beast` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:banshee_chill_mist` | `demon` | 25t (1.25s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:banshee_full_mourning_rain` | `demon` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:banshee_full_pale_bind` | `demon` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:banshee_full_shriek_wave` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:banshee_wail` | `demon` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:baryon_formation` | `seith_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:bat_full_blood_bite` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:bat_full_sonic_wave` | `animal_soul` | 30t (1.50s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:bat_full_swarm` | `animal_soul` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:beast_arm_bear` | `beast` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:beast_arm_black_bull` | `beast` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:beast_arm_claw` | `beast` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:beast_arm_horn_charge` | `beast` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:beast_arm_jet_black_sword` | `beast` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:beast_arm_pounce` | `beast` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:beast_arm_scale_bull` | `beast` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:beast_arm_shell` | `beast` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:beast_arm_stone_bull` | `beast` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:beast_arm_tail_sweep` | `beast` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:beast_soul_charge` | `beast` | 24t (1.20s) | **80t (4.00s)** | 10 | area floor 4 s |
| `arcaneguilds:beast_soul_rampage` | `beast` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:beast_soul_roar` | `beast` | 20t (1.00s) | **240t (12.00s)** | 80 | area floor 4 s; 3x hold (80t -> 240t) |
| `arcaneguilds:belcusas_the_golden_arm` | `arc_of_embodiment` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:benizakura_crimson_draw` | `sword_magic` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:bind_kata` | `gravity_sword` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:bison_full_ground_tremor` | `beast` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:bison_full_herd_charge` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:bison_full_horn_toss` | `beast` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:bison_stamp` | `beast` | 25t (1.25s) | **120t (6.00s)** | 8 | hold floor 6 s |
| `arcaneguilds:black_lightning_ball` | `lightning_god_slayer` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:black_lightning_cannon_120mm` | `lightning_god_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:black_wing_dive` | `sword_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:black_wing_moon_flash` | `sword_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:blue_fire` | `fire` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:boar_full_gore` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:boar_full_mud_wallow` | `beast` | 30t (1.50s) | **180t (9.00s)** | 60 | area floor 4 s; 3x hold (60t -> 180t) |
| `arcaneguilds:boar_full_root_up` | `beast` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:boar_full_stampede` | `beast` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:bolt_spear` | `lightning` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:boulder_throw` | `earth` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:brass_revolver_quick_six` | `guns_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:buckshot_pistol_spray` | `guns_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:burning_earth_dance` | `memory_make` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:caelum_beam` | `celestial_spirit` | 30t (1.50s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:caelum_blade` | `celestial_spirit` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:cancer_hair_spin` | `celestial_spirit` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:cancer_scissor_cut` | `celestial_spirit` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:capricorn_goat_kick` | `celestial_spirit` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:card_cinder_burst` | `card_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_ember_flick` | `card_magic` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:card_flame_fan` | `card_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_flare_deal` | `card_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:card_frost_deal` | `card_magic` | 25t (1.25s) | **150t (7.50s)** | 50 | area floor 4 s; 3x hold (50t -> 150t) |
| `arcaneguilds:card_full_house` | `card_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_gale_flick` | `card_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_grand_arcana` | `card_magic` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_gust_shuffle` | `card_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_icicle` | `card_magic` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 2 s; 3x hold (30t -> 90t) |
| `arcaneguilds:card_lovers` | `card_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:card_magic_bind` | `card_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:card_magic_mirror_card` | `card_magic` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 2 s; 3x hold (30t -> 90t) |
| `arcaneguilds:card_night_veil` | `card_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_prayers_fountain` | `card_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_rain_scatter` | `card_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_random_throwing` | `card_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_royal_flush` | `card_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:card_sleep` | `card_magic` | 25t (1.25s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:card_splash_deal` | `card_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_squall_cut` | `card_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:card_star_scatter` | `card_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_starlight_hand` | `card_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:card_static_draw` | `card_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:card_storm` | `card_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_summon_lightning` | `card_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_sunflare` | `card_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_thunderbolts_fate` | `card_magic` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_tidal_pull` | `card_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_tide_deal` | `card_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:card_tower_fall` | `card_magic` | 30t (1.50s) | **120t (6.00s)** | 10 | hold floor 6 s |
| `arcaneguilds:card_wind_edge` | `card_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:card_world_deal` | `card_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:cassiopeia_starlight_rain` | `celestial_spirit` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:cinder_pistol_cinder_round` | `guns_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:cinder_pistol_flash_powder` | `guns_magic` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:clear_heart_crimson_sakura` | `sword_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:clear_heart_twin_blade_dance` | `sword_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:corvus_feather_storm` | `celestial_spirit` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:crab_full_bubble_spray` | `animal_soul` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:crab_full_snap_rush` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:crab_pinch` | `animal_soul` | 35t (1.75s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:crash` | `crash` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:crash_breaker` | `crash` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:crash_collapse` | `crash` | 29t (1.45s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:crash_fist` | `crash` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:crash_fracture_field` | `crash` | 27t (1.35s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:crash_quake_step` | `crash` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:crash_rupture` | `crash` | 26t (1.30s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:crash_shatter_shot` | `crash` | 26t (1.30s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:crash_splinter` | `crash` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:crash_wave` | `crash` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:crimson_lotus_exploding_flame_blade` | `fire_dragon_slayer` | 31t (1.55s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:crimson_lotus_fire_dragons_fist` | `fire_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:croc_full_death_roll` | `beast` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:croc_full_swamp_lunge` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:croc_full_tail_sweep` | `beast` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:croc_jaw_snap` | `beast` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:crumble` | `seith_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:crush_kata` | `gravity_sword` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:crux_search` | `celestial_spirit` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:crux_southern_cross` | `celestial_spirit` | 30t (1.50s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:cyclone_snare` | `wind` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:cygnus_swan_wing` | `celestial_spirit` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:dark_ecriture_death` | `script_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:dark_ecriture_destruction` | `script_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:dark_ecriture_doom` | `script_magic` | 24t (1.20s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:dark_ecriture_fear` | `script_magic` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 2 s; 3x hold (100t -> 300t) |
| `arcaneguilds:dark_ecriture_pain` | `script_magic` | 20t (1.00s) | **135t (6.75s)** | 45 | single-target floor 2 s; 3x hold (45t -> 135t) |
| `arcaneguilds:dark_ecriture_ruin` | `script_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:dark_ecriture_silence` | `script_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:dark_ecriture_sleep` | `script_magic` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 2 s; 3x hold (100t -> 300t) |
| `arcaneguilds:dark_ecriture_slow` | `script_magic` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:dark_ecriture_suffering` | `script_magic` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:dark_pulse` | `demon` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:darkness_stream` | `demon` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 2 s; 3x hold (30t -> 90t) |
| `arcaneguilds:darkness_wave` | `demon` | 20t (1.00s) | **100t (5.00s)** | 30 | area floor 4 s; 3x hold (30t -> 90t); hard-to-dodge + high damage |
| `arcaneguilds:deer_antler_rush` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:deer_full_forest_leap` | `animal_soul` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:deer_full_hoof_kick` | `animal_soul` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:deer_full_wind_trail` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:delphinus_wave_leap` | `celestial_spirit` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:demon_blast` | `demon` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:demon_grip` | `demon` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:demonic_chains` | `demon` | 25t (1.25s) | **300t (15.00s)** | 100 | hold floor 6 s; 3x hold (100t -> 300t) |
| `arcaneguilds:direct_line_blink_strike` | `teleport` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 2 s; 3x hold (100t -> 300t) |
| `arcaneguilds:direct_line_doorway` | `teleport` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:direct_line_escape` | `teleport` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:direct_line_pitfall` | `teleport` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:direct_line_scatter` | `teleport` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:direct_line_swap` | `teleport` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:doll_volley` | `seith_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:dolphin_full_bubble_ring` | `animal_soul` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:dolphin_full_echo_blast` | `animal_soul` | 30t (1.50s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:dolphin_full_tidal_leap` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:dolphin_sonar` | `animal_soul` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:dolphin_tail_splash` | `animal_soul` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:double_lucy_kick` | `celestial_spirit` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:downdraft` | `wind` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:draco_star_breath` | `celestial_spirit` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:duck_full_feather_toss` | `animal_soul` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:duck_full_pond_dive` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:duck_full_quack_wave` | `animal_soul` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:duck_wing_flap` | `animal_soul` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:earth_wave` | `celestial_spirit` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:eclipse_dive` | `demon` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:ember_carbine_ember_round` | `guns_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:ember_carbine_flare_shot` | `guns_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:ember_whip` | `fire` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:embodied_beast` | `arc_of_embodiment` | 32t (1.60s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:emera_baram` | `wind` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:evil_explosion` | `demon` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:evil_spark` | `demon` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:explosion_cards` | `card_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:explosion_shot` | `guns_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:falcon_heavenward` | `high_speed` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:figure_eyes` | `seith_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:fire_blast` | `fire` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:fire_dragons_claw` | `fire_dragon_slayer` | 28t (1.40s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:fire_dragons_crushing_fang` | `fire_dragon_slayer` | 24t (1.20s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:fire_dragons_flame_elbow` | `fire_dragon_slayer` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:fire_dragons_freestyle` | `fire_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:fire_dragons_grip_strike` | `fire_dragon_slayer` | 26t (1.30s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:fire_dragons_iron_fist` | `fire_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:fire_dragons_roar` | `fire_dragon_slayer` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:fire_dragons_sword_horn` | `fire_dragon_slayer` | 28t (1.40s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:fire_dragons_wing_attack` | `fire_dragon_slayer` | 24t (1.20s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:fire_gods_ash_rain` | `fire_god_slayer` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:fire_gods_bellow` | `fire_god_slayer` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:fire_gods_black_claw` | `fire_god_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:fire_gods_black_spiral` | `fire_god_slayer` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:fire_gods_burning_fang` | `fire_god_slayer` | 25t (1.25s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:fire_gods_cinder_dive` | `fire_god_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:fire_gods_funeral_pyre` | `fire_god_slayer` | 24t (1.20s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:fire_gods_kagutsuchi` | `fire_god_slayer` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:fire_gods_scythe` | `fire_god_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:fire_gods_supper` | `fire_god_slayer` | 20t (1.00s) | **120t (6.00s)** | 20 | hold floor 6 s |
| `arcaneguilds:fire_pillar` | `fire` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:firewall_sweep` | `fire` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:fish_full_bubble_pop` | `animal_soul` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:fish_full_fin_slice` | `animal_soul` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:fish_full_stream_dash` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:fish_splash_dart` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:five_layered_sacred_song` | `edolas_staves` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:flame_coil` | `fire` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:flame_empress_blaze_cleave` | `sword_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:flash_forward` | `arc_of_time` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:fleuve_detoiles` | `celestial_spirit` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:forest_vulcan_full_root_snare` | `beast` | 30t (1.50s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:forest_vulcan_full_timber_fall` | `beast` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:forest_vulcan_full_wild_howl` | `beast` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:forest_vulcan_tree_slam` | `beast` | 30t (1.50s) | **120t (6.00s)** | 8 | hold floor 6 s |
| `arcaneguilds:fornax_hearth_spark` | `celestial_spirit` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:fox_full_nine_flames` | `animal_soul` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:fox_full_phantom_fox` | `animal_soul` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:fox_full_spirit_pounce` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:fox_illusion` | `animal_soul` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:fox_impact` | `animal_soul` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:freeze_round` | `guns_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:frog_full_big_leap` | `animal_soul` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:frog_full_croak_wave` | `animal_soul` | 25t (1.25s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:frost_repeater_frost_spray` | `guns_magic` | 25t (1.25s) | **90t (4.50s)** | 30 | area floor 4 s; 3x hold (30t -> 90t) |
| `arcaneguilds:frost_repeater_ice_lock_round` | `guns_magic` | 33t (1.65s) | **120t (6.00s)** | 20 | hold floor 6 s |
| `arcaneguilds:frozen_earth_rendition` | `memory_make` | 28t (1.40s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:gale_lance` | `wind` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:gale_rifle_wind_piercer` | `guns_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:gargoyle_dive_crash` | `demon` | 30t (1.50s) | **120t (6.00s)** | 8 | hold floor 6 s |
| `arcaneguilds:gargoyle_full_granite_fist` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:gargoyle_full_rubble_storm` | `demon` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:gargoyle_full_spire_drop` | `demon` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:gemini_twin_strike` | `celestial_spirit` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:ghosts_of_brittia` | `arc_of_embodiment` | 25t (1.25s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:ghoul_chill_claw` | `demon` | 25t (1.25s) | **90t (4.50s)** | 30 | single-target floor 2 s; 3x hold (30t -> 90t) |
| `arcaneguilds:ghoul_full_bone_toss` | `demon` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:ghoul_full_crypt_swipe` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:ghoul_full_dread_gaze` | `demon` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:giant_clap` | `titan` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:giant_fist` | `titan` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:giant_grip` | `titan` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:giant_ground_pound` | `titan` | 23t (1.15s) | **80t (4.00s)** | 20 | area floor 4 s |
| `arcaneguilds:giant_hammer_fist` | `titan` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:giant_knuckle_rain` | `titan` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:giant_palm` | `titan` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:giant_pebble_flick` | `titan` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:giant_shadow` | `titan` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:giant_shoulder_charge` | `titan` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:giant_stomp` | `titan` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:giants_de_malevo_lance` | `sword_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:glacier_lance_cold_sight` | `guns_magic` | 25t (1.25s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:glacier_lance_frozen_rain` | `guns_magic` | 25t (1.25s) | **90t (4.50s)** | 30 | area floor 4 s; 3x hold (30t -> 90t) |
| `arcaneguilds:glacier_lance_glacier_lance` | `guns_magic` | 30t (1.50s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:glittering_ice` | `ice_devil_slayer` | 27t (1.35s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:goat_full_cliff_leap` | `beast` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:goat_full_ram_charge` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:goat_full_rock_kick` | `beast` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:goat_horn_butt` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:goblin_full_club_smash` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:goblin_full_pack_rush` | `demon` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:goblin_full_scrap_toss` | `demon` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:goblin_sneak_bite` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:gorgon_full_coil_crush` | `demon` | 30t (1.50s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:gorgon_full_medusa_eye` | `demon` | 30t (1.50s) | **120t (6.00s)** | 14 | hold floor 6 s |
| `arcaneguilds:gorgon_full_petrify_wave` | `demon` | 25t (1.25s) | **180t (9.00s)** | 60 | area floor 4 s; 3x hold (60t -> 180t) |
| `arcaneguilds:gorgon_full_snake_pit` | `demon` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:gorgon_serpent_hair` | `demon` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:gorilla_full_jungle_slam` | `beast` | 30t (1.50s) | **120t (6.00s)** | 8 | hold floor 6 s |
| `arcaneguilds:gorilla_full_knuckle_rush` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:gorilla_full_rock_hurl` | `beast` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:gorilla_grapple` | `beast` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:grand_chariot` | `heavenly_body` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:gravity_change` | `gravity_sword` | 20t (1.00s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:gravity_well` | `gravity_sword` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:gremlin_full_jinx_bolt` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:gremlin_full_static_hop` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:gremlin_full_wire_snap` | `demon` | 35t (1.75s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:gremlin_spark_pinch` | `demon` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:griffin_full_feather_rain` | `animal_soul` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:griffin_full_storm_talons` | `animal_soul` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:griffin_full_sun_screech` | `animal_soul` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:griffin_wing_gale` | `animal_soul` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:ground_shattering_wave` | `edolas_staves` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:grus_wing_slice` | `celestial_spirit` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:halphas_full_black_gale` | `demon` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:halphas_full_eclipse_talon` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:halphas_full_raven_storm` | `demon` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:halphas_night_veil` | `demon` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:halphas_shadow_dive` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:hawk_full_dive_strike` | `animal_soul` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:hawk_full_feather_rain` | `animal_soul` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:hawk_full_gale_wing` | `animal_soul` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:hawk_sharp_eye` | `animal_soul` | 30t (1.50s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:hawk_swoop` | `animal_soul` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:heart_kreuz_cross_cut` | `sword_magic` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:heat_haze` | `fire` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:heavenly_body_abyss_break` | `heavenly_body` | 24t (1.20s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:heavenly_body_bind_snake` | `heavenly_body` | 24t (1.20s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:heavenly_body_comet_rain` | `heavenly_body` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:heavenly_body_corona` | `heavenly_body` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:heavenly_body_eclipse` | `heavenly_body` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:heavenly_body_jiu_leixing` | `heavenly_body` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:heavenly_body_orbit` | `heavenly_body` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:heavenly_body_sema` | `heavenly_body` | 24t (1.20s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:heavenly_body_shooting_star` | `heavenly_body` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:heavenly_body_singularity` | `heavenly_body` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:heavenly_body_star_lance` | `heavenly_body` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:heavenly_gods_boreas` | `sky_god_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:heavenly_gods_dance` | `sky_god_slayer` | 26t (1.30s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:heavens_wheel_blumenblatt` | `sword_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:heavens_wheel_circle_sword` | `sword_magic` | 24t (1.20s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:heavens_wheel_pentagram_sword` | `sword_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:heavens_wheel_sword_storm` | `sword_magic` | 26t (1.30s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:heavy_draw` | `gravity_sword` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:hell_lance` | `demon` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:hellhound_full_cinder_maw` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:hellhound_full_ember_trail` | `demon` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:hellhound_full_flame_pack` | `demon` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:hellhound_howl` | `demon` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:hidden_fire_form_crimson_lotus_phoenix_blade` | `fire_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:high_speed_comet_drop` | `high_speed` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:high_speed_cross_dash` | `high_speed` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:high_speed_gale_strike` | `high_speed` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:high_speed_kick_barrage` | `high_speed` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:high_speed_relay_rush` | `high_speed` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:high_speed_rush` | `high_speed` | 20t (1.00s) | **80t (4.00s)** | 10 | area floor 4 s |
| `arcaneguilds:high_speed_shock_step` | `high_speed` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:high_speed_sonic_heel` | `high_speed` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:high_speed_whirlwind_kick` | `high_speed` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:holy_nova` | `white_dragon_slayer` | 27t (1.35s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:holy_ray` | `white_dragon_slayer` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:homing_shot` | `guns_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:horologium_chime` | `celestial_spirit` | 25t (1.25s) | **120t (6.00s)** | 10 | hold floor 6 s |
| `arcaneguilds:human_possession` | `seith_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:hunter_rifle_hawk_shot` | `guns_magic` | 30t (1.50s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:hunter_rifle_trail_snare` | `guns_magic` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:hydra_fang_snap` | `celestial_spirit` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:hydra_venom_spray` | `celestial_spirit` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:hyena_full_bone_crunch` | `beast` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:hyena_full_cackle_wave` | `beast` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:hyena_full_pack_lunge` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:hyena_snap_bite` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:ice_devils_black_ice_lance` | `ice_devil_slayer` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:ice_devils_cold_grip` | `ice_devil_slayer` | 32t (1.60s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:ice_devils_frost_fang` | `ice_devil_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:ice_devils_frozen_field` | `ice_devil_slayer` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:ice_devils_rage` | `ice_devil_slayer` | 20t (1.00s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:ice_devils_rime_rain` | `ice_devil_slayer` | 31t (1.55s) | **105t (5.25s)** | 35 | area floor 4 s; 3x hold (35t -> 105t) |
| `arcaneguilds:ice_devils_zeroth_destruction_bow` | `ice_devil_slayer` | 27t (1.35s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:ice_devils_zeroth_destruction_fist` | `ice_devil_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:ice_devils_zeroth_long_sword` | `ice_devil_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:ice_devils_zeroth_spear` | `ice_devil_slayer` | 28t (1.40s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:ice_make_battle_axe` | `ice_make` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:ice_make_cold_excalibur` | `ice_make` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:ice_make_eagle` | `ice_make` | 20t (1.00s) | **60t (3.00s)** | 20 | single-target floor 2 s; 3x hold (20t -> 60t) |
| `arcaneguilds:ice_make_hammer` | `ice_make` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:ice_make_ice_geyser` | `ice_make` | 20t (1.00s) | **80t (4.00s)** | 20 | area floor 4 s |
| `arcaneguilds:ice_make_ice_impact` | `ice_make` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:ice_make_lance` | `ice_make` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:ice_make_prison` | `ice_make` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:ice_make_snow_dragon` | `ice_make` | 20t (1.00s) | **80t (4.00s)** | 20 | area floor 4 s |
| `arcaneguilds:ice_make_super_freeze_arrow` | `ice_make` | 22t (1.10s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:icicle` | `card_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:illusion_magic` | `edolas_staves` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:imp_full_hex_bolt` | `demon` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:imp_full_mischief_swarm` | `demon` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:imp_full_pitchfork_rush` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:imp_full_prank_blast` | `demon` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:imp_spark_hop` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:infinite_sphere` | `arc_of_time` | 32t (1.60s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:iron_crusher_ground_break` | `sword_magic` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:iron_dragons_chain` | `iron_dragon_slayer` | 35t (1.75s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:iron_dragons_club` | `iron_dragon_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:iron_dragons_drill` | `iron_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:iron_dragons_hard_fist` | `iron_dragon_slayer` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:iron_dragons_lance` | `iron_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:iron_dragons_lance_demon_logs` | `iron_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:iron_dragons_roar` | `iron_dragon_slayer` | 26t (1.30s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:iron_dragons_scrap_rain` | `iron_dragon_slayer` | 29t (1.45s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:iron_dragons_sword` | `iron_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:iron_maiden` | `arc_of_embodiment` | 32t (1.60s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:iron_pistol_snap_shot` | `guns_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:iron_rock_fist` | `earth` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:iron_rock_powder_explosion` | `earth` | 24t (1.20s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:iron_rock_spikes` | `earth` | 20t (1.00s) | **120t (6.00s)** | 26 | hold floor 6 s |
| `arcaneguilds:iron_rock_wall_continuous_formation` | `earth` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:iron_shadow_dragons_club` | `iron_dragon_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:iron_shadow_dragons_roar` | `iron_dragon_slayer` | 26t (1.30s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:iron_shadow_dragons_shade_lance` | `iron_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:iron_shadow_dragons_sinking_blade` | `iron_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_embodiment_architects_grasp` | `arc_of_embodiment` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_embodiment_brass_sentinels` | `arc_of_embodiment` | 16t (0.80s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_embodiment_cast_iron_ring` | `arc_of_embodiment` | 34t (1.70s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:item_arc_of_embodiment_engraved_bastion` | `arc_of_embodiment` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_embodiment_figure_charge` | `arc_of_embodiment` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_embodiment_golden_imprint` | `arc_of_embodiment` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_embodiment_imagined_citadel` | `arc_of_embodiment` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_embodiment_moulded_talons` | `arc_of_embodiment` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_embodiment_seal_bound_beast` | `arc_of_embodiment` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_embodiment_sketched_fist` | `arc_of_embodiment` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_embodiment_unwritten_colossus` | `arc_of_embodiment` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_time_borrowed_beat` | `arc_of_time` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_time_closing_epoch` | `arc_of_time` | 18t (0.90s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_arc_of_time_counterclockwise` | `arc_of_time` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_time_dial_reset` | `arc_of_time` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_time_falling_sand` | `arc_of_time` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_time_frozen_chime` | `arc_of_time` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_time_lost_hour` | `arc_of_time` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_time_pendulum_snare` | `arc_of_time` | 34t (1.70s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:item_arc_of_time_repeating_moment` | `arc_of_time` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_time_stolen_tick` | `arc_of_time` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_arc_of_time_timekeepers_mark` | `arc_of_time` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_crash_aftershock_fists` | `crash` | 23t (1.15s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_crash_bracer_break` | `crash` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_crash_breakers_cross` | `crash` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_crash_casting_fracture` | `crash` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_crash_complete_fracture` | `crash` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_crash_faultline_punch` | `crash` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_crash_fracture_echo` | `crash` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_crash_hairline_fracture` | `crash` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_crash_impact_knuckle` | `crash` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_crash_magic_rebound` | `crash` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_crash_maul_crash` | `crash` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_earth_basalt_litany` | `earth` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_earth_bead_circle` | `earth` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_earth_earthen_sanctuary` | `earth` | 19t (0.95s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_earth_granite_flick` | `earth` | 21t (1.05s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_earth_iron_bead_barrage` | `earth` | 18t (0.90s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_earth_last_bead` | `earth` | 16t (0.80s) | **120t (6.00s)** | 26 | hold floor 6 s |
| `arcaneguilds:item_earth_masons_tap` | `earth` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_earth_quarry_shock` | `earth` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_earth_slate_shards` | `earth` | 18t (0.90s) | **120t (6.00s)** | 26 | hold floor 6 s |
| `arcaneguilds:item_earth_stonefall_verse` | `earth` | 19t (0.95s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_edolas_staves_array_overload` | `edolas_staves` | 17t (0.85s) | **90t (4.50s)** | 30 | single-target floor 2 s; 3x hold (30t -> 90t) |
| `arcaneguilds:item_edolas_staves_circle_intercept` | `edolas_staves` | 19t (0.95s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_edolas_staves_false_horizon` | `edolas_staves` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_edolas_staves_fivefold_convergence` | `edolas_staves` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_edolas_staves_fork_pulse` | `edolas_staves` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_edolas_staves_lacrima_choir` | `edolas_staves` | 16t (0.80s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_edolas_staves_linked_circles` | `edolas_staves` | 27t (1.35s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_edolas_staves_mirage_pulse` | `edolas_staves` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_edolas_staves_reed_pulse` | `edolas_staves` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_edolas_staves_resonant_chord` | `edolas_staves` | 19t (0.95s) | **90t (4.50s)** | 30 | single-target floor 2 s; 3x hold (30t -> 90t) |
| `arcaneguilds:item_edolas_staves_spiral_array` | `edolas_staves` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_edolas_staves_twin_resonance` | `edolas_staves` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 2 s; 3x hold (30t -> 90t) |
| `arcaneguilds:item_fire_bellows_punch` | `fire` | 16t (0.80s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_braziers_last_coal` | `fire` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_burner_screen` | `fire` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_fire_cinder_fan` | `fire` | 16t (0.80s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_dragon_slayer_burning_backfist` | `fire_dragon_slayer` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_dragon_slayer_dragonfire_cross` | `fire_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_dragon_slayer_firewyrm_pounce` | `fire_dragon_slayer` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_dragon_slayer_flamewing_rush` | `fire_dragon_slayer` | 27t (1.35s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:item_fire_dragon_slayer_flare_fang` | `fire_dragon_slayer` | 24t (1.20s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:item_fire_dragon_slayer_furnace_kicker` | `fire_dragon_slayer` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_dragon_slayer_kiln_claw` | `fire_dragon_slayer` | 27t (1.35s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_dragon_slayer_ruby_scale_burst` | `fire_dragon_slayer` | 22t (1.10s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:item_fire_dragon_slayer_scarlet_afterburn` | `fire_dragon_slayer` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_dragon_slayer_scarlet_furnace_slash` | `fire_dragon_slayer` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_dragon_slayer_scorchwheel` | `fire_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_dragon_slayer_soot_fang` | `fire_dragon_slayer` | 33t (1.65s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_ember_knuckle` | `fire` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:item_fire_flint_spark` | `fire` | 21t (1.05s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_fire_god_slayer_black_flame_offering` | `fire_god_slayer` | 23t (1.15s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_fire_god_slayer_charred_needle` | `fire_god_slayer` | 32t (1.60s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_god_slayer_crown_of_soot` | `fire_god_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_god_slayer_dying_censer` | `fire_god_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_god_slayer_incense_pyre` | `fire_god_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_god_slayer_obsidian_pyre` | `fire_god_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_god_slayer_onyx_fang` | `fire_god_slayer` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_god_slayer_sable_spark` | `fire_god_slayer` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_god_slayer_shrine_pyre` | `fire_god_slayer` | 18t (0.90s) | **120t (6.00s)** | 20 | hold floor 6 s |
| `arcaneguilds:item_fire_god_slayer_sootfall_ring` | `fire_god_slayer` | 29t (1.45s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_fire_god_slayer_toll_of_ash` | `fire_god_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_iridescent_firewheel` | `fire` | 17t (0.85s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_fire_lantern_flare` | `fire` | 24t (1.20s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_fire_prismflare` | `fire` | 17t (0.85s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_fire_violet_emberfall` | `fire` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_fire_violet_furnace` | `fire` | 17t (0.85s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_fire_wicklash` | `fire` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_gravity_sword_anchored_point` | `gravity_sword` | 22t (1.10s) | **300t (15.00s)** | 100 | single-target floor 2 s; 3x hold (100t -> 300t) |
| `arcaneguilds:item_gravity_sword_archenemy_deep_draw` | `gravity_sword` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_gravity_sword_archenemy_falling_crescent` | `gravity_sword` | 17t (0.85s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_gravity_sword_archenemy_held_horizon` | `gravity_sword` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_gravity_sword_archenemy_severed_gravity` | `gravity_sword` | 19t (0.95s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_gravity_sword_downforce_guard` | `gravity_sword` | 14t (0.70s) | **20t (1.00s)** | 0 | poke floor 1 s |
| `arcaneguilds:item_gravity_sword_drawn_weight` | `gravity_sword` | 18t (0.90s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_gravity_sword_falling_edge` | `gravity_sword` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_gravity_sword_lodestone_sweep` | `gravity_sword` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_gravity_sword_scabbard_check` | `gravity_sword` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_gravity_sword_sealed_draw` | `gravity_sword` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_gravity_sword_weighted_draw` | `gravity_sword` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_heavenly_body_aphelion_flash` | `heavenly_body` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_heavenly_body_comet_trail` | `heavenly_body` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_heavenly_body_conjunction_beam` | `heavenly_body` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_heavenly_body_dark_starfall` | `heavenly_body` | 18t (0.90s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_heavenly_body_first_star` | `heavenly_body` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_heavenly_body_meridian_ray` | `heavenly_body` | 22t (1.10s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_heavenly_body_orrery_orbit` | `heavenly_body` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_heavenly_body_perihelion_lance` | `heavenly_body` | 16t (0.80s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_heavenly_body_seven_star_meridian` | `heavenly_body` | 16t (0.80s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_heavenly_body_zenith_sweep` | `heavenly_body` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_high_speed_baton_pass` | `high_speed` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_high_speed_corner_cut` | `high_speed` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_high_speed_cutback` | `high_speed` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_high_speed_flying_start` | `high_speed` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_high_speed_lead_change` | `high_speed` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_high_speed_photo_finish` | `high_speed` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_high_speed_pursuit_lap` | `high_speed` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_high_speed_quick_heel` | `high_speed` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_high_speed_relay_feint` | `high_speed` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_high_speed_spike_launch` | `high_speed` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_high_speed_split_second` | `high_speed` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_high_speed_stride_check` | `high_speed` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_ice_devil_slayer_absolute_rime` | `ice_devil_slayer` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_ice_devil_slayer_banishment_frost` | `ice_devil_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_ice_devil_slayer_exorcists_slice` | `ice_devil_slayer` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_ice_devil_slayer_frostbound_exorcism` | `ice_devil_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_ice_devil_slayer_frozen_rune_lance` | `ice_devil_slayer` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_ice_devil_slayer_glacial_seal` | `ice_devil_slayer` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_ice_devil_slayer_hoarfrost_cut` | `ice_devil_slayer` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_ice_devil_slayer_pale_devils_fang` | `ice_devil_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_ice_devil_slayer_pale_edge_sweep` | `ice_devil_slayer` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_ice_devil_slayer_rime_incision` | `ice_devil_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_ice_devil_slayer_tablet_of_rime` | `ice_devil_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_iron_dragon_slayer_barbed_iron_club` | `iron_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_iron_dragon_slayer_chain_lash` | `iron_dragon_slayer` | 33t (1.65s) | **120t (6.00s)** | 26 | hold floor 6 s |
| `arcaneguilds:item_iron_dragon_slayer_forged_harpoon` | `iron_dragon_slayer` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_iron_dragon_slayer_ironjaw_hammer` | `iron_dragon_slayer` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_iron_dragon_slayer_ironjaw_strike` | `iron_dragon_slayer` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_iron_dragon_slayer_steel_scale_blade` | `iron_dragon_slayer` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_iron_dragon_slayer_steel_scale_rampart` | `iron_dragon_slayer` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_iron_dragon_slayer_tempered_fangs` | `iron_dragon_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_iron_dragon_slayer_tempered_needle_volley` | `iron_dragon_slayer` | 38t (1.90s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:item_iron_dragon_slayer_token_spike` | `iron_dragon_slayer` | 21t (1.05s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_coil_arc` | `lightning` | 21t (1.05s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_coil_snap` | `lightning` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_lightning_copper_spark` | `lightning` | 21t (1.05s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_lightning_dragon_slayer_channelled_fang` | `lightning_dragon_slayer` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_dragon_slayer_conductors_pounce` | `lightning_dragon_slayer` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_dragon_slayer_copper_fang` | `lightning_dragon_slayer` | 27t (1.35s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_dragon_slayer_current_bite` | `lightning_dragon_slayer` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_dragon_slayer_dragon_channel` | `lightning_dragon_slayer` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_dragon_slayer_fulgurite_spark` | `lightning_dragon_slayer` | 31t (1.55s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_dragon_slayer_hornstrike` | `lightning_dragon_slayer` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_dragon_slayer_red_current_fang` | `lightning_dragon_slayer` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_dragon_slayer_rolling_static` | `lightning_dragon_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_dragon_slayer_serpentine_bolt` | `lightning_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_dragon_slayer_surgeclaw_reversal` | `lightning_dragon_slayer` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_dragon_slayer_thundercoil_roar` | `lightning_dragon_slayer` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_forked_strike` | `lightning` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:item_lightning_god_slayer_black_circuit_break` | `lightning_god_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_god_slayer_black_copper_spark` | `lightning_god_slayer` | 34t (1.70s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_god_slayer_black_static_barrage` | `lightning_god_slayer` | 25t (1.25s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_god_slayer_grounded_oath` | `lightning_god_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_god_slayer_insulator_break` | `lightning_god_slayer` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_god_slayer_ionised_shrine` | `lightning_god_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_god_slayer_obsidian_conduit` | `lightning_god_slayer` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_god_slayer_obsidian_thunderhead` | `lightning_god_slayer` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_god_slayer_shrine_arc` | `lightning_god_slayer` | 22t (1.10s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_god_slayer_temple_thunderbolt` | `lightning_god_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_lightning_god_slayer_thunder_shrine_salvo` | `lightning_god_slayer` | 20t (1.00s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_live_circuit` | `lightning` | 19t (0.95s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_pulse_grounding` | `lightning` | 19t (0.95s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_lightning_relay_bolt` | `lightning` | 19t (0.95s) | **20t (1.00s)** | 0 | poke floor 1 s |
| `arcaneguilds:item_lightning_relay_convergence` | `lightning` | 16t (0.80s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:item_lightning_relay_discharge` | `lightning` | 17t (0.85s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_lightning_static_feedback` | `lightning` | 19t (0.95s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_lightning_storm_channel` | `lightning` | 16t (0.80s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_thunder_resonance` | `lightning` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_memory_make_memory_make_burning_refrain` | `memory_make` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_memory_make_memory_make_constellation_recall` | `memory_make` | 27t (1.35s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_memory_make_memory_make_flash_note` | `memory_make` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_memory_make_memory_make_kept_spark` | `memory_make` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_memory_make_memory_make_last_recollection` | `memory_make` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_memory_make_memory_make_layered_echo` | `memory_make` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_memory_make_memory_make_mirror_recall` | `memory_make` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_memory_make_memory_make_palimpsest_wave` | `memory_make` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_memory_make_memory_make_reflected_thought` | `memory_make` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_memory_make_memory_make_unforgotten_flame` | `memory_make` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_memory_make_memory_make_winter_memory` | `memory_make` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_poison_dragon_slayer_coiled_venom` | `poison_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_poison_dragon_slayer_corrosive_coil` | `poison_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_poison_dragon_slayer_flask_spill` | `poison_dragon_slayer` | 32t (1.60s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_poison_dragon_slayer_fume_curtain` | `poison_dragon_slayer` | 27t (1.35s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_poison_dragon_slayer_lacrima_venom_fang` | `poison_dragon_slayer` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_poison_dragon_slayer_serpent_cloudburst` | `poison_dragon_slayer` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_poison_dragon_slayer_sheathed_fang` | `poison_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_poison_dragon_slayer_spitting_claw` | `poison_dragon_slayer` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_poison_dragon_slayer_toxin_rake` | `poison_dragon_slayer` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_poison_dragon_slayer_toxin_resonance` | `poison_dragon_slayer` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_poison_dragon_slayer_venom_coil` | `poison_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_poison_dragon_slayer_venom_prick` | `poison_dragon_slayer` | 33t (1.65s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_script_magic_dark_ecriture_binding_point` | `script_magic` | 24t (1.20s) | **300t (15.00s)** | 100 | hold floor 6 s; 3x hold (100t -> 300t) |
| `arcaneguilds:item_script_magic_dark_ecriture_blot` | `script_magic` | 21t (1.05s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_script_magic_dark_ecriture_dark_margin` | `script_magic` | 18t (0.90s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:item_script_magic_dark_ecriture_erasure` | `script_magic` | 19t (0.95s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_script_magic_dark_ecriture_etched_lunge` | `script_magic` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_script_magic_dark_ecriture_redaction` | `script_magic` | 19t (0.95s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_script_magic_dark_ecriture_score` | `script_magic` | 22t (1.10s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_script_magic_dark_ecriture_smudge` | `script_magic` | 23t (1.15s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:item_script_magic_dark_ecriture_steel_margin` | `script_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:item_script_magic_jutsu_shiki_boundary_seal` | `script_magic` | 22t (1.10s) | **300t (15.00s)** | 100 | single-target floor 2 s; 3x hold (100t -> 300t) |
| `arcaneguilds:item_script_magic_jutsu_shiki_closed_clause` | `script_magic` | 19t (0.95s) | **135t (6.75s)** | 45 | single-target floor 2 s; 3x hold (45t -> 135t) |
| `arcaneguilds:item_script_magic_jutsu_shiki_final_clause` | `script_magic` | 18t (0.90s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:item_seith_magic_doll_encirclement` | `seith_magic` | 18t (0.90s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_seith_magic_fivefold_volley` | `seith_magic` | 18t (0.90s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_seith_magic_mask_phalanx` | `seith_magic` | 22t (1.10s) | **90t (4.50s)** | 30 | single-target floor 2 s; 3x hold (30t -> 90t) |
| `arcaneguilds:item_seith_magic_orbit_crossfire` | `seith_magic` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_seith_magic_orbit_reversal` | `seith_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_seith_magic_pinwheel_formation` | `seith_magic` | 18t (0.90s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:item_seith_magic_ring_formation` | `seith_magic` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_seith_magic_spool_lash` | `seith_magic` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_seith_magic_totem_interpose` | `seith_magic` | 19t (0.95s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:item_seith_magic_totem_tap` | `seith_magic` | 23t (1.15s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_seith_magic_twin_spool_guard` | `seith_magic` | 19t (0.95s) | **20t (1.00s)** | 0 | poke floor 1 s |
| `arcaneguilds:item_sensory_link_gilded_chorus` | `sensory_link` | 19t (0.95s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_sensory_link_gilded_spindle` | `sensory_link` | 18t (0.90s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_sensory_link_linked_reprieve` | `sensory_link` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_sensory_link_maguilty_weave` | `sensory_link` | 19t (0.95s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_sensory_link_rebound_thread` | `sensory_link` | 21t (1.05s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_sensory_link_resonance_rain` | `sensory_link` | 23t (1.15s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_sensory_link_resonant_blades` | `sensory_link` | 19t (0.95s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_sensory_link_second_pulse` | `sensory_link` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_sensory_link_severed_signal` | `sensory_link` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_sensory_link_shared_echo` | `sensory_link` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_sensory_link_spun_ward` | `sensory_link` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_sensory_link_thread_prick` | `sensory_link` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_shadow_dragon_slayer_blackwing_slice` | `shadow_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_shadow_dragon_slayer_clasp_ambush` | `shadow_dragon_slayer` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_shadow_dragon_slayer_dusk_bind` | `shadow_dragon_slayer` | 26t (1.30s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:item_shadow_dragon_slayer_fade_step` | `shadow_dragon_slayer` | 36t (1.80s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:item_shadow_dragon_slayer_lacrima_eclipse_fang` | `shadow_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_shadow_dragon_slayer_lightless_roar` | `shadow_dragon_slayer` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_shadow_dragon_slayer_midnight_wings` | `shadow_dragon_slayer` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_shadow_dragon_slayer_shadowcoil_rush` | `shadow_dragon_slayer` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_shadow_dragon_slayer_sootglass_slash` | `shadow_dragon_slayer` | 33t (1.65s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_shadow_dragon_slayer_umbral_tail_sweep` | `shadow_dragon_slayer` | 36t (1.80s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_shadow_dragon_slayer_umbral_wing_rush` | `shadow_dragon_slayer` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_sky_dragon_slayer_azure_wing_sweep` | `sky_dragon_slayer` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_sky_dragon_slayer_chime_mending` | `sky_dragon_slayer` | 18t (0.90s) | **20t (1.00s)** | 0 | poke floor 1 s |
| `arcaneguilds:item_sky_dragon_slayer_clearwind_breath` | `sky_dragon_slayer` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_sky_dragon_slayer_dragons_uplift` | `sky_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_sky_dragon_slayer_feather_lift` | `sky_dragon_slayer` | 31t (1.55s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_sky_dragon_slayer_flute_wake` | `sky_dragon_slayer` | 37t (1.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_sky_dragon_slayer_kiteguard` | `sky_dragon_slayer` | 17t (0.85s) | **20t (1.00s)** | 0 | poke floor 1 s |
| `arcaneguilds:item_sky_dragon_slayer_restoring_draft` | `sky_dragon_slayer` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_sky_dragon_slayer_restoring_note` | `sky_dragon_slayer` | 36t (1.80s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_sky_dragon_slayer_sky_scale_blessing` | `sky_dragon_slayer` | 15t (0.75s) | **20t (1.00s)** | 0 | poke floor 1 s |
| `arcaneguilds:item_sky_dragon_slayer_skywake_burst` | `sky_dragon_slayer` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_sky_dragon_slayer_tailwind_pulse` | `sky_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_sky_god_slayer_black_feather_dart` | `sky_god_slayer` | 23t (1.15s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_sky_god_slayer_black_gale_benediction` | `sky_god_slayer` | 23t (1.15s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_sky_god_slayer_inkwind_slash` | `sky_god_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_sky_god_slayer_midnight_updraft` | `sky_god_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_sky_god_slayer_onyx_skyburst` | `sky_god_slayer` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_sky_god_slayer_shrine_dance` | `sky_god_slayer` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_sky_god_slayer_shrine_tempest` | `sky_god_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_sky_god_slayer_shrine_updraft` | `sky_god_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_sky_god_slayer_tempest_offering` | `sky_god_slayer` | 23t (1.15s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_solid_script_solid_script_cross_out` | `solid_script` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_solid_script_solid_script_double_line` | `solid_script` | 17t (0.85s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_solid_script_solid_script_edge` | `solid_script` | 18t (0.90s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_solid_script_solid_script_fold` | `solid_script` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_solid_script_solid_script_full_stop` | `solid_script` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_solid_script_solid_script_read_ahead` | `solid_script` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_solid_script_solid_script_scratch` | `solid_script` | 31t (1.55s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:item_solid_script_solid_script_seal` | `solid_script` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:item_solid_script_solid_script_splinter` | `solid_script` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_solid_script_solid_script_stamp` | `solid_script` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_solid_script_solid_script_stitch` | `solid_script` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_solid_script_solid_script_visor` | `solid_script` | 21t (1.05s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_teleport_blank_margin` | `teleport` | 19t (0.95s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_teleport_compass_reversal` | `teleport` | 21t (1.05s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:item_teleport_crossing_cut` | `teleport` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_teleport_map_fold` | `teleport` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_teleport_waystone_intercept` | `teleport` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_teleport_waystone_relay` | `teleport` | 17t (0.85s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_titan_braced_step` | `titan` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_titan_broad_guard` | `titan` | 18t (0.90s) | **20t (1.00s)** | 0 | poke floor 1 s |
| `arcaneguilds:item_titan_colossus_hold` | `titan` | 19t (0.95s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_titan_colossus_uppercut` | `titan` | 18t (0.90s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_titan_full_weight_stomp` | `titan` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_titan_heel_quake` | `titan` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_titan_oversized_hook` | `titan` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_titan_titan_knuckle` | `titan` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:item_titan_titans_double_fist` | `titan` | 18t (0.90s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:item_titan_titans_falling_palm` | `titan` | 19t (0.95s) | **20t (1.00s)** | 0 | poke floor 1 s |
| `arcaneguilds:item_titan_vambrace_hammer` | `titan` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:item_titan_wristband_punch` | `titan` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_water_backwater_catch` | `water` | 21t (1.05s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_water_breakwater_ring` | `water` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_water_cloudburst_needles` | `water` | 19t (0.95s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_water_dolls_downpour` | `water` | 15t (0.75s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_water_droplet_dart` | `water` | 21t (1.05s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_water_ebb_shears` | `water` | 18t (0.90s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_water_flood_veil` | `water` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_water_rainwoven_wings` | `water` | 19t (0.95s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_water_reed_current` | `water` | 21t (1.05s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_water_runoff_spiral` | `water` | 19t (0.95s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_water_shelter_from_the_rain` | `water` | 19t (0.95s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_water_undercurrent_lash` | `water` | 17t (0.85s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_white_dragon_slayer_bright_rake` | `white_dragon_slayer` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_white_dragon_slayer_chalk_fang` | `white_dragon_slayer` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_white_dragon_slayer_full_spectrum_roar` | `white_dragon_slayer` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_white_dragon_slayer_lacrima_stigma` | `white_dragon_slayer` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_white_dragon_slayer_marked_talon` | `white_dragon_slayer` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_white_dragon_slayer_prism_fang_ray` | `white_dragon_slayer` | 27t (1.35s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_white_dragon_slayer_radiant_nova` | `white_dragon_slayer` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_white_dragon_slayer_shard_halo` | `white_dragon_slayer` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_white_dragon_slayer_stigma_pounce` | `white_dragon_slayer` | 27t (1.35s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:item_white_dragon_slayer_sunlit_talon` | `white_dragon_slayer` | 27t (1.35s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_white_dragon_slayer_white_afterimage` | `white_dragon_slayer` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_white_dragon_slayer_white_dawn_fang` | `white_dragon_slayer` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_wind_chime_cut` | `wind` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_wind_crosswind_chime` | `wind` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_wind_cyclone_reap` | `wind` | 17t (0.85s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_wind_eye_of_the_scythe` | `wind` | 17t (0.85s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_wind_fan_shear` | `wind` | 16t (0.80s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_wind_folding_gale` | `wind` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_wind_rising_harvest` | `wind` | 19t (0.95s) | **20t (1.00s)** | 0 | poke floor 1 s |
| `arcaneguilds:item_wind_scythe_draft` | `wind` | 19t (0.95s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_wind_slipstream_step` | `wind` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:item_wind_streamer_flick` | `wind` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:item_wind_whistling_dart` | `wind` | 21t (1.05s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:item_wind_windbreak_sweep` | `wind` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:jackal_full_howl` | `beast` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:jackal_full_sand_dash` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:jackal_full_snap_volley` | `beast` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:jackal_quick_fang` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:jet_black_sword` | `arc_of_embodiment` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:jutsu_shiki` | `script_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:karma_demon_iron_god_sword` | `iron_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:knight_halberd_cleave` | `sword_magic` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:kobold_full_ember_breath` | `demon` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:kobold_full_mine_blast` | `demon` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:kobold_full_pick_strike` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:kobold_torch_swipe` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:kobold_tunnel_hop` | `demon` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:lacerta_quick_dart` | `celestial_spirit` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:last_ages` | `arc_of_time` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:leading_sky_arrow` | `sky_dragon_slayer` | 31t (1.55s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:lepus_swift_hop` | `celestial_spirit` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:libra_gravity_change` | `celestial_spirit` | 25t (1.25s) | **180t (9.00s)** | 60 | area floor 4 s; 3x hold (60t -> 180t) |
| `arcaneguilds:lightning_body` | `lightning` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:lightning_dragons_breakdown_fist` | `lightning_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:lightning_dragons_iron_fist` | `lightning_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:lightning_dragons_iron_hammer` | `lightning_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:lightning_dragons_jaw` | `lightning_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:lightning_dragons_roar` | `lightning_dragon_slayer` | 20t (1.00s) | **120t (6.00s)** | 10 | hold floor 6 s |
| `arcaneguilds:lightning_dragons_storm_field` | `lightning_dragon_slayer` | 28t (1.40s) | **180t (9.00s)** | 60 | area floor 4 s; 3x hold (60t -> 180t) |
| `arcaneguilds:lightning_dragons_thunder_claw` | `lightning_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:lightning_empress_spear_volley` | `sword_magic` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:lightning_empress_thunder_spear` | `sword_magic` | 25t (1.25s) | **120t (6.00s)** | 8 | hold floor 6 s |
| `arcaneguilds:lightning_flame_dragons_brilliant_flame` | `fire_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:lightning_flame_dragons_crimson_bolt_dive` | `fire_dragon_slayer` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:lightning_flame_dragons_roar` | `fire_dragon_slayer` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:lightning_flame_dragons_thunder_fist` | `fire_dragon_slayer` | 28t (1.40s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:lightning_gods_bellow` | `lightning_god_slayer` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:lightning_gods_black_dive` | `lightning_god_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:lightning_gods_black_spear` | `lightning_god_slayer` | 25t (1.25s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:lightning_gods_charged_particle_cannon` | `lightning_god_slayer` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:lightning_gods_dark_arc` | `lightning_god_slayer` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:lightning_gods_judgment` | `lightning_god_slayer` | 24t (1.20s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:lightning_gods_storm_cage` | `lightning_god_slayer` | 24t (1.20s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:lightning_gods_thunder_rain` | `lightning_god_slayer` | 28t (1.40s) | **120t (6.00s)** | 5 | hold floor 6 s |
| `arcaneguilds:lightning_magic_chain_bolt` | `lightning` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:line_formation` | `seith_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:link_snare` | `sensory_link` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 2 s; 3x hold (100t -> 300t) |
| `arcaneguilds:lion_brilliance` | `celestial_spirit` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:lucy_kick` | `celestial_spirit` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:lucy_punch` | `celestial_spirit` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:luminous_minutes` | `arc_of_time` | 32t (1.60s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:lynx_full_claw_dance` | `beast` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:lynx_full_keen_lock` | `beast` | 31t (1.55s) | **120t (6.00s)** | 14 | hold floor 6 s |
| `arcaneguilds:lynx_full_snow_leap` | `beast` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:lynx_pounce` | `beast` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:lyra_lullaby` | `celestial_spirit` | 25t (1.25s) | **180t (9.00s)** | 60 | area floor 4 s; 3x hold (60t -> 180t) |
| `arcaneguilds:magic_wind_palm` | `wind` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:maguilty_bloom` | `sensory_link` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:maguilty_chain` | `sensory_link` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:maguilty_lash` | `sensory_link` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:maguilty_pulse` | `sensory_link` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:maguilty_rain` | `sensory_link` | 21t (1.05s) | **80t (4.00s)** | 25 | area floor 4 s |
| `arcaneguilds:maguilty_rays` | `sensory_link` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:maguilty_sodom` | `sensory_link` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:maguilty_ward` | `sensory_link` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:megaton_red_lightning` | `lightning_dragon_slayer` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:memory_copy` | `memory_make` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:memory_make_blade_of_flashing_lightning` | `memory_make` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:memory_make_colorful_slashing_attack_flames` | `memory_make` | 28t (1.40s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:memory_make_line_of_ancient_master_swordsmen` | `memory_make` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:memory_make_shadow_bind` | `memory_make` | 32t (1.60s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:memory_make_showering_ancient_wisdom` | `memory_make` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:memory_make_shrine_of_turbulent_fang` | `memory_make` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:memory_make_sword_of_frozen_black_lightning` | `memory_make` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:mephit_ash_hop` | `demon` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:mephit_cinder_spit` | `demon` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:mephit_full_ember_dash` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:mephit_full_smoke_burst` | `demon` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:mephit_full_soot_volley` | `demon` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:milky_way` | `sky_dragon_slayer` | 31t (1.55s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:mist_veil` | `edolas_staves` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:morning_star_light_burst` | `sword_magic` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:morning_star_twin_glow` | `sword_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:nakagami_heavens_divide` | `sword_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:nakagami_magic_sever` | `sword_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:nakagami_starlight` | `sword_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:night_of_falling_stars` | `memory_make` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:norma_true_line` | `celestial_spirit` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:oak_musket_heavy_slug` | `guns_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:open_gate_aquarius` | `celestial_spirit` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:open_gate_leo` | `celestial_spirit` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:open_gate_taurus` | `celestial_spirit` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:ophiuchus_coil` | `celestial_spirit` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:ophiuchus_snake_strike` | `celestial_spirit` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:orange_fire` | `fire` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:orion_belt_volley` | `celestial_spirit` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:orion_hunters_spear` | `celestial_spirit` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:otter_full_shell_smash` | `animal_soul` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:otter_full_spin_dive` | `animal_soul` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:otter_full_whirlpool` | `animal_soul` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:otter_pebble_toss` | `animal_soul` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:otter_river_dash` | `animal_soul` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:overcharge` | `lightning` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:owl_full_feather_blades` | `animal_soul` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:owl_full_moon_dive` | `animal_soul` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:owl_hoot` | `animal_soul` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:owl_silent_swoop` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:parallel_worlds` | `arc_of_time` | 32t (1.60s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:paralyze_bullet` | `guns_magic` | 20t (1.00s) | **150t (7.50s)** | 50 | single-target floor 2 s; 3x hold (50t -> 150t) |
| `arcaneguilds:pegasus_gust_hoof` | `celestial_spirit` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pegasus_sky_gallop` | `celestial_spirit` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pegasus_wings` | `arc_of_embodiment` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:perseus_hero_slash` | `celestial_spirit` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:phoenix_ember_wing` | `celestial_spirit` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:photon_slicer` | `sword_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:piercing_lance_thrust` | `sword_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:piercing_shot` | `guns_magic` | 20t (1.00s) | **150t (7.50s)** | 50 | single-target floor 2 s; 3x hold (50t -> 150t) |
| `arcaneguilds:pig_full_mud_splash` | `animal_soul` | 25t (1.25s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pig_full_snout_bump` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pig_full_squeal` | `animal_soul` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pig_trot_charge` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pisces_twin_fish` | `celestial_spirit` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pisces_whirlpool` | `celestial_spirit` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pleiades` | `heavenly_body` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:plue_shiver` | `celestial_spirit` | 25t (1.25s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:poison_dragons_fang_thrust` | `poison_dragon_slayer` | 31t (1.55s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:poison_dragons_jaw` | `poison_dragon_slayer` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:poison_dragons_roar` | `poison_dragon_slayer` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:poison_dragons_rot_burst` | `poison_dragon_slayer` | 27t (1.35s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:poison_dragons_scale` | `poison_dragon_slayer` | 32t (1.60s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:poison_dragons_sharp_horn` | `poison_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:poison_dragons_spiral_jaw` | `poison_dragon_slayer` | 32t (1.60s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:poison_dragons_twin_fang` | `poison_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:poison_dragons_twin_wings` | `poison_dragon_slayer` | 28t (1.40s) | **180t (9.00s)** | 60 | area floor 4 s; 3x hold (60t -> 180t) |
| `arcaneguilds:poison_dragons_venom_rain` | `poison_dragon_slayer` | 31t (1.55s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:poison_mist` | `poison_dragon_slayer` | 28t (1.40s) | **180t (9.00s)** | 60 | area floor 4 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_animal_soul_burrow_feint` | `animal_soul` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_animal_soul_migratory_flight` | `animal_soul` | 24t (1.20s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_animal_soul_prowling_leap` | `animal_soul` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_animal_soul_shell_curl` | `animal_soul` | 16t (0.80s) | **20t (1.00s)** | 0 | poke floor 1 s |
| `arcaneguilds:pool_b_animal_soul_spring_heel` | `animal_soul` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_animal_soul_webbed_sprint` | `animal_soul` | 18t (0.90s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_aqua_metria` | `celestial_spirit` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_arc_of_embodiment_brass_mantis` | `arc_of_embodiment` | 27t (1.35s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_arc_of_embodiment_bronze_chariot` | `arc_of_embodiment` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_arc_of_embodiment_colossus_of_glass` | `arc_of_embodiment` | 28t (1.40s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_arc_of_embodiment_glass_hound` | `arc_of_embodiment` | 31t (1.55s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_arc_of_embodiment_marionette_blade` | `arc_of_embodiment` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_arc_of_embodiment_paper_drake` | `arc_of_embodiment` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_arc_of_embodiment_serpent_ring` | `arc_of_embodiment` | 26t (1.30s) | **180t (9.00s)** | 60 | area floor 4 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_arc_of_time_aftershock_loop` | `arc_of_time` | 37t (1.85s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_arc_of_time_borrowed_second` | `arc_of_time` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_arc_of_time_clockfall` | `arc_of_time` | 31t (1.55s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_arc_of_time_deferred_strike` | `arc_of_time` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_arc_of_time_sandglass_snare` | `arc_of_time` | 30t (1.50s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_arc_of_time_stalled_horizon` | `arc_of_time` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_arc_of_time_stolen_tempo` | `arc_of_time` | 31t (1.55s) | **135t (6.75s)** | 45 | single-target floor 2 s; 3x hold (45t -> 135t) |
| `arcaneguilds:pool_b_arc_of_time_unspent_hour` | `arc_of_time` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_bank_shot` | `guns_magic` | 13t (0.65s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_basalt_half_dome` | `earth` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_beast_arm_barbed_claw` | `beast` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_beast_arm_battering_ram` | `beast` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_beast_arm_behemoth_slam` | `beast` | 23t (1.15s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_beast_arm_hammer_horn` | `beast` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_beast_arm_pincer_throw` | `beast` | 21t (1.05s) | **300t (15.00s)** | 100 | single-target floor 2 s; 3x hold (100t -> 300t) |
| `arcaneguilds:pool_b_beast_arm_scale_mantle` | `beast` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_beast_arm_tusk_parry` | `beast` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_beast_arm_twin_antlers` | `beast` | 19t (0.95s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_bedrock_stamp` | `earth` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_black_crucible` | `demon` | 33t (1.65s) | **200t (10.00s)** | 8 | finisher floor 10 s |
| `arcaneguilds:pool_b_blue_ember_rake` | `fire` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_boulder_coil` | `earth` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_brackish_coil` | `water` | 17t (0.85s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:pool_b_branching_current` | `lightning` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_call_cards` | `card_magic` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_card_magic_crown_draw` | `card_magic` | 19t (0.95s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_card_magic_cutting_shuffle` | `card_magic` | 21t (1.05s) | **90t (4.50s)** | 30 | single-target floor 2 s; 3x hold (30t -> 90t) |
| `arcaneguilds:pool_b_card_magic_face_down_seal` | `card_magic` | 21t (1.05s) | **300t (15.00s)** | 100 | single-target floor 2 s; 3x hold (100t -> 300t) |
| `arcaneguilds:pool_b_card_magic_falling_court` | `card_magic` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_card_magic_final_hand` | `card_magic` | 24t (1.20s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_card_magic_fourfold_deal` | `card_magic` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_card_magic_glass_suit` | `card_magic` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_celestial_magic_gate_of_falling_starlight` | `celestial_spirit` | 24t (1.20s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_celestial_magic_guiding_thread` | `celestial_spirit` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_celestial_magic_lantern_constellation` | `celestial_spirit` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_celestial_magic_silver_parry` | `celestial_spirit` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_chevron_formation` | `seith_magic` | 23t (1.15s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_cinder_crest` | `fire` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_concussive_round` | `guns_magic` | 22t (1.10s) | **150t (7.50s)** | 50 | single-target floor 2 s; 3x hold (50t -> 150t) |
| `arcaneguilds:pool_b_conductor_line` | `lightning` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_counterburst_shot` | `guns_magic` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_crash_buckle` | `crash` | 27t (1.35s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_crash_chip_shot` | `crash` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_crash_fault_line` | `crash` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_crash_rebound_fracture` | `crash` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_crash_split_horizon` | `crash` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_crash_thousand_splinters` | `crash` | 28t (1.40s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_crash_wedge_blow` | `crash` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_crimson_firestorm` | `fire` | 23t (1.15s) | **200t (10.00s)** | 40 | finisher floor 10 s |
| `arcaneguilds:pool_b_crimson_lotus_caldera_burst` | `fire_dragon_slayer` | 36t (1.80s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_crossfire_round` | `guns_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_crosswind_sweep` | `wind` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_dark_ecriture_black_edict` | `script_magic` | 33t (1.65s) | **200t (10.00s)** | 40 | finisher floor 10 s |
| `arcaneguilds:pool_b_dark_ecriture_countermark` | `script_magic` | 22t (1.10s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:pool_b_dark_ecriture_numbness` | `script_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_dark_ecriture_panic` | `script_magic` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_dark_ecriture_severance` | `script_magic` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_dark_ecriture_thorn_script` | `script_magic` | 18t (0.90s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_deus_eques` | `sky_dragon_slayer` | 18t (0.90s) | **20t (1.00s)** | 0 | poke floor 1 s |
| `arcaneguilds:pool_b_direct_line_backtrack` | `teleport` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_direct_line_false_exit` | `teleport` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_direct_line_intercept` | `teleport` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_direct_line_jump_cut` | `teleport` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_direct_line_pinpoint` | `teleport` | 21t (1.05s) | **300t (15.00s)** | 100 | single-target floor 2 s; 3x hold (100t -> 300t) |
| `arcaneguilds:pool_b_draft_parry` | `wind` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_driftwater_lance` | `water` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_eight_layered_magic_circle_lantern_vault` | `edolas_staves` | 23t (1.15s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_event_horizon_kata` | `gravity_sword` | 24t (1.20s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_evil_orb` | `demon` | 24t (1.20s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_evil_shower` | `demon` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_explosion_punch` | `demon` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_fall_kata` | `gravity_sword` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_falling_slabs` | `earth` | 24t (1.20s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_feather_kata` | `gravity_sword` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_fiend_step` | `demon` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_fire_dragons_backfist` | `fire_dragon_slayer` | 30t (1.50s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_fire_dragons_blazing_dive` | `fire_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_fire_dragons_brilliant_flame` | `fire_dragon_slayer` | 31t (1.55s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_fire_dragons_ember_jaws` | `fire_dragon_slayer` | 30t (1.50s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_fire_dragons_furnace_tail` | `fire_dragon_slayer` | 27t (1.35s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_fire_dragons_kiln_breath` | `fire_dragon_slayer` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_fire_dragons_scorch_step` | `fire_dragon_slayer` | 27t (1.35s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_fire_gods_black_brand` | `fire_god_slayer` | 27t (1.35s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_fire_gods_cauterizing_ring` | `fire_god_slayer` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_fire_gods_coalstorm` | `fire_god_slayer` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_fire_gods_obsidian_wake` | `fire_god_slayer` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_fire_gods_pitchflame_cage` | `fire_god_slayer` | 32t (1.60s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:pool_b_fire_gods_soot_spear` | `fire_god_slayer` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_fire_gods_sunless_furnace` | `fire_god_slayer` | 31t (1.55s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_firebreak_guard` | `fire` | 14t (0.70s) | **20t (1.00s)** | 0 | poke floor 1 s |
| `arcaneguilds:pool_b_flare_round` | `guns_magic` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_floodgate_spiral` | `water` | 27t (1.35s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_foam_screen` | `water` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_forked_flash` | `lightning` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_four_layered_magic_circle_split_wave` | `edolas_staves` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_full_magazine_salvo` | `guns_magic` | 23t (1.15s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_furnace_punch` | `fire` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_giant_basin_slam` | `titan` | 22t (1.10s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_giant_double_stomp` | `titan` | 23t (1.15s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_giant_hammer_sweep` | `titan` | 19t (0.95s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_giant_heel_tap` | `titan` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_giant_knee_guard` | `titan` | 16t (0.80s) | **20t (1.00s)** | 0 | poke floor 1 s |
| `arcaneguilds:pool_b_giant_overhead_clap` | `titan` | 22t (1.10s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:pool_b_giant_shoulder_drop` | `titan` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_giant_wide_palm` | `titan` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_grand_convergence_formation` | `seith_magic` | 26t (1.30s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_gravel_bolt` | `earth` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_grounded_circuit` | `lightning` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_gust_meridian` | `wind` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_heavenly_body_celestial_meridian` | `heavenly_body` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_heavenly_body_perihelion` | `heavenly_body` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_heavenly_body_red_giant` | `heavenly_body` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_heavenly_body_sema` | `heavenly_body` | 24t (1.20s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_heavenly_body_star_needle` | `heavenly_body` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_heavenly_body_umbra` | `heavenly_body` | 19t (0.95s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_heavenly_body_zodiac_arc` | `heavenly_body` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_hellbrand_tether` | `demon` | 25t (1.25s) | **120t (6.00s)** | 36 | hold floor 6 s |
| `arcaneguilds:pool_b_high_speed_burst_tackle` | `high_speed` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_high_speed_figure_eight` | `high_speed` | 10t (0.50s) | **20t (1.00s)** | 0 | poke floor 1 s |
| `arcaneguilds:pool_b_high_speed_heel_reversal` | `high_speed` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_high_speed_lateral_cut` | `high_speed` | 22t (1.10s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_high_speed_slip_turn` | `high_speed` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_high_speed_stride_break` | `high_speed` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_high_speed_switchback` | `high_speed` | 22t (1.10s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_high_speed_vanishing_lap` | `high_speed` | 24t (1.20s) | **200t (10.00s)** | 10 | finisher floor 10 s |
| `arcaneguilds:pool_b_ice_devils_black_glacier` | `ice_devil_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_ice_devils_dark_hail` | `ice_devil_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_ice_devils_frost_seal` | `ice_devil_slayer` | 30t (1.50s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_ice_devils_rime_crescent` | `ice_devil_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_ice_devils_zeroth_chain` | `ice_devil_slayer` | 29t (1.45s) | **120t (6.00s)** | 24 | hold floor 6 s |
| `arcaneguilds:pool_b_ice_devils_zeroth_hook` | `ice_devil_slayer` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_ice_devils_zeroth_whiteout` | `ice_devil_slayer` | 31t (1.55s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_ice_make_arrows` | `ice_make` | 19t (0.95s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_ice_make_cold_slicer` | `ice_make` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_ice_make_crescent_blades` | `ice_make` | 19t (0.95s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_ice_make_death_scythe` | `ice_make` | 22t (1.10s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:pool_b_ice_make_floor` | `ice_make` | 24t (1.20s) | **80t (4.00s)** | 25 | area floor 4 s |
| `arcaneguilds:pool_b_ice_make_gungnir` | `ice_make` | 21t (1.05s) | **200t (10.00s)** | 40 | finisher floor 10 s |
| `arcaneguilds:pool_b_ice_make_heavy_knights` | `ice_make` | 19t (0.95s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_incandescent_halo` | `fire` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_iron_dragons_anvil_drop` | `iron_dragon_slayer` | 34t (1.70s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_iron_dragons_caltrop_ring` | `iron_dragon_slayer` | 27t (1.35s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_iron_dragons_chain_vise` | `iron_dragon_slayer` | 35t (1.75s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:pool_b_iron_dragons_foot_blade` | `iron_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_iron_dragons_foundry_rush` | `iron_dragon_slayer` | 27t (1.35s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_iron_dragons_hammer_heel` | `iron_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_iron_dragons_rivet_volley` | `iron_dragon_slayer` | 27t (1.35s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_jutsu_shiki_binding_clause` | `script_magic` | 25t (1.25s) | **300t (15.00s)** | 100 | hold floor 6 s; 3x hold (100t -> 300t) |
| `arcaneguilds:pool_b_jutsu_shiki_closed_circle` | `script_magic` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_kitewind_blade` | `wind` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_lacrima_crescent` | `edolas_staves` | 21t (1.05s) | **90t (4.50s)** | 30 | single-target floor 2 s; 3x hold (30t -> 90t) |
| `arcaneguilds:pool_b_lightning_dragons_arc_step` | `lightning_dragon_slayer` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_lightning_dragons_chain_fang` | `lightning_dragon_slayer` | 29t (1.45s) | **120t (6.00s)** | 22 | hold floor 6 s |
| `arcaneguilds:pool_b_lightning_dragons_circuit_break` | `lightning_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_lightning_dragons_coil_rush` | `lightning_dragon_slayer` | 27t (1.35s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_lightning_dragons_flash_gauntlet` | `lightning_dragon_slayer` | 27t (1.35s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_lightning_dragons_spark_talon` | `lightning_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_lightning_dragons_tempest_ascent` | `lightning_dragon_slayer` | 31t (1.55s) | **200t (10.00s)** | 60 | finisher floor 10 s |
| `arcaneguilds:pool_b_lightning_dragons_thunderwing` | `lightning_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_lightning_gods_black_prong` | `lightning_god_slayer` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_lightning_gods_black_sheet_lightning` | `lightning_god_slayer` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_lightning_gods_eclipse_circuit` | `lightning_god_slayer` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_lightning_gods_grounding_coil` | `lightning_god_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_lightning_gods_midnight_capacitor` | `lightning_god_slayer` | 27t (1.35s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_lightning_gods_obsidian_bolt` | `lightning_god_slayer` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_lightning_gods_thunder_vault` | `lightning_god_slayer` | 27t (1.35s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_lightning_gods_thunderwheel` | `lightning_god_slayer` | 25t (1.25s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_lightning_magic_sky_circuit` | `lightning` | 24t (1.20s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_lion_maiden` | `celestial_spirit` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_magnetic_arc` | `lightning` | 18t (0.90s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_maguilty_convergence` | `sensory_link` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_maguilty_crosslink` | `sensory_link` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_maguilty_echo_needle` | `sensory_link` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_maguilty_heartline` | `sensory_link` | 20t (1.00s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_maguilty_second_pulse` | `sensory_link` | 22t (1.10s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:pool_b_maguilty_suture` | `sensory_link` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_maguilty_tangle` | `sensory_link` | 21t (1.05s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade` | `memory_make` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_memory_make_footsteps_recalled` | `memory_make` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_memory_make_lessons_in_lightning` | `memory_make` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_memory_make_mirror_of_yesterday` | `memory_make` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_memory_make_repeated_barrage` | `memory_make` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_memory_make_the_frozen_archive` | `memory_make` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_memory_make_vault_of_a_thousand_echoes` | `memory_make` | 21t (1.05s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_mirage_needle` | `edolas_staves` | 19t (0.95s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_nightwing_shear` | `demon` | 21t (1.05s) | **90t (4.50s)** | 30 | single-target floor 2 s; 3x hold (30t -> 90t) |
| `arcaneguilds:pool_b_orbit_kata` | `gravity_sword` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_pincer_shot` | `guns_magic` | 25t (1.25s) | **120t (6.00s)** | 9 | hold floor 6 s |
| `arcaneguilds:pool_b_pivot_formation` | `seith_magic` | 23t (1.15s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_poison_dragons_corrosive_bite` | `poison_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_poison_dragons_fang_scatter` | `poison_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_poison_dragons_noxious_coil` | `poison_dragon_slayer` | 32t (1.60s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_poison_dragons_numbing_scratch` | `poison_dragon_slayer` | 27t (1.35s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_poison_dragons_venom_barb` | `poison_dragon_slayer` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_poison_dragons_venom_eclipse` | `poison_dragon_slayer` | 34t (1.70s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_poison_dragons_viper_wheel` | `poison_dragon_slayer` | 32t (1.60s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_requip_bladed_pinwheel` | `sword_magic` | 21t (1.05s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:pool_b_requip_buckler_check` | `sword_magic` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_requip_falling_arsenal` | `sword_magic` | 27t (1.35s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_requip_greatsword_descent` | `sword_magic` | 19t (0.95s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_requip_halberd_hook` | `sword_magic` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_requip_sabre_feint` | `sword_magic` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_requip_shield_march` | `sword_magic` | 16t (0.80s) | **20t (1.00s)** | 0 | poke floor 1 s |
| `arcaneguilds:pool_b_riptide_spiral` | `water` | 21t (1.05s) | **80t (4.00s)** | 25 | area floor 4 s |
| `arcaneguilds:pool_b_rising_jetstream` | `wind` | 23t (1.15s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_scatter_chamber` | `guns_magic` | 19t (0.95s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_shadow_dragons_double_silhouette` | `shadow_dragon_slayer` | 27t (1.35s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_shadow_dragons_dusk_talon` | `shadow_dragon_slayer` | 32t (1.60s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_shadow_dragons_ink_snare` | `shadow_dragon_slayer` | 28t (1.40s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:pool_b_shadow_dragons_nightfold` | `shadow_dragon_slayer` | 32t (1.60s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_shadow_dragons_sable_hook` | `shadow_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_shadow_dragons_starless_maw` | `shadow_dragon_slayer` | 34t (1.70s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_shadow_dragons_veiled_strike` | `shadow_dragon_slayer` | 30t (1.50s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_shale_screen` | `earth` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_sink_kata` | `gravity_sword` | 21t (1.05s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_six_layered_magic_circle_crown_array` | `edolas_staves` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_sky_dragons_crosswind_step` | `sky_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_sky_dragons_healing_skyway` | `sky_dragon_slayer` | 17t (0.85s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_sky_dragons_shelter_current` | `sky_dragon_slayer` | 32t (1.60s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_sky_dragons_slipstream_relay` | `sky_dragon_slayer` | 27t (1.35s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_sky_dragons_spiral_talon` | `sky_dragon_slayer` | 31t (1.55s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_sky_dragons_updraft_kick` | `sky_dragon_slayer` | 30t (1.50s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_sky_gods_ashen_wing` | `sky_god_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_sky_gods_black_draft` | `sky_god_slayer` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_sky_gods_black_rainsquall` | `sky_god_slayer` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_sky_gods_downburst_palm` | `sky_god_slayer` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_sky_gods_hollow_typhoon` | `sky_god_slayer` | 31t (1.55s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_sky_gods_night_current` | `sky_god_slayer` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_sky_gods_sable_updraft` | `sky_god_slayer` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_sky_gods_sealed_vent` | `sky_god_slayer` | 32t (1.60s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:pool_b_solid_script_anchor` | `solid_script` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_solid_script_break` | `solid_script` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_solid_script_carriage` | `solid_script` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_solid_script_echo` | `solid_script` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_solid_script_prism` | `solid_script` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_solid_script_shutter` | `solid_script` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_solid_script_step` | `solid_script` | 22t (1.10s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:pool_b_spica_hole` | `celestial_spirit` | 21t (1.05s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:pool_b_spiral_kata` | `gravity_sword` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_spirit_crossbeam` | `seith_magic` | 13t (0.65s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_squall_fold` | `wind` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_staff_counterspin` | `edolas_staves` | 21t (1.05s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:pool_b_staffstorm` | `edolas_staves` | 18t (0.90s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_star_formation` | `seith_magic` | 19t (0.95s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_static_needle` | `lightning` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_stone_rib` | `earth` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_thunderhead_mantle` | `lightning` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_tidewall_break` | `water` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_totem_pincer` | `seith_magic` | 21t (1.05s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:pool_b_totem_pinwheel` | `seith_magic` | 21t (1.05s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:pool_b_two_layered_magic_circle_prism_screen` | `edolas_staves` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_undertow_lash` | `water` | 18t (0.90s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_violet_wake` | `fire` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_water_mantle` | `water` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_white_dragons_daybreak_pillar` | `white_dragon_slayer` | 23t (1.15s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_white_dragons_dazzling_wing` | `white_dragon_slayer` | 30t (1.50s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:pool_b_white_dragons_gleam_step` | `white_dragon_slayer` | 27t (1.35s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_white_dragons_halo_scatter` | `white_dragon_slayer` | 31t (1.55s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:pool_b_white_dragons_radiant_claw` | `white_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_white_dragons_stigma_burst` | `white_dragon_slayer` | 35t (1.75s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_white_dragons_sunlit_brand` | `white_dragon_slayer` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pool_b_wickline` | `fire` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_wind_funnel` | `wind` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:puppet_chain` | `seith_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:purgatory_hell_spike` | `sword_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:purgatory_mace_quake` | `sword_magic` | 30t (1.50s) | **120t (6.00s)** | 12 | hold floor 6 s |
| `arcaneguilds:purgatory_thorn_ring` | `sword_magic` | 25t (1.25s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:purple_fog` | `edolas_staves` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:purple_net` | `fire` | 20t (1.00s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:purple_rain` | `fire` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:pyxis_compass` | `celestial_spirit` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:pyxis_needle` | `celestial_spirit` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:quicksand_grip` | `earth` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:rabbit_quick_slash` | `sword_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:raging_bolt` | `lightning_dragon_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:rainbow_fire_stink_flame` | `fire` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:random_throwing` | `card_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:rapid_fire` | `guns_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:razor_gust` | `wind` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:regulus_impact` | `celestial_spirit` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:requip_axe_cleave` | `sword_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:requip_blade_wheel` | `sword_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:requip_hammer_fall` | `sword_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:requip_spear_rain` | `sword_magic` | 22t (1.10s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:requip_sword_storm` | `sword_magic` | 24t (1.20s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:requip_twin_blades` | `sword_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:requip_whip_lash` | `sword_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:revolvers_quick_draw` | `guns_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:revolvers_ricochet` | `guns_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:rhino_full_horn_toss` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:rhino_full_juggernaut` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:rhino_full_quake_stomp` | `beast` | 30t (1.50s) | **120t (6.00s)** | 8 | hold floor 6 s |
| `arcaneguilds:ricochet` | `guns_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:rifle_pierce_shot` | `guns_magic` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:rise_kata` | `gravity_sword` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:roaring_thunder` | `lightning_dragon_slayer` | 31t (1.55s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:robe_of_yuen_elastic_slash` | `sword_magic` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:robe_of_yuen_silk_snare` | `sword_magic` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:rock_avalanche` | `earth` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:rock_mountain` | `earth` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:royal_fiore_crown_volley` | `guns_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:royal_fiore_last_bullet` | `guns_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:royal_fiore_regal_pierce` | `guns_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:royal_judgement` | `guns_magic` | 30t (1.50s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:rumbling_mt_fuji` | `earth` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:rune_trap` | `script_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:sagitta_star_arrow` | `celestial_spirit` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:sagittarius_arrow_barrage` | `celestial_spirit` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sagittarius_bullseye` | `celestial_spirit` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:sand_beast_dune_crush` | `beast` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sand_beast_full_heavy_slam` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:sand_beast_full_quicksand` | `beast` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:sand_beast_full_sand_pillar` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:sand_beast_grit_storm` | `beast` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:satan_grip` | `demon` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:scorpio_sand_buster` | `celestial_spirit` | 30t (1.50s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:scorpio_tail_sting` | `celestial_spirit` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:scout_carbine_long_sight` | `guns_magic` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:sea_empress_tidal_slash` | `sword_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:searing_brand` | `fire` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:seduction_sonic_slash` | `sword_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sensory_link` | `sensory_link` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:seven_layered_seal` | `edolas_staves` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:shade_full_black_mist` | `demon` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:shade_full_dusk_step` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:shade_full_night_hands` | `demon` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:shade_full_umbral_wave` | `demon` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:shadow_claw` | `demon` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 2 s; 3x hold (30t -> 90t) |
| `arcaneguilds:shadow_dragons_dark_claw` | `shadow_dragon_slayer` | 28t (1.40s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:shadow_dragons_eclipse` | `shadow_dragon_slayer` | 31t (1.55s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:shadow_dragons_fang` | `shadow_dragon_slayer` | 31t (1.55s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:shadow_dragons_grasp` | `shadow_dragon_slayer` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:shadow_dragons_hollow_roar` | `shadow_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:shadow_dragons_night_rain` | `shadow_dragon_slayer` | 32t (1.60s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:shadow_dragons_roar` | `shadow_dragon_slayer` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:shadow_dragons_slash` | `shadow_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:shadow_dragons_umbra_dive` | `shadow_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:shared_wound` | `sensory_link` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:shatter_line` | `crash` | 28t (1.40s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:shattering_light_sky_drill` | `sky_dragon_slayer` | 31t (1.55s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sierra` | `water` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:sitri_demon_flare` | `demon` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sitri_full_crimson_wings` | `demon` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sitri_full_demon_lord_s_roar` | `demon` | 30t (1.50s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:sitri_full_hellfire_rush` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:sitri_full_inferno_pillar` | `demon` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sky_dragons_claw` | `sky_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:sky_dragons_crushing_fang` | `sky_dragon_slayer` | 31t (1.55s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sky_dragons_roar` | `sky_dragon_slayer` | 28t (1.40s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:sky_dragons_wave_wind` | `sky_dragon_slayer` | 27t (1.35s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sky_dragons_wing_attack` | `sky_dragon_slayer` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sky_gods_bellow` | `sky_god_slayer` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sky_gods_black_gale` | `sky_god_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:sky_gods_dark_breeze` | `sky_god_slayer` | 26t (1.30s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sky_gods_feather` | `sky_god_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:sky_gods_spiral` | `sky_god_slayer` | 28t (1.40s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:sky_gods_storm_crown` | `sky_god_slayer` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sky_gods_wind_lance` | `sky_god_slayer` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:sky_pillar` | `edolas_staves` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:skyscraper` | `edolas_staves` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sleep_card` | `card_magic` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 2 s; 3x hold (100t -> 300t) |
| `arcaneguilds:sleep_magic` | `edolas_staves` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 2 s; 3x hold (100t -> 300t) |
| `arcaneguilds:smoke_round` | `guns_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:snake_coil` | `animal_soul` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:snake_fang_dart` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:snake_full_constrict` | `animal_soul` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:snake_full_slither_dash` | `animal_soul` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:snake_full_venom_spit` | `animal_soul` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:sniper_shot` | `guns_magic` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:solid_script_bullet` | `solid_script` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:solid_script_drill` | `solid_script` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:solid_script_fire` | `solid_script` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:solid_script_hole` | `solid_script` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 2 s; 3x hold (100t -> 300t) |
| `arcaneguilds:solid_script_iron` | `solid_script` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:solid_script_oil` | `solid_script` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:solid_script_shine` | `solid_script` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:solid_script_silent` | `solid_script` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:solid_script_storm` | `solid_script` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:solid_script_thunder` | `solid_script` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 2 s; 3x hold (40t -> 120t) |
| `arcaneguilds:solid_script_water` | `solid_script` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:soul_extinctor` | `demon` | 20t (1.00s) | **60t (3.00s)** | 20 | single-target floor 2 s; 3x hold (20t -> 60t) |
| `arcaneguilds:soul_lantern` | `seith_magic` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 2 s; 3x hold (30t -> 90t) |
| `arcaneguilds:spark_lance` | `lightning` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:spark_revolver_spark_shot` | `guns_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:spark_revolver_static_burst` | `guns_magic` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:spark_shot` | `guns_magic` | 20t (1.00s) | **120t (6.00s)** | 5 | hold floor 6 s |
| `arcaneguilds:spirit_lance` | `seith_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s |
| `arcaneguilds:sprite_full_gloom_lock` | `demon` | 32t (1.60s) | **120t (6.00s)** | 16 | hold floor 6 s |
| `arcaneguilds:sprite_full_night_swirl` | `demon` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sprite_full_thorn_volley` | `demon` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:sprite_needle` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:squirrel_full_acorn_storm` | `animal_soul` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:squirrel_full_tree_hop` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:staff_sweep` | `edolas_staves` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:staff_volley` | `edolas_staves` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:star_shot` | `celestial_spirit` | 24t (1.20s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:starfall_rifle_meteor_volley` | `guns_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:starfall_rifle_starfall_shot` | `guns_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:static_net` | `lightning` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:storm_bringer` | `wind` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:storm_cell` | `lightning` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:storm_musket_static_snare` | `guns_magic` | 20t (1.00s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:storm_musket_thunder_slug` | `guns_magic` | 30t (1.50s) | **120t (6.00s)** | 8 | hold floor 6 s |
| `arcaneguilds:storm_shred` | `wind` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:strength_kata` | `gravity_sword` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:summoned_lightning` | `card_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:suns_strength` | `card_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:supreme_king_rock_crush` | `earth` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:talus` | `earth` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:target_lock` | `guns_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:taurus_axe_smash` | `celestial_spirit` | 25t (1.25s) | **120t (6.00s)** | 12 | hold floor 6 s |
| `arcaneguilds:taurus_rampage` | `celestial_spirit` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:tempered_pike_long_thrust` | `sword_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:the_prayers_fountain` | `card_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:thousand_arms_scattering_of_spirits` | `sword_magic` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:three_layered_magic_circle_mist_lance` | `edolas_staves` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 2 s; 3x hold (30t -> 90t) |
| `arcaneguilds:three_spread_sensory_link` | `sensory_link` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:thunder_crack` | `lightning` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:thunder_palace` | `lightning` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:thunder_snare` | `lightning` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 2 s; 3x hold (100t -> 300t) |
| `arcaneguilds:thunderbolts_fate` | `card_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:thunderclap_chain_bolt_round` | `guns_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:thunderclap_static_field` | `guns_magic` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:thunderclap_thunderclap` | `guns_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:tidal_sweep` | `water` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:tornado_shot` | `guns_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:triangulum_prism_beam` | `celestial_spirit` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:trinity_sword` | `sword_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:tucana_beak_strike` | `celestial_spirit` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:turtle_full_shell_bash` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:turtle_full_slow_wave` | `animal_soul` | 30t (1.50s) | **180t (9.00s)** | 60 | area floor 4 s; 3x hold (60t -> 180t) |
| `arcaneguilds:turtle_shell_spin` | `animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:twin_hunter_crossfire` | `guns_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:twin_vipers_venom_spray` | `guns_magic` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:twin_vipers_viper_fang` | `guns_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:undrawn_slice_kata` | `gravity_sword` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:urano_metria` | `celestial_spirit` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:ursa_minor_cub_charge` | `celestial_spirit` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:ursa_minor_north_star` | `celestial_spirit` | 30t (1.50s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:vacuum_burst` | `wind` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:victory_formation` | `seith_magic` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:virgo_chain_bind` | `celestial_spirit` | 30t (1.50s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:virgo_dig` | `celestial_spirit` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:vulcan_boulder_toss` | `beast` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:vulcan_full_ape_leap` | `beast` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:vulcan_full_avalanche_slam` | `beast` | 25t (1.25s) | **120t (6.00s)** | 10 | hold floor 6 s |
| `arcaneguilds:vulcan_full_rampage` | `beast` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:vulcan_full_thunder_clap` | `beast` | 25t (1.25s) | **120t (6.00s)** | 40 | area floor 4 s; 3x hold (40t -> 120t) |
| `arcaneguilds:water_bubbles` | `water` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:water_cane` | `water` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:water_claw` | `water` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:water_cyclone` | `water` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:water_dome` | `water` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:water_jigsaw` | `water` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:water_lock` | `water` | 20t (1.00s) | **180t (9.00s)** | 60 | hold floor 6 s; 3x hold (60t -> 180t) |
| `arcaneguilds:water_nebula` | `water` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:water_ray` | `water` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:water_slicer` | `water` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:waxwing_flash` | `shadow_dragon_slayer` | 26t (1.30s) | **120t (6.00s)** | 30 | hold floor 6 s |
| `arcaneguilds:weightless_step` | `gravity_sword` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:weretiger_full_fang_storm` | `beast` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:weretiger_full_king_of_beasts` | `beast` | 25t (1.25s) | **120t (6.00s)** | 10 | hold floor 6 s |
| `arcaneguilds:weretiger_full_maul` | `beast` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:weretiger_pounce` | `beast` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:weretiger_tiger_roar` | `beast` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:white_dragons_brilliance` | `white_dragon_slayer` | 27t (1.35s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:white_dragons_claw` | `white_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:white_dragons_dawn_dive` | `white_dragon_slayer` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:white_dragons_halo` | `white_dragon_slayer` | 28t (1.40s) | **40t (2.00s)** | 10 | single-target floor 2 s |
| `arcaneguilds:white_dragons_holy_breath` | `white_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:white_dragons_holy_lance` | `white_dragon_slayer` | 29t (1.45s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:white_dragons_iron_fist` | `white_dragon_slayer` | 26t (1.30s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:white_dragons_light_rain` | `white_dragon_slayer` | 34t (1.70s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:white_dragons_roar` | `white_dragon_slayer` | 34t (1.70s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:white_shadow_dragons_dusk_fang` | `shadow_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:white_shadow_dragons_eclipse_burst` | `shadow_dragon_slayer` | 27t (1.35s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:white_shadow_dragons_rough_silk` | `shadow_dragon_slayer` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:white_shadow_dragons_twilight_wing` | `shadow_dragon_slayer` | 24t (1.20s) | **100t (5.00s)** | 0 | area floor 4 s; hard-to-dodge + high damage |
| `arcaneguilds:wind_barrier` | `wind` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:wind_edge` | `card_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:wind_god_sword` | `sword_magic` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:wind_shot` | `guns_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:wisp_full_dusk_flare` | `demon` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:wisp_full_ghost_bolt` | `demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:wisp_full_lantern_ring` | `demon` | 30t (1.50s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:wisp_pale_flame` | `demon` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:wolf_full_hunt_dash` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:wolf_full_lone_fang` | `beast` | 30t (1.50s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:wolf_full_moon_howl` | `beast` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:wolf_full_rend` | `beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:wool_bomb` | `celestial_spirit` | 20t (1.00s) | **240t (12.00s)** | 80 | area floor 4 s; 3x hold (80t -> 240t) |
| `arcaneguilds:wyvern_full_poison_breath` | `beast` | 25t (1.25s) | **60t (3.00s)** | 0 | single-target floor 2 s; hard-to-dodge + high damage |
| `arcaneguilds:wyvern_full_sky_dive` | `beast` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:wyvern_full_wing_storm` | `beast` | 20t (1.00s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:wyvern_gust_wings` | `beast` | 25t (1.25s) | **80t (4.00s)** | 0 | area floor 4 s |
| `arcaneguilds:wyvern_venom_bite` | `beast` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 2 s |
| `arcaneguilds:yellow_fire` | `fire` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 2 s; 3x hold (60t -> 180t) |
| `arcaneguilds:yuri_lightning_magic` | `lightning` | 20t (1.00s) | **40t (2.00s)** | 10 | single-target floor 2 s |
