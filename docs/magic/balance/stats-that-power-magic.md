# Stats that power your magic

Evan (Dec 26 2026): "when you increase your stats it should affect your magic damage; if I have High Speed, the faster I am the faster my attacks are, same with strength and defense." Code: `StatPower` (stats) and `FairFights.rangeGrowth` (range).

## What each stat does for spells

These come on top of what the stats already did (melee, health, running speed and so on). They count from Level 1 and have no upper limit.

| Stat | For every magic, per point | Extra when it is the magic's main stat |
| --- | --- | --- |
| Magic Power | +0.6% spell damage | none, it already gives the most |
| Strength | +0.3% spell damage | +0.3% more |
| Focus | +0.3% spell damage, quicker casts and Mana as before | +0.3% more |
| Speed | waits and cast times divided by 1 + 0.001 (9% shorter at 100 points) | divided by 1 + 0.002 (17% shorter at 100 points) |
| Mana | more Mana, as before | +0.4% spell damage |
| Defense | shields and walls last 0.4% longer and take more hits | +0.2% spell damage |
| Health | healing spells heal 0.3% more | +0.2% spell damage |

| Main stat | Magics |
| --- | --- |
| Speed | High Speed, Lightning, Wind, Teleport, Animal Soul, Shadow Dragon Slayer |
| Strength | Sword, Gravity Sword, Demon, Lightning God Slayer |
| Defense | Beast Soul, Earth |
| Health | Titan, Iron Dragon Slayer |
| Mana | Arc of Time, Celestial Spirit, Card, Sensory Link, Solid Script, Sky Dragon Slayer, Sky God Slayer |
| Focus | Edolas Staves, Script |
| Magic Power | all others |

- Speed shortens the same waits that shrink with your level. Holds, dodges and forms keep theirs, and the lowest waits still count.
- A wall never stands for more than 60% of its own wait, so nobody can stay behind one for good.
- The Character tab shows what a stat does for your magic and what the next point gives.

## Range

Attacks reach further along the same curve as the shorter waits, up to 25% further in the end. A 10-block punch reaches 11.2 blocks at Level 100 and 12 at Prestige III, Level 100. Holds, dodges, shields and the size of an area stay the same. The effects are drawn as far as the spell hits.

## Why fights between players stay fair

`StatPower.even` takes the gain of the usual build back out of spells that hit another player, so two mages who grew the usual way are as strong against each other as before. Points a player places in their own way still count. A fair duel uses the usual points at the lower level and prestige for waits, casts, range and damage.

Longer range and faster casts help some magics more than others, so every school's player-versus-player dial was set again until its average was back where it was.

## Checked with bots

All 703 pairs of schools, 240 duels a pair, at eight stages, against the same table from before the change.

| | Level 1 | Level 50 | Level 50, Prestige I | Level 100 | Level 100, Prestige I | Level 1, Prestige III | Level 50, Prestige III | Level 100, Prestige III |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Pairs one side wins more than 75% of the time, before | 13 | 10 | 17 | 24 | 41 | 12 | 19 | 33 |
| after | 11 | 11 | 12 | 23 | 33 | 9 | 26 | 43 |
| School averages, before | 43-59% | 41-59% | 41-59% | 42-60% | 43-59% | 37-60% | 42-59% | 43-57% |
| after | 43-59% | 39-58% | 43-60% | 40-59% | 43-58% | 38-61% | 43-61% | 43-58% |

- Every school's average stays within about 6 points of where it was. Script Magic had gained 9 at Level 100; its dial there went down 3% afterwards.
- Every Slayer still wins more than half of its fights with mages of the element it eats, at Level 1, 50 and 100 and Prestige 0 to III (`AnswerSpellsTest`). Two pairs needed new knobs: `slayer_edge_fade_early` lets an edge shrink on the way to Level 100 before Prestige III, and `slayer_edges_origin` adds one from Prestige I, when Second Origin gives the prey more Mana.
- Leaning on one stat is a choice, not a win: with half of all points in the main stat, no magic wins 75% of even duels, and most lose (`FairFightsRulesTest`). Health and Defense still matter.

## Quests

Quest foes get their health from what a mage of the quest's rating deals (`QuestRating.offense`), and that counts every stat now. So a story boss at your rating lasts as long as before (bots in the Grand Magic Games: 27 s before, 25 s now for the same fight), and easier foes, wild monsters and animals fall faster than before.
