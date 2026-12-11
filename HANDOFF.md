# HANDOFF: Edolas E1.6, the Gate questline

- **Step:** E1.6 in `docs/terraforming/edolas/PLAN.md` (branch `terra/edolas-plan`). Based on `terra/edolas-e1.4-gate`. Merge order: E1.1, E1.5, E1.4, then E1.6.
- **Last agent:** Claude, 2026-12-11
- **Done:**
  - `world/edolas/GateQuest`:
    - **The Masked Wanderer:** an invulnerable villager with no AI, placed by staff with `/edolas wanderer`. Right-clicking it never opens trading; it gives its dialogue, starts the questline (`arcaneguilds.edolas_quest`) and lists the rift locations. On later talks it shows how many fragments you carry.
    - **Rifts:** staff place up to three with `/edolas rift <1-3>` and remove them with `/edolas rift clear`. Each site shows reverse-portal particles.
    - **Rift Guardians:** a guardian spawns when a player on the questline who still needs that rift's fragment comes within 16 blocks. Only one per rift at a time, and none on Peaceful. It is a Vindicator named "Rift Guardian · rift N" with 60 health, following the Bellwake Warden pattern.
    - **Anima Fragments:** killed by a player, the guardian drops its rift's fragment (glowing, marked with the rift number)
    - **Turn-in:** walking through the Anima Gate with three different fragments uses one of each and unlocks the Gate for good (`AnimaGate.UNLOCKED` in player data, so it survives relogs)
  - `anima_fragment` item: original art from `tools/art/edolas/make_fragment.py`, lang entries, creative tab
  - `EdolasData` now saves the rift sites. Older Edolas data without them still loads (JUnit covers this).
  - Tests: `GateQuestTests` (3 NeoForge GameTests) and `EdolasSaveTest` (JUnit, 2)
- **In progress:** nothing. Phase E1's steps are all built and waiting for Evan's review.
- **Next:** the E1 exit gate:
  1. Both loaders in a client: enter, explore, `/spawn` home, die and respawn
  2. Load a 0.8.x save and check guilds, Jewel, Bellwake and schools
  3. TPS with 10 players in Edolas
  4. Report to Evan
- **Tests (2026-12-11):**
  - `./gradlew build`: passed, including `EdolasSaveTest` 2/2
  - `:neoforge:runGameTestServer`: 190/190 passed. The new ones:
    - the Wanderer starts the quest
    - a guardian appears for a quest player and drops its fragment
    - three different fragments unlock the Gate, while two kinds don't
  - Fabric dedicated server: the fragment item with rift data resolves; `/edolas rift` is registered
- **Open issues:**
  - The guardians and the Wanderer are reused vanilla mobs (a Vindicator and a villager), as with the Bellwake Warden. Custom models and a mask for the Wanderer would be new art for E2 or later.
  - Rift particles are vanilla `reverse_portal`. The style guide bans vanilla particles in magic. A rift isn't a spell, but look-dev may want our own sprite.
  - The Wanderer's dialogue is original text with no canon names (the plan's descriptive-title rule)
- **Decisions and open questions:** the rift and Wanderer locations are chosen by staff in-game, so nothing is hard-coded. Nothing goes to `main` without Evan's yes.
- **How to run:** as staff in the Overworld:
  1. Run `/edolas wanderer`, then go to three places and run `/edolas rift 1`, `/edolas rift 2` and `/edolas rift 3`
  2. On Easy or harder, as a non-staff player: talk to the Wanderer, visit each rift, beat its guardian and collect its fragment
  3. Walk through the Anima Gate (placed with `/edolas gate set`) carrying all three
