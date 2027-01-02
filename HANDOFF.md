# Handoff: film tool for marketing videos (`claude/project-thread-os6zto`)

Evan asked (Dec 28 2026) for short story videos like other servers make, with and without BSL shaders.

## Done
- Film camera inside the game (`neoforge/.../film/Film.java` and the `Film*Mixin` classes), only on with `-Dfairycraft.film`.
- Cutting scripts and one script per shot in `tools/film` (start with its README).
- Video "Dragon Slayer": second take after Evan's notes (livelier voice, server's texture pack, Natsu skin, played like a person). Done without shaders; the BSL version was stopped.
- Evan (Jan 2 2027) asked for videos that don't look AI-made, and keeps an AI voice. New: `tools/film/fights` (real fights, `Duel.java`). "Level 5 vs level 60 boss" is done; part 2 (maxed Dragon Slayer, BSL) is done too. Evan is looking at both.

## Tests
- `:neoforge:compileJava` and `:neoforge:runFilmClient` work, and every shot was filmed with this code. The GameTests and unit tests were not run.

## Next
- Evan kept "Dragon Slayer" for the voice and captions (not the new names from PR 288).
- The texture pack on main holds 48 old `assets/arcaneguilds` pictures that cover the mod's own. Evan was asked if it should be fixed.
- Nothing here needs to go to `main` for the videos. No pull request is open.

---

# Launch audit: every fix from the three reports
Claude • 2027-01-02 • `claude/project-thread-0v1ht2` • asked for by Evan ("all the fixes gemini codex and claude found")

**Goal:** ready to open the server to the public. Reports: docs/review/launch-audit/.

## Done
- Safety: the backup copies without hiding skipped files and is marked INCOMPLETE until it is whole; war offers, stakes and draws; undo of Jewel payments; full bags never eat armour or helper pay.
- Server rules: the Wayfarer sells no Lacrima and duels take no bets unless staff turn them on (`/gems lacrima on`, `/duelevent bets on`).
- New players: `RestHealing` (4% a second after 10 calm seconds), `/guild ask`, `asks`, `accept`, `refuse`, `open`, `close` (`Joining`), one line per level-up, the right starter text and gear for each Holder school, pop-ups beside the quest tracker.
- Fights: story minions last longer without hitting harder (`easier_health`), the last-moment dodge counts only what would really hit (`Casting.threatened`), Tempest Wall is a wall, about 27 copied spells have numbers and effects of their own.
- Texts: "Frostforge: ..." in place of "Ice-Make: ..." in spell names, collect tasks say where the item comes from, guides and command list match the game, British spelling.
- Smaller: demon faces, scarf, name tags by height, creatures in the field journal, `/event join` and `leave`, `/civic furnish`, weekly goals for guilds of one or two.

## Not done (can't be done from the code)
- Live test of the web store and vote links, CurseForge's answer on the bundled jars, an evening with 10 to 20 invited players, frame rate on ordinary computers.
- A new release: 0.9.9.1.beta misses everything from PR 309 on. Needs a yes.

# Dragon Slayer forms and the forms of two elements
Claude • 2027-01-02 • `claude/project-thread-0v1ht2` • asked for by Evan ("lack luster", "make them damn near perfect")

**Goal:** every Dragon Slayer form looks like the mage became the dragon.

## Done
- All 13 looks redrawn in `fx/DragonForms` + `fx/DragonFlames`; the old sheet, shell and mesh scales no longer draw for them. Details: docs/magic/dragon-slayer-forms.md.
- Bench views `FC_BENCH_DRAGON_FORMS`, test `DragonFormsTest`.

## Not done
- Gemini's branch `magic/dual-forms-looks` tried the three forms of two elements with the old flames; this replaces it.
- God Slayers, Demonization and Star Dress are unchanged.

# Ten improvements: playing together pays
Claude • 2027-01-02 • `claude/project-thread-0v1ht2` • asked for by Evan (Jan 2, 00:29 and 00:30 UTC)

**Goal:** helping each other pays, something is always going on, and quests need less walking.

## Done
- `quest/Helpers`: healing others, stopping blows with a shield and shots with a wall count at world events, town attacks and wild lords. 1.5 health bars of care earn the full pay; it never makes anybody else's share smaller.
- World events every 60 to 90 minutes with three or more online (`WorldEvents.wait`, `sooner`).
- `quest/FriendHelp`: party mates who did the quest before get half the Jewel and a quarter of the XP, ten times a day.
- `guild/Wars`: a pot (`/war declare <guild> [jewel]`, 10,000 each by default); the same player counts once every 3 minutes.
- `guild/GuildGoals`: three weekly goals, on the Quest Board and in `/guild goals`. `guild/GuildLevels`: Guild XP is worth something (quest XP, land, goal pay).
- `quest/Trips`: the Quest Book groups quests that lead to the same area, and the arrow goes on to the nearest quest when one is finished.
- A dodge at the last moment gives one attack back (`Casting.threatened`).
- Every Slayer's fists burn, spark or freeze while casting and 3 s after.
- `quest/MagicCup`: Little Cups, Wednesday and Friday 01:00 UTC.

## Not done
- Helpers who are offline when a world event ends still get nothing.
- Next, in a pull request of its own: the looks of all Dragon Slayer and dual-element forms. Start from `magic/dual-forms-looks`.


# Conceptual bugs: wars, events, raids, arrests
Claude • 2027-01-02 • `claude/project-thread-0v1ht2` • asked for by Evan ("any other conceptual bugs?")

**Goal:** systems that work alone also work together.

## Done
- Truce: nobody fights another player beside a world event or in a town under attack, at war or not (`Land.truce`, `WorldEvents.shared`). Duels, PvP zones and guild land are left out.
- World events keep two chunks off guild land, and try again after a minute when nobody is where one may start. Before, that event was lost for three to four hours.
- Unison Raids: party mates count, four seconds to answer, a prompt with the key, and Mana and cooldown come back when one of the two drops out.
- A duel is no shield for raiders: no breaking or robbing enemy land while duelling (`Wars.raids`).
- A guild war is also won by the first guild with 50 kills (Evan: "surrender and 50 kills"; `WarRules.WIN`, `Wars.decide`). Peace and three days of absence still end it.
- The same arrest by the same hunter makes a name and Council trust once a day; the money is always paid (`LawData.File.caught`).

## Not done
- Helpers who are offline when a world event ends get nothing.

# The black market asks for the parkour (magic/black-market-parkour)
Claude, 2027-01-02, asked for by Brad. Base main.

Done: the Black Market Dealer of Edolas turns away everyone who hasn't finished the Capital Parkour (trades, fines and buy-backs: `Factions.interact`, `Parkour.finished`). Anyone who ever finished it counts. The first-visit journey now has the parkour before the black market (`JourneyRules.ORDER`; the saved bits are unchanged), and skipping the parkour skips the black market's two steps.
Brad, Jan 2 2027 (magic/black-market-message): the dealer now says plainly "Complete the Capital Parkour first, then you can trade with me" in chat, and above the hotbar too (lang keys `edolas.arcaneguilds.dealer.unproven*`).
Not changed: the Broker of Earth Land, who trades with dark guilds.
Tests: see the PR. No merge or release.

# No more spell spam, and Fire Dragon's new fire
Claude • 2027-01-01 • `claude/project-thread-0v1ht2` • asked for by Evan

**Goal:** no magic can be spammed, and Fire Dragon spells look as strong as they are.

## Done
- Breath: about four attacks in a row, then a short wait (`breath` in balance.json, `MagicData.breathLeft`). Armour and buff auras wait 1.5 times as long as they last. PvP dials moved so win rates stay where they were. Doc: [catch-your-breath.md](docs/magic/balance/catch-your-breath.md).
- `client/fx/DragonBlaze`: animated flames in four heats for every Fire Dragon look ("dragon_*" puffs), ground fire, a dragon's head on twelve big spells, an explosion where they land.
- A Fire Dragon Slayer's fists burn while casting and 3 s after (`CastFx.kindled`, `SlayerLimbs.captureFists`).
- Real-client pictures of eight spells: `FC_BENCH_SPELLS=fire_dragon_slayer`.

## Not done
- Nobody has played it. Evan's idea of a magic item with buffs for the fists is not built; he hasn't decided.

# A podium for every chest (magic/chest-podiums)
Claude, 2027-01-02, asked for by Brad. Base main.

Done: six new blocks `crate_podium_<crate>`, one in the design of each crate (`CratePodiumBlock`, drawn by `CratePodiumRenderer`; art in `tools/art/crates/MakeCrates.java`, `podium`). A full block high, placed and broken only by operators, like the crates. `/crate podium <player> <crate>`, and in the creative tab.
Tests: see the PR. No merge or release.

# Quest flow 2: less walking (claude/project-thread-0v1ht2)

Built: a quest whose giver also takes it back, and that wants nothing brought, ends where its last step is done (`QuestFlow.endsInField`); the giver speaks by Lacrima call (`Quests.call`). Not for lessons, clerks' requests, Greenhollow and the two daily hunts with reports of their own. Inside a private battle it ends once the mage is outside. Then the next quest of that story begins at once and is tracked (`QuestFlow.next`, `Quests.goOn`); a new person's or a much harder one is only shown the way to. Staff finishing a quest starts nothing. The tracker shows "[J] Take me there" when the free ride goes somewhere (`QuestBook.rides`, key `ride`).

Next: several quests in one trip (quest book grouped by area), clearer texts for the library vault and the first Oracion Seis quest, movement speed out of combat.

# Opening crates: three at once, and a bigger show (magic/crate-openings)
Claude, 2027-01-02, asked for by Brad. Base main.

Done: **Open 3** on a crate's page (`Crates.open` with several rolls, one key each, all or nothing), a bar with the chance of each rarity (`CrateScreen.rarities`), and a bigger opening (`CrateFx`, `CrateRenderer`): the crate rattles, the prize lands in a pillar of light of its rarity, rare ones with a ring of stars, and three rows stop one after the other.
Was there already: a chance for every prize, and one key per opening. The prize tables are unchanged.
Pictures: `FC_BENCH_CRATES=1`. Tests: see the PR. No merge or release.

# Quest flow 1: hand in anywhere, cursed requests
Claude • 2027-01-01 • `magic/step-beta-quest-flow` (on top of PR 314) • asked for by Evan (video ideas 1 and 2; idea 3, the bike, is Gemini's `magic/early-magic-bike`)

**Goal:** less walking back to hand work in, and a few requests with a twist.

## Done
- `GuildBoard.takesBack`: every request board and every Job Board Clerk takes finished side quests, requests, dailies and weeklies. Mages without a guild can hand in too. Story, tutorial, Council missions and dark jobs stay as they were.
- The arrow and the HUD lead to whichever is closer, the person or a clerk (`Quests.handIn`).
- `CursedRequests`: about 1 in 12 fresh requests, marked, pays 1.5 times; hungrier (never below 8 food) and 75% Mana regen until handed in or given up. Rests in duels, practice and story battles.
- Phase 5 plan section 5.15 holds video ideas 4 to 6.
- `./gradlew build`, `GuildBoardTests` (4 new), `QuestGenTest` (1 new).
## Next
- Story quests that end where you are, the next quest at once, the "Take me there" button (beta plan, "Quest system").
- Not done: nobody has tried it by hand in a game client.

## Vehicles: cleaner, longer range, sounds (magic/vehicle-cleanup)
Claude, 2027-01-01, asked for by Brad. Base main.
Done: round wheels and smooth paint, reworked Magic Mobile, bike and boat bows (`make_vehicles.py`, no flickering faces via `settle.py`, the same file as on magic/item-texture-cleanup); body lean and front-wheel steering (`VehicleRenderer.sway`); tanks x2 Shards and 3 fuel per Shard (`FuelMath.SHARD_FUEL`); 56 computed engine sounds (`make_vehicle_sounds.py`, `VehicleSounds`, `LacrimaVehicle.engineSounds`). Details in docs/terraforming/edolas/VEHICLES.md.
Bug check: cars (Cart, Four-Wheel, Magic Mobile) were drawn upside down, fixed in `VehicleRenderer`; all 11 vehicles then looked at in the client with `FAIRYCRAFT_BENCH_VEHICLES=1`.
Not done: nobody has driven or heard them in a game client yet. Next: listen to every vehicle in game and tune `VOICES`. No merge or release.

# Twelve new monsters (magic/twelve-monsters)
Claude, 2027-01-02, asked for by Brad. Base main.

Done: Bone Piper, Bramble Stag, Cinder Wraith, Dust Djinn, Frost Moth, Hollow Mail, Lantern Lurker, Mana Leech, Powder Imp, Prism Spinner, Rune Sentry and Veil Strider. Kinds in `WildBeast.Kind`, their moves in `WildMoves`, their animations in `client/FoeMoves`, their art from `tools/art/quest_world/make_wild_foes.py`. They come under the same rules as the other wild monsters (`WildMobs`, `WildSpawns`, `EdolasMobs`, `WildFinds`), with eggs, loot, bestiary pages, `/quests` and hunts.
Left out: the End and the Nether. Numbers are first suggestions and nobody has played with them yet.
Tests: `FoeTests`, and see the PR. No merge or release.

# Spirit King quests for every school
Last agent: Claude • 2027-01-01 • `claude/project-thread-0v1ht2` • asked for by Evan

**Goal:** the stories that go through the Spirit World (`loke`, `x791`) can be finished by a mage of any school. First part of [the beta improvements plan](docs/magic/beta-improvements-plan.md), which also says who builds the rest (Codex and Gemini work on their own branches from `main`).

## Done
- Story battle portals work inside the Spirit World (`Arena.storyRefusal`); duels and the Cup still refuse mages there.
- `quest/SpiritQuests.java`: a mage whose next step is in the Spirit World crosses without Celestial magic or a key. `/drive` opens the gate and takes them home again, and chat offers it once per step. They bring no guests.
- A guest on their own story stays when their host leaves, and guests stay while the host is in a story battle.
- `three_months_in_one_day` is fought in its own arena (`quest_arenas/spirit_world_training_ground.json`, in the king's hall build); `Your Own Shadow` at the windmill hall.

## Next
- Pull request review. Merge and release need Evan's or Brad's yes.
- Then the quest flow, travel, movement speed and hidden bug parts of the plan.

## Decisions and open questions
- The training ground borrows the king's hall build. A build of its own would be nicer.

## How to run
- `./gradlew build`, `./gradlew :neoforge:runGameTestServer` (`SpiritQuestTests`). In a cloud session, point Maven Central at its Google mirror with an init script.

## Tests
- New GameTests: 6 of 6 pass, and all 6 fail on the old code.
- 2027-01-01 run: `./gradlew build` passes for both loaders with JUnit. Full GameTests 939 of 941 before the last test edit: the gate test here forgot to place the Herald (fixed, passes twice since), and `WarpTests.warpTakesYouToEdolasAndSpawnBringsYouBack`, which fails the same way on `main` in this cloud session.
- Nobody has played it in a game client yet.
## The wild's monsters come from quests (server/quest-spawns)
Claude, 2027-01-01, asked for by Brad. Stacked on server/no-vanilla-hostiles (#318), which is stacked on #313.
Done: `quest/WildSpawns.java` is the whole formula (reasons, chances, pace, which mob for which wanted drop); `WildMobs` only finds the ground. Takes back #313's dark-cave spawning. `/fc wild roam <percent>` turns roaming up without a quest (default 25). Lost Magic trials call theirs too (`LostSources.hunts`: kill_tag and bring_item steps); without that the Dragon and tome trials had nothing to hunt.
Evan (Jan 1 2027): all six go in, but a quarter of the usual monsters still roam without a quest (`Reason.ROAM` 25), so drops can be gathered. Edolas's own mobs (mites, husks) are unchanged here.
Not compiled locally (Maven hosts blocked). Next: read CI. No merge or release.

## No Minecraft monsters anywhere by themselves (server/no-vanilla-hostiles)
Claude, 2027-01-01, asked for by Brad. Stacked on magic/step-beta-overworld-mobs (#313, Evan's); nothing was pushed to that branch.
Done: `quest/VanillaMobs.java` replaces the check #313 had in WildMobs and adds what it missed: spawners, structures, sieges, raids, patrols, phantoms, wardens, and Edolas, whose six biomes still listed every Minecraft monster. Nether and End keep theirs; `/fc wild vanilla` switches them. Two small mixins on each loader (StructureMonstersMixin, VillageSiegeMixin).
Bug check (Jan 1): the Royal Army's two jobs to defeat 10 and 20 monsters in Edolas had only cave mites left to count, so Drained Husks now come anywhere for a player on such a job (`Factions.hunting`, `EdolasMobs`). The Sky Skiff's recipe takes 3 leather instead of 3 phantom membranes (Brad), since phantoms are gone.
Not compiled locally (Maven hosts blocked in the sandbox). Next: read CI. Old land keeps the monsters already saved in its structures. No merge or release.

## Beta improvements 1 — purple-net
Codex, 2027-01-01. Base c8051a2. Evan's beta request part 1.
After 3e61965 updated purple_net.json, FxPresets, KitShapes and palette tests. Keep borrowed shapes unchanged. VFX target 'the net’s edge exactly matches the AoE radius'.
19df89a palette applied. Alias checks added for Prismflare and Firestorm. Gradle socket blocked locally. 7d13d63 CI found stale orange perimeter expectation. Updated the mesh probe for violet perimeter and lavender glow. Kit 18 of 18 and targeted colours passed. Local full client tests blocked by Python version for wiki. Next verify new CI. Run ./gradlew build :neoforge:runGameTestServer and both loaders' runBenchClient tasks. No deployment.

Claude, 2027-01-01, asked by Evan: merged main (only this file conflicted) and changed `move07_purpleNetHoldsTargetsInside`, the one failing GameTest. It still expected the golden ring Evan chose on Dec 11; his Jan 1 request for a purple net replaces that.

# Quiet chat
Claude • 2027-01-01 • `server/quiet-chat` • asked for by Brad

**Goal:** the pack's own messages don't fill the chat.

## Done
- `QuietChat` / `QuietLog`: a system message that repeats one of the last 30 seconds replaces it and shows how often it came, "(×3)". One that only moves a count on ("2 of 5", "3/8") replaces the last one. Other amounts ("paid you 500 J", "paid you 300 J") stay separate.
- Left alone: what players write, the answer to a typed command, lines that arrive together, and everything while the chat is open. The log file keeps every line.
- `ChatQuietMixin` on both loaders; `QuietLogTest`.

## Checked
- Nothing in our code answers an ordinary chat line: the three `ChatEvent.RECEIVED` listeners only act for muted players, a Horologium guest and duel sign-ups.

## Next
- Brad is asked for an example of the lines they see. If one comes with every chat message, it is probably from another mod in the pack or its config.

# Nobody spawns on a roof (magic/npc-spawn-points)
Claude, 2027-01-02, asked for by Brad. Base main.

Done: `world/Ground` says what is ground and what is the top of a building, and every place that brings people or foes into the world asks it: quest foes and scenes, world events, wayfarers' robbers, treasure ambushes, lessons and trials, beasts and lords of the wild, town streets, Council knights, Faces, mountain teachers, royal soldiers and garrisons, Edolas's creatures, counterparts, city bosses, the Dread Engine's turrets and skiffs. Quest people an earlier version set on a roof come down by themselves (`QuestWorld.down`).
Checked and left: the fixed quest people of every landmark (none is on a house roof), and what staff placed.
For new spawns: use `Ground.open`, `nearest`, `settle` or `round`, never the height map alone. Tests: `GroundTests`.

# A physical entrance to the Spirit World
Claude • 2027-01-01 • `magic/spirit-world-entrance` • asked for by Brad

**Goal:** a place you walk to and through, open only to a certain quest line or to Celestial key magic.

## Done
- `world/spirit/SpiritEntrance`: the Gate of Keys. Who passes, the veil, raising it behind the Spirit's Grave, `/spiritworld entrance [set|clear]`, protection.
- `tools/art/spirit/entrance.py`: the build, `spirit/entrance.json`, the animated `star_veil` block (new, no item; Fabric needs its render layer set in `FabricClient`).
- Quest arrows for steps in the Spirit World point to the gate while you are in the Overworld (`Quests.where`).
- JUnit `SpiritEntranceTest`, GameTest `SpiritEntranceTests`.

## Open
- Not seen in a game yet: the veil's look, and how the walk meets the cliff behind the grave (checked against the landmark's data: the ground there is 25 to 26, the walk 26).
- Players without key magic still can't use the crafted Celestial Gate block alone. Say so if quest players should.

## Living Brightmarch — magic/brightmarch-living-world
Codex, Dec 30. Base 74e24b9. Build atlas and bestiary, town schedules and weather, civic influence, funding, homes and shops. Next wire into common, test both loaders and prepare rendered previews plus Gemini QA handoff. No deployment.

First implementation checkpoint. /atlas, /bestiary and /civic, plus LivingTowns and RegionalWeather. Shared hooks in ArcaneGuilds, ClientEvents, ClientPayloads, ModNetwork, Discoveries, QuestCommands and en_us. Next run compilation and quest tests, check economy and atlas layout. Keep draft. See docs/civic.md.

Checkpoint 2. Rail links respect junctions and hidden stops. Added refresh limits, pin and paging tests, fixture previews and docs/magic/brightmarch-gemini-qa.md. Java 21 direct common and changed GameTest compilation passed. Quest 132/132 and civic 3/3 passed. Gradle cache lock blocked sandbox Gradle. Next check CI, multiplayer economy and capture live screenshots. No deployment.

QA pass (Antigravity / Gemini, 2026-12-30, base `1f1e2556`, PR #309 draft).
- **Fixed defects + regression tests:**
  1. `Bestiary.java`: resolve kills through `QuestFoes.player(source.getEntity())` so pet and Celestial Spirit kills credit the owner (matching `QuestFoes.allowed` and `Quests.onDeath`). Added `BestiaryTests.petKillAndThreeKillsCreditOwnerAndUnlockDrops`.
  2. `AtlasPage.java`: bound the paging click region with `y < 248` so footer clicks do not scroll. Added footer-click assertion to `AtlasPageTest`.
  3. `Civic.java`: raycast `/civic house` and `/civic move` with `p.pick(5, 1, false)` (current eye position/rotation instead of previous tick's `0`). Added `CivicGameTests.homesteadOverflowRelistAndPatronage` (3 survival accounts A/B/C: deed 45k + single kit, free move, modified bread refused, 16 bread escrow + save/load snapshot, B/C simultaneous buy, full-inventory overflow + `/crate claim` twice, relist + stale lot retry, broken bed, member donate 25k & sponsor refusal).
  4. `LivingTowns.java`: reject `p.isCreative()` on merchant purchase confirmation to match `Civic.java`.
- **Verification (macOS, Java 21, `--offline`):**
  - On `1f1e2556`: CI `build` **green**, CI `load-test` **green**, CI `gametest` passed all Living Brightmarch tests (only unrelated warm-up timing flakes `warptakesyoutoedolasandspawnbringsyouback` and `warpbankthenthewardsthenthepadhome`); CI `bench (fabric)` and `bench (neoforge)` were still `in_progress` when checked.
  - Local after fixes: `:common:jar`, `:fabric:compileJava`, `:neoforge:compileJava`, `:common:checkCommonImports`, `:common:checkMagicLook`, `:common:test` (focused `CivicTest`, `BestiaryRulesTest`, `LivingTownsTest`, `AtlasPageTest`) **passed**; baseline full `:common:test` on `1f1e2556` **926/927 passed, 1 skipped** (`WikiTest` blocked locally by macOS `/usr/bin/python3` Xcode stub; Python 3.12 passes on CI).
  - Local `:neoforge:runGameTestServer` after fixes: **937/939 passed** — `publicMarketAndGuildTreasury`, `homesteadOverflowRelistAndPatronage`, `aKillDiscoversOnlyForTheHunter`, `petKillAndThreeKillsCreditOwnerAndUnlockDrops`, and `fullCommandListIsComplete` all passed; only unrelated failures `ashadowdragonslayermeltsintothedarkuntiltheyfight` and `warpbankthenthewardsthenthepadhome`.
- **Warm-up GameTest timing fix (2026-12-30):** CI `gametest` on `1293f614` failed only `warptakesyoutoedolasandspawnbringsyouback` because `WarpTests` (and twin `SkyBankTests.warpBankThenTheWardsThenThePadHome`) checked arrival after a hardcoded `EdolasSpawn.WARMUP_TICKS + 45` ticks (<1 s on uncapped `GameTestServer`), while `EdolasSpawn.tick` waits up to `PATIENCE = 300` ticks for async `Ahead` chunk loading. Updated both tests to wait via `succeedWhen` / `startSequence().thenWaitUntil(...)` (`timeoutTicks = 400` / `450`). Local verification: both `warptakesyoutoedolasandspawnbringsyouback` and `warpbankthenthewardsthenthepadhome` passed (`937/939`; unrelated `ashadowdragonslayermeltsintothedarkuntiltheyfight` and `aplacenobodyisneargetsonewarpnotmany` flaked in that run).
- **Not run locally / still open:** `:fabric:runBenchClient` and `:neoforge:runBenchClient` (DONE/budget files — awaiting CI completion), interactive 3-account live sessions on both loaders (offline seller restart across two real logins, real protected land bed placement, backpack-full overflow, Xaero vs non-Xaero pin rendering, 2 GUI scale scrolls, old-save region revisit, 6,000-tick weather visuals, town watch warnings & night closure), and real in-game PNG captures for scenarios 1–6 (only layout previews exist in `docs/magic/media/brightmarch/`). No merge, tag, release, or push to `main`.

PR #309 conflict follow-up. Kept the Brightmarch notes at the top so the squad quest handoff can append independently. Check the new run for the warp timing fix in d0e085a. No gameplay changes in this checkpoint.

## Item textures stop flickering — magic/item-texture-cleanup
Claude, 2027-01-01. Base 775f930. Brad's request.
- Done: 180 of 292 item models had boxes with faces in one plane, which flicker. `tools/art/settle.py` lifts the smaller box off the bigger one; `voxkit.export` runs it, and `--check` fails if any are left. Same fix by hand for two worn armour families, the backpack and the Royal Lance. Less grain on held items, Requip, Star Dress and the armour sets.
- Not done: nobody has looked at it in a game client. The sandbox can't reach the Maven hosts, so CI builds it.
- How to run: `python3 tools/art/voxel/build.py`, `python3 tools/art/armour/make_set_armour.py`, `python3 tools/art/settle.py --check`.

# /rtp lands on dry, open ground
Claude • 2026-12-29 • `server/rtp-surface` • asked for by Brad

**Goal:** `/rtp` never puts anyone in a cave, in the ground or in water, stays clear of every quest and safe land, shows none of FTB Essentials' own text, and counts down as "Warp wild".

`/rtp` belongs to FTB Essentials. We hook into its search (`FtbTravelCommandsMixin`, `FtbTeleporterMixin`); the rules are ours (`quest/RandomTeleport.java`).

## Done
- `promising`: skips sea, river and disallowed spots before any chunk loads; 6 chunks at most per search (it could load 100).
- `ground` / `surface`: from the sky down to firm natural ground; no water, ice, tree tops, ravines, thin crusts or blocks that hurt.
- `allows`: now also quest places set by staff, the Rift Gate, the rifts, the Sky Bank, spawn, and zones in every world.
- Nowhere safe: the player stays, reads why, and it doesn't count.
- FTB's chat lines are hidden; the countdown says "Warp wild".

- `./gradlew build`, `./gradlew :neoforge:runGameTestServer`
- `FtbTravelTests` only test anything with FTB Essentials and FTB Library added as `modLocalRuntime` by an init script (`-I`).
## Next
- Pull request is up for review. Merge, release and the live server each need Brad's or Evan's yes.


# The star signs in the Spirit World's sky
Claude • 2027-01-01 • `magic/spirit-sky-signs` • asked for by Brad

**Goal:** the signs are back in the sky, with a shader pack on too.

They were still there, but as thin faint lines in the sky pass, which shader packs replace with their own sky.

## Done
- `SpiritSigns` draws the twelve figures, their seals and the halo in the pass spells use (`LedgerEffects.world`), at 1.6 x the render distance: behind all land, never fogged. `SpiritSky` keeps the dome, nebula, stars and falling stars.
- `SkyChart`: each figure fills its twelfth of the sky. JUnit checks they don't touch.
- `tools/art/spirit/make_sky_signs.py`: one sheet with twelve seals, a star and a line.

## Open
- Not seen in a game: look with a shader pack (Iris) and without, on both loaders. If a pack still hides them, say which pack.
- The nebula and our small stars are still in the sky pass, so a shader pack shows its own stars instead.

## Beta improvements 2 — armour-left
Codex, 2027-01-01. Base c8051a2. Evan's beta request part 2.
Move GearSlots and GearPanel together. Reserve room next to the recipe book on wide screens, hide when occluded. Test widths and creative visibility.
474ce5a plan. Layout test 1/1. Changed mixins and GearSlotTests compiled. Close the recipe book on narrow screens. Gradle daemon socket blocked locally. Next verify CI and in-game behaviour. Run ./gradlew build :neoforge:runGameTestServer and both loaders' runBenchClient tasks. No deployment.

## Tests (2026-12-29)
- GameTests: 920 of 920 passed.
- With the real FTB Essentials 2101.1.9 and FTB Library 2101.1.41: its 8 tests passed on the final code. An earlier full run with them had 917 of 920: the two command-list tests, which always fail over FTB's own commands, and a fault in my own new test, since fixed.
- Real terrain (a throwaway check, not in the branch): 80 real `/rtp` landings on natural land with the final code, half under the Fiore map's rules, 0 bad: none in a cave, under anything, or in or beside water. 40 Nether landings on the version before were fine too. A search took about 0.3 s on average and 0.7 s at worst on land nobody had visited.
- JUnit: 902 of 904 passed, 1 skipped, 1 failed. `AutoBackupTest.aFileThatCantBeReadDoesNotStopTheBackup` needs to make a symbolic link, which Windows doesn't allow on this PC. Because of it `./gradlew build` ends red here, though both loaders' jars build.
- Not done: nobody has tried it by hand in a game client.

Reward checkpoint 2. /guild bonuses independently disables the two random delivery bonuses. One 10% cache / 5% satchel roll replaces overlapping 30% and 13% rolls. Guaranteed payouts and progression unchanged. Tests cover every bonus roll, missing-pet and chance rules, Ask/Auto/Off and personal switches. Direct Java 21 compile and guild + pet JUnit 16/16 passed. New GameTests compile and need CI. See docs/magic/mystery-egg.md and quest-world.md.

Evan asked for rarer eggs. Boss 0.5%, dungeon 2%, map 1%, vault 5%. Eligible misses now build luck at one quarter the previous rate. Four hours of server ticks between new offers. Existing offers and banked luck remain. Pet JUnit passed. Implemented. audit Tartaros story access through Ice Devil Slayer acceptance.

Tartaros access checked. The Hidden Island turn-in unlocks the Mirror Demon search, independent of the raid. Eligible students now get the spawn roll even with ineligible players online. Added /tartaros mirror and Survivor guidance. Step32Tests exercises quest turn-in through offer acceptance. Direct compilation, 113 quest and 12 Lost Magic unit tests passed. Live GameTest pending CI. Next add the player tracker command.

Added /quests toggle alongside the existing /quests status command. Shares the Quest Book and /guide hints setting. QuestPassTests now exercises both toggle directions and hidden progress. Java compilation and 113 quest unit tests passed. Next verify live GameTests and client visuals in CI.

CI follow-up. Documented all 13 missing command paths in docs/COMMANDS.md. Verified exact backtick matches locally. Next confirm fullCommandListIsComplete on the new CI run.

# The auction house, laid out like SkyBlock's (tweaks/auction-house)
Claude, 2027-01-02, asked for by Brad. Base main.

Done: `/ah` has the windows of Hypixel SkyBlock's auction house (`AuctionMenu.Screen`), and real auctions with bids next to fixed prices. See `docs/auction/README.md`. Old listings load as fixed-price ones.
Differs on purpose: no fees or tax, our own item types and mage-rank limits, Jewels go back at once when outbid, and everything shows until a type is picked.
Tests: see the PR. No merge or release.

# Spirit World: new trials, harder parkour, daily star tasks
Claude • 2027-01-01 • `magic/spirit-trials` • asked for by Brad

**Goal:** every interactive on the Zodiac Isles redone and unlike the others, parkour that is harder but fair, and daily tasks to train for.

## Done
- `StarTrial`: eight games with no Minecraft types. `ZodiacIsles` runs them and shows them to their player only. `StarTrialTest` plays each with a bot that moves like a player: all can be won, none by standing still.
- `tools/art/spirit/climbs.py` + `StarClimb`: twelve courses. No jump needs more than 93% of a sprinting jump from a standstill. `StarClimbTest` checks the built layout again.
- `StarTasks` + `StarTaskRules`: three tasks a day, `/spiritworld tasks`.
- Layout version 6: live servers re-place the isles. The old stepping stones are named as air in the templates so they go away.
- Keepers tell their rules once in the chat, then only over the hotbar.
- Best times have a new key (`zodiac_time_`): the old ones are from other games. A first time counts as a best for the daily task, so new players can do it.

## Open
- Nobody has played these in a game yet. Look at: the Scales' feel, the Archer's ring size, the Twins' rhythm, Capricorn's length.
- The garden's chores and the weekly training stay are as they were, but count for star tasks.
- Times to beat (`ZodiacRules.Kind`) and XP are first guesses.

## Quest reward safety follow-up to PR #299 (3cb3098)
Codex, 2026-12-29. Separate stacked branch magic/quest-reward-safety. Keep #299 untouched.
- Audit: 304 fixed quests and 30,738 distinct rotating IDs across 672 snapshots passed catalog validation, prerequisite traversal and same-reset lockout. No claim of full manual playthrough. Direct cached Java tests 113 quest, 14 crate, 10 pet, 6 guild passed. Gemini unavailable.
- Evan approved saving overflow, marking first-clear loot and offering one choice instead of both boxes. Preserve progression, XP and required unlocks.
- Plan: use the existing /crate claim queue and a saved per-player choice with clickable chat and /quests rewards. Update quest previews, command docs and regression tests. Next run CI and compare against #299 before review. No changes to main.


# The Edolas spawnpoint
Claude • 2027-01-01 • `magic/edolas-spawnpoint` • asked for by Brad

**Goal:** players arrive in Edolas on solid ground about 200 blocks from the Royal City.

## Done
- `/edolas spawnpoint set` (stand on the spot; refuses mid-air; keeps which way you face) and `/edolas spawnpoint city [blocks]` (finds open, dry, level ground that far outside the marked city, or from where you stand if none is marked). `/edolas arrival` still works.
- Arrivals and respawns go through `EdolasData.landing`: if the floor is gone or flooded, the nearest solid ground is used.

## Open
- On the server: run `/edolas spawnpoint city`, or stand on the spot and run `/edolas spawnpoint set`.

## Beta improvements 3 — quest-arrows
Codex, 2027-01-01. Base c8051a2. Evan's beta request part 3.
Gate QuestBook, JourneyHud and NPC hints. Add a saved arrow-only preference and test command sync.
6dd42ce plan. 124 quest tests passed. QuestPassTests compiled. Portals remain usable. Gradle daemon socket blocked locally. Next verify CI and in-game behaviour. Run ./gradlew build :neoforge:runGameTestServer and both loaders' runBenchClient tasks. No deployment.

Overflow checkpoint after 0a17206. Quest items, scrolls, caches, satchels and blueprint rewards use the existing saved /crate claim queue. Keep temporary staff setup rewards out of the regular save. Protect creative inventory insertion and partial claims. Direct compilation passed. Implemented. implement selection and first-clear labels.

Choice checkpoint after bbe3d21. Added /quests rewards, saved offers by quest ID, clickable buttons, login reminders and marked satchel preservation. Guild Board and Quest Book identify first-clear loot. Step49 now picks a satchel. New GameTests cover stale clicks, another player, replays and partial overflow in survival and creative. Direct Java 21 compilation passed. Next add catalog regression coverage, check CI and review reward display.

Audit checkpoint after 5ff3e24. QuestRewardAuditTest checks a week of board rotations, first-clear labels and reset behavior. QuestRewardTests seeds objective counters for each fixed quest and exercises actual server hand-in, flags and replay rejection without force. This does not test navigating to or fighting every objective. Direct quest JUnit 115/115 passed, GameTests compiled and await CI. Evan wants to keep all items and review a bigger progression redesign before changes. No reward rate or gear balance edits yet.

After 9a25367, protected the actual armour piece and GateSpoils boxes from inventory overflow. Added a full-bag cache GameTest. Reward frequency and the raid drop table are unchanged here. Run ./gradlew :common:test :neoforge:runGameTestServer. Direct Java 21 compile passed. Latest server tests and visual checks pending on branch CI. PR #299 at 3cb3098 passed its GameTests separately.

Evan approved the earned-gear plan and the show matchup pass. Fixed quest offers fall from 145 to 59, Epic or better from 73 to 8. Reduced ordinary board and chest drops. Boss, mini and monster hunt rolls 25%, 7.5%, 0.1% before repeat protection. First-clear XP, Jewels, quest flags and original items remain. Quest package 115 passed. Next two Dark Cube choices, boss sets by piece, five-win targeting, 38-school matchup checks. First experimental Crash increase overshot, smaller tuning under test.

After ad97dc9, added per-piece /quests target, five-clear guarantee, two saved Dark Cube choices, legacy loot recovery, boss pieces and shop restrictions. All 32 existing world sets retained. Show audit at docs/magic/balance/earned-gear-matchups.md. 38 schools, nine progression combinations, 28 configured edges. Local balance suite 9 passed, 1 skipped. Next verify full unit suite and CI. Checked branch separation from #299.

Claude, 2026-12-29. CI fix for PR #300. The build failed on SparringFighterTest: script_magic won 39.5% at Prestige I (floor 40%) because 3dfd918 lowered its PvP dials. Restored script_magic to 1.209 dealt and 0.9 taken, which measures 44.6%. The Crash and Sky Dragon Slayer changes stay. Regenerated the table in earned-gear-matchups.md. Corrected the S-rank reward line in quest-world.md and the boss armour line in README.md. The GameTests then ran for the first time here and one failed: StoryBattleTests aBossOutlastsBursts. Its test punch relied on a Hakobe cache filling the hand, which this branch removed, so the fist bonus applied. It now holds a stick, with the same limit. Local results 2026-12-29 (Windows): both loaders build, GameTests 914 of 914, JUnit 907 passed, 1 skipped, 1 failed (AutoBackupTest needs symlink rights on Windows, passes on GitHub). Next: read the new CI run. Client benches, visual review and the old-save and relog check are still open.

Codex after 2ef3a49. Kept the concurrent boss-test fix and restored base Script Magic settings. Added the tested early-prestige PvP adjustments only (Prestige I Script L50 reached 50.1%) and refreshed that column. Previous local config 908 JUnit passes, 1 skipped. Retesting combined tree. Next backpack quest and egg integration.

Backpack follow-up on #300, stacked on #299. Counts main-inventory and offhand packs, uses loose items first and updates live menu slots to prevent rollback. Stored eggs block both offers and claims without warming. BackpackRewardTests exercises full bags, reconnects, failed delivery, stale replay, open menus and Auto with an old offer. Java compilation passed, server cases await CI.

Codex chest follow-up. Physical finds now open a private take-only menu. Loot persists by player and chest location, including the separate Jewel claim. Old opened receipts remain spent. Map finds still pay on discovery, with overflow protection. Direct Java compilation and 118 quest unit tests passed. QuestPassTests now checks selective loot, full inventory, reopen, repeat clicks and a second visitor. Next verify GameTests and both clients in CI.

Codex wild loot. Updated all 21 generated tables and removed giant rerolls from WildBeast and WildVulcan. XP scaling and Wild Lord payouts remain. All 90 previous mob/item pairs verified against 879bbf2. Java 21 incremental compile and 119/119 quest unit tests passed. Run CI and check normal and giant drops in game. Quest pacing is draft only, pending Evan's review.

Exceed landing follow-up. NeoForge client logged two multiplayer.disconnect.flying kicks. Server tick hooks in both loaders let vanilla clear its floating counter during a timed Exceed descent with Slow Falling. No flight permission changes. Changed sources and Step312cTests compile with Java 21. Run step312c on CI and verify dismissal and mana loss over a long drop on a dedicated server with allow-flight=false. Still needs a live client check.

Gemini Helium (Medium) planning handoff is docs/magic/quest-pacing-draft.md. Draft only. Read the implementation section first. A is the four-stage Greenhollow pilot, B covers two daily hunts and C needs separate route approval. No quest behavior changed.

Gemini Helium (Medium) visual draft only. Read docs/magic/story-npc-visual-draft.md with docs/magic/story-visual-roster.md. Worksheet based on main 663a9ef, 97 residents and 119 story defeat objectives. No new skins or screenshots in this checkpoint. Review the six-person comparison set before broader implementation.

# Edolas leaves you alone until you give it a reason
Claude • 2027-01-01 • `magic/edolas-calm-mobs` • asked for by Brad

**Goal:** nothing in Edolas attacks a player by itself unless they are Wanted, have hit a soldier or one of Edolas's people, or are in a dark guild.

## Done
- `Wanted.provoked` / `Wanted.fairGame`: the one rule. Used by soldiers, guards, patrols, the captains, the Crimson Huntress, Lacrima Mites and Drained Husks. Whatever you strike still strikes back.
- New offence `ASSAULT_CITIZEN`: hitting a trader, a dealer, an Exceed or a villager in Edolas gives a star (at most one a minute, like the others). Traders can't be hurt, so this hooks `ATTACK_ENTITY` too.
- The captains used to attack anyone in their arena. Now they wait to be struck (a star, as for any soldier).
- The Dorma Anim raid is unchanged: its soldiers fight everyone in it.
- GameTests in `WantedTests` and `EdolasMobTests`.

## Next
- Vanilla monsters in Edolas are turned off by `server/no-vanilla-hostiles`, not here.
- Not built locally (loader sites blocked): CI is the check. Not seen in a client.

## Beta improvements 4 — overworld-mobs
994bd1e follow-up. Replaced 13 weekly hunts, Overworld defence attackers and the Face Warden. Keep End and Nether hunts. Existing weekly kill count carries over. 126 quest and 4 launch tests passed locally. Verify the new CI build.
Codex, 2027-01-01. Base c8051a2. Evan's beta request part 4.
Claude, 2027-01-01, asked by Evan. Merged main. SkyBankTests.protectedAndNoMonsters still expected a zombie to spawn at night away from the bank; it now uses a bandit there and checks that the zombie stays out. SkyBankTests and WildTests pass.
Replace hostile Overworld spawn tables and task targets. Preserve animals, other realms and loot with tests for each.
26cde3f plan. 19 tasks and 14 biome files changed. 126 quest tests passed and WildTests compiled. Keep vanilla terrain and animals, other dimensions, manual summons and custom spawners. Gradle daemon socket blocked locally. Next verify CI and in-game behaviour. Run ./gradlew build :neoforge:runGameTestServer and both loaders' runBenchClient tasks. No deployment.


Visual draft clarification. Full base-skin replacement pilot for guild_master only, original elder design specified in the draft, no upload needed. Keep the trial proctor unchanged.

# Boss health bars above the boss
Claude • 2027-01-01 • `magic/boss-bars-overhead` • asked for by Brad

**Goal:** a boss's health shows above its head, not across the top of the screen.

## Done
- `quest/OverheadBar`: an ordinary `ServerBossEvent` whose id names its boss. Used by the Edolas captains, the gate demons, the Dread Engine, wild lords, lost teachers' duels, and the bosses and champions of story battles and dungeons. A new boss only has to use it in place of `ServerBossEvent`.
- `magic/client/OverheadBars`: the screen's boss bar list hands these over and the world draws them: name and bar on a dark plate that stands on the head and grows upward. One size on the screen from 5 to 26 blocks, faint behind walls, and the vanilla name tag is left out while the bar shows the name. F1 hides them.
- Loader hooks: NeoForge events in `NeoClient`; Fabric `BossBarMixin`, `BossNameMixin`.
- Sizes and colours are in `OverheadBarRules`, with `OverheadBarRulesTest`; GameTest in `BossTests`.

## Left on the screen on purpose
Bars that aren't a boss's health: Wanted stars, Magic Reserves, a town's defence, the Jupiter cannon's charge, the cube climb's timer and duel event bets.

## Next
- Seen in the client bench on both loaders, without shaders: two captains side by side, near, far and close. That found two faults, both fixed: the bar could turn black (the game sorts see-through quads in a batch, so each layer is its own draw now), and clouds behind it painted over it (the plate writes its depth now).
- Still to look at: the same with shaders, and the Dread Engine.

## Milestones A, B, and C: Greenhollow expedition, daily remote reports, and `the_drum_below` branch
Antigravity • 2026-12-29 • Combined onto `magic/quest-flow-greenhollow` (and pushed to PR #300 `magic/quest-reward-safety` per Evan's request).

- **Milestone A:** Exact 3 directed links in `land_clover_hills.json` (`one_hill_too_many` → `the_missing_shepherd` → `the_drum_below` → `the_hill_stands_up`). Stage 1 starts at Sweeper; Stage 4 finishes at Sweeper.
- **Milestone B:** Explicit daily remote-report allowlist (`dailies/daily_monster_sweep` at 10/10 kills, `dailies/daily_big_game` at 4 Pack Wolves + Pack Leader miniboss). Attaches server-issued `reportPeriod` (`id@period`) and rejects missing/stale periods, replays, partial progress, and non-allowlisted dailies.
- **Milestone C:** Optional branch choice pre-start on `the_drum_below` (`horde` default 3-wave defense vs `seal` 3 guarded drum sites using the existing `Seal` scene and `minecraft:note_block` prop, zero terrain edits). Route saved under `log.routes` (separate from task array), locked once progress starts, cleared on completion/drop/reset, and party-isolated across `mine()`, `advance()`, `Seal.tick()`, `Hold.tick()`, and `complete()`. Grants the same 3 Beast Hides once and opens `the_hill_stands_up`.
- **Pre-existing quirk noted (left untouched):** `QuestRating.between(100, 101)` returns `0` so rating-100 side quests pay `0` XP.
- **PR #300 CI fix pass (2026-12-30):** Merged `origin/main` (`9775836d`, PRs #301–#307 including `BellwakeTests.soloPilotAndWard` wait fix), resolved `HANDOFF.md`, and updated `WildFindTests.everyRuinHasAChestForEveryone` to claim loot and Jewels from the private `FindMenu` opened by `FindChests.open` and assert empty reopen + single-claim + chest break protection for both players. Local verification (`--offline`, macOS): `:common:test` **914/915 passed, 1 skipped** (only failure: `WikiTest`, macOS `/usr/bin/python3` Xcode license stub; `tools/wiki/build_wiki.py` also needs Python 3.12); `:common:jar`, `:fabric:compileJava`, `:neoforge:compileJava` **passed**; `:neoforge:runGameTestServer` **934/935 passed** (`everyruinhasachestforeveryone` and `solopilotandward` passed; only failure: known timing flake `warpbankthenthewardsthenthepadhome` right after a 1641 ms Sky Bank build).
- **How to run:** `./gradlew build`, `./gradlew :neoforge:runGameTestServer` (`FtbTravelTests` only test anything with FTB Essentials and FTB Library added as `modLocalRuntime` by an init script `-I`).

# Edolas parkour: one line of messages, and falls that always count
Claude • 2027-01-01 • `magic/edolas-parkour-checkpoints` • asked for by Brad

**Goal:** the parkour never fills the chat, and anyone who misses the next block goes back to their checkpoint.

## Done
- `Parkour.say`: every message of a run goes on the line above the hotbar and replaces the one before. Before, the clock also wiped "Back to checkpoint 3." after two ticks.
- `ParkourCourse`: where each section may be stood on, from the `course` lists of `royal_city.json` and `parkour.json` (the second one is new, written by `make_parkour.py`). The course is recognised by its first checkpoint standing in the right place, so a pasted city works too.
- Bugs found on the way: short falls (under 6 blocks) left you standing on a roof or the street with the run still on; going back to the start pad announced a new run; falls hurt; crossing the start pad on a walk held you in a run; warping away kept it going.
- `ParkourCourseTest` runs both courses' lists; GameTest `missingTheNextBlockGoesBackWithoutAWordInChat`.

## Next
- Run the Spire Climb once in a client. Tunables: `PAD_EDGE`, `EDGE` in `ParkourCourse`; `DROP`, `STROLL`, `NOTICE_TICKS` in `ParkourRules`.

## Squad quest fixes — magic/squad-quest-fixes
Base 74e24b9. Scope is personal readiness, physical hand-ins, passive XP, conflicting drum scenes and Wild Lord map overflow. Implemented. run quest tests and multiplayer CI. No merge or release.

Implemented all five fixes. Physical turn-ins and staff overrides are personal. Other ready squad members retain normal validated shared completion. Removed passive helper XP. Greenhollow lookup, interaction, combat and credit distinguish routes. Wild Lord maps use saved overflow via /crate claim. Java 21 compilation of common and affected GameTests passed. Quest JUnit 124/124. Next verify CI GameTests, including simultaneous drum encounters and full inventory claims. No release or live-server changes.
