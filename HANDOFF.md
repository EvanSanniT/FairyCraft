# Handoff: content review fixes (`guilds/content-review-fixes`)

Evan asked on Dec 28 2026 for every fix in the "FairyCraft content review" (12 ranked content problems), with free rein to
add rewards. His limits: Lost Magic stays very rare; dungeons and regions need things to do outside the story; quest givers
should stand in more places. He wants pictures before anything merges. **Merging waits for his yes.**

- **Last agent:** Claude, Dec 28 2026
- **Done:** everything in [docs/content-review.md](docs/content-review.md).
- **Done too:** power balance (see the doc's Power balance section). Pictures for Evan are in the channel folder.
- **Next:** Evan looks at the pictures and says whether to open a pull request. After merge, run `/fc quest setup` on the
  server so the new givers and landmark chests appear in an existing world.
- **Tests:** this sandbox can't reach maven.architectury.dev or maven.neoforged.net, so Gradle can't run here. CI (`ci.yml`
  runs on `guilds/**`) is the build and JUnit check for every push.
- **How to run:** `./gradlew build`, `./gradlew :neoforge:runGameTestServer`, `python3 tools/art/quest_world/make_sites.py <site>`

---

# Handoff: original names (`magic/original-names`)

Brad asked for this on Dec 26 2026: give the game names and art of its own. Brad reviews every entry and talks to Evan
about it. Brad asked for the pull request on Dec 27. **Merging waits for a yes.**

## Done here
- Items, spells and cosmetics named after characters have new names (ids unchanged, so saves load).
- `School.character` is now `School.style`: a short line about what the magic does. The episode notes are gone.
- README, guidebook, wiki footer and the Arsenal descriptions no longer name characters.
- `OriginalNamesTest` keeps it that way.
- The armour pieces are Guildsworn (Helmet, Chest Piece, Leggings, Boots). Ids are still `fairy_armour_*`.
- New `fox` guild emblem (the Ember Fox), drawn by `tools/art/wardrobe/make_marks.py`. It is the twelfth, and fills the
  picker's last row.
- `tools/art/guild_flags/make_flags.py` puts the eight approved crests into a copy of the Fiore Living jar: models,
  names, recipes and the banner colour a plain flag falls back to. Flag ids don't change. The bundled jar is untouched.
- Exceeds are Exstallians and Tartaros is the Dark Cube in everything players and staff read. Ids, saves, class names,
  tests and the `/tartaros` commands keep the old words.
- 35 traders have new names (`data/arcaneguilds/trader_names/fiore_traders.json`). `TraderNames` renames the hub map's
  shopkeepers as they load, and `tools/art/fiore_traders/rename_traders.py` puts the names in a copy of the trader mod's
  jar. The bundled jar is untouched.
- Brad's Yes answers from the review page: towns and islands (Fiore is Brightmarch, Magnolia is Rosehaven and so on),
  bosses, crates, some food and fish, and the schools (Fire Dragon, Fire God, Frostforge, Memory Forge, Dark Runes).
  Anima is the Rift and Ethernano is Mana. Only words players read changed: ids, commands and saves are the same.
- `/spawn` now works from the Dark Cube (Brad, Dec 27). The usual rules hold: not within 15 seconds of a fight, a
  1-second warm-up, and the 5-second wait. A place in the run is kept, as when jumping into the void. `/home` and FTB
  teleports still don't work from there (`EdolasSpawn.refusal`, not `spawnRefusal`).
- `/fc quest setup banners` hangs our crests on the hub map's seven guild halls, and `banners undo` puts the old ones
  back (`HallBanners`, `data/arcaneguilds/hub/hall_banners.json`). Nothing runs by itself. The list was made from Brad's
  copy of the hub map; a block that isn't what the list expects is left alone and counted.

## Decided by Brad (Dec 26 and 27 2026)
- Guild halls: new banners on all seven, and no new fronts.
- Spell names stay exactly as they are for now, including the "Ice-Make:" and "Dark Écriture:" openings.
- A No on the review page means no change. So some armour and food still carry old town names on purpose, such as
  Magnolia Strawberry Cake and Crocus Royal Guard Armour. Don't tidy them up.
- The main world is called "the main world" or `/spawn`, not a new name.
- The Exstallians keep their own names (Happy, Carla and so on) and looks for now. Edolas stays. The quest stories stay.
- The name FairyCraft stays. All eight guild flags are approved.
- The hub's south guild hall becomes The Ember Fox Hall. Its signs are in the hub map, not in this repository.
- Traders get new names and keep today's skins. Happy, Carla and Panther Lily keep their names.

## Waiting for Brad
- Evan's yes before anyone runs `/fc quest setup banners` on the live server.
- One redrawn coat, and what to do with the other 14 cosmetic looks. No cosmetic art has been changed in the game.
- `AGENTS.md` rule 5 and `CLAUDE.md` still say canon names only. They change once Evan agrees.
- The other entries still open on the review list: hub signs and builds, public wording, credits, listings and old
  releases. None are changed.

## Next
- Look at the flag jar and the trader jar in a client: they load on the test server, but nobody has seen them in the game.
- Release the trader jar together with the mod: `pack/bundled/fiorecast-1.8.3.jar` still has the old names.
- Release the flag jar only with a yes: it replaces `pack/bundled/fioreliving-1.21.1-1.2.0.jar` and needs a version number.
