# HANDOFF: Celestial Spirit World, step S1.1 the realm (branch `terra/spirit-s1.1-realm`, from `main` at 2ec9862)

- **Goal:** the first step of the Spirit World dimension ([docs/spirit-world/PLAN.md](docs/spirit-world/PLAN.md)), Phase 5 step 5.8. Brad builds it. The Tartaros plan is in [docs/tartaros/PLAN.md](docs/tartaros/PLAN.md).
- **Last agent:** Claude, 2026-12-16
- **Local only:** the owner asked to keep this local for now. Not pushed.
- **Done:**
  - **Dimension `arcaneguilds:spirit_world`** (data: `dimension/spirit_world.json`, `dimension_type/spirit_world.json`, `worldgen/biome/starfield.json`):
    - A void with fixed night, so the vanilla stars show, and ambient light 0.6.
    - No beds, no raids, no mob spawns.
    - It is also added to the GameTest world preset (`tools/test/fixture/.../flat.json`).
  - **`world/spirit/SpiritRules`** (pure): entry rules, the place-of-peace rule, and the "time passed outside" maths (1 Spirit Day = 20 real minutes = 90 human-world days).
  - **`world/spirit/SpiritWorld`:**
    - A temporary Gate Plaza: a floating quartz disc with a gold rim and lantern spokes, laid at (0, 100, 0) on first arrival.
    - Enter and leave, with the way back saved per player, title cards, and the "about N months passed outside" message on leaving.
    - Damage is blocked in the dimension; only `/kill` still works.
    - Falling players are caught below y 40 and set back on the plaza.
    - Non-creative players can't break or place blocks.
    - Saved server state (`arcaneguilds_spirit_world`: open flag, plaza built).
  - **Commands:**
    - Players: `/spiritworld` (status), `enter` (Celestial Spirit mages), `leave`.
    - Staff: `send <player>`, `open`, `close`, `rebuild`.
  - **Hooks in `ArcaneGuilds`:** commands, the server tick, block break and place protection, and `blocksDamage`. `blocksDamage` is already called by both loaders.
- **Tests (2026-12-16):**
  - `./gradlew build`: passes on both loaders, with all JUnit tests (new `SpiritRulesTest`, 4 tests).
  - `:neoforge:runGameTestServer`: all 337 pass (new `SpiritWorldTests`, 5 tests: visit and return, non-Celestial refused but staff can send, closed gates, falling players caught, builds protected).
  - Not done yet: a client run to look at it.
- **Next:**
  1. S1.2: the real Gate Plaza and Hall of the King, made by code in `tools/art/spirit/`, and a starfield sky.
  2. S1.3: the weekly training stay and its XP.
  3. T1.1: the Tartaros dimension.
- **Decisions and open questions:** see the two PLAN files. In S1.1 only Celestial Spirit mages and staff can enter, pending the entry decision.
- **How to run:**
  - JUnit: `./gradlew :common:test`
  - GameTests: `./gradlew :neoforge:runGameTestServer -q | grep -E "required tests|failed at"`
  - In game: `/spiritworld send <you>` as staff, or `/spiritworld enter` as a Celestial Spirit mage.
