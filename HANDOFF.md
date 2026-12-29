# Handoff: second content pass (`guilds/content-pass-two`)

Evan asked on Dec 28 2026 for the content review and its fixes to be done again from scratch, to compare with pull request
#295 (`guilds/content-review-fixes`, open). This branch starts from main and has nothing from that one. Evan said yes to the
pull request on Dec 28 2026. **Merging waits for his yes**, and only one of the two can go in as it is.

## Done here
- Three new kinds of quest scene: `rescue`, `hold` and `horde` (`QuestScenes`).
- Twelve province stories (`quests/land_*.json`) and a rival who comes back six times (`side_rival.json`).
- Thirteen new quest givers with skins of their own, at landmarks of the story that had nobody to talk to. Several take or
  hand in the story quests that happen there.
- The late story arcs: "defeat any monster" and "land spells" steps became fights with people of the story. The Black Dragon
  is a boss with a look of its own, twice.
- Side arcs, job board (now up to rating 560), dailies, weeklies, requests and world events use the pack's own foes, and
  every request has a fight.
- `/discoveries` (`Discoveries`): the first visit to a landmark, town or province pays, and so do 5, 12, 24, 36 and all.
- Chests in ruins and dungeons hold something from their province.
- Lost Magic is as rare as before. Its hunts count the pack's own creatures, and the four tomes ask for different ones.
- Repeatable work far below a mage pays less Jewel (`QuestRating.payShare`).
- Power balance: the PvP dials were tuned at six level and prestige steps together, and `monster_dials` is new. Numbers in
  `docs/magic/balance/second-content-pass.md`.

## To know
- After the update staff run `/fc quest setup` once, so the new people appear.
- `ContentBench` takes the pictures (`FC_BENCH_CONTENT=1`, the job `content-pictures` in `ci.yml` on this branch).
- Maven hosts can't be reached from the cloud sandboxes: the build and all tests run in CI.

## Next
- Evan compares the two pull requests and merges one.
