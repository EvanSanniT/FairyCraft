# FairyCraft visual style guide

How magic in FairyCraft must look, sound and feel. Every move, HUD element and screen follows this guide. Per-move details are in [vfx-specs.md](vfx-specs.md). Agents: this is your quality bar, so read it before writing any rendering code.

## 1. Art direction in one paragraph

FairyCraft should look like a **polished Minecraft magic modpack**, in the same family as Iron's Spells 'n Spellbooks or Ars Nouveau, with Fairy Tail as the inspiration for *what* each magic does. We are **not recreating the anime** in Minecraft: no cel-shaded look, no character likenesses, no shot-for-shot scenes. Every spell announces itself with a glowing magic circle and a short wind-up, then a bright, fast release that ends in a satisfying impact. Everything is built from vanilla-style pixel-art particles, blocky models and Minecraft sounds, with bold saturated color and glowing cores, so it sits naturally next to vanilla blocks and mobs. Effects must be readable from a distance, so a player 15 blocks away can tell which spell is coming and where it will land. They should never be noise: clear shapes beat particle soup.

**Pillars:**
1. **Readable.** Every move has a unique silhouette (lance, wave, ring, wall, pillar). Its telegraph shows where it will hit before it does.
2. **Satisfying feedback.** A short wind-up, a fast release and a clear impact (hit flash, small knockback, a sharp sound), with a short linger after. It should feel as good as a good modpack spell, never over the top.
3. **One school, one color story.** Each school owns a palette, and its circle, particles, HUD icon and Ledger page all use it.
4. **Minecraft-native.** Pixel-art particle sprites at 8×8 or 16×16, no blurry gradients, and textures snapped to the 16-pixel grid. Shapes are built from quads and blocks rather than smooth meshes.
5. **Respectful of performance and comfort.** It stays within budget with 20 players, and reduced motion is always honored.

## 2. The five beats of every move

Every move plays these beats. Timings are in game ticks (20 per second); the vfx spec gives each move's exact values.

| Beat | Purpose | Typical length | Visual rules |
| --- | --- | --- | --- |
| **1. Circle** | Announce the school and the aim | 2–6 t | A magic circle in the school's colors appears at the casting hand (single-target) or on the ground or target area (AoE, defensive). It spins in at 0→100% scale with an ease-out curve. The circle is the school's SVG exported to PNG (section 5). |
| **2. Wind-up** | Telegraph | 2–10 t (charge moves up to 20 t) | The circle brightens, particles gather inward toward the hand or point, and a soft hum rises in pitch. For AoE moves, a translucent ground marker shows the exact area. |
| **3. Release** | The cast | 1–3 t | A flash at the source (a 2–3 t full-bright burst), a burst of 6–12 particles, and the main shape launches: projectile, beam, wave, wall or summon. |
| **4. Travel / active** | Show the path or the shield | depends on the move | Projectiles leave a ribbon trail in the core color, beams render as layered quads (core plus outer glow), and walls or shields shimmer with a slow pulse. |
| **5. Impact & linger** | Payoff | 4–20 t | A hit flash on the target (white overlay, 2 t), a burst on contact, a shockwave ring on the ground for heavy hits, and lingering embers, frost or sparks that fade over 10–20 t. Shields crack visibly when hit and shatter into shards when broken. |

Cancelled or failed casts (no mana, on cooldown) show the circle flickering out over 4 t, with a dull "fizzle" sound. Never fail silently.

## 3. School palettes

Each palette has a **core** (the brightest color, used for glowing centers and full-bright particles), a **primary** (the main body color) and an **edge** (a darker outline or shadow, for contrast against bright skies). The six elemental palettes match the existing circle SVGs in `tools/art/circles/`.

| School | Core | Primary | Edge | Feel |
| --- | --- | --- | --- | --- |
| ice_make (Gray) | `#E7FAFF` | `#65DAFF` | `#1B5E8C` | crisp, crystalline, angular shards |
| water (Juvia) | `#AAFCF0` | `#3FAAFF` | `#14407A` | flowing, curved, glossy |
| fire (Macao) | `#FFDD92` | `#B04BFF` (purple flame) | `#3A0F5C` | flickering, purple fire with a hot gold core |
| wind (Erigor) | `#E0FFAF` | `#79D995` | `#2C6B45` | sharp crescents, streaks |
| lightning (Yuri/Laxus) | `#FFF09B` | `#FFD43B` | `#BCA0FF` (violet edge) | jagged, instant, flickering |
| earth (Jura) | `#FFE8A0` | `#DF9650` | `#5B3A1E` | heavy, chunky stone, dust |
| sword_magic (Erza) | `#FFFFFF` | `#C9D3E0` (steel) | `#C0392B` (scarlet) | gleaming blades, scarlet accents |
| card_magic (Cana) | `#FFF3C4` | `#E74C3C` / `#2E86DE` (card red and blue) | `#2C1A12` | spinning cards, gold trim |
| guns_magic (Alzack & Bisca) | `#FFF7D6` | `#F5B041` (muzzle gold) | `#4A3B2A` | tracer lines, rings |
| beast (Elfman) | `#FFE0B2` | `#8D6E63` (fur) | `#3E2723` | heavy, primal, dust and claws |
| demon (Mirajane) | `#F8C8FF` | `#6A1B9A` | `#1A0526` | dark aura, crackling violet |
| celestial_spirit (Lucy) | `#FFF8E1` | `#F4D03F` (gold) | `#1F3A93` (night blue) | stars, golden keys, sparkles |
| solid_script (Levy) | `#FFFFFF` | `#5DADE2` | `#1B2631` | glowing letters, clean |
| script_magic (Freed) | `#E8D7FF` | `#8E44AD` | `#1B1036` | runes, purple script lines |
| animal_soul (Lisanna) | `#FFFFFF` | `#F5B7B1` | `#6E2C00` | soft, feathered, playful |
| seith_magic (Bickslow) | `#D4FFE9` | `#1ABC9C` | `#0B3D2E` | ghostly soul flames, totems |
| edolas_staves (Mystogan) | `#F2F3F4` | `#7F8C8D` with `#9B59B6` runes | `#17202A` | layered circles, mist |
| dynamic_ice_make (Lyon) | `#F0FBFF` | `#A9CCE3` | `#2E4053` | flowing ice animals, softer than Gray's |
| gravity_sword (Kagura) | `#F5EEF8` | `#4A235A` | `#0B0B1A` | heavy purple pressure, clean sword arcs |
| heavenly_body (Jellal) | `#FFFFFF` | `#D6EAF8` with `#F7DC6F` stars | `#0B1A3A` | starlight, constellations |

Rules:
- Full-bright (emissive) rendering is only for core-colored elements. Primary and edge colors are lit normally, so effects still feel part of the world at night.
- Two schools must never look the same at a glance. If they share a hue (ice_make and dynamic_ice_make), they must differ in shape language: Gray is angular, Lyon is flowing animal forms.
- Damage-type tints on the target (burn, freeze, shock) use the attacker's palette.

## 4. Shape language by role

| Role | Shape language | Telegraph |
| --- | --- | --- |
| SINGLE_TARGET | Narrow, fast, pointed: lances, bolts, fists, beams. One clear line from caster to target. | A small hand circle, plus a thin aim line for 3 t on lock-on moves |
| AOE | Wide and rounded: waves, rings, rains, cones, pillars | A ground marker in the primary color at 25% alpha, showing the exact radius or cone, for the whole wind-up |
| DEFENSIVE | Solid planes, domes, armor shells, with a visible "health": cracks appear at 50% and it shatters at 0 | The circle forms where the shield will stand |

## 5. Magic circles

- Source art is SVG in `tools/art/circles/<school>.svg`, made with the existing `tools/art/ledger/illustrate.py` approach, or by hand in the same style: concentric rings, school runes and six-fold symmetry. Export each one to `assets/arcaneguilds/textures/effect/circle/<school>.png` at 128×128 and at 64×64 for the HUD.
- Render it as a camera-facing quad (hand circle) or a ground-aligned quad (AoE), with additive blending. The inner ring rotates at +30°/s and the outer ring at −20°/s, as two layers of the same texture.
- Every one of the 20 Phase 1 schools needs its own circle. Make the 14 that don't exist yet.

## 6. The shared VFX toolkit (build once, use everywhere)

Build these in `common/.../magic/client/vfx/` during build step 1.2. Moves describe themselves as data and call the toolkit, so they never hand-roll particles.

| Piece | What it does |
| --- | --- |
| `FxRenderTypes` | Custom `RenderType`s: `additiveGlow` (additive blend, no cull, full-bright, no depth write), `translucentWorld` (for walls and shields), `beam` (a layered quad strip). Use the vanilla `RenderType.create` and `RenderStateShard` pieces only. |
| `FxParticles` | Our own registered particle types (Architectury `ParticleProviderRegistry`): `glow_spark`, `shard`, `ember`, `rune`, `ring`, `smoke_puff`, `star`, `card`. They are tinted per school at spawn time, with pixel-art sprites in `textures/particle/` (8×8, 4-frame animation where it helps). |
| `CircleRenderer` | Draws magic circles in hand, ground or target space, with spin-in, pulse and fizzle. |
| `TrailRenderer` | Ribbon trails for projectiles: a ring buffer of the last 8 positions drawn as a tapered quad strip from core to transparent. |
| `BeamRenderer` | Two to three layered quads (core, glow, outer haze) with a scrolling texture and a jagged mode for lightning. |
| `ShockwaveRenderer` | An expanding ground ring that fades over 8–12 t. |
| `ShieldRenderer` | A translucent plane or dome with a hex or flower pattern, crack overlays at 50% and 25%, and a shatter into `shard` particles. |
| `HitFlash` | A white overlay on the struck entity for 2 t, plus a small upward knock. |
| `ScreenFx` | A light camera shake (max 0.3°, 4 t) for heavy impacts within 6 blocks, and a brief edge vignette in school color when the player casts slot 2. It goes through a platform interface: the NeoForge camera event on NeoForge, a small client mixin on Fabric. It is off in reduced motion. |
| `FxTimeline` | Plays the five beats from a move's `visual` JSON block, so timings are data, not code. |
| `FxBudget` | Counts live particles per player and globally, and thins out spawns when over budget (section 9). |

Extend the move JSON `visual` block to drive this:

```json
"visual": {
  "palette": "ice_make",
  "circle": { "space": "hand", "scale": 0.9, "ticks": 4 },
  "windup": { "ticks": 6, "gather": "shard", "count": 10, "ground_marker": false },
  "release": { "flash": true, "burst": "shard", "count": 8, "sound": "arcaneguilds:ice_make.lance.release" },
  "travel": { "model": "ice_lance", "trail": true, "trail_color": "core" },
  "impact": { "burst": "shard", "count": 14, "shockwave": false, "hit_flash": true, "linger": "frost", "linger_ticks": 16 },
  "reduced_motion": { "count_scale": 0.35, "shake": false }
}
```

## 7. Models and textures

- **Projectile and summon models:** simple original models built from cubes and quads, sized for Minecraft, with emissive layers for glowing parts. For example, an ice lance is three stretched, tapered crystal quads, and Leo's summon is a blocky golden lion spirit made of glowing cubes and particles, in the style of a vanilla mob rather than an anime character. A geometry library is allowed only if Evan approves a dependency later; Phase 1 uses vanilla entity renderers.
- **Holder items** (keys, deck, guns, staves, sword, dolls): 16×16 pixel-art item textures with a 2-frame shimmer. Each has its own original design in the school palette and looks like a modded Minecraft item.
- **Walls and terrain effects:** temporary blocks with custom textures (`shaped_ice`, `iron_rock`, `letter_wall`, `rune_barrier`). Each has a translucent or emissive layer, cracks as it nears expiry, and breaks with a particle burst, never just disappearing.

## 8. HUD, Ledger and UI

- **Spell HUD** (bottom center, just above the hotbar): two square slots labeled with the bound key (Z, X; later C, R). Each shows the move icon (a 32×32 pixel-art icon in the school palette), a radial cooldown sweep in the edge color, its Ethernano cost, and a 3 t flash when the move comes off cooldown. An empty or locked slot shows a dim padlock.
- **Ethernano bar:** a slim bar under the slots, filled with the school's primary color and a moving shimmer. It flashes red when a cast fails for lack of mana.
- **Form timer** (for Take Over forms now, and power-up forms in Phase 3): a thin ring around the slots that drains as the form runs out.
- **Ledger (K):** keep the current illustrated Magnolia guild ledger look (parchment, ink, hand-drawn plates). Each school page shows its circle, its two moves with icons and a looping preview animation, and the character and scene. Phase 2 adds a mastery bar and the unlock path.
- **Typography:** the vanilla font for gameplay text. Titles in the Ledger may use a pixel display font made for the project.
- **UI scale:** test at GUI scales 2, 3 and 4, and at 740×480 (the existing compact-screen case).

## 9. Performance budgets

| Budget | Limit |
| --- | --- |
| Live particles from one player's magic | ≤ 150 (≤ 50 in reduced motion) |
| Live magic particles client-wide | ≤ 600; `FxBudget` thins the oldest and farthest first |
| Extra client frame time while casting | ≤ 2 ms on the test machine |
| Server tick cost of casting | ≤ 1 ms p95 with 4 players casting continuously |
| Network | VFX are client-side from one `CastFx` packet (move id, positions, seed); no per-particle packets |
| Distance culling | Full detail within 32 blocks, circles and impacts only to 64, nothing beyond |

## 10. Sound design

- Every move has sound events for **windup**, **release** and **impact** (plus **loop** for channels and shields), registered in `sounds.json` with subtitles, e.g. `arcaneguilds:ice_make.lance.release`.
- **Phase 1:** build these as layered vanilla sounds (two or three vanilla events per beat, with pitch and volume set in `sounds.json`). For example, an ice lance release layers `block.amethyst_block.break` (pitch 1.4) with `entity.player.attack.sweep` (pitch 1.6). Randomize pitch by ±8% per play.
- **Later:** original `.ogg` files made for FairyCraft can replace the layers without code changes. No ripped anime audio.
- Volume: impacts are the loudest beat, and windups stay quiet but audible at 12 blocks so they warn other players.

## 11. Accessibility and comfort

- The existing **reduced motion** toggle (`config/fairycraft-reduced-motion`) keeps every circle, ground marker, shape and impact, but cuts particle counts to about 35%, turns off camera shake and vignette, and shortens lingering effects.
- Don't rely on color alone: every AoE has a visible shape outline, and every defensive move has a distinct sound.
- Avoid full-screen flashes. Flashes stay local to the effect and last 3 t or less.

## 12. Visual review checklist (agents run this before reporting)

- [ ] It looks like it belongs in a polished Minecraft modpack (vanilla-style pixels, blocky shapes), not like an attempt to recreate an anime scene.
- [ ] All five beats are visible, with timings matching the vfx spec within ±2 t.
- [ ] The palette matches section 3, and core elements are full-bright while the rest is lit normally.
- [ ] The move is identifiable from 15 blocks away in a screenshot.
- [ ] The AoE marker matches the real hit area exactly (verify with the GameTest's radius).
- [ ] Impact has a hit flash, a burst, a sound and a linger; shields crack and shatter.
- [ ] HUD slot icon, cooldown sweep and cost are present and correct.
- [ ] Reduced motion is checked, and the budgets are checked with 4 players.
- [ ] It looks correct on both Fabric and NeoForge (screenshots from each).
- [ ] No borrowed assets.
