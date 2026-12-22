# Writing your own quests with FTB Quests (step 4.11)

FairyCraft's own quest engine runs the story, the daily contracts and the world events. FTB Quests is in the pack so
staff (Evan, Brad) can hand-write extra side quests in game, with FairyCraft tasks and rewards. Open the FTB Quests
book, turn on edit mode (op only), and build chapters and quests in its editor. FTB saves them in
`config/ftbquests/quests/` on the server; copy that folder into the repo (or the server pack) to keep them.

## FairyCraft tasks: use an **Advancement** task

FairyCraft grants these hidden advancements by itself (they never show a toast or appear in the advancement screen):

| Advancement | Done when |
|---|---|
| `arcaneguilds:quests/cast/<school>` | the player lands a spell of that school (e.g. `cast/fire_dragon_slayer`, `cast/ice_make`) |
| `arcaneguilds:quests/quest_boss` | the player (or a party mate sharing the quest) defeats a FairyCraft quest boss |
| `arcaneguilds:quests/rank_d` ... `rank_s` | the player reaches that mage rank (D, C, B, A, S) |
| `arcaneguilds:quests/prestige_1` ... `prestige_5` | the player reaches that prestige |

School ids are the file names in `data/arcaneguilds/magic/schools/`.

## FairyCraft rewards: use a **Command** reward

Tick "Elevate permissions" on the reward, and use `{p}` for the player:

| Command | Gives |
|---|---|
| `/fc reward {p} xp 5000` | FairyCraft XP |
| `/fc reward {p} jewel 50000` | Jewel |
| `/fc reward {p} scroll pool` | a random older scroll of the player's school (or a move id, e.g. `scroll fire_dragons_claw`) |
| `/fc reward {p} cache rare` | an Armour Cache of that rarity (common, uncommon, rare, epic, legendary) |
| `/fc reward {p} satchel epic` | a Magic Item Satchel of that rarity |

Keep FTB rewards in line with ours: a quest pays 50,000 to 100,000 Jewel, where 100 J is worth 1 US dollar. A daily contract pays 60,000 (new mage) to 90,000 (Prestige V), plus 10,000 with a stolen lacrima.

## World events (staff)

`/fc event start [kind]`, `/fc event status`, `/fc event stop`. Kinds: dragon_sighting, dark_guild_raid,
lacrima_meteor, rune_knight_call, monster_stampede, edolas_rift. On a dedicated server they also start by themselves
every 3 to 4 hours.
