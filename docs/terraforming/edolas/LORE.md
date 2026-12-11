# EDOLAS — Research Bible & Dimension Design Doc

> **FairyCraft note:** §9–§10 were written before we knew FairyCraft is a NeoForge + Fabric mod, so they mention Paper plugins. [`PLAN.md`](PLAN.md) is the version to follow: everything there is built in the mod itself.

> Source world: *Fairy Tail* (Hiro Mashima). Edolas arc = manga ch. 165–199, anime ep. 76–95. Edolas comes back in *Fairy Tail: 100 Years Quest* (Moon Dragon God arc).
>
> **Confidence tags.** Every lore claim is tagged:
> - **[S]** = a search source confirmed it (fan wikis or TV Tropes; links at the bottom).
> - **[M]** = from my knowledge of the series. Probably right, but check it before you build a whole system around it.
> - **[?]** = sources disagree, or I'm unsure.
>
> This research environment blocked direct access to fandom.com, miraheze and TV Tropes, so I worked from search-engine extracts. To verify the [M] items, read the Fairy Tail Wiki pages listed in §12.

---

## 1. The one-paragraph pitch

Edolas is a **parallel world** to Earth Land, the main *Fairy Tail* world [S]. Nearly everyone there is a **counterpart** of someone in Earth Land, often with a **reversed personality** [S]. Magic in Edolas is not inside people. It is a **finite natural resource stored in objects (lacrima)**, and it is running out [S]. To keep his world going, **King Faust** opens **Anima** portals that steal magic, and whole populations, from Earth Land and crystallize them into lacrima [S]. He has **outlawed magic and disbanded every guild** [S]. Floating islands, sky rivers and the cat-angel kingdom of **Extalia** hang in a **lime-green sky with several visible moons and planets** [S]. The arc ends when **Mystogan** runs **Reverse Anima**, which drains every drop of magic out of Edolas. The islands, Extalia included, **fall from the sky**, and Mystogan takes the throne [S].

**Server design hook:** *A world where magic is a scarce, mined, taxed, contraband commodity, under a sky that is literally falling.*

---

## 2. Cosmology & how you get there

| Concept | Details | Tag |
|---|---|---|
| **Parallel world** | Edolas and Earth Land exist side by side. Most people have a counterpart in the other world. | [S] |
| **Anima** | A huge spell or portal that pulls magic, and living beings, from Earth Land into Edolas, where they become lacrima. It looks like a **vortex/hole in the sky**. Magnolia and the whole Fairy Tail guild were swallowed this way. | [S] |
| **Small Anima pockets** | Small rifts that drifted around Earth Land. Lisanna was pulled into one during her "death" and ended up replacing Edolas-Lisanna, who had died falling from a cliff. | [S] |
| **Reverse Anima** | The inverse: it moves organisms and magic **from Edolas to Earth Land**. Mystogan used it to drain all of Edolas's magic. That sent the Earth Land people home and also pulled the Exceeds and the Royal Army captains through. | [S] |
| **Mystogan's role before the arc** | He spent years in Earth Land secretly closing Anima portals. By the time of the arc, only the one over Magnolia was left. | [S] |
| **Elentear (100YQ)** | The "opposite of Edolas": a third world where magic power *overflows*. Faris, the White Mage, comes from there. | [S] |
| **Entering as an Earthlander** | Earth Land mages **cannot use their magic in Edolas**. Their bodies can't produce it in that atmosphere. They need **X-Balls** (small red pills kept in a bottle) to keep generating magic. | [S] |
| **Exception: Dragon Slayers** | Dragon Slayer magic was effective in Edolas, and it was the only thing that could hurt Dorma Anim or break the giant lacrima. | [S] |
| **Exceeds from Edolas** | Exceeds born in Edolas do not have this problem. Happy and Carla kept their Aera (wings) there. | [M] |

### Server translation
- **Entry:** a portal that is a *swirling vortex in the sky*, not a frame on the ground. Example: during a world event, players get "Anima'd" up into Edolas, or they walk into a sky-rift at build height.
- **The magic penalty:** Overworld ("Earth Land") magic, enchantments or class abilities are **disabled** in Edolas unless the player is under an **X-Ball** effect (consumable, timed).
- **Dragon Slayer exception:** if your server has classes, give one class an innate exemption. That makes it the counter to Edolas's anti-magic boss.

---

## 3. Magic economy (the core mechanic)

| Fact | Tag |
|---|---|
| Magic in Edolas lives **in objects, usually lacrima**, not in people's bodies. It can be **imbued into items** to give them a function. | [S] |
| Edolas magic items hold **a fixed amount of magic**, so they have a **limited number of uses** (unlike Earth Land Holder Magic, which runs on the user's own power). | [S] |
| Vehicles run on **lacrima converted into fuel**, with no SE-plug. Natsu Dragion's red **Magic Four-Wheel Vehicle** is lacrima-powered and the fastest car in Edolas. | [S] |
| King Faust **banned the trading of magic**, and many magic merchants went out of business. | [S] |
| Merchants went underground: a **black market hidden beneath the town of Louen**. | [S] |
| **Louen** is a **resource/mining town** where workers dig **magic lacrima reserves**. | [S] (fan wiki) |
| The magic supply is **dwindling**. That is the entire motive for Faust's Anima plan. | [S] |
| Faust put the giant Fairy Tail lacrima on display in the Royal City and held a celebration for the citizens. | [M] |
| His plan for that giant lacrima: **accelerate it and ram it into Extalia**, to merge the two and create "eternal magic" for the kingdom. | [S] |
| The Royal Army planned to turn the **Exceeds themselves into lacrima**. | [S] |

### Server translation: "Lacrima economy"
- **Lacrima ore** generates only in a few deposits (Louen mines, under the floating islands). It is the **only** power source for magic items in the dimension.
- **Every magic item has charges** (durability = stored magic). You refill it by spending lacrima shards at a recharge station.
- **Contraband:** it's legal to own lacrima-charged items, but **trading them in the Royal City** draws Royal Army NPC aggro or a wanted level. Legal trade happens at the **Louen Black Market** (an underground shop hub).
- **Scarcity clock:** an optional server-wide "Ambient Magic %" meter that drops as players drain lacrima, and the community has to manage it. It ties into the Reverse Anima finale (§10).

---

## 4. Geography & locations

### 4.1 Sky & atmosphere
- **Daytime sky: lime-green** [S].
- **Several moons of different colours** and **distant planets visible to the naked eye** [S].
- **Floating islands** hang high above the mainland, with **rivers flowing through the sky** between them. Ambient magic keeps them up [S].
- After Reverse Anima, the islands, Extalia included, **crash to the ground** [S].

### 4.2 Named locations

| Location | What it is | Tag |
|---|---|---|
| **Royal City** (王都) | Capital, in **eastern Edolas**, near Traia. Built on a **circular plane** with the **royal palace in the centre**. Its main tower reaches almost as high as the floating islands. Around the palace, the city rises in a **spiral of walled tiers**, each a little higher than the last. | [S] |
| **E-Land** | An amusement park inside the Royal City. Natsu, Gray and Lucy fought Hughes and Sugarboy there, including a roller coaster that Hughes controlled. | [S] |
| **Royal Palace** | Faust's seat. It holds the prisons/labs where the Dragon Slayers' magic was extracted to power Dorma Anim, and a hangar for Dorma Anim. | [M] |
| **Royal City plaza** | Where the giant Fairy Tail lacrima was displayed before the attempt to ram it into Extalia. | [M] |
| **Louen** | Northeast of Sycca, west of the Royal City. A mining and resource town with the **underground black market**. | [S] |
| **Sycca** | Southeast of Louen. The sea borders it on the west and forest surrounds it. An ordinary town that once hosted guilds. | [S] |
| **Traia** | A city near the Royal City. Little else is known about it. | [S] |
| **Extalia** | The Exceed kingdom. The most prominent floating island, **floating above the capital**. The **Queen's palace stands on the island's highest point**. | [S] |
| **Lacrima island** | A **separate floating island next to Extalia** where the giant Fairy Tail lacrima was moved. Pantherlily tried to stop Gajeel there by slicing off part of the island. | [S] |
| **Lucky & Marl's farm** | A small farm on the outskirts of Extalia, run by the exiled Exceed couple who turn out to be Happy's parents. | [S] |
| **Edolas Fairy Tail guild hall** | Hidden in a **forest outside the capital**. To avoid the Fairy Hunter, the building **sinks into the ground and re-emerges somewhere else, like a plant sprouting**. Levy maintains the machinery. | [S] / Levy [S] |
| **"The Mainland"** | Fan-wiki term for the floating-island belt above the Royal City, with military posts and towns of both Exceeds and humans. | [?] fan wiki |

### 4.3 Suggested dimension map (for builders)

```
                     ☾  ☾  (multiple coloured moons, lime sky)
        ┌──────────────────── SKY LAYER (y 180–300) ─────────────────────┐
        │   EXTALIA (palace on top)   LACRIMA ISLE    small isles+sky rivers│
        │   Lucky&Marl farm (edge)     military outposts                    │
        └──────────────────────────────────────────────────────────────────┘
                          ║ (palace tower reaches up toward isles)
  W ─────────────────────── MAINLAND (y 60–120) ─────────────────────── E
   SEA │ SYCCA (coast, forest) ── LOUEN (mines + black market) ── ROYAL CITY (spiral tiers, E-Land) ── TRAIA
         └ Forest: Edolas Fairy Tail hall (moves!)
        ── UNDERGROUND: lacrima veins, Louen market tunnels
```

---

## 5. Factions

### 5.1 Kingdom of Edolas / Royal Army
- **Head:** King **Faust**, Mystogan's father. Outlawed magic, disbanded the guilds, and runs the Anima program [S].
- **Structure:** numbered **Magic War Divisions**, each led by a Captain [S]. The **Chief of Staff** is Byro [S].
- **Mounts:** **Legions**, huge winged beasts that soldiers ride into combat and use for transport [S].

| Rank / Role | Character | Weapon / ability | Notes | Tag |
|---|---|---|---|---|
| King | **Faust** | Pilots **Dorma Anim**, a dragon-shaped mech built with an anti-magic lacrima (*Wizard Canceler*). Only Dragon Slayer magic can hurt it. Later goes into **Black Sky mode** by absorbing the atmosphere's magic. | Defeated by Natsu, Wendy and Gajeel. Mystogan then takes the throne. | [S] |
| Chief of Staff | **Byro** | Fights with a staff/magic items. In his fight with Lucy he calls her Celestial magic "incomprehensible" because it "produces something from nothing". | Fiercely loyal to Faust. Scolded Knightwalker for failing to wipe out Fairy Tail. | [S] |
| Captain, 1st Div. | **Pantherlily** | An oversized sword (**Bustermarm**) that changes size. | An Exceed who served Extalia's army, then joined the human army. Exiled from Extalia for saving young Mystogan. Large, humanoid, panther-like. Goes to Earth Land and partners with Gajeel. | [S] |
| Captain, 2nd Div. | **Erza Knightwalker**, "Fairy Hunter" | **Ten Commandments** spear, which takes 10 forms. Confirmed forms: **Blue Crimson** (splits into fire and ice), **Rune Save** (cuts through magic), and **Saint Spear Ravelt**, the strongest, "able to shake the world with one strike". Ravelt broke against Erza Scarlet's Armadura Fairy. | Sadistic. She's said to have killed about half of Edolas Fairy Tail on her hunts. Rides a Legion. Lost to Erza Scarlet (ep. 92). | [S]; division number [M] |
| Captain, 3rd Div. | **Hughes** | **Command Tact**, a wand that controls almost anything around him (water, roller coasters, objects). | Fought at E-Land. Dropped a hoisted ship on Natsu, Gray and Lucy. | [S] |
| Captain, 4th Div. | **Sugarboy** | **Rosa Espada**, a sword that **softens anything it touches** and makes it limp. | Flamboyant. | [S] |
| Aide to Byro | **Coco** | Very fast runner. | **Rides a Legion.** Defects to help Fairy Tail because she loves her friends more than "eternal magic". Faust injures her legs with his staff. | [S]; speed [M] |
| Prince | **Mystogan** (Edolas Jellal) | Several **magic staffs** (illusion, sleep and others). | Closes the Anima portals, runs Reverse Anima, becomes king. | [S] |

### 5.2 Edolas Fairy Tail (outlaw guild)
- After the ban, it is **the last remaining magic guild**, which makes it a **"Dark Guild"** by law [S].
- Constantly hunted by **Knightwalker** [S].
- Members use **forbidden magic weapons and items**. Earth Landers borrowed these too, for example the **Sealed Flame Blade** (Natsu) and the **Air Shatter Cannon** (Wendy) [S].
- Afterwards the guild hall was reportedly mounted on a huge carriage and wheeled into the Royal City to help rebuild. One source also says they became a **courier guild using carriages** once magic was gone [S/?].

**Counterpart roster** (rule of thumb: **personalities are inverted**. Mirajane is the noted exception) [S]:

| Edolas counterpart | Inversion | Tag |
|---|---|---|
| **Natsu Dragion** | Speed-demon driver of a lacrima-powered four-wheel car. Arrogant at the wheel, timid and polite out of it. Earth Natsu gets motion sick. | [S]; timid-off-wheel [M] |
| **Lucy Ashley** | Vulgar, aggressive, actually cares a lot (tsundere). A feared member. Uses a whip. | [S]; whip [M] |
| **Gray Surge** | Bundles up in heavy layers. Moons over Juvia. | [S] |
| **Juvia** | Cold and stoic toward Gray. | [S] |
| **Levy** | Calm. Maintains the guild's moving-building machinery. | [S] |
| **Wendy** | A grown, mature, confident young woman. Earth Wendy is a shy child. | [S] |
| **Erza** | Not in the guild. She is **Knightwalker**, their hunter. | [S] |
| **Mirajane** | Same kind personality. The exception. | [S] |
| **Lisanna** | Edolas-Lisanna died. Earth Lisanna had been living in her place, and the Edolas Strauss siblings accepted her as their own. | [S] |
| **Gajeel** | Helped stage a distraction so Earth Gajeel could get to the lacrima. A friendlier, bookish type. | [S]; bookish [M] |
| **Elfman** | Timid, not "manly". | [M] |
| **Cana** | Prim, proper, wears a lot of clothes. Earth Cana is a heavy drinker in a bikini top. | [M] |
| **Jet & Droy** | Reportedly the strong ones in the guild. | [M] |
| **Laxus, Wakaba, Macao, Makarov** | Various inversions. Verify on the wiki before assigning NPC personalities. | [?] |

### 5.3 Exceeds & Extalia
| Fact | Tag |
|---|---|
| Cat-like people who fly with **Aera** (white feathered wings). | [S] |
| They see themselves as **angels**, above humans, and rule humans as divinities. Queen **Shagotte** is regarded as the **God of Edolas**. | [S] |
| Shagotte was chosen for **precognition**, foreseeing human deaths. The elders used her visions to make humans believe the Exceeds could "decide" who died. | [S] |
| She foresaw **Extalia's destruction**, so she sent **~100 Exceed eggs** to Earth Land to evacuate them. They were told it was a mission to kill Dragon Slayers. | [S] |
| **Carla** is Shagotte's daughter [M], sent as one of those eggs. **Happy** is the son of **Lucky & Marl**, who opposed the plan and were exiled to a farm. | [S]/[M] |
| **Nadi** is Minister of State, loyal and secretive, with a habit of shaking his arms. | [S] |
| Other named Exceeds include **Gogotora**. | [S] |
| After Extalia falls, the Exceeds move to **Earth Land** and found an **Exceed Village in a forest in Fiore**, then search for the 100 children. | [S] |

### 5.4 Fauna
- **Legion**: massive flying monsters used as mounts and in battle [S]. Ridden by Knightwalker and Coco, and briefly by the Earth Landers. The anime added a joke about Natsu getting motion sick on one [S].
- **Exceeds**, as above.
- Beyond these, canon has almost **no Edolas bestiary**. Winged fish and antlered pigs belong to Earth Land [S]. **You have creative freedom here.** Suggestions are in §9.

---

## 6. Key items, weapons & tech (build list)

| Item | Function in canon | Suggested server mechanic | Tag |
|---|---|---|---|
| **X-Balls** | Red pill that lets Earth Land mages produce magic in Edolas. | Timed consumable buff that unlocks Overworld abilities in the dimension. Rare drop or black-market purchase. | [S] |
| **Lacrima** | Stored magic. The world's only power source. | Ore → shards → charge currency. | [S] |
| **Magic Four-Wheel Vehicle** | Natsu Dragion's lacrima car (red, flame pattern). | Rideable vehicle that burns lacrima per block travelled. | [S] |
| **Sealed Flame Blade** | Fire sword in item form. | Charged sword, X uses of a fire attack. | [S] |
| **Air Shatter Cannon** | Wind/air cannon. | Knockback launcher. | [S] |
| **Ten Commandments** | Spear with 10 forms. | Boss weapon or legendary item. Right-click cycles forms (fire/ice, anti-magic, ultimate). | [S] |
| **Command Tact** | Telekinetic control of surroundings. | Hughes boss mechanic: animates blocks, minecarts or rides. | [S] |
| **Rosa Espada** | Softens anything. | Debuff: turns terrain to "jelly" (slime blocks) and weakens armour. | [S] |
| **Bustermarm** | Size-changing sword. | Pantherlily mini-boss: reach grows over the fight. | [S] |
| **Dorma Anim** | Anti-magic dragon mech. Only Dragon Slayers hurt it. Gains **Black Sky mode**. | Raid boss. Immune to normal magic, phase 2 at low HP. | [S] |
| **Anima / Reverse Anima** | World-scale magic transfer. | Portal mechanic, plus the season-finale world event. | [S] |
| **Mystogan's staffs** | Several staffs (sleep, illusion and more). | NPC quest-giver kit. | [S]/[M] |

---

## 6b. Vehicles in Fairy Tail (research added v2)

| Vehicle | World | How it works in the series | Tag |
|---|---|---|---|
| **Magical Vehicles (Magic Four-Wheel)** | Earth Land | Powered by an **SE-plug** (Self-Energy plug) that wraps around the driver's wrist and turns their magic into fuel. Driving faster burns more magic. Much faster than horse carriages. | [S] |
| **Magic Four-Wheel Vehicle (Edolas)** | Edolas | **No SE-plug**: runs on **lacrima converted into fuel** (until Edolas was drained). Natsu Dragion's is red and triangular with flame patterns, the fastest in Edolas, and it outran the royal guards. | [S] |
| **Royal Army transport airships** | Edolas | The most notable Edolas airships. Natsu's group planned to sneak onto or hijack one to reach the Royal City. The plan failed, and Edolas Natsu rescued them in his car. | [S] |
| **Legions** | Edolas | Huge flying beasts used for transport and in combat. | [S] |
| **Dorma Anim** | Edolas | The king's dragon-shaped war machine, built with anti-magic lacrima. | [S] |
| **Moving guild hall** | Edolas | Edolas Fairy Tail's hall sinks into the ground and re-emerges elsewhere. Later it was put on a giant carriage and moved into the Royal City. | [S] |
| **Christina (Magic Bomber)** | Earth Land | Blue Pegasus's Pegasus-shaped airship, with *Assault Pegasus* cannons firing 120 mm rounds. Shot down by the Oración Seis, then used against Nirvana. | [S] |
| **Grimoire Heart airship** | Earth Land | A dark guild's flying headquarters: a central hull with two long sections, and Hades' throne room inside. | [S] |
| **Magic trains / carriages** | Earth Land | Ordinary transport, famous for Natsu's motion sickness. | [M] |

**Server takeaway:** the same vehicle frames work in both worlds, with different fuel. In the main world an SE-plug burns the player's magic. In Edolas a **lacrima engine** burns shards, and no lacrima means no vehicle. Sources: [Magical Vehicles](https://fairytail.fandom.com/wiki/Magical_Vehicles), [Natsu Dragion](https://fairytail.fandom.com/wiki/Natsu_Dragion), [Christina](https://fairytail.miraheze.org/wiki/Magic_Bomber:_Christina), [Grimoire Heart Airship](https://fairytail.fandom.com/wiki/Grimoire_Heart_Airship).

---

## 7. Plot timeline (quest-line skeleton)

1. **Mystogan's farewell / Anima opens over Magnolia.** The guild and the whole town are absorbed. Only Natsu, Wendy, Happy and Carla escape [S].
2. **Crossing.** Carla and Happy fly the Dragon Slayers into Edolas. Carla learns her "mission" programming [S]/[M].
3. **Edolas Fairy Tail.** They find the counterpart guild and its inverted personalities. Knightwalker attacks, and the guild hall burrows away [S].
4. **Louen / Sycca.** They try to get magic items and run into the anti-magic laws. X-Balls come from Mystogan's network/Gajeel [M]. The Earth Landers fight with Edolas weapons [S].
5. **Royal City.** The giant Fairy Tail lacrima sits on display. The Dragon Slayers are captured, and their magic is extracted for Dorma Anim [S]/[M].
6. **Extalia.** Happy and Carla go up to the Exceed kingdom. The "angels" are revealed as frauds and the queen's prophecy is exposed. They meet Lucky & Marl and learn the truth [S].
7. **E-Land battles.** Natsu, Gray and Lucy fight Hughes, Sugarboy and Byro [S].
8. **Lacrima Island.** The Royal Army tries to ram the giant lacrima into Extalia. Gajeel fights Pantherlily [S]. Earth Land guild members get freed [M].
9. **Erza vs Erza.** Scarlet beats Knightwalker [S].
10. **Mystogan returns.** Reverse Anima begins. Faust pilots **Dorma Anim** (then Black Sky mode) against Natsu, Wendy and Gajeel [S].
11. **The Fall.** Edolas loses all its magic. The islands and Extalia fall. Exceeds, Pantherlily and the Earth Landers go to Earth Land. Lisanna comes home [S].
12. **Coronation.** Mystogan stages a "villain" act to unite the people against him, then becomes king [S]/[M].
13. **Nine years later (100YQ).** Edolas is rebuilt without magic under Mystogan. Edolas Fairy Tail is still around. Then Selene, the Moon Dragon God, arrives and throws everyone into Elentear [S].

---

## 8. Visual style guide (for builders / texture artists)

- **Sky:** lime / yellow-green by day [S]. Pick a darker teal-green for night so the moons stand out.
- **Moons:** several, in different colours [S]. Pair a large pale one with smaller coloured ones (pink, blue, amber).
- **Islands:** jagged undersides, waterfalls pouring off the edges, sky rivers arcing between islands [S].
- **Royal City:** concentric walled rings rising in a spiral to a needle tower; a carnival park (E-Land) on one tier [S].
- **Extalia:** soft, rounded, whimsical shapes; a cat-ear motif on rooftops; gardens; the palace at the summit [S] for placement, [M] for the motifs.
- **Tech look:** lacrima crystals mounted in machinery, cars and lamps, a clean "magitech" style rather than steampunk [M].
- **Edolas Fairy Tail hall:** organic, plant-like; it **burrows and sprouts** from the forest floor [S].
- **Edolas fashion:** inverted wardrobes (Gray bundled up, Lucy in leather).

---

## 9. Dimension design proposal

> I assumed a **Minecraft** server (you said "dimension"). The lore sections are platform-agnostic, so this still applies if it's a Discord RP or another game.

### 9.1 Dimension technicals (Minecraft datapack + resource pack)
- **`dimension_type`**: `has_skylight: true`, `natural: false` (beds explode or don't work, which fits "magic doesn't work right here"), `ambient_light: 0.1`, `bed_works: false`, `respawn_anchor_works: false`, `piglin_safe: true`.
- **Biome `effects`**: `sky_color` ≈ `#B5E853` (lime), `fog_color` ≈ `#D8F2A0`, `water_color` ≈ `#4FD6C8`, `water_fog_color` ≈ `#2A8F86`, `grass_color` ≈ `#7FD14B`, `foliage_color` ≈ `#5FB83A`.
- **Multiple moons:** vanilla can't do this with biome settings. Use a **resource pack retexture of `moon_phases.png`** (one large moon plus painted secondary moons) and/or a **shader pack**. Static moon and planet sprites placed as decorations on very high, invisible "sky-domes" also work.
- **Terrain:** a custom `noise_settings`. Two strategies:
  1. **Layered:** a normal-ish mainland (y 40–120), plus a **floating-island band** (y 180–280) built with an End-style `floating_islands` density function or a 3D-noise "shelf".
  2. **Hand-built hubs:** procedural wilds, with **Royal City, Extalia, Louen and the guild hall pasted in as structures** (jigsaw/structure templates or WorldEdit schematics at fixed coordinates).
- **Sky rivers:** water streams on the islands with waterfalls off the edges. Use client-side particle "mist" emitters for flair.

### 9.2 Biomes
| Biome | Feel | Key features |
|---|---|---|
| **Lacrima Highlands** (Louen) | Rocky, mined-out | Exposed **lacrima ore** veins (custom-textured amethyst/glowstone variant), mine-shaft structures |
| **Sycca Coast** | Seaside forest | Fishing village, sea to the west |
| **Hollow Woods** | Dense, eerie forest | Where the **Fairy Tail guild hall** spawns or relocates |
| **Royal Plains** | Farmland | Patrol roads to the capital |
| **Sky Isles** | Floating islands | Sky rivers, Legion roosts, outposts |
| **Extalia** | Pastel, whimsical | Cat kingdom, palace summit |
| **Fallen Isles** *(post-event)* | Craters, debris | Unlocked after the Reverse Anima event (§10) |

### 9.3 Mobs (original designs to fill the thin canon bestiary)
- **Legion** (canon): rideable winged sky-beast. Wild ones roost on the islands. Tamed ones are the main way to fly in the dimension. ModelEngine/MythicMobs, or a reskinned phantom/ender-dragon model.
- **Royal Army Soldier / Lancer / Rifleman**: patrol NPCs that confiscate magic items and raise your **Wanted** level.
- **Exceed citizens**: neutral NPCs in Extalia. Snobbish before the event, refugees after.
- *Original:* **Lacrima Mites** (cave pests that eat stored charges), **Skyfin Rays** (gliding fauna under the islands), **Drained Husks** (golems left behind where magic has been extracted).

### 9.4 Systems
1. **No native magic.** Overworld enchants and abilities are suppressed in Edolas (attribute modifiers or plugin checks). Lift it with **X-Ball** buffs.
2. **Charged items.** Every Edolas weapon or tool has lacrima charges. Recharge at stations.
3. **Contraband and Wanted.** Using or trading magic items in the Royal City raises Wanted. Royal Army hunting parties led by a "Fairy Hunter" elite spawn on players with high Wanted.
4. **Counterparts** ⭐: when a player first enters, generate their **Edolas counterpart** NPC with an inverted trait ("bold" ↔ "timid", their main class ↔ its opposite, an inverted skin palette). Hide them somewhere in the world as a quest NPC. This is the most "Edolas" feature you can build.
5. **The moving guild hall.** The outlaw-guild hub (player safe zone, black-market vendors, quest board) **relocates on a timer** to one of N forest locations. A "sinks into the ground, sprouts elsewhere" animation, done with WorldEdit schematics plus particles.
6. **Faction rep.** Royal Army vs. Edolas Fairy Tail vs. Exceeds. Each has its own vendors and quest chains.

### 9.5 Bosses (one per tier)
| Boss | Location | Gimmick |
|---|---|---|
| **The Rose Captain** (Sugarboy-type) | Royal City streets | Softens the arena floor into slime |
| **The Conductor** (Hughes-type) | E-Land park | Controls rides, minecarts and water against players |
| **The Chief of Staff** (Byro-type) | Palace | Neutralizes or steals player buffs |
| **The Panther Captain** (Pantherlily-type) | Lacrima Isle | Sword reach grows. Slices off chunks of the island arena |
| **The Fairy Hunter** (Knightwalker-type) | Roaming, on a Legion | Spear-form rotation: fire/ice → anti-magic → ultimate |
| **Dorma Anim** (raid) | Palace hangar → sky | Immune to magic. Only the "Dragon Slayer" damage type hurts it. Phase 2 **Black Sky**: drains ambient magic and buffs itself |

> **IP note:** for a private or community server, canon names are common fan practice. If the server is monetized or public-facing, the "-type" generic boss names above are safer than canon names, art and logos.

---

## 10. Signature world event: **"Reverse Anima"** (season finale)

The whole dimension is built around scarcity, so make the ending of the arc into a live event:
1. During the season the **Ambient Magic meter** (§3) drains as the server mines lacrima.
2. At 0%, or on a scheduled date, **Reverse Anima** fires. The sky vortex reverses, and players get a cinematic.
3. **Floating islands fall.** Swap pre-built "fallen" versions of the islands into the mainland as impact craters (Fallen Isles biome). Extalia lands as a ruin.
4. All lacrima items in the dimension **lose their charge permanently**. Players can convert them into commemorative "Drained" relics.
5. **Post-event Edolas:** a no-magic, rebuilding-kingdom season with mechanical and courier gameplay (the Fairy Tail courier carriages), led by the new king. Exceed NPCs move to an **Exceed Village** in your Overworld.
6. Optional **sequel hook:** a third world where magic *overflows* (100YQ's Elentear idea) as the next dimension.

---

## 11. Open questions for the team
1. **Platform:** vanilla datapack, Paper with plugins (MythicMobs/ModelEngine), or modded (Forge/Fabric)? That decides how far §9 can go.
2. **Canon or original:** play through the canon story (§7), or set it *after* the arc / in a new era with original characters?
3. **Is the Reverse Anima event permanent** (season reset) or does it loop?
4. **Overworld link:** does the Overworld play the role of "Earth Land" (so Exceed migration and Anima abductions cross over)?

---

## 12. Sources
Lore extracts from web searches (fan wikis and TV Tropes; treat them as secondary):
- [Fairy Tail Wiki – Edolas](https://fairytail.fandom.com/wiki/Edolas) · [Miraheze mirror](https://fairytail.miraheze.org/wiki/Edolas)
- [Fairy Tail Wiki – Royal City](https://fairytail.fandom.com/wiki/Royal_City) · [Extalia](https://fairytail.fandom.com/wiki/Extalia) · [Louen](https://fairytail.fandom.com/wiki/Louen) · [Sycca](https://fairytail.fandom.com/wiki/Sycca)
- [Fairy Tail Wiki – Edolas Items](https://fairytail.fandom.com/wiki/Edolas_Items) · [X-Balls](https://fairytail.miraheze.org/wiki/X-Balls) · [Ten Commandments](https://fairytail.fandom.com/wiki/Magic_Spear:_Ten_Commandments)
- [Fairy Tail (Edolas) guild](https://fairytail.fandom.com/wiki/Fairy_Tail_(Edolas)) · [Exceed](https://fairytail.miraheze.org/wiki/Exceed) · [Faust](https://fairytail.fandom.com/wiki/Faust)
- [Byro](https://fairytail.fandom.com/wiki/Byro) · [Sugarboy](https://fairytail.fandom.com/wiki/Sugarboy) · [Hughes](https://fairytail.miraheze.org/wiki/Hughes) · [Pantherlily](https://fairytail.fandom.com/ms/wiki/Pantherlily) · [Cana (Edolas)](https://fairytail.fandom.com/wiki/Cana_(Edolas))
- [Moon (multiple moons)](https://fairytail.fandom.com/wiki/Moon) · [Moon Dragon God arc (100YQ)](https://fairytail.fandom.com/wiki/Moon_Dragon_God_arc)
- [TV Tropes – Edolas Arc recap](https://tvtropes.org/pmwiki/pmwiki.php/Recap/FairyTailEdolasArc) · [TV Tropes – Edolas characters](https://tvtropes.org/pmwiki/pmwiki.php/Characters/FairyTailEdolas)
- [Wikipedia – Fairy Tail season 3](https://en.wikipedia.org/wiki/Fairy_Tail_season_3) · [Fairy Tail: 100 Years Quest](https://en.wikipedia.org/wiki/Fairy_Tail:_100_Years_Quest)
- [CBR – Guide to Exceeds](https://www.cbr.com/fairy-tail-guide-exceeds-magic-cats-edolas/) · [Sportskeeda – 100YQ ep. 19](https://sportskeeda.com/anime/fairy-tail-100-years-quest-episode-19-tension-mounts-faris-teleports-100-years-quest-team-edolas)
