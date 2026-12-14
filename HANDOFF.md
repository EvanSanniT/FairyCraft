# HANDOFF: Edolas sky, anime-film look (branch `terra/edolas-e4.6-sky`, on top of `terra/edolas-e4.5-detail`)

- **Asked for by the server owner:** make the sky look like the painted skies in recent anime films. Keep the green and the moons and planets.
- **Local only:** not pushed yet.
- **Done (original art made by code in `tools/art/edolas/make_sky.py`; drawn by `world/edolas/client/EdolasSky`):**
  - **Gradient dome:** a painted sky with colours keyed to the sun's height:
    - Noon: jade overhead and a pale lime band at the horizon.
    - Golden hour: teal, with gold at the horizon.
    - Sunset: a teal sky over an orange horizon.
    - Blue hour: indigo, pink and violet.
    - Night: dark, with a green afterglow on the horizon.

    A warm glow gathers round the sun, and rain greys it all.
  - **Sun glare:** a soft halo, slowly turning rays, a bright disc and a long lens streak, stronger near the horizon.
  - **Clouds:** eight towering cumulus banks round the horizon, with crisp sunlit caps over soft shadowed bodies and bright rims on the sun side. Cirrus streaks overhead. All of it drifts slowly and is tinted by time of day: white and mint at noon, orange caps on violet at sunset, dark silhouettes at night. Vanilla's block clouds are hidden in Edolas (both loaders' `EdolasSkyMixin`).
  - **Night:** a star cube with a green and violet galactic band, dust lanes and sparkling bright stars, turning with the sky. Shooting stars are drawn too, unless the player has reduced motion on.
  - **Moons:** redrawn at 128 px with soft shading, maria, craters and an atmosphere rim, each with its own glow. Same orbits as before. The ringed planet has a striped body and rings that pass behind it.
  - **Fog:** terrain fog takes the horizon colour where the camera looks (`EdolasSky.fogColour`, set from `EdolasFog`), so distant land fades into the sky.
  - **A rendering note:** vanilla's textured shader drops pixels under 10% alpha. So additive layers (glows, stars, rims, cirrus) are stored premultiplied with full alpha and blended ONE, ONE.
- **Tests:**
  - JUnit `EdolasSkyTest` (11, now with the flare's line and falloff): green day, dark night with a green afterglow, a warm sunset toward the sun, grey in rain, the sun's path, and texture layouts. All 341 JUnit tests pass.
  - All 285 GameTests pass.
  - The bench sky shots are now day, golden, sunset, dusk and night (`-Dfairycraft.benchSkyOnly=true` stops after them). Sky cost: 0.33 ms a frame on NeoForge and 0.35 ms on Fabric (budget 0.5).
  - All 31 journey shots pass on both loaders.
  - **Lens flare** (`LensFlare`): when looking toward the sun, aperture ghosts, a rainbow ring, a soft veil and a level streak run along the line from the sun through the screen centre.
    - It warms toward orange at sunset and fades as the sun leaves the middle of the view.
    - It is hidden while terrain or leaves block the sun (a block raycast each frame, eased over about 0.1 s), and under water.
    - It is drawn first in the HUD pass, under the HUD, and still shows with F1. It runs at half strength with reduced effects.
    - New bench shots: `afternoon-*`.
- **Command list:** `docs/edolas/COMMANDS.md` lists every Edolas command, for players and staff. GameTest `CommandListTests` fails if a registered command path is missing from it (all 286 GameTests pass).
- **Not done / next:** a staff or client toggle back to vanilla clouds, if players miss them.

---

# Earlier: Edolas detail pass: buildings and a longer parkour (branch `terra/edolas-e4.5-detail`, on top of E4.4)

- **Asked for by the server owner:** redo all the buildings in much more detail; make the parkour longer and harder, but still doable.
- **Local only:** not pushed yet.
- **Done (all original builds, made by code in `tools/art/edolas/`):**
  - **Capital Parkour** (`make_parkour.py`): 8 stages and 71 jumps (was 5 stages). The new stages:
    - Stage 6, sky lanterns: single-block glass posts with diagonal and step-up jumps, then a three-block leap off a beam.
    - Stage 7, the broken aqueduct: a drop, then two-by-two diagonals onto single blocks, then a climb.
    - Stage 8, Royal banners: single blocks up and across to a last isle with the finish pad.

    Every jump still passes the script's vanilla-movement check (widest gap 3 with a run-up). `ParkourRules.DEFAULT_STAGES` is now 8.
  - **Extalia palace** (`make_extalia.py`):
    - Radial paving; an outer wall with eight turrets; a gatehouse with two towers and a portcullis.
    - The avenue has lamp posts, hedges and two fountains.
    - The keep has pilasters, arched windows, a balcony, a window drum, a gold-ribbed dome with a cupola, and the ears.
    - Inside the keep: a column ring, a chandelier, a gallery with a spiral stair, banners, a canopied throne dais, and the archive with chiseled bookshelves.
    - Four towers with corbelled walks.
    - Blossom-tree gardens.

    Templates are recentred (`Build.recentre`) so the game's place-by-middle still lines up, and the spots in `sky.json` are shifted to match.
  - **Exceed houses:** two storeys (15×19×15). They have timber posts, shutters and window boxes, a jettied upper floor, a dormer, a smoking chimney and a porch with lanterns. Inside: beds, a table, a stove, shelves, and a ladder to the upper room.
  - **Lacrima crystal:** more shards, lacrima veins in the rock, and a Royal Army mining rig with chains, lanterns, a winch and a cart.
  - **Exile farm:** a smoking chimney, shutters, a porch bench, a windmill, a chicken coop, a beehive, two apple trees and lamp posts.
  - **Guild hall** (`make_guild_hall.py`, now 33×32×33):
    - Outside: a timber frame with braces and plaster, window boxes and shutters, buttresses, a porch on posts with banners, dormers, barge boards, a bell cupola with a vane, and a smoking chimney.
    - Inside: chandeliers, a west gallery with a stair, a stone fireplace round the hearth, a bar with stools and kegs, and tables with candles.

    The hearth, spawn and return ring are where they were.
  - **Exceed Village (finale):** built from the Extalia house templates (`Finale.house`), turned to face the plaza, on a ring of 20 (about 56×56 blocks now).
  - **`/warp edolas`** (asked for by the owner; `EdolasSpawn`, rules in `warp/WarpRules`):
    - A shortcut for the Anima Gate with the same unlock (gate level and questline; staff skip it).
    - A 5-second "don't move" warm-up; moving or being hurt cancels it. It is blocked for 15 s after a fight and shares the 60-second cooldown with `/spawn`.
    - It then goes through `AnimaGate.enter`, so the EDOLAS title and the remembered way back work as usual.
    - `/warp` lists the warps and whether each is ready; `/warp earthland` is `/spawn`.
    - Staff can switch it with `/edolas warp open|close` (saved in `EdolasData`, open by default; the gate itself still works). Turn it off during the Anima Rift event if the guild-hall arrival should feel special.
  - `tools/art/edolas/build_preview.py`: an isometric preview of any structure template, using the textures from the Gradle client jar, so builds can be checked without starting the game.
- **Every building has a purpose:** a service station (`world/edolas/station/`, block `arcaneguilds:edolas_station`). Its `kind` property draws it as the furniture it stands in for, with a faint golden glint and a glowing sign beside it. Each player claims each kind on its own clock, counted in real UTC days (`Stations.today`), so sleeping doesn't refill anything:

  | Station | Where | How often | Gives |
  |---|---|---|---|
  | Guild Tap | guild hall bar | daily | Regeneration II for 30 s, a full belly, a honey bottle |
  | Wishing Fountain | palace avenue (both fountains) | daily | costs 1 Lacrima Shard: 5% X-Ball, 20% Refined Core, 35% 3 shards, 40% Luck for 20 min plus the shard back |
  | Queen's Audience | the throne seat | weekly (Monday) | 8 shards, 2 gold, Luck |
  | Sealed Shelf | palace archive | once | a written book, *A Chronicle of Edolas* (original text) |
  | Lookout's Table | north-west palace tower | once | a spyglass |
  | Exceed Oven | every Exceed house (and the finale village) | daily | 3 cooked cod and a pumpkin pie |
  | Mining Winch | Lacrima crystal rig | daily | 3 Lacrima Shards |
  | Farm Stall | exiles' farm | daily | bread, carrots, baked potatoes, sometimes a golden carrot |

  After the finale, the winch gives dead crystal, the fountain gives gold nuggets, and the throne gives gold only. `/edolas stations` lists them for staff.
- **Parkour template** is sparse now (air only near the route), 386 KB instead of 1.6 MB, so building it no longer stalls the server.
- **Bench:** clears real Wanted patrols after the patrol shot (a leftover soldier knocked the player off a ledge), and waits for the course to finish placing.
- **Tests:** JUnit all pass (328, with `StationRulesTest`). GameTests all pass (281). `FinaleTests` also places a real Extalia house; `StationTests` checks each station's schedule and gifts.

---

# Earlier: Edolas E4.4 Finale: Reverse Anima (branch `server/edolas-e4.4-finale`, on top of E4.3)

- **Step:** E4.4 in `docs/terraforming/edolas/PLAN.md`. This branch starts from `server/edolas-e4.3-anima-rift`. Merge order: … → E4.2 → E4.3 → this.
- **Local only:** not pushed yet.
- **Done (code in `common/.../world/edolas/finale/`, numbers in `FinaleRules`):**
  - **Trigger:** the Magic Reserves at 5% tell everyone it's about a day away; at 0% staff are told it's ready. Or staff pick a date with `/edolas finale schedule <hours>` (everyone is told a day before; `unschedule` hands it back to the reserves). It never runs by itself.
  - **Staff commands:**
    - `/edolas finale status`.
    - `village [clear]`: stand in the Overworld spot where the Exceed should settle.
    - `dryrun`: lists what will change; changes nothing.
    - `run`, then `run confirm` within 60 s from the same person, with a backup reminder.
    - `settle`: build the village afterwards if no spot was set in time.
  - **The world script** (staff-run, so it's allowed to change terrain; worked a few columns a tick: 24 while isles fall, 64 for the ruin; about two minutes in all):
    - The Lacrima Isle and the farm isle are cleared from the sky. They leave craters on the land below, with rubble, and dark dead-crystal (tinted glass) under the Lacrima Isle.
    - Extalia is ruined where it floats: all glass goes; bricks crack, moss over or fall out; timber, cloth and leaves are partly lost; grass turns coarse; some scorch. Anything with a block entity (chests, signs and so on) is never touched. The rolls are seeded by position, so a rerun from a backup gives the same ruin.
    - The Exceed leave Edolas (loaded ones at once, the rest as they load). An Exceed Village of 6 round huts around a plaza and well is built at the staff spot in the Overworld, and 8–16 Exceed settle there (persistent, tagged `arcaneguilds_exceed_settler`).
    - The running raid is stopped and the Royal airship is grounded.
  - **Drained relics:** every charged item, X-Ball and lacrima engine keeps its name and gains a "Drained relic" line under it. Charges won't spend, Charging Stations refuse it, X-Balls can't be swallowed, vehicles lose their fuel and can't refuel. Online players' inventories and ender chests are drained every 5 s; anything else drains when it's used (`Charges.over()`, loaded from `FinaleData` on the first tick).
  - **Undo / next season:** written up in `server/README.md` ("The Edolas finale"). The only full undo is the backup taken before the run.
- **Tests:**
  - JUnit `FinaleRulesTest` (6), `StationRulesTest`, `WarpRulesTest` (7). All 335 pass.
  - GameTest `WarpTests` (4): warp there and back, locked until the gate is unlocked, staff can close it, moving cancels it.
  - GameTest `FinaleTests` (4): a drained relic won't spend, charge or be swallowed; ruin cracks bricks, takes glass and keeps chests; a hut builds and Exceed settle and stay; a dry run changes nothing. The full run is never started in GameTests, because it would drain every other test's items. All 280 pass.
  - Bench shots 26-extalia-ruins and 27-exceed-village run the real finale at the end of the bench.
  - All 285 GameTests pass.
  - **Both loaders' bench runs:** all 31 Edolas journey shots pass on NeoForge and on Fabric (Fabric re-run after `/warp`, the first in this branch), including the finale shots 26 and 27.
  - **TPS re-check** (E1 exit gate, with every E2–E4 build, mob and station in place): `EdolasLoadTests` with `-Dfairycraft.edolasTps=true` gave 10 players 640 blocks apart: 20.00 TPS while terrain generated (3.0 ms a tick at the end of the warm-up), and 20.00 TPS steady at 1.9 ms a tick, with 9,274 chunks loaded, on a 4-CPU container. A real server with view distance on will load more chunks, so check `/neoforge tps` (or spark, if installed) on staging too.
- **Not done / next:**
  - Weapon names (see E4.3 below).

---

# Earlier: Edolas E4.3 Launch event: the Anima Rift (branch `server/edolas-e4.3-anima-rift`, on top of E4.2)

- **Step:** E4.3 in `docs/terraforming/edolas/PLAN.md`. This branch starts from `terra/edolas-e4.2-dorma-anim`. Merge order: … → E4.1 → E4.2 → this.
- **Local only:** not pushed yet.
- **What the server owner asked for:** this is an addition to the existing modpack. The event should take everyone inside the **Fairy Tail guild building** on the server to Edolas. `/warp edolas` was added later, on the E4.5 branch.
- **Done (code in `common/.../world/edolas/rift/`, timings in `RiftRules`):**
  - **Region:** staff mark the guild building with `/edolas rift region <from> <to>`, in whichever dimension they run it from. The box includes both corner blocks.
  - **Schedule:**
    - `/edolas rift schedule [minutes]` (default 10); the time survives a restart.
    - `/edolas rift rehearse [minutes]` runs everything but gives no rewards.
    - `/edolas rift now` opens it at once; `/edolas rift cancel` calls it off.
    - `/edolas rift status` shows the region, time left, players inside now, and anyone still waiting to go through.
  - **T-10 min:** everyone is told the sky over the guild is turning green. Players within 160 blocks get a green fog tint that deepens toward T-0 (`client/RiftSky`, applied from the existing fog mixin hook outside Edolas). More broadcasts at 5 min, 1 min and 30 s, then a 10-second countdown above the hotbar.
  - **Last minute:** a green swirl and portal particles widen above the roof, with portal sounds.
  - **T-0:** everyone inside the box is lifted (3 s of Levitation, then Slow Falling). They then go through `AnimaGate.enter` to the Edolas arrival point (Hollow Woods), with the usual EDOLAS title.
  - **TPS fallback:** 4 players a tick on a healthy server, 1 a tick over 35 ms a tick, and 1 every 10 ticks over 50 ms (`RiftRules.perTick`). Players who leave the box during the lift still go.
  - **Rewards:** once per player (`arcaneguilds.anima_rift_passed`), the Gate questline is completed (`AnimaGate.UNLOCKED`) and they get one X-Ball.
- **Also on this branch (look fixes asked for after E4.2):**
  - The Dorma Anim now stands upright on two legs, with a glowing cockpit canopy in its chest (the pilot rides inside), a cannon arm, a dragon head, wings and a tail.
  - The Panther Captain is drawn as an Exceed in battle form on his own `PantherModel`: cat head, ears, muzzle, tail and a scar, in Royal plate (`tools/art/edolas/make_panther.py`).
  - Pronouns: the Rose Captain is "him" and the Fairy Hunter "her".
  - The bench holds every boss back while it runs, so none wakes near the camera.
- **Tests:**
  - JUnit `RiftRulesTest` (4).
  - GameTest `RiftTests`: only the player inside is lifted and moved to Edolas, gets the Gate unlocked and one X-Ball, only once; a rehearsal moves players but gives nothing. All 276 pass.
- **Not done / next:**
  - The plan's "rehearse twice on staging with 20+ test clients" is a server task. Use `/edolas rift rehearse 1` and watch `[Rift]` lines in the log; the close line reports the last tick time.
  - No bench shot of the green sky (the bench runs in Edolas).
  - `/warp edolas` was added on the E4.5 branch.
- **Weapon names:** they still use descriptive names (Ten-Form Spear, Rose Sword, Shifting Greatsword, Conductor's Baton). The show's names (Ten Commandments, Rose Espada, Bustermarm, Command Tact) wait on Evan, because of the canon-names rule.

---

# Earlier: Edolas E4.2 Dorma Anim raid (branch `terra/edolas-e4.2-dorma-anim`, on top of E4.1)

- **Step:** E4.2 in `docs/terraforming/edolas/PLAN.md`. This branch starts from `terra/edolas-e4.1-fairy-hunter`. Merge order: … → E3.8 → E4.1 → this.
- **Local only:** not pushed yet.
- **Done (code in `common/.../world/edolas/raid/`, numbers in `RaidRules`):**
  - **Starting:** staff stand in the palace hangar and run `/edolas raid anchor`. By default the hangar is 24 blocks south of the Chief of Staff's palace spot. Then:
    - `/edolas raid start` needs 10 raiders within 72 blocks;
    - `/edolas raid start force` skips that;
    - `/edolas raid stop` ends it with no rewards;
    - `/edolas raid status` reports on it.
    The raid sets out the boss, 4 hangar turrets and 4 Sky Skiffs with Tier III engines and 8 fuel. The skiffs are raid property (`EVENT_TAG`): break one and its engine is lost.
  - **The Dorma Anim** (`DormaAnim`): an original lacrima war-machine on four legs, 5x6 blocks. Health is 1500 for 10 raiders, +8% per raider up to 20. Only slayer damage hurts it (`EdolasMagic.slayerHit`); anything else glances off with a message.
  - **The other raiders' jobs:**
    - Clear the Royal adds: 3 soldiers every 4th attack in the hangar, 9 at most.
    - Man the turrets (`RaidTurret`): sit in one and it fires by itself. While the shield is up it fires at the shield, which needs 6+ hits and comes up every 25 s; otherwise it fires at the adds.
    - Refuel the skiffs with the shards the nodes drop.
  - **The hangar phase:** a stomp (jump it), a lacrima cannon beam, and the adds.
  - **Black Sky** (below half health):
    - It climbs 30 blocks and circles. The sky darkens through the boss bar's darken and fog flags.
    - Every 8 s it drains 2 charges from every lacrima item each raider carries.
    - Six **lacrima nodes** (`LacrimaNode`, entities, never blocks) float around it. Three hits break one: it gives your held item (or your emptiest one) 8 charges and drops 2 shards. Broken nodes come back after 10 s.
  - **Rewards:** everyone who entered the arena while the raid ran gets the cosmetic **Kingslayer armour**. It's 4 pieces with 0 armour and is just for show; the art is in `tools/art/edolas/make_raid.py`. They also get the title **Kingslayer**, saved in `arcaneguilds.titles` and shown as a gold prefix through a scoreboard team (only if the player isn't already in a team).
  - **Weekly lockout:** one claim per player per week, with weeks starting Monday 00:00 UTC (`RaidData.claimed`).
  - **Restarts:** the boss, turrets and nodes are never saved, so a restart ends a raid in progress with no claim used. With nobody in the arena for 2 minutes the raid disbands.
  - **Art:** the Dorma Anim and turret are hand-built cube models on one zoned atlas, with a full-bright lacrima glow layer and a hex-lattice shield swirl. Nodes draw the Lacrima Shard item large and spinning.
- **Tests:**
  - JUnit `RaidRulesTest` (5).
  - GameTests `RaidTests` (4): slayer-only damage and the shield/turrets; the drain and nodes; start needs 10 unless forced, and stopping clears everything; the weekly claim, armour and title. All 275 pass.
  - Bench shot **25-dorma-anim**: the bench passes on NeoForge and Fabric. The bench now loads the chunk before reading the ground for the captains and the raid. A Fabric run once read the bottom of the world there, and the captains suffocated.
- **Not done / next:**
  - Unplayed with 10–20 people; the tuning (HP, shield hits, drain) needs a real run (E4 exit gate).
  - No hangar build: the arena is wherever staff anchor it.
  - Turrets fire on their own rather than being aimed.
  - Next is E4.3, the launch event.
- **Decisions for Evan:**
  - Whether players (not just staff) may start the raid.
  - Settled: the server is not using LuckPerms, so the title stays a scoreboard team.

---

# Earlier: Edolas E4.1 The Fairy Hunter (branch `terra/edolas-e4.1-fairy-hunter`, on top of E3.8)

- **Step:** E4.1 in `docs/terraforming/edolas/PLAN.md`. This branch starts from `terra/edolas-e3.8-journey` (described below). Merge order: … → E3.7 → E3.8 → this.
- **Local only:** not pushed yet.
- **Done (code in `common/.../world/edolas/boss/`):**
  - **A fifth boss, `FAIRY_HUNTER`** (entity `fairy_hunter_boss`, class `FairyHunterBoss` extends `EdolasBoss`). It reuses the boss bar, per-player damage shares, rewards, cooldown and `/edolas boss` commands. Numbers are in `HunterRules` (pure).
  - **The Legion it rides:** a real Legion, harnessed (`Legion.harness()`):
    - no goals of its own and no gravity; the hunter steers it;
    - it won't take a Refined Core, so it can't be tamed away;
    - it leaves if it ever has no rider.
  - **How it flies:** with no quarry, it patrols around Extalia + 24 (up to 160 blocks out). In a fight it circles its quarry and swoops in for spear thrusts every 7 s.
  - **Killing the Legion** drops the hunter, unhurt, and she fights on foot with the normal melee.
  - **When it comes out:**
    - It patrols once a player is in the sky band within 96 blocks of its home.
    - It flies out to the most Wanted player with **4+ stars** anywhere in Edolas, arriving 40 blocks away and 20 above.
    - It only fights the Wanted and whoever strikes it.
  - **Spear forms by health third:**
    - First third: fire and ice breath cones in turn (burning; Slowness II plus freezing).
    - Second third: anti-magic. **X-Balls stop working within 20 blocks**: `EdolasMagic.blocks` checks `FairyHunterBoss.suppresses`. Its thrust ignores the field.
    - Last third: ultimate, with 3 blade walls (`BossMark.slice`) and a 10-damage thrust.
  - **Drop:** the Ten-Form Spear through `Legendaries.grant` (shards if already owned). Health 360, scaled by challengers like the captains.
  - **Staff:** `/edolas boss summon fairy_hunter_boss`, and `/edolas boss hunt <player>` to send it after someone.
  - **Look:** the Fairy Hunter armour on the army model, 1.2x (rank `LEGION_HUNTER`), lance-couch pose while fighting. Boss types now have a riding offset so riders sit in the saddle.
- **Tests:**
  - JUnit `HunterRulesTest` (5).
  - GameTests `HunterTests` (4): rides a Legion that can't be tamed and leaves with her; fire then ice breath; the anti-magic field covers 20 blocks and goes with her; answers a 4-star bounty, not 3. All 271 pass.
  - The bench holds the hunter back while it gives the player 4 stars, and adds shot **24-fairy-hunter** (24/24 PASS on NeoForge and Fabric).
  - GameTests run side by side, so tests that need Normal difficulty now share `test/Difficulty.java` (a counted hold) instead of each setting and restoring it.
- **Not done / next:**
  - Tuning in play: three players with E2 gear vs 360 HP in the air.
  - No dedicated hunter texture (it shares the Fairy Hunter soldier's).
  - E4.2 Dorma Anim raid is next.

---

# Earlier: Edolas E3.8 First-visit journey (branch `terra/edolas-e3.8-journey`, on top of E3.7)

- **Step:** E3.8 in `docs/terraforming/edolas/PLAN.md`. This branch starts from `terra/edolas-e3.7-bosses` (described below). Merge order: … → E3.6 → E3.7 → this.
- **Local only:** not pushed yet.
- **Done (code in `common/.../world/edolas/journey/`):**
  - **Twelve steps**, as the plan orders them:
    1. Arrive.
    2. Find the guild hall.
    3. Get a starter weapon.
    4. Mine lacrima.
    5. Meet the black market.
    6. Use an X-Ball.
    7. See the lacrima plaza.
    8. Get chased.
    9. Capital Parkour (optional; `/journey skip`).
    10. Tame a Legion.
    11. Reach Extalia.
    12. Meet your counterpart.
  - **How each step counts:** most are checked every second while in Edolas: in the hall's box, the Lacrima Ore mined stat, the X-Ball effect, inside the city box, Wanted, cleared parkour, riding your own Legion, `nearExtalia`, and the counterpart story finished. The rest are reported by their own code: the barkeep and the dealer when talked to in Edolas (`Factions.interact`), and taming (`Legion.tameBy`).
  - **Order:** a step done early still counts; the marker shows the first one not done.
  - **Rewards:** 2 Lacrima Shards a step (none for a skip) and 24 more at the end.
  - **Progress** lives on the player (`PlayerStore.extra`, key `arcaneguilds.edolas_journey`), so it survives death and relogging.
  - **Starter weapon:** the first time a player talks to the Guild Barkeep, they get a Sealed Flame Blade with 8 of 24 charges, once per player. All the guild's arms are contraband, which leads into "get chased".
  - **Quest marker:** a panel at the top right shows "Journey 4/12", the step, its hint, and, when the step has a place, an arrow relative to where you face plus the distance and a compass word. A gold pillar (`Trails.layeredBeam`) stands on the target within 256 blocks. `/journey` lists the steps; `/journey hide` hides the marker.
    - Marker targets: the hall, the barkeep, the city centre (plaza), the parkour board and Extalia.
    - Louen, the black market and a Legion roost aren't built, so staff set them with `/edolas journey landmark <louen|black_market|legion|...>`. Until then those steps show only their hint.
  - **Staff:** `/edolas journey landmark <name> [clear] | set <player> <step> | reset <player>`.
- **Tests:**
  - JUnit `JourneyRulesTest` (4).
  - GameTests `JourneyTests` (3): state steps pay once, even out of order; one starter blade from the barkeep (not other traders), and the dealer step; taming counts. All 265 pass.
  - Two fixes this needed: the dealer step counts only in Edolas (it was paying shards inside the Wanted tests), and the Panther slice test now pins Normal difficulty (on Peaceful, mob damage to players is zero).
- **E3 exit-gate exploit pass (commit 76301fb):**
  - **Logging out no longer lets a Wanted trail go cold:** the time offline is added back to "last seen" when the player returns (`WantedRules.afterAbsence`, `Wanted.logout/login`).
  - **Contraband can't be hidden on death:** confiscation now also searches shulker boxes and other containers (other items keep their slots), bundles, the cursor, and items the player threw within 24 blocks.
  - **Royal airship:** the cached route resets when Extalia is (re)built. Moving Extalia above the terrain had left Fabric with a stale route and no ship.
  - **Tests:** GameTests `loggingOutDoesNotLetTheTrailGoCold` and `contrabandCantBeHiddenOrThrownAway`, plus a JUnit case. All 267 GameTests pass. Bench (Edolas only): 23/23 PASS on Fabric, including 20-royal-airship.
- **Not done / next:**
  - The 2–4 hour target is unplayed.
  - No per-step quest NPC dialogue beyond the barkeep.
  - The X-Ball and mining steps have no marker until Louen exists.
- **Decisions for Evan:** whether the guild should hand out contraband as the starter (canon-true, and it sets up the chase) or a legal item; and the shard rewards.

---

# Earlier: E3.7 Bosses

- **Step:** E3.7 in `docs/terraforming/edolas/PLAN.md`. This branch starts from `terra/edolas-e3.6-counterparts` (described below). Merge order: … → E3.5 → E3.6 → this.
- **Local only:** not pushed yet.
- **Done (code in `common/.../world/edolas/boss/`):** the four Royal Army captains. All are titles, never character names, in our own colourways on the army model, drawn 1.2× taller (`make_mobs.py` ARMY/HIDDEN, preview sheet `captains`).
  - **Rose Captain** (city streets, drops the Rose Sword): every 8 s, faster in later phases, a rose ring (`BossMark` wave) spreads 16 blocks. Anyone on the ground at its edge gets Softened, Slowness II and Weakness for 5 s. Jumping over it dodges.
  - **The Conductor** (E-Land, drops the Conductor's Baton): launches 2–4 runaway minecarts that home on the nearest player (6 damage and a knock on contact). Idle carts and boats nearby join in. The carts he makes can't be broken (no free minecarts) and vanish after 5 s or with him.
  - **Chief of Staff** (palace, drops a Tier III engine blueprint): countermands every beneficial effect, X-Ball included, within 18 blocks. Harmful effects stay. He calls in 2 Royal soldiers each time he enters a new phase; they fight whoever is near and leave when he is gone (`RoyalSoldier.escort`).
  - **Panther Captain** (Lacrima Isle, drops the Shifting Greatsword): sword reach 3 / 4.5 / 6 by phase. He cuts 1–3 blade walls (`BossMark` slices, 14 long, 35° apart): a faint brass line for 1 s, then 5 damage every half second and a sideways throw for 3 s.
  - **Fights:**
    - Health is the base × (1 + 0.6 per extra player near when it wakes), up to 8 players.
    - Phases are health thirds, and each new phase opens with its mechanic. A boss bar shows its health.
    - Leashed to its arena: it walks back past 32 blocks and is put back past 64. If nobody is within 48 blocks for 30 s, it leaves with no cooldown.
    - Mechanics hit players only, never blocks.
  - **Rewards:** every player who dealt 5% of its health. Legendaries come through `Legendaries.grant` (one per player); someone who already owns it gets 16 Lacrima Shards instead.
  - **Arenas:**
    - Defaults: Rose Captain at the city box centre, Chief of Staff at the city's north quarter, Panther Captain 14 blocks from the Lacrima crystal. The Conductor has no default until staff anchor E-Land.
    - A challenger within 32 blocks wakes the boss: one at a time, 30 minutes after a defeat, never on Peaceful.
  - **Staff:** `/edolas boss status|summon <id>|anchor <id> [clear]|ready <id>`.
  - **Looks:** waves and slices are drawn by `magic/client/BossFx.java` (`Impacts.ring`, `Trails.layeredBeam`). The countermand and Conductor launch reuse the arms' effects (`Arms.fxAt`, kind `countermand`).
- **Tests:**
  - JUnit `BossRulesTest` (5): health scaling and cap, phases and periods, wave edge and jump dodge, slice geometry and reach, drops and share.
  - GameTests `BossTests` (6): the rose wave, countermand, a slice that cuts only after its warning and only in line, unbreakable carts that go with the Conductor, rewards plus cooldown plus shards on a second win, and waking at an anchor once. All 262 pass.
- **Not done / next:**
  - E-Land, the palace interior and a city arena aren't built, so the defaults are spots in the city box. Staff should anchor them where the builds go.
  - No custom attack animations beyond the army model's.
  - Balance ("beatable by 3 players with E2 gear") is unplayed.
  - Not yet run on Fabric.
- **Decisions for Evan:** boss health and damage, the 30-minute respawn, the 5% share, and shards versus nothing for a repeat win.

---

# Earlier: E3.6 Counterparts

- **Step:** E3.6 in `docs/terraforming/edolas/PLAN.md`. This branch starts from `terra/edolas-e3.5-extalia` (described below) and also carries late E3.5 fixes:
  - No Royal flights on Peaceful.
  - **Extalia clears the ground:** the build raises its centre until every isle's underside (and the airship's ring around Extalia) is 16 blocks above the ground. Ground height is read from the world generator, so no chunks are generated. The centre is capped at y 280 so the tallest spire fits; where the hills are higher than that, the log warns that the island can't fully clear them. This fixed the bench's black Extalia shot (the camera was inside a hill) and the missing airship (it flew into the same hill). Merge order: … → E3.5 → this.
- **Local only:** not pushed yet.
- **Done (code in `common/.../world/edolas/counterpart/`):**
  - **Waking:** time in Edolas is counted per player (`CounterpartData`). After 1 hour the player's counterpart wakes and chat says so.
    - **Trait:** the opposite of the player's most-used style, read from vanilla stats. The styles are duellist (player kills), hunter (mob kills), wanderer (distance), miner (blocks mined) and merchant (trades).
    - Traits live in `data/arcaneguilds/edolas/counterpart_traits.json`: pacifist, beast-friend, homebody, gardener, giver. Lines are original.
  - **Where:** one of 40 spots on a jittered spiral 250–1400 blocks from the Edolas arrival point. The spot is fixed per player (from the world seed and their UUID).
  - **Presence:** a counterpart entity exists only while a player is within 64 blocks of its spot. It is never saved with the world, and it removes itself when nobody is near.
  - **Look:** the player model in the owner's own skin with the hues turned half way round (each colour channel becomes max + min − c).
    - Made on each client from the skin texture it already has (`MirrorSkins`, read back from the GPU into a `DynamicTexture`).
    - Nothing is stored or uploaded. Offline owners get their default skin, mirrored.
  - **Rumours:** Exceed citizens (half the time) and faction NPCs (half the time) mention your double. Each one heard is sharper:
    1. Direction.
    2. Plus distance.
    3. Plus biome.
    4. Rough coordinates.
  - **Meeting:** only the owner can talk to it or hurt it. Talking shows its greeting and its wish, with clickable `[Help]` and `[Fight]` choices (`/counterpart help|fight`).
    - **Help:** hand over the wish (for example 6 poppies for the Pacifist). The double thanks you and fades.
    - **Fight:** use the command or just hit it. It has 40 health and hits for 5.
    - Either way the owner gets **"<Name>'s Mirror Charm"**, with lore saying how it ended. In the offhand it turns 20% of melee hits back on the attacker as thorns.
  - **Staff:** `/edolas counterpart wake|where|reset`.
- **Tests:**
  - NeoForge bench (Edolas only): shots 19–21 (Extalia, the airship with 3/3 crew, the exile farm) pass and are lit. GameTests 256/256.
  - JUnit `CounterpartRulesTest` (5): the data file matches the defaults, opposite traits, 40 spread spots, rumour precision, hue inversion.
  - GameTests `CounterpartTests` (4): the help ending, the fight ending, the charm's reflection, and rumours sharpening then stopping.
- **Not done / next:**
  - No bench shot of a counterpart yet: the bench player's skin is the default one.
  - Spots aren't checked for being "hidden" (in a cave or under trees). They sit on the surface at their x, z.
  - Not yet run on Fabric, and the bench has no counterpart shot.

# Earlier: Edolas E3.5 Extalia and the sky (branch `terra/edolas-e3.5-extalia`, on top of E3.4)

- **Step:** E3.5 in `docs/terraforming/edolas/PLAN.md`. This branch starts from `terra/edolas-e3.4-mobs` (described below). Merge order: … → E3.4 → this.
- **Local only:** not pushed yet.
- **Done (code in `common/.../world/edolas/sky/`):**
  - **Extalia** (`SkyIslands`, `SkyShape`): staff run `/edolas sky build` (over the Royal City box if one is set, else over them; `build here` forces their spot). The build is spread over ticks (400 columns a tick) and reports when done. It raises:
    - Extalia: a floating island about 236 blocks across at y 200, flat on top with a soft rim and a rocky underside that hangs about 70 blocks down. Grass, roads (four spokes and a ring), flowers, pale puff trees and a little Lacrima Ore in the rock.
    - The palace on the peak (round keep with a sky-blue dome and two ear-like peaks, four towers, courtyard, throne, and a sealed archive room behind the throne).
    - About 28 round cat-kingdom houses in two rings, doors turned toward the centre (two colourways).
    - The **Lacrima Isle** east of it, with a giant glowing crystal and amethyst.
    - The **exiles' farm isle** south of it: a cottage, fields and a scarecrow, with two NPCs: the Exiled Farmer and the Exiled Herbalist.
    - Building sets the Extalia territory (centre, radius and a new **floor**, so the Royal City below doesn't count as Extalia for ore mining or Exceed spawns).
  - **Look:** original builds by code (`tools/art/edolas/make_extalia.py`, templates in `data/arcaneguilds/structure/edolas/`, layout in `data/arcaneguilds/edolas/sky.json`). Pale stone, rose and butter terracotta, sky-blue domes, roofs ending in two little peaks. No canon emblems. Replace any template with a hand build of the same name and update `sky.json`'s spots.
  - **The exiles' questline** (`ExileRules`, saved per player in `SkyData`):
    1. Talk to either exile: they send you to the Lacrima Isle's crystal.
    2. Reach the crystal (within 22 blocks).
    3. Report back: they send you to the ledger behind the palace throne.
    4. Stand at the archive's lectern.
    5. Report back: they tell you the Queen's secret (her "prophecies" are written in advance and carried out by Exceeds sent below).
    - Reward: +150 Exceeds standing and 6 Lacrima Shards, once. Lines are original, and the NPCs use titles only.
    - Staff: `/edolas sky quest [stage]` shows or sets your stage. `/edolas sky status` lists where everything stands.
  - **Royal transport airship** (`RoyalAirship`, `AirshipRules`, frame `ROYAL_AIRSHIP`):
    - A Tier III vehicle with six seats (helm first) and an original model: royal-blue hull, cream banded gasbag, cabin aft, four outrigger propellers and a stern screw. Never crafted.
    - **Hijack event:** 5 minutes after Extalia stands, then every 30 minutes, a crewed ship (soldier at the helm, lancer, rifleman) lifts off and circles Extalia three times on autopilot at a catchable cruise (0.3 blocks a tick), then sinks toward the city and is gone. Chat announces it with coordinates.
    - Board it from a Legion or Sky Skiff. Players sit behind the crew, who keep the helm while any of them is aboard. Clear them all off and the first player aboard holds the helm. Then:
      - The autopilot lets go and the ship is theirs to fly. It needs Shards like any vehicle.
      - The hold gives 12 Lacrima Shards and 2 Refined Cores.
      - Royal Army standing drops by 200.
    - A seized ship can't be packed into a frame item: breaking it leaves nothing.
    - Staff: `/edolas sky airship launch|land|status`.
    - `LacrimaVehicle` gained an `Autopilot` hook (server only, used when no player holds the helm) and `EVENT_TAG`.
- **Tests:**
  - JUnit `SkyRulesTest` (8): island shape, quest order, airship route and steering.
  - GameTests `SkyTests` (4): templates load, the questline through a real exile NPC, the autopilot flies toward a waypoint, and clearing the crew hands a player the helm (cargo, standing, no frame drop).
  - Bench shots 19-extalia, 20-royal-airship and 21-exile-farm.
- **Not done / next:**
  - The Exceeds' PLAN rewards were already in from E3.1: the Wing buff (sneak to glide in Edolas at Honoured) and the Sky Skiff from their trader at Honoured. The questline adds standing toward them.
  - The ruined Extalia variant is for E4.
  - The palace is a placeholder build; there are no guards in it yet.
  - Placement is a staff command, not automatic at world creation, because the Royal City's spot is staff-set too.

# Earlier: Edolas E3.4 Mobs (branch `terra/edolas-e3.4-mobs`, on top of E3.3)

- **Step:** E3.4 in `docs/terraforming/edolas/PLAN.md`. This branch starts from `terra/edolas-e3.3-items` (described below). Merge order: E1 → E2.3 → E2.4 → E2.2 → E2.5 → E3.1 → E3.2 → E3.3 → this.
- **Local only:** not pushed yet.
- **Done (code in `common/.../world/edolas/mobs/`, army in `.../wanted/`):**
  - **Legion** (tameable flying mount, Sky Isles):
    - Feed it Refined Lacrima Cores: each has a 1 in 3 chance to tame it; once tamed, a core heals it.
    - Only its owner can ride it (right-click with an empty hand). It needs no fuel.
    - Ridden, it flies where the rider looks while they hold forward, slows on back, and glides down gently with no input.
    - It never takes fall damage, and glides rather than drops when unridden.
    - Tamed ones get a harness and saddle pad, and don't despawn. Owner and taming survive a save.
  - **Royal Lancer and Royal Rifleman** (join the Soldier and Fairy Hunter):
    - Lancer: 28 health, hits for 6 with extra knockback and reach, and couches its lance while fighting.
    - Rifleman: keeps its distance and fires shots (arrows, so armour and shields work) from up to 18 blocks, rifle at the shoulder.
    - Both are Wanted-aware like the rest. A rifleman's kill arrests too (the shooter is the soldier).
    - Pursuit patrols now mix the ranks: soldier, lancer, rifleman, and round again.
    - **Garrison patrols:** on Royal land (the city box and the Royal Plains), a group of three (soldier, lancer, rifleman) walks the area near players, up to 3 soldiers near you. They ignore the innocent and leave 30 s after no player is within 96 blocks.
  - **Exceed Citizen** (neutral, Extalia): a small winged cat in three coats. It runs if hurt. Click it and it says a line that depends on your Exceeds standing (wary, neutral, or friendly with hints about Legions and the Queen). Lines are original.
  - **Lacrima Mite** (hostile pest, caves and mines): each bite drains 1 charge from a charged item, the one in hand first. The charge just leaks away, so the reserves don't move.
  - **Skyfin Ray** (passive, under the islands): circles slowly under an island. Players in the column above it (3 blocks across, 10 up) get lifted (Levitation), then a soft fall (Slow Falling).
  - **Drained Husk** (hostile, mined-out land): slow and tough, doesn't burn in daylight. Every Lacrima Ore mined in Edolas is counted per chunk (`MinedLand`). Where 12 or more have come out of the 3×3 chunks around you, husks rise: up to 1 at full reserves and up to 5 when they're empty, more often as they fall.
  - **Spawner** (`EdolasMobs`, every 10 s around each player in Edolas):
    - mites underground in the dark (up to 3)
    - husks on mined-out land
    - rays under islands in the Sky and Fallen Isles (up to 2)
    - Legions on the Sky Isles (up to 2)
    - Exceeds within the staff-set Extalia radius (up to 6)
    - garrison patrols on Royal land
    - Hostile ones stay away on Peaceful. Real roosts, mines and Extalia are later builds; this places the creatures where those will be.
  - **Own models and textures for all of them, detailed** (detail pass after Evan asked for "much much more detail"):
    - `tools/art/edolas/make_mobs.py` holds each model as a table of parts and boxes and writes both `mobs/client/EdolasMobMeshes.java` (generated, don't hand-edit) and the textures, so they can't drift. The hand-written models (`ArmyModel`, `LegionModel`, `ExceedModel`, `MiteModel`, `RayModel`, `HuskModel`) only animate and toggle parts.
    - Textures are painted at 4× the UV size (8× for Exceeds and mites): faces have eyes, brows and highlights, and armour has rivets, trim, chain mail and an original kingdom crest. Cel shading and ink edges, as the style guide asks.
    - Army: crested helm with cheek and nose guards, gorget, breast and back plates, belt and pouch, fringed tabard, a cape that swings when walking, two-tier pauldrons, vambraces and greaves. Per rank (`ArmyModel.HIDDEN`, which matches `HIDDEN` in the script): soldier blue crest; lancer white plume; rifleman field cap, goggles and bandolier; Fairy Hunter closed visor with a red slit, horns and a tattered cape with an original broken-wing mark.
    - Legion: the canon look (smooth dark coat, flat angular head, round beady eyes, two big black horns, whip tail) in our own design. Jointed wings now fold back along the flanks on the ground (the old V pose is fixed). Tamed: army saddle, saddle cloth with the crest, and bridle.
    - Exceeds: big round eyes, muzzle and whiskers, a spiky fur tuft and a fur crown on the back of the head, shaped feathered wings, three outfits by coat (tunic and satchel / guard uniform with cap and apron / dress and scarf).
    - **White Legion** (canon: a smaller white kind): one Legion in 10 is drawn pale with grey horns and rose wings, at 80% size. The client picks it from the entity's UUID (`EdolasMobRenderers.white`), so every player sees the same and nothing new is saved. Gameplay is identical.
    - **3D weapons:** the Royal Lance and Royal Rifle item models are real geometry now (shaft, grip, hand guard, blade and pennant; stock, receiver, lacrima chambers, barrel bands). They're built upright and turned 45° about the grip so the vanilla handheld poses fit; the GUI shows the same model. Texture `item/edolas_weapon_parts.png` (colour swatches).
    - `tools/art/edolas/meshkit.py` is the shared kit (packing, Java writer, painter). `tools/art/edolas/preview.py` renders preview sheets to `build/edolas-preview/` in a second, with no game needed (mobs and vehicles).
    - It replaces `make_soldiers.py`. The old `RoyalSoldierRenderer` is gone; `EdolasMobRenderers` draws everyone.
  - **Vehicle detail pass** (`make_vehicles.py`, see VEHICLES.md "Detail pass"): textures are painted at 4×. Flames are drawn on the hood too, with a bigger crest, spoked hubcaps that spin with the wheels, round tyre walls, glass glints and lamp lenses. The Magic Four-Wheel's flanks now rise in steps from hood to tail, so it reads as one long wedge (canon: triangular), and the airship's gasbag has rounded flanks and a longer nose. New parts include dashboards with gauges, a hood scoop with a glowing lacrima, side pipes, a splitter, mirrors and a roll hoop; the cart's bumper, headlamp, lanterns and rack; the skiff's keel, rub rails, cushions, cleats, life ring, rudder and nav lights; and the airship's windows, cross-bracing, ballast, helm, nameplate, anchor and searchlight. Part roles (wheel_, prop_, engine_, glow) are unchanged.
  - **Staff:** `/edolas mobs spawn` (one spawner pass now), `mined` (mined-out count here and the husk cap), `clearmined`.
- **Not done / later steps:**
  - Legion riders in the Fairy Hunter squad and the Royal "Legion licence" (design call, E3.1 note).
  - Legion flight has only been tested in code. Riding, ownership and fall damage are covered by GameTests, but it hasn't been flown by a person yet.
  - Hand-built roosts, mines and Extalia (E2.1, E3.5).
- **Decisions for Evan:** taming odds; flight speed; spawn caps; husk threshold (12 ores per 3×3 chunks); whether garrison patrols should also appear when no one is near the city.
- **Tests (2026-12-13, all run in this container):**
  - `./gradlew build`: passed. JUnit `MobRulesTest` 2/2 (husk cap and chance against the reserves, the mined-out threshold).
  - `./gradlew :neoforge:runGameTestServer`: **248/248**. 6 new `EdolasMobTests`:
    - taming with cores, owner-only riding, no fall damage, and saving
    - the mite draining the held item first, then the pack
    - the ray lifting only players above it
    - Exceed lines by standing and coats
    - mined-land counting
    - lancer and rifleman gear, the rank mix, garrison duty surviving a save, and a rifleman shooting a Wanted player
  - Bench client, NeoForge and Fabric: **22/22** each. The new `18-edolas-mobs` shot draws all nine kinds on their own models (9/9). Picture: `docs/terraforming/edolas/media/e3.4-mobs-neoforge.jpg`.

# HANDOFF: Edolas E3.3 Legendary and illegal items (branch `terra/edolas-e3.3-items`, on top of E3.2)

- **Step:** E3.3 in `docs/terraforming/edolas/PLAN.md`. This branch starts from `terra/edolas-e3.2-wanted` (described below). Merge order: E1 → E2.3 → E2.4 → E2.2 → E2.5 → E3.1 → E3.2 → this.
- **Local only:** not pushed yet.
- **Done (code in `common/.../world/edolas/arms/`):**
  - **Six arms, one item class** (`EdolasArmItem`). Each runs on lacrima charges (the E2.3 `Charges`, refilled at a Charging Station, and spending them drains the Magic Reserves). Each is unbreakable and stacks to 1.
  - **Illegal arms** (black market, 32 and 36 Lacrima Shards plus a Refined Core, sold fully charged; both are in the `edolas/contraband` tag, so E3.2 already makes you Wanted when a soldier sees one and confiscates them on arrest):
    - Sealed Flame Blade: a sword. Hold use for a second and release: a sweep of real flame, 4.5 blocks and about 110°, burns mobs (7 damage, 4 s on fire). 2 charges.
    - Air Shatter Cannon: hold and release: a 9-block cone throws mobs back (3 damage, strong knockback), with a little recoil. 3 charges.
    - X-Ball and Overclocked Engine were already done (E1.3, E2.4).
  - **Legendaries** (soulbound, one of each per player; 2× or 3× charge cost):
    - Ten-Form Spear (3×): sneak-use cycles Fire → Ice → Anti-magic → Ultimate. Hold and release: a 10-block thrust that hits every mob on the line. Fire burns, Ice slows (Slowness III, 5 s), Anti-magic strips the mob's beneficial effects, Ultimate hits for 14 and costs double (12 charges).
    - Shifting Greatsword (2×): each hit within 2 s of the last grows the player's reach by 0.5 blocks, up to +3. Growing costs 2 charges a hit; when the combo runs out (or the sword leaves the hand) reach goes back to normal.
    - Conductor's Baton (2×): use pulls mobs within 10 blocks in; sneak-use pushes them away. 2 charges.
    - Rose Sword (2×): each hit adds a stack of **Softened** (a new effect: −4 armour per stack, up to 3 stacks, 8 s). 2 charges a hit. A debuff, not terrain.
  - **Rule 10:** every power hits living mobs only. Never players, the user's own pets, armour stands, invulnerable NPCs, or blocks (the flame sets mobs alight but places no fire).
  - **Soulbound** (`Legendaries`):
    - Binds to the first player who carries it, with a serial recorded on the player (`arcaneguilds.edolas_legendaries`). Only the owner can use it.
    - A second unbound copy fades when it reaches the inventory. So does a copy whose serial isn't the one on record (a dupe, or one replaced by a fresh grant). Logged under `[Legendary]`.
    - Death never drops it: it's kept aside and handed back on respawn (skipped when keepInventory is on).
    - The bosses (Fairy Hunter E4, Panther Captain, Conductor, Rose Captain in E3.7) don't exist yet, so `Legendaries.grant(player, kind)` is their hook. Staff: `/edolas legendary give <player> <item>`, `show <player>`, `reset <player>`. A grant is refused while the player still carries theirs. If they lost it, a fresh one replaces it and the old one fades if it turns up.
  - **Looks** (`magic/client/ArmsFx.java`, through the shared toolkit: budgeted particles, hit flash, ground ring, shake). Each arm has its own palette (flame orange, pale cyan air, the spear's four form colours, brass, teal, rose). A charge tick at 1 s, plus sounds.
  - **Art:** `tools/art/edolas/make_arms.py` draws the six item icons (original pixel art), the Softened effect icon, handheld models and lang.
- **Not done / later steps:**
  - The bosses that drop the legendaries (E3.7, E4). Until then they come from staff or the creative tab.
  - Own 3D held models or animations for the arms. They use flat handheld icons like vanilla swords.
  - A dropped legendary on the ground can still despawn or burn like any item (it's fire-resistant). Staff can re-grant it.
- **Decisions for Evan:** damage numbers and charge costs; whether illegal arms should also be blocked from PvP (they're mobs-only now, as with magic); whether a legendary should be droppable at all.
- **Tests (2026-12-12, all run in this container):**
  - `./gradlew build`: passed. JUnit `ArmRulesTest` 5/5 (costs and multipliers, spear forms, the 1 s charge, combo reach, Softened stacks).
  - `./gradlew :neoforge:runGameTestServer`: **242/242**. 8 new `ArmsTests`:
    - the flame sweep hurts and burns a mob but not a player standing in it, and places no fire
    - the cannon's knockback, and nothing happening when out of charge
    - spear form change and 3× cost
    - Rose Sword stacks and armour loss
    - greatsword reach growing and resetting
    - baton pull and push
    - soulbinding: binding, a second copy fading, another player unable to use it, kept through death, re-grant and stale copies
    - dealer stock and the contraband tag
  - Bench client, NeoForge and Fabric: **21/21** each, including the new `17-edolas-arms` shot: the flame sweep and the spear's ultimate thrust (60 particles live, 4/4 targets hit, spear charge 36/48 = 3× cost, doubled for the ultimate). The targets are pigs because the bench world is peaceful. Picture: `docs/terraforming/edolas/media/e3.3-arms-neoforge.jpg`.

# HANDOFF: Edolas E3.2 Wanted level (branch `terra/edolas-e3.2-wanted`, on top of E3.1)

- **Step:** E3.2 in `docs/terraforming/edolas/PLAN.md`. This branch starts from `terra/edolas-e3.1-factions` (described below). Merge order: E1 → E2.3 → E2.4 → E2.2 → E2.5 → E3.1 → this.
- **Local only:** asked to keep this work local. These commits aren't pushed yet.
- **Done (code in `common/.../world/edolas/wanted/`):**
  - **Stars, 0–5,** per player (extra player data, so they survive death and logouts).
    - +1 star for:
      - an active X-Ball in the Royal City (the staff-set city box from E3.1);
      - being seen with an illegal item in either hand (contraband tag, or an overclocked engine);
      - driving an overclocked engine on Royal land (the city or the Royal Plains);
      - hitting or killing a Royal soldier.
    - Each kind of offence counts at most once a minute.
    - "Seen" means anywhere in the city (the watch), or within 24 blocks of a soldier with line of sight.
  - **Fading:** one star fades per 10 minutes out of sight, counted on the overworld clock, so time logged out counts too.
  - **Fines:** sneak-use the black market dealer with Lacrima Shards in hand to pay off one star (8 shards at 1 star, rising by 4 per star).
  - **Shown as a red boss bar in Edolas**, not the action bar: the vehicle dashboard and the parkour clock already use the action bar every second, so the plan's action-bar line would flicker. The bar shows the stars and either "they've seen you" or the time until one fades; its fill is that timer. `/wanted` shows the same in chat.
  - **Royal Soldier and Fairy Hunter** (new entities, spawn eggs in the creative tab):
    - They ignore players who aren't Wanted and attack those who are (sword or axe).
    - Patrols top up every 10 s around Wanted players in Edolas, 20–30 blocks away on dry ground and never on the parkour course: 1/2/3/3/4 soldiers for 1–5 stars, plus 1 Fairy Hunter at 4 stars and 2 at 5.
    - Once the player is no longer Wanted, leaves, or gets more than 96 blocks away, patrol soldiers stand down after 30 s.
    - Fairy Hunters: 50 health, 10 armour, knockback resistance.
    - Placeholder look: the plain humanoid shape with our own skins, made by `tools/art/edolas/make_soldiers.py`. E3.4 gives the army its own models, plus lancers and riflemen.
  - **Arrest:** killed by a soldier while Wanted, the player loses their illegal items, and only those. They go on record per player (newest 27 lots), and every confiscation and buy-back is logged to the server log under `[Wanted]`. Stars are cleared.
    - The plan says buy them back "in Louen". The black market dealer is Louen's dealer (E2.3), so it does this: sneak-use with 6 shards in hand when not Wanted buys back the newest lot.
  - **Reputation:** killing a soldier costs 50 Royal Army standing and earns 10 Fairy Tail.
  - **Staff:** `/edolas wanted set <player> <stars>`, `show <player>`, `patrol <player>` (send one now), `log` (confiscation totals).
- **Not done / later steps:**
  - Legion riders in the Fairy Hunter squad need Legions (E3.4).
  - Ambient road and city patrols (soldiers that are just there) come with E3.4 mobs. E3.2 sends pursuit patrols only.
  - "Turning in members" for Fairy Tail standing (deferred from E3.1) could now use Wanted players: a design call.
- **Decisions for Evan:** star costs and fines; whether a death by anything else should also clear stars (now only soldier kills arrest); bar vs action bar.
- **Tests (2026-12-11, all run in this container):**
  - `./gradlew build`: passed. JUnit `WantedRulesTest`: 5/5.
  - `./gradlew :neoforge:runGameTestServer`: **234/234**. New: 8 Wanted tests covering who soldiers chase and standing down, offences in the city with the once-a-minute rule, a soldier seeing an illegal item (and not through a wall), fading, patrol size and the Fairy Hunter at 4 stars, arrest confiscating only illegal items, buy-back and fines at the dealer, and a soldier kill (one star, standing changes).
  - The hall-move test now keeps both sites' chunks loaded and also checks the fallback that seats a fresh barkeep.
  - Bench client, NeoForge and Fabric: **20/20** each, including the new `16-royal-patrol` shot (two soldiers and a Fairy Hunter drawn with their skins, the Wanted bar at 4 stars). On Fabric the live patrol also arrived during the shot (7 soldiers drawn), so patrol spawning works there too. Picture: `docs/terraforming/edolas/media/e3.2-royal-patrol-neoforge.jpg`.

# HANDOFF: Edolas E3.1 Factions and reputation (branch `terra/edolas-e3.1-factions`, on top of E2.5)

- **Step:** E3.1 in `docs/terraforming/edolas/PLAN.md`. This branch starts from `terra/edolas-e2.5-parkour` (described below). Merge order: E1 → E2.3 → E2.4 → E2.2 → E2.5 → this.
- **Local only:** asked to keep this work local. These commits aren't pushed yet.
- **Done (code in `common/.../world/edolas/faction/`):**
  - **Reputation** with three factions: Royal Army, Edolas Fairy Tail, Exceeds of Extalia.
    - Tiers: Hostile (below −3000), Unfriendly (−3000), Neutral (−500), Friendly (1000), Honoured (4000), Exalted (10000). Range −6000 to 12000; everyone starts at 0 (Neutral).
    - The Royal Army and Fairy Tail are mutually exclusive above Friendly. While one is Honoured or better, gains with the other stop at 3999. Losses still apply, and an existing value is never pulled down.
    - Stored per player in the extra player data (`arcaneguilds.edolas_rep`).
    - Changes show on the action bar; a new tier is announced in chat with a sound.
    - `/rep` lists standings, the next threshold, any cap, and active requests.
  - **Three traders** (`/edolas faction npc royal_army|fairy_tail|exceeds`), all with generic titles:
    - Royal Quartermaster sells legal goods, more as standing rises: bread and the Spark engine blueprint; then a shield and the Flame blueprint at Friendly; then an iron chestplate and the Sky blueprint at Honoured. Sneak-use with contraband in hand (the `arcaneguilds:edolas/contraband` item tag, currently the X-Ball, plus overclocked engines) turns it in: Royal +40 and Fairy Tail −15 per item, 1 shard bounty each.
    - Guild Barkeep only hands out work; the guild trades through the black market. Placed while standing inside the guild hall, it becomes the hall's barkeep and moves with the hall. If its chunk isn't loaded when the hall moves, the hall seats a fresh one at the new site and the one left behind is removed when its chunk loads (load event, plus a sweep every 5 s).
    - Exceed Envoy sells cod and slow-falling potions; the River Skiff frame at Friendly; the Sky Skiff frame at Honoured. Sneak-use with Lacrima Shards in hand: Exceeds +5 per shard.
    - Prices: 10% off at Honoured and 20% off at Exalted with the trader's own faction. Hostile standing means the trader refuses. Prices are set per player each time they open trading.
  - **Requests:** each faction hands out jobs one at a time, in order (`data/arcaneguilds/edolas/faction_requests.json`, `/edolas faction reload`). Sneak-use a trader to take one or check it. A finished one is turned in on any click.
    - Goals: mine Lacrima Ore in Edolas, crush Raw Lacrima, burn shards of vehicle fuel, finish the Capital Parkour, defeat hostile mobs in Edolas (patrol bounties), or deliver items.
    - 11 to start: 5 for the guild (including smuggling X-Balls), 3 for the Army, 3 for the Exceeds.
  - **Black market:** prices drop 10, 20 or 30% at Friendly, Honoured or Exalted with Fairy Tail. A Hostile standing means the dealer refuses.
  - **Losses:**
    - Swallowing an X-Ball on Royal land: Royal −150. Royal land is the Royal Plains biome plus a staff-set city box (`/edolas faction city <from> <to>`).
    - Mining Lacrima Ore within Extalia's radius: Exceeds −20 (`/edolas faction extalia <radius>` at your feet).
  - **Wing buff:** Exceeds Honoured or better glide (Slow Falling) while sneaking in mid-air in Edolas. Not during a parkour run.
  - **Staff:** `/edolas faction set <player> <faction> <value>`, `show <player>`, `city ... | city clear`, `extalia ... | extalia clear`, `reload`.
  - **Bug fix (affects E1 and E2.2):** neither loader copied the extra player data on respawn, so dying lost the Anima Gate unlock, gate quest steps, and the hall-respawn choice. A `PLAYER_CLONE` hook now copies it. Tested.
- **Not done / later steps:**
  - Patrols, smuggling runs with Wanted (E3.2), forbidden weapons in the dealer's stock (E3.3), the Legion licence (needs Legions, E3.4/E3.6), and real hubs (Royal City E2.1, Extalia E3.5).
  - "Turning in members" (Fairy Tail loss) needs Wanted players (E3.2).
  - Two players opening the same trader at once share whichever prices were set last. Vanilla already stops a second player trading while one is.
- **Decisions for Evan:** the thresholds and amounts above; whether the X-Ball penalty should also hit casting on Royal land; Legion licence design.
- **Tests (2026-12-11, all run in this container):**
  - `./gradlew build`: passed. JUnit `ReputationTest`: 8/8 (tiers, clamping, exclusivity cap, save/load, discounts, request file = defaults, bad entries skipped).
  - `./gradlew :neoforge:runGameTestServer`: **226/226** on two runs. New: 8 faction tests covering stock by standing, refusal, contraband, black-market discount, request flow, deliveries and shard offerings, X-Ball and Extalia penalties in Edolas, the glide, the stale barkeep, and rep plus gate unlock surviving respawn. The hall-move test now also checks the barkeep.
  - Fabric server: started; `/edolas faction reload` and `city` worked from the console.
  - Bench client: **not run** for E3.1. Nothing new is drawn: the traders are vanilla wandering traders with names.

# HANDOFF: Edolas E2.5 Capital Parkour (branch `terra/edolas-e2.5-parkour`, on top of E2.2)

- **Step:** E2.5 in `docs/terraforming/edolas/PLAN.md`. This branch starts from `terra/edolas-e2.2-guild-hall` (described below). Merge order: E1 → E2.3 → E2.4 → E2.2 → this.
- **Local only:** asked to keep this work local. These commits aren't pushed yet.
- **Why a placeholder course:** the plan's course runs round and up the Royal City (E2.1), which needs builders. So, as with the hall, the systems are real and the course is a generated stand-in. A builder can rebuild it in the real city with the same three pads, with no code change.
- **Done (code in `common/.../world/edolas/parkour/`):**
  - **Pads** (thin plates you run over; creative tab):
    - Start Pad: starts the clock as you step off it, and restarts your run if you come back.
    - Checkpoint: each has a stage from 1 to 9. In creative, right-click with an empty hand to change it.
    - Finish Pad: stops the clock.
    - Checkpoints count in stage order, none skipped. The finish only counts once every stage is done.
  - **Falls:** fall more than 6 blocks, or into water or lava, and you're put back on your last checkpoint. The fall is forgotten and the run keeps going.
  - **On foot:** while a run is on, these don't work: movement forms, ender pearls, chorus fruit, wind charges. Elytra are grounded. Getting into a vehicle or flying ends the run, as do dying, leaving the dimension, logging out, and one hour without finishing. `/parkour quit` stops a run.
  - **Clock and boards:**
    - The clock counts in server ticks, shown as m:ss.cc on the action bar.
    - There are weekly (ISO week, UTC) and all-time boards, keeping each player's best.
    - The top 10 of each show on a floating text board at the start. `/parkour top` prints them for anyone.
  - **Rewards:**
    - First clear: 32 Lacrima Shards and the "Wall Runner" challenge advancement, announced in chat.
    - A new advancement tab, "Edolas", unlocks on entering Edolas.
    - Taking the weekly #1 is announced server-wide. This week's fastest leaves a faint lacrima trail as they move.
  - **Staff** (`/edolas parkour ...`):
    - `build`: places the placeholder with its start pad at your feet, plus its board.
    - `board`: moves the board to your feet.
    - `stages <n>`, `top`, `reset week`, `reset all` (first clears are kept).
  - **E3 hook:** `Parkour.onCourse` is where Royal Army patrols will ask to stay off the course. It currently knows only the pads.
- **The placeholder course:**
  - `tools/art/edolas/make_parkour.py` writes `structure/edolas/capital_parkour.nbt` (57 × 46 × 72) and `edolas/parkour.json`.
  - The five stages, in order:
    1. Outer walls: a stair climb, then a crenellated wall walk with one-block gaps.
    2. Rooftops: two-block gaps, some up one block.
    3. E-Land rides: carnival pillars and a rail beam.
    4. Tower spiral: about 25 single steps; the last loop has two-block gaps.
    5. Final leap: three blocks across and one down onto a floating isle.
  - 48 jumps in all. The script checks every jump against vanilla movement before writing: how far across, how far up, a run-up before 3-block gaps, and head room along the jump line. It refuses to write a course that fails. It was tested with planted mistakes.
- **Not done / needs people:**
  - **Playtesting.** The plan asks for 3 players of different skill, with times recorded here. That needs humans. The jump checker proves each jump is within vanilla limits, not that it's fun.
  - The real course in the Royal City (E2.1).
  - Patrols staying off the course (E3).
- **Tests (2026-12-11, all run in this container):**
  - `./gradlew build` ✓. JUnit `ParkourRulesTest` 7/7: checkpoint order, finish rule, time format, ISO weeks, the boards, and that the template matches `parkour.json`.
  - `:neoforge:runGameTestServer`: 217/217 ✓. The 4 new `ParkourTests` cover:
    - a full run through the real pad blocks: order, skipping, finish rule, boards, 32 Shards once, Wall Runner
    - a fall putting you back on the checkpoint
    - pearls, boats and flying all stopping a run
    - the board showing times, with a refresh that doesn't stack boards
  - Bench journey 19/19 ✓ on NeoForge and Fabric. New:
    - 13: the course built on a flat Hollow Woods site
    - 14: the start pad and its board
    - 15: a real run onto each pad through the client: 0 missed, time recorded, first clear rewarded
  - Fabric dedicated server: starts, `/parkour top` works from the console, stops cleanly ✓.
  - Contact sheet: `docs/terraforming/edolas/media/e2.5-parkour-neoforge.jpg`.
- **Decisions for Evan:**
  - Rewards: 32 Shards and the advancement.
  - Trail: is it only for the current weekly #1, or for last week's winner all week?
  - Should creative players' times count? They can run, but can't fly.

---

# E2.2 moving guild hall (plus ground, haze and the vehicle redesign)

- **Step:** E2.2 in `docs/terraforming/edolas/PLAN.md` (on `terra/edolas-plan`). This branch starts from `terra/edolas-e2.4-vehicles`. Merge order: E1 → E2.3 → E2.4 → this.
- **Last agent:** Claude, 2026-12-11
- **Why E2.2 before E2.1:** E2.1 (Royal City, Louen, Sycca, Extalia) is hand-built architecture. E2.2 is mostly logic, so it ships with a generated placeholder hall that a builder can replace without code changes.
- **Done (code in `common/.../world/edolas/hall/`):**
  - **The hall moves on its own:**
    - Every 180 minutes (configurable) it moves to the next of 5 sites in the Hollow Woods.
    - It's a staff-world swap, not magic. The live hall is copied, contents included, so barrels keep their items.
    - Before the hall arrives, the ground at the new site is saved (`world/generated/arcaneguilds/structures/edolas/hall_ground_<n>.nbt`). The old site gets its own saved ground back, block for block.
    - One minute before a move, players within 64 blocks get a rumble warning with smoke and sound, and the next site's chunks start loading on a self-expiring ticket.
    - The schedule uses real time, so a move that came due while the server was down happens once on startup. Moves don't chain to catch up.
  - **Players move with it:** anyone inside at the moment of the move is carried to the same spot at the new site.
  - **Respawn follows it:** right-clicking the hearth (the lodestone with the lacrima crystal) sets your Edolas respawn to the hall. A death in Edolas then wakes you at the hall, wherever it is now (hooked into E1.5's respawn). Click again to go back to the arrival point.
  - **Return ring:** the crying-obsidian ring inside. Walking through it sends you to Earth Land, the same place as `/spawn`, with no warm-up.
  - **Guild Sigil:** held in either hand in Edolas, it shows "Guild hall ↗ 412 blocks" on the action bar, and warns when a move is close. Crafted from a compass + 2 Lacrima Shards. The icon is an original rune, not the canon guild mark.
  - **Protection:** inside the standing hall, blocks can't be broken or placed except in creative, as in Bellwake.
  - **Finding sites:** `/edolas hall start` finds 5 Hollow Woods sites around the arrival point, at least 250 blocks apart. Each site is settled on mainland ground below the island band, ignoring trees.
  - **Staff commands** (`/edolas hall ...`): `start`, `stop`, `move`, `reset` (rebuild from template), `remove` (give the site its ground back and stop), `interval <minutes>`, `site <n> here`, `reload`, `sigil`. **Nothing happens until staff run `start`.**
- **The hall build (placeholder):**
  - `tools/art/edolas/make_guild_hall.py` writes `data/arcaneguilds/structure/edolas/guild_hall.nbt` (33 × 24 × 33) and `data/arcaneguilds/edolas/guild_hall.json`. The JSON says where the hearth, spawn spot and ring are, so a hand-built template can drop in.
  - Contents: dark-oak frame, spruce walls, glass, gable roof, lantern beams, red runner, hearth with campfires, a barrel bar with bookshelves, tables, request board, return ring with a sign.
  - **To replace it:** save a hall with a structure block as `arcaneguilds:edolas/guild_hall`, copy the .nbt over this one, update the JSON, then run `/edolas hall reload` and `/edolas hall reset`.
  - The plan says 60 × 60. This placeholder is 33 × 33.
- **Also on this branch (requested 2026-12-11; local commits only, not pushed yet):**
  - **Edolas ground blocks** (`world/edolas/terrain/`, art from `tools/art/edolas/make_terrain.py`):
    - Edolas Grass Block: jade green, darker and bluer than vanilla so it stands out against the lime sky. Edolas Dirt: a cooler, dusky brown.
    - The surface rule places them, and the plant tint was moved to match. Chunks generated before this change keep vanilla grass.
    - The grass spreads only onto Edolas dirt and dies back to Edolas dirt, so it never turns vanilla dirt jade. Bone meal works.
    - Both blocks are in `#minecraft:dirt`, so plants and trees grow on them, and animals spawn on the grass. Hoes till them to farmland, and shovels turn the grass into path.
    - The hall template now uses these blocks.
  - **Ground haze** (`EdolasFog`, plus `EdolasFogMixin` on each loader): in Edolas, near the ground the terrain fog ends at about 40% of the render distance. It thins as you climb and is gone 40 blocks above the ground, so island and skiff views stay clear. It eases in and out over about a second, and stays out indoors (no sky overhead).
  - **Low mist** (`EdolasMist`): client-only, faint puffs drifting a block or so above the ground around the player. At most 140 at once, and it follows the particle setting.
  - **Vehicle redesign** (research and designs in `docs/terraforming/edolas/VEHICLES.md`):
    - New models, textures and icons for all four vehicles.
    - The Magic Four-Wheel is now a red flame-painted wedge (the Edolas street racer). It shows wheel and exhaust flames at speed, and its exhaust burns hostile mobs behind it (never players, pets, animals or blocks).
    - The Sky Skiff is now a small airship.
    - Ids, items, recipes, seats, tanks and speeds are unchanged, so existing vehicles load.
- **Results:** see below.
- **Not done / next:**
  - Players need to know where to get the first Sigil. The plan's Sycca tutorial NPCs (E2.1) should hand one out; for now it's the recipe.
  - The request board in the hall is the existing block. Guild requests for Edolas come with E3.1 factions.
- **Decisions for Evan:** hall size (60 × 60 per plan, or keep 33?), move interval, whether players should be warned server-wide before a move.
- **Tests (2026-12-11, all run in this container):**
  - `./gradlew build` ✓, including JUnit (HallScheduleTest 8/8).
  - `:neoforge:runGameTestServer`: 213/213 ✓. New: `fourWheelExhaustBurnsMobsBehindIt`, plus the 2 GuildHallTests.
  - Bench journey 16/16 ✓ on both NeoForge and Fabric clients:
    - vehicles: line-up, 4 close-ups, driving, flying
    - hall: outside, inside, scheduled move (carried, offset 0.00, slowest tick ≈ 10 ms)
    - ground haze 1.00 at ground level and 0.00 at 45 blocks up
  - `/edolas hall start` now takes ≈ 1.2 s to find sites (was 56 s: site search reads noise heights instead of generating chunks). Placing the first hall costs one ≈ 2 s hitch, which staff see once.
  - Fabric dedicated server: starts, goes to Edolas, stops cleanly ✓ (no client classes on the server).
  - The "no haze indoors" tweak came last. Fabric's run includes it (hall interior haze 0.01). NeoForge's last run was just before it; the code is shared.
  - Contact sheet: `docs/terraforming/edolas/media/e2.2-hall-ground-vehicles-neoforge.jpg` (taken before the indoor tweak, so the hall interior still looks hazy there).

