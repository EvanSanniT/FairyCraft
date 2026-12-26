# When a spell hurts

Minecraft lets a creature that was just hurt ignore every weaker hit for half a second. In the playtest of 0.9.7 that made
spells look broken ("tornado shot isn't doing damage"): with other hits landing all the time, 1,199 of 1,426 damaging spells
did nothing.

- **Monsters and dummies:** every spell counts by itself. Only the same spell of the same mage waits for its own last hit,
  so spells of many hits keep their strength (`Casting.clearOtherHits`).
- **Another player:** one mage's own hits, and those of their spirits, still share the half second. Every duel was balanced
  with it; without it Slayers stopped beating the element they eat. Hits of anybody else never swallow a spell.
- **Memory Copy** copies item spells and dashes too, and says so when a copy can't be cast.

The release playtest checks it for every spell: kind `BUSY` casts into a fight, kind `COPY` has a Memory Make mage throw the
spell back. `:neoforge:runPlaytestServer`, results in `neoforge/build/playtest/playtest/report.tsv`.
