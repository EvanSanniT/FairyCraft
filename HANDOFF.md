# Issue 27 · L5 poses, callouts, silhouette
Last agent: Claude, 2026-12-06. [Goal and gate](docs/magic/look-update.md#the-steps). Branch `magic/look-l5-poses`, stacked on L4 (`magic/look-l4-impact` @ 81e6fa5, PR #31) → L3 (#30) → L2 (#29) → L1 (#28). Nothing merged; merging needs Evan's yes.

**Gate** — A second player can tell which school and move is coming from your pose, seal and silhouette before it fires.

**Done (first checkpoint, not yet CI-verified)**
- `fx/Poses` (pure, tested): five cast poses (fist-on-palm, palm thrust, overhead raise, two-hand charge, sword slash), each a wind-up held through the tell and a release that snaps, holds 6 ticks and eases out over 5. Model arm angles blend in and out.
- `CastFx` (client): per-caster cast state from the fx messages; poses applied at the end of `HumanoidModel.setupAnim` through `CastPoseMixin` on Fabric and on NeoForge (new `arcaneguilds.neoforge.mixins.json`, declared in `neoforge.mods.toml`); left-handed casters mirror. Silhouette = two additive school-colour hulls around the caster that pulse during the tell and fade 4 ticks after release (hidden for your own first-person view). Callouts = the move's display name above other casters (24 blocks), ink-outlined in the school colour, popping in and fading over 30 ticks; your own goes to the action bar. `/fc callouts on|off`.
- Move → pose: Ice-Make Shield fist-on-palm; Water Slicer, Lightning Magic, Tornado Shot, Homing Shot palm thrust; Purple Rain, Iron Rock Spikes, Thunderbolt's Fate overhead; Storm Shred, Satan Soul, Soul Extinctor two-hand charge; Heaven's Wheel, Beast Arm sword slash.
- First person: your own tell shows a small seal spinning in front of your hand (`LedgerEffects.hands`).
- Out of Ethernano or still cooling down: server sends a `nomana` fx phase (at most twice a second per player; same payload, protocol 8); clients show the seal fizzle, grey smoke (new single-sprite tinted `FxParticles.Style`) and the dull fizzle sound.
- Hit pause also freezes poses (they run on the fx clock).
- Bench: `/fc vfx poses` spawns five client-only stand-in player models facing the camera, one per pose; captured beats = tell starting, tell held, release, release held, easing out. AutoBench job `poses`, camera `poses`; CI prints the sheets.
- JUnit: `PosesTest` (5). Local plain fx core: 39/39.

**In progress** — First CI run of this checkpoint.

**Next** — Fix CI if red, read the poses sheets, judge the gate, open the L5 PR (base `magic/look-l4-impact`). Then L6 hero slice (Ice-Make Shield, Purple Rain, Soul Extinctor) + two-slot HUD → Evan sign-off → 0.8.2 only with his yes.

**Tests** — 2026-12-06 local: plain fx core JUnit 39/39. Game-side code is only compiled on GitHub (sandbox cannot reach Maven).

**Answered by Evan (2026-12-06)** — Magic hits passive and neutral mobs (not NPCs, armor stands, own pets); walls are solid MeshFx shapes, not blocks. Both done on L4.

**Decisions** — The silhouette is our own additive aura, not vanilla's glowing outline: vanilla's outline shows through walls, which would give casters away in PvP, and needs two more mixins per loader. First-person arm poses are left out (vanilla re-poses the first-person arm itself and the hand hook can't move it cleanly); the first-person hand seal plus the action-bar callout cover your own view. Callouts use the move's canon display name.

**How to run** — Java 21. `./gradlew build`, `./gradlew :neoforge:runGameTestServer`, `./gradlew :fabric:runBenchClient` / `:neoforge:runBenchClient`, or in game `/fc vfx poses`, `/fc callouts off`.

---
Earlier steps: L4 PR #31 (gate run 47613895491), L3 PR #30 (47611357303), L2 PR #29 (47609406695).
