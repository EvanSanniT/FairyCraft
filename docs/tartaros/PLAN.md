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
| T1.4 Gate bosses (**next**) | Etherious bosses with descriptive titles: the Bomb Demon, the Storm Demon, the Winged Demon, the Soul-Eater, the Many-Armed Demon, the Underworld King. Curse attacks go through shields and can't be clashed, only dodged. Devil Slayers +25%. | needs magic side |
| T1.5 Curse paths | Step 5.6 (magic side): Thorn, Bomb, Enhancement, Calamity, Absorption, blade curse; Curse Power bar. Macro is excluded. | magic side |
| T1.6 Finale | Plutogrim: Alegria traps players in the walls; Memento Mori is a telegraphed dodge check; the Spirit King's pact frees trapped players. | |
| T1.7 Face alarm (proposal) | A server event: Face pillars with a countdown; failing switches magic off for a few minutes while curses still work. Needs Evan's yes. | proposal |

## Open questions
- Its own dimension (planned here) or Cube above the Overworld?
- Seilah as a boss without Macro, or not at all?
- Starting moves for each curse.
- How far to use the E.N.D. reveal.
