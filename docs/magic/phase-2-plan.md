# Phase 2 implementation plan (for Gemini, Claude and Codex)

Written 2026-12-08 by Claude for Evan. This file is the **working plan for Phase 2**. It replaces sections 8 to 15 of [codex-implementation-plan.md](codex-implementation-plan.md) where they disagree, and it also starts with a short review of Phase 1 and one hardening step (1.7) to finish first.

Every step below is sized so one agent session can finish it, or hand it off cleanly. Each step names its branch, files, tasks in checkpoint order, tests and acceptance list. If something here disagrees with [AGENTS.md](../../AGENTS.md), AGENTS.md wins.

---

> **SCOPE (Evan, Dec 8 2026 20:21 UTC): Phase 2 is ONLY the magic system.** Do not build quests, story arcs, trials, dailies, drop sources, NPCs, Wizard Saint seats, leaderboards or any other content. Where the magic needs something from content, build a hook instead: a per-form `unlocked` flag, an Arsenal `grant(player, item)` call, a `prestige(player)` action, XP and mastery `award(...)` calls, each with an op-only command for testing. Until content exists: forms unlock automatically at their Prestige (stand-in, config `forms.autoUnlockAtPrestige=true`), prestige is triggered by `/fc prestige` at Lv 100.
>
> **Phase 2 step map (supersedes section 2.1 and any later numbering below):** 2.0 behaviour audit (merged 3477ace) · 2.1 move engine, 4 Misc magics, combat feel (0.8.7) · 2.2 power scale (0.8.8) · 2.3 levels, ranks, XP (0.8.9) · 2.4 seven stats (0.8.10) · 2.5 player menu K: Character, Techniques, Forms, Arsenal, Records (0.8.11) · 2.6 loadout (0.8.12) · 2.7 Arsenal system + learning moves, grant hooks (0.8.13) · 2.8 Celestial and Requip Arsenals (0.8.14) · 2.9 Ethernano (0.8.15) · 2.10 move tiers (0.8.16) · 2.11 prestige and forms with unlock flags (0.8.17) · 2.12 combinations (0.8.18) · 2.13 Unison Raids, nearby-ally check (0.8.19) · 2.14 wave 2: pools to 15 + Arsenal data (0.8.20–23) · 2.15 wave 3: pools to 30 + all keys and Legendary armours as data (0.8.24–27).
>
> **Moved to a later content phase:** story-arc form quests, Zodiac trials, Star Dress quests, S-Class Trial event, training trials/dailies/sparring/ghost runs (old 2.11), Arsenal drop sources (shops, chests, bosses, guild jobs, blacksmith, stargazing, places of power), dark-mage and boss content, Wizard Saint seats (old 2.13), parties, leaderboards, season reset, load test (old 2.17).

> **Current version (Dec 8 2026, v3):** the styled plan page https://claude.ai/artifact/WexUdWQdwU88WbTbxWdm9U is ahead of this file. It adds step 2.0 (below), renumbers the build to 2.1–2.18 (0.8.7–0.8.30), the gentler power scale (100 HP, x10 monster bonus), the Arsenal, Celestial stages, forms earned through story-arc quests opened by each Prestige (research R7), and all 12 Zodiac keys earnable by every Celestial mage (one of each, no replicas; Evan Dec 8 19:10). Evan approved the R1 descriptive Misc names and the power numbers. This file gets fully synced before Gemini starts 2.1; step 2.0 below is final.

## 0. How to use this plan (read first)

### 0.1 Before every step

1. Read [AGENTS.md](../../AGENTS.md) in full, then the step's section here, then the style guide and VFX spec sections it links.
2. Check whether the step's branch already exists: `git fetch origin && git branch -r | grep step-2.`. If it exists, **resume it** from its `HANDOFF.md` (AGENTS.md 3b). Never start over.
3. If it doesn't exist, branch from the latest `main` and push a first `HANDOFF.md` right away.

### 0.2 While working

- **Checkpoint after each numbered task in the step** (each task below is one checkpoint), and at least every 30 minutes. Commit messages start with `WIP:` until the step is done.
- **Keep a 15% token buffer.** When about 85% of your context or usage is spent, stop coding, write a full `HANDOFF.md` (AGENTS.md 3a lists the fields), commit and push. A half-done task with a good handoff is better than a finished task nobody can find.
- **CI is the source of truth for builds.** `.github/workflows/ci.yml` runs `./gradlew build`, the NeoForge GameTests and a bench client on both loaders with screenshots. If your sandbox can't reach the Maven servers, push and read the CI result instead (`gh api repos/EvanSanniT/FairyCraft/actions/runs?branch=<branch>`). Never report a build as green that you did not see green.
- **No loader imports in `common`.** No vanilla particle types, no `RenderType.debugQuads()`. Magic never changes terrain.
- **Every number lives in data or config**, never in Java, from step 2.1 on.

### 0.3 Stop-and-ask gates

Stop, push, and ask Evan (or Brad, for guild and terraforming hooks) when:

- a move needs a name that is not marked ✓ in [research/fairy-tail-reference.md](research/fairy-tail-reference.md). Write the candidates with sources in `HANDOFF.md` and wait. Never invent a name.
- a step needs a guild hall, arena or trial island structure, or a guild API that doesn't exist yet. Use the fallback the step names and note it.
- a number in this plan is marked *(tunable)* and playtesting says it's clearly wrong. Change it in data, and list it in the report.
- you want to push to `main`, merge, tag or release. Always ask Evan or Brad first.

### 0.4 Step template (what each step below gives you)

**Goal** (one line) · **Branch** · **Ships in** · **Depends on** · **Files** · **Tasks** (one checkpoint each) · **Tests** · **Visuals** · **Acceptance** · **Ask first**.

### 0.5 Decisions already made (don't reopen them)

| Topic | Decision (who, when) |
| --- | --- |
| Kits | Every school starts with exactly 2 moves: slot 1 single-target damage, slot 2 AoE or defensive (Evan). Enforced by `KitRules`. |
| Starter cooldowns | 1 second (20 ticks) at most (Evan, 2026-12-07). Learned moves may have longer cooldowns. |
| Controls | **Shift + scroll** picks the move, **R** casts it, **V** leaves a transformation, **K** opens the player menu, which replaces the Ledger (Evan, 2026-12-07 and 2026-12-08). Phase 2 adds **B** hold to charge and **U** Unison Raid. All rebindable. |
| Magic choice | Picked once, on first join, after the Practice Arena. It can't be changed; only Lost Magic or arcane magic adds a second one later (Evan, 2026-12-08). |
| Ice-Make: Shield | Costs Ethernano only on cast, no drain, breaks on the 2nd hit, vanishes when the caster casts another spell (Evan). |
| Transformations | Drain Ethernano continuously while active, no timer; they end when Ethernano runs out or on V (Evan, 2026-12-07). |
| Before Prestige I | Transformations are **partial only**: a beast arm, demon arms and wings, animal ears and paws (Evan, 2026-12-08). |
| Prestige I reward | A **custom base aura** cosmetic, and **full transformations** for magic types that have them (Evan, 2026-12-08). Prestige II to V rewards: TBD, build the hook only. |
| Terrain | Magic hits mobs (not villagers, NPCs, armor stands or own pets) and players where PvP is on. It never places or breaks blocks. Walls and floors are magic shapes with server hitboxes. |
| Categories | Caster, Holder, Transformation, Misc. No kind of magic repeats across categories (Evan, 2026-12-08). |
| First Phase 2 content | Add **High Speed, Teleport, Titan and Sensory Link** to Misc (Evan, 2026-12-08). |
| Stats | Strength, Health, Defense, Ethernano, Magic Power, Focus, plus **Speed** (Evan, 2026-12-07, for dodging; coordinate with Brad's dodge work). |
| Levels and ranks | 100 levels per run, ranks D→C→B→A→S, S-Class Trial to prestige, Prestige I to V shown as a Roman numeral only, 10 Wizard Saint seats per server earned competitively (Evan, 2026-12-05/06). |
| 0 Ethernano | Magic Deficiency: no casting and plain vanilla stats until 5% Ethernano returns (Evan). |
| Loadout swaps | Only at the guild hall (Evan). Brad builds the hall; magic asks a hook. |
| Move names | Canon first, then original names in the school's pattern, marked `"canon": false`, each approved by Evan. Starters are canon only. |
| Versions | Patch bumps only (0.8.5, 0.8.6, …). Evan alone decides 1.0.0. |

Numbers marked *(tunable)* in this plan are Claude's proposals. Evan has not fixed them.

---

## 1. Phase 1 review: is it good enough?

Checked on `main` at `778d8f1` (0.8.3), plus the 0.8.4 category branch (`magic/step-1.6-school-categories`, PR #51).

### 1.1 Verdict

**Good enough to build Phase 2 on, after one short hardening step (1.7).** The game side is in good shape. The engine side would not survive Phase 2 as it is.

What is solid:

- All starting schools have canon two-move kits, checked by `KitRules` and `StarterBalanceSheetTest`, with the 1-second starter cooldown cap.
- Move numbers live in JSON (`data/arcaneguilds/magic/moves/*.json`), and saves migrate (schema 2).
- The look toolkit (`magic/client/fx/`: MeshFx, Seals, Trails, Impacts, Poses, Decals, FxBudget) exists and is covered by unit tests. Nothing uses vanilla particle types or `debugQuads`.
- Both loaders build in CI, GameTests run in CI, and the bench client takes screenshots on each loader.
- The server pack is real: start scripts, backup script, example config, handshake that rejects mismatched builds.
- Practice Arena (try before you pick) is in.

### 1.2 What isn't good enough, and the fix

| # | Problem (what I checked) | Why it matters for Phase 2 | Fix | Where |
| --- | --- | --- | --- | --- |
| R1 | **Every move is hard-coded.** `magic/Move.java` is a Java enum that duplicates the JSON numbers ("these numbers mirror the move JSONs"). `Casting.commit` is a 1,228-line file that picks behavior with `if (m == Move.X)` chains, and `client/LedgerEffects.java` (1,265 lines) does the same for visuals. | Phase 2 grows from about 40 moves to about 690 (19+4 schools × 30). Adding each one by editing three giant files is slow, error-prone and impossible to hand off. The enum and JSON can also drift apart silently. | A **data-driven move engine**: each move JSON names a server `behavior` and a client `fx` preset; Java holds about 20 reusable behaviors, not one branch per move. The enum goes away. | Step 2.1 part A |
| R2 | **Per-player cast state sits in 11 static `WeakHashMap<ServerPlayer, …>` maps** in `Casting` (holds, forms, guards, flights, auras…). | Forms that drain Ethernano, charging, tiers and combos all add state. Scattered maps leak or reset on respawn, and nobody can see a player's whole state in one place. | One `CasterState` object per player (held by `MagicData` or a server-side map keyed by UUID), cleared on death, logout and dimension change in one place. | Step 1.7 |
| R3 | **Legacy level system.** `MageLevel` derives a level 1–10 from Ledger jobs and scales damage and mana. | It clashes with Phase 2's 1–100 levels and stats. Two level systems will confuse players and code. | Keep it working until step 2.2, which migrates it into the new XP and removes it. Mark it `@Deprecated` in 1.7. | 1.7, 2.2 |
| R4 | **Partial vs full transformations is new (Evan, 2026-12-08)** and the current starter forms were built before it. | Prestige I must visibly unlock "full" forms, so the starters must clearly read as partial. | Audit Satan Soul, Beast Arm: Iron Bull, Beast Soul: Lizardman and Animal Soul: Cat/Penguin. Each must be arms, wings, ears, tail or scales on the player, never a whole new body. Write the rule in the style guide. | Step 1.7 |
| R5 | **First-person framing.** In the L7 wind-up screenshots (`magic/look-l7/moves-close-windup.jpg` in project files), the seal sits at the screen's right edge and is often half cut off. | The caster's own view is what players see most. A clipped seal looks like a bug. | Anchor the first-person seal lower and nearer the centre (about 60% across, 65% down), scaled to fit; third-person unchanged. | Step 1.7 |
| R6 | **Test coverage gaps.** NeoForge GameTests reference 37 of the 40 starter moves on main, and there is no screenshot set for the 9 schools added in step 1.4 or the Misc tab. | AGENTS.md section 6 asks for a GameTest per move, and Phase 2 reuses these as regression tests for the engine refactor. | One GameTest per starter move (damage, target filter, cooldown, cost), and add the 1.4 and Misc schools to the bench scene list so CI screenshots them. | Step 1.7 |
| R7 | **HUD text is Phase 1 sized.** `SpellHud` shows 2 slots and "Mana:" (PR #49 open). | Phase 2 needs up to 4 slots, rank, XP and a form chip. | No change now; step 2.4 replaces it with the side panel. Merge #49 as is. | 2.4 |

**Recommendation:** do step 1.7 (below), release it as 0.8.5, and call Phase 1 done. Everything else waits for Phase 2.

### 1.3 Step 1.7: Phase 1 hardening

- **Goal:** make Phase 1 a safe base: one place for cast state, partial forms, readable first-person seals, full test coverage.
- **Branch:** `magic/step-1.7-hardening` · **Ships in:** 0.8.5 · **Depends on:** 0.8.4 (step 1.6) merged.
- **Files:** `common/.../magic/Casting.java`, new `common/.../magic/CasterState.java`, `magic/MageLevel.java`, `magic/client/PlayerFormLayer.java`, `magic/client/fx/Seals.java`, `magic/client/LookScenes.java`, `neoforge/.../test/*Tests.java`, `docs/magic/visual-style-guide.md`.
- **Tasks:**
  1. Create `CasterState` (holds, delayed hits, aura, sweeps, landings, pending tell, form, guard, flight). Move the 11 maps into it, one map `UUID → CasterState` in `Casting`. One `Casting.clear(player)` called on death, logout and dimension change. No behavior change.
  2. GameTests: one per starter move that isn't covered yet (cast at a zombie in a test structure; check damage range, that a villager and armor stand are not hit, cooldown, Ethernano cost). Add a test that a form survives a dimension change but not death.
  3. Partial forms audit: list what each starter form draws. Anything that replaces the whole body becomes a partial attachment (arms, wings, horns, tail, ears, scales). Add a "Partial and full transformations" section to the style guide: partial = attachments on the vanilla player model; full = whole-body silhouette change, Prestige I only.
  4. First-person seal anchor (R5) in `Seals`/`CastFx`, behind a single constant so it can be tuned. Bench screenshots in first person for 3 moves before and after.
  5. Add the step 1.4 schools and the Misc tab to `LookScenes` so CI's bench client screenshots every starter move on both loaders.
  6. Mark `MageLevel` `@Deprecated` with a note pointing at step 2.2.
- **Acceptance:** CI green on both loaders; one GameTest per starter move; bench screenshots of every starter move; no full-body form before Prestige I; seals fully on screen in first person; a 0.8.4 save loads.
- **Ask first:** merging and the 0.8.5 release.

---

## 2. Phase 2 overview

**Goal:** a mage grows from a D-rank rookie to a Wizard Saint, learns spells from a pool of 30 per magic, equips up to 4, and fights alongside other players with combinations and Unison Raids. Only non-Lost magic. Lost Magic and power-up forms like Dragon Force stay in Phase 3.

**Every step moves both the mod and the server.** A step isn't done until its server part works on a dedicated server on both loaders.

### 2.1 Step map

Small steps, each one release. Content-heavy waves are split into batches so a session can finish one.

| Step | What players get | Ships in | Depends on |
| --- | --- | --- | --- |
| 2.0 | Pre-step: Phase 1 behaviour audit (magic collision, every shield blocks like Ice-Make Shield, traps hold, one GameTest per move) | 0.8.6 | 1.7 |
| 2.1 | Four new Misc magics (High Speed, Teleport, Titan, Sensory Link), on a new data-driven move engine | 0.8.6 | 1.7 |
| 2.2 | Levels 1–100, ranks D to S, XP from fighting and guild jobs, rank-up moment | 0.8.7 | 2.1 |
| 2.3 | Seven stats with growth per magic type, mage baseline, Magic Deficiency | 0.8.8 | 2.2 |
| 2.4 | Side stat panel and the tabbed player menu on K (replaces the Ledger) | 0.8.9 | 2.3 |
| 2.5 | Learned moves and the 4-move loadout (Techniques tab), swaps at the guild hall | 0.8.10 | 2.4 |
| 2.6 | Learning moves (training mastery, Spell Scrolls, Spell Tomes) and pool wave 1 (2 new moves per magic) | 0.8.11 | 2.5 |
| 2.7 | Charging (B), overcharge, Ethernano growth, Second Origin, school passives | 0.8.12 | 2.3 |
| 2.8 | Move tiers 1–5 and mastery effects | 0.8.13 | 2.6 |
| 2.9 | Training: school trials, dailies, sparring, dummy | 0.8.14 | 2.6 |
| 2.10 | S-Class Trial, Prestige I–V, Prestige I aura and full transformations | 0.8.15 | 2.9 |
| 2.11 | Wizard Saint seats | 0.8.16 | 2.10 |
| 2.12 | Chains and magic combinations between players | 0.8.17 | 2.6 |
| 2.13 | Parties and Unison Raids | 0.8.18 | 2.12 |
| 2.14 | Pool wave 2: every pool to 15 (4 batches) | 0.8.19–0.8.22 | 2.8 |
| 2.15 | Server progression launch: anti-farming, leaderboards, season tool, load test | 0.8.23 | 2.11, 2.13 |
| 2.16 | Pool wave 3: every pool to 30 (4 batches) | 0.8.24–0.8.27 | 2.14 |

Steps 2.7, 2.9 and 2.12 only depend on earlier foundations, so two agents can work them in parallel on separate branches if Evan wants. Release numbers are a guide: if Evan bundles two steps in one release, fine.

### 2.2 Shared rules for all Phase 2 steps

- **Server authority.** The server owns XP, stats, learned moves, loadout, tiers and prestige. The client only sends intents (`ModNetwork.Intent`). Every step that adds synced data bumps the network protocol in `Handshake`.
- **Saves.** `MagicData.SCHEMA` goes 2 → 3 in step 2.2 and bumps again only if needed. Every migration has a JUnit test that loads the previous schema.
- **Config.** Every number goes in `config/arcaneguilds-progression.toml` (new, via `core/config/ServerConfig`) or in data JSON. Ops can reload with `/arcaneguilds reload`.
- **Events for guilds.** Magic fires Architectury events in `common/.../core/event/MagicEvents`: `MOVE_CAST`, `MOVE_HIT`, `MOVE_KILL`, `XP_GAINED`, `LEVEL_UP`, `RANK_CHANGED`, `MOVE_LEARNED`, `TRIAL_RESULT`, `PRESTIGE`, `SAINT_SEAT_CHANGED`. Guild code listens and never imports magic internals.
- **Hooks magic reads from guilds** (Brad implements, magic ships a fallback): `GuildHooks.guildOf(player)`, `GuildHooks.isAtGuildHall(player)`, `GuildHooks.partyOf(player)`, `GuildHooks.jewel(player)`.
- **Visuals.** Every new move or player-visible feature gets a [vfx-specs-phase-2.md](vfx-specs-phase-2.md) entry before code (copy it into `docs/magic/` from the project files the first time a step needs it). Effects show on everyone's screen; only shake, FOV and HUD are personal. Stay within the performance budget in [look-update.md](look-update.md).
- **PvP.** Stat bonuses in PvP scale by `pvpStatScale` = 0.5 *(tunable)*. Control effects on players: root or stun 1.5 s max, slow 3 s, blind 2 s; the same control on the same player within 10 s lasts 50%, then 25%, then 10 s immunity.

---

## 3. Phase 2 steps

### Step 2.0 (pre-step): Phase 1 works like it looks

Evan (Dec 8 2026): before any Phase 2 work, every Phase 1 move must behave the way it looks. Ice-Make: Shield is the reference. Nothing else in Phase 2 starts until this step is merged.

**Rules to enforce**
- Magic collision on: every projectile and beam stops at the first solid block, enemy magic wall or body in its path. No spell damages through a wall. Own spells pass own walls (existing rule).
- Every defensive wall (Ice-Make: Shield, Iron Rock Wall, Solid Script: Guard, Dark Écriture: Reflection, X Formation) is solid: it blocks players, mobs, arrows and enemy spells, keeps its hit limit and shatters visibly. Reflection and X Formation currently only catch hits (no solid parts, `Casting` frontal barrier path): give them solid parts like `IceWallPart.raise`.
- Storm Mail weakens enemy spells as well as vanilla projectiles; Satan Soul and Lizardman apply their damage cut.
- Traps (Purple Net, Water Lock, Gravity Change) really hold players and mobs for their duration.

- Ledger text must be readable (Evan, Dec 8 19:29: "near illegible"). `MagicChoiceScreen` stays as the first-join pick screen after step 2.5. First add a bench scene that screenshots it at GUI scales 2, 3 and 4 and in the compact layout, then fix the cause. Suspects from the code: the wrapped help text in `render` is not measured, so it can run into the "Cast [R]" line and the Tell/Move/Result art (the `by > ty + 22` check only counts the move lines); text drawn over the scaled 480×256 `magnolia.png`; any menu blur drawn over the text. Rules: no text over art or other text, ink 0xff38271d (or darker) on the plain parchment only, measure wrapped text with `font.split`, and the step 2.5 player menu follows the same rules.

- Ledger layout more organised (Evan, Dec 8 19:32, screenshot): framed list panel, framed details sheet with move slips and roles, centred empty state, footer divider. Started as WIP on `magic/step-2.0-behaviour-audit` (PR 54).
- Fire magic colours per spell (Evan, Dec 8 19:38, replaces his 19:33 purple-red mix): not every Fire spell purple. Macao's canon purple moves (Purple Rain, Purple Net) stay purple; other Fire moves use normal orange-red fire; one AoE pool move is a green stink cloud: no direct damage, applies Nausea and Poison. Canon basis: Rainbow Fire (Totomaru, Romeo) has a flame that "gives off a foul odour" (fandom Rainbow_Fire_(Magic)); green colour is Evan's. Name is original until Evan approves it (canon:false). Colour becomes a per-move field (fx tint) instead of one `SchoolFx.FIRE` palette.
  - Name approved (Evan, Dec 8 19:40): **Rainbow Fire: Stink Flame** (green AoE, no damage, Nausea + Poison).
  - Vary colours across the whole Fire pool, starters included (Evan, 19:40). Draft palette, canon users in brackets: purple = Purple Flare (Macao: Purple Rain, Purple Net); orange-red = ordinary fire (Bora's Prominence: Red Shower, Hell Prominence; verify names in R3); blue = cold Blue Fire that slows (Romeo); green = Stink Flame; rainbow = Rainbow Fire as the rank-B signature (Romeo, Totomaru). Purple Net may get a red-orange outer ring so the two starters differ (Claude's suggestion, Evan to confirm in game).

**Split:** Claude writes the per-move expected-behaviour checklist (`docs/magic/research/phase1-behaviour-checklist.md`). Gemini fixes the code and adds one GameTest per move in batch `behaviour` (wall blocks a test arrow and a test spell; trap target does not move; spell does not pass a wall).

**Done when:** every move in the checklist has a passing GameTest on both loaders, CI green, bench frames reviewed. Ships as 0.8.6 with Evan's or Brad's yes.

### Step 2.1: the move engine, then four Misc magics

**Goal:** moves are defined entirely in data, and the four new Misc magics prove it. Evan asked for the Misc magics as the first Phase 2 step; the engine is part A because adding them the old way would add eight more hard-coded branches (R1).

- **Branch:** `magic/step-2.1-move-engine` (from main @ 3477ace) · **Ships in:** 0.8.7 · **Depends on:** 2.0 (merged to main 3477ace, Dec 8; not yet released, Evan: release later: its `SpellShot` travelling shots, pins, solid barriers and per-move `fx.tint` become behaviors and presets here, and its `BehaviourTests` must keep passing unchanged).
- **Files:** `magic/Move.java` (removed), `magic/Casting.java`, new `magic/behavior/*.java`, `magic/kit/MoveDef.java`, `magic/kit/KitJson.java`, `magic/kit/KitCatalog.java`, `magic/client/LedgerEffects.java`, `magic/client/fx/MoveShapes.java`, `KitShapes.java`, `Step14Shapes.java`, `data/arcaneguilds/magic/moves/*.json`, `schools/*.json`, lang file.

**Part A: engine (no player-visible change)**

The move JSON gains two fields:

```json
{
  "title": "Ice-Make: Lance",
  "school": "arcaneguilds:ice_make",
  "slot": 1, "role": "single_target", "shape": "bolt",
  "behavior": { "type": "arcaneguilds:projectile", "count": 1, "speed": 2.4, "pierce": 0 },
  "fx": { "preset": "arcaneguilds:ice_lance", "seal": "ice_make", "tint": "#9fe8ff" },
  "element": "ice", "damage_type": "magic",
  "cast": { "type": "charge", "windup_ticks": 10 },
  "cost": 17, "cooldown_ticks": 20, "damage": 6, "range": 24, "radius": 0
}
```

- **Behaviors** (server, `magic/behavior/`): one class per kind, registered by id. Start with what the starter moves already do: `projectile`, `hitscan`, `strike`, `cone`, `lane`, `burst`, `rain`, `delayed_burst`, `wall` (IceWallPart-style hitbox), `shield` (guard with hit count), `aura` (self buff), `form` (transformation with drain), `bind` (water lock, pain hold), `dash`, `summon`, `finisher` (needs a form; Soul Extinctor). Each behavior reads its parameters from the JSON and has a JUnit test for its maths.
- **FX presets** (client): the existing per-move shape code becomes named presets (`ice_lance`, `ice_shield`, `purple_rain`, …) in a registry. A preset gets the move's tint, seal and radius from JSON, so new moves can reuse a preset with a new colour.
- A move with an unknown behavior or preset fails `KitRules` at load, with a clear log line.
- **Tasks:**
  1. Add `behavior`, `fx`, `element`, `damage_type` to `MoveDef` and every move JSON (about 40). `KitRules` validates them.
  2. Build the behavior registry and port behaviors one family at a time (projectiles, then areas, then guards and walls, then forms and finishers). After each family: run the step 1.7 GameTests, which must pass unchanged.
  3. Port the client side to the preset registry the same way.
  4. Delete `Move.java`. The Ledger, HUD and network read `KitCatalog` only.
  5. Bench screenshots of all starter moves: they must match the step 1.7 set.

**Part B: four Misc magics**

Names approved by Evan (Dec 8 2026; descriptive names allowed where canon has none). Sources in `research/r1-misc-magics.md`.

| School id | Canon user | Slot 1 (single target) | Slot 2 (AoE or defensive) | Behaviors |
| --- | --- | --- | --- | --- |
| `high_speed` | Jet | **Falcon Heavenward** (canon): rush in, kick that launches the foe | **High Speed: Rush** (descriptive, AoE): dash through a line of foes, hitting each | `dash` + `strike`; `dash` with `pierce` |
| `teleport` | Mest Gryder | **Direct Line** (canon): blink behind one foe in sight and strike | **Direct Line: Rescue** (descriptive, defensive): blink up to 8 blocks out of an attack, or swap an ally out of one (canon Wendy rescue) | `blink` (range param) + `strike`; `blink` self/ally |
| `titan` | Makarov | **Giant: Fist** (descriptive, canon ch. 215): one arm grows huge and punches | **Giant: Stomp** (descriptive, canon wave kick): giant leg stomp, AoE shockwave, no terrain change | `strike` + `burst`; partial enlargement only (scale attribute on the limb visual), full giant form waits for Prestige I quests |
| `sensory_link` | Meredy | **Maguilty Sodom** (canon): teal blades that hit the sense of pain | **Maguilty Rays** (canon, AoE): volley of yellow blades | `projectile` (SpellShot) + `rain` |

Pool moves for later waves: Sensory Link, Three Spread Sensory Link (signature), Maguilty Water (Unison Raid, step 2.15).

- **Tasks (continued):**
  6. ~~Research and name approval~~ done (table above).
  7. Write each school JSON (`"path": "misc"`) and its 2 move JSONs, using only existing behaviors where possible. High Speed fits `dash` + `strike`; Teleport fits `dash` (blink) + `strike`; Titan fits `strike` (giant fist) + `burst` (stomp), scaling the caster's model while the move plays; Sensory Link fits `bind` (link: damage to one target is shared to linked foes) + `rain`. If a new behavior is truly needed, add it once in a reusable form (for example `blink` with a parameter for range).
  8. VFX spec rows for the 8 moves, then FX presets (reuse and tint first).
  9. GameTests per move; add the four schools to the pick screen, Practice Arena and balance sheet.
**Part C: combat feel (Evan approved all four, Dec 8 2026 20:15 UTC)**

  10. **Element advantage in clashes.** Moves get `element` (part A). When two `SpellShot`s clash within 25% of each other's damage, the element decides: water > fire, fire > ice, ice > water, lightning > water (table in `magic/kit/Elements.java`, data-driven so later elements slot in). Advantage counts as +50% damage for the clash only. No advantage = old rule (equal bursts, stronger continues weakened).
  11. **Clash struggles.** A head-on clash (shots meeting within 30° of opposite) opens a 10-tick struggle: both shots freeze at the meeting point, a 3-tick hit pause and both casters' seals flare (`clash` fx phase, plus a new `struggle` phase). Each recast of a move by either caster during the window adds that move's damage to their side (costs Ethernano as normal). Highest side wins and its shot continues with the difference; a tie bursts both. Server-only logic; works on mobs that never recast.
  12. **Break free from traps.** Pinned players (Water Lock, Purple Net, Gravity Change) can turn and cast but not move. Pressing jump while pinned spends 15 Ethernano to break free early (cooldown 2 s, shows a `breakfree` fx burst). Mobs can't break free. Damage-over-time holds stop when broken.
  13. **Rainbow signatures.** Every magic's rank-B signature move uses `fx.tint: "rainbow"` (built in step 2.0) as an outer accent on its own palette, so everyone recognises a signature. `KitRules` checks that each school has at most one rainbow move and that it is the signature.

- **Tests:** behavior JUnit tests, all starter GameTests unchanged, 8 new GameTests, GameTests for element wins, a struggle won by recasting, a trapped player breaking free (and a mob that can't), balance sheet within 15% of role targets.
- **Acceptance:** `Move.java` is gone; adding a move needs only JSON, lang and (optionally) a preset; the 4 Misc magics are pickable, pass `KitRules` and look right in bench screenshots on both loaders; 0.8.5 saves load.

### Step 2.2: levels, ranks and XP

**Goal:** every mage has a level from 1 to 100 and a rank from D to S, earned by fighting and guild work.

- **Branch:** `magic/step-2.2-levels` · **Ships in:** 0.8.7 · **Depends on:** 2.1.
- **Files:** `magic/MagicData.java` (schema 3), new `magic/progress/Progression.java`, `XpCurve.java`, `MageRank.java`, `XpSources.java`, `core/event/MagicEvents.java`, `core/config/ServerConfig.java`, `core/command/ModCommands.java`, `magic/MageLevel.java` (removed), `magic/client/SpellHud.java`.
- **Rules:**
  - Total XP to reach level L is `L³ / 20`, times `1 + 0.2 × prestige` (Evan: each prestige is harder).
  - Ranks by level: **D 1–49, C 50–59, B 60–69, A 70–84, S 85–100**. D 1–49 and S from 85 are Evan's; the C, B and A cut-offs are Claude's fill-in *(tunable, confirm with Evan)*.
  - Shown as total and rank level: "Lv 63 · B 4".
  - XP never drops, including on death. Level 100 stops until the S-Class Trial (step 2.10).
- **XP sources** *(all tunable)*:

| Source | XP | Limit |
| --- | --- | --- |
| Move hits a mob | 4 per target | 3 targets per cast count |
| Move kills a mob | `10 × max health / 20`, min 5, max 60 | bosses 200, once per boss type per day |
| Move hits a player | 6 | once per attacker and target pair per 60 s |
| Guild job completed (`GuildHooks` event) | 300 at the mage's rank, otherwise 150 | the biggest source by design |
| Training dummy | 2 | 400 per in-game day |

- **Tasks:**
  1. `XpCurve`, `MageRank`, JUnit for the curve, rank boundaries and prestige multiplier.
  2. Schema 3 in `MagicData`: `level`, `xp`, `prestige` (0), plus a migration. Players with an old `MageLevel` get the XP for an equivalent level (old level n → new level `5n`, capped at 49 so nobody skips D) *(tunable)*. Remove `MageLevel` and its damage and mana scaling; step 2.3's stats replace it.
  3. `MagicEvents` and `XpSources`: award XP from hits, kills, PvP and the guild job event; fire `XP_GAINED`, `LEVEL_UP`, `RANK_CHANGED`.
  4. Rank-up moment: a circle in the new rank's colour, a seal stamp on the HUD, a server chat line ("<name> is now a C-Class Mage"). VFX spec row first.
  5. Commands: `/arcaneguilds rank get|set <player> <level>`, `/arcaneguilds xp add <player> <n>`. Config for every number.
  6. Minimal HUD: level, rank and a thin XP bar in the current `SpellHud` (step 2.4 replaces it).
- **Tests:** GameTests: a zombie kill gives XP; Lv 49 → 50 fires rank-up D → C; Lv 100 stops; XP survives relog, death and dimension change; PvP pair limit holds.
- **Acceptance:** all of the above on both loaders and a dedicated server; schema 2 saves load.

### Step 2.3: stats, mage baseline and Magic Deficiency

**Goal:** seven stats that grow with level, shaped by the magic type, so a level-80 mage is clearly stronger than a rookie.

- **Branch:** `magic/step-2.3-stats` · **Ships in:** 0.8.8 · **Depends on:** 2.2.
- **Files:** new `magic/progress/Stats.java`, `StatCurve.java`, `Baseline.java`; `MagicData`; `Casting` (damage path); `schools/*.json` (`growth`); loader attribute modifiers via a platform interface if needed.
- **Stats** *(per-point values tunable)*:

| Stat | Per point | Soft cap |
| --- | --- | --- |
| Strength | +1% physical damage (`damage_type: physical`) | 150 |
| Health | +0.5 max health | 150 |
| Defense | damage taken × `200 / (Defense + 200)` | 150 |
| Ethernano | +2 max Ethernano, +0.5% regeneration | 150 |
| Magic Power | +1% magic damage | 150 |
| Focus | −0.4% cooldowns of learned moves and wind-up, capped at −30% (starter cooldowns stay ≤ 1 s anyway) | 75 |
| Speed | +0.2% movement speed and +0.5% dodge window *(hook for Brad's dodge)* | 75 |

- **Soft caps:** points past the cap are worth 50% for the next 50, 25% for the next 100, then 10%.
- **Growth before Prestige III:** 3 stat points per level, split by the school's `growth` weights (7 weights summing to 5). Proposed profiles:

| Profile | Str | HP | Def | Eth | MP | Focus | Speed |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Caster | 0.25 | 0.9 | 0.6 | 1.15 | 1.5 | 0.35 | 0.25 |
| Holder (weapons) | 1.4 | 0.9 | 0.9 | 0.6 | 0.4 | 0.3 | 0.5 |
| Holder (summons, tools) | 0.25 | 0.9 | 0.5 | 1.4 | 1.2 | 0.5 | 0.25 |
| Transformation | 1.4 | 1.1 | 0.9 | 0.7 | 0.3 | 0.2 | 0.4 |
| Misc | 0.6 | 0.9 | 0.6 | 1.0 | 1.0 | 0.4 | 0.5 |

  High Speed and Teleport may lean harder into Speed; each school can adjust as long as weights sum to 5.
- **Free allocation from Prestige III** (built here, switched on in 2.10): a full free reset, then 3 Training Points per level to spend.
- **Mage baseline** (Evan: every mage is above vanilla): +10 max health, 10% damage reduction, +10% speed, +1 melee damage *(tunable)*.
- **Magic Deficiency:** at 0 Ethernano, no casting and plain vanilla stats (baseline and all stat bonuses off) until Ethernano refills to 5% *(tunable)*. When max health changes, current health scales proportionally so nobody dies from the switch. Forms end when Ethernano hits 0.
- **Damage formula:** `base × (1 + Str% or MP%) × tier × overcharge × combination`, then the target's baseline reduction and `Defense`. Minecraft-sized numbers (no thousands of HP).
- **Tasks:** 1. `Stats` and `StatCurve` with JUnit (soft caps, weights sum to 5, 3 points per level). 2. Growth per level, stored in `MagicData`. 3. Baseline and attribute modifiers (health, speed) applied server-side through vanilla attributes, with ids so they can be removed cleanly. 4. Damage formula in the hit path, plus PvP scaling. 5. Magic Deficiency state, a grey cracked Ethernano bar, a sound. 6. `/arcaneguilds stats <player>` and `respec` (op).
- **Tests:** JUnit for all maths; GameTests: a level-up adds the school's growth; 0 Ethernano drops max health to 20 with current health scaled; casting is refused during Deficiency; it ends at 5%.
- **Acceptance:** stats persist and apply on both loaders; Brad is told about the Speed hook (note in the PR).

### Step 2.4: side stat panel and the player menu (K)

**Goal:** players always see who they are on a side panel, and K opens a tabbed player menu in the spirit of Dragon Block C that replaces the Ledger (Evan, 2026-12-08).

- **Branch:** `magic/step-2.4-player-menu` · **Ships in:** 0.8.9 · **Depends on:** 2.3.
- **Why the Ledger goes:** a player's magic is fixed after the first-join pick (only Lost Magic or arcane magic adds another later), so the Ledger's school page has no job left. Everything else it shows moves into the tabs below.
- **Files:** new `magic/client/SidePanel.java`, `magic/client/menu/PlayerMenuScreen.java` and one class per tab; `ClientEvents` (K opens the player menu; the first-join magic pick stays in `MagicChoiceScreen`); `ModNetwork` (server refuses any school change after the pick, except an op command); `SpellHud` (slots move right of the hotbar); textures under `assets/arcaneguilds/textures/gui/`; lang.
- **Look:** parchment and ink, our own art. Mockups: `docs/magic/media/concept/05_side_hud.png` and `06_character_menu.png` (Evan likes them). Spec: [vfx-specs-phase-2.md](vfx-specs-phase-2.md) "Side stat panel" and "Character menu" (extend it with the tab strip before code).
- **Side panel (top-left, can be moved or hidden in options):** rank seal, name, prestige numeral, level ("Lv 63 · B 4"), magic, guild (from `GuildHooks.guildOf`, hidden if none), a form chip while transformed, Health bar (replaces vanilla hearts), Ethernano bar, thin XP bar (replaces vanilla XP bar), status icons.
- **Player menu tabs** (each tab is empty or shows "Coming in 2.x" until its step lands, so the menu ships now and fills up):

| Tab | Contents | Filled by |
| --- | --- | --- |
| Character | player model with guild emblem and current form, rank seal, prestige numeral, level and XP bar, the 7 stats with their bonus (+ buttons and Training Points from Prestige III), lifetime counters | 2.2, 2.3 |
| Techniques | every pool move as a card (learned in colour with tier pips; unlearned as a silhouette with how to learn it), the 4 slots, 3 presets; editing only at the guild hall | 2.5, 2.6, 2.8 |
| Forms | the magic's transformations: partial forms, full forms shown locked with the prestige they need, drain per second and stat changes; Star Dress for Celestial; the aura editor | 2.10, 2.14 |
| Training | mastery bar, the magic's trials with best scores and medals, daily and weekly challenges, mentor letters | 2.9 |
| Guild | guild name, role and jobs through `GuildHooks`; hidden if the player is in no guild or the hook is missing | Brad's guild work |
| Records | combinations found (n / total), Unison Raids unlocked, prestige rewards ("Coming soon" while empty) | 2.10, 2.12, 2.13 |

- **Tasks:** 1. Sync packet for the panel and menu data. 2. Side panel with GUI scale and small-window fit rules. 3. Menu frame with the tab strip, K binding, Ledger screen removed. 4. Character tab. 5. School lock on the server (and an op-only `/arcaneguilds magic set <player> <school>` for support). 6. Options: panel position, hide vanilla hearts and XP (on by default).
- **Tests:** JUnit for layout fit at GUI scales 1–4; GameTest that a school change intent after the pick is refused; bench screenshots of panel and each tab at 1280×720 and 1920×1080 on both loaders.
- **Acceptance:** K opens the menu on both loaders; no Ledger screen is reachable; looks like the mockups; no overlap with hotbar, chat or boss bars; readable at GUI scale 2.

### Step 2.5: learned moves and the 4-move loadout

**Goal:** a mage knows a set of moves and equips up to 4: 2 at rank D, 3 at C, 4 at B.

- **Branch:** `magic/step-2.5-loadout` · **Ships in:** 0.8.10 · **Depends on:** 2.4.
- **Files:** new `data/arcaneguilds/magic/pools/<school>.json`; `kit/KitRules.java` (`validatePool`); `MagicData` (learned moves, loadout, presets); `Casting` (cast from selected slot); `ClientEvents` (Shift+scroll over unlocked slots); new `client/SpellbookScreen.java`; new `block/SpellbookLecternBlock.java`; `ModNetwork` (`LoadoutSync`, `EquipIntent`).
- **Rules:**
  - **Controls don't change:** Shift + scroll cycles through the unlocked slots, R casts the selected move.
  - Any learned move can go in any open slot. At most one signature move equipped.
  - **Swaps only at the guild hall:** `GuildHooks.isAtGuildHall(player)`. Until Brad's hook exists, an op-placed **Spellbook Lectern** block marks a swap spot (8-block radius). A swapped-in move starts with a 3 s cooldown. No swaps within 10 s of taking or dealing damage.
  - Three saved presets per school, switched at the hall. Starters equipped by default.
  - A prestiged mage keeps all 4 slots open and every learned move.
- **Pool file** (one per school; full shape is enforced in strict mode only in step 2.16):

```json
{ "school": "arcaneguilds:ice_make",
  "moves": [
    { "move": "arcaneguilds:ice_make_eagle",  "learn": { "type": "starter" } },
    { "move": "arcaneguilds:ice_make_shield", "learn": { "type": "starter" } },
    { "move": "arcaneguilds:ice_make_lance",  "learn": { "type": "training", "mastery": 5 } },
    { "move": "arcaneguilds:ice_make_snow_dragon", "learn": { "type": "tome", "rank": "B" }, "signature": true }
  ] }
```

  Step 1.6 already put Lance and Snow Dragon in Ice-Make's `pool_moves`: move them into this file.
- **Techniques tab** (player menu, step 2.4): all pool moves as cards. Learned ones in full colour with tier pips (2.8); unlearned ones as a silhouette with how to learn them. Drag a card onto a slot to equip (only at the hall; elsewhere it's read-only).
- **Tasks:** 1. Pool files and `validatePool` (warning mode). 2. Data and sync. 3. Server-side cast from slot with checks (learned, equipped, slot unlocked). 4. Shift+scroll over 2/3/4 slots; locked slots shown with a wax seal and the rank needed. 5. Spellbook screen. 6. Lectern block and hook. 7. Commands: `/arcaneguilds moves learn|forget|list`.
- **Tests:** GameTests: equip and cast from slot 3 at rank C; refused at rank D; second signature refused; swap refused away from a hall or in combat; a forged intent for an unlearned move does nothing.
- **Acceptance:** both loaders, dedicated server; saves keep loadouts through relog and death.

### Step 2.6: learning moves and pool wave 1

**Goal:** players learn their first new moves: one utility move by training, one rank-B signature by quest or reward, for every school.

- **Branch:** `magic/step-2.6-learning-wave-1` · **Ships in:** 0.8.11 · **Depends on:** 2.5.
- **Files:** `pools/*.json`; `moves/*.json`; new `item/SpellScrollItem.java`, `SpellTomeItem.java`; loot tables under `data/arcaneguilds/loot_table/`; new `MagicApi.grantMove(player, move)`; `magic/progress/Mastery.java`.
- **Three ways to learn:**
  - **Training:** reaching a mastery % in the school learns the move with a toast. Mastery = XP earned while using that school.
  - **Spell Scroll** (quest): one per quest move, given by guild jobs and quests through `MagicApi.grantMove` or as an item. Until guild quests exist, scrolls join the request-board reward pool.
  - **Spell Tome** (reward): rarer moves, from bosses, Bellwake treasure and events. Loot tables in data.
  - Scrolls and tomes can be traded; only a mage of that school can use one; a learned move can't be traded.
- **Wave 1 content:** use the table in the older draft (`magic/codex-implementation-plan.md` section 10 in the project files, which Claude will copy into `docs/magic/research/move-pools.md` if asked) as the starting list: one control or mobility move and one rank-B signature per school, 46 moves for 23 schools. Re-check each name against the research file; schools merged or added since (Ice-Make merge, Misc) need their row redone. **Ask Evan** for any row without a ✓ name.
- New behaviors this wave needs: `zone` (lingering area), `beam`, `possess` (control a mob), plus control effects with the PvP caps. Budget for utility moves: damage 0–6, cooldown 120–200 ticks, cost 18–24 *(tunable)*.
- **Batches (one checkpoint each):** Caster schools; Holder schools; Transformation schools; Misc schools.
- **Tests:** a GameTest per new move; JUnit for scroll and tome rules; a scroll from another school is refused.
- **Acceptance:** every school has 2 learnable moves with VFX spec rows, presets and bench screenshots; learning works from all three sources on both loaders.

### Step 2.7: charging, Ethernano growth, Second Origin and passives

**Goal:** Ethernano becomes something you manage: charge it up, grow it, and lean on your magic's passive.

- **Branch:** `magic/step-2.7-ethernano` · **Ships in:** 0.8.12 · **Depends on:** 2.3.
- **Rules** *(numbers tunable)*:
  - Max Ethernano = rank base (D 100, C 130, B 160, A 200, S 250) + 2 per Ethernano point + growth from use (+1 per 40 spent, up to +50). Regeneration +10% per rank above D and +2% per prestige.
  - **Charging (hold B):** half walking speed, a circle spins under the feet with an aura in the school colour (the Prestige I custom aura replaces it in 2.10), Ethernano refills 5× faster. A hit interrupts it; +25% damage taken while charging. Works during Magic Deficiency.
  - **Overcharge:** keep holding at full Ethernano for up to 3 s: the next cast deals up to +30%.
  - **Second Origin (rank S):** the first time Ethernano drops below 10% in combat, it refills to 60% with a burst. 10-minute cooldown.
  - **One passive per school at rank A.** Use the table in the older draft section 11 as a start; rewrite rows for schools that changed (Ice-Make merge, Misc magics) and for forms, which now drain Ethernano with no timer (for example Take Over: forms drain 20% less, instead of lasting longer).
- **Tasks:** 1. Ethernano formula and JUnit. 2. Charge key, state in `CasterState`, aura visuals (VFX spec first). 3. Overcharge. 4. Second Origin. 5. Passives as data (`schools/*.json` `"passive"` with a type and parameters), with 3 sample passives covered by GameTests. 6. Optional balance log CSV (off by default).
- **Acceptance:** others see the charge aura within 64 blocks; charging at 0 Ethernano ends Magic Deficiency faster; Second Origin fires once then cools down.

### Step 2.8: move tiers and mastery effects

**Goal:** moves get better the more you use them.

- **Branch:** `magic/step-2.8-move-tiers` · **Ships in:** 0.8.13 · **Depends on:** 2.6.
- **Rules:** tier 1 to 5 per learned move, shown as pips (never Roman numerals, which mean prestige). Move XP from hits and kills with that move and from training. Each tier: +8% damage, −4% cost. Tier 3: visibly bigger effect (the preset's `scale` param). Tier 5: one mastery effect from the move JSON `"mastery"` (for example Ice-Make: Lance fires 5 lances). Rank caps the tier: D 2, C 3, B 4, A and S 5. Tiers survive prestige.
- **Tasks:** 1. Data and maths. 2. Tier in cast and FX packets (others see bigger tier-3 effects). 3. Mastery effects for every starter move (the 19 Phase 1 kits plus the 4 Misc kits), as behavior parameters, not code branches. 4. Pips on HUD slots and Spellbook cards.
- **Acceptance:** GameTests for tier gain, caps by rank, and 3 sample mastery effects.

### Step 2.9: training that isn't grind

**Goal:** short, scored training activities that are fun on their own (Evan: engaging, not grindy).

- **Branch:** `magic/step-2.9-training` · **Ships in:** 0.8.14 · **Depends on:** 2.6.
- **Rules:** every activity is 1–5 minutes, has a goal and a score, gives most of its reward on the first clear and on daily bests, and has a daily cap.
- **Build in this order (one checkpoint each):**
  1. **Trial framework:** trials as data in `data/arcaneguilds/magic/trials/`: an area, timed waves of targets (training dummies, moving targets, rings), a scoring rule, bronze/silver/gold thresholds. A trial runs in any area marked by an op-placed Trial Banner block, or the Practice Arena until Brad's training grounds exist.
  2. **One trial per school** for this step (the other two per school come with the pool waves). Ideas from the older draft: Ice-Make "Sculptor", Water "Current Run", Fire "Lantern Line", Lightning "Reflex Grid", Card Magic "Full House", Solid Script "Spelling Bee", Guns "Shooting Gallery", Take Over "Beast Course", Celestial "Gate Keeper", Requip "Thousand Cuts", Heavenly Body "Constellation", plus High Speed "Blur Run", Titan "Giant Steps", Teleport "Blink Maze", Sensory Link "Linked Targets". VFX and HUD spec rows first.
  3. **Training Dummy** block: damage numbers, move XP, daily cap.
  4. **Sparring:** `/spar <player>`: a ring appears, nobody dies (the loser drops to 1 HP), both get capped XP.
  5. **Daily challenges:** three rotating ones and one weekly, shown in the Training tab and side panel.
- **Creative extra (Evan may cut): Ghost runs.** A trial records your best run as a faint ink silhouette that races you next time, and guildmates can race each other's ghosts. Cheap to build (position samples every 4 ticks) and makes trials replayable.
- **Mentor arcs** (rare, 4 moves per pool) come with pool wave 2 (step 2.14), when there are moves for mentors to teach.
- **Acceptance:** each school's trial is playable start to finish on both loaders; daily caps hold; gold on a trial gives a cosmetic circle trim.

### Step 2.10: S-Class Trial, prestige and full transformations

**Goal:** a level-100 mage takes the S-Class Trial, prestiges, and at Prestige I unlocks a custom aura and their magic's full transformation.

- **Branch:** `magic/step-2.10-prestige` · **Ships in:** 0.8.15 · **Depends on:** 2.9.
- **Files:** new `magic/progress/Prestige.java`, `magic/trial/STrial.java`; `data/arcaneguilds/magic/prestige/<1..5>.json`; `data/arcaneguilds/magic/forms/*.json`; `client/AuraEditorScreen.java`; `PlayerFormLayer`.
- **S-Class Trial:** entered from the Character tab at Lv 100. Co-op: up to 2 partners of any rank, only the candidate's result counts. Trial I: a guardian boss. II: two guardians. III: a timed gauntlet. IV: a boss that copies the candidate's magic. V: an echo of a seated Wizard Saint (or a strong preset). Fail: no loss, 24 h wait. Pass: prestige +1, back to Lv 1. Kept: school, learned moves, loadouts, tiers, mastery, Jewel, guild. Stats reset to base on Prestige I and II (regrowing +10% faster per prestige); Prestige III gives the free reset and Training Points; IV and V keep stats.
- **Arena:** until Brad or a terraforming step provides a trial island, a small generated arena in its own dimension (or a config-chosen sealed area). **Ask Brad** before building anything larger.
- **Prestige I reward (decided):**
  - **Custom base aura:** an aura editor in the Forms tab: colour (from a palette per school plus neutrals), style (flame, sparks, mist, petals, static), intensity. Shown while charging, in forms, and on rank-ups, on everyone's screen. Sent as 3 bytes so it stays cheap.
  - **Full transformations** for magics that have them. Proposed list *(confirm with Evan)*:

| School | Before Prestige I (partial) | From Prestige I (full) |
| --- | --- | --- |
| demon (Satan Soul) | demon arms, horns and wings, glide | full Satan Soul body, stronger glide and +damage |
| beast (Take Over: Beast Soul) | Beast Arm: Iron Bull, Lizardman scales on arms | Beast Soul: Full-Body Take Over |
| animal_soul | Cat and Penguin ears, paws, tail | full Animal Soul forms |
| script_magic (Freed) | none | Dark Écriture: Darkness (canon demon form) |

    Celestial Spirit magic is the exception (Evan, 2026-12-08): its full transformation, Star Dress, unlocks at **Prestige III** (see "Celestial Spirit magic" under step 2.14). At Prestige I a Celestial mage gets the aura and summoned spirits stay 50% longer *(tunable)*.

    Full forms drain more Ethernano than partial ones and are stronger. They are not Phase 3 power-ups (Dragon Force and the like stay in Phase 3). Data in `forms/<id>.json`: `school`, `tier` (`partial`/`full`), `requires_prestige`, `drain_per_second`, stat changes, attachments or body model.
- **Prestige II to V rewards:** build the hook only. Reward types `aura_choice`, `stat_points`, `circle_trim`, `title_style`, `item`, `move_unlock`, `xp_bonus` read from `prestige/<n>.json`, empty for now; the menu shows "Coming soon".
- **Title:** the Roman numeral only, next to the name in chat, tab list and nametag.
- **Tasks:** 1. Prestige data and rules with JUnit. 2. Trial instance and bosses (one per tier, each a GameTest). 3. Prestige reset and the Prestige III reset. 4. Aura editor and network. 5. Full forms (VFX spec rows first; full forms are the most visible thing in Phase 2, so get Evan's OK on screenshots before finishing). 6. Reward hook and title.
- **Acceptance:** a candidate passes Trial I on a dedicated server with a partner, reaches Prestige I, edits an aura that another player sees, and enters a full form; a Prestige 0 player can't.

### Step 2.11: Wizard Saints

**Goal:** 10 seats per server, earned and defended competitively.

- **Branch:** `magic/step-2.11-wizard-saints` · **Ships in:** 0.8.16 · **Depends on:** 2.10.
- **Rules (Evan):** Prestige V only. Path 1: challenge a seated Saint to an arena duel with full stats (no normalization); the winner takes the seat. Path 2: Contender points from S-rank jobs, trial clears, quests and events, per 30-day period; an empty seat goes to the top Contender at period end, or to a top-4 bracket. A Saint must accept a challenge within 3 days or lose the seat; at most one challenge per 3 days; a losing challenger waits 7 days. 30 days offline loses the seat. Saints can sponsor guild jobs and host S-Class Trials. Mark: a small gold seal, no words.
- **Tasks:** 1. Seat store (world saved data) and rules with JUnit (time-faked). 2. Duel flow with the arena from 2.10. 3. Contender ladder. 4. Saint duties hooks for guilds (`sponsorJob`, `hostTrial`). 5. Commands `/arcaneguilds saint list|seat|unseat`.
- **Acceptance:** GameTests for each rule above with fake players and a fake clock.

### Step 2.12: chains and magic combinations

**Goal:** combos are mostly about combining magic with other players, and finding the combinations is part of the fun.

- **Branch:** `magic/step-2.12-combinations` · **Ships in:** 0.8.17 · **Depends on:** 2.6.
- **Chains (one player):** two defined moves in order within 1.5 s give a small bonus (`damage_vs_marked`, `refund_cost`, `extend_control`, `extra_hit`, `reset_cooldown_percent`, each +15–25% or a 20–30% refund). Defined per school in JSON `"chains"`. Two per school now, one more per pool wave.
- **Combinations (between players):** a target hit by one element and then by a different element from another player within 3 s triggers a combination: use the table in the older draft section 12 (Conducted, Frozen Solid, Firestorm, Shatter, Sealed, Steam Burst, Thunderstorm, Mudslide, Eclipse, Enchanted Edge, Wild Surge), extended with the Misc elements (for example High Speed + any: "Slipstream", the speed user's next dash carries the other element) *(names are mechanics, not canon spells; Evan approves)*. Data in `data/arcaneguilds/magic/combinations/`. Each shows both colours and a short name popup, and the first discovery is logged in the Ledger ("Combinations found: 7 / 24").
- **Optional combo counter** (off by default): +5% at 5 hits, +10% at 10, +15% at 20.
- **Tasks:** 1. Element tags (already in JSON from 2.1) and the "recently hit by" tracker. 2. Chains. 3. Combinations with PvP caps and diminishing returns. 4. Ledger discovery page. 5. VFX: two-colour bursts per combination.
- **Acceptance:** GameTests: each combination fires once with two fake players, respects diminishing returns and is recorded; a chain fires inside the window and not outside.

### Step 2.13: parties and Unison Raids

**Goal:** two or three players fuse their magic into one attack, using canon pairings.

- **Branch:** `magic/step-2.13-unison-raids` · **Ships in:** 0.8.18 · **Depends on:** 2.12.
- **Party:** use `GuildHooks.partyOf` if Brad has it; otherwise a small `/arcaneguilds party invite|accept|leave` that guilds can replace.
- **Raid flow:** party members within 8 blocks hold U for 0.5 s (a link line appears), then each casts the listed move within 1 s. The raid replaces both casts with one combined attack; each player gets a 300-tick Unison cooldown *(tunable)*.
- **Raids** (canon, requirements are schools and rank, never character names): Ice Geyser and Shotgun (water + ice_make), Hydro Screw (celestial_spirit + water), Triple Unison Explosion (card_magic + animal_soul + solid_script, all rank C+). Sources and numbers in the older draft section 12. Data in `data/arcaneguilds/magic/unison/<id>.json`.
- **Discovery:** a pair first unlocks their raid by clearing a co-op drill (a two-player trial from the 2.9 framework).
- **Acceptance:** a two-player Ice Geyser fires on a dedicated server with two real clients on each loader; it fails out of range or without the move equipped; the trio needs three players.

### Step 2.14: pool wave 2, every pool to 15

**Goal:** about 13 moves per pool so far → 15 per school, canon first.

- **Branch:** one per batch: `magic/step-2.14a-casters`, `2.14b-holders`, `2.14c-transformation`, `2.14d-misc` · **Ships in:** one release per batch (0.8.19–0.8.22).
- **Per batch:**
  1. Research the canon list for each school into `docs/magic/research/move-pools.md` with sources. **Ask Evan** for any original (`canon: false`) name before building it.
  2. VFX spec rows for every new move (reuse and tint presets first; a new preset only when the shape is truly new).
  3. Move JSONs on existing behaviors; new behaviors only when unavoidable, and reusable.
  4. Pool files, one new chain per school, scrolls and tomes in loot tables, a second trial per school, and mentor arcs (rare: about 15% offer after a gold trial, about 3% after a rank job, one open arc at a time, 4 mentor moves per full pool).
  5. GameTest per new move; bench screenshots; balance sheet.
- **Acceptance:** `validatePool` passes for 15 per school in the batch; every original name approved.

### Celestial Spirit magic: keys, contracts and Star Dress (pool waves 2 and 3)

Evan asked for creative liberty here (2026-12-08). Celestial's pool is built around collecting keys, and its full transformation is Star Dress at Prestige III. Every name marked *verify* needs a wiki check and Evan's approval before it is built (AGENTS.md rule 5).

- **The pool is the key ring.** Of Celestial's 30 moves, most are gates: the 12 gold Zodiac keys and about 8 silver keys (Horologium, Lyra, Crux, Canis Minor "Plue", Pyxis and others, *verify*). The rest are Lucy's own spells: Fleuve d'étoiles (star whip, training move) and Urano Metria (rank S signature), *verify*.
- **Getting keys.** A gate move is learned by obtaining its key item. Silver keys: shops, Bellwake treasure, quests (canon: Lucy buys Plue's key in a shop). Gold keys: rare, from Zodiac boss trials, S-rank guild jobs and events. Keys are tradeable until contracted.
- **Contracts.** First use of a key opens a short contract scene: the player picks which in-game weekdays the spirit is free (a canon gag). On those days that spirit deals +20% *(tunable)*. Stored per key in `MagicData`.
- **Open gates.** Most gates stay one-shot attacks, like Leo and Aquarius in Phase 1. A few are held summons that fight beside the caster and drain Ethernano while out (Taurus bodyguard, Horologium shelter, Lyra's song buff). Gates open at once: 1 at rank D, 2 at rank B, 3 from Prestige III.
- **Star Dress (Prestige III).** For every contracted gold key with a canon Star Dress, a dress unlocks in the Forms tab. It is a full transformation: the outfit becomes the spirit's (whole-silhouette change, allowed after prestige), the mage takes the spirit's attributes, Fleuve d'étoiles takes the spirit's element, and the dress adds one attack in slot 1 while worn. It drains Ethernano until 0 or V; switching dress takes 3 s. Data: `forms/star_dress_<spirit>.json` with `requires_prestige: 3` and `requires_key`.

| Star Dress (*verify*) | Attributes while worn | Dress attack |
| --- | --- | --- |
| Taurus Form | Strength up, knockback immunity | whip slam with knock-up |
| Leo Form | Speed up, light damage | punch combo |
| Virgo Form | Speed and dodge up | chain-whip flurry |
| Aquarius Form | stronger in rain or water | spiral water wave |
| Sagittarius Form | range +50% | long-range star arrows |
| Scorpio Form | hits blind briefly | sand blast |
| Gemini Form | takes on the element of the last foe that hit you | mirror strike |
| Cancer Form | faster combo hits | twin-blade cuts |
| Capricorn Form | melee counters | martial-arts counter |

- Hydro Screw (celestial_spirit + water) stays Celestial's Unison Raid.
- **Optional server rule** `uniqueZodiacKeys` (off by default): one copy of each gold Zodiac key per server.
- Build order: wave 2 adds the key items, contracts, silver gates and the first 4 gold gates; wave 3 adds the rest. Star Dress lands in wave 3 (or right after step 2.10 if Evan wants it earlier).

### Step 2.15: server progression launch

**Goal:** progression holds up on a real public server.

- **Branch:** `server/step-2.15-progression-launch` · **Ships in:** 0.8.23 · **Depends on:** 2.11, 2.13.
- **Tasks:**
  1. **Anti-farming:** no XP from spawner mobs within 16 blocks of the player's last 20 kills; none from mobs killed by fall, lava or suffocation within 3 s of a magic hit; PvP XP once a minute per pair, none between same-IP players unless allowed in config.
  2. **Leaderboards:** `/arcaneguilds top [level|prestige|school]` and a Records tab leaderboard page.
  3. **Season tool:** `/arcaneguilds season reset --confirm` archives progress to `world/arcaneguilds/seasons/<date>.json` and resets progression (moves kept unless `--moves`). Jewel and guilds untouched. Op only.
  4. **Load test:** a dedicated server on each loader with 10 bots casting for 10 minutes stays above 18 TPS; record results in the PR.
  5. **Docs:** `server/README.md` and the main README (keys, ranks, prestige, learning moves).
- **Acceptance:** the load test passes on both loaders; a season reset round-trips.

### Step 2.16: pool wave 3, every pool to 30

Same batches and per-batch tasks as 2.14, adding the rank S signature, the rest of the training, quest and reward moves, and the third trial per school. `validatePool` switches to strict mode: exactly 30 per school with the full shape (2 starters, 8 training, 4 mentor, 8 quest, 6 reward, 2 signature; at least 8 single-target, 6 AoE, 4 defensive, 5 control or mobility). Ships 0.8.24–0.8.27.

---

## 4. Phase 2 done when

- [ ] Levels, ranks, the seven stats, Magic Deficiency, charging, S-Class Trials, Prestige I to V (Prestige I aura and full transformations; II–V hook), Wizard Saints and the character menu work and persist through death, relog, dimension change and restart on both loaders.
- [ ] Every school (23) has a 30-move pool; players learn moves through training, Spell Scrolls and Spell Tomes, and equip up to 4 with Shift + scroll and R.
- [ ] Locked slots and unlearned moves can't be cast, even with forged packets.
- [ ] Move tiers, mastery effects, chains, magic combinations and Unison Raids work; a two-player raid works on a dedicated server.
- [ ] Before Prestige I every transformation is partial; full transformations appear only from Prestige I.
- [ ] Anti-farming, leaderboards and the season tool work; the load test passes.
- [ ] Every move meets its VFX spec row; every original name was approved by Evan.
- [ ] Each step shipped in a FairyCraft 0.8.x release, with Evan's or Brad's yes.

## 5. Open questions for Evan (none block step 1.7 or 2.1 part A)

1. Rank cut-offs C 50, B 60, A 70: keep, or change?
2. Which magics get full transformations at Prestige I (table in step 2.10)?
3. Canon move names for the four Misc magics (step 2.1, task 6).
4. Ghost runs in training (step 2.9): keep or cut?
5. Speed stat: confirm per-point value with Brad's dodge design.
6. What is "arcane magic"? Assumed: a rare way to gain a second magic, like Lost Magic. Item, quest or something else?
7. Celestial: keep the weekday contract scene and the optional one-key-per-server rule?
