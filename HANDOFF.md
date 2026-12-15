# HANDOFF — Phase 3 step 3.12b: Playtest follow-ups

- **Plan:** [docs/magic/phase-3-plan.md](docs/magic/phase-3-plan.md) sections 0–3 and step 3.12b
- **Branch:** `magic/step-3.12b-playtest` (created from `origin/main` @ `0b6b37f`)
- **Last agent:** Antigravity (Gemini), 2026-12-15
- **Parallel work boundary:** Step 3.14 (`magic/step-3.14-load-test`) is being built in parallel by Codex. Shared files we plan to keep minimal edits in: `Casting.java`, `LedgerEffects.java`, `.github/workflows/ci.yml`.

## Done
- Audited all 3.12b items against `origin/main` (`0b6b37f`):
  - **Dodge key:** No Brad dodge key exists on `main`. Taken keybinds in `ClientEvents.java`: `R` (`cast`), `V` (`exit_form`), `K` (`ledger`), `G` (`swap_item`), `B` (`travel`), `H` (`powerup`), `U` (`unison`). New `DODGE` key will bind to `key("dodge", 342)` (`Left Alt`).
  - **Requip partial forms (`sword_magic`):** Both plan items are already in `main`:
    - `Black Wing Armor` (`arcaneguilds:armor_black_wing`) already exists as a Rare Requip item granting its own spells (`armor_black_wing_moon_flash`, `black_wing_dive`).
    - `Flight Armor` already exists in `TravelModes.java` (`Map.entry("arcaneguilds:sword_magic", new Mode(Kind.RUN, "Flight Armor", 4, 6, 20, 0.25, 0.6, "flight_armor"))`) with speed boost, Mana drain, Jump Boost II, fall-damage immunity, and `TravelFx.flightArmor` visuals.
    - No missing implementation found here; skipping duplicate work unless visual/spec review shows an issue.
  - **Iron Hide (`beast_soul_iron_hide.json`):** Still uses `"self_effects": "resistance:60:1"` and 8 plates in `Step215Shapes.ironHide` — needs 5-plate damage-blocking implementation + 5 plates in visuals + test updates.
  - **Dark Écriture: Darkness & Heavenly Body full forms:** Neither `script_magic.json` nor `heavenly_body.json` has `"full_forms"` yet.
  - **Beast Soul lingering bug:** Needs root-cause isolation across leave-form/respawn/dimension/client-track sync and a GameTest.
- Authored `NAMES-3.12b.md` at repo root with all 76 movement spells (2 per school × 38 schools), `Dark Écriture: Darkness` + 4 spells, and proposed `Astral Body` (`heavenly_body`) + 4 canon Jellal spells, each tagged `(C)` / `(O)` (`0d84cbd`).
- Implemented Iron Hide 5-plate blocking (`beast_soul_iron_hide.json`, `Casting.Aura.plates` + `Casting.guarded`, `Step215Shapes.ironHide` drawing 5 plates & removing broken plates, `LedgerEffects.guardHits`, `PowerScore.protect`, `WallSizesTest`, `Step211RulesTest`, `Step211Tests`).
- Fixed Beast Soul / full-form lingering bug across server & client (`Casting.syncScale` called from `Power.syncAttributes`, `Casting.endForm` cancelling pending form moves, `Casting.input("exit")` cancelling full-form windups, `LedgerEffects.reconcileLocalForm` called from `ClientPayloads.sync`) (`c149bc1`).
- Implemented movement spells engine (`MovementSpells`, `DODGE` keybind on Left Alt, `Casting.castDodge` + 6-tick shot pass-through in `Casting.targets`, `DashBehavior` / `BlinkBehavior` 4-direction/vault/backstep support, Rank C gate at Lv 50, `FormSlots` no-leave on dodge, K menu Loadout dodge strip, and `SpellHud` dodge icon + cooldown).
- Generated all 76 movement spells (`2` × `38` schools) + `Dark Écriture: Darkness` and `Astral Body` (`heavenly_body`) full forms + their 8 full-form spells via `tools/data/playtest312b.py`.
- Added bespoke cel-shaded full-form visuals (`FullFormShapes.darkness`, `FullFormShapes.astralBody`, `PlayerFormLayer`, `LedgerEffects.form`), 8 full-form spell presets + 5 dodge trail presets (`Step312bShapes`, `FxPresets`, `KnownFxPresets`, `SoundStacks`).
- Updated JUnit count/band tests (`KitRulesTest`, `StarterBalanceSheetTest`, `MagicPersistenceTest`, `Step215RulesTest`, `Step33-36RulesTest`), added `Step312bRulesTest` & `Step312bTests` GameTests, added `dodges` & `forms-312b` bench scenes (`LookScenes`, `AutoBench`, `.github/workflows/ci.yml`) (`d7abbac`).
- Fixed `Step312bTests` GameTest arena coordinates & dummy movement target setup so `:neoforge:runGameTestServer` passes cleanly.

## In progress
- Running final local checks (`:common:test`, `build`, `:neoforge:runGameTestServer`), verifying GitHub Actions CI (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`), and preparing the Draft PR / report.

## Next
1. Confirm GitHub Actions CI is green on `magic/step-3.12b-playtest` (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`).
2. Open Draft PR (`"Phase 3 step 3.12b: movement spells and playtest follow-ups"`) when Evan reviews `NAMES-3.12b.md` and approves the `(O)` names + `Astral Body` (removing `HANDOFF.md` and `NAMES-3.12b.md` only before marking ready).

## Tests
- `./gradlew :common:test`: PASS (267/267, 0 failed, 0 skipped, 2026-12-15).
- `./gradlew build`: PASS (`checkCommonImports`, `checkMagicLook`, `:common:check`, `:fabric:build`, `:neoforge:build`, 2026-12-15).
- `./gradlew :neoforge:runGameTestServer`: PASS (exit code 0, all GameTests green, 2026-12-15).

## Decisions & open questions
- `NAMES-3.12b.md` awaiting Evan's approval for `(O)` names and the proposed Heavenly Body form name **Astral Body**.
- Replaced proposed `Card Conversion` with `Trump Card: Slip` because `arcaneguilds:card_conversion` already exists in the move catalog.

## Shared files touched (for parallel 3.14 coordination)
- `Casting.java` (Aura plates + guarded check, syncScale/endForm cleanup, `castDodge` / `isPhasingShots`)
- `LedgerEffects.java` (`reconcileLocalForm`, `guardHits` for `beast_soul_iron_hide`, `form` cases for `dark_ecriture_darkness` & `astral_body`)
- `.github/workflows/ci.yml` (`Movement spells and new form screenshots` NeoForge bench step for `magic/step-3.12b-playtest`)

## How to run
- `./gradlew :common:test`
- `./gradlew build`
- `./gradlew :neoforge:runGameTestServer`
