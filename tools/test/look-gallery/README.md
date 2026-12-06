# FairyCraft look-development gallery

Copy this directory into the datapacks folder of a **disposable Minecraft 1.21.1 world** before starting its server. Install the matching FairyCraft build on the server and both clients. As an operator, run `/function fc_bench:enter` to enter the flat gallery and place the caster stand and the three range dummies. Minecraft's spectator mode makes it easy to inspect other angles.

In the gallery, run `/fc vfx purple_rain` to replay a move and capture five frames in daylight and five at night. Use any lowercase move ID, or use `/fc vfx all` for the full catalog. Images are written under the client's `screenshots/fairycraft-bench/<capture time>/`. The command chat must be closed for capture. Each batch uses a new directory.

| Control after `/fc vfx` | Action |
| --- | --- |
| `pause`, `step`, `quarter`, `play` | Pause or resume, advance one simulation tick, play at quarter speed, or play at normal speed |
| `day`, `dusk`, `night` | Set local review lighting |
| `caster`, `side`, `ten` | Move to a preset camera position |
| `stop` | End the local replay |
| F6 | Capture the selected move again |

The L1 frames sample the start and end of the existing tell, the release, the final active geometry, and the first tick after expiry. An empty linger frame records how 0.8.1 ends the effect. The bench uses the move renderer with a fixed gallery origin and deterministic timing. A replay spends no mana and deals no damage.
