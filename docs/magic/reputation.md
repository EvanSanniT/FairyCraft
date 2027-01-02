# Reputation, crimes and the Rune Knights

Asked for by Evan on Dec 25 2026. The numbers are Claude's and all sit in `LawRules`. They came down by a fifth on Dec 26 2026 (Evan: "slightly below what we initially had"); bounties and debts from before come down with them when the world loads.

## Reputation
- Every mage and every guild has one. Quests, saving a town and bringing down outlaws raise it, crimes lower it. A member's deeds count for the guild too.
- A mage's goes from Public Enemy to Living Legend. A guild's rank goes from Unknown to Legendary: each step gives its members 2% more XP from quests (not the story) and the guild 4 more chunks of land.
- Shown on the Reputation page (Character page of the mage menu, or any quest board, or `/reputation`), with the top guilds and the most wanted.

## Crimes

| Crime | First time |
| --- | --- |
| Attacking somebody who isn't fighting (the first stray blow is only a warning) | 4,000 J |
| Beating the Rune Knights sent for you | 16,000 J |
| Attacking townspeople (not while their town is attacked; the first blow is a warning) | 25,000 J |
| Being seen at a [dark guild's job](#dark-guilds) | 20,000 J |
| Killing somebody who didn't fight back | 120,000 J |
| Killing an officer of the Magic Council. For somebody wanted it is a crime even in self-defence | 200,000 J |
| Killing a new mage (below level 20, no prestige) | 320,000 J |

- Each repeat adds half the first price again. A day without a crime makes the Council forget one of each kind.
- Never a crime: hitting back within a minute, duels, protected land and PvP zones, hunting somebody with a bounty, or somebody on whom players put 160,000 J or more.
- Stealing from chests is no crime because it can't happen: guild land is locked, and chests on unclaimed land are anybody's.

## Rune Knights
- One to five stars from 20,000, 80,000, 240,000, 600,000 and 1,200,000 J. More stars send more and stronger Knights, up to a squad with a Captain.
- They step out of runes near the outlaw a minute or two after they were last seen, follow through warps, and wait outside the land of the outlaw's guild.
- Never in the city, the Quest Village or the Training Grounds, in quests, boss battles, duels or town events, or on a train. This keeps the hub rule: nobody spawns into a fight.
- Only the outlaw, their party and their guild can fight them.

## Getting rid of a bounty
- Lose to another player: they collect all of it from the outlaw, and it is gone (Evan, Dec 26 2026). Not to somebody of the same guild or party. Pay it on the Reputation page in the city: all of it.
- Lose to the Knights: a fine of 25% and half an hour of peace, but the bounty stays. Dying any other way changes nothing.
- What somebody can't pay is a debt. Whatever they earn goes there until it is settled, first to the player who brought them down and then to the Council, and it shows as a minus on their page.

## Guild Master
- Whoever founds a guild, or gets it with `/guild master <player>`. "Guild Master" stands before the name in chat, in the player list and over the head.
- Coat, Crown and golden aura on My Look, only while they lead (`Wardrobe.MASTER_ONLY`; made by `tools/art/wardrobe/make_show_pieces.py`).
- 5% more spell damage for the Guild Master and guildmates within 24 blocks, never in a duel (`Law.masterBoost`).

## The Magic Council
There is one, and players rise in it (Evan). Its page of missions is [below](#council-missions).
- `/council join`, or talk to the clerk in its hall: no guild (see [one side only](#one-side-only)), level 20 or a prestige, no bounty, debt, remembered crime or bad name. A crime throws you out for three days.
- Trust from missions (3 to 6, 10 for an S-rank one, 2 more without a mistake) and arrests (4 to 12) makes a Recruit into a Rune Knight (15), a Captain (60) and a Council Member (160). The rank shows over the head, in chat and in the player list.
- Officers earn trust for whoever they bring in, on top of the bounty, and hear when somebody gets their first star.
- **The hall** stands a street southeast of the plaza where everybody starts, on the old walled PvP yard (Evan: very close to spawn, and not in front of Fairy Tail). It is the only landmark in the city, 51 x 54 blocks and 73 high. Below is the great hall with the clerk's desk, the archive in the east wing, and the Rune Knights' quarters and cells in the west wing. Stairs in both wings lead to the terrace on the roof and into the rotunda: the assembly, rings of seats under a copper dome with nine seats for the Council. Its furniture is from Brightmarch Living, or plain blocks without that mod. Two bell towers and two round towers stand at the corners. Lights nobody sees keep it bright, so no monster appears in it. `/fc quest setup` builds it in place of the yard and changes the welcome board on the plaza; `/fc quest setup undo council_hall` brings the yard back. On other maps only the clerk is missing: `/council join` works everywhere.

### The nine seats
The nine Council Members with the most Trust sit at the head of the Council (Evan, Dec 26 2026; `CouncilSeats`): the first is the **Chairman**, the other eight are **Councillors**, and those words stand before their names. Over each chair in the rotunda stands a hologram of its owner in their own skin (`SeatHologram`), and an empty shape over a free one. A right-click tells how much Trust the seat takes. Whoever earns more takes it, and chat tells everybody.

![The seats of the Council](media/reputation/seats.jpg)

## One side only
A player is in a guild, in a dark guild or in the Magic Council (Evan). `/guild create`, `/guild dark`, `/guild invite`, `/guild join`, `/guild leave`, `/council join` and `/council leave`; whoever wants to change sides leaves first.

## Guild wars
Both Guild Masters must agree (Evan): `/war declare <guild>`, then `/war accept <guild> <jewel>` within 10 minutes; the buttons fill both in, so nobody agrees to another guild or another sum than they saw. A challenge lapses when its guild gets another Guild Master. One war at a time. Until one guild has 50 kills (Evan, Jan 2 2027), one side claims defeat (`/war surrender`) or both type `/war peace`:
- The two guilds may fight each other everywhere but in safe zones, even where PvP is off. Nothing in it is a crime.
- They may break, build, open chests and set off TNT on each other's land. Everybody else's land, zones, the city and Fiore stay protected, and magic still never changes terrain.
- A guild's land is only open while one of its members is online and for 10 minutes after the last one left, so nobody wakes up to a ruin (Claude's rule). A guild that stays away for 3 days, or disbands, has lost; when both stay away there is no winner and both halves of the pot go back. Time the server is off doesn't count.
- The winner's reputation (or infamy) grows by 100, and 5 for each kill up to 50; the loser loses 50. Only for a war of 15 minutes or more, and once a day against the same guild.
- Pot: each Guild Master puts in 10,000 J or what the challenger named (`/war declare <guild> <jewel>`), taken when the war starts. The winner's Guild Master gets it all; with peace both halves go back.
- The same player falling again within 3 minutes doesn't count (`WarRules.SAME_FOE`).
- What was broken or taken stays so. Code: `guild/Wars` (saved per world), `guild/WarRules` (numbers).

## Council missions
They hang on two quest boards of the Council's own in the great hall, and work like the guilds' requests (Evan, Dec 25 2026): they never run out. `CouncilDeeds` draws who asks, who did it, the relic, the gang, the place and what goes wrong for sixteen kinds of mission; one in three is one of a hundred written stories (Evan, Dec 26 2026) from `CouncilMissions` and `CouncilTales`.

- Two of each rank are up at a time in every strength, each replaced every 90 minutes at a random minute. An officer sees those of their rank and below, in their own strength, one easier and one harder: 6 for a Recruit, up to 24 for a Council Member. Chat tells of new ones in their own strength.
- One in 14 is a **rare mission**: 60% more pay and a better satchel.
- **S-rank missions** go up with the S-rank quests about once an hour and stay for half an hour, for S-Class officers of any rank, three stories for each prestige. They earn the most trust (10, or 12 without a mistake).
- Pay 20,000 to 50,000 J, by strength, length and rank.

They are made of scenes (`QuestScenes`) that stand wherever the officer is in the wild, never in the city or on somebody's land, belong to them and their party, build nothing and go away with them:

| Scene | What you do | What goes wrong |
| --- | --- | --- |
| Clues | Find three glowing traces | |
| Suspects | Hear three people out, sneak and right-click the one the clues fit | Accuse the wrong one |
| Prisoner | Walk them to the wagon, through two ambushes; catch them when they run | They get away |
| Disguise | Take three papers from a dark guild's camp. Guards notice whoever runs, casts or stands in front of them | The alarm |
| Relic | Stand in the circle for 40 seconds, whatever comes | |
| Arrest | Beat people until they give up, then right-click. Some run | |
| Fire | Save five crates in 45 seconds | What burns is lost |

A mistake never fails the mission, it only costs the extra trust. Captains and Council Members get two Rune Knights along for the fights. Only the mission you follow plays its scene.

![The hall of the Magic Council, its missions, and officers at work](media/reputation/council.jpg)

## Dark guilds
A Guild Master can take the guild over to the dark side with `/guild dark` (it asks first). Numbers are in `DarkRules`.
- **It has to be earned** (Evan, Dec 26 2026): the Guild Master is C-Class (level 50) or has a Prestige, has finished 25 quests, and pays 200,000 J of tribute. Both commands list what is still missing. Staff can skip it with `/guild admin dark`.
- **What it is good for:** a job nobody saw pays 25% more, on top of the usual pay.
- The guild shows as `[☠ Name]` and goes by its **infamy** instead of its reputation, which waits until it comes back. The six ranks and what they give are the same, with other names: Dark, Wicked, Feared, Dreaded, Infamous, Terror of Fiore. Good deeds don't count for a dark guild, crimes do.
- Nobody serves both: its members leave the Magic Council and can't join. Officers and members of other dark guilds may fight them without breaking the law.
- **Its quest board only has jobs for villains** (Evan, Dec 25 2026), on a black board of its own: nobody asks a dark guild for help or supplies. The jobs work like other guilds' requests. They never run out (`DarkDeeds` draws the victim, the loot, the place, the enemies and what goes wrong; one in three is one of a hundred written stories from `DarkJobs` and `DarkTales`), and each of the board's places gets a new one every 90 minutes at a random minute. One in 14 is a **rare job**, announced to the guild: 60% more pay and a better satchel. **S-rank jobs** go up with the S-rank quests about once an hour, for S-Class mages, three stories for each prestige.
- Small jobs are there for every dark guild, serious ones from 150 infamy, grand ones from 600; each in a mage's own strength, one easier and one harder. Pay 20,000 to 50,000 J.
- **Jobs don't touch a mage's own reputation.** They raise the guild's infamy: 15, 30 or 60 by size, 120 for an S-rank job, a third less when somebody was seen. Being seen is a crime and puts 20,000 J on the mage's head.
- They use the scenes of the Council's missions from the other side (Rune Knights guard the camp, chase your friend, or come for the loot), and two of their own:

| Scene | What you do | What goes wrong |
| --- | --- | --- |
| Vault | A needle runs along the lock. Right-click while it is in the green, three times; each time the green gets narrower | Three slips wake the guards |
| Smuggling | Pick up the cargo and carry it to the boat past five patrols. They only look at whoever carries it | The alarm |

- **The Black Market Broker** stands in the smugglers' hideout (`/guild market` says where) and trades with dark guilds and mages called Outlaw or worse, never with officers. Forged papers take half a bounty off for a fifth of it, once a day. A false trail keeps the Rune Knights away for 30 minutes (15,000 J for each star). Five stolen goods out of ten, new ones every 6 hours, one of each for everybody.
- **The way back** is a job for the Guild Master alone, without a bounty or debt: a hard one, for the Council, against the guild's old friends. Then the guild is lawful, has its old reputation and can't go dark again for 7 days.

![A dark guild's board, a vault, a smuggler and the Broker](media/reputation/dark.jpg)

## In the code
`com.arcaneguilds.law`: `LawRules` (numbers), `LawData` (saved per world), `Law` (what happens), `Hunters` and `RuneKnight` (the squads), `LawPage` and `client/ReputationScreen` (the page), `client/LawClient` (stars). `Council`, `CouncilRules` (ranks). `Dark`, `DarkRules`, `Broker` (dark guilds). Tests: `LawRulesTest`, `LawTests`, `CouncilMissionsTest`, `CouncilTests`, `DarkRulesTest`, `DarkJobsTest`, `DarkTests`.

![A Rune Knight, a Guild Master, and the page](media/reputation/reputation.jpg)

## Guild levels and weekly goals
Evan, Jan 2 2027.
- Guild XP comes from magic jobs (40 to 80), members' quests (10) and weekly goals (200). Level 2 takes 300, level 5 takes 3,000, level 20 (the highest) 57,000.
- Every second level: +1% XP from quests and +1 chunk of land. Every level: +5% pay from weekly goals. Nothing helps in a fight.
- Goals, Monday to Sunday UTC: 200 monsters, 20 quests, 5 times help at world events, town attacks or wild bosses. That is for up to five members, and grows with every five more.
- Everybody who did a twentieth of a goal is paid one world event's Jewel when it is reached, online or not. The guild gets 40 reputation.
- `/guild goals`, and on the Quest Board. Code: `guild/GuildLevels`, `guild/GuildGoals`.
