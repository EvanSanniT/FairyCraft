# HANDOFF — Phase 4 Part 7: Requip (`sword_magic`) looks

- **Branch:** `magic/p4-looks-sword_magic` (merged latest `origin/main` @ `47d186f6`, Parts 0–6, 8, 9a, sounds, and gear shapes merged)
- **Scope:** Phase 4 Part 7, wave 1 — **Requip (`sword_magic`) only** (**87/88** spells; `pool_p8_requip_dagger_recall` explicitly left untouched until Claude's PR lands on `main`). Stopping after this PR for Claude's review and Evan's contact-sheet sign-off before starting the next school.
- **Last agent:** Antigravity (Gemini), 2026-12-21

## Done
- Merged `origin/main` (`47d186f6`) cleanly into `magic/p4-looks-sword_magic`.
- Fixed `FxPresets.java:1425`: `Pose.ARM_THRUST` → `Pose.PALM_THRUST`.
- **`common/src/main/java/com/arcaneguilds/magic/client/fx/RequipShapes.java`:**
  - **87/87 covered `sword_magic` spells** (`76` original + `11` new Part 8 spells) across **37 distinct cel-shaded 3D silhouettes & motions**.
  - Added 11 distinct forged weapon/gear archetypes for Part 8:
    - `pool_p8_requip_banner_of_the_knight` (`knight_banner`): planted standard, cross finial, fluttering swallowtail pennant, rally ring
    - `pool_p8_requip_chain_flail` (`chain_flail`): spiked iron flail ball sweeping outer radius on linked chain segments
    - `pool_p8_requip_draw_cut` (`iaido_draw`): slanted scabbard + coiled flash-draw crescent
    - `pool_p8_requip_estoc` (`estoc_pierce`): needle-rigid diamond estoc piercing shattering guard rings
    - `pool_p8_requip_executioners_sword` (`executioner_cleave`): broad greatsword vertical chop + shockwave dust burst
    - `pool_p8_requip_jousting_lance` (`joust_lance`): conical tournament vamplate + striped jousting lance + wind cones
    - `pool_p8_requip_pavise` (`pavise_wall`): tall siege tower shield with iron cross-brace + 3 glowing pip gems (`hits: 3`)
    - `pool_p8_requip_rapier_salute` (`rapier_salute`): swept bell-hilt rapier salute arc + Z-feint pinpoint tip spark
    - `pool_p8_requip_swordbreaker` (`swordbreaker_parry`): notched parrying blade catching strikes with deflection sparks
    - `pool_p8_requip_twin_scabbards` (`twin_scabbards`): twin shoulder-flanking scabbards snapping inward (`plates: 2`)
    - `pool_p8_requip_vaulting_staff` (`vault_staff`): iron-shod quarterstaff vault arc + upward spring rings
  - Zero edits to `Part8Presets`, `Part8Looks`, `tools/data/pools_p8.py`, Slayer looks (`SlayerShapes`, `slayers_p6.py`), or Claude's `pool_p8_requip_dagger_recall`.
  - Zero `MagicKits.bundled()` calls in client code; zero warning circles; zero terrain edits; zero move number/behaviour changes; Step 3.14 load-budget compliant (`low` path).
- **Test:** `common/src/test/java/com/arcaneguilds/magic/RequipLooksTest.java` updated to verify all `87` covered `sword_magic` spells (skipping `pool_p8_requip_dagger_recall`).
- **Contact sheets (`FCIMG`):** `AutoBench` job `p7-sword-magic` automatically captures all `87` entries in `RequipShapes.SPECS` at release + impact; `.github/workflows/ci.yml` prints 4×4 `FCIMG p7-requip-<page>` contact sheets on `neoforge`.

## Tests (2026-12-21)
- `./gradlew build --no-watch-fs --console=plain`: **PASS** (1 m 07 s, clean build, Fabric + NeoForge, `checkCommonImports`, `checkMagicLook`)
- JUnit: **527/527 passed** (`0` failures, `0` errors)
- `:neoforge:runGameTestServer`: **All 598 required tests passed** (49 s)
- Zero `MagicKits.bundled()` calls in `common/src/main/java/com/arcaneguilds/magic/client/`.

## Next
1. Open/review Draft PR `Phase 4 Part 7: Requip (sword_magic) unique spell looks` and inspect `FCIMG p7-requip-*` contact sheets in CI `bench (neoforge)`.
2. Stop for Claude's review & Evan's sign-off before starting the next school.
3. Add `pool_p8_requip_dagger_recall` after Claude's PR merges to `main`, and remove `HANDOFF.md` before final merge.
