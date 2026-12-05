# Magic, anime and fantasy mods: what FairyCraft should learn

Research for the FairyCraft magic system, December 2026. It covers Minecraft mods on CurseForge and Modrinth, Roblox anime magic games, and the *Nightmare's Fairy Tail* JAR that Evan shared as a reference. The implementation plan that uses these findings is in [../codex-implementation-plan.md](../codex-implementation-plan.md). The Fairy Tail roster and spell reference is in [fairy-tail-reference.md](fairy-tail-reference.md).

**Rule for every source below:** we study mechanics and player experience only. We do not copy code, textures, models, sounds or text from any of these projects. Several are explicitly "All Rights Reserved" or forbid asset reuse.

## 1. Takeaways in one list

1. **Give every move its own key and its own cooldown.** The most popular Jujutsu Kaisen add-on exists only to replace "cycle then cast" with direct keybinds and independent cooldowns ([JJCK](https://www.curseforge.com/minecraft/mc-mods/jjck-jujutsu-cursed-keys)). FairyCraft's starting kits have two moves, so two direct keys (default **Z** and **X**) are enough.
2. **Make spells data, not code.** Spell Engine stores every spell as JSON with a release type (instant, charged, channeled), a targeting mode, a delivery and a list of impacts ([Spell Engine](https://github.com/ZsoltMolnarrr/SpellEngine)). One Java implementation per *shape* (bolt, cone, lane, wall, form) plus JSON per move lets us add Fairy Tail spells without new code each time.
3. **Ship on Fabric and NeoForge from one codebase.** Iron's Spells, Spell Engine, Better Combat, GeckoLib and player-animation libraries all ship for both loaders on 1.21.1 ([Better Combat 1.21.1 Fabric](https://modrinth.com/mod/better-combat/version/2.1.0+1.21.1-fabric) · [NeoForge](https://modrinth.com/mod/better-combat/version/2.1.0+1.21.1-neoforge) · [GeckoLib 4.7.7 Fabric 1.21.1](https://modrinth.com/mod/geckolib/version/4.7.7?dep=1)). Architectury API 13.0.x covers 1.21–1.21.1 ([Architectury 13.0.8](https://modrinth.com/mod/architectury-api/version/ZxYGwlk0)).
4. **Rank gates feel like the anime.** Roblox Fairy Tail games and Sorcery Fight gate stronger techniques behind a named rank (F→SSS, or sorcerer grades) earned from jobs and fights ([Fairy Tail: Re guide](https://www.treyexgaming.com/fairy-tail-re-beginner-guide/) · [Sorcery Fight](https://www.curseforge.com/minecraft/mc-mods/sorceryfight)). Fairy Tail already has this ladder: guild mage, S-Class, Wizard Saint ([Fairy Tail Wiki: Mage](https://fairytail.fandom.com/wiki/Mage)).
5. **Slot types keep kits readable.** Deepwoken splits mantras into Combat, Support and Mobility slots, each move has five levels, and modifiers trade size for speed or range for duration ([Deepwoken Wiki: Mantras](https://deepwoken.fandom.com/wiki/Mantras)). Our "single-target + AoE" or "single-target + defensive" rule is the same idea at a smaller scale.
6. **Keep the base pack small.** The reference JAR needs five sibling mods from the same author plus a skill-tree library. That is a large barrier for a private server. FairyCraft should need only Architectury API (and, later, at most one animation library).

## 2. Minecraft mods reviewed

| Mod | Loader / version | What it does well | What FairyCraft takes |
| --- | --- | --- | --- |
| [Iron's Spells 'n Spellbooks](https://www.curseforge.com/projects/855414) | Forge 1.20.1, NeoForge 1.21.1 | Nine schools, 100 base mana regenerating 1% per half second, rarity-based spell levels, spell books with 5–12 slots, scrolls as single-use casts, imbued weapons at half cooldown ([guide](https://www.minecraft-guides.com/mod/irons-spells-and-spellbooks/)) | A single mana bar ("Ethernano") with % regen. Scrolls map well to Holder consumables (Cana's cards, Lucy's silver keys). |
| [Spell Engine](https://github.com/ZsoltMolnarrr/SpellEngine) + [Spell Power](https://github.com/ZsoltMolnarrr/SpellPower) | Fabric and NeoForge | Spells in `data/<mod>/spells/*.json`. Release: instant, charged, channeled. Targeting: aim, beam, area, caster. Delivery: direct, projectile, meteor, cloud. Impacts: damage, heal, status, teleport, spawn. Client prediction and configurable HUD | The JSON move schema and the split between *shape* (code) and *move* (data). We write our own smaller version; we do not depend on Spell Engine. |
| [Ars Nouveau](https://www.curseforge.com/minecraft/mc-mods/ars-nouveau) | NeoForge | Glyph-based spell crafting | Too open-ended for Fairy Tail, where each mage has a fixed magic. Not adopted. |
| [Better Combat](https://www.curseforge.com/minecraft/mc-mods/better-combat-by-daedelus) / [Combat Roll](https://www.curseforge.com/minecraft/mc-mods/combat-roll) | Fabric and NeoForge 1.21.1 | Weapon combos, dodge roll | Recommend as optional server-pack additions. Do not depend on them. |
| [Jujutsu Craft / Sorcery Fight](https://www.curseforge.com/minecraft/mc-mods/sorceryfight) | Forge 1.20.1 | R cycles, Z casts, X clears; Shift guard; Fame from kills raises rank; signature techniques behind advancements; PvP and difficulty game rules | Rank from jobs, signature moves behind milestones, a PvP game rule. Avoid the cycle-to-cast control scheme. |
| [JJCK (JuJutsu Cursed Keys)](https://www.curseforge.com/minecraft/mc-mods/jjck-jujutsu-cursed-keys) | Forge add-on | One key per technique, independent cooldowns, reorderable list | Direct keys per move, one cooldown per move. |
| [Fairy Tail Universe](https://www.curseforge.com/minecraft/mc-mods/fairy-tail-universe) | Forge 1.20.1, needs Curios | Stat points, levels from combat, magic "evolves" with stacking passives, three bosses, ruins | Passive growth per magic is a good long-term layer. |
| [Celestial Wizard Mod](https://www.curseforge.com/minecraft/mc-mods/celestial-wizard-mod-fairy-tail) | Forge | Lucy-style key summoning | Confirms Celestial Spirit is the most requested Holder magic. |
| [Mahou Tsukai](https://www.curseforge.com/minecraft/mc-mods/mahou-tsukai) | Forge, NeoForge 1.21.1 (no Fabric) | Max mana starts at 100 and **grows as you spend it**; slow base regen boosted by sleeping, full hunger and leylines; seven catalyst "schools"; circles as world blocks vs scrolls ([guide](https://www.minecraft-guides.com/mod/mahou-tsukai/)) | Ethernano capacity that grows with use is a perfect fit for Fairy Tail training arcs. Leylines map to terraforming "ethernano-rich" biomes. |
| [Chakra: Bound](https://www.curseforge.com/minecraft/mc-mods/chakra-bound) | Forge 1.20.1 (alpha) | One unified mod with no add-ons, server-friendly core, canon clans and jutsu, per-eye dōjutsu builds | The "one consistent mod, no add-on sprawl" stance matches FairyCraft's private-server goal. |
| [Better Combat](https://modrinth.com/mod/better-combat), [GeckoLib](https://modrinth.com/mod/geckolib), [Player Animation Library](https://modrinth.com/mod/player-animation-library/version/1.1.0+alpha.1?dep=1) | Fabric and NeoForge | Animation stacks used by most spell mods | Optional later dependency for cast poses. The first build uses particles and simple entity models only. |

## 3. Roblox anime magic games reviewed

| Game | Relevant systems | What FairyCraft takes |
| --- | --- | --- |
| Fairy Tail: Re ([guide](https://www.treyexgaming.com/fairy-tail-re-beginner-guide/), [codes/wiki links](https://progameguides.com/roblox/fairy-tail-re-wiki-trello-and-discord-links/)) | Magic grades F→D→C→B→A→S→SS→SSS gated by level and "Magic Potential". Rank-up NPC needs mission EXP and Renown. Block, perfect block, parry, dash, roll. Island zones by activity (Hargeon money, Galuna magic power) | A named rank ladder with job and renown requirements. A guard key with a perfect-block window is a natural defensive verb. Location-themed job zones fit the guild/terraforming work. |
| Deepwoken ([mantras](https://deepwoken.fandom.com/wiki/Mantras)) | 3 Combat + 1 Support + 1 Mobility + 1 Wildcard slot. Seven elements each with an identity (fire = area control, lightning = fast regen, ice = slows and barriers, wind = close combos). Five upgrade levels per move. Modifiers trade size vs speed | Each element gets an identity that the starting kit must express. Later move levels and modifiers are a progression layer after starting kits. |
| Grimoires Era ([grimoire guide](https://www.droidgamers.com/guides/grimoires-era-grimoires-guide/)) | First grimoire at level 30, then gacha by rarity (Common 60% … Mythical 0.1%). **3–4 moves per magic**: e.g. Water = Bomb, Explosion, Health, Flood; Dark = Cut, Slash, TP, Ultimate | Confirms a small fixed kit per magic. FairyCraft starts at 2 and grows to 4 with rank, which lands on the same size. No gacha. |
| Arcane Lineage ([beginner guide](https://progameguides.com/roblox/arcane-lineage-beginners-guide/)) | Five base classes chosen at level 5 from a trainer; the recommended starter class has **two low-cooldown active skills**; super classes at ~15; reflex QTE dodge/block | Two simple starting actives is the beginner-friendly norm. A trainer NPC confirming the choice matches the Ledger's enrollment step. |
| Black Clover style games (Grimshot, Clover Retribution) ([magic list](https://progameguides.com/roblox/all-magics-in-roblox-black-clover-kingdom-grimshot-explained/)) | Rolled magic with rarity tiers; moves unlock with level | Rolling is not adopted: FairyCraft lets players choose a school in the Ledger, which matches the existing 0.8.0 design. |

### Cross-game pattern

Across these games a starting magic has **2 to 4 actives**, one of which is a reliable single-target hit. Bigger kits come from rank or level, not from the first pick. Every game keeps a block or guard verb outside the magic kit. FairyCraft's rule (2 starters, one single-target plus one AoE or defensive) sits at the simple end of that range, which suits Minecraft's limited keys.

## 4. Reference JAR: *Nightmare's Fairy Tail* 0.1.0 (NeoForge 1.21.1)

Static inspection of the shared JAR. License in its metadata is **All Rights Reserved**. Reference only.

**Dependencies.** Requires NeoForge ≥ 21.1.220, `nightmaresstudios`, `nightmaresvanillaplus`, `nightmarescharacters` and `akosevilskilltree`. Optional: `nightmaressocials`, `nightmaresnations`, `curios`. Uses mixins and enum extensions.

**Scale.** About 42,000 English lang keys, 119 skill-tree JSON files, 421 recipes, and code packages for jobs, guilds, council, dark guilds, Edolas, Tartaros, Alvarez, resorts, vehicles, cooking and more. Magic families in its lang: Black Magic, Card, Celestial Spirit, Curse, Devil Slayer, Dragon (Magic), Dragon Slayer, Elemental, Fairy Slayer, God Slayer, Holder, Maker, Phoenix Slayer, Requip, Script, Spirit Slayer, Take Over, plus a large "misc" list (Arc of Embodiment, Arc of Time, Archive, Blood, Bomb Curse, Clone, Command T, Copy, Crush, Darkness, Demon Eyes, Enchant, Evil Eye and others).

**Controls.** Cast (hold to chant), Spell Wheel (hold), Next/Previous Spell, three Quick Cast keys, Spellcraft screen, Magic Tome, Card Hand / Stack / Throw / Redraw keys for Card Magic, Lock On, Switch Target, Dash while locked, Unison (hold on an ally).

**Progression.** Per-magic skill trees spending "knowledge" points on small stat bonuses (efficiency +8%, mana +25, power +8%), gated on the chosen magic. Maker magic has shapes (lance, shield, hammer, cannon, floor) chosen by "molding".

**What we take (ideas, not implementation).**
- Lock-on plus a dash while locked makes single-target DPS moves feel precise. Worth adding in a later phase.
- Card Magic deserves its own small interaction (pick, stack, throw). Our Card school already stacks three cards; keep that identity.
- Maker magic as "shape + material" is the right generalization for Ice-Make, and later for Lyon and Wood-Make.
- Unison Raid as a "hold on an ally" action is a strong co-op hook for guilds.

**What we avoid.**
- Twelve-plus keybinds before a player has cast anything. Start with two.
- A five-mod dependency chain. Our server should run with our JAR plus Architectury API.
- Hard NeoForge coupling (mixins and enum extensions written against NeoForge only).

## 5. Loader independence findings

- **Architectury** gives a `common` module compiled against vanilla Minecraft plus thin `fabric` and `neoforge` modules. It supplies cross-loader registries, networking, events, key mappings and an `@ExpectPlatform` mechanism for the few platform calls left ([Architectury API docs](https://docs.architectury.dev/api/getting-started/setup)). The official generator at generate.architectury.dev builds the skeleton. For Minecraft 1.21.1 the matching API line is 13.0.x ([13.0.8](https://modrinth.com/mod/architectury-api/version/ZxYGwlk0)).
- **MultiLoader-Template** does the same with no runtime library: common code plus Java `ServiceLoader` platform services ([MultiLoader-Template](https://github.com/jaredlll08/MultiLoader-Template)). Its default branch now targets newer Minecraft; 1.21.1 would need an older tag.
- **Recommendation: Architectury.** It is the shortest path for a two-person team with an existing NeoForge codebase, the runtime library is already on most players' machines, and both Iron's-style and Spell Engine-style mods ship this way.
- Player data: NeoForge `AttachmentType` and Fabric's Data Attachment API both exist on 1.21.1. Hide them behind one `MagicStore` interface in common.
- GameTests: NeoForge's GameTest runner works today. Add plain JUnit tests in `common` for the catalog rules so CI does not need a game client.
