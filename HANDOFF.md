# HANDOFF: LuckPerms permission nodes (branch `server/luckperms-permission-nodes`)

- **Asked for:** let the server use LuckPerms ranks for FairyCraft's staff commands, instead of needing `/op`. The server runs NeoForge.
- **Done:**
  - `core/platform/Permissions` (common): a node per staff command, `require(node)` and `requireAny(nodes)` for command trees. Operator level 2 still passes every check (ops, console, command blocks, functions); a node only adds access for players below it.
  - Nodes: `arcaneguilds.command.ledger.recover`, `arcaneguilds.command.ledger.reset`, and `arcaneguilds.command.fc.<sub>` for each of the 14 `/fc` subcommands. `/fc` shows for anyone with at least one of them.
  - NeoForge: `NeoPermissions` registers the nodes on `PermissionGatherEvent.Nodes` and checks them with `PermissionAPI`, which LuckPerms answers. Each node's default is operator level 2.
  - Fabric: `FabricPermissions` asks the fabric-permissions-api that LuckPerms ships, found at run time, so there's no new dependency. Without it, it falls back to operator level 2.
  - `server/README.md`: a "Ranks and permissions (LuckPerms)" section with install steps, example commands and the node table.
- **Not covered:** the Edolas `/edolas ...` commands live on the unmerged `terra/edolas-*` branches. They should use `Permissions.require` once both land.
- **Tests (2026-12-11, in this container):**
  - `./gradlew build`: passed.
  - `./gradlew :neoforge:runGameTestServer`: 194/194, including the new `PermissionTests`. It checks that every node is registered, that a player without op can't see `/fc` or `/ledger recover` while `/ledger` stays open, and that level 2 and the console keep them. An existing devmode test caught (and now covers) commands run at level 2 by a source other than the player.
  - Fabric server: starts without LuckPerms, and `/fc balance report` ran from the console.
  - **Not run with LuckPerms itself:** its downloads aren't reachable from this container. A real check on a server: give a non-op player `arcaneguilds.command.fc.rank`, have them rejoin, and run `/fc rank get <name>`.
- Delete this file in the final commit before merging.
