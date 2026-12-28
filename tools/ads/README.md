# Advertisement videos

- `common/.../magic/client/AdFilm.java`: films scripted shots inside a dev client (`:neoforge:runFilmClient`). It does
  nothing unless the client is started with `-Dfairycraft.film=<folder>`.
- `Cut.java` and `Music.java`: turn a story file and the filmed clips into a finished 1080x1920 video with captions, boss
  bar, sound effects, music and end card. The music is generated, so nothing needs a licence.
- `Skin.java`: paints the hero's skin. It is an original mage, not a character from a series.
- `stories/`: the twelve stories. 01 to 06 are without shaders, 07 to 12 with shaders.

To change a caption or the end card, edit the story file and cut it again from the repository folder:

```
javac -d build/ads/bin tools/ads/Cut.java tools/ads/Music.java
java -Dads.work=<folder> -Dads.ffmpeg=<ffmpeg.exe> -cp build/ads/bin Cut tools/ads/stories/01-too-weak.txt out.mp4
```

`<folder>` needs the clips in `film/clips` and an empty `snd` folder. Each video takes about ten seconds.
Videos and clips are never committed.

Story lines are `clip start seconds speed effects mood | captions | extras`. `/` splits a caption, `*word*` makes it gold.
Extras: `boss:Name:from:to` (percent), `stamp:TEXT`, `place:Small:Big`, `end:Line:BUTTON`.
