# Edolas step E2.1: the Royal City (plan)

Brad, Dec 21: "where is the royal city in the dimension?", then "Plan the Royal City". Today there is no city: staff
mark an empty box with `/edolas faction city <from> <to>`, and every system that needs the city reads that box.

**Original design (AGENTS.md rule 6).** "Royal City" stays as the label the code and quests already use. The layout,
the palace and the look below are our own; they do not recreate the show's capital, its palace or any of its scenes.

## 1. What already waits for the city

Setting the city box switches these on, so the build must keep them working:

| System | What it reads | Where |
|---|---|---|
| Royal land (factions) | the box, plus the Royal Plains biome | `FactionWorld.inCity` |
| The city watch (Wanted) | inside the box the watch sees everything; an X-Ball there is an offence | `Wanted.inCity`, `Offence.X_BALL_IN_CITY` |
| Rose Captain | arena at the box's centre | `Bosses.anchor`, `Arena.CITY_STREETS` |
| Chief of Staff | arena at the north quarter (min z + 1/4 of the depth) | `Arena.PALACE` |
| Dorma Anim raid | hangar 24 blocks south of the Chief of Staff's arena | `Raid` (default hangar) |
| Sky islands | `/edolas sky build` centres Extalia over the city; Extalia counts only at y >= its floor | `SkyIslands`, `FactionWorld` |
| Royal airship | sinks back toward the city at the end of its route | `AirshipRules` |
| Black market dealer | meant for tunnels under the city | `BlackMarket` (E2.3 note) |
| Capital Parkour | an 8-stage placeholder course "in the city's spirit" | `edolas/parkour.json`, `make_parkour.py` |
| Story quests | "Escape from the Royal City", "The Dragon Chain Cannon", "Fall of the Mechanical Guardian" use `edolas_royal_city` as a place label only | `quests/edolas_story.json` |
| Magic rules (Phase 4) | your own magic works inside the Royal City | `docs/magic/phase-4-plan.md` |

## 2. The design

**Site.** On the Royal Plains, the nearest wide, flat stretch to the arrival point. `/edolas city build` searches
outward from the arrival for a 208 x 208 area of the mainland that is all Royal Plains with little slope; staff can instead build at
their feet. The build sets the city box itself (ground - 12 to ground + 64), so nobody marks it by hand any more.

**Size.** 192 x 192 blocks inside the walls (12 x 12 chunks), on a raised stone plinth that hides uneven ground.

**Look: "lacrima city".** Edolas has no magic in its people, so the city runs on lacrima, and it shows:
- pale limestone (calcite, smooth sandstone, white terracotta) with Royal Army blue and brass roofs (blue terracotta,
  cut copper, gold trim), echoing the airships;
- glowing lacrima conduits (sea lanterns and light-blue stained glass in channels) running down every main street to
  the palace, so you can follow the light to the centre;
- tall brass lamp masts with floating lacrima buoys, and pipework on the Works' roofs;
- the Royal Plains' colours outside, trimmed hedges and fountains inside.

**Layout.** A ring city with four districts round a central plaza, the palace to the north:

```
                 N
     +-----------------------+
     |      PALACE QUARTER   |   Chief of Staff arena (palace forecourt)
     |   [ palace ] hangar   |   raid hangar 24 blocks south of the arena
     |-----------+-----------|
     | BARRACKS  |  LACRIMA  |
  W  | & WATCH   |  WORKS    |  E
     |------ [ PLAZA ] ------|   Rose Captain arena (centre of the box)
     | MARKET    |  GARDENS  |
     | RING      |  & HOMES  |
     |-----------+-----------|
     |      GATE PLAZA       |   main gate, road to the plains, checkpoint
     +-----------------------+
                 S          (UNDERCITY tunnels beneath, black market)
```

- **Gate Plaza (south):** the twin-towered main gate, a checkpoint where Wanted players are stopped, the stables and
  a vehicle yard for lacrima vehicles.
- **Market Ring (south-west):** stalls and shops round a sunken ring; faction request boards.
- **Gardens and Homes (south-east):** terraced houses, a fountain park, the quieter streets.
- **Barracks and Watch (west):** the soldiers' barracks, a drill yard and the watchtower; Royal patrols start here.
- **Lacrima Works (east):** lacrima machines, an Engineering Bench, charging stations and the conduit pumping hall.
- **Central Plaza:** a round, open plaza with a great lacrima fountain: the Rose Captain's arena.
- **Palace Quarter (north):** the palace on a stepped terrace with a wide forecourt (the Chief of Staff's arena),
  the airship hangar on its south side (the raid's hangar), the prison block, and the cannon platform on the roof.
- **The palace, our own shape:** a stepped white keep of three tiers, each ringed by a slowly lit brass band, with a
  single lacrima spire on top, flanked by two low wings. No towers or silhouettes copied from the show.
- **Undercity:** tunnels under the streets with grates up to the plaza, the black market dealer, and the escape route
  for "Escape from the Royal City".
- **Rooftops:** the real Capital Parkour, 8 stages across roofs, lamp masts and the Works' pipes, replacing the
  placeholder course; same pads and `parkour.json` format.

## 3. Phases (structure first)

**Phase A: placement and data (no art yet). Done (local), Dec 21; see "Phase A as built" below.**
- `tools/art/edolas/make_royal_city.py` writes the city as structure templates (one per district, so no single piece
  is huge) and `data/arcaneguilds/edolas/royal_city.json`: the pieces, their offsets and named spots (`gate`,
  `plaza`, `palace_forecourt`, `hangar`, `prison`, `black_market`, `parkour_start`, patrol routes, ...).
- `RoyalCity.java` (server): `/edolas city build`, `where`, `tp` (staff), placement spread over ticks like the Cube and
  the sky islands, then `FactionWorld.setCity` from the build's bounds. A layout version, so live servers re-place
  once after an update. It never builds over a box staff already set without `build confirm`.
- `RoyalCityRules.java` (pure) and JUnit: site scoring, the box from the bounds, district lookup by position.
- `/royalcity` answers "where is the Royal City?" in game, with the coordinates and the direction.

**Phase B: blockout. Done (local), Dec 21; see "Phase B as built" below.** Walls, gates, main streets, plaza, palace massing and terraces, district footprints and the
undercity tunnels, in plain blocks. Walk it in game for scale and travel time (gate to palace in about 40 s on foot).

**Phase C: wiring. Done (local), Dec 21; see "Phase C as built" below.**
- Rose Captain, Chief of Staff and the raid hangar take their spots from the layout instead of box fractions (keep the
  fractions as the fallback for worlds with a hand-set box).
- The black market dealer and the Royal faction NPCs stand at their spots; soldiers patrol along the routes.
- The rooftop Capital Parkour replaces the placeholder; the story quests' Royal City steps point at real spots.
- Extalia and the airship route are checked against the palace spire's height (Extalia stays above y 180).

**Phase D: detail and life. Done (local), Dec 21; see "Phase D as built" below.** Final materials, lacrima conduits, lamp masts, interiors for the palace, barracks and
market, ambient sounds (fountains, the Works' hum), and lacrima particles along the conduits. Citizens later, if
wanted (a new mob is its own step).

**Phase E: checks. Partly done (local), Dec 21; see "Phase E" below.** Placement cost (target well under a second per tick slice), both loaders, a world where staff
already set a box, screenshots for Evan (gate, plaza, palace, Works, undercity, rooftops).

## Phase A as built

- `data/arcaneguilds/edolas/royal_city.json`: layout version, size 192, terrace 8, plinth depth 12, cleared height 64,
  wall 8, 14 named spots and 7 districts (local coordinates). Templates move to Phase B: Phase A raises the ground
  from code, so no huge template files are needed for the plinth.
- `RoyalCity` (`world/edolas/city`): `/edolas city build` searches out from the arrival point in rings of 96 blocks
  (up to 2,400) for a site whose 7 x 7 sample grid is all Royal Plains with at most 20 blocks of relief, using the
  terrain generator only (no chunk loading) and in the background, so the server keeps running. It measures the
  mainland, below the floating islands (`Edolas.ISLAND_BAND_BOTTOM`). `build here` centres it on the staff member. It then places one 16 x 16
  slice a tick (169 slices, about 9 s): stone plinth to 12 below the street, the street block, calcite walls with a
  blue cap, the south gate with copper-capped towers, two avenues with a sea-lantern conduit down each, the calcite
  plaza, and air up to 64 above. Lacrima lights ring every street-level spot. Then it calls `FactionWorld.setCity`.
  A build resumes after a restart; a higher layout version re-places the city.
- Protection (decision 3): breaking and placing blocks in the build, and explosions, are blocked except for staff in
  creative.
- `/royalcity` for everyone, `/edolas city status|tp` for staff. `RoyalCityRulesTest`: 8 tests.

## Phase B as built

- `tools/art/edolas/make_royal_city.py` writes 753 boxes (about 146,000 blocks of volume) into `royal_city.json`
  (`boxes`, layout version 2). Each box is a corner pair, a vanilla block and a mode: `fill`, `shell` (sides and top),
  `walls` or `air` (doors, windows, the undercity).
- `RoyalCity` places them after the groundwork, in order, grouped into steps of at most 20,000 blocks of volume a tick
  (one tick for a bigger box). `/edolas city status` counts the steps.
- What's in it: the stepped three-tier keep with gold bands, the glass and lacrima spire and two wings; the
  forecourt with lamp masts; the prison block; the airship hangar east of the forecourt (spot `hangar` moved to it);
  two barracks halls, the drill yard and the watchtower; the Works' pumping hall with roof pipes and two sheds;
  the plaza's ring fountain (dry in the middle, for the arena) and eight lamps; the market's boardwalk ring with ten
  stalls and four shops; two rows of seven terraced homes and the hedged fountain park; stables and the vehicle yard by
  the gate; lamp masts every 16 blocks down both avenues; the undercity tunnel and the black market's vault under
  the south avenue, with a grate up to the street.
- Tests (13 now) check that every box stays inside the build, the arenas and the gate stay open, the avenues stay
  clear south of the palace, and the steps cover every box within the budget.
- Preview renders (three.js, not in game): `media/e2.1-royal-city-blockout.png`, `media/e2.1-royal-city-palace.png`.

### Layout pass (Dec 21, Brad: "Denser city", then "make the buildings very indepth ... parkour going above everything")

- **Denser:** after the districts are placed, the generator packs the free ground with rows of smaller buildings, each
  row with a 3-block andesite lane on its door side. It keeps the avenues, plaza (25-block ring), forecourt, hangar
  mouth, drill yard, market ring, park, gate square and the parkour's first stage open. About 89% of the ground inside
  the walls is now built or paved; what's left is streets, lanes and squares.
- **Layered buildings:** every building now has an andesite base course, a ground storey, a brass band, an upper
  storey in calcite that juts out one block over the door, two-high windows with spruce sills on both storeys, a
  cornice, and a pitched stair roof with eaves (Royal blue prismarine, lacrima-teal or weathered copper). Some have
  chimneys with smoke and balconies over the door. Big halls keep flat brass roofs with a parapet. The keep has a
  stone plinth, quartz pilasters with gold caps, a gold lintel over the great door, and three copper-capped turrets
  on tier two. The layout file now takes block states (`minecraft:ladder[facing=west]`).
- **The Spire Climb:** an original hard parkour course from the forecourt to a gold finish 48 blocks up, beside the
  spire. Four stages with checkpoint pads (spots `spire_start`, `spire_cp1`..`3`, `spire_finish`, for the Phase C
  timer and checkpoints):
  1. the forecourt to the first roof: fence post, trapdoor, a ladder jump onto a free-standing pillar, a head-hitter
     3 gap;
  2. a lone iron-bar post, then a ladder jump onto the second tier's wall;
  3. out over the west wing, 4 to 19 blocks above its roof: a trapdoor and fence post, a 3-block neo round a wall, a
     ladder jump onto a floating pillar, a ladder-to-ladder jump, then sprint gaps of 3 and 4 down onto a trapdoor,
     a fence post and an iron bar, and back to the third tier;
  4. a ladder jump onto the spire's glass, a jump back off under a head hitter, a ladder jump onto the north face,
     the glass rim, the lacrima core, and a 3 gap up to the finish.
  The generator checks every jump (at most a 4 gap, at most 1 up off a block) and two blocks of headroom at every
  landing, and stops if one fails. It hasn't been played yet: the jumps need a real run in game.
- Layout version 3; 4,132 boxes, about 194,000 blocks of volume. 14 tests now (the new one checks that the checkpoints
  climb and the finish stands at the top of the city). Renders: `media/e2.1-royal-city-blockout.png`,
  `media/e2.1-spire-climb.png`.

## Phase C as built

- **Arenas and hangar:** the Rose Captain waits on the plaza and the Chief of Staff on the palace forecourt (spots
  `plaza`, `palace_forecourt`); the raid's hangar is spot `hangar`. A staff anchor still wins, and a world with only a
  hand-set box keeps the old box fractions.
- **The Capital Parkour is the Spire Climb:** its pads are part of the city (start, three checkpoints, finish), and
  when the city finishes building the course takes 3 stages and its leaderboard moves to spot `spire_board`, by the
  start. Times, boards and first clears carry over. `/edolas parkour build` is now only for a world without the city.
- **Posts** (`RoyalCityRules.POSTS`, kept by `RoyalCityResidents` every 10 s while a player is within 160 blocks):
  garrison guards at the gate (2), the plaza (3), the palace forecourt (2), the market (1) and the Works (1), each
  kept to a beat of 8 to 16 blocks; the beats overlap along the avenues, so the routes between them are walked.
  Guards ignore players who aren't Wanted and walk back to their beat after a chase (a new goal on `RoyalSoldier`,
  which only acts on a soldier with a beat). The Royal Quartermaster stands by the barracks' drill yard and the black
  market dealer in the undercity vault. `/edolas city residents` tops them up at once.
- **The undercity has a way in:** a railed stairwell beside the south avenue (spot `undercity_stairs`) down to a
  passage into the tunnel; the dealer stands in the vault (`black_market`, now [96, -9, 143]).
- **Quests:** the "See the lacrima plaza" step's marker points at the built plaza.
- **Extalia:** raised over a built city, it goes high enough that its underside clears the city's top (the Spire
  Climb's finish) by 16 blocks: y 200, or more on high ground. `/edolas city status` says whether an Extalia raised
  earlier clears the spire, and warns if it doesn't.
- Layout version 4. 19 tests (new: every post has room to stand, the pads are in place, the undercity has a way
  down, Extalia's height, the post counts).
- Not done: patrol routes as waypoints (the beats stand in for them), more Royal faction NPCs than the Quartermaster,
  and other quests' Royal City steps (only the plaza step points into the city today).

## Phase D as built

- **Lights everywhere:** every building has lanterns on each floor (hanging under the floor above, standing upstairs,
  on chains in the tall halls), so nothing spawns in a dark room. Two-storey buildings have a ladder up through the
  floor in a front corner, so the upper floors can be reached.
- **Homes:** each small house has a bed against the back wall, a table with a potted flower and a chair, a barrel by
  the door, and a shelf of books upstairs.
- **The palace:** the throne hall has a polished floor, a blue runner from the great door to a gold throne on a
  two-step dais, two rows of quartz pillars, blue and gold banners and lacrima lights set in the ceiling. Stairs climb
  to a library on tier two (bookshelves, reading tables) and on to a war room on tier three under the spire
  (a map table, a lectern).
- **Barracks:** the north hall sleeps the garrison (bunks on both floors, foot lockers, an armoury of smithing
  tables and barrels); the south hall is the mess (four long tables with benches, smokers).
- **Lacrima Works:** the pumping hall is now one tall room with two rows of lacrima tanks (glass round a lacrima
  core on copper plinths, lit copper bulbs and chains above) under a gantry.
- **Shops:** a counter three blocks in from the door, shelves and barrels behind it.
- **The hangar** is one tall room now (it had a floor 4 blocks up, which would have boxed in the raid).
- **Lacrima glow** (`LacrimaGlow`, client only): small full-bright teal motes drift up off lacrima blocks near the
  player: the avenue conduits, lamps, palace lights and the Works' tanks. It follows the particle setting
  (none on Minimal) and is capped at 90, like the Edolas mist.
- **Sounds** (`RoyalCityAmbience`, `RoyalCityRules.AMBIENTS`): the plaza's ring fountain and the park's, the Works'
  lacrima hum and charging pad, water dripping in the black market's vault, and the palace bell tolling three times
  from the spire at dawn and at dusk. Only while a player is near the city.
- Layout version 5; 5,079 boxes. 23 tests (new: sound spots, the bell's times, the palace stairs are climbable with
  headroom, the hangar is one room).
- Renders (cutaways, not in game): `media/e2.1-throne-hall.png`, `media/e2.1-barracks.png`, `media/e2.1-works.png`.
- Not done: citizens (a new mob, its own step), interiors for the prison cells and the hangar's workshops, a
  "final materials" pass (the palette is the blockout's, which reads well in the renders).

## Phase E

- **Placement cost:** the build places at most 20,000 blocks of box volume a tick: 169 groundwork slices (16 x 16
  columns, plinth to sky, ~19,700 positions each; blocks already right are skipped) and then 5 box steps. Placement
  sends the block to clients but triggers no neighbour updates, so ladders, lanterns and pads stay put. The build now
  times every step: `/edolas city status` and the server log give the steps, the average, the slowest step and how
  many went over 50 ms (a tick). The likely cost is the chunks loading and generating as the build reaches them; if
  the slowest steps are over 50 ms on Evan's server, lower `BOX_BUDGET` and the slice size. Tests check every step
  stays inside the budget and the buildings go up in under 40 steps.
- **A world where staff already set a box:** `/edolas city build` refuses until `confirm` and says it will replace
  the box; until a city is built every system (captains, hangar, Extalia, quest marker, residents) keeps using the
  staff box. Checked in the code.
- **Preview set for Evan** (three.js from the layout, not in game): `media/e2.1-evan/1-gate.png` .. `5-rooftops.png`.
- 25 tests.
- **Compiled:** `./gradlew build` passes on both loaders (Dec 22): the Fabric and NeoForge jars build and all 113
  unit test classes pass, `RoyalCityRulesTest`'s 25 among them. One compile error was fixed (an undeclared
  `CommandSyntaxException` in `/edolas city build here`).
- **Still to do:** run it in game on both loaders and take in-game screenshots (gate, plaza, palace, Works,
  undercity, rooftops).

## The Spire Climb reworked (Dec 25, Brad: "fix and harden it, also add checkpoints", "leave by /parkour leave")

Played in a simulation of vanilla movement, the first course couldn't be finished (the neo wall stuck out a block too
far), 25 of its 34 jumps were easy, its start stood inside the Chief of Staff's wake range, and the wing's roof led round
part of it. This section replaces "The Spire Climb" and the "3 checkpoints" above. Layout version 6.

- **Nine sections, eight checkpoints** (`spire_cp1`..`8`), each section one to five jumps and a climb or two:
  1. the street to a pillar by the forecourt; 2. the forecourt's edge; 3. across the palace front to the second tier;
  4. out over the west wing, with the neo (the hardest jump); 5. back to the third tier; 6. the spire's west face;
  7. its north face and the glass rim; 8. round to the lacrima core; 9. off the core to the gold finish (y 48).
- **Harder:** 45 jumps. Three gaps off or onto fence posts and iron bars, head hitters, 3 gaps up one, 4 gaps. Every
  section has at least one hard jump. The blocks keep clear of roofs you can walk on, so no roof skips a section's jumps.
- **`SpireClimbTest`** plays every jump in `royal_city.json`'s `course` list with vanilla movement (`JumpSim`): it fails if
  one can't be made, is down to luck, or a section has no hard jump. The generator's own check was only distances.
- **The Chief of Staff:** the start pad (62, 0, 42) is out of his wake range, and bosses neither wake for, target nor
  countermand someone on a run (hit one and it still fights back).
- **`/parkour leave`** ends the run and puts you beside the start pad, with no time recorded.
- Times already on the boards are kept; `/edolas parkour reset all` clears them if they came from the placeholder course.
- Brad tried it on Dec 25 and couldn't get past the opening jump, so section 1 was eased (next section).

### Falls and messages (Jan 1, Brad: no chat spam; off the blocks means back to the checkpoint)

- **Landing anywhere but on the course is a fall.** `ParkourCourse` reads the `course` list (`parkour.json` has one too) and
  knows where a runner may stand in each section. Off it, well back along it, or 2 blocks lower without getting further:
  back to the last checkpoint, unhurt, facing the next jump. Stepping around within 3 blocks of the checkpoint is fine.
- A hand-built course has no list: there, landing more than 3 blocks lower than you last stood is a fall.
- **One line, above the hotbar.** Start, checkpoints, falls and the end of a run each replace the line before, then the clock
  comes back. Only a finished run is written in chat.
- Walking over the start pad and on past it (10 blocks) ends the run by itself. So does warping away.

## The detail rebuild (Dec 25, Brad: "Exterior and interiors need to be redone, adding [more] detail and depth to everything")

Every building, inside and out, was drawn again. The footprints, spots, arenas, avenues, palace stairs and the Spire Climb
stay where they were. Layout version 7: a city that already stands is re-placed at the same spot within a minute.

- **`tools/art/edolas/city_kit.py`** is the building kit: walls with a plinth, posts, sills, hoods, shutters and corbels
  that stand a block proud of the wall; gable, hipped, spired and conical roofs with dormers, verges and chimneys; 13
  trades and their furniture; lamps, trees, planters. **`make_royal_city.py`** is the plan of the city, by district.
- **Outside:** city walls with buttresses, battlements and round towers; a gatehouse with a raised portcullis; palace fronts
  with pillars, arched windows, terraces, turrets and a porch; a barrel-vaulted hangar; a saw-tooth roof and three
  stacks on the Works; timber, limestone, sandstone and brick houses; ten roofed stalls; a star-paved plaza; a pond park.
- **Inside:** throne hall with galleries and a canopied throne; library; war room with a model of the city; royal
  apartments, treasury, armoury and guest rooms in the wings; cells and a warden's floor; bunks, armoury, mess and officers'
  rooms; lacrima tanks, catwalk, charging garage and laboratory; an airship on the stocks; shops and homes with stairs up.
- **Light:** `light_up()` floods block light through the finished city and hangs a lantern (or sets a lacrima light in the
  paving) wherever a monster could spawn.
- **The climb's airspace:** `clear_course()` takes away decoration within about 3 blocks of the course, then the course is laid.
  Section 1 is now a warm-up: the first jump is a 2 gap (it was 3 up 1), and gold and sea lanterns on the pad point west to it.
- **Placing:** the layout names every block's final state, so blocks are placed without neighbour updates (nothing pops off
  half-built) and water goes last. The file lists its blocks once in `palette`; the old box format still loads.
- **`SpireClimbTests`** (game test) raises the whole city, has a player run all 45 jumps with Minecraft's own movement, and
  checks every block stands as drawn with nothing unsupported. After changing the course, write its lines again
  (see `SpireClimbTest`).

## 4. Decisions for Brad and Evan

Brad, Dec 21: "Start Phase A" with the proposals: 192 x 192, automatic site near the arrival (with `build here` as
the other way), blocks protected except for staff in creative, and the name stays "Royal City".
