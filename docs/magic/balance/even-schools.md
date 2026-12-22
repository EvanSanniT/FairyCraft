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
| Level 1 | 350 | 34 |
| Level 50 | 440 | 34 |
| Level 100 | 503 | 33 |

What is left is mostly a Slayer eating the only element its opponent has (step B4) and a few Slayers against each other.

| School | Level 1 | Level 50 | Level 100 | Dial |
| --- | ---: | ---: | ---: | ---: |
| animal_soul | 44% | 46% | 48% | 1.07 |
| arc_of_embodiment | 50% | 47% | 54% | 1.03 |
| arc_of_time | 50% | 48% | 50% | 1.11 |
| beast | 44% | 51% | 45% | 0.86 |
| card_magic | 50% | 48% | 41% | 0.91 |
| celestial_spirit | 47% | 44% | 52% | 1.00 |
| crash | 45% | 50% | 52% | 0.95 |
| demon | 51% | 49% | 40% | 1.08 |
| earth | 45% | 47% | 45% | 0.76 |
| edolas_staves | 44% | 43% | 48% | 1.21 |
| fire | 44% | 47% | 49% | 1.01 |
| fire_dragon_slayer | 50% | 58% | 63% | 0.91 |
| fire_god_slayer | 55% | 58% | 61% | 0.94 |
| gravity_sword | 47% | 41% | 50% | 1.08 |
| guns_magic | 47% | 49% | 43% | 0.98 |
| heavenly_body | 43% | 46% | 53% | 1.00 |
| high_speed | 42% | 49% | 48% | 1.13 |
| ice_devil_slayer | 53% | 57% | 60% | 1.00 |
| ice_make | 44% | 45% | 50% | 0.98 |
| iron_dragon_slayer | 54% | 59% | 56% | 0.60 |
| lightning | 47% | 46% | 51% | 1.19 |
| lightning_dragon_slayer | 55% | 60% | 58% | 0.98 |
| lightning_god_slayer | 55% | 61% | 57% | 0.59 |
| memory_make | 58% | 50% | 41% | 1.08 |
| poison_dragon_slayer | 65% | 55% | 45% | 1.11 |
| script_magic | 46% | 41% | 51% | 1.23 |
| seith_magic | 46% | 45% | 51% | 1.09 |
| sensory_link | 54% | 49% | 39% | 1.09 |
| shadow_dragon_slayer | 55% | 61% | 55% | 1.01 |
| sky_dragon_slayer | 60% | 53% | 59% | 1.07 |
| sky_god_slayer | 57% | 55% | 61% | 1.06 |
| solid_script | 54% | 46% | 41% | 1.22 |
| sword_magic | 48% | 45% | 49% | 0.98 |
| teleport | 54% | 53% | 34% | 1.23 |
| titan | 45% | 46% | 48% | 0.74 |
| water | 48% | 42% | 50% | 1.12 |
| white_dragon_slayer | 51% | 59% | 62% | 0.95 |
| wind | 49% | 51% | 40% | 1.13 |

These numbers are for mages before Prestige III; see `playtest-matchups.md` for what changes there.

These are bots, with estimated skill. `FairFightsRulesTest` fails if a later change breaks the targets.
