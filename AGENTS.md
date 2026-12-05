# AGENTS.md: how a coding agent works on FairyCraft

This file is for an AI coding agent (ChatGPT, Codex or similar) implementing FairyCraft. Read all of it before you change anything, and follow it on every task. Use your highest reasoning effort. Plan before you code, and check your own work before you report.

FairyCraft is a Fairy Tail themed Minecraft **modpack and server**: mod id `arcaneguilds`, Minecraft Java 1.21.1, Java 21, built for **both NeoForge and Fabric**. The goal is a finished, polished game. Every task should move both the mod and the server closer to that.

## 1. Read these first, in this order

1. **This file.**
2. [`docs/magic/codex-implementation-plan.md`](docs/magic/codex-implementation-plan.md): the roadmap. It covers the phases, the steps inside each phase, the move tables, the data model, controls and the definition of done.
3. [`docs/magic/visual-style-guide.md`](docs/magic/visual-style-guide.md): how everything must look, sound and feel. **This is the quality bar.**
4. [`docs/magic/vfx-specs.md`](docs/magic/vfx-specs.md): the visual and sound spec for every Phase 1 move.
5. [`docs/magic/research/fairy-tail-reference.md`](docs/magic/research/fairy-tail-reference.md): canon names and what each spell does.
6. [`CONTRIBUTING.md`](CONTRIBUTING.md): area owners, branch names, versions and releases.

If two documents disagree, this file wins, then the plan, then the style guide.

## 2. Hard rules (never break these)

1. **Ask Evan before every push to GitHub.** This covers commits pushed to any branch, tags, releases, PRs, issues and labels. When a step is ready, stop and show him a summary, the test results and the screenshots or recording (section 5). Push only after he says yes. Never force-push `main`.
2. **Follow the phases in order.** Phase 1 is every non-Lost magic a player can pick at the start, each with two moves, plus a server ready to host. Phase 2 is progression and combos. Phase 3 is Lost Magic and power-up transformations. Do not start a later phase, or a later step, until the current one is done and Evan has approved it.
3. **Two-move kits.** Every school starts with exactly two moves: slot 1 is a single-target DPS move, and slot 2 is either an AoE move or a defensive move. The `KitRules` validator enforces this. Do not weaken it.
4. **Both loaders.** All gameplay and rendering code lives in `common` and is compiled against vanilla Minecraft plus Architectury API. No `net.neoforged` or `net.fabricmc` import may appear in `common`. Loader-specific code goes in `neoforge/` or `fabric/` behind an interface.
5. **Canon names only.** Move names come from the verified lists in the Fairy Tail reference (cells marked ✓). If a needed move has no verified canon name, stop and ask. Never invent a name.
6. **Match the target look.** Magic must look like the *Nightmare's Fairy Tail* mod Evan shared: cel-shaded low-poly 3D magic shapes with ink outlines, glowing seals and parts, pixel particles, chunky impacts with debris, ground marks and hit pause, and keyframed cast poses (see the style guide). Recreate that style with our own code and art, and never copy its files. Do not recreate anime scenes or character likenesses.
7. **Original assets only.** Do not copy code, textures, models, sounds or text from any other mod, including `nightmaresfairytail-*.jar` (All Rights Reserved), or from the anime itself (no ripped frames, audio or logos). Make every texture, model, particle sprite and sound yourself, or build it from vanilla Minecraft assets at runtime.
8. **Stay in your area.** Magic is Evan's. Guilds, Bellwake and terraforming belong to the collaborator (bmichel32). Only touch their code to keep it compiling during the multiloader move, and do not change how it behaves. Add hooks they can use instead of editing their logic.
9. **Keep saves working.** A 0.8.0 world must still load: guilds, Jewel, Bellwake chunks and the player's school all survive.
10. **Versions.** Every release is a FairyCraft modpack release and bumps the patch number only (0.8.1, 0.8.2, …). Only Evan decides when to tag 1.0.0.

## 3. How to work a step

Do this loop for every numbered step in the plan.

1. **Restate the step.** Write a short plan listing the files you will touch, the data you will add, the tests you will write, and the visual result you expect (quote the vfx-spec rows).
2. **Build the logic first**, with tests: JUnit in `common` for rules and math, and GameTests in `neoforge` for in-world behavior.
3. **Build the visuals to the spec.** Follow the style guide's five beats (circle → wind-up → release → impact → linger), the move's palette, and the sound layers. Use the shared VFX toolkit (style guide section 6). Do not hand-roll particles inside each move.
4. **Run everything:** `./gradlew build`, the JUnit tests, `:neoforge:runGameTestServer`, and a smoke test on each loader with `:fabric:runClient` and `:neoforge:runClient` (or the dedicated server plus a client).
5. **Check it visually** (section 5). If a move does not meet its "looks right when" line in the vfx spec, it is not done.
6. **Self-review** against section 6 of this file and the checklist in section 12 of the style guide.
7. **Report to Evan** using the template in section 7, then wait for his yes before pushing.

## 4. Repository map (after build step 1.1)

```
common/src/main/java/com/arcaneguilds/
  core/            entrypoint, registry, network, events, platform interfaces, rank
  magic/           schools, moves, casting, forms, KitRules
  magic/client/    HUD, Ledger screens, VFX toolkit, per-shape renderers, sounds
  guild/  port/    collaborator's code (guilds, Bellwake): do not change behavior
  world/           terraforming (collaborator)
common/src/main/resources/
  data/arcaneguilds/magic/schools/*.json, moves/*.json, forms/*.json
  assets/arcaneguilds/textures/particle/, textures/gui/, sounds.json, sounds/, lang/
fabric/   neoforge/   loader entrypoints and services
server/   start scripts, backup script, example config, server README
tools/art/  source art (SVG circles, sprite sources) and scripts that export PNGs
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
- [ ] Nothing has been pushed yet: you have asked Evan.

## 7. Report template

```
Step: <phase.step and title>
What changed: <3–6 bullets, player-facing first>
Tests: build ✓/✗, JUnit n/n, GameTests n/n, Fabric client ✓/✗, NeoForge client ✓/✗
Visual check: <screenshots/clip list>; reduced motion ✓/✗; frame cost +x ms
Open issues: <anything not done, any canon name you could not verify>
Ready to push? Waiting for Evan's yes.
```

## 8. Prompt Evan can paste to start a session

> You are implementing FairyCraft. Read AGENTS.md fully, then the files it lists, in order. We are on **Phase <n>, step <n.n>: <title>**. Work at high effort. Follow the step loop in AGENTS.md section 3, meet the visual style guide and the vfx spec for every move you touch, and do not push anything: when you are done, report with the template in section 7 and wait for my yes.
