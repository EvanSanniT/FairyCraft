# Fair fights, v3 — Phase 4 Part 4

Every runtime rule below is enforced in `common/src/main/java/com/arcaneguilds/magic/balance/FairFights.java`, applied **after Mastery, prestige, and server multipliers** so nothing drops under its floor. All tunable numbers live in `common/src/main/resources/data/arcaneguilds/magic/balance.json` under `"fair_fights"` so they can be tuned without code changes (reloaded on `/reload`).

Move JSON starter limits (`<= 20t` for `KitRules`), reach (`SpellReach.java`), shield sizes (`1/2/3 s`), flat power-up drain (`9 Mana/s`), and teleport `2 s` cooldowns stay intact. **No damage caps and no level squeeze.**

## Rules implemented (Evan's Dec 21 softer floors)
- **Shared cast gap:** `0.4 s` (`8` ticks, `fair_fights.cast_gap_ticks`) between any two spell casts. Weapon Arts swings keep their own timing.
- **HUD cooldown ring:** `ModNetwork` syncs `max(move cooldown left, shared cast gap left)` and the floored total cooldown so players see exact readiness.
- **No stun-locks (unchanged):**
  - Hard holds (stun, bind, freeze, root, pin) get a **6 s (`120t`) floor** AND **cooldown >= 3× hold duration**.
  - Soft holds (slow, levitation, launch) also enforce **cooldown >= 3× hold duration**.
  - **1.5 s (`30t`) post-hold free window** after any hold expires or breaks (players, mobs, and quest bosses); rejects any follow-up hold from any caster or spirit and emits a faint custom-particle shimmer (`hold_free`).
  - **PvP 3-hit break:** holds strictly longer than `2 s` (`40t`) break early when the held player takes `3` attacker hits (`Casting.onHeldHit`), triggering the 1.5 s free window.
- **Role cooldown floors (after Mastery, prestige, server multipliers):**
  - Pokes / quick shots (`damage <= 8 && cost <= 7`, or non-damage utility): **0.5 s (`10t`)**
  - Single-target damage: **1.5 s (`30t`)**
  - Area (`aoe`, `rain`, `cone`, `burst`, `delayed_burst`): **3 s (`60t`)**
  - Hard holds: **6 s (`120t`)** and `>= 3× hold duration`
  - Hard-to-dodge + hard-hitting (`hitscan`, `homing`, instant `lane` shot with `damage >= 12`): **2 s (`40t`)** single-target / **3.5 s (`70t`)** area
  - Finishers (`signature` or `ladder_prestige > 0`): **10 s (`200t`)**
  - Shields, walls, dodges, teleports, and held forms keep today's cooldown rules.
- **Range check:** `0` spells exceed `SpellReach.maxReach(m)`.
- **Quest boss party scaling:** `1.0x / 1.7x / 2.3x / 2.8x` health for 1–4 nearby party members (`Quests.scale`), plus the same `1.5 s` post-hold free window.

## Summary of spells raised at runtime
- **Total spells raised:** 1321 / 1799
- finisher floor 10 s (`200t`): 35
- hold floor 6 s (`120t`): 120
- area floor 3 s (`60t`): 454
- single-target floor 1.5 s (`30t`): 712
- poke floor 0.5 s (`10t`): 0
- `3x hold` rule active: 283
- `hard-to-dodge + high damage` (`2 s` ST / `3.5 s` area): 146

## Equal-level bot sparring report (`SparringSim`, upgraded bots)
MATCHUPS=703 OVER_70=439 OVER_75=439 (38 schools × 37 opponents / 2 × 10 matches = **7,030 duels**, `HP=120`, `Mana=120`, `regen=7/s`, `20`-block circular arena).

Upgraded bot model:
- **Role-balanced 4-spell loadouts:** 1 non-hold damage spell, 1 area or control spell, 1 defense spell (shield/wall/aura), 1 movement spell (dodge/blink/teleport), filling gaps with the next best combat spell.
- **Movement & range:** 2D tangential strafing while holding the school's effective preferred range (never camping outside its primary offensive spell's reach).
- **Telegraphs & reactions:** wind-ups before shots fire; bots react within 6 ticks of an incoming big hit (`damage >= 10`) or hard hold using their dodge/movement spell (`6t` pass-through window) or shield/wall (damage reduction + hold block), and pop shields/walls while pinned.
- **Note:** With 10 matches per pair, strictly `> 70%` and `> 75%` both correspond to `>= 8/10` (`80%`). `teleport` dropped from `92.2%` (stationary bots) to `55.9%`, and `arc_of_time` dropped from `71.6%` to `53.2%`.

### School win rates
| School | Wins | Matches | Win % | Pref. range | Loadout (damage / area-cc / defense / movement) |
| --- | ---: | ---: | ---: | ---: | --- |
| `arcaneguilds:animal_soul` | 125 | 370 | 33.8% | 9.0 | `arcaneguilds:animal_soul_burrow,arcaneguilds:pool_b_animal_soul_spring_heel,arcaneguilds:pool_b_animal_soul_feather_screen,arcaneguilds:stag_hop` |
| `arcaneguilds:arc_of_embodiment` | 254 | 370 | 68.6% | 4.5 | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake,arcaneguilds:embodied_beast,arcaneguilds:tower_of_dingir,arcaneguilds:phantasm_step` |
| `arcaneguilds:arc_of_time` | 197 | 370 | 53.2% | 4.5 | `arcaneguilds:pool_b_arc_of_time_unspent_hour,arcaneguilds:arc_of_time_slow_field,arcaneguilds:restore,arcaneguilds:second_skip` |
| `arcaneguilds:beast` | 224 | 370 | 60.5% | 4.1 | `arcaneguilds:beast_arm_stone_bull,arcaneguilds:pool_b_beast_arm_battering_ram,arcaneguilds:beast_arm_shell,arcaneguilds:beast_pounce` |
| `arcaneguilds:card_magic` | 259 | 370 | 70.0% | 13.0 | `arcaneguilds:explosion_cards,arcaneguilds:thunderbolts_fate,arcaneguilds:card_magic_shield_card,arcaneguilds:shuffle_step` |
| `arcaneguilds:celestial_spirit` | 261 | 370 | 70.5% | 9.0 | `arcaneguilds:urano_metria,arcaneguilds:star_shot,arcaneguilds:wool_shield,arcaneguilds:constellation_step` |
| `arcaneguilds:crash` | 205 | 370 | 55.4% | 4.5 | `arcaneguilds:pool_b_crash_wedge_blow,arcaneguilds:crash_collapse,arcaneguilds:crash_shockwall,arcaneguilds:fracture_step` |
| `arcaneguilds:demon` | 233 | 370 | 63.0% | 11.6 | `arcaneguilds:pool_b_fiend_step,arcaneguilds:demonic_chains,arcaneguilds:demon_wall,arcaneguilds:demon_skim` |
| `arcaneguilds:earth` | 21 | 370 | 5.7% | 4.1 | `arcaneguilds:talus,arcaneguilds:rock_mountain,arcaneguilds:iron_rock_wall,arcaneguilds:pebble_skim` |
| `arcaneguilds:edolas_staves` | 107 | 370 | 28.9% | 12.2 | `arcaneguilds:ground_shattering_wave,arcaneguilds:sky_pillar,arcaneguilds:mist_veil,arcaneguilds:staff_pivot` |
| `arcaneguilds:fire` | 61 | 370 | 16.5% | 7.5 | `arcaneguilds:pool_b_blue_ember_rake,arcaneguilds:fire_pillar,arcaneguilds:pool_b_firebreak_guard,arcaneguilds:flame_sidestep` |
| `arcaneguilds:fire_dragon_slayer` | 199 | 370 | 53.8% | 4.5 | `arcaneguilds:pool_b_fire_dragons_blazing_dive,arcaneguilds:pool_b_fire_dragons_furnace_tail,arcaneguilds:cinder_dash,arcaneguilds:fire_dragons_freestyle` |
| `arcaneguilds:fire_god_slayer` | 173 | 370 | 46.8% | 3.5 | `arcaneguilds:pool_b_fire_gods_obsidian_wake,arcaneguilds:pool_b_fire_gods_coalstorm,arcaneguilds:fire_gods_pyre_guard,arcaneguilds:black_ash_step` |
| `arcaneguilds:gravity_sword` | 93 | 370 | 25.1% | 7.3 | `arcaneguilds:rise_kata,arcaneguilds:strength_kata,arcaneguilds:undrawn_long_sword_style_crawl_kata,arcaneguilds:pool_b_orbit_kata` |
| `arcaneguilds:guns_magic` | 150 | 370 | 40.5% | 7.3 | `arcaneguilds:pool_b_crossfire_round,arcaneguilds:ricochet,arcaneguilds:tactical_roll,arcaneguilds:freeze_round` |
| `arcaneguilds:heavenly_body` | 221 | 370 | 59.7% | 10.9 | `arcaneguilds:pool_b_heavenly_body_zodiac_arc,arcaneguilds:heavenly_body_orbit,arcaneguilds:pool_b_heavenly_body_lagrange_ward,arcaneguilds:starlight_skim` |
| `arcaneguilds:high_speed` | 116 | 370 | 31.4% | 9.0 | `arcaneguilds:pool_b_high_speed_switchback,arcaneguilds:high_speed_comet_drop,arcaneguilds:high_speed_blur_guard,arcaneguilds:quickstep` |
| `arcaneguilds:ice_devil_slayer` | 241 | 370 | 65.1% | 4.5 | `arcaneguilds:pool_b_ice_devils_zeroth_hook,arcaneguilds:pool_b_ice_devils_zeroth_chain,arcaneguilds:ice_devils_zeroth_wall,arcaneguilds:rime_step` |
| `arcaneguilds:ice_make` | 146 | 370 | 39.5% | 9.0 | `arcaneguilds:pool_b_ice_make_cold_slicer,arcaneguilds:ice_make_eagle,arcaneguilds:ice_make_shield,arcaneguilds:frost_slip` |
| `arcaneguilds:iron_dragon_slayer` | 161 | 370 | 43.5% | 4.5 | `arcaneguilds:pool_b_iron_dragons_foot_blade,arcaneguilds:pool_b_iron_dragons_chain_vise,arcaneguilds:iron_dragons_scales,arcaneguilds:iron_shunt` |
| `arcaneguilds:lightning` | 312 | 370 | 84.3% | 11.6 | `arcaneguilds:pool_b_magnetic_arc,arcaneguilds:thunder_palace,arcaneguilds:arc_shield,arcaneguilds:spark_sidestep` |
| `arcaneguilds:lightning_dragon_slayer` | 221 | 370 | 59.7% | 4.5 | `arcaneguilds:pool_b_lightning_dragons_thunderwing,arcaneguilds:roaring_thunder,arcaneguilds:lightning_dragons_static_guard,arcaneguilds:thunder_flicker` |
| `arcaneguilds:lightning_god_slayer` | 156 | 370 | 42.2% | 4.5 | `arcaneguilds:pool_b_lightning_gods_obsidian_bolt,arcaneguilds:pool_b_lightning_gods_thunderwheel,arcaneguilds:lightning_gods_static_ward,arcaneguilds:black_spark_step` |
| `arcaneguilds:memory_make` | 218 | 370 | 58.9% | 4.5 | `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade,arcaneguilds:memory_make_showering_ancient_wisdom,arcaneguilds:memory_make_mirror_shield,arcaneguilds:recall_slip` |
| `arcaneguilds:poison_dragon_slayer` | 230 | 370 | 62.2% | 4.5 | `arcaneguilds:pool_b_poison_dragons_fang_scatter,arcaneguilds:pool_b_poison_dragons_viper_wheel,arcaneguilds:poison_dragons_toxic_wall,arcaneguilds:venom_sway` |
| `arcaneguilds:script_magic` | 214 | 370 | 57.8% | 11.6 | `arcaneguilds:pool_b_dark_ecriture_panic,arcaneguilds:pool_b_jutsu_shiki_binding_clause,arcaneguilds:dark_ecriture_reflection,arcaneguilds:rune_veil_step` |
| `arcaneguilds:seith_magic` | 200 | 370 | 54.1% | 10.8 | `arcaneguilds:line_formation,arcaneguilds:spirit_lance,arcaneguilds:x_formation,arcaneguilds:puppet_sway` |
| `arcaneguilds:sensory_link` | 159 | 370 | 43.0% | 10.8 | `arcaneguilds:maguilty_sodom,arcaneguilds:pool_b_maguilty_second_pulse,arcaneguilds:pool_b_maguilty_empathy_ward,arcaneguilds:sense_thread_step` |
| `arcaneguilds:shadow_dragon_slayer` | 296 | 370 | 80.0% | 4.5 | `arcaneguilds:shadow_dragons_hollow_roar,arcaneguilds:white_shadow_dragons_twilight_wing,arcaneguilds:shadow_dragons_shade_wall,arcaneguilds:shadow_step` |
| `arcaneguilds:sky_dragon_slayer` | 222 | 370 | 60.0% | 4.5 | `arcaneguilds:pool_b_sky_dragons_crosswind_step,arcaneguilds:shattering_light_sky_drill,arcaneguilds:vernier,arcaneguilds:breeze_slip` |
| `arcaneguilds:sky_god_slayer` | 238 | 370 | 64.3% | 3.5 | `arcaneguilds:sky_gods_wind_lance,arcaneguilds:sky_gods_storm_crown,arcaneguilds:sky_gods_healing_wind,arcaneguilds:dark_squall_step` |
| `arcaneguilds:solid_script` | 217 | 370 | 58.6% | 9.5 | `arcaneguilds:solid_script_oil,arcaneguilds:solid_script_bullet,arcaneguilds:solid_script_guard,arcaneguilds:solid_script_slip` |
| `arcaneguilds:sword_magic` | 213 | 370 | 57.6% | 10.9 | `arcaneguilds:requip_twin_blades,arcaneguilds:requip_sword_storm,arcaneguilds:requip_guard_shield,arcaneguilds:parry_step` |
| `arcaneguilds:teleport` | 207 | 370 | 55.9% | 10.0 | `arcaneguilds:pool_b_direct_line_false_exit,arcaneguilds:direct_line_scatter,arcaneguilds:direct_line_ambush,arcaneguilds:direct_line_doorway` |
| `arcaneguilds:titan` | 16 | 370 | 4.3% | 4.1 | `arcaneguilds:giant_fist,arcaneguilds:giant_ground_pound,arcaneguilds:pool_b_giant_knee_guard,arcaneguilds:heavy_sidestep` |
| `arcaneguilds:water` | 111 | 370 | 30.0% | 9.0 | `arcaneguilds:water_ray,arcaneguilds:water_lock,arcaneguilds:water_dome,arcaneguilds:water_slip` |
| `arcaneguilds:white_dragon_slayer` | 129 | 370 | 34.9% | 4.5 | `arcaneguilds:white_dragons_dawn_dive,arcaneguilds:white_dragons_roar,arcaneguilds:white_dragons_radiant_wall,arcaneguilds:gleam_step` |
| `arcaneguilds:wind` | 224 | 370 | 60.5% | 13.0 | `arcaneguilds:pool_b_wind_funnel,arcaneguilds:vacuum_burst,arcaneguilds:tailwind_veil,arcaneguilds:gale_step` |

### Top damage spells (total across 7,030 duels)
| Spell | Total damage |
| --- | ---: |
| `arcaneguilds:pool_b_fiend_step` | 40073.2 |
| `arcaneguilds:pool_b_dark_ecriture_panic` | 39036.0 |
| `arcaneguilds:solid_script_oil` | 36938.4 |
| `arcaneguilds:line_formation` | 34294.2 |
| `arcaneguilds:maguilty_sodom` | 33020.9 |
| `arcaneguilds:water_ray` | 32976.1 |
| `arcaneguilds:pool_b_iron_dragons_foot_blade` | 32763.0 |
| `arcaneguilds:sky_gods_wind_lance` | 32215.7 |
| `arcaneguilds:beast_arm_stone_bull` | 31856.8 |
| `arcaneguilds:pool_b_ice_devils_zeroth_hook` | 29406.9 |
| `arcaneguilds:pool_b_sky_dragons_crosswind_step` | 27924.9 |
| `arcaneguilds:urano_metria` | 27799.7 |
| `arcaneguilds:shadow_dragons_hollow_roar` | 27502.1 |
| `arcaneguilds:explosion_cards` | 27319.2 |
| `arcaneguilds:pool_b_magnetic_arc` | 27207.2 |

### Top hold-time spells (total ticks across 7,030 duels)
| Spell | Total hold ticks |
| --- | ---: |
| `arcaneguilds:demonic_chains` | 35500 |
| `arcaneguilds:pool_b_jutsu_shiki_binding_clause` | 35400 |
| `arcaneguilds:pool_b_iron_dragons_chain_vise` | 22680 |
| `arcaneguilds:water_lock` | 17880 |
| `arcaneguilds:pool_b_ice_devils_zeroth_chain` | 14112 |
| `arcaneguilds:fire_pillar` | 13840 |
| `arcaneguilds:spirit_lance` | 12440 |
| `arcaneguilds:pool_b_maguilty_second_pulse` | 9320 |
| `arcaneguilds:solid_script_bullet` | 8440 |
| `arcaneguilds:ricochet` | 5840 |

## Proposed fixes for Evan (NOT applied yet — awaiting approval)
> **Important:** None of the per-spell changes below have been applied. Slayer moves are flagged because Claude is building Part 6 on `magic/p4-slayers` — do not edit Slayer data on this branch.

### Highest-impact causing spells across `> 75%` matchups
| Spell | School | Matchups >75% | Current stats | Proposed fix (for Evan's OK) | Why |
| --- | --- | ---: | --- | --- | --- |
| `pool_b_magnetic_arc` | `lightning` | 29 | `lane`, `dmg=12`, `cost=8`, `cd=18`, `rng=20` | Raise `cost` 8 → 11 and reduce `dmg` 12 → 10 (or `rng` 20 → 16) | Instant 20-block lane triggers hard-to-dodge floor and lets Lightning kite 29/37 schools safely. |
| `thunder_palace` | `lightning` | 29 | `delayed_burst`, `dmg=12`, `cost=10`, `cd=20`, `rng=14` | Raise `cost` 10 → 13 and increase `windup_ticks` by +4t | Wide AoE burst paired with `pool_b_magnetic_arc` + `arc_shield` creates an 84.3% win rate. |
| `shadow_dragons_hollow_roar` *(Slayer — Part 6)* | `shadow_dragon_slayer` | 25 | `strike`, `dmg=17`, `cost=7`, `cd=24`, `rng=5` | Proposal only: `dmg` 17 → 14, `cost` 7 → 10 | High DPS-per-Mana melee burst driving Shadow DS to 80.0%. |
| `white_shadow_dragons_twilight_wing` *(Slayer — Part 6)* | `shadow_dragon_slayer` | 25 | `aoe lane`, `dmg=12`, `cost=7`, `cd=24`, `rng=12` | Proposal only: `cost` 7 → 11, `dmg` 12 → 10 | Cheap mid-range AoE lane rounds out Shadow DS's 80.0% kit. |
| `urano_metria` | `celestial_spirit` | 21 | `dash`, `dmg=12`, `cost=8`, `cd=20`, `rng=10` | Raise `cost` 8 → 12 and give finisher wind-up (`14t`) | High-uptime damaging dash puts Celestial at 70.5% overall. |
| `star_shot` | `celestial_spirit` | 21 | `aoe projectile`, `dmg=12`, `cost=10`, `cd=24`, `rng=18` | Reduce `rng` 18 → 14 or `dmg` 12 → 10 | Pairs with `urano_metria` and `wool_shield` for long-range kiting. |
| `explosion_cards` | `card_magic` | 19 | `projectile`, `dmg=12`, `cost=8`, `cd=20`, `rng=24` | Reduce `rng` 24 → 18 and raise `cost` 8 → 10 | Very long-range pressure (24 blocks) lets Card Magic kite at 13.0 preferred range (70.0% WR). |
| `thunderbolts_fate` | `card_magic` | 19 | `aoe burst`, `dmg=12`, `cost=10`, `cd=20`, `rng=18` | Raise `cost` 10 → 12 or lower `dmg` 12 → 10 | Reliable ranged burst complementing `explosion_cards`. |
| `pool_b_wind_funnel` | `wind` | 18 | `lane`, `dmg=13`, `cost=8`, `cd=20`, `rng=20` | Raise `cost` 8 → 11 and `dmg` 13 → 11 | Instant lane shot at 20-block range pushes Wind to 60.5% and 18 lopsided matchups. |
| `vacuum_burst` | `wind` | 18 | `aoe projectile`, `dmg=14`, `cost=12`, `cd=30`, `rng=22` | Reduce `rng` 22 → 16 | High damage at 22-block range beats short-range brawlers cleanly. |
| `pool_b_arc_of_embodiment_paper_drake` | `arc_of_embodiment` | 17 | `strike`, `dmg=17`, `cost=7`, `cd=23`, `rng=5` | Lower `dmg` 17 → 14, raise `cost` 7 → 10 | Over-tuned damage per Mana for a fast close-range strike (68.6% WR). |
| `beast_arm_stone_bull` | `beast` | 16 | `strike`, `dmg=16`, `cost=8`, `cd=20`, `rng=14` | Reduce `rng` 14 → 8 or `dmg` 16 → 13 | 16-damage strike with 14-block reach out-ranges true melee kits. |
| `pool_b_fiend_step` | `demon` | 15 | `dash`, `dmg=12`, `cost=8`, `cd=20`, `rng=14` | Raise `cost` 8 → 11, reduce `rng` 14 → 10 | #1 total damage spell in the sim (`40,073`); gap-closer + strong hit on low cost. |
| `demonic_chains` | `demon` | 15 | `bind`, `dmg=3`, `cost=10`, `cd=25`, `rng=20` | Trim hold duration by ~25% or `rng` 20 → 16 | #1 total hold-time spell (`35,500` ticks). |
| `pool_b_ice_devils_zeroth_hook` / `zeroth_chain` *(Slayer — Part 6)* | `ice_devil_slayer` | 15 | `dmg=17`, `cost=7`, `cd=23/29` | Proposal only: `dmg` 17 → 14, `cost` 7 → 10 | Cheap 17-damage strike + bind pair pushes Ice DS to 65.1%. |
| `talus` *(weak outlier)* | `earth` | — | `projectile`, `dmg=4`, `cost=8`, `cd=20`, `rng=20` | Raise `dmg` 4 → 10 or `cost` 8 → 5 | Earth's best non-hold damage spell deals only 4 dmg for 8 Mana (`5.7%` WR). |
| `pool_b_giant_knee_guard` *(weak outlier)* | `titan` | — | `aura`, `cost=10`, `cd=16` | Buff mitigation / convert to small shield (1–2 s) | Minor aura leaves Titan (`4.3%` WR) far behind schools with true `:shield`/`:wall` spells. |
| `pool_b_firebreak_guard` *(weak outlier)* | `fire` | — | `aura`, `cost=10`, `cd=14` | Buff mitigation / convert to small shield (1–2 s) | Leaves Fire (`16.5%` WR) out-traded against true shield schools. |

### All matchups over 75% (with winning school's top 1–3 causing spells)
| Matchup | Score (A-B-D) | Max Win % | Winner | Top causing spells |
| --- | :---: | ---: | --- | --- |
| `arcaneguilds:animal_soul vs arcaneguilds:arc_of_embodiment` | 0-10-0 | 100% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake`, `arcaneguilds:embodied_beast` |
| `arcaneguilds:animal_soul vs arcaneguilds:arc_of_time` | 2-8-0 | 80% | `arcaneguilds:arc_of_time` | `arcaneguilds:arc_of_time_slow_field`, `arcaneguilds:pool_b_arc_of_time_unspent_hour` |
| `arcaneguilds:animal_soul vs arcaneguilds:beast` | 9-1-0 | 90% | `arcaneguilds:animal_soul` | `arcaneguilds:animal_soul_burrow`, `arcaneguilds:pool_b_animal_soul_spring_heel` |
| `arcaneguilds:animal_soul vs arcaneguilds:card_magic` | 0-10-0 | 100% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:animal_soul vs arcaneguilds:celestial_spirit` | 0-10-0 | 100% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:animal_soul vs arcaneguilds:demon` | 0-10-0 | 100% | `arcaneguilds:demon` | `arcaneguilds:pool_b_fiend_step`, `arcaneguilds:demonic_chains` |
| `arcaneguilds:animal_soul vs arcaneguilds:earth` | 9-1-0 | 90% | `arcaneguilds:animal_soul` | `arcaneguilds:pool_b_animal_soul_spring_heel`, `arcaneguilds:animal_soul_burrow` |
| `arcaneguilds:animal_soul vs arcaneguilds:fire_dragon_slayer` | 8-2-0 | 80% | `arcaneguilds:animal_soul` | `arcaneguilds:animal_soul_burrow`, `arcaneguilds:pool_b_animal_soul_spring_heel` |
| `arcaneguilds:animal_soul vs arcaneguilds:gravity_sword` | 10-0-0 | 100% | `arcaneguilds:animal_soul` | `arcaneguilds:animal_soul_burrow`, `arcaneguilds:pool_b_animal_soul_spring_heel` |
| `arcaneguilds:animal_soul vs arcaneguilds:guns_magic` | 2-8-0 | 80% | `arcaneguilds:guns_magic` | `arcaneguilds:freeze_round`, `arcaneguilds:pool_b_crossfire_round`, `arcaneguilds:ricochet` |
| `arcaneguilds:animal_soul vs arcaneguilds:heavenly_body` | 0-10-0 | 100% | `arcaneguilds:heavenly_body` | `arcaneguilds:pool_b_heavenly_body_zodiac_arc`, `arcaneguilds:heavenly_body_orbit` |
| `arcaneguilds:animal_soul vs arcaneguilds:ice_devil_slayer` | 2-8-0 | 80% | `arcaneguilds:ice_devil_slayer` | `arcaneguilds:pool_b_ice_devils_zeroth_hook`, `arcaneguilds:pool_b_ice_devils_zeroth_chain` |
| `arcaneguilds:animal_soul vs arcaneguilds:lightning` | 0-10-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:animal_soul vs arcaneguilds:lightning_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:lightning_dragon_slayer` | `arcaneguilds:pool_b_lightning_dragons_thunderwing`, `arcaneguilds:roaring_thunder` |
| `arcaneguilds:animal_soul vs arcaneguilds:lightning_god_slayer` | 8-2-0 | 80% | `arcaneguilds:animal_soul` | `arcaneguilds:animal_soul_burrow`, `arcaneguilds:pool_b_animal_soul_spring_heel` |
| `arcaneguilds:animal_soul vs arcaneguilds:poison_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:poison_dragon_slayer` | `arcaneguilds:pool_b_poison_dragons_fang_scatter`, `arcaneguilds:pool_b_poison_dragons_viper_wheel` |
| `arcaneguilds:animal_soul vs arcaneguilds:script_magic` | 0-10-0 | 100% | `arcaneguilds:script_magic` | `arcaneguilds:pool_b_dark_ecriture_panic`, `arcaneguilds:pool_b_jutsu_shiki_binding_clause` |
| `arcaneguilds:animal_soul vs arcaneguilds:seith_magic` | 0-10-0 | 100% | `arcaneguilds:seith_magic` | `arcaneguilds:line_formation`, `arcaneguilds:spirit_lance` |
| `arcaneguilds:animal_soul vs arcaneguilds:sensory_link` | 0-10-0 | 100% | `arcaneguilds:sensory_link` | `arcaneguilds:maguilty_sodom`, `arcaneguilds:pool_b_maguilty_second_pulse` |
| `arcaneguilds:animal_soul vs arcaneguilds:shadow_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:animal_soul vs arcaneguilds:solid_script` | 0-10-0 | 100% | `arcaneguilds:solid_script` | `arcaneguilds:solid_script_oil`, `arcaneguilds:solid_script_bullet` |
| `arcaneguilds:animal_soul vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:animal_soul` | `arcaneguilds:animal_soul_burrow`, `arcaneguilds:pool_b_animal_soul_spring_heel` |
| `arcaneguilds:animal_soul vs arcaneguilds:water` | 2-8-0 | 80% | `arcaneguilds:water` | `arcaneguilds:water_ray`, `arcaneguilds:water_lock` |
| `arcaneguilds:animal_soul vs arcaneguilds:wind` | 0-10-0 | 100% | `arcaneguilds:wind` | `arcaneguilds:pool_b_wind_funnel`, `arcaneguilds:vacuum_burst` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:arc_of_time` | 2-8-0 | 80% | `arcaneguilds:arc_of_time` | `arcaneguilds:pool_b_arc_of_time_unspent_hour`, `arcaneguilds:arc_of_time_slow_field` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:beast` | 8-2-0 | 80% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake`, `arcaneguilds:embodied_beast` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:crash` | 10-0-0 | 100% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake`, `arcaneguilds:embodied_beast` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:earth` | 10-0-0 | 100% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake`, `arcaneguilds:embodied_beast` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:edolas_staves` | 10-0-0 | 100% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake`, `arcaneguilds:embodied_beast` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:fire` | 10-0-0 | 100% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake`, `arcaneguilds:embodied_beast` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:fire_god_slayer` | 10-0-0 | 100% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake`, `arcaneguilds:embodied_beast` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:guns_magic` | 9-1-0 | 90% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake`, `arcaneguilds:embodied_beast` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:ice_devil_slayer` | 1-9-0 | 90% | `arcaneguilds:ice_devil_slayer` | `arcaneguilds:pool_b_ice_devils_zeroth_hook`, `arcaneguilds:pool_b_ice_devils_zeroth_chain` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:ice_make` | 9-1-0 | 90% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake`, `arcaneguilds:embodied_beast` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:lightning` | 2-8-0 | 80% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:lightning_dragon_slayer` | 8-2-0 | 80% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake`, `arcaneguilds:embodied_beast` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:lightning_god_slayer` | 9-1-0 | 90% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake`, `arcaneguilds:embodied_beast` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:memory_make` | 9-1-0 | 90% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake`, `arcaneguilds:embodied_beast` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:sensory_link` | 8-2-0 | 80% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:embodied_beast`, `arcaneguilds:pool_b_arc_of_embodiment_paper_drake` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:shadow_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:sky_dragon_slayer` | 9-1-0 | 90% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake`, `arcaneguilds:embodied_beast` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:solid_script` | 8-2-0 | 80% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake`, `arcaneguilds:embodied_beast` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:pool_b_arc_of_embodiment_paper_drake`, `arcaneguilds:embodied_beast` |
| `arcaneguilds:arc_of_embodiment vs arcaneguilds:water` | 9-1-0 | 90% | `arcaneguilds:arc_of_embodiment` | `arcaneguilds:embodied_beast`, `arcaneguilds:pool_b_arc_of_embodiment_paper_drake` |
| `arcaneguilds:arc_of_time vs arcaneguilds:beast` | 10-0-0 | 100% | `arcaneguilds:arc_of_time` | `arcaneguilds:pool_b_arc_of_time_unspent_hour`, `arcaneguilds:arc_of_time_slow_field` |
| `arcaneguilds:arc_of_time vs arcaneguilds:celestial_spirit` | 1-9-0 | 90% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:arc_of_time vs arcaneguilds:crash` | 10-0-0 | 100% | `arcaneguilds:arc_of_time` | `arcaneguilds:pool_b_arc_of_time_unspent_hour`, `arcaneguilds:arc_of_time_slow_field` |
| `arcaneguilds:arc_of_time vs arcaneguilds:earth` | 10-0-0 | 100% | `arcaneguilds:arc_of_time` | `arcaneguilds:pool_b_arc_of_time_unspent_hour`, `arcaneguilds:arc_of_time_slow_field` |
| `arcaneguilds:arc_of_time vs arcaneguilds:fire` | 8-2-0 | 80% | `arcaneguilds:arc_of_time` | `arcaneguilds:pool_b_arc_of_time_unspent_hour`, `arcaneguilds:arc_of_time_slow_field` |
| `arcaneguilds:arc_of_time vs arcaneguilds:fire_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:fire_dragon_slayer` | `arcaneguilds:pool_b_fire_dragons_blazing_dive`, `arcaneguilds:fire_dragons_freestyle`, `arcaneguilds:pool_b_fire_dragons_furnace_tail` |
| `arcaneguilds:arc_of_time vs arcaneguilds:fire_god_slayer` | 10-0-0 | 100% | `arcaneguilds:arc_of_time` | `arcaneguilds:arc_of_time_slow_field`, `arcaneguilds:pool_b_arc_of_time_unspent_hour` |
| `arcaneguilds:arc_of_time vs arcaneguilds:iron_dragon_slayer` | 8-2-0 | 80% | `arcaneguilds:arc_of_time` | `arcaneguilds:pool_b_arc_of_time_unspent_hour`, `arcaneguilds:arc_of_time_slow_field` |
| `arcaneguilds:arc_of_time vs arcaneguilds:lightning` | 0-10-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:arc_of_time vs arcaneguilds:lightning_god_slayer` | 8-2-0 | 80% | `arcaneguilds:arc_of_time` | `arcaneguilds:pool_b_arc_of_time_unspent_hour`, `arcaneguilds:arc_of_time_slow_field` |
| `arcaneguilds:arc_of_time vs arcaneguilds:poison_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:poison_dragon_slayer` | `arcaneguilds:pool_b_poison_dragons_fang_scatter`, `arcaneguilds:pool_b_poison_dragons_viper_wheel` |
| `arcaneguilds:arc_of_time vs arcaneguilds:shadow_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:arc_of_time vs arcaneguilds:teleport` | 0-10-0 | 100% | `arcaneguilds:teleport` | `arcaneguilds:direct_line_doorway`, `arcaneguilds:pool_b_direct_line_false_exit`, `arcaneguilds:direct_line_scatter` |
| `arcaneguilds:arc_of_time vs arcaneguilds:titan` | 9-1-0 | 90% | `arcaneguilds:arc_of_time` | `arcaneguilds:pool_b_arc_of_time_unspent_hour`, `arcaneguilds:arc_of_time_slow_field` |
| `arcaneguilds:arc_of_time vs arcaneguilds:water` | 8-2-0 | 80% | `arcaneguilds:arc_of_time` | `arcaneguilds:pool_b_arc_of_time_unspent_hour`, `arcaneguilds:arc_of_time_slow_field` |
| `arcaneguilds:arc_of_time vs arcaneguilds:white_dragon_slayer` | 10-0-0 | 100% | `arcaneguilds:arc_of_time` | `arcaneguilds:pool_b_arc_of_time_unspent_hour`, `arcaneguilds:arc_of_time_slow_field` |
| `arcaneguilds:arc_of_time vs arcaneguilds:wind` | 2-8-0 | 80% | `arcaneguilds:wind` | `arcaneguilds:pool_b_wind_funnel`, `arcaneguilds:vacuum_burst` |
| `arcaneguilds:beast vs arcaneguilds:crash` | 10-0-0 | 100% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:beast vs arcaneguilds:demon` | 9-1-0 | 90% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:beast vs arcaneguilds:earth` | 10-0-0 | 100% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:beast vs arcaneguilds:edolas_staves` | 10-0-0 | 100% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:beast vs arcaneguilds:fire` | 9-1-0 | 90% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:beast vs arcaneguilds:fire_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:fire_dragon_slayer` | `arcaneguilds:pool_b_fire_dragons_blazing_dive`, `arcaneguilds:fire_dragons_freestyle`, `arcaneguilds:pool_b_fire_dragons_furnace_tail` |
| `arcaneguilds:beast vs arcaneguilds:fire_god_slayer` | 10-0-0 | 100% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:beast vs arcaneguilds:gravity_sword` | 8-2-0 | 80% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:beast vs arcaneguilds:guns_magic` | 8-2-0 | 80% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:beast vs arcaneguilds:high_speed` | 8-2-0 | 80% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:beast vs arcaneguilds:lightning_god_slayer` | 10-0-0 | 100% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:beast vs arcaneguilds:memory_make` | 1-9-0 | 90% | `arcaneguilds:memory_make` | `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade`, `arcaneguilds:memory_make_showering_ancient_wisdom` |
| `arcaneguilds:beast vs arcaneguilds:script_magic` | 9-1-0 | 90% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:beast vs arcaneguilds:seith_magic` | 8-2-0 | 80% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:beast vs arcaneguilds:sensory_link` | 9-1-0 | 90% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:beast vs arcaneguilds:sky_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:sky_dragon_slayer` | `arcaneguilds:pool_b_sky_dragons_crosswind_step`, `arcaneguilds:shattering_light_sky_drill` |
| `arcaneguilds:beast vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:beast vs arcaneguilds:water` | 9-1-0 | 90% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:beast vs arcaneguilds:wind` | 8-2-0 | 80% | `arcaneguilds:beast` | `arcaneguilds:beast_arm_stone_bull`, `arcaneguilds:pool_b_beast_arm_battering_ram` |
| `arcaneguilds:card_magic vs arcaneguilds:crash` | 8-2-0 | 80% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:earth` | 10-0-0 | 100% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:edolas_staves` | 10-0-0 | 100% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:fire` | 10-0-0 | 100% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:fire_dragon_slayer` | 8-2-0 | 80% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:gravity_sword` | 10-0-0 | 100% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:guns_magic` | 9-1-0 | 90% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:heavenly_body` | 8-2-0 | 80% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:high_speed` | 10-0-0 | 100% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:ice_make` | 10-0-0 | 100% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:iron_dragon_slayer` | 8-2-0 | 80% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:lightning` | 2-8-0 | 80% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:card_magic vs arcaneguilds:lightning_god_slayer` | 8-2-0 | 80% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:sensory_link` | 8-2-0 | 80% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:shadow_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:card_magic vs arcaneguilds:sky_god_slayer` | 1-9-0 | 90% | `arcaneguilds:sky_god_slayer` | `arcaneguilds:sky_gods_wind_lance`, `arcaneguilds:sky_gods_storm_crown` |
| `arcaneguilds:card_magic vs arcaneguilds:teleport` | 9-1-0 | 90% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:water` | 9-1-0 | 90% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:white_dragon_slayer` | 8-2-0 | 80% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:card_magic vs arcaneguilds:wind` | 9-1-0 | 90% | `arcaneguilds:card_magic` | `arcaneguilds:explosion_cards`, `arcaneguilds:thunderbolts_fate` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:crash` | 8-2-0 | 80% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:demon` | 2-8-0 | 80% | `arcaneguilds:demon` | `arcaneguilds:pool_b_fiend_step`, `arcaneguilds:demonic_chains` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:earth` | 10-0-0 | 100% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:edolas_staves` | 10-0-0 | 100% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:fire` | 10-0-0 | 100% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:fire_dragon_slayer` | 9-1-0 | 90% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:fire_god_slayer` | 10-0-0 | 100% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:gravity_sword` | 10-0-0 | 100% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:high_speed` | 9-1-0 | 90% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:ice_devil_slayer` | 9-1-0 | 90% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:ice_make` | 10-0-0 | 100% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:iron_dragon_slayer` | 9-1-0 | 90% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:lightning` | 1-9-0 | 90% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:lightning_god_slayer` | 10-0-0 | 100% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:memory_make` | 9-1-0 | 90% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:poison_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:poison_dragon_slayer` | `arcaneguilds:pool_b_poison_dragons_fang_scatter`, `arcaneguilds:pool_b_poison_dragons_viper_wheel` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:seith_magic` | 8-2-0 | 80% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:shadow_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:sky_god_slayer` | 2-8-0 | 80% | `arcaneguilds:sky_god_slayer` | `arcaneguilds:sky_gods_wind_lance`, `arcaneguilds:sky_gods_storm_crown` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:sword_magic` | 8-2-0 | 80% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:teleport` | 10-0-0 | 100% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:water` | 8-2-0 | 80% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:celestial_spirit vs arcaneguilds:white_dragon_slayer` | 9-1-0 | 90% | `arcaneguilds:celestial_spirit` | `arcaneguilds:urano_metria`, `arcaneguilds:star_shot` |
| `arcaneguilds:crash vs arcaneguilds:demon` | 8-2-0 | 80% | `arcaneguilds:crash` | `arcaneguilds:pool_b_crash_wedge_blow`, `arcaneguilds:crash_collapse` |
| `arcaneguilds:crash vs arcaneguilds:earth` | 10-0-0 | 100% | `arcaneguilds:crash` | `arcaneguilds:pool_b_crash_wedge_blow`, `arcaneguilds:crash_collapse` |
| `arcaneguilds:crash vs arcaneguilds:edolas_staves` | 8-2-0 | 80% | `arcaneguilds:crash` | `arcaneguilds:pool_b_crash_wedge_blow`, `arcaneguilds:crash_collapse` |
| `arcaneguilds:crash vs arcaneguilds:fire` | 10-0-0 | 100% | `arcaneguilds:crash` | `arcaneguilds:pool_b_crash_wedge_blow`, `arcaneguilds:crash_collapse` |
| `arcaneguilds:crash vs arcaneguilds:fire_god_slayer` | 10-0-0 | 100% | `arcaneguilds:crash` | `arcaneguilds:crash_collapse`, `arcaneguilds:pool_b_crash_wedge_blow` |
| `arcaneguilds:crash vs arcaneguilds:heavenly_body` | 9-1-0 | 90% | `arcaneguilds:crash` | `arcaneguilds:pool_b_crash_wedge_blow`, `arcaneguilds:crash_collapse` |
| `arcaneguilds:crash vs arcaneguilds:high_speed` | 9-1-0 | 90% | `arcaneguilds:crash` | `arcaneguilds:pool_b_crash_wedge_blow`, `arcaneguilds:crash_collapse` |
| `arcaneguilds:crash vs arcaneguilds:ice_devil_slayer` | 2-8-0 | 80% | `arcaneguilds:ice_devil_slayer` | `arcaneguilds:pool_b_ice_devils_zeroth_hook`, `arcaneguilds:pool_b_ice_devils_zeroth_chain` |
| `arcaneguilds:crash vs arcaneguilds:iron_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:iron_dragon_slayer` | `arcaneguilds:pool_b_iron_dragons_foot_blade`, `arcaneguilds:pool_b_iron_dragons_chain_vise` |
| `arcaneguilds:crash vs arcaneguilds:lightning` | 1-9-0 | 90% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:crash vs arcaneguilds:lightning_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:lightning_dragon_slayer` | `arcaneguilds:pool_b_lightning_dragons_thunderwing`, `arcaneguilds:roaring_thunder` |
| `arcaneguilds:crash vs arcaneguilds:lightning_god_slayer` | 10-0-0 | 100% | `arcaneguilds:crash` | `arcaneguilds:pool_b_crash_wedge_blow`, `arcaneguilds:crash_collapse` |
| `arcaneguilds:crash vs arcaneguilds:script_magic` | 9-1-0 | 90% | `arcaneguilds:crash` | `arcaneguilds:pool_b_crash_wedge_blow`, `arcaneguilds:crash_collapse` |
| `arcaneguilds:crash vs arcaneguilds:seith_magic` | 9-1-0 | 90% | `arcaneguilds:crash` | `arcaneguilds:pool_b_crash_wedge_blow`, `arcaneguilds:crash_collapse` |
| `arcaneguilds:crash vs arcaneguilds:sensory_link` | 9-1-0 | 90% | `arcaneguilds:crash` | `arcaneguilds:pool_b_crash_wedge_blow`, `arcaneguilds:crash_collapse` |
| `arcaneguilds:crash vs arcaneguilds:solid_script` | 2-8-0 | 80% | `arcaneguilds:solid_script` | `arcaneguilds:solid_script_oil`, `arcaneguilds:solid_script_bullet` |
| `arcaneguilds:crash vs arcaneguilds:teleport` | 2-8-0 | 80% | `arcaneguilds:teleport` | `arcaneguilds:direct_line_doorway`, `arcaneguilds:pool_b_direct_line_false_exit`, `arcaneguilds:direct_line_scatter` |
| `arcaneguilds:crash vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:crash` | `arcaneguilds:pool_b_crash_wedge_blow`, `arcaneguilds:crash_collapse` |
| `arcaneguilds:crash vs arcaneguilds:water` | 10-0-0 | 100% | `arcaneguilds:crash` | `arcaneguilds:pool_b_crash_wedge_blow`, `arcaneguilds:crash_collapse` |
| `arcaneguilds:crash vs arcaneguilds:white_dragon_slayer` | 8-2-0 | 80% | `arcaneguilds:crash` | `arcaneguilds:pool_b_crash_wedge_blow`, `arcaneguilds:crash_collapse` |
| `arcaneguilds:crash vs arcaneguilds:wind` | 8-2-0 | 80% | `arcaneguilds:crash` | `arcaneguilds:pool_b_crash_wedge_blow`, `arcaneguilds:crash_collapse` |
| `arcaneguilds:demon vs arcaneguilds:earth` | 10-0-0 | 100% | `arcaneguilds:demon` | `arcaneguilds:pool_b_fiend_step`, `arcaneguilds:demonic_chains` |
| `arcaneguilds:demon vs arcaneguilds:edolas_staves` | 10-0-0 | 100% | `arcaneguilds:demon` | `arcaneguilds:pool_b_fiend_step`, `arcaneguilds:demonic_chains` |
| `arcaneguilds:demon vs arcaneguilds:fire` | 10-0-0 | 100% | `arcaneguilds:demon` | `arcaneguilds:pool_b_fiend_step`, `arcaneguilds:demonic_chains` |
| `arcaneguilds:demon vs arcaneguilds:fire_dragon_slayer` | 10-0-0 | 100% | `arcaneguilds:demon` | `arcaneguilds:pool_b_fiend_step`, `arcaneguilds:demonic_chains` |
| `arcaneguilds:demon vs arcaneguilds:fire_god_slayer` | 9-1-0 | 90% | `arcaneguilds:demon` | `arcaneguilds:pool_b_fiend_step`, `arcaneguilds:demonic_chains` |
| `arcaneguilds:demon vs arcaneguilds:gravity_sword` | 10-0-0 | 100% | `arcaneguilds:demon` | `arcaneguilds:pool_b_fiend_step`, `arcaneguilds:demonic_chains` |
| `arcaneguilds:demon vs arcaneguilds:guns_magic` | 8-2-0 | 80% | `arcaneguilds:demon` | `arcaneguilds:pool_b_fiend_step`, `arcaneguilds:demonic_chains` |
| `arcaneguilds:demon vs arcaneguilds:high_speed` | 10-0-0 | 100% | `arcaneguilds:demon` | `arcaneguilds:pool_b_fiend_step`, `arcaneguilds:demonic_chains` |
| `arcaneguilds:demon vs arcaneguilds:ice_devil_slayer` | 2-8-0 | 80% | `arcaneguilds:ice_devil_slayer` | `arcaneguilds:pool_b_ice_devils_zeroth_hook`, `arcaneguilds:pool_b_ice_devils_zeroth_chain` |
| `arcaneguilds:demon vs arcaneguilds:ice_make` | 9-1-0 | 90% | `arcaneguilds:demon` | `arcaneguilds:pool_b_fiend_step`, `arcaneguilds:demonic_chains` |
| `arcaneguilds:demon vs arcaneguilds:lightning` | 1-9-0 | 90% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:demon vs arcaneguilds:lightning_god_slayer` | 10-0-0 | 100% | `arcaneguilds:demon` | `arcaneguilds:pool_b_fiend_step`, `arcaneguilds:demonic_chains` |
| `arcaneguilds:demon vs arcaneguilds:shadow_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:demon vs arcaneguilds:sky_god_slayer` | 2-8-0 | 80% | `arcaneguilds:sky_god_slayer` | `arcaneguilds:sky_gods_wind_lance`, `arcaneguilds:sky_gods_storm_crown` |
| `arcaneguilds:demon vs arcaneguilds:sword_magic` | 9-1-0 | 90% | `arcaneguilds:demon` | `arcaneguilds:pool_b_fiend_step`, `arcaneguilds:demonic_chains` |
| `arcaneguilds:demon vs arcaneguilds:teleport` | 9-1-0 | 90% | `arcaneguilds:demon` | `arcaneguilds:pool_b_fiend_step`, `arcaneguilds:demonic_chains` |
| `arcaneguilds:demon vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:demon` | `arcaneguilds:pool_b_fiend_step`, `arcaneguilds:demonic_chains` |
| `arcaneguilds:earth vs arcaneguilds:edolas_staves` | 0-10-0 | 100% | `arcaneguilds:edolas_staves` | `arcaneguilds:sky_pillar`, `arcaneguilds:ground_shattering_wave` |
| `arcaneguilds:earth vs arcaneguilds:fire_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:fire_dragon_slayer` | `arcaneguilds:fire_dragons_freestyle`, `arcaneguilds:pool_b_fire_dragons_blazing_dive`, `arcaneguilds:pool_b_fire_dragons_furnace_tail` |
| `arcaneguilds:earth vs arcaneguilds:gravity_sword` | 0-10-0 | 100% | `arcaneguilds:gravity_sword` | `arcaneguilds:pool_b_orbit_kata`, `arcaneguilds:rise_kata`, `arcaneguilds:strength_kata` |
| `arcaneguilds:earth vs arcaneguilds:guns_magic` | 0-10-0 | 100% | `arcaneguilds:guns_magic` | `arcaneguilds:pool_b_crossfire_round`, `arcaneguilds:freeze_round`, `arcaneguilds:ricochet` |
| `arcaneguilds:earth vs arcaneguilds:heavenly_body` | 0-10-0 | 100% | `arcaneguilds:heavenly_body` | `arcaneguilds:pool_b_heavenly_body_zodiac_arc`, `arcaneguilds:heavenly_body_orbit` |
| `arcaneguilds:earth vs arcaneguilds:high_speed` | 0-10-0 | 100% | `arcaneguilds:high_speed` | `arcaneguilds:pool_b_high_speed_switchback`, `arcaneguilds:high_speed_comet_drop` |
| `arcaneguilds:earth vs arcaneguilds:ice_devil_slayer` | 0-10-0 | 100% | `arcaneguilds:ice_devil_slayer` | `arcaneguilds:pool_b_ice_devils_zeroth_hook`, `arcaneguilds:pool_b_ice_devils_zeroth_chain` |
| `arcaneguilds:earth vs arcaneguilds:ice_make` | 1-9-0 | 90% | `arcaneguilds:ice_make` | `arcaneguilds:ice_make_eagle`, `arcaneguilds:pool_b_ice_make_cold_slicer` |
| `arcaneguilds:earth vs arcaneguilds:iron_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:iron_dragon_slayer` | `arcaneguilds:pool_b_iron_dragons_foot_blade`, `arcaneguilds:pool_b_iron_dragons_chain_vise` |
| `arcaneguilds:earth vs arcaneguilds:lightning` | 0-10-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:earth vs arcaneguilds:lightning_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:lightning_dragon_slayer` | `arcaneguilds:pool_b_lightning_dragons_thunderwing`, `arcaneguilds:roaring_thunder` |
| `arcaneguilds:earth vs arcaneguilds:lightning_god_slayer` | 0-10-0 | 100% | `arcaneguilds:lightning_god_slayer` | `arcaneguilds:pool_b_lightning_gods_thunderwheel`, `arcaneguilds:pool_b_lightning_gods_obsidian_bolt` |
| `arcaneguilds:earth vs arcaneguilds:memory_make` | 0-10-0 | 100% | `arcaneguilds:memory_make` | `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade`, `arcaneguilds:memory_make_showering_ancient_wisdom` |
| `arcaneguilds:earth vs arcaneguilds:poison_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:poison_dragon_slayer` | `arcaneguilds:pool_b_poison_dragons_fang_scatter`, `arcaneguilds:pool_b_poison_dragons_viper_wheel` |
| `arcaneguilds:earth vs arcaneguilds:script_magic` | 1-9-0 | 90% | `arcaneguilds:script_magic` | `arcaneguilds:pool_b_dark_ecriture_panic`, `arcaneguilds:pool_b_jutsu_shiki_binding_clause` |
| `arcaneguilds:earth vs arcaneguilds:seith_magic` | 2-8-0 | 80% | `arcaneguilds:seith_magic` | `arcaneguilds:line_formation`, `arcaneguilds:spirit_lance` |
| `arcaneguilds:earth vs arcaneguilds:sensory_link` | 1-9-0 | 90% | `arcaneguilds:sensory_link` | `arcaneguilds:maguilty_sodom`, `arcaneguilds:pool_b_maguilty_second_pulse` |
| `arcaneguilds:earth vs arcaneguilds:shadow_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:earth vs arcaneguilds:sky_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:sky_dragon_slayer` | `arcaneguilds:pool_b_sky_dragons_crosswind_step`, `arcaneguilds:shattering_light_sky_drill` |
| `arcaneguilds:earth vs arcaneguilds:sky_god_slayer` | 0-10-0 | 100% | `arcaneguilds:sky_god_slayer` | `arcaneguilds:sky_gods_wind_lance`, `arcaneguilds:sky_gods_storm_crown` |
| `arcaneguilds:earth vs arcaneguilds:solid_script` | 1-9-0 | 90% | `arcaneguilds:solid_script` | `arcaneguilds:solid_script_oil`, `arcaneguilds:solid_script_bullet` |
| `arcaneguilds:earth vs arcaneguilds:sword_magic` | 0-10-0 | 100% | `arcaneguilds:sword_magic` | `arcaneguilds:requip_twin_blades`, `arcaneguilds:requip_sword_storm` |
| `arcaneguilds:earth vs arcaneguilds:teleport` | 0-10-0 | 100% | `arcaneguilds:teleport` | `arcaneguilds:direct_line_doorway`, `arcaneguilds:pool_b_direct_line_false_exit`, `arcaneguilds:direct_line_scatter` |
| `arcaneguilds:earth vs arcaneguilds:water` | 0-10-0 | 100% | `arcaneguilds:water` | `arcaneguilds:water_ray`, `arcaneguilds:water_lock` |
| `arcaneguilds:earth vs arcaneguilds:white_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:white_dragon_slayer` | `arcaneguilds:white_dragons_roar`, `arcaneguilds:white_dragons_dawn_dive` |
| `arcaneguilds:earth vs arcaneguilds:wind` | 0-10-0 | 100% | `arcaneguilds:wind` | `arcaneguilds:pool_b_wind_funnel`, `arcaneguilds:vacuum_burst` |
| `arcaneguilds:edolas_staves vs arcaneguilds:fire` | 9-1-0 | 90% | `arcaneguilds:edolas_staves` | `arcaneguilds:sky_pillar`, `arcaneguilds:ground_shattering_wave` |
| `arcaneguilds:edolas_staves vs arcaneguilds:fire_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:fire_dragon_slayer` | `arcaneguilds:fire_dragons_freestyle`, `arcaneguilds:pool_b_fire_dragons_furnace_tail`, `arcaneguilds:pool_b_fire_dragons_blazing_dive` |
| `arcaneguilds:edolas_staves vs arcaneguilds:fire_god_slayer` | 2-8-0 | 80% | `arcaneguilds:fire_god_slayer` | `arcaneguilds:pool_b_fire_gods_coalstorm`, `arcaneguilds:pool_b_fire_gods_obsidian_wake` |
| `arcaneguilds:edolas_staves vs arcaneguilds:gravity_sword` | 9-1-0 | 90% | `arcaneguilds:edolas_staves` | `arcaneguilds:ground_shattering_wave`, `arcaneguilds:sky_pillar` |
| `arcaneguilds:edolas_staves vs arcaneguilds:guns_magic` | 1-9-0 | 90% | `arcaneguilds:guns_magic` | `arcaneguilds:freeze_round`, `arcaneguilds:pool_b_crossfire_round`, `arcaneguilds:ricochet` |
| `arcaneguilds:edolas_staves vs arcaneguilds:heavenly_body` | 1-9-0 | 90% | `arcaneguilds:heavenly_body` | `arcaneguilds:pool_b_heavenly_body_zodiac_arc`, `arcaneguilds:heavenly_body_orbit` |
| `arcaneguilds:edolas_staves vs arcaneguilds:ice_devil_slayer` | 2-8-0 | 80% | `arcaneguilds:ice_devil_slayer` | `arcaneguilds:pool_b_ice_devils_zeroth_hook`, `arcaneguilds:pool_b_ice_devils_zeroth_chain` |
| `arcaneguilds:edolas_staves vs arcaneguilds:lightning` | 0-10-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:edolas_staves vs arcaneguilds:memory_make` | 2-8-0 | 80% | `arcaneguilds:memory_make` | `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade`, `arcaneguilds:memory_make_showering_ancient_wisdom` |
| `arcaneguilds:edolas_staves vs arcaneguilds:poison_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:poison_dragon_slayer` | `arcaneguilds:pool_b_poison_dragons_fang_scatter`, `arcaneguilds:pool_b_poison_dragons_viper_wheel` |
| `arcaneguilds:edolas_staves vs arcaneguilds:script_magic` | 0-10-0 | 100% | `arcaneguilds:script_magic` | `arcaneguilds:pool_b_dark_ecriture_panic`, `arcaneguilds:pool_b_jutsu_shiki_binding_clause` |
| `arcaneguilds:edolas_staves vs arcaneguilds:seith_magic` | 0-10-0 | 100% | `arcaneguilds:seith_magic` | `arcaneguilds:line_formation`, `arcaneguilds:spirit_lance` |
| `arcaneguilds:edolas_staves vs arcaneguilds:sensory_link` | 0-10-0 | 100% | `arcaneguilds:sensory_link` | `arcaneguilds:maguilty_sodom`, `arcaneguilds:pool_b_maguilty_second_pulse` |
| `arcaneguilds:edolas_staves vs arcaneguilds:shadow_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:edolas_staves vs arcaneguilds:sky_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:sky_dragon_slayer` | `arcaneguilds:pool_b_sky_dragons_crosswind_step`, `arcaneguilds:shattering_light_sky_drill` |
| `arcaneguilds:edolas_staves vs arcaneguilds:sky_god_slayer` | 0-10-0 | 100% | `arcaneguilds:sky_god_slayer` | `arcaneguilds:sky_gods_wind_lance`, `arcaneguilds:sky_gods_storm_crown` |
| `arcaneguilds:edolas_staves vs arcaneguilds:solid_script` | 0-10-0 | 100% | `arcaneguilds:solid_script` | `arcaneguilds:solid_script_oil`, `arcaneguilds:solid_script_bullet` |
| `arcaneguilds:edolas_staves vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:edolas_staves` | `arcaneguilds:ground_shattering_wave`, `arcaneguilds:sky_pillar` |
| `arcaneguilds:edolas_staves vs arcaneguilds:wind` | 1-9-0 | 90% | `arcaneguilds:wind` | `arcaneguilds:pool_b_wind_funnel`, `arcaneguilds:vacuum_burst` |
| `arcaneguilds:fire vs arcaneguilds:fire_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:fire_dragon_slayer` | `arcaneguilds:fire_dragons_freestyle`, `arcaneguilds:pool_b_fire_dragons_blazing_dive`, `arcaneguilds:pool_b_fire_dragons_furnace_tail` |
| `arcaneguilds:fire vs arcaneguilds:guns_magic` | 0-10-0 | 100% | `arcaneguilds:guns_magic` | `arcaneguilds:freeze_round`, `arcaneguilds:pool_b_crossfire_round`, `arcaneguilds:ricochet` |
| `arcaneguilds:fire vs arcaneguilds:heavenly_body` | 0-10-0 | 100% | `arcaneguilds:heavenly_body` | `arcaneguilds:pool_b_heavenly_body_zodiac_arc`, `arcaneguilds:heavenly_body_orbit` |
| `arcaneguilds:fire vs arcaneguilds:ice_devil_slayer` | 1-9-0 | 90% | `arcaneguilds:ice_devil_slayer` | `arcaneguilds:pool_b_ice_devils_zeroth_hook`, `arcaneguilds:pool_b_ice_devils_zeroth_chain` |
| `arcaneguilds:fire vs arcaneguilds:iron_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:iron_dragon_slayer` | `arcaneguilds:pool_b_iron_dragons_foot_blade`, `arcaneguilds:pool_b_iron_dragons_chain_vise` |
| `arcaneguilds:fire vs arcaneguilds:lightning` | 0-10-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:fire vs arcaneguilds:lightning_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:lightning_dragon_slayer` | `arcaneguilds:pool_b_lightning_dragons_thunderwing`, `arcaneguilds:roaring_thunder` |
| `arcaneguilds:fire vs arcaneguilds:lightning_god_slayer` | 0-10-0 | 100% | `arcaneguilds:lightning_god_slayer` | `arcaneguilds:pool_b_lightning_gods_thunderwheel`, `arcaneguilds:pool_b_lightning_gods_obsidian_bolt` |
| `arcaneguilds:fire vs arcaneguilds:memory_make` | 0-10-0 | 100% | `arcaneguilds:memory_make` | `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade`, `arcaneguilds:memory_make_showering_ancient_wisdom` |
| `arcaneguilds:fire vs arcaneguilds:poison_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:poison_dragon_slayer` | `arcaneguilds:pool_b_poison_dragons_fang_scatter`, `arcaneguilds:pool_b_poison_dragons_viper_wheel` |
| `arcaneguilds:fire vs arcaneguilds:script_magic` | 0-10-0 | 100% | `arcaneguilds:script_magic` | `arcaneguilds:pool_b_dark_ecriture_panic`, `arcaneguilds:pool_b_jutsu_shiki_binding_clause` |
| `arcaneguilds:fire vs arcaneguilds:seith_magic` | 0-10-0 | 100% | `arcaneguilds:seith_magic` | `arcaneguilds:line_formation`, `arcaneguilds:spirit_lance` |
| `arcaneguilds:fire vs arcaneguilds:sensory_link` | 0-10-0 | 100% | `arcaneguilds:sensory_link` | `arcaneguilds:maguilty_sodom`, `arcaneguilds:pool_b_maguilty_second_pulse` |
| `arcaneguilds:fire vs arcaneguilds:shadow_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:fire vs arcaneguilds:sky_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:sky_dragon_slayer` | `arcaneguilds:pool_b_sky_dragons_crosswind_step`, `arcaneguilds:shattering_light_sky_drill` |
| `arcaneguilds:fire vs arcaneguilds:sky_god_slayer` | 1-9-0 | 90% | `arcaneguilds:sky_god_slayer` | `arcaneguilds:sky_gods_wind_lance`, `arcaneguilds:sky_gods_storm_crown` |
| `arcaneguilds:fire vs arcaneguilds:solid_script` | 0-10-0 | 100% | `arcaneguilds:solid_script` | `arcaneguilds:solid_script_oil`, `arcaneguilds:solid_script_bullet` |
| `arcaneguilds:fire vs arcaneguilds:sword_magic` | 1-9-0 | 90% | `arcaneguilds:sword_magic` | `arcaneguilds:requip_twin_blades`, `arcaneguilds:requip_sword_storm` |
| `arcaneguilds:fire vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:fire` | `arcaneguilds:pool_b_blue_ember_rake`, `arcaneguilds:fire_pillar` |
| `arcaneguilds:fire vs arcaneguilds:water` | 0-10-0 | 100% | `arcaneguilds:water` | `arcaneguilds:water_ray`, `arcaneguilds:water_lock` |
| `arcaneguilds:fire vs arcaneguilds:white_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:white_dragon_slayer` | `arcaneguilds:white_dragons_roar`, `arcaneguilds:white_dragons_dawn_dive` |
| `arcaneguilds:fire vs arcaneguilds:wind` | 0-10-0 | 100% | `arcaneguilds:wind` | `arcaneguilds:vacuum_burst`, `arcaneguilds:pool_b_wind_funnel` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:fire_god_slayer` | 9-1-0 | 90% | `arcaneguilds:fire_dragon_slayer` | `arcaneguilds:pool_b_fire_dragons_blazing_dive`, `arcaneguilds:fire_dragons_freestyle`, `arcaneguilds:pool_b_fire_dragons_furnace_tail` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:ice_make` | 1-9-0 | 90% | `arcaneguilds:ice_make` | `arcaneguilds:pool_b_ice_make_cold_slicer`, `arcaneguilds:ice_make_eagle` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:iron_dragon_slayer` | 10-0-0 | 100% | `arcaneguilds:fire_dragon_slayer` | `arcaneguilds:pool_b_fire_dragons_blazing_dive`, `arcaneguilds:fire_dragons_freestyle`, `arcaneguilds:pool_b_fire_dragons_furnace_tail` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:lightning` | 0-10-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:lightning_dragon_slayer` | 9-1-0 | 90% | `arcaneguilds:fire_dragon_slayer` | `arcaneguilds:fire_dragons_freestyle`, `arcaneguilds:pool_b_fire_dragons_blazing_dive`, `arcaneguilds:pool_b_fire_dragons_furnace_tail` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:lightning_god_slayer` | 10-0-0 | 100% | `arcaneguilds:fire_dragon_slayer` | `arcaneguilds:fire_dragons_freestyle`, `arcaneguilds:pool_b_fire_dragons_blazing_dive`, `arcaneguilds:pool_b_fire_dragons_furnace_tail` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:memory_make` | 8-2-0 | 80% | `arcaneguilds:fire_dragon_slayer` | `arcaneguilds:fire_dragons_freestyle`, `arcaneguilds:pool_b_fire_dragons_furnace_tail`, `arcaneguilds:pool_b_fire_dragons_blazing_dive` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:poison_dragon_slayer` | 8-2-0 | 80% | `arcaneguilds:fire_dragon_slayer` | `arcaneguilds:fire_dragons_freestyle`, `arcaneguilds:pool_b_fire_dragons_blazing_dive`, `arcaneguilds:pool_b_fire_dragons_furnace_tail` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:script_magic` | 1-9-0 | 90% | `arcaneguilds:script_magic` | `arcaneguilds:pool_b_dark_ecriture_panic`, `arcaneguilds:pool_b_jutsu_shiki_binding_clause` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:shadow_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:sky_dragon_slayer` | 8-2-0 | 80% | `arcaneguilds:fire_dragon_slayer` | `arcaneguilds:fire_dragons_freestyle`, `arcaneguilds:pool_b_fire_dragons_blazing_dive`, `arcaneguilds:pool_b_fire_dragons_furnace_tail` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:sky_god_slayer` | 10-0-0 | 100% | `arcaneguilds:fire_dragon_slayer` | `arcaneguilds:fire_dragons_freestyle`, `arcaneguilds:pool_b_fire_dragons_blazing_dive`, `arcaneguilds:pool_b_fire_dragons_furnace_tail` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:sword_magic` | 0-10-0 | 100% | `arcaneguilds:sword_magic` | `arcaneguilds:requip_twin_blades`, `arcaneguilds:requip_sword_storm` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:teleport` | 0-10-0 | 100% | `arcaneguilds:teleport` | `arcaneguilds:direct_line_doorway`, `arcaneguilds:pool_b_direct_line_false_exit`, `arcaneguilds:direct_line_scatter` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:fire_dragon_slayer` | `arcaneguilds:fire_dragons_freestyle`, `arcaneguilds:pool_b_fire_dragons_blazing_dive`, `arcaneguilds:pool_b_fire_dragons_furnace_tail` |
| `arcaneguilds:fire_dragon_slayer vs arcaneguilds:wind` | 2-8-0 | 80% | `arcaneguilds:wind` | `arcaneguilds:pool_b_wind_funnel`, `arcaneguilds:vacuum_burst` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:high_speed` | 9-1-0 | 90% | `arcaneguilds:fire_god_slayer` | `arcaneguilds:pool_b_fire_gods_obsidian_wake`, `arcaneguilds:pool_b_fire_gods_coalstorm` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:ice_devil_slayer` | 2-8-0 | 80% | `arcaneguilds:ice_devil_slayer` | `arcaneguilds:pool_b_ice_devils_zeroth_hook`, `arcaneguilds:pool_b_ice_devils_zeroth_chain` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:ice_make` | 8-2-0 | 80% | `arcaneguilds:fire_god_slayer` | `arcaneguilds:pool_b_fire_gods_obsidian_wake`, `arcaneguilds:pool_b_fire_gods_coalstorm` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:lightning` | 8-2-0 | 80% | `arcaneguilds:fire_god_slayer` | `arcaneguilds:pool_b_fire_gods_obsidian_wake`, `arcaneguilds:pool_b_fire_gods_coalstorm` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:lightning_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:lightning_dragon_slayer` | `arcaneguilds:pool_b_lightning_dragons_thunderwing`, `arcaneguilds:roaring_thunder` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:lightning_god_slayer` | 8-2-0 | 80% | `arcaneguilds:fire_god_slayer` | `arcaneguilds:pool_b_fire_gods_obsidian_wake`, `arcaneguilds:pool_b_fire_gods_coalstorm` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:memory_make` | 2-8-0 | 80% | `arcaneguilds:memory_make` | `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade`, `arcaneguilds:memory_make_showering_ancient_wisdom` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:script_magic` | 10-0-0 | 100% | `arcaneguilds:fire_god_slayer` | `arcaneguilds:pool_b_fire_gods_obsidian_wake`, `arcaneguilds:pool_b_fire_gods_coalstorm` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:seith_magic` | 9-1-0 | 90% | `arcaneguilds:fire_god_slayer` | `arcaneguilds:pool_b_fire_gods_obsidian_wake`, `arcaneguilds:pool_b_fire_gods_coalstorm` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:sensory_link` | 10-0-0 | 100% | `arcaneguilds:fire_god_slayer` | `arcaneguilds:pool_b_fire_gods_obsidian_wake`, `arcaneguilds:pool_b_fire_gods_coalstorm` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:shadow_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:sky_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:sky_dragon_slayer` | `arcaneguilds:pool_b_sky_dragons_crosswind_step`, `arcaneguilds:shattering_light_sky_drill` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:sky_god_slayer` | 2-8-0 | 80% | `arcaneguilds:sky_god_slayer` | `arcaneguilds:sky_gods_wind_lance`, `arcaneguilds:sky_gods_storm_crown` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:solid_script` | 10-0-0 | 100% | `arcaneguilds:fire_god_slayer` | `arcaneguilds:pool_b_fire_gods_obsidian_wake`, `arcaneguilds:pool_b_fire_gods_coalstorm` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:teleport` | 1-9-0 | 90% | `arcaneguilds:teleport` | `arcaneguilds:direct_line_doorway`, `arcaneguilds:pool_b_direct_line_false_exit`, `arcaneguilds:direct_line_scatter` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:fire_god_slayer` | `arcaneguilds:pool_b_fire_gods_obsidian_wake`, `arcaneguilds:pool_b_fire_gods_coalstorm` |
| `arcaneguilds:fire_god_slayer vs arcaneguilds:water` | 9-1-0 | 90% | `arcaneguilds:fire_god_slayer` | `arcaneguilds:pool_b_fire_gods_obsidian_wake`, `arcaneguilds:pool_b_fire_gods_coalstorm` |
| `arcaneguilds:gravity_sword vs arcaneguilds:heavenly_body` | 0-10-0 | 100% | `arcaneguilds:heavenly_body` | `arcaneguilds:pool_b_heavenly_body_zodiac_arc`, `arcaneguilds:heavenly_body_orbit` |
| `arcaneguilds:gravity_sword vs arcaneguilds:high_speed` | 1-9-0 | 90% | `arcaneguilds:high_speed` | `arcaneguilds:pool_b_high_speed_switchback`, `arcaneguilds:high_speed_comet_drop` |
| `arcaneguilds:gravity_sword vs arcaneguilds:ice_make` | 0-10-0 | 100% | `arcaneguilds:ice_make` | `arcaneguilds:pool_b_ice_make_cold_slicer`, `arcaneguilds:ice_make_eagle` |
| `arcaneguilds:gravity_sword vs arcaneguilds:iron_dragon_slayer` | 9-1-0 | 90% | `arcaneguilds:gravity_sword` | `arcaneguilds:pool_b_orbit_kata`, `arcaneguilds:rise_kata`, `arcaneguilds:strength_kata` |
| `arcaneguilds:gravity_sword vs arcaneguilds:lightning` | 0-10-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:gravity_sword vs arcaneguilds:lightning_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:lightning_dragon_slayer` | `arcaneguilds:pool_b_lightning_dragons_thunderwing`, `arcaneguilds:roaring_thunder` |
| `arcaneguilds:gravity_sword vs arcaneguilds:lightning_god_slayer` | 1-9-0 | 90% | `arcaneguilds:lightning_god_slayer` | `arcaneguilds:pool_b_lightning_gods_thunderwheel`, `arcaneguilds:pool_b_lightning_gods_obsidian_bolt` |
| `arcaneguilds:gravity_sword vs arcaneguilds:memory_make` | 1-9-0 | 90% | `arcaneguilds:memory_make` | `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade`, `arcaneguilds:memory_make_showering_ancient_wisdom` |
| `arcaneguilds:gravity_sword vs arcaneguilds:script_magic` | 0-10-0 | 100% | `arcaneguilds:script_magic` | `arcaneguilds:pool_b_dark_ecriture_panic`, `arcaneguilds:pool_b_jutsu_shiki_binding_clause` |
| `arcaneguilds:gravity_sword vs arcaneguilds:seith_magic` | 0-10-0 | 100% | `arcaneguilds:seith_magic` | `arcaneguilds:line_formation`, `arcaneguilds:spirit_lance` |
| `arcaneguilds:gravity_sword vs arcaneguilds:shadow_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:gravity_sword vs arcaneguilds:solid_script` | 0-10-0 | 100% | `arcaneguilds:solid_script` | `arcaneguilds:solid_script_oil`, `arcaneguilds:solid_script_bullet` |
| `arcaneguilds:gravity_sword vs arcaneguilds:sword_magic` | 0-10-0 | 100% | `arcaneguilds:sword_magic` | `arcaneguilds:requip_twin_blades`, `arcaneguilds:requip_sword_storm` |
| `arcaneguilds:gravity_sword vs arcaneguilds:white_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:white_dragon_slayer` | `arcaneguilds:white_dragons_dawn_dive`, `arcaneguilds:white_dragons_roar` |
| `arcaneguilds:gravity_sword vs arcaneguilds:wind` | 0-10-0 | 100% | `arcaneguilds:wind` | `arcaneguilds:vacuum_burst`, `arcaneguilds:pool_b_wind_funnel` |
| `arcaneguilds:guns_magic vs arcaneguilds:heavenly_body` | 2-8-0 | 80% | `arcaneguilds:heavenly_body` | `arcaneguilds:pool_b_heavenly_body_zodiac_arc`, `arcaneguilds:heavenly_body_orbit` |
| `arcaneguilds:guns_magic vs arcaneguilds:ice_devil_slayer` | 1-9-0 | 90% | `arcaneguilds:ice_devil_slayer` | `arcaneguilds:pool_b_ice_devils_zeroth_hook`, `arcaneguilds:pool_b_ice_devils_zeroth_chain` |
| `arcaneguilds:guns_magic vs arcaneguilds:ice_make` | 8-2-0 | 80% | `arcaneguilds:guns_magic` | `arcaneguilds:pool_b_crossfire_round`, `arcaneguilds:freeze_round`, `arcaneguilds:ricochet` |
| `arcaneguilds:guns_magic vs arcaneguilds:lightning` | 0-10-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:guns_magic vs arcaneguilds:lightning_god_slayer` | 8-2-0 | 80% | `arcaneguilds:guns_magic` | `arcaneguilds:pool_b_crossfire_round`, `arcaneguilds:freeze_round`, `arcaneguilds:ricochet` |
| `arcaneguilds:guns_magic vs arcaneguilds:memory_make` | 0-10-0 | 100% | `arcaneguilds:memory_make` | `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade`, `arcaneguilds:memory_make_showering_ancient_wisdom` |
| `arcaneguilds:guns_magic vs arcaneguilds:poison_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:poison_dragon_slayer` | `arcaneguilds:pool_b_poison_dragons_fang_scatter`, `arcaneguilds:pool_b_poison_dragons_viper_wheel` |
| `arcaneguilds:guns_magic vs arcaneguilds:script_magic` | 1-9-0 | 90% | `arcaneguilds:script_magic` | `arcaneguilds:pool_b_dark_ecriture_panic`, `arcaneguilds:pool_b_jutsu_shiki_binding_clause` |
| `arcaneguilds:guns_magic vs arcaneguilds:shadow_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:guns_magic vs arcaneguilds:sky_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:sky_dragon_slayer` | `arcaneguilds:pool_b_sky_dragons_crosswind_step`, `arcaneguilds:shattering_light_sky_drill` |
| `arcaneguilds:guns_magic vs arcaneguilds:sky_god_slayer` | 1-9-0 | 90% | `arcaneguilds:sky_god_slayer` | `arcaneguilds:sky_gods_wind_lance`, `arcaneguilds:sky_gods_storm_crown` |
| `arcaneguilds:guns_magic vs arcaneguilds:sword_magic` | 2-8-0 | 80% | `arcaneguilds:sword_magic` | `arcaneguilds:requip_twin_blades`, `arcaneguilds:requip_sword_storm` |
| `arcaneguilds:guns_magic vs arcaneguilds:teleport` | 0-10-0 | 100% | `arcaneguilds:teleport` | `arcaneguilds:direct_line_doorway`, `arcaneguilds:pool_b_direct_line_false_exit`, `arcaneguilds:direct_line_scatter` |
| `arcaneguilds:guns_magic vs arcaneguilds:titan` | 9-1-0 | 90% | `arcaneguilds:guns_magic` | `arcaneguilds:pool_b_crossfire_round`, `arcaneguilds:freeze_round`, `arcaneguilds:ricochet` |
| `arcaneguilds:guns_magic vs arcaneguilds:water` | 10-0-0 | 100% | `arcaneguilds:guns_magic` | `arcaneguilds:freeze_round`, `arcaneguilds:pool_b_crossfire_round`, `arcaneguilds:ricochet` |
| `arcaneguilds:guns_magic vs arcaneguilds:wind` | 1-9-0 | 90% | `arcaneguilds:wind` | `arcaneguilds:pool_b_wind_funnel`, `arcaneguilds:vacuum_burst` |
| `arcaneguilds:heavenly_body vs arcaneguilds:ice_make` | 10-0-0 | 100% | `arcaneguilds:heavenly_body` | `arcaneguilds:pool_b_heavenly_body_zodiac_arc`, `arcaneguilds:heavenly_body_orbit` |
| `arcaneguilds:heavenly_body vs arcaneguilds:lightning_god_slayer` | 8-2-0 | 80% | `arcaneguilds:heavenly_body` | `arcaneguilds:pool_b_heavenly_body_zodiac_arc`, `arcaneguilds:heavenly_body_orbit` |
| `arcaneguilds:heavenly_body vs arcaneguilds:sensory_link` | 9-1-0 | 90% | `arcaneguilds:heavenly_body` | `arcaneguilds:pool_b_heavenly_body_zodiac_arc`, `arcaneguilds:heavenly_body_orbit` |
| `arcaneguilds:heavenly_body vs arcaneguilds:shadow_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:white_shadow_dragons_twilight_wing`, `arcaneguilds:shadow_dragons_hollow_roar` |
| `arcaneguilds:heavenly_body vs arcaneguilds:sky_god_slayer` | 1-9-0 | 90% | `arcaneguilds:sky_god_slayer` | `arcaneguilds:sky_gods_wind_lance`, `arcaneguilds:sky_gods_storm_crown` |
| `arcaneguilds:heavenly_body vs arcaneguilds:sword_magic` | 10-0-0 | 100% | `arcaneguilds:heavenly_body` | `arcaneguilds:pool_b_heavenly_body_zodiac_arc`, `arcaneguilds:heavenly_body_orbit` |
| `arcaneguilds:heavenly_body vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:heavenly_body` | `arcaneguilds:pool_b_heavenly_body_zodiac_arc`, `arcaneguilds:heavenly_body_orbit` |
| `arcaneguilds:heavenly_body vs arcaneguilds:water` | 9-1-0 | 90% | `arcaneguilds:heavenly_body` | `arcaneguilds:pool_b_heavenly_body_zodiac_arc`, `arcaneguilds:heavenly_body_orbit` |
| `arcaneguilds:high_speed vs arcaneguilds:lightning` | 0-10-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:high_speed vs arcaneguilds:lightning_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:lightning_dragon_slayer` | `arcaneguilds:pool_b_lightning_dragons_thunderwing`, `arcaneguilds:roaring_thunder` |
| `arcaneguilds:high_speed vs arcaneguilds:lightning_god_slayer` | 8-2-0 | 80% | `arcaneguilds:high_speed` | `arcaneguilds:pool_b_high_speed_switchback`, `arcaneguilds:high_speed_comet_drop` |
| `arcaneguilds:high_speed vs arcaneguilds:memory_make` | 2-8-0 | 80% | `arcaneguilds:memory_make` | `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade`, `arcaneguilds:memory_make_showering_ancient_wisdom` |
| `arcaneguilds:high_speed vs arcaneguilds:poison_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:poison_dragon_slayer` | `arcaneguilds:pool_b_poison_dragons_fang_scatter`, `arcaneguilds:pool_b_poison_dragons_viper_wheel` |
| `arcaneguilds:high_speed vs arcaneguilds:script_magic` | 0-10-0 | 100% | `arcaneguilds:script_magic` | `arcaneguilds:pool_b_dark_ecriture_panic`, `arcaneguilds:pool_b_jutsu_shiki_binding_clause` |
| `arcaneguilds:high_speed vs arcaneguilds:seith_magic` | 0-10-0 | 100% | `arcaneguilds:seith_magic` | `arcaneguilds:line_formation`, `arcaneguilds:spirit_lance` |
| `arcaneguilds:high_speed vs arcaneguilds:sensory_link` | 1-9-0 | 90% | `arcaneguilds:sensory_link` | `arcaneguilds:maguilty_sodom`, `arcaneguilds:pool_b_maguilty_second_pulse` |
| `arcaneguilds:high_speed vs arcaneguilds:shadow_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:high_speed vs arcaneguilds:sky_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:sky_dragon_slayer` | `arcaneguilds:pool_b_sky_dragons_crosswind_step`, `arcaneguilds:shattering_light_sky_drill` |
| `arcaneguilds:high_speed vs arcaneguilds:solid_script` | 0-10-0 | 100% | `arcaneguilds:solid_script` | `arcaneguilds:solid_script_oil`, `arcaneguilds:solid_script_bullet` |
| `arcaneguilds:high_speed vs arcaneguilds:teleport` | 8-2-0 | 80% | `arcaneguilds:high_speed` | `arcaneguilds:high_speed_comet_drop`, `arcaneguilds:pool_b_high_speed_switchback` |
| `arcaneguilds:high_speed vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:high_speed` | `arcaneguilds:pool_b_high_speed_switchback`, `arcaneguilds:high_speed_comet_drop` |
| `arcaneguilds:high_speed vs arcaneguilds:water` | 2-8-0 | 80% | `arcaneguilds:water` | `arcaneguilds:water_ray`, `arcaneguilds:water_lock` |
| `arcaneguilds:high_speed vs arcaneguilds:wind` | 0-10-0 | 100% | `arcaneguilds:wind` | `arcaneguilds:pool_b_wind_funnel`, `arcaneguilds:vacuum_burst` |
| `arcaneguilds:ice_devil_slayer vs arcaneguilds:lightning` | 2-8-0 | 80% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:ice_devil_slayer vs arcaneguilds:lightning_god_slayer` | 10-0-0 | 100% | `arcaneguilds:ice_devil_slayer` | `arcaneguilds:pool_b_ice_devils_zeroth_hook`, `arcaneguilds:pool_b_ice_devils_zeroth_chain` |
| `arcaneguilds:ice_devil_slayer vs arcaneguilds:memory_make` | 9-1-0 | 90% | `arcaneguilds:ice_devil_slayer` | `arcaneguilds:pool_b_ice_devils_zeroth_hook`, `arcaneguilds:pool_b_ice_devils_zeroth_chain` |
| `arcaneguilds:ice_devil_slayer vs arcaneguilds:sensory_link` | 8-2-0 | 80% | `arcaneguilds:ice_devil_slayer` | `arcaneguilds:pool_b_ice_devils_zeroth_hook`, `arcaneguilds:pool_b_ice_devils_zeroth_chain` |
| `arcaneguilds:ice_devil_slayer vs arcaneguilds:teleport` | 2-8-0 | 80% | `arcaneguilds:teleport` | `arcaneguilds:direct_line_doorway`, `arcaneguilds:pool_b_direct_line_false_exit`, `arcaneguilds:direct_line_scatter` |
| `arcaneguilds:ice_devil_slayer vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:ice_devil_slayer` | `arcaneguilds:pool_b_ice_devils_zeroth_hook`, `arcaneguilds:pool_b_ice_devils_zeroth_chain` |
| `arcaneguilds:ice_devil_slayer vs arcaneguilds:water` | 8-2-0 | 80% | `arcaneguilds:ice_devil_slayer` | `arcaneguilds:pool_b_ice_devils_zeroth_hook`, `arcaneguilds:pool_b_ice_devils_zeroth_chain` |
| `arcaneguilds:ice_devil_slayer vs arcaneguilds:white_dragon_slayer` | 10-0-0 | 100% | `arcaneguilds:ice_devil_slayer` | `arcaneguilds:pool_b_ice_devils_zeroth_hook`, `arcaneguilds:pool_b_ice_devils_zeroth_chain` |
| `arcaneguilds:ice_devil_slayer vs arcaneguilds:wind` | 1-9-0 | 90% | `arcaneguilds:wind` | `arcaneguilds:pool_b_wind_funnel`, `arcaneguilds:vacuum_burst` |
| `arcaneguilds:ice_make vs arcaneguilds:iron_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:iron_dragon_slayer` | `arcaneguilds:pool_b_iron_dragons_foot_blade`, `arcaneguilds:pool_b_iron_dragons_chain_vise` |
| `arcaneguilds:ice_make vs arcaneguilds:lightning` | 0-10-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:ice_make vs arcaneguilds:lightning_god_slayer` | 9-1-0 | 90% | `arcaneguilds:ice_make` | `arcaneguilds:ice_make_eagle`, `arcaneguilds:pool_b_ice_make_cold_slicer` |
| `arcaneguilds:ice_make vs arcaneguilds:memory_make` | 2-8-0 | 80% | `arcaneguilds:memory_make` | `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade`, `arcaneguilds:memory_make_showering_ancient_wisdom` |
| `arcaneguilds:ice_make vs arcaneguilds:poison_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:poison_dragon_slayer` | `arcaneguilds:pool_b_poison_dragons_fang_scatter`, `arcaneguilds:pool_b_poison_dragons_viper_wheel` |
| `arcaneguilds:ice_make vs arcaneguilds:script_magic` | 2-8-0 | 80% | `arcaneguilds:script_magic` | `arcaneguilds:pool_b_dark_ecriture_panic`, `arcaneguilds:pool_b_jutsu_shiki_binding_clause` |
| `arcaneguilds:ice_make vs arcaneguilds:seith_magic` | 0-10-0 | 100% | `arcaneguilds:seith_magic` | `arcaneguilds:line_formation`, `arcaneguilds:spirit_lance` |
| `arcaneguilds:ice_make vs arcaneguilds:sensory_link` | 0-10-0 | 100% | `arcaneguilds:sensory_link` | `arcaneguilds:maguilty_sodom`, `arcaneguilds:pool_b_maguilty_second_pulse` |
| `arcaneguilds:ice_make vs arcaneguilds:shadow_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:ice_make vs arcaneguilds:solid_script` | 2-8-0 | 80% | `arcaneguilds:solid_script` | `arcaneguilds:solid_script_oil`, `arcaneguilds:solid_script_bullet` |
| `arcaneguilds:ice_make vs arcaneguilds:titan` | 9-1-0 | 90% | `arcaneguilds:ice_make` | `arcaneguilds:pool_b_ice_make_cold_slicer`, `arcaneguilds:ice_make_eagle` |
| `arcaneguilds:ice_make vs arcaneguilds:white_dragon_slayer` | 10-0-0 | 100% | `arcaneguilds:ice_make` | `arcaneguilds:pool_b_ice_make_cold_slicer`, `arcaneguilds:ice_make_eagle` |
| `arcaneguilds:ice_make vs arcaneguilds:wind` | 0-10-0 | 100% | `arcaneguilds:wind` | `arcaneguilds:vacuum_burst`, `arcaneguilds:pool_b_wind_funnel` |
| `arcaneguilds:iron_dragon_slayer vs arcaneguilds:lightning` | 0-10-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:iron_dragon_slayer vs arcaneguilds:lightning_god_slayer` | 10-0-0 | 100% | `arcaneguilds:iron_dragon_slayer` | `arcaneguilds:pool_b_iron_dragons_foot_blade`, `arcaneguilds:pool_b_iron_dragons_chain_vise` |
| `arcaneguilds:iron_dragon_slayer vs arcaneguilds:poison_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:poison_dragon_slayer` | `arcaneguilds:pool_b_poison_dragons_fang_scatter`, `arcaneguilds:pool_b_poison_dragons_viper_wheel` |
| `arcaneguilds:iron_dragon_slayer vs arcaneguilds:script_magic` | 2-8-0 | 80% | `arcaneguilds:script_magic` | `arcaneguilds:pool_b_dark_ecriture_panic`, `arcaneguilds:pool_b_jutsu_shiki_binding_clause` |
| `arcaneguilds:iron_dragon_slayer vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:iron_dragon_slayer` | `arcaneguilds:pool_b_iron_dragons_foot_blade`, `arcaneguilds:pool_b_iron_dragons_chain_vise` |
| `arcaneguilds:iron_dragon_slayer vs arcaneguilds:white_dragon_slayer` | 8-2-0 | 80% | `arcaneguilds:iron_dragon_slayer` | `arcaneguilds:pool_b_iron_dragons_foot_blade`, `arcaneguilds:pool_b_iron_dragons_chain_vise` |
| `arcaneguilds:iron_dragon_slayer vs arcaneguilds:wind` | 0-10-0 | 100% | `arcaneguilds:wind` | `arcaneguilds:vacuum_burst`, `arcaneguilds:pool_b_wind_funnel` |
| `arcaneguilds:lightning vs arcaneguilds:lightning_god_slayer` | 10-0-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:lightning vs arcaneguilds:poison_dragon_slayer` | 9-1-0 | 90% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:lightning vs arcaneguilds:script_magic` | 10-0-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:lightning vs arcaneguilds:seith_magic` | 10-0-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:lightning vs arcaneguilds:sensory_link` | 8-2-0 | 80% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:lightning vs arcaneguilds:solid_script` | 8-2-0 | 80% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:lightning vs arcaneguilds:sword_magic` | 10-0-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:lightning vs arcaneguilds:teleport` | 10-0-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:lightning vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:lightning vs arcaneguilds:water` | 10-0-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:lightning vs arcaneguilds:white_dragon_slayer` | 10-0-0 | 100% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:lightning vs arcaneguilds:wind` | 9-1-0 | 90% | `arcaneguilds:lightning` | `arcaneguilds:pool_b_magnetic_arc`, `arcaneguilds:thunder_palace` |
| `arcaneguilds:lightning_dragon_slayer vs arcaneguilds:lightning_god_slayer` | 9-1-0 | 90% | `arcaneguilds:lightning_dragon_slayer` | `arcaneguilds:pool_b_lightning_dragons_thunderwing`, `arcaneguilds:roaring_thunder` |
| `arcaneguilds:lightning_dragon_slayer vs arcaneguilds:poison_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:poison_dragon_slayer` | `arcaneguilds:pool_b_poison_dragons_fang_scatter`, `arcaneguilds:pool_b_poison_dragons_viper_wheel` |
| `arcaneguilds:lightning_dragon_slayer vs arcaneguilds:sensory_link` | 10-0-0 | 100% | `arcaneguilds:lightning_dragon_slayer` | `arcaneguilds:pool_b_lightning_dragons_thunderwing`, `arcaneguilds:roaring_thunder` |
| `arcaneguilds:lightning_dragon_slayer vs arcaneguilds:shadow_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:lightning_dragon_slayer vs arcaneguilds:sword_magic` | 1-9-0 | 90% | `arcaneguilds:sword_magic` | `arcaneguilds:requip_twin_blades`, `arcaneguilds:requip_sword_storm` |
| `arcaneguilds:lightning_dragon_slayer vs arcaneguilds:teleport` | 1-9-0 | 90% | `arcaneguilds:teleport` | `arcaneguilds:direct_line_doorway`, `arcaneguilds:pool_b_direct_line_false_exit`, `arcaneguilds:direct_line_scatter` |
| `arcaneguilds:lightning_dragon_slayer vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:lightning_dragon_slayer` | `arcaneguilds:pool_b_lightning_dragons_thunderwing`, `arcaneguilds:roaring_thunder` |
| `arcaneguilds:lightning_dragon_slayer vs arcaneguilds:water` | 9-1-0 | 90% | `arcaneguilds:lightning_dragon_slayer` | `arcaneguilds:pool_b_lightning_dragons_thunderwing`, `arcaneguilds:roaring_thunder` |
| `arcaneguilds:lightning_dragon_slayer vs arcaneguilds:white_dragon_slayer` | 10-0-0 | 100% | `arcaneguilds:lightning_dragon_slayer` | `arcaneguilds:pool_b_lightning_dragons_thunderwing`, `arcaneguilds:roaring_thunder` |
| `arcaneguilds:lightning_dragon_slayer vs arcaneguilds:wind` | 2-8-0 | 80% | `arcaneguilds:wind` | `arcaneguilds:pool_b_wind_funnel`, `arcaneguilds:vacuum_burst` |
| `arcaneguilds:lightning_god_slayer vs arcaneguilds:memory_make` | 2-8-0 | 80% | `arcaneguilds:memory_make` | `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade`, `arcaneguilds:memory_make_showering_ancient_wisdom` |
| `arcaneguilds:lightning_god_slayer vs arcaneguilds:seith_magic` | 10-0-0 | 100% | `arcaneguilds:lightning_god_slayer` | `arcaneguilds:pool_b_lightning_gods_obsidian_bolt`, `arcaneguilds:pool_b_lightning_gods_thunderwheel` |
| `arcaneguilds:lightning_god_slayer vs arcaneguilds:sensory_link` | 10-0-0 | 100% | `arcaneguilds:lightning_god_slayer` | `arcaneguilds:pool_b_lightning_gods_obsidian_bolt`, `arcaneguilds:pool_b_lightning_gods_thunderwheel` |
| `arcaneguilds:lightning_god_slayer vs arcaneguilds:solid_script` | 8-2-0 | 80% | `arcaneguilds:lightning_god_slayer` | `arcaneguilds:pool_b_lightning_gods_obsidian_bolt`, `arcaneguilds:pool_b_lightning_gods_thunderwheel` |
| `arcaneguilds:lightning_god_slayer vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:lightning_god_slayer` | `arcaneguilds:pool_b_lightning_gods_obsidian_bolt`, `arcaneguilds:pool_b_lightning_gods_thunderwheel` |
| `arcaneguilds:lightning_god_slayer vs arcaneguilds:water` | 10-0-0 | 100% | `arcaneguilds:lightning_god_slayer` | `arcaneguilds:pool_b_lightning_gods_obsidian_bolt`, `arcaneguilds:pool_b_lightning_gods_thunderwheel` |
| `arcaneguilds:lightning_god_slayer vs arcaneguilds:wind` | 9-1-0 | 90% | `arcaneguilds:lightning_god_slayer` | `arcaneguilds:pool_b_lightning_gods_obsidian_bolt`, `arcaneguilds:pool_b_lightning_gods_thunderwheel` |
| `arcaneguilds:memory_make vs arcaneguilds:seith_magic` | 8-2-0 | 80% | `arcaneguilds:memory_make` | `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade`, `arcaneguilds:memory_make_showering_ancient_wisdom` |
| `arcaneguilds:memory_make vs arcaneguilds:shadow_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:memory_make vs arcaneguilds:sword_magic` | 2-8-0 | 80% | `arcaneguilds:sword_magic` | `arcaneguilds:requip_twin_blades`, `arcaneguilds:requip_sword_storm` |
| `arcaneguilds:memory_make vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:memory_make` | `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade`, `arcaneguilds:memory_make_showering_ancient_wisdom` |
| `arcaneguilds:memory_make vs arcaneguilds:water` | 9-1-0 | 90% | `arcaneguilds:memory_make` | `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade`, `arcaneguilds:memory_make_showering_ancient_wisdom` |
| `arcaneguilds:memory_make vs arcaneguilds:white_dragon_slayer` | 10-0-0 | 100% | `arcaneguilds:memory_make` | `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade`, `arcaneguilds:memory_make_showering_ancient_wisdom` |
| `arcaneguilds:poison_dragon_slayer vs arcaneguilds:sensory_link` | 9-1-0 | 90% | `arcaneguilds:poison_dragon_slayer` | `arcaneguilds:pool_b_poison_dragons_fang_scatter`, `arcaneguilds:pool_b_poison_dragons_viper_wheel` |
| `arcaneguilds:poison_dragon_slayer vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:poison_dragon_slayer` | `arcaneguilds:pool_b_poison_dragons_fang_scatter`, `arcaneguilds:pool_b_poison_dragons_viper_wheel` |
| `arcaneguilds:poison_dragon_slayer vs arcaneguilds:water` | 8-2-0 | 80% | `arcaneguilds:poison_dragon_slayer` | `arcaneguilds:pool_b_poison_dragons_fang_scatter`, `arcaneguilds:pool_b_poison_dragons_viper_wheel` |
| `arcaneguilds:poison_dragon_slayer vs arcaneguilds:white_dragon_slayer` | 10-0-0 | 100% | `arcaneguilds:poison_dragon_slayer` | `arcaneguilds:pool_b_poison_dragons_fang_scatter`, `arcaneguilds:pool_b_poison_dragons_viper_wheel` |
| `arcaneguilds:poison_dragon_slayer vs arcaneguilds:wind` | 1-9-0 | 90% | `arcaneguilds:wind` | `arcaneguilds:pool_b_wind_funnel`, `arcaneguilds:vacuum_burst` |
| `arcaneguilds:script_magic vs arcaneguilds:sky_god_slayer` | 0-10-0 | 100% | `arcaneguilds:sky_god_slayer` | `arcaneguilds:sky_gods_wind_lance`, `arcaneguilds:sky_gods_storm_crown` |
| `arcaneguilds:script_magic vs arcaneguilds:solid_script` | 8-2-0 | 80% | `arcaneguilds:script_magic` | `arcaneguilds:pool_b_dark_ecriture_panic`, `arcaneguilds:pool_b_jutsu_shiki_binding_clause` |
| `arcaneguilds:script_magic vs arcaneguilds:sword_magic` | 9-1-0 | 90% | `arcaneguilds:script_magic` | `arcaneguilds:pool_b_dark_ecriture_panic`, `arcaneguilds:pool_b_jutsu_shiki_binding_clause` |
| `arcaneguilds:script_magic vs arcaneguilds:teleport` | 10-0-0 | 100% | `arcaneguilds:script_magic` | `arcaneguilds:pool_b_dark_ecriture_panic`, `arcaneguilds:pool_b_jutsu_shiki_binding_clause` |
| `arcaneguilds:script_magic vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:script_magic` | `arcaneguilds:pool_b_dark_ecriture_panic`, `arcaneguilds:pool_b_jutsu_shiki_binding_clause` |
| `arcaneguilds:seith_magic vs arcaneguilds:shadow_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:seith_magic vs arcaneguilds:sky_dragon_slayer` | 2-8-0 | 80% | `arcaneguilds:sky_dragon_slayer` | `arcaneguilds:pool_b_sky_dragons_crosswind_step`, `arcaneguilds:shattering_light_sky_drill` |
| `arcaneguilds:seith_magic vs arcaneguilds:sky_god_slayer` | 2-8-0 | 80% | `arcaneguilds:sky_god_slayer` | `arcaneguilds:sky_gods_wind_lance`, `arcaneguilds:sky_gods_storm_crown` |
| `arcaneguilds:seith_magic vs arcaneguilds:solid_script` | 2-8-0 | 80% | `arcaneguilds:solid_script` | `arcaneguilds:solid_script_oil`, `arcaneguilds:solid_script_bullet` |
| `arcaneguilds:seith_magic vs arcaneguilds:sword_magic` | 10-0-0 | 100% | `arcaneguilds:seith_magic` | `arcaneguilds:line_formation`, `arcaneguilds:spirit_lance` |
| `arcaneguilds:seith_magic vs arcaneguilds:teleport` | 9-1-0 | 90% | `arcaneguilds:seith_magic` | `arcaneguilds:line_formation`, `arcaneguilds:spirit_lance` |
| `arcaneguilds:seith_magic vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:seith_magic` | `arcaneguilds:line_formation`, `arcaneguilds:spirit_lance` |
| `arcaneguilds:seith_magic vs arcaneguilds:water` | 8-2-0 | 80% | `arcaneguilds:seith_magic` | `arcaneguilds:line_formation`, `arcaneguilds:spirit_lance` |
| `arcaneguilds:sensory_link vs arcaneguilds:shadow_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:sensory_link vs arcaneguilds:sky_dragon_slayer` | 1-9-0 | 90% | `arcaneguilds:sky_dragon_slayer` | `arcaneguilds:pool_b_sky_dragons_crosswind_step`, `arcaneguilds:shattering_light_sky_drill` |
| `arcaneguilds:sensory_link vs arcaneguilds:sky_god_slayer` | 1-9-0 | 90% | `arcaneguilds:sky_god_slayer` | `arcaneguilds:sky_gods_wind_lance`, `arcaneguilds:sky_gods_storm_crown` |
| `arcaneguilds:sensory_link vs arcaneguilds:solid_script` | 2-8-0 | 80% | `arcaneguilds:solid_script` | `arcaneguilds:solid_script_oil`, `arcaneguilds:solid_script_bullet` |
| `arcaneguilds:sensory_link vs arcaneguilds:sword_magic` | 9-1-0 | 90% | `arcaneguilds:sensory_link` | `arcaneguilds:maguilty_sodom`, `arcaneguilds:pool_b_maguilty_second_pulse` |
| `arcaneguilds:sensory_link vs arcaneguilds:teleport` | 1-9-0 | 90% | `arcaneguilds:teleport` | `arcaneguilds:direct_line_doorway`, `arcaneguilds:pool_b_direct_line_false_exit`, `arcaneguilds:direct_line_scatter` |
| `arcaneguilds:sensory_link vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:sensory_link` | `arcaneguilds:maguilty_sodom`, `arcaneguilds:pool_b_maguilty_second_pulse` |
| `arcaneguilds:shadow_dragon_slayer vs arcaneguilds:sky_god_slayer` | 9-1-0 | 90% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:shadow_dragon_slayer vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:shadow_dragon_slayer vs arcaneguilds:water` | 9-1-0 | 90% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:shadow_dragon_slayer vs arcaneguilds:white_dragon_slayer` | 9-1-0 | 90% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:shadow_dragon_slayer vs arcaneguilds:wind` | 10-0-0 | 100% | `arcaneguilds:shadow_dragon_slayer` | `arcaneguilds:shadow_dragons_hollow_roar`, `arcaneguilds:white_shadow_dragons_twilight_wing` |
| `arcaneguilds:sky_dragon_slayer vs arcaneguilds:sword_magic` | 2-8-0 | 80% | `arcaneguilds:sword_magic` | `arcaneguilds:requip_twin_blades`, `arcaneguilds:requip_sword_storm` |
| `arcaneguilds:sky_dragon_slayer vs arcaneguilds:teleport` | 2-8-0 | 80% | `arcaneguilds:teleport` | `arcaneguilds:direct_line_doorway`, `arcaneguilds:pool_b_direct_line_false_exit`, `arcaneguilds:direct_line_scatter` |
| `arcaneguilds:sky_dragon_slayer vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:sky_dragon_slayer` | `arcaneguilds:pool_b_sky_dragons_crosswind_step`, `arcaneguilds:shattering_light_sky_drill` |
| `arcaneguilds:sky_dragon_slayer vs arcaneguilds:water` | 10-0-0 | 100% | `arcaneguilds:sky_dragon_slayer` | `arcaneguilds:pool_b_sky_dragons_crosswind_step`, `arcaneguilds:shattering_light_sky_drill` |
| `arcaneguilds:sky_dragon_slayer vs arcaneguilds:white_dragon_slayer` | 10-0-0 | 100% | `arcaneguilds:sky_dragon_slayer` | `arcaneguilds:pool_b_sky_dragons_crosswind_step`, `arcaneguilds:shattering_light_sky_drill` |
| `arcaneguilds:sky_dragon_slayer vs arcaneguilds:wind` | 1-9-0 | 90% | `arcaneguilds:wind` | `arcaneguilds:pool_b_wind_funnel`, `arcaneguilds:vacuum_burst` |
| `arcaneguilds:sky_god_slayer vs arcaneguilds:solid_script` | 8-2-0 | 80% | `arcaneguilds:sky_god_slayer` | `arcaneguilds:sky_gods_wind_lance`, `arcaneguilds:sky_gods_storm_crown` |
| `arcaneguilds:sky_god_slayer vs arcaneguilds:teleport` | 2-8-0 | 80% | `arcaneguilds:teleport` | `arcaneguilds:pool_b_direct_line_false_exit`, `arcaneguilds:direct_line_doorway`, `arcaneguilds:direct_line_scatter` |
| `arcaneguilds:sky_god_slayer vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:sky_god_slayer` | `arcaneguilds:sky_gods_wind_lance`, `arcaneguilds:sky_gods_storm_crown` |
| `arcaneguilds:sky_god_slayer vs arcaneguilds:water` | 10-0-0 | 100% | `arcaneguilds:sky_god_slayer` | `arcaneguilds:sky_gods_wind_lance`, `arcaneguilds:sky_gods_storm_crown` |
| `arcaneguilds:solid_script vs arcaneguilds:sword_magic` | 9-1-0 | 90% | `arcaneguilds:solid_script` | `arcaneguilds:solid_script_oil`, `arcaneguilds:solid_script_bullet` |
| `arcaneguilds:solid_script vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:solid_script` | `arcaneguilds:solid_script_oil`, `arcaneguilds:solid_script_bullet` |
| `arcaneguilds:solid_script vs arcaneguilds:water` | 8-2-0 | 80% | `arcaneguilds:solid_script` | `arcaneguilds:solid_script_oil`, `arcaneguilds:solid_script_bullet` |
| `arcaneguilds:solid_script vs arcaneguilds:white_dragon_slayer` | 9-1-0 | 90% | `arcaneguilds:solid_script` | `arcaneguilds:solid_script_oil`, `arcaneguilds:solid_script_bullet` |
| `arcaneguilds:solid_script vs arcaneguilds:wind` | 2-8-0 | 80% | `arcaneguilds:wind` | `arcaneguilds:vacuum_burst`, `arcaneguilds:pool_b_wind_funnel` |
| `arcaneguilds:sword_magic vs arcaneguilds:teleport` | 9-1-0 | 90% | `arcaneguilds:sword_magic` | `arcaneguilds:requip_twin_blades`, `arcaneguilds:requip_sword_storm` |
| `arcaneguilds:sword_magic vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:sword_magic` | `arcaneguilds:requip_twin_blades`, `arcaneguilds:requip_sword_storm` |
| `arcaneguilds:sword_magic vs arcaneguilds:water` | 10-0-0 | 100% | `arcaneguilds:sword_magic` | `arcaneguilds:requip_twin_blades`, `arcaneguilds:requip_sword_storm` |
| `arcaneguilds:sword_magic vs arcaneguilds:white_dragon_slayer` | 10-0-0 | 100% | `arcaneguilds:sword_magic` | `arcaneguilds:requip_twin_blades`, `arcaneguilds:requip_sword_storm` |
| `arcaneguilds:sword_magic vs arcaneguilds:wind` | 10-0-0 | 100% | `arcaneguilds:sword_magic` | `arcaneguilds:requip_twin_blades`, `arcaneguilds:requip_sword_storm` |
| `arcaneguilds:teleport vs arcaneguilds:titan` | 10-0-0 | 100% | `arcaneguilds:teleport` | `arcaneguilds:pool_b_direct_line_false_exit`, `arcaneguilds:direct_line_doorway`, `arcaneguilds:direct_line_scatter` |
| `arcaneguilds:teleport vs arcaneguilds:water` | 10-0-0 | 100% | `arcaneguilds:teleport` | `arcaneguilds:pool_b_direct_line_false_exit`, `arcaneguilds:direct_line_doorway`, `arcaneguilds:direct_line_scatter` |
| `arcaneguilds:teleport vs arcaneguilds:white_dragon_slayer` | 9-1-0 | 90% | `arcaneguilds:teleport` | `arcaneguilds:direct_line_doorway`, `arcaneguilds:pool_b_direct_line_false_exit`, `arcaneguilds:direct_line_scatter` |
| `arcaneguilds:titan vs arcaneguilds:water` | 0-10-0 | 100% | `arcaneguilds:water` | `arcaneguilds:water_ray`, `arcaneguilds:water_lock` |
| `arcaneguilds:titan vs arcaneguilds:white_dragon_slayer` | 0-10-0 | 100% | `arcaneguilds:white_dragon_slayer` | `arcaneguilds:white_dragons_roar`, `arcaneguilds:white_dragons_dawn_dive` |
| `arcaneguilds:titan vs arcaneguilds:wind` | 0-10-0 | 100% | `arcaneguilds:wind` | `arcaneguilds:pool_b_wind_funnel`, `arcaneguilds:vacuum_burst` |
| `arcaneguilds:water vs arcaneguilds:wind` | 2-8-0 | 80% | `arcaneguilds:wind` | `arcaneguilds:vacuum_burst`, `arcaneguilds:pool_b_wind_funnel` |
| `arcaneguilds:white_dragon_slayer vs arcaneguilds:wind` | 9-1-0 | 90% | `arcaneguilds:white_dragon_slayer` | `arcaneguilds:white_dragons_dawn_dive`, `arcaneguilds:white_dragons_roar` |

## All spells raised at runtime (softer floors)
| Move | School | Old JSON CD | New floored CD | Hold ticks | Reason |
| --- | --- | ---: | ---: | ---: | --- |
| `arcaneguilds:abyss_flare` | `arcaneguilds:demon` | 24t (1.20s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:alegria_full_carnival` | `arcaneguilds:demon` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:alegria_full_final_laugh` | `arcaneguilds:demon` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:alegria_full_glee_bomb` | `arcaneguilds:demon` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:alegria_full_jester_s_dance` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:alegria_laughing_chains` | `arcaneguilds:demon` | 30t (1.50s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:altairis` | `arcaneguilds:heavenly_body` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:anchor_kata` | `arcaneguilds:gravity_sword` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 1.5 s; 3x hold (100t -> 300t) |
| `arcaneguilds:andromeda_star_chains` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:animal_soul_bird` | `arcaneguilds:animal_soul` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:animal_soul_bird_dive` | `arcaneguilds:animal_soul` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:animal_soul_burrow` | `arcaneguilds:animal_soul` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:animal_soul_cat_claw` | `arcaneguilds:animal_soul` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:animal_soul_penguin` | `arcaneguilds:animal_soul` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:animal_soul_penguin_slide` | `arcaneguilds:animal_soul` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:animal_soul_rabbit` | `arcaneguilds:animal_soul` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:animal_soul_rabbit_kick` | `arcaneguilds:animal_soul` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 1.5 s; 3x hold (30t -> 90t); hard-to-dodge + high damage |
| `arcaneguilds:apus_breeze_spin` | `arcaneguilds:celestial_spirit` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:aquarius_tidal_wave` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:aquarius_water_spiral` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:arc_of_embodiment_chain_beast` | `arcaneguilds:arc_of_embodiment` | 32t (1.60s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:arc_of_embodiment_gate_of_spears` | `arcaneguilds:arc_of_embodiment` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:arc_of_embodiment_golem_fist` | `arcaneguilds:arc_of_embodiment` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:arc_of_embodiment_labyrinth` | `arcaneguilds:arc_of_embodiment` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:arc_of_time_age` | `arcaneguilds:arc_of_time` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:arc_of_time_decay` | `arcaneguilds:arc_of_time` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:arc_of_time_rewind_strike` | `arcaneguilds:arc_of_time` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:arc_of_time_slow_field` | `arcaneguilds:arc_of_time` | 31t (1.55s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:arc_of_time_stop` | `arcaneguilds:arc_of_time` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:armadura_fairy_blade_rain` | `arcaneguilds:sword_magic` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:armadura_fairy_twin_swords` | `arcaneguilds:sword_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:armor_black_wing_moon_flash` | `arcaneguilds:sword_magic` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:arms` | `arcaneguilds:sky_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:ataraxia_calm_thrust` | `arcaneguilds:sword_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:ataraxia_quiet_rain` | `arcaneguilds:sword_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:badger_dig_slash` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:badger_full_burrow_rush` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:badger_full_claw_flurry` | `arcaneguilds:beast` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:badger_full_earth_toss` | `arcaneguilds:beast` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:banshee_chill_mist` | `arcaneguilds:demon` | 25t (1.25s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:banshee_full_mourning_rain` | `arcaneguilds:demon` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:banshee_full_pale_bind` | `arcaneguilds:demon` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:banshee_full_shriek_wave` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:banshee_wail` | `arcaneguilds:demon` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:baryon_formation` | `arcaneguilds:seith_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:bat_full_blood_bite` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:bat_full_sonic_wave` | `arcaneguilds:animal_soul` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:bat_full_swarm` | `arcaneguilds:animal_soul` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:beast_arm_bear` | `arcaneguilds:beast` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:beast_arm_black_bull` | `arcaneguilds:beast` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:beast_arm_claw` | `arcaneguilds:beast` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:beast_arm_horn_charge` | `arcaneguilds:beast` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:beast_arm_jet_black_sword` | `arcaneguilds:beast` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:beast_arm_pounce` | `arcaneguilds:beast` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:beast_arm_scale_bull` | `arcaneguilds:beast` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:beast_arm_shell` | `arcaneguilds:beast` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:beast_arm_stone_bull` | `arcaneguilds:beast` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:beast_arm_tail_sweep` | `arcaneguilds:beast` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:beast_soul_charge` | `arcaneguilds:beast` | 24t (1.20s) | **60t (3.00s)** | 10 | area floor 3 s; 3x hold (10t -> 30t) |
| `arcaneguilds:beast_soul_rampage` | `arcaneguilds:beast` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:beast_soul_roar` | `arcaneguilds:beast` | 20t (1.00s) | **240t (12.00s)** | 80 | area floor 3 s; 3x hold (80t -> 240t) |
| `arcaneguilds:belcusas_the_golden_arm` | `arcaneguilds:arc_of_embodiment` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:bind_kata` | `arcaneguilds:gravity_sword` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:bison_full_ground_tremor` | `arcaneguilds:beast` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:bison_full_herd_charge` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:bison_stamp` | `arcaneguilds:beast` | 25t (1.25s) | **120t (6.00s)** | 8 | hold floor 6 s |
| `arcaneguilds:black_lightning_ball` | `arcaneguilds:lightning_god_slayer` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:black_lightning_cannon_120mm` | `arcaneguilds:lightning_god_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:black_wing_dive` | `arcaneguilds:sword_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:black_wing_moon_flash` | `arcaneguilds:sword_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:blue_fire` | `arcaneguilds:fire` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:boar_full_gore` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:boar_full_mud_wallow` | `arcaneguilds:beast` | 30t (1.50s) | **180t (9.00s)** | 60 | area floor 3 s; 3x hold (60t -> 180t) |
| `arcaneguilds:boar_full_root_up` | `arcaneguilds:beast` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:boar_full_stampede` | `arcaneguilds:beast` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:bolt_spear` | `arcaneguilds:lightning` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:boulder_throw` | `arcaneguilds:earth` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:brass_revolver_quick_six` | `arcaneguilds:guns_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:buckshot_pistol_spray` | `arcaneguilds:guns_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:burning_earth_dance` | `arcaneguilds:memory_make` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:caelum_beam` | `arcaneguilds:celestial_spirit` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:caelum_blade` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:cancer_hair_spin` | `arcaneguilds:celestial_spirit` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:cancer_scissor_cut` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:card_cinder_burst` | `arcaneguilds:card_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_flame_fan` | `arcaneguilds:card_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_flare_deal` | `arcaneguilds:card_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:card_frost_deal` | `arcaneguilds:card_magic` | 25t (1.25s) | **150t (7.50s)** | 50 | area floor 3 s; 3x hold (50t -> 150t) |
| `arcaneguilds:card_full_house` | `arcaneguilds:card_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_gale_flick` | `arcaneguilds:card_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_grand_arcana` | `arcaneguilds:card_magic` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_gust_shuffle` | `arcaneguilds:card_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_icicle` | `arcaneguilds:card_magic` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 1.5 s; 3x hold (30t -> 90t) |
| `arcaneguilds:card_lovers` | `arcaneguilds:card_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:card_magic_bind` | `arcaneguilds:card_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:card_magic_mirror_card` | `arcaneguilds:card_magic` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 1.5 s; 3x hold (30t -> 90t); hard-to-dodge + high damage |
| `arcaneguilds:card_night_veil` | `arcaneguilds:card_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_prayers_fountain` | `arcaneguilds:card_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_rain_scatter` | `arcaneguilds:card_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_random_throwing` | `arcaneguilds:card_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_royal_flush` | `arcaneguilds:card_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:card_sleep` | `arcaneguilds:card_magic` | 25t (1.25s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:card_splash_deal` | `arcaneguilds:card_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_squall_cut` | `arcaneguilds:card_magic` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:card_star_scatter` | `arcaneguilds:card_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_starlight_hand` | `arcaneguilds:card_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:card_static_draw` | `arcaneguilds:card_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:card_storm` | `arcaneguilds:card_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_summon_lightning` | `arcaneguilds:card_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_sunflare` | `arcaneguilds:card_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_thunderbolts_fate` | `arcaneguilds:card_magic` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_tidal_pull` | `arcaneguilds:card_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_tide_deal` | `arcaneguilds:card_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:card_tower_fall` | `arcaneguilds:card_magic` | 30t (1.50s) | **120t (6.00s)** | 10 | hold floor 6 s |
| `arcaneguilds:card_wind_edge` | `arcaneguilds:card_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:card_world_deal` | `arcaneguilds:card_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:cassiopeia_starlight_rain` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:cinder_pistol_cinder_round` | `arcaneguilds:guns_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:cinder_pistol_flash_powder` | `arcaneguilds:guns_magic` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:clear_heart_crimson_sakura` | `arcaneguilds:sword_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:clear_heart_twin_blade_dance` | `arcaneguilds:sword_magic` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:corvus_feather_storm` | `arcaneguilds:celestial_spirit` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:crab_full_bubble_spray` | `arcaneguilds:animal_soul` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:crab_full_snap_rush` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:crab_pinch` | `arcaneguilds:animal_soul` | 35t (1.75s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:crash` | `arcaneguilds:crash` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:crash_breaker` | `arcaneguilds:crash` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:crash_collapse` | `arcaneguilds:crash` | 29t (1.45s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:crash_fist` | `arcaneguilds:crash` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:crash_fracture_field` | `arcaneguilds:crash` | 27t (1.35s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:crash_quake_step` | `arcaneguilds:crash` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:crash_rupture` | `arcaneguilds:crash` | 26t (1.30s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:crash_shatter_shot` | `arcaneguilds:crash` | 26t (1.30s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:crash_splinter` | `arcaneguilds:crash` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:crash_wave` | `arcaneguilds:crash` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:crimson_lotus_fire_dragons_fist` | `arcaneguilds:fire_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:croc_full_swamp_lunge` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:croc_full_tail_sweep` | `arcaneguilds:beast` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:croc_jaw_snap` | `arcaneguilds:beast` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:crumble` | `arcaneguilds:seith_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:crush_kata` | `arcaneguilds:gravity_sword` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:crux_search` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:crux_southern_cross` | `arcaneguilds:celestial_spirit` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:cyclone_snare` | `arcaneguilds:wind` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:cygnus_swan_wing` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:dark_ecriture_death` | `arcaneguilds:script_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:dark_ecriture_destruction` | `arcaneguilds:script_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:dark_ecriture_doom` | `arcaneguilds:script_magic` | 24t (1.20s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:dark_ecriture_fear` | `arcaneguilds:script_magic` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 1.5 s; 3x hold (100t -> 300t) |
| `arcaneguilds:dark_ecriture_pain` | `arcaneguilds:script_magic` | 20t (1.00s) | **135t (6.75s)** | 45 | single-target floor 1.5 s; 3x hold (45t -> 135t) |
| `arcaneguilds:dark_ecriture_ruin` | `arcaneguilds:script_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:dark_ecriture_silence` | `arcaneguilds:script_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:dark_ecriture_sleep` | `arcaneguilds:script_magic` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 1.5 s; 3x hold (100t -> 300t) |
| `arcaneguilds:dark_ecriture_slow` | `arcaneguilds:script_magic` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:dark_ecriture_suffering` | `arcaneguilds:script_magic` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:dark_pulse` | `arcaneguilds:demon` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:darkness_stream` | `arcaneguilds:demon` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 1.5 s; 3x hold (30t -> 90t); hard-to-dodge + high damage |
| `arcaneguilds:darkness_wave` | `arcaneguilds:demon` | 20t (1.00s) | **90t (4.50s)** | 30 | area floor 3 s; 3x hold (30t -> 90t); hard-to-dodge + high damage |
| `arcaneguilds:deer_antler_rush` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:deer_full_forest_leap` | `arcaneguilds:animal_soul` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:deer_full_wind_trail` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:delphinus_wave_leap` | `arcaneguilds:celestial_spirit` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:demon_blast` | `arcaneguilds:demon` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:demon_grip` | `arcaneguilds:demon` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:demonic_chains` | `arcaneguilds:demon` | 25t (1.25s) | **300t (15.00s)** | 100 | hold floor 6 s; 3x hold (100t -> 300t) |
| `arcaneguilds:direct_line_blink_strike` | `arcaneguilds:teleport` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 1.5 s; 3x hold (100t -> 300t) |
| `arcaneguilds:direct_line_doorway` | `arcaneguilds:teleport` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:direct_line_escape` | `arcaneguilds:teleport` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:direct_line_pitfall` | `arcaneguilds:teleport` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:direct_line_scatter` | `arcaneguilds:teleport` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:direct_line_swap` | `arcaneguilds:teleport` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:doll_volley` | `arcaneguilds:seith_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:dolphin_full_bubble_ring` | `arcaneguilds:animal_soul` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:dolphin_full_echo_blast` | `arcaneguilds:animal_soul` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:dolphin_full_tidal_leap` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:dolphin_sonar` | `arcaneguilds:animal_soul` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:dolphin_tail_splash` | `arcaneguilds:animal_soul` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:double_lucy_kick` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:downdraft` | `arcaneguilds:wind` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:duck_full_feather_toss` | `arcaneguilds:animal_soul` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:duck_full_pond_dive` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:duck_wing_flap` | `arcaneguilds:animal_soul` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:earth_wave` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:eclipse_dive` | `arcaneguilds:demon` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:ember_carbine_ember_round` | `arcaneguilds:guns_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:ember_carbine_flare_shot` | `arcaneguilds:guns_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:ember_whip` | `arcaneguilds:fire` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:embodied_beast` | `arcaneguilds:arc_of_embodiment` | 32t (1.60s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:emera_baram` | `arcaneguilds:wind` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:evil_explosion` | `arcaneguilds:demon` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:evil_spark` | `arcaneguilds:demon` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t); hard-to-dodge + high damage |
| `arcaneguilds:explosion_cards` | `arcaneguilds:card_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:explosion_shot` | `arcaneguilds:guns_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:falcon_heavenward` | `arcaneguilds:high_speed` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:figure_eyes` | `arcaneguilds:seith_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:fire_blast` | `arcaneguilds:fire` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:fire_dragons_claw` | `arcaneguilds:fire_dragon_slayer` | 28t (1.40s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:fire_dragons_crushing_fang` | `arcaneguilds:fire_dragon_slayer` | 24t (1.20s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:fire_dragons_flame_elbow` | `arcaneguilds:fire_dragon_slayer` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:fire_dragons_freestyle` | `arcaneguilds:fire_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:fire_dragons_grip_strike` | `arcaneguilds:fire_dragon_slayer` | 26t (1.30s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:fire_dragons_iron_fist` | `arcaneguilds:fire_dragon_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:fire_dragons_roar` | `arcaneguilds:fire_dragon_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:fire_dragons_sword_horn` | `arcaneguilds:fire_dragon_slayer` | 28t (1.40s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:fire_dragons_wing_attack` | `arcaneguilds:fire_dragon_slayer` | 24t (1.20s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:fire_gods_ash_rain` | `arcaneguilds:fire_god_slayer` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:fire_gods_bellow` | `arcaneguilds:fire_god_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:fire_gods_black_claw` | `arcaneguilds:fire_god_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:fire_gods_black_spiral` | `arcaneguilds:fire_god_slayer` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:fire_gods_burning_fang` | `arcaneguilds:fire_god_slayer` | 25t (1.25s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:fire_gods_cinder_dive` | `arcaneguilds:fire_god_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:fire_gods_funeral_pyre` | `arcaneguilds:fire_god_slayer` | 24t (1.20s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:fire_gods_kagutsuchi` | `arcaneguilds:fire_god_slayer` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:fire_gods_scythe` | `arcaneguilds:fire_god_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:fire_gods_supper` | `arcaneguilds:fire_god_slayer` | 20t (1.00s) | **120t (6.00s)** | 20 | hold floor 6 s; 3x hold (20t -> 60t) |
| `arcaneguilds:fire_pillar` | `arcaneguilds:fire` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:firewall_sweep` | `arcaneguilds:fire` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:fish_full_bubble_pop` | `arcaneguilds:animal_soul` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:fish_full_stream_dash` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:fish_splash_dart` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:five_layered_sacred_song` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:flame_coil` | `arcaneguilds:fire` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:flame_empress_blaze_cleave` | `arcaneguilds:sword_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:flash_forward` | `arcaneguilds:arc_of_time` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:fleuve_detoiles` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:forest_vulcan_full_root_snare` | `arcaneguilds:beast` | 30t (1.50s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:forest_vulcan_full_timber_fall` | `arcaneguilds:beast` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:forest_vulcan_full_wild_howl` | `arcaneguilds:beast` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:forest_vulcan_tree_slam` | `arcaneguilds:beast` | 30t (1.50s) | **120t (6.00s)** | 8 | hold floor 6 s |
| `arcaneguilds:fox_full_nine_flames` | `arcaneguilds:animal_soul` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:fox_full_phantom_fox` | `arcaneguilds:animal_soul` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:fox_full_spirit_pounce` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:fox_illusion` | `arcaneguilds:animal_soul` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:fox_impact` | `arcaneguilds:animal_soul` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:freeze_round` | `arcaneguilds:guns_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:frog_full_big_leap` | `arcaneguilds:animal_soul` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:frog_full_croak_wave` | `arcaneguilds:animal_soul` | 25t (1.25s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:frost_repeater_frost_spray` | `arcaneguilds:guns_magic` | 25t (1.25s) | **90t (4.50s)** | 30 | area floor 3 s; 3x hold (30t -> 90t) |
| `arcaneguilds:frost_repeater_ice_lock_round` | `arcaneguilds:guns_magic` | 33t (1.65s) | **120t (6.00s)** | 20 | hold floor 6 s; 3x hold (20t -> 60t) |
| `arcaneguilds:frozen_earth_rendition` | `arcaneguilds:memory_make` | 28t (1.40s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:gale_lance` | `arcaneguilds:wind` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:gale_rifle_wind_piercer` | `arcaneguilds:guns_magic` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:gargoyle_dive_crash` | `arcaneguilds:demon` | 30t (1.50s) | **120t (6.00s)** | 8 | hold floor 6 s |
| `arcaneguilds:gargoyle_full_granite_fist` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:gargoyle_full_rubble_storm` | `arcaneguilds:demon` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:gargoyle_full_spire_drop` | `arcaneguilds:demon` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:gemini_twin_strike` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:ghosts_of_brittia` | `arcaneguilds:arc_of_embodiment` | 25t (1.25s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:ghoul_chill_claw` | `arcaneguilds:demon` | 25t (1.25s) | **90t (4.50s)** | 30 | single-target floor 1.5 s; 3x hold (30t -> 90t) |
| `arcaneguilds:ghoul_full_bone_toss` | `arcaneguilds:demon` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:ghoul_full_crypt_swipe` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:ghoul_full_dread_gaze` | `arcaneguilds:demon` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:giant_clap` | `arcaneguilds:titan` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:giant_fist` | `arcaneguilds:titan` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:giant_grip` | `arcaneguilds:titan` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:giant_ground_pound` | `arcaneguilds:titan` | 23t (1.15s) | **60t (3.00s)** | 20 | area floor 3 s; 3x hold (20t -> 60t) |
| `arcaneguilds:giant_hammer_fist` | `arcaneguilds:titan` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:giant_knuckle_rain` | `arcaneguilds:titan` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:giant_palm` | `arcaneguilds:titan` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:giant_pebble_flick` | `arcaneguilds:titan` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:giant_shadow` | `arcaneguilds:titan` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:giant_shoulder_charge` | `arcaneguilds:titan` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:giant_stomp` | `arcaneguilds:titan` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:giants_de_malevo_lance` | `arcaneguilds:sword_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:glacier_lance_cold_sight` | `arcaneguilds:guns_magic` | 25t (1.25s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t); hard-to-dodge + high damage |
| `arcaneguilds:glacier_lance_frozen_rain` | `arcaneguilds:guns_magic` | 25t (1.25s) | **90t (4.50s)** | 30 | area floor 3 s; 3x hold (30t -> 90t) |
| `arcaneguilds:glacier_lance_glacier_lance` | `arcaneguilds:guns_magic` | 30t (1.50s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t); hard-to-dodge + high damage |
| `arcaneguilds:glittering_ice` | `arcaneguilds:ice_devil_slayer` | 27t (1.35s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:goat_full_cliff_leap` | `arcaneguilds:beast` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:goat_full_ram_charge` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:goat_full_rock_kick` | `arcaneguilds:beast` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:goat_horn_butt` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:goblin_full_club_smash` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:goblin_full_pack_rush` | `arcaneguilds:demon` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:goblin_full_scrap_toss` | `arcaneguilds:demon` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:goblin_sneak_bite` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:gorgon_full_coil_crush` | `arcaneguilds:demon` | 30t (1.50s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:gorgon_full_medusa_eye` | `arcaneguilds:demon` | 30t (1.50s) | **120t (6.00s)** | 14 | hold floor 6 s; 3x hold (14t -> 42t); hard-to-dodge + high damage |
| `arcaneguilds:gorgon_full_petrify_wave` | `arcaneguilds:demon` | 25t (1.25s) | **180t (9.00s)** | 60 | area floor 3 s; 3x hold (60t -> 180t) |
| `arcaneguilds:gorgon_full_snake_pit` | `arcaneguilds:demon` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:gorgon_serpent_hair` | `arcaneguilds:demon` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:gorilla_full_jungle_slam` | `arcaneguilds:beast` | 30t (1.50s) | **120t (6.00s)** | 8 | hold floor 6 s |
| `arcaneguilds:gorilla_full_knuckle_rush` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:gorilla_full_rock_hurl` | `arcaneguilds:beast` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:gorilla_grapple` | `arcaneguilds:beast` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:grand_chariot` | `arcaneguilds:heavenly_body` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:gravity_change` | `arcaneguilds:gravity_sword` | 20t (1.00s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:gravity_well` | `arcaneguilds:gravity_sword` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:gremlin_full_jinx_bolt` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:gremlin_full_static_hop` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:gremlin_full_wire_snap` | `arcaneguilds:demon` | 35t (1.75s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:gremlin_spark_pinch` | `arcaneguilds:demon` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:griffin_full_feather_rain` | `arcaneguilds:animal_soul` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:griffin_full_sun_screech` | `arcaneguilds:animal_soul` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:griffin_wing_gale` | `arcaneguilds:animal_soul` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:ground_shattering_wave` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:halphas_full_black_gale` | `arcaneguilds:demon` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:halphas_full_eclipse_talon` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:halphas_full_raven_storm` | `arcaneguilds:demon` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:halphas_night_veil` | `arcaneguilds:demon` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:halphas_shadow_dive` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:hawk_full_dive_strike` | `arcaneguilds:animal_soul` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:hawk_full_feather_rain` | `arcaneguilds:animal_soul` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:hawk_full_gale_wing` | `arcaneguilds:animal_soul` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:hawk_sharp_eye` | `arcaneguilds:animal_soul` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:heat_haze` | `arcaneguilds:fire` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:heavenly_body_abyss_break` | `arcaneguilds:heavenly_body` | 24t (1.20s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:heavenly_body_bind_snake` | `arcaneguilds:heavenly_body` | 24t (1.20s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:heavenly_body_comet_rain` | `arcaneguilds:heavenly_body` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:heavenly_body_corona` | `arcaneguilds:heavenly_body` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:heavenly_body_eclipse` | `arcaneguilds:heavenly_body` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:heavenly_body_jiu_leixing` | `arcaneguilds:heavenly_body` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:heavenly_body_orbit` | `arcaneguilds:heavenly_body` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:heavenly_body_sema` | `arcaneguilds:heavenly_body` | 24t (1.20s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:heavenly_body_shooting_star` | `arcaneguilds:heavenly_body` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:heavenly_body_singularity` | `arcaneguilds:heavenly_body` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:heavenly_body_star_lance` | `arcaneguilds:heavenly_body` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:heavenly_gods_boreas` | `arcaneguilds:sky_god_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:heavenly_gods_dance` | `arcaneguilds:sky_god_slayer` | 26t (1.30s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:heavens_wheel_blumenblatt` | `arcaneguilds:sword_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:heavens_wheel_circle_sword` | `arcaneguilds:sword_magic` | 24t (1.20s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:heavens_wheel_pentagram_sword` | `arcaneguilds:sword_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:heavens_wheel_sword_storm` | `arcaneguilds:sword_magic` | 26t (1.30s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:heavy_draw` | `arcaneguilds:gravity_sword` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:hell_lance` | `arcaneguilds:demon` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:hellhound_full_cinder_maw` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:hellhound_full_ember_trail` | `arcaneguilds:demon` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:hellhound_full_flame_pack` | `arcaneguilds:demon` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:hellhound_howl` | `arcaneguilds:demon` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:hidden_fire_form_crimson_lotus_phoenix_blade` | `arcaneguilds:fire_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:high_speed_comet_drop` | `arcaneguilds:high_speed` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:high_speed_cross_dash` | `arcaneguilds:high_speed` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:high_speed_gale_strike` | `arcaneguilds:high_speed` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:high_speed_kick_barrage` | `arcaneguilds:high_speed` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:high_speed_relay_rush` | `arcaneguilds:high_speed` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:high_speed_rush` | `arcaneguilds:high_speed` | 20t (1.00s) | **60t (3.00s)** | 10 | area floor 3 s; 3x hold (10t -> 30t) |
| `arcaneguilds:high_speed_shock_step` | `arcaneguilds:high_speed` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:high_speed_sonic_heel` | `arcaneguilds:high_speed` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:high_speed_whirlwind_kick` | `arcaneguilds:high_speed` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:holy_nova` | `arcaneguilds:white_dragon_slayer` | 27t (1.35s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:holy_ray` | `arcaneguilds:white_dragon_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:homing_shot` | `arcaneguilds:guns_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:horologium_chime` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **120t (6.00s)** | 10 | hold floor 6 s; 3x hold (10t -> 30t) |
| `arcaneguilds:human_possession` | `arcaneguilds:seith_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:hunter_rifle_hawk_shot` | `arcaneguilds:guns_magic` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:hunter_rifle_trail_snare` | `arcaneguilds:guns_magic` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:hydra_fang_snap` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:hydra_venom_spray` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:hyena_full_cackle_wave` | `arcaneguilds:beast` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:hyena_full_pack_lunge` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:hyena_snap_bite` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:ice_devils_black_ice_lance` | `arcaneguilds:ice_devil_slayer` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:ice_devils_cold_grip` | `arcaneguilds:ice_devil_slayer` | 32t (1.60s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:ice_devils_frost_fang` | `arcaneguilds:ice_devil_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:ice_devils_frozen_field` | `arcaneguilds:ice_devil_slayer` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:ice_devils_rage` | `arcaneguilds:ice_devil_slayer` | 20t (1.00s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:ice_devils_rime_rain` | `arcaneguilds:ice_devil_slayer` | 31t (1.55s) | **105t (5.25s)** | 35 | area floor 3 s; 3x hold (35t -> 105t) |
| `arcaneguilds:ice_devils_zeroth_destruction_bow` | `arcaneguilds:ice_devil_slayer` | 27t (1.35s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:ice_devils_zeroth_destruction_fist` | `arcaneguilds:ice_devil_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:ice_devils_zeroth_long_sword` | `arcaneguilds:ice_devil_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:ice_devils_zeroth_spear` | `arcaneguilds:ice_devil_slayer` | 28t (1.40s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:ice_make_battle_axe` | `arcaneguilds:ice_make` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:ice_make_cold_excalibur` | `arcaneguilds:ice_make` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:ice_make_eagle` | `arcaneguilds:ice_make` | 20t (1.00s) | **60t (3.00s)** | 20 | single-target floor 1.5 s; 3x hold (20t -> 60t); hard-to-dodge + high damage |
| `arcaneguilds:ice_make_hammer` | `arcaneguilds:ice_make` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t) |
| `arcaneguilds:ice_make_ice_geyser` | `arcaneguilds:ice_make` | 20t (1.00s) | **60t (3.00s)** | 20 | area floor 3 s; 3x hold (20t -> 60t) |
| `arcaneguilds:ice_make_ice_impact` | `arcaneguilds:ice_make` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:ice_make_lance` | `arcaneguilds:ice_make` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t) |
| `arcaneguilds:ice_make_prison` | `arcaneguilds:ice_make` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:ice_make_snow_dragon` | `arcaneguilds:ice_make` | 20t (1.00s) | **60t (3.00s)** | 20 | area floor 3 s; 3x hold (20t -> 60t) |
| `arcaneguilds:ice_make_super_freeze_arrow` | `arcaneguilds:ice_make` | 22t (1.10s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:icicle` | `arcaneguilds:card_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:illusion_magic` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:imp_full_hex_bolt` | `arcaneguilds:demon` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:imp_full_mischief_swarm` | `arcaneguilds:demon` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:imp_full_pitchfork_rush` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:imp_full_prank_blast` | `arcaneguilds:demon` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:imp_spark_hop` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:infinite_sphere` | `arcaneguilds:arc_of_time` | 32t (1.60s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:iron_crusher_ground_break` | `arcaneguilds:sword_magic` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:iron_dragons_chain` | `arcaneguilds:iron_dragon_slayer` | 35t (1.75s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:iron_dragons_club` | `arcaneguilds:iron_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:iron_dragons_drill` | `arcaneguilds:iron_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:iron_dragons_hard_fist` | `arcaneguilds:iron_dragon_slayer` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:iron_dragons_lance` | `arcaneguilds:iron_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:iron_dragons_lance_demon_logs` | `arcaneguilds:iron_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:iron_dragons_roar` | `arcaneguilds:iron_dragon_slayer` | 26t (1.30s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:iron_dragons_scrap_rain` | `arcaneguilds:iron_dragon_slayer` | 29t (1.45s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:iron_dragons_sword` | `arcaneguilds:iron_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:iron_maiden` | `arcaneguilds:arc_of_embodiment` | 32t (1.60s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:iron_pistol_snap_shot` | `arcaneguilds:guns_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:iron_rock_fist` | `arcaneguilds:earth` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:iron_rock_powder_explosion` | `arcaneguilds:earth` | 24t (1.20s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:iron_rock_spikes` | `arcaneguilds:earth` | 20t (1.00s) | **120t (6.00s)** | 26 | hold floor 6 s; 3x hold (26t -> 78t) |
| `arcaneguilds:iron_rock_wall_continuous_formation` | `arcaneguilds:earth` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:iron_shadow_dragons_club` | `arcaneguilds:iron_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:iron_shadow_dragons_roar` | `arcaneguilds:iron_dragon_slayer` | 26t (1.30s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:iron_shadow_dragons_shade_lance` | `arcaneguilds:iron_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:iron_shadow_dragons_sinking_blade` | `arcaneguilds:iron_dragon_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_embodiment_architects_grasp` | `arcaneguilds:arc_of_embodiment` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_embodiment_brass_sentinels` | `arcaneguilds:arc_of_embodiment` | 16t (0.80s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_embodiment_cast_iron_ring` | `arcaneguilds:arc_of_embodiment` | 34t (1.70s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_arc_of_embodiment_engraved_bastion` | `arcaneguilds:arc_of_embodiment` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_embodiment_figure_charge` | `arcaneguilds:arc_of_embodiment` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_embodiment_golden_imprint` | `arcaneguilds:arc_of_embodiment` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_embodiment_imagined_citadel` | `arcaneguilds:arc_of_embodiment` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_embodiment_moulded_talons` | `arcaneguilds:arc_of_embodiment` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_embodiment_seal_bound_beast` | `arcaneguilds:arc_of_embodiment` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_embodiment_sketched_fist` | `arcaneguilds:arc_of_embodiment` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_embodiment_unwritten_colossus` | `arcaneguilds:arc_of_embodiment` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_time_borrowed_beat` | `arcaneguilds:arc_of_time` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_time_closing_epoch` | `arcaneguilds:arc_of_time` | 18t (0.90s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_arc_of_time_counterclockwise` | `arcaneguilds:arc_of_time` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_time_dial_reset` | `arcaneguilds:arc_of_time` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_time_falling_sand` | `arcaneguilds:arc_of_time` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_time_frozen_chime` | `arcaneguilds:arc_of_time` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_time_lost_hour` | `arcaneguilds:arc_of_time` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_time_pendulum_snare` | `arcaneguilds:arc_of_time` | 34t (1.70s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_arc_of_time_repeating_moment` | `arcaneguilds:arc_of_time` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_time_stolen_tick` | `arcaneguilds:arc_of_time` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_arc_of_time_timekeepers_mark` | `arcaneguilds:arc_of_time` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_crash_aftershock_fists` | `arcaneguilds:crash` | 23t (1.15s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_crash_bracer_break` | `arcaneguilds:crash` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_crash_breakers_cross` | `arcaneguilds:crash` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_crash_casting_fracture` | `arcaneguilds:crash` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_crash_complete_fracture` | `arcaneguilds:crash` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_crash_faultline_punch` | `arcaneguilds:crash` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_crash_fracture_echo` | `arcaneguilds:crash` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_crash_hairline_fracture` | `arcaneguilds:crash` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_crash_impact_knuckle` | `arcaneguilds:crash` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_crash_magic_rebound` | `arcaneguilds:crash` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_crash_maul_crash` | `arcaneguilds:crash` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_earth_basalt_litany` | `arcaneguilds:earth` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_earth_bead_circle` | `arcaneguilds:earth` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_earth_earthen_sanctuary` | `arcaneguilds:earth` | 19t (0.95s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_earth_granite_flick` | `arcaneguilds:earth` | 21t (1.05s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_earth_iron_bead_barrage` | `arcaneguilds:earth` | 18t (0.90s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_earth_last_bead` | `arcaneguilds:earth` | 16t (0.80s) | **120t (6.00s)** | 26 | hold floor 6 s; 3x hold (26t -> 78t) |
| `arcaneguilds:item_earth_masons_tap` | `arcaneguilds:earth` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_earth_quarry_shock` | `arcaneguilds:earth` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_earth_slate_shards` | `arcaneguilds:earth` | 18t (0.90s) | **120t (6.00s)** | 26 | hold floor 6 s; 3x hold (26t -> 78t) |
| `arcaneguilds:item_earth_stonefall_verse` | `arcaneguilds:earth` | 19t (0.95s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_edolas_staves_array_overload` | `arcaneguilds:edolas_staves` | 17t (0.85s) | **90t (4.50s)** | 30 | single-target floor 1.5 s; 3x hold (30t -> 90t); hard-to-dodge + high damage |
| `arcaneguilds:item_edolas_staves_circle_intercept` | `arcaneguilds:edolas_staves` | 19t (0.95s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_edolas_staves_false_horizon` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_edolas_staves_fivefold_convergence` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_edolas_staves_fork_pulse` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_edolas_staves_lacrima_choir` | `arcaneguilds:edolas_staves` | 16t (0.80s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_edolas_staves_linked_circles` | `arcaneguilds:edolas_staves` | 27t (1.35s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_edolas_staves_mirage_pulse` | `arcaneguilds:edolas_staves` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_edolas_staves_reed_pulse` | `arcaneguilds:edolas_staves` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_edolas_staves_resonant_chord` | `arcaneguilds:edolas_staves` | 19t (0.95s) | **90t (4.50s)** | 30 | single-target floor 1.5 s; 3x hold (30t -> 90t); hard-to-dodge + high damage |
| `arcaneguilds:item_edolas_staves_spiral_array` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_edolas_staves_twin_resonance` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 1.5 s; 3x hold (30t -> 90t); hard-to-dodge + high damage |
| `arcaneguilds:item_fire_bellows_punch` | `arcaneguilds:fire` | 16t (0.80s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_braziers_last_coal` | `arcaneguilds:fire` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_burner_screen` | `arcaneguilds:fire` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_fire_cinder_fan` | `arcaneguilds:fire` | 16t (0.80s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_dragon_slayer_burning_backfist` | `arcaneguilds:fire_dragon_slayer` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_dragon_slayer_dragonfire_cross` | `arcaneguilds:fire_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_dragon_slayer_firewyrm_pounce` | `arcaneguilds:fire_dragon_slayer` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_dragon_slayer_flamewing_rush` | `arcaneguilds:fire_dragon_slayer` | 27t (1.35s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:item_fire_dragon_slayer_flare_fang` | `arcaneguilds:fire_dragon_slayer` | 24t (1.20s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:item_fire_dragon_slayer_kiln_claw` | `arcaneguilds:fire_dragon_slayer` | 27t (1.35s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_dragon_slayer_ruby_scale_burst` | `arcaneguilds:fire_dragon_slayer` | 22t (1.10s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:item_fire_dragon_slayer_scarlet_afterburn` | `arcaneguilds:fire_dragon_slayer` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_dragon_slayer_scarlet_furnace_slash` | `arcaneguilds:fire_dragon_slayer` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_dragon_slayer_scorchwheel` | `arcaneguilds:fire_dragon_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_ember_knuckle` | `arcaneguilds:fire` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_fire_flint_spark` | `arcaneguilds:fire` | 21t (1.05s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_fire_god_slayer_black_flame_offering` | `arcaneguilds:fire_god_slayer` | 23t (1.15s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_fire_god_slayer_crown_of_soot` | `arcaneguilds:fire_god_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_god_slayer_dying_censer` | `arcaneguilds:fire_god_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_god_slayer_incense_pyre` | `arcaneguilds:fire_god_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_god_slayer_obsidian_pyre` | `arcaneguilds:fire_god_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_god_slayer_onyx_fang` | `arcaneguilds:fire_god_slayer` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_god_slayer_sable_spark` | `arcaneguilds:fire_god_slayer` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_god_slayer_shrine_pyre` | `arcaneguilds:fire_god_slayer` | 18t (0.90s) | **120t (6.00s)** | 20 | hold floor 6 s; 3x hold (20t -> 60t) |
| `arcaneguilds:item_fire_god_slayer_sootfall_ring` | `arcaneguilds:fire_god_slayer` | 29t (1.45s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_fire_god_slayer_toll_of_ash` | `arcaneguilds:fire_god_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_iridescent_firewheel` | `arcaneguilds:fire` | 17t (0.85s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_fire_lantern_flare` | `arcaneguilds:fire` | 24t (1.20s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_fire_prismflare` | `arcaneguilds:fire` | 17t (0.85s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_fire_violet_emberfall` | `arcaneguilds:fire` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_fire_violet_furnace` | `arcaneguilds:fire` | 17t (0.85s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_fire_wicklash` | `arcaneguilds:fire` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_gravity_sword_anchored_point` | `arcaneguilds:gravity_sword` | 22t (1.10s) | **300t (15.00s)** | 100 | single-target floor 1.5 s; 3x hold (100t -> 300t) |
| `arcaneguilds:item_gravity_sword_archenemy_deep_draw` | `arcaneguilds:gravity_sword` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_gravity_sword_archenemy_falling_crescent` | `arcaneguilds:gravity_sword` | 17t (0.85s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_gravity_sword_archenemy_held_horizon` | `arcaneguilds:gravity_sword` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_gravity_sword_archenemy_severed_gravity` | `arcaneguilds:gravity_sword` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_gravity_sword_drawn_weight` | `arcaneguilds:gravity_sword` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_gravity_sword_falling_edge` | `arcaneguilds:gravity_sword` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_gravity_sword_lodestone_sweep` | `arcaneguilds:gravity_sword` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_gravity_sword_scabbard_check` | `arcaneguilds:gravity_sword` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_gravity_sword_sealed_draw` | `arcaneguilds:gravity_sword` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_gravity_sword_weighted_draw` | `arcaneguilds:gravity_sword` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_heavenly_body_aphelion_flash` | `arcaneguilds:heavenly_body` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_heavenly_body_comet_trail` | `arcaneguilds:heavenly_body` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_heavenly_body_conjunction_beam` | `arcaneguilds:heavenly_body` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_heavenly_body_dark_starfall` | `arcaneguilds:heavenly_body` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_heavenly_body_first_star` | `arcaneguilds:heavenly_body` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_heavenly_body_meridian_ray` | `arcaneguilds:heavenly_body` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_heavenly_body_orrery_orbit` | `arcaneguilds:heavenly_body` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_heavenly_body_perihelion_lance` | `arcaneguilds:heavenly_body` | 16t (0.80s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_heavenly_body_seven_star_meridian` | `arcaneguilds:heavenly_body` | 16t (0.80s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_heavenly_body_zenith_sweep` | `arcaneguilds:heavenly_body` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_high_speed_baton_pass` | `arcaneguilds:high_speed` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_high_speed_corner_cut` | `arcaneguilds:high_speed` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_high_speed_cutback` | `arcaneguilds:high_speed` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_high_speed_flying_start` | `arcaneguilds:high_speed` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_high_speed_lead_change` | `arcaneguilds:high_speed` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_high_speed_photo_finish` | `arcaneguilds:high_speed` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_high_speed_pursuit_lap` | `arcaneguilds:high_speed` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_high_speed_quick_heel` | `arcaneguilds:high_speed` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_high_speed_relay_feint` | `arcaneguilds:high_speed` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_high_speed_spike_launch` | `arcaneguilds:high_speed` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_high_speed_split_second` | `arcaneguilds:high_speed` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_high_speed_stride_check` | `arcaneguilds:high_speed` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_ice_devil_slayer_absolute_rime` | `arcaneguilds:ice_devil_slayer` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_ice_devil_slayer_banishment_frost` | `arcaneguilds:ice_devil_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_ice_devil_slayer_exorcists_slice` | `arcaneguilds:ice_devil_slayer` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_ice_devil_slayer_frostbound_exorcism` | `arcaneguilds:ice_devil_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_ice_devil_slayer_frozen_rune_lance` | `arcaneguilds:ice_devil_slayer` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_ice_devil_slayer_glacial_seal` | `arcaneguilds:ice_devil_slayer` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_ice_devil_slayer_hoarfrost_cut` | `arcaneguilds:ice_devil_slayer` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_ice_devil_slayer_pale_devils_fang` | `arcaneguilds:ice_devil_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_ice_devil_slayer_pale_edge_sweep` | `arcaneguilds:ice_devil_slayer` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_ice_devil_slayer_rime_incision` | `arcaneguilds:ice_devil_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_ice_devil_slayer_tablet_of_rime` | `arcaneguilds:ice_devil_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_iron_dragon_slayer_barbed_iron_club` | `arcaneguilds:iron_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_iron_dragon_slayer_chain_lash` | `arcaneguilds:iron_dragon_slayer` | 33t (1.65s) | **120t (6.00s)** | 26 | hold floor 6 s; 3x hold (26t -> 78t) |
| `arcaneguilds:item_iron_dragon_slayer_forged_harpoon` | `arcaneguilds:iron_dragon_slayer` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_iron_dragon_slayer_ironjaw_hammer` | `arcaneguilds:iron_dragon_slayer` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_iron_dragon_slayer_ironjaw_strike` | `arcaneguilds:iron_dragon_slayer` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_iron_dragon_slayer_steel_scale_blade` | `arcaneguilds:iron_dragon_slayer` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_iron_dragon_slayer_steel_scale_rampart` | `arcaneguilds:iron_dragon_slayer` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_iron_dragon_slayer_tempered_fangs` | `arcaneguilds:iron_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_iron_dragon_slayer_tempered_needle_volley` | `arcaneguilds:iron_dragon_slayer` | 38t (1.90s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_iron_dragon_slayer_token_spike` | `arcaneguilds:iron_dragon_slayer` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_coil_arc` | `arcaneguilds:lightning` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_coil_snap` | `arcaneguilds:lightning` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_lightning_copper_spark` | `arcaneguilds:lightning` | 21t (1.05s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_lightning_dragon_slayer_channelled_fang` | `arcaneguilds:lightning_dragon_slayer` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_lightning_dragon_slayer_conductors_pounce` | `arcaneguilds:lightning_dragon_slayer` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_lightning_dragon_slayer_copper_fang` | `arcaneguilds:lightning_dragon_slayer` | 27t (1.35s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_lightning_dragon_slayer_dragon_channel` | `arcaneguilds:lightning_dragon_slayer` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_lightning_dragon_slayer_hornstrike` | `arcaneguilds:lightning_dragon_slayer` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_lightning_dragon_slayer_red_current_fang` | `arcaneguilds:lightning_dragon_slayer` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_lightning_dragon_slayer_rolling_static` | `arcaneguilds:lightning_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_dragon_slayer_serpentine_bolt` | `arcaneguilds:lightning_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_lightning_dragon_slayer_surgeclaw_reversal` | `arcaneguilds:lightning_dragon_slayer` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_lightning_dragon_slayer_thundercoil_roar` | `arcaneguilds:lightning_dragon_slayer` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_lightning_forked_strike` | `arcaneguilds:lightning` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:item_lightning_god_slayer_black_circuit_break` | `arcaneguilds:lightning_god_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_god_slayer_black_static_barrage` | `arcaneguilds:lightning_god_slayer` | 25t (1.25s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_god_slayer_grounded_oath` | `arcaneguilds:lightning_god_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_lightning_god_slayer_insulator_break` | `arcaneguilds:lightning_god_slayer` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_lightning_god_slayer_ionised_shrine` | `arcaneguilds:lightning_god_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_lightning_god_slayer_obsidian_conduit` | `arcaneguilds:lightning_god_slayer` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_lightning_god_slayer_obsidian_thunderhead` | `arcaneguilds:lightning_god_slayer` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_lightning_god_slayer_shrine_arc` | `arcaneguilds:lightning_god_slayer` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_god_slayer_temple_thunderbolt` | `arcaneguilds:lightning_god_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_lightning_god_slayer_thunder_shrine_salvo` | `arcaneguilds:lightning_god_slayer` | 20t (1.00s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_live_circuit` | `arcaneguilds:lightning` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_pulse_grounding` | `arcaneguilds:lightning` | 19t (0.95s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_lightning_relay_convergence` | `arcaneguilds:lightning` | 16t (0.80s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:item_lightning_relay_discharge` | `arcaneguilds:lightning` | 17t (0.85s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_lightning_static_feedback` | `arcaneguilds:lightning` | 19t (0.95s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_lightning_storm_channel` | `arcaneguilds:lightning` | 16t (0.80s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_lightning_thunder_resonance` | `arcaneguilds:lightning` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_memory_make_memory_make_burning_refrain` | `arcaneguilds:memory_make` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_memory_make_memory_make_constellation_recall` | `arcaneguilds:memory_make` | 27t (1.35s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_memory_make_memory_make_flash_note` | `arcaneguilds:memory_make` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_memory_make_memory_make_kept_spark` | `arcaneguilds:memory_make` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_memory_make_memory_make_last_recollection` | `arcaneguilds:memory_make` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_memory_make_memory_make_layered_echo` | `arcaneguilds:memory_make` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_memory_make_memory_make_mirror_recall` | `arcaneguilds:memory_make` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_memory_make_memory_make_palimpsest_wave` | `arcaneguilds:memory_make` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_memory_make_memory_make_reflected_thought` | `arcaneguilds:memory_make` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_memory_make_memory_make_unforgotten_flame` | `arcaneguilds:memory_make` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_memory_make_memory_make_winter_memory` | `arcaneguilds:memory_make` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_poison_dragon_slayer_coiled_venom` | `arcaneguilds:poison_dragon_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_poison_dragon_slayer_corrosive_coil` | `arcaneguilds:poison_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_poison_dragon_slayer_fume_curtain` | `arcaneguilds:poison_dragon_slayer` | 27t (1.35s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_poison_dragon_slayer_lacrima_venom_fang` | `arcaneguilds:poison_dragon_slayer` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_poison_dragon_slayer_serpent_cloudburst` | `arcaneguilds:poison_dragon_slayer` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_poison_dragon_slayer_sheathed_fang` | `arcaneguilds:poison_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_poison_dragon_slayer_spitting_claw` | `arcaneguilds:poison_dragon_slayer` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_poison_dragon_slayer_toxin_rake` | `arcaneguilds:poison_dragon_slayer` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_poison_dragon_slayer_toxin_resonance` | `arcaneguilds:poison_dragon_slayer` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_poison_dragon_slayer_venom_coil` | `arcaneguilds:poison_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_script_magic_dark_ecriture_binding_point` | `arcaneguilds:script_magic` | 24t (1.20s) | **300t (15.00s)** | 100 | hold floor 6 s; 3x hold (100t -> 300t) |
| `arcaneguilds:item_script_magic_dark_ecriture_blot` | `arcaneguilds:script_magic` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_script_magic_dark_ecriture_dark_margin` | `arcaneguilds:script_magic` | 18t (0.90s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_script_magic_dark_ecriture_erasure` | `arcaneguilds:script_magic` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_script_magic_dark_ecriture_etched_lunge` | `arcaneguilds:script_magic` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_script_magic_dark_ecriture_redaction` | `arcaneguilds:script_magic` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_script_magic_dark_ecriture_score` | `arcaneguilds:script_magic` | 22t (1.10s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_script_magic_dark_ecriture_smudge` | `arcaneguilds:script_magic` | 23t (1.15s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_script_magic_dark_ecriture_steel_margin` | `arcaneguilds:script_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_script_magic_jutsu_shiki_boundary_seal` | `arcaneguilds:script_magic` | 22t (1.10s) | **300t (15.00s)** | 100 | single-target floor 1.5 s; 3x hold (100t -> 300t) |
| `arcaneguilds:item_script_magic_jutsu_shiki_closed_clause` | `arcaneguilds:script_magic` | 19t (0.95s) | **135t (6.75s)** | 45 | single-target floor 1.5 s; 3x hold (45t -> 135t) |
| `arcaneguilds:item_script_magic_jutsu_shiki_final_clause` | `arcaneguilds:script_magic` | 18t (0.90s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_seith_magic_doll_encirclement` | `arcaneguilds:seith_magic` | 18t (0.90s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_seith_magic_fivefold_volley` | `arcaneguilds:seith_magic` | 18t (0.90s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_seith_magic_mask_phalanx` | `arcaneguilds:seith_magic` | 22t (1.10s) | **90t (4.50s)** | 30 | single-target floor 1.5 s; 3x hold (30t -> 90t); hard-to-dodge + high damage |
| `arcaneguilds:item_seith_magic_orbit_crossfire` | `arcaneguilds:seith_magic` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_seith_magic_orbit_reversal` | `arcaneguilds:seith_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_seith_magic_pinwheel_formation` | `arcaneguilds:seith_magic` | 18t (0.90s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_seith_magic_ring_formation` | `arcaneguilds:seith_magic` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_seith_magic_spool_lash` | `arcaneguilds:seith_magic` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_seith_magic_totem_interpose` | `arcaneguilds:seith_magic` | 19t (0.95s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_seith_magic_totem_tap` | `arcaneguilds:seith_magic` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_sensory_link_gilded_chorus` | `arcaneguilds:sensory_link` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_sensory_link_gilded_spindle` | `arcaneguilds:sensory_link` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_sensory_link_linked_reprieve` | `arcaneguilds:sensory_link` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_sensory_link_maguilty_weave` | `arcaneguilds:sensory_link` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_sensory_link_rebound_thread` | `arcaneguilds:sensory_link` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_sensory_link_resonance_rain` | `arcaneguilds:sensory_link` | 23t (1.15s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_sensory_link_resonant_blades` | `arcaneguilds:sensory_link` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_sensory_link_second_pulse` | `arcaneguilds:sensory_link` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_sensory_link_severed_signal` | `arcaneguilds:sensory_link` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_sensory_link_shared_echo` | `arcaneguilds:sensory_link` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_sensory_link_spun_ward` | `arcaneguilds:sensory_link` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_sensory_link_thread_prick` | `arcaneguilds:sensory_link` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_shadow_dragon_slayer_blackwing_slice` | `arcaneguilds:shadow_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_shadow_dragon_slayer_clasp_ambush` | `arcaneguilds:shadow_dragon_slayer` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_shadow_dragon_slayer_dusk_bind` | `arcaneguilds:shadow_dragon_slayer` | 26t (1.30s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:item_shadow_dragon_slayer_lacrima_eclipse_fang` | `arcaneguilds:shadow_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_shadow_dragon_slayer_lightless_roar` | `arcaneguilds:shadow_dragon_slayer` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_shadow_dragon_slayer_midnight_wings` | `arcaneguilds:shadow_dragon_slayer` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_shadow_dragon_slayer_shadowcoil_rush` | `arcaneguilds:shadow_dragon_slayer` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_shadow_dragon_slayer_umbral_tail_sweep` | `arcaneguilds:shadow_dragon_slayer` | 36t (1.80s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_shadow_dragon_slayer_umbral_wing_rush` | `arcaneguilds:shadow_dragon_slayer` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_sky_dragon_slayer_azure_wing_sweep` | `arcaneguilds:sky_dragon_slayer` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_sky_dragon_slayer_clearwind_breath` | `arcaneguilds:sky_dragon_slayer` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_sky_dragon_slayer_dragons_uplift` | `arcaneguilds:sky_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_sky_dragon_slayer_restoring_draft` | `arcaneguilds:sky_dragon_slayer` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_sky_dragon_slayer_restoring_note` | `arcaneguilds:sky_dragon_slayer` | 36t (1.80s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_sky_dragon_slayer_skywake_burst` | `arcaneguilds:sky_dragon_slayer` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_sky_dragon_slayer_tailwind_pulse` | `arcaneguilds:sky_dragon_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_sky_god_slayer_black_feather_dart` | `arcaneguilds:sky_god_slayer` | 23t (1.15s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_sky_god_slayer_black_gale_benediction` | `arcaneguilds:sky_god_slayer` | 23t (1.15s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_sky_god_slayer_inkwind_slash` | `arcaneguilds:sky_god_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_sky_god_slayer_midnight_updraft` | `arcaneguilds:sky_god_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_sky_god_slayer_onyx_skyburst` | `arcaneguilds:sky_god_slayer` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_sky_god_slayer_shrine_dance` | `arcaneguilds:sky_god_slayer` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_sky_god_slayer_shrine_tempest` | `arcaneguilds:sky_god_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_sky_god_slayer_shrine_updraft` | `arcaneguilds:sky_god_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_sky_god_slayer_tempest_offering` | `arcaneguilds:sky_god_slayer` | 23t (1.15s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_solid_script_solid_script_cross_out` | `arcaneguilds:solid_script` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_solid_script_solid_script_double_line` | `arcaneguilds:solid_script` | 17t (0.85s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_solid_script_solid_script_edge` | `arcaneguilds:solid_script` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_solid_script_solid_script_fold` | `arcaneguilds:solid_script` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_solid_script_solid_script_full_stop` | `arcaneguilds:solid_script` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_solid_script_solid_script_read_ahead` | `arcaneguilds:solid_script` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_solid_script_solid_script_scratch` | `arcaneguilds:solid_script` | 31t (1.55s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_solid_script_solid_script_seal` | `arcaneguilds:solid_script` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_solid_script_solid_script_splinter` | `arcaneguilds:solid_script` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_solid_script_solid_script_stamp` | `arcaneguilds:solid_script` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_solid_script_solid_script_stitch` | `arcaneguilds:solid_script` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_solid_script_solid_script_visor` | `arcaneguilds:solid_script` | 21t (1.05s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_teleport_blank_margin` | `arcaneguilds:teleport` | 19t (0.95s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_teleport_compass_reversal` | `arcaneguilds:teleport` | 21t (1.05s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:item_teleport_crossing_cut` | `arcaneguilds:teleport` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_teleport_map_fold` | `arcaneguilds:teleport` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_teleport_waystone_intercept` | `arcaneguilds:teleport` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_teleport_waystone_relay` | `arcaneguilds:teleport` | 17t (0.85s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_titan_braced_step` | `arcaneguilds:titan` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_titan_colossus_hold` | `arcaneguilds:titan` | 19t (0.95s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_titan_colossus_uppercut` | `arcaneguilds:titan` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_titan_full_weight_stomp` | `arcaneguilds:titan` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_titan_heel_quake` | `arcaneguilds:titan` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_titan_oversized_hook` | `arcaneguilds:titan` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_titan_titan_knuckle` | `arcaneguilds:titan` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_titan_titans_double_fist` | `arcaneguilds:titan` | 18t (0.90s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_titan_vambrace_hammer` | `arcaneguilds:titan` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:item_titan_wristband_punch` | `arcaneguilds:titan` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_water_backwater_catch` | `arcaneguilds:water` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_water_breakwater_ring` | `arcaneguilds:water` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_water_cloudburst_needles` | `arcaneguilds:water` | 19t (0.95s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_water_dolls_downpour` | `arcaneguilds:water` | 15t (0.75s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_water_droplet_dart` | `arcaneguilds:water` | 21t (1.05s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_water_ebb_shears` | `arcaneguilds:water` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_water_flood_veil` | `arcaneguilds:water` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_water_rainwoven_wings` | `arcaneguilds:water` | 19t (0.95s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_water_reed_current` | `arcaneguilds:water` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_water_runoff_spiral` | `arcaneguilds:water` | 19t (0.95s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_water_shelter_from_the_rain` | `arcaneguilds:water` | 19t (0.95s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_water_undercurrent_lash` | `arcaneguilds:water` | 17t (0.85s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:item_white_dragon_slayer_full_spectrum_roar` | `arcaneguilds:white_dragon_slayer` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_white_dragon_slayer_lacrima_stigma` | `arcaneguilds:white_dragon_slayer` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_white_dragon_slayer_marked_talon` | `arcaneguilds:white_dragon_slayer` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_white_dragon_slayer_prism_fang_ray` | `arcaneguilds:white_dragon_slayer` | 27t (1.35s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_white_dragon_slayer_radiant_nova` | `arcaneguilds:white_dragon_slayer` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_white_dragon_slayer_shard_halo` | `arcaneguilds:white_dragon_slayer` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_white_dragon_slayer_stigma_pounce` | `arcaneguilds:white_dragon_slayer` | 27t (1.35s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:item_white_dragon_slayer_sunlit_talon` | `arcaneguilds:white_dragon_slayer` | 27t (1.35s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_white_dragon_slayer_white_afterimage` | `arcaneguilds:white_dragon_slayer` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_white_dragon_slayer_white_dawn_fang` | `arcaneguilds:white_dragon_slayer` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_wind_chime_cut` | `arcaneguilds:wind` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_wind_crosswind_chime` | `arcaneguilds:wind` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_wind_cyclone_reap` | `arcaneguilds:wind` | 17t (0.85s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_wind_eye_of_the_scythe` | `arcaneguilds:wind` | 17t (0.85s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_wind_fan_shear` | `arcaneguilds:wind` | 16t (0.80s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_wind_folding_gale` | `arcaneguilds:wind` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_wind_scythe_draft` | `arcaneguilds:wind` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_wind_slipstream_step` | `arcaneguilds:wind` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:item_wind_streamer_flick` | `arcaneguilds:wind` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:item_wind_whistling_dart` | `arcaneguilds:wind` | 21t (1.05s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:item_wind_windbreak_sweep` | `arcaneguilds:wind` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:jackal_full_howl` | `arcaneguilds:beast` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:jackal_full_sand_dash` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:jackal_full_snap_volley` | `arcaneguilds:beast` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:jackal_quick_fang` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:jet_black_sword` | `arcaneguilds:arc_of_embodiment` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:jutsu_shiki` | `arcaneguilds:script_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:karma_demon_iron_god_sword` | `arcaneguilds:iron_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:knight_halberd_cleave` | `arcaneguilds:sword_magic` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:kobold_full_mine_blast` | `arcaneguilds:demon` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:kobold_full_pick_strike` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:kobold_torch_swipe` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:kobold_tunnel_hop` | `arcaneguilds:demon` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:lacerta_quick_dart` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:last_ages` | `arcaneguilds:arc_of_time` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:lepus_swift_hop` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:libra_gravity_change` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **180t (9.00s)** | 60 | area floor 3 s; 3x hold (60t -> 180t) |
| `arcaneguilds:lightning_body` | `arcaneguilds:lightning` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:lightning_dragons_breakdown_fist` | `arcaneguilds:lightning_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:lightning_dragons_iron_fist` | `arcaneguilds:lightning_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:lightning_dragons_iron_hammer` | `arcaneguilds:lightning_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:lightning_dragons_jaw` | `arcaneguilds:lightning_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:lightning_dragons_roar` | `arcaneguilds:lightning_dragon_slayer` | 20t (1.00s) | **120t (6.00s)** | 10 | hold floor 6 s; 3x hold (10t -> 30t) |
| `arcaneguilds:lightning_dragons_storm_field` | `arcaneguilds:lightning_dragon_slayer` | 28t (1.40s) | **180t (9.00s)** | 60 | area floor 3 s; 3x hold (60t -> 180t) |
| `arcaneguilds:lightning_dragons_thunder_claw` | `arcaneguilds:lightning_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:lightning_empress_spear_volley` | `arcaneguilds:sword_magic` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:lightning_empress_thunder_spear` | `arcaneguilds:sword_magic` | 25t (1.25s) | **120t (6.00s)** | 8 | hold floor 6 s; hard-to-dodge + high damage |
| `arcaneguilds:lightning_flame_dragons_brilliant_flame` | `arcaneguilds:fire_dragon_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:lightning_flame_dragons_crimson_bolt_dive` | `arcaneguilds:fire_dragon_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:lightning_flame_dragons_roar` | `arcaneguilds:fire_dragon_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:lightning_flame_dragons_thunder_fist` | `arcaneguilds:fire_dragon_slayer` | 28t (1.40s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:lightning_gods_bellow` | `arcaneguilds:lightning_god_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:lightning_gods_black_dive` | `arcaneguilds:lightning_god_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:lightning_gods_black_spear` | `arcaneguilds:lightning_god_slayer` | 25t (1.25s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:lightning_gods_charged_particle_cannon` | `arcaneguilds:lightning_god_slayer` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:lightning_gods_dark_arc` | `arcaneguilds:lightning_god_slayer` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:lightning_gods_judgment` | `arcaneguilds:lightning_god_slayer` | 24t (1.20s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:lightning_gods_storm_cage` | `arcaneguilds:lightning_god_slayer` | 24t (1.20s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:lightning_gods_thunder_rain` | `arcaneguilds:lightning_god_slayer` | 28t (1.40s) | **120t (6.00s)** | 5 | hold floor 6 s |
| `arcaneguilds:lightning_magic_chain_bolt` | `arcaneguilds:lightning` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:line_formation` | `arcaneguilds:seith_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:link_snare` | `arcaneguilds:sensory_link` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 1.5 s; 3x hold (100t -> 300t) |
| `arcaneguilds:lion_brilliance` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:lucy_kick` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:lucy_punch` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:luminous_minutes` | `arcaneguilds:arc_of_time` | 32t (1.60s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:lynx_full_claw_dance` | `arcaneguilds:beast` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:lynx_full_keen_lock` | `arcaneguilds:beast` | 31t (1.55s) | **120t (6.00s)** | 14 | hold floor 6 s; 3x hold (14t -> 42t); hard-to-dodge + high damage |
| `arcaneguilds:lynx_full_snow_leap` | `arcaneguilds:beast` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:lyra_lullaby` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **180t (9.00s)** | 60 | area floor 3 s; 3x hold (60t -> 180t) |
| `arcaneguilds:magic_wind_palm` | `arcaneguilds:wind` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:maguilty_bloom` | `arcaneguilds:sensory_link` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:maguilty_chain` | `arcaneguilds:sensory_link` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:maguilty_lash` | `arcaneguilds:sensory_link` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:maguilty_pulse` | `arcaneguilds:sensory_link` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:maguilty_rain` | `arcaneguilds:sensory_link` | 21t (1.05s) | **75t (3.75s)** | 25 | area floor 3 s; 3x hold (25t -> 75t) |
| `arcaneguilds:maguilty_rays` | `arcaneguilds:sensory_link` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:maguilty_sodom` | `arcaneguilds:sensory_link` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:maguilty_ward` | `arcaneguilds:sensory_link` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:megaton_red_lightning` | `arcaneguilds:lightning_dragon_slayer` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:memory_copy` | `arcaneguilds:memory_make` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:memory_make_blade_of_flashing_lightning` | `arcaneguilds:memory_make` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:memory_make_colorful_slashing_attack_flames` | `arcaneguilds:memory_make` | 28t (1.40s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:memory_make_line_of_ancient_master_swordsmen` | `arcaneguilds:memory_make` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:memory_make_shadow_bind` | `arcaneguilds:memory_make` | 32t (1.60s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:memory_make_showering_ancient_wisdom` | `arcaneguilds:memory_make` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:memory_make_shrine_of_turbulent_fang` | `arcaneguilds:memory_make` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:memory_make_sword_of_frozen_black_lightning` | `arcaneguilds:memory_make` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:mephit_cinder_spit` | `arcaneguilds:demon` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:mephit_full_ember_dash` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:mephit_full_smoke_burst` | `arcaneguilds:demon` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:mephit_full_soot_volley` | `arcaneguilds:demon` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:milky_way` | `arcaneguilds:sky_dragon_slayer` | 31t (1.55s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:mist_veil` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:morning_star_light_burst` | `arcaneguilds:sword_magic` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:morning_star_twin_glow` | `arcaneguilds:sword_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:nakagami_heavens_divide` | `arcaneguilds:sword_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:nakagami_magic_sever` | `arcaneguilds:sword_magic` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:nakagami_starlight` | `arcaneguilds:sword_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:night_of_falling_stars` | `arcaneguilds:memory_make` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:oak_musket_heavy_slug` | `arcaneguilds:guns_magic` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:open_gate_aquarius` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:open_gate_leo` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:open_gate_taurus` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:ophiuchus_coil` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:ophiuchus_snake_strike` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:orange_fire` | `arcaneguilds:fire` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:orion_belt_volley` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:orion_hunters_spear` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:otter_full_shell_smash` | `arcaneguilds:animal_soul` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:otter_full_whirlpool` | `arcaneguilds:animal_soul` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:otter_pebble_toss` | `arcaneguilds:animal_soul` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:overcharge` | `arcaneguilds:lightning` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:owl_full_feather_blades` | `arcaneguilds:animal_soul` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:owl_full_moon_dive` | `arcaneguilds:animal_soul` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:owl_hoot` | `arcaneguilds:animal_soul` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:owl_silent_swoop` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:parallel_worlds` | `arcaneguilds:arc_of_time` | 32t (1.60s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:paralyze_bullet` | `arcaneguilds:guns_magic` | 20t (1.00s) | **150t (7.50s)** | 50 | single-target floor 1.5 s; 3x hold (50t -> 150t) |
| `arcaneguilds:pegasus_gust_hoof` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pegasus_wings` | `arcaneguilds:arc_of_embodiment` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:phoenix_ember_wing` | `arcaneguilds:celestial_spirit` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:photon_slicer` | `arcaneguilds:sword_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:piercing_lance_thrust` | `arcaneguilds:sword_magic` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:piercing_shot` | `arcaneguilds:guns_magic` | 20t (1.00s) | **150t (7.50s)** | 50 | single-target floor 1.5 s; 3x hold (50t -> 150t) |
| `arcaneguilds:pig_full_mud_splash` | `arcaneguilds:animal_soul` | 25t (1.25s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pig_full_snout_bump` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pig_full_squeal` | `arcaneguilds:animal_soul` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pig_trot_charge` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pisces_twin_fish` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pisces_whirlpool` | `arcaneguilds:celestial_spirit` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pleiades` | `arcaneguilds:heavenly_body` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:plue_shiver` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:poison_dragons_jaw` | `arcaneguilds:poison_dragon_slayer` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:poison_dragons_roar` | `arcaneguilds:poison_dragon_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:poison_dragons_rot_burst` | `arcaneguilds:poison_dragon_slayer` | 27t (1.35s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:poison_dragons_scale` | `arcaneguilds:poison_dragon_slayer` | 32t (1.60s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:poison_dragons_sharp_horn` | `arcaneguilds:poison_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:poison_dragons_spiral_jaw` | `arcaneguilds:poison_dragon_slayer` | 32t (1.60s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:poison_dragons_twin_fang` | `arcaneguilds:poison_dragon_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:poison_dragons_twin_wings` | `arcaneguilds:poison_dragon_slayer` | 28t (1.40s) | **180t (9.00s)** | 60 | area floor 3 s; 3x hold (60t -> 180t) |
| `arcaneguilds:poison_dragons_venom_rain` | `arcaneguilds:poison_dragon_slayer` | 31t (1.55s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:poison_mist` | `arcaneguilds:poison_dragon_slayer` | 28t (1.40s) | **180t (9.00s)** | 60 | area floor 3 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_animal_soul_burrow_feint` | `arcaneguilds:animal_soul` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:pool_b_animal_soul_migratory_flight` | `arcaneguilds:animal_soul` | 24t (1.20s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_animal_soul_prowling_leap` | `arcaneguilds:animal_soul` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_animal_soul_spring_heel` | `arcaneguilds:animal_soul` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_animal_soul_webbed_sprint` | `arcaneguilds:animal_soul` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_aqua_metria` | `arcaneguilds:celestial_spirit` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_arc_of_embodiment_brass_mantis` | `arcaneguilds:arc_of_embodiment` | 27t (1.35s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:pool_b_arc_of_embodiment_bronze_chariot` | `arcaneguilds:arc_of_embodiment` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_arc_of_embodiment_colossus_of_glass` | `arcaneguilds:arc_of_embodiment` | 28t (1.40s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_arc_of_embodiment_glass_hound` | `arcaneguilds:arc_of_embodiment` | 31t (1.55s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_arc_of_embodiment_marionette_blade` | `arcaneguilds:arc_of_embodiment` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_arc_of_embodiment_paper_drake` | `arcaneguilds:arc_of_embodiment` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_arc_of_embodiment_serpent_ring` | `arcaneguilds:arc_of_embodiment` | 26t (1.30s) | **180t (9.00s)** | 60 | area floor 3 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_arc_of_time_aftershock_loop` | `arcaneguilds:arc_of_time` | 37t (1.85s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_arc_of_time_borrowed_second` | `arcaneguilds:arc_of_time` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_arc_of_time_clockfall` | `arcaneguilds:arc_of_time` | 31t (1.55s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_arc_of_time_deferred_strike` | `arcaneguilds:arc_of_time` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_arc_of_time_sandglass_snare` | `arcaneguilds:arc_of_time` | 30t (1.50s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_arc_of_time_stalled_horizon` | `arcaneguilds:arc_of_time` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_arc_of_time_stolen_tempo` | `arcaneguilds:arc_of_time` | 31t (1.55s) | **135t (6.75s)** | 45 | single-target floor 1.5 s; 3x hold (45t -> 135t) |
| `arcaneguilds:pool_b_arc_of_time_unspent_hour` | `arcaneguilds:arc_of_time` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_bank_shot` | `arcaneguilds:guns_magic` | 13t (0.65s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_basalt_half_dome` | `arcaneguilds:earth` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_beast_arm_barbed_claw` | `arcaneguilds:beast` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_beast_arm_battering_ram` | `arcaneguilds:beast` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_beast_arm_behemoth_slam` | `arcaneguilds:beast` | 23t (1.15s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_beast_arm_hammer_horn` | `arcaneguilds:beast` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_beast_arm_pincer_throw` | `arcaneguilds:beast` | 21t (1.05s) | **300t (15.00s)** | 100 | single-target floor 1.5 s; 3x hold (100t -> 300t) |
| `arcaneguilds:pool_b_beast_arm_scale_mantle` | `arcaneguilds:beast` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_beast_arm_tusk_parry` | `arcaneguilds:beast` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_beast_arm_twin_antlers` | `arcaneguilds:beast` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_bedrock_stamp` | `arcaneguilds:earth` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_black_crucible` | `arcaneguilds:demon` | 33t (1.65s) | **200t (10.00s)** | 8 | finisher floor 10 s |
| `arcaneguilds:pool_b_blue_ember_rake` | `arcaneguilds:fire` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_boulder_coil` | `arcaneguilds:earth` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_brackish_coil` | `arcaneguilds:water` | 17t (0.85s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:pool_b_branching_current` | `arcaneguilds:lightning` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_call_cards` | `arcaneguilds:card_magic` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_card_magic_crown_draw` | `arcaneguilds:card_magic` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_card_magic_cutting_shuffle` | `arcaneguilds:card_magic` | 21t (1.05s) | **90t (4.50s)** | 30 | single-target floor 1.5 s; 3x hold (30t -> 90t); hard-to-dodge + high damage |
| `arcaneguilds:pool_b_card_magic_face_down_seal` | `arcaneguilds:card_magic` | 21t (1.05s) | **300t (15.00s)** | 100 | single-target floor 1.5 s; 3x hold (100t -> 300t) |
| `arcaneguilds:pool_b_card_magic_falling_court` | `arcaneguilds:card_magic` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_card_magic_final_hand` | `arcaneguilds:card_magic` | 24t (1.20s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_card_magic_fourfold_deal` | `arcaneguilds:card_magic` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_card_magic_glass_suit` | `arcaneguilds:card_magic` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_celestial_magic_gate_of_falling_starlight` | `arcaneguilds:celestial_spirit` | 24t (1.20s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_celestial_magic_guiding_thread` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_celestial_magic_lantern_constellation` | `arcaneguilds:celestial_spirit` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_celestial_magic_silver_parry` | `arcaneguilds:celestial_spirit` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_chevron_formation` | `arcaneguilds:seith_magic` | 23t (1.15s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_cinder_crest` | `arcaneguilds:fire` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_concussive_round` | `arcaneguilds:guns_magic` | 22t (1.10s) | **150t (7.50s)** | 50 | single-target floor 1.5 s; 3x hold (50t -> 150t) |
| `arcaneguilds:pool_b_conductor_line` | `arcaneguilds:lightning` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_counterburst_shot` | `arcaneguilds:guns_magic` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_crash_buckle` | `arcaneguilds:crash` | 27t (1.35s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:pool_b_crash_chip_shot` | `arcaneguilds:crash` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_crash_fault_line` | `arcaneguilds:crash` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_crash_rebound_fracture` | `arcaneguilds:crash` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_crash_split_horizon` | `arcaneguilds:crash` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_crash_thousand_splinters` | `arcaneguilds:crash` | 28t (1.40s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_crash_wedge_blow` | `arcaneguilds:crash` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_crimson_firestorm` | `arcaneguilds:fire` | 23t (1.15s) | **200t (10.00s)** | 40 | finisher floor 10 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_crimson_lotus_caldera_burst` | `arcaneguilds:fire_dragon_slayer` | 36t (1.80s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_crossfire_round` | `arcaneguilds:guns_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_crosswind_sweep` | `arcaneguilds:wind` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_dark_ecriture_black_edict` | `arcaneguilds:script_magic` | 33t (1.65s) | **200t (10.00s)** | 40 | finisher floor 10 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_dark_ecriture_countermark` | `arcaneguilds:script_magic` | 22t (1.10s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_dark_ecriture_numbness` | `arcaneguilds:script_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_dark_ecriture_panic` | `arcaneguilds:script_magic` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:pool_b_dark_ecriture_severance` | `arcaneguilds:script_magic` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_dark_ecriture_thorn_script` | `arcaneguilds:script_magic` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_direct_line_backtrack` | `arcaneguilds:teleport` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_direct_line_false_exit` | `arcaneguilds:teleport` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_direct_line_intercept` | `arcaneguilds:teleport` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:pool_b_direct_line_jump_cut` | `arcaneguilds:teleport` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_direct_line_pinpoint` | `arcaneguilds:teleport` | 21t (1.05s) | **300t (15.00s)** | 100 | single-target floor 1.5 s; 3x hold (100t -> 300t) |
| `arcaneguilds:pool_b_draft_parry` | `arcaneguilds:wind` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_driftwater_lance` | `arcaneguilds:water` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_eight_layered_magic_circle_lantern_vault` | `arcaneguilds:edolas_staves` | 23t (1.15s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_event_horizon_kata` | `arcaneguilds:gravity_sword` | 24t (1.20s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_evil_orb` | `arcaneguilds:demon` | 24t (1.20s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_evil_shower` | `arcaneguilds:demon` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_explosion_punch` | `arcaneguilds:demon` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_fall_kata` | `arcaneguilds:gravity_sword` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_falling_slabs` | `arcaneguilds:earth` | 24t (1.20s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_feather_kata` | `arcaneguilds:gravity_sword` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_fiend_step` | `arcaneguilds:demon` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:pool_b_fire_dragons_blazing_dive` | `arcaneguilds:fire_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_fire_dragons_brilliant_flame` | `arcaneguilds:fire_dragon_slayer` | 31t (1.55s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_fire_dragons_furnace_tail` | `arcaneguilds:fire_dragon_slayer` | 27t (1.35s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_fire_dragons_kiln_breath` | `arcaneguilds:fire_dragon_slayer` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_fire_dragons_scorch_step` | `arcaneguilds:fire_dragon_slayer` | 27t (1.35s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_fire_gods_black_brand` | `arcaneguilds:fire_god_slayer` | 27t (1.35s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:pool_b_fire_gods_cauterizing_ring` | `arcaneguilds:fire_god_slayer` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_fire_gods_coalstorm` | `arcaneguilds:fire_god_slayer` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_fire_gods_obsidian_wake` | `arcaneguilds:fire_god_slayer` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_fire_gods_pitchflame_cage` | `arcaneguilds:fire_god_slayer` | 32t (1.60s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_fire_gods_soot_spear` | `arcaneguilds:fire_god_slayer` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_fire_gods_sunless_furnace` | `arcaneguilds:fire_god_slayer` | 31t (1.55s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_flare_round` | `arcaneguilds:guns_magic` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_floodgate_spiral` | `arcaneguilds:water` | 27t (1.35s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_foam_screen` | `arcaneguilds:water` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_forked_flash` | `arcaneguilds:lightning` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_four_layered_magic_circle_split_wave` | `arcaneguilds:edolas_staves` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_full_magazine_salvo` | `arcaneguilds:guns_magic` | 23t (1.15s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_furnace_punch` | `arcaneguilds:fire` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_giant_basin_slam` | `arcaneguilds:titan` | 22t (1.10s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_giant_double_stomp` | `arcaneguilds:titan` | 23t (1.15s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_giant_hammer_sweep` | `arcaneguilds:titan` | 19t (0.95s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_giant_heel_tap` | `arcaneguilds:titan` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_giant_overhead_clap` | `arcaneguilds:titan` | 22t (1.10s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_giant_shoulder_drop` | `arcaneguilds:titan` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_giant_wide_palm` | `arcaneguilds:titan` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_grand_convergence_formation` | `arcaneguilds:seith_magic` | 26t (1.30s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_gravel_bolt` | `arcaneguilds:earth` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_grounded_circuit` | `arcaneguilds:lightning` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_gust_meridian` | `arcaneguilds:wind` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_heavenly_body_celestial_meridian` | `arcaneguilds:heavenly_body` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_heavenly_body_perihelion` | `arcaneguilds:heavenly_body` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_heavenly_body_red_giant` | `arcaneguilds:heavenly_body` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_heavenly_body_sema` | `arcaneguilds:heavenly_body` | 24t (1.20s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_heavenly_body_star_needle` | `arcaneguilds:heavenly_body` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_heavenly_body_umbra` | `arcaneguilds:heavenly_body` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_heavenly_body_zodiac_arc` | `arcaneguilds:heavenly_body` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:pool_b_hellbrand_tether` | `arcaneguilds:demon` | 25t (1.25s) | **120t (6.00s)** | 36 | hold floor 6 s; 3x hold (36t -> 108t) |
| `arcaneguilds:pool_b_high_speed_burst_tackle` | `arcaneguilds:high_speed` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_high_speed_heel_reversal` | `arcaneguilds:high_speed` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:pool_b_high_speed_lateral_cut` | `arcaneguilds:high_speed` | 22t (1.10s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:pool_b_high_speed_slip_turn` | `arcaneguilds:high_speed` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_high_speed_stride_break` | `arcaneguilds:high_speed` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_high_speed_switchback` | `arcaneguilds:high_speed` | 22t (1.10s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:pool_b_high_speed_vanishing_lap` | `arcaneguilds:high_speed` | 24t (1.20s) | **200t (10.00s)** | 10 | finisher floor 10 s; 3x hold (10t -> 30t) |
| `arcaneguilds:pool_b_ice_devils_black_glacier` | `arcaneguilds:ice_devil_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_ice_devils_dark_hail` | `arcaneguilds:ice_devil_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_ice_devils_frost_seal` | `arcaneguilds:ice_devil_slayer` | 30t (1.50s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_ice_devils_rime_crescent` | `arcaneguilds:ice_devil_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_ice_devils_zeroth_chain` | `arcaneguilds:ice_devil_slayer` | 29t (1.45s) | **120t (6.00s)** | 24 | hold floor 6 s; 3x hold (24t -> 72t) |
| `arcaneguilds:pool_b_ice_devils_zeroth_hook` | `arcaneguilds:ice_devil_slayer` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_ice_devils_zeroth_whiteout` | `arcaneguilds:ice_devil_slayer` | 31t (1.55s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_ice_make_arrows` | `arcaneguilds:ice_make` | 19t (0.95s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_ice_make_cold_slicer` | `arcaneguilds:ice_make` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_ice_make_crescent_blades` | `arcaneguilds:ice_make` | 19t (0.95s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_ice_make_death_scythe` | `arcaneguilds:ice_make` | 22t (1.10s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_ice_make_floor` | `arcaneguilds:ice_make` | 24t (1.20s) | **75t (3.75s)** | 25 | area floor 3 s; 3x hold (25t -> 75t) |
| `arcaneguilds:pool_b_ice_make_gungnir` | `arcaneguilds:ice_make` | 21t (1.05s) | **200t (10.00s)** | 40 | finisher floor 10 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_ice_make_heavy_knights` | `arcaneguilds:ice_make` | 19t (0.95s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_incandescent_halo` | `arcaneguilds:fire` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_iron_dragons_anvil_drop` | `arcaneguilds:iron_dragon_slayer` | 34t (1.70s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_iron_dragons_caltrop_ring` | `arcaneguilds:iron_dragon_slayer` | 27t (1.35s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_iron_dragons_chain_vise` | `arcaneguilds:iron_dragon_slayer` | 35t (1.75s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_iron_dragons_foot_blade` | `arcaneguilds:iron_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_iron_dragons_foundry_rush` | `arcaneguilds:iron_dragon_slayer` | 27t (1.35s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_iron_dragons_hammer_heel` | `arcaneguilds:iron_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_iron_dragons_rivet_volley` | `arcaneguilds:iron_dragon_slayer` | 27t (1.35s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_jutsu_shiki_binding_clause` | `arcaneguilds:script_magic` | 25t (1.25s) | **300t (15.00s)** | 100 | hold floor 6 s; 3x hold (100t -> 300t) |
| `arcaneguilds:pool_b_jutsu_shiki_closed_circle` | `arcaneguilds:script_magic` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_kitewind_blade` | `arcaneguilds:wind` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_lacrima_crescent` | `arcaneguilds:edolas_staves` | 21t (1.05s) | **90t (4.50s)** | 30 | single-target floor 1.5 s; 3x hold (30t -> 90t); hard-to-dodge + high damage |
| `arcaneguilds:pool_b_lightning_dragons_arc_step` | `arcaneguilds:lightning_dragon_slayer` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_lightning_dragons_chain_fang` | `arcaneguilds:lightning_dragon_slayer` | 29t (1.45s) | **120t (6.00s)** | 22 | hold floor 6 s; 3x hold (22t -> 66t) |
| `arcaneguilds:pool_b_lightning_dragons_circuit_break` | `arcaneguilds:lightning_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_lightning_dragons_coil_rush` | `arcaneguilds:lightning_dragon_slayer` | 27t (1.35s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_lightning_dragons_flash_gauntlet` | `arcaneguilds:lightning_dragon_slayer` | 27t (1.35s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_lightning_dragons_spark_talon` | `arcaneguilds:lightning_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_lightning_dragons_tempest_ascent` | `arcaneguilds:lightning_dragon_slayer` | 31t (1.55s) | **200t (10.00s)** | 60 | finisher floor 10 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_lightning_dragons_thunderwing` | `arcaneguilds:lightning_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_lightning_gods_black_prong` | `arcaneguilds:lightning_god_slayer` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_lightning_gods_black_sheet_lightning` | `arcaneguilds:lightning_god_slayer` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_lightning_gods_eclipse_circuit` | `arcaneguilds:lightning_god_slayer` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_lightning_gods_grounding_coil` | `arcaneguilds:lightning_god_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_lightning_gods_midnight_capacitor` | `arcaneguilds:lightning_god_slayer` | 27t (1.35s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:pool_b_lightning_gods_obsidian_bolt` | `arcaneguilds:lightning_god_slayer` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_lightning_gods_thunder_vault` | `arcaneguilds:lightning_god_slayer` | 27t (1.35s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_lightning_gods_thunderwheel` | `arcaneguilds:lightning_god_slayer` | 25t (1.25s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_lightning_magic_sky_circuit` | `arcaneguilds:lightning` | 24t (1.20s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_lion_maiden` | `arcaneguilds:celestial_spirit` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_magnetic_arc` | `arcaneguilds:lightning` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_maguilty_convergence` | `arcaneguilds:sensory_link` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_maguilty_crosslink` | `arcaneguilds:sensory_link` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_maguilty_echo_needle` | `arcaneguilds:sensory_link` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_maguilty_heartline` | `arcaneguilds:sensory_link` | 20t (1.00s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_maguilty_second_pulse` | `arcaneguilds:sensory_link` | 22t (1.10s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_maguilty_suture` | `arcaneguilds:sensory_link` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_maguilty_tangle` | `arcaneguilds:sensory_link` | 21t (1.05s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_memory_make_echo_of_the_first_blade` | `arcaneguilds:memory_make` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_memory_make_footsteps_recalled` | `arcaneguilds:memory_make` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_memory_make_lessons_in_lightning` | `arcaneguilds:memory_make` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_memory_make_mirror_of_yesterday` | `arcaneguilds:memory_make` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_memory_make_repeated_barrage` | `arcaneguilds:memory_make` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_memory_make_the_frozen_archive` | `arcaneguilds:memory_make` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_memory_make_vault_of_a_thousand_echoes` | `arcaneguilds:memory_make` | 21t (1.05s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_mirage_needle` | `arcaneguilds:edolas_staves` | 19t (0.95s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_nightwing_shear` | `arcaneguilds:demon` | 21t (1.05s) | **90t (4.50s)** | 30 | single-target floor 1.5 s; 3x hold (30t -> 90t); hard-to-dodge + high damage |
| `arcaneguilds:pool_b_orbit_kata` | `arcaneguilds:gravity_sword` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_pincer_shot` | `arcaneguilds:guns_magic` | 25t (1.25s) | **120t (6.00s)** | 9 | hold floor 6 s; 3x hold (9t -> 27t) |
| `arcaneguilds:pool_b_pivot_formation` | `arcaneguilds:seith_magic` | 23t (1.15s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_poison_dragons_corrosive_bite` | `arcaneguilds:poison_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_poison_dragons_fang_scatter` | `arcaneguilds:poison_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_poison_dragons_numbing_scratch` | `arcaneguilds:poison_dragon_slayer` | 27t (1.35s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_poison_dragons_venom_barb` | `arcaneguilds:poison_dragon_slayer` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_poison_dragons_venom_eclipse` | `arcaneguilds:poison_dragon_slayer` | 34t (1.70s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_poison_dragons_viper_wheel` | `arcaneguilds:poison_dragon_slayer` | 32t (1.60s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_requip_bladed_pinwheel` | `arcaneguilds:sword_magic` | 21t (1.05s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_requip_buckler_check` | `arcaneguilds:sword_magic` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_requip_falling_arsenal` | `arcaneguilds:sword_magic` | 27t (1.35s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_requip_greatsword_descent` | `arcaneguilds:sword_magic` | 19t (0.95s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_requip_halberd_hook` | `arcaneguilds:sword_magic` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_requip_sabre_feint` | `arcaneguilds:sword_magic` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_riptide_spiral` | `arcaneguilds:water` | 21t (1.05s) | **75t (3.75s)** | 25 | area floor 3 s; 3x hold (25t -> 75t) |
| `arcaneguilds:pool_b_rising_jetstream` | `arcaneguilds:wind` | 23t (1.15s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_scatter_chamber` | `arcaneguilds:guns_magic` | 19t (0.95s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_shadow_dragons_double_silhouette` | `arcaneguilds:shadow_dragon_slayer` | 27t (1.35s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_shadow_dragons_ink_snare` | `arcaneguilds:shadow_dragon_slayer` | 28t (1.40s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:pool_b_shadow_dragons_nightfold` | `arcaneguilds:shadow_dragon_slayer` | 32t (1.60s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_shadow_dragons_sable_hook` | `arcaneguilds:shadow_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_shadow_dragons_starless_maw` | `arcaneguilds:shadow_dragon_slayer` | 34t (1.70s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_shale_screen` | `arcaneguilds:earth` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_sink_kata` | `arcaneguilds:gravity_sword` | 21t (1.05s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_six_layered_magic_circle_crown_array` | `arcaneguilds:edolas_staves` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_sky_dragons_crosswind_step` | `arcaneguilds:sky_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_sky_dragons_healing_skyway` | `arcaneguilds:sky_dragon_slayer` | 17t (0.85s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_sky_dragons_slipstream_relay` | `arcaneguilds:sky_dragon_slayer` | 27t (1.35s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_sky_dragons_spiral_talon` | `arcaneguilds:sky_dragon_slayer` | 31t (1.55s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_sky_gods_ashen_wing` | `arcaneguilds:sky_god_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_sky_gods_black_draft` | `arcaneguilds:sky_god_slayer` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_sky_gods_black_rainsquall` | `arcaneguilds:sky_god_slayer` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_sky_gods_downburst_palm` | `arcaneguilds:sky_god_slayer` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_sky_gods_hollow_typhoon` | `arcaneguilds:sky_god_slayer` | 31t (1.55s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_sky_gods_night_current` | `arcaneguilds:sky_god_slayer` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_sky_gods_sable_updraft` | `arcaneguilds:sky_god_slayer` | 23t (1.15s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_sky_gods_sealed_vent` | `arcaneguilds:sky_god_slayer` | 32t (1.60s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_solid_script_anchor` | `arcaneguilds:solid_script` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_solid_script_break` | `arcaneguilds:solid_script` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_solid_script_carriage` | `arcaneguilds:solid_script` | 21t (1.05s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_solid_script_echo` | `arcaneguilds:solid_script` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_solid_script_prism` | `arcaneguilds:solid_script` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_solid_script_shutter` | `arcaneguilds:solid_script` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_solid_script_step` | `arcaneguilds:solid_script` | 22t (1.10s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_spica_hole` | `arcaneguilds:celestial_spirit` | 21t (1.05s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_spiral_kata` | `arcaneguilds:gravity_sword` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_spirit_crossbeam` | `arcaneguilds:seith_magic` | 13t (0.65s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_squall_fold` | `arcaneguilds:wind` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_staff_counterspin` | `arcaneguilds:edolas_staves` | 21t (1.05s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_staffstorm` | `arcaneguilds:edolas_staves` | 18t (0.90s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_star_formation` | `arcaneguilds:seith_magic` | 19t (0.95s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_static_needle` | `arcaneguilds:lightning` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_stone_rib` | `arcaneguilds:earth` | 19t (0.95s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_thunderhead_mantle` | `arcaneguilds:lightning` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_tidewall_break` | `arcaneguilds:water` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_totem_pincer` | `arcaneguilds:seith_magic` | 21t (1.05s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_totem_pinwheel` | `arcaneguilds:seith_magic` | 21t (1.05s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:pool_b_two_layered_magic_circle_prism_screen` | `arcaneguilds:edolas_staves` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_undertow_lash` | `arcaneguilds:water` | 18t (0.90s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_violet_wake` | `arcaneguilds:fire` | 18t (0.90s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_water_mantle` | `arcaneguilds:water` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_white_dragons_daybreak_pillar` | `arcaneguilds:white_dragon_slayer` | 23t (1.15s) | **200t (10.00s)** | 0 | finisher floor 10 s |
| `arcaneguilds:pool_b_white_dragons_gleam_step` | `arcaneguilds:white_dragon_slayer` | 27t (1.35s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_white_dragons_halo_scatter` | `arcaneguilds:white_dragon_slayer` | 31t (1.55s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:pool_b_white_dragons_radiant_claw` | `arcaneguilds:white_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_white_dragons_stigma_burst` | `arcaneguilds:white_dragon_slayer` | 35t (1.75s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:pool_b_white_dragons_sunlit_brand` | `arcaneguilds:white_dragon_slayer` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pool_b_wickline` | `arcaneguilds:fire` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:pool_b_wind_funnel` | `arcaneguilds:wind` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:puppet_chain` | `arcaneguilds:seith_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:purgatory_hell_spike` | `arcaneguilds:sword_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:purgatory_mace_quake` | `arcaneguilds:sword_magic` | 30t (1.50s) | **120t (6.00s)** | 12 | hold floor 6 s; 3x hold (12t -> 36t) |
| `arcaneguilds:purgatory_thorn_ring` | `arcaneguilds:sword_magic` | 25t (1.25s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:purple_fog` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:purple_net` | `arcaneguilds:fire` | 20t (1.00s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:purple_rain` | `arcaneguilds:fire` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:pyxis_compass` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:pyxis_needle` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:quicksand_grip` | `arcaneguilds:earth` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:rabbit_quick_slash` | `arcaneguilds:sword_magic` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:raging_bolt` | `arcaneguilds:lightning_dragon_slayer` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:rainbow_fire_stink_flame` | `arcaneguilds:fire` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:random_throwing` | `arcaneguilds:card_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:rapid_fire` | `arcaneguilds:guns_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:razor_gust` | `arcaneguilds:wind` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:regulus_impact` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:requip_axe_cleave` | `arcaneguilds:sword_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:requip_blade_wheel` | `arcaneguilds:sword_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:requip_hammer_fall` | `arcaneguilds:sword_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t) |
| `arcaneguilds:requip_spear_rain` | `arcaneguilds:sword_magic` | 22t (1.10s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:requip_sword_storm` | `arcaneguilds:sword_magic` | 24t (1.20s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:requip_twin_blades` | `arcaneguilds:sword_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:requip_whip_lash` | `arcaneguilds:sword_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:revolvers_quick_draw` | `arcaneguilds:guns_magic` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:revolvers_ricochet` | `arcaneguilds:guns_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:rhino_full_horn_toss` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:rhino_full_juggernaut` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:rhino_full_quake_stomp` | `arcaneguilds:beast` | 30t (1.50s) | **120t (6.00s)** | 8 | hold floor 6 s |
| `arcaneguilds:ricochet` | `arcaneguilds:guns_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:rifle_pierce_shot` | `arcaneguilds:guns_magic` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:rise_kata` | `arcaneguilds:gravity_sword` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:roaring_thunder` | `arcaneguilds:lightning_dragon_slayer` | 31t (1.55s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:robe_of_yuen_silk_snare` | `arcaneguilds:sword_magic` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:rock_avalanche` | `arcaneguilds:earth` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:rock_mountain` | `arcaneguilds:earth` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:royal_fiore_crown_volley` | `arcaneguilds:guns_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:royal_fiore_last_bullet` | `arcaneguilds:guns_magic` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:royal_fiore_regal_pierce` | `arcaneguilds:guns_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:royal_judgement` | `arcaneguilds:guns_magic` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:rumbling_mt_fuji` | `arcaneguilds:earth` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:rune_trap` | `arcaneguilds:script_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:sagitta_star_arrow` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:sagittarius_arrow_barrage` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sagittarius_bullseye` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:sand_beast_dune_crush` | `arcaneguilds:beast` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sand_beast_full_heavy_slam` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:sand_beast_full_quicksand` | `arcaneguilds:beast` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:sand_beast_full_sand_pillar` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:sand_beast_grit_storm` | `arcaneguilds:beast` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:satan_grip` | `arcaneguilds:demon` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:scorpio_sand_buster` | `arcaneguilds:celestial_spirit` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:scorpio_tail_sting` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:sea_empress_tidal_slash` | `arcaneguilds:sword_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:searing_brand` | `arcaneguilds:fire` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:seduction_sonic_slash` | `arcaneguilds:sword_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sensory_link` | `arcaneguilds:sensory_link` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:seven_layered_seal` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t) |
| `arcaneguilds:shade_full_black_mist` | `arcaneguilds:demon` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:shade_full_dusk_step` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:shade_full_night_hands` | `arcaneguilds:demon` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:shade_full_umbral_wave` | `arcaneguilds:demon` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:shadow_claw` | `arcaneguilds:demon` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 1.5 s; 3x hold (30t -> 90t); hard-to-dodge + high damage |
| `arcaneguilds:shadow_dragons_dark_claw` | `arcaneguilds:shadow_dragon_slayer` | 28t (1.40s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:shadow_dragons_eclipse` | `arcaneguilds:shadow_dragon_slayer` | 31t (1.55s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:shadow_dragons_grasp` | `arcaneguilds:shadow_dragon_slayer` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:shadow_dragons_hollow_roar` | `arcaneguilds:shadow_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:shadow_dragons_night_rain` | `arcaneguilds:shadow_dragon_slayer` | 32t (1.60s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:shadow_dragons_roar` | `arcaneguilds:shadow_dragon_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:shadow_dragons_slash` | `arcaneguilds:shadow_dragon_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:shadow_dragons_umbra_dive` | `arcaneguilds:shadow_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:shared_wound` | `arcaneguilds:sensory_link` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:shatter_line` | `arcaneguilds:crash` | 28t (1.40s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:shattering_light_sky_drill` | `arcaneguilds:sky_dragon_slayer` | 31t (1.55s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sierra` | `arcaneguilds:water` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:sitri_demon_flare` | `arcaneguilds:demon` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sitri_full_crimson_wings` | `arcaneguilds:demon` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sitri_full_demon_lord_s_roar` | `arcaneguilds:demon` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:sitri_full_hellfire_rush` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:sitri_full_inferno_pillar` | `arcaneguilds:demon` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sky_dragons_claw` | `arcaneguilds:sky_dragon_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:sky_dragons_crushing_fang` | `arcaneguilds:sky_dragon_slayer` | 31t (1.55s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sky_dragons_roar` | `arcaneguilds:sky_dragon_slayer` | 28t (1.40s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:sky_dragons_wave_wind` | `arcaneguilds:sky_dragon_slayer` | 27t (1.35s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sky_dragons_wing_attack` | `arcaneguilds:sky_dragon_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sky_gods_bellow` | `arcaneguilds:sky_god_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sky_gods_black_gale` | `arcaneguilds:sky_god_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:sky_gods_dark_breeze` | `arcaneguilds:sky_god_slayer` | 26t (1.30s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sky_gods_feather` | `arcaneguilds:sky_god_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:sky_gods_spiral` | `arcaneguilds:sky_god_slayer` | 28t (1.40s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:sky_gods_storm_crown` | `arcaneguilds:sky_god_slayer` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sky_gods_wind_lance` | `arcaneguilds:sky_god_slayer` | 22t (1.10s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:sky_pillar` | `arcaneguilds:edolas_staves` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:skyscraper` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sleep_card` | `arcaneguilds:card_magic` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 1.5 s; 3x hold (100t -> 300t) |
| `arcaneguilds:sleep_magic` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 1.5 s; 3x hold (100t -> 300t) |
| `arcaneguilds:smoke_round` | `arcaneguilds:guns_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:snake_coil` | `arcaneguilds:animal_soul` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:snake_fang_dart` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:snake_full_constrict` | `arcaneguilds:animal_soul` | 25t (1.25s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:snake_full_venom_spit` | `arcaneguilds:animal_soul` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:sniper_shot` | `arcaneguilds:guns_magic` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:solid_script_bullet` | `arcaneguilds:solid_script` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:solid_script_drill` | `arcaneguilds:solid_script` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:solid_script_fire` | `arcaneguilds:solid_script` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:solid_script_hole` | `arcaneguilds:solid_script` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 1.5 s; 3x hold (100t -> 300t) |
| `arcaneguilds:solid_script_iron` | `arcaneguilds:solid_script` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:solid_script_oil` | `arcaneguilds:solid_script` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:solid_script_shine` | `arcaneguilds:solid_script` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:solid_script_silent` | `arcaneguilds:solid_script` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:solid_script_storm` | `arcaneguilds:solid_script` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:solid_script_thunder` | `arcaneguilds:solid_script` | 20t (1.00s) | **120t (6.00s)** | 40 | single-target floor 1.5 s; 3x hold (40t -> 120t) |
| `arcaneguilds:solid_script_water` | `arcaneguilds:solid_script` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:soul_extinctor` | `arcaneguilds:demon` | 20t (1.00s) | **60t (3.00s)** | 20 | single-target floor 1.5 s; 3x hold (20t -> 60t) |
| `arcaneguilds:soul_lantern` | `arcaneguilds:seith_magic` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 1.5 s; 3x hold (30t -> 90t); hard-to-dodge + high damage |
| `arcaneguilds:spark_lance` | `arcaneguilds:lightning` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:spark_revolver_spark_shot` | `arcaneguilds:guns_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:spark_revolver_static_burst` | `arcaneguilds:guns_magic` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:spark_shot` | `arcaneguilds:guns_magic` | 20t (1.00s) | **120t (6.00s)** | 5 | hold floor 6 s |
| `arcaneguilds:spirit_lance` | `arcaneguilds:seith_magic` | 20t (1.00s) | **120t (6.00s)** | 40 | hold floor 6 s; 3x hold (40t -> 120t) |
| `arcaneguilds:sprite_full_gloom_lock` | `arcaneguilds:demon` | 32t (1.60s) | **120t (6.00s)** | 16 | hold floor 6 s; 3x hold (16t -> 48t); hard-to-dodge + high damage |
| `arcaneguilds:sprite_full_night_swirl` | `arcaneguilds:demon` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sprite_full_thorn_volley` | `arcaneguilds:demon` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:sprite_needle` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:squirrel_full_acorn_storm` | `arcaneguilds:animal_soul` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:squirrel_full_tree_hop` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:staff_sweep` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:staff_volley` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:star_shot` | `arcaneguilds:celestial_spirit` | 24t (1.20s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:starfall_rifle_meteor_volley` | `arcaneguilds:guns_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:starfall_rifle_starfall_shot` | `arcaneguilds:guns_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:static_net` | `arcaneguilds:lightning` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:storm_bringer` | `arcaneguilds:wind` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:storm_cell` | `arcaneguilds:lightning` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:storm_musket_static_snare` | `arcaneguilds:guns_magic` | 20t (1.00s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:storm_musket_thunder_slug` | `arcaneguilds:guns_magic` | 30t (1.50s) | **120t (6.00s)** | 8 | hold floor 6 s; hard-to-dodge + high damage |
| `arcaneguilds:storm_shred` | `arcaneguilds:wind` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:strength_kata` | `arcaneguilds:gravity_sword` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:summoned_lightning` | `arcaneguilds:card_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:suns_strength` | `arcaneguilds:card_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:supreme_king_rock_crush` | `arcaneguilds:earth` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:talus` | `arcaneguilds:earth` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:target_lock` | `arcaneguilds:guns_magic` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:taurus_axe_smash` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **120t (6.00s)** | 12 | hold floor 6 s; 3x hold (12t -> 36t) |
| `arcaneguilds:taurus_rampage` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:tempered_pike_long_thrust` | `arcaneguilds:sword_magic` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:the_prayers_fountain` | `arcaneguilds:card_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:thousand_arms_scattering_of_spirits` | `arcaneguilds:sword_magic` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:three_layered_magic_circle_mist_lance` | `arcaneguilds:edolas_staves` | 20t (1.00s) | **90t (4.50s)** | 30 | single-target floor 1.5 s; 3x hold (30t -> 90t); hard-to-dodge + high damage |
| `arcaneguilds:three_spread_sensory_link` | `arcaneguilds:sensory_link` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:thunder_crack` | `arcaneguilds:lightning` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:thunder_palace` | `arcaneguilds:lightning` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:thunder_snare` | `arcaneguilds:lightning` | 20t (1.00s) | **300t (15.00s)** | 100 | single-target floor 1.5 s; 3x hold (100t -> 300t) |
| `arcaneguilds:thunderbolts_fate` | `arcaneguilds:card_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:thunderclap_chain_bolt_round` | `arcaneguilds:guns_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:thunderclap_static_field` | `arcaneguilds:guns_magic` | 30t (1.50s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:thunderclap_thunderclap` | `arcaneguilds:guns_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:tidal_sweep` | `arcaneguilds:water` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:tornado_shot` | `arcaneguilds:guns_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:trinity_sword` | `arcaneguilds:sword_magic` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:tucana_beak_strike` | `arcaneguilds:celestial_spirit` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:turtle_full_shell_bash` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:turtle_full_slow_wave` | `arcaneguilds:animal_soul` | 30t (1.50s) | **180t (9.00s)** | 60 | area floor 3 s; 3x hold (60t -> 180t) |
| `arcaneguilds:turtle_shell_spin` | `arcaneguilds:animal_soul` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:twin_hunter_crossfire` | `arcaneguilds:guns_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:twin_vipers_venom_spray` | `arcaneguilds:guns_magic` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:twin_vipers_viper_fang` | `arcaneguilds:guns_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:undrawn_slice_kata` | `arcaneguilds:gravity_sword` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:urano_metria` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:ursa_minor_north_star` | `arcaneguilds:celestial_spirit` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:vacuum_burst` | `arcaneguilds:wind` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:victory_formation` | `arcaneguilds:seith_magic` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:virgo_chain_bind` | `arcaneguilds:celestial_spirit` | 30t (1.50s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:virgo_dig` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:vulcan_boulder_toss` | `arcaneguilds:beast` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:vulcan_full_ape_leap` | `arcaneguilds:beast` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:vulcan_full_avalanche_slam` | `arcaneguilds:beast` | 25t (1.25s) | **120t (6.00s)** | 10 | hold floor 6 s; 3x hold (10t -> 30t) |
| `arcaneguilds:vulcan_full_thunder_clap` | `arcaneguilds:beast` | 25t (1.25s) | **120t (6.00s)** | 40 | area floor 3 s; 3x hold (40t -> 120t) |
| `arcaneguilds:water_bubbles` | `arcaneguilds:water` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:water_cane` | `arcaneguilds:water` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:water_claw` | `arcaneguilds:water` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:water_cyclone` | `arcaneguilds:water` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:water_dome` | `arcaneguilds:water` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:water_jigsaw` | `arcaneguilds:water` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:water_lock` | `arcaneguilds:water` | 20t (1.00s) | **180t (9.00s)** | 60 | hold floor 6 s; 3x hold (60t -> 180t) |
| `arcaneguilds:water_nebula` | `arcaneguilds:water` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:water_ray` | `arcaneguilds:water` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:water_slicer` | `arcaneguilds:water` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:waxwing_flash` | `arcaneguilds:shadow_dragon_slayer` | 26t (1.30s) | **120t (6.00s)** | 30 | hold floor 6 s; 3x hold (30t -> 90t) |
| `arcaneguilds:weightless_step` | `arcaneguilds:gravity_sword` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:weretiger_full_fang_storm` | `arcaneguilds:beast` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:weretiger_full_king_of_beasts` | `arcaneguilds:beast` | 25t (1.25s) | **120t (6.00s)** | 10 | hold floor 6 s; 3x hold (10t -> 30t) |
| `arcaneguilds:weretiger_tiger_roar` | `arcaneguilds:beast` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:white_dragons_brilliance` | `arcaneguilds:white_dragon_slayer` | 27t (1.35s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:white_dragons_claw` | `arcaneguilds:white_dragon_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:white_dragons_dawn_dive` | `arcaneguilds:white_dragon_slayer` | 24t (1.20s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:white_dragons_halo` | `arcaneguilds:white_dragon_slayer` | 28t (1.40s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
| `arcaneguilds:white_dragons_holy_breath` | `arcaneguilds:white_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:white_dragons_holy_lance` | `arcaneguilds:white_dragon_slayer` | 29t (1.45s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:white_dragons_iron_fist` | `arcaneguilds:white_dragon_slayer` | 26t (1.30s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:white_dragons_light_rain` | `arcaneguilds:white_dragon_slayer` | 34t (1.70s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:white_dragons_roar` | `arcaneguilds:white_dragon_slayer` | 34t (1.70s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:white_shadow_dragons_dusk_fang` | `arcaneguilds:shadow_dragon_slayer` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:white_shadow_dragons_eclipse_burst` | `arcaneguilds:shadow_dragon_slayer` | 27t (1.35s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:white_shadow_dragons_rough_silk` | `arcaneguilds:shadow_dragon_slayer` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:white_shadow_dragons_twilight_wing` | `arcaneguilds:shadow_dragon_slayer` | 24t (1.20s) | **70t (3.50s)** | 0 | area floor 3 s; hard-to-dodge + high damage |
| `arcaneguilds:wind_barrier` | `arcaneguilds:wind` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:wind_edge` | `arcaneguilds:card_magic` | 20t (1.00s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:wind_shot` | `arcaneguilds:guns_magic` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:wisp_full_dusk_flare` | `arcaneguilds:demon` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:wisp_full_ghost_bolt` | `arcaneguilds:demon` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:wisp_full_lantern_ring` | `arcaneguilds:demon` | 30t (1.50s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:wisp_pale_flame` | `arcaneguilds:demon` | 20t (1.00s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:wolf_full_hunt_dash` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:wolf_full_lone_fang` | `arcaneguilds:beast` | 30t (1.50s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:wolf_full_moon_howl` | `arcaneguilds:beast` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:wolf_full_rend` | `arcaneguilds:beast` | 25t (1.25s) | **30t (1.50s)** | 0 | single-target floor 1.5 s |
| `arcaneguilds:wool_bomb` | `arcaneguilds:celestial_spirit` | 20t (1.00s) | **240t (12.00s)** | 80 | area floor 3 s; 3x hold (80t -> 240t) |
| `arcaneguilds:wyvern_full_poison_breath` | `arcaneguilds:beast` | 25t (1.25s) | **40t (2.00s)** | 0 | single-target floor 1.5 s; hard-to-dodge + high damage |
| `arcaneguilds:wyvern_full_sky_dive` | `arcaneguilds:beast` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:wyvern_full_wing_storm` | `arcaneguilds:beast` | 20t (1.00s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:wyvern_gust_wings` | `arcaneguilds:beast` | 25t (1.25s) | **60t (3.00s)** | 0 | area floor 3 s |
| `arcaneguilds:yellow_fire` | `arcaneguilds:fire` | 20t (1.00s) | **180t (9.00s)** | 60 | single-target floor 1.5 s; 3x hold (60t -> 180t) |
| `arcaneguilds:yuri_lightning_magic` | `arcaneguilds:lightning` | 20t (1.00s) | **30t (1.50s)** | 10 | single-target floor 1.5 s; 3x hold (10t -> 30t) |
