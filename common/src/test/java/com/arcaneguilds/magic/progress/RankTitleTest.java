package com.arcaneguilds.magic.progress;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RankTitleTest {
    @Test
    void theRankLineReadsWell() {
        assertEquals("an S-Class Mage", MageRank.S.aTitle());
        for (var rank : MageRank.values())
            assertEquals("ASF".contains(rank.letter), rank.aTitle().startsWith("an "), rank.aTitle());
    }
}
