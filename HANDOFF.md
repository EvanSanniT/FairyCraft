# Issue 12 · Step 1.4 the 9 remaining starting schools (and Antigravity handoff integration)
- **Last agent:** Antigravity, 2026-12-07. [Plan section 6](docs/magic/codex-implementation-plan.md#6-step-14-add-the-rest-of-the-starting-magic).
- **Branch:** `magic/step-1.4-new-schools` (branched from `main` @ `426e97c`, after PR #47 and PR #48 merged).
- **Done:**
  - Added Antigravity to `AGENTS.md` and pushed initial branch checkpoint (`1550d95`; CI `47976267071` passed build, gametest, and NeoForge/Fabric bench).
  - Installed Temurin JDK `21.0.13.1` locally (`~/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home`) and completed full Step 1.3 bench review across `moves-wide`, `moves-close`, `moves-side`, `forms`, and `hud`.
  - Fixed and visually re-verified Step 1.3 bench/visual issues (`83b9b99`):
    - `BenchTimeline`: set `impactOffset` (`beat == 3`) before fade/sink/bolt-end for `THUNDER_PALACE` (`PALACE_DELAY + 1`), `PURPLE_NET`, `STORM_MAIL`, `IRON_ROCK_WALL` (crack phase at full height), `WATER_LOCK`, and `BLACK_WING_MOON_FLASH`.
    - `KitShapes` & `Materials.LIZARD`: drew `thunderPalace` lightning orbs clearly at early release and early arcs; started `moonFlash` cross slash at `age >= 0` with Z-depth so side cameras read an `X`; added igniting card fan to `cardBlast` early ticks; thinned `Materials.LIZARD` outline (`.016f`) and chunked `lizardBody`/`lizardArm` scales/spines so silhouettes read green rather than ink-black at range.
    - `LedgerEffects`: targeted bench range `10` for `ICE_MAKE_LANCE` / `EXPLOSION_CARDS`, placed `WATER_LOCK` sphere on the `z = 3` dummy, drew `IRON_ROCK_WALL` ground crack footprint on `tell` in preview, and included `lizardArm` alongside `lizardBody` in `form(..., BEAST_SOUL_LIZARDMAN, false)`.
    - Added `KitShapesTest` and peak-beat assertions in `BenchTimelineTest`.
    - Visually confirmed updated PNGs: `thunder_palace` shows orbs+arcs on `release` and all 4 bolts+shockwave on `impact`, `water_lock` engulfs the 3m dummy, `purple_net`/`storm_mail`/`iron_rock_wall` read at full height, `moon_flash` reads as an `X` from both side and close views on both `release` and `impact`, `explosion_cards` & `ice_make_lance` strike cleanly at the 10m dummy, and `beast_soul_lizardman` shows green scales/tail/arm/claws.
  - Added Step 1.4 Milestone 1+2 (all 9 remaining starting schools & 18 moves -> 20 schools / 40 starter moves total):
    - `School`, `Move`, `ModNetwork` (inventory-focus support for `celestial_key_leo` / `celestial_key_aquarius`), `MagicChoiceScreen` (scrollable list + `gear()` + `TRANSFORMATION` `Exit [V]`), `en_us.json`, 9 school JSONs, 18 move JSONs.
    - Verified Bickslow `Line Formation` and `X Formation` on `fairytail.fandom.com` and marked `✓` in `docs/magic/research/fairy-tail-reference.md`.
    - Implemented full server behavior in `Casting.java` (Aquarius caster 1-dmg splash, Solid Script: Fire 2s burn, Solid Script: Guard solid wall, Dark Écriture: Pain 3-hit pulse, Dark Écriture: Reflection projectile/spell return, Animal Soul Cat 3-hit combo & Penguin hop+slam, X Formation 3-hit shield, Sacred Song, Eagle homing+slow, Snow Dragon lane+slow, Slice Kata, Gravity Change down-push+slow, Altairis, Grand Chariot, Line Formation, Wave).
    - Updated `CastFx`, `ImpactFx`, `Impacts`, `SoundStacks`, `BenchTimeline`, `Materials`, `MagicPersistenceTest`, and added 21 Step 1.4 GameTests in `LedgerTests.java` (fixed `aquariusSplashesCasterToo` spawn invulnerability timing; all 62/62 NeoForge GameTests passed).
  - Added Step 1.4 Milestone 3 original art + VFX + forms:
    - Generated 9 original magic-circle SVGs under `tools/art/circles/`, 9 Ledger 3-beat strips (`textures/gui/*.png`), and 5 Holder item sprites + models (`textures/item/*.png`, `models/item/*.json`) via `tools/art/generate_step14.java`.
    - Implemented all 18 bespoke cel-shaded low-poly 3D shapes in `common/src/main/java/com/arcaneguilds/magic/client/fx/Step14Shapes.java` (Leo gate & lion spirit, Aquarius spirit & giant wave, 3D readable Solid Script `FIRE` / `GUARD`, Dark Écriture rune circle & reflection mirror, Animal Soul Cat ears/tail/claws & Penguin hop/slam, Seith stacked totem dolls & X shield, Mystogan ground wave & 5-layered Sacred Song circles, Lyon flapping ice eagles & serpentine snow dragon, Kagura crisp purple slash & downward gravity crush, Jellal star-filled Altairis & 7-star Big Dipper Grand Chariot).
    - Wired `PlayerFormLayer` (Cat & Penguin), `LedgerEffects` (`drawWorld`, `preview`, `benchKit`, `form`, `draw`), and added `Step14ShapesTest`.
    - Completed full NeoForge visual bench capture (`3dcf0b1`, 400/400/400 PNGs, `budget` PASS, `formcost` max 0.324ms), visually inspected all 18 Step 1.4 moves, and upgraded `Altairis` (dark void core + ink + gold orbit ring instead of washed-out additive glow) and `Undrawn Long Sword Style: "Slice" Kata` (cel-shaded crescent slash blade).
    - Added `StarterBalanceSheetTest` (`common/build/reports/starter-balance-sheet.md`, all 40 starter moves vs role median with >15% drift flagging) and **Try before you pick** (`PracticeArena` with `IronGolem` dummy & forced 2-chunk halo, `"Try"` / `"End Try"` button in `MagicChoiceScreen`, `Casting.state()`, `ModNetwork`, Fabric + NeoForge dummy hooks, `/ledger leave`, `tryBeforeYouPickCastsAndCleansUp` GameTest), and updated `README.md` for all 20 starting schools & trial flow.
- **In progress:** Ready for Evan's review on Issue #12 (`magic/step-1.4-new-schools`). Awaiting approval to open/merge PR into `main` (and delete `HANDOFF.md` in the final pre-merge commit per `AGENTS.md` section 3a), then start Step 1.5 (#22, branch `server/step-1.5-hosting`).
- **Next:**
  1. Evan reviews Step 1.4 summary, balance sheet (`common/build/reports/starter-balance-sheet.md`), and CI `bench-fabric` / `bench-neoforge` screenshots on run `47987481389` (and optionally opens/inspects `Altairis` & `Slice Kata` up close locally while display is awake).
  2. With Evan's yes: delete `HANDOFF.md` on final merge commit, merge PR (`Closes #12`), then create `server/step-1.5-hosting` from `main` for Issue #22.
- **Tests:**
  - `2026-12-07` local `./gradlew clean build :neoforge:runGameTestServer --no-daemon` (`065339e` code): **PASS** (`81/81` JUnit tests passed including `StarterBalanceSheetTest`, `Step14ShapesTest`, `KitRulesTest`, `MagicPersistenceTest`, `BenchTimelineTest`, `KitShapesTest`, `HeroShapesTest`, `MoveShapesTest`, `SpellGeometryTest`; `checkCommonImports` ✓, `checkMagicLook` ✓; `63/63` NeoForge GameTests passed in `4.182s` including `tryBeforeYouPickCastsAndCleansUp`; Fabric + NeoForge jars built).
  - `2026-12-07` GitHub Actions CI run [`47987481389`](https://github.com/EvanSanniT/FairyCraft/actions/runs/47987481389) on `065339e`: **PASS** across all 4 jobs — `build`, `gametest`, `bench (fabric)` (headless Xvfb Mesa + particle budget + `DONE`), and `bench (neoforge)` (headless Xvfb Mesa + particle budget + `DONE`).
  - `2026-12-07` earlier local `:neoforge:runBenchClient` (`3dcf0b1`, before the `Altairis` & `Slice Kata` update): **PASS** (`400/400/400` PNGs, `budget` PASS `casts=31 peakLive=385 peakPlayer=119 peakCast=60 caps=600/150/90`, `formcost` `frames=173 avgFormMs=0.081 maxFormMs=0.118 avgMagicWorldMs=0.161 maxMagicWorldMs=0.324`, `DONE` @ `ticks=9256`). Subsequent local `:neoforge:runBenchClient` on `065339e` hit `glfwGetPrimaryMonitor failed` because macOS display went to sleep; headless CI `bench` verified `065339e` on both loaders.
- **Decisions and open questions:**
  - Local `/usr/bin/git` triggers Apple's Xcode license prompt; use `/Library/Developer/CommandLineTools/usr/bin/git`.
  - Updated `fairy-tail-reference.md` Bickslow (`seith_magic`) row to `✓` after confirming `Line Formation` and `X Formation` on `fairytail.fandom.com`.
  - `celestial_key_leo` and `celestial_key_aquarius` check the full player inventory via `Move.inventoryFocus()` per `codex-implementation-plan.md` line 279; other Holder foci require main hand.
- **How to run:** `JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew build :neoforge:runGameTestServer :neoforge:runBenchClient --no-daemon`

---

# Issue 11 · Step 1.3 two-move kits for the 11 existing schools
Last agent: Claude, 2026-12-07. [Plan section 5](docs/magic/codex-implementation-plan.md#5-step-13-convert-the-11-existing-schools-to-two-move-kits). Branch `magic/step-1.3-two-move-kits`, from `magic/step-1.2-kit-rule` (draft PR #46, not merged) **plus a merge of `claude/project-thread-n0aals`** (the "spells work like they look" branch: solid ice wall, sweeps, landings, form drain, longer ranges, Satan Soul wings). Merging needs Evan's yes. Evan (Dec 7 23:25): after 1.2, keep going to complete Phase 1.

## Merge notes (step 1.2 + spell-fix branch)
- Their range changes are now in the move JSONs (Water 24, Purple Rain 20, Storm 28, Lightning 24, Spikes 20, Blumenblatt dash 16, Fate 24, Tornado 28, Homing 32, Soul Extinctor 28).
- Targeting: `CastTargets` keeps `enemy` and `nearest`; their wall-aware `clip`/`lane`/`targets`/`lock`/`ground` live in `Casting` (they need the ice-wall guards).
- `max_targets` also caps their sweeps, landings and blasts (Storm Shred and Soul Extinctor's dome hit one foe).
- Exit key stays V (their text said X); Iron Bull's "already transformed" hint now says V.
- Ice-Make: Shield final rule (Evan, 23:34): costs Ethernano only when cast (`SHIELD_DRAIN` 0), no timer, shatters on its 2nd blocked hit (`SHIELD_HIT_LIMIT` 2), still dropped by any other cast or V. Wall columns (ice and rock) live while `Casting.standing(part)` finds them in a guard, no fixed 10 s life. Brought onto main by the spell-fix branch (claude/project-thread-n0aals) after 3a1a505, fdc65e3, b618811.
- When that branch gets new commits, merge them in again (`git fetch origin claude/project-thread-n0aals && git merge FETCH_HEAD`).

## Step 1.3 status
Every school now has its two-move kit from plan section 5 (canon names only), with the slot order Evan set (Demon: move 1 Soul Extinctor, move 2 Satan Soul). No `legacy_kit` is left; `KitRulesTest` checks every school passes, two moves each, slot numbers match.

| School | Move 1 | Move 2 | New move's server behaviour |
| --- | --- | --- | --- |
| Ice-Make | **Ice-Make: Lance** (new) | Ice-Make: Shield | Three lances fly to the first foe in the lane (24) and hit on arrival; slowed 2 s |
| Water | **Water Lock** (new) | Water Slicer | Sphere on the first foe in the lane (20): 3 hits, one a second; mobs pinned, players Slowness IV, 3 s |
| Fire | Purple Rain | **Purple Net** (new) | Radius 4 round the caster, up to 6 foes, 5 dmg + Slowness II 2 s; ring and net drawn exactly at 4 |
| Wind | Storm Shred | **Storm Mail** (new) | 5 s wind armor: projectiles ×0.6, melee attackers knocked back, own melee ×1.15 (`Casting.guarded`/`punch`) |
| Lightning | Lightning Magic | **Thunder Palace** (new) | Four orbs at the first foe in the lane (or lane end), radius 4, strike after 15 ticks (0.75 s), up to 6 |
| Earth | Iron Rock Spikes | **Iron Rock Wall** (new) | 5 wide × 3 tall stone wall 2.6 ahead for 6 s: solid columns (`ModRegistry.ROCK_WALL`, same `IceWallPart` class), blocks projectiles and enemy spells; free (no drain), not dropped by other casts |
| Sword (Erza) | **Black Wing: Moon Flash** (new) | Heaven's Wheel: Blumenblatt | Dash to the first foe in the lane (14) and cross-slash it, 7 dmg; needs the blade |
| Card | **Explosion Cards** (new) | Thunderbolt's Fate | Flame burst flies to the first foe (24), 6 dmg; needs the deck |
| Guns | Homing Shot | Tornado Shot | unchanged |
| Beast | Beast Arm: Iron Bull | **Beast Soul: Lizardman** (new) | A form like the others (no timer, burns Ethernano, V ends): melee ×0.5, other ×0.75, 2 thorns to melee attackers. Casting the other Take Over swaps forms |
| Demon | Soul Extinctor | Satan Soul | unchanged |

- Numbers live in `data/arcaneguilds/magic/moves/*.json` (cooldowns 20 ticks per Evan). The `Move` enum mirrors them for clients (Ledger stats, bench).
- `max_targets` caps every hit path, including sweeps, landings and blasts.
- Holder items: `School.foci()` lists each needed item once, so Erza still gets one blade and Cana one deck for both moves.
- Visuals: `fx/KitShapes` (cel + ink + glow like `MoveShapes`), wired in `LedgerEffects` (new `aura` fx phase for Storm Mail follows the mage), `PlayerFormLayer` (Lizardman scales, spines, tail, scaled arm), sounds in `SoundStacks`, poses in `CastFx`, decals in `ImpactFx`, bench timings in `BenchTimeline`, bench previews in `LedgerEffects.benchKit`.
- GameTests: one `attack()` per new damage move, plus `waterLockHurtsEverySecond`, `stormMailTurnsProjectilesAndThrowsBack`, `lizardmanShrugsOffBlows`, `rockWallStandsThenCrumbles`. Ice and Water tests that meant the old single move now press X (`start2`).

## Cooldown rule (Evan, Dec 7 23:49): starter moves recharge in 1 s at most

`KitRules.MAX_STARTER_COOLDOWN = 20`: a starter move with `cooldown_ticks` above 20 is a kit problem (test `starterCooldownOverOneSecondFails`). Also in AGENTS.md rule 3 and plan 4.4. Applies to the 9 new schools in step 1.4. Later (phase 2) moves may recharge slower.

## Controls (Evan, Dec 7 23:45): Shift + scroll picks, R casts
- No key per slot any more: hold Shift and turn the wheel to pick a move (`ClientEvents.selected`, wraps over however many slots the school has, so 4 slots later just work); the wheel then does not move the hotbar (Architectury `ClientRawInputEvent.MOUSE_SCROLLED`, interrupted). **R** (`key.arcaneguilds.cast`, default 82) casts the picked move by sending `start<slot>`/`release<slot>`; the server side is unchanged. V leaves a form or the ice wall, K opens the Ledger. The X binding (`cast_slot_2`) is gone.
- HUD: the picked slot has a gold frame and the R glyph; the other shows ⇧. The action line reads "<move> [R] · Shift+Scroll".
- Below, older notes that say Z / X mean move 1 / move 2.

## Next
1. CI green on this branch (build, JUnit, GameTests, bench on both loaders), then look at the bench sheets for the nine new moves and fix anything that reads wrong.
2. Done: Sword Magic is shown as **Requip Magic** (family "Requip: The Knight"); the id stays `sword_magic` so saves load.
3. Step 1.4: the nine new schools (plan section 6).
4. Try-before-you-pick practice arena, dev balance sheet, then step 1.5 server-ready (0.8.3). Releases need Evan's yes.

---

# Issue 10 · Step 1.2 data-driven moves and the two-move kit rule
Last agent: Claude, 2026-12-07. [Plan section 4](docs/magic/codex-implementation-plan.md#4-step-12-data-driven-moves-and-the-two-move-kit-rule). Branch `magic/step-1.2-kit-rule`, from `main` after the 0.8.2 release (look update L1–L7 merged in #33, released as `releases/0.8.2/`). Merging needs Evan's yes.

**Gate (plan 4.6 "Acceptance 1.2")** — KitRules unit tests pass (good schools pass; 1 move, 3 moves, two AoE, defensive in slot 1 all fail). A GameTest casts each slot of each school and checks damage, targets and cooldown. A 0.8.0 player file loads with school, Jewel and guild intact.

## Decisions taken (tell Evan if any is wrong)
- **Steps 1.2 and 1.3 overlap.** 1.2's acceptance says every shipped school passes the rule, but 9 of the 11 schools only get their second move in step 1.3. So schools carry `"legacy_kit": true` until 1.3 adds the move. A legacy school stays playable and its kit-rule problems are logged as warnings. A non-legacy school that breaks the rule is disabled with a log line, never a crash. Guns Magic already passes (Homing Shot slot 1, Tornado Shot slot 2).
- **Existing moves sit in the slots the 1.3 table gives them** (for example Purple Rain, Storm Shred and Iron Rock Spikes become slot 1 single-target with `max_targets` 1, as 1.3 says they are "narrowed"). Evan (Dec 7): the transformation is the second spell. So Demon is slot 1 Soul Extinctor (single-target, needs Satan Soul) and slot 2 Satan Soul (defensive armor form); Demon now passes the kit rule and is no longer legacy. Plan section 5's Evil Spark row is superseded for slot order. Flying in Satan Soul is being handled in a separate thread.
- **The `Move` enum stays as the list of built-in move implementations** (server shape code and visuals switch on it). Every tunable number (cost, cooldown, windup, damage, range, radius, max targets, items, form, slot, role, shape) now comes from JSON. New moves in 1.3 add an enum constant for their code plus a JSON file.
- Evan (Dec 7): cooldowns about 1 second so people fight mainly with magic. Every move's `cooldown_ticks` is 20 (Soul Extinctor stays 0: once per Satan Soul entry). Ethernano costs (13–23 of 100) are now what limits spam, plus the 6-tick gap between casts. Watch in play: leaving and re-entering Satan Soul every second resets the one Soul Extinctor per entry (22 + 13 Ethernano each time); recasting Ice-Make Shield replaces the wall.
- `TempBlocks` from the plan is dropped: walls are magic shapes with server hitboxes, never blocks (AGENTS.md rule 10, Evan Dec 6).

## Done
- `magic/kit/`: `MoveRole`, `MoveShape`, `MoveDef`, `SchoolDef`, `KitRules`, `KitJson` (Gson parsing with readable errors), `KitCatalog` (enabled schools, problems, warnings, `starter(school, slot)`). No Minecraft imports, so they test without the game.
- Data: `common/src/main/resources/data/arcaneguilds/magic/moves/*.json` (13, numbers copied from the 0.8.2 enum) and `schools/*.json` (11).
- `KitRulesTest` (11 tests, including the shipped data). Local: `javac` + JUnit console with Gson, 11/11.
- CI also prints Brad's `moves-wide` catalog (release and impact sheets) to check camera clipping against `moves-close`.

- `MagicKits`: server-data reload listener builds the `KitCatalog` on load and `/reload`, logs warnings and problems. `Move.cost()/cooldown()/tell()/range()/damage()/maxTargets()` read the data (enum numbers are the fallback before the first load and in unit tests). `Casting` uses them and hits at most `max_targets` foes, nearest first.
- Save schema 2 (`MagicData`): a cooldown per move (`move_ready`) plus a 6-tick gap between any two casts; schema 1 saves keep school, Ethernano, training, Jewel and defense, and per-move cooldowns start at 0. `MagicPersistenceTest.schemaOneSaveMovesToPerMoveCooldowns`.
- Clients don't need the catalog yet: visuals key off the `Move` enum and fx packets carry durations. The HUD will get per-slot cost and cooldown through the existing state sync (no new packet, protocol stays 8).

- Controls: Z = slot 1, X = slot 2 (new key `cast_slot_2`), V = leave Satan Soul (was X; players who rebound it keep their binding), K = Ledger. Intents `start1/start2/release1/release2` (old `start/release` still mean slot 1). `Casting.slotMove(data, slot)` picks the move from the data; a legacy one-move school fires it from either key. Demon: X enters Satan Soul, Z fires Soul Extinctor while in form.
- Holder items: `requires_item` may list several items; Guns Magic's two foci each fire both moves.
- HUD: both slots with their own key, cost and cooldown sweep from the state sync (`slot1/2`, `cost1/2`, `cd1/2`, `cdt1/2`, `either`). A legacy school shows its move once with "[Z/X]".
- GameTests updated for the slots (Demon enters on X and fires on Z, Guns swap test drops to a plain stack, `attack()` picks the move's key and checks its own cooldown).

- CI green on 1ff0ec2 (build, JUnit, GameTests, bench, both loaders). The GameTest server logs "13 moves, 11 of 11 schools enabled" plus one warning per legacy school.
- New GameTest `singleTargetHitsOnlyTheNearest` (Storm Shred, two foes in its lane).

Gate status: every damaging move has an `attack()` GameTest (damage, pays once, its own cooldown) on its own key; Ice-Make Shield, Iron Bull and Satan Soul / Soul Extinctor have their own tests; max targets has a test; save migration is covered by `MagicPersistenceTest` (schema 0 and 1). Guild data lives in its own world save and is untouched.

## Next, in order
1. Casting split, first part done: targeting (`enemy`, line of sight, lock-on, lanes, ground aim, max targets) moved to `CastTargets`; `Casting` is now the controller plus each move's server code. Per-shape handlers and a `FormController` are left for step 1.3, when the new moves make the shapes shared (today each branch is one move). No behavior change; check CI.
2. Mark PR #46 ready and ask Evan to play it: Z / X / V keys, both HUD slots, Guns with either focus, Demon (X enters Satan Soul, Z fires Soul Extinctor).
3. Then step 1.3 (#11): the second move for the 9 legacy schools (canon names in plan section 5) and drop `legacy_kit`.

**Tests** — The sandbox cannot build the mod (Maven hosts are blocked). Pure classes are compiled and tested locally; everything else is built and tested on GitHub Actions (`ci.yml`: build, JUnit, GameTests, bench on both loaders).

## Earlier: look update L1–L7 (issue #27)
Shipped in 0.8.2. Open follow-ups: Evan's in-game review of all 13 moves, the forms and the L4 sounds; real-client timing of four form wearers against idle (NeoForge averaged up to 2.1 ms of magic rendering on GitHub's software renderer); compare `moves-wide` with `moves-close` for camera clipping. Details are in the git history of this file (last at 42ff137).
