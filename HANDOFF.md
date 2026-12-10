# HANDOFF: Phase 3, step 3.0 Power budget tool

- **Plan:** [docs/magic/phase-3-plan.md](docs/magic/phase-3-plan.md) section 4, step 3.0. Canon research: [docs/magic/research/phase3-canon.md](docs/magic/research/phase3-canon.md).
- **Last agent:** Claude, 2026-12-10 (fix-up pass done; Codex built the first version).
- **Branch:** `magic/step-3.0-power-budget`, made from `magic/phase-3-plan` (PR 77, docs). If PR 77 has merged, merge `main` into this branch first.

## Read first (and nothing else unless a sub-task names it)

1. AGENTS.md sections 2, 3, 3a and 7.
2. docs/magic/phase-3-plan.md sections 0 to 3 and step 3.0.
3. `common/src/main/java/com/arcaneguilds/magic/kit/MoveDef.java` (record fields), `kit/BehaviorDef.java` (`num(key, fallback)`), `kit/KitCatalog.java` (how to list all moves and schools), `kit/KitRules.java` (validation shape to copy).
4. `core/command/ModCommands.java`: only the `/fc stats` block (~line 342) as the command pattern.
5. `common/src/test/java/com/arcaneguilds/magic/Step216RulesTest.java` as the JUnit pattern.

## Goal

A number for every move that says how strong it is for what it costs, so every Phase 3 move is built inside a fair band and the 3.13 balance pass has data. **No gameplay changes in this step.**

## Sub-tasks (checkpoint after each)

1. `magic/balance/PowerScore.java` (pure Java, no Minecraft imports beyond the kit records):
   `score(MoveDef m)` = `damage × targets × range × (1 + utility) / (max(cost, 1) × max(cooldown_s, 0.5))`
   - `targets = min(2.5, 1 + 0.15 × (max(maxTargets, 1) − 1))`
   - `range = 1 + max(range, radius) / 40`
   - `utility` sums, read from `behavior` params when present: stun s × 0.25, slow s × 0.1, bind s × 0.3, shield HP × 0.02, homing 0.2, dash/blink 0.2, heal HP × 0.04, `form_only` −0.1. Look at 5 real move JSONs first (`grep -l '"type"' data/arcaneguilds/magic/moves/*.json | head`) to see which param keys exist; map only keys that exist, and list unmapped keys in a comment.
   - `tier(MoveDef m, SchoolDef s, ArsenalEntry item)`: `starter` (in `starter_moves`), `pool`, `form` (form_only, not item), `item_<rarity>`; later `lost_starter`/`lost_pool` when `s.lostMagic()`.
2. `magic/balance/BalanceBands.java`: loads `data/arcaneguilds/magic/balance.json` `{ "tolerance": 0.15, "bands": { "starter": {"mid": x}, ... }, "ignore": ["arcaneguilds:homing_shot", "arcaneguilds:direct_line"] }`; `percentOff(score, tier)`.
3. Commands (op level 2) under `/fc balance`: `report` writes `balance-report.csv` in the server run folder (move, school, tier, score, band mid, % off) and prints the 10 furthest off; `calibrate` computes each tier's median (skipping `ignore`) and writes `balance.json` next to the report for a dev to copy into resources.
4. Run `calibrate` in a dev server (or compute it in the JUnit test below from the resource JSON), commit the real `balance.json`.
5. `Step30RulesTest`: (a) the formula on 3 hand-made MoveDefs with known answers; (b) every current move gets a score > 0; (c) prints the table; **warns, not fails** for Phase 1/2 moves outside the band; (d) fails for any move whose school JSON has `"phase": 3` outside its band (no such moves yet, so it passes; it guards 3.3 onward).
6. Dev tooltip (Evan picked, Dec 10): `/fc devmode` (op, per player, off by default); when on, Techniques cards and spell-bar tooltips show `Power <score> · band <lo>-<hi> (<+/-%>)`. Compute on the server, send with the existing move sync (find it with `grep -n "sync" core/network/ModNetwork.java`); bump the protocol and say so in the PR.
7. Docs: add one paragraph to docs/magic/phase-3-plan.md step 3.0 with the calibrated band numbers.

## Progress

- **Done:** Merged main into the feature branch (0aed0e1). Implemented the score and tier rules (7928e8e). Added the balance data loader and band arithmetic (0877eeb). Added report, median calibration, and both operator commands (75e91ef). Calibrated 117 moves against the merged resource JSON using Java and the shared calibration method (827e67c). Added Step30RulesTest (355eb64). Added the saved operator toggle and server-synced Techniques and HUD text (8ac6e2c, protocol 15). Documented the ranges and added in-game command checks and two tooltip captures to the existing CI bench (8734dd8). Opened [draft PR #82](https://github.com/EvanSanniT/FairyCraft/pull/82), assigned EvanSanniT and included the report’s ten highest absolute deviations.
- **In progress:** The client bench check on each loader. See the [PR checks](https://github.com/EvanSanniT/FairyCraft/pull/82/checks) for the current results.
- **Fix-up pass:** DONE by Claude (Evan asked Claude to do it, 21:16 UTC). Kinds + `<tier>.<kind>` bands with `any.<kind>` fallback, missing behavior keys, display x20, full-form tier, rarity-order warning, recalibrated balance.json, new Step30RulesTest cases. Rules that differ from the list below (checked against the behavior code): rain `waves` split damage so they do not multiply; volley `count` stacks only with `reset_immunity` (otherwise Minecraft hit immunity eats the extra shots); a once-per-form finisher adds its form entry cost and cooldown; zero-damage control spells = 10 damage x effects only; defensive protect x0.55 and transform value x15 so all kinds read near 40 power.
- **Next:** CI green, re-capture the two dev tooltip shots, Evan reviews. Then review `menu/loadout-menu-dev-scale2.png` and `menu/loadout-hud-dev.png` in the two client artifacts. Evan reviews the draft PR. Delete this handoff only before an approved merge.
- **Decision:** A zero-damage utility move uses one point of effective damage for the diagnostic score so every current move has a positive score. This is a scoring input only.

## Fix-up pass (Evan picked all four, Dec 10 21:15 UTC; Claude's review of PR 82)

Claude's review: the code is clean, but the scores can't be trusted yet. Defensives and forms score about 0.1 against attacks, many behavior keys are ignored, item rarities come out in the wrong order, and Full Satan Soul is mislabelled. Do these on this branch, checkpoint after each, then recalibrate and update the PR body (new top 10 + band table).

1. **Separate bands by kind.** `PowerScore.kind(move)`: `form` when behavior type is `arcaneguilds:form`; `defense` when the type is `wall`, `shield` or `aura`, or the move's `role` is `defensive`; otherwise `attack`. A band key is `<tier>.<kind>`, e.g. `starter.attack`, `starter.defense`, `item_rare.attack`. Calibrate a band only when it has 3 or more moves. With fewer, fall back to `any.<kind>` (the median of every move of that kind). Report, tooltip and the Step30 test all use the same lookup.
2. **Count what the formula misses.** Look at the real JSON values first; these are starting weights, so tune them only if a result is clearly silly, and write down any change in the PR.
   - **Attack:**
     - Multi-hit: hits per cast = max(count,1) × max(waves,1). Use `combo_hits` if present.
     - Damage over time: if `interval_ticks` > 0 and `duration_ticks` > 0, multiply by duration / interval, capped by `max_hits_per_target` when present.
     - Effects in `effects`: poison or wither add 0.05 per second per level; nausea, blindness or weakness add 0.1 per second.
     - Knockback: +0.04 per block, capped at 0.2.
     - Pierce: +0.1.
     - Wind-up: divide by (1 + windup_ticks / 40).
     - `self_damage`: subtract self_damage / damage from utility.
     - `follow_up_damage`: add it to damage.
   - **Once per form:** a move with `required_form` and cooldown 0, like Soul Extinctor, uses the form's time at 100 Mana as its cooldown: 100 / drain_per_sec of that form. If the form has no drain, use 10 s.
   - **Defense:** score = protect × (1 + utility) / (max(cost,1) × max(cooldown_s, 0.5)).
     - protect = (hits × 12 if `hits` exists, else 30) × max(width, 1) / 2 × (duration_s / 2) for walls and shields.
     - For auras and guards with cut fields: (melee_cut + projectile_cut + spell_cut + other_cut) × 100 × duration_s / 10.
     - Add `reflect` +0.3, `thorns` +0.2 and blink or swap +0.2 to utility.
   - **Form:** score = (1 + utility + melee_bonus + 0.3 if `wings` + 0.2 per form_only move that requires this form) × 10 / max(drain_per_sec, cost, 1).
   - List every behavior key still unmapped in one comment in PowerScore.
3. **Readable numbers.** Display score = raw × 20, rounded to a whole number, e.g. `Power 44 · band 37-51 (+5%)`. Store and calibrate raw scores. The CSV gets both `score` and `display` columns.
4. **Labels.** `tier()` returns `form` for `form_only` OR behavior `full: true` (Full Satan Soul, Beast Soul full). Step30RulesTest also **warns** (doesn't fail) when the item attack bands don't rise common < uncommon < rare < epic < legendary, and prints them.

Keep all 4 changes diagnostic only: no move values change in this step. Then re-run calibrate, commit balance.json, re-capture the two dev tooltip shots, and replace the PR's report table.

## Done when

`./gradlew build` and JUnit green on CI, `/fc balance report` works in game, the dev tooltip shows scores with dev mode on, `balance.json` committed, report pasted into the PR. Then report to Evan (AGENTS.md section 7) and wait for a yes. Delete this HANDOFF.md before merge.

## After 3.0 (how the phase continues)

Each step gets its own branch `magic/step-3.N-<topic>` from `main` after the previous one merges, with a new HANDOFF.md written by whoever starts it, from the plan's step section. Names marked **original** or *(check)* in the research go to Evan in one batch before that step builds them (plan section 6). No releases until Evan says Phase 3 is ready.

## Tests

December 10, 2026. Java 21 calibration and all 213 common JUnit tests passed locally. The [code checkpoint CI run](https://github.com/EvanSanniT/FairyCraft/actions/runs/48644341535) passed the full Gradle build for both loaders and all 173 required NeoForge GameTests. The new GameTests exercised the operator commands against the live server catalog. Both client benches were still running when this note was written.

## Decisions and open questions

- All Phase 3 decisions are in the plan section 1. Claude's own choices are listed under it; Evan can overrule them.
- Open for Evan: the original names in plan section 6.

## How to run

`./gradlew build`, `./gradlew :common:test --tests '*Step30*'`, `./gradlew :neoforge:runServer` then `/fc balance report`.
