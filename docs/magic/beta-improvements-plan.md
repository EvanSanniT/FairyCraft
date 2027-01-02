# FairyCraft beta improvements plan

2027-01-01. Code references checked on main at c8051a2 (0.9.9.1.beta).

## Summary and who builds what

The Spirit King quests should be fixed first. They have three separate bugs, and together they stop most players from finishing the story after the Phantom Lord chapter. The rest of the list can then be built by three agents at the same time.

- **Claude:** Spirit King quests, the quest system, getting to quests, movement speed, and the hidden bugs. Claude also reviews the other two agents’ work.
- **Codex:** the /quests arrow toggle, the armour slots, Purple Net, and replacing vanilla mobs.
- **Gemini:** the dual forms, the fire hands, the early bike, and the side stories for missing arcs.

Everything here comes from reading the code of 0.9.9.1.beta. Nothing has been changed yet, and the bugs have not been replayed in the game. Each fix starts with a test that shows the bug.

## Your list: what is wrong today, the fix, and the owner

| Your item | What happens today | Fix | Owner |
| --- | --- | --- | --- |
| Spirit King quests | Three bugs, explained below the table | Fix all three, with a test for each | Claude |
| /quests toggles the arrow | `/quests toggle` already hides the quest panel and its gold marker. The Edolas arrow, the world event arrow and the marks over quest people stay on | One toggle for every arrow and marker, plus `/quests toggle arrow` to hide only the arrow | Codex |
| Armour slots overlap effects | Our slots sit right of the inventory, where Minecraft draws potion effects | Move them to the left, and shift them when the recipe book opens there | Codex |
| Purple Net | Its own colours are set to orange | Purple flame, net, ring and glow. Spells that borrow its shape keep their colours | Codex |
| Vanilla mobs | Our biomes still spawn zombies, skeletons, spiders and creepers, and half of the wild is vanilla biomes | Use our mobs in the Overworld, keep farm animals, and give our mobs the drops that recipes need. About 18 quest tasks also need new targets | Codex |
| Faster movement spells | High Speed adds 30% at level 1 and 100% at level 100. Most others add 10% to 25% at level 1. All unlock at Prestige II, so newer players walk | Add a travel boost that grows while out of combat and ends when you fight, so PvP stays balanced | Claude |
| Getting to quests | `/drive` already gives a free ride to a tracked quest more than 160 blocks away, but it is only a chat link and only works in the Overworld | A “Take me there” button on the tracker and in the quest book, with routes to other worlds | Claude |
| Early bikes | A Magic Bike exists, but it needs the crafting chapter and a workshop. Its first engine is about as fast as a horse | Give every new mage a basic bike early on. It can be called and put away, is faster on roads, and leads to today’s better engines | Gemini |
| Dual forms | Lightning Flame, Iron Shadow and White Shadow use one flat aura in one colour | Two-colour particle auras, a start-up burst, and a look for each element pair | Gemini |
| Fire hands | Your line was cut off after “lets use” | Assumed: use the fire hand effect for other schools, each in its own element | Gemini |

### Why the Spirit King quests fail

1. **The portal refuses everyone.** The fight entrance turns away any player who is in the Spirit World, but this portal stands inside the Spirit World. It blocks both “Plead with the King” and “Spirit’s Trial”.
2. **Most schools cannot get in.** Only Celestial mages, their guests and staff can enter the Spirit World, yet the story sends everyone there. Mages on the quest need a way in and out.
3. **The training foes cannot be hurt.** “Three Months in One Day” puts its foes in the Spirit World, where all damage is blocked. They need their own arena.

### How I read “dual event forms”

I took it as the forms that mix two elements. The other reading is the staff duel events, which today have only chat text and a boss bar. If you meant those, Gemini would build a sign-up screen and a bracket screen instead.

## Quest system: less back and forth

Of 304 quests, 230 send you back to the person who gave them. In 178 of those, you only fight, find or visit something, so the walk back adds little. Only three quest links and two dailies let you report from where you are.

1. **Finish where you are.** (Built: `QuestFlow.endsInField`.) Those 178 quests can end at the last objective, with the giver speaking through a Lacrima call. Story scenes that need the person stay face to face.
2. **Get the next quest at once.** (Built: `QuestFlow.next`.) When a quest ends, the next one in the chain is offered on the same screen and becomes the tracked quest.
3. **One trip, several quests.** The quest book groups quests by area and offers others near where you are going.
4. **Ride from the tracker.** (Built: key J on the tracker; chat still offers it too.) The “Take me there” button replaces the chat link, and a ride back appears when a return is needed.
5. **Say exactly what is needed.** Two known unclear quests get fixed: the library vault never says it wants a plain book, and the first Oración Seis quest names a guild mansion where only ruins stand.

The spawn city stays free of quests and fights.

## Quests for every arc

There are 15 story chapters, with 6 to 12 quests each. They run from Mt. Frostspine to the Dark Cube.

| Missing arc | Recommendation |
| --- | --- |
| Daphne, Key of the Starry Sky, Eclipse Celestial Spirits (anime only) | Add each as a side story now, with 5 or 6 quests |
| Zero (the prequel) | Add as a short side story now, with 4 or 5 quests |
| Avatar and Alvarez | Keep for after 1.0, as the Phase 5 plan says |
| 100 Years Quest | Keep as an idea for after Alvarez |

The shortest chapters, Loke and Edolas, have 6 quests each. They can get one or two more once the fixes are in.

## Hidden bugs found

Claude owns all of these.

**Guild wars and world events**

- Guilds at war can attack each other during a shared world event. Fix: a truce inside the event area until it ends.
- A world event can start on a guild’s own land, even during a raid. Fix: keep events off claimed land.
- A war has no winning score. It ends only by surrender, peace or three days of absence. Fix: add a score goal and a time limit.

**Unison Raids**

- Party mates from different guilds cannot do one together. Fix: count party mates as allies.
- The second mage has only 1.5 seconds to answer, and the key is not set by default. Fix: a 4 second window, a clear prompt on screen, and a hint to set the key.
- If one mage dies or changes their kit before the spell lands, it vanishes but the Mana and cooldown are still spent. Fix: give both back.

**Quests**

- “Your Own Shadow” in the Second Origin quest has no set place. If you are still in the Spirit World, it appears there and cannot be hurt. Fix: give it an arena.
- Players in creative mode cannot enter story fights, which also gets in the way when staff test quests. Fix: a clear message and a staff bypass.

**Celestial spirits**

I read how spirits are summoned, follow, pick targets, fight and go home, and found no definite bug. I did not read every spirit’s own moves. Three cases still need a real test:

- Spirits in private story fights, after changing worlds, and after the mage dies.
- Spirits choosing targets in parties, guild wars and world events.
- Aquarius leaving as soon as her mage has no water, even in the middle of a fight. The code does this today, but a note beside it says she should stay while Mana lasts. I recommend letting her stay until the fight ends.

## Ideas from the videos

From the transcripts of episodes [1](https://www.youtube.com/watch?v=jdkzH7_InXU) and [2](https://www.youtube.com/watch?v=uzYsK-lX1Ns) of The True Gingershadow's Fairy Tail modpack series. We take the idea, never their code, art or text.

Evan (Jan 1 2027): build 1 to 3 now, 4 to 6 go to [Phase 5](phase-5-plan.md), section 5.15.

What worked for their players:

1. **Hand in at any request board.** They finished a job in another town's area and could hand it in at any board, for both of them at once. Ours: every board takes finished requests. Claude, with the quest flow.
2. **Jobs with a twist.** A plain wood delivery turned out to be cursed, which made them hungry and weaker until it was done. Ours: a few rare requests with a curse or a surprise, clearly marked and better paid. Claude, with the quest flow.
3. **A bicycle from a shop.** They bought one in town early on, and a friend rode on the back. Ours: sell the early bike in a town shop, with a seat for a friend. Gemini, with the early bike.
4. **Unison Raids that grow.** Two players bond, and a higher bond makes the raid look better and lets them name their own. Ours: add a bond level after the Unison Raid fixes. Claude, looks by Gemini.
5. **Downed, not dead.** A fallen player has a few seconds in which a friend can pick them up. Ours: try it in party quests and world events first. Claude.
6. **Sky events that change magic.** An eclipse came over the town and the darkness mage felt stronger. Ours: short events that favour some elements, in the wild only and never in fair duels. Claude, looks by Gemini.

What confused their players, so we should avoid it:

- They searched most of an episode for food. New players need food early, and a marker to where it is sold.
- They didn't know which key did what or how to bind a spell. The first lesson should have them cast and bind one.
- They flew by accident while others couldn't, and called it unfair. This is one more reason for early bikes and a travel button.
- Strong monsters beat them right outside town. Roads near the first towns should stay gentle.

## Build order

1. **First:** Claude fixes the Spirit King quests. Codex does Purple Net, the armour slots and the arrow toggle.
2. **Second:** Claude builds the quest flow, the travel button, movement speed and the hidden bug fixes. Codex replaces the vanilla mobs. Gemini does the dual forms and the early bike.
3. **Third:** Gemini writes the side stories, once the new quest flow is in. Claude reviews everything and plays through the changed quests.

[PR 309](https://github.com/EvanSanniT/FairyCraft/pull/309) adds an atlas and town life, and touches the same travel and quest areas. It should be merged or parked before the second stage starts.

## How each part is tested

- A game test for every bug, which fails before the fix and passes after it.
- Both NeoForge and Fabric build, and old saves still load.
- Before and after pictures for Purple Net, the dual forms, the bike and the inventory.
- One full run of the Loke and X791 chapters as a mage who is not Celestial.
- Each part is its own pull request. Nothing merges or releases without a yes from you or Brad.

## Questions for you

- What was the end of “The animation that fire magic has on its hands lets use”?
- What was the end of “Still having”, on the movement spells line?
- Did “dual event forms” mean the two-element forms or the duel events?
- Should vanilla mobs also go from caves, the Nether and the End? I recommend keeping them in the Nether and the End for now.

## Prompts to paste

### Codex

> Read AGENTS.md and the “FairyCraft beta improvements plan” first. Start from the latest main on your own step branch and keep HANDOFF.md current. Open a separate pull request for each part, in this order.
>
> 1. Purple Net: make the flame, net, ring and glow purple in purple\_net.json, FxPresets and KitShapes. Spells that borrow the shape must keep their colours.
> 2. Armour slots: move GearSlots and GearPanel to the left of the inventory. Handle the recipe book, small GUI scales and the creative inventory.
> 3. Arrow toggle: make /quests toggle hide every quest, event and journey arrow and marker. Add /quests toggle arrow.
> 4. Vanilla mobs: replace hostile vanilla mobs in Overworld spawns and quest tasks with FairyCraft mobs. Keep farm animals, the Nether and the End. Keep every crafting drop obtainable.
>
> Add tests, build both loaders, and do not merge.

### Gemini

> Read AGENTS.md, the visual style guide, the VFX specs and the “FairyCraft beta improvements plan” first. Start from the latest main on your own step branch and keep HANDOFF.md current. Open a separate pull request for each part, in this order.
>
> 1. Dual forms: give Lightning Flame, Iron Shadow and White Shadow two-colour particle auras, a start-up burst and their own look. Slayer magic uses particles first, not solid shapes.
> 2. Early bike: give new mages a basic Magic Bike without the workshop. It can be called and put away, and is faster on roads. Keep the spawn hub clear.
> 3. Side stories, only after Claude’s quest flow pull request is merged: Daphne, Key of the Starry Sky, Eclipse Celestial Spirits and Zero. Use the names from the original-names work, and let quests finish where the player is.
>
> Do not start the fire hands until Evan confirms what he wants. Use original assets only, add pictures and tests, build both loaders, and do not merge.

## Where to look in the code

Found by reading the code, not by playing. Check each before changing it.

- **Purple Net:** `data/arcaneguilds/magic/moves/purple_net.json` has `"tint": "#FF7A1E"` and `"ring_tint": "#FFC24A"`. `FxPresets.java` (about lines 403 to 420) reads them. `KitShapes.purpleNet` is purple by default, except ring `0xFF5522`/`0xFF9944` and glow `0xFFDD92`. Borrowers that keep their colours: `stink_flame`, `item_fire_prismflare`, `pool_b_crimson_firestorm`.
- **Armour slots:** `magic/gear/GearSlots.java` (`COLUMN_X = 182`, `COLUMN_Y = 8`), `magic/client/GearPanel.java` (also holds the My Look button), and `GearScreenMixin` in both `neoforge` and `fabric`.
- **Arrow toggle:** `quest/QuestCommands.java` (about line 153) calls `Quests.switchHints`. `QuestBook.hud` already hides the panel and its marker. Still shown: the world event panel and arrow, the Edolas `JourneyHud` arrow (`/journey hide`), the town and Face panels, and the marks over quest people.
- **Vanilla mobs:** biome spawn lists (weights 70 to 80, for example `clover_hills`), `WildLands.VANILLA = 50`, `WildMobs.visit`, `QuestSpots.foes`, and about 18 quest tasks in `side_lighthouse`, `side_lacrima_road`, `guild_growth`, `how_it_works`, `side_ink_library`, `job_board`, `hidden_paths`, `lacrima_craft`, `side_onibus_play` and `town_growth`. Keep string, bones, gunpowder, pearls and slimeballs obtainable.
- **Dual forms:** `client/PowerUpAura.java` uses one colour for Lightning Flame, Iron Shadow and White Shadow. `client/fx/Step38Shapes.puffs` is the only two-element part.
- **Magic Bike:** `world/edolas/vehicle/VehicleFrame.MAGIC_BIKE` and `EngineTier`.
