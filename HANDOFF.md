# Phase 3 step 3.12 — Unison Raids

[Plan](docs/magic/phase-3-plan.md#312-unison-raids) · [Proposed raid names](NAMES-3.12.md)

**Last agent:** Codex, 2026-12-15.

**Done:** Branched from PR 120 main `2803978`. Evan approved all six names in checkpoint `cd8a2e0`. This checkpoint adds the seven raid definitions and the 2.5× pool attack band. PowerScore uses combined Mana and a one-second reference cadence for raid activation power. Actual cooldown is 1200 ticks.

**Server checkpoint:** Pairing, atomic dual cost, persisted cooldown, shared damage/geometry, three rain waves, Twin Sky healing, and discovery metadata are in place. Gameplay wiring touched Casting.java only at the geometry wrappers, MagicData.java, MagicKits.java, PersonalBests.java and ArcaneGuilds.java. Changes to Casting.hitRaw and Elements are outside this branch.

**Client checkpoint:** U intent, shared cooldown sync, Records collection, localization, and protocol 17 are wired. Shared client files: ClientEvents.java, ClientPayloads.java, PlayerMenuScreen.java, ModNetwork.java, BuildCheck.java, en_us.json. 

**Visual checkpoint:** Two seals merge into the shared cast; two-colour beam, burst, rain and cone geometry share the original rising puffs. The bench covers day/night and low effects for all seven raid definitions. Shared rendering files: LedgerEffects.java, LookScenes.java, AutoBench.java.

**Tests checkpoint:** Step312RulesTest checks the seven definitions, school aliases, normalized PowerScore and Records round trips. Step312Tests covers timely guild matches, late presses, separate teams/guilds, fallback on a scoreboard team, caster/ally safety and atomic payment. CI packages all 140 raid screenshots per loader and prints NeoForge contact sheets.

**Palette checkpoint:** The generic raid uses actual school colours for both standard and Lost schools. Lost schools use their starter’s authored tint and seal, since they have no dedicated SchoolFx enum entry. The first code-only build and all 306 GameTests passed on `495c3f7`; this visual correction passed the final client benches.

**Bench checkpoint:** Run 49470972041 passed the build and all 306 GameTests. NeoForge finished rendering but found no raid gallery frames because its client classpath scanner couldn't see directory resources. The bench now reads the integrated server's loaded raid catalog. This checkpoint also gives only the oversized 733-move S2C catalog a bounded 4 MiB NBT budget and tests its full encode/decode round trip. Both client runs passed on the final code commit.

**Verified:** [CI run 49476627162](https://github.com/EvanSanniT/FairyCraft/actions/runs/49476627162) passed build and JUnit tests, all 306 NeoForge GameTests, and the Fabric and NeoForge benches on code commit `2b048b0`. Both benches produced 140 raid screenshots ([Fabric](https://github.com/EvanSanniT/FairyCraft/actions/runs/49476627162/artifacts/16850913234), [NeoForge](https://github.com/EvanSanniT/FairyCraft/actions/runs/49476627162/artifacts/16850508960)).

**Shared files changed:** ArcaneGuilds.java, BuildCheck.java, ModNetwork.java, Casting.java (geometry adapters and area target predicate), MagicData.java, MagicKits.java, PersonalBests.java, ClientEvents.java, ClientPayloads.java, PlayerMenuScreen.java, LedgerEffects.java, LookScenes.java, AutoBench.java, en_us.json, balance.json and .github/workflows/ci.yml. Elements.java and Casting.hitRaw are unchanged. The second of steps 3.11 and 3.12 to land needs the integration check against main.

**Next:** [PR #121](https://github.com/EvanSanniT/FairyCraft/pull/121) remains draft. Live gameplay clips and per-raid frame measurements are pending. Remove HANDOFF.md and NAMES-3.12.md before marking the PR ready. Steps 3.12b and 3.13 are outside this branch.
