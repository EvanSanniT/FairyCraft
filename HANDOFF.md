# Phase 3 step 3.3 — Dragon Slayers wave 1

[Plan and acceptance](docs/magic/phase-3-plan.md#33-dragon-slayers-wave-1-fire-iron-sky-lightning) · [R1 move list](docs/magic/research/phase3-canon.md#r1-lost-magic-move-lists)

- **Last agent:** Claude, 2026-12-11 (after Codex). Claude merged main, fixed the Roar delay (Roars land at release unless a facing enemy player could answer within 16 blocks), and did the look pass Evan asked for: `Step33Shapes` (fire/iron/lightning Roars, element fists, Iron Club), presets `dragon_fist` + `iron_dragon_club`. Next: check bench close shots of the Roars, fists and club; remove this file before merge (Evan said yes to merge once green).
- **Done:** Branched from `main` at `e6e35bf` and read the plan, R1, and visual guidance. Initial scope checkpoint 4d58a4f. Fire’s four moves, Roar struggle, original cone and per-move tests landed in 9166bc1. Added Iron’s four moves, original Scales aura, 25% damage reduction and GameTests in 4acf4e0. Sky’s four moves, spell healing, ally buffs, cure routing and tests landed in 0698857. Added Lightning’s four moves, overhead hitscan, stun, armor-piercing contact and GameTests in 6682fd9. Adjusted the in-world fixtures and let Raging Bolt use the available overhead space (03b3181). Preserved spell-kill credit for armored contact and made Roar cleanup safe on death (8243aca). This checkpoint gives combat targets enough HP to survive FairyCraft’s 10× monster multiplier, so Fire Iron Fist’s burn can be checked on a living target.
- **In progress:** Verify all authored powers and the full CI suite.
- **Next:** Check the [branch CI](https://github.com/EvanSanniT/FairyCraft/actions/workflows/ci.yml?query=branch%3Amagic%2Fstep-3.3-dragon-slayers-1) and review the Roar and Iron Scales images in both client artifacts. Fetch/merge the latest main before opening the draft PR, assign EvanSanniT, and include all sixteen power results.
- **Tests:** December 10, 2026. Full GitHub Gradle build and local Java 21 JUnit 218/218 passed. The [previous run](https://github.com/EvanSanniT/FairyCraft/actions/runs/48674232849) passed 189/190 NeoForge GameTests, with the lethal hit preventing Fire Iron Fist’s burn assertion. This checkpoint raises fixture HP and measures ignition at impact. Both client benches still need verification on this checkpoint.
- **Decisions:** Use the existing calibrated bands. Implement Troia, Vernier, and defensive scales through aura behavior. Use the existing struggle system for Roars. No existing spell data is in scope.

## Files and visual targets

Author four move files and enable each school's roster under `data/arcaneguilds/magic/`. Add translated move names, shared behavior and combat hooks, Roar and Scales presets, and wave-one rule and GameTests. Reuse existing poses, sounds, and other spell shapes. Fire, Iron and Lightning ship the Roar cone here. Sky's Roar is a later move in R1.

The visual spec calls for “two-tone cel shading, an ink outline and glow parts” and states “Heavy impacts add a hit pause, debris and a ground mark. Every cast plays a `CastPoses` pose.” Use a tight wind-up seal that opens into an outlined flaring cone with element tints and a short contact burst. For Iron Scales, adapt the Lizardman reference “scales ripple over the body” into an iron scale aura over the caster.

## Verification

`./gradlew build`, `./gradlew :common:test --tests '*Step30*' --tests '*Step33*'`, `./gradlew :neoforge:runGameTestServer`, and `./gradlew :fabric:runBenchClient :neoforge:runBenchClient`. CI workflow `.github/workflows/ci.yml` is authoritative. In game use `/fc balance report` and compare each new move to its inherited band.
