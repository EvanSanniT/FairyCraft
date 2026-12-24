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
            var quests = c.quests(c.chapter(QuestGen.CHAPTER));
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
}
