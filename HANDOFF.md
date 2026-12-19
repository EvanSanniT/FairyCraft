# HANDOFF: step 4.5, pool engine, Spell Scrolls, spell wheel, Spellbook (Claude)

Branch `magic/step-4.5-pools`, made from main 18fe2ba (after PR 152). Plan: `docs/magic/phase-4-plan.md`, section 5.

## Decided by Evan
- Dec 19: the spell wheel works **only at a Loadout Lacrima**, the same swap rule as today (`LoadoutRules.canSwap`). It's a faster picker, nothing more. Key: hold Z.
- Codex is out of usage, so Claude builds 4.5. Pool waves 4.6, 4.12 and 4.16 wait.

## Done
- `magic/PoolLadder`:
  - The ladder: after the 2 starters, D adds 1, C/B/A/S add 5 each, Prestige I-IV add 1 each, Prestige V adds 2.
  - It counts `pool_moves` in order and skips moves that Arsenal entries teach.
  - `tooEarly`, plus `learnableNow` for scroll rewards.
- `LoadoutRules.scrollProblem` is gated by the ladder.
- `magic/client/SpellWheelScreen`: hold Z (key `spell_wheel`) to open it, then point at a move and let go (or click). `LoadoutRules.place` puts the move in the picked slot, trading places with the slot it was in. It sends `loadout_set`, and the server still checks `canSwap`. Away from a Lacrima it only shows a message.
- JUnit: `PoolLadderTest` (ladder, scroll gate, wheel placement).

## Next
1. When PR 150 (quests) merges, merge main in. `Quests.scroll` ("pool") should then pick from `PoolLadder.learnableNow`.
2. Spell wheel: check it in the bench (a `wheel` job) and add it to the key list in the docs/guide.
3. Spellbook page in the K menu (Techniques tab): list every pool move with its rung (`PoolLadder.stepFor`), learned or locked, with a preview. The 3 presets already exist (`MagicData.Loadout.PRESETS`).
4. GameTests: a Rank D mage can't read a Rank C scroll, and a wheel swap is refused away from a Lacrima.
