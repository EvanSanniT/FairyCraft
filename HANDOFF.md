# HANDOFF.md — Phase 3 Step 3.11: Chains and Element Reactions

- **Plan step:** [docs/magic/phase-3-plan.md](docs/magic/phase-3-plan.md) — Step 3.11: Chains and element reactions
- **Branch:** `magic/step-3.11-chains` (branched from `origin/main` @ `2803978`)
- **Last agent:** Antigravity, 2026-12-14

## Done
- Created `magic/step-3.11-chains` from `origin/main` (`2803978`).
- Authored [NAMES-3.11.md](NAMES-3.11.md) with proposed `chain_name` callouts for all 38 schools (`23` non-Lost + `15` Lost Magic) for Evan's review.

## In progress
- Planning & implementing Part A (Chains), Part B (Element Reactions), HUD callout/counter, `LookScenes`/`AutoBench` shots, JUnit tests, and NeoForge GameTests.

## Next
1. Inspect HUD/client callout path (`ClientEvents`, `SpellHud`, `CastFx`), behavior status helpers (`BindBehavior`, `BurstBehavior`, `Stigma`, `Casting`), and `PersonalBests`/`MagicData` schema constraints.
2. Implement `SchoolDef.chainName` / `KitJson` (`chain_name`), `Elements.REACTIONS`, `ChainTracker`, `ReactionTracker`, and `Casting.hitRaw` integration.
3. Implement HUD counter/callout + reaction bursts (`Step33Shapes.risingPuff`) + target world callout.
4. Add unit tests (`Step311RulesTest`), GameTests (`Step311Tests`), and bench scenes (`reactions`, `chain`).
5. Run `./gradlew build`, `:common:test`, `:neoforge:runGameTestServer`, push checkpoints, verify CI green, and open draft PR.

## Decisions and open questions
- Building with `"Chain!"` fallback/default until Evan reviews `NAMES-3.11.md` (while wiring `chain_name` parsing and school JSON support so approved names drop in cleanly).

## Tests
- Not run yet on branch.

## How to run
```bash
./gradlew build --no-daemon
./gradlew :common:test --no-daemon
./gradlew :neoforge:runGameTestServer --no-daemon
```
