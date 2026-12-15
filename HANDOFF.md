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
- Authored `NAMES-3.12b.md` at repo root with all 76 movement spells (2 per school × 38 schools), `Dark Écriture: Darkness` + 4 spells, and proposed `Astral Body` (`heavenly_body`) + 4 canon Jellal spells, each tagged `(C)` / `(O)`.

## In progress
- Pushed `NAMES-3.12b.md` checkpoint for Evan's review; proceeding with placeholder-safe IDs & implementation (easy to rename titles from approved table).

## Next
1. Fix full `beast_soul_full` lingering bug (body look, scale, HUD, bar) + Iron Hide 5-plate blocking (`Casting`, `Step215Shapes`, `LedgerEffects`, `WallSizesTest`, `Step211Tests`).
2. Add `DODGE` keybind (`Left Alt`), movement-spell engine (short dash + ~6-tick projectile/spell pass-through + Rank C school-specific moves + non-slot gating), K-menu Loadout row under the 4 slots, and `SpellHud` dodge icon + cooldown.
3. Generate all 76 movement spells + 2 new full forms (`dark_ecriture_darkness_full`, `astral_body_full`) + 8 full-form spells via `tools/data/playtest312b.py`, add cel-shaded full-form visuals (`FullFormShapes` / `PlayerFormLayer`), and pass `Step30RulesTest`, `SpellReachTest`, and count tests.
4. Add `"dodges"` multi-page bench scene (`LookScenes` + `AutoBench`) + `.github/workflows/ci.yml` branch trigger, add `Step312bRulesTest` & `Step312bTests` GameTests, run full local tests & CI, and open Draft PR.

## Tests
- Not run yet (documentation checkpoint only).

## Decisions & open questions
- `NAMES-3.12b.md` awaiting Evan's approval for `(O)` names and the proposed Heavenly Body form name **Astral Body**.
- Replaced proposed `Card Conversion` with `Trump Card: Slip` because `arcaneguilds:card_conversion` already exists in the move catalog.

## Shared files touched (for parallel 3.14 coordination)
- None yet (code edits start in next checkpoint).

## How to run
- `./gradlew :common:test`
- `./gradlew build`
- `./gradlew :neoforge:runGameTestServer`
