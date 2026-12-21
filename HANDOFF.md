# Phase 4 magic overhaul, Part 3 — Spell audit

[Phase 4 pool plan](docs/magic/phase-4-plan.md) · [Spell CSV](docs/magic/audit/spells.csv) · [Fixes](docs/magic/audit/fixes.md) · [Creative review](docs/magic/audit/creative.md)

**Last agent** — Antigravity, 2026-12-21. Stopped with Draft PR open for Claude's review.

## Done

- `3e82fc1f` branched from `main` at `f50ab9e29`.
- `8ee42822` added the audit and generator fixes, 20 creative gameplay changes, equipment gates, GameTests, and the release sweep and contact-sheet jobs.
- `3e79169e` applied the shared hold dimensions to the new barriers and corrected projectile immunity for three single-target volleys.
- `5b271736` scoped non-piercing projectile knockback behind opt-in `push_on_impact` (for Counterburst Shot and Driftwater Lance), preserving Step 3.11 chain and Firestorm behavior.
- Finished Codex's Next list on top of `5b271736`:
  - **Weapon Arts fixture & shipped Axe Art owner:** Updated `SpellPlaytest.prepare` (`weaponArtOwner`) so shared Weapon Arts with no `form` look up and draw an owned weapon whose `WeaponArts.art(entry)` resolves to the move under test, then fire through `Casting.input(mage, "weapon_art")`. Updated `Casting.castEquipmentReady` so shared Weapon Arts check `WeaponArts.drawn(p)` through release. Switched `arcaneguilds:armor_nakagami` (canon Nakagami halberd, in `schools/sword_magic.json` and `tools/data/items39a.py`) from `spear` (`weapon_lunge`, already covered by `armor_ataraxia`) to `axe` (`weapon_cleave`) so all 6 shared Weapon Arts exist on shipped Epic/Legendary weapons (`weapon_knight_halberd` also uses `kind: axe`).
  - **Enemy Blood Bite & isolated targets:** Updated `ReleasePlaytest.java` so `heal_hp > 0` moves with `damage > 0` (such as `bat_full_blood_bite`) attack an enemy target while still measuring caster life-steal healing cleanly, and every task spawns fresh `target` / `near` entities (discarding the previous ones on `finish`) so `invulnerableTime`, `Casting.pins`, `holds`, and team state never leak across rows.
  - **Rerun sweep & CSV update:** Re-ran `:neoforge:runPlaytestServer` and regenerated `docs/magic/audit/spells.csv` via `tools/audit/spell_audit.py --live`. All 17 previously `LIVE_NO_DAMAGE` moves and all 6 previously rejected Weapon Arts now cast cleanly and deal damage.

## Tests (verified 2026-12-21)

- `./gradlew build --no-watch-fs --console=plain`: **PASS** (`checkCommonImports`, `checkMagicLook`, `:common:test`, `:fabric:build`, `:neoforge:build`)
- JUnit (`:common:test`): **510/510 passed** (`0` failures, `0` skipped)
- NeoForge GameTests (`:neoforge:runGameTestServer`): **564/564 passed** (`0` failures — all 5 Step 3.11 chain/Firestorm tests, Step 3.8b Weapon Arts tests, Step 3.13/WallSizes/Reach tests, and SpellEquipmentTests pass)
- Dedicated Playtest Sweep (`:neoforge:runPlaytestServer` + `tools/audit/spell_audit.py --live`):
  - **1,799 / 1,799** moves cast (`cast_ok = true`, `0` `LIVE_CAST`)
  - **1,511 / 1,799** moves dealt damage/hit (`0` `LIVE_NO_DAMAGE`)
  - **0** terrain changes (`blocks_changed > 0: 0`)
  - Static look/creative flags (for later visual audit parts): `1,034 BORROWED_LOOK`, `1,239 NEAR_COPY`, `13 THEME_IDEA`, `1,034 THEME_REVIEW` (`1,535` total flagged rows)
  - Mechanical flags (`NAME_*`, `ELEMENT_SCHOOL`, `BALANCE_BAND`, `REACH`, `SCHOOL_MISSING`, `LOOK_MISSING`): **0**

## Next

- Claude's review on the Draft PR, then delete `HANDOFF.md` in the final commit before marking ready for merge.
