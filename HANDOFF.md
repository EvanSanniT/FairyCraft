# Step 4.9 Magic items, drops and world finds

- **Last agent** Claude, 2026-12-20 UTC (took over from Codex at c5dc6d1).
- **Goal** [Phase 4 section 5b](docs/magic/phase-4-plan.md#5b-collect-them-all-the-move-dex-and-exploring-evan-dec-19-2030-utc). Add 150 equipment entries and 360 spells across the 30 empty Arsenal schools, plus exploration, drops and quest integration.
- **Done** Names checkpoint `8a89bbd`, approved-name audit `602016f`. The Wiki returned HTTP 402, so the ten unconfirmed spell titles became originals under Evan's condition. PR 158 merged at `c85935b`; main is integrated.
- **In progress** Claude: magic/ItemFinds + ItemSatchel (5 rarity satchels). Drops: bosses always (tag bosses, +1 band), mini-bosses 15% (tag mini_bosses), monsters 0.2%; anti-farm (player hit in last 5 s, not packed 3+ per 1.5 blocks, repeat share 1/(1+n/4) per type per 64x64 area, 10 min); once per item (extra arcaneguilds.items_earned), duplicates pay 10/20/40/80/160 Jewel. Chests: data/arcaneguilds/magic/item_finds.json groups -> loot_table/item_finds/<group>.json. Board jobs 10%/3%, Armour.rewardBoss + Lost teacher lesson give satchels. GameTests Step49Tests.
- **Next** After PR 159 (4.4) merges: add a quest reward field `item_satchel` (rarity) next to `cache` and use it in a few quests. Bench: one item spell per school contact sheet. Then draft PR, Claude review notes, Evan.
- **Tests** Names and reserved IDs checked against the proposed pool wave. Full build, JUnit, GameTests and client captures pending.
- **How to run** `./gradlew build :neoforge:runGameTestServer`. Capture flags will be recorded when the bench is ready.
