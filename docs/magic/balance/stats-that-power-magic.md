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

RESULTS
