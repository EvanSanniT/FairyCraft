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

## Results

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

## What is still uneven, or unknown

- Demon wins only about 10% of the time against Titan, Iron Dragon and Lightning God, the three toughest schools.
- Celestial Spirit wins 5% against White Dragon at Level 100, Prestige III, where Dragon Force is on.
- 35, 46 and 151 of 703 matchups are lopsided (over 75%) at Level 50 before Prestige I, at Prestige I and at Prestige III.
- The bots keep their spell distance and punch only when someone gets close. Bots that rushed in to punch won far more with
  nearly every transforming school. Whether real players can do that is a guess, so watch for it in play.
- How often a spirit hits (80%) and how often an area spell catches one (40%) are guesses.
- Spells that come from worn or held items aren't in any bot's loadout.

`SparringFighterTest`, `AnswerSpellsTest`, `Step24Tests` and `Step48Tests` guard this.
