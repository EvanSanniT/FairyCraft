# Starlight • Lineup 1

![Sixteen original companion previews](Starlight.png)

An optional art kit for the [celestial companion work](../../../docs/magic/codex-implementation-plan.md). Open Starlight.html locally to compare full, reduced and disabled effects. The still and animation are concept previews. No game source set loads these files.

## Review before integration

The baseline at ada4baa8 already draws bodies through SpiritFx and gates and state overlays through CompanionFx. Preserve the existing gates, Gemini mirror, Horologium shelter and Crux sleep effects. Use one body per spirit. Prefer adapting the aura through the existing FxCanvas and FxBudget path, with the client comfort controls and the existing key palette. The standalone Java renderer here documents the prototype, not a second draw hook to install alongside those systems. See [technical notes](Claude-Handoff.md) for its inputs and tests. Roles in those notes are design ideas only.

## Reproduce

- Node 24, from this directory, run `node art.cjs` to rebuild the sprites, standalone renderer and HTML preview. The source templates are Aura.tpl and page.tpl.
- On a Minecraft 1.21.1 Mojang-mapped client development classpath with Java 21, compile the five Java files into a temporary directory. Run Check and AuraCheck with that output on the same classpath. The two checks exercise model poses and aura vertices independently.
- Before a gameplay change, verify four simultaneous casters with both loaders, no duplicate draws, shader compatibility, reduced motion, state visibility and the frame budget. These checks are still pending.
