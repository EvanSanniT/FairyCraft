# The Sky Bank

A bank on a floating island, reached with `/warp bank`. Jewel Economy runs the accounts: its tellers are villagers tagged `jewelbank`.

![The approach](img/bank-approach.jpg)

## Where it is

- **Fiore Hub v15 map:** already built over the sea east of the city, centre x 560, z -80, walkway at Y 220.
- **Any other world:** `/skybank build` (640 east and 640 north of world spawn), `/skybank build here`, or `/skybank build at <x> <y> <z>`. It takes a few seconds. Build it once: a second build moves the warp, wards and tellers to the new copy and leaves the old blocks behind.

## What is there

- **Island:** about 100 x 108 blocks, an underside of layered stone hanging about 54 blocks down, five islets (one with a pavilion and a rope bridge), an arrival plaza with a lodestone pad home, an avenue, gardens, fountains, a cherry orchard by a pool, and overlooks.
- **Bank:** podium and steps, six-column portico with "SKY BANK" in gold, a coffered hall with balconies and offices, a counter with five tellers, a copper dome with gold ribs and a beacon, and two clock towers.
- **Vault level:** two stairs down to corridors with red-glass "lasers", an antechamber, a round vault door, deposit-box walls, gold piles and a glass floor over a shaft through the island.

![The hall](img/bank-hall.jpg)
![The vault](img/bank-vault.jpg)

## Rules

- `/warp bank` from the Overworld, with the usual warm-up, combat check, wait and spam limit. `/spawn` works from the bank. Standing on the lodestone pad for 3 seconds sends a player home.
- Blocks can't be broken or placed except in creative, explosions don't touch it, and no monsters spawn there.
- A player who falls off is caught and brought back to the plaza.
- Without Jewel Economy the tellers say the bank is closed.

## Staff commands

`/skybank` (status), `build`, `build here`, `build at <x> <y> <z>`, `tellers` (re-place them), `tp`. Operator level 2.

## Making changes

`tools/art/bank/make_bank.py` writes the structure files and `data/arcaneguilds/bank/layout.json`; `tools/art/bank/preview.py` draws offline previews. Raise the layout `version` and running servers re-place the bank on the next start.
