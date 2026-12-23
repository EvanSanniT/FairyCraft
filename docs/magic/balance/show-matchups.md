# Who beats whom, as in the show

Evan (Dec 23): matchups should go the way they make sense, so Script Magic should lose to Demon and not the other way round, and the same goes for every school.

Each school below gets a small edge over the other in player fights: `show_edges` in `balance.json` makes the winner deal that much more and take that much less. Quests and monsters never see it. The Slayers' edges over their own element are separate (`slayer_edges`) and stay in front.

The rates are the winner's, in bot fights at even level: Level 1, 50 and 100 at each prestige.

The numbers below are from before spells got shorter waits with progress; see [cooldown-growth.md](cooldown-growth.md) for what changed after.

## Fights from the show

| Winner | Loser | Why | Before Prestige I | Prestige I | Prestige III |
| --- | --- | --- | --- | --- | --- |
| Animal Soul | Arc of Embodiment | Lisanna, Freed and Bickslow beat Rustyrose | 54, 55, 50 | 58, 71, 70 | 57, 56, 63 |
| Beast | Earth | Elfman beat Sol | 60, 67, 59 | 59, 60, 55 | 59, 58, 55 |
| Celestial Spirit | Seith Magic | Lucy and Loke beat Bickslow | 60, 52, 59 | 72, 70, 65 | 69, 56, 57 |
| Crash | Gravity Sword | Gildarts beat Bluenote, who fought with gravity | 73, 74, 74 | 44, 54, 58 | 54, 60, 66 |
| Demon | Script Magic | Mirajane beat Freed | 56, 67, 52 | 60, 58, 66 | 60, 60, 65 |
| Fire Dragon Slayer | Heavenly Body | Natsu beat Jellal at the Tower of Heaven | 70, 71, 78 | 59, 37, 38 | 58, 58, 63 |
| Fire Dragon Slayer | Iron Dragon Slayer | Natsu beat Gajeel | 50, 62, 67 | 70, 77, 75 | 54, 55, 48 |
| Gravity Sword | Celestial Spirit | Kagura beat Yukino | 61, 58, 50 | 69, 58, 68 | 71, 64, 70 |
| Ice Make | Arc of Time | Gray beat Ultear | 57, 62, 67 | 62, 60, 56 | 57, 66, 58 |
| Ice Make | High Speed | Gray and Lyon beat Racer | 72, 70, 68 | 55, 56, 52 | 65, 70, 71 |
| Ice Make | Memory Make | Gray beat Rufus | 54, 66, 64 | 56, 59, 59 | 53, 69, 56 |
| Ice Make | Water | Gray beat Juvia | 56, 60, 65 | 59, 64, 64 | 60, 62, 66 |
| Iron Dragon Slayer | High Speed | Gajeel beat Jet | 63, 60, 81 | 68, 66, 66 | 61, 68, 66 |
| Iron Dragon Slayer | Solid Script | Gajeel beat Levy | 47, 63, 71 | 58, 76, 77 | 52, 75, 71 |
| Lightning Dragon Slayer | Earth | Laxus beat Jura | 67, 70, 73 | 57, 53, 64 | 46, 50, 54 |
| Script Magic | Arc of Embodiment | Lisanna, Freed and Bickslow beat Rustyrose | 60, 53, 63 | 58, 65, 70 | 57, 62, 68 |
| Script Magic | Beast | Freed beat Elfman | 68, 61, 58 | 54, 53, 64 | 58, 61, 63 |
| Solid Script | Script Magic | Levy rewrote Freed's runes | 68, 62, 68 | 73, 53, 66 | 69, 57, 57 |
| Sword Magic | Gravity Sword | Erza beat Kagura | 68, 67, 66 | 47, 55, 69 | 53, 64, 58 |
| Sword Magic | Wind | Erza beat Aria | 57, 56, 52 | 68, 59, 58 | 67, 62, 60 |
| Water | Sensory Link | Juvia beat Meredy | 66, 58, 59 | 62, 59, 57 | 62, 62, 57 |

## Common sense, where the show has no clear fight

| Winner | Loser | Why | Before Prestige I | Prestige I | Prestige III |
| --- | --- | --- | --- | --- | --- |
| Earth | Lightning | Earth grounds lightning | 54, 62, 65 | 66, 64, 66 | 52, 56, 68 |
| Fire | Ice Make | Fire melts ice | 60, 67, 60 | 58, 61, 60 | 57, 58, 62 |
| Iron Dragon Slayer | Celestial Spirit | Evan: Titan and Slayers clearly beat spirits | 47, 56, 67 | 43, 54, 55 | 41, 60, 64 |
| Lightning | Water | Water conducts lightning | 54, 63, 60 | 55, 72, 60 | 48, 62, 63 |
| Lightning God Slayer | Celestial Spirit | Evan: Titan and Slayers clearly beat spirits | 54, 60, 67 | 42, 62, 53 | 42, 73, 64 |
| Titan | Celestial Spirit | Evan: Titan and Slayers clearly beat spirits | 56, 66, 67 | 61, 67, 66 | 57, 68, 72 |
| Water | Fire | Water puts out fire | 72, 59, 62 | 56, 55, 66 | 64, 55, 63 |

Teleport, Guns, Edolas Staves and Poison Dragon have no entry: Claude found no clear win for them against another school in the game. Add a line to `show_edges` when there is one.

Still the wrong way round: Heavenly Body beats Fire Dragon at Prestige I (its Astral Body form is new there), and Gravity Sword edges out Crash and Sword Magic at Level 1, Prestige I. Celestial Spirit still beats Iron Dragon and Lightning God at Level 1 from Prestige I.

## Fair at every level

Some schools' spells grow faster than others, so one dial per school could not be right at Level 1 and at Level 100. `pvp_dials_high_level` (and `pvp_dials_high_level_prestige` from Prestige III) moves a school's or a form's dial between Level 50 and Level 100.

Lopsided pairs out of 703 (one side wins 75% or more), 120 duels a pair:

| | Level 1 | Level 50 | Level 100 |
| --- | --- | --- | --- |
| Before Prestige I | 23 | 16 | 19 |
| Prestige I | 13 | 19 | 13 |
| Prestige III | 9 | 27 | 15 |

Average win rate of each school over all the others, in %:

| School | L1 P0 | L50 P0 | L100 P0 | L1 P1 | L50 P1 | L100 P1 | L1 P3 | L50 P3 | L100 P3 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Animal Soul | 45 | 46 | 40 | 47 | 50 | 53 | 53 | 47 | 48 |
| Arc of Embodiment | 53 | 50 | 50 | 47 | 43 | 45 | 51 | 46 | 48 |
| Arc of Time | 53 | 49 | 49 | 48 | 43 | 45 | 53 | 46 | 46 |
| Beast | 40 | 46 | 42 | 45 | 57 | 50 | 43 | 51 | 48 |
| Card Magic | 50 | 49 | 52 | 46 | 44 | 44 | 52 | 43 | 46 |
| Celestial Spirit | 47 | 42 | 44 | 55 | 51 | 53 | 54 | 43 | 45 |
| Crash | 49 | 52 | 51 | 46 | 46 | 45 | 49 | 48 | 49 |
| Demon | 42 | 43 | 38 | 47 | 55 | 58 | 44 | 49 | 46 |
| Earth | 42 | 46 | 46 | 49 | 52 | 49 | 44 | 48 | 49 |
| Edolas Staves | 54 | 48 | 49 | 48 | 43 | 47 | 51 | 46 | 49 |
| Fire | 47 | 50 | 48 | 48 | 48 | 44 | 47 | 46 | 46 |
| Fire Dragon Slayer | 51 | 58 | 55 | 55 | 57 | 53 | 50 | 61 | 56 |
| Fire God Slayer | 56 | 57 | 59 | 51 | 53 | 53 | 47 | 58 | 58 |
| Gravity Sword | 44 | 35 | 38 | 62 | 53 | 56 | 55 | 46 | 48 |
| Guns Magic | 45 | 44 | 49 | 55 | 49 | 49 | 46 | 47 | 45 |
| Heavenly Body | 48 | 49 | 50 | 38 | 47 | 52 | 44 | 50 | 51 |
| High Speed | 38 | 43 | 40 | 49 | 54 | 52 | 48 | 46 | 46 |
| Ice Devil Slayer | 55 | 59 | 59 | 50 | 54 | 51 | 48 | 58 | 54 |
| Ice Make | 49 | 47 | 49 | 47 | 44 | 45 | 47 | 48 | 48 |
| Iron Dragon Slayer | 48 | 55 | 56 | 54 | 61 | 54 | 48 | 59 | 55 |
| Lightning | 49 | 49 | 47 | 49 | 47 | 45 | 46 | 47 | 46 |
| Lightning Dragon Slayer | 55 | 59 | 56 | 52 | 52 | 54 | 47 | 58 | 55 |
| Lightning God Slayer | 49 | 56 | 57 | 52 | 59 | 53 | 50 | 58 | 55 |
| Memory Make | 55 | 49 | 51 | 49 | 43 | 45 | 51 | 46 | 47 |
| Poison Dragon Slayer | 62 | 59 | 60 | 55 | 51 | 55 | 55 | 57 | 57 |
| Script Magic | 49 | 42 | 46 | 41 | 54 | 50 | 44 | 51 | 47 |
| Seith Magic | 52 | 51 | 51 | 48 | 45 | 47 | 52 | 47 | 49 |
| Sensory Link | 52 | 52 | 53 | 44 | 45 | 48 | 54 | 45 | 47 |
| Shadow Dragon Slayer | 50 | 57 | 54 | 53 | 57 | 54 | 53 | 57 | 56 |
| Sky Dragon Slayer | 66 | 58 | 61 | 57 | 49 | 54 | 61 | 54 | 59 |
| Sky God Slayer | 57 | 59 | 59 | 50 | 53 | 53 | 53 | 56 | 57 |
| Solid Script | 57 | 46 | 50 | 53 | 41 | 44 | 56 | 43 | 48 |
| Sword Magic | 50 | 44 | 43 | 52 | 48 | 48 | 48 | 48 | 46 |
| Teleport | 44 | 46 | 44 | 52 | 51 | 50 | 51 | 45 | 48 |
| Titan | 43 | 45 | 45 | 55 | 57 | 57 | 52 | 48 | 47 |
| Water | 53 | 48 | 50 | 50 | 42 | 47 | 52 | 45 | 49 |
| White Dragon Slayer | 56 | 58 | 57 | 52 | 53 | 51 | 50 | 59 | 57 |
| Wind | 46 | 50 | 51 | 46 | 48 | 48 | 49 | 48 | 49 |

`ShowMatchupsTest` and `EvenSchoolsTest` guard both.
