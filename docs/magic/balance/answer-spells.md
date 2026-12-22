# Spells a Slayer can't eat (power balance step B4)

A Slayer eats every spell of its own element. Wind, Fire, Lightning, Ice-Make, Script and Seith had only one element, so
their mages could not hurt the matching Slayer. Each now has three pool spells made of stone, wood, sound or a plain kick.
Evan approved the names on Dec 22 2026.

| School | Rank C | Rank B | Rank A |
| --- | --- | --- | --- |
| Wind | Gale Shrapnel | Pressure Drop | Tailwind Kick |
| Fire | Cinder Shrapnel | Smokescreen Kick | Ashfall |
| Lightning | Thunder Drum | Magnet Toss | Static Palm |
| Ice-Make | Bare-Knuckle Rush | Cold Shoulder | Permafrost Stomp |
| Script | Rapier Lunge | Jutsu Shiki: Weight | Winged Dive |
| Seith | Totem Crash | Doll Pile-Up | Splinter Volley |

- They come on top of the usual ladder (`ladder_extra`), so no other spell opens later than before.
- Scrolls: common, deep and temple chests for ranks C, B and A.
- They hit slightly softer than a school's best spells, so they answer a Slayer without replacing the usual loadout.
- Each has its own look (`CasterLookTable`) and shares the sound of an older spell.

How often each school beats its Slayer at even level, when it brings these spells (bots, 1,500 duels each):

| Matchup | Before, Level 50 | Level 1 | Level 50 | Level 100 |
| --- | ---: | ---: | ---: | ---: |
| Wind vs Sky Dragon | 3% | 24% | 39% | 44% |
| Wind vs Sky God | 5% | 29% | 41% | 42% |
| Fire vs Fire Dragon | 5% | 43% | 34% | 35% |
| Fire vs Fire God | 5% | 36% | 38% | 38% |
| Lightning vs Lightning Dragon | 2% | 35% | 36% | 41% |
| Lightning vs Lightning God | 0% | 42% | 27% | 35% |
| Ice-Make vs Ice Devil | 4% | 40% | 36% | 33% |
| Script vs Shadow Dragon | 1% | 27% | 20% | 40% |
| Seith vs Shadow Dragon | 1% | 40% | 31% | 39% |

## A Slayer always has the edge over its own element

Evan's rule (Dec 22 2026): as in the show, a Slayer has the higher win rate against mages of the element it eats. The new spells
had pushed Wind (against Sky God) and Lightning (against Lightning God) past 50%. `fair_fights.slayer_edges` in `balance.json`
gives a Slayer 1 to 12% more damage dealt, and that much less taken, against those schools only. The table includes it, and
`AnswerSpellsTest` checks all such pairs at Levels 1, 50 and 100. A mage 15 levels higher still wins 65 to 88% of the time in the five pairs tried.
Solid Script needs no edge: nearly all of its words used to be tagged fire by mistake, even Water. Now Fire is fire, Water is
water, Thunder is lightning, Shine is light and every other word is script, which no Slayer eats.

The bots ignore ranks, so the Level 1 column shows the numbers only: a real mage opens these at ranks C to A.

Over all 703 pairs, 18, 26 and 16 are still lopsided (one side wins over 75%) at Levels 1, 50 and 100. The worst are Slayers
of the same element against each other and Demon against the Shadow Dragon Slayer (1%). That 1% is mostly a limit of the bots:
they never transform, and Demon's forms have 27 pool spells a Shadow Dragon can't eat (fire, poison, earth, lightning).
Celestial Spirit against the White Dragon Slayer (about 12%) is similar: bots don't summon spirits, and Lucy Kick, Taurus and
Aquarius already can't be eaten. Neither gets new spells before the playtest.

Data comes from `tools/data/answers_b4.py`; `AnswerSpellsTest` guards the rules.
