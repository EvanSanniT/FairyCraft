# HANDOFF — Step 2.1: Data-Driven Move Engine & Four Misc Magics

- **Plan reference:** `origin/claude/project-thread-hpnp8l:docs/magic/phase-2-plan.md` (§3 "Step 2.1: the move engine, then four Misc magics", Parts A, B, C) & `docs/magic/research/r1-misc-magics.md`
- **Branch:** `magic/step-2.1-move-engine` (branched from `main` @ `3477ace`)
- **Last agent:** Antigravity (`Gemini 4 Hydrogen (XHigh)`), 2026-12-08T14:22-06:00

## Done
- Branched `magic/step-2.1-move-engine` from `main` (`3477ace`, Step 2.0 merged via PR #54).
- Read full Step 2.1 spec (`phase-2-plan.md` lines 180–265), `r1-misc-magics.md`, and audited all `Move` / `School` / `Casting` / `LedgerEffects` / `KitCatalog` / `ModRegistry` usages.

## In progress
- Checkpoint 1: Schema extensions (`MoveDef`, `KitJson`, `KitRules`, `Elements`, `BehaviorDef`) + adding `behavior`, `fx.preset`/`fx.seal`, `element`, and `damage_type` across the 40 existing move JSONs.

## Next
1. **Part A — Schema & data-driven validation:**
   - Add `Elements.java` (`water > fire`, `fire > ice`, `ice > water`, `lightning > water`), `BehaviorDef`, `KnownBehaviors` & `KnownFxPresets` (pure common registries for `KitRules` + server/client safety).
   - Extend `MoveDef`, `KitJson`, and `KitRules` with `behavior`, expanded `fx` (`preset`, `seal`, `tint`, `ring_tint`, `rainbow`, `pose`), `element`, `damage_type`, `signature`, plus rule validation (unknown behavior/preset rejected cleanly; at most one `rainbow` move per school and only on signatures).
   - Update all 40 move JSONs in `common/src/main/resources/data/arcaneguilds/magic/moves/`.
2. **Part A — Server behavior registry (`magic/behavior/`):**
   - Implement `BehaviorRegistry` & reusable behaviors (`projectile`, `hitscan`, `strike`, `cone`, `lane`, `burst`, `delayed_burst`, `rain`, `wall`, `shield`, `aura`, `form`, `bind`, `dash`, `blink`, `summon`, `finisher`) with unit tests for behavior math & element advantage.
   - Port `Casting.java` family-by-family to `MoveDef` + `BehaviorRegistry`, verifying all existing NeoForge GameTests (`LedgerTests`, `BehaviourTests`, `ServerTests`) pass after each family.
3. **Part C — Four Combat Feel features (approved Dec 8):**
   - Element advantage (+50% clash damage when within 25% base damage; data table in `Elements.java`).
   - Head-on clash struggles (shots meeting within 30° of opposite open a 10-tick freeze + 3-tick hit pause + seal flare; caster recasts add damage; higher wins with diff).
   - Jump break-free from traps (`15` Ethernano, `2 s` cooldown, `breakfree` fx burst; mobs cannot break free; DoT holds stop).
   - Rainbow signature rule enforced in `KitRules` with JUnit tests.
4. **Part A — Client preset registry & `Move.java` removal:**
   - Extract FX preset registry + bundled/networked `KitCatalog` sync (`ModNetwork` / `ClientPayloads`) so `LedgerEffects`, `MagicFx`, `ImpactFx`, `CastFx`, `PlayerFormLayer`, `SoundStacks`, `SpellHud`, `MagicChoiceScreen`, `LookBench`, `AutoBench`, and `PracticeArena` read `KitCatalog` / `MoveDef` only.
   - Delete `common/src/main/java/com/arcaneguilds/magic/Move.java` and keep 0.8.x focus items (`ModRegistry.FOCI`) & saves intact.
5. **Part B — Four Misc Magics (`high_speed`, `teleport`, `titan`, `sensory_link`):**
   - Write VFX spec rows (`docs/magic/vfx-specs-phase-2.md`), 4 school JSONs, 8 move JSONs (Canon/approved names), `School` entries, SVG circles (`tools/art/circles/`), extended `seals.png` + Ledger strips (`textures/gui/`), `en_us.json`, sound stacks, FX presets, balance sheet + Practice Arena support, and GameTests for all 8 moves + Part C combat mechanics.
6. **Final verification:** `./gradlew clean build :neoforge:runGameTestServer --no-daemon` + GitHub Actions CI (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`).

## Tests
- Baseline on `main` (`3477ace`): `build` ✓, JUnit `92/92` ✓, NeoForge GameTests `103/103` ✓ (inherited from Step 2.0 PR #54 CI run `#48149458597`). Not yet modified on this branch.

## Decisions and open questions
- Keep `School` enum for built-in school metadata/save compatibility/config keys while decoupling it from `Move.java`; remove `Move.java` completely so moves live in `KitCatalog` JSONs + server behavior/client FX registries.
- Register known behavior IDs and known FX preset IDs in `common` without client imports so `KitRules` validates both on dedicated server and client reloads.
- Keep `quota_remaining <= 8%` stop-and-handoff guard active.

## How to run
```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :neoforge:runGameTestServer --no-daemon
```
