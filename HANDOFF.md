# Handoff: fixes from the Dec 28 review (`build/fix-review-findings`)

Evan asked on Dec 28 to fix the problems a repo review found. **Last agent:** Claude, Dec 28 2026. Merging waits for his yes.

## Done
- README's first line named 0.9.2.2 as the current release; it now says 0.9.8.5, and the Release workflow updates that line too.
- Build and test now runs on pushes to `main`, so main is tested after merges.
- `actions/setup-java` v4 (deprecated) is v5 in every workflow.
- Release playtest: a travel that starts but moves the mage less than half a block is WARN, not PASS.
- `server/README.md`: releases are NeoForge only; the mod table points at `pack/mods.json`.
- Checked, already fixed on main since the Dec 26 playtest: Star Dress now gets its key and star mark in the playtest
  (`SpellPlaytest.readyFor`), Fire Dragon King Mode is locked on purpose (`locked: phase4`), and FAIL rows fail the run.

## Waiting for Evan
- Force encrypted FTP (or SFTP) for the Apex upload: needs to know what Apex offers, or the deploy could break.
- Track FTB Essentials (version on the live server) in `pack/mods.json` and add it to the GameTests.
- Version bump after a release (main still says 0.9.8.5 with 7 PRs on top), off-host backups, release ZIPs out of git.

## Tests
- Sandbox can't reach the Maven hosts; CI on this branch is the build (Dec 28): Build and test passed.
- Release playtest on this branch: 4,781 PASS, 39 WARN, 1 LOCKED (King Mode, on purpose), 0 FAIL. WARNs: Star Dress
  Gemini and Libra spells don't hurt the dummy; 24 schools' travel doesn't move the bot (it presses no keys, so likely
  the test); 15 schools' travel is refused (all Dragon and God Slayers, Crash, Arc of Time, Arc of Embodiment, Memory-Make).
- Server soak test on 0.9.8.5 (with Lithium): passed, ends at 20 TPS, no "Can't keep up". ModernFix and Lithium both
  patch two of the same methods (mixin overwrite warnings); harmless so far.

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
