package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestCatalog.Kind;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Evan (Dec 23 2026): easy quests must not pay the same as harder ones or fights, in Jewel and in XP. */
class QuestPayTest {
    private static final QuestCatalog CATALOG = QuestCatalog.bundled();

    private static boolean errand(Quest q) {
        return q.tasks().stream().allMatch(t -> Set.of(TaskType.TALK, TaskType.REACH, TaskType.RATING).contains(t.type()));
    }

    @Test
    void everyQuestFilePaysWhatItsWorkIsWorth() {
        for (var q : CATALOG.quests().values()) {
            var kind = CATALOG.chapter(q.chapter()).kind();
            if (kind == Kind.TUTORIAL || q.chapter().equals(QuestGen.CHAPTER)) continue;
            assertEquals(QuestPay.jewel(q), q.reward().jewel(), q.id() + ": run tools/data/quest_pay.py");
        }
    }

    @Test
    void aBossPaysMoreThanAMiniBossThanAHuntThanGatheringThanAnErrand() {
        for (int rating = 1; rating <= QuestRating.MAX; rating++) {
            int errand = QuestPay.jewel(rating, QuestPay.effort(TaskType.TALK, null, 1));
            int gather = QuestPay.jewel(rating, QuestPay.effort(TaskType.COLLECT, null, 1));
            int hunt = QuestPay.jewel(rating, QuestPay.effort(TaskType.DEFEAT, Role.MINION, 6));
            int mini = QuestPay.jewel(rating, QuestPay.effort(TaskType.DEFEAT, Role.MINIBOSS, 1));
            int boss = QuestPay.jewel(rating, QuestPay.effort(TaskType.DEFEAT, Role.BOSS, 1));
            assertTrue(errand < gather && gather < hunt && hunt < mini && mini < boss, "at " + rating);
            assertTrue(errand >= QuestRating.PAY_MIN && QuestPay.jewel(rating, QuestPay.MOST) <= QuestRating.PAY_MAX);
        }
        assertEquals(QuestRating.PAY_MAX, QuestPay.jewel(QuestRating.MAX, QuestPay.MOST), "the last finale pays the most");
    }

    @Test
    void inEveryStoryTheBossPaysTheMostAndErrandsTheLeast() {
        for (var c : CATALOG.story()) {
            var quests = CATALOG.quests(c);
            for (var boss : quests) for (var easy : quests) {
                if (!boss.boss() || !errand(easy)) continue;
                assertTrue(boss.reward().jewel() >= easy.reward().jewel() + 10_000, boss.id() + " against " + easy.id());
                assertTrue(QuestRating.xp(CATALOG, boss) >= 4 * QuestRating.xp(CATALOG, easy), boss.id() + " XP against " + easy.id());
            }
        }
    }
}
