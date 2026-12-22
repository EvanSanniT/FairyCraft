package com.arcaneguilds.quest;

import com.arcaneguilds.quest.TrialRules.Payout;
import com.arcaneguilds.quest.TrialRules.Rank;
import com.arcaneguilds.quest.TrialRules.Trial;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Step 4.14 Part D: JUnit checks for mastery trial rules, pay caps, and craft task validation. */
class TrialRulesTest {
    @Test
    void everyTrialHasOrderedThresholdsAndRanks() {
        for (Trial t : Trial.values()) {
            assertEquals(t, Trial.byId(t.id), t.id + " resolves by id");
            if (t.lowerIsBetter) {
                assertTrue(t.platinum < t.gold && t.gold < t.silver && t.silver <= t.bronze,
                        t.id + " thresholds strictly improve toward Platinum");
                assertEquals(Rank.NONE, TrialRules.rankFor(t, t.bronze + 1.0));
                assertEquals(Rank.NONE, TrialRules.rankFor(t, 0.0));
                assertEquals(Rank.BRONZE, TrialRules.rankFor(t, t.bronze));
                assertEquals(Rank.SILVER, TrialRules.rankFor(t, t.silver));
                assertEquals(Rank.GOLD, TrialRules.rankFor(t, t.gold));
                assertEquals(Rank.PLATINUM, TrialRules.rankFor(t, t.platinum));
                assertTrue(TrialRules.isBetter(t, t.gold, t.silver));
                assertFalse(TrialRules.isBetter(t, t.silver, t.gold));
            } else {
                assertTrue(t.bronze < t.silver && t.silver < t.gold && t.gold < t.platinum,
                        t.id + " thresholds strictly improve toward Platinum");
                assertEquals(Rank.NONE, TrialRules.rankFor(t, t.bronze - 1.0));
                assertEquals(Rank.BRONZE, TrialRules.rankFor(t, t.bronze));
                assertEquals(Rank.SILVER, TrialRules.rankFor(t, t.silver));
                assertEquals(Rank.GOLD, TrialRules.rankFor(t, t.gold));
                assertEquals(Rank.PLATINUM, TrialRules.rankFor(t, t.platinum));
                assertTrue(TrialRules.isBetter(t, t.platinum, t.gold));
                assertFalse(TrialRules.isBetter(t, t.gold, t.platinum));
            }
            assertTrue(TrialRules.isBetter(t, t.bronze, 0.0), "any valid score beats unset");
        }
    }

    @Test
    void holdScoreEncodesSecondsAndHealthTieBreak() {
        double a = TrialRules.holdScore(45, 0.80);
        double b = TrialRules.holdScore(45, 0.50);
        double c = TrialRules.holdScore(30, 1.00);
        assertEquals(Rank.PLATINUM, TrialRules.rankFor(Trial.HOLD_THE_LINE, a));
        assertEquals(Rank.GOLD, TrialRules.rankFor(Trial.HOLD_THE_LINE, b));
        assertEquals(Rank.BRONZE, TrialRules.rankFor(Trial.HOLD_THE_LINE, c));
        assertTrue(TrialRules.isBetter(Trial.HOLD_THE_LINE, a, b));
        assertTrue(TrialRules.isBetter(Trial.HOLD_THE_LINE, b, c));
        assertEquals("45 s (80% HP)", TrialRules.formatResult(Trial.HOLD_THE_LINE, a));
    }

    @Test
    void payoutRulesFirstClearsAndDailyRepeatCap() {
        // Achieving Gold first time claims Bronze (1.0) + Silver (1.5) + Gold (2.0) = 4.5x
        Payout firstGold = TrialRules.payout(100, 1000L, Rank.GOLD, 0, 0);
        assertEquals(450, firstGold.jewel());
        assertEquals(4500L, firstGold.xp());
        assertFalse(firstGold.repeatPaid());
        assertFalse(firstGold.allDone());

        // Reaching Platinum next claims only Platinum (3.0x)
        Payout firstPlat = TrialRules.payout(100, 1000L, Rank.PLATINUM, firstGold.newClaimedMask(), 0);
        assertEquals(300, firstPlat.jewel());
        assertEquals(3000L, firstPlat.xp());
        assertFalse(firstPlat.repeatPaid());
        assertTrue(firstPlat.allDone());

        // Repeat clear pays 1/10th of achieved rank (Platinum: 3.0 * 0.1 = 0.3x)
        Payout rep = TrialRules.payout(100, 1000L, Rank.PLATINUM, firstPlat.newClaimedMask(), 0);
        assertEquals(30, rep.jewel());
        assertEquals(300L, rep.xp());
        assertTrue(rep.repeatPaid());

        // Repeat cap at 5/day UTC
        Payout capped = TrialRules.payout(100, 1000L, Rank.PLATINUM, firstPlat.newClaimedMask(), TrialRules.REPEAT_DAILY_LIMIT);
        assertEquals(0, capped.jewel());
        assertEquals(0L, capped.xp());
        assertFalse(capped.repeatPaid());

        // Rank NONE pays nothing
        Payout none = TrialRules.payout(100, 1000L, Rank.NONE, 0, 0);
        assertEquals(0, none.jewel());
        assertEquals(0L, none.xp());
    }

    @Test
    void allPlatinumRequiresAllFiveTrials() {
        var ranks = new EnumMap<Trial, Rank>(Trial.class);
        for (Trial t : Trial.values()) ranks.put(t, Rank.PLATINUM);
        assertTrue(TrialRules.allPlatinum(ranks::get));
        ranks.put(Trial.COMBO_CHAIN, Rank.GOLD);
        assertFalse(TrialRules.allPlatinum(ranks::get));
    }

    @Test
    void craftTaskParsingAndUnknownItemValidation() {
        var npcJson = Map.of("smith", JsonParser.parseString("{\"title\":\"Smith\"}").getAsJsonObject());
        var chapterJson = Map.of("test_craft", JsonParser.parseString("""
                {
                  "title": "Test Craft",
                  "kind": "side",
                  "rating": 10,
                  "quests": [
                    {
                      "id": "bad",
                      "title": "Bad Craft",
                      "giver": "smith",
                      "tasks": [
                        {"type": "craft", "target": "minecraft:no_such_item", "count": 2}
                      ]
                    },
                    {
                      "id": "good",
                      "title": "Good Craft",
                      "giver": "smith",
                      "tasks": [
                        {"type": "craft", "target": "minecraft:bread", "count": 3}
                      ]
                    }
                  ]
                }
                """).getAsJsonObject());
        var catalog = QuestCatalog.build(chapterJson, npcJson, new ArrayList<>(),
                id -> id.equals("minecraft:bread"));
        assertEquals(QuestCatalog.TaskType.CRAFT, catalog.quest("test_craft/good").tasks().get(0).type());
        assertTrue(QuestCatalog.TaskType.CRAFT.counted());
        assertEquals(1, catalog.errors().size());
        assertTrue(catalog.errors().get(0).contains("unknown craft item minecraft:no_such_item"),
                "Expected unknown craft item error, got: " + catalog.errors());
    }
}
