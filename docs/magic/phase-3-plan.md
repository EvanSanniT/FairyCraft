# Phase 3 plan: finish the magic system

Status: **approved scope, ready to build** (Evan's picks, 2026-12-10). Plan page for Evan: https://claude.ai/artifact/KAxuH3tevEe2SKo98HsAue. Canon research: [research/phase3-canon.md](research/phase3-canon.md) (R1 to R5). This file is the build spec for implementing agents (ChatGPT/Codex, Gemini, Claude). Claude wrote the research and this plan; implementers build it.

Phase 3 = Lost Magic, power-ups, item counts, combos and Unison Raids, balance. **Not in Phase 3:** quests and story arcs (Phase 4: Tartaros switches on the Devil Slayer), guild-job spell events (MOVE_CAST/HIT/KILL), anti-farming limits, `/fc stats`-style top/leaderboard commands, the real-server test (#22), and terraformed structures (Brad).

## 0. How to work cheaply (read first, implementers)

These rules exist so a step costs few tokens:

1. **Read only what the step lists.** Each step names its files and one existing file to copy the pattern from. Do not read the whole repo. `Casting.java` is 2,100+ lines: `grep -n` for the method you need, then read only that range.
2. **Data first.** Most of Phase 3 is JSON in `common/src/main/resources/data/arcaneguilds/magic/`. A new move is one JSON file copied from the named example, plus lang keys, plus one GameTest line. Do not write Java for a move unless the step says a new behavior is needed.
3. **Tests:** add one JUnit class `Step3xRulesTest` in `common/src/test/java/com/arcaneguilds/magic/` for rules and one `Step3xTests` in `neoforge/src/main/java/com/arcaneguilds/neoforge/test/` for in-world checks. Copy the shape of `Step216RulesTest` / `Step216Tests`. Re-run only failing tests while fixing.
4. **CI is the build truth.** Cloud sandboxes usually can't reach Maven. Push a checkpoint and read the CI result instead of fighting a local Gradle setup.
5. **Names:** canon names marked ✓ in phase3-canon.md are cleared. Anything marked **original** or *(check)* needs Evan's OK before it ships. Collect a step's unapproved names in HANDOFF.md under "Names for Evan" and use the placeholder id until he answers. Never invent a name silently (AGENTS.md rule 5).
6. **Looks:** new moves reuse existing fx presets with `fx.tint` (as in step 2.7). Bespoke looks are listed per step. Keep `debugQuads` banned and vanilla particles out (AGENTS.md rule 6).
7. Follow AGENTS.md section 3a: branch `magic/step-3.N-<topic>` from `main`, `HANDOFF.md`, checkpoints, report with the section 7 template, no merge without Evan's or Brad's yes. Delete `HANDOFF.md` before merge.
8. **Recommendations after every step (Evan, standing rule):** end every step report with 3 to 6 numbered creative recommendations for that step's follow-up, each one line, and say which ones you'd pick and why. Evan picks by number; picked ones go into the next step's HANDOFF.
9. **No releases** until Evan says Phase 3 is ready (Evan, Dec 10). Do not bump `mod_version`. Bump the network protocol only in the PR that needs it, and say so.

## 1. Decisions (Evan, 2026-12-10)

| Topic | Decision |
| --- | --- |
| Getting Lost Magic | Found in the world only, extremely rare. Never a menu pick, rank unlock or shop item. |
| One magic at a time | When a source is completed, the player gets an offer: **switch** their school to the Lost Magic, or **turn it down**. Never two schools. |
| Switching | Restarts magic from the beginning: school, moves, move levels (Mastery uses), loadouts and presets, forms, Arsenal. **Kept:** character level, XP, prestige, rank, Jewel, records, and the **Ethernano (Mana) stat points**. Other auto stats re-allocate by the new school's `stat_weights`. |
| Roster | 15: Fire, Iron, Sky, Lightning, White, Shadow, Poison Dragon Slayer; Ice Devil Slayer; Sky God, Lightning God, Fire God Slayer (Evan added Fire God, Dec 10); Crash, Memory-Make, Arc of Time, Arc of Embodiment. |
| Element immunity | Slayers take **no damage from the element they eat** (Evan, Dec 10): vanilla sources and other mages' spells of that element. Being hit by it feeds them instead (a Slayer meal). Canon exception: a God Slayer's flames/lightning/wind are stronger than a Dragon Slayer's, so a Dragon Slayer is **not** immune to the God Slayer of its element and can't eat it; a God Slayer can eat the Dragon Slayer's. Nobody eats their own spells. **Transformed Slayers (Evan, Dec 10):** if either the attacker or the defender is in a power-up (Dragon Force, a dual-element mode, a Drive, Demonization, God's Wrath), same-element immunity between two Slayers is off for both sides: neither eats nor ignores the other's element, so both take damage. Vanilla sources (lava, lightning) stay harmless. The same God-over-Dragon and transformed rules apply to every pair: Fire Dragon / Fire God, Sky Dragon / Sky God (Evan confirmed), Lightning Dragon / Lightning God. |
| Dragon Slayer generations | **1st gen:** long training with a dragon (hardest), strongest moves (+10% Slayer move damage). **2nd gen:** find an extremely rare Dragon Lacrima, no dragon (shortest path). **3rd gen:** the dragon's quests, it gives you its lacrima, then you beat it in an easy duel; enters Dragon Force at rank A instead of S. Each dragon teaches only its own element. |
| God Slayers | Rare shrines high in the sky (Sky God, Lightning God, Fire God). |
| Devil Slayer | 1v1 against a Tartaros demon that looks like you, one rank above you. Only opens when the player reaches Tartaros in the story (Phase 4). Phase 3 builds the duel and a hook. |
| Second Origin | **Changed by Evan, Dec 15:** reaching Prestige I releases every mage's Second Origin, and it comes with an aura. **Phase 4**, see "Queued for Phase 4" at the end. The Arc of Time pool move "Second Origin Release" becomes a 10 s boost on top of whatever the target already is. Arc of Time, Sky Dragon and Sky God are Support. |
| Motion sickness | Slayers riding a boat, minecart or horse get Nausea after 3 s, then take 1 damage every 3 s after 30 s. Cures (Evan, Dec 10): Troia for 30 s; any other healing spell, or drinking a Potion of Healing or Regeneration, for 15 s (temporary; Claude kept these shorter than Troia). |
| Items | Requip 24, Guns 20, Cards 20, Celestial 12 gold + 30 silver (Common/Uncommon/Rare), souls 16 per Take Over magic. Commons and Uncommons share spells per kind; Rare 2, Epic 3, Legendary 4 own spells. |
| Weapon Arts (Evan, Dec 10) | Requip and Guns weapons are used in combat, not only as spell keys: a drawn weapon replaces the fist, rarity scales its damage and unlocks more (finisher, slash marks, a right-click Weapon Art, a Legendary signature), weapon swaps mid-combo give a Requip Strike, guns load element ammo, weapons level 1 to 5 with use. Step 3.8b. |
| Slayer extras (Evan picked all six, Dec 10) | (1) **Rumours:** hints that a teacher is near (2) **Full:** after eating 3 hits of their element in 10 s, a Slayer is full for 10 s and takes that element normally (3) **Server moment:** a server-wide line when someone learns a Lost Magic, and the dragon flies off as a sky streak (4) **Memento:** a cosmetic keepsake from the teacher, kept even after switching (5) **Slayer senses:** crouch to outline nearby mobs (6) **Roar clashes:** same-element Roars that meet start a clash struggle. Details in steps 3.1 to 3.3. |
| More extras (Evan picked, Dec 10) | Power-ups leave you drained 5 s after they end (3.7); teachers train a matching-element mage faster (3.2); a Unison Raid collection in Records (3.12); a dev-mode power score on spell cards (3.0); named chain callouts per magic (3.11). Not picked: duplicate items fusing. |
| Combos | Same-school chains and two-player Unison Raids are Phase 3. |
| Releases | None until Evan says Phase 3 is ready. |

Claude's choices (tell Evan, change if he objects):
- Turning down an offer is final for that source (that dragon, shrine or tome). The offer waits in the K menu for 7 in-game days.
- A mage who already has a Lost Magic can still switch to another one through the same offer (same restart).
- Players with manual stats (Prestige III+) keep all their points as they are when switching; only auto stats re-allocate.
- Switching first drops any active full form, movement form, item bar or power-up.
- Dragon Lacrima and lost tomes are normal items: they can be traded or sold. Rarity stays because the drops are tiny.
- Mob names say "Fire Dragon", not "Igneel" (lore text may name Igneel). Lightning God Slayer stays Tank.
- Dragon Force: 1st and 2nd gen at rank S, 3rd gen at rank A.
- Lost schools borrow `stat_weights` from a Phase 1 school of the same role (attacker: fire, tank: beast, speed: high_speed, control: water, support: celestial_spirit) until Evan tunes them.

## 2. Code map (where things live today)

| Need | File | Notes |
| --- | --- | --- |
| School list | `common/.../magic/School.java` (enum) + `data/arcaneguilds/magic/schools/<id>.json` | JSON already has `"lost_magic"`, parsed in `kit/KitJson.java:81` into `SchoolDef.lostMagic`. |
| Move data | `data/arcaneguilds/magic/moves/<id>.json`, parsed by `kit/KitJson.java` into `kit/MoveDef.java` | Example to copy: `moves/beast_soul_roar.json`. |
| Behaviors | `magic/behavior/*Behavior.java`, ids in `kit/KnownBehaviors.java` | 17 behaviors; reuse them. |
| Validation | `kit/KitRules.java` | Starter cooldown ≤ 20, rookie damage, damage types. |
| Elements | `kit/Elements.java` | Add `iron`, `poison`, `time` to `VALID_ELEMENTS`. |
| Player save | `magic/MagicData.java` (`SCHEMA = 8`, `bind()` at ~353) | Records: Forms, Loadout, Collection, StatProfile. |
| Arsenal | `kit/ArsenalEntry.java`, `magic/ArsenalRules.java`, `magic/ItemKits.java` | Item loadouts from step 2.14. |
| Forms / movement forms | `magic/FormSlots.java`, `magic/TravelModes.java` | V key. |
| Stats | `magic/progress/Stats.java` (`allocateFor`) | |
| Keys | `magic/client/ClientEvents.java` | R cast, V form, K menu, G item. Phase 3 adds **H** (power-up) and **U** (Unison Raid). |
| Menu | `magic/client/PlayerMenuScreen.java` | Tabs: Character, Techniques, Forms, Arsenal, Records. |
| Commands | `core/command/ModCommands.java` (`/fc` at ~216; `arsenal` ~287) | Add `/fc lost ...`, `/fc powerup ...`. |
| Registry | `core/registry/ModRegistry.java` | `dragon_lacrima` item exists (line ~84, inert). Entities: copy the `IceWallPart` pattern. |
| Mob tags | `data/arcaneguilds/tags/entity_type/bosses.json` | Add `dragons`, `demons`, `gods`. |
| Tests | `common/src/test/.../magic/Step216RulesTest.java`, `neoforge/.../test/Step216Tests.java` | Patterns to copy. |

## 3. Data shapes (new)

**School JSON** (Lost Magic): normal school fields plus (`immune` lists vanilla damage-type tags and magic elements the Slayer ignores and eats)

```json
"lost_magic": true,
"lost": { "family": "dragon", "element": "fire", "generations": [1, 2, 3],
          "meal": { "type": "fire_contact", "mana": 15, "cooldown_ticks": 600 },
          "slays": "arcaneguilds:dragons", "slay_bonus": 0.25,
          "immune": { "damage_tags": ["minecraft:is_fire"], "elements": ["fire"], "effects": [],
                      "not_from": ["arcaneguilds:fire_god_slayer"] } }
```
`family`: dragon | god | devil | other. `meal.type`: fire_contact | eat_item:<item> | lightning_hit | high_open_air | darkness | none.

**Lost source** `data/arcaneguilds/magic/lost_sources/<id>.json`:

```json
{ "magic": "arcaneguilds:fire_dragon_slayer", "kind": "dragon",
  "spawn": { "where": "deep_cave", "max_y": 0, "chunk_chance": 0.00025, "one_awake_per_world": true },
  "paths": {
    "first_gen": { "steps": [ {"type":"train","sessions":20,"cooldown_ticks":24000} ] },
    "third_gen": { "steps": [ {"type":"kill_tag","tag":"minecraft:skeletons","count":30},
                              {"type":"bring_item","item":"minecraft:blaze_rod","count":16},
                              {"type":"receive_lacrima"}, {"type":"duel","power":0.5} ] } },
  "leaves_for_ticks": 720000 }
```
Step types (keep this list small, Phase 4 reuses it): `train`, `kill_tag`, `bring_item`, `survive_element` (stand in the element N seconds), `receive_lacrima`, `duel` (`power` = teacher strength vs the player), `mirror_duel` (Devil Slayer), `read_tome`.

**Power-up** `data/arcaneguilds/magic/powerups/<id>.json`:

```json
{ "title": "Dragon Force", "family": "dragon", "magics": ["*dragon_slayer"],
  "unlock": { "rank": "S", "rank_gen3": "A" }, "drain_per_sec": 9, "start_cost": 12,
  "mods": { "damage": 0.30, "speed": 0.20, "cone_range": 0.50 }, "fx": { "preset": "arcaneguilds:dragon_force", "tint": "#FF7A45" } }
```
Dual modes use `"unlock": { "eat_magic": ["arcaneguilds:lightning_dragon_slayer", "arcaneguilds:lightning_god_slayer"] }` and `"mods": { "chain_lightning": 1 }`.

**Unison Raid** `data/arcaneguilds/magic/raids/<id>.json`: `{ "title", "schools": [a, b], "behavior": {...}, "damage", "cost_each", "cooldown_ticks", "fx" }`; `raid_generic` has `"schools": ["*", "*"]`.

**MagicData** uses the `Lost` record introduced in schema 9. Saves without it load with `Lost.EMPTY`. Schema 10 activates the equipped power-up and shared cooldown fields while preserving their schema 9 values.

## 4. Steps

**Run order and models (Evan, Dec 10):** 3.1 → 3.2 on GPT-6.2 Astra; then 3.0 → 3.3 … 3.11 on GPT-6.2 Sol (Medium), except 3.8b (Weapon Arts engine) on Astra; 3.12 on Astra; 3.13 on Sol; 3.14 on Astra. 3.0 must merge before 3.3 (its band test guards new moves). 3.1 and 3.2 don't depend on 3.0.

Every step: branch `magic/step-3.N-<topic>`, acceptance list below, GameTests, KitRules green, report, wait for a yes. Moves in each wave: 2 starters + 2 pool per magic (phase3-canon.md R1 S/P columns); L moves are Phase 4.

### 3.0 Power budget tool (no gameplay change)
- **Model (Evan's Codex):** GPT-6.2 Sol (Medium).
- **Build:** `magic/balance/PowerScore.java`: `score = damage × targetsFactor × rangeFactor × (1 + utility) / (cost × max(cooldown_s, 0.5))`. targetsFactor = 1 + 0.15 × (max_targets − 1), capped 2.5. rangeFactor = 1 + range/40. Utility adds: stun 0.25/s, slow 0.1/s, bind 0.3/s, shield 0.02 per absorbed HP, homing 0.2, mobility 0.2, heal 0.04/HP, form_only −0.1. Bands per tier (starter, pool, form, item_<rarity>, lost_starter, lost_pool) in `data/arcaneguilds/magic/balance.json`. **Don't guess band numbers:** `/fc balance calibrate` sets each band to the median score of that tier's current moves ±15%, ignoring the known outliers (Homing Shot, Direct Line before their 2.16 nerf values) so they don't drag the median. Commit the generated file.
- `/fc balance report` writes `run/balance-report.csv` (move, school, tier, score, band, % off).
- **Dev tooltip (Evan picked):** when the client has dev mode on (`/fc devmode` for ops, saved per player, off by default), Techniques cards and spell-bar tooltips show `Power 42 · band 38-46 (+5%)`. The score is computed server-side and sent with the existing move sync; normal players never see it.
- **Test:** `Step30RulesTest` prints the table and **warns** (does not fail) on moves > 15% outside their band, so Phase 2 moves don't block. New Phase 3 moves must be inside their band (that check fails).
- **Copy from:** `kit/KitRules.java` (validation shape), `ModCommands` `/fc stats` (command shape).

Calibrated against the 117 authored moves after steps 3.1 and 3.2 merged (review fix-up, Dec 10), with Homing Shot and Direct Line excluded from the medians. Bands are per tier and kind (attack, defense, transform); a group under 3 moves uses its kind-wide band. Displayed power is raw x20. Midpoints shown as display power (±15%): starter attack 42, starter defense 57, pool attack 43, pool defense 31, form-only attack 43, uncommon item attack 35, rare item attack 37, epic item attack 34; fallbacks any attack 42, any defense 40, any transform 42. Epic item spells sit below rare ones (a warning for the 3.13 balance pass). Common items and both Lost Magic tiers are awaiting their first move data. A zero-damage control spell counts as a 10-damage hit times its effects only; volley shots stack only when the move resets hit immunity; rain waves split damage; a once-per-form finisher pays for re-entering its form.

### 3.1 Lost Magic engine
- **Model (Evan's Codex):** GPT-6.2 Astra.
- **Build:** 15 `School` enum entries with `Path.CASTER` and the lost flag; `SchoolMenu` and the first-join Ledger never list them. Elements `iron`, `poison`, `time`. `MagicData.Lost` + schema 9. `LostMagic.java`: `offer(player, magic, source, gen)`, `accept()` (build on the existing `MagicData.rebind(School)` at ~491, used by `/fc magic set`; additionally clear `collection` (Mastery uses + Arsenal) and `forms.unlocked`, then do the reset in section 1: keep level/xp/prestige/jewel/records + Ethernano points, re-allocate the rest with `Stats.allocateFor`, then set ETHERNANO back), `decline()` (final, adds to `declined`). K menu Character tab: an offer card with Switch / Turn down and a plain line "Switching restarts your magic, moves and Arsenal. You keep your level, prestige and Mana." Slayer meals (`meal` types) with 30 s cooldown and a small HUD tick. **Element immunity** (`immune`): cancel the damage in the one place all magic damage goes through (find it with `grep -n "hurt(" magic/Casting.java magic/Power.java`) and in a vanilla damage hook for `damage_tags`; block `effects` (Poison Slayer ignores Poison). A blocked magic hit counts as a meal (Mana, same 30 s cooldown). **Full:** count eaten magic hits per Slayer (the world's own element, like lava, never counts and never hurts); the 3rd within 200 ticks makes them `full` for 200 ticks, during which immunity is off and a small "Full!" callout shows. **Slayer senses** (Dragon Slayers only): crouch 1 s to outline mobs within 16 blocks for 40 ticks (client-side glow, own screen only), 400-tick cooldown; never outlines players. `not_from` lists the schools whose hits still land (God over Dragon of the same element): fire_dragon_slayer → fire_god_slayer, sky_dragon_slayer → sky_god_slayer, lightning_dragon_slayer → lightning_god_slayer. Skip immunity entirely for a Slayer-vs-Slayer magic hit when either side has an active power-up (`MagicData.Lost.equippedPowerup` running); 3.1 adds the check with a stub `PowerUps.active(player)` that returns false until 3.7. Tags per Slayer: fire `minecraft:is_fire` (covers lava and burning), lightning `minecraft:is_lightning`, ice devil `minecraft:is_freezing`, poison effect `minecraft:poison`; iron, sky, white, shadow have no vanilla source, magic elements only. Slay bonus vs tags `dragons`, `demons`, `gods` (empty tags now). Motion sickness (section 1). Generation bonus: 1st gen +10% damage on Lost moves.
- **Commands (op):** `/fc lost offer <player> <magic> <gen>`, `/fc lost clear <player>`.
- **Acceptance:** a Fire Dragon Slayer standing in lava takes no damage and gains Mana; a Fire God Slayer's spell still hurts them, and a Fire mage's spell doesn't. Accepting Fire Dragon Slayer at level 70 leaves level 70, same prestige, same Ethernano points, empty Arsenal, the 2 Fire Dragon Slayer starters; a schema 8 save loads; motion sickness hurts after 30 s in a boat and Troia (stub) clears it.
- **Data placeholder:** each new school JSON lists its 2 starters as ids; the move files arrive in 3.3 to 3.6 (KitRules skips schools flagged `"wip": true` until then).

### 3.2 Teachers and sources (no structures)
- **Model (Evan's Codex):** GPT-6.2 Astra.
- **Spawning (multiloader-safe, no biome modifiers):** a server task in `LostSources` runs every 6000 ticks. For each element whose teacher is not awake and not "away", it picks one random online player, a random chunk 64 to 160 blocks from them, and rolls `chunk_chance × chunks checked`. On success it searches that chunk for an existing air pocket big enough for the body (dragon 5×5×7 below y 0; sky shrine keeper: open sky above y 180 in a mountain biome) and spawns there. Teachers are persistent (never despawn) and saved in a `SavedData` (`element → awake/away, pos, awayUntil`). No blocks are placed or removed.
- **Affinity (Evan picked):** if the player's current school shares the teacher's element (`School` element from its moves, e.g. Fire → fire dragon, Ice-Make → Ice Devil, Lightning → Lightning Dragon/God, Wind → Sky Dragon/God), 1st gen training needs 15 sessions instead of 20 and 3rd gen quests drop one `kill_tag` step.
- **Training (1st gen):** a session is a 2-minute trial at the dragon, once per in-game day per player: survive its breath for 60 s, then land 10 hits on its shield. 20 sessions is about 20 in-game days of play. Several players can train with the same dragon. When anyone finishes and is taught, the dragon leaves; other students keep their progress (stored per element, not per dragon) and continue with the next dragon of that element.
- **Build:** entities `DragonTeacher` (one class, element from data; big, passive, sleeps until approached; simple cel-shaded MeshFx body from existing shapes, tinted by element), `ShrineKeeper` (sky), `MirrorDemon` (copies the player's school, loadout and stats one rank higher, capped at S with +10% stats for S players; 1v1 arena: other players and mobs inside 24 blocks can't hit either side). `LostSources.java` loads `lost_sources/*.json`, runs trial steps, tracks progress in `MagicData.Lost.trialProgress`, and calls `LostMagic.offer` at the end. Natural spawns only (spawn placement + `chunk_chance`, `one_awake_per_world` kept in a `SavedData`); **no new blocks or structures** (Brad builds lairs later). Rare loot: `dragon_lacrima_<element>` (7 variants or one item with an element component) as a 0.2% entry in ancient city and deep dark chests via loot-table injection; `lost_tome_<magic>` (4) at 0.5% in stronghold library and ancient city chests. Using a lacrima = 2nd gen offer; using a tome = `read_tome` trial.
- **Rumours:** (a) a faint roar/hum sound plays to a player within 200 blocks of an awake teacher (once per 2 minutes, direction-less, own screen); (b) 3 to 6 visual-only scorch/frost/static decals (existing decal system, no blocks) on cave walls within 40 blocks of a dragon; (c) a hook `LostSources.rumourFor(player)` that Brad's Bellwake request board can call to show a vague rumour ("a heat haze rises from the deep caves to the east"); Phase 3 only adds the hook and 7 lines of text, not the board change.
- **Server moment:** when an offer is accepted, broadcast one line to all players ("A new Fire Dragon Slayer has awakened."), and the dragon plays a take-off and leaves as a visible streak (client fx, all players within 256 blocks), then despawns into the "away" state.
- **Memento:** item `teacher_memento_<element>` (e.g. "Fire Dragon's Scale Scarf"), worn in the head slot as cosmetic only (no armour, no stats), given on learning, never lost on switch. Shared model with element tint. Names are original: batch them to Evan.
- **Devil Slayer:** `MirrorDemon` + `mirror_duel` step work, but the source is locked behind flag `tartaros_reached` (Phase 4 sets it). Op: `/fc lost tartaros <player>` sets it for testing.
- **Commands (op):** `/fc teacher spawn <source>`, `/fc teacher where` (nearest awake teacher, for testing only).
- **Acceptance:** a spawned Fire Dragon runs both paths to an offer; the 3rd gen duel is won by a level-matched player in ≤ 60 s in a GameTest bot fight; the teacher leaves after teaching and can't respawn for `leaves_for_ticks`; lacrima and tome loot entries exist and point to valid items.
- **Brad:** tell him the spawn rules (deep caves, peaks above y 180) and the entity ids, so his lairs can place them later.

### 3.3 Dragon Slayers wave 1: Fire, Iron, Sky, Lightning
- **Model (Evan's Codex):** GPT-6.2 Sol (Medium).
- 16 moves (4 per magic) from R1. Copy `moves/beast_soul_roar.json` for cones, the matching Phase 2 move for others. Sky's Troia also clears motion sickness (30 s); every heal move (any behavior param that heals) and Healing/Regeneration potions clear it for 15 s, so the cure check lives in one helper `MotionSickness.cure(player, ticks)`. Motion sickness never triggers on the player's own movement forms or Satan Soul wings. Lightning Roar stun 0.5 s.
- **Looks:** bespoke Roar cone shape (one preset, tinted per element) + Iron Scales aura; others reuse presets.
- **Roar clashes:** all Roars get behavior param `"clash_roar": true`. When two `clash_roar` cones of the same element (or a Dragon/God pair) are cast within 10 ticks by casters within 16 blocks who face each other (dot < −0.7), start the existing clash struggle (step 2.1 part C) between them instead of resolving both cones. Cones don't clash today, so this is the only cone that does.
- **Acceptance:** KitRules green, one GameTest per move (damage, targets, cooldown, caster unhurt), scores inside band (3.0).

### 3.4 Dragon Slayers wave 2: White, Shadow, Poison
- **Model (Evan's Codex):** GPT-6.2 Sol (Medium).
- 12 moves. White Claw Stigma mark (new small status: +15% damage from the marker for 4 s), Poison status via vanilla Poison effect, Shadow blink reuses `blink`.

### 3.5 Devil and God Slayers
- **Model (Evan's Codex):** GPT-6.2 Sol (Medium).
- 16 moves (Ice Devil, Sky God, Lightning God, Fire God). Fire God's flames are black with a crimson edge (tint) so they read differently from Fire Dragon's. Hook Ice Devil to the `MirrorDemon` source. Sky God Bellow heal is slow (support).
- **Mirror Demon = your father (Evan, Dec 12).** Copies your bar, rank +1 (S: +10% stats), your full form (look, size, its loadout) and your movement form (held: look and speed; taps: answers with the same tap). At half health the mask cracks (one line, faster casts). Beat him once and he turns Ice Devil Slayer (black marks, ice burst) with the four Ice Devil moves at 75% health; beat that too to get the offer.
- **Also (Evan, Dec 12):** Devil Slayers' +25% vs demons covers a Demon mage in Satan Soul (full or mini). Lightning God's Armour shocks melee attackers for a flat 3. God Slayer Heal shows a tether to the ally during its wind-up and heals that ally.

### 3.6 Other Lost Magic
- **Model (Evan's Codex):** GPT-6.2 Sol (Medium).
- 16 moves: Crash (breaks `IceWallPart`/magic shields on hit, never blocks), Memory-Make (Memory Copy stores the last enemy move id that hit you for 10 s; next cast of Memory Copy casts it at 70% using that move's def), Arc of Time (Flash Forward, Restore: keep a 3 s ring buffer of damage taken per player in `CasterState`, Luminous Minutes, **Second Origin Release**), Arc of Embodiment (summon reuses `summon`).

### 3.7 Power-up engine
- **Model (Evan's Codex):** GPT-6.2 Sol (Medium).
- **Controls:** equip one power-up in K → Forms. H toggles it. Full transformations on V and movement forms on B can run alongside it.
- **Sustained forms (Evan, Dec 13):** pay the JSON `start_cost` up front, then `drain_per_sec` until Mana runs out or H turns it off. Every power-up shares a 90-second cooldown that begins when it ends. H and Mana depletion apply Slowness I and Weakness I for 5 seconds.
- **Data:** Dragon Force, White Drive, Shadow Drive, Demonization, God's Wrath (Evan approved Dec 13). Fire Dragon King Mode shows its Phase 4 lock. The kit catalog loads and syncs power-up definitions. Save schema 10 preserves the equipped slot and shared cooldown from schema 9.
- **Looks:** a separate form track captures the player pose for scales and markings. The held-form HUD estimates remaining Mana time using combined drain, flashes grey when Drained, and shows H cooldown in the side panel.

### 3.8 Dual-element modes
- **Model (Evan's Codex):** GPT-6.2 Sol (Medium).
- Lightning Flame, Iron Shadow and White Shadow unlock on a landed matching Slayer spell from another mage, a teacher or the Mirror Demon. The hit still hurts. The unlock is saved with the current Lost Magic and the mode can be equipped from level 41.
- All three use the H slot and cost 10 Mana to start and 8 Mana per second. Releasing H starts the shared cooldown. Running out of Mana also applies Drained.
- Lightning Flame arcs from each fire hit to one other enemy within 6 blocks for 40% of the hit. Iron Shadow pierces with iron lanes and projectiles, and B dives up to 6 blocks for 8 Mana with a 1-second cooldown. White Shadow adds light to its dark spells.
- Operators can test a matching mode with `/fc powerup unlock <player> <id>`.

### 3.8b Weapon Arts engine (Evan, Dec 10)
- **Model (Evan's Codex):** GPT-6.2 Astra (new engine; 3.9 builds every Requip and Guns item on it).
- **Idea:** the weapon *is* the spell. Today an Arsenal weapon is only a key to its item spells (step 2.14, G swaps the drawn item). From 3.8b a drawn Requip or Guns weapon also replaces the mage's fist: left click swings or fires it, R still casts its item spells. Inspiration (Evan's clip of another mod): hits that leave marks, a straight blink-slash, a ground slam, summoned blades. Build our own versions; no copied assets, names or code.
- **Data:** `ArsenalEntry` gets `"weapon"`: `{ "kind": "sword|spear|axe|hammer|pistol|rifle", "art": "<move id or empty>", "signature": "<move id or empty>" }`. The 3.10 `kind` field reuses `weapon.kind`. Numbers live in `data/arcaneguilds/magic/weapons.json` (per kind, below) so 3.13 can tune them.
- **Kinds (starting numbers, Common, before rarity):**

| Kind | Hit | Rate | Reach | Combo | Notes |
| --- | ---: | ---: | ---: | --- | --- |
| sword | 7 | 1.6/s | 3 | 3 hits, 3rd x1.5 | balanced |
| spear | 6 | 1.2/s | 4.5 | 3 hits, 3rd pierces 2 | reach |
| axe | 9 | 1.0/s | 3 | 2 hits, 2nd x1.6 | heavy |
| hammer | 11 | 0.8/s | 3 | 2 hits, 2nd slows 1 s | heaviest |
| pistol | 5 | 2.0/s | 24 | none | 1 Mana a shot |
| rifle | 12 | 0.8/s | 40 | none | 3 Mana a shot, no hip-fire spread |

  Melee costs no Mana (the swing rate and short reach are its price). Gun shots are real travelling spell shots (`Casting.spawnShot`), so they clash with spells and stop at walls like every spell since step 2.0. A combo resets after 20 ticks without a hit. Swings use the existing mage-fist damage path (`Power` / `Casting` hurt hook), so PvP scaling, the monster bonus, self-hit protection and the `Casting.enemy` exclusions all apply.
- **Rarity:** damage x1.0 Common, x1.15 Uncommon, x1.3 Rare, x1.5 Epic, x1.75 Legendary, and each rarity adds one thing:
  - Uncommon: the combo's last hit is a finisher (knockback 0.6).
  - Rare: hits leave a **slash mark** (one per target) that bursts 20 ticks later for 40% of the hit. Guns: the mark is a glowing round that pops.
  - Epic: right click while drawn = the weapon's **Weapon Art** (`weapon.art`, a normal move JSON with `item: true`, 6 s cooldown, 15 Mana). Defaults per kind: sword *dash-slash* (straight 8-block dash through foes, 2x hit to each, stops at walls), spear *lunge* (pin 1 s), axe *cleave* (180° arc), hammer *slam* (radius 3, slow 2 s, ground effect visual only, never changes terrain), pistol *fan* (5 shots), rifle *charged shot* (1 s charge, pierce 3).
  - Legendary: everything above plus a **signature** move (`weapon.signature`, e.g. Heaven's Wheel's sword rain). The signature counts as one of the item's 4 own spells.
- **Requip Strike (Requip only):** swapping weapons with G within 20 ticks of a landed combo hit makes the next hit with the new weapon a Requip Strike (+30% damage, its own callout and flash). 3 s cooldown so swap spam doesn't pay.
- **Ammo (Guns only):** the gun's chamber holds element rounds, cycled with Shift+G: plain (all), fire (Uncommon+, burn 2 s), ice (Rare+, slow 2 s), lightning (Epic+, jumps to one more foe within 4 blocks for 50%), and the Legendary's own round. Element rounds use the element clash rules (step 2.1 part C).
- **Weapon levels:** each weapon levels 1 to 5 with landed hits on the move-level curve (Lv2 128, Lv3 432, Lv4 1024, Lv5 2000), +5% weapon damage per level, shown on the Arsenal card. Saved with the Arsenal entry (schema bump if needed).
- **Looks:** per-kind swing arcs and trails (cel-shaded MeshFx, ink outline), gun muzzle seals, slash-mark decals, rarity-coloured trail tint (the Arsenal rarity colours). First-person and third-person, visible to everyone, inside the look-update lag budget.
- **Power:** the 3.0 tool scores weapon basic attacks as kind `weapon` with a band per rarity; the Step30 test checks the bands rise Common to Legendary (fails here, not a warning). Weapon Arts and signatures are scored as normal item spells.
- **Brad's combat system:** keep the swing logic behind one hook (`WeaponArts.swing(player, entry)`) so the later merge with Brad's fighting system (dodges, timing) can take over hit timing without rewriting weapons.
- **Acceptance:** GameTests per kind (damage by rarity, combo finisher, mark burst, Weapon Art hits and never breaks blocks, Requip Strike, each ammo type, caster unhurt); existing item spells and loadouts unchanged; the 8 items from step 2.14 get a `weapon` block (armour entries with a blade use `sword`).

### 3.9 Items: Rare, Epic, Legendary (three sub-steps, about 200 spells)
- **Model (Evan's Codex):** GPT-6.2 Sol (Medium).
Rare+ counts (R3 splits) and their own spells (2/3/4 each). Existing entries count toward totals. Item spells follow step 2.14 (`form_only`, `item: true`, `form=<entry>`). Items are granted only by `/fc arsenal give` until Phase 4 adds drops.
- **3.9a Requip, Guns, Cards:** Requip 12 entries (32 spells), Guns 10 (26), Cards 10 (26). Every Requip and Guns entry gets a `weapon` block (3.8b); Epic+ entries name their Weapon Art and Legendary ones their signature.
- **3.9b Celestial:** 12 gold keys (9 Epic, 3 Legendary: Leo, Aquarius, Capricorn) and 8 Rare silver keys (55 spells). Keys follow the Phase 2 spirit stages (appear-strike-vanish; stays and fights at Prestige I; Star Dress at Prestige III is Phase 4 quest content).
- **3.9c Souls:** Demon, Beast, Animal Soul Rare+ 8 each (about 63 spells, partial and full-form per the Dec 9 soul design).
- Names: canon first (R3); collect originals for Evan in one batch per sub-step before building them. Spell numbers come from the 3.0 bands, so they don't need hand-tuning.

### 3.10 Items: Common and Uncommon
- **Model (Evan's Codex):** GPT-6.2 Sol (Medium).
- Remaining counts. Shared spell sets: one set of 2 spells per **kind** (`"kind"` field on `ArsenalEntry`, new) reused by every C/U entry of that kind.
- **Acceptance:** every item magic has exactly its decided count; KitRules checks counts per school (`"arsenal_target"` in school JSON).

### 3.11 Chains and element reactions
- **Model (Evan's Codex):** GPT-6.2 Sol (Medium).
- Chain: 3 different moves of the caster's school hit within 80 ticks → the 3rd gets +25% damage and a "Chain!" callout; small counter by the spell bar. The callout is named per magic (Evan picked): school JSON field `"chain_name"` (e.g. "Ice-Make Combo!", "Dragon Combo!" for every Dragon Slayer), falling back to "Chain!"; names are originals, batch to Evan.
- Reactions: R4 table, two different allies' hits on one target within 20 ticks. Extend `Elements`.

### 3.12 Unison Raids
- **Model (Evan's Codex):** GPT-6.2 Astra.
- U key (`key("unison", 85)`). Both players must be in the same guild (`guild/GuildData`) or the same scoreboard team (no new party system), aim within 6 blocks of each other's target point and press U within 30 ticks. Costs `cost_each` from both, cooldown 1200 ticks. Data: R4 raids. Callout with both names. **Raid collection (Evan picked):** Records tab section listing every raid in `raids/`; found ones show name, partner school and first-found date, unfound ones show a silhouette and "???" (the generic raid is not listed). Saved in `MagicData.Records` as a list of raid ids (add the field in 3.1 with the other schema 9 fields).

### 3.12b Playtest follow-ups (Evan, Dec 11)
- **Model (Evan's Codex):** GPT-6.2 Sol (Medium). Evan placed this later in Phase 3 (after 3.12, before the 3.13 balance pass).
- **Branch:** `magic/playtest-dec11-part2` already holds `HANDOFF.md` with the code map for each item. Merge main into it first. Part 1 of the playtest list shipped in PR 94.
- **Iron Hide plates:** 5 iron plates circle the beast for 3 s; each hit taken removes one plate (and is blocked).
- **Requip partial forms (canon armours):** one that grants its own spells like Animal Soul (Black Wing Armor) and one that works like a movement form with effects imbued (Flight Armor: speed while worn, drains Mana).
- **Dark Écriture: Darkness** full form (Freed), and a **Heavenly Body** form (no canon form: Claude proposes an original name for Evan's OK first).
- **Bug:** the full Beast Soul still shows after you leave it (find what lingers: body look, scale, HUD, bar).
- **Movement spells (Evan picked: own dodge key, outside the 4 slots):** 2 per school, a rookie one (short dash in the school's style, low Mana, about 1.5 s cooldown, brief shot pass-through) and one at rank C (school-specific). Claude posts the 44 names for Evan's OK before this step starts.

### 3.12c Exceed companions for Dragon Slayers (Evan, Dec 11)
- Dragon Slayers get no movement form. Each gets an Exceed companion instead (canon: Happy, Carla, Pantherlily, Lector, Frosch) that carries its Slayer with Aera. **Real flight** (Evan, Dec 11): the Exceed lifts its Slayer and flies, with wing beats and climbing like a full transformation, not a glide. Design and any original names need Evan's OK before building.

### 3.13 Balance pass
- **Model (Evan's Codex):** GPT-6.2 Sol (Medium).
- Run `/fc balance report`, bring every move inside its band (the 3.0 warning becomes a failure), keep "nerfed moves regain power with move level" (step 2.16). Playtest checklist for Evan and Brad.
- **Flagged by the 3.0 report (Evan agreed, Dec 10: fix here, not before):** too strong (band about 37-50 power): Rock Avalanche 81, Storm Bringer 79, Water Lock 77, Ice-Make: Snow Dragon 73, Water Slicer 67, High Speed: Rush 66. Too weak: Sensory Link 14, Darkness Stream 16. Epic item spells score below Rare ones; rarer items should carry stronger spells. Area volleys (Ricochet, Card Storm, Circle Sword, Sword Storm) land only one shot per target because of Minecraft's hit immunity; decide whether that is intended.
- **Movement forms (Evan, Dec 11):** Lightning Travel is too strong, the same problem Teleport: Blink had (Blink now costs 12 Mana with a 2 s cooldown). Start from 14 Mana and a 2.5 s cooldown, and check every movement form's cost, drain and cooldown against each other.

### 3.14 Load test
- **Model (Evan's Codex):** GPT-6.2 Astra.
- GameTest with 20 fake players casting random loadout moves for 60 s: server tick p95 < 25 ms, client particle caps hold (look-update.md budget). Report numbers. Then Phase 3 is done; Evan decides on the release.

## 5. Risks and how the plan handles them

| Risk | Handling |
| --- | --- |
| Teachers so rare nobody can test them | `/fc teacher spawn`, `/fc lost offer`, `/fc lost tartaros`; spawn rolls live in data, tunable without code. |
| A big teacher spawns inside a base | Only in an existing air pocket, never within 48 blocks of a bed, respawn anchor or guild hall. |
| Switching wipes progress by accident | Two-step confirm on the offer card ("Switch", then "Yes, restart my magic"). |
| Lost Magic out-classes Phase 1 schools | Every Lost move must sit inside its 3.0 band; the 1st gen +10% counts in the score. |
| Protocol drift | Bump the protocol only in steps that add payloads (3.1 offer card, 3.7 power-up, 3.12 raid) and say so in the PR. |
| Old saves | Schema 9 migration test in 3.1; every later step re-runs `MagicPersistenceTest`. |
| Brad's area | No blocks or structures in Phase 3; Brad gets the entity ids and spawn rules for his lairs. |

## 6. Names waiting for Evan

Collected from R1 to R4 (all marked **original** or *(check)* there): the 7 memento item names, the rumour lines, Fire God's Scythe and Fire God's Explosive Flame (the wiki says these are fan names), Poison Mist, Shadow Step (if no canon dive name), God Slayer Heal, Black Lightning Ball, Lightning God's Armour, Crash Wave, Crash Fist, Shatter Line, Memory Copy, Memory-Make: Absolute Memory, Embodied Beast, Iron Maiden, God's Wrath, the two original dragons (Lightning, Poison), ~22 original silver keys, raid names (Fire and Ice, Water and Ice, Tidal Star, Twin Sky, Iron Flame), and original Requip/Guns/Card item names. Approved (Evan, Dec 10): 3.8b names "Weapon Arts", "Requip Strike" and the six default arts (Dash-Slash, Lunge, Cleave, Slam, Fan Shot, Charged Shot). Ask once per step, in a batch.

## 7. Prompt Evan can paste

> You are implementing FairyCraft Phase 3, step 3.N: <title>. Read AGENTS.md sections 2, 3 and 3a, then docs/magic/phase-3-plan.md sections 0 to 3 and the step 3.N section, then only the files that section names. Use docs/magic/research/phase3-canon.md for names. Work on branch magic/step-3.N-<topic> with HANDOFF.md and frequent pushed checkpoints. Don't merge, tag or release. Report with the AGENTS.md section 7 template.

## Queued for Phase 4

### Second Origin at Prestige I (Evan, Dec 15)
- **When:** Phase 4 (Evan, Dec 15), not Phase 3. Nothing here is built in Phase 3.
- **Release:** the moment a mage reaches Prestige I, their Second Origin is released: a short eruption (about 1.5 s, no casting, like the power-up eruption from 3.7), a "Second Origin" title and a sound. Mages already at Prestige I or higher get it on their next login.
- **Effect (Claude's numbers, change if Evan objects):** +25% max Mana and +25% Mana regen, permanent. Stacks with prestige damage (+12% per prestige, 3.x).
- **Aura:** a Second Origin aura in the school's colours, built on PrestigeMotes so it grows with each prestige after I (Evan, Dec 13: element animation around the player grows the higher they go). Shown while in combat (cast or hit in the last 5 s) and during the release; a K menu toggle hides it. Non-Lost mages keep it small; Lost Magic can be bigger.
- **Arc of Time (Evan, Dec 15):** "Second Origin Release" stays a pool move and becomes a 10 s boost on top of whatever the target already is: allies in 8 blocks get the Second Origin aura and an extra +25% Mana regen and -1 Mana cost for 10 s, stacking with their own Second Origin if they have one (below Prestige I it is a taste of it). Cooldown stays 90 s.
- **Tests:** prestiging to I triggers the release once and raises max Mana by 25%; a Prestige II save gets it on load; the aura toggle hides it; the Arc of Time boost stacks on a Prestige II ally and ends after 10 s.
