# Setting up voting

Players type `/vote`, click a site and vote with their Minecraft name. Each vote gives a Vote Key, locked to them. Seven days in a row also gives 6 Galuna Moon fragments, and fourteen gives 6 Cosmetic fragments.

FairyCraft counts the votes and gives the rewards. A small server mod, [Modded Votifier](https://www.curseforge.com/minecraft/mc-mods/modded-votifier), receives them from the sites. It hasn't been tried with our pack yet.

## 1. Install the listener

1. Download Modded Votifier for Minecraft 1.21.1, the **NeoForge** file (1.0.3 when this was written), and put it in the **server's** `mods` folder. It is server only: players don't need it, so it doesn't go in `pack/mods.json`.
2. Start the server once. It writes `config/votifier/config.json`.
3. In that file, set the commands to exactly this, then restart:

   ```json
   "commands": ["crate vote {player}"]
   ```

4. Open the vote port (8192 unless you change it) at your host. Some hosts only give extra ports on request. [Apex](https://apexminecrafthosting.com/guides/minecraft/plugins/nuvotifier-rewards-plugin/) advises picking a random 4-digit port and going up by 2 or 3 until one works. If none does, open a ticket and ask for a second TCP port for votes.

## 2. Sign up on the vote sites

Register the server on each site you want. Each asks for the server's address, the vote port, and either the **token** from `config/votifier/config.json` or the **public key** in `config/votifier/public.pem`. Use the token where the site takes one. Never post either of them in public: somebody who has them can send made-up votes.

[Minecraft-MP](https://minecraft-mp.com/votifier/) is a good first one: it takes the port and public key, and its "Test Vote" button sends a vote without anybody voting. Add others once that works. The lists check that a server is online, so sign up when players can join.

Read each site's own rules on rewarding votes first.

## 3. Tell FairyCraft the sites

Edit `config/arcaneguilds-votes.json`, which the server writes on its first start:

```json
{
  "sites": [
    {"name": "Example Site", "url": "https://example.com/vote/12345"},
    {"name": "Another Site", "url": "https://example.org/server/abc/vote", "service": "example.org"}
  ]
}
```

`service` is optional. It is what the site calls itself in its votes, and only matters with a listener that passes it on. Then run `/crate reload`, which also says if something is wrong. Voting stays closed while the list is empty.

## 4. Test it

Type `crate vote <your name>` in the **server console**. You should get a key and a thank-you in chat. Then vote for real once on each site. When a vote doesn't count, the server log says why.

## How votes are counted

- A day runs from midnight to midnight UTC.
- Modded Votifier doesn't tell us which site a vote came from. So a player's votes count up to the number of sites in the list each day.
- With a listener that names the site, use `crate vote <player> <site>`. Then each site counts once a day, and `/vote` ticks off the ones that are done.
- Modded Votifier keeps votes for players who are offline and hands them all over when they join. They all count for that day, so someone who votes for several days without joining loses the extra ones and their streak doesn't grow. Join each day you vote.
- Only the console can run `crate vote`. Operators, command blocks and datapacks can't. To give a key by hand, use `/crate key`.
