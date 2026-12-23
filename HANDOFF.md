# Handoff: Training Grounds (the tutorial's stops)

- **Goal:** Evan, Dec 23 2026: a training area at spawn where new players walk from lesson to lesson with the Guild Trainer. Then: the world must read as one mainland laid out like the show, with landmarks reached on foot, not islands. It must add to the hub map, never change what is there.
- **Done:** landmark `training_grounds` (`tools/art/quest_world/sites_training.py`), `/warp training`, `quest/TrainingGrounds.java` (stops, arrow, greeting), copies of quest people (`guild_trainer#2`), docs, guidebook, `TrainingGroundsTests`. Reshaped from an island to a green rise, moved to just outside the West Gate (-320, -95), its landing facing south to a road along z -27.
- **Next:** the mainland itself is built on `claude/project-thread-3poxgj` (quest world). Agree with it on who builds the road from the West Gate (x -235, z -27) to x -320, fit the edge to its ground (top block y 63), walk it on a copy of v15, take new pictures, then ask Evan or Brad for the merge. Delete this file in the last commit before that.
- **Tests:** quick build and the training GameTests after each change; the full set before asking for the merge.
