# FairyCraft look-development gallery

Copy this directory into the datapacks folder of a **disposable Minecraft 1.21.1 world** before starting its server. Install the matching FairyCraft build on the server and both clients. As an operator, run `/function fc_bench:enter` to enter the flat gallery and place the caster stand and the three range dummies. Minecraft's spectator mode makes it easy to inspect other angles.

In the gallery, run `/fc vfx purple_rain` to replay a move and capture five frames in daylight and five at night. Use any lowercase move ID, or use `/fc vfx all` for the full catalog. Images are written under the client's `screenshots/fairycraft-bench/<capture time>/`. The command chat must be closed for capture. Each batch uses a new directory.

| Control after `/fc vfx` | Action |
| --- | --- |
| `pause`, `step`, `quarter`, `play` | Pause or resume, advance one simulation tick, play at quarter speed, or play at normal speed |
| `day`, `dusk`, `night` | Set local review lighting |
| `caster`, `side`, `ten` | Move to a preset camera position |
| `stop` | End the local replay |
| `lance` | L2 gate scene: three ice lances fly at the 10-block dummy (five beats, day and night) |
| `shapes` | Every MeshFx primitive in a material, plus the sample spell shapes |
| F6 | Capture the selected move again |

The L1 frames sample the start and end of the existing tell, the release, the final active geometry, and the first tick after expiry. An empty linger frame records how 0.8.1 ends the effect. The bench uses the move renderer with a fixed gallery origin and deterministic timing. A replay spends no mana and deals no damage.

## Unattended run (CI)

`./gradlew :fabric:runBenchClient` (or `:neoforge:runBenchClient`) starts a client with `-Dfairycraft.autobench=true`. It creates a flat creative world, places the stand and dummies, captures `lance` from the side, caster and 10-block cameras, `shapes`, and every move from the side, writes `DONE` and quits. Images go to `<loader>/run-bench/screenshots/fairycraft-bench/auto/`. The **Build and test** workflow runs it on both loaders and uploads the images as `bench-fabric` and `bench-neoforge`.

`/fc vfx forms` shows Iron Bull's punching arm and Satan Soul's head and torso on player models. The automated front and rear views include a head turn and crouch. The two `hand-*` jobs record the local player's empty hand through the swing, then the attachment on a held item. For a focused run, set the JVM property `fairycraft.benchFormsOnly=true` on a bench client.
