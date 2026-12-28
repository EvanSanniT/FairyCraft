# Handoff: boss Titan limbs (`magic/fix-boss-titan-limbs`)

**Goal:** a foe that casts a Titan spell (the Ape King, brawler mages, any boss with the Mirror Magic twist) was drawn with a default player's sleeve or leg. It should use its own arm or leg.
**Last agent:** Claude, Dec 28 2026.

## Done
- `OwnLimb`: players are unchanged. Any other caster's own arm, leg or body is taken from its model, fitted to a mage's limb size and drawn in its own texture; its pose is put back after.
- `ConjureFx`: a foe without such a limb gets the stone fist that was already the stand-in.
- `StoryBeastRenderer.drawnBy`: the renderer that draws a story beast.

## Tests (Dec 28 2026)
- Both loaders build. GameTests: 889 of 889.
- Unit tests: two fail on Brad's Windows PC for reasons outside this change: `WikiTest` can't find `python`, `AutoBackupTest` may not make symbolic links.
- In game (NeoForge, Dec 28): filmed the Ape King casting Giant Clap. The arm is his own, grey with its dark bands. Fabric was built but not run. Brawler mages and Mirror Magic bosses use the same code and were not filmed.

## Next
- Evan's or Brad's yes for a pull request. Remove this file before the merge.
