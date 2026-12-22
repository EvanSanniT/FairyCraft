# Honest duel test (power balance step B1)

`SparringSim` used to give every bot the same 120 health and the same damage, so its report (45 lopsided matchups of
703) only compared spell lists. Bots now carry what a real player of that school carries (`Fighter`).

## What a bot has now

- Its school's automatic stats at the chosen level: health, Defense, Mana, recovery, speed, Magic Power, Strength.
- Its role edge and its prestige damage.
- Punches, or the best common weapon its school can draw. Gun shots and thrown cards cost Mana.
- Slayer eating: three meals, then 10 seconds of being full.
- The Slayer power-up from Prestige III, turned on once below 70% health.
- A skill level that changes how often it reacts, hits and gets hit. These numbers are estimates.

Quick hits overlap as they do in Minecraft: within half a second only the stronger part of a hit counts. The two schools
take turns acting first, because acting first is an edge.

## What it can't see

Take Over and Beast form punches, rarer weapons and their perks, Weapon Arts, companions, spirits, terrain and real aim.

## Where the schools stand before any fix

| Same level on both sides | Matchups one side wins more than 75% (of 703) |
| --- | ---: |
| Level 1 | 350 |
| Level 50 | 440 |
| Level 100 | 503 |

Win rate against all other schools at Level 50, average skill:

| School | Wins |
| --- | ---: |
| iron_dragon_slayer | 96% |
| lightning_god_slayer | 96% |
| earth | 94% |
| titan | 87% |
| beast | 85% |
| fire_dragon_slayer | 75% |
| guns_magic | 71% |
| fire_god_slayer | 70% |
| white_dragon_slayer | 68% |
| card_magic | 68% |
| sword_magic | 68% |
| crash | 65% |
| lightning_dragon_slayer | 65% |
| ice_make | 60% |
| ice_devil_slayer | 60% |
| heavenly_body | 54% |
| fire | 50% |
| gravity_sword | 49% |
| demon | 44% |
| poison_dragon_slayer | 44% |
| memory_make | 44% |
| arc_of_embodiment | 40% |
| shadow_dragon_slayer | 40% |
| sensory_link | 39% |
| wind | 38% |
| animal_soul | 32% |
| sky_god_slayer | 32% |
| sky_dragon_slayer | 30% |
| teleport | 29% |
| celestial_spirit | 29% |
| seith_magic | 28% |
| solid_script | 24% |
| water | 23% |
| arc_of_time | 23% |
| edolas_staves | 22% |
| script_magic | 21% |
| lightning | 19% |
| high_speed | 18% |

The gap comes from automatic stats: Health and Defense are worth far more in a duel than Mana, Focus and Speed, and
tanks also take 25% less damage. Step B2 evens that out.
