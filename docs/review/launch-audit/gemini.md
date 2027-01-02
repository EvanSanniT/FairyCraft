# FairyCraft Full Launch Audit — Gemini (1 of 3)

**Start commit:** `56f98bcf` on `main` (merge of PR #332, adding ten group features and the new Dragon Slayer forms). Open pull requests are excluded from this audit and are not counted as working.  
**Branch:** `audit/launch-gemini`  
**Audit mode:** Static code, data, docs, automated script checks, and existing in-repo screenshot inspection. **No interactive game client (`./gradlew :neoforge:runClient`) was played in this CLI environment**, so **zero findings are marked `PLAYED`**; every finding is marked `TESTED` (verified by a script I ran), `READ` (traced directly from player action to code/data), or `GUESS` (suspected risk that needs a live test).

## Status

| Part | Topic | Status |
|---|---|---|
| 1 | Launch, Packaging & Server Readiness | Done |
| 2 | First Hour, Onboarding & Tutorial | Done |
| 3 | Magic System, Moves & Balance | Done |
| 4 | Quests, Story & Narrative | Done |
| 5 | World, Brightmarch, Towns, Railway & Wilds | Done |
| 6 | Guilds, Wars, Land & Social | Done |
| 7 | Economy, Trading, Auctions, Crates & Store | Done |
| 8 | PvP, Duels, Tournaments & Law/Council | Done |
| 9 | Other Realms (Edolas, Spirit World, Dark Cube) | Done |
| 10 | Gear, Arsenal, Cosmetics & My Look | Done |
| 11 | Writing, Naming & Localization | Done |
| 12 | Visuals, Art, Textures, Models & UI | Done |
| 13 | Security, Exploits & Data Safety | Done |
| 14 | Performance & Scalability | Done |
| 15 | Five Player Persona Walkthroughs | Done |

---

## 1. The short answer

**Yes, after a short set of pre-opening fixes.**

FairyCraft is remarkably complete under the hood: 38 magic schools, 1,877 moves, 304 quests with zero broken NPC links, 176 sounds with full subtitles, strong crash-safe escrow on auctions, crates, duels, and wars, and a rich loop of towns, trains, guilds, laws, bosses, and realms.

Do **not** open publicly tomorrow until five risks are handled:
1. **Unverified live integrations:** the web store, Modded Votifier, and 50–200 player load have never run live, and CurseForge will reject the ZIP while three `overrides/mods` jars stay bundled.
2. **Backup safety window:** `AutoBackup` keeps `noSave = true` across the whole async zip, risking minutes of lost progress on a crash.
3. **Duplicate/broken spells:** 18 identical move groups exist, including Sky God Slayer's `Tempest Wall` acting as an ally-only heal.
4. **Abusable payouts:** `FriendHelp` pays half-Jewels on easy alt quests, and `GuildGoals` freezes member counts all week.
5. **Wrong docs and leftover names:** wrong warp rules in `server/README.md`, missing `G`/`J` keys in `PLAYER-GUIDE.md`, and canon/old names left in player-facing text.

---

## 2. Fix before opening

Ordered worst first. Every item here can break launch day, lose player trust or data, enable easy farming, or confuse players in their first hour.

1. **Test the web store, Modded Votifier, and backup/restore flow on a staging server before taking a dollar or opening the doors.** (`G-1`, `G-2`, **Size: Medium**)  
   Both `docs/crates/STORE.md` and `docs/crates/VOTING.md` explicitly state they have never been tested live. If a refund or vote delivery misfires on opening day, you lose trust immediately.
2. **Fix `AutoBackup` holding `noSave = true` for the entire async zip.** (`G-3`, **Size: Medium**)  
   While a huge pre-generated world (radius 8,000, ~1M chunks) is zipped in the background, Minecraft stops saving chunk and player edits across all levels until the zip completes. A crash mid-backup rolls back everyone's progress during those minutes.
3. **Resolve the CurseForge bundled-jar rejection before directing public players to CurseForge.** (`G-4`, **Size: Medium**)  
   `pack/mods.json` still lists 3 bundled jars (`fiorecast-1.8.8.jar`, `fioreliving-1.21.1-1.2.4.jar`, `jeweleconomy-1.21.1-1.3.1.jar`) that are all owned by Kojiko Network with `All Rights Reserved`. CurseForge rejects modpack ZIPs containing jars in `overrides/mods`; either publish them as separate projects or provide a clear Prism/manual installer link until approved.
4. **Fix `sky_gods_tempest_wall` and review the 18 identical duplicate move groups (37 moves).** (`G-5`, **Size: Medium**)  
   `sky_gods_tempest_wall` ("Tempest Wall") is an exact copy of `god_slayer_heal` (an ally-only tether heal), so players casting a wall get a heal instead. Seventeen other pairs/triples in Slayer and item schools are bit-for-bit identical in numbers, element, range, radius, form, and behavior.
5. **Fix the `FriendHelp` Jewel/XP farm loophole.** (`G-6`, **Size: Small**)  
   A veteran who helps an alt complete even one step of an easy quest gets 50% Jewel and 25% XP automatically when it finishes—with no difficulty scaling (`QuestRating.payShare`) and even if the veteran leaves immediately after that step.
6. **Check Dragon Slayer transformation performance with 4–6 players in a real game client.** (`G-7`, **Size: Small to Medium**)  
   PR #332's new Dragon Slayer forms (`docs/magic/dragon-slayer-forms.md`) draw 3,000–6,000 squares per transformed player while held and up to 14,000 during the start eruption—and have not been played live in a group fight or checked against frame-time budgets.
7. **Fix contradictory warp/key documentation and outdated starter tooltips.** (`G-8`, **Size: Small**)  
   `server/README.md` still says warps have a 3-second warmup, no cooldown, and a 60-second wait after 15 tries, while the real code and guidebook enforce a 1-second warmup, 5-second cooldown, and a **kick** after 10 tries in 45 seconds. `docs/PLAYER-GUIDE.md` omits `G` (change ammo) and `J` (Take me there). `School.java` tells Celestial Spirit starters to "Keep Leo & Aquarius keys in inventory" instead of drawing them from the Arsenal with `X`, and tells Guns Magic starters "Either focus."
8. **Make a clear pre-launch decision on Wayfarer's Lacrima (EULA) and keep `max-players` capped low on day one.** (`G-9`, **Size: Small**)  
   `Wayfarer's Lacrima` is sold for real-money Gems and grants +25% Mana regen and +50% faster healing between fights outside PvP—even though it shuts off in PvP, speeding up PvE progression is still a judgement call worth locking down before launch. Start with `max-players` at 20–50 and watch `/spark profiler` before scaling up.

---

## 3. Fix in the first week

Important polish, consistency, and balance fixes that should not block opening day once Section 2 is done:

1. **Unify old/canon names left in player-facing writing.** (`G-10`, `G-11`, `G-12`, **Size: Medium**)  
   Update `en_us.json`, `guidebook/en_us.json`, `quests/*.json`, `town_life/towns.json`, `QuestGen.java`, `docs/PLAYER-GUIDE.md`, and `fioreliving`'s description so players stop reading `Grimoire Heart`, `Naked Mummy`, `Eisenwald`, `Phantom Lord`, `Twilight Ogre`, `Oración Seis`, `Hakobe`, `Bellwake`, `Mermaid Heel`, `Fairy Tail`, and `Ice-Make` where original names belong.
2. **Fix `GuildGoals` mid-week member freeze.** (`G-13`, **Size: Small**)  
   A solo guild gets the exact same 200-monster / 20-quest / 5-event goal as a 5-person guild, and a 5-person guild that recruits 10 friends mid-week keeps the tiny tier until Monday UTC.
3. **Update the two quests with mismatched instructions/locations.** (`G-14`, **Size: Small**)  
   `daybreak/the_library_vault` asks for a "book and parchment" / "manuscript" when the task actually takes any plain `minecraft:book`. `oracion_seis/four_guild_alliance` promises a meeting at the "guild mansion" while sending the player to `worth_woodsea` ruins.
4. **Clarify town festival vs. gem-shop festival wording in `docs/PLAYER-GUIDE.md`.** (`G-15`, **Size: Small**)  
   Line 27 says festivals have "two games that pay" and line 112 says town festival games "pay no prizes." Clearly separate free world festivals from player-bought gem festivals.
5. **Clean up minor text polish in `en_us.json` and `Welcome.java`.** (`G-16`, `G-17`, **Size: Small**)  
   Replace the developer word `"UUID"` in `gem.arcaneguilds.cmd.unknown`, move the hardcoded English login line in `Welcome.java:77` into `en_us.json`, pick one spelling standard (US or UK) instead of mixing `armour`/`armor`, `colour`/`color`, `defence`/`defense`, and `harbour`/`harbor`, and trim stray leading/trailing/double spaces.
6. **Improve visual polish on reused demon faces, Zodiac Host nameplates, and the Bestiary placeholder.** (`G-18`, `G-19`, `G-20`, **Size: Medium**)  
   Give the Zodiac Hosts clearer nameplate contrast against their gold halos, replace the flat orange diamond placeholder in the Brightmarch Bestiary with the creature's icon or model, and refresh stale doc screenshots (`docs/crates/in-game.png`, `docs/magic/media/quests/start.jpg`).
7. **Rebalance `/civic furnish` and document `/civic sell`'s 12-item allowlist.** (`G-21`, **Size: Small**)  
   Paying 7,500–10,000 Jewels for 2 lanterns, 2 barrels, 12 blue carpets, and 1 flower pot feels wildly overpriced next to ordinary crafting and `/ah`.
8. **Double-check `Sky Labyrinth` chat spam and `Grand Entrances` ring height.** (`G-22`, **Size: Small**)  
   In `docs/magic/media/sky-labyrinth.jpg`, `"Your magic sleeps in this room."` appears twice in chat; in `grand-entrances.jpg`, the top-left blue ring intersects the player's chin/neck.
9. **Add the 4 missing story arcs (`Daphne`, `Key of the Starry Sky`, `Eclipse Celestial Spirits`, `Zero`)** once the quest flow work is ready. (Already drafted separately on another branch, not part of `56f98bcf`.)

---

## 4. What works well

- **Crash-safe economy and betting (`AuctionHouse`, `Crates`, `DuelEvents`, `Wars`, `Quests.give`):** `READ` — Auction House removes/charges/restores/pays atomically, inspects nested shulkers/bundles, and blocks player-bound crate keys via owner UUID. Crates roll and deduct on the server before animating so crashes cannot duplicate or eat keys. `DuelEvents` escrows every bet inside `LandData` from placement so restarts refund safely. `Quests.give` routes through `Crates.deliver`, safely sending full-inventory overflow to `/crate claim` instead of dropping valuables on the ground.
- **Strong anti-grief and anti-abuse design (`BountyRules`, `GuildLevels`, `KeyClash`, `server.properties.example`):** `READ` — `BountyRules` stops players from collecting bounties posted by themselves, their guild, **or** their party. `GuildLevels` gives zero combat power so big guilds don't stomp small ones in PvP. `KeyClash` automatically unbinds conflicting default keys once on first run and explains it in chat. `allow-flight=true` is pre-set so flying forms and vehicles don't falsely kick players.
- **Guidebook architecture and sound completeness:** `TESTED` — `guidebook/en_us.json` pulls numbers from a single `facts` block with zero missing or unused placeholders, and `sounds.json` has 176 entries with **0 missing subtitles** and **0 missing `.ogg` files**.
- **Quest integrity:** `TESTED` — All 304 quests across 55 files have unique IDs and **0 missing NPC references**.
- **Genuine visual highlights:** `READ` (via screenshots) — The 19 Requip 3D voxel armours, 50+ Celestial Spirits, Party Airship / Submarine / Dune Glider, Pandemonium gothic arena, Sky Labyrinth floating chambers, Guild Mark 24×24 drawing screen, Battle-Worn Cloak, Courier's Hat, Grand Entrances, and the 4 redesigned Dark Cube bosses (`Frost`, `Thorn`, `Plague`, `Necromancer`) look charming, original, and unmistakably distinct.
- **Brightmarch Atlas & Bestiary design:** `READ` (via screenshots) — Crisp, clean layout with schematic rail map, discovery count, squad/event pins, and unlockable tactics/loot odds.
- **"Catch your breath" combat pacing & `ReactionTracker`:** `READ` — Smart design preventing infinite spell-spam chains while keeping dodges, walls, shields, heals, and weapon arts free of breath cost, and rewarding cross-school combos and elemental reactions.

---

## 5. How to make the game better

Top 15 ideas ranked by **most fun for the least work**, naming what each builds on:

1. **Show actual mob icons or miniature 3D renders in the Bestiary** instead of the flat orange diamond placeholder — builds on `Bestiary.java` and `WildRenderers.java`.
2. **Unify the Field Journal palette (`bright-atlas.png`, `bright-bestiary.png`) with the Mage Record parchment palette** (or offer one cohesive theme across both) so the mod feels made by one studio — builds on `AtlasScreen.java` and `PlayerMenuScreen.java`.
3. **Add a solo/small-guild scaling step (`1–2` members) to `GuildGoals`** so a lone founder isn't handed a 5-player chore list — builds on `GuildGoals.java`.
4. **Refresh the 3 stale documentation screenshots** (`docs/crates/in-game.png`, `docs/magic/media/quests/start.jpg`, `docs/magic/media/spell-styles.jpg`) so players and reviewers don't see old canon names or outdated truncation — builds on `AutoBench.java` / `LookScenes.java`.
5. **Show a quick "How to swap Arsenal items (`X`)" reminder badge on the spell bar** for Holder and Take Over starters until they swap once — builds on `SpellHud.java` and `ClientEvents.java`.
6. **Add a readable dark-backing strip behind floating Zodiac Host and Sky Labyrinth door nameplates** so gold/yellow text never vanishes over bright sky or halos — builds on `SpiritWorld` and `SkyLabyrinth` renderers.
7. **Let players click a `"What's new / Today's goals"` button in `/guide`** linking to active World Events, the weekly bounty, active town festival, and next Rosehaven Cup countdown — builds on `Welcome.java`, `WeeklyBounty.java`, and `MagicCup.java`.
8. **Turn `/civic furnish` into a real cosmetic furniture crate or lower its price to ~1,000–2,000 J** (and add `fioreliving` decorative items to it) so buying a home feels rewarding — builds on `Civic.java` and `fioreliving`.
9. **Add a short "Compare my school" card in the school picker** showing 1-line strengths (range, AoE, defense, mobility, starter complexity) before signing — builds on `PlayerMenuScreen.java` and `School.java`.
10. **Give the remaining blocky Dark Cube demons (`Bomb`, `Storm`, `Soul-Eater`, `Winged`, `Many-Armed`, `Underworld King`) the same organic cel-shaded remodel** that `Frost`, `Thorn`, `Plague`, and `Necromancer` already got — builds on the existing boss model pipeline shown in `docs/review/newbosses.png`.
11. **Slightly scale up tiny silver-key animal spirits** (rabbit, lizard, bell) or add a gentle soft-glow halo under their feet so summoners can actually spot them in chaotic fights — builds on `SpiritFx.java`.
12. **Clean up `Scarf of Broken Scales` stages 4–5** so each sewn-on boss trophy reads as a recognizable claw, scale, or feather instead of noisy colored squares — builds on `growing-looks.jpg` model assets.
13. **Add a one-line "Why can't I dig here?" tip** when a player clicks a block in Brightmarch for the first time, pointing them toward the wilds beyond 4,500 blocks — builds on `QuestWorld` protection checks.
14. **Add a simple "Duels Today" / "Cup Next In" banner inside the city arena** using existing `MagicCup` timers so PvP-focused players immediately find active fights — builds on `MagicCup.java` and `DuelEvents.java`.
15. **Add a one-command `/fc launchcheck`** for staff that verifies web store URL set, backup interval sane, border set, Quest Village built, and no duplicate move definitions — builds on `AutoBackup.java`, `QuestCatalog`, and `MagicKits`.

---

## 6. Decisions to think about again

These are intentional choices already approved by Evan or Brad, so I am **not** calling them bugs—just flagging the real player-experience trade-offs worth double-checking after launch week:

1. **No block breaking anywhere inside Brightmarch (4,500-block radius):** Safe for the hub map, great against griefing, and treasure maps pop up automatically. The downside for survival-minded Minecraft players is a very long walk (or `/rtp` at 5,000+ blocks) before they can mine their first ore or build a dirt hut. Watch new-player chat on day one to see if `/rtp` feels easy enough to discover.
2. **Wayfarer's Lacrima sold for real-money Gems (`docs/crates/STORE.md:91`):** It goes dark in PvP and duels, which protects competitive fairness. Still, +25% Mana regen and +50% faster healing between fights clearly accelerate PvE farming, boss rematches, and leveling—some players will view that as pay-to-progress.
3. **25% roaming wild monsters and Slayer forms at Prestige III:** Keep an eye on whether solo players in the first 5 hours feel pressured by 25% wild spawns, and whether non-Slayers feel left out of big mid-game power spikes while Slayer forms sit at Prestige III and Dragon Slayers get both Exceeds and the brand-new PR #332 flame forms.
4. **Guild wars having no time limit (50 kills or surrender):** Great for dramatic rivalries, but two stubborn guilds with 1–2 online players each could stay locked in a forever-war where raiding pauses every time one logs off. A 7-day automatic stalemate timer might be worth revisiting if wars stall.
5. **High-density pixel-flame Slayer rule:** Packed pixel flames look awesome solo, but PR #332's 3,000–6,000 held / 14,000 eruption squares per player is heavy if several Dragon Slayers fight side by side on laptops or integrated graphics.
6. **Canonical Dark Guild / Place names vs. original names:** Earlier docs required canon names; later direction switched player-facing text to original names. Decide clearly once and for all which guild/realm names (`Edolas`, `Tartaros`, `Bellwake`, `Eisenwald`, `Phantom Lord`, `Grimoire Heart`, `Naked Mummy`, `Oración Seis`, `Twilight Ogre`, `Mermaid Heel`) are meant to be renamed vs. kept, so future writers stay consistent.

---

## 7. All findings by the 15 parts

Every finding includes a proof mark (`TESTED`, `READ`, or `GUESS`), what the player does, what happens, what should happen, file and line, and how to reproduce.

### Part 1 — Launch, Packaging & Server Readiness

- **G-1 (`READ`, Launch Blocker):** **Web store (`STORE.md`) and Modded Votifier (`VOTING.md`) have never been tested live.**  
  - *What happens:* Real players could pay for Gems or cast votes and experience failed delivery, wrong refund handling, or blocked port `8192`.  
  - *What should happen:* Both pipelines tested end-to-end (including a 100% coupon purchase, duplicate delivery idempotency, refund, and vote test) before opening.  
  - *Where:* `docs/crates/STORE.md:5`, `docs/crates/VOTING.md:5`.  
  - *Reproduce:* Follow Section 4 of `STORE.md` and Section 2 of `VOTING.md` on a staging server.

- **G-2 (`READ`, Launch Risk):** **`max-players` 200 and radius-8000 disk usage are unmeasured guesses.**  
  - *What happens:* `docs/LAUNCH.md` warns 200 players has never been tried and tells hosts to plan "10 GB or more" for pre-generated radius 8,000 (~1M chunks). Combined with `AutoBackup` `keep=4`, disk space on a standard host can fill up fast and crash the server.  
  - *What should happen:* Open in staged waves (20 → 50), measure actual world size after pre-gen, and verify `4 × zip_size` fits under host disk quota.  
  - *Where:* `docs/LAUNCH.md:21`, `docs/LAUNCH.md:36-45`.  
  - *Reproduce:* Run chunk pre-generation to radius 8,000 and check folder size plus 1 backup zip size.

- **G-3 (`READ`, Data-Loss Risk):** **`AutoBackup` disables world saving (`l.noSave = true`) for the entire async zip.**  
  - *What happens:* `AutoBackup.start` runs `server.saveEverything(true, true, true)`, sets `noSave = true` on every level, and then zips the entire world folder asynchronously on a worker thread. Saving is only re-enabled inside `finish(...)` once the entire zip and pruning finish. On a multi-GB world, any server crash or OOM kill during that zip loses every minute of player progress made while zipping.  
  - *What should happen:* Either pause saving only briefly during snapshot/copy of region files (or use incremental/hardlink backups on Linux hosts), or warn clearly and keep backups frequent on smaller worlds.  
  - *Where:* `common/src/main/java/com/arcaneguilds/moderation/AutoBackup.java:120-121`, `AutoBackup.java:131-142`, `AutoBackup.java:151-153`.  
  - *Reproduce:* Run a backup on a large world and check the elapsed time between `"Backing up the world."` and `"Backup done."`.

- **G-4 (`TESTED`, Packaging Blocker):** **Three bundled jars block CurseForge modpack uploads.**  
  - *What happens:* `pack/mods.json` bundles `fiorecast-1.8.8.jar`, `fioreliving-1.21.1-1.2.4.jar`, and `jeweleconomy-1.21.1-1.3.1.jar` inside `overrides/mods`. All three list `authors="Kojiko Network"` and `license="All Rights Reserved"` (no third-party license violation found). CurseForge automatically rejects modpack ZIPs that contain jars in `overrides/mods`.  
  - *What should happen:* Host those three mods on CurseForge/Modrinth as proper dependencies, or direct launch-day players to an approved manual/Prism pack link instead.  
  - *Where:* `pack/mods.json:197-213`, `docs/LAUNCH.md:26-32`. (Note: local workspace also contains untracked older jars `fiorecast-1.8.4.jar` and `fioreliving-1.21.1-1.2.1.jar`—make sure the pack builder only copies the versions in `pack/mods.json`!)  
  - *Reproduce:* Inspect `pack/mods.json` `"bundled"` array and attempt CurseForge upload.

- **G-8 (`READ`, High Confusion):** **`server/README.md` gives completely wrong warp rules.**  
  - *What happens:* `server/README.md` tells admins/players that `/warp edolas` has a 3-second warmup, no cooldown between warps, and triggers a 60-second wait after 15 tries in a minute. In reality, `WarpLimiter` and `WarpRules` enforce a **1-second warmup**, **5-second cooldown**, warning at 7 tries, and a **player kick** at 10 tries in 45 seconds (matching `guidebook/en_us.json:144` and `docs/COMMANDS.md:425-428`).  
  - *What should happen:* Update `server/README.md` to match the real rules.  
  - *Where:* `server/README.md:64-66` vs. `common/src/main/java/com/arcaneguilds/world/edolas/warp/WarpLimiter.java:13`, `WarpRules.java:24-26`.  
  - *Reproduce:* Compare `server/README.md:64-66` against running `/warp` rapidly 10 times.

### Part 2 — First Hour, Onboarding & Tutorial

- **G-23 (`READ`, Confusion):** **`docs/PLAYER-GUIDE.md` omits `G` (change ammo) and `J` (Take me there).**  
  - *What happens:* New players reading the external Player Guide keys table learn `R`, `C`, `Z`, `K`, `V`, `X`, `H`, `B`, and Shift+scroll, but never see `G` (`change_ammo`) or `J` (`ride` / Take me there).  
  - *What should happen:* Add both `G` and `J` to the Keys table so it matches `ClientEvents.java` and the in-game Guidebook.  
  - *Where:* `docs/PLAYER-GUIDE.md:34-45` vs. `common/src/main/java/com/arcaneguilds/magic/client/ClientEvents.java:28`, `ClientEvents.java:36`.  
  - *Reproduce:* Read the Keys table in `docs/PLAYER-GUIDE.md`.

- **G-24 (`READ`, Outdated Help):** **Starter school descriptions in `School.java` give outdated instructions.**  
  - *What happens:* `CELESTIAL_SPIRIT` tells players `"Keep Leo & Aquarius keys in inventory"` even though keys are drawn from the Arsenal via `X` (and `ClientEvents.java:50-53` checks offhand/drawn key, not loose inventory). `GUNS_MAGIC` begins with `"Either focus."`—confusing jargon for a brand-new player. `GRAVITY_SWORD` says `"Hold Archenemy."` (canon weapon name, outdated phrasing).  
  - *What should happen:* Update those descriptions to explain Arsenal draw (`X`) and plain player language.  
  - *Where:* `common/src/main/java/com/arcaneguilds/magic/School.java:65`, `School.java:83`, `School.java:118`.  
  - *Reproduce:* Inspect the school picker text for Celestial Spirit, Guns Magic, and Gravity Sword.

- **G-25 (`READ`, Minor):** **`Welcome.java` hardcodes the English join message instead of using `en_us.json`.**  
  - *What happens:* Players see `"Welcome to FairyCraft! Type /guide to get started."` directly from Java instead of a translatable lang key.  
  - *What should happen:* Move it into `en_us.json` alongside the rest of the join text.  
  - *Where:* `common/src/main/java/com/arcaneguilds/core/launch/Welcome.java:77`.  
  - *Reproduce:* Log into the server and inspect `Welcome.java:77`.

- **G-26 (`READ`, Minor):** **Comment mismatch on `DODGE` vs `RUSH` key in `ClientEvents.java`.**  
  - *What happens:* Line 37's comment says `DODGE` (`Z`) `"fires the Exceed's tap while carried"`, while line 40 introduces `RUSH` (`B`) as `"a rush for the Exceed that carries you"`. Not a player-visible bug if `RUSH` works, but confusing for maintainers and worth confirming in-game which key fires the Exceed tap.  
  - *Where:* `common/src/main/java/com/arcaneguilds/magic/client/ClientEvents.java:37-40`.  
  - *Reproduce:* Check `ClientEvents.java:37-40` and test pressing `Z` and `B` while carried by an Exceed.

### Part 3 — Magic System, Moves & Balance

- **G-5 (`TESTED`, High — Broken Spell + Content Quality):** **18 groups of identical duplicate moves (37 moves), including a wall that is actually a heal.**  
  - *What happens:* Scanning all 1,877 move JSONs finds 18 groups where 2–3 moves inside the same school share the **exact same** element, damage, cost, cooldown, range, radius, form, and behavior JSON:
    - **Worst:** `sky_god_slayer`: **`sky_gods_tempest_wall`** ("Tempest Wall") is identical to **`god_slayer_heal`** (`ally_only` tether heal — NOT a wall!).
    - **3-way duplicate:** `iron_dragons_lance`, `iron_dragons_sword`, `iron_shadow_dragons_shade_lance`.
    - **Other duplicates (16 groups):** `armor` / `troia`; `black_lightning_ball` / `lightning_gods_charged_particle_cannon`; `fire_dragons_claw` / `lightning_flame_dragons_thunder_fist`; `fire_dragons_roar` / `lightning_flame_dragons_roar`; `fire_gods_black_claw` / `fire_gods_scythe`; `glittering_ice` / `ice_devils_zeroth_destruction_bow`; `heavenly_gods_dance` / `sky_gods_dark_breeze`; `holy_nova` / `white_dragons_brilliance`; `iron_dragons_club` / `iron_shadow_dragons_club`; `iron_dragons_roar` / `iron_shadow_dragons_roar`; `item_ice_devil_slayer_banishment_frost` / `item_ice_devil_slayer_frostbound_exorcism`; `item_lightning_dragon_slayer_conductors_pounce` / `item_lightning_dragon_slayer_surgeclaw_reversal`; `lightning_gods_armour` / `lightning_gods_static_ward`; `poison_dragons_scale` / `poison_dragons_spiral_jaw`; `poison_dragons_twin_wings` / `poison_mist`; `shadow_dragons_roar` / `white_shadow_dragons_rough_silk`.
  - *What should happen:* Fix `sky_gods_tempest_wall` to be an actual wind wall, and differentiate the other duplicate pairs (or clearly mark dual-form equivalents if intentional).  
  - *Where:* `common/src/main/resources/data/arcaneguilds/magic/moves/*.json` (specifically `sky_gods_tempest_wall.json` vs. `god_slayer_heal.json`).  
  - *Reproduce:* Compare move JSON fields across all files in `data/arcaneguilds/magic/moves/`.

- **G-27 (`READ`, Minor Doc Gap):** **`docs/PLAYER-GUIDE.md` omits Prestige III power-ups and Star Dress.**  
  - *What happens:* Line 131 mentions Prestige I full forms and Prestige II movement forms, never telling players that Dragon/God/Devil power-ups and Star Dress unlock at Prestige III. (The in-game Guidebook `guidebook/en_us.json:433` does explain this.)  
  - *What should happen:* Add the Prestige III line to `docs/PLAYER-GUIDE.md`.  
  - *Where:* `docs/PLAYER-GUIDE.md:131`.  
  - *Reproduce:* Read the Ranks & Prestige section of `docs/PLAYER-GUIDE.md`.

- **G-28 (`READ`, Verified Non-Issue Note):** **`fire_dragon_king_mode.json` has no `prestige` field, but IS locked safely behind `"locked": "phase4"`.**  
  - *Note:* Checked before reporting—`PowerUps.java:101-104` blocks it until Phase 4. Remember to add `"prestige": 3` when unlocking it later!  
  - *Where:* `common/src/main/resources/data/arcaneguilds/magic/powerups/fire_dragon_king_mode.json:7-16`, `common/src/main/java/com/arcaneguilds/magic/PowerUps.java:101-104`.

- **G-29 (`READ`, Minor):** **849 move JSONs still store canon character names under `source.character`.**  
  - *What happens:* Not read by current Java UI (`0` hits in Java), so players don't see them today—good!—but left behind as internal metadata (`Lisanna Strauss`: 135, `Erza Scarlet`: 64, `Cana Alberona`: 55, `Mirajane Strauss`: 42, `Lucy Heartfilia`: 36, `Macao Conbolt`, etc.). Worth keeping clean so future UI tooltips don't accidentally display them.  
  - *Where:* `common/src/main/resources/data/arcaneguilds/magic/moves/fire_pillar.json:31-34` (and 848 sibling files).  
  - *Reproduce:* Scan `source.character` across `data/arcaneguilds/magic/moves/*.json`.

### Part 4 — Quests, Story & Narrative

- **G-14 (`TESTED`, Moderate — Misleading Quest Text):** **Two story quests contradict their actual task or location.**  
  - *What happens:*
    1. `daybreak/the_library_vault`: summary asks for a `"book and parchment"` and start text says `"grab the manuscript"`, yet the task collects `1 minecraft:book` labeled `"Recover the Daybreak manuscript"` (parchment does not exist, and players won't know a plain vanilla book counts).
    2. `oracion_seis/four_guild_alliance`: summary says `"Join the alliance meeting at the guild mansion"`, yet the defeat task spawns Alliance Challengers at `worth_woodsea` (forest ruins, no mansion).
  - *What should happen:* Clarify the book task text and align the mansion/ruins description.  
  - *Where:* `common/src/main/resources/data/arcaneguilds/quests/daybreak.json` (`the_library_vault`), `common/src/main/resources/data/arcaneguilds/quests/oracion_seis.json` (`four_guild_alliance`).  
  - *Reproduce:* Open both quest JSON files and read `summary`, `start`, and `tasks`.

- **G-30 (`TESTED`, Verified Good):** **No Brightmarch story quest asks players to mine or dig terrain.**  
  - *What happens:* Scanned all 304 quests for `collect`/`mine`/`break`/`place` block objectives involving ore/stone/logs/ice/dirt/etc.; **0** found. All `"break"` matches in story quest text refer to breaking lacrima/runes or figurative language ("break past the fire elementalist").  
  - *Where:* `common/src/main/resources/data/arcaneguilds/quests/*.json`.

- **G-31 (`READ`, Content Gap):** **Four notable show arcs are absent from the 15 story chapters on `56f98bcf`.**  
  - *What happens:* Fans of the show reach the end of the Dark Cube without seeing Daphne, Key of the Starry Sky, Eclipse Celestial Spirits, or Zero. (These are being worked on separately on another branch, not merged into `56f98bcf`.)  
  - *Where:* `common/src/main/resources/data/arcaneguilds/quests/*.json`.

### Part 5 — World, Brightmarch, Towns, Railway & Wilds

- **G-21 (`READ`, Economy/Balance Feel):** **`/civic furnish` charges 7,500–10,000 Jewels for trivial vanilla blocks.**  
  - *What happens:* Running `/civic furnish` deducts 7,500 J (sponsored region) or 10,000 J (unsponsored) and gives only `2 lanterns, 2 barrels, 12 blue carpets, and 1 flower pot`.  
  - *What should happen:* Either lower the price sharply or include actual decorative guild furniture items from `fioreliving`.  
  - *Where:* `common/src/main/java/com/arcaneguilds/civic/Civic.java:150-162`.  
  - *Reproduce:* Buy a deed with `/civic house` and run `/civic furnish`.

- **G-32 (`READ`, Minor Restriction):** **`/civic sell` allows only 12 plain vanilla items.**  
  - *What happens:* Players trying to sell anything outside `bread, cooked_beef, oak_log, stone, glass, white_wool, leather, iron_ingot, wheat, paper, arrow, brick` at their homestead stall are refused—even though `/ah sell` allows almost everything.  
  - *What should happen:* Explain the difference clearly in `/civic` help text (homestead stalls = everyday basics, `/ah` = rare gear and magic items).  
  - *Where:* `common/src/main/java/com/arcaneguilds/civic/Civic.java:38-39`, `Civic.java:165-168`.  
  - *Reproduce:* Hold a non-listed item near your homestead bed and run `/civic sell 500`.

### Part 6 — Guilds, Wars, Land & Social

- **G-6 (`READ`, Exploit / Economy Abuse):** **`FriendHelp` lets veterans farm 50% Jewel / 25% XP off alts on trivial quests with no difficulty scaling.**  
  - *What happens:* If a veteran who already finished a quest stands beside an alt/friend when even **one** step completes, they receive `50%` of the quest's Jewel and `25%` of its XP when it finishes—`"wherever they are by then"`—with no `QuestRating.payShare` penalty. (Capped at 10 times/day, which can still yield ~250,000 J/day for minimal effort.)  
  - *What should happen:* Scale `FriendHelp` payouts by quest difficulty or require being near for the final step (and keep the daily cap).  
  - *Where:* `common/src/main/java/com/arcaneguilds/quest/FriendHelp.java:21-28`, `FriendHelp.java:37`, `FriendHelp.java:77-82`.  
  - *Reproduce:* Have a veteran join an alt's party, stand beside them for step 1 of a starter/side quest, leave to spawn, and finish the quest on the alt.

- **G-13 (`READ`, Unfair Scaling):** **`GuildGoals` freezes member count at UTC week start with a `1–5` minimum tier.**  
  - *What happens:* `Goal.need(members)` computes `Math.clamp((members + 4) / 5, 1, 6)`. A solo guild (`1` member) has to kill 200 monsters, finish 20 quests, and attend 5 events—the same as a 5-member guild (40 monsters each). Worse, a guild that starts Monday with 2 members and recruits 10 friends on Tuesday keeps the tiny 1–5 tier all week.  
  - *What should happen:* Add a gentler 1–2 member tier or smoothly scale with member count (and optionally recalculate weekly target on major roster jumps).  
  - *Where:* `common/src/main/java/com/arcaneguilds/guild/GuildGoals.java:45-48`, `GuildGoals.java:146-152`.  
  - *Reproduce:* Create a 1-person guild and run `/guild goals`; compare with a 5-person guild.

### Part 7 — Economy, Trading, Auctions, Crates & Store

- **G-9 (`READ`, EULA / PR Risk):** **`Wayfarer's Lacrima` gives real-money PvE combat/regen boosts.**  
  - *What happens:* Bought with real-money Gems, it grants night vision, slower hunger, softer fall, longer breath, **+25% Mana regen**, and **+50% faster healing between fights**. It turns dark during PvP/duels, which protects fair duels, but it still speeds up PvE boss grinding, dungeon runs, and leveling.  
  - *What should happen:* Evan should make a clear, written launch-day call: keep it as-is (explaining the PvP-off rule clearly), or strip the +25% Mana regen / +50% heal boost to keep `/shop` 100% convenience & cosmetics.  
  - *Where:* `docs/crates/STORE.md:90-91`, `common/src/main/resources/assets/arcaneguilds/guidebook/en_us.json:947`.  
  - *Reproduce:* Read `/shop` and `docs/crates/STORE.md:91`.

- **G-15 (`READ`, Contradictory Guide Text):** **Town festival vs. gem-shop festival wording clashes in `docs/PLAYER-GUIDE.md`.**  
  - *What happens:* Line 27 says *"Festivals have free food and two games that pay"*, while line 112 says *"Town festival: 15 minutes in one of Brightmarch's towns, for everyone. Its games pay no prizes."* A reader cannot immediately tell that line 112 is referring to the *player-bought gem-shop festival* rather than the automatic world event.  
  - *What should happen:* Label line 112 explicitly as *"Gem-shop town festival (bought with Gems)"*.  
  - *Where:* `docs/PLAYER-GUIDE.md:27` vs. `docs/PLAYER-GUIDE.md:112`.  
  - *Reproduce:* Read both lines of `docs/PLAYER-GUIDE.md`.

### Part 8 — PvP, Duels, Tournaments & Law/Council

- **G-33 (`READ`, Minor Clarity):** **Duel events accept plain chat `"event join"` instead of a slash command.**  
  - *What happens:* When staff open a sign-up sheet, players type `event join` in public chat (no `/`). That works, as documented in `DuelEvents.java:49` and `guidebook/en_us.json:1171`, though players familiar with `/cup join` or `/duel` may try `/event join` and get an unknown command error. Consider aliasing `/event join` as well.  
  - *Where:* `common/src/main/java/com/arcaneguilds/land/DuelEvents.java:49`, `common/src/main/resources/assets/arcaneguilds/guidebook/en_us.json:1171`.  
  - *Reproduce:* Check `guidebook/en_us.json:1171`.

- **G-34 (`READ`, Verified Good):** **Law, Magic Council, Duels, and Wars rules match the Guidebook.**  
  - *Note:* Checked `LawRules.java` directly against `guidebook/en_us.json:1223-1285`: crime prices (`4,000` / `25,000` / `120,000` / `16,000` / `20,000` / `200,000` / `320,000`), stars (`20k`–`1.2M`), `KNIGHT_FINE` (`25%`), `HIRED` (`160,000`), `NEW_LEVEL` (`20`), and reputation ranks all match cleanly. `Council.java:74,86` cleanly enforces one side only (guild **or** Magic Council, never both).  
  - *Where:* `common/src/main/java/com/arcaneguilds/law/LawRules.java:12-50`, `LawRules.java:82-128`, `Council.java:74-87`.

### Part 9 — Other Realms (Edolas, Spirit World, Dark Cube)

- **G-22 (`READ`, Minor Polish):** **`Sky Labyrinth` spams `"Your magic sleeps in this room."` twice in chat.**  
  - *What happens:* Visible in `docs/magic/media/sky-labyrinth.jpg` bottom-left panel: entering a non-magic room logs the exact same message twice back-to-back. Also in top-left of the same image, the yellow/red floating door labels sit against bright stone and sky with low contrast.  
  - *What should happen:* Deduplicate the room-entry notice and add subtle backing contrast to door labels.  
  - *Where:* `docs/magic/media/sky-labyrinth.jpg` (top-left and bottom-left panels).  
  - *Reproduce:* Enter a non-magic room in `/labyrinth` and inspect chat and door text.

- **G-35 (`READ`, Verification Needed):** **`docs/edolas/COMMANDS.md` and `docs/COMMANDS.md` overlap.**  
  - *What happens:* `server/README.md:60` links to `docs/edolas/COMMANDS.md` (exists, 11.7 KB), while `docs/COMMANDS.md` also documents Edolas commands at lines 403–570. Two command lists risk drifting out of sync (as already happened with `server/README.md` warp timers).  
  - *Where:* `server/README.md:60`, `docs/edolas/COMMANDS.md`, `docs/COMMANDS.md:403-570`.

### Part 10 — Gear, Arsenal, Cosmetics & My Look

- **G-36 (`READ`, Minor Visual Polish):** **Stale `docs/crates/in-game.png` still shows old canon cosmetic names.**  
  - *What happens:* `docs/crates/in-game.png` displays `"Laxus's Sound Pod"`, `"Happy's Bundle"`, `"Juvia's Rain Doll"`, `"Loke's Sunglasses"`, `"Gray's Necklace"`, `"Lucy's Key Ring"`, `"Mavis's Wing Ornaments"`, and `"Mato's Pumpkin Head"`. **Verified in code:** `ShowPieces.java:25-39` already renamed them to original names (`Humming Headphones`, `Angler's Bundle`, `Rain Charm`, `Sunflare Shades`, `Frostbite Pendant`, `Stargazer's Key Ring`, `Petal Wing Clips`, `Harvest Pumpkin Head`, except `"Gale-Force Reading Glasses"` at line 32). Refresh the screenshot so nobody thinks old names are still live!  
  - *Where:* `docs/crates/in-game.png` vs. `common/src/main/java/com/arcaneguilds/magic/cosmetic/ShowPieces.java:25-39`.  
  - *Reproduce:* Compare `docs/crates/in-game.png` bottom-right panel with `ShowPieces.java:31-39`.

### Part 11 — Writing, Naming & Localization

- **G-10 (`TESTED`, Naming Consistency):** **Canon/old guild, place, and magic names still appear in player-facing text.**  
  - *What happens:* Even though the project moved player-facing text to original names (Brightmarch, Rosehaven, Kingsbloom, Frostforge, etc.), many live files still display old/canon names:
    - `guidebook/en_us.json`: `Grimoire Heart` (lines 763, 769, 774, 776), `Naked Mummy` (lines 765, 767, 770, 772), `Eisenwald` (lines 506, 761–771, 786), `Hakobe` (line 506), `Phantom Lord` (lines 506, 511), `Mermaid Heel` (lines 910, 999), `Bellwake` (lines 153, 837, 910, 998), `Edolas` (multiple), `Dark Cube` mixed with `/tartaros`.
    - `en_us.json`: `Ice-Make` (32×), `Edolas` (12×), `Phantom Lord` (4×), `Bellwake` (3×), `Tartaros` (2×), `Fairy Tail` (2×), `Eisenwald` (2×), `Hakobe` (1×), `Mermaid Heel` (line 1661).
    - `quests/*.json`: `Eisenwald` (4×), `Phantom Lord` (3×), `Twilight Ogre` (3×), `Oración Seis` (`oracion_seis.json:2`), `Fairy Tail` (`battle_of_fairy_tail.json` `lightning_heir` summary), `Bellwake` (`how_it_works.json` `dress_for_the_job` done text).
    - `town_life/towns.json:4,6` and `QuestGen.java:213`: `"Naked Mummy"` and `"Grimoire Heart"`.
    - `pack/mods.json:25,201,206` and `fioreliving-1.21.1-1.2.4.jar` description: `"Magnolia"`, `"Fiore"`.
    - `docs/PLAYER-GUIDE.md:76,80,82`: `"Bellwake"`, `"Hakobe"`, `"Eisenwald"`, `"Phantom Lord"`.
  - *What should happen:* Decide the final glossary (which names stay vs. rename), then run one clean sweep across all player-facing text and `fioreliving` metadata.  
  - *Where:* Files and lines listed above.  
  - *Reproduce:* Search those terms in `common/src/main/resources/` and `docs/`.

- **G-16 (`TESTED`, Polish):** **Developer word `"UUID"` appears in player-facing error text.**  
  - *What happens:* `gem.arcaneguilds.cmd.unknown` says `"Nobody called %s has been on this server. Use their account id (UUID) instead."`  
  - *What should happen:* Reword cleanly for ordinary players (staff-only detail shouldn't use raw `"UUID"` jargon in a general message).  
  - *Where:* `common/src/main/resources/assets/arcaneguilds/lang/en_us.json` (`gem.arcaneguilds.cmd.unknown`).

- **G-17 (`TESTED`, Polish):** **Mixed British/American spelling and minor spacing glitches in `en_us.json` and `guidebook/en_us.json`.**  
  - *What happens:* `en_us.json` mixes `armour` (34) vs. `armor` (18), `colour` (5) vs. `color` (3), `defence` (1) vs. `defense` (12), and `harbour` (2) vs. `harbor` (1). Guidebook consistently uses British (`armour` 30/0, `colour` 7/0, `harbour` 2/0) except `defense` (0/6). Also 14 keys in `en_us.json` have stray leading, trailing, or double spaces (`message.arcaneguilds.guild.list_entry`, `message.arcaneguilds.defense.offer`, `armour.arcaneguilds.heading`, `duelevent.arcaneguilds.*`, `civic.arcaneguilds.*`).  
  - *What should happen:* Standardize on one spelling dialect and trim stray spaces.  
  - *Where:* `common/src/main/resources/assets/arcaneguilds/lang/en_us.json`, `guidebook/en_us.json`.

### Part 12 — Visuals, Art, Textures, Models & UI

All findings below are based on **directly viewing the PNG/JPG screenshots inside `docs/review/` and `docs/magic/media/`** (`READ`, not `PLAYED`).

- **G-18 (`READ`, Visual Polish):** **Zodiac Hosts reuse one robe body and have hard-to-read gold nameplates.**  
  - *What happens:* In `docs/review/hosts-closeups.png`, all 14 hosts share almost the exact same robed silhouette and hands-in-sleeves pose with minor hat/prop swaps, and their gold `"Keeper of the..."` nameplates vanish into the bright yellow/gold halos and gold temple arches behind them.  
  - *What should happen:* Add a dark nameplate backing or contrasting color and vary sleeve/shoulder poses over time.  
  - *Where:* `docs/review/hosts-closeups.png`.

- **G-19 (`READ`, Visual Polish):** **Older Dark Cube demons reuse one blocky face, and new boss nameplates overlap glowing eyes.**  
  - *What happens:* In `docs/review/demons-ingame-casting.png`, `Bomb`, `Storm`, `Soul-Eater`, `Frost`, and `Thorn` share a nearly identical open-mouth fanged cube face recolored, and `Winged Demon` blends slightly into the pale wall behind it. In `docs/review/newbosses.png`, the 4 redesigned bosses look **much** better, though `Frost Demon`'s glowing white eyes and orb partially wash out its own nameplate directly behind its head.  
  - *What should happen:* Raise boss nameplates slightly higher above the head/orb and eventually upgrade the remaining 6 older demon models to the new organic style.  
  - *Where:* `docs/review/demons-ingame-casting.png`, `docs/review/newbosses.png`.

- **G-20 (`READ`, Visual Polish):** **Two clashing UI art styles + flat diamond placeholder in Bestiary.**  
  - *What happens:* The Mage Record (`drawing-and-page.jpg`) uses warm brown leather and cream parchment. The new Brightmarch Field Journal (`brightmarch/bright-atlas.png`, `brightmarch/bright-bestiary.png`) uses a sleek dark-teal and mustard-gold palette—both look crisp individually, but they look like two different mods. The Bestiary also shows a generic flat orange diamond for `#8 Golem` instead of a creature image. Additionally, in `bright-atlas.png`, the sidebar lists vague single-word labels `"Oak"` and `"Scout"`.  
  - *What should happen:* Harmonize the palettes (or add a clear visual tie), replace the Bestiary diamond with real mob renders/icons, and give Atlas entries clearer names.  
  - *Where:* `docs/magic/media/brightmarch/bright-atlas.png`, `docs/magic/media/brightmarch/bright-bestiary.png`, `docs/magic/media/my-look/drawing-and-page.jpg`.

- **G-37 (`READ`, Minor Visual Polish):** **Miscellaneous screenshot observations across existing media.**  
  - `docs/magic/media/growing-looks.jpg`: Battle-Worn Cloak and Courier's Hat look fantastic; **Scarf of Broken Scales** stages 4–5 read as noisy multicolor pixel squares rather than distinct sewn-on boss trophies.
  - `docs/magic/media/celestial-requip/spirits-after.jpg`: Some silver-key animal spirits (rows 2–3) are very tiny next to players and may get lost in group fights.
  - `docs/magic/media/grand-entrances.jpg`: Top-left entrance's upper floating blue ring slices across the player's chin/neck.
  - `docs/magic/media/my-look/drawing-and-page.jpg`: The `"Save for the guild"` button text touches its left/right borders tightly.
  - `docs/magic/media/quests/start.jpg`: Note that this screenshot is **stale** relative to `56f98bcf`—it shows `"Caster · Macao Conbolt"` (replaced by `"Purple Flare"` in `School.java:28`), truncated diamond buttons (`"Rid..."`), and a mid-sentence truncated footer (`"coloured:..."`). **Verified fixed in code:** `QuestBook.java:319-325` now dynamically fits the footer text without clipping mid-sentence.
  - `docs/crates/in-game.png`: Vanilla `"New Recipes Unlocked!"` toast sits over the top-right corner, and `"Harvest Festival Crate"` moon overlaps text slightly at distance.
  - `docs/magic/media/sky-labyrinth.jpg`: Close-up boss head (`Keeper of the Labyrinth`) fills the center of the camera view.
  - *Texture footprint (`TESTED`):* 1,791 PNGs total; only 4 exceed 250 KB (`fx/seals_plain.png` 1.65 MB, `fx/seals.png` 1.48 MB, `environment/edolas_sky_stars.png` 685 KB, `environment/spirit_signs.png` 259 KB). Very healthy!

### Part 13 — Security, Exploits & Data Safety

- **Summary of checked exploits:**  
  - `AuctionHouse` + `AuctionItems` (`READ`): Atomic item/Jewel transitions, nested container protection, player-bound crate key blocking. **Solid.**
  - `Crates` (`READ`): Server rolls and deducts before animation; overflow goes safely to `/crate claim`. **Solid.**
  - `Civic` (`READ`): Uses `Quests.give` (overflow safe via `Crates.deliver`), verifies bed usability/claims, checks item components equal vanilla default so modified/renamed items can't sneak onto `/civic sell`. **Solid.**
  - `BountyRules` (`READ`): Blocks self, guild, and party bounty cashing. **Solid.**
  - `FriendHelp` (`READ`): **Exploitable** for alt-quest farming (`G-6`).
  - `AutoBackup` (`READ`): **Data-loss window** during async zip while `noSave = true` (`G-3`).
  - `Wars` (`READ`): Atomic pot deduction. **Solid.**
  - `WarpLimiter` (`READ`): Refuses combat-logged attempts without counting toward kick so players can't kick themselves out of combat! **Very smart.**

### Part 14 — Performance & Scalability

- **G-7 (`GUESS`, High — Needs Live Measurement):** **PR #332 Dragon Slayer forms draw heavy quad counts per player.**  
  - *What happens:* `docs/magic/dragon-slayer-forms.md:28` reports **3,000–6,000 squares held** and **14,000 squares at start** per Dragon Slayer form. Six transformed players fighting together in a Guild War or World Event would render 18,000–36,000 held particle squares (up to 84,000 if erupting simultaneously).  
  - *What should happen:* Benchmark 4–6 Dragon Slayers transforming together on a mid-range laptop and confirm `/fc effects minimal` scales down `DragonForms` aggressively.  
  - *Where:* `docs/magic/dragon-slayer-forms.md:28`.

- **G-38 (`TESTED`, Watch Item):** **69 `TickEvent.SERVER_POST` listeners across 27 files.**  
  - *What happens:* 39 are registered inside `ArcaneGuilds.java`, 3 in `Quests.java`, 3 in `LostHooks.java`, and 1 each across 24 other systems. Static check did not catch any unthrottled file writes or unfiltered entity scans inside them, so this isn't proven slow—but with 20–50 concurrent players it is the very first thing to inspect with `/spark profiler`.  
  - *Where:* `common/src/main/java/com/arcaneguilds/core/ArcaneGuilds.java` and 26 sibling files.

### Part 15 — Five Player Persona Walkthroughs (`READ` + `GUESS`)

1. **Brand-new player who never saw the show:**  
   - *Smiles:* Clear login welcome, automatic `KeyClash` conflict cleanup, free Guild Uniform, `/warp training` tutorial paying 50,000 J, zero block-griefing spells, helpful `Take me there` (`J`) button, and clean `Catch your breath` bar.  
   - *Gets confused:* `docs/PLAYER-GUIDE.md` never mentions `G` or `J`; Celestial Spirit picker tells them to keep keys in inventory instead of pressing `X`; Guns Magic says `"Either focus."`; trying to break a tree near spawn fails silently unless they read about the 4,500-block Brightmarch border.  
   - *Might quit:* Walking far out past 4,500 blocks to build a survival base without realizing `/rtp` drops them safely past 5,000 blocks.

2. **Fan of the show:**  
   - *Smiles:* Requip 3D armours (with circling swords!), 50+ distinct Celestial Spirits, Star Dress, Pandemonium's 100 monsters, Sky Labyrinth, Dark Cube bosses, Exceed companions, Grand Magic Games / Sun Village / X791 story arcs, and PR #332's flame-cloaked Dragon Slayer forms.  
   - *Gets confused:* Sees inconsistent naming—some arcs use original names (`Brightmarch`, `Rosehaven`, `Frostforge`), while the Guidebook and towns still show `Grimoire Heart`, `Naked Mummy`, `Eisenwald`, `Phantom Lord`, and `Mermaid Heel`. Notices `sky_gods_tempest_wall` heals instead of raising a wall.  
   - *Might quit:* Reaches the Dark Cube end and wonders where Key of the Starry Sky, Eclipse Celestial Spirits, and Zero are (planned separately, not yet on `56f98bcf`).

3. **PvP-only fighter:**  
   - *Smiles:* `/duel fair`, `Catch your breath` stopping endless spell spam, last-moment dodge refunds, `ReactionTracker` elemental combos, Rosehaven Cup & Little Cup, Magic Council vs. Dark Guilds, Wizard Saints, and `WarpLimiter` stopping combat-log kicks.  
   - *Gets confused:* `server/README.md` gives the wrong warp cooldown/kick rules; `DuelEvents` accepts chat `"event join"` instead of `/event join`.  
   - *Might quit:* Watching a guild war stall indefinitely when the enemy logs out after 10 minutes, or discovering 18 duplicate moves in Slayer/item pools when building a competitive loadout.

4. **Always-solo player:**  
   - *Smiles:* 304 quests mostly finishing in the field via Communication Lacrima, private story boss arenas with Normal/Hard/Nightmare rematches, Mastery Trials (`/trial`), Mystery Eggs, Bestiary/Atlas, Pandemonium & Sky Labyrinth solo option, free Brightmarch Railway, and `/ah` + `/request`.  
   - *Gets frustrated:* Creating a solo guild gives them the **exact same** 200-monster / 20-quest / 5-event weekly goal as a 5-person guild (`GuildGoals`), and `Wayfarer's Lacrima` sitting in the real-money `/shop` can feel slightly unfair if they avoid spending.  
   - *Might quit:* Hitting late-game Prestige IV Dark Cube raid (requires 4–6 players) or discovering a couple of town/story goals push them hard toward party content.

5. **Guild leader with 10 friends:**  
   - *Smiles:* Free guild creation, custom 24×24 drawn Guild Mark synced live to every member, Guild Master coat/crown/aura + 5% aura boost, Guild Quest Board, Bellwake harbour contracts, expanding claims with guild level, Party Airship for 6, and atomic Guild War wagers.  
   - *Gets frustrated:* `GuildGoals` freezes member count at UTC week start (unfair both ways), `/civic furnish` is wildly overpriced, and 4–6 Dragon Slayers lighting up PR #332 forms at once might hammer friends' laptop FPS.  
   - *Might exploit (accidentally or on purpose):* `FriendHelp` alt-quest payouts if members carry newbies through easy starter quests repeatedly for 50% Jewel.

---

## 8. What you could not check

Being completely plain about what could **not** be verified in this audit:

1. **Interactive gameplay (`PLAYED`):** `./gradlew :neoforge:runClient` and `:fabric:runClient` could not be launched interactively here, so combat feel, hitboxes, sound volume/mix, GUI scaling at scales 2/3/4, camera clipping, first-person held item sizing, and Exceed flight controls were **not played**.
2. **Real multiplayer & load testing:** Did not test 4–6 players casting PR #332 Dragon Slayer forms together, 20–200 concurrent players, `/spark profiler` timings, or chunk-gen memory usage.
3. **External live services:** Could not test PayNow/Tebex store checkout/refunds, Modded Votifier port `8192`, CurseForge modpack upload rejection live, or Xaero waypoint coordinate alignment.
4. **In-game state of PR #332's new Dragon Slayer forms:** There are no committed PNG screenshots of the new `DragonForms` inside `docs/magic/media/` on `56f98bcf`, so I could only audit the documentation (`docs/magic/dragon-slayer-forms.md`) rather than visually inspect the finished flame shapes.
5. **Every single line of all 1,877 move JSON descriptions and all 1,399 lines of `guidebook/en_us.json` against every single Java behavior class:** Automated scripts covered all 3,231 `en_us.json` keys, all 304 quests, all 97 NPCs, all 1,877 moves (for duplicates and `source.character`), and `sounds.json`—and I read `guidebook/en_us.json` completely and verified key rule classes (`LawRules`, `Council`, `WarpLimiter`, `WarpRules`, `Civic`, `FriendHelp`, `GuildGoals`, `AutoBackup`, `PowerUps`, `ReactionTracker`, `ShowPieces`, `School`, `QuestBook`, `QuestFlow`, `DuelEvents`, `WorldEvents`, `GuildClaims`, `SpellHud`, `Welcome`, `ClientEvents`). Subtle logic bugs inside individual move behavior classes (`Casting.java`'s 3,200+ lines) or individual quest fight scripts were **not** audited line-by-line; Codex and Claude should inspect `Casting.java`, `StoryBattles.java`, and live tests next.
6. **Fabric vs. NeoForge runtime parity:** Did not run `./gradlew build`, JUnit tests, or `:neoforge:runGameTestServer` during this read-only audit.
7. **Redistribution permissions for the earlier user-supplied NPC skin pack:** That ZIP is outside git's commit metadata checked here; confirm written permission/source before publishing publicly (separate from the 3 Kojiko Network bundled jars, which are fine on ownership).
