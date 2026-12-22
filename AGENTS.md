# AGENTS.md: how a coding agent works on FairyCraft

This file is for every AI coding agent working on FairyCraft: Codex, ChatGPT, Claude and Antigravity. They share one workflow and one GitHub branch per step, so whichever agent stops, another can pick up where it left off (sections 3a and 3b). Read all of it before you change anything, and follow it on every task. Use your highest reasoning effort. Plan before you code, and check your own work before you report.

FairyCraft is a Fairy Tail themed Minecraft **modpack and server**: mod id `arcaneguilds`, Minecraft Java 1.21.1, Java 21, built for **both NeoForge and Fabric**. The goal is a finished, polished game. Every task should move both the mod and the server closer to that.

## 1. Read these first, in this order

1. **This file.**
2. [`docs/magic/codex-implementation-plan.md`](docs/magic/codex-implementation-plan.md): the roadmap. It covers the phases, the steps inside each phase, the move tables, the data model, controls and the definition of done.
3. [`docs/magic/visual-style-guide.md`](docs/magic/visual-style-guide.md): how everything must look, sound and feel. **This is the quality bar.**
4. [`docs/magic/vfx-specs.md`](docs/magic/vfx-specs.md): the visual and sound spec for every Phase 1 move.
   - [`docs/magic/look-update.md`](docs/magic/look-update.md): the look update (steps L1–L6) that comes before step 1.2, our own particles, the enhancement list and the **performance budget**.
5. [`docs/magic/research/fairy-tail-reference.md`](docs/magic/research/fairy-tail-reference.md): canon names and what each spell does.
6. [`CONTRIBUTING.md`](CONTRIBUTING.md): areas, issue picking, branch names, versions and releases.

If two documents disagree, this file wins, then the plan, then the style guide.

## 2. Hard rules (never break these)

1. **Ask Evan before pushing to `main`.** Merging into `main`, tags, releases (the `releases/` folder, the Release workflow, GitHub Releases), closing issues, labels and changes to anyone else's branch all need his yes first. When a step is ready, stop and show him a summary, the test results and the screenshots or recording (section 5). **One standing exception (Evan approved it):** you must commit and push work-in-progress checkpoints to the step's own work branch without asking, so the work survives if you stop midway (section 3a). Never force-push `main`, and never merge your own work branch.
2. **Follow the phases in order.** Phase 1 is every non-Lost magic a player can pick at the start, each with two moves, plus a server ready to host. Phase 2 is progression and combos. Phase 3 is Lost Magic and power-up transformations. Do not start a later phase, or a later step, until the current one is done and Evan has approved it.
3. **Two-move kits.** Every school starts with exactly two moves: slot 1 is a single-target DPS move, and slot 2 is either an AoE move or a defensive move. Starter moves have a cooldown of **1 second (20 ticks) at most** (Evan, 2026-12-07), so fights are mostly magic; Ethernano cost is what limits spam. Moves learned later (phase 2) may have longer cooldowns. The `KitRules` validator enforces all of this. Do not weaken it.
4. **Both loaders.** All gameplay and rendering code lives in `common` and is compiled against vanilla Minecraft plus Architectury API. No `net.neoforged` or `net.fabricmc` import may appear in `common`. Loader-specific code goes in `neoforge/` or `fabric/` behind an interface.
5. **Canon names only.** Move names come from the verified lists in the Fairy Tail reference (cells marked ✓). If a needed move has no verified canon name, stop and ask. Never invent a name.
6. **Match the target look.** Magic must look like the *Nightmare's Fairy Tail* mod Evan shared: cel-shaded low-poly 3D magic shapes with ink outlines, glowing seals and parts, pixel particles, chunky impacts with debris, ground marks and hit pause, and keyframed cast poses (see the style guide). Recreate that style with our own code and art, and never copy its files. Do not recreate anime scenes or character likenesses. Magic uses **our own particle sprites and shape textures, never vanilla particle types** (Evan, 2026-12-06), and never `RenderType.debugQuads()`. **Slayer magic: particles first (Evan, 2026-12-22, Slayer schools only):** build a Slayer spell out of densely packed pixel flames like the Dragon Roars (`Step33Shapes.flowPuff`, `SpellMotions`), not out of bare solid 3D shapes, which look tacky. A 3D part is fine when the spell needs one (iron, ice), but it must be wrapped in particles. Compare every new Slayer look with a Roar before asking for a review. **Every other school: feel like the element (Evan, 2026-12-22):** the look has to give off what the spell is. Water flows, curls and splashes; ice is sharp and clear with floating ice bits, snow and cold mist; wind curls and carries leaves; earth is heavy and kicks up dust; lightning jumps in quick jagged arcs; fire burns with rising embers; gravity pulls in and presses down; letters, cards, clock parts or starlight for the rest. These schools keep clean cel-shaded shapes, and loose particles are always that element's own kind (`ElementFeel`), never the same flame puff everywhere. Every visual must stay inside the performance budget in look-update.md: visuals run on each player's game, never on the server.
7. **Original assets only.** Do not copy code, textures, models, sounds or text from any other mod, including `nightmaresfairytail-*.jar` (All Rights Reserved), or from the anime itself (no ripped frames, audio or logos). Make every texture, model, particle sprite and sound yourself, or build it from vanilla Minecraft assets at runtime.
8. **Stay in your issue's area.** Work only on the area of the issue you were given. When a step only needs to move another area's code (for example guilds or Bellwake during the multiloader move), keep it compiling and do not change how it behaves. Add hooks that area can use instead of editing its logic.
9. **Keep saves working.** A 0.8.0 world must still load: guilds, Jewel, Bellwake chunks and the player's school all survive.
10. **Magic hits mobs, never terrain** (Evan, 2026-12-06). Moves damage and affect mobs (hostile, neutral and passive alike; never villagers or other NPCs, armor stands, or the caster's own pets: Evan confirmed 2026-12-06) and, where PvP is on, players. They never break, place or replace blocks, not even temporarily, because of griefing. Walls, ice and other solid spells are MeshFx shapes with server-side hitboxes that block mobs and projectiles; ground marks, frost, scorch and cracks are visual-only decals.
11. **Versions.** Every release is a FairyCraft modpack release and bumps the patch number only (0.8.1, 0.8.2, …). Only Evan decides when to tag 1.0.0.

## 3. How to work a step

Do this loop for every numbered step in the plan.

0. **Open the work branch** (section 3a): create it from the latest `main`, or resume it if it already exists. Push it right away, together with a first `HANDOFF.md`.
1. **Restate the step.** Write a short plan listing the files you will touch, the data you will add, the tests you will write, and the visual result you expect (quote the vfx-spec rows).
2. **Build the logic first**, with tests: JUnit in `common` for rules and math, and GameTests in `neoforge` for in-world behavior.
3. **Build the visuals to the spec.** Follow the style guide's five beats (circle → wind-up → release → impact → linger), the move's palette, and the sound layers. Use the shared VFX toolkit (style guide section 6). Do not hand-roll particles inside each move.
4. **Run everything:** `./gradlew build`, the JUnit tests, `:neoforge:runGameTestServer`, and a smoke test on each loader with `:fabric:runClient` and `:neoforge:runClient` (or the dedicated server plus a client).
5. **Check it visually** (section 5). If a move does not meet its "looks right when" line in the vfx spec, it is not done.
6. **Self-review** against section 6 of this file and the checklist in section 12 of the style guide.
7. **Report to Evan** using the template in section 7, then wait for his yes before anything goes to `main`.

## 3a. Work branches, checkpoints and handoff (so nothing is lost)

Your session can end at any moment: a usage limit, a timeout or a crash. Anything that exists only in your sandbox is then lost. So the work lives on GitHub as you go.

- **One branch per step**, named `<area>/step-<n.n>-<topic>` with the area prefix from CONTRIBUTING.md, for example `build/step-1.1-multiloader` or `magic/step-1.2-kit-rule`. Create it from the latest `main`.
- **Checkpoint often.** Commit and push to that branch after every meaningful sub-task (a module compiles, a class family is moved, a test passes, an asset set is added), and at least every 30 minutes of work. You don't need to ask Evan first. A checkpoint may be unfinished or fail tests, but it must say so in the commit message (`WIP: …`, then `tests: failing <name>` when relevant).
- **Before you run anything long** (a full build, GameTests, client runs), commit and push first.
- **Keep `HANDOFF.md` at the repo root of the work branch, and update it in every checkpoint.** It must hold:
  - the step and its goal (link the plan section)
  - **Last agent:** who wrote this checkpoint (Codex, ChatGPT, Claude or Antigravity), and when
  - **Done:** finished sub-tasks, with commit hashes
  - **In progress:** what you were doing, and exactly where you stopped
  - **Next:** the remaining sub-tasks in order
  - **Tests:** the last result of build, JUnit, GameTests, and the Fabric and NeoForge runs, with the date
  - **Decisions and open questions:** anything you chose, or need Evan to choose
  - **How to run:** the commands that reproduce the current state
- **Never** push to `main`, merge, tag, release, force-push, or delete someone else's branch. Those still need Evan's yes. Delete `HANDOFF.md` in the final commit before the step is merged.
- **If you cannot push** (no network, or credentials are missing in a cloud task), say so in your first reply and stop. Don't keep working where the work can be lost. Ask Evan to give the task push access to the repository.

## 3b. Picking up an unfinished step

Any agent (Codex, ChatGPT, Claude or Antigravity) resuming the work does this:

1. Fetch the repository and find the step's work branch (`git branch -r | grep step-`). Check it out.
2. Read `HANDOFF.md`, then `git log --oneline main..HEAD`, to see what's done and where the last session stopped.
3. Rebuild and re-run the tests listed in `HANDOFF.md` to confirm the state. Don't trust old results.
4. Merge or rebase the latest `main` into the branch only if `main` moved and the step needs it. Rebasing your own work branch is fine; never rebase `main`.
5. Continue from **Next**, keep checkpointing to the same branch, and keep `HANDOFF.md` current.
6. When the step's definition of done passes, report to Evan with the section 7 template and wait for his yes before it goes to `main`.

## 3c. How the GitHub repo is organized (same for every agent)

Claude, Codex and Antigravity all work from this setup, so any of them can pick up when another runs out of usage.

- **Issues = the to-do list.** Each plan step has a GitHub issue. Nobody owns an area, and issues are not pre-assigned. Evan and Brad (`bmichel32`) pick one by assigning themselves. As an agent, work on the issue Evan names. Don't assign or unassign people yourself.

  | Plan step | Issue | Branch |
  | --- | --- | --- |
  | 1.1 Multiloader build | #6 (merged in 0.8.1; Evan closes it after testing) | `build/step-1.1-multiloader` |
  | L1–L6 Look update (before 1.2, ships 0.8.2) | #27 | `magic/look-l<n>-<topic>` (see look-update.md) |
  | 1.2 Data-driven moves and kit rule | #10 | `magic/step-1.2-kit-rule` |
  | 1.3 Two-move kits for the 11 schools | #11 | `magic/step-1.3-existing-kits` |
  | 1.4 The 9 remaining starting schools | #12 | `magic/step-1.4-new-schools` |
  | 1.5 Server ready to host | #22 | `server/step-1.5-hosting` |
  | Phase 2 / Phase 3 | #13 / #14 | `magic/step-2.n-…` / `magic/step-3.n-…` |

  Guilds (#4, #15–#18) and terraforming (#5, #19–#21) issues are Brad's areas of work. Only touch that code when a step says so.
- **Labels:** `area:magic|guilds|terraforming|server|build`, `type:feature|bug|research|docs`, `priority:high`, `good first task`, `blocked`.
- **Board:** [FairyCraft Roadmap](https://github.com/users/EvanSanniT/projects/4) has the columns Backlog → Ready → In progress → In review → Done. New issues land in Backlog automatically, closed ones move to Done, and the Magic, Guilds, Terraforming and By release tabs filter it. Your report tells Evan which column the issue belongs in now.
- **Pull requests:** open one from the step branch when the step is ready for review, and fill in the PR template (`Closes #<issue>` plus the checklist). One step per PR. Evan merges, or tells an agent to.
- **New issues:** use the Bug, Feature or Task form and pick an Area.
- **Releases live in the `releases/` folder.** Every downloadable build is in `releases/<version>/`: the mod JARs, a CurseForge ZIP and a server ZIP for each loader. [`releases/README.md`](releases/README.md) marks the latest. This is where Evan and players download from. Never hand-copy builds there. To publish (only after Evan's yes), bump `mod_version` in `gradle.properties` by one patch number (0.8.1 → 0.8.2), merge that to `main`, then run **Actions → Release**. It builds both loaders on GitHub, commits `releases/<version>/`, updates "Latest", and also creates a GitHub Release copy.
- **If your sandbox can't build** (Gradle can't reach the NeoForge, Fabric or Architectury Maven servers), say so in `HANDOFF.md` under **Tests**. Push the branch, and ask Evan to run the build on his computer or through GitHub Actions. Never report a build as passing when you could not run it.

## 4. Repository map (after build step 1.1)

```
common/src/main/java/com/arcaneguilds/
  core/            entrypoint, registry, network, events, platform interfaces, rank
  magic/           schools, moves, casting, forms, KitRules
  magic/client/    HUD, Ledger screens, VFX toolkit, per-shape renderers, sounds
  guild/  port/    guilds and Bellwake: do not change behavior from magic work
  world/           terraforming
common/src/main/resources/
  data/arcaneguilds/magic/schools/*.json, moves/*.json, forms/*.json
  assets/arcaneguilds/textures/particle/, textures/gui/, sounds.json, sounds/, lang/
fabric/   neoforge/   loader entrypoints and services
server/   start scripts, backup script, example config, server README
tools/art/  source art (SVG circles, sprite sources) and scripts that export PNGs
releases/   every downloadable build, one folder per version (written by Actions → Release)
.github/    issue forms, PR template, release-notes config, Release workflow
```

## 5. Visual verification (required for anything players can see)

- Take screenshots of each new move in a test world, at least for each of the five beats, in daylight and at night. Also take one from a second player's view, 10 blocks away.
- Record a short clip (GIF or MP4) of each move being cast at a target dummy, and of the HUD while both slots cool down.
- Turn on reduced motion and check that the move still reads clearly: the circle, the shape and the impact stay, but the particle count drops and there is no screen shake.
- Check the frame cost: no move should push client frame time up by more than 2 ms on the test machine, and particles must stay within the budget in style guide section 9.
- Save the images and clips in `docs/magic/media/<step>/` locally and attach them to your report. Do not commit large videos; commit only one representative PNG per move if Evan wants them in the repo.

## 6. Definition of done (every step)

- [ ] The step's acceptance list in the plan passes.
- [ ] `./gradlew build` is green on both loaders, with no loader import in `common`.
- [ ] Every move has a GameTest (damage, targets, cooldown) and passes `KitRules`.
- [ ] Every new player-visible thing meets the style guide and its vfx-spec row, with screenshots taken.
- [ ] Reduced motion works, and the particle and frame budgets hold with 4 players casting.
- [ ] Every new text string has a lang key and every new sound has a `sounds.json` entry with subtitles.
- [ ] Saves from the previous release load.
- [ ] Docs are updated (plan tables, README keys, server docs) where the step changed them.
- [ ] Work is pushed to the step's work branch with a current `HANDOFF.md`, and nothing has gone to `main`: you have asked Evan.

## 7. Report template

```
Step: <phase.step and title>
What changed: <3–6 bullets, player-facing first>
Tests: build ✓/✗, JUnit n/n, GameTests n/n, Fabric client ✓/✗, NeoForge client ✓/✗
Visual check: <screenshots/clip list>; reduced motion ✓/✗; frame cost +x ms
Open issues: <anything not done, any canon name you could not verify>
Work branch: <branch name> @ <last commit>
Issue / PR: #<issue> / #<pr> (board column: <column>)
Ready to merge to main? Waiting for Evan's yes.
```

## 8. Prompt Evan can paste to start a session

> You are implementing FairyCraft. Read AGENTS.md fully, then the files it lists, in order. We are on **Phase <n>, step <n.n>: <title>** (issue #<n>). Work at high effort. Follow the step loop in AGENTS.md section 3, meet the visual style guide and the vfx spec for every move you touch, and work on a step branch with frequent pushed checkpoints and a HANDOFF.md (section 3a). If a branch for this step already exists, resume it (section 3b). Do not push to main, merge, tag or release: when you are done, report with the template in section 7 and wait for my yes.
