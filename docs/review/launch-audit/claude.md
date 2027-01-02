# Launch audit by Claude (3 of 3)

Jan 2, 2027. Audited commit: `56f98bcf` (main, with PR 332). Report only, nothing in the game was changed. I had read Gemini's and Codex's reports before I finished mine, so this is not a blind second opinion.

Proof marks: **PLAYED** = seen in a real client joined to a real dedicated server. **TESTED** = measured by a program or the bot playtest. **READ** = found in the code or data. **GUESS** = my judgement.

## Short answer

The game is good enough to open, but not tomorrow to everyone. Fix the nine points below, make a new release, and play it with 10 to 20 invited people first.

What I ran:

- The bot playtest: all 1,877 spells cast, 0 failed, 0 blocks changed, 1 damage spell did no damage (Iced Shell, which is meant to cost the caster their life).
- A dedicated server with the bundled mods, `/fc quest setup`, and a new player: choose screen, Try, signing, all five tutorial quests, all nine menu pages, travel with J, and the first story quests up to and including the first private fight. 16 minutes, no FairyCraft error in the log, clean stop.
- All 304 quest texts read.

The test world was not the hub map, and the client drew in software, so I can't judge the city, walking distances or frame rate.

## Fix before opening

| ID | Proof | What | Where | Size |
|---|---|---|---|---|
| A-1 | TESTED | The newest download is 0.9.9.1.beta. It misses everything from PR 309 on. Needs a new release. | `releases/`, `gradle.properties` | Small, needs a yes |
| A-2 | READ | World saving is off for the whole backup, and a file it can't read is skipped while the backup still says done and the oldest is deleted. Turn saving back on sooner (or copy first), and treat a skipped file as a failed backup. | `moderation/AutoBackup.java` | Medium |
| A-3 | READ | The Accept button on a war offer runs plain `/war accept`, which takes the first matching offer. With two offers open, a leader can accept the wrong guild and stake. The bill also goes to whoever leads at that moment. Put the guild and stake in the button and refuse if either changed. | `guild/Wars.java` | Small |
| A-4 | PLAYED | Health hardly comes back outside story fights. Mages have 1,200 health and more, but food heals as in vanilla. From a completely full food bar, rest gave back about 160 of 1,240 and then stopped. Dying heals faster than eating. Scale natural healing with maximum health after about 10 seconds out of a fight. Story fights already refill health on entry. | vanilla food healing, `magic/Power.java` | Small |
| A-5 | PLAYED | A level-up prints four to six lines of percentages in chat. In the first story quest it pushed the Guild Master's answer off the screen. Show one short line and keep the rest in the K menu. It also says "+4 stat points" while you can't place points before Prestige III. | `magic/progress/Progression.java:274-294` | Small |
| A-6 | PLAYED | Starter text is wrong or cut. Card Magic promises an "Enchanted Deck" but gives an Ember and a Spark Card (seven Holder schools are like this, C-43). Trying a Holder school says "trying – and –". The practice card cuts off its own instruction: "Hit the dummy to t…". | `magic/client/MagicChoiceScreen.java:142`, `magic/PracticeArena.java`, `magic/client/ClientEvents.java:540` | Small |
| A-7 | PLAYED | Pop-ups cover each other. The quest tracker lies over the "Level 2" and "step done" banners, and Minecraft's own "Move with W A S D" hint covers menu text until the player has walked a while. Move the banner down, and switch Minecraft's tutorial hints off. | `magic/client/JourneyHud.java`, `Mastery.banner` | Small |
| A-8 | PLAYED + READ | "Join a guild" is one of the first steps, but guilds are invite only and there is no way to ask. Add an open/closed setting and a Join or Ask to join button in `/guild list`. | `core/command/ModCommands.java:683` | Medium |
| A-9 | READ | Selling: Minecraft's [usage guidelines](https://www.minecraft.net/en-us/usage-guidelines) don't allow paid items that give a competitive advantage, name gambling as unsuitable, and exclude capes from paid cosmetics. Wayfarer's Lacrima (1,000 gems) gives Mana 25% faster and healing 50% faster, while events rank players. `/bet` is betting. No cape is sold for gems today, so keep it that way. Keep the gem shop's Lacrima and `/bet` off until Evan decides. I'm not a lawyer. | `gem/GemRules.java:15`, `land/DuelEvents.java` | Small |

Before the doors open: run `/fc quest setup` and wait until it says it is done. When I finished the tutorial before the Quest Village stood, the game said "join a guild", the tracker went blank and J refused. Once the village stood, the first story quest was picked by itself. Also correct the warp rules in `server/README.md` (10 tries in 45 seconds is a kick, 5 seconds between warps).

## First week

- **A-10 PLAYED: taking armour off with a full bag drops it on the ground without a word** (C-46). It isn't destroyed, but anyone can take it. Refuse with a message, or use the same delivery queue as crates. `magic/Armour.java:196`. Small.
- **A-11 PLAYED + READ: ordinary monsters die to one spell at every level.** A Snow Vulcan has 25 health. A starter spell does about 120 to a monster. Three were dead within about five seconds and never touched me. Foe health and player damage grow by the same factor, so it stays this way. Bosses are fine. Two to three spells each would make groups a fight. `quest_fights.json` minion `health` and `easier`. Small, but Evan's choice.
- **A-12 TESTED: collect quests don't say where to find the item.** Nobody can dig in Brightmarch and no shop sells oak planks, glistering melon, glow berries, cooked beef or snowballs, which story quests ask for. Add one line such as "in the wild, use /rtp" or sell them at the general store. Small.
- **A-13 READ: helpers and Unison partners who disconnect lose their share or refund** (C-8, C-9). `quest/FriendHelp.java:66`, `magic/UnisonRaids.java:205`. Small.
- **A-14 READ: a war left alone by both guilds for three days is lost by whichever guild is stored first** (C-45). Make it a draw. Small.
- **A-15 READ: Sky God's Tempest Wall is an exact copy of God Slayer Heal and blocks nothing** (G-5, C-41). Eleven more moves with "Wall" in the name are auras, shields or bursts. TESTED: 18 groups of moves are the same in every number and form. Medium.
- **A-16 TESTED: old names.** 32 spells still say "Ice-Make" while the school is Frostforge, and the guide says "Hakobe Ape King" and "Reaper of Eisenwald". Small, but decide the spell names first.
- **A-17 TESTED: quest text slips.** `weekly_dungeon_cull` says twenty-five monsters, the task is 15 and four waves. "Defeat the What They Ran From" (`band_120_scorpion_well`). All six `hidden_paths` quests share the same lines. `the_library_vault` asks for parchment, the task is a book. `four_guild_alliance` names a mansion. `spirits_trial` "in single test of strength". The guild guide promises three jobs every Minecraft day, it is every real day (C-44). Small.
- **A-18 READ: Wayfarer's Lacrima forgets its fight timer on relog** (C-6). `gem/Wayfarer.java:50`. Small.
- **A-19 READ: a failed refund to the bank is ignored** (C-48). `land/Jewels.java:148`. Small.
- **A-20 PLAYED: damage numbers don't match.** The card says 120, the dummy says 1,200, because monsters take ten times as much. One line, "x10 against monsters", would do. Small.
- **A-21 PLAYED: other cut-off lines.** "Visit a Loadout Lacrima at your guild hall to chang…", "3 s co…", "Growing Rosehav…", "Brightmarch and t…". The signing page reads "Your magic is yours for life. Enchanted Deck. Your guild membership is kept." Small.
- **A-22 READ: the last-moment dodge bonus also counts near misses** (C-4). `magic/Casting.java:1307`. Small, low priority.
- **A-23 READ: two gun moves are both called "Spark Shot"** (C-33). Small.
- **A-24 READ: the bundled city mods still hold character names in their ids and files**, and say "Fiore". Players rarely see them. Small.

## What works

- **PLAYED: choosing and trying a magic.** You can try any school on a dummy before you sign. Few games do this, and it is the best part of the first five minutes.
- **PLAYED: the tutorial.** Cast, dodge, charge, fight, dress, read. Each step takes seconds and the next starts by itself.
- **PLAYED: J, "Take me there".** One key brought me 1,200 blocks to the mountain, next to the hut. The back and forth Evan complained about is gone.
- **PLAYED: the private fights.** Step through the portal, full health, your own scene, back home after.
- **PLAYED: the K menu.** Nine pages, one style, and the Guide always names the next step.
- **PLAYED: the Quest Village and the spell looks.**
- **TESTED: all spells cast, and no magic breaks blocks.**
- **READ: safety.** The server checks every menu action, limits how fast they come, and staff buttons need staff rights. Gear survives death. Crate prizes that don't fit wait for you.
- **TESTED: the quest writing.** The side quests are funny and have a voice of their own. Keep that voice.

## Ideas, best first

1. Open guilds and "Ask to join" (A-8), then a welcome job that a new member does with an old one.
2. Out-of-fight healing plus inns and baths that fill you up (A-4). Gives towns a purpose.
3. Ordinary monsters that take two or three spells, in mixed groups: one that guards, one that shoots (A-11).
4. Story lines in a small speech box with the speaker's face instead of chat. The writing is too good to scroll away.
5. A "come back tomorrow" line at log-out: what resets, which event is next, how far the guild goal is.
6. Movement speed that grows out of combat, for players without a movement form.
7. A newcomer's first evening: one scheduled event every night at the same hour.
8. Sell quest ingredients in the town shop that fits them.
9. Event pay for people who helped and left early, the next time they join.
10. A mentor title for players who help others with finished quests.

## The other two reports

**Gemini.** Confirmed: G-3 (backup, but players' own data is still saved when they leave), G-5, G-8, G-10, G-14, G-17, G-23, G-24. Overstated: G-6, friend help is capped at ten a day and worth half. Wrong: G-13, the frozen weekly goal is deliberate. It is only hard for guilds of one or two. G-4 is about CurseForge upload rules, which I didn't try. G-7, frame rate with several dragon forms, still needs a real computer.

**Codex.** Confirmed in code: C-1, C-4, C-6, C-8, C-9, C-11, C-12, C-25, C-33, C-35, C-41, C-42, C-43, C-44, C-45, C-46, C-48. C-43 and C-46 I also saw in the game. I agree with its verdict: an invited evening first. Neither report found A-4, A-5, A-7, A-8 or A-11, because those only show when you play.

## Not checked

- The real hub map, its walking distances, and how the city runs.
- Frame rate with several players, dragon forms and events on screen.
- More than one player at once in the real game: wars, trades, raids and events were read or tested by program only.
- The web store, real payments and vote sites.
- Uploading the pack to CurseForge, and licences of the bundled mods.
- Play at high level in the real client.
- Brad's open pull requests 333 to 338.
