# HANDOFF — Phase 4 step 4.13 (Part 1): Wardrobe tab, guild marks, capes, outfits & tints

- **Goal:** [Phase 4 plan § 9 & § 10b](docs/magic/phase-4-plan.md#L145) — build Part 1 of step 4.13 (Wardrobe tab in `PlayerMenuScreen`, earned zero-stat cosmetics, guild marks in all 6 canon placements + original crests + 8 inks + live guild colour, 12 chunky 3D capes, 12 chunky 3D outfits, 8 Second-Origin / Power-Up aura colours including `aura_breeze_jade`, 6 gentle spell trail tints, quest `"cosmetics"` rewards, `/fc cosmetic give|list`, `AutoBench` showcase + CI `FCIMG` log steps, JUnit + GameTests), push and open a draft PR, and **stop for Claude's review** before Part 2 (19 Requip 3D armour models, titles under nametag, vehicle paints & emblems).
- **Last agent:** Antigravity, 2026-12-20
- **Done:**
  - Picked up Claude's approved `NAMES-4.13.md` commit (`ad441646`: `aura_breeze_jade`, Prestige III `outfit_saint_vestments`).
  - Implemented `com.arcaneguilds.magic.cosmetic.Wardrobe`: 57 pure-cosmetic entries (7 mark placements, 4 original crests, 8 mark inks, 12 capes, 12 outfits with `outfit_saint_vestments` strictly gated at Prestige III, 8 aura colours, 6 spell trail tints). Unlocks persist under `arcaneguilds.wardrobe` in player extra NBT and sync in `ModNetwork.rankTag` and ledger `State`.
  - Wired progression/world unlock hooks (`Progression` rank/prestige/bosses, `Requests` job board, `Mastery` move level 3, `LoadoutRules` / `SpellScrollItem` / `ModCommands` Move Dex, `EngineeringBench` vehicle crafting, `ModCommands` guild join/create), plus `QuestCatalog.Reward.cosmetics` across 9 existing quest chapters. Future step 4.14 unlock sources carry `TODO(step-4.14)` comments and remain testable via `/fc cosmetic give|list`.
  - Updated `Permissions.FC`, `ModCommands` (`/fc cosmetic give <player> <cosmetic|all>`, `/fc cosmetic list [player]`), and `docs/COMMANDS.md`.
  - Generated all original assets via [tools/art/wardrobe/make_wardrobe_art.py](tools/art/wardrobe/make_wardrobe_art.py): 4 original 32×32 crest PNGs, 24 entity texture sheets (12 capes + 12 outfits), 57 GUI icons, `WardrobeModels.java` chunky 3D cube tables, and all `en_us.json` keys.
  - Built client rendering and HUD integration: `WardrobeClient`, `WardrobeWorn` (6-part chunky outfits, swaying chunky capes, and billboard-free body-zone Guild Marks), aura tint overrides in `PlayerFormLayer`, `PowerUpAura`, `MagicFx.prestigeMote`, gentle 30% spell trail tint shift in `MagicFx` / `FxPresets` / `LedgerEffects`, and `WardrobeTab` inside `PlayerMenuScreen` (`Tab.WARDROBE`).
  - Added JUnit `WardrobeTest`, NeoForge GameTests `Step413Tests`, `AutoBench` showcase jobs (`wardrobe-marks`, `wardrobe-capes-0/1`, `wardrobe-outfits-0/1`, `wardrobe-auras`, front/back + `menu-scale2-wardrobe`), and `.github/workflows/ci.yml` `FCIMG` log prints for `magic/step-4.13-wardrobe`.
- **In progress (Part 1 review gate):**
  - Ready for Claude's review before Part 2.
- **Next (Part 2, after Claude's review):**
  1. Generate original 3D models & textures (`make_requip_armour.py`) for all 19 Requip `armor_*` sets (`sword_magic.json`), drawn in `ArmourWorn` / `WardrobeWorn` over cosmetics & FairyCraft armour whenever equipped, plus GameTest & front/back bench screenshots.
  2. Implement Wardrobe `Titles` section (`Firsts` titles + existing story quest titles + new Part 2 achievement/boss titles in `NAMES-4.13.md`) and under-nametag display.
  3. Implement Step 4.10 `Vehicle Paints` & `Vehicle Emblems` in `LacrimaVehicle` / `VehicleRenderer` + Wardrobe section + bench screenshots.
- **Shared files touched:** `ModCommands.java`, `ModNetwork.java`, `Permissions.java`, `Requests.java`, `Casting.java`, `Progression.java`, `Mastery.java`, `SpellScrollItem.java`, `QuestCatalog.java`, `Quests.java`, `EngineeringBench.java`, `AutoBench.java`, `LookScenes.java`, `ClientPayloads.java`, `FxPresets.java`, `LedgerEffects.java`, `MagicFx.java`, `PlayerFormLayer.java`, `PlayerMenuScreen.java`, `PowerUpAura.java`, `.github/workflows/ci.yml`, `en_us.json`, `docs/COMMANDS.md`, and 9 quest JSONs.
- **Tests:**
  - `:common:clean build`: ✓ PASS (`common`, `fabric`, `neoforge` JARs + checks green after merging `origin/main` `5107eb7f` / `0.9.2.2`, 2026-12-20)
  - JUnit (`:common:test`): ✓ 505/505 PASS (`0 failed`, `0 skipped`, includes `WardrobeTest`)
  - NeoForge GameTests (`:neoforge:runGameTestServer`): ✓ 559/559 PASS (includes all 4 `Step413Tests`, `CommandListTests`, `PermissionTests`)
  - CI run `50667515616` (`ec33fd9f`): `build` ✓, `load-test` ✓, `gametest` ✓, `bench (fabric)` ✓, `bench (neoforge)` ✓ (all 11 Wardrobe `FCIMG` screenshots inspected cleanly)
- **Decisions and open questions:**
  - Left `NAMES-4.13.md` and `HANDOFF.md` in place during draft PR review per instructions (delete before marking final PR ready to merge).
- **How to run:**
  - `./gradlew :common:clean build --no-watch-fs --console=plain`
  - `rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain`
