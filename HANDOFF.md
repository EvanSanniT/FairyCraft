# HANDOFF — Phase 3 step 3.12c: Exceed companions for Dragon Slayers

- **Goal:** [Phase 3 plan § 3.12c](docs/magic/phase-3-plan.md#L245) — give the 7 Dragon Slayer schools Exceed companions instead of movement forms on `B` (`TravelModes`), with Aera real flight, mana drain, tap effects while carried, client-side idle shoulder/companion rendering with K-menu visibility toggle, `ExceedShapes` cel-mesh models, GameTests, and `exceeds` AutoBench screenshots.
- **Last agent:** Antigravity, 2026-12-15
- **Done:**
  - Branched `magic/step-3.12c-exceeds` cleanly from `origin/main` (`16ff309`, which includes 3.12b, 3.13, 3.14).
  - Authored [NAMES-3.12c.md](NAMES-3.12c.md) with all 7 Dragon Slayer → Exceed pairs (5 canon, 2 original proposals for Lightning and Poison) and 7 tap effect names.
- **In progress:**
  - Waiting on Evan's review of `NAMES-3.12c.md` while designing and implementing the Exceed mechanics and visuals.
- **Next:**
  1. Inspect `Casting.java`, `ClientEvents.java`, `WingsClient.java`, `LedgerEffects.java`, `PlayerFormLayer.java`, `PlayerMenuScreen.java`, `MagicData.java`, `LookScenes.java`, and `AutoBench.java`.
  2. Implement server Exceed logic (`Exceeds.java` + minimal hooks in `TravelModes`/`Wings`/`Casting`/`ModNetwork`), Mana drain, real flight control while carried, cast-blocking except Exceed tap, safe gentle landing (no fall damage), and K-menu companion visibility toggle.
  3. Implement `ExceedShapes.java` cel-mesh art (all 7 Exceeds: body, head, ears, tail, white feathered Aera wings, shoulder idle & flight carrying poses).
  4. Add JUnit rules tests (`Step312cRulesTest`), NeoForge GameTests (`Step312cTests`), and `"exceeds"` AutoBench scene + CI screenshot step.
  5. Run build, JUnit, GameTests, push updates, open Draft PR, verify all GitHub Actions CI checks & screenshots, and report to Evan.
- **Shared files touched:** None yet (will record any edits to `Casting.java`, `LedgerEffects.java`, `.github/workflows/ci.yml`, `ModNetwork.java` here).
- **Tests:** Not run yet on this branch.
- **Decisions and open questions:**
  - Proposed `Volt` `(O)` for Lightning Dragon Slayer and `Nox` `(O)` for Poison Dragon Slayer in `NAMES-3.12c.md`, plus original tap names `Premonition`, `Buster Drop`, `Halo Switch`, `Ribbit Switch`, `Static Snap`, and `Venom Haze` alongside canon `Max Speed` `(C)`.
- **How to run:**
  - `./gradlew :common:clean build --no-watch-fs --console=plain`
  - `rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain`
