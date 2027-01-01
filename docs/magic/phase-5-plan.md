# Phase 5 plan: Fairy Tail lore mechanics and endless progression (draft)

Status: **approved by Evan, 2026-12-15.** Evan picked every idea below and put all of it in Phase 5. Numbers marked *(Claude's numbers)* are starting points for playtest tuning. Nothing here is built yet. Where a section names Brad, it needs his world, guild or structure work first.

Timing (Evan, 2026-12-15): Phase 5 comes **after the 1.0 release** and ships as 1.x updates (1.1, 1.2, ...). Phase 4 still ends with the polish pass and 1.0.

Each section says what it is in canon, how it works in game, and what it depends on. Canon facts come from the [Fairy Tail Wiki: Magic](https://fairytail.fandom.com/wiki/Magic), [Dragonization](https://fairytail.fandom.com/wiki/Dragonization) and [Magic Sealing Stones](https://fairytail.fandom.com/wiki/Magic_Sealing_Stones) pages.

## 5.1 Third Origin and Awakened levels (Evan: the player decides when and if)

- **Canon:** Ultear's Arc of Time can pull a mage's future power into the present. When it fades, the mage can't use magic and their container drops to an infant's, to be rebuilt from scratch.
- **Only three Origins.** Second Origin (Prestige I, Phase 4) and Third Origin are the last ones. **Awakened levels** are a leveling tier, not more Origins.
- **Unlock:** a Prestige V mage at S rank level 100 gets a **Third Origin** card in the K menu Character tab. It is optional and never expires. A player can ignore it forever.
- **Awakening (one time per character):** two-step confirm, then a 60 s burst: Third Origin aura (a bigger Second Origin aura), +50% magic damage, no Mana cost, a server-wide announcement. *(Claude's numbers)*
- **The price: a hard reset in the same school (Evan, Dec 15).** When the burst ends the mage goes back to level 1, rank D, base stats, and their school's 2 starter moves, like canon's infant container. Kept *(Claude's recommendation)*: the magic school, the Prestige V title and its Saint eligibility, Second Origin, collected Arsenal items, souls and keys (their moves relock by rank as on a new run), titles, cosmetics and records.
- **Awakened levels:** climbing back to S rank level 100 completes the Third Origin and opens **Awakened level 1**, then 2, 3, ... with no cap. Awakened XP comes from everything that gives XP today. Each level costs a little more than the last but never becomes impossible.
  - Each Awakened level gives 1 **Awakened point** for small passives: damage, max Mana, regen, cooldown, defence, move speed, clash power, Arsenal drop luck.
  - **Soft cap** (the Saint rule from Phase 2): +1% per point for the first 10 points in a passive, +0.5% for the next 20, then +0.25%, so PvP stays fair.
  - Milestones are cosmetic: aura colour at Awakened 10, 25, 50, 100 and 250, an Awakened number next to the prestige numeral, a title at each milestone.
  - Free respec of Awakened points once per real week.
- **Origin Release:** after the Third Origin is complete, a once-per-real-day 20 s mini burst (+20% damage).
- **Depends on:** Phase 4 Second Origin, Prestige V, the stat system (2.4/2.17).

## 5.2 Endless progression (Evan: so players don't get bored)

Awakened levels (5.1) are the main answer. Four more tracks so there is always something to chase, without raw power running away:

1. **Mastery beyond 5 stars.** After 5 stars a move keeps earning mastery: star colour steps (bronze, silver, gold, rainbow), then a mastery number. Rewards are cosmetic (trail tint, cast flourish) plus a tiny cost reduction capped at -10%.
2. **100 Years Quest (canon: a job no guild has finished in 100 years).** Evan OK'd this as a first version, to be made more engaging later (Dec 15).
   - **Board:** a 100 Years Quest board in the guild hall (Brad), open from rank S.
   - **Run:** solo or a party of up to 4 enters a closed-off job site (a few rotating layouts by Brad): waves, then a boss, on a timer.
   - **Tiers:** 1, 2, 3 ... with no end; enemies +8% health and damage per tier; every 5 tiers a twist (Barrier Particle clouds, no healing, curse attackers, enemies resisting your element); every 10 tiers a big boss.
   - **Progress:** your best cleared tier is saved and you can start at any tier up to it.
   - **Rewards:** big first-clear reward per tier (XP or Awakened XP, Jewel, a chance at rare items, souls and keys), smaller repeats so farming low tiers doesn't pay; titles at tiers 10, 25, 50, 100.
   - **Seasons:** leaderboards for highest tier and fastest clear with season-only cosmetics; personal bests never reset.
   - **Split:** Brad builds the board and sites; magic adds tier scaling, twists, bosses and rewards.
3. **Seasons.** A season every 2 to 3 months: the Grand Magic Games (5.10), a fresh 100 Years leaderboard, the Wizard Saint seat challenge window, and season-only cosmetics. Nothing powerful is season-only.
4. **Collection.** About 1,800 spells, Arsenal items, souls, 12 Zodiac keys and silver keys, curses (5.6) and event magics (5.9). The K menu Records tab shows completion per school and per category.
- **Rule:** endless tracks give small power with soft caps, or cosmetics. Big power stays tied to prestige, the Origins and skill.

## 5.3 Magic Deficiency

- **Canon:** losing nearly all Magic Power harms a mage's health unless it is treated.
- **In game:** today 0 Mana drops a mage to vanilla stats until some comes back. Add: reaching 0 Mana 3 times within 2 minutes, or being drained to 0 by an enemy, gives **Magic Deficiency** for 2 minutes: regen halved and Weakness I. Sleeping in a bed or drinking a healer's tonic clears it. *(Claude's numbers)*
- **Depends on:** nothing new. Magic Drain (5.11) and Barrier Particles (5.4) feed it.

## 5.4 Ethernano zones and Magic Barrier Particles

- **Canon:** mages refill from Ethernano in the air. Magic Barrier Particles eat Ethernano and make people ill, even non-mages. In the Tartaros arc Laxus breathed them all in to save a town.
- **In game:**
  - **Ethernano-rich spots** (faster Mana regen, e.g. high peaks and ley points). Brad places them in the world.
  - **Barrier Particle clouds** in boss fights and as a Tartaros curse: Mana drains, slow poison, and they feed Magic Deficiency.
  - **Any Dragon Slayer** (Evan) can inhale a cloud to clear it for everyone nearby, at a large HP cost and with Magic Deficiency for themselves.
- **Depends on:** Brad for zone placement, 5.6 for the Tartaros version.

## 5.5 Dragonization

- **Canon:** the Dragon Seed slowly turns a Dragon Slayer into a dragon: slit pupils and fangs, then scales and horns with heavy use, and in the end a risk of madness. A dragon's Dragon Soul Technique halts it.
- **In game:** a hidden **Dragon Seed** meter per Dragon Slayer that rises with Dragon Force time. Stages: 1 eyes, 2 scale patches, 3 horns and a small damage boost, 4 **berserk risk** (short loss of target choice when low on health). A quest with your teacher dragon (the Dragon Soul Technique) resets the meter and unlocks a steadier Dragon Force.
- **Depends on:** Phase 3 power-ups (3.7) and teachers (3.2).

## 5.6 Etherious Curses: bosses, then a curse path (Evan: like Lost Magic, found only at Tartaros)

- **Canon:** Zeref's demons use Curses, powered by emotion, not Ethernano. Magic Sealing Stones don't stop them.
- **Bosses first:** Etherious bosses whose curse attacks go through magic shields and can't be clashed, only dodged. Devil Slayers (+25% vs demons) are the counter.
- **Curses as a path:** a curse is **found only at Tartaros** (Brad builds Tartaros). Getting one works like Lost Magic: switch your school to the curse (progress restarts, level, prestige and Mana kept) or turn it down. Curses run on a separate **Curse Power** bar that fills from damage taken and dealt (emotion), not from Mana, and they ignore Sealing Stones and Barrier Particles.
- **Curses (Evan approved these 6, Dec 15; a 7th may come later):** Thorn Curse (Mard Geer), Bomb Curse (Jackal), Enhancement Curse (Kyôka), Calamity Curse (Tempester), Absorption Curse (Franmalth), and Ezel's blade curse. Mind-control curses (Seilah's Macro) are left out because they would take control of other players.
- **Moves (Evan, Dec 15):** each curse starts with 2 moves like every school, and grows to a full 30-move pool during Phase 5.
- **Depends on:** Brad's Tartaros, the Phase 3 Lost Magic switch (3.1).

## 5.7 Magic Sealing Stones and Rune Knights

- **Canon:** a mineral that blocks a mage's magic while it touches them. The Magic Council uses it for cuffs and prison cells, and it forces Celestial gates shut. The Council also bans some magic (life sacrifice, reviving the dead, charm magic).
- **In game:**
  - **Sealing cuffs:** put on a downed or caught enemy for 30 s of no casting (PvP and guild wars). Curses (5.6) aren't stopped.
  - **Council law:** attacking unflagged players in towns gives a bounty. Rune Knight NPCs hunt bounties and cuff the target. Casting a banned spell sets a bounty too.
- **Depends on:** Brad (guilds, wars, and the wanted work on the Edolas branches).

## 5.8 Celestial Spirit King (Evan: Brad builds the Spirit World)

- **Canon:** Lucy calls the Celestial Spirit King by breaking Aquarius's gold key. One day in the Spirit World is three months outside.
- **In game:** a Celestial ultimate: give up one of your Zodiac keys for 7 real days to summon the King for one huge strike. Brad's Spirit World can host a training stay that gives a big XP chunk, with no fighting or trading inside.
- **Depends on:** the 12 Zodiac keys (Phase 3/4), Brad's Spirit World.

## 5.9 The Three Great Fairy Magics as event rewards (Evan)

- **Canon:** Fairy Law (hits only those the caster sees as enemies), Fairy Glitter (light that destroys enemies), Fairy Sphere (absolute defence).
- **In game:** won at server events (5.10), **one use each**. Using one makes a server-wide announcement, then it is gone and has to be won at another event.
  - **Fairy Law:** a huge light burst that hits only enemies (never guildmates or neutral players) within a large radius.
  - **Fairy Glitter:** a single-target finisher for bosses and duels.
  - **Fairy Sphere:** a shield around a guild hall or party that blocks all damage for 60 s.
  - Visual only for terrain, like every other spell.
- **Depends on:** 5.10 events.

## 5.10 Grand Magic Games events and the MPF

- **Canon:** events such as Hidden, Chariot, Pandemonium (fight a horde), the Magic Power Finder (one hit, a score), Naval Battle and the Battle.
- **In game:** a seasonal server Games (5.2) with these events. Start with the **MPF block**: hit it once, your score goes on a server leaderboard. The training dummy DPS readout already does most of the work. Event winners earn Fairy Magics (5.9) and season cosmetics.
- **Depends on:** Brad for the arena; the existing PvP arena flag.

## 5.11 Etherion (world event)

- **Canon:** the Magic Council's satellite super-weapon, fired at the Tower of Heaven.
- **In game:** a world event: a huge strike is telegraphed on a boss arena for a few minutes, and players must survive it or redirect it into the boss. It never breaks blocks.
- **Depends on:** Phase 4 bosses.

## 5.12 Magic Drain

- **Canon:** stealing another mage's Magic Power weakens and can knock out the victim.
- **In game:** a move behaviour `drain` in the move engine that takes Mana from the target and gives part of it to the caster. Used by Etherious bosses, curses and some pool moves. Feeds Magic Deficiency (5.3).

## 5.13 Resolve and Last Resort spells

- **Canon:** emotion makes magic stronger, and Taboos are spells that hurt their caster (Ur's Iced Shell).
- **Resolve:** below 25% HP with a guildmate down nearby, +15% damage for 10 s, once per fight. Fits in with Brad's combat merge.
- **Last Resort:** one Legendary spell per school that leaves the caster at 1 HP and gives Magic Deficiency. Casting a banned one sets a Council bounty (5.7).

## 5.14 Storyline Part 2: after Tartaros (Evan, Dec 18)

- Part 1 (Phase 4) ends at Tartaros. **Part 2** carries the canon story on in the same Quest Book and the same rating rules (at least 95% canon, talk to NPCs to start): the **Avatar** arc, then the **Alvarez Empire** arc (the Spriggan 12 as bosses with descriptive titles in the realms). Ratings continue past Prestige V into Third Origin and Awakened levels (5.1).
- **Fire Dragon King Mode unlocks during Part 2** (Evan; its canon debut is in the Alvarez arc), as a Fire Dragon Slayer power-up on H above Dragon Force.
- The 100 Years Quest (canon sequel) is a later Part 3 idea, not planned yet.

## 5.15 Ideas from the modpack videos (Evan, Jan 1 2027)

Evan liked all six ideas from [The True Gingershadow's Fairy Tail modpack series](https://www.youtube.com/watch?v=jdkzH7_InXU). The first three are built now ([beta plan](beta-improvements-plan.md)); these three belong to Phase 5. We take the idea, never their code, art or text. *(Claude's numbers)*

- **Unison Raids that grow:** two mages who use Unison Raids together build a bond, in 5 levels. Each level makes the raid look grander, and from level 3 they may name their own. Damage stays the same, so it never decides a duel.
  - **Depends on:** the Unison Raid fixes in the beta plan. Claude builds it, looks by Gemini.
- **Downed, not dead:** a mage who falls in a party quest or a world event is down for 20 s, and a party member can pick them up by holding right-click for 3 s. Never in duels, guild wars or bounties.
  - **Depends on:** nothing new. Try it in party quests first.
- **Sky events that favour a magic:** now and then the sky changes for 10 minutes, for example an eclipse for darkness or a comet for heavenly body, and that element hits 10% harder. In the wild only, never in fair duels or near the spawn hub.
  - **Depends on:** the world events of 4.11. Looks by Gemini.

## Suggested order

1. 5.12 Magic Drain and 5.3 Magic Deficiency (small engine rules everything else uses).
2. 5.1 Third Origin and Awakened levels, 5.2 Mastery beyond 5 stars (the endless core).
3. 5.5 Dragonization.
4. 5.10 MPF block and the Games, 5.9 Fairy Magics, 5.13 Resolve and Last Resort.
5. With Brad: 5.4 zones, 5.6 Etherious bosses then curses, 5.7 Sealing Stones and Rune Knights, 5.8 Spirit King, 5.11 Etherion, 5.2 100 Years Quest tiers and seasons.

## Decided (Evan, 2026-12-15)

- Phase 5 ships after 1.0 as 1.x updates.
- Third Origin numbers in 5.1 approved; tune them in playtests. Third Origin is a hard reset to level 1 in the same school, then Awakened levels (Evan, Dec 15; only three Origins exist).
- The 6 curses in 5.6; curses start with 2 moves and grow to 30-move pools in Phase 5.
