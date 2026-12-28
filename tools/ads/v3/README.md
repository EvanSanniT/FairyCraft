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
