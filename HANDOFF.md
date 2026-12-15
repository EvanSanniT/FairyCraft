# HANDOFF.md — Phase 3 Step 3.11: Chains and Element Reactions

- **Plan step:** [docs/magic/phase-3-plan.md](docs/magic/phase-3-plan.md) — Step 3.11: Chains and element reactions
- **Branch:** `magic/step-3.11-chains` (branched from `origin/main` @ `2803978`)
- **Last agent:** Antigravity, 2026-12-15

## Done
- Authored [NAMES-3.11.md](NAMES-3.11.md) (`10dd9b8`) with proposed `chain_name` callouts for all 38 schools (`23` non-Lost + `15` Lost Magic) for Evan's review.
- Added `"chain_name"` parsing and NBT catalog sync (`SchoolDef`, `KitJson`, `KitCatalogNbt`) with `"Chain!"` fallback.
- Added `Elements.Reaction` & `Elements.REACTIONS` (all 5 reaction pairs in both orders: Firestorm, Shock, Freeze, Steam, Eclipse).
- Added server-side `ChainTracker` (`3` different school moves within `80` ticks -> `+25%` damage multiplied alongside `MageRank.prestigeDamage`, excludes Weapon Arts & melee, counts once per cast) and `ReactionTracker` (`20`-tick window, `40`-tick target cooldown, Eclipse `+10%` for `60` ticks, same-guild/team check vs players, free vs mobs, never self-reacting), hooked in `Casting.hitRaw`.
- Added HUD chain counter (`1`, `2`) beside spell bar + `"banner"` callout on `3`, `ReactionFx` (`Step33Shapes.risingPuff` in both elements' colours + floating world callout over target), `LookScenes.Scene.REACTIONS`, `AutoBench` `"reactions"` & `"chain"` jobs, and `.github/workflows/ci.yml` log step.
- Added JUnit tests (`Step311RulesTest`) and NeoForge GameTests (`Step311Tests`).
- Unstaged/removed leftover local log/media artifacts mistakenly added in `700bc84` so the branch diff stays clean.

## In progress
- Pushed verified implementation to `origin/magic/step-3.11-chains`; waiting for GitHub Actions CI (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`).

## Next
1. Confirm GitHub Actions CI (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`) is green and `Chain and reaction screenshots` printed cleanly in `bench (neoforge)`.
2. Open a draft PR to `main` titled `"Phase 3 step 3.11: chains and element reactions"`.
3. After Evan reviews `NAMES-3.11.md` and approves `chain_name` callouts, apply approved names to `schools/*.json` and delete `HANDOFF.md` and `NAMES-3.11.md` before marking the PR ready.

## Decisions and open questions
- **PersonalBests skipped:** `MagicData.Records` holds fixed slots (`biggestHit`, `strongestStruggle`, `mostClashesMinute`, `bossesDefeated`, `highestLevel`, `raids`); recording longest chain and reactions triggered would require adding persisted fields / schema changes, so skipped per instructions.
- **Chain names:** Code and school JSONs use `"Chain!"` default until Evan reviews [NAMES-3.11.md](NAMES-3.11.md).

## Tests
- `tools/pack/modlist.py validate`: PASS (2026-12-15) — `1 CurseForge mod(s), 1 bundled mod(s)`.
- `./gradlew :common:test --no-daemon`: PASS 260/260 (2026-12-15).
- `./gradlew build --no-daemon`: PASS (2026-12-15) — `common`, `fabric`, `neoforge`, `checkCommonImports`, `checkMagicLook`.
- `./gradlew :neoforge:runGameTestServer --no-daemon`: PASS 311/311 (2026-12-15).
- GitHub Actions CI: running.

## How to run
```bash
./gradlew :common:test --no-daemon
./gradlew build --no-daemon
./gradlew :neoforge:runGameTestServer --no-daemon
```
