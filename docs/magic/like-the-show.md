# Every magic like the show

Evan, Dec 24 2026: do for every magic what was done for Requip and Celestial, so that it works and looks like the show.
Plan and reference for the schools after [Take Over](take-over.md), one part per group.

## How a school is done

Three things, on top of the spells it already has (damage, cooldowns and names stay as they are):

1. **What you make looks like what it is.** A hammer of ice is a hammer. Objects are models from
   `tools/art/voxel/conjure.py`; `client/ConjureFx.java` says which spell calls up which one and how it moves.
2. **The magic is in your body.** Casting changes the mage: arms on fire, arms of water. Models from
   `tools/art/voxel/cast_body.py`; `client/CastWorn.java` puts them on.
3. **You live with your magic.** One small gift outside of spells per school, in `Nature.java`, shown on the Stats page
   of the K menu. Gifts help with getting about; none adds spell damage.

Slayers are different: their spells and bodies are made of packed flames and particles, never bare 3D shapes.

## The six elements

| Magic | In the show | What was wrong | Now |
|---|---|---|---|
| Fire (Macao, Totomaru) | Coloured fires that each do something: purple can't be blown or washed out, blue is cold, yellow stinks | Every fire was drawn orange | Violet, blue and yellow fires burn in their own colours (Purple Net stays orange: Evan, Dec 11). Hands and forearms burn while casting. Rain and water can't put out the fires you light. |
| Water (Juvia) | Her body IS water; blows pass through | Water shapes were good, the mage stayed dry | Water arms while casting; Water Body, Sierra and the dodges turn you to water for a moment. You breathe and swim in water and get Mana back faster when wet. |
| Wind (Erigor) | A scythe, a coat of storm (Storm Mail), flying on the wind | No scythe; auras were rings on the ground | The scythe is swung, thrown and brought down. Storm Mail and Tailwind Veil are worn. Falls never hurt. |
| Earth (Jura) | Pillars, walls and fists of iron rock from the ground; Rumbling Mt. Fuji; beads | Loose orange cubes | Rock fists, pillars, walls, domes, tablets, bead rings and the mountain. Arms of stone while casting. Hard to push. |
| Lightning (Laxus) | He turns into lightning to travel; drums and spears of thunder | The mage stayed a mage | Lightning Body and the dashes turn you into lightning. Thunderhead Mantle wears the drums. Real lightning fills your Mana. |
| Ice-Make (Gray, Lyon) | Static: weapons and walls. Dynamic: living animals | Everything was the same crystal | 28 spells make their thing: hammer, axe, bow, cannon, cage, scythe, Gungnir, Excalibur, eagles, tiger, mice, knights. Frozen hands. The cold can't touch you. |

Ice-Make Lance, Shield and Snow Dragon keep the looks Evan reviewed in the pilot.

## Warmth

Evan (Dec 25): the conjured things look right but the older look felt warmer. So every conjured thing (`client/fx/Warmth.java`)
has the bold ink line of the drawn spells, a soft glow in the spell's colour, loose bits of its element round it (dust, snow,
sparks, card suits, clockwork), a trail when it flies, and light of its own at night. Rock is sunlit orange-brown, Crash breaks
things into violet light, High Speed's afterimages are gold and Kagura's gravity is bright violet. `/fc effects minimal` and
the low setting leave the ink line out. A model box with see-through pixels gets no ink line (`voxkit.py` marks it).

## The Slayers

Their spells were already packed flames that work like the show (Dec 22). What was missing: a Slayer fights with a
dragon's body, but the mage's own body never changed.

* **The element burns on the limb a spell uses** (`client/SlayerLimbs.java`): the fist for an Iron Fist, the kicking feet
  for a Claw, both arms for a Wing Attack, the mouth for a Roar, everything from the head down for a Sword Horn. Pixel
  flames only, in the school's own colour; two colours in the dual modes; black flames for the God Slayers.
* **Bodies that change**: Cobra's red scaled arms and claws (Poison), Gajeel's steel fists and, for Iron Dragon's Scales
  and the other iron guards, a whole body of steel. Shadow dashes melt into a black shape with two eyes, lightning dashes
  travel as lightning, White dashes as light with a halo. Ice Devil casts with the black mark climbing the arm.
* **Attacks are big and stay big** (Evan, Dec 25; `client/fx/Swell.java`): while a Slayer's attack is drawn, every flame
  and solid part stands further off the line it travels along and is drawn about 1.8 times as large. It swells until it
  burns out, where it used to shrink away. Reach, hit areas and damage are the same: spells still end where the hit ends,
  rings on the ground stay within an eighth of the true radius, and a Roar is still narrower than the cone it hits. Close to the
  mage's own eyes the caster sees a smaller version of it, so the foe stays in view. Guards, heals and dodges are left alone.
* **Gifts**, on top of the meals, senses and motion sickness they already had:

| Slayer | Gift |
|---|---|
| Fire Dragon | Can't freeze; rain can't put out the fires he lights |
| Lightning Dragon | Runs 5% faster |
| Iron Dragon | Hard to push |
| Sky Dragon, Sky God | Falls never hurt |
| Shadow Dragon | Sneaking in the dark (light 7 or less) without casting or fighting makes you unseen |
| White Dragon | Blindness and Darkness don't stick |
| Poison Dragon | Dragon senses reach 32 blocks instead of 16 (Cobra hears everything) |
| Fire God | Rain and water can't put out the fires lit |
| Lightning God | Mana comes back 15% faster in a thunderstorm |
| Ice Devil | Can't freeze; Mana comes back 15% faster in snow lands |

## Lost Magic and the others

| Magic | In the show | Now |
|---|---|---|
| Arc of Time (Ultear) | A crystal orb, multiplied; things made old or new again | The orb flies as one, as many, or falls from the sky. Clock faces, clock hands as blades, an hourglass to be shut in, a bell, a pendulum. Clockwork turns round the wrists. The tool in your hand mends itself. |
| Arc of Embodiment (Rustyrose) | What he pictures becomes real: black sword, golden shield, Belcusas the Golden Arm, ghosts of Brittia, Tower of Dingir | Every one of them is that thing, and so are the maiden, the chariot, the hound, the paper drake, the sentinels and the citadel. The arm turns to gold. You build and dig from 2 blocks further. |
| Memory-Make (Rufus) | Remembers a spell, mixes it, makes it; fingers at his temple | Letters of light circle the head. The black frozen lightning sword, the mirror, the line of old swordsmen, the shrine gate, books. Monsters after you are marked: you never forget a face. |
| Crash (Gildarts) | Whatever he touches falls into cubes along a net of lines | The net runs up the arm, and what is hit comes apart in cubes. You dig faster. |
| Heavenly Body (Jellal) | Meteor wraps him in gold; Sema calls a meteor; seven stars | Meteor is worn, with the Great Bear's stars behind you. Sema is a burning rock. Stars circle the wrists. The seven-star spells looked right and stayed. |
| High Speed (Jet, Racer) | Too fast to see, copies of him left behind | Afterimages run with you, wind circles the ankles. You run faster and step over blocks. |
| Script Magic (Freed) | Dark Ecriture written on bodies, rune boxes nobody can leave, a rapier | Runes run down the arms, one eye burns. Every Jutsu Shiki is a box of rune walls. The lunges use the rapier. Curses wear off twice as fast. |
| Sensory Link | Two people joined by a mark | A snake of light round the wrist. Monsters after you are marked. |
| Solid Script (Levy) | Words that are the thing they say | The words looked right and stayed. Letters circle the writing hand. You see in the dark under a roof. |
| Teleport (Doranbolt) | Direct Line: gone, and there | The body breaks into slices while it travels. Doors and waystones are real. Ender pearls are ready at once. |
| Titan (Makarov) | His own arm shoots out, huge | The fist, palm and foot are your own arm and leg in your own skin and clothes, blown up (`client/OwnLimb.java`). You step over blocks and reach 1 block further. |

## Holder schools

Only what their spells look like, and a small gift outside of spells. Which item casts which spell is separate
work; spells keep their ids, so the two don't get in each other's way.

| Magic | In the show | Now |
|---|---|---|
| Card Magic (Cana) | Pictured cards with names: The Prayer's Fountain, Sexy Lady, Lovers, Thunderbolt's Fate | Eighteen painted cards (sun, moon, star, fountain, lovers, tower, world, mirror, shield, woman, joker, crown, the suits). A named spell throws, deals or stands up its own card. The next hand circles the wrists. Element cards looked right and stayed. You are luckier with loot and fishing. |
| Seith Magic (Bickslow) | Five wooden dolls he calls his babies, who fly in formation and fire together; Figure Eyes | The five dolls, each with its own face. They fly out, take up the formation the spell is named after (line, X, victory V, star, ring) and fire green beams. Totems are the dolls stood on each other. The visor goes on, the eyes burn green. Mana comes back faster in the dark. |
| Edolas Staves (Mystogan) | Five staves on his back, planted round him; magic circles on top of each other | The circles looked right and stayed, now with the staves planted round you. Staves fly, spin and rain down. All five are on your back while you cast. You sneak faster. |
| Gravity Sword (Kagura) | Fights with Archenemy in its scabbard; draws it once; makes people heavy or weightless | The scabbard does the work; only the Archenemy spells draw the blade. Weight is a slab of dark air coming down, no weight is ground floating up, and the well is a black hole. You can fall further unhurt. |
| Guns Magic (Alzack, Bisca) | Magic rounds of every kind | The rounds looked right and stayed. Six of them turn round the hand like a cylinder. Blasts push you half as far. |

## Pictures

`FC_BENCH_SPELLS=ice_make,earth` with `:neoforge:runBenchClient` casts every spell of those schools, side by side and seen
from the side (names of single moves work too).
