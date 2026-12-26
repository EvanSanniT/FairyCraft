# Handoff: Tartaros as a party raid

- **Goal:** make Tartaros endgame for four to six mages near their strongest (Brad, Dec 26 2026): tougher demons with great attacks that can be dodged, soldiers during the fights, travel and drops for the whole party, 10 seconds between fights, and a way in for players from Prestige IV. The Cube's look stays as it is.
- **Last agent:** Claude, Dec 26 2026
- **Branch:** `terra/step-2.2-tartaros-raid`, from `main` at `6fefdae4`. No pull request yet: Brad says when.

## Done

The design and numbers are in [docs/tartaros/PLAN.md](docs/tartaros/PLAN.md), "The raid (T1.9)".

- `GateBossRules`, `GateDemon`: health, Curses, signatures. `Power.scaleIncoming`: Curses are no longer halved, and defences take off three tenths at most.
- `GuardRules`, `CubeGuard` (new entity `cube_guard`): soldiers, Captains and the ward.
- `CubeGather`: the party gathers and goes in together. `CubeClimb`: the countdown, rest, falling and coming back.
- `GateSpoils`: one roll, the same drop for every member, kept for those who are down or away.
- `TartarosRules.MIN_PRESTIGE`: Prestige IV. Ways in: `/tartaros enter`, the message at Prestige IV, the guidebook, the council's last survivor.

## Decisions (Claude's, open to change)

- One to four players meet the same demon, so smaller parties are allowed but not catered for.
- No Curse takes more than nine tenths of a full life in one hit.
- Members who walk out with `/tartaros leave` share in no drops until they come back.
- Attack and soldier names are descriptions, not canon move names.

## How to run

- `./gradlew build :neoforge:runGameTestServer`
- How long the demons last against maxed bots: `./gradlew :neoforge:runFightPlaytestServer -Praid=true`, which writes `neoforge/build/fight-playtest/raid-playtest.md`.
- In the game: `/tartaros send <you>`, then `/tartaros boss <gate>`, and `special`, `guards` or `curse <n>` after it.

## Tests

- `CubeRaidTests` (new), `CubeRunTests`, `GateBossTests`, `TartarosTests`; `GateBossRulesTest` proves every signature leaves time to reach safe ground.
- Last run, Dec 26 2026: all 801 GameTests pass, both jars build, and one unit test of 805 fails, the one below.
- On this Windows PC, `AutoBackupTest.aFileThatCantBeReadDoesNotStopTheBackup` fails for want of the symlink right, on `main` too. `WikiTest` needs a real `python3` on the PATH (the Microsoft Store stub makes it fail).
- Balance: `RaidPlaytest`'s bots stand still, never dodge and can't be hurt, so real fights will take longer.
- Bots at the current health: four players take 148 s for the Bomb Demon, 226 s for the Necromancer and about 640 s for the King; six take 152 s and about 630 s; two take 203 s for the Bomb Demon. Health was halved after the first measurement, when a whole climb came to about 70 minutes; it is now about 40.

## Next

- Look at the fights in a real client: marks, soldiers, the countdown bar.
- A real party's run, then tune with `/tartaros boss health <percent>`.
- The pull request, when Brad says so.
