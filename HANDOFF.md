# Handoff: original names (`magic/original-names`)

Brad asked for this on Dec 26 2026: replace names and art that come from the series with our own. Brad reviews every
entry and talks to Evan about it. **Don't push this branch or open a pull request until Brad says so.**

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

## Decided by Brad (Dec 26 2026)
- The name FairyCraft stays. All eight guild flags are approved.
- The hub's south guild hall becomes The Ember Fox Hall. Its crest and signs are in the hub map, not in this repository.
- Traders keep their build and kind of gear, but get a new face, hair, colours and name. A second set is drawn.

## Waiting for Brad
- The second set of traders, one coat, and what to do with the other 14 cosmetic looks. No trader or cosmetic art has
  been changed in the game.
- `AGENTS.md` rule 5 and `CLAUDE.md` still say canon names only. They change once Evan agrees.
- Trader names in code (`WeaponsMarket.KEEPER`, the `keeper` in `jewel_shops/yukino.json`) match placed shopkeepers by
  name, so they have to change together with the hub.
- Everything else (places, story, magic, shared words) is on Brad's review list and not renamed yet.

## Next
- Look at the flag jar in a client: it loads on the test server, but nobody has seen the flags in the game yet.
- Release the flag jar only with a yes: it replaces `pack/bundled/fioreliving-1.21.1-1.2.0.jar` and needs a version number.
