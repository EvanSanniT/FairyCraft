# HANDOFF: Step 1.5 — Server ready to host (`#22`)

- **Plan section:** [Step 1.5: make the server ready to host](docs/magic/codex-implementation-plan.md#L283-L301) (`issue #22`, branch `server/step-1.5-hosting`)
- **Last agent:** Claude (Opus 5.5), 2026-12-08 ~05:30 UTC, picking up from Antigravity/Gemini's handoff below.

## Done (Claude, this checkpoint)
- **Server pack `server/`:** `server.properties.example` (pvp on, view 8, simulation 6, whitelist + enforce, online-mode), `jvm-flags.txt` (Aikar's G1 flags; dropped `G1RSetUpdatingPauseIntervalMillis`, obsolete on Java 21), `start-neoforge.sh/.bat` (`@libraries/.../unix_args.txt` / `win_args.txt`), `start-fabric.sh/.bat` (`fabric-server-launch.jar` or `fabric-server-mc.*.jar`), `MIN_RAM`/`MAX_RAM` (4G/6G). Scripts copy the example to `server.properties` on first start; `eula.txt` is left for the owner.
- **`server/backup.sh`:** pauses saving through RCON (`mcrcon`) or the `fairycraft` tmux session (`save-off`, `save-all flush`, wait, zip, `save-on`), else backs up as stopped; excludes `session.lock`; keeps newest `KEEP=14`; cron line in the header and README. Tested locally: rotation, restore by unzip, and the tmux path (console got `save-off`, `save-all flush`, `save-on`).
- **`server/README.md`** replaces `magic-update/SERVER.md` (deleted). Release workflow copies `server/` into each Server ZIP. README/CONTRIBUTING links updated.
- **Server config** `config/arcaneguilds-server.toml`: `core/config/ServerConfig` (plain-Java TOML subset parser/writer, JUnit `ServerConfigTest`) + `ServerSettings` (loads on `SERVER_STARTING`, rewrites the file when a school is missing, resets on stop). `magicPvP`, `cooldownMultiplier`/`damageMultiplier` (0.1–10, applied in `Move.cooldown()/damage()`), `[schools]` flags (blocked in Ledger bind, Practice Arena "try" and `Casting.input`).
- **Game rule `arcaneguildsMagicPvP`** (default true): registered per loader because vanilla's `BooleanValue.create` is package-private (NeoForge: `GameRules.register` + `BooleanValue.create` via NeoForge's AT; Fabric: `GameRuleRegistry` + `GameRuleFactory`). `CastTargets.enemy` hits players only with server pvp AND config AND rule.
- **Build check:** `core/network/BuildCheck` (plain Java, `PROTOCOL = 9`, JUnit `BuildCheckTest`) + `Handshake` (new C2S `arcaneguilds:hello` payload sent on `CLIENT_PLAYER_JOIN`; server kicks a wrong protocol/version/loader at once, and a client that says nothing within 10 s, with "This server runs FairyCraft X for Loader..."). Exempt: singleplayer host, `GameTestServer`.
- **GameTests** `neoforge/.../test/ServerTests.java` (batch `server-settings`): PvP needs server pvp + rule + config; multipliers; turned-off school can't cast; build check leaves test players alone.

## In progress
- Nothing half-done. CI green on 517f6cd (build both loaders, all JUnit, all NeoForge GameTests incl. the 4 new `ServerTests`). The bug CI caught: `School.id` is `arcaneguilds:fire`, so the config keys schools by bare name via `ServerSettings.key(School)`.

## Next
1. **Real-machine smoke test (Phase 1 gate, needs Evan/Brad):** each loader's dedicated server from `server/start-*.sh`, two clients cast at each other with PvP on, `/gamerule arcaneguildsMagicPvP false` stops it, a 0.8.2 client gets the "This server runs FairyCraft ..." message, `backup.sh` then restore.
2. Report to Evan (done in chat, Dec 8). Only with his yes: delete this HANDOFF, merge to `main`, bump `mod_version` to 0.8.3, run Actions → Release (the Server ZIP now carries `server/`).
3. Not done (optional): root README server section beyond the existing "Hosting a server" link.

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
