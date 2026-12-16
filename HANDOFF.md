# HANDOFF — Phase 3 step 3.12c: Exceed companions for Dragon Slayers

- **Goal:** [Phase 3 plan § 3.12c](docs/magic/phase-3-plan.md#L245) — give the 7 Dragon Slayer schools Exceed companions instead of movement forms on `B` (`TravelModes`), with Aera real flight, mana drain, tap effects while carried, client-side idle shoulder/companion rendering with K-menu visibility toggle, `ExceedShapes` cel-mesh models, GameTests, and `exceeds` AutoBench screenshots.
- **Last agent:** Antigravity, 2026-12-15
- **Done:**
  - Branched `magic/step-3.12c-exceeds` cleanly from `origin/main` (`16ff309`, which includes 3.12b, 3.13, 3.14).
  - `96f1bec`: Authored [NAMES-3.12c.md](NAMES-3.12c.md) with all 7 Dragon Slayer → Exceed pairs (5 canon, 2 original proposals `Volt` and `Nox`) and 7 tap effect names.
  - Implemented `Exceeds.java` (Aera real flight on `B` at Prestige II+, climb helper, continuous mana drain, safe no-fall-damage landing on dismiss/depletion, cast-blocking while carried except Exceed tap, and all 7 tap effects).
  - Implemented `ExceedShapes.java` (cel-shaded low-poly models with ink outlines and white Aera wings for all 7 Exceeds: idle perched on shoulder / trotting beside, and carried behind shoulders in flight) and `Scene.EXCEEDS` in `LookScenes` + `AutoBench` + `ci.yml`.
  - Wired K-menu Forms tab companion visibility toggle (`hide_exceed` in `MagicData.Lost`, `"exceed_toggle"` intent, `"hide_exceed"` synced in `rankTag` so nearby players hide/show your companion) and HUD carried tap/land hints.
  - Added `Step312cRulesTest.java` (JUnit) and `Step312cTests.java` (NeoForge GameTests).
- **In progress:**
  - Running `./gradlew :common:clean build --no-watch-fs --console=plain` to verify compilation and JUnit suite.
- **Next:**
  1. Fix any compiler/JUnit issues if reported, then run `rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain`.
  2. Commit & push checkpoint to `magic/step-3.12c-exceeds`, open Draft PR `"Phase 3 step 3.12c: Exceed companions"`.
  3. Wait for CI (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`), download & visually inspect rendered `exceeds-*` screenshots from `bench (neoforge)` log, and refine if any art/pose tweaks are needed before reporting to Evan.
- **Shared files touched (parallel work awareness for step 3.14):**
  - `Casting.java`, `UnisonRaids.java`, `TravelModes.java`, `Wings.java`, `MagicData.java`, `ModNetwork.java`
  - `WingsClient.java`, `ClientPayloads.java`, `PlayerFormLayer.java`, `LedgerEffects.java`, `TravelFx.java`, `ClientEvents.java`, `PlayerMenuScreen.java`
  - `LookScenes.java`, `AutoBench.java`, `.github/workflows/ci.yml`
- **Tests:** `./gradlew :common:clean build` running now.
- **Decisions and open questions:**
  - Waiting for Evan's review on `NAMES-3.12c.md`: `Volt` `(O)` for Lightning Dragon Slayer, `Nox` `(O)` for Poison Dragon Slayer, and original tap names `Premonition`, `Buster Drop`, `Halo Switch`, `Ribbit Switch`, `Static Snap`, and `Venom Haze`.
  - Idle Exceed companions show once unlocked at Prestige II (`!hideExceed`); K-menu toggle in Forms tab controls visibility across all nearby clients.
  - While carried by Exceed (`exceed_carrying`), `R` (`start1..4`) triggers the Exceed's own tap effect while normal spell slots and dodges are blocked.
- **How to run:**
  - `./gradlew :common:clean build --no-watch-fs --console=plain`
  - `rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain`
