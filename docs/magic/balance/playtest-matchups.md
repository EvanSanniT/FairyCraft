# Ten matchups to play (power balance step B6)

For Evan and Brad. Play each one as a best of three, then swap sides, so six fights decide it. "Bots say" is how often the
first mage wins with random loadouts, 3,000 duels each. Write down who won and what felt unfair.

| # | First mage | Second mage | Bots say | What to watch |
| --- | --- | --- | ---: | --- |
| 1 | Wind, Level 50 | Fire Dragon Slayer, Level 50 | 46% | The main question: does Wind have a real chance? |
| 2 | Wind, Level 65 | Fire Dragon Slayer, Level 50 | 77% | A higher level beats a Slayer |
| 3 | Fire, Level 50 | Fire Dragon Slayer, Level 50 | 35% | Was 5% before Fire got its three uneatable spells (step B4). Bring them |
| 4 | Water, Level 50 | Earth, Level 50 | 49% | The tank hits softer but is still hard to bring down |
| 5 | High Speed, Level 50 | Titan, Level 50 | 42% | Speed against size |
| 6 | Lightning, Level 100 | Iron Dragon Slayer, Level 100 | 38% | Was close to hopeless before |
| 7 | Celestial Spirit, Level 50 | Requip, Level 50 | 50% | These bots didn't use spirits or rare swords |
| 8 | Guns, Level 50 | Titan, Level 50 | 34% | Was 19% before bullets pierced half of a tank's protection. Does it feel fair to both? |
| 9 | Teleport, Level 100 | Crash, Level 100 | 62% | Escaping against a Lost Magic |
| 10 | Wind, Level 100, Prestige III | Fire Dragon Slayer, same | 45% | Dragon Force is on. A clearly better Wind player wins 84% |

Use `/duel fair <player>` to repeat any of them when your levels differ.

## Prestige III free points

From Prestige III players place their own points. With the plain stats, putting them in Health, Defense and Magic Power beat the
school's own spread 99% of the time, because fights are won by damage times toughness and the other four stats gave neither.
Keeping half of the points fixed didn't help (93 to 97%), and neither did making the other four stats 2 to 4 times stronger.

So from Prestige III (Evan's yes, Dec 22 2026: no limit on growth) every stat also helps in a fight:

| Stat | Also gives, per point |
| --- | --- |
| Focus, Strength | +0.3% spell damage (half of Magic Power) |
| Mana, Speed | +1 health (half of Health) |

Health's cap of 600 is gone too. Minecraft stops at 1,024, so past that each hit is divided over the rest and the screen shows
the full number.

| Total points | Stack beats the school's spread, before | Now |
| ---: | ---: | ---: |
| 754 (Level 100 today) | 99% | 65% |
| 1,744 | 83% | 45% |
| 3,724 | 75% | 41% |

- The best mixed build tried still beats the automatic spread 71 to 86% of the time (it was about 100%), so placing points well
  pays off.
- Everything in Magic Power still loses most fights.
- Slayers average 57% at Prestige III (they were at 64%). `slayer_edges_prestige` in `balance.json` keeps each one ahead of the
  element it eats, when both mages are at Prestige III or higher.
- Quest foes use the same formulas, so they grow with their rating as before.
- About 160 of 703 school matchups are lopsided at Prestige III, the same as before. Slayer power-ups, which were left at full
  strength on purpose, are part of that.
- Below Prestige III nothing changes. The numbers live in `stats.json`; `FairFightsRulesTest` and `AnswerSpellsTest` guard them.
