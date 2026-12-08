# Codex implementation plan: FairyCraft roadmap to a finished mod and server

**Paste this whole file to Codex.** Agents must also follow [`AGENTS.md`](../../AGENTS.md) (workflow, hard rules, report format), the [visual style guide](visual-style-guide.md) and the [per-move VFX specs](vfx-specs.md); every player-visible feature must meet them. It is written as instructions to the implementing agent. Background research: [research/mods-and-games.md](research/mods-and-games.md) and [research/fairy-tail-reference.md](research/fairy-tail-reference.md).

---

## 0. Context for Codex

You are working in `EvanSanniT/FairyCraft`. The mod id is `arcaneguilds` (display name "Arcane Guilds", pack name FairyCraft), currently **v0.8.0**, Minecraft **Java 1.21.1**, **NeoForge 21.1.268**, **Java 21**, network protocol 8.

Today the source lives in `magic-update/src/com/arcaneguilds/**` (about 4,800 lines). There is no Gradle: `magic-update/build.py` compiles with ECJ against a locally installed NeoForge. There is no CI. Old release JARs were committed under `releases/`; the repo reorg (PR 8) moves them to GitHub Releases and git-ignores the folder.

Key current classes:
- `magic/School.java`: enum of 11 schools with `Path { CASTER, HOLDER, TRANSFORMATION }`. Most schools have **one** move.
- `magic/Move.java`: enum of 13 moves (`name, ethernano cost, cooldown ticks, ...`, optional required item).
- `magic/Casting.java`: one NeoForge `@EventBusSubscriber` server controller for every move.
- `magic/MagicData.java`, `registry/ModRegistry.java`: player attachment (schema 1) and registries.
- `client/ClientEvents.java`: K opens the Ledger, **Z** casts, **X** leaves Demon form.
- `guild/**`, `port/**` (Bellwake dimension), `block/**`, `command/**`, `network/ModNetwork.java`, `event/CommonEvents.java`.
- Tests: 23 NeoForge GameTests in `test/` and `port/BellwakeTests.java`.

Areas of the code (Evan and bmichel32 pick issues in any area; nobody owns one):
- **Magic:** `com.arcaneguilds.magic`, Ledger client screens and effects, `art/circles`.
- **Guilds and terraforming:** `guild/`, `port/` (Bellwake), and a future `com.arcaneguilds.world` package plus `data/arcaneguilds/worldgen`.
- **Shared core:** `ArcaneGuilds`, `registry`, `network`, `event`, build files.

## 1. Ground rules

1. **Goal.** (a) The mod builds and runs on **both NeoForge and Fabric** for 1.21.1 from one codebase. (b) Every Caster, Holder and Transformation school starts with **exactly two moves**: **one single-target DPS move**, plus **either one AoE move or one defensive move**. (c) The game is finished in three build phases, each moving both the mod and the server toward completion: **Phase 1** every magic a player can pick at the start, with its two moves, on a server that is ready to host; **Phase 2** magic progression and combos; **Phase 3** Lost Magic and power-up transformations. See section 2.
2. **Do not copy** code, textures, models, sounds or text from other mods, including `nightmaresfairytail-*.jar` (All Rights Reserved). Mechanics in the research doc are inspiration only. All art stays original to this repo.
3. **Do not change guild or Bellwake behavior.** You may move those files into the new module layout and replace NeoForge-only calls with the platform layer, nothing else. Their gameplay, save formats and tests must be unchanged.
4. **Steps are commits.** Do the phases, and the numbered steps inside them, in order. Each step must compile both loaders and pass all tests before you commit. Work on one branch per step and push work-in-progress checkpoints to it, with a `HANDOFF.md`, as you go, so another agent can resume if you stop (AGENTS.md sections 3a and 3b). **Ask Evan before anything goes to `main`:** when a step is ready, show him what changed and the test results, and merge to `main` only after he says yes. If `main` has moved, rebase onto it first; never force-push `main`. If a step cannot pass, stop and report instead of asking to push. Tags and GitHub Releases also need his yes. Finish a phase completely before starting the next.
5. **Keep save compatibility.** A 0.8.0 world must load in the new build: guilds, Jewel, Bellwake chunks, claims and the player's chosen school survive.
6. **Versions are FairyCraft modpack releases and bump the patch number only** (Evan's rule): 0.8.1, 0.8.2, 0.8.3 and so on. A version belongs to the whole pack (magic, guilds and terraforming together), not to magic alone. **1.0.0 is the finished project** and is tagged only when Evan says so. Each completed step ships in the next modpack release; the milestones are plain "FairyCraft 0.8.1", "FairyCraft 0.8.2", etc. Expected order: step 1.1 in 0.8.1, the look update (L1–L6, [look-update.md](look-update.md)) in 0.8.2, steps 1.2–1.4 in the following releases, step 1.5 in parallel whenever it is ready, then Phase 2 and Phase 3 steps in later 0.8.x releases. Bump the network protocol (9, 10, …) on any release that changes packets.

## 2. Roadmap

| Phase | Goal | Mod work | Server work | Release |
| --- | --- | --- | --- | --- |
| **1. Every starting magic** | A new player can pick any non-Lost magic and fight with its two moves, on Fabric or NeoForge | Multiloader build, the look update (VFX toolkit, our own particles, hero slice), data-driven moves, the two-move kit rule, all 20 starting schools | Server packs for both loaders, config, start scripts, backups, CI and GitHub Releases | next 0.8.x modpack releases |
| **2. Progression and combos** | Mages grow and fight together: ranks, mastery, moves 3 and 4, mana growth, move chains, Unison Raids | Mastery XP, rank gates, move unlocks, Ledger progression page, combo system, Unison Raid | Progression config, anti-farming limits, balance logging, leaderboard | following 0.8.x releases |
| **3. Lost Magic and power-up transformations** | The top end of Fairy Tail: Dragon/God/Devil Slayers, other Lost Magic, and power-up forms such as Dragon Force and Satan Soul: Halphas | Lost Magic schools and how to earn them, a form system for power-ups | Events and arena hooks, performance pass with a full server, 1.0 launch checklist | later 0.8.x releases; 1.0.0 only when Evan calls the game finished |

Lost Magic is never pickable at the start. "Transformation" as a magic type (Take Over: Elfman, Mirajane, Lisanna) is starting magic in Phase 1; Phase 3 "transformations" are power-up forms layered on top of a school. Guild and terraforming features are separate issues (#4, #5); this plan only adds hooks they can use.

# Phase 1: every starting magic, two moves each

## 3. Step 1.1: Gradle multiloader skeleton (Architectury)

Create a standard Architectury project at the repo root. Use the generator's layout (generate.architectury.dev) for Minecraft 1.21.1 with Fabric and NeoForge, Mojang mappings.

```
settings.gradle            include 'common', 'fabric', 'neoforge'
build.gradle               architectury-plugin 3.4.x, dev.architectury.loom 1.7–1.9 (pick the newest that supports 1.21.1)
gradle.properties          minecraft_version=1.21.1
                           mod_version=0.8.1
                           maven_group=com.arcaneguilds
                           archives_name=arcaneguilds
                           architectury_api_version=13.0.8
                           fabric_loader_version=0.16.x (latest for 1.21.1)
                           fabric_api_version=0.116.x+1.21.1 (latest for 1.21.1)
                           neoforge_version=21.1.268
common/                    vanilla + Architectury API only
fabric/                    fabric.mod.json, entrypoints, Fabric-only services
neoforge/                  neoforge.mods.toml, @Mod entrypoint, NeoForge-only services, GameTests
gradlew, gradle/wrapper    commit the wrapper
```

Verify the exact latest versions of Architectury Loom, Fabric Loader and Fabric API for 1.21.1 on Modrinth/Maven before pinning them. Use Java 21 toolchains.

Move code:

| From | To |
| --- | --- |
| `magic-update/src/com/arcaneguilds/magic/**` | `common/src/main/java/com/arcaneguilds/magic/**` |
| `magic-update/src/com/arcaneguilds/client/**` | `common/src/main/java/com/arcaneguilds/magic/client/**` (Ledger, effects, payload handlers) |
| `guild/**`, `port/**`, `block/**` | `common/src/main/java/com/arcaneguilds/guild/**`, `.../port/**`, `.../block/**` (same package names) |
| `ArcaneGuilds`, `registry`, `network`, `event`, `command` | `common/src/main/java/com/arcaneguilds/core/**` |
| new | `common/src/main/java/com/arcaneguilds/world/package-info.java` (empty package for terraforming) |
| `magic-update/resources/assets/**`, `data/**` | `common/src/main/resources/**` |
| `META-INF/neoforge.mods.toml` | `neoforge/src/main/resources/META-INF/` |
| new | `fabric/src/main/resources/fabric.mod.json` |
| GameTests | `neoforge/src/main/java/com/arcaneguilds/neoforge/test/**` (they use NeoForge's GameTest hooks) |
| `magic-update/art/**`, `test/setup_bellwake_world.py` | `tools/art/**`, `tools/test/**` |

Replace NeoForge-only APIs in `common`:

| NeoForge API used today | Common replacement |
| --- | --- |
| `DeferredRegister` / NeoForge registries | `dev.architectury.registry.registries.DeferredRegister` |
| `@EventBusSubscriber`, `ServerTickEvent`, `LivingDamageEvent`, `PlayerEvent.Clone` etc. | `dev.architectury.event.events.common.*` (`TickEvent`, `EntityEvent`, `PlayerEvent`). Where Architectury has no hook (for example incoming-damage modification), add an interface in `core/platform/` and implement it with a NeoForge event in `neoforge/` and a Fabric event or a small mixin in `fabric/`. |
| `PacketDistributor`, `CustomPacketPayload` registration | `dev.architectury.networking.NetworkManager` with `CustomPacketPayload` types (1.21 style) |
| `RegisterKeyMappingsEvent` | `dev.architectury.registry.client.keymappings.KeyMappingRegistry` |
| `AttachmentType` for player data | `core/platform/PlayerStore` interface: NeoForge `AttachmentType` in `neoforge/`, Fabric Data Attachment API (`fabric-data-attachment-api-v1`) in `fabric/`. Same NBT codec, same attachment id, so NeoForge saves keep working. |
| NeoForge `SavedData` | vanilla `SavedData` (already vanilla) |
| `RegisterCommandsEvent` | `dev.architectury.event.events.common.CommandRegistrationEvent` |
| Dimension JSON (`bellwake.json`) | unchanged, data pack works on both loaders |

Use `@ExpectPlatform` only for small leftovers. Keep `common` free of any `net.neoforged` or `net.fabricmc` import; add a Gradle check task (`checkCommonImports`) that fails the build if one appears.

Retire `magic-update/build.py` once Gradle produces both JARs. Do not add anything under `releases/`.

**Acceptance 1.1:** `./gradlew build` produces `fabric/build/libs/arcaneguilds-fabric-0.8.1.jar` and `neoforge/build/libs/arcaneguilds-neoforge-0.8.1.jar`. The NeoForge GameTests pass via `./gradlew :neoforge:runGameTestServer`. Both `:fabric:runServer` and `:neoforge:runServer` start a dedicated server with the 0.8.0 content and stop cleanly (`/stop`). Gameplay is unchanged at this point.

## 3b. The look update (L1–L6), before step 1.2

Evan approved this on 2026-12-06 (issue #27). Build the VFX toolkit and prove it on three existing moves before any kit work, so every new move is built on it once. Full spec, steps, enhancements and the performance budget: **[look-update.md](look-update.md)**.

| Step | Branch | Gate |
| --- | --- | --- |
| L1 Look-dev bench | `magic/look-l1-bench` | Any move replays and saves five-beat screenshots, day and night |
| L2 Render core (cel shading, ink outline, glow, materials) | `magic/look-l2-render-core` | An in-game ice lance matches the concept render; `debugQuads` gone from magic |
| L3 Seals, our own particles, trails, `FxBudget` | `magic/look-l3-particles` | School readable from its seal at 15 blocks; caps hold with 4 casters |
| L4 Impact, status tints, clash sparks, sound stacks | `magic/look-l4-impact` | Heavy hits visibly and audibly land |
| L5 Cast poses, callouts, casting silhouette, fizzle | `magic/look-l5-poses` | Others can read the coming move before it fires |
| L6 Hero slice (Ice-Make: Shield, Purple Rain, Soul Extinctor) and two-slot HUD | `magic/look-l6-hero-slice` | Evan's sign-off, then release 0.8.2 |

**Acceptance (look update):** all six gates pass on both loaders, the performance budget in look-update.md holds, and Evan has signed off the hero slice.

## 4. Step 1.2: data-driven moves and the two-move kit rule

### 4.1 Model

Replace the `Move` enum with data loaded from JSON, and give `School` exactly two starter slots.

```java
// common/.../magic/MoveRole.java
public enum MoveRole { SINGLE_TARGET, AOE, DEFENSIVE }

// common/.../magic/MoveShape.java  (one Java implementation per shape)
public enum MoveShape {
    BOLT,        // projectile or hitscan at one target, lock-on aware
    STRIKE,      // melee-range empowered hit on one target
    CONE,        // breath / roar
    LANE,        // line of width w, length l
    BURST,       // sphere around caster or impact point
    RAIN,        // several projectiles in a spread
    WALL,        // MeshFx wall shape with a server-side hitbox; never places blocks (AGENTS.md rule 10)
    SHIELD,      // frontal guard that absorbs N hits or X damage
    ARMOR,       // self buff: damage reduction / reflect for a duration
    SUMMON       // short-lived entity performs one attack then despawns (Celestial spirits)
}
```

Move JSON in `common/src/main/resources/data/arcaneguilds/magic/moves/<id>.json`:

```json
{
  "id": "arcaneguilds:ice_make_lance",
  "school": "arcaneguilds:ice_make",
  "slot": 1,
  "role": "single_target",
  "shape": "bolt",
  "cast": { "type": "instant", "windup_ticks": 4 },
  "cost": 16,
  "cooldown_ticks": 60,
  "damage": 9.0,
  "range": 18.0,
  "radius": 0.0,
  "max_targets": 1,
  "effects": [ { "type": "slow", "seconds": 2, "amplifier": 0 } ],
  "requires_item": null,
  "form": null,
  "visual": { "color": "#9FE3FF", "circle": "ice", "particles": "snowflake" },
  "source": { "character": "Gray Fullbuster", "scene": "check episode before release" }
}
```

School JSON in `data/arcaneguilds/magic/schools/<id>.json`:

```json
{
  "id": "arcaneguilds:ice_make",
  "path": "caster",
  "lost_magic": false,
  "family": "Maker Magic",
  "character": "Gray Fullbuster",
  "starter_moves": ["arcaneguilds:ice_make_lance", "arcaneguilds:ice_make_shield"],
  "unlock_rank": "D",
  "element_identity": "Shapes and cover",
  "passive": null
}
```

Load both with a reload listener (Architectury `ReloadListenerRegistry`), sync the catalog to clients on join and on `/reload`.

### 4.2 The kit rule (enforced in code)

`KitRules.validate(School, List<MoveDef>)` runs at load time and in unit tests. It fails if any of these is false:

1. The school has **exactly 2** starter moves.
2. Slot 1 has role `SINGLE_TARGET` and `max_targets == 1`.
3. Slot 2 has role `AOE` (with `max_targets >= 3` and a radius, cone or lane width) **or** role `DEFENSIVE` (shape `SHIELD`, `WALL` or `ARMOR`, `damage` may be 0).
4. Every school has `path` in `caster | holder | transformation`.
5. Holder moves name a `requires_item`; Caster moves do not.
6. Transformation moves name a `form`.

On load failure, log the school id and reason and refuse to enable that school (do not crash the server). In tests, fail the build.

### 4.3 Controls

| Key (default) | Action |
| --- | --- |
| **Z** | Cast slot 1 (single-target). Hold for moves with `cast.type = charge`. |
| **X** | Cast slot 2 (AoE or defensive). Hold for charge moves (Ice-Make Shield keeps its tap/hold behavior). |
| **V** | Leave the current Transformation form early (was X in 0.8.0). |
| **K** | Open the Magnolia Guild Ledger. |

Each move has its **own cooldown**. There is no shared global cooldown beyond a 6-tick anti-spam gap between any two casts. The HUD shows both slots with key glyph, cost and a cooldown sweep.

### 4.4 Single-target, AoE and defensive budgets

Use these to tune every move. Damage is in half-hearts (vanilla damage points) before Magic Power scaling.

| Role | Damage per cast | Targets | Cooldown | Cost |
| --- | --- | --- | --- | --- |
| SINGLE_TARGET | 8–11 | 1 | ≤ 20 ticks | 14–18 |
| AOE | 5–7 per target | up to 6 | ≤ 20 ticks | 16–22 |
| DEFENSIVE | 0–4 | — | ≤ 20 ticks | 14–20; absorbs 2 hits or 10 damage, or −40% damage for 4–6 s |

Starter cooldowns are 1 second (20 ticks) at most (Evan, 2026-12-07); Ethernano cost limits spam, and only later moves may recharge slower. Single-target moves should be the best damage per second against one enemy. AoE moves should do less to one target but more in total against groups. Defensive moves trade damage for survival.

### 4.5 Server controller

Split `Casting.java` into:
- `CastController` (validates cost, cooldown, item, form, and dispatches),
- one `ShapeHandler` per `MoveShape`,
- `FormController` (Transformation lifetime),
- `TempBlocks` (walls and ice, reverting after a timer and on server stop).

Keep server-authoritative targeting. Client sends only `CastIntent(slot, chargeTicks, lookTarget?)`.

### 4.5b Visual layer

The toolkit already exists after the look update. First rebuild the 10 remaining existing moves on it, then move every look into its JSON `visual` block. The toolkit is the one from [visual-style-guide.md](visual-style-guide.md) section 6 (`FxRenderTypes`, `FxParticles`, `CircleRenderer`, `TrailRenderer`, `BeamRenderer`, `ShockwaveRenderer`, `ShieldRenderer`, `HitFlash`, `ScreenFx`, `FxTimeline`, `FxBudget`), plus the new two-slot HUD (section 8 of the guide). Every move's `visual` JSON block drives the five beats, and each move must meet its row in [vfx-specs.md](vfx-specs.md).

### 4.6 Save migration (schema 1 → 2)

- Keep the attachment id and Jewel and defense fields.
- Keep the chosen school id. Per-move cooldowns start at 0. Old single-move data maps to the school's two new starters.
- Old Holder item ids stay registered. `alzack_focus` and `bisca_focus` both satisfy the new Guns kit.

**Acceptance 1.2:** JUnit tests in `common/src/test/java` cover `KitRules` (all shipped schools pass; a fixture with 1 move, 3 moves, two AoE moves, or a defensive slot 1 fails). A GameTest casts each slot of each school on a target dummy and checks damage, targets hit and cooldown. A 0.8.0 player file loads with school, Jewel and guild intact.

## 5. Step 1.3: convert the 11 existing schools to two-move kits

Keep every existing move id; add the second move. Every move name below was checked against the character's wiki spell list in December 2026 (see [research/fairy-tail-reference.md](research/fairy-tail-reference.md), cells marked ✓). Before release, also confirm the scene in the episode, as in 0.8.0. Do not invent move names: if a needed move has no canon name, stop and ask instead of making one up.

| School | Path | Slot 1: single-target DPS | Slot 2: AoE or defensive | Notes |
| --- | --- | --- | --- | --- |
| `ice_make` (Gray) | Caster | **Ice-Make: Lance** (new): BOLT, 3 ice spears at one target, 9 dmg, 60 t | **Ice-Make: Shield** (existing): DEFENSIVE / SHIELD | Lance is canon for Gray. |
| `water` (Juvia) | Caster | **Water Lock** (new): STRIKE/hold, traps one foe in a water sphere, 3 dmg/s for 3 s, slows | **Water Slicer** (existing): AOE / LANE | |
| `fire` (Macao) | Caster | **Purple Rain** (existing, refocused): BOLT, a burst of purple flame bullets at one target, 9 dmg | **Purple Net** (new): AOE / BURST ring of fire erupting around the caster, traps (slows) up to 6 foes, 5 dmg | Canon: Purple Rain shoots flame bullets at a target; Purple Net traps a group around Macao. Purple fire does not spread to blocks. |
| `wind` (Erigor) | Caster | **Storm Shred** (existing, narrowed to max 1 target): BOLT, two cutting pulses in a narrow lane, 10 dmg | **Storm Mail** (new): DEFENSIVE / ARMOR, wind armor: −40% projectile damage, knockback on melee attackers, +15% melee damage for 5 s | Canon: Storm Mail repels attacks and strengthens Erigor's blows. |
| `lightning` (Yuri; Laxus's non-slayer Lightning Magic) | Caster | **Lightning Magic** (existing): BOLT | **Thunder Palace** (new, scaled down): AOE, four lacrima orbs appear in a 4-block ring at the aimed spot and strike everything inside after a 0.75 s telegraph, 6 dmg | Thunder Palace is Laxus's Lightning Magic, not slayer magic. Raging Bolt moved to the Lightning Dragon Slayer school (the wiki lists it as slayer magic). |
| `earth` (Jura) | Caster | **Iron Rock Spikes** (existing, narrowed to one target): STRIKE at ground under one foe, 9 dmg, 16 t root | **Iron Rock Wall** (new): DEFENSIVE / WALL, 5×3 stone wall, 6 s | |
| `sword_magic` (Erza) | Holder (Requip stock) | **Black Wing: Moon Flash** (new): STRIKE dash-slash, 10 dmg | **Heaven's Wheel: Blumenblatt** (existing): AOE / BURST of blades | Item: `heavens_wheel_blade` (existing) enables both. |
| `card_magic` (Cana) | Holder (deck) | **Explosion Cards** (new): BOLT, a curve of cards launches a burst of flame at one target, 9 dmg | **Thunderbolt's Fate** (existing): AOE / BURST, lightning strikes up to 6 foes around Cana | Canon: Thunderbolt's Fate hits multiple opponents around her, so it is the AoE. Item: `cana_magic_deck`. |
| `guns_magic` (Alzack & Bisca) | Holder (guns) | **Homing Shot** (existing): BOLT, lock-on | **Tornado Shot** (existing): AOE / LANE whirlwind | Remove the shared cooldown; either focus enables both moves. |
| `beast` (Elfman) | Transformation | **Beast Arm: Iron Bull** (existing): STRIKE | **Beast Soul: Lizardman** (new): DEFENSIVE / ARMOR, −50% melee and −25% other damage for 5 s, 2 thorns damage to melee attackers | Canon: Lizardman's scales make Elfman very hard to damage in close combat. Casting either move enters the form. |
| `demon` (Mirajane) | Transformation | **Evil Spark** (new): STRIKE, close-range electricity through both hands, 10 dmg, brief stun | **Soul Extinctor** (existing): AOE / BURST | Casting either move enters Satan Soul for 12 s (refreshed on cast). V leaves early. Satan Soul itself is no longer a separate move. |

## 6. Step 1.4: add the rest of the starting magic

Every school below is pickable at the start (`unlock_rank` D, `lost_magic` false). Each one is a JSON school, two JSON moves, a Ledger slip, a lang entry, an original magic-circle SVG under `tools/art/circles/`, and GameTest coverage. Together with section 5 this gives **20 starting schools**.

| School id | Character | Path | Slot 1: single-target | Slot 2: AoE / defensive |
| --- | --- | --- | --- | --- |
| `celestial_spirit` | Lucy Heartfilia | Holder (keys) | Open Gate of the Lion: Leo (Regulus Impact): SUMMON → one light-fist punch at one foe | Open Gate of the Water Bearer: Aquarius: SUMMON → AOE / BURST wave that sweeps many foes and also splashes the caster for 1 dmg (Aquarius's canon temper) |
| `solid_script` | Levy McGarden | Caster | Solid Script: Fire: BOLT, the word FIRE flies at one target | Solid Script: Guard: DEFENSIVE / WALL, a barrier of letters |
| `script_magic` | Freed Justine | Caster | Dark Écriture: Pain: STRIKE, writes a rune on one foe, 9 dmg over 2 s | Dark Écriture: Reflection: DEFENSIVE / SHIELD, a rune in front of Freed returns the next projectile or spell to its caster (window 2 s) |
| `animal_soul` | Lisanna Strauss | Transformation | Animal Soul: Cat: STRIKE, fast claw combo (3 hits) on one target | Animal Soul: Penguin: AOE / BURST, leaps and body-slams, 6 dmg radius 3 |
| `seith_magic` | Bickslow | Holder (soul dolls) | Line Formation: BOLT, stacked dolls fire a crescent beam at one foe | X Formation: DEFENSIVE / SHIELD, dolls form an X in front to block attacks |
| `edolas_staves` | Mystogan | Holder (staves) | Ground Shattering Wave: purple waves rise under one target, 10 dmg | Five Layered Magic Circle: Sacred Song: AOE / BURST, beam from five rune circles above the aimed spot |
| `dynamic_ice_make` | Lyon Vastia | Caster | Ice-Make: Eagle: BOLT, a flock of ice eagles homes on one target | Ice-Make: Snow Dragon: AOE / LANE |
| `gravity_sword` | Kagura Mikazuchi | Holder (sword) | Undrawn Long Sword Style: "Slice" Kata: STRIKE | Gravity Change: AOE / BURST, heavy gravity slows and damages foes nearby |
| `heavenly_body` | Jellal Fernandes | Caster | Altairis: BOLT, dark sphere at one target | Grand Chariot: AOE, seven light orbs strike an area |

Holder items: `celestial_key_leo` and `celestial_key_aquarius` (both needed, kept in the inventory rather than the hand), `seith_dolls`, `edolas_staff_bundle`, `archenemy_sword`. Celestial summons and Seith dolls are short-lived entities with simple original models, or particle silhouettes for now. All starting schools use the same damage budgets (section 4.4), so famous names like Jellal are not stronger at the start.

Candidates to add to Phase 1 once their spell names are verified: Evergreen (Fairy Magic), Laki (Wood-Make), Max (Sand Magic), Wakaba (Smoke Magic), Ren (Air Magic), Eve (Snow Magic), Sherry (Doll Attack), Jenny (Take Over: Machina Soul), Bacchus (Drunken Falcon palm). Do not invent names for them.

## 7. Step 1.5: make the server ready to host

1. `.github/workflows/build.yml`: on push and pull request, set up Java 21, `./gradlew build`, run JUnit, run `:neoforge:runGameTestServer`, upload both JARs as artifacts. On a `v*` tag, attach the JARs and server ZIPs to a GitHub Release.
2. `server/` folder (new): `server.properties.example` (PvP on, view distance 8, simulation distance 6, whitelist on), `start-neoforge.sh` / `.bat`, `start-fabric.sh` / `.bat` with `-Xms4G -Xmx6G` defaults and Aikar's G1 flags, `eula.txt` left for the owner to accept, and a `backup.sh` that stops saving (`save-off`, `save-all`), zips the world with a timestamp, keeps the last 14, then `save-on`. Document a cron line for a nightly run.
3. `server/README.md`: how to install each loader, which JARs go where (our JAR plus Architectury API 13.0.8; Fabric also needs Fabric API), whitelist and ops commands, how to update between versions, and how to restore a backup. Replace `magic-update/SERVER.md` with it.
4. Server config file `config/arcaneguilds-server.toml` (via Architectury-compatible config or a small own TOML/JSON loader): `magicPvP`, per-school enable flags, cooldown and damage multipliers. Game rule `arcaneguildsMagicPvP` (default true). There is no griefing option: magic never changes terrain (Evan, 2026-12-06; AGENTS.md rule 10).
5. When a client with the wrong protocol or loader build joins, show a clear disconnect message naming the needed version.
6. `releases/` is git-ignored (the repo reorg moved old builds to GitHub Releases). Publish every build as a GitHub Release from its tag.
7. Update `README.md`: loaders, keys (Z, X, V, K), the two-move rule, the roadmap, and the module layout.

**Phase 1 done when:**
- [ ] `./gradlew build` green on CI; Fabric and NeoForge JARs and server ZIPs produced.
- [ ] `common` has zero loader imports (check task passes).
- [ ] All 23 existing GameTests pass, plus a GameTest per move.
- [ ] `KitRules` unit tests pass; all 20 schools have exactly one single-target move and one AoE or defensive move; no Lost Magic school is pickable.
- [ ] Z and X cast slots 1 and 2 with independent cooldowns on both loaders; V leaves forms.
- [ ] A 0.8.0 world loads with guilds, Jewel, Bellwake and school choice intact.
- [ ] A dedicated server on each loader starts from the start script, two clients cast against each other with PvP on, and `backup.sh` produces a restorable world.
- [ ] Shipped in a FairyCraft 0.8.x modpack release on GitHub Releases.

# Phase 2: magic progression and combos

> **Superseded:** the working Phase 2 plan, with small steps for Gemini, Claude and Codex, is [phase-2-plan.md](phase-2-plan.md) (2026-12-08). Where the two disagree, phase-2-plan.md wins.

Goal: a mage grows from rookie to Wizard Saint. Do not start until Phase 1 is done and released.

## 8. Step 2.1: ranks and mastery

- `MageRank { D, C, B, A, S, WIZARD_SAINT }` lives in `common/.../core/rank/`. Magic **reads** it through `RankProvider` and never writes it. Guilds work (#17) implements `RankProvider` from job completions; until then, the default provider computes rank from total magic mastery, and `/arcaneguilds rank set <player> <rank>` (op only) overrides it.
- **Mastery XP per school:** gained from hits on hostile mobs and players (PvP counts only once per target per minute), guild job completions (via the hook below), and training on target dummies (capped per day). Store per school so switching schools keeps progress.
- Fire `MagicEvents.MOVE_CAST`, `MOVE_HIT` and `MOVE_KILL` (Architectury `Event`) so guild jobs can count "defeat 5 husks with magic" without importing magic internals.

## 9. Step 2.2: moves 3 and 4

Each school grows to four moves. Slot 3 unlocks at **rank C plus 25% school mastery**; slot 4 at **rank B plus 60% mastery**. New keys: **C** for slot 3 and **R** for slot 4 (rebindable). Slot 3 is usually utility or control; slot 4 is a signature move. Names below come from the verified lists in [research/fairy-tail-reference.md](research/fairy-tail-reference.md); entries marked "verify" must be checked before building, and a school with no verified name stays at three moves rather than inventing one.

| School | Slot 3 | Slot 4 |
| --- | --- | --- |
| ice_make | Ice-Make: Floor (slippery ground) | Ice-Make: Ice Impact |
| water | Sierra (dash) | Water Nebula |
| fire | Purple Flare beam | Rainbow Fire (Romeo's evolution of the same magic) |
| wind | Wind Wall | Storm Bringer (verify) |
| lightning | Lightning Body (dash) | none verified yet |
| earth | Talus (defensive pillars) | Supreme King Rock Crush |
| sword_magic | Heaven's Wheel: Circle Sword | Heaven's Wheel: Trinity Sword |
| card_magic | Icicle (freeze) | Summoned Lightning (trap) |
| guns_magic | none verified yet | none verified yet |
| beast | Beast Arm: Black Bull (heavy punch) | Beast Arm: Jet Black Sword (cutting arm) |
| demon | Darkness Stream (bind) | Evil Explosion |
| celestial_spirit | Open Gate of the Golden Bull: Taurus | Urano Metria |
| solid_script | Solid Script: Oil (immobilize) | Solid Script: Thunder (multi-target) |
| script_magic | Jutsu Shiki barrier (enemies cannot leave for 5 s) | Dark Écriture: Destruction |
| animal_soul | Animal Soul: Bird (glide) | Animal Soul: Snake (bind) |
| seith_magic | Baryon Formation | Figure Eyes (PvE: control a mob for 10 s) |
| edolas_staves | Skyscraper (illusion, blinds) | Sleep Magic (PvE sleep; 1 s stun in PvP) |
| dynamic_ice_make | Ice-Make: Diamond Cage | Ice-Make: Snow Tiger |
| gravity_sword | "Flight" Kata (leap) | "Strength" Kata |
| heavenly_body | Bind Snake (bind) | True Heavenly Body Magic: Sema (rank S only) |

## 10. Step 2.3: mana growth, passives and the Ledger

- Ethernano capacity grows with use (pattern from Mahou Tsukai): +1 max Ethernano per 40 spent, capped by rank (D 100, C 130, B 160, A 200, S 250, Wizard Saint 300). Regeneration +10% per rank.
- **Second Origin:** at rank S, a once-per-fight mana refill.
- One passive per school at rank A (examples: Ice-Make walls last longer; Celestial summons stay a second longer; Take Over forms cost less).
- Ledger gets a progression page per school: mastery bar, next unlock, rank requirements.

## 11. Step 2.4: server support for progression

- Config: XP rates, daily dummy cap, rank thresholds, mana caps.
- Anti-farming: no XP from mobs spawned by spawners within 16 blocks of the same player's last 20 kills; no PvP XP between the same two players more than once a minute.
- `/arcaneguilds stats <player>` and a `/arcaneguilds top` leaderboard by rank and mastery.
- Balance log: optional server config writes one line per cast (move, damage, targets) to `logs/arcaneguilds-balance.csv` for tuning.

## 12. Step 2.5: combos and Unison Raids

- **Chains within a school:** casting slot 1 then slot 2 (or 3 then 4) within 1.5 s triggers a defined follow-up bonus (for example Ice-Make: Lance into Shield refunds 30% cost; Water Lock into Water Slicer deals +20% to the trapped foe). Define chains in each school JSON under `"chains"`.
- **Unison Raid (two players):** both players hold the Unison key (default **U**) while looking at each other within 8 blocks, then cast together within 1 s. Compatible pairs and their attack come from canon: Gray + Juvia (water and ice Unison Raid), Cana + Lisanna + Levy (Triple Unison Explosion, three players), and, once Phase 3 adds them, Sting + Rogue (Holy Shadow Dragon's Flash Fang). Cost: both players' full slot-4 cooldown.
- Combo damage counts for mastery and guild job hooks.

**Phase 2 done when:** chains and a two-player Unison Raid work on both loaders; ranks and mastery persist through death, relog and server restart on both loaders; slots 3 and 4 unlock at the right ranks; GameTests cover each unlock; each step shipped in a 0.8.x modpack release.

# Phase 3: Lost Magic and power-up transformations

Goal: the full fantasy. Do not start until Phase 2 is done and released.

## 13. Step 3.1: Lost Magic

Lost Magic is learned as a **second school** at rank A, keeping the first (like Gray learning Ice Devil Slayer on top of Ice-Make). Earn it through a quest that uses the existing (currently inert) **Dragon Lacrima** item: in canon, Laxus and Cobra became Dragon Slayers through implanted lacrima. The quest content and where it happens is guilds and terraforming work (#18); magic provides the item behavior and the unlock.

| School id | Character | Family | Slot 1: single-target | Slot 2: AoE / defensive |
| --- | --- | --- | --- | --- |
| `fire_dragon_slayer` | Natsu Dragneel | Dragon Slayer | Fire Dragon's Iron Fist: STRIKE, burn | Fire Dragon's Roar: AOE / CONE |
| `iron_dragon_slayer` | Gajeel Redfox | Dragon Slayer | Iron Dragon's Club: BOLT (extending arm), pierce armor 20% | Iron Dragon's Scales: DEFENSIVE / ARMOR |
| `sky_dragon_slayer` | Wendy Marvell | Dragon Slayer | Sky Dragon's Claw: STRIKE with knockback | Sky Dragon's Roar: AOE / CONE, pushes back |
| `lightning_dragon_slayer` | Laxus Dreyar | Dragon Slayer | Raging Bolt: BOLT, a large bolt drops onto one target from above | Lightning Dragon's Roar: AOE / CONE, brief paralysis |
| `white_dragon_slayer` | Sting Eucliffe | Dragon Slayer | White Dragon's Claw: STRIKE, leaves a Stigma mark (+15% damage taken from Sting for 4 s) | Holy Ray: AOE / RAIN of light beams |
| `shadow_dragon_slayer` | Rogue Cheney | Dragon Slayer | Shadow Dragon's Slash: STRIKE | Shadow Dragon's Roar: AOE / CONE |
| `ice_devil_slayer` | Gray Fullbuster (later arc) | Devil Slayer | Ice Devil's Zeroth Long Sword: STRIKE, freezes briefly | Ice Devil's Rage: AOE / CONE |

Further Lost Magic to research and add: Sky God Slayer (Chelia), Lightning God Slayer (Orga), Poison Dragon Slayer (Cobra), Crash (Gildarts), Memory-Make (Rufus), Arc of Time (Ultear), Arc of Embodiment (Rustyrose). Lost schools follow the same two-move start and grow to four with mastery like any school.

- **Slayer passive:** standing in fire (Fire), during a thunderstorm or after being hit by lightning (Lightning), or eating an iron ingot (Iron) restores 15 Ethernano, 30 s internal cooldown. Sky: open air at high altitude regenerates mana 25% faster.

## 14. Step 3.2: power-up transformations

A **form** is a timed power-up layered on a school the player already has. It is not a new school and does not change the two starting moves. Data: `data/arcaneguilds/magic/forms/<id>.json` with `school`, `unlock` (rank plus a condition), `duration_ticks`, `cost`, stat changes, and optional replacement visuals or one empowered move. Enter with **G** (rebindable); leave with V or on timeout. One form at a time; forms share one cooldown.

| Form | School | Unlock | Effect (first pass) |
| --- | --- | --- | --- |
| Dragon Force | any Dragon Slayer | rank S | 15 s, +30% damage, +20% speed, slayer roar gains range |
| Lightning Flame Dragon Mode | fire_dragon_slayer | rank A, after being hit by Lightning Dragon magic (canon: Natsu eats Laxus's lightning) | 15 s, fire moves add a lightning chain |
| Iron Shadow Dragon Mode | iron_dragon_slayer | rank A, after being hit by Shadow Dragon magic | 15 s, short shadow dashes, iron moves pierce |
| White Shadow Dragon Mode | shadow_dragon_slayer | rank A | 15 s, shadow moves deal holy damage |
| Satan Soul: Halphas / Sitri | demon | rank A / S | 15 s, Halphas: flight and speed; Sitri: fire-and-darkness damage |
| Beast Soul: Full-Body Take Over | beast | rank A | 15 s, larger, +40% melee, knockback immunity |
| Star Dress (Leo, Aquarius, Taurus forms) | celestial_spirit | rank B per contracted key | 20 s, Lucy fights directly with that spirit's power (Regulus Impact punch, water wave, Taurus strength) |
| Dark Écriture: Darkness | script_magic | rank A | 15 s, demon form, flight |
| Requip armors (Black Wing, Purgatory, Adamantine) | sword_magic | rank B / A / S | swap armor for 20 s: Black Wing speed, Purgatory damage, Adamantine −60% damage taken |
| Meteor | heavenly_body | rank A | 10 s, very fast movement |

Further form candidates once verified: Fire Dragon King Mode, Etherious forms, Demon Factor, Ice Devil Slayer's Demon Slayer Mark.

## 15. Step 3.3: server and 1.0 launch

- Event and arena hooks: a PvP arena mode flag and team-safe damage so guilds work can build Grand Magic Games style events.
- Performance pass: 20 players casting on one dedicated server; keep server tick p95 under 25 ms; cap particles per player.
- Final 1.0 checklist: both loaders, full backup and restore drill, README and server docs current, then Evan decides whether it is ready to tag `v1.0.0`.

## 16. Out of scope

Exceed companions, armor sets, lock-on and dash (consider after 1.0), the guild rank implementation itself, quest and world content (guilds and terraforming issues), and all terraforming work.
