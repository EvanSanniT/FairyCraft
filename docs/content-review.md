# Content review fixes (Dec 28 2026)

Evan asked for every fix in the content review, with three limits of his own: Lost Magic stays very rare, dungeons and
regions need things to do outside the story, and quest givers should stand where each story happens. Fighting stays the
heart of every quest. This page lists what changed and where it lives.

## Rewards
- Repeat jobs no longer out-earn the story. The job board and dailies pay half their listed Jewel, and every repeatable
  job's Jewel now falls off like its XP when the mage is far above its rating (`QuestRating.repeatJewel`). Before, the
  job board alone paid about 398,000 J a day.
- A repeatable job's materials (`items`) come on every clear, so daily work feeds the armour upgrade grind.

## Quest givers where the story happens
Eight new people stand at their story's landmark and take over the quests that happen there (`sites_more.PEOPLE`,
`quest_npcs/*.json`): the Shadow Shore Lookout (the Cube's shadow), the Canyon Surveyor (the First Face), the Labyrinth
Gatekeeper, the Gate Scholar (the Eclipse Gate), the Nirvana Survivor, the Airship Deserter (Elderleaf), the Keeper of the
Eternal Flame (Emberhearth) and the Ogre Hall Bookkeeper (Twilight Ogre). The lost Exstallian scout now gives the end of
the Edolas story. Run `/fc quest setup` once: standing landmarks get their new people without being rebuilt.

## Things to do outside the story
- **Find chests at every landmark.** All 30 story landmarks, and their copies in the wild, have a chest that waits for
  each player (`finds/landmark`): lacrima, upgrade materials, a chance of a cache, satchel, key pieces or a treasure map.
- **Wild Contracts** (`quests/wild_contracts.json`): 15 daily fights from rating 100 to 580, each given by someone who
  lives at a landmark and fought there, each with a named boss, upgrade materials on every clear and a title on the
  first.
- **Job board** bands now run to rating 560, the **weeklies** to 560, and the **dailies** are a pool of ten with four up
  each day. All of the new ones are fights.
- **Danger with distance** (`WildDanger`): past 1,200 blocks wild mobs get tougher, up to 2.4x health and 1.7x damage at
  6,000 blocks, and past 2,000 some are Elders (+60% health, +25% damage, 3x XP).
- **Mob drops** (`tools/data/mob_drops.py`): every mob has a chance of the upgrade material that fits it, a rarer core,
  and the big ones a rare key piece. Edolas creatures have drop tables at last.
- **Spell scrolls**: sneak and read three scrolls of another magic to turn them into one of your own
  (`SpellScrollItem.attune`). Stronghold and ancient-city chests give satchels more often; the wild dungeon vault gives
  fewer diamonds and more materials.
- **The Spirit World**: a Celestial Spirit mage can bring their party in as guests.

## Quests
- Big "land 70 spells" story beats are now fights against named foes with story looks.
- Side-arc and Hidden Paths bosses are the pack's own beasts and mages instead of vanilla mobs.
- Each Hidden Paths person has their own lines, an extra step and a title.
- Rating walls inside chapters are gone (the giver still warns), the Elderleaf placeholder line is written, every story
  arc gives a title, and the Edolas story opens as a return trip.
- Scene and find steps are documented in `docs/magic/quest-format.md`.

## Lost Magic
Still exactly as rare: teacher and shrine spawn chances are unchanged. Dragon hunts now count the pack's own mobs as well
as Minecraft's (`tags/entity_type/hunt_*.json`), and each tome has its own trial instead of four copies of one.

## Power balance (Dec 28)
`EvenSchoolsTest` fights every school against every other at Level 50 (600 fights a pair) and prints each school's
average into the CI log (`EVEN_SCHOOLS_ROW`). Before this pass nine school-and-prestige rows sat below 42%; after it, five.

- **Raised:** Teleport (+7%), Requip/Sword Magic (+6%), Memory-Make (+4%), Ice Devil Slayer (+5%), Shadow Dragon Slayer
  and Sky Dragon Slayer (+3%) on attack damage, rounded to 0.5. Teleport went from 40% to 53% at Prestige 0 and Requip from
  48% to 56% at Prestige III.
- **Kept inside their power bands:** 33 moves that the raise pushed past their tier's band (`balance.json`) stayed at
  their old damage.
- **Tried and taken back:** Lightning +5% let it draw level with the Lightning Dragon Slayer, which must win; Wind +6% fed
  the Sky God Slayer until Wind had under a 20% chance; High Speed +4% drew level with the Iron Dragon Slayer, which wins
  in the show; Celestial Spirit -4% dropped it below its floor against Titan. Those four stay as they were. Wind,
  High Speed and Lightning sit at 39–41% at some prestiges, inside the allowed 36–63%.
- Every balance rule test passes (EvenSchools, AnswerSpells, FairFights, ShowMatchups, the band tests).

## Left as they were, on purpose
- The Dark Cube stays Prestige IV (Brad, Dec 26).
- Town armour stays on sale beside its boss-reward copy: it is the armour ladder, not a leak.
- Show names still on the review list (Battle of Fairy Tail, Loke, Eisenwald and so on) wait for Brad's review.
- No spells were deleted: only 50 groups of moves are true copies, and saves and forms depend on the rest.
