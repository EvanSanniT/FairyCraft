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

## Pictures

`FC_BENCH_SPELLS=ice_make,earth` with `:neoforge:runBenchClient` casts every spell of those schools, side by side and seen
from the side (names of single moves work too).
