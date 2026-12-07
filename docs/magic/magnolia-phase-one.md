# Magnolia Guild Ledger · Phase 1

## Implementation plan and boundaries

1. Replace the old player attachment's magic fields, its selection packets and both sets of cast controls. Preserve the save namespace, guild store, wallet, completed defense, inventories, town and job claims.
2. Route Gray's charged guard, Erza's bound equipment, Elfman's punch and Juvia's ranged cast through one server controller. Use those four distinct cases to exercise joining, signing, payment, damage, obstruction and cleanup.
3. Fill the fixed roster below. Maintain a single server catalog, original client meshes, hand-drawn practice plates and a reduced-motion option. Replace kit-specific requirements in Bellwake.
4. Build matching client/server packages and exercise the cutover on a copied world. Gameplay and scene measurements use Minecraft blocks, ticks and damage points. They are balance choices for this server.

## Catalog and cues

All IDs use the namespace `arcaneguilds`. Default **Z** casts. Holder equipment is bound to the player and grant revision. Direct damage scales by Magic Power. Reach, formation size and control durations stay fixed.

| School | Technique ID | Casting cue and result | Ethernano / cooldown (ticks) | Scene |
| --- | --- | --- | --- | --- |
| ice_make | ice_make_shield | Tap for a narrow floating ice wall (2 wide), hold for nine ticks for a wide one (3.2 wide); both 2 tall. Two frontal projectile contacts shatter it. | 16 / 95 | Gray confronts Juvia. [E25](https://www.crunchyroll.com/watch/GR9P90006/a-flower-blooms-in-the-rain) |
| water | water_slicer | Three low crescent edges sweep one broad lane. Each foe takes one hit. | 15 / 50 | Juvia answers Gray. [E25](https://www.crunchyroll.com/watch/GR9P90006/a-flower-blooms-in-the-rain) |
| fire | purple_rain | Five hot-core violet pellets fan outward. Their overlapping contacts favor close range. | 17 / 62 | Macao fights Wakaba. [E43](https://www.crunchyroll.com/watch/GR49WJ3V6/defeat-your-friends-to-save-your-friends) |
| wind | storm_shred | A narrow lane carries two cutting pulses. | 16 / 64 | Erigor fights Natsu. [E8](https://www.crunchyroll.com/watch/GRVN33JPY/the-strongest-team) |
| lightning | yuri_lightning_magic | A brief crackle leads into a jagged forward discharge. The technique label is the magic's name. | 18 / 70 | Yuri fights Blue Skull before touching the Jade. Official recap still 23 shows yellow electricity around his arm. [Official E273](https://fairytail-tv.com/before/news/detail.php?id=1033055) |
| earth | iron_rock_spikes | Select visible ground. Six stone spikes restrain nearby mobs for sixteen ticks. | 18 / 80 | Jura contains a foe. [E55](https://www.crunchyroll.com/watch/GRGG44EDR/the-girl-and-the-ghost) |
| sword_magic | heavens_wheel_blumenblatt | Hold heavens_wheel_blade. A layered blade fan precedes a wall-clipped approach and paired sweep. | 23 / 100 | Erza faces Aria. [E26](https://tv.apple.com/us/episode/wings-of-flame/umc.cmc.4p2mkn4ugbqg7e9re8tvdltiz) |
| card_magic | thunderbolts_fate | Hold cana_magic_deck. Lightning, Reverse Tower and Lovers stack to trigger a frontal shock. | 22 / 105 | Cana combines three cards. [E22](https://www.crunchyroll.com/watch/GQJUG7NXP/lucy-heartfilia) |
| guns_magic | tornado_shot | Hold alzack_focus. A paired release becomes a traveling whirlwind with one contact envelope. | 19 / 72 | Alzack in the Battle of Fairy Tail. [E43](https://www.crunchyroll.com/watch/GR49WJ3V6/defeat-your-friends-to-save-your-friends) |
| guns_magic | homing_shot | Hold bisca_focus. Lock a visible foe and send a curving shot. Both foci use the same cooldown. | 22 / 95 | Bisca fights Phantom Lord. [E21](https://www.crunchyroll.com/watch/GRDQG779Y/phantom-lord) |
| beast | beast_arm_iron_bull | One arm takes on plates and claws. Land an ordinary empty-hand punch within six seconds. | 20 / 120 | Elfman uses Iron Bull in the Phantom Lord fight. [E24](https://www.crunchyroll.com/watch/GYE5099PR/so-no-one-sees-the-tears) |
| demon | satan_soul | Brief wings, horns and tail. Use X to leave early. | 22 / 170 | Mirajane faces Freed. [E45](https://www.crunchyroll.com/watch/GN7UDGXWQ/advent-of-satan) |
| demon | soul_extinctor | During Satan Soul, gather and release one compact sphere. The next cast ends the form. | 13 / once per form | Same confrontation. [E45](https://www.crunchyroll.com/watch/GN7UDGXWQ/advent-of-satan) |

The supplied anime research identifies the scenes. The official E273 recap provided a separate visible check on Yuri's origin and timing in the story. The other episodes were not independently replayed in full during implementation. All GUI illustrations, item sprites and procedural meshes come from this project.

## Code and save map

| Owner | Cutover behavior |
| --- | --- |
| School, Move, Casting | Stable school and move IDs, server-selected equipment and targeting, tell and commit, common power curve, finite guard/form lifetimes. Pending casts and active forms are ephemeral. |
| ModNetwork | Protocol 8, bounded text fields, ordered client intents, server enrollment acknowledgment, synchronized meter and effects. Matching 0.8.0 builds are required. |
| MagicData and ModRegistry | Schema 1. Existing Jewel and defense completion survive. A legacy type, element, old spell XP or prior kit never selects a school. Unknown school IDs resolve to unbound. The attachment copies on death. |
| Holder gear | Four new item IDs. A full inventory leaves a persisted claim for each missing focus. Old staves and keys keep their registered IDs for existing saves. |
| Bellwake and guild SavedData | Guild members, reputation, structures, elections, votes, active jobs, claims and completed upgrades retain their existing ownership. Pending Jewel pays once. Legacy lessons expire on collection. Only newly completed jobs award Ledger training to bound participants. |
| Client | K opens the Ledger, Z casts and X exits Demon. On small screens, picking a slip opens a separate detail page. Practice runs locally. Server events drive world effects and the same geometry remains visible in reduced motion. |

For rollback, stop the server and restore the full 0.7.0 world backup with its 0.7.0 binaries. Newly saved Phase 1 magic fields cannot reconstruct retired spell XP. Keep the test world separate from the live server.

## Playtest evidence

The release build passed its codec/catalog checks and all 23 required NeoForge GameTests. A copied 0.7.0 player retained 36 Jewel when signing for Sword. The old guild record, block states for all 1,089 Bellwake chunks, and all 15 stored block entities matched their pre-upgrade records. The fixture had a finished reading room. A separate GameTest exercised an outstanding reward and attempted duplicate collection.

Four full Minecraft clients ran together on one private dedicated development server. The same two-vCPU host rendered all four clients in software at 1024 × 600 with a 20 FPS cap and three-chunk render distance. Using the nearest-rank p95 for the idle baseline and native casting run, the server measured **5.9 ms idle and 5.4 ms during casting**. Individual client p95 frame times changed by −5.9% to +3.5%. The absolute frame times on this host were roughly 100–110 ms. These measurements apply to this environment. Client 1 observed 106 distinct visual tracks, peaked at eight concurrent tracks and returned to zero after the casts.

The handoff includes two-angle gameplay recordings and Ledger screens. A gaming-PC benchmark, independent full-episode review, narrator listening and exhaustive move-by-move PvP, doorway and translation testing remain open.

The final compact-screen correction, narration text and enrollment acknowledgment handling were also checked on two fresh clients loaded directly from the shipping CurseForge ZIP. The server had only the shipping mod installed. One player signed for Sword and lowered a husk from 20 health to 13 with Blumenblatt. The second backed out of confirmation at 740 × 480 and stayed unbound. All 23 GameTests passed again. The casting and FX classes in the shipping JAR are byte-identical to those profiled above.
