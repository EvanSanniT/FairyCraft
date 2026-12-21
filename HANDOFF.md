# HANDOFF: Celestial spirit looks (magic/p4-spirit-looks)

**Goal:** make the Spirit World's residents look better in the anime style while staying original (AGENTS.md rule 6:
no character likenesses). Brad, Dec 21: first "make them look better, like the anime", then "make them just animals
and not so much human like", then "only edit the ones that appear in the celestial spirit world".

**Scope (current):** the 14 Spirit World hosts drawn by `HostFx` (roles 0-13 in `ZodiacHost`): the twelve Keepers of
the Zodiac Isles, the Head Gardener and the Banquet Steward. The 42 summoned spirits (`SpiritFx.draw`) keep their
existing looks; they are not part of the Spirit World.

**Base:** branched from `magic/p4-spirits-canon` (canon spirit AI, waiting for Evan's review), so the two do not conflict.

**Last agent:** Claude, 2026-12-21

## Done
- `SpiritFx.keeper(...)` draws each host as an animal with big glossy anime eyes lit in its colour (`beastHead`,
  `tail`): Ram = fluffy lamb, Bull = auburn bull with cowbell, Twins = gold and silver foxes circling, Crab = crab,
  Lion = maned lion, Maiden = white doe with flower crown, Scales = owl holding a balance, Scorpion = scorpion,
  Archer = saddled horse under a bow of light, Sea-Goat = goat with a fish tail, Water-Bearer = otter on a water
  column with an urn, Fishes = two koi, Gardener = hedgehog in a straw hat with a watering can, Steward = penguin
  with a collar and a tray of goblets.
- `HostFx` is now a thin wrapper: the animal, then the keeper's halo of twelve beads (above the animal's head) and
  the stars at its feet. The old robed-figure code is removed. Its `zodiac_host_*` materials are gone; the host
  cloth tiles (BROCADE, SILK, FLEECE, PORCELAIN) are still used by SpiritFx.
- Earlier commit (kept, still used by summoned spirits): `animeFace`, `hairStyle`, glossy creature `eyesAt`.

## In progress / next
- Wait for Brad's feedback on the 14 animals (screenshots in the report).
- Possible polish: a closer pass on each head, and the owl's wings.

## Tests
- Gradle build not run: this sandbox cannot reach the NeoForge/Fabric/Architectury Maven servers. Please build on
  CI or locally.
- Visual check: a headless harness compiles the real `SpiritFx` against stub `FxCanvas` and `Vec3`, captures the
  triangles and renders them in Chromium (three.js). It compiled cleanly with javac. It is not committed, and it
  draws the animal without HostFx's halo (HostFx needs Minecraft's `ZodiacHost` class).
