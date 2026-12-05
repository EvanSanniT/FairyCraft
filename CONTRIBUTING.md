# Working on FairyCraft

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

## Releases

Built JARs and ZIPs are not committed. `build.py` writes them to `releases/<version>/` (git-ignored); attach them to a GitHub Release tagged `v<version>`. Past builds are published by the **Publish archived releases** workflow.
