# FairyCraft launch audit · 56f98bcf5b464d505d0e70454a439310f5f32ceb

Status — Codex · Parts 1–15 traced, data checks next. Independent pass. No live player session.

Scope is the source merged in #332. Open PRs, hosted settings and later releases do not count. Java paths below start at `common/src/main/java/com/arcaneguilds/`, data at `common/src/main/resources/data/arcaneguilds/`. Lines refer to this commit. TESTED means my own script or test, READ means a source trace, GUESS means a judgement. No PLAYED claims.

## The short answer

In progress.

## Fix before opening

## Fix in the first week

## What works well

## How to make the game better

## Decisions to think about again

## All findings

### 1. First hour

**C-1 · TESTED · The download is older than the game being advertised.** Follow `docs/PLAYER-GUIDE.md:7–10` and inspect the mod inside each ZIP linked by `releases/README.md:3`. Neither jar contains GuildGoals, FriendHelp, GearBookMixin or DragonForms. The archives last changed at c8051a2. This checkout still says 0.9.9.1.beta (`gradle.properties:3`). The release step in `docs/LAUNCH.md:15–18` is intentional but still outstanding. BuildCheck.java:20–26 in core/network compares labels, loader and protocol, not file contents. Do not assume a matching label proves these builds are identical. Publish one distinctly versioned pair after approval and join the actual host using that download.

**C-2 · READ · The first lesson has a recovery path.** The school screen sends a trial request, and the server filters locked schools (`magic/client/MagicChoiceScreen.java:311–315`, `core/network/ModNetwork.java:224–235`). Signing leads to a once-only training prompt or a lesson on site. Missing instructors have a fallback. The path goes from selecting and hitting through dodge, armour and the two books to the Guild Master and 50,000 J (`quest/Quests.java:449–538,1238`, `quests/how_it_works.json:1–161`). Try it on an empty world and a prepared one. The prompt depends on the grounds existing. Direct a player who missed it to /warp training. The invitation and free guild paths are described in the player guide at 49–54. I did not time a first session.

### 2. Magic

**C-3 · READ · A cast has several separate budgets.** The server owns school membership, the rank-sized bar and form eligibility (`magic/LoadoutRules.java:27–112`, `FormSlots.java:37–52`). Mana, move readiness and shared timing are checked before release. A landed chain and element reaction can multiply the hit. Running out during a full form slows the caster. Per-move timestamps are saved, attack breath explicitly is not (`magic/Casting.java:357–367,1422–1437,1685–1692,2325–2339,3047–3049`, `MagicData.java:354,428–433,506,721–799`). Do not tell players that reconnecting resets all cooldowns. Travel starts at Prestige II. Power-ups read their own unlock records (`TravelModes.java:204–208`, `PowerUps.java:107–121`). School inventory follows in the data appendix.

**C-4 · READ · A near miss can be mistaken for a last-second dodge.** Spend attack breath, face a friend in a legal PvP area and have them wind up a narrow untargeted attack just off your shoulder. Dodge within eight ticks. The prediction accepts a dot product above 0.9 within range, even when the spell's width would miss. The projectile branch also accepts projectiles without checking that they deal damage. The player can get one attack back. Compare against a direct hit and a harmless throw. The code intentionally predicts threats, but calls them imminent hits. Use shape-aware prediction or call it a danger bonus. I did not measure how often this happens. See `magic/Casting.java:1285–1321`.

### 3. Fairness

**C-5 · READ · A fair duel and a street fight are different tests.** Damage applies school, incoming, form and Slayer modifiers. Duel terms add scaling. Ordinary fights do not get that equalizer. Compare the same players in a matched duel and in the wild, then add a second attacker. The crowd control break rule helps, but does not impose a total team damage cap (`magic/Power.java:231–269`, `Casting.java:658–687`, `land/Duels.java:296–304,365`). No head-to-head result justifies declaring a must-pick school.

**C-6 · READ · Paid item forgets its PvP timer on logout.** In an ordinary area with PvP enabled, carry a purchased Wayfarer's Lacrima, trade a hit, disconnect and return inside 15 seconds. The hit writes a timer in memory. Quit deletes it. The next tick creates a fresh record with no recent hit. The item can light early and Mana regeneration uses that state. The promised pause should survive the remaining time. Duels and designated PvP zones independently block it. See `gem/Wayfarer.java:46–56,92–115,131–145`, `core/event/CommonEvents.java:51` and `docs/PLAYER-GUIDE.md:110–117`. This does not establish any real-money sale occurred.

### 4. Quests

**C-7 · READ · A party shares work but each member still has a log.** Compare a solo turn-in with two members finishing together. The server limits task counters, stores progress before callbacks, sums repeated collection requirements and checks the active entry before removing it and stamping completion. A second ordinary claim cannot reuse the entry. That ordering does not prove a crash between saving and payment is safe. Quest sharing takes up to four nearby players within 64 blocks. Stepping away can stop shared progress. Field reporting cuts return trips but keeps exceptions including collections, meetings with somebody else and generated requests. See `quest/Quests.java:546–568,742–814,833–852`, `quest/Party.java:18–32`, `quest/QuestFlow.java:94–118`. See the appendix for the quest census. No claim that every destination loaded.

**C-8 · READ · A helper can lose a promised share.** Have someone who has cleared a quest join a first-timer for a non-talk step below the daily cap. Wait for “You get a share when it is finished.” Have the helper log out before the owner finishes, then reconnect. The owner removes the list, and payment skips absent players. Walking away while online still pays, by design. Save a pending award against the daily limit or clearly require being online before the helper commits. See `quest/FriendHelp.java:21–48,51–81` and `quest/Quests.java:561,797,846`.

### 5. Bosses and raids

**C-9 · READ · A cancelled Unison can still charge the player who leaves.** Two eligible allies press U together and one disconnects during the wind-up. Both accounts were debited and put on cooldown. Before the first wave the code explicitly promises neither pays. It refunds only people it can still find online. Rejoin immediately and compare Mana and readiness. Record the refund for the absent UUID or settle both at release. This is separate from losing later rain waves. See `magic/UnisonRaids.java:146–176,190–215`, `magic/MagicData.java:354,506`.

**C-10 · READ · There are separate entry and recovery rules.** Follow the Spirit quest route from inside the Spirit World, not the ordinary arena shortcut. There is a story-specific check. Rematch and dungeon eligibility are checked again at admission including for companions. Full arenas queue players. Fight cleanup handles departure and shutdown, which is different from resuming a fight mid-wave. See `quest/SpiritQuests.java:15–35`, `quest/Arena.java:96–120`, `quest/StoryBattles.java:480–548,551–589,1144–1185`, `world/spirit/GateRitual.java:70–85,231–238`. S-rank uses a tier ladder, Dark Cube has limited instances and a return grace period, and Edolas checks exit and respawn separately (`quest/SRankQuests.java:18–44`, `world/tartaros/CubeRunRules.java:18–35`, `world/edolas/EdolasSpawn.java:292–307,657–679`). Test all six teammates dying and rejoining on the host before promising uninterrupted runs.

### 6. Guilds, wars, land, law and duels

**C-11 · READ · A war button can accept the wrong price and the wrong opponent.** On a disposable world have guild A challenge B for a stake, then C challenge B for free. B clicks Accept under C. Both buttons send the same command. The first unexpired offer wins the lookup. If both can pay, B enters the war with A and pays A's terms. Decline has the same ambiguity. Even the status prompt omits the amount. Matching counter-declarations do compare stakes, but the buttons bypass that check. Bind each answer to a specific offer and show the stake again. See `guild/Wars.java:180–184,205–216,220–245,258–260,456–457,489`.

**C-12 · READ · A new leader can inherit a bill they never approved.** Repeat with just A and B. Before B accepts, A's leader leaves a two-person guild with /guild leave confirm. A surviving member becomes master. The live offer remembers the guild name, not the signer's identity. Acceptance charges the successor if funded. Expire pending offers on succession and recheck both signers. Renaming already removes offers. See `core/command/ModCommands.java:719–735`, `guild/GuildData.java:104–112`, `guild/Wars.java:90,108–114,211,227–242`. Active wars deliberately outlive a login and end by agreement, surrender or score. Payer IDs and stakes are saved at 527–550.

**C-13 · READ · Membership checks differ for good reasons.** Weekly goals mark completion before awarding eligible current members by UUID, even offline. Leavers lose eligibility. Guild XP feeds level perks. Claims have a confirmation path. Check the preview again after a neighboring base expands. See `guild/GuildGoals.java:156–190`, `guild/GuildLevels.java:28–61`, `land/GuildClaims.java:147–184`. Follow an outlaw death through `law/Law.java:227–268`, separate from dark jobs (`law/Dark.java:72–90`), Council service (`law/Council.java:30–80`) and player bounties (`bounty/Bounties.java:113–139`). A failed bounty payment leaves the bounty up. A duel checks combat and pursuers again on acceptance and handles quitting (`land/Duels.java:193–194,322–332,435–447`). I did not verify jail release across a real restart.

### 7. World events

**C-14 · READ · A public fight can interrupt a war.** Try two enemies at a town attack, then repeat on a claim or in an arranged duel. Shared areas suppress ordinary war PvP. Claims, duels and a victim in a PvP zone have explicit exceptions. Cup pairings check arena availability and give blocked fighters a grace period. A normal duel checks combat and hunters, which by itself does not prove isolation in every raid. See `land/Land.java:385–399`, `quest/TownAttack.java:93–106,239–260`, `quest/MagicCup.java:151–175`, `land/Duels.java:322–332`.

**C-15 · READ · Event pay is intentionally online-only.** Help against an Edolas Rift then leave just before it ends. Only connected players count toward the damage pool and care rankings. Failure halves shares, victory gives seasonal and guild credit and the top helper gets a satchel. Tell people to stay connected through results. Festivals have a separate host and closing path. See `quest/Helpers.java:49–69`, `quest/WorldEvents.java:85,351–375`, `quest/Seasons.java:62–86`, `quest/Festival.java:130–145,479–498`.

### 8. Money and progress

**C-16 · READ · Auctions have a sensible race check.** Try to buy the same listing from two clients or shift-buy a stack into full bags. The server checks space, expiry and seller, removes the listing before charging, restores it if charging fails and routes proceeds by seller ID. The second buyer should get a refusal. A shop's output is a preview until purchase. See `auction/AuctionHouse.java:131–157`, `land/TradeMenu.java:123–146`, `land/Jewels.java:124–204,213–223`. Test the real external bank separately. Separate order, inventory and bank saves do not prove crash-safe settlement.

**C-17 · READ · Rewards have several safety nets.** Try opening a crate with the wrong block, a stale shop balance or a full inventory. Crates check range, loaded block, key and busy state, roll on the server and award before animation. Undelivered stacks have a retry queue. Gem purchases check the displayed balance. A backpack egg stops another offer without warming. See `crate/Crates.java:159–177,324–359,388–397`, `gem/Gems.java:151–190`, `pet/EggOffers.java:22–54`. This does not cover every direct drop. Compare monster satchels, relic discovery, equipment costs and the level reset independently at `magic/ItemFinds.java:129–156,202–230`, `relic/Relics.java:57–87`, `magic/ArmourUpgrades.java:142–166,273–306`, `magic/progress/Progression.java:234–255`. Paid advantage remains a concern under C-6 even if every purchase is delivered.

### 9. World and travel

**C-18 · READ · The map offers shortcuts with real restrictions.** Compare boarding while a train moves with boarding at a station. Cars appear near riders and passengers have combat protection. Station placement depends on the built towns. Vehicles require a compatible engine and fuel or Mana. Taking a hit interrupts warm-up. Quit clears the request but leaves the combat timer. Edolas death routes back to arrival. See `quest/Trains.java:42–51,198–219`, `quest/Railway.java:252–265,337`, `world/edolas/vehicle/LacrimaVehicle.java:152–174`, `world/edolas/EdolasSpawn.java:519–550,646–693`.

**C-19 · GUESS · Reaching buildable land can consume a first session.** From the city toward the farthest edge described at `docs/PLAYER-GUIDE.md:22–28`, 4,500 blocks at an assumed four blocks per second takes nearly 19 minutes before detours. That is an illustration, not the shortest route. Give the first guild a marked route from the nearest train stop to unclaimed wild land. I did not walk the roads or verify every landmark entrance.

### 10. Screens and controls

**C-20 · READ · Personal settings survive the normal tracker path.** Compare /quests toggle with /quests toggle arrow, leave and return. Both settings are stored. Hiding the whole tracker also removes NPC marks. The separate setting hides direction arrows while leaving the log available. See `quest/QuestCommands.java:156–168`, `quest/Quests.java:1562–1571,1625–1646`, `magic/client/ClientPayloads.java:35–49`, `JourneyHud.java:42,74` and `QuestBook.java:457,556` in the same client folder.

**C-21 · READ · Check Controls before assuming U works.** Unison and the wheel deliberately start unbound. G changes ammo, J rides and H has two uses. The conflict resolver can unbind another mod's untouched default and deliberately preserves custom binds. Show moved actions with a direct link to Controls. See `magic/client/ClientEvents.java:22–43`, `magic/client/KeyClash.java:18–43`, `core/launch/Welcome.java:146–151` and `docs/PLAYER-GUIDE.md:34–45`. No resolution or overlap verdict from source alone.

### 11. Writing

**C-22 · READ · Three places still use an older name.** Use the Frostforge movement key below Prestige II or without Mana. The message prints “Ice-Make: Floor” from `magic/TravelModes.java:113,237,251,296`. Look up the upgrade boss at `docs/PLAYER-GUIDE.md:82` and compare “Hakobe Ape King” with “Frostspine Ape King” in `quests/hakobe.json:201–204`. Read the Sky Bank instructions at `docs/COMMANDS.md:89` for “Fiore Hub”. Use the displayed names in instructions and hints. Preserve any literal map filename needed to locate the download. Old internal identifiers do not count.

**C-23 · READ · Paid and public festivals have different promises.** Compare the games at a normal festival with one bought by a player. No prize at the latter is intentional (`quest/Festival.java:129–132,434–443`). Put that exception in the general travel introduction as well as in the shop section (`docs/PLAYER-GUIDE.md:27,112`).

### 12. Safety and trust

**C-24 · READ · Reports and transaction checks give staff a starting point.** Try a stale purchase after the balance changes, an out-of-range crate request and an unowned move. The server has its own checks (C-3, C-16, C-17). This is not a certification of every message. Test a muted account in ordinary, private and party chat. The filter normalizes command namespaces, checks mutes and has a report command. Compare the block log with a test rollback before relying on it for theft. See `moderation/Moderation.java:39–84,145–153`, `moderation/BlockLog.java:419–435,558–589`. Verify the actual spawn zone boundaries in both directions before opening. Host configuration matters for spawn protection (`land/Land.java:391–407`, `docs/LAUNCH.md:19–24`). The clearest consent risks are C-11 and C-12.

### 13. Running the server

**C-25 · READ · An incomplete backup can replace a good one.** On a disposable world copy, make one nonessential test file unreadable to the server account. Run a backup and compare restored contents and the staff result. The writer opens a ZIP entry before reading, catches access denial and traversal errors, and can announce success and prune an older backup. A skipped file can be empty or absent. Ignoring a disappearing temporary save is intentional. Persistent unreadable files should instead mark the archive incomplete and prevent pruning. See `moderation/AutoBackup.java:112–157,170–205,225–227`. I did not alter permissions or backups.

**C-26 · READ · The launch plan has a capacity gate.** Six-hour backups, four retained, restart scheduling based on the last archive and off-host copies are sensible. A world ZIP alone does not prove recovery of external services. Restore a copy including balances, claims and player records. Budget space for the live 16,000-wide world plus archives, temporary output and restore. Confirm pregeneration finished. Upgrade a copy of 0.9.9.1.beta with matching packs and rehearse rollback. Keep the whitelist through a near-full 20-person evening before trying 50. Record TPS, longest stalls and RAM during mixed combat, rail travel and a backup. The 8 and 10 GB figures are estimates. See `moderation/AutoBackup.java:46–70`, `docs/LAUNCH.md:15–24,34–57`.

### 14. Rights and store

**C-27 · READ · Hold paid gameplay perks and betting for review.** Compare a customer and a free player racing to regenerate Mana against a ranked event boss. The 1,000-gem item speeds recovery outside PvP and the event ranks contributions. C-6 is an additional risk. Spectators also have a pool that pays out on matches. Even with no cash-out, get an all-ages review before offering wagers. Keep random keys earned, verify there is no paid conversion path, and require pre-join prices, an online purchase history, a clear independent-server notice and real support contact before charging. See `gem/GemGood.java:5–13`, `gem/Wayfarer.java:109–116`, `quest/WorldEvents.java:351–370`, `land/DuelEvents.java:45–56,349–381,472–484`, `docs/PLAYER-GUIDE.md:108–117`. The gem list has no direct crate key. I did not inspect a live checkout. The [Minecraft Usage Guidelines](https://www.minecraft.net/en-us/usage-guidelines) address competitive advantages, virtual currency, all-ages content and purchase records. This is a risk assessment, not a legal determination.

**C-28 · READ · Distribution needs a separate sign-off.** The manifest lists third-party files by project and file, plus three bundled dependencies alongside FairyCraft. The release instructions explicitly defer CurseForge upload until the override jars are removed (`pack/mods.json:3–16,197–213`, `docs/LAUNCH.md:26–32`). Verify each distribution channel, original art and audio source files, skin permissions, retained character and guild names and promotional screenshots. Changing place names does not document those rights. See the [Minecraft EULA](https://www.minecraft.net/en-us/eula). I cannot establish permission from filenames.

### 15. Heart of the game

**C-29 · GUESS · The strongest reason to return is another player needing you.** On day two, show an already-cleared quest a friend needs. On day seven, show exactly which guild target is closest. On day thirty, surface one missing partner raid or a harder rematch. The pieces exist in `quest/FriendHelp.java:21–48`, `guild/GuildGoals.java:156–199`, `magic/UnisonRaids.java:190–201,297`, `quest_rematch.json:1–8` and `quest/Seasons.java:41–75`. Avoid stacking five more timed chores. Fold duplicate notices into one optional panel. I did not measure retention.
