# Codex implementation plan: multiloader FairyCraft and two-move magic kits

**Paste this whole file to Codex.** It is written as instructions to the implementing agent. Background research: [research/mods-and-games.md](research/mods-and-games.md) and [research/fairy-tail-reference.md](research/fairy-tail-reference.md).

---

## 0. Context for Codex

You are working in `EvanSanniT/FairyCraft`. The mod id is `arcaneguilds` (display name "Arcane Guilds", pack name FairyCraft), currently **v0.8.0**, Minecraft **Java 1.21.1**, **NeoForge 21.1.268**, **Java 21**, network protocol 8.

Today the source lives in `magic-update/src/com/arcaneguilds/**` (about 4,800 lines). There is no Gradle: `magic-update/build.py` compiles with ECJ against a locally installed NeoForge. There is no CI. Release JARs and ZIPs are committed under `releases/`.

Key current classes:
- `magic/School.java`: enum of 11 schools with `Path { CASTER, HOLDER, TRANSFORMATION }`. Most schools have **one** move.
- `magic/Move.java`: enum of 13 moves (`name, ethernano cost, cooldown ticks, ...`, optional required item).
- `magic/Casting.java`: one NeoForge `@EventBusSubscriber` server controller for every move.
- `magic/MagicData.java`, `registry/ModRegistry.java`: player attachment (schema 1) and registries.
- `client/ClientEvents.java`: K opens the Ledger, **Z** casts, **X** leaves Demon form.
- `guild/**`, `port/**` (Bellwake dimension), `block/**`, `command/**`, `network/ModNetwork.java`, `event/CommonEvents.java`.
- Tests: 23 NeoForge GameTests in `test/` and `port/BellwakeTests.java`.

Two people work on this repo:
- **Evan (magic):** `com.arcaneguilds.magic`, Ledger client screens and effects, `art/circles`.
- **Collaborator (guilds and terraforming):** `guild/`, `port/` (Bellwake), and a future `com.arcaneguilds.world` package plus `data/arcaneguilds/worldgen`.
- **Shared core:** `ArcaneGuilds`, `registry`, `network`, `event`, build files.

## 1. Ground rules

1. **Goal.** (a) The mod builds and runs on **both NeoForge and Fabric** for 1.21.1 from one codebase. (b) Every Caster, Holder and Transformation school starts with **exactly two moves**: **one single-target DPS move**, plus **either one AoE move or one defensive move**. (c) Content ships in three game phases: **Phase 1 Rookie** (build now), **Phase 2 Advanced**, **Phase 3 Lost Magic** (all Dragon, God and Devil Slayers and other Lost Magic). See section 5.
2. **Do not copy** code, textures, models, sounds or text from other mods, including `nightmaresfairytail-*.jar` (All Rights Reserved). Mechanics in the research doc are inspiration only. All art stays original to this repo.
3. **Do not change guild or Bellwake behavior.** You may move those files into the new module layout and replace NeoForge-only calls with the platform layer, nothing else. Their gameplay, save formats and tests must be unchanged.
4. **Phases are commits.** Do the phases in order. Each phase must compile both loaders and pass all tests before you commit. Push each completed phase to `main` (Evan's instruction). If `main` has moved, rebase onto it first; never force-push `main`. If a phase cannot pass, stop and report instead of pushing.
5. **Keep save compatibility.** A 0.8.0 world must load in the new build: guilds, Jewel, Bellwake chunks, claims and the player's chosen school survive.
6. Version for the result: **0.9.0**. Network protocol: **9**.

## 2. Phase A: Gradle multiloader skeleton (Architectury)

Create a standard Architectury project at the repo root. Use the generator's layout (generate.architectury.dev) for Minecraft 1.21.1 with Fabric and NeoForge, Mojang mappings.

```
settings.gradle            include 'common', 'fabric', 'neoforge'
build.gradle               architectury-plugin 3.4.x, dev.architectury.loom 1.7–1.9 (pick the newest that supports 1.21.1)
gradle.properties          minecraft_version=1.21.1
                           mod_version=0.9.0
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

Retire `magic-update/build.py` once Gradle produces both JARs. Keep the `releases/` folder untouched in this phase.

**Acceptance A:** `./gradlew build` produces `fabric/build/libs/arcaneguilds-fabric-0.9.0.jar` and `neoforge/build/libs/arcaneguilds-neoforge-0.9.0.jar`. The NeoForge GameTests pass via `./gradlew :neoforge:runGameTestServer`. Both `:fabric:runServer` and `:neoforge:runServer` start a dedicated server with the 0.8.0 content and stop cleanly (`/stop`). Gameplay is unchanged at this point.

## 3. Phase B: data-driven moves and the two-move kit rule

### 3.1 Model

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
    WALL,        // temporary block wall (reuse ShapedIceBlock pattern, generalize to TempBlock)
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
  "tier": "rookie",
  "family": "Maker Magic",
  "character": "Gray Fullbuster",
  "starter_moves": ["arcaneguilds:ice_make_lance", "arcaneguilds:ice_make_shield"],
  "unlock_rank": "D",
  "element_identity": "Shapes and cover",
  "passive": null
}
```

Load both with a reload listener (Architectury `ReloadListenerRegistry`), sync the catalog to clients on join and on `/reload`.

### 3.2 The kit rule (enforced in code)

`KitRules.validate(School, List<MoveDef>)` runs at load time and in unit tests. It fails if any of these is false:

1. The school has **exactly 2** starter moves.
2. Slot 1 has role `SINGLE_TARGET` and `max_targets == 1`.
3. Slot 2 has role `AOE` (with `max_targets >= 3` and a radius, cone or lane width) **or** role `DEFENSIVE` (shape `SHIELD`, `WALL` or `ARMOR`, `damage` may be 0).
4. Every school has `path` in `caster | holder | transformation`.
5. Holder moves name a `requires_item`; Caster moves do not.
6. Transformation moves name a `form`.

On load failure, log the school id and reason and refuse to enable that school (do not crash the server). In tests, fail the build.

### 3.3 Controls

| Key (default) | Action |
| --- | --- |
| **Z** | Cast slot 1 (single-target). Hold for moves with `cast.type = charge`. |
| **X** | Cast slot 2 (AoE or defensive). Hold for charge moves (Ice-Make Shield keeps its tap/hold behavior). |
| **V** | Leave the current Transformation form early (was X in 0.8.0). |
| **K** | Open the Magnolia Guild Ledger. |

Each move has its **own cooldown**. There is no shared global cooldown beyond a 6-tick anti-spam gap between any two casts. The HUD shows both slots with key glyph, cost and a cooldown sweep.

### 3.4 Single-target, AoE and defensive budgets

Use these to tune every move. Damage is in half-hearts (vanilla damage points) before Magic Power scaling.

| Role | Damage per cast | Targets | Cooldown | Cost |
| --- | --- | --- | --- | --- |
| SINGLE_TARGET | 8–11 | 1 | 50–80 ticks | 14–18 |
| AOE | 5–7 per target | up to 6 | 70–110 ticks | 16–22 |
| DEFENSIVE | 0–4 | — | 90–140 ticks | 14–20; absorbs 2 hits or 10 damage, or −40% damage for 4–6 s |

Single-target moves should be the best damage per second against one enemy. AoE moves should do less to one target but more in total against groups. Defensive moves trade damage for survival.

### 3.5 Server controller

Split `Casting.java` into:
- `CastController` (validates cost, cooldown, item, form, and dispatches),
- one `ShapeHandler` per `MoveShape`,
- `FormController` (Transformation lifetime),
- `TempBlocks` (walls and ice, reverting after a timer and on server stop).

Keep server-authoritative targeting. Client sends only `CastIntent(slot, chargeTicks, lookTarget?)`.

### 3.6 Save migration (schema 1 → 2)

- Keep the attachment id and Jewel and defense fields.
- Keep the chosen school id. Per-move cooldowns start at 0. Old single-move data maps to the school's two new starters.
- Old Holder item ids stay registered. `alzack_focus` and `bisca_focus` both satisfy the new Guns kit.

**Acceptance B:** JUnit tests in `common/src/test/java` cover `KitRules` (all shipped schools pass; a fixture with 1 move, 3 moves, two AoE moves, or a defensive slot 1 fails). A GameTest casts each slot of each school on a target dummy and checks damage, targets hit and cooldown. A 0.8.0 player file loads with school, Jewel and guild intact.

## 4. Phase C: convert the 11 existing schools to two-move kits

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

## 5. Phase D: game phases and new schools

FairyCraft's content comes in three **game phases**. Every school JSON carries `"tier": "rookie" | "advanced" | "lost"`. Do not confuse these with the build phases A–F of this plan.

| Game phase | Tier | What it covers | Release |
| --- | --- | --- | --- |
| **Phase 1: Rookie** | `rookie` | Ordinary guild magic a new mage can learn: the 11 existing schools plus the four below. No Lost Magic. | **Build now** (0.9.0) |
| **Phase 2: Advanced** | `advanced` | Stronger non-Lost magic used by S-Class and ace mages | Later (0.10.x). Data and names are ready below; do not build until Evan asks. |
| **Phase 3: Lost Magic** | `lost` | All Slayer magic (Dragon, God, Devil) and other Lost Magic: Crash, Memory-Make, Arc of Time, Arc of Embodiment | Later (0.11.x). Do not build until Evan asks. |

`KitRules` adds one check: a school with tier `lost` must not have `unlock_rank` D or C, and no `lost` school may ship in a build where the server config `maxTier` is below `lost` (default `rookie` for 0.9.0).

Each new school is a JSON school, two JSON moves, a Ledger slip, a lang entry, an original magic-circle SVG under `tools/art/circles/`, and GameTest coverage. `unlock_rank` is a server config value per school (default shown).

### Phase 1: Rookie (build in this plan)

The 11 converted schools from section 4, plus:

| School id | Character | Path | Slot 1: single-target | Slot 2: AoE / defensive | Default unlock |
| --- | --- | --- | --- | --- | --- |
| `celestial_spirit` | Lucy Heartfilia | Holder (keys) | Open Gate of the Lion: Leo (Regulus Impact): SUMMON → one light-fist punch at one foe | Open Gate of the Water Bearer: Aquarius: SUMMON → AOE / BURST wave that sweeps many foes and also splashes the caster for 1 dmg (Aquarius's canon temper) | D |
| `solid_script` | Levy McGarden | Caster | Solid Script: Fire: BOLT, the word FIRE flies at one target | Solid Script: Guard: DEFENSIVE / WALL, a barrier of letters | D |
| `script_magic` | Freed Justine | Caster | Dark Écriture: Pain: STRIKE, writes a rune on one foe, 9 dmg over 2 s | Dark Écriture: Reflection: DEFENSIVE / SHIELD, a rune in front of Freed returns the next projectile or spell to its caster (window 2 s) | C |
| `animal_soul` | Lisanna Strauss | Transformation | Animal Soul: Cat: STRIKE, fast claw combo (3 hits) on one target | Animal Soul: Penguin: AOE / BURST, leaps and body-slams, 6 dmg radius 3 | D |

Holder items: `celestial_key_leo`, `celestial_key_aquarius` (both needed; held in inventory, not hand). Celestial summons are short-lived entities with simple original models (or particle silhouettes in this phase).

### Phase 2: Advanced (later; do not build yet)

| School id | Character | Path | Slot 1: single-target | Slot 2: AoE / defensive | Default unlock |
| --- | --- | --- | --- | --- | --- |
| `edolas_staves` | Mystogan | Holder (staves) | Ground Shattering Wave: purple waves rise under one target, 10 dmg | Five Layered Magic Circle: Sacred Song: AOE / BURST, beam from five rune circles above the aimed spot | B |
| `dynamic_ice_make` | Lyon Vastia | Caster | Ice-Make: Eagle: BOLT, a flock of ice eagles homes on one target | Ice-Make: Snow Dragon: AOE / LANE | B |
| `gravity_sword` | Kagura Mikazuchi | Holder (sword) | Undrawn Long Sword Style: "Slice" Kata: STRIKE | Gravity Change: AOE / BURST, heavy gravity slows and damages foes nearby | B |
| `heavenly_body` | Jellal Fernandes | Caster | Altairis: BOLT, dark sphere at one target | Grand Chariot: AOE, seven light orbs strike an area | A |

Holder item: `edolas_staff_bundle`.

### Phase 3: Lost Magic (later; do not build yet)

| School id | Character | Family | Slot 1: single-target | Slot 2: AoE / defensive | Default unlock |
| --- | --- | --- | --- | --- | --- |
| `fire_dragon_slayer` | Natsu Dragneel | Dragon Slayer | Fire Dragon's Iron Fist: STRIKE, burn | Fire Dragon's Roar: AOE / CONE | B |
| `iron_dragon_slayer` | Gajeel Redfox | Dragon Slayer | Iron Dragon's Club: BOLT (extending arm), pierce armor 20% | Iron Dragon's Scales: DEFENSIVE / ARMOR | B |
| `sky_dragon_slayer` | Wendy Marvell | Dragon Slayer | Sky Dragon's Claw: STRIKE with knockback | Sky Dragon's Roar: AOE / CONE, pushes back | B |
| `lightning_dragon_slayer` | Laxus Dreyar | Dragon Slayer | Raging Bolt: BOLT, a large bolt drops onto one target from above | Lightning Dragon's Roar: AOE / CONE, brief paralysis (slowness IV, 1 s) | A |
| `white_dragon_slayer` | Sting Eucliffe | Dragon Slayer | White Dragon's Claw: STRIKE, leaves a Stigma mark (+15% damage taken from Sting for 4 s) | Holy Ray: AOE / RAIN of light beams | A |
| `shadow_dragon_slayer` | Rogue Cheney | Dragon Slayer | Shadow Dragon's Slash: STRIKE | Shadow Dragon's Roar: AOE / CONE | A |
| `ice_devil_slayer` | Gray Fullbuster (later arc) | Devil Slayer | Ice Devil's Zeroth Long Sword: STRIKE, freezes briefly | Ice Devil's Rage: AOE / CONE | S |

Further Phase 3 candidates, kits still to research: Sky God Slayer (Chelia), Lightning God Slayer (Orga), Poison Dragon Slayer (Cobra), Crash (Gildarts), Memory-Make (Rufus), Arc of Time (Ultear), Arc of Embodiment (Rustyrose).

Slayer passive (Phase 3): standing in fire (Fire), during a thunderstorm or after being hit by lightning (Lightning), or eating an iron ingot (Iron) restores 15 Ethernano, 30 s internal cooldown. Sky: breathing open air at high altitude regenerates mana 25% faster.

## 6. Phase E: progression hooks (magic side only)

- `MageRank { D, C, B, A, S, WIZARD_SAINT }` lives in `common/.../core/rank/`. Magic **reads** it through `RankProvider` and never writes it. The guilds owner implements `RankProvider` from job completions; until then, a default provider returns `D` and `/arcaneguilds rank set <player> <rank>` (op only) sets it for testing.
- Rank gates which schools a player may pick in the Ledger (`unlock_rank`) and, later, moves 3 and 4 per school (not in this plan).
- Ethernano capacity grows with use (pattern from Mahou Tsukai): +1 max Ethernano per 40 spent, capped by rank (D 100, C 130, B 160, A 200, S 250, Wizard Saint 300). Store the counter in the player data.
- Fire `MagicEvents.MOVE_CAST` and `MagicEvents.MOVE_KILL` (Architectury `Event`) so guild jobs can count "defeat 5 husks with magic" without importing magic internals.
- Game rules: `arcaneguildsMagicPvP` (default true), `arcaneguildsMagicGriefing` (default false: walls and ice are temporary and never replace non-air blocks).

## 7. Phase F: CI, server pack and docs

1. `.github/workflows/build.yml`: on push and pull request, set up Java 21, `./gradlew build`, run JUnit, run `:neoforge:runGameTestServer`, upload both JARs as artifacts.
2. Server packs: update `docs/` server instructions (currently `magic-update/SERVER.md`) with both loaders: NeoForge 21.1.268 + Architectury API 13.0.8, or Fabric Loader + Fabric API + Architectury API 13.0.8. Note that players need the matching loader build.
3. Stop committing release JARs under `releases/`. Publish them as GitHub Releases from a tag (`v0.9.0`) instead. Leave the existing `releases/` folder in place unless Evan says to remove it.
4. Update `README.md`: loaders, keys (Z, X, V, K), the two-move rule, and the module/owner layout.
5. Update `docs/magic/` with the final move table and any balance changes.

## 8. Definition of done

- [ ] `./gradlew build` green on CI; Fabric and NeoForge JARs produced.
- [ ] `common` has zero loader imports (check task passes).
- [ ] All 23 existing GameTests pass, plus new per-move GameTests.
- [ ] `KitRules` unit tests pass; every school has exactly one single-target move and one AoE or defensive move.
- [ ] 0.9.0 ships only Phase 1 (Rookie) schools; no `lost` or `advanced` school is enabled.
- [ ] Z and X cast slots 1 and 2 with independent cooldowns on both loaders; V leaves forms.
- [ ] A 0.8.0 world loads with guilds, Jewel, Bellwake and school choice intact.
- [ ] Dedicated server starts on both loaders and two clients can cast against each other with PvP on.
- [ ] No code or assets copied from other mods.
- [ ] Each phase pushed to `main` as its own commit (or PR, if branch protection requires it).

## 9. Out of scope for this plan

Phase 2 (Advanced) and Phase 3 (Lost Magic) schools, moves 3–4 per school, Unison Raid, lock-on and dash, Dragon Force, Second Origin, armor sets, Exceed companions, the guild rank implementation, and all terraforming work. Those come after 0.9.0 ships.
