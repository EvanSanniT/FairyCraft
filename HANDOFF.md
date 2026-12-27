# Handoff: original names (`magic/original-names`)

Brad asked for this on Dec 26 2026: replace names and art that come from the series with our own. Brad reviews every
entry and talks to Evan about it. **Don't push this branch or open a pull request until Brad says so.**

## Done here
- Items, spells and cosmetics named after characters have new names (ids unchanged, so saves load).
- `School.character` is now `School.style`: a short line about what the magic does. The episode notes are gone.
- README, guidebook, wiki footer and the Arsenal descriptions no longer name characters.
- `OriginalNamesTest` keeps it that way.

## Waiting for Brad
- New looks for the traders, the guild flags and the 15 cosmetics. No jar and no cosmetic art has been changed.
- `AGENTS.md` rule 5 and `CLAUDE.md` still say canon names only. They change once Evan agrees.
- Trader names in code (`WeaponsMarket.KEEPER`, the `keeper` in `jewel_shops/yukino.json`) match placed shopkeepers by
  name, so they have to change together with the hub.

## Next
- Everything else (places, story, magic, shared words) is on Brad's review list and not renamed yet.
