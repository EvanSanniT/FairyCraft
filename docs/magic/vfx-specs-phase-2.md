# VFX and sound specs: Phase 2 moves & combat effects

Companion to [`vfx-specs.md`](vfx-specs.md) and [`visual-style-guide.md`](visual-style-guide.md) for Phase 2 steps. Timing uses `C/W/R/T/I` (circle / wind-up / release / travel-or-active / impact-and-linger, in ticks). Gameplay reaches, areas, cooldowns and damages win if this document and data ever differ.

---

## Step 2.1 Part B: Four Misc magics

### `high_speed`: Jet (`#E8FFF8` / `#2ECC71` / `#1E8449`)

**Falcon Heavenward** (`arcaneguilds:falcon_heavenward`, slot 1, single-target)
- Inspired by: Jet accelerates along a line and lands a launching heel kick.
- Beats: C 3 (hand seal) / W 6 (`SWORD_SLASH` crouch; green wind-streaks pull backward behind the ankles) / R 2 (emerald-mint falcon wing wake sweeps across the dash path into a tilted kick crescent) / T 10 (swept green-white speed ribbon + fading dash chevron) / I 8 (upward kinetic shock ring as the foe launches).
- Sound: windup `item.elytra.flying@1.4*.45`; release `entity.player.attack.sweep@1.6*.75+entity.breeze.shoot@1.5*.55`; impact `entity.player.attack.knockback@1.1*.8+entity.breeze.wind_burst@1.4*.4`.
- Looks right when: the green speed wake snaps straight toward the target, connects with an upward crescent arc, and lifts the struck foe cleanly.

**High Speed: Rush** (`arcaneguilds:high_speed_rush`, slot 2, AoE)
- Inspired by: a blinding dash cutting through every enemy standing in the lane.
- Beats: C 3 (hand & ground seal) / W 8 (`TWO_HAND_CHARGE` sprinter stance; glowing emerald lane outline shows the width) / R 2 (multi-chevron sonic wind cone wraps the dash vector) / T 12 (twin emerald side-ribbons and wind rings trailing behind) / I 8 (mint spark bursts on every pierced target).
- Sound: windup `entity.breeze.inhale@1.4*.4`; release `entity.breeze.wind_burst@1.4*.75+entity.player.attack.sweep@1.8*.6`; impact `entity.player.attack.strong@1.1*.65`.
- Looks right when: the sonic cone and twin rails clearly read as passing straight through the line of targets.

### `teleport`: Mest Gryder (`#EBF5FB` / `#3498DB` / `#1B2631`)

**Direct Line** (`arcaneguilds:direct_line`, slot 1, single-target)
- Inspired by: instantaneous spatial warp behind a target followed by a crisp dagger strike.
- Beats: C 3 (hand seal) / W 6 (`SWORD_SLASH`; cyan prism rotates beside the palm) / R 1 (caster blinks behind the foe; departure prism + arrival spatial ring joined by an azure warp thread + diagonal slash arc) / T 11 (spatial seam ribbon snaps shut) / I 8 (cyan impact ring at the foe).
- Sound: windup `block.amethyst_block.resonate@1.6*.4`; release `entity.enderman.teleport@1.4*.7+entity.player.attack.sweep@1.5*.6`; impact `entity.player.attack.crit@1.4*.7+block.glass.hit@1.6*.4`.
- Looks right when: both departure and arrival rings are immediately legible even when blinking behind a mob at full speed.

**Direct Line: Rescue** (`arcaneguilds:direct_line_rescue`, slot 2, defensive)
- Inspired by: spatial swap pulling an ally (or self) clear out of a hazard.
- Beats: C 2 (hand & ground seal) / W 5 (`PALM_THRUST`; target spatial halo pulses ahead) / R 1 (azure warp rings flare at departure and destination, clearing root/pin holds and linking the two points with an etheric beam) / T 13 (soft blue warp column fading cleanly) / I 6 (gentle chime sparkle).
- Sound: windup `block.beacon.ambient@1.8*.35`; release `entity.enderman.teleport@1.6*.65+entity.shulker.teleport@1.4*.5`; impact `block.amethyst_block.chime@1.4*.6`.
- Looks right when: swapping spots with an ally or blinking to safety visibly cleanses traps and connects origin to destination.

### `titan`: Makarov Dreyar (`#FEF9E7` / `#D35400` / `#512E15`)

**Giant: Fist** (`arcaneguilds:giant_fist`, slot 1, single-target)
- Inspired by: partial limb enlargement turns the caster's right arm into a giant cel-shaded gauntlet for one heavy punch (no full-body giant form before Prestige I; never edits terrain).
- Beats: C 3 (hand seal) / W 8 (`OVERHEAD` draw-back; amber shock sparks pull toward the right gauntlet) / R 2 (giant low-poly cel-shaded forearm and fist with heavy dark ink outlines punches out to target reach) / T 10 (fist holds briefly at impact with warm amber shock rings) / I 8 (dust chips + radial knockback ring on foe; blocks untouched).
- Sound: windup `entity.iron_golem.step@0.7*.6+entity.ravager.step@0.8*.4`; release `entity.iron_golem.attack@0.75*.85+entity.player.attack.sweep@0.65*.6`; impact `entity.generic.explode@0.9*.45+entity.player.attack.strong@0.7*.8`.
- Looks right when: the enlarged arm clearly reads as Makarov's Giant limb punching forward in 3D cel style, never changing the caster's body scale or terrain.

**Giant: Stomp** (`arcaneguilds:giant_stomp`, slot 2, AoE)
- Inspired by: giant foot stomping down to unleash a radial shockwave (no terrain changes).
- Beats: C 3 (ground seal under caster) / W 10 (`OVERHEAD`; amber radius-4.5 ring grows around feet) / R 2 (giant cel-shaded boot descends cleanly and slams at the caster's feet) / T 14 (low amber-gold shockwave wall + dust rings sweep outward to the exact 4.5-block boundary; visual ground crack decal) / I 8 (settled warm chips fading cleanly).
- Sound: windup `entity.ravager.step@0.6*.7`; release `entity.generic.explode@0.7*.6+block.anvil.land@0.65*.5`; impact `entity.iron_golem.damage@0.7*.75+block.stone.break@0.75*.6`.
- Looks right when: the shockwave ring stops right on the radius-4.5 AoE boundary and the cel boot stomp feels weighty without breaking any blocks.

### `sensory_link`: Meredy (`#E8FFFF` / `#16A085` / `#8E44AD`, Rays `#FFF176`)

**Maguilty Sodom** (`arcaneguilds:maguilty_sodom`, slot 1, single-target)
- Inspired by: Meredy's teal ethereal blades aimed straight at a target's senses.
- Beats: C 3 (hand seal) / W 7 (`PALM_THRUST`; three hovering cel-shaded teal blades fan around the hand) / R 2 (paired curved teal swords fly forward with bright aqua cores and violet-teal ribbon wakes) / T until hit / I 10 (crossed sensory slash ring in teal and violet on target).
- Sound: windup `block.amethyst_block.chime@1.5*.5`; release `item.trident.throw@1.4*.75+entity.player.attack.sweep@1.4*.5`; impact `entity.player.attack.crit@1.2*.6+block.glass.break@1.7*.35`.
- Looks right when: the curved teal Maguilty blades are unmistakable from 15 blocks away with clean dark outlines.

**Maguilty Rays** (`arcaneguilds:maguilty_rays`, slot 2, AoE)
- Inspired by: a volley of golden-yellow sensory blades raining across an aimed zone.
- Beats: C 3 (hand & aimed ground seal at target zone) / W 10 (`OVERHEAD`; yellow-teal radius-4 marker pulses) / R 2 + 3 waves (`wave_interval_ticks: 4`) (elevated blade gate drops slanted volleys of yellow-gold cel blades across the radius-4 disk) / T 16 / I 8 (amber-teal impact rings at blade strikes).
- Sound: windup `block.amethyst_cluster.resonate@1.5*.55`; release `item.trident.throw@1.6*.6+item.trident.throw@1.8*.5~4+item.trident.throw@1.5*.5~8`; impact `entity.arrow.hit@1.5*.6+block.amethyst_block.hit@1.6*.4`.
- Looks right when: multiple waves of yellow cel blades cascade down inside the aimed radius-4 marker.

---

## Step 2.1 Part C: Combat effects

**Element Clash Struggle** (`struggle` phase)
- Trigger: two `SpellShot` projectiles meet head-on within 30° of opposite directions.
- Visual: shots lock at the midpoint for 10 ticks with a pulsing glowing core sphere and dual-tinted shockwave ring (`CLASH` layered sound on lock); each caster flares their hand seal and recasts swell the pulse until the stronger shot bursts through.

**Trap Break Free** (`breakfree` phase)
- Trigger: pinned player jumps (`15` Ethernano, `2 s` cooldown).
- Visual: crisp white-tinted burst ring expands cleanly (`r = 0.25 -> 1.35`) with glass+wind break sound (`BREAKFREE`), snapping the trap early.
