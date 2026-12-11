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

