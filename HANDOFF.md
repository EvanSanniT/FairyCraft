# HANDOFF: Phase 4 Part 6, Slayer spells like the show (branch magic/p4-slayers)

Last agent: Claude, 2026-12-21. Plan: /mnt/project-files/magic/phase4-prompts/gemini-magic-overhaul.md, Part 6.

## Done
- `tools/data/slayers_p6.py`: Iron Fist moves (fire, lightning, white, Crimson Lotus, Breakdown, Ice Devil's Zeroth Destruction) are lunging punches (dash, 4.5 reach, knockback); Wing Attacks (fire, sky, twilight) are 150-degree sweeps (cone 75 half-angle, 8 deep); Brilliant Flame is a thrown fireball with a radius-5 blast; Crushing Fang is a wide claw swipe; Sword Horn launches. Hooked into `spell_audit_fixes.apply_spell_fix`, so generator reruns keep it and the band/reach refit runs (cost/cooldown change, damage kept).
- Own looks: `client/fx/SlayerShapes.java` (registered in FxPresets after the 4.17 looks; ids in KnownFxPresets). Lightning Flame Brilliant Flame keeps Evan's approved crackle look.
- Tests: `SlayerCanonTests` (punch lunges and hits, wing hits a foe 60 degrees to the side, Brilliant Flame blast hits a foe 3 blocks from impact). Step33 Iron Fist moved to the dash batch; Step312c carry test casts Roar (Iron Fist now moves you).
- Bench: `FC_BENCH_P6_SLAYERS=1` on this branch, CI step prints `p6-<move>` sheets.

## Next
- Review bench sheets; then the canon check of the other Slayer moves (Roars, Claws, Talons, Secret Arts) and own looks for the rest of the 386 Slayer moves.

## Supplemental art handoff • Starlight, step 4.8b companion design

Last agent — Codex, 2026-12-21. Base ada4baa8. [Plan](docs/magic/codex-implementation-plan.md) · [Review kit](tools/art/starlight/README.md).
- Done — preserved the original 16 Lineup 1 models and added client-only sprite art, reference Java, offline preview and checks. This checkpoint is scoped to the kit. Claude's Slayer handoff above remains current.
- In progress — visual review only. No changes to CompanionFx, SpiritFx, releases, gameplay or saves.
- Next — review the preview. Before integration, adapt to the shared effects budget and verify state overlays and reduced motion.
- Tests — 2026-12-21, standalone Java 21 compilation, 16 model pose checks, 15,360 aura samples and preview script syntax passed. No repository build, JUnit, GameTests, Fabric or NeoForge client runs for this art-only change.
- Reproduce — see the kit README for the offline gallery and test steps.
