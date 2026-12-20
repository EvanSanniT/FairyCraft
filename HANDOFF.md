# Step 4.9 Magic items, drops and world finds

- **Last agent** Codex, 2026-12-20 UTC.
- **Goal** [Phase 4 section 5b](docs/magic/phase-4-plan.md#5b-collect-them-all-the-move-dex-and-exploring-evan-dec-19-2030-utc). Add 150 equipment entries and 360 spells across the 30 empty Arsenal schools, plus exploration, drops and quest integration.
- **Done** Names checkpoint `8a89bbd`, approved-name audit `602016f`. The Wiki returned HTTP 402, so the ten unconfirmed spell titles became originals under Evan's condition. PR 158 merged at `c85935b`; main is integrated.
- **In progress** Generate the 150 items and 360 spells from the approved names and existing move donors. Verify exact IDs, item requirements, rarity counts, reach, balance and catalog size.
- **Next** Wire mob, armour-cache, guild and quest rewards through a shared award path; add anti-farming and configurable chest and lair finds. Cover the normal paths in GameTests and capture one item spell per school.
- **Tests** Names and reserved IDs checked against the proposed pool wave. Full build, JUnit, GameTests and client captures pending.
- **How to run** `./gradlew build :neoforge:runGameTestServer`. Capture flags will be recorded when the bench is ready.
