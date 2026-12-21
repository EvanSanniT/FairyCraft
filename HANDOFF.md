# HANDOFF — Phase 4 Part 2: Celestial Spirits Work Like Canon (`magic/p4-spirits-canon`)

- **Goal:** Upgrade every Celestial Spirit (`SpiritCompanions`, `SpiritCompanion`, client overlays, bench showcases & GameTests) so each spirit's moves, role, dialogue, and AI match canon (verified against the Fairy Tail wiki).
- **Last agent:** Antigravity, 2026-12-21
- **Done:**
  - Branched `magic/p4-spirits-canon` cleanly from `origin/main` (`f50ab9e2`, includes PR #176).
  - Audited all 42 keys + moves and checked Fairy Tail wiki behaviors (Horologium shelter/relay, Aquarius water gate/ally sweep, Taurus axe knockback/rampage, Cancer rapid multi-hit cuts, Virgo invisible burrow/launch, Leo Regulus free gate, Sagittarius 3-5 arrows/bullseye, Scorpio sand tornado blind/push, Gemini GUARD start + 70% last-spell mimicry, Capricorn kick combo/guard, Aries soft wool slow/cushion, Pisces twin bites/whirlpool, Libra pin vs lift/balance, Lyra GUARD + Mana song/lullaby, Crux doze/glow reveal, Pyxis compass/party speed, Plue non-fighter, Ophiuchus coil/lunge, Caelum summoner-aimed beam, plus all 23 other silver keys honoring JSON effects/burn/pin/heal).
  - Implemented `SpiritCompanion` synced AI states, `SpiritCompanions` canon profiles & mechanics, `Quests` target helpers (`isQuestFoe`, `trackedTargetPos`), `ArcaneGuilds` (`ChatEvent.RECEIVED` Horologium relay + `blocksDamage`), tiny 3-line hooks in `Casting.java` (`input`, `startCast`, `commit` — zero changes to balance/cooldown/hold systems), `CompanionFx` + `LookScenes` + `AutoBench` `spirits-canon-0..3` showcases, and `Step48Tests` GameTests.
- **Shared files touched:** `Casting.java` (3 single-line calls in `input`, `startCast`, `commit`), `ArcaneGuilds.java`, `Quests.java`, `AutoBench.java`, `LookScenes.java`, `CompanionFx.java`, `TeacherFx.java`, `.github/workflows/ci.yml`, `Step48Tests.java`.
- **In progress:** Running `./gradlew build` + `:neoforge:runGameTestServer`.
- **Next:**
  1. Fix any compile/test issues if reported, re-verify JUnit & GameTests.
  2. Open draft PR to `main`, wait for CI (`bench (neoforge)` `spirits-canon-0..3`), inspect screenshots, and stop for Claude's review.
- **Tests:** pending initial build & GameTest run
- **How to run:**
  - `./gradlew build --no-watch-fs --console=plain`
  - `rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain`
