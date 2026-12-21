# HANDOFF: Phase 4 Part 5, combat feel

- **Branch:** `magic/p4-combat-feel` (PR 182, base main). PRs 177, 179 and 180 are merged into main, and main is merged in here. This file replaces main's Part 6 HANDOFF, which Claude tracks in project memory.
- **Last agent:** Claude, Dec 21 ~21:30 UTC. Claude finished Part 5 (Evan wants a release after Parts 5 and 6). Remove this file before merging.
- **Prompt:** `gemini-magic-overhaul.md`, section "Part 5 prompt: Combat feel".

## What already existed before Part 5 (checked in code, don't rebuild)
- **Hit flash, hit pause, camera shake, ground ring, debris and marks:** `client/ImpactFx.hit(...)`.
- **Damage numbers with an on/off toggle:** `CastFx.damageNumber`, `/fc damagenumbers on|off` in `MagicFx`.
- **Chain counter by the HUD:** `SpellHud` reads `chain_count` from `ChainTracker`.

## Done on this branch (Claude)
1. **Cast input buffer:** in `Casting.input`, a slot cast pressed within `INPUT_BUFFER_TICKS` (4) of its cooldown or the shared cast gap ending is remembered. `fireBuffered` casts it the moment it's ready. If the key was already let go, a charge cast is released at once. `Casting.clear` drops it.
2. **Hit pause scales with the hit:** 1 tick (under 8 damage), 2 ticks (8 to 13) or 3 ticks (14 and up). The VFX spec caps it at 3.
3. **Test:** `CombatFeelTests.castPressedJustBeforeReadyStillGoesOff` checks that a press 3 ticks early fires and a press 12 ticks early doesn't.
4. **Item 4, mob reactions by weight (`MobWeight`, called from `Casting.resolveHit` after a hit lands, never on players):** small mobs (under 0.8 wide and 1.2 tall) get an extra push of 0.35 and a lift of 0.15. Heavy mobs (the bosses tag, or 100+ real max health) keep only 25% of the push. Spells with listed damage 14 or more give non-heavy mobs a 0.4 s stagger (Slowness III). Vanilla `hurt` already plays the flinch. Test: `mobsReactByWeight`.
5. **Item 3, stronger third hit:** the chain-complete banner now carries the move and target spot, and the caster's client plays a heavy impact there (`ClientPayloads`, `ImpactFx.hit(..., heavy, 24)`): big ring, debris, 3-tick pause, shake, heavy hit sound.

6. **Item 5, quest foe AI (`quest/QuestFoeAi`, tracked from `Quests.spawnFoe`, ticked in `Quests.tick`):** quest foes side-step when their mage starts a cast wind-up (one roll per wind-up, 30%, bosses 50%), ranged foes back off from a mage closer than 4 blocks, and mini-bosses and bosses do a special every 10 s: 1 s wind-up on the body (stops, faces you, sparks gather, growl, rises), then a slam that hits and throws back players within 4 blocks. No warning circles, no terrain change. Tests: `questBossSlamHasATellThenHits`, `questFoeSideStepsMovesItSideways`.
7. **Item 1, hit sounds:** checked. Spell and spirit hits both go through `Casting.hitRaw` -> `hitFx` -> `ImpactFx.hit`, which plays `SoundStacks` HIT/HEAVY. Burn and poison DoT ticks are vanilla fire/effect damage with the vanilla hurt sound.

## Left (Part 7 / Part 10)
- **Item 6:** all 1,799 move JSONs have `windup_ticks` > 0. Checking each preset's `Pose` in bench shots folds into the Part 7 looks waves.
- **Bench:** FCIMG close-ups of the hit flash, damage numbers, chain counter and mob stagger (Part 10 polish).
- Quest foes raised before a server restart don't get the new AI until they are raised again (same as boss fx).

## Rules
No warning circles. Don't touch Slayer move data or `SlayerShapes`/`slayers_p6.py` (Claude, Part 6). Magic never changes terrain. Mixins use the full method descriptor, never `*`.
