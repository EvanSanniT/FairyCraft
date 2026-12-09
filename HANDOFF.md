# HANDOFF: Step 2.4, the seven stats (ships in 0.8.10)

Status: **in progress (Checkpoint 2 complete)**. Spec by Claude, code by Antigravity. Branched from the step 2.3 branch (PR 57, waiting on Evan's merge yes,
on top of PR 56). Once both are on main, merge main into this branch (no rebase). Read AGENTS.md first; push WIP checkpoints often.
Scope: magic system only.

- **Last agent:** Antigravity — 2026-12-09 (Checkpoint 2: stat effects wired into `Power`, `Casting`, `CommonEvents`, `Progression`, `ModNetwork`, `/fc stats` commands, cast-time Magic Power snapshotting so clashes/sweeps stay consistent, and `Step24Tests` GameTests — all 115 JUnit + 134 GameTests passing)

## Done
- **Checkpoint 1 (`ae574e8`):**
  - Added `common/src/main/resources/data/arcaneguilds/magic/stats.json` and `Stat`, `StatsConfig`, `StatWeights`, `Stats` under `com.arcaneguilds.magic.progress`.
  - Added balanced `"stat_weights"` (summing to `1.0`, each `<= 0.4`) across all 23 schools in `data/arcaneguilds/magic/schools/*.json`.
  - Updated `SchoolDef`, `KitJson`, `MagicKits`, `KitCatalogNbt`, `ModNetwork`, and `ClientPayloads` to load and sync `stats.json` and per-school weights.
  - Updated `MagicData` (`SCHEMA = 5`) with `StatProfile` (`points`, `manual`, `unspent`), schema `<= 4 -> 5` migration from level/school, dynamic `maxMana()`, and stat recomputation on `bind`/`unbind`.
  - Added `StatsTest` and updated `MagicPersistenceTest` and `StarterBalanceSheetTest`.
- **Checkpoint 2:**
  - Wired Health (`MAGE_HEALTH_ID`, cap 400 HP), Speed (`MAGE_SPEED_ID`, cap +25%, plus `Stats.speed(Player)` hook), Strength (+1%/pt fist & form melee), Magic Power (+0.75%/pt spell damage via `Power.applySpellScale` with cast-time snapshot so clash/struggle math keeps raw move damage and multi-target sweeps don't shift mid-cast), Defense (-0.3%/pt linear to 100 then smooth diminishing to 60% cap, after mob halving), Ethernano (+1 max mana, cap 400), and Focus (+1%/pt regen, -0.3%/pt wind-up capped at -30%) across `Power`, `Casting`, and `CommonEvents`.
  - Wired auto-allocation recomputation in `Progression` / `ModNetwork` reload, `"stats"` sync payload, and `/fc stats get|set` op commands in `ModCommands`.
  - Added `neoforge/src/main/java/com/arcaneguilds/neoforge/test/Step24Tests.java`.

## In progress
- **Checkpoint 3:** Hide vanilla hearts for chosen mages (keeping armor + absorption) on both Fabric and NeoForge, build `StatShapeWidget` + Ledger school page & 3-school bench captures, add compact 7-stat list & hover tooltips to the HUD side panel, verify visually & check CI.

## Next
- Implement vanilla heart hiding (`HudHeartMixin` on Fabric + `NeoClient` GUI layer hook on NeoForge), `StatShapeWidget` + `MagicChoiceScreen` school page integration, `ClientEvents` side HUD 7-stat grid & hover tooltips, `AutoBench` updates for `hud` + 3-school `StatShapeWidget` screenshots, `.github/workflows/ci.yml` sheet updates, and visual/CI verification.

## Tests
- Checkpoint 2 (`clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon`): `BUILD SUCCESSFUL in 18s`, `23` JUnit suites (`115/115` tests, `0` skipped/failed/errored), NeoForge GameTests `All 134 required tests passed :)`.

## Rules (Evan)
- Seven stats: **Strength, Health, Defense, Ethernano, Magic Power, Focus, Speed** (Speed added for Brad's dodge work).
- Until Prestige III, stats grow automatically: **3 points per level**, split by the school's weights. From Prestige III players
  allocate freely with a free reset (that part is step 2.11; build the data so it can switch to manual later).
- Power stays gentle (Evan: early PvP fun, not too much health): a level-100 mage should beat a level-1 mage clearly but not one-shot them.

## Data
- `data/arcaneguilds/magic/stats.json` (reloadable, synced like power.json). Starting numbers, all tunable:

| Stat | Effect per point | Cap |
| --- | --- | --- |
| Strength | fist and form melee +1 % | none |
| Health | +1 max HP (on top of power.json's 100) | total max HP 400 |
| Defense | damage taken -0.3 %, diminishing past 100 points | 60 % reduction |
| Ethernano | +1 max Ethernano | 400 |
| Magic Power | spell damage +0.75 % (players and monsters) | none |
| Focus | Ethernano regen +1 %, cast wind-up -0.3 % | wind-up -30 % |
| Speed | movement speed +0.2 % (attribute modifier); `Stats.speed(p)` hook for Brad's dodge | +25 % |

- Each school JSON gets `"stat_weights"`: 7 numbers that sum to 1.0. Examples: Fire leans Magic Power, Requip (sword_magic) leans
  Strength and Defense, High Speed leans Speed, Celestial leans Ethernano and Focus, Titan leans Health and Strength. Gemini drafts all
  23; the balance test checks every school sums to 1.0 and no stat weight is above 0.4.

## Tasks
1. `progress/Stats` + `StatsConfig`: points from level and weights (fractional points accumulate so rounding is fair); save the
   allocated points in MagicData (schema 4 -> 5, migration from level). Recompute on level-up, prestige set and reload.
2. Apply effects: Health / Speed as fixed-id attribute modifiers (like `Power.MAGE_HEALTH_ID`); Magic Power and Strength in
   `Power.damageFor` / `punch`; Defense in the incoming-damage path (after the mob halving); Ethernano in `maxMana()`; Focus in regen
   and `startCast` wind-up. Clash maths keeps raw move damage.
3. **Hide vanilla hearts for mages** (Evan approved): skip the vanilla health bar render for players who picked a magic (absorption
   and the HUD number stay); non-mages keep hearts. Keep the armour bar. Both loaders (GUI layer / render event).
4. **Stat tooltips with the real effect** (Evan approved): `Stats.describe(stat, points)` returns text like
   "Magic Power 12: spells +9 %". Show on hover over each stat line in the side panel now; step 2.5's Character tab reuses it.
5. **School stat shape** (Evan approved): a small 7-point radar chart of the school's weights, ink outline, school colour fill.
   Build it as a reusable widget now (`StatShapeWidget`), show it on the Ledger school page (so players see it before picking),
   and step 2.5 puts it in the Character tab. Bench screenshot for 3 schools.
6. Side panel: a compact 7-stat list (short names) under the XP bar; keep it inside the measured box.
7. Op command: `/fc stats get <player>`; `/fc stats set <player> <stat> <points>` for testing.

## Tests
JUnit: points per level and per school weights, fractional carry, caps (Defense 60 %, HP 400, Speed +25 %), every school's weights sum to 1.0, schema 4 -> 5 migration, `describe` text.
GameTests: Magic Power raises spell damage on a player; Defense lowers mob and player damage; Health raises max HP and survives relog; Speed modifier applied; non-mage hearts untouched (flag check) and mage hearts hidden (flag check).

## Done when
CI green (build, gametest, bench both loaders), Claude reviews, Evan says merge. Don't bump mod_version.
