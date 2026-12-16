# Tartaros: build plan (draft)

An extra dimension for the FairyCraft server, built to match Phase 5 steps 5.4 and 5.6 ([phase-5-plan.md](../magic/phase-5-plan.md)). The research and design are in the deck *Tartaros* (shared separately).

**Server rules for every step:**
- It is a server dimension: party-sized instances or shared floors work for many players at once.
- Staff control it with commands.
- Saves keep working.
- The tick and frame budgets hold.
- Bosses and NPCs have descriptive titles (never character names), move names are canon, and all art is original.

## Canon it follows
- Tartaros is the demon guild of the Books of Zeref, based in Cube, a floating cube-shaped fortress.
- Etherious use Curses, which draw on emotion rather than magic.
- Face is a Magic Pulse Bomb.
- The Nine Demon Gates, and Mard Geer the Underworld King, with his curses Alegria (Cube becomes Plutogrim) and Memento Mori.
- Barrier Particles sicken mages; Laxus inhaled a cloud to save a town.

## Steps

| Step | What | Status |
|---|---|---|
| T1.1 The underworld | Dimension `arcaneguilds:tartaros`: a dark sky and an abyss with Cube floating in it. Entry and exit, staff open/close/send. | **done (local)**: `/tartaros` enter, leave, send, open, close, rebuild. Mage level 40+ or staff. Combat is real; falling into the void drags you back to the ledge for 3 hearts (never lethal). The Cube's shell, toothed gate and Gate Hall are placed from `tools/art/tartaros/make_tartaros.py` (previews in `img/`). |
| T1.2 Cube | **done (local), layout version 2.** The Cube rebuilt at 57 blocks a side (105k blocks): ribbed and rune-carved outer walls with red window slits, horned corners and edge spikes, chains hanging into the void, a jagged rock root with stalactites, a deep toothed gate with guardian statues, a pylon bridge. A spiral stair tower on the east face links five floors and the roof: the Gate Hall (colonnades, cells, the great seal, the sigil wall), the Rebirth Hall (pods round a great tank, creeping sculk), the Nine Gates (nine themed sealed chambers: bomb, storm, wing, soul, arms, frost, thorn, plague and the keystone), the Shade's Room (library, laboratory, hanging orrery), Throne of the Book (columned nave, throne, the great open book), and the Crown (roof arena ringed by living walls). Players get a title for each floor they reach. Still to come: party instancing so several groups can run it at once. |
| T1.3 Barrier Particle clouds | **done (local).** Eleven clouds drift slowly over floors 2 to 5 and the roof (none in the Gate Hall, so arriving is safe). The spots come from `make_tartaros.py`, which picks open air on each floor. Inside a cloud a mage loses about 5% of full Ethernano a second and is poisoned (vanilla poison never kills). Any Dragon Slayer can crouch in a cloud for 3 seconds to breathe it in: the cloud is gone for 5 minutes for everyone, and the slayer loses all Ethernano and is sick (Poison II, Nausea, Weakness, Slowness) but gains 400 XP. A Poison Dragon Slayer shrugs off the sickness. Staff: `/tartaros clouds` (list) and `/tartaros clouds restore`. Server-side particles, only for clouds with a player within 40 blocks; cleared clouds are held in memory and return on restart. | done (local) |
| T1.4 Gate bosses | **done (local).** Five Etherious keep the first five of the Nine Gates and rise on their chamber's dais when someone walks in: the **Bomb Demon**, **Storm Demon**, **Winged Demon**, **Soul-Eater** and **Many-Armed Demon**. With all five seals, the **Underworld King** waits on the Crown. Titles only, never names. **Curses:** every attack is marked on the floor in the demon's colour first (0.9 to 1.6 s, red in the last half second), then lands on whoever is still inside: circles on players, rings round the demon (stand close, or far), lines, and sectors of the arena (always including yours). Each takes a share of the target's own maximum health (18 to 30%), goes through shields and magic guards, and can't be clashed: only dodged. Each demon has three Curses (the King four); below half health it is enraged (shorter warnings and pauses). The Bomb Demon walks you down, the Winged Demon dives where it marked, the Soul-Eater heals from what it drains, the Soul-Eater and Many-Armed Demon hold their dais. **Devil Slayers deal +25%.** Health grows by half for each extra player in the arena. **Rewards:** everyone in the arena (or who hit it, within 48 blocks) gets the keeper's seal and 2,500 XP the first time, 500 after; the King 8,000, then 1,500, and a server-wide message. A beaten keeper returns after 5 minutes; an empty arena resets after 20 s. **Explosions never break the Cube's blocks.** Commands: `/tartaros seals [player]`; staff `/tartaros boss <1-6>`, `boss <n> curse <1-4>`, `boss reset`, `boss clear <player>`. Shots: `img/gate_bosses.png`, `img/ingame-boss-*.png`. *(Numbers are Claude's.)* | done (local) |
| T1.5 Curse paths | Step 5.6 (magic side): Thorn, Bomb, Enhancement, Calamity, Absorption, blade curse; Curse Power bar. Macro is excluded. | magic side |
| T1.6 Finale | Plutogrim: Alegria traps players in the walls; Memento Mori is a telegraphed dodge check; the Spirit King's pact frees trapped players. | |
| T1.7 Face alarm (proposal) | A server event: Face pillars with a countdown; failing switches magic off for a few minutes while curses still work. Needs Evan's yes. | proposal |
| T1.8 Cube runs (party instancing) | **done (local).** Several parties can climb at once. Besides the shared Cube (`/tartaros enter`), Tartaros holds **8 private copies** of the Cube, 1,024 blocks apart along x. `/tartaros run` claims a free copy: the leader goes in at once, and up to 5 players within 8 blocks get a clickable **[Join the run]** invitation (good for 60 s); `/tartaros run invite <player>` asks someone else. `/tartaros run join <leader>` accepts; `/tartaros run join` takes a member back in (after dying, say). Each copy has its **own gate bosses, cooldowns and Barrier clouds**, and the floor titles and the void's rescue work in every copy. A run ends when none of its party has been inside for **30 s**: anyone left goes home and the copy's demons and clouds reset for the next party. Seals are per player, so they count whichever copy they were won in. **Server cost:** a copy is placed the first time it is claimed (about 0.8 s on the test machine, so a short stall); staff can place all eight at a quiet moment with `/tartaros runs prepare`. Runs aren't saved: after a restart a copy is free once nobody is in it. Staff: `/tartaros runs`, `/tartaros run end <n>`. Shot: `img/ingame-run-copy.png`. *(Numbers are Claude's.)* | done (local) |

## Open questions
- Its own dimension (planned here) or Cube above the Overworld?
- Seilah as a boss without Macro, or not at all?
- Starting moves for each curse.
- How far to use the E.N.D. reveal.
