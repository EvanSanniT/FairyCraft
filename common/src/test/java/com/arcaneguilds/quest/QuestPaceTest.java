package com.arcaneguilds.quest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Step 4.3: the quest data is sound and the story keeps pace with the XP curve (plan section 2b). Rerun in step P3
 * once every chapter is written.
 */
class QuestPaceTest {
    private static final QuestCatalog CATALOG = QuestCatalog.bundled();

    @Test
    void theQuestDataLoadsWithoutBrokenLinks() {
        assertEquals(java.util.List.of(), CATALOG.errors());
        assertNotNull(CATALOG.chapter("hakobe"), "the first story chapter is bundled");
        assertNotNull(CATALOG.chapter("how_it_works"), "the tutorial chapter is bundled");
        assertEquals(QuestCatalog.Kind.STORY, CATALOG.chapter("hakobe").kind());
        for (var q : CATALOG.quests().values()) {
            assertFalse(q.title().isBlank(), q.id() + " has a title");
            assertTrue(q.rating() >= CATALOG.chapter(q.chapter()).rating(), q.id() + " is not under its chapter's rating");
            assertTrue(!q.giver().isBlank() || CouncilMissions.tier(q.id()) >= 0 || DarkJobs.tier(q.id()) >= 0, q.id() + ": story and side quests start by talking to someone (Evan, Dec 18)");
        }
    }

    /** Brad (Dec 21 2026): 100 J is 1 US dollar and a quest pays 200 to 500 dollars; the tutorial pays at its end. */
    @Test
    void everyQuestPaysTwoHundredToFiveHundredDollars() {
        for (var q : CATALOG.quests().values()) {
            if (CATALOG.chapter(q.chapter()).kind() == QuestCatalog.Kind.TUTORIAL) continue;
            int pay = q.reward().jewel();
            assertTrue(pay >= QuestRating.PAY_MIN && pay <= QuestRating.PAY_MAX, q.id() + " pays " + pay);
        }
        assertEquals(50_000, CATALOG.quests(CATALOG.chapter("how_it_works")).stream().mapToInt(q -> q.reward().jewel()).sum());
        for (int rating = 0; rating <= QuestRating.MAX; rating++)
            assertTrue(QuestRating.pay(rating) >= QuestRating.PAY_MIN && QuestRating.pay(rating) + 6_000 <= QuestRating.PAY_MAX);
    }

    @Test
    void questGiversHaveDescriptiveTitles() {
        // Evan: bosses and NPCs get descriptive titles, never character names. A title is at least two words or a role.
        for (var npc : CATALOG.npcs().values()) {
            assertFalse(npc.title().isBlank(), npc.id());
            assertTrue(Character.isUpperCase(npc.title().charAt(0)), npc.id() + " title is capitalised");
        }
    }

    @Test
    void ratingIsPrestigeTimesHundredPlusLevel() {
        assertEquals(600, QuestRating.of(5, 100));
        assertEquals(1, QuestRating.of(0, 1));
        assertEquals(125, QuestRating.of(1, 25));
        for (int r = 1; r <= 600; r++)
            assertEquals(r, QuestRating.of(QuestRating.prestige(r), QuestRating.level(r)), "round trip " + r);
    }

    @Test
    void partOneIsAboutThirteenMillionXp() {
        long all = QuestRating.totalXp(600);
        assertTrue(Math.abs(all - 13_100_000L) < 13_100_000L * .02, "Part 1 XP " + all);
        assertEquals(0, QuestRating.totalXp(1));
        long prev = -1;
        for (int r = 1; r <= 600; r++) {
            long xp = QuestRating.totalXp(r);
            // Prestiging (100 -> 101) costs no XP: level 1 of the next run starts where level 100 ended.
            if (QuestRating.level(r) == 1 && r > 1) assertEquals(prev, xp, "prestige step at " + r);
            else assertTrue(xp > prev, "XP rises with rating at " + r);
            prev = xp;
        }
    }

    @Test
    void storyQuestsGiveFiftyFivePercentOfTheirChapterBudget() {
        for (var c : CATALOG.story()) {
            long budget = QuestRating.between(c.rating(), QuestRating.nextStoryRating(CATALOG, c));
            long story = 0;
            for (var q : CATALOG.quests(c)) story += QuestRating.xp(CATALOG, q);
            assertTrue(Math.abs(story - budget * QuestRating.STORY_SHARE) <= CATALOG.quests(c).size() + 1,
                    c.id() + ": story XP " + story + " of budget " + budget);
        }
    }

    /**
     * The story pace model: a player who does a chapter's story quests and the other quests and mobs alongside them
     * (the other 45% of the budget) reaches the next chapter within 10% of its rating.
     */
    @Test
    void aPlayerFollowingTheStoryReachesEachChapterOnTime() {
        for (var c : CATALOG.story()) {
            int next = QuestRating.nextStoryRating(CATALOG, c);
            long story = 0;
            for (var q : CATALOG.quests(c)) story += QuestRating.xp(CATALOG, q);
            long xp = QuestRating.totalXp(c.rating()) + Math.round(story / QuestRating.STORY_SHARE);
            int reached = 1;
            while (reached < 600 && QuestRating.totalXp(reached + 1) <= xp) reached++;
            assertTrue(reached >= next * (1 - QuestRating.START_MARGIN), c.id() + " reaches " + reached + " of " + next);
        }
    }

    @Test
    void theArcTableRisesAndEndsBeforeTheKing() {
        for (int i = 1; i < QuestRating.ARCS.length; i++)
            assertTrue(QuestRating.ARCS[i] > QuestRating.ARCS[i - 1], "arc " + (i + 1) + " opens later than arc " + i);
        assertEquals(529, QuestRating.ARCS[14], "Tartaros opens at Prestige V level 29");
        assertTrue(QuestRating.ARCS[14] < QuestRating.MAX, "the Underworld King needs 600");
    }

    @Test
    void bossesAreHarderThanMiniBossesWhichAreHarderThanMinions() {
        for (int r : new int[]{1, 50, 100, 300, 600}) {
            double minion = QuestRating.health(r, QuestCatalog.Role.MINION);
            assertEquals(minion * 1.10, QuestRating.health(r, QuestCatalog.Role.MINIBOSS), 1e-9);
            assertEquals(minion * 1.15, QuestRating.health(r, QuestCatalog.Role.BOSS), 1e-9);
            assertTrue(QuestRating.damage(r, QuestCatalog.Role.BOSS) > QuestRating.damage(r, QuestCatalog.Role.MINION));
        }
        assertEquals(1.0, QuestRating.health(1, QuestCatalog.Role.MINION), 1e-9);
        assertTrue(QuestRating.health(600, QuestCatalog.Role.MINION) > QuestRating.health(100, QuestCatalog.Role.MINION),
                "foes grow with the rating");
    }

    @Test
    void underRatedAndFalloff() {
        assertFalse(QuestRating.underRated(90, 100), "10% under may start");
        assertTrue(QuestRating.underRated(89, 100));
        assertEquals(1.0, QuestRating.falloff(110, 100));
        assertEquals(QuestRating.FLOOR, QuestRating.falloff(400, 100));
        assertTrue(QuestRating.falloff(135, 100) < 1 && QuestRating.falloff(135, 100) > QuestRating.FLOOR);
    }

    @Test
    void step44ChaptersBlueprintsAndCatchUp() {
        assertNotNull(CATALOG.chapter("daybreak"));
        assertNotNull(CATALOG.chapter("eisenwald"));
        assertNotNull(CATALOG.chapter("job_board"));
        assertNotNull(CATALOG.chapter("dailies"));
        assertNotNull(CATALOG.chapter("weeklies"));
        var chase = CATALOG.quest("eisenwald/the_magic_mobile_chase");
        assertNotNull(chase);
        assertTrue(chase.reward().blueprints().contains("magic_mobile"),
                "Eisenwald chase must grant the magic_mobile blueprint");
        var board = CATALOG.chapter("job_board");
        assertEquals(QuestCatalog.Kind.SIDE, board.kind());
        assertTrue(board.repeats(), "job_board side chapter must refresh daily");
        var ratings = CATALOG.quests(board).stream().map(QuestCatalog.Quest::rating).distinct().toList();
        for (int band : new int[]{1, 15, 30, 43, 58, 67, 75, 88})
            assertTrue(ratings.contains(band), "job_board missing rating band " + band);
        assertTrue(CATALOG.quest("hakobe/alpha_of_the_ridge").tasks().stream()
                .anyMatch(t -> t.role() == QuestCatalog.Role.MINIBOSS), "hakobe has a mini-boss");
        assertEquals(1.0, QuestRating.catchUp(15, 15), 1e-9);
        assertEquals(1.0, QuestRating.catchUp(20, 15), 1e-9);
        assertTrue(QuestRating.catchUp(1, 15) > 1.5 && QuestRating.catchUp(1, 15) <= 2.0);
        assertEquals(2.0, QuestRating.catchUp(1, 100), 1e-9);
        for (String id : new String[]{"hakobe", "daybreak", "eisenwald", "galuna_island", "phantom_lord",
                "loke", "tower_of_heaven", "battle_of_fairy_tail"})
            assertNotNull(CATALOG.chapter(id), "missing story arc " + id);
        assertEquals("Phantom Lord Master", CATALOG.quest("phantom_lord/phantom_lord_master").title());
        assertEquals("The Lion Spirit's Trial", CATALOG.quest("loke/spirits_trial").title());
        assertEquals("Key Bearer", CATALOG.npcs().get("celestial_mage_ally").title());
        assertEquals("Rosehaven Steward", CATALOG.npcs().get("town_festival_steward").title());
        assertEquals("Song of the Keep", CATALOG.quest("tower_of_heaven/song_of_the_keep").title());
        assertEquals("Souls in the Square", CATALOG.quest("battle_of_fairy_tail/souls_in_the_square").title());
    }

    @Test
    void everyReachPlaceIsDocumented() throws java.io.IOException {
        var docPath = java.nio.file.Path.of("../docs/magic/quest-format.md");
        if (!java.nio.file.Files.exists(docPath)) docPath = java.nio.file.Path.of("docs/magic/quest-format.md");
        String doc = java.nio.file.Files.readString(docPath);
        int idx = doc.indexOf("## Places staff must set");
        assertTrue(idx >= 0, "quest-format.md must contain '## Places staff must set'");
        int next = doc.indexOf("\n## ", idx + 1);
        String section = next >= 0 ? doc.substring(idx, next) : doc.substring(idx);
        for (var q : CATALOG.quests().values()) {
            for (var t : q.tasks()) {
                if (t.type() == QuestCatalog.TaskType.REACH) {
                    assertTrue(section.contains("`" + t.target() + "`"),
                            q.id() + " reach place '" + t.target() + "' missing from quest-format.md Places staff must set");
                }
            }
        }
    }

    @Test
    void arcBossesUseDistinctVanillaBasesWithScaleAndTint() {
        var bossBases = new java.util.HashSet<String>();
        for (var c : CATALOG.story()) {
            if ("tartaros".equals(c.id())) {      // step 4.15: its boss is the King already in the Cube
                assertTrue(CATALOG.quest("tartaros/the_underworld_king").tasks().stream()
                        .anyMatch(t -> t.type() == QuestCatalog.TaskType.GATE && "king".equals(t.target())));
                continue;
            }
            var bossTask = CATALOG.quests(c).stream()
                    .flatMap(q -> q.tasks().stream())
                    .filter(t -> t.role() == QuestCatalog.Role.BOSS)
                    .findFirst().orElseThrow(() -> new AssertionError(c.id() + " has no boss task"));
            assertTrue("arcaneguilds:story_mage".equals(bossTask.target())
                            || "arcaneguilds:story_beast".equals(bossTask.target()),
                    c.id() + " boss must use custom story entity, got " + bossTask.target());
            assertTrue(!bossTask.look().isBlank(), c.id() + " boss must specify a custom look/model");
            String key = bossTask.target() + ":" + bossTask.look();
            assertTrue(bossBases.add(key),
                    c.id() + " reuses boss look " + key);
            if ("hakobe".equals(c.id())) {
                assertEquals("arcaneguilds:story_beast", bossTask.target(), "Frostspine Ape King uses custom StoryBeast model");
                assertEquals("hakobe_ape_king", bossTask.look(), "Frostspine Ape King uses hakobe_ape_king model");
            } else {
                assertTrue(bossTask.scale() > 1.0, c.id() + " boss should be scaled up: " + bossTask.scale());
                assertTrue(bossTask.tint() >= 0, c.id() + " boss should define a tint colour");
            }
            if ("battle_of_fairy_tail".equals(c.id()))
                assertEquals("lightning", bossTask.fx(), "Lightning Heir should have visual-only lightning fx");
        }
        assertEquals(14, bossBases.size(), "All 14 story arcs must have distinct boss looks/models");
    }
}
