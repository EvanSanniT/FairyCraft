# HANDOFF: step 4.6, pool wave A (Claude), stacked on step 4.5

Branch `magic/step-4.6-pools-a`, made from `magic/step-4.5-pools` (f1f23fe, PR 155), with main merged in after PR 150 (ca9e27c). Codex is out of usage, so Claude builds wave A (Evan's card "Claude: 149, then pool wave A").

## Decided by Evan (Dec 19)
- 304 names approved (card, 23:28 UTC), canon first: `/mnt/project-files/magic/step-4.6/names-wave-a.md`. After approval Claude swapped 2 names that clashed with existing moves: Regulus Impact (Leo key) -> Celestial Guard, Trinity Sword -> Requip: Sword Storm (102 canon, 202 original).
- **Iced Shell** (Ice-Make): last rung, Prestige V. The caster dies and the target is sealed in ice; the fight counts as nobody's win.

## Done
- `tools/data/pools46.py` (run once from the repo root): 8 new moves per school, appended to `pool_moves`.
  - Each move copies a donor of the same kind (attack, area, bind, guard; picked from the name) and tier (Lost pool or regular pool), then takes its own school's element, seal, tint, `requires_item` or `form` (Animal Soul by animal).
  - Band-safe: a starter donor (guards only) gets its cooldown stretched by the starter/pool band ratio; the 1st-gen Dragon Slayer +10% is evened out the same way. Score = value / (cost x cooldown), so the copy lands where the donor sat in its band.
  - Looks are the donor's preset, tinted with the school colour (own looks = later polish, like the step 4.2 dual-mode spells).
- `PoolLadder`: `behavior.ladder_prestige` pins a move to a prestige rung (Iced Shell = 5); pinned moves take no counted rung and come last.
- `magic/IcedShell`: the hit is replaced by a seal (60 s: no AI, pinned, frosted, untouchable, can't deal damage, no break-free), then the target thaws at full health. The caster dies by the `arcaneguilds:iced_shell` damage type with no killer (kill credit cleared), so nobody gets a kill. Hooks: `Casting.resolveHit`, `breakFreePress`, `LostHooks` (hurt + server tick), and `land/Duels.callOff` (a duel ends as a draw, not a forfeit win; Brad's file, one small method).
- Tests: `Step46RulesTest` (ladder sizes, Iced Shell rung, scroll gate), `Step46Tests` GameTest (seal + caster death), pool counts updated in Step31/33/34/35/36 and `KitRulesTest`.

## Next
1. CI green, then a PR stacked on PR 155 (or on main once 155 merges).
2. Every move a "home" (plan 5b item 2) and Move Dex hints: later with 4.5's Spellbook/Dex.
3. Own looks per new move: polish pass (Gemini, after 4.1).

---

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
