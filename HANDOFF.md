# Handoff: power balance (B1 to B6)

Evan approved the whole plan on Dec 22 2026 (page: "Power balance plan"). Nothing merges to main without his or Brad's yes.
Delete this file before merging.

Targets: Slayers win about 60% of even fights, other Lost Magic about 53%, no matchup past 75/25. A higher level or better
player must be able to beat a Slayer. No global nerfs. Tanks keep the 25% and pay with lower damage. Dragon Force stays.

- [x] B1 honest duel test: `Fighter`, `SparringSim`, `SparringFighterTest`, `docs/magic/balance/honest-duel-test.md`
- [x] B2 `stat_weights` evened out for 27 schools: `docs/magic/balance/even-schools.md`
- [ ] B3 `pvp_dials` in `balance.json` done. Left, after look PRs 196 and 201 to 204 merge: every damaging Solid Script
      spell is tagged fire (even Water and Oil), so Fire Slayers eat them all; retag to script
- [ ] B4 three non-element spells each for Wind, Fire, Lightning, Ice-Make; Script and Seith have the same problem (names go to Evan first)
- [x] B5 `/duel fair`, real power on challenges, no XP or recorded win against someone far weaker (`FairDuel`, `RealPower`)
- [ ] B6 list and free-stat check written: `docs/magic/balance/playtest-matchups.md`. Evan and Brad still have to play them

Gradle can't run in the cloud container (Maven hosts blocked), so CI is the build. `FairFightsRulesTest` writes
`common/build/sparring-summary.txt`.
