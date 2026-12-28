# Torn map pieces and hidden vaults

Evan's pick (Dec 27): five pieces from different places make one map to a hidden vault that opens once, and players will trade for the last piece.

| Piece | Where | Chance |
|---|---|---|
| 1 | a story boss or a rematch won | 12% |
| 2 | the end of a dungeon | 30% |
| 3 | a lord of the wild | 35% |
| 4 | a finished quest | 3% |
| 5 | a treasure map dug up | 15% |

Using a piece with all five in the bag joins them. The mended map marks a spot 600 to 1,100 blocks away (never near the city), holding it tells the way, and using it there opens the vault.

## The vault
A private round treasury for the finder and their party. Walking up to one of its five chests opens it.

| Chest | Jewel | Also, for the finder | Wakes |
|---|---|---|---|
| 1st | 5,000 | materials | guards |
| 2nd | 8,000 | a Rare Crate key | tougher guards |
| 3rd | 10,000 | an even chance of a Mystery Egg | guards and a golem |
| 4th | 12,000 | a cursed treasure | guards and a bigger golem |
| 5th | 15,000 | two Rare Crate keys | the Keeper of the Vault |
| Keeper beaten | 20,000 | the Key of the Last Vault (a look), or 15,000 more Jewel | |

- Helpers get 40% of the Jewel, and materials.
- Loot is paid when a chest opens, so whoever falls or leaves keeps it. The rest is lost.
- The map is spent when its owner stands in the vault. If no chest was opened, it comes back.
- Half of everyone's health comes back after each fight.
- Vaults are numbered, and opening and emptying one is announced.

## In the code
- `MapPiece` (the pieces and their chances), `VaultMap`, `HiddenVault` (a `Dungeon` without a gate: only the map leads there).
- The room: `tools/art/vault_arena.py`. Its arena file lists the guards' places first and the five chests last.
- Pictures: `tools/art/quest_world/make_vault_map.py`; the key: `WON` in `tools/art/wardrobe/make_show_pieces.py`.

## Checking it
`FC_BENCH_VAULT=1 ./gradlew :neoforge:runBenchClient` takes pictures of the vault. `HiddenVaultTests` joins the pieces and empties a vault.

`./gradlew :neoforge:runFightPlaytestServer -PfightSizes=0` lets bots clear whole vaults. One bot alone, five magics at four ratings (Dec 28): 15 of 20 emptied it, in 85 to 136 seconds. Four of the five losses were the sword bot, which stands in every blow, and everybody opened at least three chests. No person has tried it yet.

![The hidden vault](media/hidden-vault.jpg)
