# HANDOFF — Phase 4 step 4.13: Wardrobe and cosmetics; Requip armour drawn on the body

- **Goal:** [Phase 4 plan § 9 & § 10b](docs/magic/phase-4-plan.md#L145) — build the Wardrobe tab in `PlayerMenuScreen` (`K` menu), earned cosmetic data/persistence/sync (no stats, never sold), guild marks (6 canon placements + colour + guild/original emblem), 12 chunky 3D capes, 12 outfits, aura colours, gentle spell trail tints, titles (including `Firsts` + quests/bosses/achievements), step 4.10 vehicle paints/emblems, `/fc cosmetic give|list` op command, quest cosmetic rewards, and original 3D body models for all 19 Requip armours drawn over everything else when equipped.
- **Last agent:** Antigravity, 2026-12-20
- **Done:**
  - Branched `magic/step-4.13-wardrobe` cleanly from `origin/main` (`58cbb128`, release `0.9.2`).
  - Audited existing systems: `GearSlots` (`SHOWN_KEY`, 4+4 inventory columns), `ArmourModels`/`ArmourWorn`/`GearLook` (`tools/art/armour/make_set_armour.py`), `Firsts`, `Quests` / `QuestCatalog.Reward`, `sword_magic.json` (19 `armor_*` sets), and `VehicleFrame` / `VehicleRenderer`.
  - Authored [NAMES-4.13.md](NAMES-4.13.md) listing all proposed guild mark placements/colours/motifs, 12 capes, 12 outfits, aura colours, spell trail tints, titles, and vehicle paints & emblems (`(O)`), plus verified existing Requip canon sets (`(C)`).
- **In progress (waiting for Evan's review):**
  - Stopped cleanly after pushing `NAMES-4.13.md` for Evan's name approval before wiring the new cosmetics into code and JSONs (`Names first: list every new cosmetic, cape, outfit, title, paint and emblem name in NAMES-4.13.md. Then STOP and wait for Evan's approval before wiring them in.`).
- **Next (after Evan approves `NAMES-4.13.md`):**
  1. **Part 1 (before Claude review stop point):**
     - Add cosmetic registry/catalog & per-player saved unlocks + equipped selections (`Wardrobe.java`, zero stats), `/fc cosmetic give|list`, quest `cosmetics` reward field in `QuestCatalog`/`Quests`, and rank sync extensions (`BuildCheck` + `ModNetwork` + `GearLook`/client state).
     - Generate original guild mark PNG art + 12 chunky 3D cape models/textures (+ outfits scaffold/generator extending `make_set_armour.py`), wire aura colour + gentle spell trail tint hooks.
     - Build `Wardrobe` tab in `PlayerMenuScreen`, render guild marks in all 6 canon placements + capes in `PlayerFormLayer`/`ArmourWorn`, add `AutoBench` jobs + CI `FCIMG` steps + Part 1 tests, push, and open draft PR for Claude's review.
  2. **Part 2 (after Claude's review):**
     - Add all 19 original 3D Requip armour models (`make_requip_armour.py` / `ArmourModels` / `ArmourWorn` drawn above cosmetics/armour while equipped), complete outfits, titles (under nametag + K menu, wired to `Firsts`, quests, achievements), vehicle paints & emblems (`LacrimaVehicle` + `VehicleRenderer`), remaining GameTests/JUnit checks, and final CI verification.
- **Shared files touched:** None yet (`NAMES-4.13.md`, `HANDOFF.md` only).
- **Tests:** Not yet run (names-approval checkpoint only).
- **Decisions and open questions:**
  - Waiting on Evan's approval of all `(O)` names in [NAMES-4.13.md](NAMES-4.13.md).
- **How to run:**
  - `./gradlew :common:clean build --no-watch-fs --console=plain`
  - `rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain`
