# HANDOFF: Celestial Spirit World, steps S1.1 the realm and S1.2 the builds (branch `terra/spirit-s1.1-realm`, from `main` at 2ec9862)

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
- **S1.2 builds (done, local):**
  - `tools/art/spirit/make_spirit.py` writes `structure/spirit/gate_plaza.nbt` (14,248 blocks) and `structure/spirit/kings_hall.nbt` (41,935 blocks), plus `spirit/layout.json` (origins and the spots arrival, gate, door, altar and throne).
  - `world/spirit/SpiritBuilds` reads the layout and places the templates. The templates hold no air, so they float.
  - `SpiritWorld.ensurePlaza` places them on first arrival, and again whenever the layout `version` goes up (saved as `builds_version`). That is how a later build update reaches a live server.
  - `/spiritworld rebuild` re-places them.
  - The old disc is only a fallback if the templates are missing.
  - `tools/art/spirit/build_preview.py` (now with `--cut Y` for cutaways) draws the previews in `docs/spirit-world/img/`.
- **Tests (2026-12-16):**
  - `./gradlew build`: passes on both loaders, with all JUnit tests (new `SpiritRulesTest`, 4 tests).
  - S1.2: JUnit `SpiritLayoutTest` (2) passes; GameTest `plazaAndHallArePlaced` passes; all 338 GameTests pass.
  - S1.1: `:neoforge:runGameTestServer`: all 337 passed (new `SpiritWorldTests`, 5 tests: visit and return, non-Celestial refused but staff can send, closed gates, falling players caught, builds protected).
  - Not done yet: a client run to look at it.
- **Next:**
  1. S1.2b: a starfield sky renderer.
  2. S1.3: the weekly training stay and its XP.
  3. T1.1: the Tartaros dimension.
- **Decisions and open questions:** see the two PLAN files. In S1.1 only Celestial Spirit mages and staff can enter, pending the entry decision.
- **How to run:**
  - JUnit: `./gradlew :common:test`
  - GameTests: `./gradlew :neoforge:runGameTestServer -q | grep -E "required tests|failed at"`
  - In game: `/spiritworld send <you>` as staff, or `/spiritworld enter` as a Celestial Spirit mage.
