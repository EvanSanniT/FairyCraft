# Creative spell audit

The gameplay pass prioritizes 20 pool spells where donor mechanics obscured the named action or repeated a schoolmate's job. The jobs below describe how a player can use the spell. The preset comparison resolves generated aliases to their base looks, so a tint change still exposes a donor silhouette.

See [the spell CSV](spells.csv) for each pair of similar moves, power bands and reach limits. The school contact sheets use release and impact frames for each spell.

## Gameplay changes in Part 3

| Move | Role | New action |
| --- | --- | --- |
| Brackish Coil | control | bind at 16 blocks, radius 0, up to 1 targets. `duration_ticks=30`, `interval_ticks=30`, `width=0.65` |
| Driftwater Lance | poke | projectile at 22 blocks, radius 0, up to 1 targets. `speed=2.7`, `width=0.32`, `knockback=0.35` |
| Riptide Spiral | burst | burst at 0 blocks, radius 3.4, up to 5 targets. `centered_on_caster=True`, `knockback=0.6`, `effects=slowness:25:0` |
| Floodgate Spiral | finisher | lane at 18 blocks, radius 1.3, up to 6 targets. `width=1.3`, `knockback=0.7` |
| Animal Soul: Quill Flick | poke | projectile at 16 blocks, radius 0, up to 1 targets. `speed=2.6`, `width=0.3`, `count=3`, `spread_rad=0.13` |
| Animal Soul: Shell Curl | defence | aura at 0 blocks, radius 0, up to 1 targets. `duration_ticks=55`, `melee_cut=0.7` |
| Abyssal Counter | defence | shield at 0 blocks, radius 0, up to 1 targets. `hits=2`, `reflect=True` |
| Hellbrand Tether | control | bind at 17 blocks, radius 0, up to 1 targets. `duration_ticks=36`, `interval_ticks=12`, `width=0.6`, `burn_ticks=24` |
| Black Crucible | finisher | delayed_burst at 14 blocks, radius 3.5, up to 6 targets. `delay_ticks=14`, `area_radius=3.5`, `stun_ticks=8` |
| Arc of Embodiment: Glass Hound | poke | projectile at 18 blocks, radius 0, up to 1 targets. `speed=1.6`, `width=0.55`, `homing=True` |
| Arc of Embodiment: Phantom Keep | defence | wall at 0 blocks, radius 0, up to 1 targets. `kind=rock_wall` |
| Arc of Time: Stolen Tempo | control | bind at 18 blocks, radius 0, up to 1 targets. `duration_ticks=45`, `interval_ticks=45`, `pin=False`, `slow_fraction=0.65` |
| Arc of Time: Aftershock Loop | area | lane at 16 blocks, radius 0.9, up to 4 targets. `follow_up_delay=14`, `follow_up_damage=5`, `width=0.9` |
| Spirit Crossbeam | area | lane at 22 blocks, radius 0.5, up to 5 targets. `width=0.5`, `pierce=True` |
| Basalt Enclosure | finisher | wall at 0 blocks, radius 0, up to 1 targets. `kind=pillar_ring`, `pillar_count=6` |
| High Speed: Cross Dash | movement | dash at 13 blocks, radius 0.7, up to 3 targets. `pierce=True`, `width=0.7`, `rush_speed=1.7`, `knockback=0.5` |
| High Speed: Figure Eight | movement | dash at 11 blocks, radius 0, up to 1 targets. `width=0.55`, `rush_speed=1.9`, `momentum_ticks=8`, `knockback=0.65`, `stop_offset=1.2` |
| Direct Line: Ambush | movement | blink at 17 blocks, radius 0, up to 1 targets. `kind=behind`, `behind_offset=1.4`, `stun_ticks=6` |
| Giant: Ground Pound | burst | burst at 0 blocks, radius 3.1, up to 5 targets. `centered_on_caster=True`, `knockback=0.7`, `slow_ticks=20` |
| Giant: Double Stomp | area | rain at 10 blocks, radius 3.4, up to 5 targets. `waves=2`, `wave_interval_ticks=8`, `knockback=0.3`, `fx_height=1.0`, `reset_immunity=True` |

## Review queue by school

A borrowed look can remain after a gameplay fix. Each proposal keeps the existing title and uses the school's own materials and silhouette. Shared generic primitives can be judged in the contact sheets where the preset has no single original owner.

### `animal_soul`

143 spells. poke 15, burst 12, area 10, control 3, defence 29, movement 27, setup 44, finisher 1, support 2.

| Move | Finding | Proposal |
| --- | --- | --- |
| Animal Soul: Bird · `animal_soul_bird` | Borrowed `falcon_heavenward`, Similar to `animal_soul_cat_claw` | Give this version a short lateral escape. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Bird Dive · `animal_soul_bird_dive` | Borrowed `lightning_body` | Keep its dash timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Burrow · `animal_soul_burrow` | Borrowed `giant_fist` | Keep its strike timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Cat Claw · `animal_soul_cat_claw` | Borrowed `falcon_heavenward`, Similar to `animal_soul_bird` | Give this version a forward step with a soft landing push. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Feather Shot · `animal_soul_feather_shot` | Borrowed `moon_flash` | Keep its projectile timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Fur Guard · `animal_soul_fur_guard` | Borrowed `meteor`, Similar to `pool_b_animal_soul_feather_screen` | Give this version a frontal ward with two hits. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Penguin Slide · `animal_soul_penguin_slide` | Borrowed `water_cane`, Similar to `pool_b_animal_soul_webbed_sprint` | Give this version one narrow lane that pierces. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Rabbit Kick · `animal_soul_rabbit_kick` | Borrowed `snow_dragon` | Keep its lane timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Bat · `bat_full` | Similar to `crab_full` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Bat: Blood Bite · `bat_full_blood_bite` | Borrowed `regulus_impact`, Similar to `turtle_full_shell_bash` | Give this version a caster-centred recovery pulse. Use the named animal's claws, feathers, shell or paws. |
| Bat: Night Wings · `bat_full_night_wings` | Borrowed `storm_mail`, Similar to `deer_swift_bound` | Give this version a timed melee counter with a visible expiry. Use the named animal's claws, feathers, shell or paws. |
| Bat: Sonic Wave · `bat_full_sonic_wave` | Borrowed `photon_slicer` | Keep its lane timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Bat: Night Flap · `bat_night_flap` | Borrowed `storm_mail`, Similar to `dolphin_full_wave_ride` | Give this version a timed melee counter with a visible expiry. Use the named animal's claws, feathers, shell or paws. |
| Bat: Echo Screech · `bat_partial` | Similar to `fox_partial` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Crab · `crab_full` | Similar to `bat_full` | Give this version a visible mark for the next close strike. Use the named animal's claws, feathers, shell or paws. |
| Crab: Bubble Spray · `crab_full_bubble_spray` | Borrowed `heavens_wheel_sword_storm`, Similar to `duck_full_feather_toss` | Give this version a close-range two-step strike. Use the named animal's claws, feathers, shell or paws. |
| Crab: Shell Ward · `crab_full_shell_ward` | Borrowed `dark_ecriture_reflection`, Similar to `deer_full_calm_coat` | Give this version a frontal ward with two hits. Use the named animal's claws, feathers, shell or paws. |
| Crab: Side Step · `crab_full_side_step` | Borrowed `storm_mail`, Similar to `deer_swift_bound` | Give this version a short aura that cuts projectile damage. Use the named animal's claws, feathers, shell or paws. |
| Crab: Snap Rush · `crab_full_snap_rush` | Borrowed `regulus_impact`, Similar to `deer_antler_rush` | Give this version a retreat with a visible endpoint. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Crab (Partial) · `crab_partial` | Similar to `duck_partial` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Crab: Pinch · `crab_pinch` | Borrowed `card_lovers` | Keep its bind timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Deer: Antler Rush · `deer_antler_rush` | Borrowed `regulus_impact`, Similar to `crab_full_snap_rush` | Give this version a retreat with a visible endpoint. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Deer · `deer_full` | Similar to `bat_full` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Deer: Calm Coat · `deer_full_calm_coat` | Borrowed `dark_ecriture_reflection`, Similar to `crab_full_shell_ward` | Give this version a short aura that cuts projectile damage. Use the named animal's claws, feathers, shell or paws. |
| Deer: Forest Leap · `deer_full_forest_leap` | Borrowed `wool_bomb`, Similar to `frog_full_big_leap` | Give this version a brief support zone with a clear boundary. Use the named animal's claws, feathers, shell or paws. |
| Deer: Hoof Kick · `deer_full_hoof_kick` | Borrowed `regulus_impact`, Similar to `hawk_swoop` | Give this version a short lateral escape. Use the named animal's claws, feathers, shell or paws. |
| Deer: Wind Trail · `deer_full_wind_trail` | Borrowed `photon_slicer` | Keep its lane timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Deer (Partial) · `deer_partial` | Similar to `hawk_partial` | Give this version a brief support zone with a clear boundary. Use the named animal's claws, feathers, shell or paws. |
| Deer: Swift Bound · `deer_swift_bound` | Borrowed `storm_mail`, Similar to `bat_full_night_wings` | Give this version a frontal ward with two hits. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Dolphin · `dolphin_full` | Similar to `bat_full` | Give this version a visible mark for the next close strike. Use the named animal's claws, feathers, shell or paws. |
| Dolphin: Bubble Ring · `dolphin_full_bubble_ring` | Borrowed `wool_bomb`, Similar to `fox_illusion` | Give this version a brief support zone with a clear boundary. Use the named animal's claws, feathers, shell or paws. |
| Dolphin: Echo Blast · `dolphin_full_echo_blast` | Borrowed `photon_slicer` | Keep its lane timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Dolphin: Tidal Leap · `dolphin_full_tidal_leap` | Borrowed `regulus_impact`, Similar to `fox_full_spirit_pounce` | Give this version a forward step with a soft landing push. Use the named animal's claws, feathers, shell or paws. |
| Dolphin: Wave Ride · `dolphin_full_wave_ride` | Borrowed `storm_mail`, Similar to `bat_night_flap` | Give this version a timed melee counter with a visible expiry. Use the named animal's claws, feathers, shell or paws. |
| Dolphin: Water Jump · `dolphin_partial` | Similar to `owl_partial` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Dolphin: Sonar · `dolphin_sonar` | Borrowed `lion_brilliance`, Similar to `griffin_full_sun_screech` | Give this version a delayed tight burst with a ground tell. Use the named animal's claws, feathers, shell or paws. |
| Dolphin: Tail Splash · `dolphin_tail_splash` | Borrowed `lion_brilliance`, Similar to `otter_full_whirlpool` | Give this version an immediate wide sweep with reduced single-target damage. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Duck · `duck_full` | Similar to `bat_full` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Duck: Down Coat · `duck_full_down_coat` | Borrowed `storm_mail`, Similar to `dolphin_full_wave_ride` | Give this version a short aura that cuts projectile damage. Use the named animal's claws, feathers, shell or paws. |
| Duck: Feather Toss · `duck_full_feather_toss` | Borrowed `heavens_wheel_sword_storm`, Similar to `crab_full_bubble_spray` | Give this version a close-range two-step strike. Use the named animal's claws, feathers, shell or paws. |
| Duck: Pond Dive · `duck_full_pond_dive` | Borrowed `regulus_impact`, Similar to `crab_full_snap_rush` | Give this version a short lateral escape. Use the named animal's claws, feathers, shell or paws. |
| Duck: Quack Wave · `duck_full_quack_wave` | Borrowed `darkness_wave` | Keep its lane timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Duck (Partial) · `duck_partial` | Similar to `crab_partial` | Give this version a brief support zone with a clear boundary. Use the named animal's claws, feathers, shell or paws. |
| Duck: Wing Flap · `duck_wing_flap` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Fish · `fish_full` | Similar to `bat_full` | Give this version a visible mark for the next close strike. Use the named animal's claws, feathers, shell or paws. |
| Fish: Bubble Pop · `fish_full_bubble_pop` | Borrowed `lion_brilliance`, Similar to `pig_full_squeal` | Give this version an immediate wide sweep with reduced single-target damage. Use the named animal's claws, feathers, shell or paws. |
| Fish: Fin Slice · `fish_full_fin_slice` | Borrowed `photon_slicer` | Keep its lane timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Fish: Stream Dash · `fish_full_stream_dash` | Borrowed `regulus_impact`, Similar to `crab_full_snap_rush` | Give this version a forward step with a soft landing push. Use the named animal's claws, feathers, shell or paws. |
| Fish: Water Coat · `fish_full_water_coat` | Borrowed `storm_mail`, Similar to `bat_full_night_wings` | Give this version a timed melee counter with a visible expiry. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Fish (Partial) · `fish_partial` | Similar to `crab_partial` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Fish: Splash Dart · `fish_splash_dart` | Borrowed `regulus_impact`, Similar to `crab_full_snap_rush` | Give this version a forward step with a soft landing push. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Fox · `fox_full` | Similar to `bat_full` | Give this version a brief support zone with a clear boundary. Use the named animal's claws, feathers, shell or paws. |
| Fox: Mirage · `fox_full_mirage` | Borrowed `storm_mail`, Similar to `bat_full_night_wings` | Give this version a frontal ward with two hits. Use the named animal's claws, feathers, shell or paws. |
| Fox: Nine Flames · `fox_full_nine_flames` | Borrowed `card_storm` | Keep its projectile timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Fox: Phantom Fox · `fox_full_phantom_fox` | Borrowed `target_lock` | Keep its projectile timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Fox: Spirit Pounce · `fox_full_spirit_pounce` | Borrowed `regulus_impact`, Similar to `dolphin_full_tidal_leap` | Give this version a short lateral escape. Use the named animal's claws, feathers, shell or paws. |
| Fox: Illusion · `fox_illusion` | Borrowed `wool_bomb`, Similar to `dolphin_full_bubble_ring` | Give this version a visible mark for the next close strike. Use the named animal's claws, feathers, shell or paws. |
| Fox Impact · `fox_impact` | Borrowed `storm_bringer`, Similar to `pool_b_animal_soul_spring_heel` | Give this version a close-range two-step strike. Use the named animal's claws, feathers, shell or paws. |
| Fox: Foxfire · `fox_partial` | Similar to `bat_partial` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Fox: Trick Step · `fox_trick_step` | Borrowed `storm_mail`, Similar to `crab_full_side_step` | Give this version a short aura that cuts projectile damage. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Frog · `frog_full` | Similar to `bat_full` | Give this version a brief support zone with a clear boundary. Use the named animal's claws, feathers, shell or paws. |
| Frog: Big Leap · `frog_full_big_leap` | Borrowed `wool_bomb`, Similar to `deer_full_forest_leap` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Frog: Croak Wave · `frog_full_croak_wave` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Frog: Lily Pad · `frog_full_lily_pad` | Borrowed `dark_ecriture_reflection`, Similar to `owl_full_wise_ward` | Give this version a timed melee counter with a visible expiry. Use the named animal's claws, feathers, shell or paws. |
| Frog: Toxic Skin · `frog_full_toxic_skin` | Borrowed `storm_mail`, Similar to `bat_night_flap` | Give this version a frontal ward with two hits. Use the named animal's claws, feathers, shell or paws. |
| Frog: Leap · `frog_leap` | Borrowed `storm_mail`, Similar to `bat_night_flap` | Give this version a short aura that cuts projectile damage. Use the named animal's claws, feathers, shell or paws. |
| Frog: Tongue Pull · `frog_partial` | Similar to `bat_partial` | Give this version a brief support zone with a clear boundary. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Griffin · `griffin_full` | Similar to `dolphin_full` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Griffin: Feather Rain · `griffin_full_feather_rain` | Borrowed `maguilty_rays` | Keep its rain timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Griffin: Royal Wings · `griffin_full_royal_wings` | Borrowed `storm_mail`, Similar to `bat_night_flap` | Give this version a timed melee counter with a visible expiry. Use the named animal's claws, feathers, shell or paws. |
| Griffin: Storm Talons · `griffin_full_storm_talons` | Borrowed `regulus_impact` | Keep its dash timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Griffin: Sun Screech · `griffin_full_sun_screech` | Borrowed `lion_brilliance`, Similar to `dolphin_sonar` | Give this version a delayed tight burst with a ground tell. Use the named animal's claws, feathers, shell or paws. |
| Griffin: Sky Guard · `griffin_sky_guard` | Borrowed `storm_mail` | Keep its aura timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Griffin: Wing Gale · `griffin_wing_gale` | Borrowed `lion_brilliance`, Similar to `dolphin_sonar` | Give this version a delayed tight burst with a ground tell. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Hawk · `hawk_full` | Similar to `bat_full` | Give this version a brief support zone with a clear boundary. Use the named animal's claws, feathers, shell or paws. |
| Hawk: Dive Strike · `hawk_full_dive_strike` | Borrowed `wool_bomb`, Similar to `deer_full_forest_leap` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Hawk: Feather Rain · `hawk_full_feather_rain` | Borrowed `maguilty_rays` | Keep its rain timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Hawk: Gale Wing · `hawk_full_gale_wing` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Hawk: Tailwind · `hawk_full_tailwind` | Borrowed `storm_mail`, Similar to `bat_full_night_wings` | Give this version a frontal ward with two hits. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Hawk (Partial) · `hawk_partial` | Similar to `deer_partial` | Give this version a visible mark for the next close strike. Use the named animal's claws, feathers, shell or paws. |
| Hawk: Sharp Eye · `hawk_sharp_eye` | Borrowed `target_lock` | Keep its projectile timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Hawk: Swoop · `hawk_swoop` | Borrowed `regulus_impact`, Similar to `deer_full_hoof_kick` | Give this version a short lateral escape. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Otter · `otter_full` | Similar to `bat_full` | Give this version a visible mark for the next close strike. Use the named animal's claws, feathers, shell or paws. |
| Otter: Shell Smash · `otter_full_shell_smash` | Borrowed `wool_bomb`, Similar to `deer_full_forest_leap` | Give this version a brief support zone with a clear boundary. Use the named animal's claws, feathers, shell or paws. |
| Otter: Slick Fur · `otter_full_slick_fur` | Borrowed `storm_mail`, Similar to `bat_full_night_wings` | Give this version a frontal ward with two hits. Use the named animal's claws, feathers, shell or paws. |
| Otter: Spin Dive · `otter_full_spin_dive` | Borrowed `regulus_impact`, Similar to `deer_full_hoof_kick` | Give this version a forward step with a soft landing push. Use the named animal's claws, feathers, shell or paws. |
| Otter: Whirlpool · `otter_full_whirlpool` | Borrowed `lion_brilliance`, Similar to `dolphin_tail_splash` | Give this version an immediate wide sweep with reduced single-target damage. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Otter (Partial) · `otter_partial` | Similar to `deer_partial` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Otter: Pebble Toss · `otter_pebble_toss` | Borrowed `homing_shot`, Similar to `snake_full_venom_spit` | Give this version a slower hit that pierces a short line. Use the named animal's claws, feathers, shell or paws. |
| Otter: River Dash · `otter_river_dash` | Borrowed `regulus_impact`, Similar to `deer_full_hoof_kick` | Give this version a retreat with a visible endpoint. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Owl · `owl_full` | Similar to `bat_full` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Owl: Feather Blades · `owl_full_feather_blades` | Borrowed `card_storm` | Keep its projectile timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Owl: Moon Dive · `owl_full_moon_dive` | Borrowed `wool_bomb` | Keep its delayed burst timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Owl: Night Flight · `owl_full_night_flight` | Borrowed `storm_mail`, Similar to `crab_full_side_step` | Give this version a frontal ward with two hits. Use the named animal's claws, feathers, shell or paws. |
| Owl: Wise Ward · `owl_full_wise_ward` | Borrowed `dark_ecriture_reflection`, Similar to `crab_full_shell_ward` | Give this version a short aura that cuts projectile damage. Use the named animal's claws, feathers, shell or paws. |
| Owl: Hoot · `owl_hoot` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Owl: Night Eyes · `owl_partial` | Similar to `dolphin_partial` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Owl: Silent Swoop · `owl_silent_swoop` | Borrowed `regulus_impact`, Similar to `dolphin_full_tidal_leap` | Give this version a forward step with a soft landing push. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Pig · `pig_full` | Similar to `bat_full` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Pig: Mud Splash · `pig_full_mud_splash` | Borrowed `wool_bomb` | Keep its delayed burst timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Pig: Plump Guard · `pig_full_plump_guard` | Borrowed `storm_mail`, Similar to `crab_full_side_step` | Give this version a timed melee counter with a visible expiry. Use the named animal's claws, feathers, shell or paws. |
| Pig: Snout Bump · `pig_full_snout_bump` | Borrowed `regulus_impact`, Similar to `crab_full_snap_rush` | Give this version a short lateral escape. Use the named animal's claws, feathers, shell or paws. |
| Pig: Squeal · `pig_full_squeal` | Borrowed `lion_brilliance`, Similar to `fish_full_bubble_pop` | Give this version a delayed tight burst with a ground tell. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Pig (Partial) · `pig_partial` | Similar to `crab_partial` | Give this version a brief support zone with a clear boundary. Use the named animal's claws, feathers, shell or paws. |
| Pig: Trot Charge · `pig_trot_charge` | Borrowed `regulus_impact`, Similar to `crab_full_snap_rush` | Give this version a short lateral escape. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Burrow Feint · `pool_b_animal_soul_burrow_feint` | Borrowed `falcon_heavenward`, Similar to `animal_soul_bird` | Give this version a forward step with a soft landing push. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Feather Screen · `pool_b_animal_soul_feather_screen` | Borrowed `meteor`, Similar to `animal_soul_fur_guard` | Give this version a timed melee counter with a visible expiry. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Migratory Flight · `pool_b_animal_soul_migratory_flight` | Borrowed `lightning_body` | Keep its dash timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Prowling Leap · `pool_b_animal_soul_prowling_leap` | Borrowed `moon_flash` | Keep its dash timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Quill Flick · `pool_b_animal_soul_quill_flick` | Borrowed `giant_fist` | Keep its projectile timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Shell Curl · `pool_b_animal_soul_shell_curl` | Borrowed `snow_dragon` | Keep its aura timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Spring Heel · `pool_b_animal_soul_spring_heel` | Borrowed `storm_bringer`, Similar to `fox_impact` | Give this version a slower hit that pierces a short line. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Webbed Sprint · `pool_b_animal_soul_webbed_sprint` | Borrowed `water_cane`, Similar to `animal_soul_penguin_slide` | Give this version a compact two-wave zone. Use the named animal's claws, feathers, shell or paws. |
| Snake: Coil · `snake_coil` | Borrowed `card_lovers`, Similar to `snake_full_constrict` | Give this version a short one-target pin. Use the named animal's claws, feathers, shell or paws. |
| Snake: Fang Dart · `snake_fang_dart` | Borrowed `regulus_impact`, Similar to `crab_full_snap_rush` | Give this version a forward step with a soft landing push. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Snake · `snake_full` | Similar to `bat_full` | Give this version a brief support zone with a clear boundary. Use the named animal's claws, feathers, shell or paws. |
| Snake: Constrict · `snake_full_constrict` | Borrowed `card_lovers`, Similar to `snake_coil` | Give this version a short one-target pin. Use the named animal's claws, feathers, shell or paws. |
| Snake: Shed Skin · `snake_full_shed_skin` | Borrowed `storm_mail`, Similar to `bat_full_night_wings` | Give this version a short aura that cuts projectile damage. Use the named animal's claws, feathers, shell or paws. |
| Snake: Slither Dash · `snake_full_slither_dash` | Borrowed `regulus_impact`, Similar to `deer_full_hoof_kick` | Give this version a retreat with a visible endpoint. Use the named animal's claws, feathers, shell or paws. |
| Snake: Venom Spit · `snake_full_venom_spit` | Borrowed `homing_shot`, Similar to `otter_pebble_toss` | Give this version a narrow fast hit with one clear contact point. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Snake (Partial) · `snake_partial` | Similar to `deer_partial` | Give this version a visible mark for the next close strike. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Squirrel · `squirrel_full` | Similar to `bat_full` | Give this version a brief support zone with a clear boundary. Use the named animal's claws, feathers, shell or paws. |
| Squirrel: Acorn Storm · `squirrel_full_acorn_storm` | Borrowed `card_storm` | Keep its projectile timing and replace the donor silhouette. Use the named animal's claws, feathers, shell or paws. |
| Squirrel: Cheek Stuff · `squirrel_full_cheek_stuff` | Borrowed `storm_mail`, Similar to `bat_full_night_wings` | Give this version a caster-centred recovery pulse. Use the named animal's claws, feathers, shell or paws. |
| Squirrel: Glide · `squirrel_full_glide` | Borrowed `storm_mail`, Similar to `bat_full_night_wings` | Give this version a timed melee counter with a visible expiry. Use the named animal's claws, feathers, shell or paws. |
| Squirrel: Tree Hop · `squirrel_full_tree_hop` | Borrowed `regulus_impact`, Similar to `turtle_shell_spin` | Give this version a short lateral escape. Use the named animal's claws, feathers, shell or paws. |
| Squirrel: Nut Barrage · `squirrel_partial` | Similar to `bat_partial` | Give this version a visible mark for the next close strike. Use the named animal's claws, feathers, shell or paws. |
| Squirrel: Scurry · `squirrel_scurry` | Borrowed `storm_mail`, Similar to `bat_full_night_wings` | Give this version a timed melee counter with a visible expiry. Use the named animal's claws, feathers, shell or paws. |
| Animal Soul: Turtle · `turtle_full` | Similar to `bat_full` | Give this version a visible mark for the next close strike. Use the named animal's claws, feathers, shell or paws. |
| Turtle: Ancient Ward · `turtle_full_ancient_ward` | Borrowed `storm_mail`, Similar to `bat_night_flap` | Give this version a timed melee counter with a visible expiry. Use the named animal's claws, feathers, shell or paws. |
| Turtle: Fortress · `turtle_full_fortress` | Borrowed `dark_ecriture_reflection`, Similar to `frog_full_lily_pad` | Give this version a frontal ward with two hits. Use the named animal's claws, feathers, shell or paws. |
| Turtle: Shell Bash · `turtle_full_shell_bash` | Borrowed `regulus_impact`, Similar to `bat_full_blood_bite` | Give this version a forward step with a soft landing push. Use the named animal's claws, feathers, shell or paws. |
| Turtle: Slow Wave · `turtle_full_slow_wave` | Borrowed `lion_brilliance`, Similar to `fish_full_bubble_pop` | Give this version an immediate wide sweep with reduced single-target damage. Use the named animal's claws, feathers, shell or paws. |
| Turtle: Shell Guard · `turtle_partial` | Similar to `bat_partial` | Give this version a delayed follow-up on the aimed point. Use the named animal's claws, feathers, shell or paws. |
| Turtle: Shell Spin · `turtle_shell_spin` | Borrowed `regulus_impact`, Similar to `squirrel_full_tree_hop` | Give this version a forward step with a soft landing push. Use the named animal's claws, feathers, shell or paws. |

### `arc_of_embodiment`

34 spells. poke 19, burst 1, area 0, control 3, defence 4, movement 6, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Arc of Embodiment: Chain Beast · `arc_of_embodiment_chain_beast` | Similar to `iron_maiden` | Give this version a short one-target pin. Use faceted imagined constructs with visible seams. |
| Arc of Embodiment: Gate of Spears · `arc_of_embodiment_gate_of_spears` | Borrowed `dragon_fist`, Similar to `item_arc_of_embodiment_architects_grasp` | Give this version a slower hit that pierces a short line. Use faceted imagined constructs with visible seams. |
| Arc of Embodiment: Golem Fist · `arc_of_embodiment_golem_fist` | Borrowed `crash_fist`, Similar to `pool_b_arc_of_embodiment_bronze_chariot` | Give this version a retreat with a visible endpoint. Use faceted imagined constructs with visible seams. |
| Arc of Embodiment: Labyrinth · `arc_of_embodiment_labyrinth` | Borrowed `god_slayer_ball`, Similar to `item_arc_of_embodiment_figure_charge` | Give this version a narrow fast hit with one clear contact point. Use faceted imagined constructs with visible seams. |
| Belcusas the Golden Arm · `belcusas_the_golden_arm` | Similar to `item_arc_of_embodiment_brass_sentinels` | Give this version a slower hit that pierces a short line. Use faceted imagined constructs with visible seams. |
| Ghosts of Brittia · `ghosts_of_brittia` | Borrowed `high_speed_rush`, Similar to `pool_b_arc_of_embodiment_brass_mantis` | Give this version a short lateral escape. Use faceted imagined constructs with visible seams. |
| Golden Shield · `golden_shield` | Borrowed `iron_dragon_scales`, Similar to `item_arc_of_embodiment_ivory_guard` | Give this version a short aura that cuts projectile damage. Use faceted imagined constructs with visible seams. |
| Iron Maiden · `iron_maiden` | Similar to `arc_of_embodiment_chain_beast` | Give this version a brief interrupt with a narrow tell. Use faceted imagined constructs with visible seams. |
| Architect's Grasp · `item_arc_of_embodiment_architects_grasp` | Borrowed `dragon_fist`, Similar to `arc_of_embodiment_gate_of_spears` | Give this version a narrow fast hit with one clear contact point. Use faceted imagined constructs with visible seams. |
| Brass Sentinels · `item_arc_of_embodiment_brass_sentinels` | Similar to `belcusas_the_golden_arm` | Give this version a slower hit that pierces a short line. Use faceted imagined constructs with visible seams. |
| Cast Iron Ring · `item_arc_of_embodiment_cast_iron_ring` | Similar to `arc_of_embodiment_chain_beast` | Give this version a brief interrupt with a narrow tell. Use faceted imagined constructs with visible seams. |
| Engraved Bastion · `item_arc_of_embodiment_engraved_bastion` | Borrowed `photon_slicer`, Similar to `item_arc_of_embodiment_unwritten_colossus` | Give this version a narrow fast hit with one clear contact point. Use faceted imagined constructs with visible seams. |
| Figure Charge · `item_arc_of_embodiment_figure_charge` | Borrowed `god_slayer_ball`, Similar to `arc_of_embodiment_labyrinth` | Give this version a slower hit that pierces a short line. Use faceted imagined constructs with visible seams. |
| Golden Imprint · `item_arc_of_embodiment_golden_imprint` | Borrowed `dragon_fist`, Similar to `arc_of_embodiment_gate_of_spears` | Give this version a close-range two-step strike. Use faceted imagined constructs with visible seams. |
| Imagined Citadel · `item_arc_of_embodiment_imagined_citadel` | Borrowed `god_slayer_ball`, Similar to `arc_of_embodiment_labyrinth` | Give this version a narrow fast hit with one clear contact point. Use faceted imagined constructs with visible seams. |
| Ivory Guard · `item_arc_of_embodiment_ivory_guard` | Borrowed `iron_dragon_scales`, Similar to `golden_shield` | Give this version a short aura that cuts projectile damage. Use faceted imagined constructs with visible seams. |
| Moulded Talons · `item_arc_of_embodiment_moulded_talons` | Similar to `belcusas_the_golden_arm` | Give this version a close-range two-step strike. Use faceted imagined constructs with visible seams. |
| Seal-Bound Beast · `item_arc_of_embodiment_seal_bound_beast` | Borrowed `dragon_fist`, Similar to `arc_of_embodiment_gate_of_spears` | Give this version a narrow fast hit with one clear contact point. Use faceted imagined constructs with visible seams. |
| Sketched Fist · `item_arc_of_embodiment_sketched_fist` | Borrowed `dragon_fist` | Keep its strike timing and replace the donor silhouette. Use faceted imagined constructs with visible seams. |
| Unwritten Colossus · `item_arc_of_embodiment_unwritten_colossus` | Borrowed `photon_slicer`, Similar to `item_arc_of_embodiment_engraved_bastion` | Give this version a close-range two-step strike. Use faceted imagined constructs with visible seams. |
| Jet Black Sword · `jet_black_sword` | Borrowed `dragon_fist`, Similar to `arc_of_embodiment_gate_of_spears` | Give this version a narrow fast hit with one clear contact point. Use faceted imagined constructs with visible seams. |
| Pegasus Wings · `pegasus_wings` | Borrowed `photon_slicer`, Similar to `item_arc_of_embodiment_engraved_bastion` | Give this version a slower hit that pierces a short line. Use faceted imagined constructs with visible seams. |
| Arc of Embodiment: Brass Mantis · `pool_b_arc_of_embodiment_brass_mantis` | Borrowed `high_speed_rush`, Similar to `ghosts_of_brittia` | Give this version a forward step with a soft landing push. Use faceted imagined constructs with visible seams. |
| Arc of Embodiment: Bronze Chariot · `pool_b_arc_of_embodiment_bronze_chariot` | Borrowed `crash_fist`, Similar to `arc_of_embodiment_golem_fist` | Give this version a retreat with a visible endpoint. Use faceted imagined constructs with visible seams. |
| Arc of Embodiment: Colossus of Glass · `pool_b_arc_of_embodiment_colossus_of_glass` | Borrowed `crash_fist` | Keep its dash timing and replace the donor silhouette. Use faceted imagined constructs with visible seams. |
| Arc of Embodiment: Glass Hound · `pool_b_arc_of_embodiment_glass_hound` | Borrowed `photon_slicer` | Keep its projectile timing and replace the donor silhouette. Use faceted imagined constructs with visible seams. |
| Arc of Embodiment: Marionette Blade · `pool_b_arc_of_embodiment_marionette_blade` | Borrowed `god_slayer_ball`, Similar to `arc_of_embodiment_labyrinth` | Give this version a close-range two-step strike. Use faceted imagined constructs with visible seams. |
| Arc of Embodiment: Paper Drake · `pool_b_arc_of_embodiment_paper_drake` | Borrowed `dragon_fist`, Similar to `arc_of_embodiment_gate_of_spears` | Give this version a narrow fast hit with one clear contact point. Use faceted imagined constructs with visible seams. |
| Arc of Embodiment: Phantom Keep · `pool_b_arc_of_embodiment_phantom_keep` | Borrowed `iron_dragon_scales` | Keep its wall timing and replace the donor silhouette. Use faceted imagined constructs with visible seams. |
| Arc of Embodiment: Serpent Ring · `pool_b_arc_of_embodiment_serpent_ring` | Borrowed `poison_mist` | Keep its burst timing and replace the donor silhouette. Use faceted imagined constructs with visible seams. |

### `arc_of_time`

34 spells. poke 15, burst 1, area 2, control 6, defence 1, movement 3, setup 3, finisher 1, support 2.

| Move | Finding | Proposal |
| --- | --- | --- |
| Arc of Time: Age · `arc_of_time_age` | Borrowed `photon_slicer`, Similar to `item_arc_of_time_frozen_chime` | Give this version a narrow fast hit with one clear contact point. Use clock arcs, reversing ticks and time echoes. |
| Arc of Time: Decay · `arc_of_time_decay` | Borrowed `dragon_fist`, Similar to `arc_of_time_rewind_strike` | Give this version a slower hit that pierces a short line. Use clock arcs, reversing ticks and time echoes. |
| Arc of Time: Rewind Strike · `arc_of_time_rewind_strike` | Borrowed `dragon_fist`, Similar to `arc_of_time_decay` | Give this version a close-range two-step strike. Use clock arcs, reversing ticks and time echoes. |
| Arc of Time: Slow Field · `arc_of_time_slow_field` | Borrowed `white_dragon_roar` | Keep its lane timing and replace the donor silhouette. Use clock arcs, reversing ticks and time echoes. |
| Arc of Time: Stop · `arc_of_time_stop` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_arc_of_time_dial_reset` | Give this version a slower hit that pierces a short line. Use clock arcs, reversing ticks and time echoes. |
| Flash Forward · `flash_forward` | Similar to `item_arc_of_time_closing_epoch` | Give this version a brief support zone with a clear boundary. Use clock arcs, reversing ticks and time echoes. |
| Infinite Sphere · `infinite_sphere` | Borrowed `iron_maiden`, Similar to `item_arc_of_time_pendulum_snare` | Give this version a short one-target pin. Use clock arcs, reversing ticks and time echoes. |
| Borrowed Beat · `item_arc_of_time_borrowed_beat` | Borrowed `dragon_fist`, Similar to `arc_of_time_rewind_strike` | Give this version a close-range two-step strike. Use clock arcs, reversing ticks and time echoes. |
| Closing Epoch · `item_arc_of_time_closing_epoch` | Similar to `flash_forward` | Give this version a delayed follow-up on the aimed point. Use clock arcs, reversing ticks and time echoes. |
| Counterclockwise · `item_arc_of_time_counterclockwise` | Borrowed `dragon_fist`, Similar to `arc_of_time_decay` | Give this version a slower hit that pierces a short line. Use clock arcs, reversing ticks and time echoes. |
| Dial Reset · `item_arc_of_time_dial_reset` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `arc_of_time_stop` | Give this version a close-range two-step strike. Use clock arcs, reversing ticks and time echoes. |
| Falling Sand · `item_arc_of_time_falling_sand` | Borrowed `dragon_fist` | Keep its strike timing and replace the donor silhouette. Use clock arcs, reversing ticks and time echoes. |
| Frozen Chime · `item_arc_of_time_frozen_chime` | Borrowed `photon_slicer`, Similar to `arc_of_time_age` | Give this version a slower hit that pierces a short line. Use clock arcs, reversing ticks and time echoes. |
| Lost Hour · `item_arc_of_time_lost_hour` | Borrowed `dragon_fist`, Similar to `arc_of_time_decay` | Give this version a close-range two-step strike. Use clock arcs, reversing ticks and time echoes. |
| Pendulum Snare · `item_arc_of_time_pendulum_snare` | Borrowed `iron_maiden`, Similar to `infinite_sphere` | Give this version a short one-target pin. Use clock arcs, reversing ticks and time echoes. |
| Repeating Moment · `item_arc_of_time_repeating_moment` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `arc_of_time_stop` | Give this version a slower hit that pierces a short line. Use clock arcs, reversing ticks and time echoes. |
| Stolen Tick · `item_arc_of_time_stolen_tick` | Borrowed `photon_slicer` | Keep its strike timing and replace the donor silhouette. Use clock arcs, reversing ticks and time echoes. |
| Timekeeper's Mark · `item_arc_of_time_timekeepers_mark` | Similar to `flash_forward` | Give this version a delayed follow-up on the aimed point. Use clock arcs, reversing ticks and time echoes. |
| Last Ages · `last_ages` | Borrowed `god_slayer_burst` | Keep its burst timing and replace the donor silhouette. Use clock arcs, reversing ticks and time echoes. |
| Luminous Minutes · `luminous_minutes` | Similar to `parallel_worlds` | Give this version a brief interrupt with a narrow tell. Use clock arcs, reversing ticks and time echoes. |
| Parallel Worlds · `parallel_worlds` | Similar to `luminous_minutes` | Give this version a short one-target pin. Use clock arcs, reversing ticks and time echoes. |
| Arc of Time: Aftershock Loop · `pool_b_arc_of_time_aftershock_loop` | Borrowed `high_speed_rush` | Keep its lane timing and replace the donor silhouette. Use clock arcs, reversing ticks and time echoes. |
| Arc of Time: Borrowed Second · `pool_b_arc_of_time_borrowed_second` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `arc_of_time_stop` | Give this version a close-range two-step strike. Use clock arcs, reversing ticks and time echoes. |
| Arc of Time: Clockfall · `pool_b_arc_of_time_clockfall` | Borrowed `god_slayer_burst` | Keep its burst timing and replace the donor silhouette. Use clock arcs, reversing ticks and time echoes. |
| Arc of Time: Deferred Strike · `pool_b_arc_of_time_deferred_strike` | Borrowed `photon_slicer`, Similar to `arc_of_time_age` | Give this version a slower hit that pierces a short line. Use clock arcs, reversing ticks and time echoes. |
| Arc of Time: Sandglass Snare · `pool_b_arc_of_time_sandglass_snare` | Similar to `luminous_minutes` | Give this version a brief interrupt with a narrow tell. Use clock arcs, reversing ticks and time echoes. |
| Arc of Time: Stalled Horizon · `pool_b_arc_of_time_stalled_horizon` | Borrowed `crash_fist` | Keep its dash timing and replace the donor silhouette. Use clock arcs, reversing ticks and time echoes. |
| Arc of Time: Stolen Tempo · `pool_b_arc_of_time_stolen_tempo` | Borrowed `dragon_fist` | Keep its bind timing and replace the donor silhouette. Use clock arcs, reversing ticks and time echoes. |
| Arc of Time: Unspent Hour · `pool_b_arc_of_time_unspent_hour` | Borrowed `dragon_fist`, Similar to `arc_of_time_decay` | Give this version a close-range two-step strike. Use clock arcs, reversing ticks and time echoes. |

### `beast`

147 spells. poke 15, burst 23, area 7, control 5, defence 22, movement 29, setup 45, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Badger: Dig Slash · `badger_dig_slash` | Borrowed `regulus_impact`, Similar to `badger_full_burrow_rush` | Give this version a short lateral escape. Use the named beast's claws, horns, jaws or scaled hide. |
| Badger Soul · `badger_full` | Similar to `bison_full` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Badger: Burrow Rush · `badger_full_burrow_rush` | Borrowed `regulus_impact`, Similar to `badger_dig_slash` | Give this version a retreat with a visible endpoint. Use the named beast's claws, horns, jaws or scaled hide. |
| Badger: Claw Flurry · `badger_full_claw_flurry` | Borrowed `heavens_wheel_sword_storm`, Similar to `jackal_full_snap_volley` | Give this version a narrow fast hit with one clear contact point. Use the named beast's claws, horns, jaws or scaled hide. |
| Badger: Earth Toss · `badger_full_earth_toss` | Borrowed `wool_bomb`, Similar to `boar_full_mud_wallow` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Badger: Stubborn Hide · `badger_full_stubborn_hide` | Borrowed `storm_mail`, Similar to `forest_vulcan_rage` | Give this version a timed melee counter with a visible expiry. Use the named beast's claws, horns, jaws or scaled hide. |
| Badger Soul (Partial) · `badger_partial` | Similar to `goat_partial` | Give this version a delayed follow-up on the aimed point. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Bear · `beast_arm_bear` | Similar to `beast_arm_tail_sweep` | Give this version a delayed tight burst with a ground tell. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Black Bull · `beast_arm_black_bull` | Borrowed `giant_fist`, Similar to `beast_arm_scale_bull` | Give this version a close-range two-step strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Claw · `beast_arm_claw` | Borrowed `wind_edge`, Similar to `pool_b_beast_arm_twin_antlers` | Give this version one narrow lane that pierces. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Horn Charge · `beast_arm_horn_charge` | Borrowed `falcon_heavenward` | Keep its dash timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Iron Bull · `beast_arm_iron_bull` | Similar to `forest_vulcan_partial` | Give this version a brief support zone with a clear boundary. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Jet Black Sword · `beast_arm_jet_black_sword` | Borrowed `purple_rain`, Similar to `pool_b_beast_arm_barbed_claw` | Give this version a narrow fast hit with one clear contact point. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Pounce · `beast_arm_pounce` | Borrowed `lightning_body` | Keep its dash timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Scale Bull · `beast_arm_scale_bull` | Borrowed `giant_fist`, Similar to `beast_arm_black_bull` | Give this version a close-range two-step strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Shell · `beast_arm_shell` | Borrowed `mist_veil`, Similar to `pool_b_beast_arm_scale_mantle` | Give this version a small close-range knockback pulse. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Stone Bull · `beast_arm_stone_bull` | Borrowed `heavens_wheel_pentagram_sword` | Keep its strike timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Tail Sweep · `beast_arm_tail_sweep` | Similar to `beast_arm_bear` | Give this version an immediate wide sweep with reduced single-target damage. Use the named beast's claws, horns, jaws or scaled hide. |
| Full-Body Take Over: Beast Soul · `beast_soul_full` | Similar to `boar_full` | Give this version a brief support zone with a clear boundary. Use the named beast's claws, horns, jaws or scaled hide. |
| Bison Soul · `bison_full` | Similar to `badger_full` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Bison: Ground Tremor · `bison_full_ground_tremor` | Borrowed `wool_bomb`, Similar to `lynx_full_snow_leap` | Give this version a brief support zone with a clear boundary. Use the named beast's claws, horns, jaws or scaled hide. |
| Bison: Herd Charge · `bison_full_herd_charge` | Borrowed `regulus_impact`, Similar to `badger_dig_slash` | Give this version a short lateral escape. Use the named beast's claws, horns, jaws or scaled hide. |
| Bison: Horn Toss · `bison_full_horn_toss` | Borrowed `regulus_impact`, Similar to `croc_full_death_roll` | Give this version a forward step with a soft landing push. Use the named beast's claws, horns, jaws or scaled hide. |
| Bison: Iron Coat · `bison_full_iron_coat` | Borrowed `dark_ecriture_reflection` | Keep its shield timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Bison: Heavy Hide · `bison_heavy_hide` | Borrowed `storm_mail`, Similar to `boar_thick_hide` | Give this version a frontal ward with two hits. Use the named beast's claws, horns, jaws or scaled hide. |
| Bison Soul (Partial) · `bison_partial` | Similar to `croc_partial` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Bison: Stamp · `bison_stamp` | Borrowed `lion_brilliance`, Similar to `croc_full_tail_sweep` | Give this version an immediate wide sweep with reduced single-target damage. Use the named beast's claws, horns, jaws or scaled hide. |
| Boar Soul · `boar_full` | Similar to `badger_full` | Give this version a delayed follow-up on the aimed point. Use the named beast's claws, horns, jaws or scaled hide. |
| Boar: Gore · `boar_full_gore` | Borrowed `regulus_impact`, Similar to `gorilla_full_knuckle_rush` | Give this version a forward step with a soft landing push. Use the named beast's claws, horns, jaws or scaled hide. |
| Boar: Mud Wallow · `boar_full_mud_wallow` | Borrowed `wool_bomb`, Similar to `badger_full_earth_toss` | Give this version a brief support zone with a clear boundary. Use the named beast's claws, horns, jaws or scaled hide. |
| Boar: Root Up · `boar_full_root_up` | Borrowed `lion_brilliance`, Similar to `vulcan_full_avalanche_slam` | Give this version a small close-range knockback pulse. Use the named beast's claws, horns, jaws or scaled hide. |
| Boar: Stampede · `boar_full_stampede` | Borrowed `regulus_impact` | Keep its dash timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Boar: Tusk Charge · `boar_partial` | Similar to `forest_vulcan_partial` | Give this version a brief support zone with a clear boundary. Use the named beast's claws, horns, jaws or scaled hide. |
| Boar: Thick Hide · `boar_thick_hide` | Borrowed `storm_mail`, Similar to `bison_heavy_hide` | Give this version a frontal ward with two hits. Use the named beast's claws, horns, jaws or scaled hide. |
| Crocodile Soul · `croc_full` | Similar to `badger_full` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Croc: Death Roll · `croc_full_death_roll` | Borrowed `regulus_impact`, Similar to `bison_full_horn_toss` | Give this version a retreat with a visible endpoint. Use the named beast's claws, horns, jaws or scaled hide. |
| Croc: Swamp Lunge · `croc_full_swamp_lunge` | Borrowed `photon_slicer`, Similar to `sand_beast_full_sand_pillar` | Give this version one narrow lane that pierces. Use the named beast's claws, horns, jaws or scaled hide. |
| Croc: Tail Sweep · `croc_full_tail_sweep` | Borrowed `lion_brilliance`, Similar to `bison_stamp` | Give this version a delayed tight burst with a ground tell. Use the named beast's claws, horns, jaws or scaled hide. |
| Croc: Thick Scales · `croc_full_thick_scales` | Borrowed `wool_wall`, Similar to `goat_full_wool_guard` | Give this version a timed melee counter with a visible expiry. Use the named beast's claws, horns, jaws or scaled hide. |
| Croc: Jaw Snap · `croc_jaw_snap` | Borrowed `card_lovers`, Similar to `sand_beast_full_quicksand` | Give this version a short one-target pin. Use the named beast's claws, horns, jaws or scaled hide. |
| Crocodile Soul (Partial) · `croc_partial` | Similar to `bison_partial` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Croc: Scale Hide · `croc_scale_hide` | Borrowed `storm_mail`, Similar to `bison_heavy_hide` | Give this version a timed melee counter with a visible expiry. Use the named beast's claws, horns, jaws or scaled hide. |
| Forest Vulcan Soul · `forest_vulcan_full` | Similar to `beast_soul_full` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Forest Vulcan: Root Snare · `forest_vulcan_full_root_snare` | Borrowed `card_lovers` | Keep its bind timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Forest Vulcan: Thorn Hide · `forest_vulcan_full_thorn_hide` | Borrowed `storm_mail`, Similar to `forest_vulcan_rage` | Give this version a frontal ward with two hits. Use the named beast's claws, horns, jaws or scaled hide. |
| Forest Vulcan: Timber Fall · `forest_vulcan_full_timber_fall` | Borrowed `wool_bomb`, Similar to `vulcan_full_ape_leap` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Forest Vulcan: Wild Howl · `forest_vulcan_full_wild_howl` | Borrowed `lion_brilliance`, Similar to `gorilla_full_jungle_slam` | Give this version an immediate wide sweep with reduced single-target damage. Use the named beast's claws, horns, jaws or scaled hide. |
| Forest Vulcan: Vine Lash · `forest_vulcan_partial` | Similar to `beast_arm_iron_bull` | Give this version a delayed follow-up on the aimed point. Use the named beast's claws, horns, jaws or scaled hide. |
| Forest Vulcan: Rage · `forest_vulcan_rage` | Borrowed `storm_mail`, Similar to `badger_full_stubborn_hide` | Give this version a short aura that cuts projectile damage. Use the named beast's claws, horns, jaws or scaled hide. |
| Forest Vulcan: Tree Slam · `forest_vulcan_tree_slam` | Borrowed `wool_bomb` | Keep its delayed burst timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Mountain Goat Soul · `goat_full` | Similar to `badger_full` | Give this version a delayed follow-up on the aimed point. Use the named beast's claws, horns, jaws or scaled hide. |
| Goat: Cliff Leap · `goat_full_cliff_leap` | Borrowed `wool_bomb`, Similar to `badger_full_earth_toss` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Goat: Ram Charge · `goat_full_ram_charge` | Borrowed `regulus_impact`, Similar to `badger_dig_slash` | Give this version a retreat with a visible endpoint. Use the named beast's claws, horns, jaws or scaled hide. |
| Goat: Rock Kick · `goat_full_rock_kick` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Goat: Wool Guard · `goat_full_wool_guard` | Borrowed `wool_wall`, Similar to `croc_full_thick_scales` | Give this version a short aura that cuts projectile damage. Use the named beast's claws, horns, jaws or scaled hide. |
| Goat: Horn Butt · `goat_horn_butt` | Borrowed `regulus_impact`, Similar to `badger_dig_slash` | Give this version a retreat with a visible endpoint. Use the named beast's claws, horns, jaws or scaled hide. |
| Mountain Goat Soul (Partial) · `goat_partial` | Similar to `badger_partial` | Give this version a delayed follow-up on the aimed point. Use the named beast's claws, horns, jaws or scaled hide. |
| Gorilla Soul · `gorilla_full` | Similar to `badger_full` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Gorilla: Jungle Slam · `gorilla_full_jungle_slam` | Borrowed `lion_brilliance`, Similar to `forest_vulcan_full_wild_howl` | Give this version an immediate wide sweep with reduced single-target damage. Use the named beast's claws, horns, jaws or scaled hide. |
| Gorilla: Knuckle Rush · `gorilla_full_knuckle_rush` | Borrowed `regulus_impact`, Similar to `boar_full_gore` | Give this version a short lateral escape. Use the named beast's claws, horns, jaws or scaled hide. |
| Gorilla: Rock Hurl · `gorilla_full_rock_hurl` | Borrowed `homing_shot`, Similar to `vulcan_boulder_toss` | Give this version a slower hit that pierces a short line. Use the named beast's claws, horns, jaws or scaled hide. |
| Gorilla: Silverback · `gorilla_full_silverback` | Borrowed `storm_mail`, Similar to `bison_heavy_hide` | Give this version a timed melee counter with a visible expiry. Use the named beast's claws, horns, jaws or scaled hide. |
| Gorilla: Grapple · `gorilla_grapple` | Borrowed `card_lovers` | Keep its bind timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Gorilla: Ground Pound · `gorilla_partial` | Similar to `boar_partial` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Hyena Soul · `hyena_full` | Similar to `badger_full` | Give this version a brief support zone with a clear boundary. Use the named beast's claws, horns, jaws or scaled hide. |
| Hyena: Bone Crunch · `hyena_full_bone_crunch` | Borrowed `photon_slicer` | Keep its lane timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Hyena: Cackle Wave · `hyena_full_cackle_wave` | Borrowed `lion_brilliance`, Similar to `bison_stamp` | Give this version a delayed tight burst with a ground tell. Use the named beast's claws, horns, jaws or scaled hide. |
| Hyena: Fleet Paws · `hyena_full_fleet_paws` | Borrowed `storm_mail`, Similar to `bison_heavy_hide` | Give this version a timed melee counter with a visible expiry. Use the named beast's claws, horns, jaws or scaled hide. |
| Hyena: Pack Lunge · `hyena_full_pack_lunge` | Borrowed `regulus_impact`, Similar to `badger_dig_slash` | Give this version a short lateral escape. Use the named beast's claws, horns, jaws or scaled hide. |
| Hyena Soul (Partial) · `hyena_partial` | Similar to `badger_partial` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Hyena: Snap Bite · `hyena_snap_bite` | Borrowed `regulus_impact`, Similar to `badger_dig_slash` | Give this version a retreat with a visible endpoint. Use the named beast's claws, horns, jaws or scaled hide. |
| Jackal Soul · `jackal_full` | Similar to `badger_full` | Give this version a delayed follow-up on the aimed point. Use the named beast's claws, horns, jaws or scaled hide. |
| Jackal: Desert Step · `jackal_full_desert_step` | Borrowed `storm_mail`, Similar to `bison_heavy_hide` | Give this version a short aura that cuts projectile damage. Use the named beast's claws, horns, jaws or scaled hide. |
| Jackal: Howl · `jackal_full_howl` | Borrowed `lion_brilliance`, Similar to `bison_stamp` | Give this version an immediate wide sweep with reduced single-target damage. Use the named beast's claws, horns, jaws or scaled hide. |
| Jackal: Sand Dash · `jackal_full_sand_dash` | Borrowed `regulus_impact`, Similar to `badger_dig_slash` | Give this version a short lateral escape. Use the named beast's claws, horns, jaws or scaled hide. |
| Jackal: Snap Volley · `jackal_full_snap_volley` | Borrowed `heavens_wheel_sword_storm`, Similar to `badger_full_claw_flurry` | Give this version a slower hit that pierces a short line. Use the named beast's claws, horns, jaws or scaled hide. |
| Jackal Soul (Partial) · `jackal_partial` | Similar to `badger_partial` | Give this version a brief support zone with a clear boundary. Use the named beast's claws, horns, jaws or scaled hide. |
| Jackal: Quick Fang · `jackal_quick_fang` | Borrowed `regulus_impact`, Similar to `badger_dig_slash` | Give this version a short lateral escape. Use the named beast's claws, horns, jaws or scaled hide. |
| Lynx Soul · `lynx_full` | Similar to `badger_full` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Lynx: Claw Dance · `lynx_full_claw_dance` | Borrowed `heavens_wheel_sword_storm` | Keep its projectile timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Lynx: Frost Fur · `lynx_full_frost_fur` | Borrowed `storm_mail`, Similar to `bison_heavy_hide` | Give this version a frontal ward with two hits. Use the named beast's claws, horns, jaws or scaled hide. |
| Lynx: Keen Lock · `lynx_full_keen_lock` | Borrowed `target_lock` | Keep its projectile timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Lynx: Snow Leap · `lynx_full_snow_leap` | Borrowed `wool_bomb`, Similar to `bison_full_ground_tremor` | Give this version a brief support zone with a clear boundary. Use the named beast's claws, horns, jaws or scaled hide. |
| Lynx Soul (Partial) · `lynx_partial` | Similar to `bison_partial` | Give this version a delayed follow-up on the aimed point. Use the named beast's claws, horns, jaws or scaled hide. |
| Lynx: Pounce · `lynx_pounce` | Borrowed `regulus_impact`, Similar to `bison_full_horn_toss` | Give this version a forward step with a soft landing push. Use the named beast's claws, horns, jaws or scaled hide. |
| Lynx: Silent Paw · `lynx_silent_paw` | Borrowed `storm_mail`, Similar to `badger_full_stubborn_hide` | Give this version a timed melee counter with a visible expiry. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Barbed Claw · `pool_b_beast_arm_barbed_claw` | Borrowed `purple_rain`, Similar to `beast_arm_jet_black_sword` | Give this version a narrow fast hit with one clear contact point. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Battering Ram · `pool_b_beast_arm_battering_ram` | Similar to `beast_arm_bear` | Give this version a delayed tight burst with a ground tell. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Hammer Horn · `pool_b_beast_arm_hammer_horn` | Borrowed `giant_fist`, Similar to `beast_arm_black_bull` | Give this version a narrow fast hit with one clear contact point. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Pincer Throw · `pool_b_beast_arm_pincer_throw` | Borrowed `dark_ecriture_fear` | Keep its bind timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Scale Mantle · `pool_b_beast_arm_scale_mantle` | Borrowed `mist_veil`, Similar to `beast_arm_shell` | Give this version an immediate wide sweep with reduced single-target damage. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Tusk Parry · `pool_b_beast_arm_tusk_parry` | Borrowed `mist_veil`, Similar to `beast_arm_shell` | Give this version a small close-range knockback pulse. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Arm: Twin Antlers · `pool_b_beast_arm_twin_antlers` | Borrowed `wind_edge`, Similar to `beast_arm_claw` | Give this version a ring with warning at its outer edge. Use the named beast's claws, horns, jaws or scaled hide. |
| Rhino: Armour Plate · `rhino_armour_plate` | Borrowed `storm_mail`, Similar to `bison_heavy_hide` | Give this version a timed melee counter with a visible expiry. Use the named beast's claws, horns, jaws or scaled hide. |
| Rhino Soul · `rhino_full` | Similar to `badger_full` | Give this version a delayed follow-up on the aimed point. Use the named beast's claws, horns, jaws or scaled hide. |
| Rhino: Horn Toss · `rhino_full_horn_toss` | Borrowed `regulus_impact`, Similar to `boar_full_gore` | Give this version a forward step with a soft landing push. Use the named beast's claws, horns, jaws or scaled hide. |
| Rhino: Iron Hide Wall · `rhino_full_iron_hide_wall` | Borrowed `dark_ecriture_reflection` | Keep its shield timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Rhino: Juggernaut · `rhino_full_juggernaut` | Borrowed `regulus_impact` | Keep its dash timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Rhino: Quake Stomp · `rhino_full_quake_stomp` | Borrowed `lion_brilliance`, Similar to `forest_vulcan_full_wild_howl` | Give this version a delayed tight burst with a ground tell. Use the named beast's claws, horns, jaws or scaled hide. |
| Rhino: Horn Rush · `rhino_partial` | Similar to `boar_partial` | Give this version a brief support zone with a clear boundary. Use the named beast's claws, horns, jaws or scaled hide. |
| Sand Beast: Dune Crush · `sand_beast_dune_crush` | Borrowed `wool_bomb`, Similar to `bison_full_ground_tremor` | Give this version a delayed follow-up on the aimed point. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Soul: Sand Beast · `sand_beast_full` | Similar to `badger_full` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Sand Beast: Heavy Slam · `sand_beast_full_heavy_slam` | Borrowed `regulus_impact`, Similar to `badger_dig_slash` | Give this version a retreat with a visible endpoint. Use the named beast's claws, horns, jaws or scaled hide. |
| Sand Beast: Quicksand · `sand_beast_full_quicksand` | Borrowed `card_lovers`, Similar to `croc_jaw_snap` | Give this version a short one-target pin. Use the named beast's claws, horns, jaws or scaled hide. |
| Sand Beast: Sand Armour · `sand_beast_full_sand_armour` | Borrowed `storm_mail`, Similar to `bison_heavy_hide` | Give this version a short aura that cuts projectile damage. Use the named beast's claws, horns, jaws or scaled hide. |
| Sand Beast: Sand Pillar · `sand_beast_full_sand_pillar` | Borrowed `photon_slicer`, Similar to `croc_full_swamp_lunge` | Give this version a compact two-wave zone. Use the named beast's claws, horns, jaws or scaled hide. |
| Sand Beast: Grit Storm · `sand_beast_grit_storm` | Borrowed `lion_brilliance`, Similar to `bison_stamp` | Give this version a small close-range knockback pulse. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Soul: Sand Beast (Partial) · `sand_beast_partial` | Similar to `bison_partial` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Vulcan: Boulder Toss · `vulcan_boulder_toss` | Borrowed `homing_shot`, Similar to `gorilla_full_rock_hurl` | Give this version a close-range two-step strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Vulcan: Chest Pound · `vulcan_chest_pound` | Borrowed `storm_mail` | Keep its aura timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Vulcan Soul · `vulcan_full` | Similar to `beast_soul_full` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Vulcan: Ape Leap · `vulcan_full_ape_leap` | Borrowed `wool_bomb`, Similar to `forest_vulcan_full_timber_fall` | Give this version a brief support zone with a clear boundary. Use the named beast's claws, horns, jaws or scaled hide. |
| Vulcan: Avalanche Slam · `vulcan_full_avalanche_slam` | Borrowed `lion_brilliance`, Similar to `boar_full_root_up` | Give this version a small close-range knockback pulse. Use the named beast's claws, horns, jaws or scaled hide. |
| Vulcan: Rampage · `vulcan_full_rampage` | Borrowed `regulus_impact`, Similar to `wyvern_venom_bite` | Give this version a forward step with a soft landing push. Use the named beast's claws, horns, jaws or scaled hide. |
| Vulcan: Thunder Clap · `vulcan_full_thunder_clap` | Borrowed `lion_brilliance`, Similar to `weretiger_full_king_of_beasts` | Give this version an immediate wide sweep with reduced single-target damage. Use the named beast's claws, horns, jaws or scaled hide. |
| Vulcan: Ape Smash · `vulcan_partial` | Similar to `beast_arm_iron_bull` | Give this version a delayed follow-up on the aimed point. Use the named beast's claws, horns, jaws or scaled hide. |
| Beast Soul: Weretiger · `weretiger_full` | Similar to `beast_soul_full` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Weretiger: Fang Storm · `weretiger_full_fang_storm` | Borrowed `card_storm` | Keep its projectile timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Weretiger: King of Beasts · `weretiger_full_king_of_beasts` | Borrowed `lion_brilliance`, Similar to `boar_full_root_up` | Give this version a small close-range knockback pulse. Use the named beast's claws, horns, jaws or scaled hide. |
| Weretiger: Maul · `weretiger_full_maul` | Borrowed `regulus_impact`, Similar to `weretiger_pounce` | Give this version a forward step with a soft landing push. Use the named beast's claws, horns, jaws or scaled hide. |
| Weretiger: Stalk · `weretiger_full_stalk` | Borrowed `storm_mail`, Similar to `forest_vulcan_full_thorn_hide` | Give this version a timed melee counter with a visible expiry. Use the named beast's claws, horns, jaws or scaled hide. |
| Weretiger: Pounce · `weretiger_pounce` | Borrowed `regulus_impact`, Similar to `weretiger_full_maul` | Give this version a forward step with a soft landing push. Use the named beast's claws, horns, jaws or scaled hide. |
| Weretiger: Tiger Roar · `weretiger_tiger_roar` | Borrowed `lion_brilliance`, Similar to `boar_full_root_up` | Give this version an immediate wide sweep with reduced single-target damage. Use the named beast's claws, horns, jaws or scaled hide. |
| Wolf Soul · `wolf_full` | Similar to `badger_full` | Give this version a delayed follow-up on the aimed point. Use the named beast's claws, horns, jaws or scaled hide. |
| Wolf: Hunt Dash · `wolf_full_hunt_dash` | Borrowed `regulus_impact`, Similar to `boar_full_gore` | Give this version a forward step with a soft landing push. Use the named beast's claws, horns, jaws or scaled hide. |
| Wolf: Lone Fang · `wolf_full_lone_fang` | Borrowed `photon_slicer` | Keep its lane timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Wolf: Moon Howl · `wolf_full_moon_howl` | Borrowed `lion_brilliance`, Similar to `boar_full_root_up` | Give this version a small close-range knockback pulse. Use the named beast's claws, horns, jaws or scaled hide. |
| Wolf: Rend · `wolf_full_rend` | Borrowed `regulus_impact`, Similar to `boar_full_gore` | Give this version a forward step with a soft landing push. Use the named beast's claws, horns, jaws or scaled hide. |
| Wolf: Pack Howl · `wolf_pack_howl` | Borrowed `storm_mail`, Similar to `bison_heavy_hide` | Give this version a timed melee counter with a visible expiry. Use the named beast's claws, horns, jaws or scaled hide. |
| Wolf: Fang · `wolf_partial` | Similar to `boar_partial` | Give this version a delayed follow-up on the aimed point. Use the named beast's claws, horns, jaws or scaled hide. |
| Wyvern Soul · `wyvern_full` | Similar to `beast_soul_full` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Wyvern: Poison Breath · `wyvern_full_poison_breath` | Borrowed `darkness_wave` | Keep its lane timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Wyvern: Scale Armour · `wyvern_full_scale_armour` | Borrowed `storm_mail`, Similar to `forest_vulcan_full_thorn_hide` | Give this version a frontal ward with two hits. Use the named beast's claws, horns, jaws or scaled hide. |
| Wyvern: Sky Dive · `wyvern_full_sky_dive` | Borrowed `wool_bomb`, Similar to `forest_vulcan_full_timber_fall` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Wyvern: Wing Storm · `wyvern_full_wing_storm` | Borrowed `card_storm` | Keep its projectile timing and replace the donor silhouette. Use the named beast's claws, horns, jaws or scaled hide. |
| Wyvern: Gust Wings · `wyvern_gust_wings` | Borrowed `lion_brilliance`, Similar to `boar_full_root_up` | Give this version a small close-range knockback pulse. Use the named beast's claws, horns, jaws or scaled hide. |
| Wyvern: Tail Whip · `wyvern_partial` | Similar to `beast_arm_iron_bull` | Give this version a visible mark for the next close strike. Use the named beast's claws, horns, jaws or scaled hide. |
| Wyvern: Venom Bite · `wyvern_venom_bite` | Borrowed `regulus_impact`, Similar to `vulcan_full_rampage` | Give this version a retreat with a visible endpoint. Use the named beast's claws, horns, jaws or scaled hide. |

### `card_magic`

63 spells. poke 15, burst 11, area 10, control 5, defence 11, movement 4, setup 6, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Card Magic: Call Card · `card_call_card` | Borrowed `storm_mail`, Similar to `card_conversion` | Give this version a frontal ward with two hits. Use a visible dealt hand and the named card suit. |
| Card Magic: Cinder Burst · `card_cinder_burst` | Borrowed `wool_bomb` | Keep its delayed burst timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Card Magic: Card Conversion · `card_conversion` | Borrowed `storm_mail`, Similar to `card_call_card` | Give this version a timed melee counter with a visible expiry. Use a visible dealt hand and the named card suit. |
| Card Magic: Ember Flick · `card_ember_flick` | Borrowed `homing_shot` | Keep its projectile timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Card Magic: Flame Fan · `card_flame_fan` | Similar to `card_gale_flick` | Give this version a slower hit that pierces a short line. Use a visible dealt hand and the named card suit. |
| Card Magic: Flare Deal · `card_flare_deal` | Borrowed `homing_shot`, Similar to `card_static_draw` | Give this version a close-range two-step strike. Use a visible dealt hand and the named card suit. |
| Card Magic: Frost Deal · `card_frost_deal` | Similar to `card_summon_lightning` | Give this version a delayed follow-up on the aimed point. Use a visible dealt hand and the named card suit. |
| Card Magic: Gale Flick · `card_gale_flick` | Similar to `card_flame_fan` | Give this version a close-range two-step strike. Use a visible dealt hand and the named card suit. |
| Card Magic: Grand Arcana · `card_grand_arcana` | Borrowed `maguilty_rays` | Keep its rain timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Card Magic: Gust Shuffle · `card_gust_shuffle` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Card Magic: Healing Spring · `card_healing_spring` | Borrowed `storm_mail`, Similar to `card_call_card` | Give this version a timed melee counter with a visible expiry. Use a visible dealt hand and the named card suit. |
| Card Magic: Lucky Draw · `card_lucky_draw` | Borrowed `storm_mail`, Similar to `card_call_card` | Give this version a timed melee counter with a visible expiry. Use a visible dealt hand and the named card suit. |
| Card Magic: Bind · `card_magic_bind` | Borrowed `human_possession` | Keep its bind timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Card Magic: Mirror Card · `card_magic_mirror_card` | Borrowed `snow_dragon`, Similar to `pool_b_card_magic_cutting_shuffle` | Give this version a ring with warning at its outer edge. Use a visible dealt hand and the named card suit. |
| Card Magic: Shield Card · `card_magic_shield_card` | Borrowed `mist_veil` | Keep its shield timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Card Magic: Mist Veil · `card_mist_veil` | Borrowed `dark_ecriture_reflection` | Keep its shield timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Card Magic: Moonlit Mirage · `card_moonlit_mirage` | Borrowed `storm_mail`, Similar to `card_call_card` | Give this version a short aura that cuts projectile damage. Use a visible dealt hand and the named card suit. |
| Card Magic: Prayer's Fountain · `card_prayers_fountain` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Card Magic: Rain Scatter · `card_rain_scatter` | Borrowed `maguilty_rays` | Keep its rain timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Card Magic: Random Throwing · `card_random_throwing` | Similar to `card_flame_fan` | Give this version a close-range two-step strike. Use a visible dealt hand and the named card suit. |
| Card Magic: Royal Flush · `card_royal_flush` | Similar to `card_tide_deal` | Give this version one narrow lane that pierces. Use a visible dealt hand and the named card suit. |
| Card Magic: Splash Deal · `card_splash_deal` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Card Magic: Squall Cut · `card_squall_cut` | Borrowed `photon_slicer` | Keep its lane timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Card Magic: Star Scatter · `card_star_scatter` | Similar to `card_flame_fan` | Give this version a slower hit that pierces a short line. Use a visible dealt hand and the named card suit. |
| Card Magic: Static Draw · `card_static_draw` | Borrowed `homing_shot`, Similar to `card_flare_deal` | Give this version a narrow fast hit with one clear contact point. Use a visible dealt hand and the named card suit. |
| Card Magic: Card Storm · `card_storm` | Similar to `card_gale_flick` | Give this version a slower hit that pierces a short line. Use a visible dealt hand and the named card suit. |
| Card Magic: Summon Lightning · `card_summon_lightning` | Similar to `card_frost_deal` | Give this version a brief support zone with a clear boundary. Use a visible dealt hand and the named card suit. |
| Card Magic: Sunflare · `card_sunflare` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Card Magic: Sun's Strength · `card_suns_strength` | Borrowed `storm_mail`, Similar to `card_conversion` | Give this version a short aura that cuts projectile damage. Use a visible dealt hand and the named card suit. |
| Card Magic: Tidal Pull · `card_tidal_pull` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Card Magic: Tide Deal · `card_tide_deal` | Similar to `card_royal_flush` | Give this version a ring with warning at its outer edge. Use a visible dealt hand and the named card suit. |
| Card Magic: Warm Guard · `card_warm_guard` | Borrowed `storm_mail` | Keep its aura timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Card Magic: Wind Edge · `card_wind_edge` | Similar to `card_flame_fan` | Give this version a slower hit that pierces a short line. Use a visible dealt hand and the named card suit. |
| Card Magic: Wish Card · `card_wish_card` | Borrowed `storm_mail`, Similar to `card_call_card` | Give this version a timed melee counter with a visible expiry. Use a visible dealt hand and the named card suit. |
| Card Magic: Woman Wall · `card_woman_wall` | Borrowed `wool_wall` | Keep its wall timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Icicle · `icicle` | Borrowed `talus`, Similar to `pool_b_card_magic_falling_court` | Give this version a narrow fast hit with one clear contact point. Use a visible dealt hand and the named card suit. |
| Call Cards · `pool_b_call_cards` | Borrowed `mist_veil` | Keep its burst timing and replace the donor silhouette. Use a visible dealt hand and the named card suit. |
| Card Magic: Crown Draw · `pool_b_card_magic_crown_draw` | Similar to `summoned_lightning` | Give this version a compact two-wave zone. Use a visible dealt hand and the named card suit. |
| Card Magic: Cutting Shuffle · `pool_b_card_magic_cutting_shuffle` | Borrowed `snow_dragon`, Similar to `card_magic_mirror_card` | Give this version one narrow lane that pierces. Use a visible dealt hand and the named card suit. |
| Card Magic: Face-Down Seal · `pool_b_card_magic_face_down_seal` | Borrowed `dark_ecriture_fear`, Similar to `sleep_card` | Give this version a wider slow zone with no direct hold. Use a visible dealt hand and the named card suit. |
| Card Magic: Falling Court · `pool_b_card_magic_falling_court` | Borrowed `talus`, Similar to `icicle` | Give this version a close-range two-step strike. Use a visible dealt hand and the named card suit. |
| Card Magic: Fourfold Deal · `pool_b_card_magic_fourfold_deal` | Similar to `random_throwing` | Give this version a delayed tight burst with a ground tell. Use a visible dealt hand and the named card suit. |
| Card Magic: Glass Suit · `pool_b_card_magic_glass_suit` | Borrowed `lightning_body`, Similar to `suns_strength` | Give this version a retreat with a visible endpoint. Use a visible dealt hand and the named card suit. |
| Random Throwing · `random_throwing` | Similar to `pool_b_card_magic_fourfold_deal` | Give this version a small close-range knockback pulse. Use a visible dealt hand and the named card suit. |
| Sleep Card · `sleep_card` | Borrowed `dark_ecriture_fear`, Similar to `pool_b_card_magic_face_down_seal` | Give this version a brief interrupt with a narrow tell. Use a visible dealt hand and the named card suit. |
| Summoned Lightning · `summoned_lightning` | Similar to `pool_b_card_magic_crown_draw` | Give this version one narrow lane that pierces. Use a visible dealt hand and the named card suit. |
| Sun's Strength · `suns_strength` | Borrowed `lightning_body`, Similar to `pool_b_card_magic_glass_suit` | Give this version a forward step with a soft landing push. Use a visible dealt hand and the named card suit. |
| The Prayer's Fountain · `the_prayers_fountain` | Similar to `pool_b_card_magic_fourfold_deal` | Give this version an immediate wide sweep with reduced single-target damage. Use a visible dealt hand and the named card suit. |
| Wind Edge · `wind_edge` | Similar to `pool_b_card_magic_crown_draw` | Give this version a compact two-wave zone. Use a visible dealt hand and the named card suit. |

### `celestial_spirit`

94 spells. poke 19, burst 12, area 14, control 5, defence 17, movement 18, setup 6, finisher 1, support 2.

| Move | Finding | Proposal |
| --- | --- | --- |
| Andromeda: Nebula Ward · `andromeda_nebula_ward` | Borrowed `storm_mail`, Similar to `capricorn_guard` | Give this version a frontal ward with two hits. Use gold gate and constellation marks tied to the named spirit. |
| Andromeda: Star Chains · `andromeda_star_chains` | Borrowed `card_lovers` | Keep its bind timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Apus: Breeze Spin · `apus_breeze_spin` | Similar to `delphinus_wave_leap` | Give this version an immediate wide sweep with reduced single-target damage. Use gold gate and constellation marks tied to the named spirit. |
| Aquarius: Water Spiral · `aquarius_water_spiral` | Borrowed `photon_slicer` | Keep its lane timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Caelum: Beam · `caelum_beam` | Borrowed `photon_slicer`, Similar to `crux_southern_cross` | Give this version a compact two-wave zone. Use gold gate and constellation marks tied to the named spirit. |
| Caelum: Blade · `caelum_blade` | Similar to `gemini_twin_strike` | Give this version a short lateral escape. Use gold gate and constellation marks tied to the named spirit. |
| Capricorn: Guard · `capricorn_guard` | Borrowed `storm_mail`, Similar to `andromeda_nebula_ward` | Give this version a short aura that cuts projectile damage. Use gold gate and constellation marks tied to the named spirit. |
| Cassiopeia: Crown Aura · `cassiopeia_crown_aura` | Borrowed `storm_mail`, Similar to `andromeda_nebula_ward` | Give this version a timed melee counter with a visible expiry. Use gold gate and constellation marks tied to the named spirit. |
| Cassiopeia: Starlight Rain · `cassiopeia_starlight_rain` | Borrowed `maguilty_rays` | Keep its rain timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Celestial Guard · `celestial_guard` | Borrowed `dark_ecriture_wings`, Similar to `pool_b_celestial_magic_astral_lifeline` | Give this version a short aura that cuts projectile damage. Use gold gate and constellation marks tied to the named spirit. |
| Columba: Gentle Ward · `columba_gentle_ward` | Borrowed `dark_ecriture_reflection`, Similar to `cygnus_feather_shield` | Give this version a timed melee counter with a visible expiry. Use gold gate and constellation marks tied to the named spirit. |
| Corvus: Dark Wing · `corvus_dark_wing` | Borrowed `storm_mail` | Keep its aura timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Corvus: Feather Storm · `corvus_feather_storm` | Borrowed `card_storm` | Keep its projectile timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Crux: Southern Cross · `crux_southern_cross` | Borrowed `photon_slicer`, Similar to `caelum_beam` | Give this version a ring with warning at its outer edge. Use gold gate and constellation marks tied to the named spirit. |
| Cygnus: Feather Shield · `cygnus_feather_shield` | Borrowed `dark_ecriture_reflection`, Similar to `columba_gentle_ward` | Give this version a timed melee counter with a visible expiry. Use gold gate and constellation marks tied to the named spirit. |
| Cygnus: Swan Wing · `cygnus_swan_wing` | Borrowed `heavens_wheel_sword_storm`, Similar to `orion_belt_volley` | Give this version a narrow fast hit with one clear contact point. Use gold gate and constellation marks tied to the named spirit. |
| Delphinus: Wave Leap · `delphinus_wave_leap` | Similar to `apus_breeze_spin` | Give this version a delayed tight burst with a ground tell. Use gold gate and constellation marks tied to the named spirit. |
| Double Lucy Kick · `double_lucy_kick` | Borrowed `talus`, Similar to `pool_b_celestial_magic_lantern_constellation` | Give this version a close-range two-step strike. Use gold gate and constellation marks tied to the named spirit. |
| Draco: Scale Guard · `draco_scale_guard` | Borrowed `storm_mail` | Keep its aura timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Draco: Star Breath · `draco_star_breath` | Borrowed `darkness_wave` | Keep its lane timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Earth Wave · `earth_wave` | Borrowed `gravity_meteor`, Similar to `pool_b_lion_maiden` | Give this version a brief support zone with a clear boundary. Use gold gate and constellation marks tied to the named spirit. |
| Fleuve d'étoiles · `fleuve_detoiles` | Borrowed `human_possession`, Similar to `pool_b_spica_hole` | Give this version a short one-target pin. Use gold gate and constellation marks tied to the named spirit. |
| Fornax: Hearth Spark · `fornax_hearth_spark` | Borrowed `homing_shot` | Keep its projectile timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Gemini: Copy · `gemini_copy` | Borrowed `dark_ecriture_reflection`, Similar to `columba_gentle_ward` | Give this version a timed melee counter with a visible expiry. Use gold gate and constellation marks tied to the named spirit. |
| Gemini: Twin Strike · `gemini_twin_strike` | Similar to `caelum_blade` | Give this version a short lateral escape. Use gold gate and constellation marks tied to the named spirit. |
| Grus: Wing Slice · `grus_wing_slice` | Borrowed `photon_slicer`, Similar to `norma_true_line` | Give this version a ring with warning at its outer edge. Use gold gate and constellation marks tied to the named spirit. |
| Horologium: Chime · `horologium_chime` | Similar to `pegasus_gust_hoof` | Give this version an immediate wide sweep with reduced single-target damage. Use gold gate and constellation marks tied to the named spirit. |
| Horologium: Shelter · `horologium_shelter` | Borrowed `dark_ecriture_reflection`, Similar to `perseus_mirror_shield` | Give this version a frontal ward with two hits. Use gold gate and constellation marks tied to the named spirit. |
| Hydra: Fang Snap · `hydra_fang_snap` | Similar to `lepus_swift_hop` | Give this version a forward step with a soft landing push. Use gold gate and constellation marks tied to the named spirit. |
| Hydra: Venom Spray · `hydra_venom_spray` | Borrowed `heavens_wheel_sword_storm` | Keep its projectile timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Lacerta: Quick Dart · `lacerta_quick_dart` | Borrowed `homing_shot` | Keep its projectile timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Lepus: Swift Hop · `lepus_swift_hop` | Similar to `hydra_fang_snap` | Give this version a retreat with a visible endpoint. Use gold gate and constellation marks tied to the named spirit. |
| Libra: Balance · `libra_balance` | Borrowed `storm_mail`, Similar to `andromeda_nebula_ward` | Give this version a short ally tether with an endpoint pulse. Use gold gate and constellation marks tied to the named spirit. |
| Lucy Kick · `lucy_kick` | Similar to `pool_b_celestial_magic_guiding_thread` | Give this version a short lateral escape. Use gold gate and constellation marks tied to the named spirit. |
| Lucy Punch · `lucy_punch` | Borrowed `wind_edge` | Keep its lane timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Lyra: Song · `lyra_song` | Borrowed `storm_mail`, Similar to `andromeda_nebula_ward` | Give this version a frontal ward with two hits. Use gold gate and constellation marks tied to the named spirit. |
| Norma: True Line · `norma_true_line` | Borrowed `photon_slicer`, Similar to `grus_wing_slice` | Give this version a ring with warning at its outer edge. Use gold gate and constellation marks tied to the named spirit. |
| Ophiuchus: Coil · `ophiuchus_coil` | Borrowed `card_lovers` | Keep its bind timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Ophiuchus: Snake Strike · `ophiuchus_snake_strike` | Similar to `taurus_rampage` | Give this version a short lateral escape. Use gold gate and constellation marks tied to the named spirit. |
| Orion: Belt Volley · `orion_belt_volley` | Borrowed `heavens_wheel_sword_storm`, Similar to `cygnus_swan_wing` | Give this version a slower hit that pierces a short line. Use gold gate and constellation marks tied to the named spirit. |
| Orion: Hunter's Spear · `orion_hunters_spear` | Borrowed `photon_slicer` | Keep its lane timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Pegasus: Gust Hoof · `pegasus_gust_hoof` | Similar to `horologium_chime` | Give this version a small close-range knockback pulse. Use gold gate and constellation marks tied to the named spirit. |
| Pegasus: Sky Gallop · `pegasus_sky_gallop` | Similar to `perseus_hero_slash` | Give this version a forward step with a soft landing push. Use gold gate and constellation marks tied to the named spirit. |
| Perseus: Hero Slash · `perseus_hero_slash` | Similar to `pegasus_sky_gallop` | Give this version a retreat with a visible endpoint. Use gold gate and constellation marks tied to the named spirit. |
| Perseus: Mirror Shield · `perseus_mirror_shield` | Borrowed `dark_ecriture_reflection`, Similar to `horologium_shelter` | Give this version a frontal ward with two hits. Use gold gate and constellation marks tied to the named spirit. |
| Phoenix: Ash Mend · `phoenix_ash_mend` | Borrowed `storm_mail`, Similar to `andromeda_nebula_ward` | Give this version a caster-centred recovery pulse. Use gold gate and constellation marks tied to the named spirit. |
| Phoenix: Ember Wing · `phoenix_ember_wing` | Borrowed `heavens_wheel_sword_storm` | Keep its projectile timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Pisces: Twin Fish · `pisces_twin_fish` | Borrowed `card_storm` | Keep its projectile timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Plue: Cheer · `plue_cheer` | Borrowed `storm_mail`, Similar to `andromeda_nebula_ward` | Give this version a timed melee counter with a visible expiry. Use gold gate and constellation marks tied to the named spirit. |
| Aqua Metria · `pool_b_aqua_metria` | Borrowed `water_nebula` | Keep its burst timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Celestial Magic: Astral Lifeline · `pool_b_celestial_magic_astral_lifeline` | Borrowed `dark_ecriture_wings`, Similar to `celestial_guard` | Give this version a timed melee counter with a visible expiry. Use gold gate and constellation marks tied to the named spirit. |
| Celestial Magic: Gate of Falling Starlight · `pool_b_celestial_magic_gate_of_falling_starlight` | Borrowed `gravity_meteor` | Keep its delayed burst timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Celestial Magic: Guiding Thread · `pool_b_celestial_magic_guiding_thread` | Similar to `lucy_kick` | Give this version a forward step with a soft landing push. Use gold gate and constellation marks tied to the named spirit. |
| Celestial Magic: Lantern Constellation · `pool_b_celestial_magic_lantern_constellation` | Borrowed `talus`, Similar to `double_lucy_kick` | Give this version a close-range two-step strike. Use gold gate and constellation marks tied to the named spirit. |
| Celestial Magic: Silver Parry · `pool_b_celestial_magic_silver_parry` | Borrowed `mist_veil` | Keep its burst timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Lion Maiden · `pool_b_lion_maiden` | Borrowed `gravity_meteor`, Similar to `earth_wave` | Give this version a visible mark for the next close strike. Use gold gate and constellation marks tied to the named spirit. |
| Spica Hole · `pool_b_spica_hole` | Borrowed `human_possession`, Similar to `fleuve_detoiles` | Give this version a brief interrupt with a narrow tell. Use gold gate and constellation marks tied to the named spirit. |
| Pyxis: Compass · `pyxis_compass` | Borrowed `target_lock`, Similar to `sagittarius_bullseye` | Give this version a narrow fast hit with one clear contact point. Use gold gate and constellation marks tied to the named spirit. |
| Pyxis: Needle · `pyxis_needle` | Borrowed `rifle_pierce_shot` | Keep its lane timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Sagitta: Star Arrow · `sagitta_star_arrow` | Borrowed `rifle_pierce_shot` | Keep its lane timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Sagittarius: Arrow Barrage · `sagittarius_arrow_barrage` | Borrowed `maguilty_rays` | Keep its rain timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Sagittarius: Bullseye · `sagittarius_bullseye` | Borrowed `target_lock`, Similar to `pyxis_compass` | Give this version a close-range two-step strike. Use gold gate and constellation marks tied to the named spirit. |
| Sand Buster · `scorpio_sand_buster` | Borrowed `photon_slicer`, Similar to `caelum_beam` | Give this version one narrow lane that pierces. Use gold gate and constellation marks tied to the named spirit. |
| Scorpio: Tail Sting · `scorpio_tail_sting` | Borrowed `homing_shot` | Keep its projectile timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Sculptor: Stone Guard · `sculptor_stone_guard` | Similar to `wool_wall` | Give this version a timed melee counter with a visible expiry. Use gold gate and constellation marks tied to the named spirit. |
| Star Shot · `star_shot` | Borrowed `heavens_wheel_circle_sword` | Keep its projectile timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Taurus: Rampage · `taurus_rampage` | Similar to `ophiuchus_snake_strike` | Give this version a retreat with a visible endpoint. Use gold gate and constellation marks tied to the named spirit. |
| Triangulum: Prism Beam · `triangulum_prism_beam` | Borrowed `photon_slicer`, Similar to `grus_wing_slice` | Give this version one narrow lane that pierces. Use gold gate and constellation marks tied to the named spirit. |
| Tucana: Beak Strike · `tucana_beak_strike` | Similar to `hydra_fang_snap` | Give this version a forward step with a soft landing push. Use gold gate and constellation marks tied to the named spirit. |
| Urano Metria · `urano_metria` | Similar to `lucy_kick` | Give this version a retreat with a visible endpoint. Use gold gate and constellation marks tied to the named spirit. |
| Ursa Minor: Cub Charge · `ursa_minor_cub_charge` | Similar to `pegasus_sky_gallop` | Give this version a short lateral escape. Use gold gate and constellation marks tied to the named spirit. |
| Ursa Minor: North Star · `ursa_minor_north_star` | Borrowed `target_lock` | Keep its projectile timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Virgo: Chain Bind · `virgo_chain_bind` | Borrowed `card_lovers` | Keep its bind timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Wool Shield · `wool_shield` | Borrowed `mist_veil` | Keep its shield timing and replace the donor silhouette. Use gold gate and constellation marks tied to the named spirit. |
| Wool Wall · `wool_wall` | Similar to `sculptor_stone_guard` | Give this version a frontal ward with two hits. Use gold gate and constellation marks tied to the named spirit. |

### `crash`

34 spells. poke 16, burst 6, area 3, control 0, defence 3, movement 5, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Crash · `crash` | Similar to `item_crash_bracer_break` | Give this version a narrow fast hit with one clear contact point. Use split planes and suspended fracture fragments. |
| Crash: Breaker · `crash_breaker` | Borrowed `burning_earth_dance` | Keep its burst timing and replace the donor silhouette. Use split planes and suspended fracture fragments. |
| Crash: Collapse · `crash_collapse` | Borrowed `poison_scale_fangs` | Keep its lane timing and replace the donor silhouette. Use split planes and suspended fracture fragments. |
| Crash Fist · `crash_fist` | Similar to `pool_b_crash_split_horizon` | Give this version a short lateral escape. Use split planes and suspended fracture fragments. |
| Crash: Fracture Field · `crash_fracture_field` | Borrowed `god_slayer_burst`, Similar to `crash_quake_step` | Give this version a delayed tight burst with a ground tell. Use split planes and suspended fracture fragments. |
| Crash: Quake Step · `crash_quake_step` | Borrowed `god_slayer_burst`, Similar to `crash_fracture_field` | Give this version an immediate wide sweep with reduced single-target damage. Use split planes and suspended fracture fragments. |
| Crash: Rupture · `crash_rupture` | Borrowed `god_slayer_burst`, Similar to `crash_fracture_field` | Give this version a small close-range knockback pulse. Use split planes and suspended fracture fragments. |
| Crash: Shatter Shot · `crash_shatter_shot` | Borrowed `holy_nova` | Keep its projectile timing and replace the donor silhouette. Use split planes and suspended fracture fragments. |
| Crash: Shockwall · `crash_shockwall` | Borrowed `iron_dragon_scales`, Similar to `item_crash_wardbreaker_crash` | Give this version a timed melee counter with a visible expiry. Use split planes and suspended fracture fragments. |
| Crash: Splinter · `crash_splinter` | Similar to `shatter_line` | Give this version one narrow lane that pierces. Use split planes and suspended fracture fragments. |
| Aftershock Fists · `item_crash_aftershock_fists` | Borrowed `burning_earth_dance` | Keep its burst timing and replace the donor silhouette. Use split planes and suspended fracture fragments. |
| Bracer Break · `item_crash_bracer_break` | Similar to `crash` | Give this version a slower hit that pierces a short line. Use split planes and suspended fracture fragments. |
| Breaker's Cross · `item_crash_breakers_cross` | Similar to `crash` | Give this version a close-range two-step strike. Use split planes and suspended fracture fragments. |
| Casting Fracture · `item_crash_casting_fracture` | Similar to `crash` | Give this version a narrow fast hit with one clear contact point. Use split planes and suspended fracture fragments. |
| Complete Fracture · `item_crash_complete_fracture` | Similar to `crash` | Give this version a slower hit that pierces a short line. Use split planes and suspended fracture fragments. |
| Faultline Punch · `item_crash_faultline_punch` | Similar to `crash` | Give this version a close-range two-step strike. Use split planes and suspended fracture fragments. |
| Fracture Echo · `item_crash_fracture_echo` | Similar to `crash` | Give this version a narrow fast hit with one clear contact point. Use split planes and suspended fracture fragments. |
| Hairline Fracture · `item_crash_hairline_fracture` | Similar to `crash` | Give this version a slower hit that pierces a short line. Use split planes and suspended fracture fragments. |
| Impact Knuckle · `item_crash_impact_knuckle` | Similar to `crash` | Give this version a close-range two-step strike. Use split planes and suspended fracture fragments. |
| Magic Rebound · `item_crash_magic_rebound` | Similar to `crash` | Give this version a narrow fast hit with one clear contact point. Use split planes and suspended fracture fragments. |
| Maul Crash · `item_crash_maul_crash` | Similar to `crash` | Give this version a slower hit that pierces a short line. Use split planes and suspended fracture fragments. |
| Wardbreaker Crash · `item_crash_wardbreaker_crash` | Borrowed `iron_dragon_scales`, Similar to `crash_shockwall` | Give this version a timed melee counter with a visible expiry. Use split planes and suspended fracture fragments. |
| Crash: Buckle · `pool_b_crash_buckle` | Borrowed `high_speed_rush` | Keep its dash timing and replace the donor silhouette. Use split planes and suspended fracture fragments. |
| Crash: Fault Line · `pool_b_crash_fault_line` | Borrowed `fire_god_scythe` | Keep its strike timing and replace the donor silhouette. Use split planes and suspended fracture fragments. |
| Crash: Rebound Fracture · `pool_b_crash_rebound_fracture` | Borrowed `god_slayer_ball` | Keep its projectile timing and replace the donor silhouette. Use split planes and suspended fracture fragments. |
| Crash: Shard Screen · `pool_b_crash_shard_screen` | Borrowed `iron_dragon_scales`, Similar to `crash_shockwall` | Give this version a short aura that cuts projectile damage. Use split planes and suspended fracture fragments. |
| Crash: Split Horizon · `pool_b_crash_split_horizon` | Similar to `crash_fist` | Give this version a retreat with a visible endpoint. Use split planes and suspended fracture fragments. |
| Crash: Thousand Splinters · `pool_b_crash_thousand_splinters` | Borrowed `god_slayer_burst` | Keep its burst timing and replace the donor silhouette. Use split planes and suspended fracture fragments. |
| Crash: Wedge Blow · `pool_b_crash_wedge_blow` | Borrowed `dragon_fist` | Keep its strike timing and replace the donor silhouette. Use split planes and suspended fracture fragments. |
| Shatter Line · `shatter_line` | Similar to `crash_splinter` | Give this version one narrow lane that pierces. Use split planes and suspended fracture fragments. |

### `demon`

146 spells. poke 21, burst 16, area 16, control 9, defence 18, movement 21, setup 43, finisher 2, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Abyss Flare · `abyss_flare` | Borrowed `heavens_wheel_circle_sword`, Similar to `pool_b_evil_orb` | Give this version a narrow fast hit with one clear contact point. Use violet-black horns, claws and dark flame. |
| Satan Soul: Alegria · `alegria_full` | Similar to `gargoyle_full` | Give this version a brief support zone with a clear boundary. Use violet-black horns, claws and dark flame. |
| Alegria: Final Laugh · `alegria_full_final_laugh` | Borrowed `lion_brilliance`, Similar to `gorgon_full_petrify_wave` | Give this version a delayed tight burst with a ground tell. Use violet-black horns, claws and dark flame. |
| Alegria: Glee Bomb · `alegria_full_glee_bomb` | Borrowed `wool_bomb`, Similar to `sitri_full_inferno_pillar` | Give this version a brief support zone with a clear boundary. Use violet-black horns, claws and dark flame. |
| Alegria: Jester's Dance · `alegria_full_jester_s_dance` | Borrowed `regulus_impact`, Similar to `halphas_full_eclipse_talon` | Give this version a short lateral escape. Use violet-black horns, claws and dark flame. |
| Alegria: Laughing Chains · `alegria_laughing_chains` | Borrowed `card_lovers`, Similar to `gorgon_full_coil_crush` | Give this version a wider slow zone with no direct hold. Use violet-black horns, claws and dark flame. |
| Alegria: Mirth Shield · `alegria_mirth_shield` | Borrowed `dark_ecriture_reflection`, Similar to `gargoyle_full_statue_guard` | Give this version a timed melee counter with a visible expiry. Use violet-black horns, claws and dark flame. |
| Alegria: Joy Burst · `alegria_partial` | Similar to `gargoyle_partial` | Give this version a delayed follow-up on the aimed point. Use violet-black horns, claws and dark flame. |
| Banshee: Chill Mist · `banshee_chill_mist` | Borrowed `wool_bomb` | Keep its delayed burst timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Banshee Soul · `banshee_full` | Similar to `gargoyle_full` | Give this version a brief support zone with a clear boundary. Use violet-black horns, claws and dark flame. |
| Banshee: Mourning Rain · `banshee_full_mourning_rain` | Borrowed `maguilty_rays` | Keep its rain timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Banshee: Pale Bind · `banshee_full_pale_bind` | Borrowed `card_lovers` | Keep its bind timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Banshee: Spirit Veil · `banshee_full_spirit_veil` | Borrowed `storm_mail`, Similar to `goblin_full_tough_hide` | Give this version a frontal ward with two hits. Use violet-black horns, claws and dark flame. |
| Banshee Soul (Partial) · `banshee_partial` | Similar to `kobold_partial` | Give this version a visible mark for the next close strike. Use violet-black horns, claws and dark flame. |
| Banshee: Wail · `banshee_wail` | Borrowed `lion_brilliance`, Similar to `ghoul_full_dread_gaze` | Give this version an immediate wide sweep with reduced single-target damage. Use violet-black horns, claws and dark flame. |
| Dark Pulse · `dark_pulse` | Borrowed `sacred_song` | Keep its burst timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Darkness Stream · `darkness_stream` | Similar to `pool_b_nightwing_shear` | Give this version a ring with warning at its outer edge. Use violet-black horns, claws and dark flame. |
| Demon Wall · `demon_wall` | Borrowed `mist_veil` | Keep its shield timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Demonic Chains · `demonic_chains` | Borrowed `dark_ecriture_fear` | Keep its bind timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Eclipse Dive · `eclipse_dive` | Borrowed `rock_avalanche` | Keep its burst timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Gargoyle: Dive Crash · `gargoyle_dive_crash` | Borrowed `wool_bomb`, Similar to `gorgon_full_snake_pit` | Give this version a brief support zone with a clear boundary. Use violet-black horns, claws and dark flame. |
| Gargoyle Soul · `gargoyle_full` | Similar to `alegria_full` | Give this version a delayed follow-up on the aimed point. Use violet-black horns, claws and dark flame. |
| Gargoyle: Granite Fist · `gargoyle_full_granite_fist` | Borrowed `regulus_impact`, Similar to `halphas_full_eclipse_talon` | Give this version a forward step with a soft landing push. Use violet-black horns, claws and dark flame. |
| Gargoyle: Rubble Storm · `gargoyle_full_rubble_storm` | Borrowed `maguilty_rays` | Keep its rain timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Gargoyle: Spire Drop · `gargoyle_full_spire_drop` | Borrowed `wool_bomb`, Similar to `kobold_full_mine_blast` | Give this version a delayed follow-up on the aimed point. Use violet-black horns, claws and dark flame. |
| Gargoyle: Statue Guard · `gargoyle_full_statue_guard` | Borrowed `dark_ecriture_reflection`, Similar to `alegria_mirth_shield` | Give this version a short aura that cuts projectile damage. Use violet-black horns, claws and dark flame. |
| Gargoyle: Stone Skin · `gargoyle_partial` | Similar to `alegria_partial` | Give this version a brief support zone with a clear boundary. Use violet-black horns, claws and dark flame. |
| Ghoul: Chill Claw · `ghoul_chill_claw` | Borrowed `regulus_impact`, Similar to `ghoul_full_crypt_swipe` | Give this version a short lateral escape. Use violet-black horns, claws and dark flame. |
| Ghoul Soul · `ghoul_full` | Similar to `banshee_full` | Give this version a visible mark for the next close strike. Use violet-black horns, claws and dark flame. |
| Ghoul: Bone Toss · `ghoul_full_bone_toss` | Borrowed `heavens_wheel_sword_storm`, Similar to `goblin_full_pack_rush` | Give this version a close-range two-step strike. Use violet-black horns, claws and dark flame. |
| Ghoul: Crypt Swipe · `ghoul_full_crypt_swipe` | Borrowed `regulus_impact`, Similar to `ghoul_chill_claw` | Give this version a short lateral escape. Use violet-black horns, claws and dark flame. |
| Ghoul: Dread Gaze · `ghoul_full_dread_gaze` | Borrowed `lion_brilliance`, Similar to `banshee_wail` | Give this version a delayed tight burst with a ground tell. Use violet-black horns, claws and dark flame. |
| Ghoul: Grave Guard · `ghoul_full_grave_guard` | Borrowed `dark_ecriture_reflection`, Similar to `alegria_mirth_shield` | Give this version a timed melee counter with a visible expiry. Use violet-black horns, claws and dark flame. |
| Ghoul Soul (Partial) · `ghoul_partial` | Similar to `goblin_partial` | Give this version a delayed follow-up on the aimed point. Use violet-black horns, claws and dark flame. |
| Goblin Soul · `goblin_full` | Similar to `banshee_full` | Give this version a visible mark for the next close strike. Use violet-black horns, claws and dark flame. |
| Goblin: Club Smash · `goblin_full_club_smash` | Borrowed `regulus_impact`, Similar to `ghoul_chill_claw` | Give this version a retreat with a visible endpoint. Use violet-black horns, claws and dark flame. |
| Goblin: Pack Rush · `goblin_full_pack_rush` | Borrowed `heavens_wheel_sword_storm`, Similar to `ghoul_full_bone_toss` | Give this version a narrow fast hit with one clear contact point. Use violet-black horns, claws and dark flame. |
| Goblin: Scrap Toss · `goblin_full_scrap_toss` | Borrowed `homing_shot`, Similar to `gremlin_spark_pinch` | Give this version a slower hit that pierces a short line. Use violet-black horns, claws and dark flame. |
| Goblin: Tough Hide · `goblin_full_tough_hide` | Borrowed `storm_mail`, Similar to `banshee_full_spirit_veil` | Give this version a timed melee counter with a visible expiry. Use violet-black horns, claws and dark flame. |
| Goblin Soul (Partial) · `goblin_partial` | Similar to `ghoul_partial` | Give this version a delayed follow-up on the aimed point. Use violet-black horns, claws and dark flame. |
| Goblin: Sneak Bite · `goblin_sneak_bite` | Borrowed `regulus_impact`, Similar to `ghoul_chill_claw` | Give this version a forward step with a soft landing push. Use violet-black horns, claws and dark flame. |
| Gorgon Soul · `gorgon_full` | Similar to `alegria_full` | Give this version a brief support zone with a clear boundary. Use violet-black horns, claws and dark flame. |
| Gorgon: Coil Crush · `gorgon_full_coil_crush` | Borrowed `card_lovers`, Similar to `alegria_laughing_chains` | Give this version a short one-target pin. Use violet-black horns, claws and dark flame. |
| Gorgon: Medusa Eye · `gorgon_full_medusa_eye` | Borrowed `photon_slicer` | Keep its lane timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Gorgon: Petrify Wave · `gorgon_full_petrify_wave` | Borrowed `lion_brilliance`, Similar to `alegria_full_final_laugh` | Give this version an immediate wide sweep with reduced single-target damage. Use violet-black horns, claws and dark flame. |
| Gorgon: Snake Pit · `gorgon_full_snake_pit` | Borrowed `wool_bomb`, Similar to `gargoyle_dive_crash` | Give this version a delayed follow-up on the aimed point. Use violet-black horns, claws and dark flame. |
| Gorgon: Stone Gaze · `gorgon_partial` | Similar to `alegria_partial` | Give this version a visible mark for the next close strike. Use violet-black horns, claws and dark flame. |
| Gorgon: Scale Guard · `gorgon_scale_guard` | Borrowed `storm_mail`, Similar to `banshee_full_spirit_veil` | Give this version a timed melee counter with a visible expiry. Use violet-black horns, claws and dark flame. |
| Gorgon: Serpent Hair · `gorgon_serpent_hair` | Borrowed `card_storm`, Similar to `hellhound_full_flame_pack` | Give this version a narrow fast hit with one clear contact point. Use violet-black horns, claws and dark flame. |
| Gremlin Soul · `gremlin_full` | Similar to `banshee_full` | Give this version a visible mark for the next close strike. Use violet-black horns, claws and dark flame. |
| Gremlin: Jinx Bolt · `gremlin_full_jinx_bolt` | Borrowed `homing_shot` | Keep its projectile timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Gremlin: Scuttle · `gremlin_full_scuttle` | Borrowed `storm_mail`, Similar to `kobold_full_stone_pelt` | Give this version a frontal ward with two hits. Use violet-black horns, claws and dark flame. |
| Gremlin: Static Hop · `gremlin_full_static_hop` | Borrowed `regulus_impact`, Similar to `ghoul_chill_claw` | Give this version a forward step with a soft landing push. Use violet-black horns, claws and dark flame. |
| Gremlin: Wire Snap · `gremlin_full_wire_snap` | Borrowed `card_lovers` | Keep its bind timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Gremlin Soul (Partial) · `gremlin_partial` | Similar to `ghoul_partial` | Give this version a delayed follow-up on the aimed point. Use violet-black horns, claws and dark flame. |
| Gremlin: Spark Pinch · `gremlin_spark_pinch` | Borrowed `homing_shot`, Similar to `goblin_full_scrap_toss` | Give this version a slower hit that pierces a short line. Use violet-black horns, claws and dark flame. |
| Satan Soul: Halphas · `halphas_full` | Similar to `alegria_full` | Give this version a brief support zone with a clear boundary. Use violet-black horns, claws and dark flame. |
| Halphas: Abyss Wing · `halphas_full_abyss_wing` | Borrowed `storm_mail` | Keep its aura timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Halphas: Black Gale · `halphas_full_black_gale` | Borrowed `lion_brilliance`, Similar to `sitri_demon_flare` | Give this version a delayed tight burst with a ground tell. Use violet-black horns, claws and dark flame. |
| Halphas: Eclipse Talon · `halphas_full_eclipse_talon` | Borrowed `regulus_impact`, Similar to `alegria_full_jester_s_dance` | Give this version a retreat with a visible endpoint. Use violet-black horns, claws and dark flame. |
| Halphas: Raven Storm · `halphas_full_raven_storm` | Borrowed `card_storm` | Keep its projectile timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Halphas: Night Veil · `halphas_night_veil` | Borrowed `wool_bomb`, Similar to `gargoyle_dive_crash` | Give this version a visible mark for the next close strike. Use violet-black horns, claws and dark flame. |
| Halphas: Dark Feathers · `halphas_partial` | Similar to `alegria_partial` | Give this version a brief support zone with a clear boundary. Use violet-black horns, claws and dark flame. |
| Halphas: Shadow Dive · `halphas_shadow_dive` | Borrowed `regulus_impact`, Similar to `alegria_full_jester_s_dance` | Give this version a short lateral escape. Use violet-black horns, claws and dark flame. |
| Hell Lance · `hell_lance` | Borrowed `falcon_heavenward`, Similar to `pool_b_fiend_step` | Give this version a forward step with a soft landing push. Use violet-black horns, claws and dark flame. |
| Hellhound Soul · `hellhound_full` | Similar to `alegria_full` | Give this version a brief support zone with a clear boundary. Use violet-black horns, claws and dark flame. |
| Hellhound: Cinder Maw · `hellhound_full_cinder_maw` | Borrowed `regulus_impact`, Similar to `gargoyle_full_granite_fist` | Give this version a short lateral escape. Use violet-black horns, claws and dark flame. |
| Hellhound: Ember Trail · `hellhound_full_ember_trail` | Borrowed `photon_slicer` | Keep its lane timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Hellhound: Flame Pack · `hellhound_full_flame_pack` | Borrowed `card_storm`, Similar to `gorgon_serpent_hair` | Give this version a close-range two-step strike. Use violet-black horns, claws and dark flame. |
| Hellhound: Hunt · `hellhound_full_hunt` | Borrowed `storm_mail`, Similar to `kobold_full_stone_pelt` | Give this version a frontal ward with two hits. Use violet-black horns, claws and dark flame. |
| Hellhound: Howl · `hellhound_howl` | Borrowed `lion_brilliance`, Similar to `alegria_full_final_laugh` | Give this version a delayed tight burst with a ground tell. Use violet-black horns, claws and dark flame. |
| Hellhound: Fire Bite · `hellhound_partial` | Similar to `alegria_partial` | Give this version a brief support zone with a clear boundary. Use violet-black horns, claws and dark flame. |
| Imp Soul · `imp_full` | Similar to `alegria_full` | Give this version a delayed follow-up on the aimed point. Use violet-black horns, claws and dark flame. |
| Imp: Hex Bolt · `imp_full_hex_bolt` | Borrowed `homing_shot` | Keep its projectile timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Imp: Mischief Swarm · `imp_full_mischief_swarm` | Borrowed `card_storm`, Similar to `sitri_full_crimson_wings` | Give this version a close-range two-step strike. Use violet-black horns, claws and dark flame. |
| Imp: Pitchfork Rush · `imp_full_pitchfork_rush` | Borrowed `regulus_impact`, Similar to `shade_full_dusk_step` | Give this version a short lateral escape. Use violet-black horns, claws and dark flame. |
| Imp: Prank Blast · `imp_full_prank_blast` | Borrowed `lion_brilliance`, Similar to `alegria_full_final_laugh` | Give this version a delayed tight burst with a ground tell. Use violet-black horns, claws and dark flame. |
| Imp: Claw Swipe · `imp_partial` | Similar to `alegria_partial` | Give this version a brief support zone with a clear boundary. Use violet-black horns, claws and dark flame. |
| Imp: Spark Hop · `imp_spark_hop` | Borrowed `regulus_impact`, Similar to `gargoyle_full_granite_fist` | Give this version a short lateral escape. Use violet-black horns, claws and dark flame. |
| Kobold Soul · `kobold_full` | Similar to `banshee_full` | Give this version a visible mark for the next close strike. Use violet-black horns, claws and dark flame. |
| Kobold: Mine Blast · `kobold_full_mine_blast` | Borrowed `wool_bomb`, Similar to `gargoyle_full_spire_drop` | Give this version a delayed follow-up on the aimed point. Use violet-black horns, claws and dark flame. |
| Kobold: Pick Strike · `kobold_full_pick_strike` | Borrowed `photon_slicer` | Keep its lane timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Kobold: Stone Pelt · `kobold_full_stone_pelt` | Borrowed `storm_mail`, Similar to `gremlin_full_scuttle` | Give this version a timed melee counter with a visible expiry. Use violet-black horns, claws and dark flame. |
| Kobold Soul (Partial) · `kobold_partial` | Similar to `banshee_partial` | Give this version a delayed follow-up on the aimed point. Use violet-black horns, claws and dark flame. |
| Kobold: Torch Swipe · `kobold_torch_swipe` | Borrowed `regulus_impact`, Similar to `ghoul_chill_claw` | Give this version a forward step with a soft landing push. Use violet-black horns, claws and dark flame. |
| Kobold: Tunnel Hop · `kobold_tunnel_hop` | Borrowed `lion_brilliance`, Similar to `sprite_full_night_swirl` | Give this version an immediate wide sweep with reduced single-target damage. Use violet-black horns, claws and dark flame. |
| Mephit: Ash Hop · `mephit_ash_hop` | Borrowed `regulus_impact` | Keep its dash timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Mephit: Cinder Spit · `mephit_cinder_spit` | Borrowed `homing_shot`, Similar to `goblin_full_scrap_toss` | Give this version a slower hit that pierces a short line. Use violet-black horns, claws and dark flame. |
| Mephit Soul · `mephit_full` | Similar to `banshee_full` | Give this version a brief support zone with a clear boundary. Use violet-black horns, claws and dark flame. |
| Mephit: Brimstone Guard · `mephit_full_brimstone_guard` | Borrowed `dark_ecriture_reflection`, Similar to `ghoul_full_grave_guard` | Give this version a frontal ward with two hits. Use violet-black horns, claws and dark flame. |
| Mephit: Ember Dash · `mephit_full_ember_dash` | Borrowed `regulus_impact`, Similar to `ghoul_chill_claw` | Give this version a forward step with a soft landing push. Use violet-black horns, claws and dark flame. |
| Mephit: Smoke Burst · `mephit_full_smoke_burst` | Borrowed `lion_brilliance`, Similar to `banshee_wail` | Give this version an immediate wide sweep with reduced single-target damage. Use violet-black horns, claws and dark flame. |
| Mephit: Soot Volley · `mephit_full_soot_volley` | Borrowed `heavens_wheel_sword_storm`, Similar to `ghoul_full_bone_toss` | Give this version a narrow fast hit with one clear contact point. Use violet-black horns, claws and dark flame. |
| Mephit Soul (Partial) · `mephit_partial` | Similar to `banshee_partial` | Give this version a visible mark for the next close strike. Use violet-black horns, claws and dark flame. |
| Black Crucible · `pool_b_black_crucible` | Borrowed `rock_avalanche` | Keep its delayed burst timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Evil Orb · `pool_b_evil_orb` | Borrowed `heavens_wheel_circle_sword`, Similar to `abyss_flare` | Give this version a slower hit that pierces a short line. Use violet-black horns, claws and dark flame. |
| Evil Shower · `pool_b_evil_shower` | Borrowed `purple_rain` | Keep its projectile timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Explosion Punch · `pool_b_explosion_punch` | Borrowed `giant_fist` | Keep its strike timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Fiend Step · `pool_b_fiend_step` | Borrowed `falcon_heavenward`, Similar to `hell_lance` | Give this version a forward step with a soft landing push. Use violet-black horns, claws and dark flame. |
| Hellbrand Tether · `pool_b_hellbrand_tether` | Borrowed `human_possession` | Keep its bind timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Nightwing Shear · `pool_b_nightwing_shear` | Similar to `darkness_stream` | Give this version one narrow lane that pierces. Use violet-black horns, claws and dark flame. |
| Satan Grip · `satan_grip` | Borrowed `human_possession` | Keep its bind timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Shade: Fade · `shade_fade` | Borrowed `storm_mail`, Similar to `banshee_full_spirit_veil` | Give this version a frontal ward with two hits. Use violet-black horns, claws and dark flame. |
| Shade Soul · `shade_full` | Similar to `alegria_full` | Give this version a visible mark for the next close strike. Use violet-black horns, claws and dark flame. |
| Shade: Black Mist · `shade_full_black_mist` | Borrowed `wool_bomb`, Similar to `gargoyle_dive_crash` | Give this version a brief support zone with a clear boundary. Use violet-black horns, claws and dark flame. |
| Shade: Dusk Step · `shade_full_dusk_step` | Borrowed `regulus_impact`, Similar to `imp_full_pitchfork_rush` | Give this version a short lateral escape. Use violet-black horns, claws and dark flame. |
| Shade: Night Hands · `shade_full_night_hands` | Borrowed `card_lovers` | Keep its bind timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Shade: Shadow Grab · `shade_partial` | Similar to `alegria_partial` | Give this version a delayed follow-up on the aimed point. Use violet-black horns, claws and dark flame. |
| Shadow Claw · `shadow_claw` | Similar to `darkness_stream` | Give this version a ring with warning at its outer edge. Use violet-black horns, claws and dark flame. |
| Sitri: Blaze Guard · `sitri_blaze_guard` | Borrowed `storm_mail`, Similar to `banshee_full_spirit_veil` | Give this version a timed melee counter with a visible expiry. Use violet-black horns, claws and dark flame. |
| Sitri: Demon Flare · `sitri_demon_flare` | Borrowed `lion_brilliance`, Similar to `halphas_full_black_gale` | Give this version a small close-range knockback pulse. Use violet-black horns, claws and dark flame. |
| Satan Soul: Sitri · `sitri_full` | Similar to `alegria_full` | Give this version a visible mark for the next close strike. Use violet-black horns, claws and dark flame. |
| Sitri: Crimson Wings · `sitri_full_crimson_wings` | Borrowed `card_storm`, Similar to `imp_full_mischief_swarm` | Give this version a close-range two-step strike. Use violet-black horns, claws and dark flame. |
| Sitri: Hellfire Rush · `sitri_full_hellfire_rush` | Borrowed `regulus_impact`, Similar to `alegria_full_jester_s_dance` | Give this version a forward step with a soft landing push. Use violet-black horns, claws and dark flame. |
| Sitri: Inferno Pillar · `sitri_full_inferno_pillar` | Borrowed `wool_bomb`, Similar to `alegria_full_glee_bomb` | Give this version a brief support zone with a clear boundary. Use violet-black horns, claws and dark flame. |
| Dark Sprite: Blink Step · `sprite_blink_step` | Borrowed `storm_mail`, Similar to `banshee_full_spirit_veil` | Give this version a timed melee counter with a visible expiry. Use violet-black horns, claws and dark flame. |
| Dark Sprite Soul · `sprite_full` | Similar to `banshee_full` | Give this version a delayed follow-up on the aimed point. Use violet-black horns, claws and dark flame. |
| Dark Sprite: Gloom Lock · `sprite_full_gloom_lock` | Borrowed `target_lock` | Keep its projectile timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Dark Sprite: Night Swirl · `sprite_full_night_swirl` | Borrowed `lion_brilliance`, Similar to `kobold_tunnel_hop` | Give this version an immediate wide sweep with reduced single-target damage. Use violet-black horns, claws and dark flame. |
| Dark Sprite: Shadow Ward · `sprite_full_shadow_ward` | Borrowed `dark_ecriture_reflection`, Similar to `ghoul_full_grave_guard` | Give this version a frontal ward with two hits. Use violet-black horns, claws and dark flame. |
| Dark Sprite: Thorn Volley · `sprite_full_thorn_volley` | Borrowed `heavens_wheel_sword_storm` | Keep its projectile timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Dark Sprite: Needle · `sprite_needle` | Borrowed `rifle_pierce_shot` | Keep its lane timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Dark Sprite Soul (Partial) · `sprite_partial` | Similar to `banshee_partial` | Give this version a delayed follow-up on the aimed point. Use violet-black horns, claws and dark flame. |
| Wisp Soul · `wisp_full` | Similar to `banshee_full` | Give this version a visible mark for the next close strike. Use violet-black horns, claws and dark flame. |
| Wisp: Drift Veil · `wisp_full_drift_veil` | Borrowed `storm_mail`, Similar to `banshee_full_spirit_veil` | Give this version a timed melee counter with a visible expiry. Use violet-black horns, claws and dark flame. |
| Wisp: Dusk Flare · `wisp_full_dusk_flare` | Borrowed `wool_bomb` | Keep its delayed burst timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Wisp: Ghost Bolt · `wisp_full_ghost_bolt` | Borrowed `target_lock` | Keep its projectile timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Wisp: Lantern Ring · `wisp_full_lantern_ring` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use violet-black horns, claws and dark flame. |
| Wisp: Pale Flame · `wisp_pale_flame` | Borrowed `homing_shot`, Similar to `goblin_full_scrap_toss` | Give this version a narrow fast hit with one clear contact point. Use violet-black horns, claws and dark flame. |
| Wisp Soul (Partial) · `wisp_partial` | Similar to `ghoul_partial` | Give this version a visible mark for the next close strike. Use violet-black horns, claws and dark flame. |

### `earth`

34 spells. poke 17, burst 11, area 0, control 1, defence 2, movement 2, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Boulder Throw · `boulder_throw` | Borrowed `blue_fire`, Similar to `item_earth_stonefall_verse` | Give this version a narrow fast hit with one clear contact point. Use stone plates with angular fractures and dust. |
| Iron Rock Fist · `iron_rock_fist` | Similar to `item_earth_basalt_litany` | Give this version a slower hit that pierces a short line. Use stone plates with angular fractures and dust. |
| Iron Rock Powder Explosion · `iron_rock_powder_explosion` | Borrowed `heavens_wheel_circle_sword`, Similar to `item_earth_quarry_shock` | Give this version a close-range two-step strike. Use stone plates with angular fractures and dust. |
| Iron Rock Spikes · `iron_rock_spikes` | Similar to `item_earth_last_bead` | Give this version a narrow fast hit with one clear contact point. Use stone plates with angular fractures and dust. |
| Iron Rock Wall: Continuous Formation · `iron_rock_wall_continuous_formation` | Borrowed `mist_veil`, Similar to `item_earth_earthen_sanctuary` | Give this version an immediate wide sweep with reduced single-target damage. Use stone plates with angular fractures and dust. |
| Basalt Litany · `item_earth_basalt_litany` | Similar to `iron_rock_fist` | Give this version a narrow fast hit with one clear contact point. Use stone plates with angular fractures and dust. |
| Bead Circle · `item_earth_bead_circle` | Similar to `rock_avalanche` | Give this version a delayed tight burst with a ground tell. Use stone plates with angular fractures and dust. |
| Earthen Sanctuary · `item_earth_earthen_sanctuary` | Borrowed `mist_veil`, Similar to `iron_rock_wall_continuous_formation` | Give this version an immediate wide sweep with reduced single-target damage. Use stone plates with angular fractures and dust. |
| Granite Flick · `item_earth_granite_flick` | Borrowed `blue_fire` | Keep its projectile timing and replace the donor silhouette. Use stone plates with angular fractures and dust. |
| Iron Bead Barrage · `item_earth_iron_bead_barrage` | Borrowed `beast_arm_bear`, Similar to `pool_b_basalt_half_dome` | Give this version a delayed tight burst with a ground tell. Use stone plates with angular fractures and dust. |
| Last Bead · `item_earth_last_bead` | Similar to `iron_rock_spikes` | Give this version a close-range two-step strike. Use stone plates with angular fractures and dust. |
| Mason's Tap · `item_earth_masons_tap` | Similar to `iron_rock_fist` | Give this version a narrow fast hit with one clear contact point. Use stone plates with angular fractures and dust. |
| Quarry Shock · `item_earth_quarry_shock` | Borrowed `heavens_wheel_circle_sword`, Similar to `iron_rock_powder_explosion` | Give this version a close-range two-step strike. Use stone plates with angular fractures and dust. |
| Slate Shards · `item_earth_slate_shards` | Similar to `iron_rock_spikes` | Give this version a narrow fast hit with one clear contact point. Use stone plates with angular fractures and dust. |
| Stonefall Verse · `item_earth_stonefall_verse` | Borrowed `blue_fire`, Similar to `boulder_throw` | Give this version a slower hit that pierces a short line. Use stone plates with angular fractures and dust. |
| Basalt Enclosure · `pool_b_basalt_enclosure` | Borrowed `beast_arm_bear` | Keep its wall timing and replace the donor silhouette. Use stone plates with angular fractures and dust. |
| Basalt Half-Dome · `pool_b_basalt_half_dome` | Borrowed `beast_arm_bear`, Similar to `item_earth_iron_bead_barrage` | Give this version an immediate wide sweep with reduced single-target damage. Use stone plates with angular fractures and dust. |
| Bedrock Stamp · `pool_b_bedrock_stamp` | Borrowed `magic_wind_palm` | Keep its burst timing and replace the donor silhouette. Use stone plates with angular fractures and dust. |
| Boulder Coil · `pool_b_boulder_coil` | Similar to `iron_rock_fist` | Give this version a slower hit that pierces a short line. Use stone plates with angular fractures and dust. |
| Falling Slabs · `pool_b_falling_slabs` | Borrowed `heavens_wheel_circle_sword`, Similar to `iron_rock_powder_explosion` | Give this version a close-range two-step strike. Use stone plates with angular fractures and dust. |
| Gravel Bolt · `pool_b_gravel_bolt` | Borrowed `blue_fire`, Similar to `boulder_throw` | Give this version a narrow fast hit with one clear contact point. Use stone plates with angular fractures and dust. |
| Shale Screen · `pool_b_shale_screen` | Borrowed `mist_veil`, Similar to `iron_rock_wall_continuous_formation` | Give this version a delayed tight burst with a ground tell. Use stone plates with angular fractures and dust. |
| Stone Rib · `pool_b_stone_rib` | Similar to `iron_rock_fist` | Give this version a close-range two-step strike. Use stone plates with angular fractures and dust. |
| Quicksand Grip · `quicksand_grip` | Borrowed `human_possession` | Keep its bind timing and replace the donor silhouette. Use stone plates with angular fractures and dust. |
| Rock Avalanche · `rock_avalanche` | Similar to `item_earth_bead_circle` | Give this version a delayed tight burst with a ground tell. Use stone plates with angular fractures and dust. |
| Rock Mountain · `rock_mountain` | Borrowed `beast_arm_bear`, Similar to `item_earth_iron_bead_barrage` | Give this version an immediate wide sweep with reduced single-target damage. Use stone plates with angular fractures and dust. |
| Rumbling Mt. Fuji · `rumbling_mt_fuji` | Similar to `item_earth_bead_circle` | Give this version a small close-range knockback pulse. Use stone plates with angular fractures and dust. |
| Supreme King Rock Crush · `supreme_king_rock_crush` | Borrowed `spark_shot` | Keep its burst timing and replace the donor silhouette. Use stone plates with angular fractures and dust. |
| Talus · `talus` | Similar to `iron_rock_fist` | Give this version a close-range two-step strike. Use stone plates with angular fractures and dust. |

### `edolas_staves`

34 spells. poke 13, burst 7, area 5, control 3, defence 0, movement 2, setup 3, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Five Layered Magic Circle: Sacred Song · `five_layered_sacred_song` | Similar to `item_edolas_staves_spiral_array` | Give this version a delayed tight burst with a ground tell. Use stacked staff circles and lavender lacrima motes. |
| Ground Shattering Wave · `ground_shattering_wave` | Similar to `item_edolas_staves_mirage_pulse` | Give this version a close-range two-step strike. Use stacked staff circles and lavender lacrima motes. |
| Illusion Magic · `illusion_magic` | Borrowed `human_possession`, Similar to `pool_b_staff_counterspin` | Give this version a short one-target pin. Use stacked staff circles and lavender lacrima motes. |
| Array Overload · `item_edolas_staves_array_overload` | Borrowed `snow_dragon`, Similar to `item_edolas_staves_resonant_chord` | Give this version a ring with warning at its outer edge. Use stacked staff circles and lavender lacrima motes. |
| Circle Intercept · `item_edolas_staves_circle_intercept` | Borrowed `gravity_meteor`, Similar to `pool_b_four_layered_magic_circle_split_wave` | Give this version a brief support zone with a clear boundary. Use stacked staff circles and lavender lacrima motes. |
| False Horizon · `item_edolas_staves_false_horizon` | Borrowed `ice_lance`, Similar to `item_edolas_staves_fork_pulse` | Give this version a narrow fast hit with one clear contact point. Use stacked staff circles and lavender lacrima motes. |
| Fork Pulse · `item_edolas_staves_fork_pulse` | Borrowed `ice_lance`, Similar to `item_edolas_staves_false_horizon` | Give this version a close-range two-step strike. Use stacked staff circles and lavender lacrima motes. |
| Lacrima Choir · `item_edolas_staves_lacrima_choir` | Borrowed `ice_lance`, Similar to `item_edolas_staves_false_horizon` | Give this version a narrow fast hit with one clear contact point. Use stacked staff circles and lavender lacrima motes. |
| Linked Circles · `item_edolas_staves_linked_circles` | Borrowed `storm_bringer`, Similar to `pool_b_six_layered_magic_circle_crown_array` | Give this version a slower hit that pierces a short line. Use stacked staff circles and lavender lacrima motes. |
| Mirage Pulse · `item_edolas_staves_mirage_pulse` | Similar to `ground_shattering_wave` | Give this version a close-range two-step strike. Use stacked staff circles and lavender lacrima motes. |
| Reed Pulse · `item_edolas_staves_reed_pulse` | Similar to `ground_shattering_wave` | Give this version a narrow fast hit with one clear contact point. Use stacked staff circles and lavender lacrima motes. |
| Resonant Chord · `item_edolas_staves_resonant_chord` | Borrowed `snow_dragon`, Similar to `item_edolas_staves_array_overload` | Give this version a ring with warning at its outer edge. Use stacked staff circles and lavender lacrima motes. |
| Spiral Array · `item_edolas_staves_spiral_array` | Similar to `five_layered_sacred_song` | Give this version an immediate wide sweep with reduced single-target damage. Use stacked staff circles and lavender lacrima motes. |
| Twin Resonance · `item_edolas_staves_twin_resonance` | Borrowed `snow_dragon` | Keep its lane timing and replace the donor silhouette. Use stacked staff circles and lavender lacrima motes. |
| Mist Veil · `mist_veil` | Similar to `pool_b_two_layered_magic_circle_prism_screen` | Give this version a delayed tight burst with a ground tell. Use stacked staff circles and lavender lacrima motes. |
| Four-Layered Magic Circle: Split Wave · `pool_b_four_layered_magic_circle_split_wave` | Borrowed `gravity_meteor`, Similar to `item_edolas_staves_circle_intercept` | Give this version a delayed follow-up on the aimed point. Use stacked staff circles and lavender lacrima motes. |
| Lacrima Crescent · `pool_b_lacrima_crescent` | Borrowed `snow_dragon`, Similar to `item_edolas_staves_array_overload` | Give this version a ring with warning at its outer edge. Use stacked staff circles and lavender lacrima motes. |
| Mirage Needle · `pool_b_mirage_needle` | Borrowed `ice_lance`, Similar to `item_edolas_staves_false_horizon` | Give this version a close-range two-step strike. Use stacked staff circles and lavender lacrima motes. |
| Six-Layered Magic Circle: Crown Array · `pool_b_six_layered_magic_circle_crown_array` | Borrowed `storm_bringer`, Similar to `item_edolas_staves_linked_circles` | Give this version a narrow fast hit with one clear contact point. Use stacked staff circles and lavender lacrima motes. |
| Staff Counterspin · `pool_b_staff_counterspin` | Borrowed `human_possession`, Similar to `illusion_magic` | Give this version a wider slow zone with no direct hold. Use stacked staff circles and lavender lacrima motes. |
| Staffstorm · `pool_b_staffstorm` | Similar to `skyscraper` | Give this version an immediate wide sweep with reduced single-target damage. Use stacked staff circles and lavender lacrima motes. |
| Two-Layered Magic Circle: Prism Screen · `pool_b_two_layered_magic_circle_prism_screen` | Similar to `mist_veil` | Give this version a small close-range knockback pulse. Use stacked staff circles and lavender lacrima motes. |
| Purple Fog · `purple_fog` | Borrowed `gravity_meteor`, Similar to `item_edolas_staves_circle_intercept` | Give this version a visible mark for the next close strike. Use stacked staff circles and lavender lacrima motes. |
| Seven-Layered Seal · `seven_layered_seal` | Borrowed `ice_lance`, Similar to `item_edolas_staves_false_horizon` | Give this version a close-range two-step strike. Use stacked staff circles and lavender lacrima motes. |
| Sky Pillar · `sky_pillar` | Borrowed `storm_bringer`, Similar to `item_edolas_staves_linked_circles` | Give this version a narrow fast hit with one clear contact point. Use stacked staff circles and lavender lacrima motes. |
| Skyscraper · `skyscraper` | Similar to `pool_b_staffstorm` | Give this version a delayed tight burst with a ground tell. Use stacked staff circles and lavender lacrima motes. |
| Sleep Magic · `sleep_magic` | Borrowed `dark_ecriture_fear` | Keep its bind timing and replace the donor silhouette. Use stacked staff circles and lavender lacrima motes. |
| Staff Sweep · `staff_sweep` | Similar to `pool_b_staffstorm` | Give this version a delayed tight burst with a ground tell. Use stacked staff circles and lavender lacrima motes. |
| Staff Volley · `staff_volley` | Borrowed `giant_palm` | Keep its strike timing and replace the donor silhouette. Use stacked staff circles and lavender lacrima motes. |
| Three-Layered Magic Circle: Mist Lance · `three_layered_magic_circle_mist_lance` | Borrowed `snow_dragon`, Similar to `item_edolas_staves_array_overload` | Give this version one narrow lane that pierces. Use stacked staff circles and lavender lacrima motes. |

### `fire`

35 spells. poke 22, burst 8, area 0, control 1, defence 1, movement 2, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Blue Fire · `blue_fire` | Similar to `item_fire_iridescent_firewheel` | Give this version a narrow fast hit with one clear contact point. Use violet fire with hot gold cores and ember arcs. |
| Ember Whip · `ember_whip` | Borrowed `giant_fist`, Similar to `item_fire_braziers_last_coal` | Give this version a slower hit that pierces a short line. Use violet fire with hot gold cores and ember arcs. |
| Fire Blast · `fire_blast` | Similar to `item_fire_violet_emberfall` | Give this version a close-range two-step strike. Use violet fire with hot gold cores and ember arcs. |
| Fire Pillar · `fire_pillar` | Borrowed `giant_grip`, Similar to `item_fire_ember_knuckle` | Give this version a narrow fast hit with one clear contact point. Use violet fire with hot gold cores and ember arcs. |
| Firewall Sweep · `firewall_sweep` | Borrowed `mist_veil`, Similar to `item_fire_burner_screen` | Give this version a delayed tight burst with a ground tell. Use violet fire with hot gold cores and ember arcs. |
| Flame Coil · `flame_coil` | Borrowed `human_possession` | Keep its bind timing and replace the donor silhouette. Use violet fire with hot gold cores and ember arcs. |
| Heat Haze · `heat_haze` | Similar to `item_fire_lantern_flare` | Give this version an immediate wide sweep with reduced single-target damage. Use violet fire with hot gold cores and ember arcs. |
| Bellows Punch · `item_fire_bellows_punch` | Similar to `item_fire_cinder_fan` | Give this version a narrow fast hit with one clear contact point. Use violet fire with hot gold cores and ember arcs. |
| Brazier's Last Coal · `item_fire_braziers_last_coal` | Borrowed `giant_fist`, Similar to `ember_whip` | Give this version a slower hit that pierces a short line. Use violet fire with hot gold cores and ember arcs. |
| Burner Screen · `item_fire_burner_screen` | Borrowed `mist_veil`, Similar to `firewall_sweep` | Give this version an immediate wide sweep with reduced single-target damage. Use violet fire with hot gold cores and ember arcs. |
| Cinder Fan · `item_fire_cinder_fan` | Similar to `item_fire_bellows_punch` | Give this version a narrow fast hit with one clear contact point. Use violet fire with hot gold cores and ember arcs. |
| Ember Knuckle · `item_fire_ember_knuckle` | Borrowed `giant_grip`, Similar to `fire_pillar` | Give this version a slower hit that pierces a short line. Use violet fire with hot gold cores and ember arcs. |
| Iridescent Firewheel · `item_fire_iridescent_firewheel` | Similar to `blue_fire` | Give this version a narrow fast hit with one clear contact point. Use violet fire with hot gold cores and ember arcs. |
| Lantern Flare · `item_fire_lantern_flare` | Similar to `heat_haze` | Give this version a delayed tight burst with a ground tell. Use violet fire with hot gold cores and ember arcs. |
| Prismflare · `item_fire_prismflare` | Similar to `purple_net` | Give this version an immediate wide sweep with reduced single-target damage. Use violet fire with hot gold cores and ember arcs. |
| Violet Emberfall · `item_fire_violet_emberfall` | Similar to `fire_blast` | Give this version a narrow fast hit with one clear contact point. Use violet fire with hot gold cores and ember arcs. |
| Violet Furnace · `item_fire_violet_furnace` | Similar to `blue_fire` | Give this version a slower hit that pierces a short line. Use violet fire with hot gold cores and ember arcs. |
| Wicklash · `item_fire_wicklash` | Borrowed `giant_fist`, Similar to `ember_whip` | Give this version a close-range two-step strike. Use violet fire with hot gold cores and ember arcs. |
| Orange Fire · `orange_fire` | Similar to `item_fire_bellows_punch` | Give this version a narrow fast hit with one clear contact point. Use violet fire with hot gold cores and ember arcs. |
| Blue Ember Rake · `pool_b_blue_ember_rake` | Borrowed `giant_fist`, Similar to `ember_whip` | Give this version a slower hit that pierces a short line. Use violet fire with hot gold cores and ember arcs. |
| Cinder Crest · `pool_b_cinder_crest` | Similar to `item_fire_bellows_punch` | Give this version a close-range two-step strike. Use violet fire with hot gold cores and ember arcs. |
| Firebreak Guard · `pool_b_firebreak_guard` | Borrowed `mist_veil` | Keep its aura timing and replace the donor silhouette. Use violet fire with hot gold cores and ember arcs. |
| Furnace Punch · `pool_b_furnace_punch` | Similar to `heat_haze` | Give this version an immediate wide sweep with reduced single-target damage. Use violet fire with hot gold cores and ember arcs. |
| Incandescent Halo · `pool_b_incandescent_halo` | Borrowed `lightning_magic_chain_bolt`, Similar to `searing_brand` | Give this version a narrow fast hit with one clear contact point. Use violet fire with hot gold cores and ember arcs. |
| Violet Wake · `pool_b_violet_wake` | Similar to `item_fire_bellows_punch` | Give this version a slower hit that pierces a short line. Use violet fire with hot gold cores and ember arcs. |
| Wickline · `pool_b_wickline` | Similar to `blue_fire` | Give this version a close-range two-step strike. Use violet fire with hot gold cores and ember arcs. |
| Purple Net · `purple_net` | Similar to `item_fire_prismflare` | Give this version a small close-range knockback pulse. Use violet fire with hot gold cores and ember arcs. |
| Purple Rain · `purple_rain` | Similar to `item_fire_bellows_punch` | Give this version a slower hit that pierces a short line. Use violet fire with hot gold cores and ember arcs. |
| Rainbow Fire: Stink Flame · `rainbow_fire_stink_flame` | Similar to `heat_haze` | Give this version an immediate wide sweep with reduced single-target damage. Use violet fire with hot gold cores and ember arcs. |
| Searing Brand · `searing_brand` | Borrowed `lightning_magic_chain_bolt`, Similar to `pool_b_incandescent_halo` | Give this version a narrow fast hit with one clear contact point. Use violet fire with hot gold cores and ember arcs. |
| Yellow Fire · `yellow_fire` | Similar to `blue_fire` | Give this version a slower hit that pierces a short line. Use violet fire with hot gold cores and ember arcs. |

### `fire_dragon_slayer`

38 spells. poke 16, burst 1, area 7, control 1, defence 0, movement 11, setup 1, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Crimson Lotus: Exploding Flame Blade · `crimson_lotus_exploding_flame_blade` | Borrowed `god_slayer_ball`, Similar to `item_fire_dragon_slayer_burning_backfist` | Give this version a slower hit that pierces a short line. Use orange dragon jaws and a trail of cinders. |
| Crimson Lotus: Fire Dragon's Fist · `crimson_lotus_fire_dragons_fist` | Similar to `item_fire_dragon_slayer_kiln_claw` | Give this version a close-range two-step strike. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Claw · `fire_dragons_claw` | Borrowed `high_speed_rush`, Similar to `fire_dragons_sword_horn` | Give this version a short lateral escape. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Crushing Fang · `fire_dragons_crushing_fang` | Similar to `fire_dragons_wing_attack` | Give this version a ring with warning at its outer edge. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Flame Elbow · `fire_dragons_flame_elbow` | Borrowed `crash_fist`, Similar to `item_fire_dragon_slayer_firewyrm_pounce` | Give this version a retreat with a visible endpoint. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Freestyle · `fire_dragons_freestyle` | Borrowed `photon_slicer`, Similar to `item_fire_dragon_slayer_scarlet_furnace_slash` | Give this version a narrow fast hit with one clear contact point. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Grip Strike · `fire_dragons_grip_strike` | Borrowed `waxwing_flash` | Keep its bind timing and replace the donor silhouette. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Iron Fist · `fire_dragons_iron_fist` | Similar to `item_fire_dragon_slayer_scorchwheel` | Give this version a close-range two-step strike. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Roar · `fire_dragons_roar` | Similar to `lightning_flame_dragons_roar` | Give this version one narrow lane that pierces. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Sword Horn · `fire_dragons_sword_horn` | Borrowed `high_speed_rush`, Similar to `fire_dragons_claw` | Give this version a forward step with a soft landing push. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Wing Attack · `fire_dragons_wing_attack` | Similar to `fire_dragons_crushing_fang` | Give this version a compact two-wave zone. Use orange dragon jaws and a trail of cinders. |
| Hidden Fire Form: Crimson Lotus: Phoenix Blade · `hidden_fire_form_crimson_lotus_phoenix_blade` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_fire_dragon_slayer_dragonfire_cross` | Give this version a slower hit that pierces a short line. Use orange dragon jaws and a trail of cinders. |
| Burning Backfist · `item_fire_dragon_slayer_burning_backfist` | Borrowed `god_slayer_ball`, Similar to `crimson_lotus_exploding_flame_blade` | Give this version a close-range two-step strike. Use orange dragon jaws and a trail of cinders. |
| Dragonfire Cross · `item_fire_dragon_slayer_dragonfire_cross` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `hidden_fire_form_crimson_lotus_phoenix_blade` | Give this version a narrow fast hit with one clear contact point. Use orange dragon jaws and a trail of cinders. |
| Firewyrm Pounce · `item_fire_dragon_slayer_firewyrm_pounce` | Borrowed `crash_fist`, Similar to `fire_dragons_flame_elbow` | Give this version a forward step with a soft landing push. Use orange dragon jaws and a trail of cinders. |
| Flamewing Rush · `item_fire_dragon_slayer_flamewing_rush` | Borrowed `high_speed_rush`, Similar to `fire_dragons_claw` | Give this version a retreat with a visible endpoint. Use orange dragon jaws and a trail of cinders. |
| Flare Fang · `item_fire_dragon_slayer_flare_fang` | Similar to `fire_dragons_crushing_fang` | Give this version one narrow lane that pierces. Use orange dragon jaws and a trail of cinders. |
| Furnace Kicker · `item_fire_dragon_slayer_furnace_kicker` | Borrowed `photon_slicer`, Similar to `pool_b_fire_dragons_blazing_dive` | Give this version a slower hit that pierces a short line. Use orange dragon jaws and a trail of cinders. |
| Kiln Claw · `item_fire_dragon_slayer_kiln_claw` | Similar to `crimson_lotus_fire_dragons_fist` | Give this version a close-range two-step strike. Use orange dragon jaws and a trail of cinders. |
| Ruby Scale Burst · `item_fire_dragon_slayer_ruby_scale_burst` | Similar to `fire_dragons_crushing_fang` | Give this version one narrow lane that pierces. Use orange dragon jaws and a trail of cinders. |
| Scarlet Afterburn · `item_fire_dragon_slayer_scarlet_afterburn` | Similar to `crimson_lotus_fire_dragons_fist` | Give this version a slower hit that pierces a short line. Use orange dragon jaws and a trail of cinders. |
| Scarlet Furnace Slash · `item_fire_dragon_slayer_scarlet_furnace_slash` | Borrowed `photon_slicer`, Similar to `fire_dragons_freestyle` | Give this version a close-range two-step strike. Use orange dragon jaws and a trail of cinders. |
| Scorchwheel · `item_fire_dragon_slayer_scorchwheel` | Similar to `fire_dragons_iron_fist` | Give this version a narrow fast hit with one clear contact point. Use orange dragon jaws and a trail of cinders. |
| Soot Fang · `item_fire_dragon_slayer_soot_fang` | Borrowed `god_slayer_ball` | Keep its projectile timing and replace the donor silhouette. Use orange dragon jaws and a trail of cinders. |
| Lightning Flame Dragon's Crimson Bolt Dive · `lightning_flame_dragons_crimson_bolt_dive` | Borrowed `thunder_palace` | Keep its delayed burst timing and replace the donor silhouette. Use orange dragon jaws and a trail of cinders. |
| Lightning Flame Dragon's Roar · `lightning_flame_dragons_roar` | Similar to `fire_dragons_roar` | Give this version a ring with warning at its outer edge. Use orange dragon jaws and a trail of cinders. |
| Lightning Flame Dragon's Thunder Fist · `lightning_flame_dragons_thunder_fist` | Borrowed `high_speed_rush`, Similar to `fire_dragons_claw` | Give this version a retreat with a visible endpoint. Use orange dragon jaws and a trail of cinders. |
| Crimson Lotus: Caldera Burst · `pool_b_crimson_lotus_caldera_burst` | Borrowed `god_slayer_ball` | Keep its projectile timing and replace the donor silhouette. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Backfist · `pool_b_fire_dragons_backfist` | Borrowed `high_speed_rush`, Similar to `fire_dragons_claw` | Give this version a forward step with a soft landing push. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Blazing Dive · `pool_b_fire_dragons_blazing_dive` | Borrowed `photon_slicer`, Similar to `fire_dragons_freestyle` | Give this version a close-range two-step strike. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Brilliant Flame · `pool_b_fire_dragons_brilliant_flame` | Borrowed `god_slayer_burst` | Keep its burst timing and replace the donor silhouette. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Ember Jaws · `pool_b_fire_dragons_ember_jaws` | Borrowed `high_speed_rush`, Similar to `fire_dragons_claw` | Give this version a forward step with a soft landing push. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Furnace Tail · `pool_b_fire_dragons_furnace_tail` | Similar to `fire_dragons_crushing_fang` | Give this version a compact two-wave zone. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Kiln Breath · `pool_b_fire_dragons_kiln_breath` | Borrowed `crash_fist`, Similar to `fire_dragons_flame_elbow` | Give this version a short lateral escape. Use orange dragon jaws and a trail of cinders. |
| Fire Dragon's Scorch Step · `pool_b_fire_dragons_scorch_step` | Similar to `crimson_lotus_fire_dragons_fist` | Give this version a slower hit that pierces a short line. Use orange dragon jaws and a trail of cinders. |

### `fire_god_slayer`

34 spells. poke 15, burst 5, area 3, control 1, defence 4, movement 5, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Fire God's Black Claw · `fire_gods_black_claw` | Similar to `fire_gods_scythe` | Give this version a narrow fast hit with one clear contact point. Use black flame tongues with hot edges and ash. |
| Fire God's Black Spiral · `fire_gods_black_spiral` | Borrowed `dragon_fist`, Similar to `item_fire_god_slayer_obsidian_pyre` | Give this version a slower hit that pierces a short line. Use black flame tongues with hot edges and ash. |
| Fire God's Burning Fang · `fire_gods_burning_fang` | Borrowed `high_speed_rush`, Similar to `pool_b_fire_gods_black_brand` | Give this version a retreat with a visible endpoint. Use black flame tongues with hot edges and ash. |
| Fire God's Cinder Dive · `fire_gods_cinder_dive` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_fire_god_slayer_crown_of_soot` | Give this version a narrow fast hit with one clear contact point. Use black flame tongues with hot edges and ash. |
| Fire God's Ember Wall · `fire_gods_ember_wall` | Borrowed `iron_dragon_scales`, Similar to `item_fire_god_slayer_black_incense_veil` | Give this version a short aura that cuts projectile damage. Use black flame tongues with hot edges and ash. |
| Fire God's Kagutsuchi · `fire_gods_kagutsuchi` | Similar to `item_fire_god_slayer_sootfall_ring` | Give this version a small close-range knockback pulse. Use black flame tongues with hot edges and ash. |
| Fire God's Pyre Guard · `fire_gods_pyre_guard` | Borrowed `crash_fist` | Keep its aura timing and replace the donor silhouette. Use black flame tongues with hot edges and ash. |
| Fire God's Scythe · `fire_gods_scythe` | Similar to `fire_gods_black_claw` | Give this version a close-range two-step strike. Use black flame tongues with hot edges and ash. |
| Fire God's Supper · `fire_gods_supper` | Similar to `item_fire_god_slayer_shrine_pyre` | Give this version a narrow fast hit with one clear contact point. Use black flame tongues with hot edges and ash. |
| Black Incense Veil · `item_fire_god_slayer_black_incense_veil` | Borrowed `iron_dragon_scales`, Similar to `fire_gods_ember_wall` | Give this version a timed melee counter with a visible expiry. Use black flame tongues with hot edges and ash. |
| Crown of Soot · `item_fire_god_slayer_crown_of_soot` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `fire_gods_cinder_dive` | Give this version a slower hit that pierces a short line. Use black flame tongues with hot edges and ash. |
| Dying Censer · `item_fire_god_slayer_dying_censer` | Similar to `fire_gods_black_claw` | Give this version a close-range two-step strike. Use black flame tongues with hot edges and ash. |
| Incense Pyre · `item_fire_god_slayer_incense_pyre` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `fire_gods_cinder_dive` | Give this version a narrow fast hit with one clear contact point. Use black flame tongues with hot edges and ash. |
| Obsidian Pyre · `item_fire_god_slayer_obsidian_pyre` | Borrowed `dragon_fist`, Similar to `fire_gods_black_spiral` | Give this version a slower hit that pierces a short line. Use black flame tongues with hot edges and ash. |
| Onyx Fang · `item_fire_god_slayer_onyx_fang` | Similar to `fire_gods_black_claw` | Give this version a close-range two-step strike. Use black flame tongues with hot edges and ash. |
| Sable Spark · `item_fire_god_slayer_sable_spark` | Borrowed `dragon_fist`, Similar to `pool_b_fire_gods_obsidian_wake` | Give this version a narrow fast hit with one clear contact point. Use black flame tongues with hot edges and ash. |
| Shrine Pyre · `item_fire_god_slayer_shrine_pyre` | Similar to `fire_gods_supper` | Give this version a slower hit that pierces a short line. Use black flame tongues with hot edges and ash. |
| Sootfall Ring · `item_fire_god_slayer_sootfall_ring` | Similar to `fire_gods_kagutsuchi` | Give this version an immediate wide sweep with reduced single-target damage. Use black flame tongues with hot edges and ash. |
| Toll of Ash · `item_fire_god_slayer_toll_of_ash` | Similar to `fire_gods_black_claw` | Give this version a narrow fast hit with one clear contact point. Use black flame tongues with hot edges and ash. |
| Fire God's Ash Cloak · `pool_b_fire_gods_ash_cloak` | Borrowed `iron_dragon_scales`, Similar to `fire_gods_ember_wall` | Give this version a short aura that cuts projectile damage. Use black flame tongues with hot edges and ash. |
| Fire God's Black Brand · `pool_b_fire_gods_black_brand` | Borrowed `high_speed_rush`, Similar to `fire_gods_burning_fang` | Give this version a retreat with a visible endpoint. Use black flame tongues with hot edges and ash. |
| Fire God's Cauterizing Ring · `pool_b_fire_gods_cauterizing_ring` | Similar to `fire_gods_kagutsuchi` | Give this version a small close-range knockback pulse. Use black flame tongues with hot edges and ash. |
| Fire God's Coalstorm · `pool_b_fire_gods_coalstorm` | Similar to `fire_gods_kagutsuchi` | Give this version a delayed tight burst with a ground tell. Use black flame tongues with hot edges and ash. |
| Fire God's Obsidian Wake · `pool_b_fire_gods_obsidian_wake` | Borrowed `dragon_fist`, Similar to `fire_gods_black_spiral` | Give this version a close-range two-step strike. Use black flame tongues with hot edges and ash. |
| Fire God's Pitchflame Cage · `pool_b_fire_gods_pitchflame_cage` | Borrowed `iron_maiden` | Keep its bind timing and replace the donor silhouette. Use black flame tongues with hot edges and ash. |
| Fire God's Soot Spear · `pool_b_fire_gods_soot_spear` | Borrowed `crash_fist` | Keep its dash timing and replace the donor silhouette. Use black flame tongues with hot edges and ash. |

### `gravity_sword`

34 spells. poke 7, burst 5, area 5, control 3, defence 1, movement 8, setup 4, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| "Anchor" Kata · `anchor_kata` | Borrowed `dark_ecriture_fear`, Similar to `item_gravity_sword_anchored_point` | Give this version a short one-target pin. Use a clean blade arc with compressed purple pressure. |
| "Bind" Kata · `bind_kata` | Borrowed `human_possession` | Keep its bind timing and replace the donor silhouette. Use a clean blade arc with compressed purple pressure. |
| "Crush" Kata · `crush_kata` | Similar to `item_gravity_sword_lodestone_sweep` | Give this version a brief support zone with a clear boundary. Use a clean blade arc with compressed purple pressure. |
| "Flight" Kata · `flight_kata` | Similar to `pool_b_pivot_kata` | Give this version a short lateral escape. Use a clean blade arc with compressed purple pressure. |
| Gravity Well · `gravity_well` | Borrowed `maguilty_lash`, Similar to `item_gravity_sword_archenemy_severed_gravity` | Give this version one narrow lane that pierces. Use a clean blade arc with compressed purple pressure. |
| Heavy Draw · `heavy_draw` | Borrowed `magic_wind_palm`, Similar to `item_gravity_sword_archenemy_falling_crescent` | Give this version a delayed tight burst with a ground tell. Use a clean blade arc with compressed purple pressure. |
| Anchored Point · `item_gravity_sword_anchored_point` | Borrowed `dark_ecriture_fear`, Similar to `anchor_kata` | Give this version a brief interrupt with a narrow tell. Use a clean blade arc with compressed purple pressure. |
| Archenemy: Falling Crescent · `item_gravity_sword_archenemy_falling_crescent` | Borrowed `magic_wind_palm`, Similar to `heavy_draw` | Give this version a delayed tight burst with a ground tell. Use a clean blade arc with compressed purple pressure. |
| Archenemy: Held Horizon · `item_gravity_sword_archenemy_held_horizon` | Borrowed `giant_fist`, Similar to `pool_b_orbit_kata` | Give this version a close-range two-step strike. Use a clean blade arc with compressed purple pressure. |
| Archenemy: Severed Gravity · `item_gravity_sword_archenemy_severed_gravity` | Borrowed `maguilty_lash`, Similar to `gravity_well` | Give this version one narrow lane that pierces. Use a clean blade arc with compressed purple pressure. |
| Downforce Guard · `item_gravity_sword_downforce_guard` | Borrowed `human_possession` | Keep its aura timing and replace the donor silhouette. Use a clean blade arc with compressed purple pressure. |
| Drawn Weight · `item_gravity_sword_drawn_weight` | Borrowed `maguilty_lash`, Similar to `gravity_well` | Give this version a compact two-wave zone. Use a clean blade arc with compressed purple pressure. |
| Falling Edge · `item_gravity_sword_falling_edge` | Borrowed `magic_wind_palm` | Keep its burst timing and replace the donor silhouette. Use a clean blade arc with compressed purple pressure. |
| Lodestone Sweep · `item_gravity_sword_lodestone_sweep` | Similar to `crush_kata` | Give this version a visible mark for the next close strike. Use a clean blade arc with compressed purple pressure. |
| Scabbard Check · `item_gravity_sword_scabbard_check` | Borrowed `giant_fist`, Similar to `pool_b_orbit_kata` | Give this version a close-range two-step strike. Use a clean blade arc with compressed purple pressure. |
| Sealed Draw · `item_gravity_sword_sealed_draw` | Similar to `undrawn_slice_kata` | Give this version a narrow fast hit with one clear contact point. Use a clean blade arc with compressed purple pressure. |
| Weighted Draw · `item_gravity_sword_weighted_draw` | Borrowed `maguilty_lash` | Keep its lane timing and replace the donor silhouette. Use a clean blade arc with compressed purple pressure. |
| "Cleave" Kata · `pool_b_cleave_kata` | Borrowed `direct_line`, Similar to `undrawn_long_sword_style_crawl_kata` | Give this version a retreat with a visible endpoint. Use a clean blade arc with compressed purple pressure. |
| "Fall" Kata · `pool_b_fall_kata` | Borrowed `moon_flash`, Similar to `weightless_step` | Give this version a forward step with a soft landing push. Use a clean blade arc with compressed purple pressure. |
| "Feather" Kata · `pool_b_feather_kata` | Borrowed `maguilty_lash`, Similar to `gravity_well` | Give this version a compact two-wave zone. Use a clean blade arc with compressed purple pressure. |
| "Orbit" Kata · `pool_b_orbit_kata` | Borrowed `giant_fist`, Similar to `item_gravity_sword_archenemy_held_horizon` | Give this version a narrow fast hit with one clear contact point. Use a clean blade arc with compressed purple pressure. |
| "Pivot" Kata · `pool_b_pivot_kata` | Similar to `flight_kata` | Give this version a forward step with a soft landing push. Use a clean blade arc with compressed purple pressure. |
| "Sink" Kata · `pool_b_sink_kata` | Borrowed `magic_wind_palm`, Similar to `heavy_draw` | Give this version an immediate wide sweep with reduced single-target damage. Use a clean blade arc with compressed purple pressure. |
| "Spiral" Kata · `pool_b_spiral_kata` | Similar to `crush_kata` | Give this version a delayed follow-up on the aimed point. Use a clean blade arc with compressed purple pressure. |
| "Rise" Kata · `rise_kata` | Borrowed `giant_fist`, Similar to `item_gravity_sword_archenemy_held_horizon` | Give this version a slower hit that pierces a short line. Use a clean blade arc with compressed purple pressure. |
| "Strength" Kata · `strength_kata` | Similar to `crush_kata` | Give this version a brief support zone with a clear boundary. Use a clean blade arc with compressed purple pressure. |
| Undrawn Long Sword Style: "Crawl" Kata · `undrawn_long_sword_style_crawl_kata` | Borrowed `direct_line`, Similar to `pool_b_cleave_kata` | Give this version a short lateral escape. Use a clean blade arc with compressed purple pressure. |
| Undrawn Long Sword Style: "Slice" Kata · `undrawn_slice_kata` | Similar to `item_gravity_sword_sealed_draw` | Give this version a slower hit that pierces a short line. Use a clean blade arc with compressed purple pressure. |
| Weightless Step · `weightless_step` | Borrowed `moon_flash`, Similar to `pool_b_fall_kata` | Give this version a retreat with a visible endpoint. Use a clean blade arc with compressed purple pressure. |

### `guns_magic`

65 spells. poke 39, burst 1, area 11, control 2, defence 4, movement 5, setup 2, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Quick Six · `brass_revolver_quick_six` | Similar to `buckshot_pistol_spray` | Give this version a slower hit that pierces a short line. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Buckshot Spray · `buckshot_pistol_spray` | Similar to `brass_revolver_quick_six` | Give this version a close-range two-step strike. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Cinder Round · `cinder_pistol_cinder_round` | Similar to `iron_pistol_snap_shot` | Give this version a narrow fast hit with one clear contact point. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Flash Powder · `cinder_pistol_flash_powder` | Borrowed `wool_bomb` | Keep its delayed burst timing and replace the donor silhouette. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Ember Round · `ember_carbine_ember_round` | Similar to `homing_shot` | Give this version a close-range two-step strike. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Flare Shot · `ember_carbine_flare_shot` | Borrowed `card_summon_lightning` | Keep its projectile timing and replace the donor silhouette. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Explosion Shot · `explosion_shot` | Similar to `spark_shot` | Give this version a slower hit that pierces a short line. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Freeze Round · `freeze_round` | Borrowed `moon_flash`, Similar to `pool_b_crossfire_round` | Give this version a retreat with a visible endpoint. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Tailwind Focus · `gale_rifle_tailwind_focus` | Borrowed `storm_mail` | Keep its aura timing and replace the donor silhouette. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Frozen Rain · `glacier_lance_frozen_rain` | Borrowed `maguilty_rays` | Keep its rain timing and replace the donor silhouette. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Glacier Lance · `glacier_lance_glacier_lance` | Similar to `storm_musket_thunder_slug` | Give this version one narrow lane that pierces. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Homing Shot · `homing_shot` | Similar to `ember_carbine_ember_round` | Give this version a slower hit that pierces a short line. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Trail Snare · `hunter_rifle_trail_snare` | Borrowed `card_lovers` | Keep its bind timing and replace the donor silhouette. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Snap Shot · `iron_pistol_snap_shot` | Similar to `cinder_pistol_cinder_round` | Give this version a slower hit that pierces a short line. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Paralyze Bullet · `paralyze_bullet` | Similar to `piercing_shot` | Give this version a narrow fast hit with one clear contact point. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Piercing Shot · `piercing_shot` | Similar to `paralyze_bullet` | Give this version a slower hit that pierces a short line. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Bank Shot · `pool_b_bank_shot` | Borrowed `lightning_body` | Keep its projectile timing and replace the donor silhouette. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Concussive Round · `pool_b_concussive_round` | Similar to `paralyze_bullet` | Give this version a narrow fast hit with one clear contact point. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Crossfire Round · `pool_b_crossfire_round` | Borrowed `moon_flash`, Similar to `freeze_round` | Give this version a retreat with a visible endpoint. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Flare Round · `pool_b_flare_round` | Borrowed `purple_rain`, Similar to `wind_shot` | Give this version a narrow fast hit with one clear contact point. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Pincer Shot · `pool_b_pincer_shot` | Borrowed `human_possession` | Keep its projectile timing and replace the donor silhouette. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Scatter Chamber · `pool_b_scatter_chamber` | Borrowed `wind_edge`, Similar to `rapid_fire` | Give this version one narrow lane that pierces. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Rapid Fire · `rapid_fire` | Borrowed `wind_edge`, Similar to `pool_b_scatter_chamber` | Give this version a ring with warning at its outer edge. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Ricochet · `ricochet` | Borrowed `giant_grip` | Keep its strike timing and replace the donor silhouette. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Smoke Round · `smoke_round` | Borrowed `lightning_body` | Keep its dash timing and replace the donor silhouette. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Sniper Shot · `sniper_shot` | Borrowed `blue_fire` | Keep its projectile timing and replace the donor silhouette. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Spark Shot · `spark_revolver_spark_shot` | Similar to `cinder_pistol_cinder_round` | Give this version a slower hit that pierces a short line. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Static Burst · `spark_revolver_static_burst` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Spark Shot · `spark_shot` | Similar to `explosion_shot` | Give this version a narrow fast hit with one clear contact point. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Meteor Volley · `starfall_rifle_meteor_volley` | Borrowed `maguilty_rays` | Keep its rain timing and replace the donor silhouette. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Scope Focus · `starfall_rifle_scope_focus` | Borrowed `storm_mail` | Keep its aura timing and replace the donor silhouette. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Static Snare · `storm_musket_static_snare` | Borrowed `card_lovers` | Keep its bind timing and replace the donor silhouette. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Thunder Slug · `storm_musket_thunder_slug` | Similar to `glacier_lance_glacier_lance` | Give this version a compact two-wave zone. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Static Field · `thunderclap_static_field` | Borrowed `card_summon_lightning` | Keep its delayed burst timing and replace the donor silhouette. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Thunderclap · `thunderclap_thunderclap` | Similar to `ember_carbine_ember_round` | Give this version a slower hit that pierces a short line. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Quick Reload · `twin_hunter_quick_reload` | Borrowed `storm_mail`, Similar to `twin_vipers_serpent_dance` | Give this version a short aura that cuts projectile damage. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Serpent Dance · `twin_vipers_serpent_dance` | Borrowed `storm_mail`, Similar to `twin_hunter_quick_reload` | Give this version a timed melee counter with a visible expiry. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Viper Fang · `twin_vipers_viper_fang` | Similar to `ember_carbine_ember_round` | Give this version a slower hit that pierces a short line. Use muzzle flashes, cartridge trails and thin gold tracers. |
| Wind Shot · `wind_shot` | Borrowed `purple_rain`, Similar to `pool_b_flare_round` | Give this version a slower hit that pierces a short line. Use muzzle flashes, cartridge trails and thin gold tracers. |

### `heavenly_body`

39 spells. poke 13, burst 2, area 9, control 1, defence 4, movement 5, setup 4, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Altairis · `altairis` | Similar to `item_heavenly_body_aphelion_flash` | Give this version a narrow fast hit with one clear contact point. Use constellation geometry with pale starlight. |
| Grand Chariot · `grand_chariot` | Similar to `item_heavenly_body_zenith_sweep` | Give this version a delayed follow-up on the aimed point. Use constellation geometry with pale starlight. |
| Heavenly Body: Comet Rain · `heavenly_body_comet_rain` | Similar to `pleiades` | Give this version one narrow lane that pierces. Use constellation geometry with pale starlight. |
| Heavenly Body: Corona · `heavenly_body_corona` | Borrowed `victory_formation` | Keep its projectile timing and replace the donor silhouette. Use constellation geometry with pale starlight. |
| Heavenly Body: Eclipse · `heavenly_body_eclipse` | Borrowed `tornado_shot` | Keep its projectile timing and replace the donor silhouette. Use constellation geometry with pale starlight. |
| Heavenly Body: Nebula Veil · `heavenly_body_nebula_veil` | Similar to `meteor` | Give this version a short aura that cuts projectile damage. Use constellation geometry with pale starlight. |
| Heavenly Body: Orbit · `heavenly_body_orbit` | Borrowed `the_prayers_fountain` | Keep its burst timing and replace the donor silhouette. Use constellation geometry with pale starlight. |
| Heavenly Body: Shooting Star · `heavenly_body_shooting_star` | Borrowed `wind_edge`, Similar to `item_heavenly_body_dark_starfall` | Give this version a ring with warning at its outer edge. Use constellation geometry with pale starlight. |
| Heavenly Body: Singularity · `heavenly_body_singularity` | Borrowed `moon_flash`, Similar to `pool_b_heavenly_body_perihelion` | Give this version a retreat with a visible endpoint. Use constellation geometry with pale starlight. |
| Heavenly Body: Star Lance · `heavenly_body_star_lance` | Borrowed `talus`, Similar to `item_heavenly_body_comet_trail` | Give this version a narrow fast hit with one clear contact point. Use constellation geometry with pale starlight. |
| Aphelion Flash · `item_heavenly_body_aphelion_flash` | Similar to `altairis` | Give this version a slower hit that pierces a short line. Use constellation geometry with pale starlight. |
| Comet Trail · `item_heavenly_body_comet_trail` | Borrowed `talus`, Similar to `heavenly_body_star_lance` | Give this version a close-range two-step strike. Use constellation geometry with pale starlight. |
| Conjunction Beam · `item_heavenly_body_conjunction_beam` | Borrowed `talus`, Similar to `heavenly_body_star_lance` | Give this version a narrow fast hit with one clear contact point. Use constellation geometry with pale starlight. |
| Constellation Gate · `item_heavenly_body_constellation_gate` | Borrowed `talus` | Keep its projectile timing and replace the donor silhouette. Use constellation geometry with pale starlight. |
| Dark Starfall · `item_heavenly_body_dark_starfall` | Borrowed `wind_edge`, Similar to `heavenly_body_shooting_star` | Give this version a compact two-wave zone. Use constellation geometry with pale starlight. |
| First Star · `item_heavenly_body_first_star` | Similar to `altairis` | Give this version a narrow fast hit with one clear contact point. Use constellation geometry with pale starlight. |
| Meridian Ray · `item_heavenly_body_meridian_ray` | Borrowed `wind_edge`, Similar to `heavenly_body_shooting_star` | Give this version a ring with warning at its outer edge. Use constellation geometry with pale starlight. |
| Orrery Orbit · `item_heavenly_body_orrery_orbit` | Borrowed `wind_edge`, Similar to `heavenly_body_shooting_star` | Give this version a compact two-wave zone. Use constellation geometry with pale starlight. |
| Perihelion Lance · `item_heavenly_body_perihelion_lance` | Similar to `altairis` | Give this version a narrow fast hit with one clear contact point. Use constellation geometry with pale starlight. |
| Seven-Star Meridian · `item_heavenly_body_seven_star_meridian` | Similar to `altairis` | Give this version a slower hit that pierces a short line. Use constellation geometry with pale starlight. |
| Zenith Sweep · `item_heavenly_body_zenith_sweep` | Similar to `grand_chariot` | Give this version a delayed follow-up on the aimed point. Use constellation geometry with pale starlight. |
| Meteor · `meteor` | Similar to `heavenly_body_nebula_veil` | Give this version a short aura that cuts projectile damage. Use constellation geometry with pale starlight. |
| Pleiades · `pleiades` | Similar to `heavenly_body_comet_rain` | Give this version a compact two-wave zone. Use constellation geometry with pale starlight. |
| Heavenly Body: Celestial Meridian · `pool_b_heavenly_body_celestial_meridian` | Borrowed `magic_wind_palm` | Keep its burst timing and replace the donor silhouette. Use constellation geometry with pale starlight. |
| Heavenly Body: Lagrange Ward · `pool_b_heavenly_body_lagrange_ward` | Similar to `heavenly_body_nebula_veil` | Give this version a short aura that cuts projectile damage. Use constellation geometry with pale starlight. |
| Heavenly Body: Perihelion · `pool_b_heavenly_body_perihelion` | Borrowed `moon_flash`, Similar to `heavenly_body_singularity` | Give this version a retreat with a visible endpoint. Use constellation geometry with pale starlight. |
| Heavenly Body: Red Giant · `pool_b_heavenly_body_red_giant` | Borrowed `maguilty_lash` | Keep its lane timing and replace the donor silhouette. Use constellation geometry with pale starlight. |
| Heavenly Body: Star Needle · `pool_b_heavenly_body_star_needle` | Borrowed `talus`, Similar to `heavenly_body_star_lance` | Give this version a close-range two-step strike. Use constellation geometry with pale starlight. |
| Heavenly Body: Umbra · `pool_b_heavenly_body_umbra` | Borrowed `wind_edge`, Similar to `heavenly_body_shooting_star` | Give this version one narrow lane that pierces. Use constellation geometry with pale starlight. |
| Heavenly Body: Zodiac Arc · `pool_b_heavenly_body_zodiac_arc` | Borrowed `falcon_heavenward` | Keep its dash timing and replace the donor silhouette. Use constellation geometry with pale starlight. |

### `high_speed`

34 spells. poke 16, burst 0, area 0, control 0, defence 2, movement 13, setup 2, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Falcon Heavenward · `falcon_heavenward` | Similar to `pool_b_high_speed_heel_reversal` | Give this version a short lateral escape. Use afterimages and contact streaks driven by the runner. |
| High Speed: Afterimage · `high_speed_afterimage` | Similar to `high_speed_blur_guard` | Give this version a short aura that cuts projectile damage. Use afterimages and contact streaks driven by the runner. |
| High Speed: Blur Guard · `high_speed_blur_guard` | Similar to `high_speed_afterimage` | Give this version a timed melee counter with a visible expiry. Use afterimages and contact streaks driven by the runner. |
| High Speed: Comet Drop · `high_speed_comet_drop` | Borrowed `storm_bringer`, Mechanic belongs to a different school | A descending running heel strike with a small landing shockwave. Use afterimages and contact streaks driven by the runner. |
| High Speed: Cross Dash · `high_speed_cross_dash` | Borrowed `pleiades` | Cross through the target with two short dashes and a sweep only at the crossing point. Use afterimages and contact streaks driven by the runner. |
| High Speed: Gale Strike · `high_speed_gale_strike` | Similar to `high_speed_kick_barrage` | Give this version a retreat with a visible endpoint. Use afterimages and contact streaks driven by the runner. |
| High Speed: Kick Barrage · `high_speed_kick_barrage` | Similar to `high_speed_gale_strike` | Give this version a short lateral escape. Use afterimages and contact streaks driven by the runner. |
| High Speed: Relay Rush · `high_speed_relay_rush` | Borrowed `giant_palm` | Keep its strike timing and replace the donor silhouette. Use afterimages and contact streaks driven by the runner. |
| High Speed: Shock Step · `high_speed_shock_step` | Borrowed `giant_fist`, Similar to `item_high_speed_baton_pass` | Give this version a narrow fast hit with one clear contact point. Use afterimages and contact streaks driven by the runner. |
| High Speed: Sonic Heel · `high_speed_sonic_heel` | Borrowed `moon_flash`, Similar to `pool_b_high_speed_stride_break` | Give this version a forward step with a soft landing push. Use afterimages and contact streaks driven by the runner. |
| High Speed: Whirlwind Kick · `high_speed_whirlwind_kick` | Borrowed `gravity_meteor`, Mechanic belongs to a different school, Similar to `pool_b_high_speed_burst_tackle` | Circle-step into a low contact kick and push enemies at the perimeter. Use afterimages and contact streaks driven by the runner. |
| Baton Pass · `item_high_speed_baton_pass` | Borrowed `giant_fist`, Similar to `high_speed_shock_step` | Give this version a narrow fast hit with one clear contact point. Use afterimages and contact streaks driven by the runner. |
| Corner Cut · `item_high_speed_corner_cut` | Borrowed `giant_fist`, Similar to `high_speed_shock_step` | Give this version a slower hit that pierces a short line. Use afterimages and contact streaks driven by the runner. |
| Cutback · `item_high_speed_cutback` | Borrowed `giant_fist`, Similar to `high_speed_shock_step` | Give this version a close-range two-step strike. Use afterimages and contact streaks driven by the runner. |
| Flying Start · `item_high_speed_flying_start` | Borrowed `giant_fist`, Similar to `high_speed_shock_step` | Give this version a narrow fast hit with one clear contact point. Use afterimages and contact streaks driven by the runner. |
| Lead Change · `item_high_speed_lead_change` | Borrowed `giant_fist`, Similar to `high_speed_shock_step` | Give this version a slower hit that pierces a short line. Use afterimages and contact streaks driven by the runner. |
| Photo Finish · `item_high_speed_photo_finish` | Borrowed `giant_fist`, Similar to `high_speed_shock_step` | Give this version a close-range two-step strike. Use afterimages and contact streaks driven by the runner. |
| Pursuit Lap · `item_high_speed_pursuit_lap` | Borrowed `giant_fist`, Similar to `high_speed_shock_step` | Give this version a narrow fast hit with one clear contact point. Use afterimages and contact streaks driven by the runner. |
| Quick Heel · `item_high_speed_quick_heel` | Borrowed `giant_fist`, Similar to `item_high_speed_cutback` | Give this version a slower hit that pierces a short line. Use afterimages and contact streaks driven by the runner. |
| Relay Feint · `item_high_speed_relay_feint` | Borrowed `giant_fist`, Similar to `high_speed_shock_step` | Give this version a close-range two-step strike. Use afterimages and contact streaks driven by the runner. |
| Spike Launch · `item_high_speed_spike_launch` | Borrowed `giant_fist`, Similar to `high_speed_shock_step` | Give this version a narrow fast hit with one clear contact point. Use afterimages and contact streaks driven by the runner. |
| Split Second · `item_high_speed_split_second` | Borrowed `giant_fist`, Similar to `high_speed_shock_step` | Give this version a slower hit that pierces a short line. Use afterimages and contact streaks driven by the runner. |
| Stride Check · `item_high_speed_stride_check` | Borrowed `giant_fist`, Similar to `high_speed_shock_step` | Give this version a close-range two-step strike. Use afterimages and contact streaks driven by the runner. |
| High Speed: Burst Tackle · `pool_b_high_speed_burst_tackle` | Borrowed `gravity_meteor`, Mechanic belongs to a different school, Similar to `high_speed_whirlwind_kick` | Build momentum through a short rush and deliver one hit on collision. Use afterimages and contact streaks driven by the runner. |
| High Speed: Figure Eight · `pool_b_high_speed_figure_eight` | Borrowed `purple_rain` | Alternate two quick direction changes and make the crossing a narrow attack lane. Use afterimages and contact streaks driven by the runner. |
| High Speed: Heel Reversal · `pool_b_high_speed_heel_reversal` | Similar to `falcon_heavenward` | Give this version a short lateral escape. Use afterimages and contact streaks driven by the runner. |
| High Speed: Lateral Cut · `pool_b_high_speed_lateral_cut` | Similar to `high_speed_gale_strike` | Give this version a forward step with a soft landing push. Use afterimages and contact streaks driven by the runner. |
| High Speed: Slip Turn · `pool_b_high_speed_slip_turn` | Borrowed `giant_fist`, Similar to `high_speed_shock_step` | Give this version a close-range two-step strike. Use afterimages and contact streaks driven by the runner. |
| High Speed: Stride Break · `pool_b_high_speed_stride_break` | Borrowed `moon_flash`, Similar to `high_speed_sonic_heel` | Give this version a short lateral escape. Use afterimages and contact streaks driven by the runner. |
| High Speed: Switchback · `pool_b_high_speed_switchback` | Similar to `high_speed_gale_strike` | Give this version a forward step with a soft landing push. Use afterimages and contact streaks driven by the runner. |

### `ice_devil_slayer`

34 spells. poke 18, burst 3, area 4, control 3, defence 3, movement 2, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Glittering Ice · `glittering_ice` | Similar to `ice_devils_zeroth_destruction_bow` | Give this version a small close-range knockback pulse. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Black Ice Lance · `ice_devils_black_ice_lance` | Borrowed `dragon_fist`, Similar to `item_ice_devil_slayer_absolute_rime` | Give this version a slower hit that pierces a short line. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Cold Grip · `ice_devils_cold_grip` | Borrowed `luminous_minutes`, Similar to `pool_b_ice_devils_frost_seal` | Give this version a brief interrupt with a narrow tell. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Frost Fang · `ice_devils_frost_fang` | Similar to `ice_devils_zeroth_destruction_fist` | Give this version a narrow fast hit with one clear contact point. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Frozen Field · `ice_devils_frozen_field` | Borrowed `shatter_line` | Keep its lane timing and replace the donor silhouette. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Rime Rain · `ice_devils_rime_rain` | Borrowed `white_dragon_roar` | Keep its rain timing and replace the donor silhouette. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Zeroth Destruction Bow · `ice_devils_zeroth_destruction_bow` | Similar to `glittering_ice` | Give this version a delayed tight burst with a ground tell. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Zeroth Destruction Fist · `ice_devils_zeroth_destruction_fist` | Similar to `ice_devils_frost_fang` | Give this version a close-range two-step strike. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Zeroth Long Sword · `ice_devils_zeroth_long_sword` | Similar to `item_ice_devil_slayer_pale_devils_fang` | Give this version a narrow fast hit with one clear contact point. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Zeroth Spear · `ice_devils_zeroth_spear` | Borrowed `frozen_earth_rendition` | Keep its lane timing and replace the donor silhouette. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Zeroth Wall · `ice_devils_zeroth_wall` | Borrowed `iron_dragon_scales`, Similar to `item_ice_devil_slayer_frozen_edge_guard` | Give this version a timed melee counter with a visible expiry. Use dark-edged frost and jagged ice formations. |
| Absolute Rime · `item_ice_devil_slayer_absolute_rime` | Borrowed `dragon_fist`, Similar to `ice_devils_black_ice_lance` | Give this version a narrow fast hit with one clear contact point. Use dark-edged frost and jagged ice formations. |
| Banishment Frost · `item_ice_devil_slayer_banishment_frost` | Similar to `ice_devils_frost_fang` | Give this version a slower hit that pierces a short line. Use dark-edged frost and jagged ice formations. |
| Exorcist's Slice · `item_ice_devil_slayer_exorcists_slice` | Borrowed `dragon_fist`, Similar to `ice_devils_black_ice_lance` | Give this version a close-range two-step strike. Use dark-edged frost and jagged ice formations. |
| Frostbound Exorcism · `item_ice_devil_slayer_frostbound_exorcism` | Similar to `ice_devils_frost_fang` | Give this version a narrow fast hit with one clear contact point. Use dark-edged frost and jagged ice formations. |
| Frozen Edge Guard · `item_ice_devil_slayer_frozen_edge_guard` | Borrowed `iron_dragon_scales`, Similar to `ice_devils_zeroth_wall` | Give this version a short aura that cuts projectile damage. Use dark-edged frost and jagged ice formations. |
| Frozen Rune Lance · `item_ice_devil_slayer_frozen_rune_lance` | Similar to `ice_devils_frost_fang` | Give this version a close-range two-step strike. Use dark-edged frost and jagged ice formations. |
| Glacial Seal · `item_ice_devil_slayer_glacial_seal` | Similar to `ice_devils_frost_fang` | Give this version a narrow fast hit with one clear contact point. Use dark-edged frost and jagged ice formations. |
| Hoarfrost Cut · `item_ice_devil_slayer_hoarfrost_cut` | Borrowed `dragon_fist` | Keep its strike timing and replace the donor silhouette. Use dark-edged frost and jagged ice formations. |
| Pale Devil's Fang · `item_ice_devil_slayer_pale_devils_fang` | Similar to `ice_devils_zeroth_long_sword` | Give this version a close-range two-step strike. Use dark-edged frost and jagged ice formations. |
| Pale Edge Sweep · `item_ice_devil_slayer_pale_edge_sweep` | Similar to `glittering_ice` | Give this version a small close-range knockback pulse. Use dark-edged frost and jagged ice formations. |
| Rime Incision · `item_ice_devil_slayer_rime_incision` | Similar to `ice_devils_frost_fang` | Give this version a slower hit that pierces a short line. Use dark-edged frost and jagged ice formations. |
| Tablet of Rime · `item_ice_devil_slayer_tablet_of_rime` | Similar to `ice_devils_zeroth_long_sword` | Give this version a close-range two-step strike. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Black Glacier · `pool_b_ice_devils_black_glacier` | Similar to `ice_devils_frost_fang` | Give this version a narrow fast hit with one clear contact point. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Dark Hail · `pool_b_ice_devils_dark_hail` | Similar to `ice_devils_frost_fang` | Give this version a slower hit that pierces a short line. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Frost Seal · `pool_b_ice_devils_frost_seal` | Borrowed `luminous_minutes`, Similar to `ice_devils_cold_grip` | Give this version a brief interrupt with a narrow tell. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Hollow Guard · `pool_b_ice_devils_hollow_guard` | Borrowed `iron_dragon_scales`, Similar to `ice_devils_zeroth_wall` | Give this version a frontal ward with two hits. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Rime Crescent · `pool_b_ice_devils_rime_crescent` | Similar to `ice_devils_frost_fang` | Give this version a slower hit that pierces a short line. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Zeroth Chain · `pool_b_ice_devils_zeroth_chain` | Borrowed `dragon_fist` | Keep its bind timing and replace the donor silhouette. Use dark-edged frost and jagged ice formations. |
| Ice Devil's Zeroth Hook · `pool_b_ice_devils_zeroth_hook` | Borrowed `dragon_fist`, Similar to `ice_devils_black_ice_lance` | Give this version a narrow fast hit with one clear contact point. Use dark-edged frost and jagged ice formations. |

### `ice_make`

22 spells. poke 11, burst 2, area 2, control 1, defence 2, movement 2, setup 0, finisher 2, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Ice-Make: Battle Axe · `ice_make_battle_axe` | Borrowed `giant_grip`, Similar to `pool_b_ice_make_death_scythe` | Give this version a slower hit that pierces a short line. Use outlined crystalline constructs and angular ice shards. |
| Ice-Make: Cold Excalibur · `ice_make_cold_excalibur` | Borrowed `giant_fist`, Similar to `pool_b_ice_make_cold_slicer` | Give this version a close-range two-step strike. Use outlined crystalline constructs and angular ice shards. |
| Ice-Make: Hammer · `ice_make_hammer` | Similar to `ice_make_lance` | Give this version a close-range two-step strike. Use outlined crystalline constructs and angular ice shards. |
| Ice-Make: Ice Geyser · `ice_make_ice_geyser` | Similar to `ice_make_snow_dragon` | Give this version one narrow lane that pierces. Use outlined crystalline constructs and angular ice shards. |
| Ice-Make: Ice Impact · `ice_make_ice_impact` | Borrowed `water_nebula`, Similar to `pool_b_ice_make_floor` | Give this version a delayed tight burst with a ground tell. Use outlined crystalline constructs and angular ice shards. |
| Ice-Make: Lance · `ice_make_lance` | Similar to `ice_make_hammer` | Give this version a close-range two-step strike. Use outlined crystalline constructs and angular ice shards. |
| Ice-Make: Prison · `ice_make_prison` | Borrowed `human_possession` | Keep its bind timing and replace the donor silhouette. Use outlined crystalline constructs and angular ice shards. |
| Ice-Make: Snow Dragon · `ice_make_snow_dragon` | Similar to `ice_make_ice_geyser` | Give this version a compact two-wave zone. Use outlined crystalline constructs and angular ice shards. |
| Ice-Make: Super Freeze Arrow · `ice_make_super_freeze_arrow` | Borrowed `falcon_heavenward` | Keep its projectile timing and replace the donor silhouette. Use outlined crystalline constructs and angular ice shards. |
| Ice-Make: Arrows · `pool_b_ice_make_arrows` | Similar to `ice_make_hammer` | Give this version a close-range two-step strike. Use outlined crystalline constructs and angular ice shards. |
| Ice-Make: Cold Slicer · `pool_b_ice_make_cold_slicer` | Borrowed `giant_fist`, Similar to `ice_make_cold_excalibur` | Give this version a slower hit that pierces a short line. Use outlined crystalline constructs and angular ice shards. |
| Ice-Make: Crescent Blades · `pool_b_ice_make_crescent_blades` | Similar to `ice_make_hammer` | Give this version a close-range two-step strike. Use outlined crystalline constructs and angular ice shards. |
| Ice-Make: Death Scythe · `pool_b_ice_make_death_scythe` | Borrowed `giant_grip`, Similar to `ice_make_battle_axe` | Give this version a narrow fast hit with one clear contact point. Use outlined crystalline constructs and angular ice shards. |
| Ice-Make: Floor · `pool_b_ice_make_floor` | Borrowed `water_nebula`, Similar to `ice_make_ice_impact` | Give this version a delayed tight burst with a ground tell. Use outlined crystalline constructs and angular ice shards. |
| Ice-Make: Heavy Knights · `pool_b_ice_make_heavy_knights` | Similar to `ice_make_hammer` | Give this version a narrow fast hit with one clear contact point. Use outlined crystalline constructs and angular ice shards. |

### `iron_dragon_slayer`

38 spells. poke 16, burst 0, area 9, control 4, defence 4, movement 4, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Iron Dragon's Chain · `iron_dragons_chain` | Borrowed `iron_maiden`, Similar to `item_iron_dragon_slayer_tempered_needle_volley` | Give this version a short one-target pin. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Club · `iron_dragons_club` | Similar to `iron_shadow_dragons_club` | Give this version a ring with warning at its outer edge. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Drill · `iron_dragons_drill` | Borrowed `dragon_fist`, Similar to `item_iron_dragon_slayer_steel_scale_rampart` | Give this version a close-range two-step strike. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Hard Fist · `iron_dragons_hard_fist` | Borrowed `crash_fist` | Keep its dash timing and replace the donor silhouette. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Lance · `iron_dragons_lance` | Borrowed `photon_slicer`, Similar to `iron_dragons_sword` | Give this version a slower hit that pierces a short line. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Lance: Demon Logs · `iron_dragons_lance_demon_logs` | Borrowed `fire_god_scythe`, Similar to `item_iron_dragon_slayer_ironjaw_strike` | Give this version a close-range two-step strike. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Roar · `iron_dragons_roar` | Similar to `iron_shadow_dragons_roar` | Give this version one narrow lane that pierces. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Spike Wall · `iron_dragons_spike_wall` | Similar to `pool_b_iron_dragons_ironclad_guard` | Give this version a frontal ward with two hits. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Sword · `iron_dragons_sword` | Borrowed `photon_slicer`, Similar to `iron_dragons_lance` | Give this version a slower hit that pierces a short line. Use iron spikes, rivets and steel shards. |
| Iron Shadow Dragon's Club · `iron_shadow_dragons_club` | Similar to `iron_dragons_club` | Give this version one narrow lane that pierces. Use iron spikes, rivets and steel shards. |
| Iron Shadow Dragon's Roar · `iron_shadow_dragons_roar` | Similar to `iron_dragons_roar` | Give this version a ring with warning at its outer edge. Use iron spikes, rivets and steel shards. |
| Iron Shadow Dragon's Shade Lance · `iron_shadow_dragons_shade_lance` | Borrowed `photon_slicer`, Similar to `iron_dragons_lance` | Give this version a close-range two-step strike. Use iron spikes, rivets and steel shards. |
| Iron Shadow Dragon's Sinking Blade · `iron_shadow_dragons_sinking_blade` | Borrowed `trinity_sword` | Keep its dash timing and replace the donor silhouette. Use iron spikes, rivets and steel shards. |
| Barbed Iron Club · `item_iron_dragon_slayer_barbed_iron_club` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `karma_demon_iron_god_sword` | Give this version a close-range two-step strike. Use iron spikes, rivets and steel shards. |
| Chain Lash · `item_iron_dragon_slayer_chain_lash` | Borrowed `photon_slicer` | Keep its bind timing and replace the donor silhouette. Use iron spikes, rivets and steel shards. |
| Forged Harpoon · `item_iron_dragon_slayer_forged_harpoon` | Borrowed `photon_slicer`, Similar to `iron_dragons_lance` | Give this version a slower hit that pierces a short line. Use iron spikes, rivets and steel shards. |
| Ironjaw Hammer · `item_iron_dragon_slayer_ironjaw_hammer` | Borrowed `photon_slicer`, Similar to `iron_dragons_lance` | Give this version a close-range two-step strike. Use iron spikes, rivets and steel shards. |
| Ironjaw Strike · `item_iron_dragon_slayer_ironjaw_strike` | Borrowed `fire_god_scythe`, Similar to `iron_dragons_lance_demon_logs` | Give this version a narrow fast hit with one clear contact point. Use iron spikes, rivets and steel shards. |
| Rivet Shot · `item_iron_dragon_slayer_rivet_shot` | Borrowed `dragon_fist` | Keep its projectile timing and replace the donor silhouette. Use iron spikes, rivets and steel shards. |
| Steel Scale Blade · `item_iron_dragon_slayer_steel_scale_blade` | Borrowed `fire_god_scythe`, Similar to `item_iron_dragon_slayer_ironjaw_strike` | Give this version a narrow fast hit with one clear contact point. Use iron spikes, rivets and steel shards. |
| Steel Scale Rampart · `item_iron_dragon_slayer_steel_scale_rampart` | Borrowed `dragon_fist`, Similar to `iron_dragons_drill` | Give this version a slower hit that pierces a short line. Use iron spikes, rivets and steel shards. |
| Tempered Fangs · `item_iron_dragon_slayer_tempered_fangs` | Similar to `iron_dragons_club` | Give this version a compact two-wave zone. Use iron spikes, rivets and steel shards. |
| Tempered Needle Volley · `item_iron_dragon_slayer_tempered_needle_volley` | Borrowed `iron_maiden`, Similar to `iron_dragons_chain` | Give this version a short one-target pin. Use iron spikes, rivets and steel shards. |
| Karma Demon: Iron God Sword · `karma_demon_iron_god_sword` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_iron_dragon_slayer_barbed_iron_club` | Give this version a close-range two-step strike. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Anvil Drop · `pool_b_iron_dragons_anvil_drop` | Borrowed `giant_stomp` | Keep its burst timing and replace the donor silhouette. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Caltrop Ring · `pool_b_iron_dragons_caltrop_ring` | Similar to `iron_dragons_roar` | Give this version a ring with warning at its outer edge. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Chain Vise · `pool_b_iron_dragons_chain_vise` | Borrowed `iron_maiden`, Similar to `iron_dragons_chain` | Give this version a brief interrupt with a narrow tell. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Foot Blade · `pool_b_iron_dragons_foot_blade` | Borrowed `photon_slicer`, Similar to `iron_dragons_lance` | Give this version a narrow fast hit with one clear contact point. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Foundry Rush · `pool_b_iron_dragons_foundry_rush` | Borrowed `dragon_fist`, Similar to `iron_dragons_drill` | Give this version a slower hit that pierces a short line. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Hammer Heel · `pool_b_iron_dragons_hammer_heel` | Borrowed `fire_god_scythe`, Similar to `iron_dragons_lance_demon_logs` | Give this version a close-range two-step strike. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Ironclad Guard · `pool_b_iron_dragons_ironclad_guard` | Similar to `iron_dragons_spike_wall` | Give this version a frontal ward with two hits. Use iron spikes, rivets and steel shards. |
| Iron Dragon's Rivet Volley · `pool_b_iron_dragons_rivet_volley` | Similar to `iron_dragons_roar` | Give this version a ring with warning at its outer edge. Use iron spikes, rivets and steel shards. |

### `lightning`

34 spells. poke 14, burst 5, area 5, control 1, defence 1, movement 6, setup 1, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Arc Shield · `arc_shield` | Borrowed `mist_veil` | Keep its shield timing and replace the donor silhouette. Use jagged gold current with violet corona. |
| Bolt Spear · `bolt_spear` | Borrowed `blue_fire`, Similar to `item_lightning_relay_discharge` | Give this version a slower hit that pierces a short line. Use jagged gold current with violet corona. |
| Coil Arc · `item_lightning_coil_arc` | Borrowed `water_cane`, Similar to `overcharge` | Give this version a compact two-wave zone. Use jagged gold current with violet corona. |
| Coil Snap · `item_lightning_coil_snap` | Borrowed `magic_wind_palm` | Keep its burst timing and replace the donor silhouette. Use jagged gold current with violet corona. |
| Copper Spark · `item_lightning_copper_spark` | Borrowed `blue_fire` | Keep its projectile timing and replace the donor silhouette. Use jagged gold current with violet corona. |
| Forked Strike · `item_lightning_forked_strike` | Similar to `item_lightning_relay_convergence` | Give this version a close-range two-step strike. Use jagged gold current with violet corona. |
| Live Circuit · `item_lightning_live_circuit` | Borrowed `water_cane` | Keep its lane timing and replace the donor silhouette. Use jagged gold current with violet corona. |
| Pulse Grounding · `item_lightning_pulse_grounding` | Borrowed `magic_wind_palm`, Similar to `pool_b_branching_current` | Give this version a delayed tight burst with a ground tell. Use jagged gold current with violet corona. |
| Relay Bolt · `item_lightning_relay_bolt` | Borrowed `purple_rain` | Keep its projectile timing and replace the donor silhouette. Use jagged gold current with violet corona. |
| Relay Convergence · `item_lightning_relay_convergence` | Similar to `item_lightning_forked_strike` | Give this version a narrow fast hit with one clear contact point. Use jagged gold current with violet corona. |
| Relay Discharge · `item_lightning_relay_discharge` | Borrowed `blue_fire`, Similar to `bolt_spear` | Give this version a slower hit that pierces a short line. Use jagged gold current with violet corona. |
| Static Feedback · `item_lightning_static_feedback` | Borrowed `blue_fire`, Similar to `bolt_spear` | Give this version a close-range two-step strike. Use jagged gold current with violet corona. |
| Storm Channel · `item_lightning_storm_channel` | Borrowed `water_cane`, Similar to `overcharge` | Give this version one narrow lane that pierces. Use jagged gold current with violet corona. |
| Thunder Resonance · `item_lightning_thunder_resonance` | Borrowed `purple_rain`, Similar to `pool_b_static_needle` | Give this version a slower hit that pierces a short line. Use jagged gold current with violet corona. |
| Lightning Body · `lightning_body` | Similar to `pool_b_conductor_line` | Give this version a retreat with a visible endpoint. Use jagged gold current with violet corona. |
| Lightning Magic: Chain Bolt · `lightning_magic_chain_bolt` | Similar to `storm_cell` | Give this version a narrow fast hit with one clear contact point. Use jagged gold current with violet corona. |
| Overcharge · `overcharge` | Borrowed `water_cane`, Similar to `item_lightning_coil_arc` | Give this version a ring with warning at its outer edge. Use jagged gold current with violet corona. |
| Branching Current · `pool_b_branching_current` | Borrowed `magic_wind_palm`, Similar to `item_lightning_pulse_grounding` | Give this version an immediate wide sweep with reduced single-target damage. Use jagged gold current with violet corona. |
| Conductor Line · `pool_b_conductor_line` | Similar to `lightning_body` | Give this version a short lateral escape. Use jagged gold current with violet corona. |
| Forked Flash · `pool_b_forked_flash` | Similar to `lightning_body` | Give this version a forward step with a soft landing push. Use jagged gold current with violet corona. |
| Grounded Circuit · `pool_b_grounded_circuit` | Borrowed `blue_fire`, Similar to `bolt_spear` | Give this version a close-range two-step strike. Use jagged gold current with violet corona. |
| Magnetic Arc · `pool_b_magnetic_arc` | Borrowed `water_cane`, Similar to `item_lightning_coil_arc` | Give this version a ring with warning at its outer edge. Use jagged gold current with violet corona. |
| Static Needle · `pool_b_static_needle` | Borrowed `purple_rain`, Similar to `item_lightning_thunder_resonance` | Give this version a close-range two-step strike. Use jagged gold current with violet corona. |
| Thunderhead Mantle · `pool_b_thunderhead_mantle` | Borrowed `mist_veil` | Keep its burst timing and replace the donor silhouette. Use jagged gold current with violet corona. |
| Spark Lance · `spark_lance` | Similar to `lightning_body` | Give this version a forward step with a soft landing push. Use jagged gold current with violet corona. |
| Static Net · `static_net` | Borrowed `magic_wind_palm`, Similar to `item_lightning_pulse_grounding` | Give this version a small close-range knockback pulse. Use jagged gold current with violet corona. |
| Storm Cell · `storm_cell` | Similar to `lightning_magic_chain_bolt` | Give this version a slower hit that pierces a short line. Use jagged gold current with violet corona. |
| Thunder Crack · `thunder_crack` | Borrowed `purple_rain`, Similar to `item_lightning_thunder_resonance` | Give this version a close-range two-step strike. Use jagged gold current with violet corona. |
| Thunder Snare · `thunder_snare` | Borrowed `dark_ecriture_fear` | Keep its bind timing and replace the donor silhouette. Use jagged gold current with violet corona. |
| Lightning Magic · `yuri_lightning_magic` | Similar to `item_lightning_forked_strike` | Give this version a narrow fast hit with one clear contact point. Use jagged gold current with violet corona. |

### `lightning_dragon_slayer`

34 spells. poke 21, burst 1, area 2, control 1, defence 2, movement 6, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Channelled Fang · `item_lightning_dragon_slayer_channelled_fang` | Similar to `item_lightning_dragon_slayer_copper_fang` | Give this version a narrow fast hit with one clear contact point. Use gold dragon silhouettes and crackling bolts. |
| Conductor's Pounce · `item_lightning_dragon_slayer_conductors_pounce` | Borrowed `crash_fist`, Similar to `item_lightning_dragon_slayer_surgeclaw_reversal` | Give this version a forward step with a soft landing push. Use gold dragon silhouettes and crackling bolts. |
| Copper Fang · `item_lightning_dragon_slayer_copper_fang` | Similar to `item_lightning_dragon_slayer_channelled_fang` | Give this version a close-range two-step strike. Use gold dragon silhouettes and crackling bolts. |
| Current Bite · `item_lightning_dragon_slayer_current_bite` | Similar to `item_lightning_dragon_slayer_channelled_fang` | Give this version a narrow fast hit with one clear contact point. Use gold dragon silhouettes and crackling bolts. |
| Dragon Channel · `item_lightning_dragon_slayer_dragon_channel` | Similar to `item_lightning_dragon_slayer_copper_fang` | Give this version a slower hit that pierces a short line. Use gold dragon silhouettes and crackling bolts. |
| Fulgurite Spark · `item_lightning_dragon_slayer_fulgurite_spark` | Similar to `item_lightning_dragon_slayer_copper_fang` | Give this version a close-range two-step strike. Use gold dragon silhouettes and crackling bolts. |
| Hornstrike · `item_lightning_dragon_slayer_hornstrike` | Borrowed `fire_god_scythe`, Similar to `lightning_dragons_thunder_claw` | Give this version a narrow fast hit with one clear contact point. Use gold dragon silhouettes and crackling bolts. |
| Red Current Fang · `item_lightning_dragon_slayer_red_current_fang` | Similar to `item_lightning_dragon_slayer_dragon_channel` | Give this version a slower hit that pierces a short line. Use gold dragon silhouettes and crackling bolts. |
| Rolling Static · `item_lightning_dragon_slayer_rolling_static` | Similar to `raging_bolt` | Give this version a close-range two-step strike. Use gold dragon silhouettes and crackling bolts. |
| Serpentine Bolt · `item_lightning_dragon_slayer_serpentine_bolt` | Borrowed `photon_slicer`, Similar to `pool_b_lightning_dragons_spark_talon` | Give this version a narrow fast hit with one clear contact point. Use gold dragon silhouettes and crackling bolts. |
| Surgeclaw Reversal · `item_lightning_dragon_slayer_surgeclaw_reversal` | Borrowed `crash_fist`, Similar to `item_lightning_dragon_slayer_conductors_pounce` | Give this version a forward step with a soft landing push. Use gold dragon silhouettes and crackling bolts. |
| Thundercoil Roar · `item_lightning_dragon_slayer_thundercoil_roar` | Similar to `item_lightning_dragon_slayer_dragon_channel` | Give this version a close-range two-step strike. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Breakdown Fist · `lightning_dragons_breakdown_fist` | Similar to `item_lightning_dragon_slayer_channelled_fang` | Give this version a narrow fast hit with one clear contact point. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Heavenward Halberd · `lightning_dragons_heavenward_halberd` | Borrowed `iron_dragon_scales` | Keep its aura timing and replace the donor silhouette. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Iron Fist · `lightning_dragons_iron_fist` | Similar to `item_lightning_dragon_slayer_channelled_fang` | Give this version a close-range two-step strike. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Iron Hammer · `lightning_dragons_iron_hammer` | Similar to `item_lightning_dragon_slayer_channelled_fang` | Give this version a narrow fast hit with one clear contact point. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Jaw · `lightning_dragons_jaw` | Similar to `item_lightning_dragon_slayer_channelled_fang` | Give this version a slower hit that pierces a short line. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Static Guard · `lightning_dragons_static_guard` | Borrowed `photon_slicer` | Keep its aura timing and replace the donor silhouette. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Storm Field · `lightning_dragons_storm_field` | Borrowed `poison_mist` | Keep its burst timing and replace the donor silhouette. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Thunder Claw · `lightning_dragons_thunder_claw` | Borrowed `fire_god_scythe`, Similar to `item_lightning_dragon_slayer_hornstrike` | Give this version a close-range two-step strike. Use gold dragon silhouettes and crackling bolts. |
| Megaton: Red Lightning · `megaton_red_lightning` | Borrowed `crash_fist`, Similar to `item_lightning_dragon_slayer_conductors_pounce` | Give this version a short lateral escape. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Arc Step · `pool_b_lightning_dragons_arc_step` | Borrowed `crash_fist`, Similar to `item_lightning_dragon_slayer_conductors_pounce` | Give this version a forward step with a soft landing push. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Chain Fang · `pool_b_lightning_dragons_chain_fang` | Borrowed `fire_god_scythe` | Keep its bind timing and replace the donor silhouette. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Circuit Break · `pool_b_lightning_dragons_circuit_break` | Similar to `item_lightning_dragon_slayer_channelled_fang` | Give this version a narrow fast hit with one clear contact point. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Coil Rush · `pool_b_lightning_dragons_coil_rush` | Similar to `item_lightning_dragon_slayer_channelled_fang` | Give this version a slower hit that pierces a short line. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Flash Gauntlet · `pool_b_lightning_dragons_flash_gauntlet` | Similar to `item_lightning_dragon_slayer_channelled_fang` | Give this version a close-range two-step strike. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Spark Talon · `pool_b_lightning_dragons_spark_talon` | Borrowed `photon_slicer`, Similar to `item_lightning_dragon_slayer_serpentine_bolt` | Give this version a narrow fast hit with one clear contact point. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Tempest Ascent · `pool_b_lightning_dragons_tempest_ascent` | Borrowed `poison_mist` | Keep its burst timing and replace the donor silhouette. Use gold dragon silhouettes and crackling bolts. |
| Lightning Dragon's Thunderwing · `pool_b_lightning_dragons_thunderwing` | Similar to `item_lightning_dragon_slayer_channelled_fang` | Give this version a close-range two-step strike. Use gold dragon silhouettes and crackling bolts. |
| Raging Bolt · `raging_bolt` | Similar to `item_lightning_dragon_slayer_rolling_static` | Give this version a narrow fast hit with one clear contact point. Use gold dragon silhouettes and crackling bolts. |
| Roaring Thunder · `roaring_thunder` | Borrowed `shatter_line` | Keep its lane timing and replace the donor silhouette. Use gold dragon silhouettes and crackling bolts. |

### `lightning_god_slayer`

34 spells. poke 15, burst 0, area 10, control 1, defence 3, movement 4, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Black Lightning Ball · `black_lightning_ball` | Similar to `item_lightning_god_slayer_insulator_break` | Give this version a narrow fast hit with one clear contact point. Use black broken arcs with bright lightning edges. |
| 120 mm Black Lightning Cannon · `black_lightning_cannon_120mm` | Similar to `item_lightning_god_slayer_shrine_arc` | Give this version a ring with warning at its outer edge. Use black broken arcs with bright lightning edges. |
| Black Copper Spark · `item_lightning_god_slayer_black_copper_spark` | Similar to `item_lightning_god_slayer_insulator_break` | Give this version a slower hit that pierces a short line. Use black broken arcs with bright lightning edges. |
| Black Static Barrage · `item_lightning_god_slayer_black_static_barrage` | Borrowed `fire_dragons_wing_attack`, Similar to `pool_b_lightning_gods_thunderwheel` | Give this version one narrow lane that pierces. Use black broken arcs with bright lightning edges. |
| Grounded Oath · `item_lightning_god_slayer_grounded_oath` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_lightning_god_slayer_ionised_shrine` | Give this version a slower hit that pierces a short line. Use black broken arcs with bright lightning edges. |
| Insulator Break · `item_lightning_god_slayer_insulator_break` | Similar to `black_lightning_ball` | Give this version a close-range two-step strike. Use black broken arcs with bright lightning edges. |
| Ionised Shrine · `item_lightning_god_slayer_ionised_shrine` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_lightning_god_slayer_grounded_oath` | Give this version a narrow fast hit with one clear contact point. Use black broken arcs with bright lightning edges. |
| Obsidian Conduit · `item_lightning_god_slayer_obsidian_conduit` | Borrowed `dragon_fist`, Similar to `lightning_gods_dark_arc` | Give this version a slower hit that pierces a short line. Use black broken arcs with bright lightning edges. |
| Obsidian Thunderhead · `item_lightning_god_slayer_obsidian_thunderhead` | Similar to `black_lightning_ball` | Give this version a close-range two-step strike. Use black broken arcs with bright lightning edges. |
| Shrine Arc · `item_lightning_god_slayer_shrine_arc` | Similar to `black_lightning_cannon_120mm` | Give this version one narrow lane that pierces. Use black broken arcs with bright lightning edges. |
| Temple Thunderbolt · `item_lightning_god_slayer_temple_thunderbolt` | Similar to `black_lightning_ball` | Give this version a slower hit that pierces a short line. Use black broken arcs with bright lightning edges. |
| Thunder Shrine Salvo · `item_lightning_god_slayer_thunder_shrine_salvo` | Borrowed `fire_dragons_wing_attack` | Keep its lane timing and replace the donor silhouette. Use black broken arcs with bright lightning edges. |
| Lightning God's Armour · `lightning_gods_armour` | Similar to `lightning_gods_static_ward` | Give this version a frontal ward with two hits. Use black broken arcs with bright lightning edges. |
| Lightning God's Black Dive · `lightning_gods_black_dive` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_lightning_god_slayer_grounded_oath` | Give this version a close-range two-step strike. Use black broken arcs with bright lightning edges. |
| Lightning God's Black Spear · `lightning_gods_black_spear` | Borrowed `high_speed_rush`, Similar to `pool_b_lightning_gods_midnight_capacitor` | Give this version a short lateral escape. Use black broken arcs with bright lightning edges. |
| Lightning God's Charged Particle Cannon · `lightning_gods_charged_particle_cannon` | Similar to `black_lightning_ball` | Give this version a slower hit that pierces a short line. Use black broken arcs with bright lightning edges. |
| Lightning God's Dark Arc · `lightning_gods_dark_arc` | Borrowed `dragon_fist`, Similar to `item_lightning_god_slayer_obsidian_conduit` | Give this version a close-range two-step strike. Use black broken arcs with bright lightning edges. |
| Lightning God's Judgment · `lightning_gods_judgment` | Similar to `pool_b_lightning_gods_eclipse_circuit` | Give this version one narrow lane that pierces. Use black broken arcs with bright lightning edges. |
| Lightning God's Static Ward · `lightning_gods_static_ward` | Similar to `lightning_gods_armour` | Give this version a short aura that cuts projectile damage. Use black broken arcs with bright lightning edges. |
| Lightning God's Storm Cage · `lightning_gods_storm_cage` | Borrowed `waxwing_flash` | Keep its bind timing and replace the donor silhouette. Use black broken arcs with bright lightning edges. |
| Lightning God's Thunder Rain · `lightning_gods_thunder_rain` | Borrowed `fire_dragons_wing_attack` | Keep its rain timing and replace the donor silhouette. Use black broken arcs with bright lightning edges. |
| Lightning God's Black Prong · `pool_b_lightning_gods_black_prong` | Similar to `black_lightning_ball` | Give this version a slower hit that pierces a short line. Use black broken arcs with bright lightning edges. |
| Lightning God's Black Sheet Lightning · `pool_b_lightning_gods_black_sheet_lightning` | Similar to `black_lightning_ball` | Give this version a close-range two-step strike. Use black broken arcs with bright lightning edges. |
| Lightning God's Eclipse Circuit · `pool_b_lightning_gods_eclipse_circuit` | Similar to `lightning_gods_judgment` | Give this version one narrow lane that pierces. Use black broken arcs with bright lightning edges. |
| Lightning God's Grounding Coil · `pool_b_lightning_gods_grounding_coil` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_lightning_god_slayer_grounded_oath` | Give this version a slower hit that pierces a short line. Use black broken arcs with bright lightning edges. |
| Lightning God's Midnight Capacitor · `pool_b_lightning_gods_midnight_capacitor` | Borrowed `high_speed_rush`, Similar to `lightning_gods_black_spear` | Give this version a retreat with a visible endpoint. Use black broken arcs with bright lightning edges. |
| Lightning God's Obsidian Bolt · `pool_b_lightning_gods_obsidian_bolt` | Borrowed `dragon_fist`, Similar to `item_lightning_god_slayer_obsidian_conduit` | Give this version a narrow fast hit with one clear contact point. Use black broken arcs with bright lightning edges. |
| Lightning God's Thunderwheel · `pool_b_lightning_gods_thunderwheel` | Borrowed `fire_dragons_wing_attack`, Similar to `item_lightning_god_slayer_black_static_barrage` | Give this version a compact two-wave zone. Use black broken arcs with bright lightning edges. |

### `memory_make`

34 spells. poke 16, burst 4, area 6, control 1, defence 3, movement 3, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Memory-Make: Burning Earth Dance · `burning_earth_dance` | Similar to `item_memory_make_memory_make_burning_refrain` | Give this version a small close-range knockback pulse. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Frozen Earth Rendition · `frozen_earth_rendition` | Similar to `item_memory_make_memory_make_constellation_recall` | Give this version a ring with warning at its outer edge. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Burning Refrain · `item_memory_make_memory_make_burning_refrain` | Similar to `burning_earth_dance` | Give this version an immediate wide sweep with reduced single-target damage. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Constellation Recall · `item_memory_make_memory_make_constellation_recall` | Similar to `frozen_earth_rendition` | Give this version one narrow lane that pierces. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Flash Note · `item_memory_make_memory_make_flash_note` | Similar to `memory_copy` | Give this version a slower hit that pierces a short line. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Kept Spark · `item_memory_make_memory_make_kept_spark` | Borrowed `fire_god_scythe`, Similar to `item_memory_make_memory_make_last_recollection` | Give this version a close-range two-step strike. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Last Recollection · `item_memory_make_memory_make_last_recollection` | Borrowed `fire_god_scythe`, Similar to `item_memory_make_memory_make_kept_spark` | Give this version a narrow fast hit with one clear contact point. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Layered Echo · `item_memory_make_memory_make_layered_echo` | Similar to `memory_copy` | Give this version a slower hit that pierces a short line. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Mirror Recall · `item_memory_make_memory_make_mirror_recall` | Similar to `burning_earth_dance` | Give this version an immediate wide sweep with reduced single-target damage. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Palimpsest Wave · `item_memory_make_memory_make_palimpsest_wave` | Similar to `frozen_earth_rendition` | Give this version one narrow lane that pierces. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Reflected Thought · `item_memory_make_memory_make_reflected_thought` | Borrowed `god_slayer_ball`, Similar to `memory_make_line_of_ancient_master_swordsmen` | Give this version a slower hit that pierces a short line. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Rewritten Guard · `item_memory_make_memory_make_rewritten_guard` | Borrowed `iron_dragon_scales`, Similar to `memory_make_mirror_shield` | Give this version a timed melee counter with a visible expiry. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Unforgotten Flame · `item_memory_make_memory_make_unforgotten_flame` | Borrowed `god_slayer_ball`, Similar to `memory_make_line_of_ancient_master_swordsmen` | Give this version a narrow fast hit with one clear contact point. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Winter Memory · `item_memory_make_memory_make_winter_memory` | Borrowed `dragon_fist`, Similar to `memory_make_sword_of_frozen_black_lightning` | Give this version a slower hit that pierces a short line. Use layered recreations with a visible double-exposure echo. |
| Memory Copy · `memory_copy` | Similar to `item_memory_make_memory_make_flash_note` | Give this version a close-range two-step strike. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Blade of Flashing Lightning · `memory_make_blade_of_flashing_lightning` | Similar to `burning_earth_dance` | Give this version a small close-range knockback pulse. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Colorful Slashing Attack Flames · `memory_make_colorful_slashing_attack_flames` | Similar to `frozen_earth_rendition` | Give this version a ring with warning at its outer edge. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Line of Ancient Master Swordsmen · `memory_make_line_of_ancient_master_swordsmen` | Borrowed `god_slayer_ball`, Similar to `item_memory_make_memory_make_reflected_thought` | Give this version a close-range two-step strike. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Mirror Shield · `memory_make_mirror_shield` | Borrowed `iron_dragon_scales`, Similar to `item_memory_make_memory_make_rewritten_guard` | Give this version a frontal ward with two hits. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Shadow Bind · `memory_make_shadow_bind` | Borrowed `luminous_minutes` | Keep its bind timing and replace the donor silhouette. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Showering Ancient Wisdom · `memory_make_showering_ancient_wisdom` | Borrowed `shatter_line` | Keep its lane timing and replace the donor silhouette. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Shrine of Turbulent Fang · `memory_make_shrine_of_turbulent_fang` | Borrowed `fire_god_scythe`, Similar to `item_memory_make_memory_make_kept_spark` | Give this version a narrow fast hit with one clear contact point. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Sword of Frozen Black Lightning · `memory_make_sword_of_frozen_black_lightning` | Borrowed `dragon_fist`, Similar to `item_memory_make_memory_make_winter_memory` | Give this version a slower hit that pierces a short line. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Echo of the First Blade · `pool_b_memory_make_echo_of_the_first_blade` | Borrowed `dragon_fist`, Similar to `item_memory_make_memory_make_winter_memory` | Give this version a slower hit that pierces a short line. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Footsteps Recalled · `pool_b_memory_make_footsteps_recalled` | Borrowed `god_slayer_ball`, Similar to `item_memory_make_memory_make_reflected_thought` | Give this version a close-range two-step strike. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Lessons in Lightning · `pool_b_memory_make_lessons_in_lightning` | Borrowed `fire_god_scythe`, Similar to `item_memory_make_memory_make_kept_spark` | Give this version a narrow fast hit with one clear contact point. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Mirror of Yesterday · `pool_b_memory_make_mirror_of_yesterday` | Borrowed `god_slayer_ball`, Similar to `item_memory_make_memory_make_reflected_thought` | Give this version a slower hit that pierces a short line. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Remembered Parry · `pool_b_memory_make_remembered_parry` | Borrowed `iron_dragon_scales`, Similar to `item_memory_make_memory_make_rewritten_guard` | Give this version a timed melee counter with a visible expiry. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: Repeated Barrage · `pool_b_memory_make_repeated_barrage` | Borrowed `crash_fist` | Keep its dash timing and replace the donor silhouette. Use layered recreations with a visible double-exposure echo. |
| Memory-Make: The Frozen Archive · `pool_b_memory_make_the_frozen_archive` | Borrowed `fire_god_scythe`, Similar to `item_memory_make_memory_make_kept_spark` | Give this version a slower hit that pierces a short line. Use layered recreations with a visible double-exposure echo. |

### `poison_dragon_slayer`

34 spells. poke 18, burst 4, area 5, control 0, defence 2, movement 4, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Corrosive Coil · `item_poison_dragon_slayer_corrosive_coil` | Borrowed `god_slayer_ball`, Similar to `item_poison_dragon_slayer_spitting_claw` | Give this version a slower hit that pierces a short line. Use venom droplets and a smoky violet toxin fringe. |
| Flask Spill · `item_poison_dragon_slayer_flask_spill` | Borrowed `god_slayer_ball`, Similar to `item_poison_dragon_slayer_spitting_claw` | Give this version a close-range two-step strike. Use venom droplets and a smoky violet toxin fringe. |
| Fume Curtain · `item_poison_dragon_slayer_fume_curtain` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_poison_dragon_slayer_sheathed_fang` | Give this version a narrow fast hit with one clear contact point. Use venom droplets and a smoky violet toxin fringe. |
| Lacrima Venom Fang · `item_poison_dragon_slayer_lacrima_venom_fang` | Similar to `item_poison_dragon_slayer_toxin_rake` | Give this version a slower hit that pierces a short line. Use venom droplets and a smoky violet toxin fringe. |
| Serpent Cloudburst · `item_poison_dragon_slayer_serpent_cloudburst` | Borrowed `holy_nova`, Similar to `poison_dragons_rot_burst` | Give this version an immediate wide sweep with reduced single-target damage. Use venom droplets and a smoky violet toxin fringe. |
| Sheathed Fang · `item_poison_dragon_slayer_sheathed_fang` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_poison_dragon_slayer_fume_curtain` | Give this version a narrow fast hit with one clear contact point. Use venom droplets and a smoky violet toxin fringe. |
| Spitting Claw · `item_poison_dragon_slayer_spitting_claw` | Borrowed `god_slayer_ball`, Similar to `item_poison_dragon_slayer_corrosive_coil` | Give this version a slower hit that pierces a short line. Use venom droplets and a smoky violet toxin fringe. |
| Toxin Rake · `item_poison_dragon_slayer_toxin_rake` | Similar to `item_poison_dragon_slayer_lacrima_venom_fang` | Give this version a close-range two-step strike. Use venom droplets and a smoky violet toxin fringe. |
| Toxin Resonance · `item_poison_dragon_slayer_toxin_resonance` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_poison_dragon_slayer_sheathed_fang` | Give this version a narrow fast hit with one clear contact point. Use venom droplets and a smoky violet toxin fringe. |
| Venom Coil · `item_poison_dragon_slayer_venom_coil` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_poison_dragon_slayer_fume_curtain` | Give this version a slower hit that pierces a short line. Use venom droplets and a smoky violet toxin fringe. |
| Venom Prick · `item_poison_dragon_slayer_venom_prick` | Borrowed `god_slayer_ball` | Keep its projectile timing and replace the donor silhouette. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Fang Thrust · `poison_dragons_fang_thrust` | Borrowed `god_slayer_ball`, Similar to `item_poison_dragon_slayer_flask_spill` | Give this version a narrow fast hit with one clear contact point. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Jaw · `poison_dragons_jaw` | Borrowed `crash_fist`, Similar to `pool_b_poison_dragons_venom_barb` | Give this version a forward step with a soft landing push. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Rot Burst · `poison_dragons_rot_burst` | Borrowed `holy_nova`, Similar to `item_poison_dragon_slayer_serpent_cloudburst` | Give this version a small close-range knockback pulse. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Scale Fangs · `poison_dragons_scale` | Similar to `poison_dragons_spiral_jaw` | Give this version a ring with warning at its outer edge. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Sharp Horn · `poison_dragons_sharp_horn` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_poison_dragon_slayer_fume_curtain` | Give this version a close-range two-step strike. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Spiral Jaw · `poison_dragons_spiral_jaw` | Similar to `poison_dragons_scale` | Give this version one narrow lane that pierces. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Toxic Wall · `poison_dragons_toxic_wall` | Borrowed `iron_dragon_scales`, Similar to `pool_b_poison_dragons_miasma_mantle` | Give this version a short aura that cuts projectile damage. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Twin Fang · `poison_dragons_twin_fang` | Similar to `item_poison_dragon_slayer_lacrima_venom_fang` | Give this version a close-range two-step strike. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Twin Wings · `poison_dragons_twin_wings` | Similar to `poison_mist` | Give this version a small close-range knockback pulse. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Venom Rain · `poison_dragons_venom_rain` | Borrowed `god_slayer_burst` | Keep its rain timing and replace the donor silhouette. Use venom droplets and a smoky violet toxin fringe. |
| Poison Mist · `poison_mist` | Similar to `poison_dragons_twin_wings` | Give this version an immediate wide sweep with reduced single-target damage. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Corrosive Bite · `pool_b_poison_dragons_corrosive_bite` | Borrowed `photon_slicer` | Keep its strike timing and replace the donor silhouette. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Fang Scatter · `pool_b_poison_dragons_fang_scatter` | Borrowed `dragon_fist` | Keep its strike timing and replace the donor silhouette. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Miasma Mantle · `pool_b_poison_dragons_miasma_mantle` | Borrowed `iron_dragon_scales`, Similar to `poison_dragons_toxic_wall` | Give this version a timed melee counter with a visible expiry. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Noxious Coil · `pool_b_poison_dragons_noxious_coil` | Borrowed `god_slayer_ball`, Similar to `item_poison_dragon_slayer_flask_spill` | Give this version a narrow fast hit with one clear contact point. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Numbing Scratch · `pool_b_poison_dragons_numbing_scratch` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_poison_dragon_slayer_fume_curtain` | Give this version a slower hit that pierces a short line. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Venom Barb · `pool_b_poison_dragons_venom_barb` | Borrowed `crash_fist`, Similar to `poison_dragons_jaw` | Give this version a retreat with a visible endpoint. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Venom Eclipse · `pool_b_poison_dragons_venom_eclipse` | Borrowed `holy_nova` | Keep its burst timing and replace the donor silhouette. Use venom droplets and a smoky violet toxin fringe. |
| Poison Dragon's Viper Wheel · `pool_b_poison_dragons_viper_wheel` | Similar to `poison_dragons_scale` | Give this version a ring with warning at its outer edge. Use venom droplets and a smoky violet toxin fringe. |

### `script_magic`

39 spells. poke 7, burst 3, area 7, control 8, defence 4, movement 8, setup 1, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Dark Écriture: Fear · `dark_ecriture_fear` | Similar to `dark_ecriture_sleep` | Give this version a brief interrupt with a narrow tell. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Pain · `dark_ecriture_pain` | Similar to `item_script_magic_jutsu_shiki_closed_clause` | Give this version a short one-target pin. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Ruin · `dark_ecriture_ruin` | Borrowed `water_cane`, Similar to `item_script_magic_dark_ecriture_blot` | Give this version a compact two-wave zone. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Shield · `dark_ecriture_shield` | Similar to `dark_ecriture_wings` | Give this version a frontal ward with two hits. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Silence · `dark_ecriture_silence` | Borrowed `moon_flash`, Similar to `item_script_magic_dark_ecriture_etched_lunge` | Give this version a forward step with a soft landing push. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Sleep · `dark_ecriture_sleep` | Similar to `dark_ecriture_fear` | Give this version a brief interrupt with a narrow tell. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Slow · `dark_ecriture_slow` | Borrowed `falcon_heavenward`, Similar to `pool_b_dark_ecriture_panic` | Give this version a short lateral escape. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Suffering · `dark_ecriture_suffering` | Borrowed `rock_avalanche`, Similar to `pool_b_jutsu_shiki_closed_circle` | Give this version a delayed tight burst with a ground tell. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Wings · `dark_ecriture_wings` | Similar to `dark_ecriture_shield` | Give this version a frontal ward with two hits. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Binding Point · `item_script_magic_dark_ecriture_binding_point` | Similar to `dark_ecriture_fear` | Give this version a wider slow zone with no direct hold. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Blot · `item_script_magic_dark_ecriture_blot` | Borrowed `water_cane`, Similar to `dark_ecriture_ruin` | Give this version a compact two-wave zone. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Dark Margin · `item_script_magic_dark_ecriture_dark_margin` | Borrowed `giant_grip`, Similar to `item_script_magic_dark_ecriture_steel_margin` | Give this version a narrow fast hit with one clear contact point. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Erasure · `item_script_magic_dark_ecriture_erasure` | Borrowed `water_cane`, Similar to `item_script_magic_dark_ecriture_redaction` | Give this version a ring with warning at its outer edge. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Etched Lunge · `item_script_magic_dark_ecriture_etched_lunge` | Borrowed `moon_flash`, Similar to `dark_ecriture_silence` | Give this version a retreat with a visible endpoint. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Redaction · `item_script_magic_dark_ecriture_redaction` | Borrowed `water_cane`, Similar to `item_script_magic_dark_ecriture_erasure` | Give this version one narrow lane that pierces. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Score · `item_script_magic_dark_ecriture_score` | Borrowed `water_cane`, Similar to `dark_ecriture_ruin` | Give this version a ring with warning at its outer edge. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Smudge · `item_script_magic_dark_ecriture_smudge` | Borrowed `giant_grip`, Similar to `item_script_magic_dark_ecriture_steel_margin` | Give this version a close-range two-step strike. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Steel Margin · `item_script_magic_dark_ecriture_steel_margin` | Borrowed `giant_grip`, Similar to `item_script_magic_dark_ecriture_dark_margin` | Give this version a narrow fast hit with one clear contact point. Use purple rune clauses and glowing boundary marks. |
| Jutsu Shiki: Boundary Seal · `item_script_magic_jutsu_shiki_boundary_seal` | Similar to `dark_ecriture_fear` | Give this version a wider slow zone with no direct hold. Use purple rune clauses and glowing boundary marks. |
| Jutsu Shiki: Closed Clause · `item_script_magic_jutsu_shiki_closed_clause` | Similar to `dark_ecriture_pain` | Give this version a brief interrupt with a narrow tell. Use purple rune clauses and glowing boundary marks. |
| Jutsu Shiki: Final Clause · `item_script_magic_jutsu_shiki_final_clause` | Borrowed `giant_grip`, Similar to `item_script_magic_dark_ecriture_dark_margin` | Give this version a narrow fast hit with one clear contact point. Use purple rune clauses and glowing boundary marks. |
| Jutsu Shiki · `jutsu_shiki` | Borrowed `giant_grip`, Similar to `item_script_magic_dark_ecriture_dark_margin` | Give this version a slower hit that pierces a short line. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Black Edict · `pool_b_dark_ecriture_black_edict` | Borrowed `rock_avalanche` | Keep its burst timing and replace the donor silhouette. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Countermark · `pool_b_dark_ecriture_countermark` | Borrowed `giant_grip`, Similar to `item_script_magic_dark_ecriture_dark_margin` | Give this version a narrow fast hit with one clear contact point. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Numbness · `pool_b_dark_ecriture_numbness` | Borrowed `moon_flash`, Similar to `dark_ecriture_silence` | Give this version a forward step with a soft landing push. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Panic · `pool_b_dark_ecriture_panic` | Borrowed `falcon_heavenward`, Similar to `dark_ecriture_slow` | Give this version a retreat with a visible endpoint. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Severance · `pool_b_dark_ecriture_severance` | Borrowed `lightning_body` | Keep its dash timing and replace the donor silhouette. Use purple rune clauses and glowing boundary marks. |
| Dark Écriture: Thorn Script · `pool_b_dark_ecriture_thorn_script` | Borrowed `water_cane`, Similar to `dark_ecriture_ruin` | Give this version a ring with warning at its outer edge. Use purple rune clauses and glowing boundary marks. |
| Jutsu Shiki: Binding Clause · `pool_b_jutsu_shiki_binding_clause` | Similar to `item_script_magic_dark_ecriture_binding_point` | Give this version a brief interrupt with a narrow tell. Use purple rune clauses and glowing boundary marks. |
| Jutsu Shiki: Closed Circle · `pool_b_jutsu_shiki_closed_circle` | Borrowed `rock_avalanche`, Similar to `dark_ecriture_suffering` | Give this version a small close-range knockback pulse. Use purple rune clauses and glowing boundary marks. |
| Rune Trap · `rune_trap` | Borrowed `human_possession` | Keep its bind timing and replace the donor silhouette. Use purple rune clauses and glowing boundary marks. |

### `seith_magic`

34 spells. poke 16, burst 0, area 5, control 5, defence 5, movement 2, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Baryon Formation · `baryon_formation` | Similar to `item_seith_magic_doll_encirclement` | Give this version a narrow fast hit with one clear contact point. Use teal soul flames with visible totems forming the pattern. |
| Crumble · `crumble` | Borrowed `wind_edge`, Similar to `item_seith_magic_totem_tap` | Give this version a ring with warning at its outer edge. Use teal soul flames with visible totems forming the pattern. |
| Doll Volley · `doll_volley` | Borrowed `giant_palm`, Similar to `item_seith_magic_orbit_reversal` | Give this version a narrow fast hit with one clear contact point. Use teal soul flames with visible totems forming the pattern. |
| Figure Eyes · `figure_eyes` | Borrowed `talus`, Similar to `item_seith_magic_spool_lash` | Give this version a slower hit that pierces a short line. Use teal soul flames with visible totems forming the pattern. |
| Human Possession · `human_possession` | Similar to `item_seith_magic_totem_interpose` | Give this version a brief interrupt with a narrow tell. Use teal soul flames with visible totems forming the pattern. |
| Doll Encirclement · `item_seith_magic_doll_encirclement` | Similar to `baryon_formation` | Give this version a narrow fast hit with one clear contact point. Use teal soul flames with visible totems forming the pattern. |
| Fivefold Volley · `item_seith_magic_fivefold_volley` | Similar to `baryon_formation` | Give this version a slower hit that pierces a short line. Use teal soul flames with visible totems forming the pattern. |
| Mask Phalanx · `item_seith_magic_mask_phalanx` | Borrowed `snow_dragon`, Similar to `soul_lantern` | Give this version one narrow lane that pierces. Use teal soul flames with visible totems forming the pattern. |
| Orbit Crossfire · `item_seith_magic_orbit_crossfire` | Similar to `line_formation` | Give this version a slower hit that pierces a short line. Use teal soul flames with visible totems forming the pattern. |
| Orbit Reversal · `item_seith_magic_orbit_reversal` | Borrowed `giant_palm`, Similar to `doll_volley` | Give this version a close-range two-step strike. Use teal soul flames with visible totems forming the pattern. |
| Pinwheel Formation · `item_seith_magic_pinwheel_formation` | Borrowed `giant_grip`, Similar to `spirit_lance` | Give this version a narrow fast hit with one clear contact point. Use teal soul flames with visible totems forming the pattern. |
| Ring Formation · `item_seith_magic_ring_formation` | Similar to `baryon_formation` | Give this version a slower hit that pierces a short line. Use teal soul flames with visible totems forming the pattern. |
| Spool Lash · `item_seith_magic_spool_lash` | Borrowed `talus`, Similar to `figure_eyes` | Give this version a close-range two-step strike. Use teal soul flames with visible totems forming the pattern. |
| Totem Interpose · `item_seith_magic_totem_interpose` | Similar to `human_possession` | Give this version a short one-target pin. Use teal soul flames with visible totems forming the pattern. |
| Totem Tap · `item_seith_magic_totem_tap` | Borrowed `wind_edge`, Similar to `crumble` | Give this version a ring with warning at its outer edge. Use teal soul flames with visible totems forming the pattern. |
| Twin Spool Guard · `item_seith_magic_twin_spool_guard` | Borrowed `dark_ecriture_wings`, Similar to `pool_b_orbiting_ward` | Give this version a timed melee counter with a visible expiry. Use teal soul flames with visible totems forming the pattern. |
| Line Formation · `line_formation` | Similar to `item_seith_magic_orbit_crossfire` | Give this version a narrow fast hit with one clear contact point. Use teal soul flames with visible totems forming the pattern. |
| Chevron Formation · `pool_b_chevron_formation` | Similar to `baryon_formation` | Give this version a slower hit that pierces a short line. Use teal soul flames with visible totems forming the pattern. |
| Orbiting Ward · `pool_b_orbiting_ward` | Borrowed `dark_ecriture_wings`, Similar to `item_seith_magic_twin_spool_guard` | Give this version a frontal ward with two hits. Use teal soul flames with visible totems forming the pattern. |
| Pivot Formation · `pool_b_pivot_formation` | Similar to `baryon_formation` | Give this version a slower hit that pierces a short line. Use teal soul flames with visible totems forming the pattern. |
| Spirit Crossbeam · `pool_b_spirit_crossbeam` | Borrowed `talus` | Keep its lane timing and replace the donor silhouette. Use teal soul flames with visible totems forming the pattern. |
| Star Formation · `pool_b_star_formation` | Borrowed `giant_palm`, Similar to `doll_volley` | Give this version a narrow fast hit with one clear contact point. Use teal soul flames with visible totems forming the pattern. |
| Totem Pincer · `pool_b_totem_pincer` | Similar to `human_possession` | Give this version a wider slow zone with no direct hold. Use teal soul flames with visible totems forming the pattern. |
| Totem Pinwheel · `pool_b_totem_pinwheel` | Similar to `human_possession` | Give this version a brief interrupt with a narrow tell. Use teal soul flames with visible totems forming the pattern. |
| Puppet Chain · `puppet_chain` | Similar to `human_possession` | Give this version a short one-target pin. Use teal soul flames with visible totems forming the pattern. |
| Soul Lantern · `soul_lantern` | Borrowed `snow_dragon`, Similar to `item_seith_magic_mask_phalanx` | Give this version a compact two-wave zone. Use teal soul flames with visible totems forming the pattern. |
| Spirit Lance · `spirit_lance` | Borrowed `giant_grip`, Similar to `item_seith_magic_pinwheel_formation` | Give this version a narrow fast hit with one clear contact point. Use teal soul flames with visible totems forming the pattern. |
| Totem Guard · `totem_guard` | Borrowed `dark_ecriture_wings`, Similar to `item_seith_magic_twin_spool_guard` | Give this version a short aura that cuts projectile damage. Use teal soul flames with visible totems forming the pattern. |
| Victory Formation · `victory_formation` | Similar to `baryon_formation` | Give this version a close-range two-step strike. Use teal soul flames with visible totems forming the pattern. |

### `sensory_link`

34 spells. poke 7, burst 4, area 14, control 5, defence 1, movement 2, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Gilded Chorus · `item_sensory_link_gilded_chorus` | Similar to `item_sensory_link_gilded_spindle` | Give this version one narrow lane that pierces. Use twin magenta threads linking caster and target. |
| Gilded Spindle · `item_sensory_link_gilded_spindle` | Similar to `item_sensory_link_gilded_chorus` | Give this version a ring with warning at its outer edge. Use twin magenta threads linking caster and target. |
| Linked Reprieve · `item_sensory_link_linked_reprieve` | Borrowed `mist_veil`, Similar to `item_sensory_link_spun_ward` | Give this version an immediate wide sweep with reduced single-target damage. Use twin magenta threads linking caster and target. |
| Maguilty Weave · `item_sensory_link_maguilty_weave` | Similar to `item_sensory_link_gilded_chorus` | Give this version one narrow lane that pierces. Use twin magenta threads linking caster and target. |
| Rebound Thread · `item_sensory_link_rebound_thread` | Similar to `item_sensory_link_gilded_chorus` | Give this version a ring with warning at its outer edge. Use twin magenta threads linking caster and target. |
| Resonance Rain · `item_sensory_link_resonance_rain` | Borrowed `lightning_magic_chain_bolt` | Keep its rain timing and replace the donor silhouette. Use twin magenta threads linking caster and target. |
| Resonant Blades · `item_sensory_link_resonant_blades` | Similar to `item_sensory_link_gilded_chorus` | Give this version one narrow lane that pierces. Use twin magenta threads linking caster and target. |
| Second Pulse · `item_sensory_link_second_pulse` | Similar to `maguilty_sodom` | Give this version a slower hit that pierces a short line. Use twin magenta threads linking caster and target. |
| Severed Signal · `item_sensory_link_severed_signal` | Similar to `item_sensory_link_shared_echo` | Give this version a close-range two-step strike. Use twin magenta threads linking caster and target. |
| Shared Echo · `item_sensory_link_shared_echo` | Similar to `item_sensory_link_severed_signal` | Give this version a narrow fast hit with one clear contact point. Use twin magenta threads linking caster and target. |
| Spun Ward · `item_sensory_link_spun_ward` | Borrowed `mist_veil`, Similar to `item_sensory_link_linked_reprieve` | Give this version a delayed tight burst with a ground tell. Use twin magenta threads linking caster and target. |
| Link Snare · `link_snare` | Borrowed `dark_ecriture_fear` | Keep its bind timing and replace the donor silhouette. Use twin magenta threads linking caster and target. |
| Maguilty Bloom · `maguilty_bloom` | Borrowed `lightning_magic_chain_bolt`, Similar to `pool_b_maguilty_convergence` | Give this version a slower hit that pierces a short line. Use twin magenta threads linking caster and target. |
| Maguilty Chain · `maguilty_chain` | Borrowed `human_possession`, Similar to `pool_b_maguilty_tangle` | Give this version a brief interrupt with a narrow tell. Use twin magenta threads linking caster and target. |
| Maguilty Lash · `maguilty_lash` | Similar to `item_sensory_link_gilded_chorus` | Give this version one narrow lane that pierces. Use twin magenta threads linking caster and target. |
| Maguilty Pulse · `maguilty_pulse` | Borrowed `pleiades` | Keep its rain timing and replace the donor silhouette. Use twin magenta threads linking caster and target. |
| Maguilty Rain · `maguilty_rain` | Borrowed `gravity_meteor` | Keep its rain timing and replace the donor silhouette. Use twin magenta threads linking caster and target. |
| Maguilty Sodom · `maguilty_sodom` | Similar to `item_sensory_link_second_pulse` | Give this version a slower hit that pierces a short line. Use twin magenta threads linking caster and target. |
| Maguilty Ward · `maguilty_ward` | Borrowed `mist_veil`, Similar to `item_sensory_link_linked_reprieve` | Give this version an immediate wide sweep with reduced single-target damage. Use twin magenta threads linking caster and target. |
| Maguilty Convergence · `pool_b_maguilty_convergence` | Borrowed `lightning_magic_chain_bolt`, Similar to `maguilty_bloom` | Give this version a narrow fast hit with one clear contact point. Use twin magenta threads linking caster and target. |
| Maguilty Crosslink · `pool_b_maguilty_crosslink` | Similar to `item_sensory_link_gilded_chorus` | Give this version a ring with warning at its outer edge. Use twin magenta threads linking caster and target. |
| Maguilty Echo Needle · `pool_b_maguilty_echo_needle` | Similar to `item_sensory_link_gilded_chorus` | Give this version a compact two-wave zone. Use twin magenta threads linking caster and target. |
| Maguilty Empathy Ward · `pool_b_maguilty_empathy_ward` | Borrowed `dark_ecriture_wings` | Keep its aura timing and replace the donor silhouette. Use twin magenta threads linking caster and target. |
| Maguilty Heartline · `pool_b_maguilty_heartline` | Borrowed `mist_veil`, Similar to `item_sensory_link_linked_reprieve` | Give this version a delayed two-part payoff. Use twin magenta threads linking caster and target. |
| Maguilty Second Pulse · `pool_b_maguilty_second_pulse` | Borrowed `giant_grip` | Keep its strike timing and replace the donor silhouette. Use twin magenta threads linking caster and target. |
| Maguilty Suture · `pool_b_maguilty_suture` | Borrowed `mist_veil`, Similar to `item_sensory_link_linked_reprieve` | Give this version a small close-range knockback pulse. Use twin magenta threads linking caster and target. |
| Maguilty Tangle · `pool_b_maguilty_tangle` | Borrowed `human_possession`, Similar to `maguilty_chain` | Give this version a wider slow zone with no direct hold. Use twin magenta threads linking caster and target. |
| Sensory Link · `sensory_link` | Borrowed `dark_ecriture_pain`, Similar to `three_spread_sensory_link` | Give this version a short one-target pin. Use twin magenta threads linking caster and target. |
| Shared Wound · `shared_wound` | Similar to `item_sensory_link_gilded_chorus` | Give this version a compact two-wave zone. Use twin magenta threads linking caster and target. |
| Three Spread Sensory Link · `three_spread_sensory_link` | Borrowed `dark_ecriture_pain`, Similar to `sensory_link` | Give this version a short one-target pin. Use twin magenta threads linking caster and target. |

### `shadow_dragon_slayer`

38 spells. poke 13, burst 3, area 5, control 3, defence 1, movement 12, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Blackwing Slice · `item_shadow_dragon_slayer_blackwing_slice` | Borrowed `dragon_fist`, Similar to `item_shadow_dragon_slayer_clasp_ambush` | Give this version a narrow fast hit with one clear contact point. Use inky dragon silhouettes and shadow ribbons. |
| Clasp Ambush · `item_shadow_dragon_slayer_clasp_ambush` | Borrowed `dragon_fist`, Similar to `item_shadow_dragon_slayer_blackwing_slice` | Give this version a slower hit that pierces a short line. Use inky dragon silhouettes and shadow ribbons. |
| Dusk Bind · `item_shadow_dragon_slayer_dusk_bind` | Similar to `pool_b_shadow_dragons_ink_snare` | Give this version a brief interrupt with a narrow tell. Use inky dragon silhouettes and shadow ribbons. |
| Eclipse Step · `item_shadow_dragon_slayer_eclipse_step` | Borrowed `direct_line_rescue`, Similar to `pool_b_shadow_dragons_blackout_mantle` | Give this version a short lateral escape. Use inky dragon silhouettes and shadow ribbons. |
| Fade Step · `item_shadow_dragon_slayer_fade_step` | Borrowed `high_speed_rush` | Keep its dash timing and replace the donor silhouette. Use inky dragon silhouettes and shadow ribbons. |
| Lacrima Eclipse Fang · `item_shadow_dragon_slayer_lacrima_eclipse_fang` | Borrowed `god_slayer_ball` | Keep its projectile timing and replace the donor silhouette. Use inky dragon silhouettes and shadow ribbons. |
| Lightless Roar · `item_shadow_dragon_slayer_lightless_roar` | Borrowed `dragon_fist`, Similar to `item_shadow_dragon_slayer_blackwing_slice` | Give this version a narrow fast hit with one clear contact point. Use inky dragon silhouettes and shadow ribbons. |
| Midnight Wings · `item_shadow_dragon_slayer_midnight_wings` | Borrowed `dragon_fist`, Similar to `item_shadow_dragon_slayer_clasp_ambush` | Give this version a slower hit that pierces a short line. Use inky dragon silhouettes and shadow ribbons. |
| Shadowcoil Rush · `item_shadow_dragon_slayer_shadowcoil_rush` | Similar to `shadow_dragons_slash` | Give this version a retreat with a visible endpoint. Use inky dragon silhouettes and shadow ribbons. |
| Sootglass Slash · `item_shadow_dragon_slayer_sootglass_slash` | Borrowed `god_slayer_ball` | Keep its projectile timing and replace the donor silhouette. Use inky dragon silhouettes and shadow ribbons. |
| Umbral Tail Sweep · `item_shadow_dragon_slayer_umbral_tail_sweep` | Borrowed `burning_earth_dance`, Similar to `shadow_dragons_eclipse` | Give this version a delayed tight burst with a ground tell. Use inky dragon silhouettes and shadow ribbons. |
| Umbral Wing Rush · `item_shadow_dragon_slayer_umbral_wing_rush` | Borrowed `crash_fist`, Similar to `shadow_dragons_grasp` | Give this version a retreat with a visible endpoint. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Blackout Mantle · `pool_b_shadow_dragons_blackout_mantle` | Borrowed `direct_line_rescue`, Similar to `item_shadow_dragon_slayer_eclipse_step` | Give this version a short lateral escape. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Double Silhouette · `pool_b_shadow_dragons_double_silhouette` | Borrowed `dragon_fist`, Similar to `item_shadow_dragon_slayer_blackwing_slice` | Give this version a slower hit that pierces a short line. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Dusk Talon · `pool_b_shadow_dragons_dusk_talon` | Borrowed `god_slayer_ball`, Similar to `shadow_dragons_fang` | Give this version a close-range two-step strike. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Ink Snare · `pool_b_shadow_dragons_ink_snare` | Similar to `item_shadow_dragon_slayer_dusk_bind` | Give this version a short one-target pin. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Nightfold · `pool_b_shadow_dragons_nightfold` | Borrowed `poison_scale_fangs` | Keep its lane timing and replace the donor silhouette. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Sable Hook · `pool_b_shadow_dragons_sable_hook` | Borrowed `dragon_fist`, Similar to `item_shadow_dragon_slayer_blackwing_slice` | Give this version a close-range two-step strike. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Starless Maw · `pool_b_shadow_dragons_starless_maw` | Borrowed `burning_earth_dance` | Keep its burst timing and replace the donor silhouette. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Veiled Strike · `pool_b_shadow_dragons_veiled_strike` | Borrowed `high_speed_rush`, Similar to `shadow_dragons_dark_claw` | Give this version a forward step with a soft landing push. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Dark Claw · `shadow_dragons_dark_claw` | Borrowed `high_speed_rush`, Similar to `pool_b_shadow_dragons_veiled_strike` | Give this version a retreat with a visible endpoint. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Eclipse · `shadow_dragons_eclipse` | Borrowed `burning_earth_dance`, Similar to `item_shadow_dragon_slayer_umbral_tail_sweep` | Give this version a small close-range knockback pulse. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Fang · `shadow_dragons_fang` | Borrowed `god_slayer_ball`, Similar to `pool_b_shadow_dragons_dusk_talon` | Give this version a slower hit that pierces a short line. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Grasp · `shadow_dragons_grasp` | Borrowed `crash_fist`, Similar to `item_shadow_dragon_slayer_umbral_wing_rush` | Give this version a retreat with a visible endpoint. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Hollow Roar · `shadow_dragons_hollow_roar` | Borrowed `dragon_fist`, Similar to `item_shadow_dragon_slayer_blackwing_slice` | Give this version a narrow fast hit with one clear contact point. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Night Rain · `shadow_dragons_night_rain` | Borrowed `poison_scale_fangs` | Keep its rain timing and replace the donor silhouette. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Roar · `shadow_dragons_roar` | Similar to `white_shadow_dragons_rough_silk` | Give this version a compact two-wave zone. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Shade Wall · `shadow_dragons_shade_wall` | Borrowed `direct_line_rescue` | Keep its shield timing and replace the donor silhouette. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Slash · `shadow_dragons_slash` | Similar to `item_shadow_dragon_slayer_shadowcoil_rush` | Give this version a forward step with a soft landing push. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Umbra Dive · `shadow_dragons_umbra_dive` | Borrowed `dragon_fist`, Similar to `item_shadow_dragon_slayer_blackwing_slice` | Give this version a close-range two-step strike. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Step · `shadow_step` | Borrowed `direct_line_rescue`, Similar to `item_shadow_dragon_slayer_eclipse_step` | Give this version a retreat with a visible endpoint. Use inky dragon silhouettes and shadow ribbons. |
| Shadow Dragon's Waxwing Flash · `waxwing_flash` | Similar to `item_shadow_dragon_slayer_dusk_bind` | Give this version a short one-target pin. Use inky dragon silhouettes and shadow ribbons. |
| White Shadow Dragon's Eclipse Burst · `white_shadow_dragons_eclipse_burst` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use inky dragon silhouettes and shadow ribbons. |
| White Shadow Dragon's Rough Silk · `white_shadow_dragons_rough_silk` | Similar to `shadow_dragons_roar` | Give this version one narrow lane that pierces. Use inky dragon silhouettes and shadow ribbons. |
| White Shadow Dragon's Twilight Wing · `white_shadow_dragons_twilight_wing` | Borrowed `storm_shred` | Keep its lane timing and replace the donor silhouette. Use inky dragon silhouettes and shadow ribbons. |

### `sky_dragon_slayer`

34 spells. poke 11, burst 8, area 2, control 0, defence 4, movement 4, setup 0, finisher 0, support 5.

| Move | Finding | Proposal |
| --- | --- | --- |
| Armor · `armor` | Similar to `item_sky_dragon_slayer_chime_mending` | Give this version a short ally tether with an endpoint pulse. Use pale green dragon-wind streamlines. |
| Arms · `arms` | Borrowed `dragon_fist`, Similar to `item_sky_dragon_slayer_clearwind_breath` | Give this version a slower hit that pierces a short line. Use pale green dragon-wind streamlines. |
| Azure Wing Sweep · `item_sky_dragon_slayer_azure_wing_sweep` | Borrowed `holy_nova`, Similar to `sky_dragons_wave_wind` | Give this version a small close-range knockback pulse. Use pale green dragon-wind streamlines. |
| Chime Mending · `item_sky_dragon_slayer_chime_mending` | Similar to `armor` | Give this version a caster-centred recovery pulse. Use pale green dragon-wind streamlines. |
| Clearwind Breath · `item_sky_dragon_slayer_clearwind_breath` | Borrowed `dragon_fist`, Similar to `arms` | Give this version a close-range two-step strike. Use pale green dragon-wind streamlines. |
| Dragon's Uplift · `item_sky_dragon_slayer_dragons_uplift` | Borrowed `god_slayer_ball` | Keep its projectile timing and replace the donor silhouette. Use pale green dragon-wind streamlines. |
| Feather Lift · `item_sky_dragon_slayer_feather_lift` | Borrowed `dragon_fist` | Keep its strike timing and replace the donor silhouette. Use pale green dragon-wind streamlines. |
| Flute Wake · `item_sky_dragon_slayer_flute_wake` | Borrowed `god_slayer_ball`, Similar to `pool_b_sky_dragons_shelter_current` | Give this version a close-range two-step strike. Use pale green dragon-wind streamlines. |
| Kiteguard · `item_sky_dragon_slayer_kiteguard` | Similar to `armor` | Give this version a short ally tether with an endpoint pulse. Use pale green dragon-wind streamlines. |
| Restoring Draft · `item_sky_dragon_slayer_restoring_draft` | Borrowed `god_slayer_burst`, Similar to `sky_dragons_crushing_fang` | Give this version a delayed tight burst with a ground tell. Use pale green dragon-wind streamlines. |
| Restoring Note · `item_sky_dragon_slayer_restoring_note` | Borrowed `burning_earth_dance`, Similar to `milky_way` | Give this version an immediate wide sweep with reduced single-target damage. Use pale green dragon-wind streamlines. |
| Sky Scale Blessing · `item_sky_dragon_slayer_sky_scale_blessing` | Similar to `pool_b_deus_eques` | Give this version a frontal ward with two hits. Use pale green dragon-wind streamlines. |
| Skywake Burst · `item_sky_dragon_slayer_skywake_burst` | Borrowed `shatter_line`, Similar to `shattering_light_sky_drill` | Give this version a ring with warning at its outer edge. Use pale green dragon-wind streamlines. |
| Tailwind Pulse · `item_sky_dragon_slayer_tailwind_pulse` | Similar to `sky_dragons_claw` | Give this version a close-range two-step strike. Use pale green dragon-wind streamlines. |
| Leading Sky Arrow · `leading_sky_arrow` | Borrowed `god_slayer_ball`, Similar to `pool_b_sky_dragons_shelter_current` | Give this version a narrow fast hit with one clear contact point. Use pale green dragon-wind streamlines. |
| Milky Way · `milky_way` | Borrowed `burning_earth_dance`, Similar to `item_sky_dragon_slayer_restoring_note` | Give this version a delayed tight burst with a ground tell. Use pale green dragon-wind streamlines. |
| Deus Corona · `pool_b_deus_corona` | Borrowed `iron_dragon_scales` | Keep its aura timing and replace the donor silhouette. Use pale green dragon-wind streamlines. |
| Deus Eques · `pool_b_deus_eques` | Similar to `item_sky_dragon_slayer_sky_scale_blessing` | Give this version a short aura that cuts projectile damage. Use pale green dragon-wind streamlines. |
| Sky Dragon's Crosswind Step · `pool_b_sky_dragons_crosswind_step` | Borrowed `dragon_fist`, Similar to `arms` | Give this version a close-range two-step strike. Use pale green dragon-wind streamlines. |
| Sky Dragon's Healing Skyway · `pool_b_sky_dragons_healing_skyway` | Similar to `armor` | Give this version a short ally tether with an endpoint pulse. Use pale green dragon-wind streamlines. |
| Sky Dragon's Shelter Current · `pool_b_sky_dragons_shelter_current` | Borrowed `god_slayer_ball`, Similar to `item_sky_dragon_slayer_flute_wake` | Give this version a slower hit that pierces a short line. Use pale green dragon-wind streamlines. |
| Sky Dragon's Slipstream Relay · `pool_b_sky_dragons_slipstream_relay` | Borrowed `ice_devils_zeroth_destruction_fist` | Keep its strike timing and replace the donor silhouette. Use pale green dragon-wind streamlines. |
| Sky Dragon's Spiral Talon · `pool_b_sky_dragons_spiral_talon` | Borrowed `holy_nova`, Similar to `sky_dragons_wave_wind` | Give this version a small close-range knockback pulse. Use pale green dragon-wind streamlines. |
| Sky Dragon's Updraft Kick · `pool_b_sky_dragons_updraft_kick` | Borrowed `high_speed_rush`, Similar to `sky_dragons_roar` | Give this version a forward step with a soft landing push. Use pale green dragon-wind streamlines. |
| Shattering Light: Sky Drill · `shattering_light_sky_drill` | Borrowed `shatter_line`, Similar to `item_sky_dragon_slayer_skywake_burst` | Give this version a compact two-wave zone. Use pale green dragon-wind streamlines. |
| Sky Dragon's Claw · `sky_dragons_claw` | Similar to `item_sky_dragon_slayer_tailwind_pulse` | Give this version a narrow fast hit with one clear contact point. Use pale green dragon-wind streamlines. |
| Sky Dragon's Crushing Fang · `sky_dragons_crushing_fang` | Borrowed `god_slayer_burst`, Similar to `item_sky_dragon_slayer_restoring_draft` | Give this version a delayed tight burst with a ground tell. Use pale green dragon-wind streamlines. |
| Sky Dragon's Roar · `sky_dragons_roar` | Borrowed `high_speed_rush`, Similar to `pool_b_sky_dragons_updraft_kick` | Give this version a retreat with a visible endpoint. Use pale green dragon-wind streamlines. |
| Sky Dragon's Wave Wind · `sky_dragons_wave_wind` | Borrowed `holy_nova`, Similar to `item_sky_dragon_slayer_azure_wing_sweep` | Give this version a small close-range knockback pulse. Use pale green dragon-wind streamlines. |
| Troia · `troia` | Similar to `armor` | Give this version a narrow follow-up that reaches the nearest injured ally. Use pale green dragon-wind streamlines. |
| Vernier · `vernier` | Similar to `pool_b_deus_eques` | Give this version a frontal ward with two hits. Use pale green dragon-wind streamlines. |

### `sky_god_slayer`

34 spells. poke 11, burst 8, area 4, control 1, defence 0, movement 3, setup 0, finisher 1, support 6.

| Move | Finding | Proposal |
| --- | --- | --- |
| God Slayer Heal · `god_slayer_heal` | Borrowed `storm_mail`, Similar to `item_sky_god_slayer_black_chime_heal` | Give this version a narrow follow-up that reaches the nearest injured ally. Use dark wind hooks with pale cutting edges. |
| Heavenly God's Boreas · `heavenly_gods_boreas` | Similar to `item_sky_god_slayer_black_feather_dart` | Give this version one narrow lane that pierces. Use dark wind hooks with pale cutting edges. |
| Heavenly God's Dance · `heavenly_gods_dance` | Similar to `item_sky_god_slayer_black_gale_benediction` | Give this version a delayed tight burst with a ground tell. Use dark wind hooks with pale cutting edges. |
| Black Chime Heal · `item_sky_god_slayer_black_chime_heal` | Borrowed `storm_mail`, Similar to `god_slayer_heal` | Give this version a narrow follow-up that reaches the nearest injured ally. Use dark wind hooks with pale cutting edges. |
| Black Feather Dart · `item_sky_god_slayer_black_feather_dart` | Similar to `heavenly_gods_boreas` | Give this version one narrow lane that pierces. Use dark wind hooks with pale cutting edges. |
| Black Gale Benediction · `item_sky_god_slayer_black_gale_benediction` | Similar to `heavenly_gods_dance` | Give this version a delayed tight burst with a ground tell. Use dark wind hooks with pale cutting edges. |
| Black Wind Renewal · `item_sky_god_slayer_black_wind_renewal` | Borrowed `storm_mail`, Similar to `item_sky_god_slayer_sash_renewal` | Give this version a narrow follow-up that reaches the nearest injured ally. Use dark wind hooks with pale cutting edges. |
| Inkwind Slash · `item_sky_god_slayer_inkwind_slash` | Borrowed `fire_god_scythe`, Similar to `pool_b_sky_gods_night_current` | Give this version a narrow fast hit with one clear contact point. Use dark wind hooks with pale cutting edges. |
| Onyx Skyburst · `item_sky_god_slayer_onyx_skyburst` | Similar to `item_sky_god_slayer_black_gale_benediction` | Give this version an immediate wide sweep with reduced single-target damage. Use dark wind hooks with pale cutting edges. |
| Sash Renewal · `item_sky_god_slayer_sash_renewal` | Borrowed `storm_mail`, Similar to `god_slayer_heal` | Give this version a short ally tether with an endpoint pulse. Use dark wind hooks with pale cutting edges. |
| Shrine Dance · `item_sky_god_slayer_shrine_dance` | Borrowed `dragon_fist`, Similar to `pool_b_sky_gods_sable_updraft` | Give this version a slower hit that pierces a short line. Use dark wind hooks with pale cutting edges. |
| Shrine Tempest · `item_sky_god_slayer_shrine_tempest` | Borrowed `god_slayer_ball`, Similar to `sky_gods_spiral` | Give this version a close-range two-step strike. Use dark wind hooks with pale cutting edges. |
| Shrine Updraft · `item_sky_god_slayer_shrine_updraft` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `pool_b_sky_gods_ashen_wing` | Give this version a narrow fast hit with one clear contact point. Use dark wind hooks with pale cutting edges. |
| Tempest Offering · `item_sky_god_slayer_tempest_offering` | Borrowed `holy_nova`, Similar to `sky_gods_storm_crown` | Give this version a delayed tight burst with a ground tell. Use dark wind hooks with pale cutting edges. |
| Sky God's Ashen Wing · `pool_b_sky_gods_ashen_wing` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_sky_god_slayer_shrine_updraft` | Give this version a close-range two-step strike. Use dark wind hooks with pale cutting edges. |
| Sky God's Black Draft · `pool_b_sky_gods_black_draft` | Borrowed `crash_fist` | Keep its dash timing and replace the donor silhouette. Use dark wind hooks with pale cutting edges. |
| Sky God's Black Rainsquall · `pool_b_sky_gods_black_rainsquall` | Similar to `heavenly_gods_dance` | Give this version a delayed tight burst with a ground tell. Use dark wind hooks with pale cutting edges. |
| Sky God's Downburst Palm · `pool_b_sky_gods_downburst_palm` | Borrowed `holy_nova`, Similar to `sky_gods_storm_crown` | Give this version an immediate wide sweep with reduced single-target damage. Use dark wind hooks with pale cutting edges. |
| Sky God's Hollow Typhoon · `pool_b_sky_gods_hollow_typhoon` | Borrowed `holy_nova` | Keep its burst timing and replace the donor silhouette. Use dark wind hooks with pale cutting edges. |
| Sky God's Night Current · `pool_b_sky_gods_night_current` | Borrowed `fire_god_scythe`, Similar to `item_sky_god_slayer_inkwind_slash` | Give this version a slower hit that pierces a short line. Use dark wind hooks with pale cutting edges. |
| Sky God's Sable Updraft · `pool_b_sky_gods_sable_updraft` | Borrowed `dragon_fist`, Similar to `item_sky_god_slayer_shrine_dance` | Give this version a close-range two-step strike. Use dark wind hooks with pale cutting edges. |
| Sky God's Sealed Vent · `pool_b_sky_gods_sealed_vent` | Borrowed `iron_maiden` | Keep its bind timing and replace the donor silhouette. Use dark wind hooks with pale cutting edges. |
| Sky God's Black Gale · `sky_gods_black_gale` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_sky_god_slayer_shrine_updraft` | Give this version a close-range two-step strike. Use dark wind hooks with pale cutting edges. |
| Sky God's Dark Breeze · `sky_gods_dark_breeze` | Similar to `heavenly_gods_dance` | Give this version a small close-range knockback pulse. Use dark wind hooks with pale cutting edges. |
| Sky God's Feather · `sky_gods_feather` | Borrowed `fire_god_scythe`, Similar to `item_sky_god_slayer_inkwind_slash` | Give this version a slower hit that pierces a short line. Use dark wind hooks with pale cutting edges. |
| Sky God's Healing Wind · `sky_gods_healing_wind` | Borrowed `crash_fist` | Keep its aura timing and replace the donor silhouette. Use dark wind hooks with pale cutting edges. |
| Sky God's Spiral · `sky_gods_spiral` | Borrowed `god_slayer_ball`, Similar to `item_sky_god_slayer_shrine_tempest` | Give this version a narrow fast hit with one clear contact point. Use dark wind hooks with pale cutting edges. |
| Sky God's Storm Crown · `sky_gods_storm_crown` | Borrowed `holy_nova`, Similar to `item_sky_god_slayer_tempest_offering` | Give this version a delayed tight burst with a ground tell. Use dark wind hooks with pale cutting edges. |
| Sky God's Tempest Wall · `sky_gods_tempest_wall` | Borrowed `storm_mail`, Similar to `god_slayer_heal` | Give this version a narrow follow-up that reaches the nearest injured ally. Use dark wind hooks with pale cutting edges. |
| Sky God's Wind Lance · `sky_gods_wind_lance` | Borrowed `dragon_fist`, Similar to `item_sky_god_slayer_shrine_dance` | Give this version a narrow fast hit with one clear contact point. Use dark wind hooks with pale cutting edges. |

### `solid_script`

34 spells. poke 22, burst 1, area 3, control 2, defence 1, movement 4, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Solid Script: Cross Out · `item_solid_script_solid_script_cross_out` | Similar to `item_solid_script_solid_script_full_stop` | Give this version a narrow fast hit with one clear contact point. Use readable solid letters spelling the technique. |
| Solid Script: Double Line · `item_solid_script_solid_script_double_line` | Borrowed `blue_fire`, Similar to `item_solid_script_solid_script_visor` | Give this version a slower hit that pierces a short line. Use readable solid letters spelling the technique. |
| Solid Script: Edge · `item_solid_script_solid_script_edge` | Borrowed `maguilty_lash`, Similar to `pool_b_solid_script_break` | Give this version a compact two-wave zone. Use readable solid letters spelling the technique. |
| Solid Script: Fold · `item_solid_script_solid_script_fold` | Similar to `solid_script_fire` | Give this version a narrow fast hit with one clear contact point. Use readable solid letters spelling the technique. |
| Solid Script: Full Stop · `item_solid_script_solid_script_full_stop` | Similar to `item_solid_script_solid_script_cross_out` | Give this version a slower hit that pierces a short line. Use readable solid letters spelling the technique. |
| Solid Script: Read Ahead · `item_solid_script_solid_script_read_ahead` | Similar to `solid_script_fire` | Give this version a close-range two-step strike. Use readable solid letters spelling the technique. |
| Solid Script: Scratch · `item_solid_script_solid_script_scratch` | Borrowed `giant_grip` | Keep its strike timing and replace the donor silhouette. Use readable solid letters spelling the technique. |
| Solid Script: Seal · `item_solid_script_solid_script_seal` | Borrowed `giant_grip`, Similar to `pool_b_solid_script_step` | Give this version a slower hit that pierces a short line. Use readable solid letters spelling the technique. |
| Solid Script: Splinter · `item_solid_script_solid_script_splinter` | Similar to `item_solid_script_solid_script_stamp` | Give this version a close-range two-step strike. Use readable solid letters spelling the technique. |
| Solid Script: Stamp · `item_solid_script_solid_script_stamp` | Similar to `item_solid_script_solid_script_cross_out` | Give this version a narrow fast hit with one clear contact point. Use readable solid letters spelling the technique. |
| Solid Script: Stitch · `item_solid_script_solid_script_stitch` | Borrowed `ice_lance`, Similar to `solid_script_thunder` | Give this version a slower hit that pierces a short line. Use readable solid letters spelling the technique. |
| Solid Script: Visor · `item_solid_script_solid_script_visor` | Borrowed `blue_fire`, Similar to `item_solid_script_solid_script_double_line` | Give this version a close-range two-step strike. Use readable solid letters spelling the technique. |
| Solid Script: Anchor · `pool_b_solid_script_anchor` | Similar to `item_solid_script_solid_script_cross_out` | Give this version a narrow fast hit with one clear contact point. Use readable solid letters spelling the technique. |
| Solid Script: Break · `pool_b_solid_script_break` | Borrowed `maguilty_lash`, Similar to `item_solid_script_solid_script_edge` | Give this version a compact two-wave zone. Use readable solid letters spelling the technique. |
| Solid Script: Carriage · `pool_b_solid_script_carriage` | Borrowed `lightning_body`, Similar to `solid_script_drill` | Give this version a short lateral escape. Use readable solid letters spelling the technique. |
| Solid Script: Echo · `pool_b_solid_script_echo` | Borrowed `blue_fire`, Similar to `item_solid_script_solid_script_double_line` | Give this version a slower hit that pierces a short line. Use readable solid letters spelling the technique. |
| Solid Script: Prism · `pool_b_solid_script_prism` | Similar to `item_solid_script_solid_script_cross_out` | Give this version a close-range two-step strike. Use readable solid letters spelling the technique. |
| Solid Script: Shutter · `pool_b_solid_script_shutter` | Borrowed `mist_veil` | Keep its burst timing and replace the donor silhouette. Use readable solid letters spelling the technique. |
| Solid Script: Step · `pool_b_solid_script_step` | Borrowed `giant_grip`, Similar to `item_solid_script_solid_script_seal` | Give this version a slower hit that pierces a short line. Use readable solid letters spelling the technique. |
| Solid Script: Bullet · `solid_script_bullet` | Borrowed `giant_grip`, Similar to `item_solid_script_solid_script_seal` | Give this version a narrow fast hit with one clear contact point. Use readable solid letters spelling the technique. |
| Solid Script: Drill · `solid_script_drill` | Borrowed `lightning_body`, Similar to `pool_b_solid_script_carriage` | Give this version a forward step with a soft landing push. Use readable solid letters spelling the technique. |
| Solid Script: Fire · `solid_script_fire` | Similar to `item_solid_script_solid_script_fold` | Give this version a close-range two-step strike. Use readable solid letters spelling the technique. |
| Solid Script: Hole · `solid_script_hole` | Borrowed `dark_ecriture_fear` | Keep its bind timing and replace the donor silhouette. Use readable solid letters spelling the technique. |
| Solid Script: Iron · `solid_script_iron` | Similar to `item_solid_script_solid_script_cross_out` | Give this version a close-range two-step strike. Use readable solid letters spelling the technique. |
| Solid Script: Oil · `solid_script_oil` | Similar to `item_solid_script_solid_script_cross_out` | Give this version a narrow fast hit with one clear contact point. Use readable solid letters spelling the technique. |
| Solid Script: Shine · `solid_script_shine` | Borrowed `blue_fire`, Similar to `item_solid_script_solid_script_double_line` | Give this version a slower hit that pierces a short line. Use readable solid letters spelling the technique. |
| Solid Script: Silent · `solid_script_silent` | Borrowed `human_possession` | Keep its bind timing and replace the donor silhouette. Use readable solid letters spelling the technique. |
| Solid Script: Storm · `solid_script_storm` | Borrowed `tornado_shot` | Keep its projectile timing and replace the donor silhouette. Use readable solid letters spelling the technique. |
| Solid Script: Thunder · `solid_script_thunder` | Borrowed `ice_lance`, Similar to `item_solid_script_solid_script_stitch` | Give this version a close-range two-step strike. Use readable solid letters spelling the technique. |
| Solid Script: Water · `solid_script_water` | Borrowed `maguilty_lash`, Similar to `item_solid_script_solid_script_edge` | Give this version one narrow lane that pierces. Use readable solid letters spelling the technique. |

### `sword_magic`

76 spells. poke 16, burst 8, area 17, control 2, defence 15, movement 13, setup 4, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Adamantine: Barrier · `adamantine_barrier` | Borrowed `wool_wall` | Keep its wall timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Adamantine: Shield Bash · `adamantine_shield_bash` | Borrowed `regulus_impact` | Keep its dash timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Armadura Fairy: Glow Charge · `armadura_fairy_glow_charge` | Borrowed `regulus_impact` | Keep its dash timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Armadura Fairy: Fairy Shield · `armadura_fairy_shield` | Borrowed `storm_mail` | Keep its aura timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Armadura Fairy: Twin Fairy Swords · `armadura_fairy_twin_swords` | Similar to `heavens_wheel_sword_storm` | Give this version a close-range two-step strike. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Black Wing: Full Moon Flash · `armor_black_wing_moon_flash` | Borrowed `regulus_impact`, Similar to `nakagami_magic_sever` | Give this version a short lateral escape. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Ataraxia: Calm Thrust · `ataraxia_calm_thrust` | Similar to `lightning_empress_thunder_spear` | Give this version a ring with warning at its outer edge. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Ataraxia: Quiet Rain · `ataraxia_quiet_rain` | Borrowed `maguilty_rays` | Keep its rain timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Ataraxia: Stillness · `ataraxia_stillness` | Borrowed `dark_ecriture_reflection`, Similar to `sea_empress_undertow_guard` | Give this version a frontal ward with two hits. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Benizakura: Crimson Draw · `benizakura_crimson_draw` | Borrowed `regulus_impact`, Similar to `robe_of_yuen_elastic_slash` | Give this version a forward step with a soft landing push. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Benizakura: Focus Edge · `benizakura_focus_edge` | Borrowed `storm_mail`, Similar to `clear_heart_focus` | Give this version a timed melee counter with a visible expiry. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Black Wing: Dive · `black_wing_dive` | Borrowed `card_summon_lightning` | Keep its delayed burst timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Clear Heart: Focus · `clear_heart_focus` | Borrowed `storm_mail`, Similar to `benizakura_focus_edge` | Give this version a frontal ward with two hits. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Clear Heart: Twin Blade Dance · `clear_heart_twin_blade_dance` | Borrowed `regulus_impact`, Similar to `nakagami_magic_sever` | Give this version a forward step with a soft landing push. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Flame Empress: Blaze Cleave · `flame_empress_blaze_cleave` | Similar to `morning_star_twin_glow` | Give this version a close-range two-step strike. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Flame Empress: Heat Guard · `flame_empress_heat_guard` | Borrowed `storm_mail`, Similar to `giants_titan_brace` | Give this version a frontal ward with two hits. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Giant's Armor: De-Malevo-Lance · `giants_de_malevo_lance` | Borrowed `homing_shot` | Keep its projectile timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Giant's Armor: Titan Brace · `giants_titan_brace` | Borrowed `storm_mail`, Similar to `flame_empress_heat_guard` | Give this version a timed melee counter with a visible expiry. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Heart Kreuz: Cross Cut · `heart_kreuz_cross_cut` | Similar to `wind_god_sword` | Give this version one narrow lane that pierces. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Heaven's Wheel: Circle Sword · `heavens_wheel_circle_sword` | Similar to `requip_sword_storm` | Give this version a close-range two-step strike. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Heaven's Wheel: Pentagram Sword · `heavens_wheel_pentagram_sword` | Similar to `pool_b_requip_halberd_hook` | Give this version a narrow fast hit with one clear contact point. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Heaven's Wheel: Sword Storm · `heavens_wheel_sword_storm` | Similar to `armadura_fairy_twin_swords` | Give this version a slower hit that pierces a short line. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Iron Crusher: Ground Break · `iron_crusher_ground_break` | Borrowed `wool_bomb` | Keep its delayed burst timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Knight's Halberd: Sweeping Cleave · `knight_halberd_cleave` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Lightning Empress: Spear Volley · `lightning_empress_spear_volley` | Borrowed `card_summon_lightning` | Keep its delayed burst timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Lightning Empress: Thunder Spear · `lightning_empress_thunder_spear` | Similar to `ataraxia_calm_thrust` | Give this version a compact two-wave zone. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Morning Star: Twin Glow · `morning_star_twin_glow` | Similar to `flame_empress_blaze_cleave` | Give this version a slower hit that pierces a short line. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Nakagami: Heaven's Divide · `nakagami_heavens_divide` | Similar to `ataraxia_calm_thrust` | Give this version a compact two-wave zone. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Nakagami: Magic Sever · `nakagami_magic_sever` | Borrowed `regulus_impact`, Similar to `armor_black_wing_moon_flash` | Give this version a short lateral escape. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Nakagami: Robe Guard · `nakagami_robe_guard` | Borrowed `dark_ecriture_reflection`, Similar to `thousand_arms_multi_guard` | Give this version a short aura that cuts projectile damage. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Morning Star: Photon Slicer · `photon_slicer` | Similar to `ataraxia_calm_thrust` | Give this version a ring with warning at its outer edge. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Piercing Armor: Lance Thrust · `piercing_lance_thrust` | Borrowed `regulus_impact`, Similar to `rabbit_quick_slash` | Give this version a retreat with a visible endpoint. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Requip: Bladed Pinwheel · `pool_b_requip_bladed_pinwheel` | Borrowed `human_possession` | Keep its bind timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Requip: Buckler Check · `pool_b_requip_buckler_check` | Borrowed `magic_wind_palm`, Similar to `requip_axe_cleave` | Give this version a delayed tight burst with a ground tell. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Requip: Crossguard · `pool_b_requip_crossguard` | Borrowed `dark_ecriture_wings`, Similar to `requip_guard_shield` | Give this version a timed melee counter with a visible expiry. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Requip: Greatsword Descent · `pool_b_requip_greatsword_descent` | Borrowed `ice_lance`, Similar to `requip_hammer_fall` | Give this version a slower hit that pierces a short line. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Requip: Halberd Hook · `pool_b_requip_halberd_hook` | Similar to `heavens_wheel_pentagram_sword` | Give this version a close-range two-step strike. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Requip: Sabre Feint · `pool_b_requip_sabre_feint` | Similar to `heavens_wheel_pentagram_sword` | Give this version a narrow fast hit with one clear contact point. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Requip: Shield March · `pool_b_requip_shield_march` | Borrowed `mist_veil` | Keep its aura timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Purgatory: Hell Spike · `purgatory_hell_spike` | Similar to `ataraxia_calm_thrust` | Give this version a compact two-wave zone. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Purgatory: Mace Quake · `purgatory_mace_quake` | Borrowed `card_summon_lightning` | Keep its delayed burst timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Purgatory: Thorn Ring · `purgatory_thorn_ring` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Rabbit Armor: Quick Slash · `rabbit_quick_slash` | Borrowed `regulus_impact`, Similar to `piercing_lance_thrust` | Give this version a retreat with a visible endpoint. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Requip: Axe Cleave · `requip_axe_cleave` | Borrowed `magic_wind_palm`, Similar to `pool_b_requip_buckler_check` | Give this version a small close-range knockback pulse. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Requip: Blade Wheel · `requip_blade_wheel` | Borrowed `pleiades` | Keep its rain timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Requip: Guard Shield · `requip_guard_shield` | Borrowed `dark_ecriture_wings`, Similar to `pool_b_requip_crossguard` | Give this version a timed melee counter with a visible expiry. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Requip: Hammer Fall · `requip_hammer_fall` | Borrowed `ice_lance`, Similar to `pool_b_requip_greatsword_descent` | Give this version a narrow fast hit with one clear contact point. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Requip: Spear Rain · `requip_spear_rain` | Borrowed `giant_palm` | Keep its rain timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Requip: Sword Storm · `requip_sword_storm` | Similar to `heavens_wheel_circle_sword` | Give this version a close-range two-step strike. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Requip: Twin Blades · `requip_twin_blades` | Similar to `heavens_wheel_pentagram_sword` | Give this version a narrow fast hit with one clear contact point. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Requip: Whip Lash · `requip_whip_lash` | Borrowed `spark_shot` | Keep its burst timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Robe of Yūen: Elastic Slash · `robe_of_yuen_elastic_slash` | Borrowed `regulus_impact`, Similar to `benizakura_crimson_draw` | Give this version a retreat with a visible endpoint. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Robe of Yūen: Silk Snare · `robe_of_yuen_silk_snare` | Borrowed `card_lovers` | Keep its bind timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Sea Empress: Tidal Slash · `sea_empress_tidal_slash` | Similar to `ataraxia_calm_thrust` | Give this version a ring with warning at its outer edge. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Sea Empress: Undertow Guard · `sea_empress_undertow_guard` | Borrowed `dark_ecriture_reflection`, Similar to `ataraxia_stillness` | Give this version a timed melee counter with a visible expiry. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Seduction Armor: Sonic Slash · `seduction_sonic_slash` | Similar to `armadura_fairy_twin_swords` | Give this version a narrow fast hit with one clear contact point. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Seduction Armor: Swift Step · `seduction_swift_step` | Borrowed `storm_mail`, Similar to `benizakura_focus_edge` | Give this version a short aura that cuts projectile damage. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Tempered Pike: Long Thrust · `tempered_pike_long_thrust` | Borrowed `rifle_pierce_shot` | Keep its lane timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Thousand Arms: Multi-Guard · `thousand_arms_multi_guard` | Borrowed `dark_ecriture_reflection`, Similar to `nakagami_robe_guard` | Give this version a short aura that cuts projectile damage. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Thousand Arms: Scattering of Spirits · `thousand_arms_scattering_of_spirits` | Borrowed `lion_brilliance` | Keep its burst timing and replace the donor silhouette. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Wind God's Armor: Gale Ward · `wind_god_gale_ward` | Borrowed `dark_ecriture_reflection`, Similar to `nakagami_robe_guard` | Give this version a timed melee counter with a visible expiry. Use scarlet and steel weapon arcs keyed to the drawn armour. |
| Wind God's Armor: Wind God Sword · `wind_god_sword` | Similar to `heart_kreuz_cross_cut` | Give this version one narrow lane that pierces. Use scarlet and steel weapon arcs keyed to the drawn armour. |

### `teleport`

34 spells. poke 7, burst 3, area 1, control 3, defence 0, movement 19, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Direct Line: Ambush · `direct_line_ambush` | Borrowed `solid_script_fire` | Blink to the target's flank and land the short follow-up at the exit ring. Use split entry and exit rings with short positional afterimages. |
| Direct Line: Blink Strike · `direct_line_blink_strike` | Borrowed `dark_ecriture_fear`, Similar to `pool_b_direct_line_pinpoint` | Give this version a brief interrupt with a narrow tell. Use split entry and exit rings with short positional afterimages. |
| Direct Line: Doorway · `direct_line_doorway` | Borrowed `heavens_wheel_pentagram_sword`, Similar to `item_teleport_map_fold` | Give this version a narrow fast hit with one clear contact point. Use split entry and exit rings with short positional afterimages. |
| Direct Line: Drop · `direct_line_drop` | Similar to `direct_line_return_blade` | Give this version a forward step with a soft landing push. Use split entry and exit rings with short positional afterimages. |
| Direct Line: Escape · `direct_line_escape` | Borrowed `falcon_heavenward`, Similar to `item_teleport_compass_reversal` | Give this version a retreat with a visible endpoint. Use split entry and exit rings with short positional afterimages. |
| Direct Line: Pitfall · `direct_line_pitfall` | Borrowed `magic_wind_palm`, Similar to `item_teleport_blank_margin` | Give this version a small close-range knockback pulse. Use split entry and exit rings with short positional afterimages. |
| Direct Line: Return Blade · `direct_line_return_blade` | Similar to `direct_line_drop` | Give this version a short lateral escape. Use split entry and exit rings with short positional afterimages. |
| Direct Line: Scatter · `direct_line_scatter` | Borrowed `pleiades`, Mechanic belongs to a different school | Show three exit points around the aimed spot with a small pulse at each. Use split entry and exit rings with short positional afterimages. |
| Direct Line: Swap · `direct_line_swap` | Borrowed `human_possession` | Keep its bind timing and replace the donor silhouette. Use split entry and exit rings with short positional afterimages. |
| Blank Margin · `item_teleport_blank_margin` | Borrowed `magic_wind_palm`, Similar to `direct_line_pitfall` | Give this version a delayed tight burst with a ground tell. Use split entry and exit rings with short positional afterimages. |
| Compass Reversal · `item_teleport_compass_reversal` | Borrowed `falcon_heavenward`, Similar to `direct_line_escape` | Give this version a retreat with a visible endpoint. Use split entry and exit rings with short positional afterimages. |
| Crossing Cut · `item_teleport_crossing_cut` | Borrowed `solid_script_fire`, Mechanic belongs to a different school, Similar to `pool_b_direct_line_jump_cut` | Cut once through the seam between tightly spaced entry and exit portals. Use split entry and exit rings with short positional afterimages. |
| Map Fold · `item_teleport_map_fold` | Borrowed `heavens_wheel_pentagram_sword`, Similar to `direct_line_doorway` | Give this version a slower hit that pierces a short line. Use split entry and exit rings with short positional afterimages. |
| Waystone Flank · `item_teleport_waystone_flank` | Similar to `direct_line_drop` | Give this version a retreat with a visible endpoint. Use split entry and exit rings with short positional afterimages. |
| Waystone Intercept · `item_teleport_waystone_intercept` | Borrowed `heavens_wheel_pentagram_sword`, Similar to `direct_line_doorway` | Give this version a narrow fast hit with one clear contact point. Use split entry and exit rings with short positional afterimages. |
| Waystone Relay · `item_teleport_waystone_relay` | Borrowed `solid_script_fire`, Mechanic belongs to a different school, Similar to `pool_b_direct_line_jump_cut` | Mark a safe return position and expend the mark to return once. Use split entry and exit rings with short positional afterimages. |
| Direct Line: Backtrack · `pool_b_direct_line_backtrack` | Borrowed `magic_wind_palm`, Similar to `direct_line_pitfall` | Give this version a delayed tight burst with a ground tell. Use split entry and exit rings with short positional afterimages. |
| Direct Line: False Exit · `pool_b_direct_line_false_exit` | Borrowed `heavens_wheel_pentagram_sword`, Similar to `direct_line_doorway` | Give this version a narrow fast hit with one clear contact point. Use split entry and exit rings with short positional afterimages. |
| Direct Line: Far Side · `pool_b_direct_line_far_side` | Similar to `direct_line_drop` | Give this version a forward step with a soft landing push. Use split entry and exit rings with short positional afterimages. |
| Direct Line: Intercept · `pool_b_direct_line_intercept` | Borrowed `falcon_heavenward`, Similar to `direct_line_escape` | Give this version a retreat with a visible endpoint. Use split entry and exit rings with short positional afterimages. |
| Direct Line: Jump Cut · `pool_b_direct_line_jump_cut` | Borrowed `solid_script_fire`, Mechanic belongs to a different school, Similar to `item_teleport_crossing_cut` | Blink a short distance and slash outward from the exit point. Use split entry and exit rings with short positional afterimages. |
| Direct Line: Pinpoint · `pool_b_direct_line_pinpoint` | Borrowed `dark_ecriture_fear`, Similar to `direct_line_blink_strike` | Give this version a wider slow zone with no direct hold. Use split entry and exit rings with short positional afterimages. |
| Direct Line: Relay · `pool_b_direct_line_relay` | Similar to `direct_line_drop` | Give this version a retreat with a visible endpoint. Use split entry and exit rings with short positional afterimages. |

### `titan`

34 spells. poke 14, burst 6, area 5, control 0, defence 3, movement 5, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Giant: Body Wall · `giant_body_wall` | Borrowed `mist_veil` | Keep its shield timing and replace the donor silhouette. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Clap · `giant_clap` | Borrowed `purple_rain`, Mechanic belongs to a different school, Similar to `item_titan_oversized_hook` | Bring both palms together for a short, wide pressure cone. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Fist · `giant_fist` | Similar to `item_titan_full_weight_stomp` | Give this version a narrow fast hit with one clear contact point. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Grip · `giant_grip` | Similar to `giant_shoulder_charge` | Give this version a slower hit that pierces a short line. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Ground Pound · `giant_ground_pound` | Borrowed `heavens_wheel_circle_sword` | Make the fist's ground contact the centre of an outward knockback pulse. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Hammer Fist · `giant_hammer_fist` | Borrowed `magic_wind_palm`, Similar to `item_titan_heel_quake` | Give this version a small close-range knockback pulse. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Palm · `giant_palm` | Similar to `pool_b_giant_hammer_sweep` | Give this version a close-range two-step strike. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Pebble Flick · `giant_pebble_flick` | Borrowed `lightning_body`, Similar to `item_titan_braced_step` | Give this version a short lateral escape. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Shadow · `giant_shadow` | Borrowed `maguilty_lash`, Mechanic belongs to a different school, Similar to `item_titan_colossus_uppercut` | Use the outline of the giant as a brief front-facing guard with a short intimidation slow. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Shoulder Charge · `giant_shoulder_charge` | Similar to `giant_grip` | Give this version a close-range two-step strike. Use oversized limbs and grounded dust arcs at contact. |
| Braced Step · `item_titan_braced_step` | Borrowed `lightning_body`, Similar to `giant_pebble_flick` | Give this version a retreat with a visible endpoint. Use oversized limbs and grounded dust arcs at contact. |
| Broad Guard · `item_titan_broad_guard` | Borrowed `mist_veil`, Similar to `pool_b_giant_knee_guard` | Give this version a frontal ward with two hits. Use oversized limbs and grounded dust arcs at contact. |
| Colossus Hold · `item_titan_colossus_hold` | Borrowed `mist_veil` | Keep its burst timing and replace the donor silhouette. Use oversized limbs and grounded dust arcs at contact. |
| Colossus Uppercut · `item_titan_colossus_uppercut` | Borrowed `maguilty_lash`, Mechanic belongs to a different school, Similar to `giant_shadow` | Give the rising fist one close-range hit and a small upward launch. Use oversized limbs and grounded dust arcs at contact. |
| Full-Weight Stomp · `item_titan_full_weight_stomp` | Similar to `giant_fist` | Give this version a narrow fast hit with one clear contact point. Use oversized limbs and grounded dust arcs at contact. |
| Heel Quake · `item_titan_heel_quake` | Borrowed `magic_wind_palm`, Similar to `giant_hammer_fist` | Give this version a delayed tight burst with a ground tell. Use oversized limbs and grounded dust arcs at contact. |
| Oversized Hook · `item_titan_oversized_hook` | Borrowed `purple_rain`, Mechanic belongs to a different school, Similar to `giant_clap` | Swing a giant arm across a short cone with a lateral push. Use oversized limbs and grounded dust arcs at contact. |
| Titan Knuckle · `item_titan_titan_knuckle` | Similar to `giant_grip` | Give this version a narrow fast hit with one clear contact point. Use oversized limbs and grounded dust arcs at contact. |
| Titan's Double Fist · `item_titan_titans_double_fist` | Similar to `giant_grip` | Give this version a slower hit that pierces a short line. Use oversized limbs and grounded dust arcs at contact. |
| Titan's Falling Palm · `item_titan_titans_falling_palm` | Borrowed `purple_rain`, Mechanic belongs to a different school | Telegraph a palm overhead and strike once into a small area. Use oversized limbs and grounded dust arcs at contact. |
| Vambrace Hammer · `item_titan_vambrace_hammer` | Similar to `giant_grip` | Give this version a narrow fast hit with one clear contact point. Use oversized limbs and grounded dust arcs at contact. |
| Wristband Punch · `item_titan_wristband_punch` | Similar to `giant_fist` | Give this version a slower hit that pierces a short line. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Double Stomp · `pool_b_giant_double_stomp` | Borrowed `heavens_wheel_circle_sword` | Pulse twice from alternating footfalls with a short warning before each. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Hammer Sweep · `pool_b_giant_hammer_sweep` | Similar to `giant_palm` | Give this version a slower hit that pierces a short line. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Heel Tap · `pool_b_giant_heel_tap` | Borrowed `lightning_body`, Similar to `giant_pebble_flick` | Give this version a retreat with a visible endpoint. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Knee Guard · `pool_b_giant_knee_guard` | Borrowed `mist_veil`, Similar to `item_titan_broad_guard` | Give this version a frontal ward with two hits. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Overhead Clap · `pool_b_giant_overhead_clap` | Similar to `giant_grip` | Give this version a slower hit that pierces a short line. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Shoulder Drop · `pool_b_giant_shoulder_drop` | Borrowed `maguilty_lash`, Mechanic belongs to a different school, Similar to `giant_shadow` | Use a short shoulder rush that stops on the first target. Use oversized limbs and grounded dust arcs at contact. |
| Giant: Wide Palm · `pool_b_giant_wide_palm` | Borrowed `magic_wind_palm`, Similar to `giant_hammer_fist` | Give this version a small close-range knockback pulse. Use oversized limbs and grounded dust arcs at contact. |

### `water`

34 spells. poke 4, burst 11, area 12, control 2, defence 0, movement 4, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Backwater Catch · `item_water_backwater_catch` | Borrowed `maguilty_lash`, Similar to `water_claw` | Give this version one narrow lane that pierces. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Breakwater Ring · `item_water_breakwater_ring` | Borrowed `pleiades`, Similar to `item_water_rainwoven_wings` | Give this version a ring with warning at its outer edge. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Cloudburst Needles · `item_water_cloudburst_needles` | Similar to `item_water_runoff_spiral` | Give this version an immediate wide sweep with reduced single-target damage. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Droplet Dart · `item_water_droplet_dart` | Borrowed `blue_fire` | Keep its projectile timing and replace the donor silhouette. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Ebb Shears · `item_water_ebb_shears` | Similar to `item_water_reed_current` | Give this version a compact two-wave zone. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Flood Veil · `item_water_flood_veil` | Borrowed `mist_veil`, Similar to `item_water_shelter_from_the_rain` | Give this version a small close-range knockback pulse. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Rainwoven Wings · `item_water_rainwoven_wings` | Borrowed `pleiades`, Similar to `item_water_breakwater_ring` | Give this version a ring with warning at its outer edge. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Reed Current · `item_water_reed_current` | Similar to `item_water_ebb_shears` | Give this version a compact two-wave zone. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Runoff Spiral · `item_water_runoff_spiral` | Similar to `item_water_cloudburst_needles` | Give this version a small close-range knockback pulse. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Shelter from the Rain · `item_water_shelter_from_the_rain` | Borrowed `mist_veil`, Similar to `item_water_flood_veil` | Give this version a delayed tight burst with a ground tell. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Undercurrent Lash · `item_water_undercurrent_lash` | Borrowed `blue_fire`, Similar to `pool_b_driftwater_lance` | Give this version a close-range two-step strike. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Brackish Coil · `pool_b_brackish_coil` | Borrowed `lightning_body` | Keep its bind timing and replace the donor silhouette. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Driftwater Lance · `pool_b_driftwater_lance` | Borrowed `blue_fire`, Similar to `item_water_undercurrent_lash` | Keep its projectile timing and replace the donor silhouette. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Foam Screen · `pool_b_foam_screen` | Borrowed `mist_veil`, Similar to `item_water_flood_veil` | Give this version a small close-range knockback pulse. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Tidewall Break · `pool_b_tidewall_break` | Borrowed `mist_veil`, Similar to `item_water_flood_veil` | Give this version an immediate wide sweep with reduced single-target damage. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Undertow Lash · `pool_b_undertow_lash` | Similar to `item_water_ebb_shears` | Give this version one narrow lane that pierces. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Water Mantle · `pool_b_water_mantle` | Borrowed `mist_veil`, Similar to `item_water_flood_veil` | Give this version a delayed tight burst with a ground tell. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Sierra · `sierra` | Borrowed `lightning_body` | Keep its dash timing and replace the donor silhouette. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Tidal Sweep · `tidal_sweep` | Borrowed `pleiades`, Similar to `item_water_breakwater_ring` | Give this version one narrow lane that pierces. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Water Bubbles · `water_bubbles` | Borrowed `blue_fire`, Similar to `item_water_undercurrent_lash` | Give this version a close-range two-step strike. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Water Cane · `water_cane` | Similar to `item_water_ebb_shears` | Give this version one narrow lane that pierces. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Water Claw · `water_claw` | Borrowed `maguilty_lash`, Similar to `item_water_backwater_catch` | Give this version a ring with warning at its outer edge. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Water Cyclone · `water_cyclone` | Similar to `item_water_cloudburst_needles` | Give this version an immediate wide sweep with reduced single-target damage. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Water Dome · `water_dome` | Borrowed `mist_veil`, Similar to `item_water_flood_veil` | Give this version a small close-range knockback pulse. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Water Jigsaw · `water_jigsaw` | Similar to `item_water_ebb_shears` | Give this version a ring with warning at its outer edge. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Water Nebula · `water_nebula` | Similar to `item_water_cloudburst_needles` | Give this version a small close-range knockback pulse. Use curved water ribbons and glossy bubbles in Juvia's palette. |
| Water Ray · `water_ray` | Borrowed `moon_flash` | Keep its dash timing and replace the donor silhouette. Use curved water ribbons and glossy bubbles in Juvia's palette. |

### `white_dragon_slayer`

34 spells. poke 16, burst 4, area 4, control 0, defence 2, movement 7, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Holy Nova · `holy_nova` | Similar to `item_white_dragon_slayer_radiant_nova` | Give this version a delayed tight burst with a ground tell. Use white dragon crests and crisp luminous streaks. |
| Bright Rake · `item_white_dragon_slayer_bright_rake` | Borrowed `fire_god_scythe`, Similar to `pool_b_white_dragons_radiant_claw` | Give this version a narrow fast hit with one clear contact point. Use white dragon crests and crisp luminous streaks. |
| Full-Spectrum Roar · `item_white_dragon_slayer_full_spectrum_roar` | Borrowed `dragon_fist`, Similar to `item_white_dragon_slayer_white_afterimage` | Give this version a close-range two-step strike. Use white dragon crests and crisp luminous streaks. |
| Lacrima Stigma · `item_white_dragon_slayer_lacrima_stigma` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `white_dragons_iron_fist` | Give this version a narrow fast hit with one clear contact point. Use white dragon crests and crisp luminous streaks. |
| Marked Talon · `item_white_dragon_slayer_marked_talon` | Borrowed `fire_god_scythe`, Similar to `pool_b_white_dragons_radiant_claw` | Give this version a slower hit that pierces a short line. Use white dragon crests and crisp luminous streaks. |
| Prism Fang Ray · `item_white_dragon_slayer_prism_fang_ray` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `pool_b_white_dragons_gleam_step` | Give this version a close-range two-step strike. Use white dragon crests and crisp luminous streaks. |
| Radiant Nova · `item_white_dragon_slayer_radiant_nova` | Similar to `holy_nova` | Give this version a small close-range knockback pulse. Use white dragon crests and crisp luminous streaks. |
| Shard Halo · `item_white_dragon_slayer_shard_halo` | Similar to `item_white_dragon_slayer_white_dawn_fang` | Give this version a slower hit that pierces a short line. Use white dragon crests and crisp luminous streaks. |
| Stigma Pounce · `item_white_dragon_slayer_stigma_pounce` | Borrowed `high_speed_rush`, Similar to `pool_b_white_dragons_dazzling_wing` | Give this version a retreat with a visible endpoint. Use white dragon crests and crisp luminous streaks. |
| Sunlit Talon · `item_white_dragon_slayer_sunlit_talon` | Borrowed `dragon_fist`, Similar to `item_white_dragon_slayer_white_afterimage` | Give this version a narrow fast hit with one clear contact point. Use white dragon crests and crisp luminous streaks. |
| White Afterimage · `item_white_dragon_slayer_white_afterimage` | Borrowed `dragon_fist`, Similar to `item_white_dragon_slayer_full_spectrum_roar` | Give this version a slower hit that pierces a short line. Use white dragon crests and crisp luminous streaks. |
| White Dawn Fang · `item_white_dragon_slayer_white_dawn_fang` | Similar to `item_white_dragon_slayer_shard_halo` | Give this version a close-range two-step strike. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Dazzling Wing · `pool_b_white_dragons_dazzling_wing` | Borrowed `high_speed_rush`, Similar to `item_white_dragon_slayer_stigma_pounce` | Give this version a forward step with a soft landing push. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Gleam Step · `pool_b_white_dragons_gleam_step` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_white_dragon_slayer_prism_fang_ray` | Give this version a close-range two-step strike. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Halo Scatter · `pool_b_white_dragons_halo_scatter` | Similar to `holy_nova` | Give this version a small close-range knockback pulse. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Ivory Guard · `pool_b_white_dragons_ivory_guard` | Borrowed `iron_dragon_scales`, Similar to `white_dragons_radiant_wall` | Give this version a short aura that cuts projectile damage. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Radiant Claw · `pool_b_white_dragons_radiant_claw` | Borrowed `fire_god_scythe`, Similar to `item_white_dragon_slayer_bright_rake` | Give this version a close-range two-step strike. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Stigma Burst · `pool_b_white_dragons_stigma_burst` | Similar to `white_dragons_roar` | Give this version one narrow lane that pierces. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Sunlit Brand · `pool_b_white_dragons_sunlit_brand` | Borrowed `crash_fist`, Similar to `white_dragons_holy_lance` | Give this version a forward step with a soft landing push. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Brilliance · `white_dragons_brilliance` | Similar to `holy_nova` | Give this version a small close-range knockback pulse. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Claw · `white_dragons_claw` | Similar to `item_white_dragon_slayer_shard_halo` | Give this version a slower hit that pierces a short line. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Dawn Dive · `white_dragons_dawn_dive` | Borrowed `dragon_fist`, Similar to `item_white_dragon_slayer_full_spectrum_roar` | Give this version a close-range two-step strike. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Halo · `white_dragons_halo` | Borrowed `high_speed_rush`, Similar to `item_white_dragon_slayer_stigma_pounce` | Give this version a short lateral escape. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Holy Breath · `white_dragons_holy_breath` | Borrowed `fire_god_scythe`, Similar to `item_white_dragon_slayer_bright_rake` | Give this version a slower hit that pierces a short line. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Holy Lance · `white_dragons_holy_lance` | Borrowed `crash_fist`, Similar to `pool_b_white_dragons_sunlit_brand` | Give this version a retreat with a visible endpoint. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Iron Fist · `white_dragons_iron_fist` | Borrowed `ice_devils_zeroth_destruction_fist`, Similar to `item_white_dragon_slayer_lacrima_stigma` | Give this version a narrow fast hit with one clear contact point. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Radiant Wall · `white_dragons_radiant_wall` | Borrowed `iron_dragon_scales`, Similar to `pool_b_white_dragons_ivory_guard` | Give this version a timed melee counter with a visible expiry. Use white dragon crests and crisp luminous streaks. |
| White Dragon's Roar · `white_dragons_roar` | Similar to `pool_b_white_dragons_stigma_burst` | Give this version one narrow lane that pierces. Use white dragon crests and crisp luminous streaks. |

### `wind`

34 spells. poke 10, burst 9, area 6, control 1, defence 3, movement 4, setup 0, finisher 1, support 0.

| Move | Finding | Proposal |
| --- | --- | --- |
| Cyclone Snare · `cyclone_snare` | Borrowed `human_possession` | Keep its bind timing and replace the donor silhouette. Use mint-green cutting crescents and feathered slipstreams. |
| Downdraft · `downdraft` | Borrowed `lightning_body` | Keep its dash timing and replace the donor silhouette. Use mint-green cutting crescents and feathered slipstreams. |
| Emera Baram · `emera_baram` | Similar to `item_wind_chime_cut` | Give this version an immediate wide sweep with reduced single-target damage. Use mint-green cutting crescents and feathered slipstreams. |
| Gale Lance · `gale_lance` | Borrowed `maguilty_lash`, Similar to `item_wind_scythe_draft` | Give this version one narrow lane that pierces. Use mint-green cutting crescents and feathered slipstreams. |
| Chime Cut · `item_wind_chime_cut` | Similar to `emera_baram` | Give this version an immediate wide sweep with reduced single-target damage. Use mint-green cutting crescents and feathered slipstreams. |
| Crosswind Chime · `item_wind_crosswind_chime` | Borrowed `purple_rain`, Similar to `pool_b_kitewind_blade` | Give this version a narrow fast hit with one clear contact point. Use mint-green cutting crescents and feathered slipstreams. |
| Cyclone Reap · `item_wind_cyclone_reap` | Similar to `emera_baram` | Give this version a delayed tight burst with a ground tell. Use mint-green cutting crescents and feathered slipstreams. |
| Eye of the Scythe · `item_wind_eye_of_the_scythe` | Similar to `emera_baram` | Give this version an immediate wide sweep with reduced single-target damage. Use mint-green cutting crescents and feathered slipstreams. |
| Fan Shear · `item_wind_fan_shear` | Similar to `storm_shred` | Give this version one narrow lane that pierces. Use mint-green cutting crescents and feathered slipstreams. |
| Folding Gale · `item_wind_folding_gale` | Similar to `item_wind_windbreak_sweep` | Give this version a slower hit that pierces a short line. Use mint-green cutting crescents and feathered slipstreams. |
| Rising Harvest · `item_wind_rising_harvest` | Borrowed `purple_rain` | Keep its projectile timing and replace the donor silhouette. Use mint-green cutting crescents and feathered slipstreams. |
| Scythe Draft · `item_wind_scythe_draft` | Borrowed `maguilty_lash`, Similar to `gale_lance` | Give this version one narrow lane that pierces. Use mint-green cutting crescents and feathered slipstreams. |
| Slipstream Step · `item_wind_slipstream_step` | Borrowed `lightning_body` | Keep its dash timing and replace the donor silhouette. Use mint-green cutting crescents and feathered slipstreams. |
| Whistling Dart · `item_wind_whistling_dart` | Borrowed `maguilty_lash`, Similar to `gale_lance` | Give this version one narrow lane that pierces. Use mint-green cutting crescents and feathered slipstreams. |
| Windbreak Sweep · `item_wind_windbreak_sweep` | Similar to `item_wind_folding_gale` | Give this version a slower hit that pierces a short line. Use mint-green cutting crescents and feathered slipstreams. |
| Magic Wind Palm · `magic_wind_palm` | Similar to `emera_baram` | Give this version an immediate wide sweep with reduced single-target damage. Use mint-green cutting crescents and feathered slipstreams. |
| Crosswind Sweep · `pool_b_crosswind_sweep` | Similar to `item_wind_folding_gale` | Give this version a narrow fast hit with one clear contact point. Use mint-green cutting crescents and feathered slipstreams. |
| Draft Parry · `pool_b_draft_parry` | Borrowed `mist_veil`, Similar to `wind_barrier` | Give this version a delayed tight burst with a ground tell. Use mint-green cutting crescents and feathered slipstreams. |
| Gust Meridian · `pool_b_gust_meridian` | Similar to `emera_baram` | Give this version an immediate wide sweep with reduced single-target damage. Use mint-green cutting crescents and feathered slipstreams. |
| Kitewind Blade · `pool_b_kitewind_blade` | Borrowed `purple_rain`, Similar to `item_wind_crosswind_chime` | Give this version a narrow fast hit with one clear contact point. Use mint-green cutting crescents and feathered slipstreams. |
| Squall Fold · `pool_b_squall_fold` | Similar to `item_wind_folding_gale` | Give this version a close-range two-step strike. Use mint-green cutting crescents and feathered slipstreams. |
| Wind Funnel · `pool_b_wind_funnel` | Borrowed `maguilty_lash`, Similar to `gale_lance` | Give this version one narrow lane that pierces. Use mint-green cutting crescents and feathered slipstreams. |
| Wind Wall · `pool_b_wind_wall` | Borrowed `iron_rock_wall` | Keep its wall timing and replace the donor silhouette. Use mint-green cutting crescents and feathered slipstreams. |
| Razor Gust · `razor_gust` | Borrowed `purple_rain`, Similar to `item_wind_crosswind_chime` | Give this version a close-range two-step strike. Use mint-green cutting crescents and feathered slipstreams. |
| Storm Bringer · `storm_bringer` | Similar to `item_wind_folding_gale` | Give this version a narrow fast hit with one clear contact point. Use mint-green cutting crescents and feathered slipstreams. |
| Storm Shred · `storm_shred` | Similar to `item_wind_fan_shear` | Give this version a compact two-wave zone. Use mint-green cutting crescents and feathered slipstreams. |
| Tailwind Veil · `tailwind_veil` | Borrowed `dark_ecriture_wings` | Keep its aura timing and replace the donor silhouette. Use mint-green cutting crescents and feathered slipstreams. |
| Vacuum Burst · `vacuum_burst` | Similar to `item_wind_folding_gale` | Give this version a close-range two-step strike. Use mint-green cutting crescents and feathered slipstreams. |
| Wind Barrier · `wind_barrier` | Borrowed `mist_veil`, Similar to `pool_b_draft_parry` | Give this version a small close-range knockback pulse. Use mint-green cutting crescents and feathered slipstreams. |
