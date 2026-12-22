# HANDOFF: rest of Phase 4 (steps 4.14 and 4.15)

- **Last agent:** Claude, 2026-12-22
- **Goal:** steps 4.14 and 4.15 of docs/magic/phase-4-plan.md. 4.16 is already done (every school has 30 or more pool moves).
- **Split:** Gemini builds story arcs 12-14, town/guild/crafting quests and mastery trials on `magic/step-4.14-story-3`. This branch (Claude) builds the tournament, weekly themes, seasons, Player Request Board, and all of 4.15.
- **Names:** NAMES-4.14.md, all approved by Evan (Dec 22, 08:09 UTC). Delete it and this file before merging.
- **Done:** `quest/` SeasonRules, Seasons, CupRules, MagicCup, Arena, PlayerRequests, SaintRules, Saints, FaceCountdown, FaceStatue; quest tasks `gate` and `face`; Tartaros chapter (`tools/data/story415.py`); docs; `Step414RulesTest`, `Step414Tests`.
- **Next:** green GameTests, look at the Face in game, Evan's yes. After Gemini's arcs merge: `requires` in story415.py becomes `sun_village`. After PR 206 merges: `Duels.match` needs the fair-duel arguments, and the Cup should use fair terms.
- **Avoid:** `magic/client/fx` until PRs 204 and 207 are on main; `land/Duels.java` also changes in PR 206, so keep edits there small.
