# Handoff: crates, votes, pets, then gems

- **This branch, `server/gems`,** is step 4 (gems) on top of `server/pets`. Brad asked for it on Dec 26 2026. Merge order: `server/crates`, `server/votes`, `server/pets`, `server/gems`. No pull requests until Brad says so.
- **Gems, built:** everything in `common/.../gem/`: balance and history (`GemData`), `/shop` (`GemShopScreen`), the balance on screen (`ClientEvents.gems`), bought festivals, homes, guild welcome message and music, the Wayfarer's Lacrima. Art: `tools/art/gems/MakeGems.java` (icons) and `MakeShop.java` (shop scenes, big gem). `GemHud` draws the balance plaque and the trim of the side box. Tests: `GemRulesTest`, `GemTests`, pictures with `FC_BENCH_GEMS=1`. Store guide: [docs/crates/STORE.md](docs/crates/STORE.md).
- **Not done:** a real store or a real purchase; guild hall themes and the trophy room; picking the festival's town.

## Step 3, pets

- **`server/pets`** is step 3 on top of `server/votes`. No pull requests until Brad says so (Brad wants them all at once).
- **Pets, built:** eight pets (`tools/art/crates/MakePets.java`), server side in `common/.../pet/`, drawn by `PetFx` and `PetPose`, the Pets part of My Look, `/pet`, names, hiding in duels and PvP zones. Tests: `PetRulesTest`, `PetTests`, pictures with `FC_BENCH_PETS=1`.

## Step 2, votes

- **`server/votes`** is step 2 (voting) on top of `server/crates` (step 1). Brad asked for it on Dec 26 2026. Merge `server/crates` first. Setup guide: [docs/crates/VOTING.md](docs/crates/VOTING.md).
- **Votes, done:** `/vote`, `crate vote <player> [site]` for the console, daily counting, streaks, site list, docs, `VoteRulesTest`, `VoteTests`. **Not done:** a real vote through Modded Votifier. That needs the mod on a server, an open port and a site account.
- The rest of this page is about step 1.

- **Step and goal:** step 1 of the build order in [docs/crates/DESIGN.md](docs/crates/DESIGN.md): six crates, their keys and fragments, prizes, claim list, `/crate`. Brad asked for this on Dec 26 2026 ("Crates first"). Votes (`/vote`, the listener), pets, kits, the gem shop and patrons are **not** part of it.
- **Last agent:** Claude, Dec 26 2026
- **Done:** rules and prize tables, saved data, blocks, keys, fragments, commands, drops and weekly rewards, models and icons (`tools/art/crates/MakeCrates.java`), crate drawing, opening, prize page, sounds, texts, docs ([docs/crates/README.md](docs/crates/README.md)), guidebook page, tests, picture bench (`FC_BENCH_CRATES=1`)
- **Next:** a try-out by Brad or Evan with two real players, then the pull request when Brad asks for it (Brad wants PRs opened together). Delete this file in the last commit before merging.
- **Tests:** `CrateRulesTest`, `CrateTests` (GameTests), `CommandListTests`, `GuidebookTest`. On Brad's Windows PC two unrelated unit tests fail: `WikiTest` (only the Microsoft Store stub of `python3` is there) and `AutoBackupTest` (making a symbolic link needs a Windows privilege).
- **Decisions and open questions:**
  - Evan has not yet said whether this may start before the current phase is finished.
  - Not covered: if the server crashes (not a normal stop) between a save of the player and a save of the world, a prize waiting in `/crate claim` could be lost.
  - Pull request 262 (`server/fix-0.9.7-bug-hunt`) also changes `en_us.json`, `sounds.json` and `COMMANDS.md`: expect small merge conflicts.
- **How to run:** `./gradlew :common:test`, `./gradlew :neoforge:runGameTestServer`, then in game `/crate give <your name> cosmetic` and `/crate key <your name> cosmetic`
