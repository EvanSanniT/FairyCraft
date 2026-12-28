# Film tool

Makes story videos for social media from the real game: a camera that follows a script, then a cutting script that adds captions, pop-ups, narration, music and sounds. Made for the "Dragon Slayer" video (Dec 28 2026).

The game part only exists when the game starts with `-Dfairycraft.film=<folder>` (the `filmClient` run in `neoforge/build.gradle`). Players never see it.

## Steps
1. Put a copy of the hub world (with `/fc quest setup` done) in `neoforge/run-film/saves/FioreHub`. The boss shots need a cleared, flat snow field at Hakobe: x -106..-70, z -828..-786, y 83..96. Only change a copy, never the live world.
2. `up.sh` starts the game. `run.sh <name> <seconds>` sends it a script on stdin and waits. Clips land in `neoforge/run-film/film/out`.
3. `shots/` holds one script per shot. Run them in order: a shot can use the place and boss of the shot before it. The commands are listed in `Film.java`.
4. `voice.py` makes the narration, `edit.py <clips> <out.mp4>` cuts the video, `audio.py` mixes the sound from the cue list that `edit.py` writes. `edit.py <clips> <out.jpg> 1.5,3,10` gives stills only.
5. For shaders, put Iris, Sodium and the shader pack in `run-film/mods` and `run-film/shaderpacks`. Shader packs are not ours: film with them, never commit them.

The scripts use fixed paths in `/tmp`; change those on another machine. Not in the repo: the voice model (Kokoro, Apache-2.0), the caption font (Nunito, OFL) and Minecraft's own font and heart pictures.
The server address on the end card is `IP` in `edit.py`.
