# Fiore Living 1.2.0 for future NeoForge releases

Last agent — Codex, 2026-12-23

- Goal and scope — use 1.2.0 on both sides via [the shared manifest](pack/mods.json) on main base e2d3323. No magic changes or live deployment.
- Done in this checkpoint — added the verified JAR and player guides. Archived 1.0.0 outside the benchmark mod folder for rollback. The manifest and ZIP parity checks passed on local copies of both 0.9.3 archives.
- Tests — Java 21 build and NeoForge 21.1.268 server self-tests passed on 2026-12-23 with Arcane Guilds 0.9.3 and all 19 companion JARs. The rebuilt JAR matched the supplied file. See [test details](pack/fiore-living/README.md#pack-verification). No FairyCraft root build, JUnit, GameTests, Fabric or graphical client run.
- How to check — run `python3 -I tools/pack/modlist.py validate` and `python3 -I tools/pack/modlist.py bundled-paths`. Check generated archives with `python3 -I tools/pack/modlist.py check CLIENT.zip SERVER.zip`.
- In progress — review only. Next, smoke-test a matching client on staging before rollout. Evan decides when to merge and release.
