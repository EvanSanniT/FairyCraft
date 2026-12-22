# Even schools (power balance steps B2 and B3)

Targets Evan approved: Slayers win about 60% of even fights, other Lost Magic about 53%, nobody is left behind, and a
higher level or better player can beat anyone. No global nerfs.

## B2: stat growth

Twenty schools grew too fast or too slowly compared with the rest. Their automatic points moved between fighting stats
(Health, Defense, Magic Power) and the others until each school wins about as often at Level 100 as at Level 1. Every
school keeps its lead stat. The other 18 schools are unchanged. The story pace test reads XP, not stats, so it is
unaffected; how fast tanks and supports clear quests should be felt in the B6 playtest.

## B3: one dial per school

`pvp_dials` in `balance.json`. It only counts between players. A school at 1.10 deals 10% more to players and takes the
inverse. A tank's dial only touches the damage it deals, so tanks keep their full 25% and pay with softer hits.

## Result

| Matchups one side wins more than 75% (of 703) | Before | After |
| --- | ---: | ---: |
| Level 1 | 350 | 33 |
| Level 50 | 440 | 32 |
| Level 100 | 503 | 35 |

What is left is mostly a Slayer eating the only element its opponent has (step B4) and a few Slayers against each other.

| School | Level 1 | Level 50 | Level 100 | Dial |
| --- | ---: | ---: | ---: | ---: |
| animal_soul | 45% | 48% | 50% | 1.07 |
| arc_of_embodiment | 47% | 49% | 54% | 1.03 |
| arc_of_time | 52% | 47% | 51% | 1.11 |
| beast | 45% | 52% | 44% | 0.86 |
| card_magic | 49% | 48% | 41% | 0.91 |
| celestial_spirit | 47% | 44% | 49% | 1.01 |
| crash | 46% | 50% | 53% | 0.94 |
| demon | 53% | 47% | 39% | 1.08 |
| earth | 46% | 49% | 46% | 0.76 |
| edolas_staves | 48% | 44% | 49% | 1.22 |
| fire | 43% | 47% | 51% | 1.02 |
| fire_dragon_slayer | 50% | 56% | 62% | 0.91 |
| fire_god_slayer | 55% | 56% | 61% | 0.94 |
| gravity_sword | 48% | 43% | 49% | 1.08 |
| guns_magic | 45% | 49% | 44% | 0.96 |
| heavenly_body | 41% | 47% | 52% | 1.00 |
| high_speed | 43% | 50% | 48% | 1.13 |
| ice_devil_slayer | 53% | 57% | 60% | 1.00 |
| ice_make | 46% | 45% | 50% | 0.98 |
| iron_dragon_slayer | 55% | 59% | 58% | 0.60 |
| lightning | 43% | 46% | 49% | 1.19 |
| lightning_dragon_slayer | 56% | 57% | 57% | 0.98 |
| lightning_god_slayer | 54% | 60% | 58% | 0.59 |
| memory_make | 59% | 51% | 41% | 1.08 |
| poison_dragon_slayer | 65% | 58% | 45% | 1.11 |
| script_magic | 46% | 42% | 53% | 1.23 |
| seith_magic | 46% | 45% | 50% | 1.09 |
| sensory_link | 53% | 48% | 38% | 1.09 |
| shadow_dragon_slayer | 55% | 59% | 58% | 1.02 |
| sky_dragon_slayer | 59% | 53% | 57% | 1.07 |
| sky_god_slayer | 56% | 54% | 59% | 1.06 |
| solid_script | 54% | 46% | 41% | 1.22 |
| sword_magic | 48% | 43% | 49% | 0.98 |
| teleport | 55% | 51% | 34% | 1.23 |
| titan | 45% | 47% | 48% | 0.74 |
| water | 47% | 44% | 51% | 1.12 |
| white_dragon_slayer | 51% | 56% | 61% | 0.95 |
| wind | 48% | 51% | 41% | 1.13 |

These are bots, with estimated skill. `FairFightsRulesTest` fails if a later change breaks the targets.
