# HANDOFF: step 1.7, Phase 1 hardening

- **Plan:** [docs/magic/phase-2-plan.md](docs/magic/phase-2-plan.md) section 1.3 (on branch `claude/project-thread-hpnp8l`, PR #52).
- **Branch:** `magic/step-1.7-hardening`, based on `main` (0.8.4 merged and released, 64e4d0c, merged in).
- **Last agent:** Claude, 2026-12-08.
- **Goal:** one place for cast state, partial-only starter forms, first-person seals fully on screen, a GameTest and a bench screenshot for every starter move. Ships as 0.8.5 after Evan's or Brad's yes.

## Done
- Task 1: `Casting` per-player state moved into one `CasterState` per player (keyed by UUID) behind a small `Slot<V>` accessor, so call sites read like the old maps. Fixes a leak: `Guard` held its owner, so the old `WeakHashMap<ServerPlayer, Guard>` could never drop it. `Casting.clear` drops the whole state; `Casting.reset` on server stop; `Casting.idle(p)` for tests. (6ec6ced)
- Task 2: every starter move already had a GameTest (Lance and Snow Dragon are pool moves since 1.6). Added `clearDropsEveryCast`.
- Task 3: forms audit. Evan's rule (2026-12-08 16:28 UTC): only a full transformation that stays up while you have Ethernano needs Prestige I; attack-only forms and partial forms are fine. Held starter forms (Iron Bull, Lizardman, Satan Soul) are all parts on the player, so no change. Penguin's suit is attack-only: a brief change to it was reverted. Style guide section 7a states the rule.
- Task 4: no code change. The first-person hand seal (`LedgerEffects.hands`) sits at view-space (0.26, -0.2, -0.62), about 67% across and 61% down at the 70 degree hand FOV, fully on screen. The cut-off seals in the L7 "moves-close" sheet come from the bench's close-up camera, where the caster stands at the frame edge, not from the player's view. Evan to eyeball in game.
- Task 5: no code change. `LookBench.catalog` walks `Move.values()`, so CI already screenshots every starter move, including the 1.4 schools.
- Task 6: `MageLevel` marked `@Deprecated`, pointing at step 2.2.

## In progress
- Waiting on CI for the last checkpoint.

## Next
- When CI is green: report to Evan; after his or Brad's yes, bump `mod_version` to 0.8.5, open the PR, release.

## Tests
- CI pending for the first checkpoint.

## Decisions and open questions
- `CasterState` is a nested class in `Casting` (the plan said a new file): the state records are private to `Casting`, so nesting keeps them private.
- Cast state is cleared on dimension change, as before 1.7 (forms do not survive a portal). The plan's "form survives dimension change" test is replaced by "dimension change clears cast state".

## How to run
- `./gradlew build`, `./gradlew :neoforge:runGameTestServer`, or read CI on this branch.
