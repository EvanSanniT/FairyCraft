# FairyCraft launch audit · 56f98bcf5b464d505d0e70454a439310f5f32ceb

Status — Codex complete · Parts 1–15, data checks, tests and Gemini comparison saved. Claude can start. No live session. See C-37 and C-38 for test limits.

Scope is the source merged in #332. Open PRs, hosted settings and later releases do not count. Java paths below start at `common/src/main/java/com/arcaneguilds/`, data at `common/src/main/resources/data/arcaneguilds/`. Lines refer to this commit. TESTED means my own script or test, READ means a source trace, GUESS means a judgement. No PLAYED claims.

## The short answer

**No. Keep tomorrow's session whitelisted.** I would invite 20 testers, leave payments and paid wars off, and use the evening to prove that a player can join, progress, disconnect and recover. The download in this commit predates the features being announced. War buttons can commit a guild to the wrong opponent and price, and a successor can be charged without agreeing. A full bag can send equipped armour to the ground. A backup can be called complete after a read failure.

The foundations are encouraging. The written quest links resolve, the move references match their schools, and the regular auction purchase path checks for a second buyer. Those are narrow checks. They cannot tell us whether a new player can cross the live map or whether the host can sustain a busy fight.

Open once the launch build passes the host checks below, the risks are fixed or disabled, and a copy has been restored successfully. Give players the exact pack staff tested.

## Fix before opening

1. **Medium · C-11, C-12, C-45.** Suspend all war offers until acceptance binds the displayed opponent, amount and author. Do not decide an inactive tie by iteration order. Verify with three guilds and a leadership change. Even a free mismatch can open the wrong base to raiding.
2. **Medium · C-25, C-26.** Reject incomplete backups for rotation. Restore an off-host copy and reconcile inventory, gear, quest flags, parcels and balances before updating the live world. Retain the old pack and matching save.
3. **Medium · C-1, C-28, C-37.** Provide a verified matching release and permitted installation path. Run the launch checklist, including a fresh Mac and Windows import, first cast, first job, all realm entries and a reconnect. Finish zone preparation and pregeneration. Require successful server tests and a near-full 20-person rehearsal before raising capacity.
4. **Small · C-46.** Refuse armour removal without room. Test an upgraded piece with full slots and another player nearby.
5. **Small to contain · C-6, C-27, C-48.** Keep purchases and wagering unavailable pending fair-play and account checks. Use staging to reconcile a split payment failure and a repeated order. Verify vote handling before advertising rewards. These services need not delay a free test if disabled.
6. **Small · C-42, C-43.** Put the actual starter gear and warp warning in front of new players before they commit to a school or get disconnected. Temporary corrected onboarding instructions are enough for the rehearsal.

## Fix in the first week

1. **C-8 and C-9.** Retain disconnected helpers' shares and interrupted raid refunds by player ID. Confirm each pays once after two logins.
2. **C-41, C-33 and C-4.** Correct the false wall promise, distinguish Spark Shots, and test the dodge bonus against a harmless projectile. Check exceptions by move ID before removing overlaps.
3. **C-22, C-23, C-35, C-44, C-48 and G-14.** Align guide, tooltips and quest instructions with the current names, clock, prices and destinations. Start with text that sends someone looking for the wrong thing.
4. **C-38 and C-39.** Make the wiki comparison reproducible and add the missing failure cases. Check the smallest supported GUI scale with a party, a boss bar, a tracked quest and an event active together.

## What works well

- **C-2, C-7 and C-30.** Training recovery and field reporting reduce dead ends. The written quest graph provides a continuous route through Tartaros.
- **C-13 through C-17 and C-49.** Contribution checks, seller payments by ID, saved parcels and pre-charge space checks address common public-server disputes.
- **C-20 and C-47.** Players can silence the tracker, collect from carried backpacks and defer box choices. The server records the choice, so clicking both buttons does not normally give both.
- **C-32 and C-34.** Data coverage is broad enough that the next release can focus on reliability rather than adding more content.

## How to make the game better

These are suggestions in descending order of likely player enjoyment per hour of work. They build on what is already merged.

1. Put a “Help a friend” link next to a cleared quest using FriendHelp eligibility. Show the daily limit.
2. Show the actual two starting items and the draw key on the school preview using the Arsenal list.
3. Put “Finish here” on every eligible field report. The server already knows which ones qualify.
4. Offer a single “Closest guild goal” line using weekly contribution counts, with the player's share still needed.
5. Give every starter a two-target practice prompt using the existing training area. A line and a cluster teach range better than a paragraph.
6. Offer an unopened reward reminder beside the inventory button using the existing pending receipt.
7. Mark paid festivals “just for fun” in the invitation. Put a game objective next to the free food.
8. Point first-time builders from the railway to the nearest legal building route using the existing town and province markers.
9. Show how much damage and healing both contributed when an event ends. The helper ranking already counts both.
10. Suggest a compatible online teammate for one undiscovered Unison using Records and party membership. Keep the result secret.
11. Let teammates vote for a harder rematch from the existing victory screen. Preserve each player's entry checks.
12. Give a small guild a rotating weekend route connecting a discovery, a local request and a wild lord instead of three separate return journeys.
13. Use the Bestiary's revealed tactics as optional death tips. Reveal nothing a player has not discovered.
14. Turn a finished raid receipt into an optional group keepsake showing party names and the cleared difficulty. No extra sellable loot.
15. Use the existing Cup arena and fair-duel terms for a weekly school exhibition. Reward attendance with a memory in Records, avoiding another grind currency.

## Decisions to think about again

- Keep Slayer specialties and the approved visual contrast. Measure the cost of overlapping forms before reducing particle density for everybody.
- The quiet city is useful. Retain it and make the Quest Village route unmistakable. Protected ground, universal night vision and non-destructive spells are intentional.
- Keep the repeat XP rules, full reset eligibility, current prestige gates and roaming monsters. Explain them together. The separately locked Fire Dragon King entry is not a live exception.
- A group should be able to finish a long war at its own pace. Decide explicitly what absence, server downtime and agreed peace mean for stakes. Avoid a surprise three-day loss.
- Keep seasonal rewards optional. A complete evening with friends should feel worthwhile without clearing every board.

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

**C-12 · READ · A new leader can inherit a bill they never approved.** Repeat with just A and B. Before B accepts, A's leader leaves a two-person guild with /guild leave confirm. A surviving member becomes master. The live offer remembers the guild name, not the signer's identity. Acceptance charges the successor if funded. Expire pending offers on succession and recheck both signers. Renaming already removes offers. See `core/command/ModCommands.java:719–735`, `guild/GuildData.java:104–112`, `guild/Wars.java:90,108–114,211,227–242`. Active wars outlive a login. See C-45 for an additional absence rule. Payer IDs and stakes are saved at 527–550.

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

### Data checks supporting parts 2, 4, 5, 8, 10 and 11

**C-30 · TESTED · Quest links hold together.** I counted 55 files, 304 unique written quests, 594 tasks and 97 NPC definitions. The explicit quest graph resolves and all giver, hand-in and talk references match. Fourteen successive chapter requirements connect 118 story quests in 15 ordered chapters from the mountain rescue to Tartaros. The intervening chapters are Daybreak, Eisenwald, Galuna, Phantom Lord, Loke, Tower of Heaven, Battle of Fairy Tail, Oracion Seis, Edolas, Tenrou, X791, Grand Magic Games and Sun Village. No separate Zero, Avatar or Alvarez chapter is in this set. This is a scope boundary, not a broken unlock. See `quest/QuestCatalog.java:20–35`, `quests/hakobe.json:1–24`, `quests/tartaros.json:1–15`. The two named daily exceptions aside, the field rule matches 161 quests. Seventeen are talk-only. The remaining 143 outside that field rule are not necessarily 143 return walks. See `quest/QuestFlow.java:21–30,98–103`. No explicit digging task type surfaced. The deep objective accepts an existing mine (`quest/Quests.java:1181–1185`). Generated jobs include goods from outside protected areas (`quest/QuestGen.java:236–238,468–499`).

**C-31 · TESTED · Map references have a destination.** All 49 arena entries point to structure files. Every ordinary and wild site manifest entry has a file. All 151 NBT files under this data directory have a compound header after decompression where required. Fight locations matched arenas or named places. The three apparent reach misses are the Spirit gate, hall and training ground, explicitly mapped by `quest/QuestWorld.java:517–519`. These are link checks, not evidence that the landing blocks are safe. See `quest_arenas/oshibana_station.json:1–9`, `quest_world/sites.json:1–2`, `quest_world/wild_sites.json:1–2`.

**C-32 · TESTED · The move catalogue is internally connected.** 1,877 moves declare known schools. All 2,047 listed references including repeated item links resolve to the right school. Of 346 outside those lists, 12 more were accounted for by power-up spell lists. Of the remainder, 312 link to a move or item form, 16 use the four full transformation families, and six are weapon arts. No negative raw damage, Mana cost or cooldown. Zero raw damage appears on 352 moves including auras, travel, shields, walls and forms. It is not a reliable no-op test. Raid school selectors resolve. See `magic/kit/KitJson.java:31–34,82–93,118–133`, `magic/kit/KitCatalog.java:33,67–69`, `magic/moves/beast_soul_full.json:17–19`, `tools/wiki/build_wiki.py:186–235`.

**C-33 · TESTED · Two Guns Magic attacks share a label.** Compare the revolver action to the pool action. Both say “Spark Shot”. One has 22 range and one target. The other has 18 range and four targets. Show the source or area icon wherever they appear together. See `magic/moves/spark_revolver_spark_shot.json:2–24` and `magic/moves/spark_shot.json:2–16`. This is a display ambiguity, not evidence that both are equipped together.

**C-34 · TESTED · Price and loot checks.** All 15 shop files were read, including 192 fixed offers. No identical stack identity with differing unit prices surfaced after keeping components such as armour set and enchantments. No automatic buyback in those rows gave a guaranteed resale profit. Daily Holder stock, gold conversion, external merchants and player-set resale prices need separate treatment (`land/TradeShops.java:109–152`, `land/HolderShop.java:34–55`). All six crate tables total 100 each over 73 prizes, with positive weights and counts. All 50 loot tables parsed. Numeric chance fields were in range, direct local nested table references and chest group files resolved. This does not verify effective odds after duplicates or external pack overrides. See `crates/rare.json:1–8`, `magic/item_finds.json:1–8`, `crate/Crates.java:324–346`.

**C-35 · TESTED · The naming issue extends to spells and a material.** Open Frostforge's cards or the wiki move list. All 32 effective titles containing “Ice-Make” still carry the old name. The wall label and hide tooltip also retain old wording. Change the displayed titles and fallbacks together. See `assets/arcaneguilds/lang/en_us.json:45,252,264,285–286,299,1038,1752–1755` under resources, `magic/moves/ice_make_battle_axe.json:2`, `magic/client/PlayerMenuScreen.java:559,777`, `magic/BossMaterial.java:24` and `tools/wiki/build_wiki.py:230–235`. This extends C-22.

**C-36 · TESTED · Text coverage.** All 3,459 resource JSON files parsed without duplicate keys. I scanned 3,231 English entries, 5,497 selected text fields, Java sources, docs and wiki generator text for selected older names. There are 162 NPC idle lines. No missing literal mod translation in the direct call pattern checked. 639 moves rely on fallback titles, all nonempty. Six English values exceed 160 characters. The longest is the 344-character duel rules sheet. Preview it at small sizes before trimming it. No conflicting standalone numeric count surfaced in task texts with counts above one. All ten assigned default actions have distinct keys within FairyCraft. Two others are unbound. See `magic/client/ClientEvents.java:22–43`, `magic/kit/MoveDef.java:157–165`, `quests/hakobe.json:11–24` and `tools/wiki/build_wiki.py:182–235`. The wiki's item thresholds agree with `magic/HolderItems.java:43`. This was not manual proofreading of every rendered sentence.

### Test record and gaps

**C-37 · TESTED · The requested commands did not run their tasks.** I invoked `./gradlew build` and `./gradlew :neoforge:runGameTestServer` once each with Java 21 and the cached Gradle 8.12.1 distribution. Both failed starting the daemon here. The environment denied the listening socket (Operation not permitted). No local loader build, GameTest victory or performance result follows from this. [GitHub run 2230](https://github.com/EvanSanniT/FairyCraft/actions/runs/53230875171) for the pinned SHA separately showed build successful, GameTest and load-test still running, bench and both picture jobs skipped at inspection. See `.github/workflows/ci.yml:20–50`.

**C-38 · TESTED · The wiki check fails under the local Python.** I compiled common main and test sources with Java 21 javac, annotation processing disabled, against cached dependencies into a temporary directory. A separate JUnit Platform package run for com.arcaneguilds found 978 tests. 976 passed, one skipped and one failed. Reproduce with Python 3.9.6 and `python3 tools/wiki/build_wiki.py --moves`. At `tools/wiki/build_wiki.py:704` the interpreter rejects a backslash in an f-string before comparing any spell. Pin a compatible interpreter for the audit. This does not establish a wiki stat discrepancy. See `common/src/test/java/com/arcaneguilds/magic/client/WikiTest.java:22–52`.

**C-39 · READ · Cases to add.** In the NeoForge test package, `TogetherTests.java:73–140` checks a present helper and ordinary war settlement. `WarTests.java:46–178` covers battle rules. Add competing offers, successor consent and absent helpers. `Step312Tests.java:185–201` changes a revision with both players present. Disconnect one instead. The common `moderation/AutoBackupTest.java:15–34` uses a dangling symlink, not an unreadable regular save, and never restores a world. Add a restore comparison and verify pruning is withheld. Add a timed logout during the Wayfarer suppression window and a restore with the real economy mod. I found no end-to-end coverage of those combinations. The common quest suite checks combined prerequisites, recipes and generated boards (`quest/QuestCompletionTest.java:13–55`, `quest/QuestGenTest.java:28–181` under common tests). That still leaves physical reachability, mixed parties and interrupted saves.

### School-by-school appendix for C-3

**C-40 · TESTED counts and titles, GUESS teaching notes.** Counts include item, form and movement files assigned to that school, not spells simultaneously available. The last column is relative to `magic/schools/` and starts at the first line. Labels use English school keys where present, otherwise a spaced internal name. These are playtest prompts, not claims of missing mechanics.

| School | Files | Starters | What to try | Source |
|---|---:|---|---|---|
| Animal Soul | 143 | Animal Soul: Cat / Animal Soul: Penguin | Cat and Penguin promise distinct movement. Preview both silhouettes. | `animal_soul.json:1` |
| Arc Of Embodiment | 34 | Belcusas the Golden Arm / Tower of Dingir | Show where the tower lands before asking a beginner to place it. | `arc_of_embodiment.json:1` |
| Arc Of Time | 34 | Flash Forward / Restore | Flash Forward and Restore read as opposites. Show which targets can be restored. | `arc_of_time.json:1` |
| Beast | 147 | Beast Arm: Iron Bull / Beast Soul: Lizardman | Show the difference between one transformed arm and a full body. | `beast.json:1` |
| Card Magic | 75 | Explosion Cards / Thunderbolt’s Fate | Make the card effect readable before throwing it. | `card_magic.json:1` |
| Celestial Spirit | 106 | Star Kick / Open Gate: Taurus | A kick beside a summon gives a clear fallback. Show the active spirit. | `celestial_spirit.json:1` |
| Crash | 34 | Crash / Crash Wave | Use a narrow target beside a group to teach Crash versus its wave. | `crash.json:1` |
| Demon | 146 | Soul Extinctor / Evil Explosion | Two explosive names need range previews to convey a choice. | `demon.json:1` |
| Earth | 34 | Iron Rock Spikes / Iron Rock Wall | Spikes beside a wall teach offence and cover well. | `earth.json:1` |
| Wayfarer Staves | 34 | Ground Shattering Wave / Five Layered Magic Circle: Sacred Song | Shorten the long circle label on the bar and keep the full tooltip. | `edolas_staves.json:1` |
| Fire | 38 | Fire Blast / Purple Net | A bolt beside a net makes the control choice easy to explain. | `fire.json:1` |
| Fire Dragon Slayer | 38 | Fire Dragon's Iron Fist / Fire Dragon's Roar | Teach fist then cone with a line of targets. | `fire_dragon_slayer.json:1` |
| Fire God Slayer | 34 | Fire God's Supper / Fire God's Bellow | Show what Supper accepts before the first Bellow. | `fire_god_slayer.json:1` |
| Gravity Sword | 34 | Undrawn Long Sword Style: "Slice" Kata / Gravity Change | Demonstrate the gravity change with a marked landing point. | `gravity_sword.json:1` |
| Guns Magic | 77 | Homing Shot / Tornado Shot | Show lock-on status and separate the Spark Shot names. | `guns_magic.json:1` |
| Heavenly Body | 39 | Altairis / Grand Chariot | A falling-star preview can teach the delay without prose. | `heavenly_body.json:1` |
| High Speed | 34 | Falcon Heavenward / High Speed: Rush | Give the rush an endpoint preview near ledges. | `high_speed.json:1` |
| Ice Devil Slayer | 34 | Ice Devil's Zeroth Long Sword / Ice Devil's Rage | Show sword reach alongside the wider Rage. | `ice_devil_slayer.json:1` |
| Frostforge | 37 | Ice-Make: Eagle / Ice-Make: Shield | An attack beside a shield is a strong first lesson. Use the same school name. | `ice_make.json:1` |
| Iron Dragon Slayer | 38 | Iron Dragon's Club / Iron Dragon's Scales | Make the Scales duration visible while closing for Club. | `iron_dragon_slayer.json:1` |
| Lightning Magic | 37 | Lightning Magic / Thunder Palace | The first action shares its school name. A shape icon would clarify it. | `lightning.json:1` |
| Lightning Dragon Slayer | 34 | Raging Bolt / Lightning Dragon's Roar | Use a brief stun icon to distinguish this cone. | `lightning_dragon_slayer.json:1` |
| Lightning God Slayer | 34 | 120 mm Black Lightning Cannon / Lightning God's Bellow | Show the cannon lane before charge completion. | `lightning_god_slayer.json:1` |
| Memory Make | 34 | Memory Copy / Memory-Make: Night of Falling Stars | Show which move was copied and when it expires. | `memory_make.json:1` |
| Poison Dragon Slayer | 34 | Poison Dragon's Twin Fang / Poison Dragon's Roar | Show poison duration separately from the opening hit. | `poison_dragon_slayer.json:1` |
| Dark Runes | 42 | Dark Écriture: Pain / Dark Écriture: Reflection | Use a training shot to teach Reflection timing. | `script_magic.json:1` |
| Seith Magic | 37 | Line Formation / X Formation | Show Line and X formations on the floor. | `seith_magic.json:1` |
| Sensory Link | 34 | Maguilty Sodom / Maguilty Rays | Show the linked target before firing Rays. | `sensory_link.json:1` |
| Shadow Dragon Slayer | 38 | Shadow Dragon's Slash / Shadow Dragon's Roar | A marker at the shadow exit would teach safe positioning. | `shadow_dragon_slayer.json:1` |
| Sky Dragon Slayer | 34 | Sky Dragon's Claw / Sky Dragon's Wing Attack | Surface the first support unlock beside the two attacking starters. | `sky_dragon_slayer.json:1` |
| Sky God Slayer | 34 | Heavenly God's Boreas / Sky God's Bellow | Explain the support role before two aggressive-sounding openers. | `sky_god_slayer.json:1` |
| Solid Script | 34 | Solid Script: Fire / Solid Script: Guard | Draw the word at the aim point to teach Fire and Guard. | `solid_script.json:1` |
| Requip Magic | 88 | Heart Kreuz: Cross Cut / Knight's Halberd: Sweeping Cleave | Compare cross cut and sweep against two spaced targets. | `sword_magic.json:1` |
| Teleport | 34 | Direct Line / Direct Line: Rescue | Teach Rescue with a willing ally beside the direct travel action. | `teleport.json:1` |
| Titan | 34 | Giant: Fist / Giant: Stomp | Use a ground circle to show the stomp boundary. | `titan.json:1` |
| Water | 34 | Water Lock / Water Slicer | Lock before Slicer suggests an immediately understandable sequence. | `water.json:1` |
| White Dragon Slayer | 34 | White Dragon's Claw / Holy Ray | Show the mark after Claw so the follow-up feels deliberate. | `white_dragon_slayer.json:1` |
| Wind | 37 | Storm Shred / Storm Mail | Show the remaining protection of Storm Mail. | `wind.json:1` |


## Checking Gemini

I opened [Gemini’s report at 7b103f7](https://github.com/EvanSanniT/FairyCraft/blob/7b103f7deebcd61de8b0121b8d1b650203b5a8ec/docs/review/launch-audit/gemini.md) after the independent pass, both Gradle attempts, the separate common run and the test-gap review. The comparisons below still use 56f98bcf for the game.

### Before opening

- **G-1 · READ · Confirmed as a documentation gap.** `docs/crates/STORE.md:5,77` and `VOTING.md:5` in that folder say the integrations were untried. I cannot tell what happened off-repo. Test a duplicate vote, repeat receipt, refund and restore on staging. Keep each unverified service off.
- **G-2 · READ · Confirmed.** Capacity at 200 and actual storage are unproven. C-26 gives the smaller launch gates. Backup coverage is addressed separately in C-25.
- **G-3 · READ · Confirmed for level saving, wrong to say all player saves stop.** Start a long backup and compare a chunk edit with a player logging out. The code pauses level saving until completion. It explicitly anticipates player saves being replaced underneath the archive. The greater concern is a mixed snapshot, not a guaranteed identical rollback for everyone. See `moderation/AutoBackup.java:112–151,174–190`. Check both sides of an inventory-to-chest transfer in a restored copy.
- **G-4 · READ · Confirmed packaging dependency.** C-28 lists the same three jars. I cannot verify actual rejection, ownership or license permissions from the manifest. Check approval before promising this installation route.
- **G-5 · TESTED · Confirmed 18 groups containing 37 moves on the compared fields.** See C-41 below. Wrong to infer identical gameplay from those fields alone.
- **G-6 · READ · Confirmed payout, wrong to call it an unlimited loophole.** C-8 describes how to reproduce. One eligible step is enough, with no participant-level reduction at `quest/FriendHelp.java:66–82`. The quest's own reward still matters, ten payments per day are allowed, and talk, lessons and certain repeats are excluded. Distance independence is explicit. Measure daily totals before nerfing friends.
- **G-7 · GUESS · Can't tell.** `docs/magic/dragon-slayer-forms.md:28` reports geometry budgets. Six simultaneous transformations with the same camera and graphics settings would let staff compare frame times with and without the effects. Geometry alone does not measure lag.
- **G-8 · READ · Confirmed.** See C-42 and C-43. The kick threshold excludes combat attempts, staff and the solo owner.
- **G-9 · READ · Confirmed benefit and launch recommendation.** See C-6, C-26 and C-27. `gem/GemRules.java:15` gives the coefficients. I cannot certify compliance or production capacity.

### First week

- **G-10 · TESTED · Confirmed in part.** C-22 and C-35 plus `assets/arcaneguilds/guidebook/en_us.json:506,1009` under resources show old names. Check the hide instructions against the boss bar. Do not replace every noun blindly. Bellwake is still the advertised port in `docs/PLAYER-GUIDE.md:51`. An agreed replacement for every guild was not supplied.
- **G-11 and G-12 · READ · Can't tell separately.** Both are referenced at Gemini line 71 but have no individual finding below it. The shared naming request is covered under G-10. A third-party description needs a separate owner check.
- **G-13 · READ · Wrong as a defect.** Start a week small and recruit. Targets stay fixed explicitly to prevent moving the goal by changing membership. One to five is the intended first tier (`guild/GuildGoals.java:27–28,35–56,67–68`). Display the snapshot size.
- **G-14 · READ · Confirmed.** Accept the library job. It mentions parchment but takes a plain book. Start the alliance meeting. The summary says mansion, the encounter uses the Deepwood and the envoy is placed there. Name the book and meeting place directly. See `quests/daybreak.json:101–130`, `quests/oracion_seis.json:12–35`, `quest_world/sites.json:15`. Both are directions problems.
- **G-15 · READ · Confirmed wording issue.** The two payouts are deliberate. See C-23.
- **G-16 · READ · Confirmed wording, narrower audience.** The unknown-account error mentions UUID. Check the staff lookup, not a normal purchase (`gem/GemCommands.java:41–48,110`, English language file line 1276). Use “account ID” first. The login greeting is literal at `core/launch/Welcome.java:77`. Move it into the language file for translation.
- **G-17 · READ · Confirmed mixed spelling.** Compare “Armour” with “Armor” at English lines 541 and 1957. Preserve proper names. I cannot tell which whitespace affects actual layout.
- **G-18 · READ · Confirmed similar robes in the archived image.** Compare all rows of `docs/review/hosts-closeups.png`. Can't tell whether labels are legible at native game scale.
- **G-19 · READ · Confirmed similar faces in `docs/review/demons-ingame-casting.png`.** Compare the top row. Can't tell if nameplates overlap in live play from `docs/review/newbosses.png`.
- **G-20 · READ · Confirmed orange diamond in the Golem entry in `docs/magic/media/brightmarch/bright-bestiary.png`.** A deliberate icon is possible. Can't tell that the palette is a defect or the screenshots still match the client. Refresh from the release build.
- **G-21 · READ · Confirmed contents, price and 12 allowed goods.** Use /civic furnish after obtaining a house. Sponsorship reduces 10,000 J to 7,500 J for two lanterns, two barrels, twelve carpets and a pot (`civic/Civic.java:38–39,150–161`). Show the bundle before charging. Can't tell whether players overpay without market data.
- **G-22 · READ · Can't tell if one entry sends duplicate chat.** Compare consecutive restricted rooms with trying to cast. One code path uses chat, another uses the action bar (`quest/SkyLabyrinth.java:329–350`, `world/edolas/EdolasMagic.java:64`). The top-left ring does cross the face in `docs/magic/media/grand-entrances.jpg`. Verify the same pose before changing height.
- **Unnumbered story item · TESTED · Confirmed absent as standalone chapters.** Daphne, Key of the Starry Sky, Eclipse Celestial Spirits and Zero are absent from the 15 files identified by story kind in C-30. This says nothing about individual references or the unmerged draft.

### Cross-check findings

**C-41 · READ · A wall heals instead of blocking.** Aim Sky God's Tempest Wall at a hurt teammate and compare with God Slayer Heal, then try to block a shot. Both use a six-point, ally-only tethered aura. The look table actually says wall. Align the title, look and mechanic. See `magic/moves/sky_gods_tempest_wall.json:2–26`, `magic/moves/god_slayer_heal.json:2–26`, `magic/behavior/AuraBehavior.java:23–42`, `magic/kit/SlayerLookTable.java:321`. The duplicate scan in the appendix lists the other matches. Troia and Armor show why blanket removal would be wrong. The move ID changes sickness relief from 300 to 600 ticks (`magic/Casting.java:1977`, `magic/MotionSickness.java:30`).

**C-42 · READ · Warp advice can lead to a kick.** Follow `server/README.md:64–66` as a non-op out of combat. It promises no cooldown and a later wait. The server actually uses a one-second warm-up, five-second cooldown, warning on try seven and disconnection on try ten inside 45 seconds. Include failed attempts in the warning and match the guide to `world/edolas/EdolasSpawn.java:29–33,262–279`, `world/edolas/warp/WarpLimiter.java:7–29`. Add G for ammunition and J for travel to `docs/PLAYER-GUIDE.md:34–45`.

**C-43 · TESTED data and READ display · Seven Holder previews need the actual starting gear.** Select each school and compare the equipment line and narration with its Arsenal. The screen hardcodes gear (`magic/client/MagicChoiceScreen.java:140–150,184–186,484–486,601`, `magic/School.java:65,83`). Celestial promises Leo and Aquarius instead of Taurus and Canis Minor. Guns shows two focuses instead of Iron Flintlock and Brass Revolver. Also check Ember and Spark cards, Lacrima Reed and Fork staves, Weighted Practice Blade and Stone-Weighted Scabbard, Threaded Wood Totem and Carved Soul Spools, Plain Steel Armor and Knight's Halberd. Read the actual titles from start_items. See `magic/schools/` at celestial_spirit.json:380, guns_magic.json:313, card_magic.json:274, edolas_staves.json:92, gravity_sword.json:92, seith_magic.json:95 and sword_magic.json:364.

**C-44 · READ · What we both missed at first.** Open the guild guide and wait through one Minecraft day for the promised three fresh jobs. The fixed guild rotation uses a real day ending at midnight UTC. The extra board requests rotate independently in real minutes. Say “Three guild jobs reset at midnight UTC. Other requests arrive throughout the day.” See `core/launch/Welcome.java:156`, English language file line 1658, `guild/Requests.java:30,46–54`, `quest/GuildBoard.java:33–38` and `quest/QuestGen.java:13–15,32,55–68`. The two starter examples also turned out to be part of the wider hardcoded list in C-43.

## Additional checks after comparison

**C-45 · READ · A long shutdown can decide a war by list order.** On a staging copy, start a paid war, stop the server with both guilds current and resume after more than 72 hours with nobody from either side present. Or test the tick with both last-seen times older than the limit. Both qualify as absent, but the loop declares the first side it checks the loser and exits. The accepting side can get the pot without a kill. This is a deliberate inactivity rule applied to an unintended tie, separate from the lack of a general time limit. Do not award the pot in a double absence. Pause for downtime and reconcile single absence with Evan's surrender or 50 kills rule. The guide also allows agreed peace and omits inactivity. See `guild/WarRules.java:9–18`, `guild/Wars.java:239–245,308–315,335–347,361,386–405,525–526,546–547`, guidebook line 823.

**C-46 · READ · Taking armour off can put it on the ground.** Wear a valuable piece, fill all main slots, open K → Armour and select the empty row. The menu enables it. The server clears the equipped slot, tries the bag and drops the stack when insertion fails. That is a loss risk near strangers or on disconnect. Keep it equipped and ask for space, or use the existing held-delivery queue. New purchases already use that queue. See `magic/client/PlayerMenuScreen.java:1654–1682`, `magic/Armour.java:149–173,196–207,236–245`. Also test migration with a full inventory at lines 210–234. This finding concerns the button, not dragging a stack onto the cursor.

**C-47 · READ · What survives death and reconnection.** Magic data is serialized and marked for copy on death (`fabric/src/main/java/com/arcaneguilds/fabric/FabricStore.java:17–24`, `neoforge/src/main/java/com/arcaneguilds/neoforge/NeoStore.java:18–24`). Common code copies missing extra keys on clone and reloads gear on respawn (`core/ArcaneGuilds.java:166–185`, `magic/gear/GearSlots.java:23–29,141`). Quest hand-in counts carried and offhand backpacks, consumes loose items first and uses live slots for an open pack. The second click on a reward choice sees a removed receipt. Failed delivery restores the offer. Raid receipts are per run and pending choices get a login reminder. See `quest/Quests.java:84,848–872,950–972`, `magic/gear/BackpackItem.java:41–70`, `quest/QuestRewards.java:19–54,78–102`. None of this promises ordinary loose items survive a death with inventory loss enabled.

**C-48 · READ · The purse can pay too.** Read `docs/PLAYER-GUIDE.md:68`, leave the bank below the purchase amount and cover the difference from the purse. The combined balance is spendable, bank first. Explain that before checkout. If the purse leg fails the code attempts to undo the bank debit but ignores whether that reversal succeeded. On staging simulate a failed purse debit and failed refund together. A failed refund should become an outstanding debt. Ordinary failed deposits already have that mechanism. See `land/Jewels.java:116–150,175–201,206–225`. I did not cause a bank fault.

**C-49 · READ · Orders protect offline recipients.** Compare a player request with the auction house. Requests precharge the owner, refuse self-fills, remove the request before payment and create a parcel for the owner. Plain items are consumed from the main bag. This is a separate system from quest collections. See `quest/PlayerRequests.java:36,86–97,102–151`. A town armour piece remains rating-gated for its protection even if acquired elsewhere (`magic/Armour.java:126–141,236–245,377–385`).

**C-50 · TESTED · Extra checks on progress.** The separate chapter graph also resolves. There are 46 written cache-plus-satchel entries, subject to the choice in C-47. The normal nonzero town armour range of 9,000–140,000 J in the guide agrees with the set prices and slot shares. The weapons market is a different list. The one power-up lacking a Prestige III requirement is explicitly locked for a later phase. See `magic/armour.json:24–46`, `magic/kit/ArmourCatalog.java:22–23,65`, `magic/powerups/fire_dragon_king_mode.json:7–16`, `magic/PowerUps.java:100–112` and `docs/PLAYER-GUIDE.md:80`.

**C-51 · READ · Combat precedence.** In ordinary PvP a guild or party ally is protected and either safe-zone endpoint blocks damage. A duel between the two players takes priority, while a third party is excluded. That makes it important to check where the live host allows duels (`land/LandRules.java:108–122`, `land/LandHooks.java:17–30`). When several allies press Unison, the closest aim wins, then the earlier press, then player ID. Party, team and guild qualify. The match window is 80 ticks. See `magic/UnisonRaids.java:34,96–106,141–147`. I found no direct block destruction, explosion or block placement calls in Casting or its behaviour classes. I did not test indirect terrain interactions.

### Lists behind C-34 and C-41

**TESTED · Matched move groups.** Compare each row within `magic/moves/` from line 1 of each named JSON. These have the same combat fields listed in the final script, including cast, shape, cap and behaviour. Form unlocks, effects and exceptions in Java can still differ.

- `armor`, `troia`
- `black_lightning_ball`, `lightning_gods_charged_particle_cannon`
- `fire_dragons_claw`, `lightning_flame_dragons_thunder_fist`
- `fire_dragons_roar`, `lightning_flame_dragons_roar`
- `fire_gods_black_claw`, `fire_gods_scythe`
- `glittering_ice`, `ice_devils_zeroth_destruction_bow`
- `god_slayer_heal`, `sky_gods_tempest_wall`
- `heavenly_gods_dance`, `sky_gods_dark_breeze`
- `holy_nova`, `white_dragons_brilliance`
- `iron_dragons_club`, `iron_shadow_dragons_club`
- `iron_dragons_lance`, `iron_dragons_sword`, `iron_shadow_dragons_shade_lance`
- `iron_dragons_roar`, `iron_shadow_dragons_roar`
- `item_ice_devil_slayer_banishment_frost`, `item_ice_devil_slayer_frostbound_exorcism`
- `item_lightning_dragon_slayer_conductors_pounce`, `item_lightning_dragon_slayer_surgeclaw_reversal`
- `lightning_gods_armour`, `lightning_gods_static_ward`
- `poison_dragons_scale`, `poison_dragons_spiral_jaw`
- `poison_dragons_twin_wings`, `poison_mist`
- `shadow_dragons_roar`, `white_shadow_dragons_rough_silk`

**TESTED · Direct Jewel paths.** The payment scan located these 49 classes with direct calls to the named payment helpers. Each entry gives a Java filename and line numbers. This is an index for tracing incoming and outgoing money, including refunds and staff actions. It excludes indirect code in other mods. A matching call alone is not evidence of successful payment.

- `AuctionHouse.java:147,152` · `Bounties.java:59,135,165` · `Civic.java:119,140,156,180,182` · `WeeklyBounty.java:78`
- `Crates.java:365` · `Curses.java:187,196` · `GuildGoals.java:176` · `Requests.java:154`
- `Wars.java:232,233,234,340,345` · `DuelEvents.java:368,476` · `Duels.java:203,208,210,357,358,364,444` · `GuildClaims.java:164,193`
- `HolderShop.java:77` · `Land.java:535` · `TradeMenu.java:135` · `TradeMoney.java:21`
- `Broker.java:133` · `Dark.java:81,136` · `Law.java:268,288,309,323,329` · `Armour.java:241,308`
- `ArmourUpgrades.java:287` · `ItemFinds.java:290` · `ItemUpgrades.java:153` · `MysteryEggs.java:191`
- `Bellwake.java:238` · `BossRematches.java:259` · `Discoveries.java:121,137` · `FaceCountdown.java:245`
- `Festival.java:443` · `FindChests.java:177,230` · `FriendHelp.java:79` · `HiddenVault.java:190,207,213`
- `LivingTowns.java:94` · `MagicCup.java:202,203` · `Pandemonium.java:367` · `PlayerRequests.java:86,123,151`
- `QuestBridge.java:88` · `Quests.java:849,932` · `Seasons.java:79,88` · `SkyLabyrinth.java:652`
- `TownAttack.java:252` · `Trials.java:390` · `Wayfarer.java:205` · `Waysides.java:632`
- `WildLords.java:207` · `WorldEvents.java:361` · `StaffCommands.java:102,103` · `StaffSetups.java:198,199`
- `GateSpoils.java:86`

## What I could not check

- No live host, client session or production player data. I did not perform actual purchases, votes, permissions changes, restoration, public chat abuse tests, network tampering or disconnect races. The report does not certify the absence of cheating, item loss or duplication.
- No complete playthrough of all 304 quests, all generated combinations, every solo or party permutation, physical access to all rooms, every NPC spawn or an exact walking-time measurement. The graph only validates named dependencies. I did not establish a complete adaptation of every show episode.
- No human playtest of all schools, high versus low level matchups, real group frame times, 20–50 human concurrency, world disk footprint, voice chat or live event overlap. Archived images do not establish current performance.
- No visual review of every screen at all scales, no manual proofread of all prose, no complete comparison of dynamic guide facts or every external translation, no successful local wiki export. Source scans cannot identify every confusing or unnatural line. The six long strings are quest target help, vault welcome, duel sheet rules, money guide part 2, realms guide part 2 and civic help.
- No independent license or brand clearance, real market prices, complete external crafting and merchant loop analysis, or evidence of actual payment provider settings. The staged recommendations are checks to run, not claims about the live deployment.

## Reproducible checks

Run this Python 3 block from the pinned repository root. It reads files in memory. The printed reach exceptions and indirect move references need the follow-up at C-31 and C-32. The menu count uses filename suffixes only. The script does not start Minecraft.

```python
import json,re,collections,gzip
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
r=Path("common/src/main/resources")
j=Path("common/src/main/java/com/arcaneguilds")
d=r/"data/arcaneguilds"
def files(k):return {p.stem:json.loads(p.read_text()) for p in sorted((d/k).glob("*.json"))}
def short(s):return s.split(":")[-1]
def cnt(xs):return collections.Counter(xs)
Q,N,A,S,M,P,B=[files(k) for k in ["quests","quest_npcs","quest_arenas","magic/schools","magic/moves","jewel_shops","crates"]]
rows=[(k,q) for k,c in Q.items() for q in c["quests"]]
ts=[t for k,q in rows for t in q["tasks"]]
qs={k+"/"+q["id"]:{x if "/" in x else k+"/"+x for x in q.get("requires",[])} for k,q in rows}
done=set()
for _ in qs:done.update(x for x,y in qs.items() if y<=done)
print(len(rows),len(qs),len(ts),len(N),len(A),"blocked",qs.keys()-done)
print("NPC flags",({q[x] for k,q in rows for x in ["giver","turn_in"]}|{t["target"] for t in ts if t["type"]=="talk"})-N.keys())
print("field",sum(q['turn_in']==q['giver'] and q['turn_in'] not in ('','job_board_clerk') and Q[k]['kind']!='tutorial' and k!='land_clover_hills' and q['id'] not in ('daily_monster_sweep','daily_big_game') and all(t['type']!='collect' for t in q['tasks']) for k,q in rows))
print("talk only",sum(all(t["type"]=="talk" for t in q["tasks"]) for k,q in rows))
W=files("quest_world")
places=set(W["anywhere"]["places"])|set(W["fiore_v15"]["places"])
for h,folder in [("sites",""),("wild_sites","wild")]:
 for key,s in W[h].items():
  places.update(s.get("places",{}))
  assert (d/"quest_sites"/folder/(key+".nbt")).exists(),key
print("reach flags",{t["target"] for t in ts if t["type"]=="reach"}-places)
print("at flags",{t["at"] for t in ts if "at" in t}-A.keys()-places)
for k,v in A.items():assert v.get("id",k)==k and (d/"structure"/(short(v["structure"])+".nbt")).exists(),k
for p in d.rglob("*.nbt"):
 b=p.read_bytes()
 if b[:2]==b"\x1f\x8b":b=gzip.decompress(b)
 assert b[0]==10,p
print("missions",cnt(t["type"] for t in ts))
refs=[(k,short(x)) for k,s in S.items() for l in ("starter_moves","pool_moves","movement_moves","full_forms") for x in s.get(l,[])]
refs.extend((k,short(x)) for k,s in S.items() for a in s["arsenal"] for x in a.get('moves',[])+a.get('full_moves',[])+[a.get('form'),a.get('full_form')] if x)
print("moves",len(M),len(refs),sum(i not in M for k,i in refs),sum(short(m["school"]) not in S for m in M.values()),len(M.keys()-{i for k,i in refs}))
print("schools",[(k,i) for k,i in refs if i in M and short(M[i]["school"])!=k][:8])
print("bad costs",sum(min(v["cost"],v["cooldown_ticks"],v["damage"])<0 for v in M.values()))
prices=collections.defaultdict(set)
for k,v in P.items():
 if v.get("holder_items","any")!="any":assert short(v["holder_items"]) in S
 for e in v["entries"]:
  i=e["item"]
  prices[json.dumps({k:v for k,v in i.items() if k!="count"},sort_keys=True)].add(e["price"]/i.get("count",1))
print(len(P),sum(len(p["entries"]) for p in P.values()),len(prices),[(k,v) for k,v in prices.items() if len(v)>1])
for b in B.values():
 assert abs(sum(x["chance"] for x in b["prizes"])-100)<1e-6
 assert all(x["chance"]>0 and x.get("count",1)>0 for x in b["prizes"])
print("prizes",sum(len(x["prizes"]) for x in B.values()))
for p in Path("releases/0.9.9.1.beta").glob("*.zip"):
 z=ZipFile(p)
 jar=next(k for k in z.namelist() if "arcaneguilds-neoforge" in k)
 names=ZipFile(BytesIO(z.read(jar))).namelist()
 print(p.name,[n for n in names if n.endswith(("GuildGoals.class","FriendHelp.class","GearBookMixin.class","DragonForms.class"))])
lang=r/"assets/arcaneguilds/lang/en_us.json"
L=json.loads(lang.read_text())
old=re.compile(r'\b(?:Hakobe|Fiore|Magnolia|Crocus|Ice-Make)\b',re.I)
title={k:L.get("move.arcaneguilds."+k,m["title"]) for k,m in M.items()}
print("old",len(L),cnt(x.group() for x in map(old.search,L.values()) if x),cnt(x.group() for x in map(old.search,title.values()) if x))
print("fallback",sum("move.arcaneguilds."+k not in L for k in M))
print("no display",sum(not v.strip() for v in title.values()))
print("same",[(x,n) for x,n in cnt((m["school"],title[k]) for k,m in M.items()).items() if n>1][:8])
print("numbers",[(t.get("count"),t["text"]) for t in ts if "text" in t and t.get("count",1)>1 and re.search(r'\b\d+\b',t["text"]) and str(t["count"]) not in re.findall(r'\b\d+\b',t["text"])][:8])
print("unreached",sorted(M.keys()-{i for k,i in refs})[:20])
def walk(a):
 if isinstance(a,dict):
  yield a
  for v in a.values():yield from walk(v)
 if isinstance(a,list):
  for v in a:yield from walk(v)
loot=list((d/"loot_table").rglob("*.json"))
for p in loot:
 for x in walk(json.loads(p.read_text())):
  if isinstance(x.get("chance"),(float,int)):assert 0<=x["chance"]<=1,p
  if x.get("type")=="minecraft:loot_table" and str(x.get("value")).startswith("arcaneguilds:"):
   assert (d/"loot_table"/(short(x["value"])+".json")).exists(),p
for k in files("magic")["item_finds"]["chests"]:assert (d/"loot_table/item_finds"/(k+".json")).exists()
print("loot",len(loot))
for v in files("magic/raids").values():
 for g in v["schools"]:
  for i in g if isinstance(g,list) else [g]:assert i=="*" or short(i) in S
print("direct literal flags",sorted(set(key for p in j.rglob("*.java") for key in re.findall(r'translatable\("([^"]+)"\s*[,)]',p.read_text()) if "arcaneguilds" in key and key not in L))[:20])
refs2={i for k,i in refs}|{short(i) for v in files("magic/powerups").values() for i in v.get("spells",[])}
forms=set(M)|{short(x["id"]) for s in S.values() for x in s["arsenal"]}
print("other",cnt((bool(m.get("form")),short(m.get("form","")) in forms) for k,m in M.items() if k not in refs2))
def fields(obj):
 for v in walk(obj):
  for key,value in v.items():
   if type(value)==str and key in ("text","title","summary","start","done","name","description","label","hint","message","display"):yield value
hits=cnt([])
def pairs(ls):
 seen=set()
 for k,v in ls:
  if k in seen:hits["duplicate key"]+=1
  seen.add(k)
 return dict(ls)
for p in r.rglob("*.json"):
 try:a=json.loads(p.read_text(),object_pairs_hook=pairs)
 except ValueError:print("parse",p);continue
 hits["json"]+=1
 for x in fields(a):
  hits["fields"]+=1
  if old.search(x):hits[str(p.parent.name)]+=1
for source in [j,Path("tools/wiki"),Path("docs")]:
 texts=[line for p in source.rglob("*") if p.suffix in (".java",".py",".md") and "review" not in p.parts for line in p.read_text().splitlines()]
 print(source,len(texts),sum(bool(old.search(x)) for x in texts))
print(hits)
print("all",len(L),sum(len(x.get("idle",[])) for x in N.values()),sum(len(x)>160 for x in L.values()),len(list(d.rglob("*.nbt"))))
print("longest",max((len(v),k) for k,v in L.items()))
print("keys",re.findall('key\\("([^"]+)", ([^)]+)',(j/"magic/client/ClientEvents.java").read_text()))
print("zero",cnt(short(m['behavior']['type']) for m in M.values() if not m["damage"]))
print("brand",[(k,v) for k,v in L.items() if old.search(v) and not k.startswith("move.")])
print("arc",sum(len(c["quests"]) for c in Q.values() if c["kind"]=="story"))
chapters=set()
for _ in Q: chapters.update(k for k,v in Q.items() if set(v.get("requires",[]))<=chapters)
assert chapters==set(Q)
print("choices",sum({"cache","item_satchel"}<=q["rewards"].keys() for k,q in rows))
print("starters",{k:[x["title"] for x in s["arsenal"] if x["id"] in s.get("start_items",[])] for k,s in S.items() if s.get("start_items")})
print("idle",[(k,x) for k,v in N.items() for x in v.get("idle",[]) if old.search(x)])
print("money paths")
for p in sorted(j.rglob("*.java")):
 lines=[i for i,line in enumerate(p.read_text().splitlines(),1) if re.search(r'\b(?:Jewels\.(?:pay|charge)|Curses\.earn|JewelBank\.(?:give|take)|TradeMoney\.charge)\(',line)]
 if lines:print(p.stem,",".join(map(str,lines)))
print("menu files",sum(1 for p in j.rglob("*.java") if p.stem.endswith(("Hud","Menu","Screen","Panel","Tab"))))
print("cash prices",sorted({s["price"]*pct//100 for s in files("magic")["armour"]["town_sets"] if s["price"] for pct in [15,20,30,35]})[::])
print("long labels",[(k,len(v)) for k,v in L.items() if len(v)>160])
print("gates",[(k,m.get("locked")) for k,m in files("magic/powerups").items() if m["unlock"].get("prestige")!=3])
for fields in ("school element damage cost cooldown_ticks range radius form behavior","school element damage cost cooldown_ticks range radius form behavior cast shape max_targets role damage_type requires_item"):
 groups=collections.defaultdict(list)
 for k,m in M.items():groups[json.dumps([m.get(x) for x in fields.split()],sort_keys=True)].append(k)
 dup=[g for g in groups.values() if len(g)>1]
 print(len(dup),sum(map(len,dup)))
 print(" / ".join(" + ".join(g) for g in dup))
```
