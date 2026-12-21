# HANDOFF — Phase 4 Part 4: Fair fights, v3

- **Branch:** `magic/p4-fair-fights` (based on `origin/magic/p4-spell-audit` @ `4ea41318`, pending merge of PRs #177 and #178)
- **Goal:** Phase 4 Part 4 — eliminate stun-locks and spell spamming while keeping fighting feel intact (no damage caps, no level squeeze), verify reach compliance, add quest boss party scaling + free window, run equal-level bot sparring report across all 38 schools, and document every changed spell in `docs/magic/balance/fair-fights.md` for Claude's review and Evan's approval.
- **Last agent:** Antigravity (Gemini), 2026-12-21

## Done
- `common/src/main/java/com/arcaneguilds/magic/balance/FairFights.java`:
  - Shared cast gap (`8` ticks / `0.4 s`).
  - Role cooldown floors applied **after** Mastery, prestige, and server multipliers: pokes `1 s (20t)`, single-target `2 s (40t)`, area `4 s (80t)`, hard holds `6 s (120t)` + `>= 3x` hold duration, hard-to-dodge + high-damage (`damage >= 12`) `60t` ST / `100t` area, finishers `10 s (200t)`. Shields, walls, dodges, teleports, and held forms remain exempt.
  - Quest boss party HP scaling: `1.0x / 1.7x / 2.3x / 2.8x` for 1–4 players.
- `common/src/main/java/com/arcaneguilds/magic/Casting.java` + `MagicData.java` + `ArcaneGuilds.java` + `ModNetwork.java`:
  - `commitCost` enforces `FairFights.applyCooldownFloor` after Mastery/prestige/server multipliers (Weapon Arts exempt).
  - `Pin` tracks `duration` and `hitsTaken`; added `holdFreeUntil` map (`30` ticks / `1.5 s` post-hold free window for players, mobs, and quest bosses, rejecting follow-up holds from any caster or spirit).
  - Long holds (`> 40t` / `2 s`) in PvP break on the 3rd attacker hit (`onHeldHit`) and grant the free window with hint `"Hold shattered after 3 hits!"`.
  - Fixed `ConcurrentModificationException` in `advance()` when `onHeldHit` removes holds during iteration.
  - `ModNetwork` syncs `max(moveLeft, gapLeft)` and floored cooldown total (or `CAST_GAP` when only the shared gap remains) so the HUD cooldown ring reflects both rules.
  - Added `MagicData.clearCooldownsForTest()` strictly for test fixtures that recast a spell immediately to compare damage/XP/power-up/chain numbers.
- `common/src/main/java/com/arcaneguilds/magic/client/ImpactFx.java` + `LedgerEffects.java`:
  - Added `holdFreeShimmer(Vec3 at)` custom-particle shimmer (`"hold_free"`, respects `FxBudget`, zero vanilla particles).
- `common/src/main/java/com/arcaneguilds/quest/Quests.java`:
  - Added `scale(Mob, int, Role, int partySize)` scaling `Role.BOSS` health by `FairFights.partyHealthMult(partySize)` using `Party.nearby(sp).size()`.
- `common/src/main/java/com/arcaneguilds/magic/balance/SparringSim.java`:
  - Equal-level sparring simulation across all 38 schools (`38 × 37 / 2 × 10 = 7,030` duels, top 4 non-item/non-form spells per school, real Fair Fights rules).
  - Output: `MATCHUPS=703 OVER_70=338` (documented with school win rates, top damage/hold spells, and note on stationary 4-spell bot limitations; no global damage caps applied).
- `docs/magic/balance/fair-fights.md`:
  - Full rules summary, `1,397` spells with raised runtime cooldown floors (old → new + reason), `0` spells over `SpellReach.maxReach`, and full `SparringSim` report for Evan's approval.
- Tests added/updated:
  - `common/src/test/java/com/arcaneguilds/magic/FairFightsRulesTest.java` (rules, reach, all 1,799 bundled moves, sparring summary).
  - `neoforge/src/main/java/com/arcaneguilds/neoforge/test/FairFightsTests.java` (`holdCooldownFollowsThreeXAndSixSecondFloor`, `freeWindowBlocksChainedHoldsAndSpiritHolds`, `longHoldInPvpBreaksAfterThreeHits`, `questBossScalesWithPartySizeAndGetsFreeWindow`, `sharedCastGapIsEightTicks`).
  - Updated `Step22Tests`, `Step23Tests`, `Step24Tests`, `Step37Tests`, `Step311Tests` to call `clearCooldownsForTest()` strictly between baseline and comparison casts.

## In progress
- Running clean verification rerun of `:common:test` and `:neoforge:runGameTestServer`, then opening draft PR to `main` and stopping for Claude's review.

## Next
1. Confirm clean JUnit and NeoForge GameTest runs pass (re-running the 2 unrelated flakes from the previous run: `pantherslicescutafterthewarning` and `warpbankthenthewardsthenthepadhome`).
2. Open Draft PR `Phase 4 Part 4: fair fights v3` to `main` and wait for Claude's review and Evan's approval of `docs/magic/balance/fair-fights.md`.
3. Remove `HANDOFF.md` before final merge (not yet).

## Tests
- `./gradlew build --no-watch-fs --console=plain`: **PASS** (prior run, before small `FairFightsRulesTest` reporting edit)
- `:common:test --tests com.arcaneguilds.magic.FairFightsRulesTest`: **PASS** (`MATCHUPS=703 OVER_70=338`)
- `:neoforge:runGameTestServer`: prior run **567/569** (all 5 new `FairFightsTests` and all 11 updated tests passed; 2 unrelated flakes: `pantherslicescutafterthewarning` and `warpbankthenthewardsthenthepadhome`) — clean rerun pending.

## Decisions and open questions
- Branched from `origin/magic/p4-spell-audit` (`4ea41318`) because PRs #177 and #178 had not yet merged into `origin/main`.
- **Evan's approval needed:** `docs/magic/balance/fair-fights.md` lists all 1,397 spells with raised runtime cooldown floors and the 338/703 sparring matchups over 70% (driven mostly by low-damage control/tank schools vs. fast ST DPS schools in a stationary 4-spell duel without shields/walls/dashes/items/Weapon Arts). No global damage caps were added; review whether specific top DPS/hold spells should be tuned individually.

## How to run
```bash
./gradlew :common:test --no-watch-fs --console=plain
rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain
```
