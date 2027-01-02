# Boss parts, twists and armour upgrades

Evan (Dec 27) asked for drops people play for again and again, repeated fights that don't feel the same, and a grind such as upgrading armour. This is the first of three parts; [spell styles](spell-styles.md) are the second, and the dungeons are the third: [Pandemonium](pandemonium.md), then the [Sky Labyrinth](sky-labyrinth.md).

## The loop

Beat a story boss, go back for a rematch with two random twists, break its parts for materials, and upgrade armour with them.

## Boss parts (`BossParts`, `BossFights`)

| Boss | Part | When it breaks | Drops |
|---|---|---|---|
| Hakobe Ape King | Crushing Fist | its hits are a fifth lighter | Beast Hide |
| | Ice Crown | it takes a fifth more damage | Beast Hide, maybe a Beast Heart |
| Reaper of Eisenwald | Scythe Arm | big attacks come more slowly | Spell Thread |
| | Storm Cloak (on its back) | it can't leap | Spell Thread, maybe a Spell Core |
| Phantom Lord Master | Magic Staff | big attacks come more slowly | Magic Steel |
| | Wizard Saint Medal | it takes a fifth more damage | Magic Steel, maybe a Steel Core |

- A hit counts for the part its caster aims at. A part takes 14 to 16% of the boss's health in such hits, so aiming never costs damage.
- Parts work in the story fight too. The chance of the rare material is 25%, plus 10% for each rematch level.
- To give another boss parts, add it to `BossParts.BOSSES`. `BossPartsTest` checks the quest and the look exist.

## Twists (`BossTwists`)

Every rematch has two of eight: Frozen Floor, Featherweight, Trading Places, Mirror Magic, Starfall, Made of Glass, Thirst and Fury. The portal's window shows them. They are saved with the player and change only after a win, so leaving doesn't roll easier ones. A win pays 1 to 3 materials for the level plus 1 or 2 for each twist.

## The Jupiter cannon (`JupiterCannon`)

At 55% health (and again at 25% on Nightmare) the cannon over Phantom Lord's summit charges for 25 seconds and shields its master. It has 3 cores, one more for each extra player up to 5, and each stands four hits of any spell, so no school has an edge. Broken in time, it takes a tenth of his health and drops 2 Magic Steel and a Steel Core. Otherwise it takes 70% of everyone's health, but never kills.

## Armour +1 to +10 (`ArmourUpgrades`)

- The level sits on the piece, so it can be traded. Upgrading never fails.
- One level costs `level + 2` materials, `2 + 2 x level` Lacrima Shards and `1,000 x (level + 1) x (1 + rarity)` Jewel, where level is the one it has and rarity runs from 0 (Common) to 4 (Legendary). From +5 on it also takes 1 to 3 rare materials. One Common piece to +10 is 65 materials, 9 rare ones, 110 shards and 55,000 Jewel.
- Each level takes 1% off monsters' hits. Against players a full +10 set takes about 3% off, and in fair duels nothing (`ArmourUpgradesTest`).
- At +5 a piece shows crystals and carries Fury, Flow or Guard; at +10 it has an aura and counts twice. All three work against monsters only.

## Checking it

`FC_BENCH_BOSS=1 ./gradlew :neoforge:runBenchClient` takes pictures of the armour, the pages and the fights (`FC_BENCH_BOSS_SET=fights` for the fights alone). `BossFightTests` plays the rules on a server.
