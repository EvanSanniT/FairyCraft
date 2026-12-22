# Handoff: power balance (B1 to B6)

Evan approved the whole plan on Dec 22 2026 (page: "Power balance plan"). Nothing merges to main without his or Brad's yes.
Delete this file before merging.

Targets: Slayers win about 60% of even fights, other Lost Magic about 53%, no matchup past 75/25. A higher level or better
player must be able to beat a Slayer. No global nerfs. Tanks keep the 25% and pay with lower damage. Dragon Force stays.

- [x] B1 honest duel test: `Fighter`, `SparringSim`, `SparringFighterTest`, `docs/magic/balance/honest-duel-test.md`
- [ ] B2 even out `stat_weights` per school, then `QuestPaceTest`
- [ ] B3 one PvP dial per school in `balance.json`, plus single-spell fixes (after the look PRs 196, 201 to 204 merge)
- [ ] B4 three non-element spells each for Wind, Fire, Lightning, Ice-Make (names go to Evan first)
- [ ] B5 fair `/duel` option, real power on challenges, no PvP rewards for beating someone far weaker
- [ ] B6 ten matchups for Evan and Brad, plus the Prestige III free-stat check

Gradle can't run in the cloud container (Maven hosts blocked), so CI is the build. `FairFightsRulesTest` writes
`common/build/sparring-summary.txt`.
