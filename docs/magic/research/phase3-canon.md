# Phase 3 canon research (R1 to R5)

Research for [phase-3-plan.md](../phase-3-plan.md). Claude wrote this in December 2026. Names come from the Fairy Tail Wiki character pages, checked in December 2026 where marked ✓. Unmarked names come from [fairy-tail-reference.md](fairy-tail-reference.md), and anything marked *(check)* is uncertain. **Original** means canon:false: the name is invented and needs Evan's OK before it ships, like every original move (magic-design rule).

Rules that shape every table below:
- Starters are canon only: 1 single-target move plus 1 AoE or defensive move, cooldown at most 20 ticks, rookie numbers (KitRules).
- Power order: iconic canon moves sit late and strong, and originals are not all stronger than canon.
- Variety: not every Slayer starts with a Roar, and not every defensive move is a wall.
- No terrain changes. Crash breaks magic shapes (walls, shields), never blocks.

## R1. Lost Magic move lists

Columns: **S** = starter, **P** = Phase 3 pool move (2 per magic, like every other school today), **L** = late move for the Phase 4 pool (listed so ids stay stable). Behavior = an existing behavior id from `KnownBehaviors` (`strike, cone, lane, projectile, hitscan, burst, rain, delayed_burst, wall, shield, aura, form, bind, dash, blink, summon, finisher`).

### Dragon Slayers (Caster path, `lost_magic: true`)

| Magic (id) | Role | Element | S1 single-target | S2 AoE / defensive | P pool | L late / iconic |
| --- | --- | --- | --- | --- | --- | --- |
| Fire Dragon Slayer (`fire_dragon_slayer`) | attacker | fire | ✓ Fire Dragon's Iron Fist (strike, burn 2 s) | ✓ Fire Dragon's Roar (cone) | ✓ Fire Dragon's Wing Attack (lane), ✓ Fire Dragon's Claw (dash kick) | ✓ Brilliant Flame (delayed_burst), ✓ Sword Horn, ✓ Crimson Lotus: Exploding Flame Blade (finisher) |
| Iron Dragon Slayer (`iron_dragon_slayer`) | tank | iron (new) | ✓ Iron Dragon's Club (lane, long thin reach) | ✓ Iron Dragon's Scales (aura: -25% damage taken 3 s) | ✓ Iron Dragon's Roar (cone), ✓ Iron Dragon's Sword (strike) | ✓ Iron Dragon's Lance: Demon Logs (rain), ✓ Karma Demon: Iron God Sword (finisher) |
| Sky Dragon Slayer (`sky_dragon_slayer`) | support | wind | ✓ Sky Dragon's Claw (strike, knockback) | ✓ Sky Dragon's Wing Attack (burst, pushes out) | ✓ Troia (aura: heal 4 + cures motion sickness), ✓ Vernier (aura on self + allies in 6 blocks: +20% speed 6 s) | ✓ Arms (ally damage buff), ✓ Sky Dragon's Roar (cone), ✓ Shattering Light: Sky Drill (bind) |
| Lightning Dragon Slayer (`lightning_dragon_slayer`) | attacker | lightning | ✓ Raging Bolt (hitscan from above) | ✓ Lightning Dragon's Roar (cone, 0.5 s stun) | ✓ Lightning Dragon's Jaw (strike), ✓ Lightning Dragon's Breakdown Fist (strike, armour pierce) | ✓ Lightning Dragon's Heavenward Halberd (projectile), ✓ Roaring Thunder (finisher) |
| White Dragon Slayer (`white_dragon_slayer`) | attacker | light | ✓ White Dragon's Claw (strike, Stigma mark: +15% damage from you 4 s) | ✓ Holy Ray (rain) | ✓ White Dragon's Roar (lane laser), ✓ Holy Nova (burst) | ✓ White Drive (aura power-up, see R2), ✓ Holy Breath (cone) |
| Shadow Dragon Slayer (`shadow_dragon_slayer`) | speed | dark | ✓ Shadow Dragon's Slash (dash strike) | ✓ Shadow Dragon's Roar (cone) | ✓ Waxwing Flash (bind), shadow dive *(check name; original "Shadow Step" if none)* (blink) | ✓ Shadow Drive (power-up, R2) |
| Poison Dragon Slayer (`poison_dragon_slayer`) | control | poison (new) | ✓ Poison Dragon's Twin Fang (strike, poison 4 s) | ✓ Poison Dragon's Roar (cone, poison cloud 3 s) | Poison Dragon's Scale *(check)* (lane), Poison Mist **original** (burst, slow) | Sound Dragon's Roar is Cobra's *other* magic: leave out |

### Devil and God Slayers

| Magic (id) | Role | Element | S1 | S2 | P pool | L late |
| --- | --- | --- | --- | --- | --- | --- |
| Ice Devil Slayer (`ice_devil_slayer`) | attacker | ice | ✓ Ice Devil's Zeroth Long Sword (strike) | ✓ Ice Devil's Rage (cone, slow) | ✓ Ice Devil's Zeroth Destruction Fist (strike), ✓ Glittering Ice *(check effect)* (burst) | ✓ Ice Devil's Zeroth Destruction Bow (projectile, very long), ✓ I Will Stop You (bind) |
| Sky God Slayer (`sky_god_slayer`) | support | wind | ✓ Heavenly God's Boreas (lane, black wind) | ✓ Sky God's Bellow (cone) | ✓ Heavenly God's Dance (burst), God Slayer Heal **original name** (aura, heal allies 6) | Sky God Slayer Secret Art *(check exact name)* (finisher) |
| Fire God Slayer (`fire_god_slayer`) | attacker | fire | ✓ Fire God's Supper (strike: black-flame jaws trap one foe 1 s) | ✓ Fire God's Bellow (cone) | ✓ Fire God's Kagutsuchi (burst around you), Fire God's Scythe *(check: wiki calls it unnamed)* (strike) | Fire God's Explosive Flame *(check)* (projectile) |
| Lightning God Slayer (`lightning_god_slayer`) | tank | lightning | ✓ 120 mm Black Lightning Cannon (lane) | ✓ Lightning God's Bellow (cone) | Black Lightning Ball **original** (projectile), Lightning God's Armour **original** (aura, -20% taken) | *(check Orga's later spells)* |

Claude's open note: Evan asked to look at Lightning God as Tank. Orga's canon kit is all cannons, so Attacker fits canon better; Tank keeps the Lost roster balanced (Iron is the only other tank). Plan keeps Tank unless Evan says otherwise.

### Other Lost Magic

| Magic (id) | Role | Element | S1 | S2 | P pool | L late |
| --- | --- | --- | --- | --- | --- | --- |
| Crash (`crash`) | attacker | arcane | ✓ Crash (strike; breaks the target's magic shield or wall instantly) | Crash Wave **original** (burst, breaks magic shapes in 4 blocks; never blocks) | Crash Fist **original** (dash strike), Shatter Line **original** (lane) | Disassembly is Gildarts's *other* magic: leave out |
| Memory-Make (`memory_make`) | control | arcane | ✓ Memory-Make: Night of Falling Stars (rain) as S2 AoE; S1 = Memory Copy **original** (strike that, for 10 s, lets your next cast repeat the last enemy move that hit you at 70%) | see S1 | ✓ Memory-Make: Burning Earth Dance (burst, fire), ✓ Memory-Make: Frozen Earth Rendition (lane, ice) | Memory-Make: Absolute Memory **original** (finisher) |
| Arc of Time (`arc_of_time`) | support | time (new) | ✓ Flash Forward (projectile orbs that land 1 s later, delayed_burst) | ✓ Restore (aura: an ally within 8 blocks regains the health lost in the last 3 s) | ✓ Luminous Minutes (bind: slows target 50% 3 s), ✓ Second Origin Release (aura on allies in 8 blocks: +50% Mana regen and -1 cost for 20 s; cooldown 90 s) | ✓ Infinite Sphere, ✓ Parallel Worlds, ✓ Last Ages (finisher; never rewinds the world) |
| Arc of Embodiment (`arc_of_embodiment`) | control | arcane | ✓ Belcusas the Golden Arm (strike, big reach) | ✓ Tower of Dingir (wall: a ring of pillars around you, magic shapes only) | Embodied Beast **original** (summon, 8 s), Iron Maiden **original** (bind) | *(check Rustyrose's other spells)* |

Second Origin Release is an Arc of Time pool move (Evan, Dec 10): **not** a power-up every mage gets.

### Dragons and other teachers (names)

| Element | Canon dragon | Use |
| --- | --- | --- |
| Fire | Igneel | Fire dragon teacher |
| Iron | Metalicana | Iron dragon teacher |
| Sky | Grandeeney | Sky dragon teacher |
| White | Weisslogia | White dragon teacher |
| Shadow | Skiadrum | Shadow dragon teacher |
| Lightning | none (Laxus used a lacrima) | Original dragon, name needs Evan's OK; placeholder "Lightning Dragon" |
| Poison | none (Cobra used a lacrima) | Original dragon, name needs Evan's OK; placeholder "Poison Dragon" |

Recommendation: use generic in-world titles ("Fire Dragon", "Iron Dragon") on the mob and keep canon names only in Ledger lore text, so many fire dragons can exist on a server without five "Igneel"s.

## R2. Power-ups on the H key

| Power-up (id) | Who | Canon | Effect (first pass) | Unlock |
| --- | --- | --- | --- | --- |
| Dragon Force (`dragon_force`) | any Dragon Slayer | ✓ | +30% damage, +20% speed, Roar range +50%, scale overlay | Rank S (level 85); 3rd gen also at rank A |
| White Drive / Shadow Drive (`white_drive`, `shadow_drive`) | White / Shadow Slayer | ✓ | +15% damage, light or shadow trail | Rank B |
| Devil Slayer markings (`demonization`) | Ice Devil Slayer | ✓ wiki calls it Demonization | +30% damage vs demons tag, ice slows twice as long | Rank S |
| God Slayer black flame/wind state | God Slayers (Sky, Lightning, Fire) | *(original "God's Wrath", Evan approved Dec 13)* | +25% damage, attacks ignore 20% defence | Rank S |
| Lightning Flame Dragon Mode (`lightning_flame_mode`) | Fire Slayer | ✓ | +15% damage, fire hits arc to one other enemy within 6 blocks for 40% of the hit | Eat a Lightning Slayer's attack (hit by a Lightning Dragon/God Slayer move from another player or mob) |
| Iron Shadow Dragon Mode (`iron_shadow_mode`) | Iron Slayer | ✓ | +15% damage, iron lanes and projectiles pierce, B dives up to 6 blocks for 8 Mana with a 1 s cooldown | Eat a Shadow Slayer's attack |
| White Shadow Dragon Mode (`white_shadow_mode`) | Shadow Slayer | ✓ | +10% damage, shadow spells count as both dark and light | Eat a White Slayer's attack |
| Fire Dragon King Mode (`fire_dragon_king_mode`) | Fire Slayer | ✓ | Phase 4: needs Igneel story; data only, locked | Phase 4 quest |

Power-ups stay active while Mana lasts. H can end them early. Equip one in the Forms tab. The shared 90 s cooldown begins when the power-up ends. Dual modes keep their unlock once earned.

## R3. Items per magic (counts decided by Evan, Dec 10)

Rarity spell rule: Common and Uncommon items share 2 spells per *kind*; Rare 2 own spells; Epic 3; Legendary 4 (the whole bar).

| Magic | Count | Rarity split C/U/R/E/L | Kinds that share spells | Canon names to use first |
| --- | --- | --- | --- | --- |
| Requip (`sword_magic`) | 24 | 6/6/6/4/2 | Swords, spears, axes (C/U) | ✓ Heaven's Wheel, ✓ Black Wing, ✓ Purgatory, ✓ Flame Empress, ✓ Sea Empress, ✓ Lightning Empress, ✓ Morning Star, ✓ Thousand Arms (check anime), ✓ Ataraxia, ✓ Nakagami (L), ✓ Armadura Fairy (L), Adamantine *(check)* |
| Guns Magic | 20 | 5/5/5/4/1 | Revolvers, rifles (C/U) | Bisca's Rifle, Alzack's Revolvers already in game; others original |
| Card Magic | 20 | 5/5/5/4/1 | Suits: Flame, Storm, Tide (C/U) | ✓ Random Throwing, ✓ Thunderbolt's Fate, ✓ Summoned Lightning, ✓ Wind Edge, ✓ Sun's Strength, ✓ Icicle, ✓ Prayer's Fountain, ✓ Sleep Card, ✓ Woman Wall; Fairy Glitter is a Fairy Tail guild secret: Legendary, Phase 4 |
| Celestial Spirit | 42 = 12 gold + 30 silver | silver 12 C / 10 U / 8 R; gold Epic (9) and Legendary (Leo, Aquarius, Capricorn) | Silver C/U share by spirit family | Gold: the 12 Zodiac. Silver canon: ✓ Nikora (Canis Minor), ✓ Crux, ✓ Lyra, ✓ Horologium, ✓ Pyxis, ✓ Caelum; Polaris and Deneb *(check: may be anime-only)*. The other ~22 silver keys are **original** spirits named after real constellations (Cygnus, Draco, Pegasus, Orion...), each needs Evan's OK |
| Demon / Beast / Animal Soul | 16 each | 4/4/4/3/1 | Small souls share (C/U) | Already agreed Dec 9 (phase2-progress) |
| Edolas Staves | 0 | | | Evan: leave the staves alone |

## R4. Combos and Unison Raids

Canon Unison Raid pairs (from [actugaming](https://www.actugaming.net/fairy-tail-tous-les-unison-raids-349058) and the wiki; names mostly unnamed in canon): Natsu + Lucy, Natsu + Gajeel, Natsu + Gray, Gray + Juvia (Water and Ice), Juvia + Lucy (Aquarius wave), Erza + Kagura, Erza + Jellal, Erza + Mirajane, Wendy + Chelia, Sting + Rogue (✓ Holy Shadow Dragon's Flash Fang). Cana's ✓ Triple Unison Explosion is a three-person raid: Phase 4.

Mapped to FairyCraft schools (pair = both players' schools, order free):

| Raid id | Schools | Name | Shape |
| --- | --- | --- | --- |
| `raid_holy_shadow` | white_dragon_slayer + shadow_dragon_slayer | ✓ Holy Shadow Dragon's Flash Fang | lane, light+dark |
| `raid_fire_ice` | fire_dragon_slayer or fire + ice_make or ice_devil_slayer | Fire and Ice **original name** | burst |
| `raid_water_ice` | water + ice_make | Water and Ice **original name** (✓ canon raid, unnamed) | rain |
| `raid_tidal_star` | water + celestial_spirit | Tidal Star **original name** | cone |
| `raid_twin_sky` | sky_dragon_slayer + sky_god_slayer | Twin Sky **original name** | burst, heals allies |
| `raid_iron_fire` | iron_dragon_slayer + fire_dragon_slayer | Iron Flame **original name** | lane |
| `raid_generic` | any other pair | "Unison Raid" | burst tinted both colours |

Element reactions (two allies' hits on one target within 20 ticks): fire+wind = Firestorm (burst 3 blocks), water+lightning = Shock (stun 0.5 s), ice+water = Freeze (bind 1 s), fire+ice = Steam (blind 2 s), light+dark = Eclipse (+10% damage 3 s). Extends `Elements.ADVANTAGES`; no new terrain.

## R5. How each Lost Magic was learned in canon (shapes the teachers)

| Magic | Canon source | FairyCraft source |
| --- | --- | --- |
| Fire, Iron, Sky Dragon | Raised by a dragon (1st gen) | Dragon teacher: training path (1st gen) or quest + lacrima + easy duel (3rd gen) |
| White, Shadow Dragon | Dragon taught them, plus lacrima implant (3rd gen) | Same dragon teacher paths |
| Lightning, Poison Dragon | Lacrima implant (2nd gen) | Rare lacrima find (2nd gen); dragons exist too so all 7 can be found by exploring |
| Ice Devil | Inherited from Silver after a fight (Tartaros arc) | Tartaros 1v1 vs a demon that looks like you, 1 rank higher; Phase 4 story switches it on |
| Sky God, Lightning God, Fire God | Learned from books / ancient teaching (Zancrow: Hades's teaching) | Sky shrine above the clouds with a trial |
| Crash, Memory-Make, Arc of Time, Arc of Embodiment | Rare personal magic | Lost tome in a rare dungeon with a short quest |

Canon note for immunity: Natsu could not eat Zancrow's black flames at first because they were stronger than his own, but Zancrow could eat Natsu's ([Zancrow](https://fairytail.fandom.com/wiki/Zancrow)). FairyCraft uses this: God over Dragon of the same element.

Sources: [Gray Fullbuster](https://fairytail.fandom.com/wiki/Gray_Fullbuster), [Ultear Milkovich](https://fairytail.fandom.com/wiki/Ultear_Milkovich), [Silver Fullbuster](https://fairytail.fandom.com/wiki/Silver_Fullbuster), [CBR: Erza's armours](https://www.cbr.com/erza-scarlet-strongest-armors-fairy-tail/), [Celestial keys list](https://www.ennxo.com/lifestyle/celestial-keys-in-fairy-tail), [actugaming: Unison Raids](https://www.actugaming.net/fairy-tail-tous-les-unison-raids-349058), plus fairy-tail-reference.md.
