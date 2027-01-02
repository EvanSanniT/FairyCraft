# Real fights (Jan 2 2027)

Evan asked for videos that don't look made by AI. These film a real fight and then tell what happened, with the game's own numbers.

- `mage`, `lord`, `duel on`, `until` (see `Duel.java`): a real mage against the real lord of the wild. Keys and mouse are played by a program that reacts late, circles and misses. Every spell and hit goes to the game log.
- `mk.sh` tests a fight without filming it. `mkrec.sh` and `b1.in` film one (about 8 minutes without shaders, 20 to 30 with BSL).
- Save the log lines of a fight as `/tmp/<clip>.ev`; `cut.py` puts a sound on every spell and hit from it. The fight starts 2 seconds into the clip.
- `s1.txt` holds the narrator's lines, `lines.py` records them (several takes each, the liveliest wins), `story1.py` says what is on screen when, `cut.py story1.py out.mp4` makes the video.

Writing rules: short and uneven sentences, real numbers, a strange question first, losing is fine, no hype words, one or two jokes. TikTok asks for an AI label on an AI voice. Don't post the same video twice with different shaders.

Found while filming: a lord's health and damage come from the players near it, and damage to it hardly grows with level (level 5 needs about 85 s against a level 60 lord, level 100 prestige 5 about 42 s).
