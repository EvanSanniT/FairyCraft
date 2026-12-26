# Handoff: crates, keys and fragments

- **Step and goal:** step 1 of the build order in [docs/crates/DESIGN.md](docs/crates/DESIGN.md): six crates, their keys and fragments, prizes, claim list, `/crate`. Brad asked for this on Dec 26 2026 ("Crates first"). Votes (`/vote`, the listener), pets, kits, the gem shop and patrons are **not** part of it.
- **Last agent:** Claude, Dec 26 2026
- **Done:** branch only
- **In progress:** `common/.../crate/` rules and saved data
- **Next:** blocks and items, commands and drops, models (Java generator in `tools/art/crates`), screen and opening, GameTests, docs, both clients
- **Tests:** none yet
- **Decisions and open questions:** Evan has not yet said whether this may start before the current phase is finished. Vote and Harvest crates share a table but have separate files.
- **How to run:** `./gradlew :common:test`, `./gradlew :neoforge:runGameTestServer`, then `/crate give @s cosmetic` and `/crate key @s cosmetic 1`
