# Spells work like they look (Evan, 2026-12-07)

Goal: every move's gameplay matches its visuals (Evan: "ice make shield needs to act like a shield where you cant run through it ... thats for all spells"). Also, per Evan the same day: transformations burn Ethernano while held (like DBC forms burn Ki), and Heaven's Wheel blitzes further.
Branch `claude/project-thread-n0aals` from `main` @ 626db36 (0.8.2). Not a numbered plan step. Nothing merged; merging and releases need Evan's yes.

**Last agent:** Claude, 2026-12-07.

## Audit (visual vs. gameplay before this branch)

| Move | Visual | Gameplay before | Fix |
| --- | --- | --- | --- |
| Ice-Make: Shield | 3.2×2 (tap 2×2) ice pane 1.8 ahead | Only vanilla projectiles stopped; players, mobs and enemy spells went through; tridents ignored | Solid invisible `IceWallPart` columns (entities with boat-style collision, 0.5 wide, ≤0.45 apart) along the pane; enemy spell lanes stop at the wall and spend one of its 2 hits; tridents bounce off |
| Water Slicer | Blades travel the lane over 10 ticks | Whole lane hit instantly | Sweep: each foe is hit when the blade front reaches it |
| Storm Shred | Each crescent travels the lane over 10 ticks, ~0.45 half-width | Both pulses instant, 0.35 width | Two sweeps, width 0.45 |
| Purple Rain | 5 bolts arc and land at their lane's end after 9 ticks | Instant pierce along straight lanes; bolts drawn landing behind the foe | Each bolt lands on the first foe in its lane (or lane end); damage applied 8 ticks later as it lands |
| Thunderbolt's Fate | Bolt from the sky onto the lane's end | Hit everything along the lane from the caster, nothing at the strike point | Bolt lands on the first foe in the lane (width 1.1) or the lane end; hits all foes within 1.3 of the strike point |
| Soul Extinctor | Beam plus a 2.6-radius dome at its end | Beam only | Beam plus dome blast (2.6) at the end, each foe once |
| Iron Rock Spikes | Ring of spikes ~1 block out, ~1.5 high | Box ±1.25, 1.8 below the floor too | Box ±1.15, from 0.2 below to 1.6 above the floor |
| Heaven's Wheel | Swords fan down the lane | 3-block dash then a 2.2 slash | Evan: longer blitz. Dash up to 8 blocks (range 3 → 8); swords sweep the whole path in 4 ticks and cut every foe on it |
| Beast Arm: Iron Bull | Gauntlet stays on | One powered punch then form ends (or 6 s) | Every bare-handed punch powered (scaled by swing charge) while the form holds |
| Satan Soul / Iron Bull | Form | 7 s / 6 s timer | Evan chose: no timer, burn 4 Ethernano/s (`Casting.FORM_DRAIN`), no regen while held, drop at 0 or X (X now ends either form). Client keeps form tracks up to 24000 ticks |
| Lightning Magic, Tornado Shot, Homing Shot | | Already matched | Only: stop at enemy ice walls |

## Done
- Code: `Casting` (sweeps, landings, walls, blasts, form drain), `IceWallPart` (entity), `SpellGeometry` (pure math + `SpellGeometryTest`), `ModRegistry.ICE_WALL` (entity type, not saved), `NoopRenderer` registered in `ClientEvents`, `MagicData.drain`, `LedgerEffects` form clamp, school blurbs, README.
- GameTests: new `shieldStopsMobsAndPlayers`, `shieldColumnsGoWhenItEnds`, `shieldStopsEnemySpells`, `formsBurnEthernanoUntilEmpty`, `beastPunchesWhileFormHolds` (replaces `beastConsumesOnePunch`); `oneSoulExtinctor` allows for drain.

## Tests
- The cloud sandbox cannot reach the Maven repositories, so nothing was compiled locally. CI (`ci.yml`, workflow_dispatch on this branch) is the build of record; see the latest run.

## Next
1. Get CI green (build, JUnit, GameTests, bench).
2. Evan tries it in game: walk into the wall, shoot through it, Purple Rain / Fate / Soul Extinctor areas, the long blitz, a long Satan Soul.
3. Coordinate with step 1.2 (`magic/step-1.2-kit-rule`): it moves numbers into `data/arcaneguilds/magic/moves/*.json` and changes `m.range` to `m.range()`. When merging, set `heavens_wheel_blumenblatt.json` range to 8 and convert the field reads in the new Casting code.

## Open questions
- Should Satan Soul's wings let you glide (slow fall)? Phase 3 plans flight for Satan Soul: Halphas, so not done.
- Own spells pass through your own ice wall; enemies' (anyone else's) are blocked.

## How to run
`./gradlew build`, `./gradlew :neoforge:runGameTestServer`, `./gradlew :fabric:runClient` / `:neoforge:runClient`.
