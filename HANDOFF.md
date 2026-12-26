# Handoff: fix the 0.9.7 bug hunt findings

- **Goal:** fix bugs 1 to 21 found by the 0.9.7 bug hunt, in order (Brad, Dec 26 2026). The live wiki stays as it is (Brad).
- **Last agent:** Claude, Dec 26 2026
- **Branch:** `server/fix-0.9.7-bug-hunt`, from `main` at `e8b18662`

## Done

1. `/edolas city build` searches the mainland (it measured the floating islands above it) and does so in the background.
2. `server/fetch-mods.ps1` downloads names with brackets. Run on Windows: all 15 mods came down, identical to the originals.
3. The auction house, bags and money are saved together when somebody leaves after a change.
4. No monster comes by itself at the Quest Village, the Training Grounds or a Sky Bank being built.
5. Items for a request wait until the owner is alive.
6. "The Challenge" waits for the Grand Magic Games story; "your foes are outside" is said once a minute at most.
7. `/guild claims map` shows all protected land, and says where free land starts.
8. Staff hand-outs don't claim Firsts.
- Also: level-up text, world event text, `/fc reward` checks, silent staff commands, founding places.

## Next

The hotbar text, sounds, remaining menu text, practice hint, subtitles and language file. Then tests, a game check and docs.

## Tests

Compiles. Unit tests, GameTests and the game: not run yet.
