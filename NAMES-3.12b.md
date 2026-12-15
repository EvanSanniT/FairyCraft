# Names waiting for Evan — Phase 3 step 3.12b (Playtest follow-ups)

Legend:
- **(C)** Verified Fairy Tail canon spell/form name from `docs/magic/research/fairy-tail-reference.md` or `docs/magic/research/phase3-canon.md` (not already used by another move JSON in `data/arcaneguilds/magic/moves/`).
- **(O)** Original name invented for FairyCraft (needs Evan's OK).

## 1. Movement spells (2 per school × 38 schools = 76 spells, `dodge` key)

Rules:
- Slot outside the 4 spell slots (`"dodge": true`), cast on `dodge` (`Left Alt` by default, `key("dodge", 342)`).
- Rookie move (rank **Level 1**, cooldown ~30 ticks / 1.5 s, low Mana): short 3–4 block dash in the school's visual style with brief shot pass-through (~6 ticks). Zero damage.
- Rank C move (unlocked at **Rank C**, cooldown ~40–60 ticks, moderate Mana): school-specific mobility/evade. Zero damage, never changes terrain.

### Non-Lost Schools (23)

| School ID | School | Level 1 movement spell | Tag | What Level 1 does | Rank C movement spell | Tag | What Rank C does |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `animal_soul` | Animal Soul | Stag Hop | (O) | Agile 3.5-block bounding dash with green-gold paw dust and 6-tick pass-through. | Peregrine Swoop | (O) | Rapid feathered 7-block horizontal dive-glide leaving wind feathers. |
| `beast` | Beast | Beast Pounce | (O) | Feral 3.5-block low lunge with fur-dust burst and 6-tick pass-through. | Feral Vault | (O) | Heavy clawed 6-block spring backward/upward throwing shockwave dust. |
| `card_magic` | Card Magic | Shuffle Step | (O) | Crisp 3.5-block sidestep fluttering glowing cards, 6-tick pass-through. | Trump Card: Slip | (O) | Throws a glowing spatial card and slips 7 blocks through its glyph (`card_conversion` is already an Arsenal item). |
| `celestial_spirit` | Celestial Spirit | Constellation Step | (O) | Gold starlight 3.5-block dash trailing tiny constellations, 6-tick pass-through. | Keyhole Gate | (O) | Opens a miniature celestial keyhole gate and steps 7 blocks out the far side. |
| `demon` | Demon | Demon Skim | (O) | Dark-feather 3.5-block skim dash leaving ink-violet plumes, 6-tick pass-through. | Abyssal Wingburst | (O) | Spectral demon wingbeat rockets 6 blocks clear with crimson-violet embers. |
| `earth` | Earth | Pebble Skim | (O) | Gritty 3.5-block ground-skimming dash kicking up stone pebbles, 6-tick pass-through. | Tectonic Vault | (O) | Slams a visual-only stone wave underfoot to vault 6 blocks back (never changes blocks). |
| `edolas_staves` | Edolas Staves | Staff Pivot | (O) | Rune-ring 3.5-block staff-assisted dash, 6-tick pass-through. | Air Form | (C) | Mystogan canon technique; dissolves briefly into purple Edolas mist and glides 6.5 blocks clear. |
| `fire` | Fire | Flame Sidestep | (O) | Purple-flame 3.5-block dash leaving embers, 6-tick pass-through. | Flare Backdraft | (O) | Ignites a directional purple-flame jet to rocket ~6 blocks out of danger. |
| `gravity_sword` | Gravity Sword | Zero-G Sidestep | (O) | Weightless 3.5-block violet-gravity drift, 6-tick pass-through. | Gravity Shift | (O) | Tilts local gravity to skate-leap 6 blocks lightly through the air. |
| `guns_magic` | Guns Magic | Tactical Roll | (O) | Agile 3.5-block gun-smoke evasive roll/dash, 6-tick pass-through. | Blast Backstep | (O) | Fires a harmless concussive blank downward/forward to vault 6 blocks backward. |
| `heavenly_body` | Heavenly Body | Starlight Skim | (O) | Golden 4-block star-streak dash with starlight motes, 6-tick pass-through. | Comet Veil | (O) | Shoots forward/sideways 6.5 blocks inside a golden meteor tail leaving a brief afterimage. |
| `high_speed` | High Speed | Quickstep | (O) | Snappy 4-block speed-line burst dash, 6-tick pass-through. | Mirage Blitz | (O) | Zips 7.5 blocks across the arena leaving an illusory afterimage behind. |
| `ice_make` | Ice-Make | Frost Slip | (O) | Slick 3.5-block frost-trail skate dash, 6-tick pass-through. | Ice-Make: Floor | (C) | Canon Gray spell (matching B-key travel label); skates 6.5 blocks across a visual-only ice sheet (no blocks placed). |
| `lightning` | Lightning Magic | Spark Sidestep | (O) | Gold-blue crackling 4-block bolt dash, 6-tick pass-through. | Volt Blink | (O) | Zaps instantly 7 blocks along a forked lightning arc (`lightning_body` already in pool). |
| `script_magic` | Dark Écriture | Rune Veil Step | (O) | Violet-rune blur 3.5-block sidestep, 6-tick pass-through. | Dark Écriture: Teleportation | (C) | Canon Freed rune spell; inscribes a quick script glyph to warp 7 blocks away. |
| `seith_magic` | Seith Magic | Puppet Sway | (O) | Eerie 3.5-block doll-tether dodge dash, 6-tick pass-through. | Doll Switch | (O) | Spins out a visual totem decoy while sliding 6 blocks into cover. |
| `sensory_link` | Sensory Link | Sense Thread Step | (O) | Rose-pink link-thread 3.5-block dash, 6-tick pass-through. | Sensory Veil | (O) | Rides a luminous magenta ribbon 6 blocks away in a tight spiral. |
| `solid_script` | Solid Script | Solid Script: Slip | (O) | Writes a quick ink-blue glyph and darts 3.5 blocks, 6-tick pass-through. | Solid Script: Air | (C) | Canon Levy word; conjures buoyant `AIR` lettering to glide-bound 6 blocks cleanly. |
| `sword_magic` | Requip Magic | Parry Step | (O) | Steel-spark 3.5-block swordfighter footwork dash, 6-tick pass-through. | Speed Armor: Evade | (O) | Spectral crimson-steel greaves propel a 6.5-block evasive vault (`Flight Armor` stays on B). |
| `teleport` | Teleport | Phase Step | (O) | Quick 4-block spatial hop with ripple rings, 6-tick pass-through. | Spatial Swap | (O) | Drops an anchor seal and blinks 8 blocks across the space. |
| `titan` | Titan | Heavy Sidestep | (O) | Sturdy 3-block ground-rumble dash, 6-tick pass-through. | Earthshaker Bound | (O) | Powerful giant-strength bound covering 6 blocks without disturbing blocks. |
| `water` | Water | Water Slip | (O) | Fluid 3.5-block splash dash leaving mist rings, 6-tick pass-through. | Water Body | (C) | Canon Juvia technique; turns briefly into surging water to slip 6.5 blocks through threats. |
| `wind` | Wind | Gale Step | (O) | Emerald-white swirling 3.5-block dash, 6-tick pass-through. | Updraft Vault | (O) | Rides a sudden upward-and-away cyclone gust 6 blocks clear. |

### Lost Magic Schools (15)

| School ID | School | Level 1 movement spell | Tag | What Level 1 does | Rank C movement spell | Tag | What Rank C does |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `arc_of_embodiment` | Arc of Embodiment | Phantasm Step | (O) | Pale-gold illusion 3.5-block dash, 6-tick pass-through. | Phantom Wingburst | (O) | Briefly materializes golden-cream wings to dart 6.5 blocks away. |
| `arc_of_time` | Arc of Time | Second Skip | (O) | Clockwork-ring 3.5-block time-skip dash, 6-tick pass-through. | Temporal Slip | (O) | Bends personal time around clock rings to blink-step 7 blocks clear. |
| `crash` | Crash | Fracture Step | (O) | Crimson-grid 3.5-block shockwave sidestep, 6-tick pass-through. | Repulse Vault | (O) | Slams a harmless shock-grid into the air to launch 6 blocks backward. |
| `fire_dragon_slayer` | Fire Dragon Slayer | Cinder Dash | (O) | Roaring crimson-orange 4-block flame dash, 6-tick pass-through. | Flame Jet Propulse | (O) | Dragonfire boots blast the Slayer 7 blocks cleanly across the field. |
| `fire_god_slayer` | Fire God Slayer | Black Ash Step | (O) | Black-flame 4-block sidestep leaving dark embers, 6-tick pass-through. | Soot Tempest Vault | (O) | Erupts dark-flaming exhaust to vault 7 blocks clear. |
| `ice_devil_slayer` | Ice Devil Slayer | Rime Step | (O) | Deep-frost 4-block devil-ice dash, 6-tick pass-through. | Zerochill Skate | (O) | Razor frost-mist burst skates 7 blocks sharply across the arena. |
| `iron_dragon_slayer` | Iron Dragon Slayer | Iron Shunt | (O) | Metallic-spark 3.5-block steel-boots dash, 6-tick pass-through. | Iron Footblade Vault | (O) | Springs off an elongated iron boot-blade 6 blocks backward/clear. |
| `lightning_dragon_slayer` | Lightning Dragon Slayer | Thunder Flicker | (O) | Golden-bolt 4-block dragon-lightning dash, 6-tick pass-through. | Tempest Arc | (O) | Streaks 7.5 blocks along a jagged golden thunder arc. |
| `lightning_god_slayer` | Lightning God Slayer | Black Spark Step | (O) | Black-lightning 4-block god-spark dash, 6-tick pass-through. | Umbral Arc | (O) | Flashes 7 blocks along a black-violet lightning arc. |
| `memory_make` | Memory-Make | Recall Slip | (O) | Amethyst-violet 3.5-block glyph dash, 6-tick pass-through. | Memory Mirror Shift | (O) | Steps cleanly 7 blocks out of a remembered afterimage sigil. |
| `poison_dragon_slayer` | Poison Dragon Slayer | Venom Sway | (O) | Toxic-violet 3.5-block serpentine dodge dash, 6-tick pass-through. | Viper Coil Leap | (O) | Spirals 6 blocks away inside a noxious mist ribbon (no self/ally harm). |
| `shadow_dragon_slayer` | Shadow Dragon Slayer | Shadow Slip | (O) | Ink-shadow 4-block low skim dash, 6-tick pass-through. | Shadow Sink | (O) | Drops briefly into flat floor shadow and surfaces 7.5 blocks away (`Shadow Step` is already in pool). |
| `sky_dragon_slayer` | Sky Dragon Slayer | Breeze Slip | (O) | Pale-sky 3.5-block whirlwind dash, 6-tick pass-through. | Momentary Wind | (C) | Canon Wendy spell; summons an instant gale tunnel to bound 7 blocks clear. |
| `sky_god_slayer` | Sky God Slayer | Dark Squall Step | (O) | Black-wind 4-block god-gale dash, 6-tick pass-through. | Black Gale Glide | (O) | Vortex of black wind carries the Slayer 7 blocks away. |
| `white_dragon_slayer` | White Dragon Slayer | Gleam Step | (O) | Ivory-gold 4-block light dash, 6-tick pass-through. | White Beam Shift | (O) | Streaks 7 blocks along a narrow white laser beam. |

---

## 2. Dark Écriture: Darkness full form (`script_magic`, V key, Prestige I)

Note: `Dark Écriture: Pain`, `Reflection`, `Fear`, and `Wings` already exist in `script_magic`, and `Teleportation` is proposed above as the Rank C movement spell. Remaining canon Freed spells from `fairy-tail-reference.md`: `Darkness`, `Death`, `Destruction`, `Absolute Shadow`.

| Item | Proposed Name | Tag | Role / Effect |
| --- | --- | --- | --- |
| Full Form (`arcaneguilds:dark_ecriture_darkness_full`) | Dark Écriture: Darkness | (C) | Freed's dark winged demon-script form; Prestige I, 6 Mana/s drain, V key, may fly, modest non-Lost silhouette with dark script horns, cloak & bat-script wings. |
| Form Spell 1 (`arcaneguilds:dark_ecriture_death`) | Dark Écriture: Death | (C) | Single-target cutting rune slash with wither/weakness pressure at close-mid range. |
| Form Spell 2 (`arcaneguilds:dark_ecriture_destruction`) | Dark Écriture: Destruction | (C) | AoE erupting dark-script ring blast that shatters targets around the aim point. |
| Form Spell 3 (`arcaneguilds:dark_ecriture_absolute_shadow`) | Dark Écriture: Absolute Shadow | (C) | Spectral dark-knight shell aura reducing incoming damage briefly (shield/aura, no terrain change). |
| Form Spell 4 (`arcaneguilds:dark_ecriture_doom`) | Dark Écriture: Doom | (O) | Sweeping script-sigil lane beam that marks and weakens foes in its path (`Death`/`Destruction`/`Absolute Shadow` use the 3 remaining canon names). |

---

## 3. Heavenly Body full form (`heavenly_body`, V key, Prestige I)

Heavenly Body has no canon full form in Fairy Tail, so the form name is original **(O)** and its 4 spells use verified canon **(C)** Jellal spells not yet in the mod (`Sema`, `Jiu Leixing`, `Abyss Break`, `Bind Snake`).

| Item | Proposed Name | Tag | Role / Effect |
| --- | --- | --- | --- |
| Full Form (`arcaneguilds:astral_body_full`) | Astral Body | (O) | Proposed original form name. Radiant star-mantle & celestial wings; Prestige I, 6 Mana/s drain, V key, may fly, modest non-Lost silhouette with orbital star rings. |
| Form Spell 1 (`arcaneguilds:heavenly_body_jiu_leixing`) | Jiu Leixing | (C) | Nine Lightning Stars: fast fan/barrage of celestial star bolts at single/clustered targets. |
| Form Spell 2 (`arcaneguilds:heavenly_body_sema`) | True Heavenly Body Magic: Sema | (C) | Slow windup massive-AoE falling meteor sphere slam (`delayed_burst`, never breaks blocks). |
| Form Spell 3 (`arcaneguilds:heavenly_body_abyss_break`) | Abyss Break | (C) | Four-element dark-star convergence lane blast (`Abyss Break` verified canon Jellal spell ✓). |
| Form Spell 4 (`arcaneguilds:heavenly_body_bind_snake`) | Bind Snake | (C) | Summons constricting glyph-serpent bands around a foe to bind/pin them in place (`bind`, 1 s). |
