# HANDOFF: Step 1.5 — Server ready to host (`#22`)

- **Plan section:** [Step 1.5: make the server ready to host](docs/magic/codex-implementation-plan.md#L283-L301) (`issue #22`, branch `server/step-1.5-hosting`)
- **Last agent:** Antigravity (Gemini 4 Hydrogen (XHigh)), 2026-12-07 23:03 CST
- **Quota status:** ~`38%` remaining (`quota_resets: 2026-12-08T08:49:58Z`), paused cleanly before Step 1.5 edits per Evan's handoff check.

## Done
- Merged Step 1.4 (`magic/step-1.4-new-schools`) into `main` at `4431260` (dropped previous `HANDOFF.md` at `01c06fe` prior to squash merge). All Steps 1.1–1.4 (20 starting schools, 40 starter moves, `PracticeArena`, `StarterBalanceSheetTest`, Phase 1 VFX/sounds/models) are now on `main`.
- Created and pushed branch `server/step-1.5-hosting` from `main` (`4431260`).
- Verified via source grep (`common/src/`, `fabric/src/`, `neoforge/src/`) that no `server/` folder, `arcaneguildsMagicPvP` gamerule, `arcaneguilds-server.toml` config, or protocol/version handshake check exists yet.

## In progress
- Ready for Step 1.5 (`#22`) implementation; no code changes started yet on `server/step-1.5-hosting`.

## Next
1. **Server config & PvP gamerule (logic first + tests):**
   - Add loader-neutral `config/arcaneguilds-server.toml` support in `common` (`magicPvP`, per-school enable flags, cooldown multiplier, damage multiplier) using Architectury / pure-Java config I/O (zero `net.neoforged` / `net.fabricmc` imports in `common`).
   - Add `arcaneguildsMagicPvP` gamerule (default `true`) and wire it cleanly with config + `CastTargets.enemy` and `ArcaneGuilds.blocksDamage` (while keeping 0.8.0 saves working and never breaking/placing terrain blocks).
2. **Protocol / build mismatch guard:**
   - Add a client/server protocol & version compatibility check (`ModNetwork` / loader join or configuration handshake) that disconnects mismatched clients with a clear message naming the needed version/build.
3. **Server pack & workflow/docs updates:**
   - Add `server/`: `server.properties.example` (PvP on, view distance 8, simulation distance 6, whitelist on), `start-neoforge.sh`/`.bat`, `start-fabric.sh`/`.bat` (`-Xms4G -Xmx6G` defaults + Aikar's G1 flags), `backup.sh` (`save-off`, `save-all`, timestamped zip, retain last 14, `save-on`, cron example), and `server/README.md` replacing `magic-update/SERVER.md`.
   - Update `.github/workflows/release.yml` (currently copies `magic-update/SERVER.md` at line 66) to package `server/` files into the Server ZIPs.
   - Update root `README.md` with Step 1.5 server hosting / config / roadmap / module-layout notes without reverting Step 1.4 updates.
4. **Tests & verification:**
   - Add JUnit tests in `common/src/test` and NeoForge GameTests in `neoforge/src/main/java/com/arcaneguilds/neoforge/test/` for `arcaneguilds-server.toml`, school enable flags, multipliers, `arcaneguildsMagicPvP`, and protocol/version check.
   - Run `./gradlew clean build :neoforge:runGameTestServer --no-daemon`, smoke-test Fabric and NeoForge dedicated server startup + 2-client PvP / backup flow, verify CI on `server/**`, update `HANDOFF.md`, and report to Evan (`AGENTS.md` §7) before merging to `main`, bumping `mod_version` (`0.8.2` -> `0.8.3`), tagging, or running **Actions → Release**.

## Plan vs current `main` alignment (`AGENTS.md` wins where docs differ)
- **CI & Releases:** `.github/workflows/ci.yml` (`build`, `gametest` on `server/**`, `bench` on `magic/**` + PRs) and `.github/workflows/release.yml` already exist, and `AGENTS.md` specifies `releases/` is committed by `Actions → Release` — do **not** gitignore `releases/` or replace CI with a conflicting workflow.
- **Pinned versions (`gradle.properties`):** `minecraft_version=1.21.1`, `mod_version=0.8.2`, `architectury_api_version=13.0.8`, `fabric_loader_version=0.16.14`, `fabric_api_version=0.116.19+1.21.1`, `neoforge_version=21.1.268`.
- **Controls already in `main`:** Shift + mouse wheel picks slot, **R** casts, **V** leaves forms, **K** opens the Ledger (plan section 7 bullet 7 still mentions old Z/X draft; match current repo controls).
- **Existing hooks in `common`:**
  - `CastTargets.enemy` (`common/src/main/java/com/arcaneguilds/magic/CastTargets.java`) checks `p.server.isPvpAllowed()`, `p.canHarmPlayer(mage)`, and `!GuildData.get(p.server).sameGuild(...)`.
  - `ArcaneGuilds.blocksDamage` (`common/src/main/java/com/arcaneguilds/core/ArcaneGuilds.java`) gates magic damage on `CommonEvents.friendlyFire`, `DefenseRequests.blocksDamage`, and `WardenWard.blocksDamage`.
  - `ModNetwork` (`common/src/main/java/com/arcaneguilds/core/network/ModNetwork.java`) defines `Intent`, `State`, and `Effect` payloads via Architectury `NetworkManager`.

## Environment & workspace notes
- **Git:** use `/Library/Developer/CommandLineTools/usr/bin/git` on this machine.
- **Java 21:** `JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home"`.
- **Gradle + iCloud Drive:** run `clean` before `build` / `:neoforge:runGameTestServer` after editing `common` so stale/duplicate files in `*/build/` do not cause `NoSuchMethodError` or `ModJarMetadata` failures.
- **Staging:** `common/logs/` is untracked locally — never run `git add common/`; stage explicit paths (`common/src/`, `server/`, etc.).
- **Local bench display:** `:neoforge:runBenchClient` / `:fabric:runBenchClient` need an active local display (`glfwGetPrimaryMonitor`); headless CI runs them automatically on PRs.
- **Hard rules (`AGENTS.md` §2):** never push to `main`, merge, bump `mod_version`, tag, release, or close issues (`#12`, `#22`) without Evan's explicit yes. Delete `HANDOFF.md` in the final commit right before Evan approves merging `server/step-1.5-hosting` to `main`.

## Tests
- Inherited baseline on `main` (`4431260`, Step 1.4): `./gradlew clean build :neoforge:runGameTestServer --no-daemon` passed (`81/81` JUnit, `63/63` NeoForge GameTests) + GitHub Actions CI run `47987481389` green (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`).

## Decisions and open questions
- None blocking Step 1.5 implementation; protocol check design (Fabric/NeoForge configuration-stage or login handshake vs Architectury payload mismatch handling) should be decided at Step 1.5 start and verified on both dedicated loaders.

## How to run
```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :neoforge:runGameTestServer --no-daemon
```
