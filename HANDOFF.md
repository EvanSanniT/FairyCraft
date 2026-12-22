# Handoff: power balance (B1 to B6)

Evan approved the whole plan on Dec 22 2026 (page: "Power balance plan"). Nothing merges to main without his or Brad's yes.
Delete this file before merging.

Targets: Slayers win about 60% of even fights, other Lost Magic about 53%, no matchup past 75/25. A higher level or better
player must be able to beat a Slayer. No global nerfs. Tanks keep the 25% and pay with lower damage. Dragon Force stays.

- [x] B1 honest duel test: `Fighter`, `SparringSim`, `SparringFighterTest`, `docs/magic/balance/honest-duel-test.md`
- [x] B2 `stat_weights` evened out for 27 schools: `docs/magic/balance/even-schools.md`
- [ ] B3 `pvp_dials` in `balance.json` done. Left, after look PRs 196 and 201 to 204 merge: every damaging Solid Script
      spell is tagged fire (even Water and Oil), so Fire Slayers eat them all; retag to script
- [x] B4 18 spells Slayers can't eat (tools/data/answers_b4.py, docs/magic/balance/answer-spells.md). They borrow looks: give them their own after PR 204 merges
- [x] slayer_edges: every Slayer beats its own element (Evan's rule)
- [ ] Retag Solid Script (then re-measure its slayer_edges) (nearly all tagged fire, even Water) after PR 204 merges
- [ ] Playtest Demon (in a form) vs Shadow Dragon Slayer and Celestial Spirit (with spirits) vs White Dragon Slayer: bots use neither, so their 1% and 12% can't be trusted
- [x] B5 `/duel fair`, real power on challenges, no XP or recorded win against someone far weaker (`FairDuel`, `RealPower`)
- [ ] B6 list and free-stat check written: `docs/magic/balance/playtest-matchups.md`. Evan and Brad still have to play them

Gradle can't run in the cloud container (Maven hosts blocked), so CI is the build. `FairFightsRulesTest` writes
`common/build/sparring-summary.txt`.
