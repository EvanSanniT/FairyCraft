package com.arcaneguilds.quest;

import com.arcaneguilds.magic.MagicKits;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/** The endless requests of the quest boards. */
class QuestGenTest {
    private static final long START = 29_600_000;

    static QuestCatalog at(long minute) {
        var chapters = new TreeMap<String, com.google.gson.JsonObject>();
        chapters.put(QuestGen.CHAPTER, QuestGen.chapter(minute));
        var npcs = new TreeMap<String, com.google.gson.JsonObject>();
        var errors = new ArrayList<String>();
        MagicKits.readClasspath("data/arcaneguilds/quest_npcs", errors, npcs::put);
        return QuestCatalog.build(chapters, npcs, errors);
    }

    @Test
    void theBoardIsAlwaysFullOfWorkingRequestsAcrossTheBands() {
        var titles = new HashSet<String>();
        var stories = new HashSet<String>();
        for (int i = 0; i < 200; i++) {
            var c = at(START + i * 97L);
            assertEquals(List.of(), c.errors());
            var quests = c.quests(c.chapter(QuestGen.CHAPTER)).stream().filter(q -> QuestGen.sRank(q.id()) < 0 && CouncilMissions.tier(q.id()) < 0 && DarkJobs.tier(q.id()) < 0).toList();
            assertEquals(QuestGen.SLOTS, quests.size());
            for (var q : quests) {
                assertTrue(q.title().contains("'s Request: "), q.title());
                assertFalse(q.tasks().isEmpty(), q.title());
                assertFalse(q.summary().isBlank() || q.doneText().isBlank(), q.title());
                assertTrue(q.reward().jewel() >= QuestRating.PAY_MIN && q.reward().jewel() <= QuestRating.PAY_MAX, "pay of " + q.title());
                assertTrue(q.rating() >= 1 && q.rating() <= QuestRating.MAX);
                assertTrue(q.tasks().stream().allMatch(t -> t.need() > 0), q.title());
                if (q.rating() < 20) assertTrue(q.tasks().stream().noneMatch(t -> t.target().startsWith("land:")), "a new mage isn't sent across the map: " + q.title());
                titles.add(q.title());
                stories.add(q.title().replaceAll(".*Request: ", ""));
            }
            assertTrue(quests.stream().anyMatch(q -> q.rating() < 20) && quests.stream().anyMatch(q -> q.rating() > 500), "something for new and for old mages");
        }
        assertTrue(titles.size() > 800, "hardly ever the same twice: " + titles.size());
        assertTrue(stories.size() > 60, "many different stories: " + stories.size());
    }

    @Test
    void aFewRequestsAreCursedAndSayAndPayForIt() {
        int cursed = 0, all = 0;
        for (long n = START / QuestGen.PERIOD; n < START / QuestGen.PERIOD + 200; n++) for (int slot = 0; slot < QuestGen.SLOTS; slot++) {
            String id = QuestGen.CHAPTER + "/" + QuestGen.id(slot, n);
            var q = QuestGen.request(slot, n);
            boolean is = QuestGen.cursed(id);
            all++;
            assertEquals(is, q.get("summary").getAsString().startsWith("CURSED REQUEST. "), id);
            assertEquals(is, q.get("start").getAsString().contains("cursed: until you hand it in"), id);
            if (!is) continue;
            cursed++;
            assertTrue(q.get("rating").getAsInt() >= 20, "never for somebody new: " + id);
            assertFalse(QuestGen.rare(id), id);
            var work = new ArrayList<Double>();
            for (var e : q.getAsJsonArray("tasks")) {
                var t = e.getAsJsonObject();
                work.add(QuestPay.effort(QuestCatalog.TaskType.of(t.get("type").getAsString()), QuestCatalog.Role.of(t.has("role") ? t.get("role").getAsString() : ""), t.get("count").getAsInt()));
            }
            int plain = QuestPay.jewel(q.get("rating").getAsInt(), QuestPay.effort(work, 1));
            assertTrue(q.getAsJsonObject("rewards").get("jewel").getAsInt() >= Math.min(QuestRating.PAY_MAX, plain * 1.5 - 500), "half as much again: " + id);
        }
        assertTrue(cursed > all / 25 && cursed < all / 10, cursed + " cursed of " + all);
    }

    @Test
    void theBoardHasFreshRequestsForEveryMageAtAnyTime() {
        var bundled = QuestCatalog.bundled();
        var others = new ArrayList<QuestCatalog.Quest>();
        for (String c : List.of("job_board", "dailies")) others.addAll(bundled.quests(bundled.chapter(c)));
        int withoutRare = 0;
        for (int i = 0; i < 400; i++) {
            var c = at(START + i * 97L);
            var up = c.quests(c.chapter(QuestGen.CHAPTER)).stream().filter(q -> QuestGen.sRank(q.id()) < 0 && CouncilMissions.tier(q.id()) < 0 && DarkJobs.tier(q.id()) < 0).toList();
            if (up.stream().noneMatch(q -> QuestGen.rare(q.id()))) withoutRare++;
            var free = new ArrayList<>(others);
            free.addAll(up);
            for (int rating : new int[]{1, 5, 9, 10, 29, 59, 90, 300, 560}) {
                var few = GuildBoard.pick(free, rating);
                var best = Quests.few(free, rating, GuildBoard.papers(rating));
                var asked = few.stream().filter(q -> q.chapter().equals(QuestGen.CHAPTER)).toList();
                assertEquals(GuildBoard.papers(rating), best.size());
                assertTrue(few.containsAll(best) && few.size() <= best.size() + 1, "nothing that suits them goes missing, one more at most");
                assertFalse(asked.isEmpty(), "a fresh request at rating " + rating);
                if (rating == 1) {
                    assertTrue(asked.stream().allMatch(q -> q.rating() < 20), "one that suits a new mage");
                    assertTrue(few.containsAll(others.stream().filter(q -> q.rating() == 1).toList()), "and all the first jobs and dailies");
                }
            }
            assertEquals(5, GuildBoard.pick(others, 1).size(), "without any request the others are up alone");
        }
        assertTrue(withoutRare > 10, "also while no rare one is up: " + withoutRare);
    }

    @Test
    void requestsGoUpOneByOneAtRandomTimes() {
        var changes = new ArrayList<Long>();
        long state = QuestGen.state(START);
        for (long m = START + 1; m < START + 7 * 1440; m++) {
            long now = QuestGen.state(m);
            if (now != state) changes.add(m);
            state = now;
        }
        assertTrue(changes.size() > 7 * 100, "something new over a hundred times a day: " + changes.size() / 7);
        var hours = new TreeSet<Long>();
        long longest = 0;
        for (int i = 1; i < changes.size(); i++) {
            longest = Math.max(longest, changes.get(i) - changes.get(i - 1));
            hours.add(changes.get(i) / 60 % 24);
        }
        assertEquals(24, hours.size(), "at every hour of the day");
        assertTrue(longest < 120, "never two hours without anything new: " + longest);
        for (int s = 0; s < QuestGen.SLOTS; s++)
            for (long n = 1000; n < 1100; n++) assertEquals(n, QuestGen.current(s, QuestGen.posted(s, n)));
    }

    @Test
    void aRequestThatWasTakenOutlivesItsNote() {
        long now = QuestGen.now();
        String old = QuestGen.CHAPTER + "/" + QuestGen.id(4, QuestGen.current(4, now) - 30), coming = QuestGen.CHAPTER + "/" + QuestGen.id(4, QuestGen.current(4, now) + 3);
        var c = QuestCatalog.bundled();
        assertNotNull(c.quest(old));
        assertSame(c.quest(old), c.quest(old));
        assertNull(c.quest(coming), "but nobody sees one before it is up");
        assertNull(c.quest(QuestGen.CHAPTER + "/d20000_3"), "contracts from before are gone");
        assertTrue(QuestGen.old(old) && QuestGen.old(QuestGen.CHAPTER + "/d20000_3") && !QuestGen.old("job_board/band_1_herb_run"));
        var log = new net.minecraft.nbt.CompoundTag();
        var q = c.quest(old);
        assertFalse(Quests.available(log, c, q), "nor can anyone still take it");
        var active = new net.minecraft.nbt.CompoundTag();
        active.putIntArray(old, new int[q.tasks().size()]);
        log.put("active", active);
        assertTrue(c.quests(c.chapter(QuestGen.CHAPTER), log).contains(q), "whoever has it still sees it");
    }

    @Test
    void theBundledCatalogHasFreshRequests() {
        var c = QuestCatalog.bundled();
        assertNotNull(c.chapter(QuestGen.CHAPTER));
        assertEquals(List.of(), c.errors());
    }

    @Test
    void aRareRequestIsAnnouncedByTheReadersOwnGuild() {
        var q = QuestProbe.requests(1).get(0);
        String member = Quests.rareNews(q, "Fairy Tail").getString(), alone = Quests.rareNews(q, null).getString();
        assertTrue(member.startsWith("[Fairy Tail] ") && member.contains("on our board") && member.contains(q.title()), member);
        assertTrue(alone.startsWith("[Quest Board] ") && alone.contains(q.title()), alone);
    }

    @Test
    void sRankQuestsGoUpAboutOnceAnHourAndComeDownAgain() {
        int up = 0, posted = 0;
        for (long m = START; m < START + 7 * 1440; m++) {
            var c = m % 7 == 0 ? at(m) : null;
            boolean on = QuestGen.left(m) > 0;
            if (on) up++;
            if (QuestGen.posted(QuestGen.SLOTS, QuestGen.current(QuestGen.SLOTS, m)) == m) posted++;
            if (c == null) continue;
            var s = c.quests(c.chapter(QuestGen.CHAPTER)).stream().filter(q -> QuestGen.sRank(q.id()) >= 0 && DarkJobs.tier(q.id()) < 0 && CouncilMissions.tier(q.id()) < 0).toList();
            assertEquals(on ? QuestGen.S_SLOTS : 0, s.size(), "one for every tier while they are up");
            assertTrue(!on || QuestGen.state(m) != QuestGen.state(m + QuestGen.S_UP), "the board changes when they come down");
        }
        assertTrue(posted >= 7 * 24 - 1 && posted <= 7 * 24 + 1, "one an hour: " + posted);
        assertTrue(up > 7 * 1440 * .3 && up < 7 * 1440 * .55, "and it isn't always there: " + up);
    }

    @Test
    void everyPrestigeHasSRankQuestsOfItsOwn() {
        var stories = new HashSet<String>();
        int[] jewel = new int[SRankQuests.TIERS];
        long now = QuestGen.current(QuestGen.SLOTS, QuestGen.now());
        var mine = new ArrayList<HashSet<String>>();
        for (int i = 0; i < SRankQuests.TIERS; i++) mine.add(new HashSet<>());
        for (int place = 0; place < SRankQuests.PLACES; place++) {
            int tier = SRankQuests.tierOf(place);
            for (int i = 0; i < SRankQuests.stories(tier) * 3; i++) {
                var q = QuestCatalog.bundled().quest(QuestGen.CHAPTER + "/" + QuestGen.id(QuestGen.SLOTS + place, now - i));
                assertEquals(tier, QuestGen.sRank(q.id()));
                assertEquals(tier, QuestRating.prestige(q.rating()));
                assertEquals(place, SRankQuests.place(q.rating()), "shown to a mage of its own rating");
                assertEquals(QuestCatalog.Role.BOSS, q.tasks().getLast().role(), "ends with a boss: " + q.title());
                assertTrue(q.tasks().getFirst().target().startsWith("land:") && !q.tasks().getFirst().text().endsWith("Travel to "), "far from the city: " + q.title());
                assertTrue(q.reward().satchel().ordinal() >= com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.EPIC.ordinal());
                jewel[tier] = q.reward().jewel();
                mine.get(tier).add(q.title().replaceAll(".*Request: ", ""));
            }
        }
        for (int tier = 0; tier < SRankQuests.TIERS; tier++) {
            assertEquals(SRankQuests.stories(tier), mine.get(tier).size());
            for (String title : mine.get(tier)) assertTrue(stories.add(title), "only for one prestige: " + title);
            assertTrue(tier == 0 || jewel[tier] > jewel[tier - 1], "a higher prestige is paid more");
        }
    }

    @Test
    void sRankQuestsAreForSClassMages() {
        var ids = new ArrayList<String>();
        for (int i = 0; i < SRankQuests.PLACES; i++) ids.add(QuestGen.CHAPTER + "/" + QuestGen.id(QuestGen.SLOTS + i, 5));
        for (int level = 1; level <= 100; level++) assertEquals(level >= 85, QuestGen.allowed(ids.getFirst(), QuestRating.of(0, level)), "level " + level);
        assertFalse(QuestGen.allowed(ids.get(1), QuestRating.of(0, 100)));
        for (int prestige = 0; prestige <= 5; prestige++) for (int level = prestige == 0 ? 85 : 1; level <= 100; level++) {
            int rating = QuestRating.of(prestige, level);
            var shown = ids.stream().filter(id -> QuestGen.shown(id, rating)).toList();
            assertEquals(1, shown.size(), "one each");
            assertEquals(prestige, QuestGen.sRank(shown.getFirst()));
            int quest = SRankQuests.rating(ids.indexOf(shown.getFirst()));
            assertTrue(Math.abs(quest - rating) <= 30, "near their level: " + rating + " gets " + quest);
            for (String id : ids) assertEquals(QuestGen.sRank(id) <= prestige, QuestGen.allowed(id, rating), "they may help out below");
        }
        assertTrue(QuestGen.shown("contracts/n3_5", 1) && QuestGen.allowed("hakobe/the_ape_king", 1), "other quests are for everybody");
    }

    @Test
    void aPrestigeLocksNobodyOutOfOlderQuests() {
        assertEquals(88, QuestRating.foes(60, 88), "come back stronger");
        assertEquals(88, QuestRating.foes(100, 88));
        assertEquals(101, QuestRating.foes(101, 88), "back at level 1: as strong as the mage, not as before the prestige");
        assertEquals(5, QuestRating.foes(101, 5));
        assertEquals(250, QuestRating.foes(201, 250));
    }
}
