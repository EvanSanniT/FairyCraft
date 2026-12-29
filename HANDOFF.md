# Quest and faction playtest pass

Codex • 2026-12-28

Created from main. Inspecting story encounters and rewards first. Next: single-use rewards, quest completion checks, portable storage, squads in all three factions, original NPC appearance variants and shared dragon appearance. Verify with build, GameTests and both client benches. Tests pending.

Reward and squad checkpoint. Successful caches, satchels, scrolls and Lost unlocks consume one even in creative. Invalid hands fail. World finds remain private per player. /squad shares /party membership for all paths. Quests recheck non-collection tasks, cumulative deliveries and persisted auto-turn-ins. Next backpack, visual work and coverage. Local Gradle wrapper lock denied. Tests pending.

Backpack checkpoint. Eight leather around a chest. Open either hand, 27 physical slots, saves on change, rejects nesting and moving the active pack. Original cuboid item model. Next shared dragon model, NPC equipment and tests.

Visual checkpoint. Story bosses black_dragon and eclipse_dragon use the teacher rig with distinct palettes. Residents share the fighter equipment layer with additional books, packs and sashes. Original costumes only. Enabled the existing content-pictures bench for this branch. Waiting for CI. Next audit all quest chains, add inventory and squad tests.

Coverage checkpoint. Java 21 common and new NeoForge GameTest sources compile directly against cached Loom libraries. 112/112 quest JUnit tests passed, including the prerequisite traversal and skin/recipe checks. GameTests cover the live target registry, last-use reward replay, bag identity/storage and light/dark/Council squads. CI, wider JUnit run and screenshots still to check. No claim of a complete manual playthrough.
