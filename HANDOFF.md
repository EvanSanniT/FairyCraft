# HANDOFF: quest world (item 1 of Evan's Dec 22 list)

Goal: one staff command puts all the quest people and places that `/staff` lists as "Not placed yet" into the world.

- `tools/art/quest_world/make_sites.py` (kit.py, preview.py) builds 32 landmark sites to `data/arcaneguilds/quest_sites/*.nbt`
  and `quest_world/sites.json`. `--draw` also draws them to `build/quest-sites/`.
- Next: `quest_world/fiore_v15.json` (where each site and each existing-map person stands on Fiore Hub v15), the Java placer
  (`/fc quest setup`, undo), docs, tests, then a PR. Staff-menu button once PR 212 is merged.
- Delete this file before merge.
