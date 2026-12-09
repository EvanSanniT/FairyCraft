# HANDOFF: Step 2.7, Arsenal and learning moves (ships in 0.8.13)

Status: **systems built; all 44 new move JSONs written (Evan OK'd names Dec 9 19:46 UTC); waiting on CI** (Claude).
Done: mastery (`progress/Mastery`, cost/damage hooks in Casting, HUD pips, card stars), growth (`MoveGrowth`, school JSON `grows`),
Spell Scrolls (`item/SpellScrollItem`, `LoadoutRules.scrollProblem`, `/fc scroll give`), Arsenal (`ArsenalRules`, school JSON `arsenal`,
`/fc arsenal give|remove`, Arsenal tab), `/fc mastery add`. Save block is `collection` (uses + arsenal), schema 8. Mastery numbers are
constants in `Mastery` (not progression.json). Ice-Make has its grows (Lance from Eagle, Snow Dragon from Shield) and 2 sample
Arsenal entries (Lyon's Ape, Snow Tiger). All 23 magics now have 2 pool moves + `grows` (move 1 grows from starter 1, move 2 from starter 2) and lang names.
New engine bits: `effects` / `self_effects` ("id:ticks:amp,...") in Casting, blink kinds `back` and `drop`, aimed-ground burst
can pin/slow. Visuals reuse existing presets + `fx.tint`; bespoke looks are a follow-up. Evan (Dec 9 19:49-19:52): moves must not
all be repetitive (some repeats fine), so the duplicates were varied (Afterimage = dodge stance, Mist Veil = blinding mist,
Meteor = speed buff, Flight Kata = appear behind, Circle Sword = blade fan, etc.).
Next: CI green, close-up bench shots, PR, merge card. Pending with Evan: number inflation card (x10 rec), 5 mastery stars at
50/200/500/1000/2000, magic roles (attacker/tank/speed/control/support) into school data. Branch `magic/step-2.7-arsenal` from main 19ae24e (2.4-2.6 merged, none released).
Read AGENTS.md first; push WIP checkpoints often. Scope: magic system only (no quests, drops, NPCs: build hooks + op commands).

Evan picked all five recommendations (Dec 9 19:13 UTC):
1. move mastery stars, 2. moves that grow from use, 3. tradeable Spell Scrolls, 4. Arsenal shelf, 5. canon moves first.

Evan's power-order rule (Dec 9): original moves must NOT all be stronger than canon ones; mix them. The show's most iconic
moves sit later and stronger (if an original Ice-Make Sword were strongest, canon Lance would have to come later), but not
always: it depends on how iconic each show move is.

## Pick 5: the 46 new moves (names approved)
List and power for each: Claude Doc "Step 2.7 new moves: 2 per magic" https://claude.ai/artifact/LU4xFnrN3ggzjxp3ahJqwt
(36 canon, 10 original; wave 1 = starter power or a little above; originals weaker or utility; iconic moves kept back).
- One JSON per move in `data/arcaneguilds/magic/moves/`, listed in its school's `pool_moves`. Reuse the existing behaviors
  (projectile, hitscan, strike, cone, lane, burst, rain, wall, aura, bind, dash, blink, summon). Cooldown 20 t, cost 8-12.
- No terrain changes (ground cracks are decals). Every move works like it looks (AGENTS.md rule 10). `canon:false` on originals.
- Don't write the JSON until Evan approves the names (comments on the doc or in the thread).

## Pick 1: mastery stars
- `MagicData` schema 8: nested `mastery` block `{uses:{moveId:int}}` (main codec is at DFU's cap; nest after `loadout`).
- A use = a cast that hits a living target (practice dummy counts; the trial copy in practice writes back only mastery).
- Stars at 25 / 100 / 300 uses. Each star: -1 Mana cost (never below half) and +4% damage. Config in `progression.json`.
- Shown as 1-3 small stars on Techniques cards and in the Spell HUD slot corner; "★2 Ice-Make: Eagle" in the tooltip.
- New star -> the gold banner ("Eagle reached ★2"), same rate limit as new bests.

## Pick 2: moves that grow
- Pool move JSON gets `"grows_from": "<move id>", "grow_at": <stars>` (default 2). When the parent reaches that star,
  the child is learned (`LoadoutRules.learn`) with a banner "Ice-Make: Eagle grew into Ice-Make: Lance".
- Wave 1: each magic's two new moves grow from its two starters (move 1 -> its single-target child, move 2 -> the other).
- The Techniques tab shows a hint on a starter card only once it has a star: "Grows at ★2" (never names the child).

## Pick 3: Spell Scrolls
- Item `arcaneguilds:spell_scroll` with a `move` data component; name "Spell Scroll: <move>" and a school-colour seal.
- Right-click: a mage of that magic who hasn't learned it learns it (scroll used up). Anyone else: "Written in <magic>.
  Only its mages can read it." Scrolls stack to 16 and trade like any item. No drop sources in Phase 2.
- Op: `/fc scroll give <player> <move>`. Creative tab: none (ops give them).

## Pick 4: Arsenal shelf
- `ArsenalRules`: entries `{id, rarity}` in a nested `arsenal` block (same schema 8 bump). Rarities Common (grey),
  Uncommon (green), Rare (blue), Epic (purple), Legendary (gold). Capacity by rank: D 3, C 5, B 8, A 12, S 16; prestige keeps 16.
- Data: `data/arcaneguilds/magic/arsenal/<school>.json` lists entries (id, title, rarity, canon source). 2.7 ships the
  format and 2 entries per magic; 2.8 fills Celestial keys and Requip armours.
- Arsenal tab: slots coloured by rarity, empty slots up to capacity, padlocks past it with the rank that opens them.
- Hook + op: `ArsenalRules.grant(player, id)`, `/fc arsenal give <player> <id>` (refuses another magic's entry or a full shelf).

## Tests
- JUnit: mastery stars + cost/damage math, schema 7 -> 8 migration, grow trigger, scroll learn rules, arsenal capacity.
- GameTests (`Step27Tests`): hits add uses, star boost applies to cost, growing teaches the child, scroll consumed only by its
  own magic, `/fc arsenal give` refuses a full shelf, practice mastery writes back.
- Bench: Techniques cards with stars, Spell HUD stars, Arsenal shelf at D and S, a Spell Scroll item.

## Done when
CI green (build, gametest, bench), Claude reviews, Evan says merge. Don't bump mod_version.
