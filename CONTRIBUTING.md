# Working on FairyCraft

This repository is the **FairyCraft modpack** as a whole. Magic, guilds, terraforming and the server pack are areas of one pack, and every release ships all of them together under one version number.

## Areas

| Area | Label | Branch prefix | Docs |
| --- | --- | --- | --- |
| Magic: schools, spells, Ledger, casting | `area:magic` | `magic/` | [docs/magic](docs/magic) |
| Guilds: guilds, Bellwake port, jobs, Jewel | `area:guilds` | `guilds/` | [docs/guilds](docs/guilds) |
| Terraforming: terrain, worldgen, structures | `area:terraforming` | `terra/` | [docs/terraforming](docs/terraforming) |
| Server pack and hosting | `area:server` | `server/` | `magic-update/SERVER.md` |
| Build, loaders, CI, releases | `area:build` | `build/` | |

Nobody owns an area. Issues are not pre-assigned: pick one by clicking **assign yourself** on it, so the other person can see it is taken. Unassign yourself if you drop it. The [project board](https://github.com/users/EvanSanniT/projects/4) shows every issue as To do, In progress, In review or Done. Labels: `priority:high` means do it first, `good first task` means small and self-contained, `blocked` means waiting on another issue.

## Workflow

1. Pick an open, unassigned issue and assign yourself (or open a new one with an `area:` label).
2. Branch from `main` as `<prefix>/<short-topic>`, for example `magic/ice-make-lance` or `terra/magnolia-hills`.
3. Open a PR that says `Closes #<issue>`. Ask the other person to review, and squash-merge once they approve.
4. Keep `main` playable. Bump the network protocol when client and server must update together.

## Versions

FairyCraft stays below 1.0 until the project is finished: **1.0.0 is the final release.** Each release is a modpack release, not a release of one area. Every release from 0.8.0 on bumps the last number: 0.8.1, 0.8.2, 0.8.3, and so on. Use the same number in the mod version, the `releases/` folder name and the git tag (`v0.8.1`). Bump the network protocol separately whenever clients and server must update together. Older releases (0.1.0 to 0.8.0) keep their original numbers.

## Releases

Every build players can download lives in [`releases/`](releases/), one folder per version, listed newest first in [`releases/README.md`](releases/README.md). To publish an approved version, bump `mod_version` in `gradle.properties`, then run **Actions → Release**. It builds both loaders, adds `releases/<version>/` (mod JARs plus a CurseForge ZIP and a server ZIP for each loader) to `main`, updates `releases/README.md`, and also creates the matching GitHub Release. Use **Generate release notes** on GitHub: `.github/release.yml` groups the merged PRs into Magic, Guilds, Terraforming, Server and Build sections by their `area:` label. Milestones are named after the release (`FairyCraft 0.8.1`); put any issue in the release it should ship in.
