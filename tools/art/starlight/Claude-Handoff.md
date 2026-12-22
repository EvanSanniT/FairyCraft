# Starlight • Lineup 1 effect layer

Open Starlight.html in a browser. Toggle full, reduced and off, or press Cast pulse. This is a 2D animation of the effect sprites over the original model previews. Its color and depth are approximate. The game code renders actual 3D quads. The ring is decoration, with no targeting or range meaning.

## Client integration
Place CelestialAura.java alongside the other client classes with the same package declaration. Copy assets/ into src/main/resources/. The original model skin celestial.png still goes in assets/arcaneguilds/textures/entity/spirit/. Keep the base Lineup 1 model, UVs and animations intact. Skip the aura when the companion is invisible to the local player or the user disables effects. Call once per visible companion from the client entity renderer, after restoring its world-aligned pose at entity feet. Use the passed buffer source. Do not call inside the animated bone transform or flip it like the living model.

```java
var mc = net.minecraft.client.Minecraft.getInstance();
var camera = mc.gameRenderer.getMainCamera();
CelestialAura.draw(poses, buffers, SpiritCompanion.spirit(entity.key()),
    entity.tickCount + partialTick, entity.getId(),
    camera.getYRot(), camera.getXRot(),
    camera.getPosition().distanceToSqr(entity.position()),
    flash, mc.options.particles().get() != net.minecraft.client.ParticleStatus.ALL);
```

The host renderer supplies flash, normally zero. Set it to 1 on the existing arrival or successful cast cue, then fall to 0 over 11 ticks with partial-tick interpolation. Keep it local to the companion. Use an existing visual-effects toggle or skip the draw call for minimal particles if desired. No network message, extra entity, item registration or spell balance change is required.

Up close the budget is one rotating seal, one shoulder halo and at most ten sparkles. At 18 blocks or in reduced mode only the halo and up to two stars remain. Fade from 24 to 32 blocks. Stars crossing the upper front are suppressed near the center. Test in crowded fights, against walls, from above and in water, with BSL enabled and disabled. Fullbright textures do not cast dynamic world light.

## Verification and regeneration
Check.java tests the unchanged poses. AuraCheck.java exercises 15,360 combinations of spirit, age, camera, distance and quality and checks geometry budgets, UVs and pose balance. Both ran against the local mapped 1.21.1 libraries. The game renderer hookup and shader behavior have not been playtested. Compile these client sources on the mapped NeoForge 1.21.1 development classpath with Java 21. Run node art.cjs with Node 24 for the sprites, Java aura source and gallery. Edit Aura.tpl before regenerating. plate.cjs also exports the unlabeled still.
# FairyCraft • Celestial companions for Java 1.21.1
Design and client model kit. Keep all existing server rules. Start with Leo and Aquarius, then Taurus and Aries. The other concepts are optional depending on the target branch's key registry.

## Integration
- Checked the local Arcane Guilds 0.9.2 artifact. Its celestial_spirit.json names open_gate_leo and open_gate_aquarius as starter moves. The separate SpiritCompanion entity exposes key() and static spirit(String). SpiritCompanions controls selection, rest and owner state. Check current source before integrating. A gate move and a persistent companion may take different render paths.
- Place CelestialModels.java and CelestialPose.java in your client-only renderer package with a package declaration. Place celestial.png in assets/arcaneguilds/textures/entity/spirit/. Bind that exact texture, 256 × 256. Keep client imports out of common server initialization.
- Match SpiritCompanion.spirit(entity.key()) to CelestialModels.IDS. Use the existing fallback for unrecognized keys. Cache layer definitions and bake roots during renderer creation or resource reload. No mesh construction per tick. Reset every ModelPart to its initial pose before each entity, then apply walking and look rotations for relevant parts, then CelestialPose.apply(root, id, ageInTicks, castProgress). Use zero for an inactive cast. Draw with the ordinary living renderer model transform, feet at model Y 24. Do not render a second copy via the existing effects layer.
- Attach castProgress to actual synchronized move timing. The samples animate signature parts only. Add hand follow-through and footwork during integration. Do not spawn extra entities for Pisces, Gemini's mirror or Libra's scales. Retain existing collision, targeting, mana, progression and keys. Fit visual scale to live hitboxes and test camera clearance before release.
- Visual theme: the harbor lantern's jewel lights first, followed by a warm brass rim. On departure reverse that order. For crowds try four nearby glints per summon, no persistent particle emitters, and skip secondary particles beyond 24 blocks. This is an initial design target, not a benchmark.

## Acting notes
| Spirit | Visual cue | Proposed role |
|---|---|---|
| Leo | Raise the sun gauntlet and flash once on contact | Guardian |
| Aquarius | Tip the urn, time a teal ribbon to the wave | Area control |
| Aries | Bounce the satchel, wool puffs on guard | Shield |
| Taurus | Lift hammer before the impact | Heavy attack |
| Gemini | Spin the mirror to catch a flash | Misdirection |
| Cancer | Brace the larger claw and ring the bell | Defense |
| Virgo | Float the seed box upward | Support |
| Libra | Bring the pans level | Balance |
| Scorpio | Swing the tail lantern | Pressure |
| Sagittarius | Raise the bow to sightline | Ranged |
| Capricorn | Tilt the sextant toward the target | Guidance |
| Pisces | Counter-bob both fish around one lantern | Mobility |
| Ophiuchus | Turn the serpent about its staff | Control |
| Lyra | Rock the lyre with each chord | Support |
| Pyxis | Spin then settle the compass needle | Scout |
| Horologium | Pause the pendulum at the peak | Protection |
