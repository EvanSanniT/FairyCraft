# Handoff: advertisement videos (`server/ad-videos`)

Brad asked for these on Dec 28 2026: 12 short story videos for FairyCraft and the server, 6 without shaders and 6 with.
No pull request yet. **Merging waits for a yes.**

## Done
- `AdFilm`, a scripted camera and recorder inside a dev client, with two small client mixins and a `filmClient` run in
  `neoforge/build.gradle`. It does nothing unless `-Dfairycraft.film=<folder>` is set.
- `tools/ads`: the video editor, the music, the hero's skin and the twelve stories. See its README.
- All 12 videos are cut and checked (picture, captions, sound levels). They are on Brad's computer in `ad-videos/` in the
  main checkout, which git ignores. The clips are in `Videos/FairyCraft ad clips`.

## Not done
- The end cards say JOIN THE SERVER without an address, because none is written down in the repository.
- GameTests and JUnit were not run on this branch.
- Crates are not advertised: random prizes in an ad are Brad's decision.

## Good to know
- Story bosses such as the dragon, the Lullaby Demon and the Ice Demon are `story_beast`. `bosshp` and `bossai` in AdFilm
  don't reach them; use `/data merge entity` and `/kill` instead.
- The final blows are staged: the boss is felled by command as the spell lands.
- The hub map has a floating "BradFord" label on the avenue. It was removed only from the filming copy.
