# Edolas: the second dimension (4-phase plan)

> **Status: proposal, waiting for Evan's yes.** Nothing here starts until it's approved and scheduled. Under AGENTS.md rule 2 it must not jump ahead of the current magic phase. Areas: **terraforming** (dimension, worldgen, structures), with hooks into **magic** (casting rules) and **server** (hosting).
>
> Lore and sources: [`LORE.md`](LORE.md). Pitch deck: "Edolas dimension pitch" (a Claude artifact; ask Brad for the link).

Edolas is the parallel world from *Fairy Tail*:
- Magic is a **scarce resource stored in lacrima crystals**.
- Earth Land magic stops working there.
- Floating islands hang under a **lime-green sky with several moons**.

In FairyCraft it becomes a second dimension next to the Fiore Hub Overworld and Bellwake. It has its own economy, vehicles, factions, bosses and a server-wide finale.

---

## 0. Summary

| Phase | Name | Goal | Exit gate | Ships in |
|---|---|---|---|---|
| **E1** | The World | `arcaneguilds:edolas` exists, looks right, travel works both ways, magic is suppressed there | A player enters through the Anima Gate, explores, and `/spawn`s home on both loaders. 0.8.x saves still load | A patch release, staff-only (gated by permission level) |
| **E2** | The Hubs | Royal City, Louen, Sycca, moving guild hall, Capital Parkour, lacrima economy, lacrima engines | Mine → refine → charge → trade, and engine fuel, work end to end | Patch release: **"Discovery" soft launch** |
| **E3** | The Life | Factions, Wanted, mobs, Legions, Extalia, legendary and illegal items, counterparts, first 4 bosses | A new player can do the whole first-visit journey | Patch releases, one per sub-step |
| **E4** | The Launch | Fairy Hunter, Dorma Anim raid, Anima Rift launch event, Reverse Anima finale | Raid cleared, events rehearsed on staging | Patch release + live event |

**Each sub-step** (E1.1, E1.2, …) gets its own issue, a branch `terra/edolas-e<n>.<m>-<topic>` (or `magic/…` / `server/…` for steps in those areas), a `HANDOFF.md`, and goes through the AGENTS.md step loop and definition of done.

---

## Rules this plan follows (from AGENTS.md)

| Rule | What it means for Edolas |
|---|---|
| **Both loaders** | All dimension, entity, item and rule code goes in `common` (`com.arcaneguilds.world.edolas`, plus hooks in `magic`). No `net.neoforged` or `net.fabricmc` imports there. |
| **Magic hits mobs, never terrain** | No boss or item breaks or places blocks. The Panther Captain's "island slicing" and the Rose Captain's "softened floor" are **MeshFx shapes and decals**, with server-side hitboxes or status effects, never block edits. The finale's island fall is a **staff-run, scripted world edit** (a structure swap), not magic. |
| **Original assets only** | Every model, texture, particle and sound is ours. No plugins' or other mods' assets, and nothing ripped from the anime. |
| **Canon names** | Lore text may use canon terms (lacrima, Anima, Exceed, Legion, X-Balls). Bosses and NPCs use **descriptive titles** ("The Fairy Hunter"), not character names, so we never invent canon. Any *move* names follow the verified list in `docs/magic/research/fairy-tail-reference.md`. |
| **Keep saves working** | Adding a dimension mustn't touch existing Overworld, Bellwake, guild, Jewel or school data. Test this every sub-step. |
| **Performance budget** | Edolas visuals (moons, sky rivers, engine exhaust) stay inside the budget in `docs/magic/look-update.md`, and run client-side only. |

---

## Decisions for Evan (before E1)

| # | Decision | Options | Recommended |
|---|---|---|---|
| D1 | Where Edolas fits in the roadmap | After Phase 1 magic / after Phase 2 / after 1.0 | After the terraforming milestones (#19–#21), so the worldgen layout exists first |
| D2 | Story | Retell the canon arc / set it after the arc with our own characters | After the arc, descriptive titles |
| D3 | Finale | One-time season end / world resets and loops | One-time end, then "Rebuilt Edolas" |
| D4 | How much magic is suppressed | All schools off / reduced power | All off. X-Balls restore it, Dragon Slayers keep slayer damage |
| D5 | `/spawn` | Mod command / server-side alias | Mod command in `common` (see E1.5), so it works the same on both loaders |

---

## Phase E1: The World

### E1.1 Dimension and worldgen data (`terra/edolas-e1.1-dimension`)
Files, all under `common/src/main/resources/data/arcaneguilds/`:

- [ ] `dimension_type/edolas.json`:
  ```json
  {
    "ultrawarm": false, "natural": false, "coordinate_scale": 1.0,
    "has_skylight": true, "has_ceiling": false, "ambient_light": 0.1,
    "piglin_safe": true, "bed_works": false, "respawn_anchor_works": false,
    "has_raids": false, "logical_height": 384, "min_y": -64, "height": 384,
    "infiniburn": "#minecraft:infiniburn_overworld",
    "effects": "minecraft:overworld",
    "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0
  }
  ```
  `bed_works: false` is on purpose: in Edolas you respawn at the guild hall, not a bed.
- [ ] `dimension/edolas.json`: `"type": "arcaneguilds:edolas"`, `noise` generator, `multi_noise` biome source.
- [ ] `worldgen/noise_settings/edolas.json`: mainland surface around y 60–120, plus a **floating-island band at y 180–280**. Start from vanilla's `floating_islands` density functions, shifted up. Prototype with a seed sweep and keep the 3 best seeds in the HANDOFF.
- [ ] `worldgen/biome/*.json`, all with these `effects` (the integers are the hex colours):
  ```json
  "effects": {
    "sky_color": 11921491,      "fog_color": 14217888,
    "water_color": 5232328,     "water_fog_color": 2789254,
    "grass_color": 8376651,     "foliage_color": 6273082
  }
  ```
  `#B5E853` sky, `#D8F2A0` fog, `#4FD6C8` water, `#2A8F86` water fog, `#7FD14B` grass, `#5FB83A` leaves.

  | Biome | Role |
  |---|---|
  | `arcaneguilds:lacrima_highlands` | Rocky. Lacrima ore weighted ×3 |
  | `arcaneguilds:sycca_coast` | Arrival zone, beach and forest |
  | `arcaneguilds:hollow_woods` | Dense forest. The guild hall sites |
  | `arcaneguilds:royal_plains` | Farmland, roads to the capital |
  | `arcaneguilds:sky_isles` | Island band only. Sky rivers |
  | `arcaneguilds:fallen_isles` | **Never generated.** Placed by the E4 finale |
- [ ] Register `ResourceKey<Level> EDOLAS` alongside `Bellwake.SEA`.

**Tests:** JUnit checks that the JSON parses and the biome list matches the registered keys. A GameTest/server check loads the level with no registry errors on NeoForge, and the Fabric dedicated server also starts cleanly.
**Done when:** `/execute in arcaneguilds:edolas run tp @s 0 200 0` shows a lime sky and islands, beds don't work, and both loaders start with no datapack errors.

### E1.2 Sky and moons (client) (`terra/edolas-e1.2-sky`)
- [ ] A custom dimension-effects renderer in `common` (registered through the platform interface). It draws **one large pale moon and three smaller coloured moons** (lavender `#C9A7F5`, amber `#F2B84B`, blue `#9FD3F0`) and faint planets in daylight.
- [ ] All textures are original, exported from SVG sources in `tools/art/edolas/`.
- [ ] Reduced-motion and low-graphics settings drop the planet layer.

**Done when:** screenshots exist at day, dusk and night on both loaders, and frame cost is +0.5 ms or less.

### E1.3 Magic suppression (`magic/edolas-e1.3-suppression`)
- [ ] In `Casting`, when the caster is in `EDOLAS` and has no **X-Ball** effect, the cast fails with the action-bar message "Your magic won't answer here." No Mana is spent.
- [ ] **Exception:** Dragon Slayer schools keep a `slayer` damage tag (use the existing slayer flag from `SlayerPassives`). They still can't cast without an X-Ball, but their weapon hits count as slayer damage, and only slayer damage hurts Dorma Anim (E4).
- [ ] Movement forms (`TravelModes`) are suppressed the same way.
- [ ] `X-Ball` item + `arcaneguilds:x_ball` mob effect: 10 minutes, one active at a time, 30-minute cooldown.

**Tests:** JUnit for the suppression rule table. GameTests: a cast fails in Edolas, succeeds with an X-Ball, and succeeds in the Overworld.

### E1.4 Getting in: the Anima Gate (`terra/edolas-e1.4-gate`)
- [ ] A **floating stone ring structure** above Magnolia spawn in the Fiore Hub (placed as a structure template, with coordinates agreed with whoever owns the hub save).
- [ ] Walking into the ring's centre teleports you to the Edolas arrival point (Sycca Coast, at the edge of Hollow Woods). Use the same `teleportTo` + saved-return pattern as `Bellwake.enter`.
- [ ] Entry rules: a minimum rank (set from `fc rank`, value decided in D-log), and the **Gate questline** done (E1.6). Staff (permission level 2) bypass both.
- [ ] Arrival: 2s fade + title "EDOLAS", and the first visit shows "Your magic will not work on the other side."

### E1.5 Getting home: `/spawn` (`terra/edolas-e1.5-spawn`)
- [ ] A new `/spawn` command in `common` (Brigadier, registered beside `/port`):
  - It works **from anywhere in Edolas** and sends the player to the **Overworld world spawn** (Magnolia market spawn).
  - 5-second warm-up that cancels if the player moves or takes damage.
  - **Blocked in combat** (hurt by or hurting a player or hostile mob in the last 15 seconds).
  - 60-second cooldown.
  - In the Overworld it also works as a plain "go to spawn" (decide in D5 whether to allow it there too).
- [ ] **Death in Edolas:** respawn at the last guild hall visited (the arrival point until a hall is found), never the Overworld bed.
- [ ] Guild Hall Gate: a return ring inside the hall (built in E2.2).

**Tests:** GameTests for warm-up cancel on movement, combat block, cooldown, and the right destination from Edolas.

### E1.6 Gate questline (Overworld) (`terra/edolas-e1.6-gate-quest`)
- [ ] NPC "The Masked Wanderer" near the Fairy Tail hall. Dialogue tells you pieces of another world are leaking in.
- [ ] **3 stray rifts** in the Overworld, each guarded by a mini-boss, and each dropping an **Anima Fragment**.
- [ ] Turning in all 3 at the ring unlocks the Gate for that player (stored in player data, so it survives relogs and saves).

### E1 exit gate
- [ ] Both loaders: enter, explore, `/spawn` home, die and respawn correctly
- [ ] A 0.8.x save loads with guilds, Jewel, Bellwake and schools intact
- [ ] Server TPS ≥ 19.5 with 10 players spread across Edolas (record it in HANDOFF)
- [ ] Report to Evan (AGENTS.md section 7 template)

---

## Phase E2: The Hubs

### E2.1 Builds (structure templates in `data/arcaneguilds/structure/edolas/`)
| Build | Approx. size | Must have |
|---|---|---|
| **Royal City** | 400 × 400 | Circular plan, palace at the centre, **5 walled tiers in a rising spiral**, a needle tower reaching y ~175, lacrima plaza with the giant crystal, E-Land amusement park |
| **Louen** | 200 × 200 | Mining town, open pit, **black market in tunnels under the town** (entrance behind a working shop) |
| **Sycca** | 150 × 150 | Seaside arrival town, tutorial NPCs, well lit and safe |
| **Guild hall** × 5 sites | 60 × 60 | Identical interior at 5 Hollow Woods sites, with a return ring and request board |
| **Extalia** (built now, used in E3) | 250 × 250 island | Cat-kingdom architecture, palace on the peak, plus a **ruined variant** for E4 |

Large builds are split into jigsaw pieces so the structure loader can place them. They're placed at fixed coordinates when the world is created (not random generation), like the Fiore Hub landmarks.

### E2.2 Moving guild hall (`terra/edolas-e2.2-guild-hall`)
- [ ] Every 3 real-time hours the hall "sinks" and "sprouts" at the next of the 5 sites. This is **staff-world logic, not magic**: swap a structure template, then add particles and a rumble sound.
- [ ] Before the swap, players inside are moved with the hall, and the respawn point moves too.
- [ ] A "Guild Sigil" compass item points to the current site.

### E2.3 Lacrima economy (`terra/edolas-e2.3-lacrima`)
| Item / block | How you get it | Used for |
|---|---|---|
| Lacrima Ore (block) | Generates in Lacrima Highlands and under the islands | Mine it for Raw Lacrima |
| Raw Lacrima | Ore drop | The Crusher block turns 1 into 4 Shards |
| Lacrima Shard | Crusher | Charge, fuel, currency |
| Refined Lacrima Core | 9 Shards at the Refinery | Engines, legendary repairs |

- [ ] **Charges:** Edolas items store `charges` and `max_charges` in a data component, shown in the tooltip ("Charge 12/20"). Use one on a Charging Station with Shards to refill it.
- [ ] **Magic Reserves** (saved world data, one value per server):
  - **Using** charged items, engine fuel and X-Balls **drains** it.
  - **Mining Lacrima Ore restores** it.
  - Rates live in `data/arcaneguilds/edolas/reserves.json` so we can tune them without code changes. Starting values: −0.001% per charge spent, −0.004% per engine shard burned, +0.002% per ore mined.
  - Shown as a boss bar in Edolas and on a sign at the Anima Gate.
  - At **0%**, staff get a prompt to run the E4 finale. It never fires automatically.
- [ ] **Black market:** NPC trader stock (X-Balls, forbidden weapons, engine blueprints, overclocked engines), paid in Shards.

**Tests:** JUnit for the reserves math and clamping (0–100%), and for config loading. GameTests: mining an ore raises the reserves, spending a charge lowers them.

### E2.4 Lacrima engines and vehicles (`terra/edolas-e2.4-vehicles`)
In the series, Earth Land vehicles burn the driver's magic through an **SE-plug**. Edolas vehicles have no SE-plug and run on **lacrima converted into fuel** (see LORE.md §6b). Our rule: **no lacrima, no vehicle.**

- [ ] **Lacrima Engine** item: Refined Core + iron blocks + a blueprint bought in Louen. It's fitted into a vehicle entity's engine slot.
- [ ] Engine tiers:
  | Tier | Powers | Fuel per 100 blocks | Speed |
  |---|---|---|---|
  | I Spark | Cart, basic car | 1 Shard | about a horse |
  | II Flame | **Magic Four-Wheel speed car**, river skiff | 2 Shards | 1.5× horse |
  | III Sky | Sky skiff, Royal transport airship (E3) | 4 Shards | flight |
- [ ] Vehicle entities in `common`, with our own models and renderers (low-poly, ink outlines, matching the style guide). Fuel burns per block travelled, and an empty tank stops the vehicle.
- [ ] **Motion sickness:** riders who are Dragon Slayers get nausea, using the existing `MotionSickness` system (canon, and it's already implemented for boats, carts and horses). Cures still work.
- [ ] **Overclocked Engine** (illegal): +25% speed, but it raises Wanted while driven in the Royal City or Royal Plains (E3).
- [ ] **Overworld version:** the same frames with an **SE-plug** instead of an engine, burning the driver's **Mana**. Optional, and Evan decides whether it belongs in the Overworld.

**Tests:** JUnit for fuel use per distance and per tier. GameTests: a vehicle stops at 0 fuel, and a Dragon Slayer rider gets nausea.

### E2.5 Capital Parkour (`terra/edolas-e2.5-parkour`)
- [ ] A course around and up the Royal City with **5 stages**: outer walls → rooftops → E-Land rides → tower spiral → final leap onto a floating isle.
- [ ] Checkpoint pressure plates at each stage. Falling returns you to the last checkpoint.
- [ ] A timer starts at the start pad and stops on the finish isle. Leaderboard (top 10, weekly and all-time) on a board at the start.
- [ ] Rewards: first clear gives 32 Shards and the title **"Wall Runner"**. The weekly #1 gets a cosmetic trail.
- [ ] Movement forms, vehicles, elytra and ender pearls are blocked on the course while a run is active.
- [ ] Royal Army patrols don't path onto the course, so it doubles as an escape route when you're Wanted (E3).
- [ ] Difficulty: stages 1–2 easy, stage 5 hard. Tested by 3 players of different skill, with times recorded in HANDOFF.

### E2 exit gate
- [ ] Economy loop and a full engine fuel cycle done by a playtester with no staff help
- [ ] Reserves rates sanity-checked over a 2-hour session (they shouldn't crash to 0 or sit at 100)
- [ ] Parkour cleared by at least 2 testers
- [ ] **Discovery soft launch:** the Gate opens to everyone who finishes the questline

---

## Phase E3: The Life

### E3.1 Factions and reputation (`terra/edolas-e3.1-factions`)
| Faction | Hub | Gain rep by | Lose rep by | Rewards |
|---|---|---|---|---|
| Royal Army | Royal City barracks | Patrol bounties, turning in contraband | Casting with an X-Ball in the City, helping outlaws | Legion licence, legal vendors |
| Edolas Fairy Tail (outlaw guild) | Moving guild hall | Guild requests, smuggling runs | Turning in members | Black-market discounts, forbidden weapons |
| Exceeds of Extalia | Extalia | Sky quests, delivering lacrima | Mining near Extalia | Wing buff, sky skiff blueprint |

Tiers run Hostile → Unfriendly → Neutral → Friendly → Honoured → Exalted. Royal Army and Edolas Fairy Tail are mutually exclusive above Friendly.

### E3.2 Wanted level (`terra/edolas-e3.2-wanted`)
- [ ] 0–5 stars, shown in the action bar.
- [ ] +1 star for: an active X-Ball in the City, being seen with an illegal item, or an overclocked engine running in the City or Plains.
- [ ] Patrol size grows with stars. At 4+ stars a **Fairy Hunter squad** (elite + Legion riders) hunts you.
- [ ] Decay: −1 star per 10 minutes out of sight. Paying a fine at the black market removes one star.
- [ ] If Royal soldiers kill you while you're Wanted, they **confiscate illegal items only**. You can buy them back in Louen. Every confiscation is logged server-side, to catch duping.

### E3.3 Legendary and illegal items (`terra/edolas-e3.3-items`)
| Item | Type | Source | Power | Catch |
|---|---|---|---|---|
| Sealed Flame Blade | Illegal | Black market | Charged fire strikes | Wanted if seen |
| Air Shatter Cannon | Illegal | Black market | Charged knockback blast | Wanted if seen |
| X-Balls | Illegal | Black market, quests | Restore your magic for 10 min | Wanted if active in the City |
| Overclocked Engine | Illegal | Black market | +25% vehicle speed | Raises Wanted while driven |
| Ten-Form Spear | Legendary | The Fairy Hunter (E4) | Cycles fire/ice, anti-magic and ultimate forms | 3× charge cost |
| Shifting Greatsword | Legendary | The Panther Captain | Reach grows with each combo hit | 2× charge cost |
| Conductor's Baton | Legendary | The Conductor | Pulls or pushes mobs | 2× charge cost |
| Rose Sword | Legendary | The Rose Captain | Softens target armour (a debuff, not terrain) | 2× charge cost |

- [ ] Legendaries are **soulbound**, one of each per player. Their effects hit **mobs only, never terrain** (rule 10).
- [ ] Every item's VFX goes through the shared VFX toolkit with its own palette.

### E3.4 Mobs (`terra/edolas-e3.4-mobs`)
| Mob | Type | Where | Notes |
|---|---|---|---|
| **Legion** | Tameable flying mount | Sky Isles roosts | Tamed with Refined Cores. **Needs no fuel**: the no-engine way to fly |
| Royal Soldier / Lancer / Rifleman | Hostile patrol | Roads, City | Wanted-aware, confiscation on kill |
| Exceed Citizen | Neutral NPC | Extalia | Ambient dialogue |
| Lacrima Mite | Hostile pest | Caves, mines | Drains 1 charge per hit |
| Skyfin Ray | Passive | Under the islands | Its updraft lifts players |
| Drained Husk | Hostile | Mined-out zones | Spawns more as the reserves drop |

All of them use our own models and textures.

### E3.5 Extalia and the sky (`terra/edolas-e3.5-extalia`)
- [ ] Place the Extalia island over the Royal City, with the Lacrima Isle (giant crystal) beside it.
- [ ] The exiled couple's farm isle, with a questline that reveals the Queen's secret.
- [ ] **Royal transport airship**: a multi-seat Tier III vehicle. A scheduled **hijack event**: the airship flies a route, players board it and take the helm.

### E3.6 Edolas counterparts (`terra/edolas-e3.6-counterparts`)
- [ ] The first time a player has spent **1 hour** in Edolas, the game makes their **counterpart NPC**:
  - Skin: the player's skin with a hue-inverted palette (rendered client-side from the player's own skin; nothing stored or uploaded).
  - Trait: the opposite of the player's most-used style (for example a PvP-heavy player gets a "pacifist" counterpart). Traits come from a fixed list in `data/arcaneguilds/edolas/counterpart_traits.json`.
  - Placed at one of about 40 hidden spots.
- [ ] NPC rumours give hints. The questline ends in help-or-fight, and the reward is "<Name>'s Mirror Charm".
- [ ] Counterparts despawn when no player is within 64 blocks, so they don't cost TPS.

### E3.7 The first four bosses (`terra/edolas-e3.7-bosses`)
| Boss | Arena | Mechanic (no terrain changes) | Drop |
|---|---|---|---|
| The Rose Captain | City streets | "Softening" waves: decal rings that give Slowness and Weakness | Rose Sword |
| The Conductor | E-Land | Animates ride entities and minecarts against players | Conductor's Baton |
| The Chief of Staff | Palace | Cancels active buffs and X-Balls in range | Tier III engine blueprint |
| The Panther Captain | Lacrima Isle | Sword reach grows. "Slices" are MeshFx blades with hitboxes that close off parts of the arena for a few seconds | Shifting Greatsword |

### E3.8 First-visit journey
Arrive → find the guild hall → get a charged starter weapon → Louen (mine, black market, X-Balls) → see the Royal City lacrima plaza and get chased → parkour (optional) → tame a Legion → Extalia → counterpart questline. Each step has a quest marker. Target: 2–4 hours.

### E3 exit gate
- [ ] A new player finishes the journey in 2–4 hours
- [ ] Each boss beatable by 3 players with E2 gear
- [ ] Exploit pass on Wanted and confiscation: relogging mid-chase, dropping items on death, duping

---

## Phase E4: The Launch

### E4.1 The Fairy Hunter (`terra/edolas-e4.1-fairy-hunter`)
- [ ] A roaming boss on a Legion. It patrols the sky band and answers 4+ star Wanted.
- [ ] Spear-form phases: fire/ice → anti-magic (X-Balls stop working in range) → ultimate form.
- [ ] Drop: Ten-Form Spear.

### E4.2 Dorma Anim raid (`terra/edolas-e4.2-dorma-anim`)
- [ ] A raid for 10–20 players: first in the palace hangar, then a sky phase on Tier III skiffs and Legions.
- [ ] **Only slayer damage hurts the boss** (E1.3). Other players clear adds, man turrets and refuel the skiffs.
- [ ] Phase 2, **"Black Sky"**: the arena darkens and the boss drains everyone's item charges. Players mine lacrima nodes (special entities, not terrain) to recharge.
- [ ] Weekly lockout. Rewards: cosmetic armour set and the title "Kingslayer".

### E4.3 Launch event: the Anima Rift (`server/edolas-e4.3-anima-rift`)
- [ ] T-10 min: the sky over Magnolia turns green, with a broadcast.
- [ ] T-0: a vortex opens. Everyone in the Magnolia region is lifted and moved to Hollow Woods.
- [ ] Everyone who goes through gets the Gate quest completed and 1 free X-Ball.
- [ ] Rehearse twice on staging with 20+ test clients, and agree a fallback if TPS drops.

### E4.4 Finale: Reverse Anima (`server/edolas-e4.4-finale`)
- [ ] **Trigger:** the Magic Reserves reach 0% (players used magic faster than they mined), or a date Evan picks. Staff confirm before it runs.
- [ ] A broadcast goes out 24 hours ahead, when the reserves reach 5%.
- [ ] **Staff-run world script** (not magic): it swaps the sky islands for **Fallen Isles** crater templates on the mainland, and Extalia for ruined Extalia. Rehearse it on a copy of the live world.
- [ ] Every lacrima item becomes a **"Drained" relic**: it keeps its name and becomes cosmetic.
- [ ] Exceed NPCs move to a new **Exceed Village** in the Overworld, placed outside the Fiore Hub's authored area.
- [ ] Next season: "Rebuilt Edolas", a no-magic rebuild with courier carriages.

### E4 exit gate
- [ ] Raid cleared by a staff group and a player group
- [ ] Launch event rehearsed twice
- [ ] Finale swap tested on a copy of the live world, with a restore procedure written in `server/README.md`

---

## Tests (every sub-step)

- `./gradlew build` green on both loaders, and no loader imports in `common`
- JUnit for every rule: suppression, reserves, fuel, Wanted, reputation, charges
- GameTests (NeoForge) for in-world behaviour: teleports, `/spawn`, casting in Edolas, vehicle fuel, confiscation
- Smoke test on `:fabric:runClient` and `:neoforge:runClient`
- Visual check per AGENTS.md section 5 for anything players see
- 0.8.x save load check

## Risks

| Risk | Mitigation |
|---|---|
| Floating-island noise looks bad or lags | Prototype in E1.1 week 1. Fall back to hand-built island templates |
| Custom sky renderer differs between loaders | Keep it behind a platform interface, with screenshots from both loaders |
| Reserves rates wrong (finale too soon or never) | Rates in JSON, tuned in the E2 playtest, staff confirmation before the finale |
| Counterpart NPCs cost TPS | 1-hour unlock, despawn beyond 64 blocks |
| Confiscation enables duping | Confiscate on death only, log every one, exploit pass in E3 |
| Scope creep into the magic phases | Edolas sub-steps only touch magic through E1.3's hook |

## Changelog
- **v1 (proposal):** 4 phases. Includes `/spawn` return, mining restores the reserves, lacrima engines and vehicles (researched from the series), legendary and illegal items, Capital Parkour.
