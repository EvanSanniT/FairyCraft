# Handoff: advertisement videos (`server/ad-videos`)

Brad asked for these on Dec 28 2026: 12 short story videos for FairyCraft and the server, 6 without shaders and 6 with.
No pull request yet. **Merging waits for a yes.**

## Done
- `AdFilm`, a scripted camera and recorder inside a dev client, with two small client mixins and a `filmClient` run in
  `neoforge/build.gradle`. It does nothing unless `-Dfairycraft.film=<folder>` is set.
- `tools/ads`: the video editor, the music, the hero's skin and the twelve stories. See its README.
- Second version (Dec 28): Brad asked for a TikTok-style narrator, quieter music that fits each story, the highest quality,
  no lag and a fully loaded world. All takes were filmed again with true slow motion and double resolution, after every
  chunk was drawn; the narrator, twelve music themes and a better export were added. How it works is in the README.
- **Dec 29, 2026: Brad had every finished video, script to read, master copy and all raw footage deleted (Brad saved the ones they wanted on their phone). Kept on purpose: the camera setup, editing tools and voice program, for making more. Any video named below has to be filmed again to change it.**
- Everything lives on Brad's D drive, his default for anything we make: finished videos in `D:/FairyCraft/ad-videos`,
  clips and scripts in `D:/FairyCraft/workshop`, the narrator's voice in `D:/FairyCraft/voice`.

- Third version (Dec 28): Brad wants better narration, picture, bosses and stories, no flicker, one sample to approve first.
  The sample is "Attempt 100"; tools and how-to are in `tools/ads/v3`. AdFilm gained hand-played movement, shaders, the
  wild giants (`lord`), `hurt`, `slay`, `foecast` and `flashes`.
- Third version, all twelve stories (Dec 28): filmed in wide 4K with shaders, voice B, whole sentences. Each comes as a 4K desktop video and an upright
  crop for TikTok, in `D:/FairyCraft/ad-videos/version 3`. Checked for repeated pictures, flicker, loudness and black frames. The end card shows Brad's
  server address, `FairyCraft.apexmc.co` (`ADDRESS` in `Cut4`). Recipe and scripts: `tools/ads/v3/README.md`, `tools/ads/v3/wide`.

- The Storm Eater (Dec 28): Brad's approved recipe, two versions each (voice 1, and no voice with a script to read). See `tools/ads/v3/storm`.
- Empty Seats is finished (Dec 28). 14 overnight stories: finished Dec 29, both versions of each checked and saved. Next: Brad watches them and gives notes. Camera shake stays capped at a fifth in `night.py`; stronger shakes read as flicker. Narrated versions render with `pipeline.sh <story...>` (waits for the voice, `pick.py`, `cutsn.py`, render, checks). Use the editor build with the `lift` effect (`BIN=bin7`); n10 needs it. Look at flagged flicker moments with `flags.sh`, then `deliver.py <n01...>` saves a story and `overview.py` writes the overview page. The game client and the voice program can't run together (graphics card). Finished videos: `D:/FairyCraft/ad-videos`. Tools are in `tools/ads/v3/night`.
- Finished (Dec 29): five short videos (15 to 19 s) of two forms fighting, while the narrator says what there is to do. `night/forms.py` films them;
  scripts n15 to n19 in `night/scripts.py`. AdFilm has a second player for this: `rival`, `r <command>`, `rgo`, `rlie`, `flinch`, `stamina`, `spirits`. PvP needs `cmd zone pvp everywhere`.
  Their upright cut is drawn a second time with each shot slid sideways, so both fighters fit (`PAN` in `Cut4.java`, `upright.sh`, `night/up.sh` redoes only that).
- Render at most two videos at a time. With four, Windows ran out of network buffers and frames were repeated; `cut4.sh` now prints READ ERROR when that happens.

## Not done
- GameTests and JUnit were not run on this branch.
- Crates are not advertised: random prizes in an ad are Brad's decision.

## Good to know
- Story bosses such as the dragon, the Lullaby Demon and the Ice Demon are `story_beast`. `bosshp` and `bossai` in AdFilm
  don't reach them; use `/data merge entity` and `/kill` instead.
- The final blows are staged: the boss is felled by command as the spell lands.
- All 12 second-version videos were cut, checked (loudness, silence, black frames, zero repeated frames) and sent to Brad on
  Dec 28. Their end cards have no server address. The first version is in `D:/FairyCraft/first version videos`.
- Takes n33 and up in `tools/ads/takes` are retakes: they replace the shots of the same name filmed by n01 to n32.
- Finishing quests while filming can hatch a Mystery Egg, and the pet then sits in every shot: `cmd pet away`.
- Fixed on its own branch, `magic/fix-boss-titan-limbs`: a boss that casts a Titan fist or foot (the Frostspine Ape King) was drawn with a default
  player skin's sleeve and leg, because `OwnLimb.draw` falls back to `DefaultPlayerSkin` for casters that are not players.
- `exceed off` in a filming script sends a Dragon Slayer's companion away; it hovers in front of the hero otherwise.
- OneDrive turns files in `neoforge/build/resources` into placeholders, and the client then fails to start. Delete that folder.
- The hub map has a floating "BradFord" label on the avenue. It was removed only from the filming copy.
- Small teal flakes drift round the hero in some takes. Not the armour sparks or an effect; the source wasn't found.
