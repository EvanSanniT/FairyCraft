# Fifteen show items with effects

Last agent: Claude, 2026-12-24. Branch `claude/project-thread-mclobi`, from main e85e92ad. (Main's own HANDOFF.md is Codex's Fiore Living note: restore it before merge.)

- Goal: Evan asked for more items from the show with random, creative effects, such as the cloak Natsu comes back in at the end of part 1. Looks only: no stats, nothing breaks.
- Done: art and models (`tools/art/wardrobe/make_show_pieces.py`), list (`ShowPieces`), effects (`ShowPieceShapes`, `ShowPieceFx`), drawing on the body (`ShowPieceWorn`), a new Accessories wardrobe slot.
- Evan (Dec 24): these only come from keys to a cosmetic crate, so no quest gives them. The crate is not built; he said not to build it yet.
- Tests: `:common:test` passes (675), Fabric and NeoForge compile, every piece and trick was looked at in a real NeoForge client. GameTests and the Fabric client: left to CI.
- How to check: sneak twice quickly while wearing a piece for its trick. Pictures: `FC_BENCH_SHOW=1` with `:neoforge:runBenchClient`.
- In progress: PR review. Not tried by a person yet: the sneak-twice trigger, sounds and first person.
- Agreed with the "My Look" work on `claude/project-thread-3poxgj`: its Wardrobe, WardrobeTab and WardrobeWorn win on merge; re-add only the `ShowPieces` registry lines and the `ShowPieceWorn` and `undressed` hooks.
