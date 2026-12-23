# Handoff: Training Grounds (the tutorial's stops)

- **Goal:** Evan, Dec 23 2026: a training area at spawn where new players walk from lesson to lesson with the Guild Trainer. Then: the world must read as one mainland laid out like the show, with landmarks reached on foot, not islands. It must add to the hub map, never change what is there.
- **Done:** landmark `training_grounds` (`tools/art/quest_world/sites_training.py`), `/warp training`, `quest/TrainingGrounds.java` (stops, arrow, greeting), copies of quest people (`guild_trainer#2`), docs, guidebook, `TrainingGroundsTests`. Reshaped from an island to a green rise, moved to just outside the West Gate (-320, -95), its landing facing south to a road along z -27.
The road from the West Gate to them is the landmark `west_road` (x -324..-236, z -36..-22, road itself z -31..-25), hub only; it has no quest spots.
- **Next:** the mainland is built on `claude/project-thread-3poxgj` (class `quest.Mainland`, top block y 63 round the grounds, carries the road on west from x -324). When it is pushed, merge it in, place everything and walk it on a copy of v15, take new pictures, then ask Evan or Brad for the merge. Delete this file in the last commit before that.
- **Tests:** quick build and the training GameTests after each change; the full set before asking for the merge.
