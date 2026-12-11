# HANDOFF: Edolas E2.4 lacrima engines and vehicles

- **Step:** E2.4 in `docs/terraforming/edolas/PLAN.md` (on `terra/edolas-plan`). This branch starts from `terra/edolas-e2.3-lacrima`, so merge in this order: E1, then E2.3, then this.
- **Last agent:** Claude, 2026-12-11
- **Done (code in `common/.../world/edolas/vehicle/`):**
  - **Frames** (`VehicleFrame`): each is its own entity type and frame item. Right-click to set it down (skiffs on water). The first seat drives.

    | Frame | Moves | Needs engine | Seats | Tank |
    |---|---|---|---|---|
    | Lacrima Cart | land | Tier I | 1 | 8 Shards |
    | Magic Four-Wheel | land | Tier II | 2 | 16 Shards |
    | River Skiff | water | Tier II | 2 | 12 Shards |
    | Sky Skiff | flies | Tier III | 2 | 24 Shards |
  - **Engines** (`EngineTier`, `LacrimaEngineItem`):
    - Spark (I), Flame (II), Sky (III). They burn 1, 2 and 4 Shards per 100 blocks, and top speeds are about a horse, 1.5× a horse, and flight. Per PLAN.md.
    - Right-click a vehicle with an engine to fit it. Sneak and right-click with an empty hand to take it out.
  - **Building engines:** hold a blueprint at a Lacrima Refinery. The blueprint is kept.
    - Spark: 1 Refined Core + 2 iron blocks
    - Flame: 2 cores + 4 iron blocks
    - Sky: 4 cores + 6 iron blocks
  - **Fuel:**
    - Right-click a vehicle with Shards to refuel; it takes only what fits.
    - Fuel burns on the server from the distance actually travelled. A jump of more than 16 blocks in one tick counts as a teleport and burns nothing.
    - With an empty tank the vehicle coasts to a stop. A Sky Skiff glides down slowly instead.
    - Every whole Shard burned drains the Magic Reserves (`drain_per_engine_shard`).
  - **Driving:** works like vanilla boats: the driver's own client moves the vehicle and the server follows.
    - W and S throttle; A and D steer.
    - Land vehicles climb 1-block steps.
    - The Sky Skiff climbs or dives with where you look.
    - The driver's action bar shows engine and fuel.
  - **Motion sickness:** Dragon Slayers riding any lacrima vehicle get sick, through the existing `MotionSickness` system. The existing cures still work.
  - **Breaking:** a player's own hits (or an explosion) break a vehicle. It drops the frame, which keeps its fuel, and the engine. Spells and arrows don't break vehicles.
  - **Saves:** fuel and engine are saved with the entity.
  - **Black market:**
    - Sells the three blueprints: 8, 24 and 48 Shards.
    - Sells an **Overclocked Flame Engine** (40 Shards + 1 core): +25% speed, same fuel.
  - **Recipes for the frames** (my placeholders; tune them):
    - Cart: minecart + iron
    - Four-Wheel: minecart + glass + iron blocks
    - River Skiff: any boat + iron
    - Sky Skiff: boat + phantom membranes + iron blocks
- **Models:**
  - `tools/art/edolas/make_vehicles.py` holds one parts table per vehicle. It writes `vehicle/client/VehicleModels.java` and matching textures, so the two can't drift apart.
  - Engines and propellers appear only when an engine is fitted. Lacrima crystals glow while there's fuel. Wheels turn with distance.
  - **These are placeholders.** Replace them with Blockbench models when a modeller is free. Swap `VehicleModels`, keep `VehicleRenderer`'s part-name roles, or replace the renderer.
- **Results (2026-12-11):**
  - `./gradlew build` ✓
  - JUnit `FuelMathTest` 8/8 ✓
  - NeoForge GameTests **210/210** ✓. `VehicleTests` (9 tests):
    - stops at 0 fuel
    - burning drains the reserves
    - Dragon Slayer rider gets nausea
    - engine tiers and refuel
    - breaking keeps fuel and engine
    - save and load
    - refinery builds engines
    - dealer stock
    - frame item places the vehicle
  - **Real client, NeoForge** (bench journey after the E1 steps, `-Dfairycraft.benchEdolasOnly=true`): 7/7 PASS. New steps:
    - 5: the four vehicles render
    - 6: the cart, driven with the forward key, went 21.7 blocks and the server burned 0.21 Shards
    - 7: the Sky Skiff climbed 20 blocks looking up
    - Contact sheet: `docs/terraforming/edolas/media/e2.4-vehicles-neoforge.jpg`
  - **Real client, Fabric:** the same journey, 7/7 PASS, with the same numbers.
  - Fabric dedicated server: vehicles summon, fuel and engine save and load, items exist.
- **Not done / next:**
  - **Wanted for overclocked engines:** needs E3's Wanted system. The hook point is marked in `LacrimaVehicle.serverTick`.
  - **Royal transport airship:** E3, per plan.
  - **Overworld SE-plug version:** optional; Evan decides.
  - **Blueprints sold in Louen:** Louen isn't built yet, so only the black market sells them.
  - **Not tested:** a person driving by hand on a real server with lag. The client-driven movement is vanilla's boat method, so it should hold up, but try it.
- **Decisions for Evan:** frame and engine recipes, blueprint prices, tank sizes, whether overclocked engines should also burn more fuel, the Overworld SE-plug version.
