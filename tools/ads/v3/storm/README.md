# The Storm Eater

A story ad in two versions: without narration (Brad and Evan read the script over it) and with a new voice.

| File | What it does |
| --- | --- |
| `film14.py`, `cave.py`, `crag.py` | Build the sets and write the film scripts for every take |
| `cuts14.py` | The edit. `py cuts14.py` writes the quiet version, `py cuts14.py voice` the narrated one |
| `s14-*.txt` | The two edits as exported. In the narrated one, shot `b3` was moved by hand to 0.45 s so its bolt isn't on screen for a single frame |
| `storm_script.py` | Writes the script to read, with times taken from the quiet version |
| `say5.py` | Makes up a voice from a description (Qwen3-TTS voice design, runs offline) |
| `say6.py` | Carries on from a sample made by `say5.py`. Use this for long texts: `say5.py` drifts to another voice |
| `like.py` | Measures how close a reading is to the sample (under 0.4 is close, over 0.7 is another voice) |
| `join6.py`, `speak5.py` | Join the best takes, then cut them into lines with every word timed |
| `pv.sh`, `contact.sh`, `mids.py` | Preview sheets |

Videos, clips, voices and models stay on Brad's D drive and are never committed.
