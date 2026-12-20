# Step 4.4 Proposed Names for Evan's Approval (`NAMES-4.4.md`)

**Status:** Approved by Evan on 2026-12-19 with 6 changes applied below (Arc 5 boss, Arc 6 boss, `celestial_mage_ally`, `town_festival_steward`, Arc 7 mini-boss/quest, Arc 8 mini-boss/quest). Kept on branch until draft PR is ready.

Rules checked:
- **Descriptive titles only** for all NPCs, mini-bosses, and bosses — **no character names**.
- **Storyline >= 95% canon events** (arcs 1–8 from `docs/magic/phase-4-plan.md` §3, ratings from `QuestRating.ARCS`).
- **No invented move names** (rewards use existing items, `cache` rarities, `blueprints`, and `scrolls: ["pool"]`).
- **Tags:** `[existing]` = already on `main`; `[plan]` = already written in `docs/magic/phase-4-plan.md` §3; `[new]` = proposed here for Evan's yes/rename.

---

## 1. Story NPCs (`quest_npcs/*.json`)

Existing NPCs (already on `main`, reused across arcs):
- `guild_master` — **Guild Master** `[existing]` (`guild_master`)
- `guild_trainer` — **Guild Trainer** `[existing]` (`guild_mage`)
- `guild_barkeep` — **Guild Barkeep** `[existing]` (`barkeep`)
- `worried_boy` — **Worried Boy** `[existing]` (`townsfolk`)
- `hakobe_hut_keeper` — **Mountain Hut Keeper** `[existing]` (`ranger`)

New NPCs proposed for Step 4.4:

| ID | Proposed Title | Status | Arc / Role | Outfit (`look`) |
|---|---|---|---|---|
| `job_board_clerk` | **Job Board Clerk** | `[new]` | Other Quests I: job board, daily, weekly, bounty quests | `barkeep` or `guild_clerk` `[new]` |
| `guild_bounty_warden` | **Bounty Warden** | `[new]` | Other Quests I: weekly bounty & outlaw hook quests | `rune_knight` |
| `mansion_maid` | **Mansion Maid** | `[new]` | Arc 2 (Daybreak): worried servant / client contact | `maid_outfit` `[new]` |
| `author_son` | **Author's Son** | `[new]` | Arc 2 (Daybreak): the client who hired the guild | `townsfolk` |
| `station_conductor` | **Station Conductor** | `[new]` | Arc 3 (Eisenwald): train station alert & chase lead | `conductor` `[new]` |
| `guild_master_envoy` | **Guild Council Envoy** | `[new]` | Arc 3 (Eisenwald): warns of the flute & Clover gathering | `rune_knight` |
| `galuna_village_chief` | **Galuna Village Chief** | `[new]` | Arc 4 (Galuna Island): village elder / quest giver | `village_elder` |
| `island_boatman` | **Island Boatman** | `[new]` | Arc 4 (Galuna Island): ferryman to the cursed island | `sailor` `[new]` |
| `guild_scout` | **Guild Scout** | `[new]` | Arc 5 (Phantom Lord): warns of the walking guild & Jupiter | `guild_mage` |
| `celestial_mage_ally` | **Key Bearer** | `[approved]` | Arc 6 (Loke): investigates the fading spirit's grave | `guild_mage` |
| `spirit_world_herald` | **Spirit World Herald** | `[new]` | Arc 6 (Loke): gate attendant in the Spirit World | `spirit_herald` `[new]` |
| `resort_captive` | **Tower Captive** | `[new]` | Arc 7 (Tower of Heaven): freed prisoner guiding the climb | `prisoner_rags` `[new]` |
| `council_watcher` | **Council Watcher** | `[new]` | Arc 7 (Tower of Heaven): reports the Etherion countdown | `rune_knight` |
| `town_festival_steward` | **Magnolia Steward** | `[approved]` | Arc 8 (Battle of Fairy Tail): evacuates Magnolia before Thunder Palace | `townsfolk` |

> **Check for Evan:** Are `"Celestial Mage"` and `"Festival Steward"` fine, or would you prefer more distinct titles (e.g., `"Key Bearer"` and `"Magnolia Steward"`)?

---

## 2. Mini-Bosses & Bosses (arcs 1–8)

| Arc | Rating | Mini-Boss Title(s) | Status | Arc Boss Title | Status |
|---|---|---|---|---|---|
| 1. Mt. Hakobe | 1 | **White-Fur Alpha** (leading the Snow Vulcans) | `[new]` | **Hakobe Ape King** | `[existing]` `[plan]` |
| 2. Daybreak | 15 | **Mansion Captain** (leader of the hired guards) | `[new]` | **The Duke's Hired Guard** | `[plan]` |
| 3. Eisenwald | 30 | **Eisenwald Shadow Mage** *(station vanguard)*, **Reaper of Eisenwald** *(wind-barrier fight)* | `[new]` / `[plan]` | **Lullaby Demon** | `[plan]` |
| 4. Galuna Island | 43 | **Moon-Drip Cultist**, **Scaled Island Warrior** | `[new]` | **The Ice Demon** | `[plan]` |
| 5. Phantom Lord | 58 | **Water Element Mage**, **Fire Element Mage**, **Wind Element Mage**, **Earth Element Mage** *(4 element mini-bosses)* | `[approved]` | **Phantom Lord Master** | `[approved]` |
| 6. Loke *(side, canon)* | 67 | **Graveyard Specter** *(or `Gate Warden`)* | `[approved]` | **Lion Spirit** | `[approved]` |
| 7. Tower of Heaven | 75 | **Blade Assassin**, **Rock Siren**, **Owl Automaton** *(Trinity Raven trio)* | `[approved]` | **The Tower's Holy Mage** | `[plan]` |
| 8. Battle of Fairy Tail | 88 | **Stone-Eye Tactician**, **Green Rune Trickster**, **Soul Puppeteer** *(Thunder Tribe trio)* | `[approved]` | **Lightning Heir** | `[plan]` |

> **Notes for Evan:**
> - **Arc 1 (`hakobe.json`)** already has `Hakobe Ape King` (`boss`) and `Snow Vulcan` (`minion`), but no `miniboss` yet — adding **White-Fur Alpha** satisfies "each arc has a mini-boss and an arc boss" without replacing existing quests.
> - **Arc 5 (`phantom_lord`)**: `phase-4-plan.md` says `Iron Master of Phantom`, while the prompt example says `Phantom Lord Master`. Which one do you prefer?
> - **Arc 6 (`loke`)**: `phase-4-plan.md` says `Spirit's trial`. OK as `"Spirit's Trial"`, or prefer `"Lion Spirit"`?
> - **Arc 5's 4 element mini-bosses**: OK as `"Water Element Mage"`, `"Fire Element Mage"`, `"Wind Element Mage"`, `"Earth Element Mage"`, or prefer `"Phantom Water Mage"` etc.?

---

## 3. Story Quest Names (arcs 1–8)

*Note: All arc titles (`Mt. Hakobe`, `Daybreak`, `Eisenwald`, `Galuna Island`, `Phantom Lord`, `Loke`, `Tower of Heaven`, `Battle of Fairy Tail`) are canon arc names.*

### Arc 1 — `hakobe` (Rating 1, existing + 1 mini-boss quest) *(First build batch)*
Existing quests kept intact (`[existing]`):
1. `a_worried_son` — **A Worried Son** `[existing]`
2. `pack_for_snow` — **Pack for the Snow** `[existing]`
3. `the_mountain_hut` — **The Mountain Hut** `[existing]`
4. `tracks_in_the_snow` — **Tracks in the Snow** `[existing]`
5. `the_ape_king` — **The Ape King's Cave** `[existing]`
6. `home_again` — **Home Again** `[existing]`

New quest inserted between `tracks_in_the_snow` and `the_ape_king`:
- `alpha_of_the_ridge` — **Alpha of the Ridge** `[new]` *(mini-boss: White-Fur Alpha)*

### Arc 2 — `daybreak` (Rating 15, 7 quests) *(First build batch)*
1. `the_authors_book` — **A Book Marked for Burning** `[new]`
2. `gates_of_the_mansion` — **Gates of the Mansion** `[new]`
3. `slip_past_the_patrol` — **Slip Past the Patrol** `[new]`
4. `the_library_vault` — **The Library Vault** `[new]`
5. `captain_of_the_hired` — **Captain of the Guard** `[new]` *(mini-boss: Mansion Captain)*
6. `the_dukes_guard` — **The Duke's Hired Guard** `[new]` *(boss: The Duke's Hired Guard)*
7. `secret_of_daybreak` — **Secret of Daybreak** `[new]` *(returns the book, hidden message revealed)*

### Arc 3 — `eisenwald` (Rating 30, 8 quests) *(First build batch — Magic Mobile blueprint reward)*
1. `rumors_at_the_station` — **Rumors of the Cursed Flute** `[new]`
2. `shadows_on_the_platform` — **Shadows on the Platform** `[new]` *(mini-boss: Eisenwald Shadow Mage)*
3. `the_magic_mobile_chase` — **Chasing the Runaway Train** `[new]` *(grants **Magic Mobile blueprint**)*
4. `trapped_by_the_wind` — **Trapped by the Wind Barrier** `[new]`
5. `reaper_of_eisenwald` — **Reaper of Eisenwald** `[new]` *(mini-boss: Reaper of Eisenwald)*
6. `flight_to_clover` — **Road to Clover** `[new]`
7. `the_lullaby_awakens` — **The Lullaby Awakens** `[new]` *(boss: Lullaby Demon)*
8. `after_the_flute` — **Silence in the Valley** `[new]`

### Arc 4 — `galuna_island` (Rating 43, 7 quests) *(Second build batch)*
1. `forbidden_s_class_job` — **The Unsanctioned Crossing** `[new]`
2. `village_under_the_moon` — **Village Under the Purple Moon** `[new]`
3. `ruins_of_the_moon_drip` — **Ruins of the Moon-Drip** `[new]` *(mini-boss: Moon-Drip Cultist)*
4. `defend_the_village` — **Defend the Village** `[new]` *(mini-boss: Scaled Island Warrior)*
5. `stop_the_revival` — **Race the Revival** `[new]`
6. `the_ice_demon` — **The Ice Demon** `[new]` *(boss: The Ice Demon)*
7. `breaking_the_illusion` — **Under the Same Sky** `[new]`

### Arc 5 — `phantom_lord` (Rating 58, 9 quests) *(Second build batch)*
1. `wounds_in_the_guild` — **Wounds in the Guild** `[new]`
2. `the_walking_guild` — **The Walking Guild** `[new]`
3. `cannon_lock_on` — **Break the Cannon's Lacrima** `[new]`
4. `element_of_water` — **Trial of the Water Mage** `[new]` *(mini-boss: Water Element Mage)*
5. `element_of_fire` — **Trial of the Fire Mage** `[new]` *(mini-boss: Fire Element Mage)*
6. `element_of_wind` — **Trial of the Wind Mage** `[new]` *(mini-boss: Wind Element Mage)*
7. `element_of_earth` — **Trial of the Earth Mage** `[new]` *(mini-boss: Earth Element Mage)*
8. `phantom_lord_master` — **Phantom Lord Master** `[approved]` *(boss: Phantom Lord Master)*
9. `dawn_over_the_ruins` — **Dawn Over the Ruins** `[new]`

### Arc 6 — `loke` (Rating 67, 6 quests) *(Second build batch — side, canon)*
1. `a_fading_spirit` — **A Fading Spirit** `[new]`
2. `the_spirits_grave` — **The Spirit's Grave** `[new]` *(mini-boss: Graveyard Specter)*
3. `crossing_the_gate` — **Crossing to the Spirit World** `[new]`
4. `plead_with_the_king` — **Plead with the Spirit King** `[new]`
5. `spirits_trial` — **The Lion Spirit's Trial** `[approved]` *(boss: Lion Spirit)*
6. `a_new_key` — **The Golden Lion's Promise** `[new]`

### Arc 7 — `tower_of_heaven` (Rating 75, 8 quests) *(Second build batch)*
1. `raid_at_the_resort` — **Raid at the Resort** `[new]`
2. `cells_of_the_tower` — **Cells of the Tower** `[new]`
3. `the_card_room_trap` — **The Card Room Trap** `[new]` *(mini-boss: Owl Automaton)*
4. `blades_in_the_stairwell` — **Blades in the Stairwell** `[new]` *(mini-boss: Blade Assassin)*
5. `song_of_the_keep` — **Song of the Keep** `[approved]` *(mini-boss: Rock Siren)*
6. `etherion_countdown` — **Etherion Countdown** `[new]`
7. `the_towers_holy_mage` — **The Tower's Holy Mage** `[new]` *(boss: The Tower's Holy Mage)*
8. `home_from_the_sea` — **Home from the Sea** `[new]`

### Arc 8 — `battle_of_fairy_tail` (Rating 88, 8 quests) *(Second build batch)*
1. `the_harvest_festival` — **Before the Parade** `[new]`
2. `stone_in_the_hall` — **Stone in the Guild Hall** `[new]`
3. `runes_across_town` — **Runes Across Magnolia** `[new]` *(mini-boss: Green Rune Trickster)*
4. `eyes_of_stone` — **Eyes of Stone** `[new]` *(mini-boss: Stone-Eye Tactician)*
5. `souls_in_the_square` — **Souls in the Square** `[approved]` *(mini-boss: Soul Puppeteer)*
6. `thunder_palace` — **Thunder Palace** `[new]`
7. `lightning_heir` — **Lightning Heir** `[new]` *(boss: Lightning Heir)*
8. `fantasia_lights` — **Parade of Lights** `[new]` *(note: "Fantasia" is the canon festival parade)*

---

## 4. Other Quests I: Job Board, Daily, Weekly & Bounty Quests *(First build batch)*

### Job Board (`job_board.json`, `kind: "side"`, one repeatable job per rating band)
| ID | Rating | Proposed Title | Status |
|---|---|---|---|
| `band_1_snow_cull` | 1 | **Ridge Patrol** | `[new]` |
| `band_1_herb_run` | 1 | **Herbs for the Guild** | `[new]` |
| `band_15_bandit_watch` | 15 | **Roadside Watch** | `[new]` |
| `band_15_supply_crate` | 15 | **Lost Supply Run** | `[new]` |
| `band_30_rail_clear` | 30 | **Clear the Tracks** | `[new]` |
| `band_30_dark_scout` | 30 | **Shadow Scout Sweep** | `[new]` |
| `band_43_shore_guard` | 43 | **Harbor Night Watch** | `[new]` |
| `band_43_shrine_clear` | 43 | **Ruined Shrine Clear** | `[new]` |
| `band_58_guild_courier` | 58 | **Urgent Guild Dispatch** | `[new]` |
| `band_58_iron_raiders` | 58 | **Iron Raider Hunt** | `[new]` |
| `band_67_gate_warden` | 67 | **Rift Energy Sweep** | `[new]` |
| `band_67_spirit_relic` | 67 | **Recover the Charm** | `[new]` |
| `band_75_high_hunt` | 75 | **High-Tier Monster Hunt** | `[new]` |
| `band_75_sea_watch` | 75 | **Coastline Defense** | `[new]` |
| `band_88_s_rank_sweep` | 88 | **S-Rank Outlaw Sweep** | `[new]` |
| `band_88_storm_lacrima` | 88 | **Storm Lacrima Patrol** | `[new]` |

### Daily Quests (`dailies.json`, `kind: "daily"`, resets UTC day)
| ID | Rating | Proposed Title | Status |
|---|---|---|---|
| `daily_monster_sweep` | 1 | **Daily Hunt: Guild Perimeter** | `[new]` |
| `daily_spell_practice` | 1 | **Daily Drill: Spell Control** | `[new]` |
| `daily_supply_gather` | 1 | **Daily Chore: Guild Provisions** | `[new]` |

### Weekly Quests & Bounty Hooks (`weeklies.json`, `kind: "weekly"`, resets Monday 00:00 UTC)
| ID | Rating | Proposed Title | Status |
|---|---|---|---|
| `weekly_bounty_contract` | 1 | **Weekly Bounty Contract** *(hooks `WeeklyBounty`)* | `[new]` |
| `weekly_dungeon_cull` | 15 | **Weekly Clear: Dark Remnants** | `[new]` |
| `weekly_outlaw_chief` | 43 | **Weekly Hunt: Rogue Captain** *(mini-boss: Rogue Captain)* | `[new]` |

> **Boss/mini-boss title in `weeklies.json`:** **Rogue Captain** `[new]` (descriptive title only).

---

## 5. Proposed Player Reward Titles (`rewards.title`)

| Arc / Quest | Proposed Title | Status |
|---|---|---|
| Arc 1 (`hakobe/home_again`) | *(none, keep existing)* | `[existing]` |
| Arc 2 (`daybreak/secret_of_daybreak`) | **Truth Seeker** | `[new]` |
| Arc 3 (`eisenwald/after_the_flute`) | **Flute Breaker** | `[new]` |
| Arc 4 (`galuna_island/breaking_the_illusion`) | **Moon Breaker** | `[new]` |
| Arc 5 (`phantom_lord/dawn_over_the_ruins`) | **Guild Defender** | `[new]` |
| Arc 6 (`loke/a_new_key`) | **Friend of the Spirits** | `[new]` |
| Arc 7 (`tower_of_heaven/home_from_the_sea`) | **Tower Survivor** | `[new]` |
| Arc 8 (`battle_of_fairy_tail/fantasia_lights`) | **Magnolia's Shield** | `[new]` |

---

## 6. New Quest NPC Outfit IDs (`tools/art/quest_skins.py`)

Existing outfits (`[existing]`): `guild_master`, `guild_mage`, `barkeep`, `townsfolk`, `ranger`, `rune_knight`, `village_elder`.

New original pixel outfits proposed (`[new]`):
- `guild_clerk` — buttoned vest, ink-blue sleeves, parchment sash
- `maid_outfit` — dark slate dress, crisp white apron and collar
- `conductor` — navy coat, brass trim, dark cap band
- `sailor` — cream tunic, sea-blue collar scarf, rolled sleeves
- `spirit_herald` — ivory & gold star-trimmed robe
- `prisoner_rags` — patched dusty-grey tunic, rope belt

---

## Approval Needed

Please reply with:
1. **OK** on all names above, **or** any renames (especially: `Iron Master of Phantom` vs `Phantom Lord Master`, `Spirit's Trial` vs `Lion Spirit`, `Celestial Mage` / `Festival Steward`, and the 4 Phantom element mini-boss titles).
2. Confirm the **6 new NPC outfits** in §6 and **7 reward titles** in §5.

Once approved, I will wire up **arcs 1–3 + job board + dailies + weeklies + bounty hook + `blueprint` reward + catch-up XP**, open a draft PR, and stop for Claude's review before starting arcs 4–8.
