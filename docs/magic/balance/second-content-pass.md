# Second content pass: the power balance

A second, separate look at which magic beats which, made after the quests were redone. The method is the usual one: `SparringSim` lets every
school duel every other school, and a dial in `balance.json` is only moved when the simulated duels say so. What is new is that all six steps
below were tuned together, so a change that helps one level cannot quietly break another.

Goal: about 48% for a regular magic, about 55% for a Slayer magic (they are rare and hard to get, and a Slayer has to beat the element it eats).

| | Regular magics, before | after | Slayers, before | after |
| --- | --- | --- | --- | --- |
| Level 10, Prestige 0 | 39 to 55% | 40 to 54% | 52 to 61% | 53 to 60% |
| Level 50, Prestige 0 | 40 to 56% | 39 to 56% | 48 to 60% | 50 to 59% |
| Level 50, Prestige 1 | 41 to 61% | 42 to 55% | 46 to 64% | 48 to 59% |
| Level 50, Prestige 3 | 40 to 53% | 46 to 50% | 53 to 62% | 54 to 56% |
| Level 100, Prestige 0 | 42 to 57% | 46 to 50% | 42 to 61% | 53 to 57% |
| Level 100, Prestige 5 | 36 to 59% | 47 to 50% | 48 to 58% | 53 to 56% |

Below Prestige III the spread stays wider on purpose: a mage only has part of their moves there, and pulling harder on the dials would break
the matchups the show decides ([show-matchups.md](show-matchups.md)). Those all still hold, as `ShowMatchupsTest` and `AnswerSpellsTest` check.

## Against monsters

The dials above only count between players. Against monsters a few magics were far slower or faster than their role should be, so
`fair_fights.monster_dials` nudges the damage their spells do to anything that is not a player. Damage per second as a share of the average:

| Magic | Before | Dial |
| --- | --- | --- |
| Animal Soul | 60 to 75% | 1.3 |
| Shadow Dragon Slayer | 70 to 78% | 1.15 |
| Teleport, High Speed | about 70 to 88% | 1.12 |
| Wind | low end of its role | 1.1 |
| Sword Magic, Gravity Sword | 138 to 147% | 0.9 |

## Every school, in % of duels won (before → after)

| School | L10 P0 | L50 P0 | L50 P1 | L50 P3 | L100 P0 | L100 P5 |
| --- | --- | --- | --- | --- | --- | --- |
| animal soul | 55 → 54 | 48 → 47 | 45 → 44 | 49 → 48 | 47 → 48 | 48 → 48 |
| arc of embodiment | 44 → 48 | 45 → 49 | 43 → 48 | 46 → 50 | 50 → 49 | 46 → 49 |
| arc of time | 50 → 50 | 52 → 51 | 45 → 44 | 47 → 48 | 50 → 49 | 41 → 48 |
| beast | 50 → 45 | 53 → 50 | 51 → 48 | 52 → 48 | 47 → 48 | 52 → 48 |
| card magic | 50 → 48 | 51 → 49 | 47 → 47 | 50 → 48 | 57 → 49 | 53 → 47 |
| celestial spirit | 50 → 45 | 56 → 50 | 61 → 54 | 53 → 50 | 55 → 50 | 59 → 48 |
| crash | 51 → 48 | 50 → 49 | 48 → 46 | 50 → 48 | 52 → 48 | 47 → 48 |
| demon | 55 → 52 | 49 → 48 | 46 → 43 | 49 → 48 | 45 → 48 | 56 → 48 |
| earth | 39 → 40 | 46 → 49 | 51 → 54 | 44 → 48 | 43 → 48 | 41 → 49 |
| edolas staves | 48 → 48 | 49 → 50 | 48 → 48 | 47 → 49 | 54 → 46 | 46 → 48 |
| fire | 46 → 42 | 50 → 48 | 56 → 55 | 51 → 47 | 48 → 48 | 50 → 48 |
| fire dragon slayer | 59 → 58 | 56 → 55 | 52 → 51 | 56 → 54 | 56 → 55 | 48 → 55 |
| fire god slayer | 55 → 54 | 56 → 56 | 54 → 53 | 62 → 55 | 59 → 57 | 58 → 54 |
| gravity sword | 54 → 50 | 45 → 41 | 57 → 53 | 49 → 48 | 51 → 48 | 57 → 47 |
| guns magic | 46 → 48 | 45 → 44 | 54 → 53 | 51 → 50 | 47 → 48 | 51 → 48 |
| heavenly body | 40 → 44 | 46 → 50 | 46 → 50 | 42 → 48 | 46 → 48 | 53 → 48 |
| high speed | 45 → 45 | 46 → 45 | 50 → 50 | 41 → 49 | 45 → 48 | 36 → 48 |
| ice devil slayer | 52 → 58 | 53 → 57 | 46 → 50 | 54 → 54 | 50 → 55 | 48 → 53 |
| ice make | 45 → 46 | 49 → 50 | 46 → 47 | 49 → 48 | 48 → 48 | 48 → 49 |
| iron dragon slayer | 58 → 55 | 57 → 53 | 64 → 59 | 57 → 56 | 54 → 55 | 58 → 54 |
| lightning | 48 → 50 | 42 → 42 | 51 → 52 | 46 → 49 | 45 → 48 | 54 → 47 |
| lightning dragon slayer | 54 → 56 | 55 → 58 | 51 → 54 | 54 → 54 | 56 → 53 | 57 → 56 |
| lightning god slayer | 54 → 53 | 52 → 50 | 60 → 59 | 58 → 54 | 51 → 55 | 54 → 55 |
| memory make | 50 → 52 | 46 → 47 | 41 → 43 | 44 → 47 | 48 → 48 | 38 → 50 |
| poison dragon slayer | 58 → 58 | 58 → 58 | 52 → 51 | 58 → 54 | 60 → 55 | 55 → 54 |
| script magic | 48 → 47 | 56 → 56 | 41 → 42 | 49 → 48 | 44 → 47 | 50 → 47 |
| seith magic | 41 → 42 | 49 → 48 | 53 → 53 | 47 → 46 | 49 → 47 | 49 → 47 |
| sensory link | 47 → 46 | 52 → 52 | 45 → 46 | 48 → 48 | 51 → 48 | 46 → 48 |
| shadow dragon slayer | 52 → 56 | 48 → 53 | 51 → 55 | 53 → 54 | 42 → 56 | 49 → 54 |
| sky dragon slayer | 57 → 60 | 55 → 58 | 48 → 49 | 54 → 55 | 56 → 57 | 52 → 56 |
| sky god slayer | 61 → 58 | 60 → 59 | 49 → 48 | 60 → 55 | 61 → 53 | 56 → 54 |
| solid script | 54 → 51 | 49 → 46 | 50 → 46 | 46 → 49 | 48 → 47 | 48 → 48 |
| sword magic | 55 → 53 | 40 → 39 | 50 → 50 | 49 → 47 | 46 → 48 | 50 → 49 |
| teleport | 40 → 46 | 40 → 46 | 47 → 52 | 40 → 48 | 42 → 48 | 47 → 49 |
| titan | 49 → 44 | 52 → 48 | 56 → 52 | 50 → 48 | 50 → 48 | 52 → 49 |
| water | 44 → 47 | 44 → 48 | 44 → 48 | 44 → 48 | 47 → 47 | 46 → 48 |
| white dragon slayer | 55 → 55 | 56 → 56 | 54 → 54 | 60 → 54 | 56 → 55 | 58 → 53 |
| wind | 43 → 47 | 42 → 46 | 48 → 50 | 40 → 48 | 42 → 48 | 40 → 48 |
