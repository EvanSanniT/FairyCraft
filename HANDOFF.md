# HANDOFF: magic categories cleanup (Evan, 2026-12-08)

- **Branch:** `magic/step-1.6-school-categories`, from `main` after 0.8.3 (778d8f1).
- **Last agent:** Claude (Opus 5.5), 2026-12-08 ~06:00 UTC.

## What Evan asked
- No repeated kinds of magic inside a category. Dark Écriture, Solid Script and Heavenly Body move to a new **Misc** category.
- Dynamic Ice-Make becomes plain **Ice-Make**, and the old Ice-Make school goes away. Its moves join Ice-Make's move pool. One of the two ready-to-use moves must be **Ice-Make: Shield**.

## Done
- `School.Path.MISC` / `SchoolDef.Path.MISC` (JSON `"path": "misc"`). The Ledger shows a fourth "Misc" tab (tab width = width / number of paths). Misc has no item/form rule in `KitRules` (all three are item-free).
- Ice-Make keeps id `arcaneguilds:ice_make` so saves keep working. Starters: slot 1 Ice-Make: Eagle, slot 2 Ice-Make: Shield. Character "Gray Fullbuster & Lyon Vastia" (Claude's choice, since the kit mixes both). `DYNAMIC_ICE_MAKE` is removed from `School`. `School.find("arcaneguilds:dynamic_ice_make")` returns `ICE_MAKE`, so old Dynamic players load as Ice-Make.
- New optional school JSON field `pool_moves` (`SchoolDef.poolMoves`). Ice-Make's pool holds Ice-Make: Lance and Ice-Make: Snow Dragon. Pool moves keep their `Move` enum code, JSON and visuals, but are never castable or shown until phase 2 adds learning. `KitRules` checks that pool moves exist, belong to the school and aren't starters.
- Tests: KitRulesTest checks the pool (2), the Misc count (3) and that dynamic is gone. MagicPersistenceTest: 19 schools, 38 starters, 40 moves, the dynamic alias. StarterBalanceSheetTest: 19 schools. GameTests: removed `ice_make_lance` and `iceMakeSnowDragon` (those moves can't be cast now; bring them back with phase 2 learning). `iceMakeEagle` now uses `School.ICE_MAKE`.
- README table updated.

## Not changed (fine to leave)
- `SchoolFx.DYNAMIC_ICE_MAKE` palette and `tools/art` circle stay; Eagle and Snow Dragon now take Ice-Make's palette through `MagicFx` (default ICE_MAKE).
- Docs (plan, vfx-specs, style guide) still describe `dynamic_ice_make` as its own school.

## Next
1. CI green on this branch, then report to Evan. Merge to `main` / release only with his yes.
2. Later: update the plan's roster table and the style guide row for the merge.
