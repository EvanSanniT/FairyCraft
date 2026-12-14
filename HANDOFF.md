# HANDOFF.md — Phase 3 Step 3.10: Common and Uncommon Items, Keys, Souls, and Soul Picker

- **Plan step:** [docs/magic/phase-3-plan.md](docs/magic/phase-3-plan.md) — Step 3.10: Items: Common and Uncommon
- **Branch:** `magic/step-3.10-items-common` (branched from `origin/magic/step-3.9c-souls` @ `e127247`, which already merged `origin/main` `45c3939`)
- **Last agent:** Antigravity, 2026-12-14

## Done
- `NAMES-3.10.md` written and pushed at `5c5d537` with canon `(C)` vs original `(O)` tables for all 76 new items/keys/souls and 208 new spells (plus 48 soul partial/full form definitions).
- Engine updates:
  - Added `kind` on `ArsenalEntry` (reuses `weapon.kind` for Requip/Guns; suit for Cards; spirit family for Celestial; soul family for Take Over), plus `isSoul()`.
  - Added `arsenal_target` on `SchoolDef`, `KitJson`, `KitCatalogNbt`, and `KitRules` per-rarity validation.
  - Implemented Soul Picker (`Casting`, `LoadoutRules`, `ItemKits`, `ModNetwork`, `PlayerMenuScreen`): `G` draws/cycles/sheathes a soul into its partial form & partial spell bar; `V` while a soul is drawn enters its full form (and `V` again returns to its partial bar; with no soul drawn `V` uses the equipped form); `K` menu Loadout tab has scrollable soul/item chips and Forms tab shows each collected soul's partial and full spells with vertical scrolling; Arsenal tab sorts by `(rarity, kind, title)`.
- Data generator `tools/data/items310.py` (idempotent, run after `items39a.py`, `items39b.py`, `items39c.py`):
  - Converted all 24 3.9c souls' 36 partial spells to drawn-soul item spells (`form_only: true`, `item: true`, `form: soul entry id`) and removed them from `pool_moves`.
  - Generated 76 Common/Uncommon entries and 256 new move JSONs (12 Requip, 9 Guns, 9 Cards, 22 Celestial keys, 24 souls), `arsenal_target` on all 7 item schools, and updated `ItemLooks.java` (450 looks).
- Added 24 new soul bodies to `SoulShapes.java` (`SLUGS` = 48 total, plus `head`, `body`, `arm`) and enabled `Soul body screenshots` on `magic/step-3.10-items-common` in `.github/workflows/ci.yml`.
- Updated `KitRulesTest`, `Step214RulesTest`, `Step215RulesTest`, `StarterBalanceSheetTest`, `MagicPersistenceTest`, `WallSizesTest`, `Step38bRulesTest`; added `Step310RulesTest` and `Step310Tests`.

## In progress
- Pushed final implementation checkpoint; monitoring GitHub Actions CI (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`).

## Next
1. Confirm GitHub Actions CI (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`) is green and check `Soul body screenshots` in `bench (neoforge)` log.
2. Open a draft PR to `main` titled `"Phase 3 step 3.10: Common and Uncommon items, souls and the soul picker"`.
3. After Evan reviews `NAMES-3.10.md` and approves original names, switch any renamed titles and remove `HANDOFF.md` and `NAMES-3.10.md` before marking PR ready.

## Decisions and open questions
- **Canon soul forms kept as normal/school forms:** Kept `beast_arm_iron_bull`, `beast_arm_black_bull`, `beast_soul_lizardman`, `beast_arm_bear`, `soul_extinctor`, `evil_explosion`, `darkness_stream`, `satan_soul_full`, `beast_soul_full`, `animal_soul_cat`, `animal_soul_penguin`, `animal_soul_bird`, `animal_soul_rabbit`, and `animal_soul_harpy` as normal starter/pool/school-full-form spells (not converted to G-drawn Arsenal entries) so existing starter two-move kits, progression (`grows`), `FormSlotsTest`, `Step29Tests`, `StarterBalanceSheetTest`, and `LedgerTests` stay intact as requested.
- **Drawn soul partial forms do not drain Mana passively:** While a soul is drawn with `G`, its partial form acts like a drawn Requip weapon (0 passive drain; spells & full form spend Mana). Full forms entered with `V` drain Mana at `6.0/s` and never time out early.
- **Names for Evan:** See `NAMES-3.10.md` for all `(O)` names awaiting approval.

## Tests
- `./gradlew build --no-daemon`: PASS (2026-12-14) — `common`, `fabric`, `neoforge`, `checkCommonImports`, `checkMagicLook`.
- `tools/pack/modlist.py validate`: PASS (2026-12-14).
- `:common:test` (JUnit): PASS 255/255 (2026-12-14).
- `:neoforge:runGameTestServer`: PASS 301/301 (2026-12-14).
- GitHub Actions CI: running.

## How to run
```bash
python3 tools/data/items310.py .
./gradlew build --no-daemon
./gradlew :neoforge:runGameTestServer --no-daemon
```
