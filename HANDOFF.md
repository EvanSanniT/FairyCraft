# HANDOFF: Step 2.5, the player menu on K (ships in 0.8.11)

Status: **not started**. Spec by Claude, code by Gemini. Branched from the step 2.4 branch (PR 59, waiting on Evan's merge yes).
Once 2.4 is on main, merge main into this branch (no rebase; conflicts in files 2.4 already had resolve to this branch's side).
Read AGENTS.md first; push WIP checkpoints often. Scope: magic system only.

## Goal
After the first-join pick, K opens a tabbed player menu in the spirit of Dragon Block C (Evan, Dec 8). The magic is fixed after the pick,
so the Ledger's school page has no job left: `MagicChoiceScreen` stays only for the first pick (and practice preview before it).
Look: parchment and ink, our own art; mockups `docs/magic/media/concept/05_side_hud.png`, `06_character_menu.png` (Evan likes them).
Same readability rules as the Ledger fix: no drop shadow under dark ink, measure every string, readable at GUI scale 2-4.

## Tabs (each tab ships now; empty parts say "Coming in 2.x")
| Tab | Contents now | Filled later by |
| --- | --- | --- |
| Character | player model (current form shown), rank seal, prestige numeral, "Lv 63 · B", XP bar, the 7 stats with `Stats.describe` tooltips, the school `StatShapeWidget`, clashes won | +buttons at Prestige III (2.11) |
| Techniques | the school's moves as cards: the 2 starters in colour; pool moves as silhouettes "Coming in 2.7" | 2.6 loadout, 2.7 learning, 2.10 tiers |
| Forms | the school's forms: partial/attack forms usable now; full forms locked with "Prestige I" etc.; Ethernano drain per second | 2.11 |
| Arsenal | "Coming in 2.7" (Celestial keys, Requip armours in 2.8) | 2.7, 2.8 |
| Records | **personal bests** (Evan approved): biggest hit, longest clash struggle won (ticks), most clashes won in one minute, bosses defeated, highest level reached. A small gold flash + "New best: Biggest hit 168" callout when one is beaten (own screen). Saved in MagicData (schema 5 -> 6, migration test). | 2.12 combinations, 2.13 Unison Raids |

## HUD fixes (Evan approved, Dec 9 15:16 UTC)
1. **Readable stat labels:** in the side HUD stat grid, draw stat names in dark ink (or white on the dark box, whichever has contrast >= 4.5:1)
   with a small coloured dot per stat, instead of coloured text. Same in the Character tab.
2. **Move callouts dodge the HUD:** move-name callouts (LabelStack) must not overlap the measured side HUD box (seen in the 2.4 bench:
   "Ice-Make Shield" under the box). Shift them right/down out of the box rect; add a bench check that no callout rect intersects the box.

## Tasks
1. `menu/PlayerMenuScreen` + one class per tab, tab strip, K binding (K opens the pick screen only if no magic is chosen yet).
2. Sync packet for menu data (reuse the existing state tag where possible).
3. Server: refuse any school-bind intent after the pick (op-only `/fc magic set <player> <school>` for support, resets stats/level? **no**: keeps level, recomputes stats).
4. Records counters + new-best callout; HUD fixes 1 and 2.
5. Bench: each tab at 1280x720 and 1920x1080, GUI scale 2 and 4, both loaders; HUD with a callout on screen.

## Tests
JUnit: layout fit for every tab at GUI scales 1-4 (no string wider than its box), schema 5 -> 6 migration, personal-best update rules.
GameTests: bind intent after the pick is refused; biggest-hit record updates on a hit and fires the new-best flag once; `/fc magic set` works for ops only.

## Done when
CI green (build, gametest, bench both loaders), Claude reviews, Evan says merge. Don't bump mod_version.
