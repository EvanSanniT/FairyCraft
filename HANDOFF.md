# HANDOFF: Celestial spirit looks (magic/p4-spirit-looks)

**Goal:** make all 42 Celestial spirits in `SpiritFx.java` look better and closer in spirit to the anime's Celestial
Spirits, while staying original (AGENTS.md rule 6: no character likenesses). Each spirit keeps its anime role and
personality but gets its own design. Asked for by Brad, Dec 21.

**Base:** branched from `magic/p4-spirits-canon` (canon spirit AI, waiting for Evan's review), so the two do not conflict.

**Last agent:** Claude, 2026-12-21

## Done
- Shared anime face (`animeFace`): skull and tapered chin, large eyes with ink lashes, iris in the key's colour, pupil,
  catch-lights, brows, mouth, blush; moods calm / smiling / fierce / shy. Every humanoid spirit gets it via `face()`.
- Creature eyes (`eyesAt`): glossy beads with a catch-light and the key's glow.
- Hair styles (`hairStyle`): BOB, LONG, PONY, SPIKY, MANE, BUNS, SWEPT, BRAID with fringe and side locks.

## In progress / next
- Per-spirit redesigns (anime role, original look), Zodiac first, then silver keys, then the constellation spirits.

## Tests
- Gradle build not run: this sandbox cannot reach the NeoForge/Fabric/Architectury Maven servers. Please build on
  CI or locally.
- Visual check: a headless harness compiles the real `SpiritFx` against stub `FxCanvas` and `Vec3`, captures the
  triangles and renders them in Chromium (three.js). It is not committed; screenshots are attached to the report.
