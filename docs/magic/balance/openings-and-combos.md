# Openings and combos

Evan, Dec 24 2026: "do every reccomendations". This covers the two for magic: more loadouts worth using, and a reason for friends to mix schools.

## Openings: more loadouts worth using

After one of these spells, your next attack within 3 seconds hits harder. The bonus shows above the spell bar.

| Spell | Next attack |
| --- | --- |
| A movement spell from the spell bar | 50% more damage |
| A spell that holds or slows a foe, once it lands | 25% more damage |

- The dodge key opens nothing, because every mage has it for free.
- Movement, hold and slow spells never use an opening up, so two of them can't feed each other.
- One hold opens a foe up once, however long it lasts.
- Shields give no bonus. A loadout with a shield already wins as often as one with four attacks.
- It works on players and monsters.

Numbers: `openings` in `balance.json`. Code: `Openings`, `FairFights.opens`.

### What the test bots had wrong

The older reports said that four attacks beat a mixed loadout 60 to 64% of the time. Most of that was the test, not the game: the bots spent one of their four slots on the dodge that real players get for free on the dodge key. `SparringSim` now gives every bot its school's dodge key on top of four spells.

Win rate at Level 50 against the usual mix of loadouts:

| Loadout | Win rate |
| --- | --- |
| Four attacks | 47% |
| Three attacks, one hold or slow | 48% |
| Three attacks, one shield | 48% |
| Three attacks, one movement spell | 53% |
| Two attacks, one hold or slow, one shield | 47% |
| Two attacks, one hold or slow, one movement spell | 50% |
| Two attacks, one shield, one movement spell | 48% |
| Two attacks, two shields | 35% |

Without openings, three attacks with a movement spell won only 38%. `EvenSchoolsTest` fails if four attacks ever win more than 55%.

## Combos: a reason to mix schools

When two mages of different schools hit the same foe within 4 seconds, the second hit does more. A foe can be hit by one combo every 2 seconds.

| Schools | Second hit | Also |
| --- | --- | --- |
| Any two different schools | 15% more damage | |
| Fire with wind or poison | normal | Firestorm: half that hit's damage again to the foe and everything within 3 blocks |
| Lightning with water or iron | 25% more damage | Shock: a short stun |
| Ice with water | 25% more damage | Freeze: held for a second |
| Fire with ice | 25% more damage | Steam: blinded for 2 seconds |
| Dark with light or celestial | 25% more damage | Eclipse: 10% more damage from everyone for 3 seconds |

- Against monsters any two players combine. Against a player only guild, team and party mates do.
- Nobody combines with themselves, so one-on-one fights are the same as before.
- The five named reactions existed since step 3.11, but both hits had to land within one second and most did no extra damage, so they were rarely seen.

Code: `ReactionTracker`, `Elements.REACTIONS`.

## Balance after this

Giving the bots their dodge key showed that the old numbers were further off than we thought, so every school was set again to the win rates it is meant to have. Lopsided pairs (75% or more) out of 703, with the corrected bots:

| | Level 1 | Level 50 | Level 100 |
| --- | --- | --- | --- |
| Before, Prestige 0 | 148 | 152 | 198 |
| After, Prestige 0 | 45 | 54 | 69 |
| Before, Prestige I | 115 | 117 | 182 |
| After, Prestige I | 44 | 57 | 70 |
| Before, Prestige III | 133 | 120 | 182 |
| After, Prestige III | 50 | 68 | 94 |

- A Slayer still wins more against its own element at every level and prestige tested (`AnswerSpellsTest`).
- Three Card Magic spells had the wrong element: Summoned Lightning is now lightning, Icicle is ice and Sleep Card is arcane instead of fire. Fire Slayers used to eat nearly the whole school. They still win that matchup.
- Wind's three spells that Sky Slayers can't eat cost 1 less Mana, because Wind ran dry first.
- Demon full forms are 8% softer against players and Demon mages are stronger outside them.
