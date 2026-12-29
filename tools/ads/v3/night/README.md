# Empty Seats and the overnight batch (Dec 28)

Brad approved "The Storm Eater", then "Empty Seats", then asked for 12 to 15 more stories of 25 to 40 seconds without approving each script.

1. `scripts.py`: the 14 stories. `|` ends a scene, a blank line ends a paragraph.
2. `film15.py` (Empty Seats) and `night.py` (`n01` to `n14`) write the film scripts that `AdFilm` plays. New AdFilm commands: `folk`, `mood`,
   `npc` (a tagged mob shows a spell), `unison`, `travel`, `carry`, `double` (the Edolas counterpart), `demon` (a keeper of the Dark Cube).
3. `sayall.py` reads all stories in one go, `pick.py` picks the best takes, tightens pauses and times every word.
4. `edits.py` holds the edits, `cutsn.py` turns them into a voice version and one without, `render.sh` renders and checks.
5. `notes.py` and `readme_script.py` make the script to read; `deliver.py` puts everything in `D:/FairyCraft/ad-videos/<title>`.
