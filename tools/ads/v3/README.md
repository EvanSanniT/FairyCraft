# Third version of the ads

Brad found the second version's narration flat, its picture poor and its stories weak. This is the new recipe, one story so far.

- `speak3.py <story>`: the narrator. Kokoro voice `am_fenrir` at pace 1.2, then `Hype` lifts the melody and the words marked `*like this*`.
- `Cut3 <story> <out.mp4>`, or `<out.png> 1.5,3` for stills: one-word captions in time with the voice, panels, boss bar, hearts,
  stopwatch, glow, sound effects, music that ducks under the voice. The story format is explained at the top of the file.
- `Flicker <video>`: lists every moment a part of the picture jumps in brightness and jumps straight back.
- `Hero`: paints our own fire mage's skin.
- `takes/*.py` write the film scripts. `film100c.py`, `film100d.py` and `film100e.py` replace the shots of the same name from the ones before. Don't use `shake` in a take: it blurs into double images, and `Cut3` adds its own.

Film on a copy of the hub where `/fc quest setup` has run, with the server's texture pack and BSL shaders, `flashes .22`,
`lord any <x y z>` as the boss with its scale raised to 3.1, and the camera on `me` at a small angle: wide angles lose the boss in a tall picture.
Scripts must be moved into `film/inbox` whole: one that is still being written is played as far as it got.

## Narrator, second try

Brad said the first narrator (`speak3.py`) didn't sound human. `speak4.py` reads several lines in one go, so the melody carries across sentences, and never bends the pitch afterwards (`Hype` is no longer used for the voice). `voice4/mix.py` blends the Kokoro voices, `voice4/Align.java` cuts a passage back into its lines and times the words. The spoken script is in `voice4/attempt-100n.txt`, the cut in `stories/attempt-100n.txt`. Three voices were sent to Brad to choose from: slot 1 (A), slot 4 (B), slot 5 (C).

Brad chose voice B (slot 4): `speak4.py attempt-100vb 4`, with the script of `voice4/attempt-100n.txt` copied to `voice4/attempt-100vb.txt`; cut in `stories/attempt-100vb.txt`.

## Wide, twelve stories

Brad asked for whole flowing sentences, the best picture possible, and videos made for desktop with the upright version cropped out. So:

- Film with `-PfilmWide`: 3840 x 2160, 120 pictures for every second of game time, the game at a quarter of its speed. Set `maxFps:60` in `run-film/options.txt`:
  faster drawing only takes the graphics card away from the encoder. `AdFilm` hands the pictures to ffmpeg over a local connection, because a pipe manages 9 a second at this size and 30 are needed.
  Keep other heavy work off the computer while filming, and refilm every take whose log line says more than a few pictures were dropped.
- Keep the hero and the boss in the middle third: that part is the upright video.
- `wide/texts.py`: what the narrator says (voice B, `speak4.py <story> 4`). `wide/lib.py`: places, bosses and camera moves. `wide/film12.py <script> <stories>`: the takes. `wide/cuts.py`: which take runs under which words.
- `Cut4` cuts them like `Cut3` did, in 4K, with the lettering inside the upright part. With a `.png` and a list of seconds it only draws stills.
- A giant's coat depends on the biome it spawns in, and the filming map has none of those biomes, so `lib.py` sets the coat it would have at home.
- `render.sh <names>` makes the 4K video, the upright one (`upright.sh`) and all checks; `redo.sh <time>` renders again what is older than that time, because a
  failed export leaves the old video in place; `deliver.sh <names>` copies them to Brad's folder. Always look at the last picture of each video.
- An export needs about 16 GB of memory. With little room on C, Windows can't enlarge its page file and the encoder stops with "out of memory".
- Keep the camera out of the way of bosses that charge: film those from the side (`at(f.spot(...))`), or it ends up inside them and flickers.
