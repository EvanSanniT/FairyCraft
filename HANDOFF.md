# HANDOFF — Phase 4 Part 9a (step 4.18): magic guild hooks, stats/top commands, anti-farm

- **Branch:** `magic/p4-418` (branched from `origin/main` @ `319e5ed9`, Parts 0–6 merged)
- **Scope:** Phase 4 Part 9a (step 4.18) ONLY. Zero move JSONs, `tools/data/` generators, or looks touched (Codex owns Part 8; Part 7 waits for Part 8 and is parked on `origin/magic/p4-looks-sword_magic` @ `1cca02ed`).
- **Last agent:** Antigravity (Gemini), 2026-12-21

## Done
- **Guild magic job hooks (`guild/MagicRequests.java` + `GuildData.java` + `Requests.java`):**
  - 3 new task types alongside Brad's existing item & defense jobs (zero changes to Brad's systems):
    - `CAST_ELEMENT`: `"Cast N spells of element X"` (`Casting.java` calls `MagicRequests.onSpellCast`)
    - `BEAT_BOSS_SCHOOL`: `"Beat a quest boss with school Y"` (`QuestBridge.java` calls `MagicRequests.onQuestBossDefeated`)
    - `MASTERY_STARS`: `"Reach mastery Lv N on a spell"` (`Mastery.java` calls `MagicRequests.onMasteryLevel` + checks existing mastery)
  - Completing a job via `/guild magic <index>` pays **guild XP (`GuildData.addGuildXp`, saved as `guild_xp`, default `0`)**, guild fame (`+1`), player XP (`Progression.awardGuildJob`), Jewels, and Mana.
- **Anti-farm (`magic/progress/AntiFarm.java` + `Progression.java` + `Mastery.java`):**
  - Reuses `QuestRating.repeatShare(prior)` (halves each repeat per mob type per Minecraft day, floor **`10%`**).
  - Applies to non-boss `Mob` spell-hit XP, mob-kill XP, and spell mastery (via a fractional accumulator so `10` hits at the `10%` floor grant `1` full use instead of rounding permanently to `0`).
  - `Mastery.onHit` reads `AntiFarm.lastHitMult` so XP and mastery receive the exact same multiplier on every hit.
- **Leaderboards & player stats (`magic/progress/Leaderboards.java` + `ModCommands.java` + `Permissions.java` + `Duels.java`):**
  - `/fc top level|prestige|mastery|bosses|duels`: cached (`60 s` TTL), top `10`, persisted in `SavedData` (`arcaneguilds_leaderboards`) so offline players remain ranked. Gated under `Permissions.fc("top")` so `/fc` stays hidden from non-ops (`nodesareregisteredanddefaulttooperators`).
  - `/fc stats <player>`: school, level, prestige, Second Origin status, mastery stars, top 4 spells by use, and duel record (`W/L/D`). Existing `/fc stats get|auto|set` untouched.
  - Duel wins come from `LandData.record(uuid)`, invalidated on duel end; `IcedShell.seal` calls `Duels.callOff` (`End.DRAW`) before `spend(caster)`, so Iced Shell counts for nobody.
  - Documented `/guild magic <index>`, `/fc top <board>`, and `/fc stats <player>` in `docs/COMMANDS.md`.
- **Tests:**
  - `common/src/test/java/com/arcaneguilds/magic/Step418RulesTest.java` (JUnit).
  - `neoforge/src/main/java/com/arcaneguilds/neoforge/test/Step418Tests.java` (NeoForge GameTests).

## In progress
- Draft PR opened to `main`; stopping for Claude's review.

## Next
1. Claude reviews Draft PR for Part 9a (step 4.18).
2. Remove `HANDOFF.md` before final merge.
3. Resume Part 7 (`magic/p4-looks-sword_magic` @ `1cca02ed`, 1-line `Pose.ARM_THRUST` fix) once Part 8 merges.

## Tests
- `./gradlew build --no-watch-fs --console=plain`: **PASS** (12 s, 2026-12-21)
- `:common:test --no-watch-fs --console=plain`: **520/520 PASS** (`fail=0, skip=0`, 2026-12-21)
- `:neoforge:runGameTestServer --no-watch-fs --console=plain`: **593/593 PASS** (`All 593 required tests passed :)`, 2026-12-21)

## How to run
```bash
./gradlew build --no-watch-fs --console=plain
rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain
```
