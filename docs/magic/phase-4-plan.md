# Phase 4 plan: full spell pools, magic items, Second Origin, the world, then polish and 1.0 (draft)

Status: **draft, waiting for Evan's picks** (section 9). Written 2026-12-18 from Evan's notes (Dec 10 to Dec 15), the Dec 18 release playtest report, and Evan's three TikTok clips. Numbers marked *(Claude's numbers)* are starting points for playtests. Nothing here is built yet.

Plan page: https://claude.ai/artifact/2P9Xg6qPkwvpzY56R1T2Hd

Timing: Phase 4 starts **after the public release** of 0.9.x (Evan wants it out by Dec 20). It ends with a polish part that improves Phases 1 to 4, then **1.0**. Phase 5 (lore mechanics, Third Origin, endless levels; `phase-5-plan.md`) comes after 1.0 as 1.x updates.

Same rules as Phases 2 and 3: one step branch `magic/step-4.N-<topic>`, `HANDOFF.md`, pushed checkpoints, GameTests and `KitRules` green, canon names only (originals go to Evan in one batch per step), magic never changes terrain, nothing on `main` without a yes from Evan or Brad.

## 0. Where we start (main, 0.9.0, Dec 18 playtest)

- 38 schools: 23 regular (Caster, Holder, Take Over, Misc) and 15 Lost Magic. 819 spells, all cast by bots with 0 crashes and 0 blocks changed.
- Most schools have **6 spells** (2 starters, 2 pool, 2 movement). Only the item schools (Celestial, Requip, Guns, Cards, the three soul schools) have 47 to 131, because of their items.
- **156 magic items in 8 schools; 30 schools have none.** Items are only given by `/fc arsenal give`; nothing drops them yet.
- **All 15 Lost Magic schools have no movement form** (the report said 16; the 16th is Demon, whose V is the Satan Soul full form). Dragon Slayers get an Exceed at Prestige II instead (Evan, Dec 11).
- Spells read small from 8+ blocks: a quick circle and a thin trail, no clear hit flash or number.
- Self-centred bursts (radius 3 to 4.5) and 4-block Slayer punches feel weak next to 12-block Caster strikes.
- A Lv100 Prestige V mage does about 29x a spell's listed damage to mobs (10x monster bonus x Magic Power) and one-shots 300 HP mobs. Fine today, a problem once bosses ship.
- Locked for Phase 4 in code: Fire Dragon King Mode (`locked: phase4`), the `tartaros_reached` story flag, Celestial Star Dress at Prestige III, Legendary (L) pool moves, item drops.

## 1. Spell pools: every school to 30 moves (Evan, Dec 15)

- **Target:** 38 schools x 30 regular moves = **1,140** (Claude's reading: the 30 count starters and movement spells, not item, soul or form spells). With items, souls and forms that is **about 1,800 spells** at 1.0, up from 819.
- **Unlock ladder per school** *(Claude's numbers)*:

| Stage | New moves | Total |
|---|---|---|
| Rank D | 2 starters + rookie movement spell | 3 |
| Rank C | +5 | 8 |
| Rank B | +5 | 13 |
| Rank A | +5 | 18 |
| Rank S | +5 and the second movement spell | 24 |
| Prestige I to IV | +1 each | 28 |
| Prestige V | 2 Legendary | 30 |

- Each school's 30 keeps its role mix: about 10 single-target, 8 area, 6 defence or utility, 2 movement, 2 support or self-buff, 2 Legendary. Support schools (Arc of Time, Sky Dragon, Sky God) swap some damage for ally heals and buffs.
- **Built in three waves across all 38 schools** (breadth first, decision D1): wave A to 12, wave B to 20, wave C to 30. Every wave ships as a public patch, so players everywhere see new moves at once.
- **Names:** canon first from `research/fairy-tail-reference.md` and `phase3-canon.md`. A school without enough canon moves (most Lost Magic) gets original names, sent to Evan in one batch per wave.
- **From the TikToks** (Claude went by the playtest thread's read of the clips, not the video itself):
  - **Blink** becomes a Teleport (Mest) pool move: tap to set a mark, tap again to return to it. Cost grows with distance; cap 128 blocks, same dimension, and it can't be used within 5 s of taking a hit, so it isn't a PvP escape *(decision D5)*. Original name needed.
  - **Ground slam with a crater** becomes heavy slam finishers for Titan, Iron Dragon Slayer, Earth and Requip: a big crater decal, debris and shake, never real block changes.
  - **Healing palm** becomes an ally heal with a tether for the Support schools (God Slayer Heal style).

## 2. Spell wheel and spellbook (TikTok idea)

- With 30 moves you need a fast way to change the 4 slots. **Hold R** *(Claude's pick, rebindable)* to open a radial wheel of your learned moves; flick to a move and release to swap it into the active slot. A swap costs a 1 s slot cooldown *(decision D2)*, so the 4-slot fight stays but you can adapt mid-fight.
- The Ledger gets a **Spellbook page**: every move of your school by rank, locked moves greyed with their unlock, mastery stars, a short preview loop, and up to 3 saved loadouts.
- Mouse and trackpad both work (Evan plays on a Mac).

## 3. Second Origin at Prestige I (Evan, Dec 15)

As queued at the end of `phase-3-plan.md`:

- **Release:** reaching Prestige I releases the Second Origin: a 1.5 s eruption, a "Second Origin" title card and sound. Mages already at Prestige I+ get it on their next login.
- **Effect:** +25% max Mana and +25% Mana regen, permanent *(Claude's numbers)*.
- **Aura:** school colours, built on PrestigeMotes, grows with each prestige. Shown in combat and during the release; K menu toggle hides it. Small for regular schools, bigger for Lost Magic.
- **Body seal marks (TikTok idea):** school-coloured marks spread over the skin during the release and while any power-up is on (Dragon Force, Drives, Demonization). Built like the Devil Slayer marks.
- **Title cards (TikTok idea):** a full-screen title card when a player earns Second Origin, a Lost Magic, a Slayer generation, or a prestige.
- **Arc of Time "Second Origin Release":** a 10 s boost on top of whatever the target already is (Evan, Dec 15): allies in 8 blocks get the aura, +25% Mana regen and -1 Mana cost, stacking with their own Second Origin. 90 s cooldown.

## 4. Magic items for the 30 schools without any

Playtest: 30 of 38 schools have no items. Phase 3 rule (Evan, Dec 10): lower rarities share spells, Rare and up get their own.

- **Count:** **6 items per school** *(decision D3)*: Common, Uncommon (sharing 1 spell), Rare (1 own spell), Epic (2 own spells), Legendary (1 own spell + a passive), plus one school trinket (a passive only). 30 x 6 = **180 new items**, 336 in all.
- **Kinds:**
  - **Caster, Misc and Edolas schools (15):** element lacrima held in the off-hand, each adding a signature spell, like the Dragon Lacrima for Slayers.
  - **Slayers (11):** relics earned from teacher fights and bosses: dragon scales, god feathers, the devil's horn. Each grants a roar variant or a power-up boost.
  - **Crash, Memory-Make, Arc of Time, Arc of Embodiment (4):** school tools such as Arc of Embodiment brushes and Arc of Time hourglass charms (names to check against canon).
- **Shared items for everyone:** Ethernano potions (refill Mana) and Magic Bottles (short Magic Power or Focus boost), craftable and job rewards; **cursed artifacts** as one-of-a-kind Legendary boss drops (a Lullaby-style flute that calls a demon for 20 s); **guild relics** with Brad (one per guild, a raid shield over the hall).
- **Not in Phase 4:** Magic Sealing Stone cuffs. They are part of Phase 5 (5.11 Sealing Stones and Rune Knights).

## 5. Movement forms for the 15 Lost Magic schools

Evan's rules: every school gets a movement form (Dec 11), each with its own special effect, unlocked at Prestige II, partial forms only glide, Dragon Slayers get an Exceed instead.

- **Below Prestige II, V shows a hint** ("Movement forms unlock at Prestige II"; Dragon Slayers: "Your Exceed joins you at Prestige II"). This is the playtest's release fix; if it ships with 0.9.x, step 4.2 keeps it.
- **Dragon Slayers (7):** V calls the Exceed (flight, from step 3.12c).
- **New forms (8)** *(names in one batch for Evan's OK)*: Fire, Lightning and Sky God Slayer (black-flame, black-lightning and black-wind dashes that burn, shock or lift what they pass), Ice Devil Slayer (ice-slide trail that slows enemies, decal only), Crash (shockwave hop that knocks back), Memory-Make (afterimage step that leaves a decoy), Arc of Time (time-step that slows nearby enemies for 1 s), Arc of Embodiment (ride a painted beast).

## 6. Spells that read from far away (playtest #1)

- **Impact flash and ring** scaled by damage, so a 30-damage hit reads from 16 blocks.
- **Floating damage numbers**, on by default with a K menu toggle *(decision D6)*; crits and clashes in a different colour.
- **Minimum on-screen size:** spells with radius under 1.5 get thicker trails and bigger seals, so nothing vanishes at 8+ blocks. Stays inside the look-update performance budget.
- A hit sound for the caster on every landed hit.

## 7. The world: bosses, story arcs, trials, Wizard Saints (Dec 10 roadmap)

Needs **step 4.0, Brad's fighting system merged with magic** (Evan, Dec 10: before Phase 4), and Brad's structures.

- **Bosses** drop souls, keys, relics and Legendary items. Monster bonus drops from 10x to 6x when bosses ship *(decision D7)* so a Prestige V mage stops one-shotting everything. Fire Dragon King Mode unlocks from the Fire Dragon's boss quest.
- **Story arcs and quests** reuse the Phase 3 step types (`train`, `kill_tag`, `bring_item`, `survive_element`, `receive_lacrima`, `duel`, `mirror_duel`, `read_tome`). **Four arcs for 1.0** *(decision D8)*: Lullaby (Eisenwald), Galuna Island (Deliora), Phantom Lord, Tenrou Island (S-Class trial). The Tartaros gate sets `tartaros_reached` and opens the Ice Devil Slayer duel; the full Tartaros arc and curses are Phase 5. Celestial Star Dress is a Prestige III quest.
- **S-Class trial:** a timed party trial on a Tenrou-style island; passing gives the S-Class title and the S-rank job board.
- **Wizard Saints:** 10 seats, open from Prestige V, won by challenge duels; seat holders get a title, an aura trim and a weekly stipend. Seasons and the challenge window come in Phase 5.
- **Guild hooks (Dec 10, #13 leftovers):** guild-job spell events (MOVE_CAST, MOVE_HIT, MOVE_KILL), anti-farming limits on XP and drops, `/fc stats` and `/fc top` leaderboards.
- **Holder summoned beasts (#41) stay in the backlog** for Phase 5 *(decision D4)*; Phase 4 makes Celestial spirits and Titan bigger and longer-lived instead, which covers the TikTok's giant summon feel.

## 8. Steps

Models follow the Phase 3 split: GPT Astra for engine steps, Sol (Medium) for data waves. Steps marked **Brad** need his work.

| Step | What | Model | Needs |
|---|---|---|---|
| 4.0 | Combat merge: Brad's fighting system + magic | Astra | **Brad** |
| 4.1 | Read at range: impact flash, damage numbers, minimum spell size, hit sound | Sol | |
| 4.2 | 8 Lost Magic movement forms, V hints, Exceed on V | Sol | |
| 4.3 | Pool engine: 30-slot ladder, spell wheel, Spellbook page, loadouts | Astra | |
| 4.4 | Pools wave A: all 38 schools to 12 moves (228 moves) | Sol | names batch |
| 4.5 | Second Origin, aura, body seal marks, title cards, Arc of Time boost | Astra | |
| 4.6 | Items: 180 new items for 30 schools, potions, Magic Bottles | Sol | names batch |
| 4.7 | Pools wave B: all to 20 (304 moves; Blink, slams, ally heals) | Sol | names batch |
| 4.8 | Drops and anti-farming: mob, job and boss loot tables, limits | Sol | |
| 4.9 | Bosses, cursed artifacts, Fire Dragon King Mode, monster bonus retune | Astra | **Brad** |
| 4.10 | Story arcs and quests: 4 arcs, Tartaros gate, Star Dress quest | Astra | **Brad** |
| 4.11 | S-Class trial and Wizard Saint seats | Sol | **Brad** |
| 4.12 | Pools wave C: all to 30 incl. Legendary (380 moves) | Sol | names batch |
| 4.13 | Guild hooks, `/fc stats` and `/fc top`, guild relics | Sol | **Brad** |
| 4.14 | Phase 4 balance: reach for bursts and Slayer punches, DPS spread | Sol | |

### Polish part (improves Phases 1 to 4, then 1.0)

| Step | What |
|---|---|
| 4.P1 | Look pass: every spell checked at 16 blocks on a real graphics card against the VFX specs; sound layers for every school |
| 4.P2 | Feel pass: cast timing, hit pause, form transitions, HUD, K menu and Ledger cleanup |
| 4.P3 | Full balance pass over ~1,800 spells with the bot playtest; bot 1v1 duels for PvP |
| 4.P4 | New player flow: first-join tutorial, school picker with previews, guide book, tooltips |
| 4.P5 | Server: real-server smoke test (#22), 20-bot load test, TPS and particle budget, configs |
| 4.P6 | Full release playtest (bots + videos), Evan's own play, then **1.0** with Evan's yes |

**Order (decision D9):** 4.1 and 4.2 first (fast, public players notice them), then 4.3 to 4.8, with 4.0 whenever Brad is ready; 4.0 must land before 4.9. Each finished step can ship as a 0.9.x patch to the public server, each with Evan's yes.

## 9. Decisions for Evan (with Claude's pick)

1. **D1 Pool order:** breadth first, all 38 schools to 12, then 20, then 30 *(recommended: every player sees new moves each patch)*; or school by school to 30.
2. **D2 Spell wheel:** swap into a slot with a 1 s slot cooldown *(recommended: keeps 4-slot fights readable)*; or cast straight from the wheel.
3. **D3 Items per school:** 6 *(recommended: 180 items, matches the shelf Requip and Guns have, without 600 names)*; or 3; or 10.
4. **D4 Summoned beasts:** stay in the backlog for Phase 5 *(recommended: a 39th school with 30 moves would push 1.0 back)*; or build them in Phase 4.
5. **D5 Blink:** 128-block cap and no use within 5 s of a hit *(recommended: stops PvP escapes)*; or no cap.
6. **D6 Damage numbers:** on by default with a toggle *(recommended: the playtest's top feel issue)*; or off by default.
7. **D7 Monster bonus:** 10x down to 6x when bosses ship *(recommended: bosses stay a fight)*; or keep 10x and give bosses more health.
8. **D8 Story arcs for 1.0:** 4 arcs *(recommended: Lullaby, Galuna, Phantom Lord, Tenrou)*; or all 7 including Tower of Heaven, Oración Seis and Edolas.
9. **D9 Releases during Phase 4:** a 0.9.x patch after each step, each with your yes *(recommended: the public server keeps getting content)*; or one big release at 1.0.
