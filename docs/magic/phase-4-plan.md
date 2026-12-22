# Phase 4 plan: quests and the story to Tartaros, full spell pools, items, armour, vehicles, then polish and 1.0 (draft 3)

Status: **draft 3. Evan approved all decisions on Dec 18 (section 12), with his changes.** Written 2026-12-18 from Evan's notes (Dec 10 to 15), the Dec 18 release playtest report, his TikTok clips, and his Dec 18 list. Numbers marked *(Claude's numbers)* are starting points for playtests. Nothing here is built yet, except the fixes in section 1.

Plan page: https://claude.ai/artifact/2P9Xg6qPkwvpzY56R1T2Hd

**Evan's Dec 18 direction:** quests are the main way to get stronger, and they should vary a lot. Story Part 1 runs from the first arc to **Tartaros**, with all the canon arcs, not 4. Quest and enemy strength grow in a straight line with normal play, so finishing Tartaros needs about **S rank, level 100, Prestige V**; story bosses and mini-bosses are a little harder than the level they ask for. Players build their own engines and vehicles. Cosmetics. Real armour for Requip, and Requip weapons whose stats fit what they were made for. Every spell should look like real magic. Lost Magic is extremely rare and one and done.

Timing: Phase 4 starts after the public 0.9.x release. It ends with a polish part over Phases 1 to 4, then **1.0**. Phase 5 (`phase-5-plan.md`) comes after 1.0.

Same rules as before: one step branch `magic/step-4.N-<topic>`, `HANDOFF.md`, pushed checkpoints, GameTests and `KitRules` green, canon names only (originals go to Evan in one batch per step), bosses and NPCs get descriptive titles in the realms, magic never changes terrain, nothing on `main` without a yes from Evan or Brad.

## 0. What main already has (checked Dec 18, main 4ea833d)

- **38 schools**, 23 regular and 15 Lost Magic; 819 spells; most schools have 6.
- **156 magic items in 8 schools.** Requip weapons get damage, rate and reach from their **kind** only (sword, spear, axe, hammer, pistol in `weapons.json`), not from the weapon itself. Requip armours exist only as forms and spells, not as armour you wear.
- **Edolas** (`world/edolas`): a 12-step first-visit journey, factions and reputation, Wanted level and Royal soldiers, black market, Lacrima Ore and Magic Reserves, X-Balls (10 minutes of casting), Legion taming, Extalia, your counterpart, the Fairy Hunter boss, the Dorma Anim raid and a finale. **Vehicles:** 4 frames (Lacrima Cart, Magic Four-Wheel, River Skiff, Sky Skiff) plus the Royal Airship, 3 engine tiers (Spark, Flame, Sky) assembled at the Refinery from a kept **blueprint**, Refined Cores and iron, running on Lacrima Shards.
- **Celestial Spirit World** (`world/spirit`): Gate Plaza and Hall of the King, the weekly training stay, 12 Zodiac isles with trials and star marks (meant for Star Dress), the Silver Garden, gate ritual and gate block.
- **Tartaros** (`world/tartaros`): Cube with five floors, Barrier Particle clouds, nine gate demons and the Underworld King (Alegria, Memento Mori), party runs in 8 copies.
- **Quest pieces:** Phase 3 Lost Magic paths with step types (`train`, `kill_tag`, `bring_item`, `survive_element`, `receive_lacrima`, `duel`, `mirror_duel`, `read_tome`), Bellwake co-op jobs, guild request boards. There is no quest book and no story yet.

## 1. Fixed now, on branch `magic/fixes-dec18` (before the public release)

- **Raging Bolt did nothing** unless a mob stood inside a 0.65-block lane, and under a ceiling lower than half a block it drew nothing at all. It now aims a little wider, always strikes the aimed spot, and hits a mob standing next to the strike.
- **Rainbow Fire: Stink Flame** used Sacred Song's rings floating 2 to 5 blocks up. It now bursts from the ground at the aimed spot: a ring of yellow flames and a low stinking haze.
- **Gravity "Strength" Kata** used Titan's giant boot. It is now a gravity meteor that drops on the aimed spot (12 blocks) under a gravity seal, then the ground caves in. Damage 14 to 12 so it stays in its balance band.
- **Keys (Evan, Dec 18):** C dashes, **B casts the Rank C movement spell, H uses the movement form** (and the Exceed: H calls and lands it, C taps while carried; moved off Shift+B by Evan, Dec 20).
- **Lost Magic is extremely rare and one and done (Evan):** a teacher that has taught never returns within 1,000 blocks of that spot (saved per world); teachers spawn 5 times less often and stay away 3 real days after teaching; lacrima in 0.1% of chests, tomes in 0.2%. Chests roll once and the item is used up.
- **Auras after Prestige I:** working as built. Regular schools get one faint mote about every 2 seconds (Evan, Dec 13: tiny so nobody looks overpowered); Lost Magic gets more. The real aura comes with Second Origin in step 4.8 (Evan, Dec 18: the aura waits for Second Origin).

## 2. Quests are the main way to get stronger

- **Story quests start by talking to NPCs** (Evan, Dec 18): the Guild Master at your guild hall, and a client or town elder in each arc's town (descriptive titles in the realms). Talking opens the chapter; turning in a quest is a talk too. The job board gives side and daily jobs.
- **Quest Book** in the K menu (our own, D1): it tracks what the NPCs gave you, with chapters per arc drawn as a node map (as in the clip Evan sent), each node a quest with its tasks, rewards and what it unlocks. Side chapters, daily and weekly jobs, and a "how it works" chapter that teaches each system (casting, forms, items, vehicles). Quests are data files, so new ones need no code.
- **What quests give:** most of a run's XP *(Claude's numbers: story quests about 55%, other quests about 35%, mobs and the rest about 10%)*, **Spell Scrolls** that teach pool moves (rank alone no longer teaches them), items, armour, blueprints, cosmetics, titles, and story flags (Tartaros opens the Ice Devil Slayer duel). Lost Magic stays a rare find in the world, never a quest reward.
- **Every quest has a power rating:** `prestige x 100 + level` (Prestige V level 100 = 600). Mobs spawned for a quest scale to it. **Mini-bosses are 5% above it, bosses 10% above** *(Claude's numbers)*, so a boss is a little harder than the level the quest asks for. You can start a quest up to 10% under its rating; below that it warns you.
- **Two kinds of quests (Evan, Dec 18 19:31 UTC):** the **storyline**, at least 95% canon (a quest that doesn't move the story forward goes to the other quests instead), and **other quests**, a much bigger and always growing set so there is always something new and fun to do on the server, every one of them rewarded (section 2c).
- **Quest types (used in both kinds):** hunt, escort, stealth (stay unseen), heist (get in, take it, get out), defence waves, timed survival, races (on foot or in a vehicle), vehicle chase, puzzle (runes, seals, light beams), ritual sabotage, investigation (talk, follow clues, pick the right suspect), duels, tournament brackets, building (rebuild something with the town), crafting (forge or brew it), collection, sky-island hops, transformation trials, boss raids (party), and choices that change the next quest.

## 2b. Progression that keeps pace with the story (Evan, Dec 18)

Checked against main's numbers (`XpCurve`, `progression.json`, `MageRank`): ranks are D Lv 1-49, C 50-59, B 60-69, A 70-84, S 85-100. Level 100 costs 1.46 million XP at Prestige 0, and each prestige costs 20% more, so all of Part 1 (Prestige 0 Lv 1 to Prestige V Lv 100) is **13.1 million XP**. Today a player grinding mobs earns a few thousand XP an hour, so without quests Part 1 would take thousands of hours. Quests have to carry it.

- **Arcs are placed by play time, not by level.** The XP curve is steep at the top of each run (levels 80 to 100 are about half of a run), so arcs evenly spaced by level would bunch up early and leave long empty stretches late (the draft 2 table had 7 arcs in the first 11% of the XP and 31% between Sun Village and Tartaros). The table below places each arc so play time between arcs stays even.
- **Target: about 140 hours** for Part 1, playing the story with the other quests alongside *(Claude's number)*: about 33 hours for the first run to the S-Class trial, then 9 to 12 hours per canon arc, and 25 hours for Tartaros.
- **Each chapter's XP budget** is the XP between its rating and the next chapter's. Story quests give **55%** of it, split over the chapter's quests by size (boss quests more). Other quests give about 35% and mobs the rest, and quest mobs give XP scaled to the quest's rating (today a kill gives at most 60 XP).
- **Catch-up and no skipping:** below a chapter's rating, jobs at your level give up to double XP until you reach it. Above it, an earlier chapter's XP falls off, so replaying easy quests is not the fast way up.
- **Prestige runs fit the story:** run 0 is arcs 1 to 8 and the S-Class trial; Prestige I is Oración Seis and Edolas; II is Tenrou; III is X791 and the Grand Magic Games; IV is Sun Village; V is Tartaros. Gear, Spell Scrolls and stat points (manual stats from Prestige III, as on main) come from quests along the way.
- **Story pace test** (part of step 4.3, rerun in P3): a JUnit model that plays the story as a normal player (quest XP + 30% from mobs) checks that every chapter is reached within 10% of its rating and that no gap between arcs is more than 15 hours. A bot GameTest runs one quest of each type at its rating and checks that a player at that rating can win it, the mini-bosses need a little more, and the bosses need a little more again.

## 2c. Other quests: always something new to do (Evan, Dec 18)

Not part of the storyline, but a big part of Phase 4's effort. Every quest here is rated like the story (enemies scale to your rating), gives XP, Jewel and a reward worth the time, and is data-driven so new ones ship without code. *(Kinds, counts and timings are Claude's.)*

- **Guild job board:** requests posted at your guild hall and in every town, refreshed daily, sorted D to S and by prestige. Hunts, escorts, deliveries, rescues, investigations, guarding a town at night, clearing a dungeon. A few hundred templates with random places, targets and twists, so the same job rarely plays the same way twice.
- **Daily and weekly jobs:** 3 daily and 3 weekly picks per player, plus a guild weekly the whole guild fills together.
- **Bounties:** named dark-mage outlaws (descriptive titles) roaming the world with a Wanted poster; hunt them alone or with a party, or turn them in alive for more.
- **World events:** server-wide, announced in chat: a dragon sighting, a dark guild raid on a town, a meteor of lacrima, a Rune Knight call to arms. Everyone nearby can join; rewards by contribution.
- **Dungeons and lairs:** generated dungeons with puzzles, traps and a boss, from D rank to Prestige V, with weekly modifiers.
- **Side stories:** short chains with their own characters, including the anime-only arcs (Daphne, Key of the Starry Sky, Eclipse Celestial Spirits) and originals about towns, guilds and spirits.
- **Guild and town quests:** build up your guild hall and help towns grow (new shops and services as you help).
- **Crafting, vehicle and cosmetic quests:** forge a weapon, build an engine, win a race, earn a cosmetic set.
- **Mastery trials:** per school, at each move level and prestige: hit 20 moving targets, hold a shield through a barrage, finish an obstacle course with your movement spell.
- **Competitive:** weekly tournaments and duel brackets, timed time-trial leaderboards, the Grand Magic Games as a yearly server event after the story arc.
- **Seasons:** a rotating season every few weeks with its own quest line, cosmetics and leaderboards, so returning players always find something new.

## 3. Story Part 1: from the first job to Tartaros

All 15 canon arcs up to Tartaros, and nothing else: the storyline is at least 95% canon (Evan). The 3 anime-only arcs moved to the other quests as side stories (section 2c). Each arc is a chapter of 6 to 12 quests with at least one mini-boss and a boss. Ratings rise in a straight line so a player following the story keeps up without grinding.

| # | Arc | Opens at | Rating | About hour | Quest ideas | Boss (title) |
|---|---|---|---|---|---|---|
| 1 | Macao (Mt. Hakobe) | D, Lv 1 | 1 | 0 | Blizzard rescue, track footprints, cave hunt | Hakobe Ape King |
| 2 | Daybreak | D, Lv 15 | 15 | 2 | Sneak into a mansion, find the book, read its hidden message | The Duke's Hired Guard |
| 3 | Eisenwald (Lullaby) | D, Lv 30 | 30 | 5 | Train chase in a Magic Mobile, break a wind barrier, stop the flute | Reaper of Eisenwald, then the Lullaby demon |
| 4 | Galuna Island | D, Lv 43 | 43 | 8 | Moon-drip ritual sabotage, defend the village, race a revival timer | The Ice Demon |
| 5 | Phantom Lord | C, Lv 58 | 58 | 12 | Guild hall defence, climb the walking guild, break the cannon's lacrima, 4 element mini-bosses | Iron Master of Phantom |
| 6 | Loke *(side, canon)* | B, Lv 67 | 67 | 17 | Spirit grave investigation, plead with the Spirit King | Spirit's trial |
| 7 | Tower of Heaven | A, Lv 75 | 75 | 21 | Prison break, casino game, survive the Etherion countdown | The Tower's Holy Mage |
| 8 | Battle of Fairy Tail | S, Lv 88 | 88 | 27 | Destroy Thunder Palace lacrima across town on a timer, rune-trap puzzles, guild duel bracket | Lightning Heir |
| | S-Class trial, then Prestige I | S, Lv 100 | 100 | 33 | (existing prestige path) | |
| 9 | Oración Seis | P I, D, Lv 25 | 125 | 36 | Guild alliance campaign, six dark mage mini-bosses, stop the walking city | Nirvana's Master |
| 10 | Edolas | P I, S, Lv 93 | 193 | 50 | Wraps the existing Edolas journey, factions, counterpart and Dorma Anim raid | The Fairy Hunter, Dorma Anim |
| 11 | Tenrou Island | P II, A, Lv 79 | 279 | 60 | S-Class trial with a partner, dark guild invasion, escape the black dragon (survival) | Grimoire's Master |
| 12 | X791 | P III, C, Lv 54 | 354 | 72 | Seven years later: rebuild the guild hall, pay its debts, old rivals return | Twilight Ogre's Boss |
| 13 | Grand Magic Games | P III, S, Lv 94 | 394 | 87 | Scripted Games: Hidden, Chariot, Pandemonium, Naval Battle, the Battle; then the dragon festival | Dragon of the Eclipse |
| 14 | Sun Village | P IV, A, Lv 73 | 473 | 104 | Thaw the giants' village, recover the Eternal Flame | Tomb Raider Chief |
| 15 | Tartaros | P V, D, Lv 29 | 529 | 116 | Face bomb countdown across the map, the existing Cube runs and nine gate demons spread over the run, Barrier Particles; the Underworld King needs P V Lv 100 (rating 600). **Built for a party of 4** (Evan, Dec 18): gate demons and the King are tuned so four Prestige V level 100 players win; fewer can enter, but solo is meant to be very hard | The Underworld King |

*Ratings, hours and quest ideas are Claude's (hours assume the 140-hour target in 2b); boss titles follow the realms' descriptive-title rule.* Arc list: canon arcs in order from the Fairy Tail arc lists (Fiction Horizon, Dec 2026). Tartaros finishes Part 1; the Phase 5 curses and Third Origin follow it. The existing Edolas and Tartaros content becomes chapters 10 and 15 rather than standalone places; the Spirit World hosts the Loke arc and the Celestial side stories.

## 4. Spells that look like real magic

Evan: "All, if not most, spells need to look like that." Many spells still share one look: 99 moves use the `beast_arm` preset, 7 use Titan's `giant_stomp`, and Fire's four bolts all use `purple_rain` in different colours.

- **Pilot (Evan's pick):** Ice-Make Lance and Ice-Make: Snow Dragon rebuilt to the style guide at hero quality: a big seal, a real wind-up, a cel-shaded ice shape with ink outline, crystal debris, frost decals, a shatter impact and a lingering mist. Screenshots to Evan before the rest.
- **Fire redo, checked against canon:** Macao's Purple Flare (Purple Net, Purple Rain) and Romeo's Rainbow Fire: **Purple Fire** sticks to what it hits, **Blue Fire** is cold, **Yellow Fire** gives off a strange smell (Fairy Tail Wiki, Romeo Conbolt). Each fire move gets its own shape: Purple Rain as a volley of purple flame bullets, Blue Fire as a cold flame that frosts what it hits, Purple Fire as a sticky burn that stays on the target, Fire Blast (Evan's original) as a heavy orange blast. *Decision D3:* rename "Rainbow Fire: Stink Flame" to the canon **Yellow Fire**.
- **Gravity:** every Gravity move reads as gravity (pulls, crushes, meteors, floating debris). Strength Kata is done (section 1).
- **Then every school**, one at a time, starting with the schools whose moves share a preset, each with before and after screenshots.
- **Read at range** (playtest #1): impact flash and ring by damage, floating damage numbers *(decision D6)*, thicker trails for small spells, and a hit sound.

## 5. Spell pools: every school to 30 moves (Evan, Dec 15)

- 38 schools x 30 = **1,140 regular moves**; with items, souls and forms **about 1,800 spells** at 1.0.
- **Ladder:** rank D 3, C +5, B +5, A +5, S +5 and the second movement spell, Prestige I to IV +1 each, Prestige V 2 Legendary = 30 *(Claude's numbers)*. **Pool moves come from quest Spell Scrolls** (section 2); the rank only says when a scroll can be learned.
- Three waves across all 38 schools (decision D4): 12, then 20, then 30. Canon names first; originals in one batch per wave.
- **Spell wheel** (TikTok idea; Evan, Dec 19: key Z, and it only works at a Loadout Lacrima, like every swap): hold Z, flick to a learned move, release to put it in a slot. **Spellbook page** in the Ledger with previews and 3 saved loadouts.
- From the TikToks: **Blink** for Teleport (mark and return, 128-block cap, not within 5 s of a hit), ground-slam finishers with crater decals for Titan, Iron Dragon Slayer, Earth and Requip, a tethered ally heal for the Support schools.

## 5b. Collect them all: the Move Dex and exploring (Evan, Dec 19 20:30 UTC)

Learning moves should feel like Pokémon: you collect them from all over the game, not only from the story. Evan picked ideas 1 to 5 (trading was left out). Planned now, built in the steps below, not yet.

1. **Move Dex** (K menu page, step 4.5 or later): your school's whole pool, each move learned, seen or "???". Each entry hints where it comes from ("a scroll from the job board", "the Tenrou arc", "a lair in the snow"). Collecting the pool is a goal of its own.
2. **Every move has one home** (pool waves 4.6, 4.12, 4.16): each pool move gets a fixed source: a story arc, an other quest, a dungeon or lair, a boss drop, or a world find. About a third from the story, a third from other quests and a third from the world *(Claude's split)*, so the story alone never fills your pool. Scrolls still wait for their rung on the ladder.
3. **Hidden quests in the world** (4.11, 4.14): quest givers who only appear in certain places (a hermit in a mountain cave, a sunken shrine, a lost Exceed in a jungle), found by exploring and never posted on the board.
4. **Landmarks** (4.11, with **Brad** for the builds): small built sites to discover (ruins, old guild halls, lacrima mines, dragon graves). The first visit gives XP and a Dex hint; some hold a scroll chest or a mini-boss.
5. **Souls, keys and items from the world too** (4.9): some souls only from certain wild mini-bosses, silver keys in landmark chests, rare weapons in lairs. Story arcs still give the canon ones.

6. **Structure mods for the overworld** (Evan, Dec 19 20:33 UTC; added with 4.11): **YUNG's suite** (Better Dungeons, Better Mineshafts, Better Strongholds and YUNG's API, NeoForge 1.21.1) and **Dungeons and Taverns**. Our data adds Spell Scrolls, silver keys and Dex hints to their chests so they feel part of FairyCraft. Before adding them: a server boot test, a check that no structure lands on Magnolia or our realm builds, and both go in `pack/mods.json` for the pack and the server. When Dungeons Arise was left out (heavy on the server, clashes with the look).

**Slayer power-ups (Evan, Dec 19):** every Slayer power-up (Dragon Force, the Drives, God's Wrath, Demonization, the dual-element modes) unlocks at Prestige III, replacing the old rank gates (PR 156).

**Quest rewards and repeats (Evan, Dec 19):** random and other quests, not just the story, give scrolls, armour, items and souls. A party of up to 4 (`/party`) shares quests, and every member gets the same full XP and rewards. A redone quest pays half the XP of the clear before (down to 10%), and its items come only with the first clear.

## 6. Second Origin at Prestige I

As queued in `phase-3-plan.md`: a 1.5 s eruption and a title card at Prestige I, +25% max Mana and regen, an aura in the school's colours that grows each prestige (K menu toggle), school-coloured body seal marks during the release and power-ups, and Arc of Time's "Second Origin Release" as a 10 s boost on top of anyone.

## 7. Requip armour and weapons with real stats

- **Armour you wear:** each Requip armour becomes a 4-piece set that the Requip swaps on in one go (your own armour goes into the Requip space and comes back when you change out). Each set has defence and toughness by rarity, a set bonus that fits its design, and its existing spells. Examples (names to check against the canon list): Heaven's Wheel (+Magic Power, more blades), Black Wing (+Strength, dive), Flame Empress (fire resist, fire damage), Sea Empress (water resist, swim), Lightning Empress (lightning resist, Speed), Purgatory (big Strength and Defense, slower), Adamantine (the most Defense, a guard), Giant's (longer throws), Clear Heart Clothing (no armour, big Speed and crits).
- **Weapons with their own stats:** each Requip weapon gets attack damage, attack speed, reach and one stat buff that fits what it was made for, on top of its kind, scaled by rarity and weapon level (step 3.8b): for example a flame blade adds fire damage and burn, a spear adds reach, a demon-slaying sword adds damage against demons. Guns and Cards get the same treatment.
- Armour and weapons drop from story bosses and quest rewards.

## 8. Build your own engines and vehicles

Edolas already has frames, engines, blueprints and shard fuel. Phase 4 brings building to Earth Land:

- **Engineering Bench** (new block): assemble a vehicle from parts. Parts are crafted: chassis, wheels or hull, seats, an engine, and an **SE-Plug** (canon: the plug that draws the driver's own magic power to run a Magic Mobile). In Earth Land the SE-Plug drinks the driver's Mana, so stronger mages drive faster and further; Edolas vehicles keep burning Lacrima Shards.
- **Blueprints** come from quests (the Eisenwald train chase gives the Magic Mobile), bosses and guild jobs, and are kept like Edolas blueprints.
- **Vehicles:** Magic Mobile (story), Magic Four-Wheel, Magic Bike, River Boat, and late game a guild Airship built together (with Brad). Upgrades: engine tier, armour plating, a mounted lacrima cannon, boost.
- Dragon Slayers get motion sickness in vehicles, as today.

## 9. Cosmetics

A **Wardrobe** tab in the K menu: the **guild mark** (pick where it sits on the body and its colour, as in canon), capes and outfits (original designs), aura colours, spell trail tints, titles, vehicle paints and emblems. Earned from quests, bosses, achievements and events, never sold. Cosmetic only: no stats. Phase 5 adds season cosmetics.

## 10. Other changes Evan asked for

- **Edolas magic (Evan):** your own magic works in Edolas only during a story quest step and inside the Royal City. Mana does **not** refill in Edolas unless you eat **lacrima food** (new foods made from Lacrima Shards at the black market or a cooking station). *Decision D5:* what the X-Ball does after this.
- **Exceed speed and flight scale with level and rank** *(Claude's numbers)*: flight speed 60% at rank D up to 100% at S, +5% per prestige; flight time grows the same way.
- **Lost Magic movement forms:** dropped (Evan, Dec 18: Lost Magic does not need movement forms). Dragon Slayers call the Exceed with H.
- **Magic items for the 30 schools with none:** 6 each (element lacrima, Slayer relics, Lost Magic tools), plus potions and boss artifacts, 180 in all.
- **Guild hooks:** job spell events, anti-farming, `/fc stats` and `/fc top`.
- **Wizard Saints:** 10 seats from Prestige V, won by duels, after Tartaros.
- **Summoned beasts are Celestial Spirits only** (Evan, Dec 18; this replaces the Holder beast-sealing idea in the backlog). **From Prestige I, a Celestial mage's spirit comes out and stays with them** as a companion *(Claude's details)*: you pick one key you own, the spirit walks and fights beside you with its own two moves, and it costs a little Mana each second while out (more for Zodiac keys than silver). Prestige III allows two spirits at once. Leo can come out on his own, as in canon. A spirit that is knocked out goes back to the Spirit World for 60 s.

## 10b. Evan's Dec 18 afternoon list (19:13 UTC)

Fixed now on `magic/fixes-dec18` (PR 138): Open Gate: Taurus has its own look (was Aquarius), Evil Explosion uses a demon blast (was the Cards look), B lands the Exceed, Exceeds fly slower than a full High Speed run and speed up with level and prestige, H and its ring disappear after switching out of a Slayer school, eating your element fills hunger. Two gaps found on main while checking: **there was no way to prestige without an op command, and stat points could never be placed by hand.** Now: a Prestige button in the K menu at level 100 (two clicks), and from Prestige III a + by each stat to place your points (each level-up gives points instead of auto-spreading them).

Planned:
- **Fire Dragon's Wing Attack** (step 4.1): two sweeping arcs of flame swung from both arms, crossing in front of the Slayer, the way it looks in the show.
- **Dragon Force, God Slayer's wrath and every Lost Magic power-up look like their element** (step 4.1): scales and flame patterns for Dragon Force in the element's colours, black flames and a halo of the god element for the God Slayers. **Strength target** *(Claude's numbers, checked by bot duels in step 4.18)*: a Slayer in Dragon Force beats one equal player clearly and loses narrowly to two (about 40% win rate against two equal players); starting point +35% damage and +20% damage taken reduction while active, up from today's values.
- **Armour for everyone** (step 4.7): hidden armour slots for all players that raise Defense, with canon or story armour at every level (guild uniforms, Rune Knight armour, Council robes, Phantom and Tartaros gear, Edolas Royal Army plate; never Requip armour), dropped by story bosses and sold in towns. **Visible cosmetic slots** go on top (step 4.13), so armour never changes how you look unless you want it to.
- **Armour from other quests and exploration** (Evan, Dec 19): jobs, dailies and weeklies, bounties, dungeons and side stories can award armour. Chests, monsters and bosses can drop armour caches. Found armour ranges from Common to Legendary in each rating band.
- **What shows on the body (Evan, Dec 20):** only **Requip armour** (each Requip set gets its own original model, drawn while it is equipped) and **cosmetics**. The 27 FairyCraft armour sets in the hidden slots and vanilla armour (iron, diamond, netherite) are not drawn. Built in step 4.13 with the Wardrobe.
- **Every Celestial key move uses its own spirit** (step 4.1, about 70 moves: today most borrow another school's look), and **from Prestige I a key can summon the real spirit to fight beside you for a set time** (step 4.8, joins the companion rule in section 10).
- **Each Take Over soul gets its own partial transformation spells** (step 4.6): switching souls swaps the partial set (for example Beast Soul arm and roar, Satan Soul claw and wings, Animal Soul cat and bird).
- **Every transformation goes on H** (step 4.2), not on spell slots: Take Over full and partial souls, Satan Soul, Dragon Force and Lost Magic power-ups. Movement forms are on H (Dec 20). A school with more than one transformation picks which one H uses in the K menu.
- **Dual-element modes get their own spells** (Evan, Dec 18; step 4.2): main has 3 (Lightning Flame, Iron Shadow, White Shadow) as H power-ups that only change damage. While a mode is active it swaps in its own canon-named spells (about 4 each, names checked against canon in the step), using the same loadout swap as forms. **Fire Dragon King Mode moved to Phase 5** (Evan): it unlocks in storyline Part 2 (Alvarez), its canon debut.
- **A Mana charge button** (step 4.2): hold a key (Claude's pick: J) to stand still and charge Mana at about 4 times the normal rate, with a school-coloured aura; you can't cast or move while charging, and a hit stops it.
- **Move levels for every move** (step 4.5): moves already level 1 to 5, but only from hits on living targets, so forms, shields, heals and movement spells never level. Count a use on every cast for those.

## 11. Steps

Codex runs on **GPT-6.2 Sol (High)** for every step (Evan, Dec 18 20:00 UTC). The Model column says which agent builds the step. **Brad** = needs his work.

| Step | What | Built by |
|---|---|---|
| 4.0 | Combat merge: Brad's fighting system + magic (**Brad**) | Brad (+ Codex, Sol High) |
| 4.1 | Spell look revamp I: Ice-Make pilot, Fire redo, Gravity; read at range | Gemini |
| 4.2 | Exceed speed and flight by level and rank; every transformation on H; dual-element modes with their own spells | Claude |
| 4.3 | Quest engine, story NPCs and Quest Book: chapters, node map, tasks, rewards, power rating, quest-scaled mobs, XP budgets, story pace test | Claude |
| 4.4 | Story chapter 1: arcs 1 to 8 (D to S, first run); other quests I: job board, dailies and weeklies, bounties | Gemini |
| 4.5 | Pool engine, Spell Scrolls, spell wheel, Spellbook, Move Dex (5b) | Claude |
| 4.6 | Pools wave A: all schools to 12 | Codex (Sol High) |
| 4.7 | Requip armour sets and weapon stats (Guns, Cards too) | Codex (Sol High) |
| 4.8 | Second Origin, aura, seal marks, title cards; Celestial spirit companions from Prestige I | Claude |
| 4.9 | Magic items for 30 schools, drops, anti-farming; souls, keys and items found in the world (5b) | Codex (Sol High) |
| 4.10 | Engineering Bench, parts, SE-Plug, Earth Land vehicles, blueprints | Codex (Sol High) |
| 4.11 | Other quests II: world events, dungeons, side stories, hidden quests, landmarks and the YUNG / Dungeons and Taverns mods (5b); story chapter 2: arcs 9 to 11 (Prestige I to II), Edolas magic rules and lacrima food | Gemini |
| 4.12 | Pools wave B: all to 20 | Codex (Sol High) |
| 4.13 | Wardrobe and cosmetics; Requip armour drawn on the body | Gemini |
| 4.14 | Other quests III: guild and town, crafting, mastery trials, tournaments, seasons; story chapter 3: arcs 12 to 14 (Prestige III to IV) | Gemini *(arcs 12–14, town/guild/crafting quests + `craft`, mastery trials done on `magic/step-4.14-story-3`; tournaments, seasons, player requests in PR 208)* |
| 4.15 | Story chapter 4: Tartaros (Prestige V), Face countdown; Wizard Saints (**Brad** for the world) | Gemini + Brad |
| 4.16 | Pools wave C: all to 30 with Legendary moves | Codex (Sol High) |
| 4.17 | Spell look revamp II: every remaining school | Gemini |
| 4.18 | Guild hooks, stats and top commands; Phase 4 balance | Claude |

**Polish part, then 1.0:** P1 look (every spell at 16 blocks on a real graphics card, sound for every school), P2 feel (cast timing, HUD, K menu, Ledger), P3 balance (bots over ~1,800 spells, bot duels), P4 new players (tutorial chapter, school picker previews, guide book), P5 server (real-server test #22, 20-bot load test, TPS budget), P6 full playtest with videos and Evan's own play, then 1.0 with Evan's yes.

**Launch (Evan, Dec 18 19:51 UTC):** the public launch waits until all of Phase 4 is done. No release on Dec 20.

**Who builds what (Evan, Dec 18 19:52 UTC: use Claude, Gemini and Codex together).** Each step keeps its own branch `magic/step-4.N-<topic>` with `HANDOFF.md`. No two agents touch the same step at once.

**Review rule (Evan, Dec 18 20:00 UTC):** Claude reviews **everything Codex and Gemini push for Phase 4** before it can go to main. For each step PR, Claude checks it against this plan, AGENTS.md, the style guide and VFX specs, canon names and the balance bands, confirms CI and GameTests are green, and posts a review on the PR. Then Claude gives Evan a short summary with recommendations (merge, fix first, or what to change) and waits for Evan's yes. Nothing from Phase 4 reaches main without both steps.

| Agent | Steps | Why |
|---|---|---|
| **Claude** | 4.2 transformations on H and dual modes, 4.3 quest engine, story NPCs and Quest Book, 4.5 pool engine and Spell Scrolls, 4.8 Second Origin and spirit companions, 4.18 balance, the story pace test and bot duels | Engine work that the other steps build on, plus the tests |
| **Codex** (GPT-6.2 Sol High) | 4.7 armour slots, Requip armour and weapon stats; 4.10 Engineering Bench and vehicles; 4.6, 4.12, 4.16 pool waves; 4.9 magic items and drops | Big systems and big data waves |
| **Gemini** | 4.1 and 4.17 spell look revamps (Wing Attack, Dragon Force looks, all Celestial key spirits); 4.13 wardrobe and cosmetics; story chapters 4.4, 4.11, 4.14 and the other-quests content (quests as data files, after 4.3 lands) | Visual work and large amounts of written content |
| **Brad** | 4.0 combat merge, the Tartaros world for 4.15 | His systems |

**Start now, in parallel:** Claude on 4.2 then 4.3, Codex on 4.7, Gemini on 4.1. Then Claude 4.5, Codex 4.10, Gemini 4.4 (once 4.3 is merged), and on down the table. Steps that need another step first: 4.4, 4.11, 4.14 and the other quests need 4.3; the pool waves need 4.5; 4.13 needs 4.7's slots.

**Starting Codex or Gemini on a step:** open the repo and say: "Read AGENTS.md and docs/magic/phase-4-plan.md, then build step 4.N on branch magic/step-4.N-<topic>. Push checkpoints and keep HANDOFF.md current. Open a draft PR when the step works; Claude reviews it before Evan decides on main."


## 12. Decisions (Evan approved all on Dec 18, 16:45 UTC)

1. **D1 Quest Book:** our own Quest Book in the K menu. Story quests start by talking to NPCs.
2. **D2 Prestige I aura:** waits for Second Origin (step 4.8). Evan's change; Claude had recommended a visible aura now.
3. **D3 Stink Flame name:** renamed to the canon "Yellow Fire".
4. **D4 Pool order:** all 38 schools to 12, then 20, then 30.
5. **D5 X-Ball:** a story item that lets you cast during an Edolas quest.
6. **D6 Damage numbers:** on, with a toggle.
7. **D7 Summoned beasts:** Celestial Spirits only; spirits come out with you from Prestige I (section 10, step 4.8). Evan's change.
8. **D8 Anime-only arcs** (Daphne, Key of the Starry Sky, Eclipse Celestial Spirits): side stories in the other quests, not the storyline (Evan, Dec 18 19:31 UTC: the storyline is at least 95% canon).
9. **D9 Releases in Phase 4:** a 0.9.x patch after each step, each with Evan's yes.
