# Even schools (power balance steps B2 and B3)

Targets Evan approved: Slayers win about 60% of even fights, other Lost Magic about 53%, nobody is left behind, and a
higher level or better player can beat anyone. No global nerfs.

## B2: stat growth

Twenty-seven schools grew too fast or too slowly compared with the rest. Their automatic points moved between fighting stats
(Health, Defense, Magic Power) and the others until each school wins about as often at Level 100 as at Level 1. Every
school keeps its lead stat. The other 11 schools are unchanged. The story pace test reads XP, not stats, so it is
unaffected; how fast tanks and supports clear quests should be felt in the B6 playtest.

## B3: one dial per school

`pvp_dials` in `balance.json`. It only counts between players. A school at 1.10 deals 10% more to players and takes the
inverse. A tank's dial only touches the damage it deals, so tanks keep their full 25% and pay with softer hits.

## Result

| Matchups one side wins more than 75% (of 703) | Before | After |
| --- | ---: | ---: |
| Level 1 | about 350 | 29 |
| Level 50 | about 440 | 33 |
| Level 100 | about 500 | 23 |

What is left is mostly a Slayer eating the only element its opponent has ([step B4](answer-spells.md) fixes six schools) and a few Slayers against each other.

| School | Level 1 | Level 50 | Level 100 | Dial |
| --- | ---: | ---: | ---: | ---: |
| animal_soul | 46% | 48% | 46% | 1.08 |
| arc_of_embodiment | 50% | 48% | 51% | 1.03 |
| arc_of_time | 52% | 48% | 48% | 1.12 |
| beast | 46% | 52% | 43% | 0.87 |
| card_magic | 45% | 46% | 50% | 0.89 |
| celestial_spirit | 47% | 43% | 48% | 1.01 |
| crash | 46% | 50% | 51% | 0.95 |
| demon | 45% | 48% | 49% | 1.04 |
| earth | 47% | 48% | 43% | 0.77 |
| edolas_staves | 48% | 44% | 45% | 1.23 |
| fire | 46% | 47% | 47% | 1.03 |
| fire_dragon_slayer | 53% | 59% | 59% | 0.91 |
| fire_god_slayer | 54% | 56% | 58% | 0.94 |
| gravity_sword | 52% | 42% | 48% | 1.10 |
| guns_magic | 49% | 49% | 41% | 0.99 |
| heavenly_body | 45% | 48% | 50% | 1.01 |
| high_speed | 44% | 49% | 47% | 1.14 |
| ice_devil_slayer | 56% | 57% | 58% | 1.01 |
| ice_make | 48% | 46% | 48% | 0.99 |
| iron_dragon_slayer | 56% | 61% | 55% | 0.61 |
| lightning | 47% | 47% | 46% | 1.20 |
| lightning_dragon_slayer | 53% | 59% | 57% | 0.99 |
| lightning_god_slayer | 57% | 61% | 54% | 0.60 |
| memory_make | 55% | 49% | 46% | 1.05 |
| poison_dragon_slayer | 56% | 55% | 57% | 1.04 |
| script_magic | 47% | 44% | 50% | 1.24 |
| seith_magic | 48% | 46% | 49% | 1.11 |
| sensory_link | 47% | 47% | 47% | 1.03 |
| shadow_dragon_slayer | 57% | 59% | 53% | 1.02 |
| sky_dragon_slayer | 62% | 53% | 54% | 1.08 |
| sky_god_slayer | 59% | 54% | 58% | 1.07 |
| solid_script | 54% | 44% | 41% | 1.23 |
| sword_magic | 48% | 43% | 46% | 0.99 |
| teleport | 43% | 47% | 52% | 1.14 |
| titan | 45% | 47% | 47% | 0.76 |
| water | 48% | 44% | 49% | 1.13 |
| white_dragon_slayer | 54% | 60% | 61% | 0.96 |
| wind | 46% | 49% | 48% | 1.09 |

These numbers are for mages before Prestige III; see `playtest-matchups.md` for what changes there.

These are bots, with estimated skill, from before they could transform or call spirits (see `transformations-and-spirits.md`). `FairFightsRulesTest` fails if a later change breaks the targets.

## Guns pierces tanks

Evan's yes, Dec 22 2026. Guns Magic runs out of Mana before it gets through a tank's health, so its hits ignore half of the
tank's 25% damage reduction (`fair_fights.tank_pierce` in `balance.json`). It only counts between players. Tanks are just as
tough against every other school. In bot duels at Level 50, Guns goes from 17% to about 35% against Titan, and the tank Slayers
(Iron Dragon, Lightning God) still win more often than not.

## Ranges

Evan's picks, Dec 22 2026.

| Spells | Before | Now |
| --- | ---: | ---: |
| 19 Slayer roars, breaths and the other roar-style cones | 12 | 16 (24 with Dragon Force where it lengthens the roar) |
| 3 Wing Attacks (Fire Dragon, Sky Dragon, White Shadow Dragon) | 8 | 10 |
| 33 spells that hold a target for a second or more | 17 to 24 | 16 |

- `SpellReach.HOLD_MAX` keeps every hold at 16 or less, guns included. Slows (Sleep Magic, Sensory Link), shots with a shorter
  stun and Teleport's blinks aren't holds, so they keep their range.
- Longer reach counts as power, so nine of the longer spells paid for it: six wait 1 or 2 ticks longer, and Lightning Dragon's
  Roar, Poison Dragon's Roar and Sky Dragon's Wing Attack cost 1 more Mana. Iron Rock Spikes and Water Lock got 1 Mana cheaper
  because they reach less.
- Bots afterwards: 16, 25 and 11 of 703 matchups are lopsided at Levels 1, 50 and 100. Every Slayer still beats its own element.

## No chained holds

A new hold used to replace one that was still running, so holds cast in turn could skip the 1.5 s free window. Now a held
target can't be held again until the first hold ends and its free window is over. Iced Shell's seal is the only exception.

Slows on players follow the same rule (Evan's yes, Dec 22 2026; `SlowBreak`): a second slow never extends the first, and nobody
can slow that player for 1.5 s after it ends. The half-second drag that Control magics add to every hit is too short to use up
the break, but it can't land during it either. Monsters and bosses are slowed as before. With this in the bots, 22, 23 and 15 of
703 matchups are lopsided at Levels 1, 50 and 100, and school averages barely move.
