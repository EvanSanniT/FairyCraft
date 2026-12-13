package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.arcaneguilds.magic.progress.MageRank;
import org.junit.jupiter.api.Test;

/** Evan (Dec 13): each prestige adds 12% spell damage, 60% at Prestige V. */
class PrestigeRulesTest {
    @Test
    void eachPrestigeAddsTwelvePercent() {
        assertEquals(1.0f, MageRank.prestigeDamage(0), 1e-6);
        assertEquals(1.12f, MageRank.prestigeDamage(1), 1e-6);
        assertEquals(1.6f, MageRank.prestigeDamage(5), 1e-6);
        assertEquals(1.0f, MageRank.prestigeDamage(-1), 1e-6);
    }
}
