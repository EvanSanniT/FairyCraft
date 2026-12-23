# Handoff: Training Grounds (tutorial island)

- **Goal:** Evan, Dec 23 2026: a training area at spawn where new players walk from lesson to lesson with the Guild Trainer. It must add to the hub map, never change what is there.
- **Done:** landmark `training_grounds` (`tools/art/quest_world/sites_training.py`), `/warp training`, `quest/TrainingGrounds.java` (stops, arrow, greeting), copies of quest people (`guild_trainer#2`), docs, guidebook, `TrainingGroundsTests`.
- **Next:** full GameTests, pictures in the real hub world, draft PR, Evan's yes to merge.
- **Tests:** `./gradlew :common:test` passes. GameTests: see the PR.
