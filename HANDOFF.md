# HANDOFF.md — Phase 3 Step 3.10: Common and Uncommon Items, Keys, Souls, and Soul Picker

- **Plan step:** [docs/magic/phase-3-plan.md](docs/magic/phase-3-plan.md) — Step 3.10: Items: Common and Uncommon
- **Branch:** `magic/step-3.10-items-common` (branched from `origin/magic/step-3.9c-souls` @ `e127247`, which already merged `origin/main` `45c3939`)
- **Last agent:** Antigravity, 2026-12-14

## Done
- Created `NAMES-3.10.md` with canon `(C)` vs original `(O)` tables for all 76 new items/keys/souls and 208 new spells (plus 48 soul partial/full form definitions). Confirmed Polaris and Deneb are anime-only filler (not manga canon) and kept real-constellation original silver keys.

## In progress
- Checkpoint 1 pushed for Evan's review of `NAMES-3.10.md`; building Step 3.10 engine, data, SoulShapes, and tests with the listed titles meanwhile.

## Next
1. Add `kind` on `ArsenalEntry` and `arsenal_target` on `SchoolDef` + `KitRules` + `KitCatalogNbt` + `KitJson`.
2. Implement Soul Picker (`G` draws/cycles/sheathes a soul into its partial form + partial spell bar; `V` enters/exits the drawn soul's full form or keeps equipped full form when nothing is drawn; `K` menu Loadout + Forms tabs).
3. Convert 3.9c soul partial spells to drawn-soul spells (`form_only: true`, `item: true`, `form = soul entry`) and generate all 3.10 Common & Uncommon items/keys/souls via `tools/data/items310.py`.
4. Add 24 new soul bodies to `SoulShapes.java` (`SLUGS` + head/body/arm) and enable `Soul body screenshots` on `magic/step-3.10-items-common` in `.github/workflows/ci.yml`.
5. Update unit tests (`KitRulesTest`, `Step214RulesTest`, `Step215RulesTest`, `StarterBalanceSheetTest`, `MagicPersistenceTest`, `WallSizesTest`, `Step38bRulesTest`) and add GameTests for items and the Soul Picker (`Step310Tests`).
6. Verify CI (build, gametest, bench fabric & neoforge) green and open draft PR.

## Decisions and open questions
- **Branched from `e127247` (`origin/magic/step-3.9c-souls`):** PR #119 had `gametest` green and `bench` in progress when starting Step 3.10, and already merged `origin/main` (`45c3939`).
- **Names for Evan:** see `NAMES-3.10.md` for all `(O)` names awaiting review.

## Tests
- Not run yet (initial checkpoint).

## How to run
```bash
./gradlew build
./gradlew :neoforge:runGameTestServer
```
