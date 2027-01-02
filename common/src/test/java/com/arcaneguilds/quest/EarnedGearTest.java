package com.arcaneguilds.quest;

import com.arcaneguilds.magic.kit.ArmourCatalog;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.world.tartaros.GateBossRules;
import com.arcaneguilds.world.tartaros.GateSpoils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarnedGearTest {
    @Test void fifthEligibleClearAlwaysWinsAndEarlyOddsRise() {
        for (int i = 1; i < 5; i++) {
            assertTrue(LegendaryHunt.wins(i, .05f * i - .001f));
            assertFalse(LegendaryHunt.wins(i, .05f * i));
        }
        assertTrue(LegendaryHunt.wins(5, .99999f));
        assertFalse(LegendaryHunt.eligible(null, 600));
    }

    @Test void legendaryPiecesHaveARouteAndTheCubeHasTwoChoices() {
        var gear = ArmourCatalog.bundled().world(Rarity.LEGENDARY);
        assertEquals(6, gear.size());
        for (var set : gear) {
            assertFalse(LegendaryHunt.eligible(set, set.rating() - 1));
            assertTrue(LegendaryHunt.eligible(set, set.rating()));
            assertTrue(QuestCatalog.bundled().quests().values().stream()
                    .anyMatch(q -> q.boss() && q.rating() >= LegendaryHunt.minimumBoss(set)
                            && QuestCatalog.bundled().chapter(q.chapter()).kind() == QuestCatalog.Kind.STORY), set.id());
        }
        for (int i = 0; i < GateBossRules.KINDS; i++)
            assertEquals(i == GateBossRules.SOUL || i == GateBossRules.KING, GateSpoils.choiceGate(i));
    }

    @Test void fixedQuestGearComesFromMilestones() {
        var c = QuestCatalog.bundled();
        for (var q : c.quests().values()) {
            if (q.chapter().equals(QuestGen.CHAPTER)) continue;
            var r = q.reward();
            if (r.cache() == null && r.satchel() == null) continue;
            var kind = c.chapter(q.chapter()).kind();
            assertTrue(q.boss() || kind == QuestCatalog.Kind.TUTORIAL || kind.repeats()
                    && q.tasks().stream().anyMatch(t -> t.role() == QuestCatalog.Role.MINIBOSS), q.id());
            if (r.cache() == Rarity.LEGENDARY || r.satchel() == Rarity.LEGENDARY)
                assertEquals("tartaros/wings_of_the_black_dragon", q.id());
        }
    }
}
