# Terraforming

Tracking issue: #5.

Covers terrain, worldgen, structures and dimensions. Put new code in `com.arcaneguilds.world` and worldgen JSON under `data/arcaneguilds/worldgen/`. Datapack-driven worldgen ports most easily when FairyCraft builds for both NeoForge and Fabric (#6).

## Fiore Hub v14 roadmap

Proposed for FairyCraft 1.0. Fiore Hub v14 is the main playable map for the single FairyCraft server operated by our team. This roadmap covers how that authored world and newly generated terrain fit into Minecraft Java 1.21.1 on NeoForge and Fabric.

## Where players go

Run the existing Fiore Hub v14 save as our persistent Overworld. Players arrive in Magnolia, travel between guilds on foot, leave through the city gates for the farm belt, and sail from Magnolia Harbor into the Sea of Fiore. Keep the western islands in their authored positions.

Bellwake is the existing guild-job port in a flat ocean dimension. Players visit it with `/port`, accept jobs at the lectern, and return with `/port home`. For 1.0, keep this quest area accessible on the same server. During testing, make a round trip from Magnolia and verify that a port job can still be completed.

## Places in scope

| Place | Decision for 1.0 |
|---|---|
| Magnolia | Preserve the walled city and market spawn. Keep Fairy Tail's hall on the south side, with its request boards, and Mermaid Heel at the northern harbor. Use Kardia Cathedral and the Sea Gate as orientation landmarks. |
| Port and capital landmarks | Magnolia Harbor serves as the playable port. Mercurius and the coliseum represent Crocus in the compact hub. Separate full-scale versions of Hargeon and Crocus are later candidates. |
| Countryside | Keep Millbrook, Stonebridge, Ashford, the terraced fields, and the East Forest homes. Use the farm belt as the visual reference for small structures in exploration terrain. |
| Sea of Fiore | Preserve Tenrou Island and its great tree to the northwest and Galuna to the southwest. Keep each island unique to the authored map. |

## How terrain is built

Deploy a verified copy of the latest Fiore Hub save to our server after a backup and a staging test. Its fixed streets, interiors, shop counters, sightlines, islands, and warp destinations depend on deliberate placement. Before release, verify the candidate save against the v14 landmarks and warp notes, and check the post-build shop, door, lighting, and landscape passes. The generator datapack alone does not establish that those passes ran.

For repeatable features outside the hub, start with vanilla structure templates and world-generation JSON under the shared mod resources. Use Architectury for registrations only if shared data alone cannot express a requirement. On the curated save, generate additions only in suitable newly generated terrain beyond the authored region. Determine the exclusion boundary from the actual v14 build footprint, including its sea and islands.

## Before 1.0

1. **Agree on the plan (#19).** Review the Overworld and Bellwake decisions, the locations above, and the first feature below. Record accepted changes here.
2. **Load the shared data (#20).** Establish the worldgen resource layout and check startup on both loaders. Record the versions tested and any registry or datapack errors.
3. **Ship one complete feature (#21).** Build a small Magnolia farmstead inspired by the existing farm belt: one timber shelter, a terraced field with a retaining wall, and a walkable entrance. Make it generate on suitable plains terrain. Confirm natural generation in a fresh test world on each loader, record seed and coordinates, and inspect the entrance, water, and foundation for gaps. Load a copy of an older save and check existing builds and Bellwake access.
4. **Verify the server starting world.** On a disposable copy, check spawn, the Fairy Tail request board, Magnolia Harbor, and both islands. Record the tested save version and restore procedure for our team.

Roadmap approval, worldgen implementation, and server testing are separate milestones. Evidence for one does not complete the others.

![Fiore Hub v14, including Magnolia and the western islands](fiore-hub-v14.png)
