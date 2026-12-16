# HANDOFF — Phase 3 step 3.12c: Exceed companions for Dragon Slayers

- **Goal:** [Phase 3 plan § 3.12c](docs/magic/phase-3-plan.md#L245) — give the 7 Dragon Slayer schools Exceed companions instead of movement forms on `B` (`TravelModes`), with Aera real flight, mana drain, tap effects while carried, client-side idle shoulder/companion rendering with K-menu visibility toggle, `ExceedShapes` cel-mesh models, GameTests, and `exceeds` AutoBench screenshots.
- **Last agent:** Antigravity, 2026-12-15
- **Done:**
  - Branched `magic/step-3.12c-exceeds` cleanly from `origin/main` (`16ff309`, which includes 3.12b, 3.13, 3.14).
  - `96f1bec`: Authored [NAMES-3.12c.md](NAMES-3.12c.md) with all 7 Dragon Slayer → Exceed pairs (5 canon, 2 original proposals `Volt` and `Nox`) and 7 tap effect names.
  - `a524a58`: Implemented `Exceeds.java`, `ExceedShapes.java`, HUD/K-menu toggle (`hide_exceed` in `MagicData.Lost`, `"exceed_toggle"`, synced via `rankTag`), `Scene.EXCEEDS` bench scenes (`exceeds-idle`, `exceeds-idle-back`, `exceeds-flight`, `exceeds-flight-back`), `Step312cRulesTest` (JUnit), and `Step312cTests` (NeoForge GameTests).
  - Visual polish after reviewing CI screenshots from run `49697300208`: pitched carried Exceeds ~+75° upright above the horizontal flyer's back with larger spread white Aera wings (`ExceedShapes.java`), refined outer shoulder perch (`ox = .36, oy = 1.48`), cleared `UnisonFx.clearStandIns()` in `LookScenes.resetPeaks()`, and moved `exceeds-*` camera framing clear of foreground actors & dummy.
- **In progress:**
  - Re-verifying full build, JUnit, GameTests, and CI bench screenshots on polished commit.
- **Next:**
  1. Confirm CI (`build`, `gametest`, `load-test`, `bench (fabric)`, `bench (neoforge)`) is green and inspect updated `exceeds-*` screenshots.
  2. Report to Evan for name approval (`NAMES-3.12c.md`) and merge sign-off (PR #130 remains draft until Evan reviews & `HANDOFF.md`/`NAMES-3.12c.md` removal before marking ready).
- **Shared files touched (parallel work awareness for step 3.14):**
  - `Casting.java`, `UnisonRaids.java`, `TravelModes.java`, `Wings.java`, `MagicData.java`, `ModNetwork.java`
  - `WingsClient.java`, `ClientPayloads.java`, `PlayerFormLayer.java`, `LedgerEffects.java`, `TravelFx.java`, `ClientEvents.java`, `PlayerMenuScreen.java`
  - `LookScenes.java`, `AutoBench.java`, `.github/workflows/ci.yml`
- **Tests (2026-12-15):**
  - Prior commit `dcda13a`: local `./gradlew build` PASSED, JUnit `274/274`, NeoForge GameTests `332/332`; GitHub CI run `49697300208` PASSED (`build`, `gametest`, `load-test`, `bench (neoforge)`, `bench (fabric)`), `budget.txt`: `casts=29 peakLive=384 peakPlayer=118 peakCast=60 caps=600/150/90 result=PASS`.
  - Current polished commit: running build + GameTests + CI now.
- **Decisions and open questions:**
  - Waiting for Evan's review on `NAMES-3.12c.md`: `Volt` `(O)` for Lightning Dragon Slayer, `Nox` `(O)` for Poison Dragon Slayer, and original tap names `Premonition`, `Buster Drop`, `Halo Switch`, `Ribbit Switch`, `Static Snap`, and `Venom Haze`.
- **How to run:**
  - `./gradlew :common:clean build --no-watch-fs --console=plain`
  - `rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain`
