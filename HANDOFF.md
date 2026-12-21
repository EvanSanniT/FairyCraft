# HANDOFF — Phase 4 Part 2: Celestial Spirits Work Like Canon (`magic/p4-spirits-canon`)

- **Goal:** Upgrade every Celestial Spirit (`SpiritCompanions`, `SpiritCompanion`, client overlays, bench showcases & GameTests) so each spirit's moves, role, dialogue, and AI match canon (verified against the Fairy Tail wiki).
- **Last agent:** Antigravity, 2026-12-21
- **Done:**
  - Branched `magic/p4-spirits-canon` cleanly from `origin/main` (`f50ab9e2`, includes PR #176).
  - Audited all 42 keys + moves and checked Fairy Tail wiki behaviors:
    - **Horologium (`GUARD`):** 6 s Shelter (blocks up to 3 hits, blocks casting, relays chat as `Horologium: "<text>," says <player>`, exits early on X / cast key, 0 Mana drain while sheltering, 12 s cooldown so it cannot be chained per Part 4 rule F3). *Wiki note:* Horologium in canon shields both Lucy and occasional allies/responds automatically to danger; here single-summoner shelter is modeled cleanly with automatic trigger when pressed + explicit Shelter cast.
    - **Aquarius (`AREA`):** Requires water within 6 blocks or a water bottle/water bucket in inventory (refuses with a message otherwise). Tidal Wave sweeps all nearby entities including party/guild allies for reduced damage, knocking the summoner back without hurting them.
    - **Taurus (`MELEE`):** Wide axe sweep with strong knockback + Rampage charge.
    - **Cancer (`MELEE`):** Fastest melee spirit (`gap 22` ticks, `chaseSpeed 1.38`) with 5 rapid multi-hit scissor cuts.
    - **Virgo (`AMBUSH`):** Dig hides underground (no block edits) and erupts beneath the target, launching them up + Chain Bind (`pin`).
    - **Leo (`MELEE`):** Strongest Zodiac melee with free open gate (`0` drain) and charged Regulus Impact.
    - **Sagittarius (`RANGED`):** Multi-arrow volley (4 arrows) + long precise Bullseye shot.
    - **Scorpio (`AREA`):** Sand Buster line wave pushing and briefly blinding foes.
    - **Gemini (`GUARD` at start):** Touches the summoner on Copy (`gemini_copy`), locking onto the summoner's last cast spell at 70% power and switching active fighting range/role dynamically. *Wiki note:* canon Gemini mimics the caster's appearance/voice as well as magic; here Gemini takes on the copied spell's element/tint and fires it at 70% power.
    - **Capricorn (`MELEE`):** Rapid 3-hit martial-arts kick chain while guarding near the summoner.
    - **Aries (`GUARD`):** Wool slows foes and applies brief Resistance + Knockback Resistance cushion to the summoner and nearby allies.
    - **Pisces (`AREA`):** Twin dark/light fish bites in a rapid 2-hit circle + whirlpool crush.
    - **Libra (`AREA`):** Gravity Change alternates heavy ground pin (`pin` + Slowness) and upward Levitation; Balance clears negative effects and cushions the party.
    - **Lyra (`GUARD`):** Song heals allies and restores Mana over 5 s; Lullaby applies drowsy Slowness + Weakness to foes.
    - **Crux (`GUARD`):** Search dozes 3 s (`0` Mana drain during doze and active 10 s reveal, `40`-tick wake-up pause so revealed foes stay alive cleanly), then applies 10 s Glowing to invisible/hostile/quest targets and reports the nearest quest target's distance/coords; Southern Cross stays.
    - **Pyxis (`GUARD`):** Compass aims toward the nearest foe or tracked quest target and grants Speed to nearby party members.
    - **Plue / Nikora (`GUARD`):** Canon non-fighter — Cheer gives Regen; Shiver deals 0 combat damage with a brief pin/stun.
    - **Ophiuchus (`AMBUSH`):** Long Snake Strike lunge + Coil bind and periodic squeeze damage.
    - **Caelum (`RANGED`):** Weapon-form Beam fires along the summoner's exact eye/aim vector rather than the spirit entity's position. *Wiki note:* canon Caelum morphs between sword and cannon; firing along the summoner's aim models Caelum wielded by its mage.
    - Other 23 silver keys retain their roles with move JSON effects, knockback, stun/pin, heal, and lane/area logic honored.
    - Short original arrival and departure dialogue lines added for every Zodiac + canon named spirit.
  - Built client overlays in `CompanionFx.java` (Horologium shelter ring/aura, Crux doze halo, Gemini copy halo), `LookScenes.java` + `AutoBench.java` `spirits-canon-0..3` showcase jobs, and `.github/workflows/ci.yml` `FCIMG` export for `spirits-canon-*-powerups-day-release`.
  - Added 6 new NeoForge GameTests in `Step48Tests.java` covering Horologium, Aquarius, Virgo, Gemini, Crux, and Caelum + Plue.
- **Shared files touched:**
  - `common/src/main/java/com/arcaneguilds/magic/Casting.java` (ONLY 3 tiny single-line delegation calls: `SpiritCompanions.interceptInput(p, action)` in `input`, `if (SpiritCompanions.sheltered(p)) return;` in `startCast`, and `SpiritCompanions.noteLastSpell(p, m);` in `commit`; untouched `balance.json` and move JSONs)
  - `.github/workflows/ci.yml` (added `spirits-canon-0..3` `FCIMG` lines in `bench (neoforge)`)
  - `common/src/main/java/com/arcaneguilds/core/ArcaneGuilds.java`, `common/src/main/java/com/arcaneguilds/quest/Quests.java`, `common/src/main/java/com/arcaneguilds/magic/client/{AutoBench,LookScenes,CompanionFx,TeacherFx}.java`, `neoforge/src/main/java/com/arcaneguilds/neoforge/test/Step48Tests.java`.
- **In progress:** Pushing final checkpoint, opening Draft PR to `main`, and waiting for CI (`bench (neoforge)` `spirits-canon-0..3`).
- **Next:**
  1. Wait for GitHub Actions CI (`build`, `gametest`, `load-test`, `bench (fabric)`, `bench (neoforge)`).
  2. Download `bench (neoforge)` log, decode & visually inspect `spirits-canon-0..3` `FCIMG` PNGs.
  3. Stop for Claude's review.
- **Tests (verified 2026-12-21):**
  - `./gradlew build --no-watch-fs --console=plain`: **PASS** (`checkCommonImports`, `checkMagicLook`, `:common:test`, `:fabric:build`, `:neoforge:build`)
  - JUnit (`:common:test`): **510/510 passed** (`0` failures, `0` skipped)
  - NeoForge GameTests (`:neoforge:runGameTestServer`): **566/566 passed** (`0` failures)
- **How to run:**
  - `./gradlew build --no-watch-fs --console=plain`
  - `rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain`
