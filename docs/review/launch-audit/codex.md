# FairyCraft launch audit · 56f98bcf5b464d505d0e70454a439310f5f32ceb

Status — Codex · Part 1 complete. Independent pass. No live player session.

Scope is the source merged in #332. Open PRs, hosted settings and later releases do not count. Java paths below start at `common/src/main/java/com/arcaneguilds/`, data at `common/src/main/resources/data/arcaneguilds/`. Lines refer to this commit. TESTED means my own script or test, READ means a source trace, GUESS means a judgement. No PLAYED claims.

## The short answer

In progress.

## Fix before opening

## Fix in the first week

## What works well

## How to make the game better

## Decisions to think about again

## All findings

### 1. First hour

**C-1 · TESTED · The download is older than the game being advertised.** Follow `docs/PLAYER-GUIDE.md:7–10` and inspect the mod inside each ZIP linked by `releases/README.md:3`. Neither jar contains GuildGoals, FriendHelp, GearBookMixin or DragonForms. The archives last changed at c8051a2. This checkout still says 0.9.9.1.beta (`gradle.properties:3`). The release step in `docs/LAUNCH.md:15–18` is intentional but still outstanding. BuildCheck.java:20–26 in core/network compares labels, loader and protocol, not file contents. Do not assume a matching label proves these builds are identical. Publish one distinctly versioned pair after approval and join the actual host using that download.

**C-2 · READ · The first lesson has a recovery path.** The school screen sends a trial request, and the server filters locked schools (`magic/client/MagicChoiceScreen.java:311–315`, `core/network/ModNetwork.java:224–235`). Signing leads to a once-only training prompt or a lesson on site. Missing instructors have a fallback. The path goes from selecting and hitting through dodge, armour and the two books to the Guild Master and 50,000 J (`quest/Quests.java:449–538,1238`, `quests/how_it_works.json:1–161`). Try it on an empty world and a prepared one. The prompt depends on the grounds existing. Direct a player who missed it to /warp training. The invitation and free guild paths are described in the player guide at 49–54. I did not time a first session.
