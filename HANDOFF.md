# HANDOFF: Step 2.3, levels, ranks and XP (ships in 0.8.9)

Status: **not started**. Spec by Claude, code by Gemini. This branch starts from the step 2.2 branch (PR 56, not merged yet);
once PR 56 is on main, merge main into this branch (no rebase). Read AGENTS.md first. Push WIP checkpoints here often.
Scope: magic system only. No quests, no S-Class Trial, no guild-job content (only the hook).

## Rules (Evan)
- Level 1 to 100 per run. Ranks by level: **D 1-49, C 50-59, B 60-69, A 70-84, S 85-100** (Evan: cut-offs stay).
- Total XP to reach level L = `L^3 / 20 x (1 + 0.2 x prestige)` (each prestige is harder). Shown as "Lv 63 · B".
- XP never drops (not on death). Level 100 stops gaining until the prestige action (step 2.11).
- `prestige` field 0-5 is added now (save only, set by op command); step 2.11 builds the real prestige.

## XP sources (all in `data/arcaneguilds/magic/progression.json`, tunable)
| Source | XP | Limit |
| --- | --- | --- |
| Move hits a mob | 4 per target | 3 targets per cast count |
| Move kills a mob | `10 x max health / 20`, min 5, max 60 | bosses tag: 200, once per boss type per in-game day |
| Move hits a player | 6 | once per attacker+target pair per 60 s |
| **Win a clash or struggle** (Evan approved) | 15 | 10 per minute |
| **Break free from a trap** (Evan approved) | 10 | uses the existing 2 s cooldown |
| Guild job completed: hook only, `Progression.awardGuildJob(player)` | 300 | content later |
| Practice dummy | 2 per hit | 400 per in-game day |

## Tasks
1. `progress/XpCurve`, `progress/MageRank` (+ colours), `progress/Progression` (award, level-up, rank-change events), JUnit for curve, boundaries, prestige factor.
2. `MagicData` schema 3 -> 4: `level`, `xp`, `prestige`. Migration test from schema 3. Old `MageLevel` level n -> new level `5n`, capped at 49.
   **Remove `MageLevel`** and its damage/mana scaling: `Power.playerDamageFor` = raw x damageMultiplier; `maxMana()` = `power.json max_mana`.
   Update any balance/GameTest expectations that relied on MageLevel.
3. **Rank-up moment** (Evan approved): big seal flash in the new rank's colour around the player, a stamp sound, rank seal on the HUD,
   server chat line "<name> is now a C-Class Mage". VFX visible to everyone nearby (fx packet), HUD part only on own screen.
4. **Rank and prestige always over your head** (Evan, Dec 9 02:42 UTC: "your rank should consistently show over your head and your prestige level"):
   a small ink-outlined rank seal (D/C/B/A/S in rank colour) next to the name tag of every mage, permanently, plus the prestige numeral
   (I-V, gold) when prestige > 0. Synced to all tracking players (add rank + prestige to the tracked-entity sync, not only the owner's
   sync). Respect vanilla name-tag hiding (sneaking, invisibility, scoreboard team rules). On the rank-up, the seal pops bigger for 5 s.
   Bench shot: two mages at different ranks/prestige, day and night.
5. **Practice dummy damage readout** (Evan approved): above the dummy, "DPS 5s: 34.2 · last hit 12" for the owner, rolling 5 s window.
6. **Low-health warning** (Evan approved): the HUD HP bar pulses red below 25 % max HP (respects the reduced-motion setting: steady red instead).
7. HUD: level, rank and a thin XP bar in the side panel. Fix the bench so its fake mage shows 100 HP (it currently shows 20/20).
8. Op commands: `/fc rank get|set <player> <level>`, `/fc xp add <player> <n>`, `/fc prestige set <player> <0-5>`.

## Tests
GameTests: zombie kill gives XP; clash win and break-free give XP; Lv 49 -> 50 fires D -> C and the chat line; Lv 100 stops;
XP survives relog, death, dimension change; PvP pair limit; dummy readout updates; another player receives the rank/prestige sync.
JUnit: curve, ranks, prestige factor, schema 3 -> 4 migration.

## Done when
CI green (build, gametest, bench both loaders), Claude reviews, Evan says merge. Don't bump mod_version.
