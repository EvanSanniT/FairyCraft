# FairyCraft

FairyCraft is a Fairy Tail inspired Minecraft modpack and server. Current release: **[0.9.2.2](releases/0.9.2.2/)**, for Minecraft Java 1.21.1 on NeoForge 21.1.268. Choose one school of magic, learn its spells, and take on quests with a player-run guild. **New player? Start with the [player guide](docs/PLAYER-GUIDE.md).**

<p align="center">
  <img src="magic-update/mage-hud.png" width="49%" alt="In-game mage HUD showing school, level, mana and Jewel">
  <img src="docs/magic/media/concept/01_ice_make_lance.png" width="49%" alt="Concept mockup of Ice-Make: Lance">
</p>
<p align="center"><sub>Left: the mage HUD in game (earlier build). Right: concept mockup of the planned magic style, not a screenshot.</sub></p>

## Engineering Bench

Craft an Engineering Bench to unlock the recipes for vehicle parts. Use a vehicle
blueprint on the bench with a chassis, wheels or a hull, seats, a compatible
engine and an SE-Plug in your inventory. The blueprint stays in your hand.
Use an engine blueprint at the bench with amethyst and iron blocks in Earth
Land, or build the same engine with Refined Lacrima Cores and iron in Edolas.

The first guild board job awards the Magic Bike and Spark Engine blueprints.
The first weekly bounty completion awards the River Boat and Flame Engine
blueprints. Later weekly completions still award a Rare armour cache. The Fairy
Hunter awards the Magic Four-Wheel blueprint. The Eisenwald story can award the Magic Mobile blueprint through the quest
reward hook when that quest lands.

Use the movement keys to drive and use the dismount key to get out. An SE-Plug
uses the driver's Mana outside Edolas. In Edolas, right-click with Lacrima Shards
to fuel the vehicle. Higher-level and higher-prestige drivers go faster and use
less Mana per block. Mana-powered speed is capped at 0.9 blocks per tick, including
boost and overclock. Sneak and use an empty hand to remove an engine, then
right-click with the new engine to install it. Use crafted armour plating,
a mounted lacrima cannon or boost on an assembled vehicle to fit the upgrade.
The dashboard shows the cannon and boost keybinds. Dragon Slayers still get
motion sickness. The guild Airship is reserved for the later guild build.

## Play

**Downloads are in the [`releases/`](releases/) folder.** Open the newest version folder (now [0.9.2.2](releases/0.9.2.2/)) and grab `FairyCraft-0.9.2.2-NeoForge-CurseForge.zip`. Import it in the CurseForge desktop app under **Minecraft → Create Custom Profile → Import**, then click **Play**. Everyone joining the server needs the same version; the server ZIP is in the same folder. [Which file do I want?](releases/README.md) · [Hosting a server](server/README.md)

The Ledger opens on first join. Browse a tab, select a school, preview its technique, or click **Try** (while unbound) to enter an isolated practice arena with a target dummy and temporary trial gear before choosing (**End Try** or `/ledger leave` returns you home). Then choose **Sign the Ledger → Confirm Binding**. Escape defers enrollment. Open it again with **K** or `/ledger`. Hold **Shift** and **scroll** to pick a move (move 1 is single target, move 2 is area or defensive; every school has one of each), then press **R** to cast it. Hold and release R for Gray’s wider shield. **V** ends a transformation or lets the ice wall go. Rebind R, V and K in Minecraft’s controls. **Motion: low** reduces embellishments and keeps the three illustrated practice beats still.

Eligible Slayers equip a power-up in **K → Forms**. Press **V** to activate or release it. Hold **C** to charge Mana. The power-up stays active while Mana lasts and shares a 90-second cooldown with every other power-up. Releasing it early with V is clean; running out of Mana leaves you Drained for 5 seconds. The first spell that lands in a power-up bursts onto the foes around its target. Once a day, a Slayer at low health who eats their element bursts into their power-up for free.

Press **X** to cycle through collected Requip gear, guns or cards. **Left-click** swings, fires or throws the drawn weapon, and **R** casts the selected item spell. **Shift + X** cycles the rounds a gun's rarity allows. Weapons with a Weapon Art use **right-click** to cast it. Hover over a weapon in **K → Arsenal** to see its level, damage, attack speed, reach and perk.

Open **K → Armour** any time, including before picking a school. Choose a slot to equip a piece from your collection, starting with the free Guild Uniform. Buy pieces there with Jewel while in Bellwake or the Edolas Royal City. The Fairy Hunter and Underworld King also award armour and eligible Arsenal gear. Open armour caches from structure chests, rare monster and boss drops, guild jobs and weekly bounties to unlock pieces from Common through Legendary. Armour contributes Defense and Toughness without changing the player model. Drawing Requip armour fills all four slots with its set and activates its bonus. Putting it away restores your personal armour.

| Path | School and anime reference | Move 1: single target | Move 2: area or defensive |
| --- | --- | --- | --- |
| Caster | Ice-Make · Gray & Lyon | Ice-Make: Eagle launches homing ice eagles that track round slight obstacles and chill the first foe (slowed 2 s). | Ice-Make: Shield. Hold for nine ticks for the wider wall. The wall is solid: players and mobs cannot walk through it, and it stops projectiles and enemy spells (tridents bounce off). It costs Ethernano only when cast, stands until the second hit it blocks shatters it, and goes when you cast anything else or press **V**. |
| Caster | Water · Juvia | Water Lock traps one foe in a sphere of water for 3 s: held in place (players slowed hard) and hurt once a second. | Water Slicer sweeps a broad lane; the blades cut each foe as they reach it. |
| Caster | Fire · Macao | Purple Rain arcs five violet bolts in a fan; each lands on the first foe in its lane. Up to three bolts count against one target. | Purple Net: a ring of violet fire laces into a net 4 blocks round you, burning and slowing up to six foes. |
| Caster | Wind · Erigor | Storm Shred sends two travelling wind crescents at the first foe in a narrow lane. | Storm Mail: wind armor for 5 s. Projectiles do 40% less, melee attackers are thrown back, and your own blows hit 15% harder. |
| Caster | Lightning · Yuri | A Lightning Magic bolt at one foe. | Thunder Palace: four lacrima orbs hang round the aimed spot and, after a 0.75 s warning, strike everything inside the 4-block ring. |
| Caster | Earth · Jura | Iron Rock Spikes raise a tall cage of stone around one foe on a visible patch of floor up to 20 blocks away and pin it for almost two seconds. | Iron Rock Wall: a 5 by 3 stone wall rises in front of you for 6 s. It is solid and stops projectiles and enemy spells; it never places blocks. |
| Misc | Solid Script · Levy | Solid Script: Fire sends the glowing word `FIRE` down your lane, damaging and burning the first foe (2 s). | Solid Script: Guard raises a solid 4-block rune barrier in front of you for 5 s that stops mobs, projectiles, and enemy spells. |
| Misc | Dark Écriture · Freed | Dark Écriture: Pain constricts one foe up to 20 blocks away, pulsing three hits over 2 s. | Dark Écriture: Reflection places a 3-block violet rune mirror in front of you for 2 s that turns incoming arrows and enemy spells back on their caster. |
| Misc | Heavenly Body · Jellal | Altairis launches a dark void sphere up to 24 blocks down your lane at one foe. | Grand Chariot calls seven celestial stars over the target area (24 blocks, radius 4.5), blasting up to six foes after a brief lock. |
| Holder | Requip Magic · Erza | Black Wing: Moon Flash dashes to the first foe in your lane and cuts it with a cross slash. | Heaven’s Wheel: Blumenblatt blitzes up to sixteen blocks and the swords cut every foe along the path. |
| Holder | Card Magic · Cana | Explosion Cards: a curve of cards launches a flame burst at one foe. | Thunderbolt’s Fate combines three enchanted cards to call a bolt down on the first foe in the lane, striking everything close to where it lands. |
| Holder | Guns Magic · Alzack and Bisca | Homing Shot locks a visible foe. | Tornado Shot sends a whirlwind down a lane. Either focus fires both, and each move has its own cooldown. |
| Holder | Celestial Spirit · Lucy | Open Gate of the Lion: Leo opens a golden zodiac gate and fires a lion light strike at one foe (keys work anywhere in your inventory). | Open Gate of the Water Bearer: Aquarius summons a wide water surge round the aimed spot (radius 4.5) that knocks back up to six foes and splashes the caster for 1 damage. |
| Holder | Seith Magic · Bickslow | Line Formation stacks Bickslow’s soul dolls in a tight beam down your lane against one foe. | X Formation deploys five dolls in a guard cross in front of you for 4 s that intercepts up to three incoming arrows or enemy casts. |
| Holder | Edolas Staves · Mystogan | Ground Shattering Wave raises a shockwave beneath the first foe in your lane (20 blocks), pinning it briefly. | Five Layered Magic Circle: Sacred Song stacks five glowing rings at the aimed spot (radius 4) and blasts up to six foes inside. |
| Holder | Gravity Sword · Kagura | Undrawn Long Sword Style: "Slice" Kata delivers a fast sheathed draw slash down a 10-block lane, slamming the first foe downward. | Gravity Change crushes a 4.5-block radius around you, hurting, slamming, and inflicting Slowness II for 2 s on up to six foes. |
| Transformation | Beast · Elfman | Beast Arm: Iron Bull powers every empty-hand punch while the form holds. | Beast Soul: Lizardman. Scales halve melee damage, cut other damage by a quarter and bite melee attackers. Cast the other Take Over to swap. |
| Transformation | Animal Soul · Lisanna | Animal Soul: Cat shifts into Cat claws & ears for 2 s and dashes to land a three-hit claw combo on one foe. | Animal Soul: Penguin shifts into Penguin form for a short airborne hop, slamming a 3-block area on landing. |
| Transformation | Demon · Mirajane | Soul Extinctor, once per Satan Soul: a beam that ends in a dome blast. | Satan Soul. Its wings fly: jump again in mid-air to glide. |

Transformations have no timer: they burn 4 Ethernano a second, pause recovery while held, and end at zero or when you press **V**. Satan Soul's wings fly: jump again in mid-air to glide lying flat, hold forward to beat the wings, hold jump to climb.

Holders receive their school’s bound equipment. With a full inventory, make space and use **/ledger claim**. An operator can replace lost gear with **/ledger recover <player>**. Replacement invalidates the old set. The HUD shows your school, level, Magic Power, Ethernano and Jewel. Guild work trains bound mages. Every eight points adds a level, up to level ten. Direct spell damage scales from 100% to 172%. Range and control duration are fixed.

## Bellwake and guild jobs

Create a guild with `/guild create <name>`, invite with `/guild invite <player>` and join with `/guild join <name>`. Use `/port` for the town and `/port home` to return. At the port lectern, one player accepts a job and up to three others join before fieldwork starts.

- Escort Mira from the south wharf to the market and ring its bell for **25,000 Jewel** each.
- Read the Greywake House lectern and search the upstairs barrel for **32,000 Jewel** each.
- Defeat the Undertow Warden on Easy, Normal or Hard for **40,000 Jewel** each. Six spaced hits break its ward solo. A different crewmate can finish an opening within three seconds. Weapon hits work for every school, including Ice-Make. The crew votes for a beacon or reading room after delivering its report.

Return to the hall to collect. Crewmates who missed the delivery collect on their next visit. Guild Request Boards also offer daily deliveries and a co-op defense.

## Repository map

This repository is the whole FairyCraft modpack. Each release in [`releases/`](releases/) ships every area together under one version (0.8.1, 0.8.2, … until the 1.0 final release); the table below shows where each part lives.


| Path | What it is |
| --- | --- |
| `common/`, `fabric/`, `neoforge/` | Shared game and rendering code, loader entrypoints and platform adapters |
| `common/src/main/java/com/arcaneguilds/magic/`, including `client/` | Schools, spells, Ledger |
| `common/src/main/java/com/arcaneguilds/guild/`, `port/` | Guilds, Bellwake port, jobs, Jewel |
| `docs/magic/` | Magic research and the [Codex implementation plan](docs/magic/codex-implementation-plan.md) |
| `docs/guilds/`, `docs/terraforming/` | Guild and terraforming plans |
| `.github/` | Issue forms, PR template, release notes config |
| `releases/` | Every downloadable build, one folder per version ([which file?](releases/README.md)) |

The mod's internal id is `arcaneguilds` (its first name); FairyCraft is the pack and repository name.

## Team

FairyCraft is built by [@EvanSanniT](https://github.com/EvanSanniT) and [@bmichel32](https://github.com/bmichel32). Nobody owns an area: each of us picks an issue by assigning ourselves on GitHub. The [project board](https://github.com/users/EvanSanniT/projects/4) shows what is to do, in progress and done.

| Area | Tracking issue |
| --- | --- |
| Magic: schools, spells, Ledger | [#3](https://github.com/EvanSanniT/FairyCraft/issues/3) |
| Guilds: guilds, Bellwake, jobs, Jewel | [#4](https://github.com/EvanSanniT/FairyCraft/issues/4) |
| Terraforming: terrain, worldgen | [#5](https://github.com/EvanSanniT/FairyCraft/issues/5) |
| Multi-loader build (NeoForge + Fabric) | [#6](https://github.com/EvanSanniT/FairyCraft/issues/6) |

Branch naming, labels and review rules are in [CONTRIBUTING.md](CONTRIBUTING.md). Area docs live in [docs/magic](docs/magic), [docs/guilds](docs/guilds) and [docs/terraforming](docs/terraforming).

## Development

Use a Java 21 JDK and the checked-in wrapper. Run `./gradlew build` (Windows: `gradlew.bat build`). The build runs the common JUnit tests and checks that the shared module has no loader imports. The two installable artifacts are:

- `fabric/build/libs/arcaneguilds-fabric-0.8.2.jar`
- `neoforge/build/libs/arcaneguilds-neoforge-0.8.2.jar`

Use the JAR matching your loader with Architectury API 13.0.11 for that loader. Fabric also requires Fabric API 0.116.19+1.21.1. Each player and server should use matching builds. Registry IDs, the schema-1 attachment, Ledger controls and the existing guild jobs carry forward from 0.8.0.

Run `./gradlew :neoforge:runGameTestServer` for the in-world suite. It prepares a disposable flat world containing Bellwake under `neoforge/build/gametest` on every run. Use `:fabric:runServer` or `:neoforge:runServer` for a persistent development world, and the corresponding `runClient` task for the client. Launch directories are `run-server/` and `run-client/` inside each loader module. Keep a backup before opening a previous release's world.

Original art sources live in `tools/art/`. [0.8.0 save and content reference](docs/magic/magnolia-phase-one.md)
