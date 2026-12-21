# HANDOFF: Phase 4 Part 6, Slayer spells like the show (branch magic/p4-slayers)

Last agent: Claude, 2026-12-21. Plan: /mnt/project-files/magic/phase4-prompts/gemini-magic-overhaul.md, Part 6.

## Done
- `tools/data/slayers_p6.py`: Iron Fist moves (fire, lightning, white, Crimson Lotus, Breakdown, Ice Devil's Zeroth Destruction) are lunging punches (dash, 4.5 reach, knockback); Wing Attacks (fire, sky, twilight) are 150-degree sweeps (cone 75 half-angle, 8 deep); Brilliant Flame is a thrown fireball with a radius-5 blast; Crushing Fang is a wide claw swipe; Sword Horn launches. Hooked into `spell_audit_fixes.apply_spell_fix`, so generator reruns keep it and the band/reach refit runs (cost/cooldown change, damage kept).
- Own looks: `client/fx/SlayerShapes.java` (registered in FxPresets after the 4.17 looks; ids in KnownFxPresets). Lightning Flame Brilliant Flame keeps Evan's approved crackle look.
- Tests: `SlayerCanonTests` (punch lunges and hits, wing hits a foe 60 degrees to the side, Brilliant Flame blast hits a foe 3 blocks from impact). Step33 Iron Fist moved to the dash batch; Step312c carry test casts Roar (Iron Fist now moves you).
- Bench: `FC_BENCH_P6_SLAYERS=1` on this branch, CI step prints `p6-<move>` sheets.

## Next
- Review bench sheets; then the canon check of the other Slayer moves (Roars, Claws, Talons, Secret Arts) and own looks for the rest of the 386 Slayer moves.
