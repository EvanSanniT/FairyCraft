# HANDOFF — Phase 3 step 3.12c: Exceed companions for Dragon Slayers

- **Goal:** [Phase 3 plan § 3.12c](docs/magic/phase-3-plan.md#L245) — give the 7 Dragon Slayer schools Exceed companions instead of movement forms on `B` (`TravelModes`), with Aera real flight, mana drain, tap effects while carried, client-side idle shoulder/companion rendering with K-menu visibility toggle, `ExceedShapes` cel-mesh models, GameTests, and `exceeds` AutoBench screenshots.
- **Last agent:** Antigravity, 2026-12-15
- **Done:**
  - Branched `magic/step-3.12c-exceeds` cleanly from `origin/main` (`16ff309`, which includes 3.12b, 3.13, 3.14).
  - `96f1bec`: Authored [NAMES-3.12c.md](NAMES-3.12c.md) with all 7 Dragon Slayer → Exceed pairs (5 canon, 2 original proposals `Volt` and `Nox`) and 7 tap effect names.
  - `a524a58`: Implemented `Exceeds.java`, `ExceedShapes.java`, HUD/K-menu toggle (`hide_exceed` in `MagicData.Lost`, `"exceed_toggle"`, synced via `rankTag`), `Scene.EXCEEDS` bench scenes (`exceeds-idle`, `exceeds-idle-back`, `exceeds-flight`, `exceeds-flight-back`), `Step312cRulesTest` (JUnit), and `Step312cTests` (NeoForge GameTests).
- **In progress:**
  - Opening Draft PR `"Phase 3 step 3.12c: Exceed companions"` and running GitHub Actions CI + NeoForge AutoBench screenshot inspection.
- **Next:**
  1. Wait for CI workflows (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`) to finish green.
  2. Download and visually inspect `exceeds-idle`, `exceeds-idle-back`, `exceeds-flight`, `exceeds-flight-back` screenshots and `budget.txt` from `bench (neoforge)` CI log.
  3. Report to Evan for name approval (`NAMES-3.12c.md`) and merge sign-off.
- **Shared files touched (parallel work awareness for step 3.14):**
  - `Casting.java`, `UnisonRaids.java`, `TravelModes.java`, `Wings.java`, `MagicData.java`, `ModNetwork.java`
  - `WingsClient.java`, `ClientPayloads.java`, `PlayerFormLayer.java`, `LedgerEffects.java`, `TravelFx.java`, `ClientEvents.java`, `PlayerMenuScreen.java`
  - `LookScenes.java`, `AutoBench.java`, `.github/workflows/ci.yml`
- **Tests (2026-12-15):**
  - `./gradlew build --no-watch-fs --console=plain`: **PASSED** (`common`, `fabric`, `neoforge`, `checkCommonImports`, `checkMagicLook`)
  - JUnit (`:common:test`): **274/274 passed** (0 failed, 0 skipped)
  - NeoForge GameTests (`:neoforge:runGameTestServer`): **332/332 passed**
  - GitHub Actions CI (`build`, `gametest`, `bench`): pending
- **Decisions and open questions:**
  - Waiting for Evan's review on `NAMES-3.12c.md`: `Volt` `(O)` for Lightning Dragon Slayer, `Nox` `(O)` for Poison Dragon Slayer, and original tap names `Premonition`, `Buster Drop`, `Halo Switch`, `Ribbit Switch`, `Static Snap`, and `Venom Haze`.
  - Idle Exceed companions show once unlocked at Prestige II (`!hideExceed`); K-menu toggle in Forms tab controls visibility across all nearby clients.
  - While carried by Exceed (`exceed_carrying`), `R` (`start1..4`) triggers the Exceed's own tap effect while normal spell slots and dodges are blocked.
- **How to run:**
  - `./gradlew :common:clean build --no-watch-fs --console=plain`
  - `rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain`
