# HANDOFF: Phase 3, step 3.2 Teachers and sources (+ 3.1 follow-ups)

- **Model:** GPT-6.2 Astra (Evan, Dec 10).
- **Plan:** [docs/magic/phase-3-plan.md](docs/magic/phase-3-plan.md) sections 0-3 and step 3.2. Names: [docs/magic/research/phase3-canon.md](docs/magic/research/phase3-canon.md) R5 and the dragon table.
- **Last agent:** Claude, 2026-12-10 (building 3.2 itself; Codex ran out of tokens).
- **Progress:** Part A done (checkpoint 1). Part B code written in checkpoint 2 (Claude): `LostSources` (data + trial engine), `LostTeacher` (one entity class, 3 types), `TeacherSpawns` (spawn task + SavedData + rumours), `LostItem` (7 lacrima, 4 tomes, 11 memento scarves), `LostHooks` (wiring + loot), `TeacherFx` (bodies, lair marks, fly-off streak), `/fc teacher spawn|where|rumour`, `/fc lost tartaros`, 15 `lost_sources/*.json`, `Step32RulesTest`, `Step32Tests`. Needs CI; then PR + report. Original names (scarves, rumour lines, teacher names) need Evan's OK.
- **Branch:** `magic/step-3.2-teachers`, from `magic/step-3.1-lost-engine` (PR 78, not merged yet). When PR 78 merges, merge its base into this branch.

## Read first (only these)

1. AGENTS.md sections 2, 3, 3a, 7. Plan section 0 (incl. rule 8: end your report with recommendations).
2. Plan step 3.2 in full, plus section 1 rows "Getting Lost Magic", "Dragon Slayer generations", "Devil Slayer", "Slayer extras", "More extras".
3. From 3.1: `magic/LostMagic.java` (offer/accept API), `magic/SlayerPassives.java`, `MagicData.Lost`. Entity pattern: `IceWallPart` in `core/registry/ModRegistry.java`. Loot pattern: any `data/arcaneguilds/loot_table` file.

## Part A: 3.1 follow-ups (Evan picked all six, Dec 10) — do these first, small

1. **Offer card preview:** the K-menu offer card shows the Lost Magic's element colour, role, and its 2 starter spells with one-line descriptions (from the school JSON `starter_moves` titles + lang; until moves exist, use the canon names from research R1 as lang strings).
2. **Lost Magic seal:** Lost mages' over-head rank seal gets a gold trim (reuse the existing rank seal render; add a `lost` flag to the rank broadcast).
3. **Visible meals:** on every meal (spell eaten or world element), play a small element-tinted "chomp" burst (existing particle toolkit, our own sprites) and a crunch sound (new `sounds.json` entry with subtitle "Slayer eats").
4. **Full HUD icon:** while Full, a small icon of the Slayer's element next to the spell bar with a 10 s countdown ring; disappears when Full ends.
5. **Funny motion sickness:** while sick, own-screen gentle green tint + wobble (off with reduced motion) and subtitle "Ugh… (motion sick)".
6. **Undo window:** `/fc lost undo <player>` (op level 2) within 60 s of a switch restores the exact pre-switch MagicData snapshot (kept in memory only, not saved).

## Part B: step 3.2 (as written in the plan)

Teachers (`DragonTeacher`, `ShrineKeeper`, `MirrorDemon`), multiloader-safe spawn task, `lost_sources/*.json` trials (1st gen training with affinity, 3rd gen quests + lacrima + easy duel), rare lacrima and tome loot, rumours, server moment + fly-off, mementos, Devil Slayer locked behind `tartaros_reached`, op commands `/fc teacher spawn|where` and `/fc lost tartaros`. No blocks or structures. Batch original names (mementos, rumour lines, Lightning/Poison dragons) to Evan before shipping them.

## Done when

Plan 3.2 acceptance + Part A visible in screenshots, CI green, report with AGENTS.md section 7 **plus 3-6 numbered recommendations with your picks**. No merge without Evan's or Brad's yes.

## Tests

None yet for 3.2.

## How to run

`./gradlew build`, `./gradlew :common:test --tests '*Step32*'`, `./gradlew :neoforge:runGameTestServer`, then `/fc teacher spawn fire_dragon` in a dev client.
