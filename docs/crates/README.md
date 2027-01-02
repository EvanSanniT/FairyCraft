# Crates: how they work and how to run them

![The crates in game](in-game.png)

The plan, with the reasons, is in [DESIGN.md](DESIGN.md). This page is about what is in the mod.

## Setting up a crate

1. As an operator: `/crate give <player> <crate>` with `vote`, `harvest`, `rare`, `epic`, `legendary` or `cosmetic`. All six are also in the FairyCraft creative tab.
2. Place it. It turns its front to you. The Cosmetic Trunk is one and a half blocks tall, and prizes float up to three blocks over the ground, so leave air above it.
3. To try it: `/crate key <player> <crate>`, then right-click the crate and press **Use a key**. **Open 3** opens it three times at once, for three keys.

For a podium under it, `/crate podium <player> <crate>` gives the one in that crate's design (also in the creative tab). Place the podium first, then the crate on top, both facing the same way.

Players can't place or break crates and podiums, and neither can explosions, pistons, the Wither or the dragon. To take one away, break it as an operator in creative.

## How players get keys

| Crate | Fragments from | Whole keys from |
|---|---|---|
| Vote Crate | | Each vote. Setup: [VOTING.md](VOTING.md) |
| Harvest Festival Crate | | Winning a game at a town festival, once a week |
| Moonfall Chest | Monsters 1.5%, `/bounty` 6, each treasure map 1, voting 7 days in a row 6 | Prizes in other crates |
| Grand Magic Games Chest | Mini-bosses 20%, bosses 50%, fighting in the Cup 6 a week | |
| Dragon's Hoard | Bosses 10%, the Underworld King 3 a week | Winning the Cup |
| Cosmetic Trunk | Monsters 0.25%, mini-bosses 5%, bosses 10%, a party's first Dark Cube run 6 a week, voting 14 days in a row 6 | |

Twelve fragments make a key: hold them and right-click. Drops follow the satchels' rules, so farmed mobs pay less and less. The numbers are in `CrateRules.drop`.

## Changing the prizes

Each crate reads `data/arcaneguilds/crates/<crate>.json`, and a datapack can replace it. `/crate reload` reads the files again.

```json
{
  "prizes": [
    {"item": "jewel", "count": 15000, "chance": 20, "rarity": "common"},
    {"item": "minecraft:diamond", "count": 3, "chance": 80, "rarity": "uncommon"}
  ]
}
```

- The chances must add up to 100. A file with a mistake keeps its crate shut, takes no keys, and the server log says what is wrong.
- `look` instead of `item` gives a show piece. A look the player owns drops out and the rest share its chance. A crate of only looks needs `complete_jewel`, paid for a key once they own them all.
- `or_jewel` is paid instead when the item's mod isn't installed.
- The page a player sees shows the numbers the server rolls with: each prize's chance, and a bar with what each rarity adds up to.
- Every opening takes exactly one key. **Open 3** takes three and rolls three times with the same chances; with fewer than three keys it takes none. A look won by the first roll is out of the next. Sneaking shows all the prizes at once.

## Pets

- **To try them:** `/pet give <player> all`, then `/pet` or the Pets part of the My Look page (K menu). Pets are not items, so they are not in the creative tab.
- **A bad name:** `/staff names pet <player> clear` removes it, `block` also stops new ones, `allow` lifts that.
- A pet is not an entity. The server only says whose pet is out; each player's game walks and draws it. So a pet can't be hit, block an arrow, set off a pressure plate or slow the server down, and two players may see it stand a little differently.

## Where things are

| What | Where |
|---|---|
| Rules and sums, no game needed | `crate/CrateRules`, tested by `CrateRulesTest` |
| Keys, opening, claim list, rewards | `crate/Crates` |
| Saved data (`arcaneguilds_crates`): what waits, the log, weekly rewards | `crate/CrateData` |
| Votes: counting, `/vote`, the site list | `crate/VoteRules`, `Votes`, `VoteSites` |
| Pets: who has which, names, hiding | `pet/PetRules`, `PetData`, `Pets`, `PetCommands`; tests `PetRulesTest`, `PetTests` |
| Pets: walking, animations, particles | `magic/client/PetFx`, `PetPose`; models `tools/art/crates/MakePets.java`; pictures `FC_BENCH_PETS=1` |
| Drawing and the opening | `magic/client/CrateRenderer`, `CrateFx`, `PrizeArt` |
| The prize page | `crate/client/CrateScreen` |
| Models and icons | `java -Djava.awt.headless=true tools/art/crates/MakeCrates.java` |
| Game tests | `CrateTests`, `VoteTests` |
| Pictures | `FC_BENCH_CRATES=1 ./gradlew :neoforge:runBenchClient` |

The server picks the prize, takes the key and hands the prize over before anything is shown. Skipping the show, lag or logging out can't lose or repeat a prize.
