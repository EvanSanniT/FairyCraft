# Names waiting for Evan — Phase 4 step 4.13 (Wardrobe, Cosmetics & Requip Armour)

Legend:
- **(C)** Verified canon placement / existing canon name already on `main` (for example Requip armour ids in `sword_magic.json` and already-shipped story titles in `quests/*.json`).
- **(O)** Original cosmetic, cape, outfit, aura colour, spell tint, title, vehicle paint, or vehicle emblem invented for FairyCraft (needs Evan's OK before wiring into code/data).

---

## 1. Guild Mark (Part 1 — built before Claude stop point)

When a player belongs to a guild (`GuildData`), the mark renders using their guild's emblem & colour option; unbound mages or players without a custom guild emblem use our original **Crest of Fiore** **(O)** or **Fairy Crest** **(O)** original pixel art (never copied from the anime logo).

| Category | ID | Display Name | Tag | Notes / Style |
| --- | --- | --- | --- | --- |
| Placement | `right_shoulder` | Right Shoulder | (C) | Canonical default shoulder mark |
| Placement | `left_hand` | Left Hand | (C) | Back of left hand gauntlet/skin spot |
| Placement | `back` | Back | (C) | Upper back between shoulder blades |
| Placement | `chest` | Chest | (C) | Over left chest / collar |
| Placement | `neck` | Neck | (C) | Side of throat / collar bone |
| Placement | `thigh` | Thigh | (C) | Outer thigh armor/garb spot |
| Placement | `hidden` | Hidden | (O) | Tucks mark out of sight |
| Motif | `crest_guild` | Guild Banner Crest | (O) | Uses the player's own guild colour & emblem when in a guild |
| Motif | `crest_winged` | Winged Star Crest | (O) | Original winged fairy-star emblem |
| Motif | `crest_scales` | Twin Scales Crest | (O) | Original geometric guild scales emblem |
| Motif | `crest_spark` | Lightning Crest | (O) | Original angular thunder crest |
| Colour | `mark_crimson` | Crimson Ink | (O) | Deep guild red (`#C83232`) — Starter / Guild join |
| Colour | `mark_cobalt` | Cobalt Blue | (O) | Clear royal blue (`#3A72D8`) — First daily job |
| Colour | `mark_gold` | Sunlit Gold | (O) | Warm guild gold (`#E8B838`) — Rank C unlock |
| Colour | `mark_emerald` | Verdant Green | (O) | Forest green (`#3CA05A`) — Landmark discovery |
| Colour | `mark_violet` | Twilight Violet | (O) | Deep violet (`#8A44C8`) — First dungeon clear |
| Colour | `mark_silver` | Astral Silver | (O) | Pale steel-white (`#DCE4F0`) — Prestige I |
| Colour | `mark_obsidian` | Ink Black | (O) | Charcoal ink (`#22202A`) — Boss bounty defeat |
| Colour | `mark_rose` | Blossom Pink | (O) | Soft sakura rose (`#E86EA0`) — Party quest completion |

---

## 2. Capes — 12 Original Chunky 3D Designs (Part 1 — built before Claude stop point)

Every cape is earned (never sold) and grants zero stats.

| # | ID | Display Name | Tag | Visual & Colours | Earned From |
| --- | --- | --- | --- | --- | --- |
| 1 | `cape_travellers_drape` | Traveller's Drape | (O) | Warm weathered tan cloth with leather shoulder clasp | Early quest (`how_it_works/the_quest_book`) |
| 2 | `cape_scarlet_mantle` | Scarlet Guild Mantle | (O) | Rich crimson wool cloak with pale gold trim & collar pin | Completing 5 guild job-board tasks |
| 3 | `cape_frostweave_shawl` | Frostweave Shawl | (O) | Pale ice-blue layered shawl with frost-white fur edge | Hakobe / Cold-peaks side quest |
| 4 | `cape_moonlit_cloak` | Moonlit Half-Cloak | (O) | Deep indigo cloak with silver crescent hem stitch | Galuna Island quest clear |
| 5 | `cape_stormguard_cape` | Stormguard Cape | (O) | Slate-blue rune cloak with brass chain across chest | Phantom Lord chapter clear |
| 6 | `cape_starlight_shroud` | Starlight Shroud | (O) | Midnight-navy star-flecked cape with gold border | Celestial Spirit World trial |
| 7 | `cape_drakewing_cape` | Drakewing Mantle | (O) | Crimson-and-charcoal notched scale-hemmed wing cape | Defeating a Dragon Teacher / Dragon trial |
| 8 | `cape_tenrou_breeze` | Tenrou Leaf Mantle | (O) | Emerald-sage forest cape with leaf-cut hem & gold brooch | Tenrou Island survival milestone |
| 9 | `cape_royal_herald` | Royal Herald Cape | (O) | Cream & azure ceremonial cape with crimson Epaulettes | Edolas / Crocus royal quest |
| 10 | `cape_thunderbolt_drape` | Thunderstorm Drape | (O) | Obsidian-black half-cape edged with crackling gold piping | Battle of Fairy Tail boss clear |
| 11 | `cape_obsidian_tattered` | Abyssal Tattered Cloak | (O) | Ashen charcoal ragged cloak with muted violet glow trim | Tartaros Cube demon clear |
| 12 | `cape_grand_banner` | Grand Champion Banner | (O) | Pearl-white & burnished gold long tournament mantle | Weekly tournament / Grand Magic Games victory |

---

## 3. Outfits — 12 Original Chunky 3D Designs (Part 1 Wardrobe UI / Part 1–2 assets)

Original chunky 3D outfits built in `ArmourWorn`/`ArmourModels` style, cosmetic only (no stats).

| # | ID | Display Name | Tag | Visual & Colours | Earned From |
| --- | --- | --- | --- | --- | --- |
| 1 | `outfit_guild_tunic` | Magnolia Apprentice Tunic | (O) | Cream open tunic, scarf tie, belted trousers, cuffed boots | Joining any guild / tutorial completion |
| 2 | `outfit_alpine_parka` | Alpine Scout Parka | (O) | Wool-lined slate coat with thick snow boots and mittens | Mt. Hakobe quest chapter |
| 3 | `outfit_festival_haori` | Harvest Festival Haori | (O) | Bright saffron & indigo patterned coat with wooden clogs | Town Festival / seasonal event quest |
| 4 | `outfit_astronomer_coat` | Starwatcher Coat | (O) | Midnight-blue brass-buttoned greatcoat with brass compass belt | Loke / Zodiac Isles side clear |
| 5 | `outfit_port_buccaneer` | Hargeon Sailor Coat | (O) | Navy brass-cuffed jacket with cream stripes and tall boots | Coastal landmark / River Skiff race |
| 6 | `outfit_library_scholar` | Archive Scholar Robes | (O) | Sage-green ink-stained robes with leather satchel strap | Move Dex milestone (20+ learned moves) |
| 7 | `outfit_sandstorm_wrap` | Oasis Nomad Wrap | (O) | Sandstone scarf wrap with sunset-copper belt sashes | Treasure hunt / hidden desert quest |
| 8 | `outfit_tower_monk` | Sky-Spire Battledress | (O) | Slate sleeveless martial coat with golden wrist wraps | Tower of Heaven chapter clear |
| 9 | `outfit_royal_mechanist` | Workshop Mechanist Suit | (O) | Charcoal coveralls with copper goggles & lacrima toolbelt | Crafting first Earth Land vehicle |
| 10 | `outfit_banquet_attire` | Grand Banquet Attire | (O) | Crisp ivory & burgundy tailored formal coat with gold sash | Party quest milestone |
| 11 | `outfit_nightwatch_cloak` | Shadowed Watch Garb | (O) | Charcoal hooded trench coat with muted teal clasps | Completing 10 bounty hunts |
| 12 | `outfit_saint_vestments` | Grand Mage Vestments | (O) | Flowing white & imperial gold vestments with woven capelet | Reaching Prestige III |

---

## 4. Aura Colours (Second Origin & Power-up Auras, Part 1)

Gentle palette overrides for Second Origin / power-up auras (zero stat/hitbox impact).

| ID | Display Name | Tag | Core / Primary Tint | Earned From |
| --- | --- | --- | --- | --- |
| `aura_default` | School True Colour | (O) | Uses the mage's own school palette | Unlocked by default |
| `aura_sunflare` | Sunflare Gold | (O) | Warm gold (`#FFE880` / `#F0A830`) | Prestige I Second Origin awakening |
| `aura_astral_cyan` | Astral Mist | (O) | Pale cyan (`#D8FFFF` / `#58C8F0`) | Spirit World star mark achievement |
| `aura_crimson_ember` | Crimson Flame | (O) | Rose-red (`#FFCEB8` / `#D83A3A`) | Defeating 3 quest bosses |
| `aura_royal_violet` | Royal Amethyst | (O) | Luminous violet (`#F4D4FF` / `#9A4CE0`) | Clearing Oración Seis / Phantom arc |
| `aura_breeze_jade` | Breeze Jade | (O) | Mint-emerald (`#E8FFE8` / `#52D088`) | Clearing 10 movement/mastery trials |
| `aura_starlight_ivory` | Ivory Halo | (O) | Pearl white-gold (`#FFFFFF` / `#E6DCC0`) | Prestige II milestone |
| `aura_abyss_plum` | Tartaros Dusk | (O) | Dark plum-magenta (`#E8B0FF` / `#541B72`) | Clearing a Tartaros gate boss |

---

## 5. Spell Trail Tints (Gentle Palette Shift, Part 1)

Subtle hue shifts layered over projectiles/trails via the existing `fx.tint` path so each school stays immediately recognizable.

| ID | Display Name | Tag | Shift Hue / Feel | Earned From |
| --- | --- | --- | --- | --- |
| `tint_natural` | School Native | (O) | Unmodified school palette | Default |
| `tint_warm_amber` | Golden Edge | (O) | Gentle warm gold highlight (`#FFE49E`) | Reaching Move Lv 3 on any spell |
| `tint_frost_glaze` | Frost Glaze | (O) | Crisp ice-silver cool shift (`#D6F4FF`) | Hakobe / Galuna completion |
| `tint_rose_spark` | Blossom Sheen | (O) | Soft rose gleam (`#FFD0E4`) | Completing a party quest |
| `tint_emerald_shine` | Jade Mist | (O) | Soft jade edge (`#C8FFD8`) | Completing a landmark discovery milestone |
| `tint_dusk_indigo` | Midnight Ink | (O) | Deeper twilight shadow shift (`#B8C4FF`) | Clearing a night/dungeon hunt |

---

## 6. Titles (Part 2 — after Claude stop point)

Wardrobe lists both **already-earned titles** from `quests/*.json` (`Truth Seeker`, `Flute Breaker`, `Moon Breaker`, `Guild Defender`, `Friend of the Spirits`, `Tower Survivor`, `Magnolia's Shield` — existing) and `Firsts` server-first titles (`Founding Guild`, `First to S-Rank`, `First Lost Heir`, `First Twelve-Star`, `First Dorma Breaker`, `First Gate Breaker`, `First King's Bane`), plus these new original achievement/boss/event titles:

| ID | Display Name | Tag | Earned From |
| --- | --- | --- | --- |
| `title_guild_member` | Guild Mage | (O) | Joining or founding a guild |
| `title_bounty_hunter` | Outlaw Tracker | (O) | Completing 10 bounty hunts |
| `title_job_runner` | Reliable Hand | (O) | Clearing 15 job-board quests |
| `title_collector` | Tome Collector | (O) | Unlocking 15 spells in Move Dex |
| `title_sky_rider` | Sky Skimmer | (O) | Crafting or piloting an aerial craft / Exceed Prestige II |
| `title_armour_smith` | Arsenal Collector | (O) | Collecting 10 Arsenal items or Requip sets |
| `title_dragon_challenger` | Scale Breaker | (O) | Defeating a Dragon Teacher / Dragon trial |
| `title_abyss_vanquisher` | Bane of the Cube | (O) | Defeating the Tartaros Underworld King |
| `title_tournament_victor` | Arena Champion | (O) | Winning a guild tournament / weekly event |
| `title_festival_star` | Star of Magnolia | (O) | Completing a seasonal festival event |
| `title_first_founder` | Pioneer Founder | (O) | Belonging to a Founding Guild (`Firsts.isFounder`) |
| `title_first_sovereign` | Trailblazer | (O) | Holding any server milestone in the Hall of Firsts |

---

## 7. Vehicle Paints & Emblems (Step 4.10 Vehicles — Part 2, after Claude stop point)

Applies cleanly to step 4.10 vehicles (`lacrima_cart`, `magic_four_wheel`, `river_skiff`, `sky_skiff`, `magic_mobile`, `magic_bike`, `river_boat`).

### Vehicle Paints

| ID | Display Name | Tag | Primary / Stripe Colours | Earned From |
| --- | --- | --- | --- | --- |
| `paint_factory` | Workshop Brass | (O) | Original frame lacquer | Default on crafting |
| `paint_fiore_red` | Fiore Crimson | (O) | Deep scarlet & cream stripe (`#B82E2E` / `#F2EAD8`) | Eisenwald train chase clear |
| `paint_azure_gale` | Skybound Azure | (O) | Cerulean blue & white wings (`#2E78C8` / `#F0F6FF`) | Building a Sky Skiff |
| `paint_midnight_gold` | Midnight & Gold | (O) | Obsidian black & burnished gold (`#20222B` / `#E0B440`) | Clearing 5 vehicle races/chases |
| `paint_lacrima_mint` | Ethernano Aqua | (O) | Teal-mint & pale silver (`#36B8A8` / `#E4FAF8`) | Crafting an SE-Plug vehicle |
| `paint_sunburst_amber` | Golden Comet | (O) | Warm amber & charcoal (`#E89628` / `#2B2A30`) | Tournament / time-trial milestone |

### Vehicle Emblems

| ID | Display Name | Tag | Motif | Earned From |
| --- | --- | --- | --- | --- |
| `vemblem_none` | Plain Hull | (O) | No decal | Default |
| `vemblem_guild` | Guild Banner Seal | (O) | Stamps your guild's emblem & colour | Belonging to a guild |
| `vemblem_wings` | Aera Wing Stripes | (O) | Swept white wing markings on side panels | Prestige II / Sky Skiff clear |
| `vemblem_star` | North Star Crest | (O) | Eight-point brass compass star | Landmark discovery milestone |
| `vemblem_bolt` | Spark Chevron | (O) | Crackling twin chevron stripe | Building a Spark/Flame engine vehicle |
| `vemblem_flame` | Comet Pennant | (O) | Swept blaze motif along nose & hull | Winning a vehicle chase quest |

---

## 8. Requip Armour Drawn on the Body (Part 2 — after Claude stop point)

Per the rules, **Requip armour keeps all existing canon names untouched (`(C)`)** — zero invented names:
`arcaneguilds:armor_heavens_wheel` (Heaven's Wheel Armor), `arcaneguilds:armor_morning_star` (Morning Star Armor), `arcaneguilds:armor_black_wing` (Black Wing Armor), `arcaneguilds:armor_flame_empress` (Flame Empress Armor), `arcaneguilds:armor_sea_empress` (Sea Empress Armor), `arcaneguilds:armor_lightning_empress` (Lightning Empress Armor), `arcaneguilds:armor_adamantine` (Adamantine Armor), `arcaneguilds:armor_purgatory` (Purgatory Armor), `arcaneguilds:armor_ataraxia` (Ataraxia Armor), `arcaneguilds:armor_nakagami` (Nakagami Armor), `arcaneguilds:armor_armadura_fairy` (Armadura Fairy Armor), `arcaneguilds:armor_heart_kreuz` (Heart Kreuz Armor), `arcaneguilds:armor_piercing` (Piercing Armor), `arcaneguilds:armor_rabbit` (Rabbit Armor), `arcaneguilds:armor_giants` (Giant's Armor), `arcaneguilds:armor_wind_god` (Wind God's Armor), `arcaneguilds:armor_robe_of_yuen` (Robe of Yuen Armor), `arcaneguilds:armor_thousand_arms` (Thousand Arms Armor), `arcaneguilds:armor_seduction` (Seduction Armor).

> APPROVED by Evan (Dec 20 2026, 18:54 UTC) with 2 fixes applied: aura_vermilion_jade -> aura_breeze_jade; Grand Mage Vestments unlock at Prestige III only.
