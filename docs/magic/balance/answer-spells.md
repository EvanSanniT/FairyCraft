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
- They borrow existing looks for now.

How often each school beats its Slayer at even level, when it brings these spells (bots, 1,500 duels each):

| Matchup | Before, Level 50 | Level 1 | Level 50 | Level 100 |
| --- | ---: | ---: | ---: | ---: |
| Wind vs Sky Dragon | 3% | 32% | 46% | 49% |
| Wind vs Sky God | 5% | 47% | 58% | 65% |
| Fire vs Fire Dragon | 5% | 46% | 42% | 43% |
| Fire vs Fire God | 5% | 38% | 41% | 42% |
| Lightning vs Lightning Dragon | 2% | 41% | 41% | 48% |
| Lightning vs Lightning God | 0% | 65% | 55% | 61% |
| Ice-Make vs Ice Devil | 4% | 40% | 36% | 33% |
| Script vs Shadow Dragon | 1% | 40% | 32% | 58% |
| Seith vs Shadow Dragon | 1% | 43% | 36% | 43% |

The bots ignore ranks, so the Level 1 column shows the numbers only: a real mage opens these at ranks C to A.

Over all 703 pairs, 17, 25 and 18 are still lopsided (one side wins over 75%) at Levels 1, 50 and 100. The worst are Slayers
of the same element against each other and Demon against the Shadow Dragon Slayer (1%). That 1% is mostly a limit of the bots:
they never transform, and Demon's forms have 27 pool spells a Shadow Dragon can't eat (fire, poison, earth, lightning).
Celestial Spirit against the White Dragon Slayer (about 12%) is similar: bots don't summon spirits, and Lucy Kick, Taurus and
Aquarius already can't be eaten. Neither gets new spells before the playtest.

Data comes from `tools/data/answers_b4.py`; `AnswerSpellsTest` guards the rules.
