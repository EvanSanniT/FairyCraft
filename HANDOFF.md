# HANDOFF: server safety for a public launch (goal: 200 players)

**Goal:** Evan, Dec 24 2026: get the server ready for at least 200 public players, grief protection first, no bot load test.
**Last agent:** Claude, Dec 24 2026.

## Done
- `moderation` package: `/report`, `/staff reports|mute|unmute|tempban|unban` (Moderation), block log with
  `/staff inspect|lookup|rollback|extinguish` (BlockLog), automatic backups `/staff backup ...` (AutoBackup),
  pure rules + JUnit (ModerationRules, ModerationRulesTest). Hooks in ModerationHooks, called after LandHooks.
- Guild land (Brad's `land` package): pistons, water/lava flow and fire from outside are stopped
  (Land.blocksFlow/blocksPush/nearClaim + LockedFlowMixin, LockedPistonMixin on both loaders).
- docs/COMMANDS.md section "Keeping the server safe", docs/land/README.md gaps updated, MOD_ROOTS += report.
- GameTests: ModerationTests (mute, reports, rollback of a chest, lava and pistons at a guild border).

## In progress / Next
- CI on the PR. Then Evan or Brad review and merge; release on their yes.

## Tests
- Dec 24 06:45 UTC: local `:neoforge:runGameTestServer` passed twice (700 tests); compile both loaders and moderation JUnit passed.
- Player names resolve online first, then the name cache (GameTest servers have no cache, which broke GameProfileArgument).

## How to run
- `./gradlew :common:test` and `./gradlew :neoforge:runGameTestServer`.
