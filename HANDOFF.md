# HANDOFF — Phase 4 Part 2: Celestial Spirits Work Like Canon (`magic/p4-spirits-canon`)

- **Goal:** Upgrade every Celestial Spirit (`SpiritCompanions`, `SpiritCompanion`, spirit move JSONs, bench & GameTests) so each spirit's moves, role, dialogue, and AI match canon (verified against the Fairy Tail wiki).
- **Last agent:** Antigravity, 2026-12-21
- **Done:**
  - Branched `magic/p4-spirits-canon` cleanly from `origin/main` (`f50ab9e2`, includes PR #176).
- **In progress:**
  - Reading existing `SpiritCompanions.java`, `SpiritCompanion.java`, `celestial_spirit.json`, spirit move JSONs, and verifying canon behaviours against the Fairy Tail wiki.
- **Next:**
  1. Verify every spirit's canon details on the Fairy Tail wiki (Aquarius, Horologium, Taurus, Cancer, Virgo, Leo/Loke, Sagittarius, Scorpio, Gemini, Capricorn, Aries, Pisces, Libra, Lyra, Crux, Pyxis, Plue/Nikora, Ophiuchus, Caelum, plus silver keys).
  2. Restate plan & write any new name/text review file if needed (or implement moves/AI if all move IDs/names remain canon as specified).
  3. Build canon mechanics (`spirit_ai` / `SpiritCompanions` / `SpiritCompanion`, Horologium shelter & chat relay, Aquarius water/bottle requirement & AoE friendly-fire, Virgo dig launch & bind, Gemini last-spell copy at 70%, Crux search reveal, Pyxis compass, Caelum summoner-aimed beam, arrival/departure lines, etc.) + update move JSONs cleanly.
  4. Add NeoForge GameTests & `AutoBench` `spirits-canon-0..3` + `.github/workflows/ci.yml` `FCIMG` steps.
  5. Verify build, JUnit, GameTests, and CI `FCIMG` screenshots, then open draft PR for Claude's review.
- **Tests:** not yet run on this branch
- **How to run:**
  - `./gradlew build --no-watch-fs --console=plain`
  - `rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain`
