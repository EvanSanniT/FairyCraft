# Working on FairyCraft

This repository is the **FairyCraft modpack** as a whole. Magic, guilds, terraforming and the server pack are areas of one pack, and every release ships all of them together under one version number.

## Who owns what

| Area | Owner | Label | Branch prefix | Docs |
| --- | --- | --- | --- | --- |
| Magic: schools, spells, Ledger, casting | [@EvanSanniT](https://github.com/EvanSanniT) | `area:magic` | `magic/` | [docs/magic](docs/magic) |
| Guilds: guilds, Bellwake port, jobs, Jewel | [@bmichel32](https://github.com/bmichel32) | `area:guilds` | `guilds/` | [docs/guilds](docs/guilds) |
| Terraforming: terrain, worldgen, structures | [@bmichel32](https://github.com/bmichel32) | `area:terraforming` | `terra/` | [docs/terraforming](docs/terraforming) |
| Server pack and hosting | Shared | `area:server` | `server/` | `magic-update/SERVER.md` |
| Build, loaders, CI, releases | Shared | `area:build` | `build/` | |

`.github/CODEOWNERS` requests a review from the owner of any file a PR touches.

## Workflow

1. Open or pick an issue and give it an `area:` label.
2. Branch from `main` as `<prefix>/<short-topic>`, for example `magic/ice-make-lance` or `terra/magnolia-hills`.
3. Open a PR that says `Closes #<issue>`. Squash-merge once the area owner approves. Changes to shared core code (registry, network, events, `ArcaneGuilds.java`, build) need a look from both people.
4. Keep `main` playable. Bump the network protocol when client and server must update together.

## Versions

FairyCraft stays below 1.0 until the project is finished: **1.0.0 is the final release.** Each release is a modpack release, not a release of one area. Every release from 0.8.0 on bumps the last number: 0.8.1, 0.8.2, 0.8.3, and so on. Use the same number in the mod version, the git tag (`v0.8.1`) and the GitHub Release title. Bump the network protocol separately whenever clients and server must update together. Older releases (0.1.0 to 0.8.0) keep their original numbers.

## Releases

Built JARs and ZIPs are not committed. Gradle writes each loader JAR to its module’s `build/libs/`. Attach approved artifacts to a GitHub Release tagged `v<version>`. Use **Generate release notes** on GitHub: `.github/release.yml` groups the merged PRs into Magic, Guilds, Terraforming, Server and Build sections by their `area:` label. Milestones are named after the release (`FairyCraft 0.8.1`); put any issue in the release it should ship in. Past builds are published by the **Publish archived releases** workflow.
