# Advertisement videos

- `common/.../magic/client/AdFilm.java`: films scripted shots inside a dev client (`:neoforge:runFilmClient`). It does
  nothing unless the client is started with `-Dfairycraft.film=<folder>`.
- `takes/`: the filming scripts, in order. Drop them into `<folder>/inbox` and the client plays them.
- `speak.py`: makes the narrator's lines from the story files.
- `Cut.java` and `Music.java`: turn a story file, its clips and its narration into a finished 1080x1920 video with
  captions, boss bar, sound effects, music and end card.
- `Skin.java`: paints the hero's skin. It is an original mage, not a character from a series.
- `stories/`: the twelve stories. 01 to 06 are without shaders, 07 to 12 with shaders.

## How the filming stays smooth
- While a take is recorded the game runs at a quarter of its speed, so clips hold 240 pictures for every second of game
  time and slow motion has real pictures to show. Camera, sounds and shader time follow the game's speed.
- The picture is drawn at 2160x3840 and shrunk to 1080x1920 on the graphics card, which smooths the edges.
- Before each camera move the game freezes and the camera looks all round from the start, middle and end of its path
  until every chunk is loaded and drawn. The log says for each take how many pictures were held or dropped, and in how
  many the world was unfinished. Film a take again if any of these is not 0 (a hold of up to 4 cannot be seen).
- Don't cut videos while filming: they share the video encoder.

## Narrator
Kokoro v1.0, voice `af_heart`, run on the computer through sherpa-onnx. Both are under the Apache 2.0 licence. It is not
TikTok's own voice. Lines are the fourth field of a story line; run `speak.py` after changing one. It says so if a line
is too long for its place.

## Music
Generated from numbers, so nothing needs a licence. Each story names its theme as the last word of its `@` line:
training, mischief, chase, dragon, toybox, dungeon, piano, lullaby, blades, stars, frost or dawn. Loudness of voice, music
and game sounds is set by `VOICE`, `MUSIC` and `SFX` in `Cut.java`; music drops further while the narrator speaks.

## Cutting
To change a caption or the end card, edit the story file and cut it again from the repository folder:

```
javac -d build/ads/bin tools/ads/Cut.java tools/ads/Music.java
java -Dads.work=<folder> -Dads.ffmpeg=<ffmpeg.exe> -cp build/ads/bin Cut tools/ads/stories/01-too-weak.txt out.mp4
```

`<folder>` needs the clips in `film/clips`, the narration in `voices` and an empty `snd` folder. On Brad's computer it is
`D:/FairyCraft/workshop`. Videos, clips and narration are never committed.

Story lines are `clip start seconds speed effects mood | captions | extras | narration`. `/` splits a caption, `*word*`
makes it gold. Extras: `boss:Name:from:to` (percent), `stamp:TEXT`, `place:Small:Big`, `end:Line:BUTTON`.
