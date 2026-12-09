# HANDOFF: every defensive wall uses Ice-Make: Shield's size

**Goal (Evan, 2026-12-09):** "Iron walls should have the same size variations as ice make shield ... all defensive wall type spells." Every defensive wall or shield (Ice-Make: Shield, Iron Rock Wall, Solid Script: Guard, Dark Écriture: Reflection, X Formation) is a hold-to-widen cast: tap = 2 wide, hold 9 ticks = 3.2 wide, 2 tall, solid, 1.8 blocks ahead.

**Last agent:** Claude, 2026-12-09

**Done:**
- `IceGuard` is the single size source: `NARROW/WIDE/HEIGHT/REACH`, new `CHARGE_TICKS`, `halfWidth()`, `wide()`, and `aim(p, wide, grounded)` (grounded walls stand on the floor; held casts fall back to narrow when there is no room).
- `Casting.placeShieldWall/placeGroundWall` now share `placeWall` with the ice wall's geometry; `ROCK_REACH/ROCK_HALF_HEIGHT` alias the ice values; the rock_wall entity is 2 tall.
- Move JSON: the 4 walls are `charge` casts, windup 16, radius 1.6; `reach`/`half_height`/`charge_ticks` removed.
- Visuals: script guard 2 tall, Reflection pane 2 tall, X Formation spans the wall, tap/hold aim outlines for all walls; vfx-specs.md wall-size note.
- Tests: JUnit `WallSizesTest`; GameTests `wallSize1..5` (tap/hold span + column height); `raiseBarrier` releases any charge cast.

**In progress / Next:** first CI run failed to compile (double age passed to IceGuard.wide(long)); fixed by taking a double. Waiting on CI, then bench screenshots, then ask Evan to merge.

**Tests:** see the PR's CI.

**Decisions:** Iron Rock Wall and Solid Script: Guard stay grounded (rise from the floor) rather than floating; each move keeps its own life, hit count and reflection. Menu code untouched (another thread).

**How to run:** `./gradlew build` and `./gradlew :neoforge:runGameTestServer`.
