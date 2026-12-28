package com.arcaneguilds.quest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The rules from the content review (Evan, Dec 28 2026): repeat pay, danger with distance. */
class ContentReviewTest {
    @Test
    void choresPayHalfAndFallOffWellOverTheirRating() {
        assertEquals(12_000, QuestRating.repeatJewel(24_000, "job_board", 1, 1));
        assertEquals(12_000, QuestRating.repeatJewel(24_000, "dailies", 10, 1));
        assertEquals(30_000, QuestRating.repeatJewel(30_000, "weeklies", 5, 1), "weeklies pay in full");
        int prestigeV = QuestRating.repeatJewel(21_500, "job_board", 600, 1);
        assertTrue(prestigeV <= 1_100, "a Prestige V mage gets a tenth for an errand: " + prestigeV);
        assertTrue(QuestRating.repeatJewel(30_000, "weeklies", 300, 1) < 30_000);
    }

    @Test
    void theWildGetsHarderWithDistance() {
        assertEquals(1, WildDanger.health(0));
        assertEquals(1, WildDanger.damage(WildDanger.CALM));
        assertEquals(WildDanger.MOST_HEALTH, WildDanger.health(20_000));
        assertTrue(WildDanger.health(3_000) > 1 && WildDanger.health(3_000) < WildDanger.health(5_000));
        assertEquals(0, WildDanger.elderChance(1_000));
        assertTrue(WildDanger.elderChance(4_000) > 0 && WildDanger.elderChance(9_000) == WildDanger.ELDER_MOST);
    }
}
