# VFX and sound specs: Phase 1 moves

The visual, timing and sound spec for all 40 starting moves (20 schools × 2). Read the [visual style guide](visual-style-guide.md) first: it defines the five beats, palettes, toolkit and budgets used here. Gameplay numbers (damage, cost, cooldown) live in the [implementation plan](codex-implementation-plan.md). If this spec and gameplay disagree on size or reach, gameplay wins and the visual must match it exactly.

**Timing notation:** `C/W/R/T/I` = circle / wind-up / release / travel-or-active / impact-and-linger, in ticks. Each "Looks right when" line is the acceptance check, and a move that fails it is not done.

**Inspired by:** the Fairy Tail idea behind the move, in one line. It tells you what the spell *does* and its basic shape, not a scene to copy.

**Wall sizes (Evan, 2026-12-09):** every defensive wall or shield (Ice-Make: Shield, Iron Rock Wall, Solid Script: Guard, Dark Écriture: Reflection, X Formation) uses Ice-Make: Shield's size and is solid: a tap makes a wall 2 blocks wide, holding the cast 9 ticks makes one 3.2 wide, and every wall is 2 tall and stands 1.8 blocks in front of the caster. Ice, Reflection and X Formation float with their bottom 0.25 above the ground; Iron Rock Wall and Solid Script: Guard stand on the floor. The shared numbers live in `IceGuard`; each move keeps its own look, life and hit count.

**Look:** every solid shape in this file (lances, spheres, blades, walls, waves, summons, forms) is a `MeshFx` low-poly mesh with two-tone cel shading, an ink outline and glow parts, in the style of the *Nightmare's Fairy Tail* reference ([style guide](visual-style-guide.md) section 1). Particles are square pixel sprites. Heavy impacts add a hit pause, debris and a ground mark. Every cast plays a `CastPoses` pose.

---

## ice_make: Gray Fullbuster

**Ice-Make: Lance** (slot 1, single-target)
- Inspired by: Gray slams fist into palm and curved ice lances shoot out and impale the target.
- Beats: C 3 (hand circle, ice palette) / W 5 (fist-on-palm arm pose; shard particles gather into the palms) / R 2 (white flash; three tapered crystal lances launch in a slight spread that converges on the target) / T until hit (each lance trails a short frost ribbon) / I 16 (lances shatter into shards, the target gets a frost overlay for 2 s, and a frost crust lingers on the ground).
- Sound: windup `block.amethyst_block.resonate` p1.2 quiet; release `block.amethyst_block.break` p1.4 + `entity.player.attack.sweep` p1.6; impact `block.glass.break` p1.2 + `block.powder_snow.break`.
- Looks right when: the three lances are visibly separate, converge on one target, and break into blue-white shards; from 15 blocks away it clearly reads as "ice spears."

**Ice-Make: Shield** (slot 2, defensive), existing move, upgraded
- Inspired by: Gray throws up a large wall of ice in front of himself. Evan (Dec 2026): a floating ice wall, big enough to hide behind, replaced the earlier flower design.
- Beats: C 2 (ground circle at the feet) / W tap 0 or hold 9 (a faint pane outline previews where the wall forms) / R 4 (the wall forms out from the centre: 2 blocks wide on tap, 3.2 on hold, 2 tall, its bottom floating 0.25 above the ground) / T while active (a thick clear pane with facet lines, jagged crystals on top, icicles below, a slow bob and a shimmer sweep every 12 t) / I on break (it cracks after the 1st hit and shatters into shards from across its width, with a frost puff, on the 2nd).
- Sound: open `block.amethyst_cluster.place` + `block.glass.place` p1.5; hit `block.amethyst_block.hit`; break `block.glass.break` p0.9 louder.
- Hitbox: the server blocks projectiles inside exactly the drawn pane (`IceGuard`): a magic shape, never blocks.
- Looks right when: it reads as a wall you can hide behind, cracks show after one hit, and the shatter is a satisfying burst, not a vanish.

## water: Juvia Lockser

**Water Lock** (slot 1, single-target)
- Inspired by: a sphere of water engulfs the target and holds them.
- Beats: C 3 (hand circle, water palette) / W 6 (a swirling ribbon gathers at the hand) / R 2 (a water ribbon whips to the target) / T 60 (a translucent glossy sphere encloses the target with rising bubble particles inside and a rotating caustic texture) / I 8 (the sphere bursts in a splash ring with droplets).
- Sound: windup `ambient.underwater.enter` quiet; release `entity.player.splash` p1.3; loop `block.bubble_column.upwards_ambient`; burst `entity.generic.splash` + `block.pointed_dripstone.drip_water`.
- Looks right when: the target is clearly trapped in a bubble of water for the full duration, and the bubble pops visibly at the end.

**Water Slicer** (slot 2, AoE), existing move, upgraded
- Inspired by: a wave of scythe-shaped water blades.
- Beats: C 3 / W 4 (a ground marker shows the lane) / R 2 (three low crescent blades sweep forward along the lane) / T 10 (each blade leaves a spray trail, with a water sheen on the ground) / I 8 (a splash on each foe hit, plus a wet darkening on blocks that fades over 40 t).
- Sound: release `entity.player.splash.high_speed` + `item.trident.riptide_1` p1.4; impact `entity.generic.splash`.
- Looks right when: the three crescents are distinct, the lane marker matches the hit area exactly, and each foe gets its own splash.

## fire: Macao Conbolt

**Purple Rain** (slot 1, single-target)
- Inspired by: purple flames shot like bullets at a target.
- Beats: C 3 (fire palette in purple) / W 4 (violet embers swirl at the hand) / R 1 per bullet × 5 bullets, 2 t apart (each bullet is a violet fireball with a gold core) / T until hit (short ember trails) / I 12 (purple flame bursts on the target and violet fire licks the target for 3 s; it never spreads to blocks).
- Sound: release per bullet `item.firecharge.use` p1.3 ±8%; impact `entity.blaze.hurt` p1.6 quiet.
- Looks right when: a rapid stream of purple bullets clearly hits one target, and the purple-with-gold-core fire is unmistakable next to vanilla orange fire.

**Purple Net** (slot 2, AoE)
- Inspired by: fire erupts from Macao's hands and traps a group around him.
- Beats: C 3 (ground circle under the caster) / W 6 (the radius-4 ground marker glows violet) / R 2 (flames erupt in a ring and lace into a net pattern across the area) / T 40 (a glowing violet net mesh on the ground; slowed foes show net strands on their legs) / I 10 (the net flares and dissolves into embers).
- Sound: release `item.firecharge.use` p0.8 + `block.fire.ambient` loud; loop `block.fire.ambient` quiet; end `block.fire.extinguish` p1.4.
- Looks right when: the net's edge exactly matches the AoE radius, and trapped foes look caught.

## wind: Erigor

**Storm Shred** (slot 1, single-target), existing move, narrowed
- Inspired by: cutting wind blades.
- Beats: C 3 (wind palette) / W 4 (green streaks spiral into the scythe or hand) / R 1 + 1 (two crescent wind blades, 4 t apart, in a narrow lane) / T until hit (streak trails with a slight distortion shimmer) / I 8 (leaf-green cut lines flash across the target, and dust kicks up).
- Sound: release `entity.player.attack.sweep` p1.7 + `item.elytra.flying` short burst; impact `entity.player.attack.strong`.
- Looks right when: two separate pale-green crescents hit the same target in quick succession.

**Storm Mail** (slot 2, defensive)
- Inspired by: armor made of wind wrapped around Erigor.
- Beats: C 2 (ground circle) / W 4 (a wind ring lifts from the feet) / R 2 (a burst of air pushes nearby particles outward) / T 100 (two counter-rotating translucent wind bands around the body, with streak particles; incoming projectiles visibly deflect off with a puff) / I 6 (the bands unwind and blow away).
- Sound: start `item.elytra.flying` swelling; loop wind (`weather.rain` p2.0 very quiet as a hiss); deflect `entity.breeze.deflect`; end `entity.breeze.wind_burst` p1.2.
- Looks right when: the wind armor reads as a moving shell around the player, and deflected arrows show a puff.

## lightning: Yuri / Laxus (non-slayer)

**Lightning Magic** (slot 1, single-target), existing move, upgraded
- Inspired by: yellow electricity crackles around the arm, then discharges forward.
- Beats: C 2 (lightning palette) / W 6 (jagged sparks crawl along the arm) / R 1 (jagged beam from hand to target, re-randomized every tick for 3 t) / T 3 / I 8 (a spark burst, the target flashes violet-white, and the screen edge flickers once if the target is the local player).
- Sound: windup `entity.creeper.primed` p2.0 quiet + crackle; release `entity.lightning_bolt.impact` p1.6 quiet; impact `block.respawn_anchor.deplete` p2.0.
- Looks right when: the bolt is jagged, instant and bright yellow with a violet edge, and visibly connects caster to target.

**Thunder Palace** (slot 2, AoE)
- Inspired by: lightning-filled lacrima orbs hang in a ring and strike everything inside.
- Beats: C 4 (ground circle at the aimed spot) / W 15 (four glowing lacrima orbs fade in, floating 3 blocks up around the radius-4 ring, the ground marker pulses, and sparks arc between the orbs) / R 1 (all four orbs fire jagged bolts into the ring at once) / T 4 / I 12 (a ground shockwave, scorched-spark decals and lingering static crackle).
- Sound: windup `block.beacon.ambient` p1.8 rising; release `entity.lightning_bolt.thunder` at low volume + `entity.lightning_bolt.impact`; linger crackle.
- Looks right when: the orbs give a clear 0.75 s warning, and the strike area matches the marker exactly.

## earth: Jura Neekis

**Iron Rock Spikes** (slot 1, single-target), existing move, narrowed
- Inspired by: earth spikes burst from the ground and pin the opponent.
- Beats: C 3 (a ground circle under the target) / W 5 (cracks radiate and dust rises) / R 2 (four to six stone spikes erupt around and under the one target) / T 16 (the spikes hold, and the target is visibly pinned) / I 10 (the spikes crumble into chunky stone particles and dust).
- Sound: windup `block.stone.hit` rumble; release `block.pointed_dripstone.land` + `block.stone.break` p0.8; end `block.gravel.break`.
- Looks right when: the spikes look heavy and stony, and only the targeted foe is pinned.

**Iron Rock Wall** (slot 2, defensive)
- Inspired by: rock slabs rise from the ground to block attacks.
- Beats: C 3 (ground circle where the wall will be) / W tap 0 or hold 9 (a ground crack line traces the footprint: 2 wide on tap, 3.2 on hold) / R 4 (the wall, 2 tall, rises from the ground with dust and a camera shake within 6 blocks) / T 120 (a MeshFx stone wall with ore-glint seams and a server-side hitbox, never real blocks; it cracks as it nears expiry) / I 10 (they crumble downward into dust).
- Sound: rise `block.stone.place` ×3 staggered + `block.anvil.land` p0.6 quiet; crumble `block.stone.break` p0.7.
- Looks right when: the wall rises rather than popping in, blocks projectiles, and crumbles at the end without leaving any blocks.

## sword_magic: Erza Scarlet

**Black Wing: Moon Flash** (slot 1, single-target)
- Inspired by: Erza in Black Wing Armor dashes and cuts with a cross-shaped flash.
- Beats: C 2 (hand circle, scarlet and steel) / W 4 (dark feather particles, and the sword gleams) / R 2 (a dash of up to 6 blocks to the target, leaving an afterimage trail) / T 2 / I 12 (a cross-shaped white-and-scarlet slash mark hangs on the target for 8 t, then shatters into steel-colored sparks).
- Sound: release `entity.player.attack.sweep` p0.9 + `item.trident.throw`; impact `entity.player.attack.crit` + `block.anvil.place` p2.0 quiet.
- Looks right when: the dash and the cross slash are clear and fast, and the afterimage looks dark and winged.

**Heaven's Wheel: Blumenblatt** (slot 2, AoE), existing move, upgraded
- Inspired by: a storm of swords circles Erza, then rains on the foes.
- Beats: C 3 / W 8 (a ring of 12 floating swords spins into place behind Erza, catching light) / R 2 (the swords fire outward in a fan at foes within range) / T 6 / I 10 (the blades stick briefly, then dissolve into light).
- Sound: windup `item.armor.equip_iron` ×3 staggered; release `entity.player.attack.sweep` ×2 + `item.trident.throw` p1.4; impact `entity.arrow.hit`.
- Looks right when: the sword ring is readable before release, and the blades visibly spread to several targets.

## card_magic: Cana Alberona

**Explosion Cards** (slot 1, single-target)
- Inspired by: cards arranged in a curve launch a burst of flame at a target.
- Beats: C 2 (card palette) / W 6 (five cards fan out in a curve in front of Cana) / R 2 (the cards ignite, and a flame burst launches from the curve at the target) / T until hit (a fire trail with card-shaped embers) / I 10 (an explosion puff and spinning burnt card fragments).
- Sound: windup `item.book.page_turn` ×3; release `item.firecharge.use`; impact `entity.generic.explode` at low volume, p1.5.
- Looks right when: the card fan forms before the shot, and the blast clearly comes from the cards.

**Thunderbolt's Fate** (slot 2, AoE), existing move, upgraded
- Inspired by: three combined cards call lightning onto multiple foes around Cana.
- Beats: C 3 (a ground circle around Cana) / W 10 (three large cards, Lightning, Reverse Tower and Lovers, float overhead and stack, glowing) / R 1 (bolts strike up to six foes within range) / T 3 / I 10 (each foe gets a spark burst and the cards burn away).
- Sound: windup `item.book.page_turn` + `block.beacon.activate` p2.0 quiet; release `entity.lightning_bolt.impact` p1.4; card burn `block.fire.extinguish`.
- Looks right when: the three cards are readable as cards, and each foe gets its own bolt.

## guns_magic: Alzack & Bisca

**Homing Shot** (slot 1, single-target), existing move, upgraded
- Inspired by: a bullet that curves to its locked target.
- Beats: C 2 (a small circle at the barrel) / W 6 (a target ring appears on the locked foe) / R 1 (muzzle flash) / T until hit (a gold tracer curving visibly toward the target) / I 8 (spark ring and hit flash).
- Sound: lock `block.note_block.hat` p2.0; release `item.crossbow.shoot` + `entity.firework_rocket.blast` p1.8 quiet; impact `entity.arrow.hit_player`.
- Looks right when: the tracer visibly curves rather than flying straight, and the lock ring shows who is targeted.

**Tornado Shot** (slot 2, AoE), existing move, upgraded
- Inspired by: a shot that becomes a traveling whirlwind.
- Beats: C 2 / W 4 (lane marker) / R 1 (muzzle flash) / T 20 (a cone-shaped whirlwind of gold-tinted wind streaks moving down the lane, pulling dust) / I 6 (foes are spun with a small lift, and the wind disperses).
- Sound: release `item.crossbow.shoot`; loop `item.elytra.flying` p1.4; end `entity.breeze.wind_burst`.
- Looks right when: the whirlwind is a clear traveling shape that matches the lane.

## beast: Elfman Strauss

**Beast Arm: Iron Bull** (slot 1, single-target), existing move, upgraded
- Inspired by: one arm turns into a metal, gauntlet-like beast arm.
- Beats: C 3 / W 6 (the arm swells, metal plates form on it, and sparks fly) / R 2 on punch (a hard impact) / T up to 120 (the arm stays transformed, showing a ready glow until he punches) / I 10 (a shockwave ring, stone and dust chunks, and a strong camera shake within 4 blocks).
- Sound: transform `item.armor.equip_netherite` + `entity.ravager.roar` p1.6 quiet; punch `entity.iron_golem.attack` + `entity.generic.explode` p1.8 quiet.
- Looks right when: the arm visibly changes into metal, and the punch lands with weight.

**Beast Soul: Lizardman** (slot 2, defensive)
- Inspired by: a reptilian form whose scales make him very hard to hurt in close combat.
- Beats: C 3 (ground circle) / W 6 (scales ripple over the body) / R 2 (a burst of green-brown scale particles) / T 100 (a scaled overlay on the player model, and melee hits spark off the scales) / I 6 (the scales flake off).
- Sound: start `entity.turtle.shamble` + `item.armor.equip_turtle`; deflect `block.chain.hit`; end `entity.turtle.egg_crack`.
- Looks right when: the scaled form is obvious, and melee hits spark visibly while active.

## demon: Mirajane Strauss

**Evil Spark** (slot 1, single-target)
- Inspired by: Mirajane channels electricity into an opponent through both hands.
- Beats: C 2 (demon palette) / W 4 (both hands crackle with violet electricity; Satan Soul wings, horns and tail fade in if she isn't already transformed) / R 1 (a lunge and two-hand grab) / T 10 (violet arcs flow from her hands into the target) / I 8 (a spark burst, and the target is briefly stunned with crackle).
- Sound: transform `entity.wither.ambient` p1.6 quiet; channel `block.respawn_anchor.charge` + crackle loop; impact `entity.lightning_bolt.impact` p2.0 quiet.
- Looks right when: the Satan Soul look appears on the first cast, and the electricity visibly flows from both hands into one target.

**Soul Extinctor** (slot 2, AoE), existing move, upgraded
- Inspired by: a charged black globe fires a black-purple beam that ends in a large explosion.
- Beats: C 3 / W 12 (a black sphere with a violet rim grows between her hands, drawing dark particles in) / R 2 (a black-purple beam to the aimed point) / T 4 / I 16 (a dome explosion with a dark core and violet rim, a shockwave ring, and a camera shake within 8 blocks).
- Sound: windup `block.beacon.power_select` p0.6 rising; release `entity.warden.sonic_boom` at low volume, p1.2; impact `entity.generic.explode`.
- Looks right when: the charge-up is menacing and visible from afar, and the explosion's size matches the AoE radius.

## celestial_spirit: Lucy Heartfilia

**Open Gate of the Lion: Leo** (slot 1, single-target), Regulus Impact
- Inspired by: a golden gate opens, Leo appears, and he strikes with a fist of light.
- Beats: C 4 (a golden circle with star motifs, and the key glints in Lucy's hand) / W 8 (a vertical gate of light opens beside Lucy with a starburst) / R 2 (a cel-shaded golden lion spirit with a glowing mane leaps out and dashes to the target) / T 6 / I 12 (Regulus Impact: a lion-head-shaped light burst on the target, then Leo fades into stars back through the gate).
- Sound: gate `block.bell.use` p1.6 + `block.amethyst_block.chime`; strike `entity.player.attack.crit` + `entity.firework_rocket.twinkle`; fade `block.amethyst_block.chime` p2.0.
- Looks right when: the gate, the lion spirit and the golden strike read as a summon, not a projectile.

**Open Gate of the Water Bearer: Aquarius** (slot 2, AoE)
- Inspired by: Aquarius appears from water and sweeps foes away with a huge wave (and often hits Lucy too).
- Beats: C 4 (golden circle) / W 10 (the gate opens on water, and a cel-shaded water spirit holding an urn rises from it) / R 2 (a large curling wave rolls out from the urn across the AoE) / T 10 (the wave travels, knocking foes back, and splashes Lucy a little until the move reaches Level 5) / I 10 (spray, and Aquarius fades with a splash).
- Sound: gate `block.bell.use`; wave `ambient.underwater.exit` + `entity.player.splash.high_speed` loud; end `entity.generic.splash`.
- Looks right when: the wave reads as huge and sweeping, and Lucy visibly gets splashed (until Level 5).

## solid_script: Levy McGarden

**Solid Script: Fire** (slot 1, single-target)
- Inspired by: Levy writes the word FIRE in the air, and it becomes flame.
- Beats: C 2 (blue script palette) / W 6 (a finger traces glowing letters F-I-R-E in the air, one per tick and a half) / R 2 (the word ignites into a solid block-letter projectile) / T until hit (the letters trail fire) / I 10 (the letters burst into flame and the target burns for 2 s).
- Sound: write `item.book.page_turn` p1.8 ×4 + `block.enchantment_table.use` quiet; release `item.firecharge.use`; impact `entity.blaze.shoot` p1.4.
- Looks right when: the word FIRE is legible in the air, and it visibly flies as letters.

**Solid Script: Guard** (slot 2, defensive)
- Inspired by: a barrier made from the word GUARD.
- Beats: C 2 / W tap 0 or hold 9 (GUARD is written in large letters; a footprint line shows the width) / R 2 (the letters solidify into a glowing wall standing on the floor, 2 wide on tap, 3.2 on hold, 2 tall) / T 100 (translucent `letter_wall` blocks with GUARD on them, which pulse when hit) / I 8 (the letters break apart into floating glyph particles).
- Sound: write `item.book.page_turn` ×3; solidify `block.glass.place` p1.4; hit `block.amethyst_block.hit`; end `block.enchantment_table.use` reversed feel (p0.6).
- Looks right when: the barrier visibly says GUARD and blocks shots.

## script_magic: Freed Justine

**Dark Écriture: Pain** (slot 1, single-target)
- Inspired by: Freed writes a dark rune on the target that inflicts pain.
- Beats: C 3 (purple rune circle) / W 4 (he slashes the sword in the air, leaving a purple script trail) / R 1 (the rune appears on the target's body) / T 40 (a glowing rune on the target pulses three times, 9 damage over 2 s) / I 6 (the rune burns out into purple wisps).
- Sound: write `item.trident.throw` p1.6 quiet + `block.enchantment_table.use`; pulse `entity.evoker.cast_spell` p1.4 quiet; end `block.fire.extinguish` p1.8.
- Looks right when: the rune is clearly written on the target and pulses with each tick of damage.

**Dark Écriture: Reflection** (slot 2, defensive)
- Inspired by: a rune placed in front of Freed sends an attack back at its caster.
- Beats: C 2 / W tap 0 or hold 9 (a fast rune scrawl in front, over a faint pane outline) / R 1 (a flat rune plane appears, 2 wide on tap, 3.2 on hold, 2 tall, floating like the ice wall) / T 40 (the rune glows; when a projectile or spell hits it, the rune flares and sends the attack back along its path, recolored purple) / I 6 (it fades or shatters after reflecting).
- Sound: place `block.enchantment_table.use` p1.6; reflect `entity.shulker.shoot` + `block.amethyst_block.hit` p1.6; fade `block.amethyst_block.chime` p0.8.
- Looks right when: the rune plane is visible, and a reflected shot clearly turns around.

## animal_soul: Lisanna Strauss

**Animal Soul: Cat** (slot 1, single-target)
- Inspired by: a cat Take Over with claws, quick scratching attacks.
- Beats: C 2 (soft pink palette) / W 3 (cel-shaded cat ears, tail and claw meshes attach to the player model, and claws extend) / R 3 hits × 2 t (three pink-white claw-slash arcs on one target) / T 6 / I 6 (scratch marks flash on the target, with tiny fur particles).
- Sound: transform `entity.cat.ambient` p1.2; slashes `entity.player.attack.sweep` p1.8 ×3; impact `entity.cat.hiss` quiet.
- Looks right when: the cat features appear, and three distinct slashes land on one target.

**Animal Soul: Penguin** (slot 2, AoE)
- Inspired by: a giant penguin form that smashes opponents with its weight.
- Beats: C 3 (ground circle) / W 6 (Lisanna puffs into a round cel-shaded penguin form and hops up) / R 2 (a belly-flop slam) / T 2 / I 12 (a ground shockwave ring at radius 3, snow and dust burst, a small camera shake within 5 blocks, and a small bounce back to normal).
- Sound: hop `entity.slime.jump` p0.8; slam `entity.generic.big_fall` + `block.snow.break` loud; bounce `entity.slime.squish`.
- Looks right when: the penguin form is readable, and the slam ring matches the AoE.

## seith_magic: Bickslow

**Line Formation** (slot 1, single-target)
- Inspired by: his dolls stack vertically and fire a cutting crescent beam.
- Beats: C 2 (ghostly teal palette) / W 6 (five small totem dolls with glowing soul eyes stack into a vertical line in front of Bickslow) / R 2 (a crescent beam fires from the stack) / T until hit (a teal crescent with a soul-flame trail) / I 8 (the crescent cuts, with green-teal soul wisps).
- Sound: stack `block.wood.place` ×5 quick, p1.6; release `entity.vex.charge` + `entity.player.attack.sweep`; impact `entity.vex.hurt`.
- Looks right when: the dolls visibly stack, and the beam is crescent-shaped.

**X Formation** (slot 2, defensive)
- Inspired by: his dolls form an X around him to block attacks.
- Beats: C 2 / W tap 0 or hold 9 (the dolls rush into position over a faint pane outline) / R 2 (the dolls lock into an X shape in front, linked by soul-light lines, spanning a solid wall 2 wide on tap, 3.2 on hold, 2 tall) / T 80 (the X shield glows; hits make the dolls jitter and spark) / I 6 (the dolls scatter back to orbit).
- Sound: form `block.wood.hit` ×4 + `entity.vex.ambient`; hit `block.chain.hit`; end `entity.vex.ambient` p1.4.
- Looks right when: an X made of dolls is clearly visible and blocks attacks.

## edolas_staves: Mystogan

**Ground Shattering Wave** (slot 1, single-target)
- Inspired by: purple energy waves rise from the ground and envelop the target.
- Beats: C 3 (a ground circle under the target, with grey and violet runes) / W 6 (the staves are planted, and violet light leaks through ground cracks under the target) / R 2 (purple waves surge up around the target) / T 10 (the waves envelop the target in a column) / I 10 (the waves fall away into mist).
- Sound: plant `block.wood.place` ×3; surge `block.respawn_anchor.charge` + `block.portal.trigger` at low volume, p1.6; end `block.fire.extinguish` p0.8.
- Looks right when: the wave column clearly rises from the ground around just one target.

**Five Layered Magic Circle: Sacred Song** (slot 2, AoE)
- Inspired by: five stacked rune circles above the enemy fire a concentrated beam down.
- Beats: C 6 (five magic circles stack vertically above the aimed spot, each slightly smaller, spinning alternately) / W 12 (the circles brighten in sequence from top to bottom, with a ground marker below) / R 2 (a thick white-violet beam drives down through all five circles) / T 6 / I 14 (a ground blast, a shockwave and mist).
- Sound: windup `block.beacon.ambient` ×5 rising in pitch; release `block.beacon.activate` + `entity.warden.sonic_boom` at low volume; impact `entity.generic.explode` p1.2.
- Looks right when: all five layered circles are visible and the beam passes through them, the school's signature effect.

## dynamic_ice_make: Lyon Vastia

**Ice-Make: Eagle** (slot 1, single-target)
- Inspired by: a flock of ice eagles flies at the opponent.
- Beats: C 3 (dynamic-ice palette) / W 6 (the palm turns upward, and ice crystals swirl into six small bird shapes) / R 2 (the eagles launch and fly in curved paths) / T until hit (each eagle trails frost glitter and flaps its wings in a 2-frame loop) / I 12 (the eagles shatter one after another on the target in a frost burst).
- Sound: form `block.amethyst_block.resonate`; release `entity.phantom.flap` ×3 p1.6 + `block.glass.place`; impact `block.glass.break` ×staggered.
- Looks right when: the projectiles are recognizably birds with flowing, curved paths, clearly different from Gray's straight angular lances.

**Ice-Make: Snow Dragon** (slot 2, AoE)
- Inspired by: a long serpentine ice dragon charges through foes.
- Beats: C 4 (ground circle) / W 8 (lane marker; an ice dragon head forms at the hands) / R 2 (the dragon surges forward, its body segments trailing) / T 14 (a serpentine dragon of linked ice segments sweeps down the lane, damaging everything in it) / I 12 (the dragon crashes at the end of the lane into an ice-shard explosion).
- Sound: release `entity.ender_dragon.growl` at low volume, p1.8 + `block.powder_snow.place`; travel `block.glass.step` rapid; crash `block.glass.break` loud.
- Looks right when: the dragon's head and body are readable as a dragon, and its path matches the lane exactly.

## gravity_sword: Kagura Mikazuchi

**Undrawn Long Sword Style: "Slice" Kata** (slot 1, single-target)
- Inspired by: Kagura strikes with her sheathed sword in a precise, heavy cut.
- Beats: C 2 (deep purple palette) / W 5 (a stance with purple pressure distortion rings at the feet) / R 1 (a blink-fast slash, shown as a single clean dark-purple arc) / T 2 / I 10 (the slash line lingers on the target for 6 t, then splits, and the target is pushed down a little).
- Sound: windup `block.respawn_anchor.ambient` p0.6 quiet; release `entity.player.attack.sweep` p0.7 + `item.trident.hit`; impact `entity.player.attack.knockback`.
- Looks right when: the cut is a single crisp arc, so restraint and precision read clearly.

**Gravity Change** (slot 2, AoE)
- Inspired by: a crushing increase in gravity around her.
- Beats: C 3 (a ground circle around Kagura) / W 6 (the radius marker darkens and dust particles start falling fast) / R 2 (a downward pressure wave: blocks visually "dent" with a ring shader, and particles slam to the ground) / T 40 (a dark violet haze, foes sink with slowed movement and a downward particle drizzle on them) / I 8 (the pressure lifts with an upward puff).
- Sound: release `block.anvil.land` p0.5 + `entity.warden.heartbeat`; loop low `block.beacon.ambient` p0.5; end `entity.breeze.wind_burst` p0.6.
- Looks right when: the area feels heavy, with particles and foes visibly pushed down inside a radius that matches the marker.

## heavenly_body: Jellal Fernandes

**Altairis** (slot 1, single-target)
- Inspired by: a dark sphere of condensed star power hurled at a target.
- Beats: C 3 (a heavenly-body circle with constellation lines) / W 10 (star particles spiral into a dark sphere with a white starry rim, held overhead) / R 2 (the sphere launches) / T until hit (a trail of tiny stars) / I 14 (an implosion pull of 2 t, then a dark burst with star sparkles).
- Sound: windup `block.beacon.power_select` p1.4 + `entity.firework_rocket.twinkle_far`; release `entity.ender_eye.launch`; impact `entity.generic.explode` p1.4 + `block.amethyst_block.chime`.
- Looks right when: the sphere looks dark and full of stars, and the impact implodes before it bursts.

**Grand Chariot** (slot 2, AoE)
- Inspired by: seven points of light in a constellation strike the area.
- Beats: C 4 (a large ground circle at the aimed spot) / W 14 (seven bright points appear in the sky above in the shape of the Big Dipper, joined by faint constellation lines, with seven small ground markers below) / R 1 per point, 2 t apart (beams of starlight strike down at each marker) / T 14 / I 12 (each strike leaves a glowing star scorch that fades).
- Sound: windup `block.beacon.ambient` + `entity.firework_rocket.twinkle` ×7; strikes `block.amethyst_block.break` + `entity.lightning_bolt.impact` at low volume, ×7 staggered.
- Looks right when: the seven-star constellation is visible before it strikes, and each strike hits its own marker.

---

## HUD icons (all 40 moves)

Each move needs a 32×32 pixel-art icon in its school palette: a bold single-subject silhouette (lance, wave, cards, eagle) on a dark rounded square with a 1 px edge-color border. Store them at `assets/arcaneguilds/textures/gui/move/<move_id>.png`. The icons must be distinguishable from each other in grayscale.
