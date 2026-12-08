# HANDOFF: step 1.7, Phase 1 hardening

- **Plan:** [docs/magic/phase-2-plan.md](docs/magic/phase-2-plan.md) section 1.3 (on branch `claude/project-thread-hpnp8l`, PR #52).
- **Branch:** `magic/step-1.7-hardening`, based on `magic/step-1.6-school-categories` (0.8.4, PR #51, not merged yet). Rebase onto `main` once #51 merges.
- **Last agent:** Claude, 2026-12-08.
- **Goal:** one place for cast state, partial-only starter forms, first-person seals fully on screen, a GameTest and a bench screenshot for every starter move. Ships as 0.8.5 after Evan's or Brad's yes.

## Done
- Task 1: `Casting` per-player state moved into one `CasterState` per player (keyed by UUID) behind a small `Slot<V>` accessor, so call sites read like the old maps. Fixes a leak: `Guard` held its owner, so the old `WeakHashMap<ServerPlayer, Guard>` could never drop it. `Casting.clear` drops the whole state; `Casting.reset` on server stop; `Casting.idle(p)` for tests.

## In progress
- Waiting on CI for task 1 (local Gradle can't reach Maven from the cloud sandbox).

## Next
2. GameTests for every starter move not yet covered, plus "clear on death and dimension change leaves the caster idle".
3. Partial forms audit (Satan Soul, Beast Arm: Iron Bull, Beast Soul: Lizardman, Animal Soul: Cat/Penguin) + style guide section.
4. First-person seal anchor.
5. Bench scenes for the 1.4 schools and Misc.
6. `MageLevel` @Deprecated.

## Tests
- CI pending for the first checkpoint.

## Decisions and open questions
- `CasterState` is a nested class in `Casting` (the plan said a new file): the state records are private to `Casting`, so nesting keeps them private.
- Cast state is cleared on dimension change, as before 1.7 (forms do not survive a portal). The plan's "form survives dimension change" test is replaced by "dimension change clears cast state".

## How to run
- `./gradlew build`, `./gradlew :neoforge:runGameTestServer`, or read CI on this branch.
