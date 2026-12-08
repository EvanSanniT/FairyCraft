# HANDOFF: Step 1.5 — Server ready to host (`#22`)

- **Plan section:** [Step 1.5: make the server ready to host](docs/magic/codex-implementation-plan.md#L283-L301) (`issue #22`, branch `server/step-1.5-hosting`)
- **Last agent:** Antigravity (Gemini 4 Hydrogen (XHigh)), 2026-12-07
- **Quota status:** `38%` remaining (`quota_resets: 2026-12-08T08:49:58Z`); handoff threshold is `15%`.

## Done
- Merged Step 1.4 (`magic/step-1.4-new-schools`) into `main` at `4431260` (dropped previous `HANDOFF.md` at `01c06fe` before merge).
- Created branch `server/step-1.5-hosting` from `main` (`4431260`).

## In progress
- Preparing to implement Step 1.5 (#22); paused to answer Evan's timing/completion question.

## Next
1. Implement loader-neutral `config/arcaneguilds-server.toml` (`magicPvP`, per-school enable flags, cooldown & damage multipliers) and `arcaneguildsMagicPvP` gamerule (default `true`).
2. Add protocol/version compatibility check with a clear disconnect message naming the required version/build when mismatched clients join.
3. Add `server/` hosting pack (`server.properties.example`, `start-neoforge.sh`/`.bat`, `start-fabric.sh`/`.bat`, `backup.sh`, `server/README.md` replacing `magic-update/SERVER.md`) and update `.github/workflows/release.yml` server ZIP packaging + root `README.md` as needed.
4. Add unit tests + NeoForge GameTests (`config`, `arcaneguildsMagicPvP`, protocol version/mismatch), run `./gradlew clean build :neoforge:runGameTestServer`, smoke-test dedicated servers on Fabric & NeoForge, and verify CI.

## Tests
- Inherited from `main` (`4431260`, clean before Step 1.5 edits): `./gradlew clean build :neoforge:runGameTestServer` last passed at Step 1.4 (`81/81` JUnit, `63/63` NeoForge GameTests) + CI run `47987481389`.

## Decisions and open questions
- Confirming whether to finish Step 1.5 now under remaining `38%` quota (stopping at `<= 15%`).

## How to run
```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :neoforge:runGameTestServer --no-daemon
```
