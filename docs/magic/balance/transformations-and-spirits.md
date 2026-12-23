# Transformations and spirits in the duel bots (power balance step B7)

Evan asked (Dec 23 2026) whether Demon and Celestial Spirit had been tested. They had, but the bots never transformed or called
a spirit, so both were tested without half of their magic. Now the bots do both (`balance/Allies.java`, `SparringSim`):

- Take Over and Beast mages fight with a drawn soul, and with full forms from Prestige I. A form brings its own spells, damage
  cuts, Mana drain and punches. Script Magic's and Heavenly Body's full forms count too.
- Celestial mages bring one spirit from Prestige I and two from Prestige III. Spirits attack, hold, heal and shelter with the
  numbers in `SpiritCompanions`, and can be sent home.

## What was wrong, and the fix

| Problem | Fix |
| --- | --- |
| A player's spell hit a spirit ten times as hard, as if it were a monster, so one hit sent it home for a minute | Spirits take normal damage (`Power.isNonBossMonster`) |
| Satan Soul's 30% stronger punches did nothing | They work (`Casting.punch`) |
| A transformed punch did about twice the damage of any weapon | 65% against players, never below a bare fist (`form_punch`) |
| Script Magic won 85% at Level 100, Prestige III in its Darkness form | Deals 15% less and takes more, against players (`form_dials`) |
| With spirits that survive, Celestial Spirit became too strong | Spirits deal half damage to players (`spirit_dealt`) and a pair rests twice as long between moves (`spirit_pair_rest`) |
| Shadow Dragon ate nearly all of Demon's spells, White Dragon nearly all of Celestial Spirit's | Five spells had the wrong element: Explosion Punch is fire, Fiend Step and Lucy Punch are physical, Aqua Metria is water, Earth Wave is earth |

Everything except the first two and the elements counts only between players. The numbers are in `balance.json` under `fair_fights`.

## Results of that first pass

Average win rate against all other schools, Level 50, 240 duels a pair:

| School | Before Prestige I | Prestige I | Prestige III |
| --- | ---: | ---: | ---: |
| Demon | 45% | 55% | 48% |
| Celestial Spirit | 42% | 49% | 57% |
| Animal Soul | 47% | 52% | 58% |
| Beast | 52% | 61% | 48% |
| Script Magic | 40% | 56% | 55% |
| Heavenly Body | 48% | 49% | 41% |

Against the Slayer that eats their element, at Levels 1 / 50 / 100:

| Fight | Before Prestige I | Prestige I | Prestige III |
| --- | ---: | ---: | ---: |
| Demon v Shadow Dragon (was about 1%) | 23 / 23 / 29% | 33 / 29 / 42% | 24 / 24 / 34% |
| Celestial Spirit v White Dragon (was about 12%) | 31 / 21 / 29% | 43 / 33 / 28% | 43 / 20 / 5% |

Every Slayer still beats its own element, now checked at Prestige 0 to III. That moved a few `slayer_edges`.

## Closer fights with the toughest schools (Dec 23 2026)

Evan: Titan and the Slayers should obviously beat Celestial Spirit, but the fights should be more even.

| Cause | Fix |
| --- | --- |
| Demon can't get through a tank's protection | Its hits ignore 45% of it, against players only (`tank_pierce`, like Guns' 50%) |
| Spirits kept 54 health at most, however strong their mage was | A spirit has at least 15% of its mage's health (`SpiritCompanions.HEALTH_SHARE`) |
| Titan, Iron Dragon and Lightning God hit far too softly from Prestige III, so Celestial Spirit beat Iron Dragon 90% of the time | From Prestige III they use their own damage dial (`pvp_dials_prestige`) |
| White Dragon's edge decided too much at high levels, where Dragon Force never runs out | It fades to nothing by Level 100, from Prestige III (`slayer_edge_fade`) |

Win rates at Levels 1 / 50 / 100, 300 duels each:

| Fight | Prestige I before | Prestige I now | Prestige III before | Prestige III now |
| --- | ---: | ---: | ---: | ---: |
| Demon v Titan | 19 / 16 / 19% | 32 / 30 / 44% | 23 / 32 / 29% | 32 / 40 / 47% |
| Demon v Iron Dragon | 13 / 11 / 33% | 34 / 31 / 57% | 55 / 47 / 59% | 44 / 41 / 42% |
| Demon v Lightning God | 19 / 19 / 45% | 37 / 35 / 63% | 53 / 50 / 57% | 49 / 40 / 39% |
| Celestial Spirit v Titan | 57 / 51 / 41% | 57 / 51 / 43% | 80 / 77 / 62% | 68 / 55 / 42% |
| Celestial Spirit v Iron Dragon | 55 / 48 / 47% | 55 / 48 / 58% | 95 / 90 / 78% | 65 / 45 / 33% |
| Celestial Spirit v Lightning God | 50 / 37 / 65% | 50 / 37 / 66% | 94 / 86 / 80% | 69 / 46 / 34% |
| Celestial Spirit v White Dragon | 45 / 33 / 28% | 45 / 33 / 35% | 45 / 20 / 5% | 46 / 26 / 29% |

## What is still uneven, or unknown

- Celestial Spirit still beats the three tanks more often than not at Level 1, Prestige III, and Demon beats two of them at
  Level 100, Prestige I.
- 38, 50 and 141 of 703 matchups are lopsided (over 75%) at Level 50 before Prestige I, at Prestige I and at Prestige III.
- Script Magic wins 80% and Demon 69% at Level 100, Prestige I. From Prestige III the Sky Slayers win about 75% and Crash 30%.
- The bots keep their spell distance and punch only when someone gets close. Bots that rushed in to punch won far more with
  nearly every transforming school. Whether real players can do that is a guess, so watch for it in play.
- How often a spirit hits (80%) and how often an area spell catches one (40%) are guesses.
- Spells that come from worn or held items aren't in any bot's loadout.

`SparringFighterTest`, `AnswerSpellsTest`, `Step24Tests` and `Step48Tests` guard this.

## Measuring it yourself

`BALANCE_TABLE="50:1,100:3" ./gradlew :common:test --tests '*BalanceTableTest'` writes every school's average, worst and best
fights at those levels and prestiges (`level:prestige`) to `common/build/balance-table.md`. Each one takes about
20 seconds. It also lists every school's best and worst loadout, the spells that carry it, and whether 15 more levels or an expert
player turn its worst fights.
