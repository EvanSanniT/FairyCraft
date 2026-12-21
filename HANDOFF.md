# HANDOFF — Phase 4 step 4.13: Wardrobe + Requip Revamp (`magic/step-4.13-wardrobe`)

- **Goal:** [Phase 4 plan § 9 & § 10b](docs/magic/phase-4-plan.md#L145) + Requip revamp (all 19 original 3D Requip armours drawn on the body, rank sync, swap flash FX, in-hand weapons, K-menu preview).
- **Last agent:** Antigravity, 2026-12-21
- **Done (Part 0 — 4.13 fix round complete):**
  - Merged `origin/main` (`f50ab9e2`, includes step 4.11 PR #169 & `0.9.2.2` `ArmourLayerMixin` fix) cleanly (`80c02523`).
  - Reverted `Casting.java` completely (`0` diff vs `origin/main`, removing `testHit`); updated `Step413Tests.cosmeticsNeverChangeAttributesOrSpellDamage` to use public `Casting.input(caster, "start1")`.
  - Fixed `PlayerMenuScreen.java` tab bar to use a balanced two-row layout when `tabs.length > 5` so every tab label (`Character`, `Techniques`, `Forms`, `Arsenal`, `Armour`, `Wardrobe`, `Quests`, `Records`) renders untruncated.
  - Updated `tools/art/wardrobe/make_wardrobe_art.py` to preserve all existing `en_us.json` Unicode escapes (append-only diff for new keys) and thickened cape & outfit geometry (`inflate` 0.42–1.08, raised shoulder pauldrons/mantles, clasps, flared skirts, belts, cuffs, collars, hood rims, goggles, tiara).
  - Updated `LookScenes.java`, `AutoBench.java`, and `.github/workflows/ci.yml`: close-up 3-player/4-player bench views (`wardrobe-close-front`, `wardrobe-close-back`, `wardrobe-close-3q`, `wardrobe-close-auras`) placed after `poses` (`armor_stand`s cleared), and all 8 Aura Colours switched to `"release"` beat so every aura hue renders clearly.
- **In progress (Part 1 — Requip revamp, starting now):**
  1. Audit `sword_magic.json` (19 `armor_*` entries), `Armour.java`, `WeaponFx` / held item code, and `ArmourWorn` / `GearLook` / `ModNetwork.rankTag`.
  2. Sync drawn Requip id (`requip`) in `ModNetwork.rankTag` -> `GearLook`.
  3. Generate original chunky 3D models & textures (`tools/art/armour/make_requip_armour.py` -> `RequipModels.java` + textures/icons) for all 19 Requip armours (distinct wings/skirts/pauldrons/capes, canon names only).
  4. Render drawn Requip armour on top of cosmetics/armour (`ArmourWorn` / `PlayerFormLayer` + first-person arm + K-menu preview) and hide/replace underlying armour cleanly; putting it away restores the previous look.
  5. Add short original Requip swap flash effect (~0.3s particles & burst in the armour's colours) and in-hand weapon rendering for the 8 weapon-bearing armours.
  6. Add NeoForge GameTests (sync carries drawn armour, putting away clears it, mobs unaffected) + AutoBench front/back + swap mid-way shots & CI `FCIMG` steps, push, and stop for Claude's review.
- **Shared files touched:** `AutoBench.java`, `LookScenes.java`, `PlayerMenuScreen.java`, `WardrobeTab.java`, `WardrobeClient.java`, `WardrobeWorn.java`, `WardrobeModels.java`, `Wardrobe.java`, `ModNetwork.java`, `ModCommands.java`, `Permissions.java`, `Progression.java`, `Mastery.java`, `Requests.java`, `QuestCatalog.java`, `Quests.java`, `EngineeringBench.java`, `SpellScrollItem.java`, `FxPresets.java`, `LedgerEffects.java`, `MagicFx.java`, `PlayerFormLayer.java`, `PowerUpAura.java`, `.github/workflows/ci.yml`, `en_us.json`, `docs/COMMANDS.md`, and 9 quest JSONs (`Casting.java` is untouched vs `main`).
- **Tests (verified after Part 0 fixes + `main` merge):**
  - `./gradlew build`: ✓ PASS (`common`, `fabric`, `neoforge`)
  - JUnit (`:common:test`): ✓ 505/505 PASS
  - NeoForge GameTests (`:neoforge:runGameTestServer`): ✓ 564/564 PASS (2026-12-21)
- **How to run:**
  - `./gradlew :common:clean build --no-watch-fs --console=plain`
  - `rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain`
