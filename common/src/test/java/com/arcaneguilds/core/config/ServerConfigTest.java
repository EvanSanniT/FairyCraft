package com.arcaneguilds.core.config;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

class ServerConfigTest {
    private static final List<String> IDS = List.of("ice_make", "fire", "demon");

    @Test
    void defaultsTurnEverythingOn() {
        var c = ServerConfig.defaults(IDS);
        assertTrue(c.magicPvP());
        assertEquals(1, c.cooldownMultiplier());
        assertEquals(1, c.damageMultiplier());
        IDS.forEach(id -> assertTrue(c.schoolEnabled(id)));
    }

    @Test
    void writtenFileReadsBackTheSame() {
        var c = new ServerConfig(false, 2.5, 0.5, java.util.Map.of("ice_make", true, "fire", false, "demon", true));
        var warnings = new ArrayList<String>();
        assertEquals(c, ServerConfig.parse(c.write(), IDS, warnings));
        assertEquals(List.of(), warnings);
    }

    @Test
    void readsCommentsQuotesAndTheSchoolsTable() {
        var warnings = new ArrayList<String>();
        var c = ServerConfig.parse("""
                # owner notes
                magicPvP = false   # no duels
                cooldownMultiplier = 1.5
                "damageMultiplier" = 2
                [schools]
                fire = false
                """, IDS, warnings);
        assertFalse(c.magicPvP());
        assertEquals(1.5, c.cooldownMultiplier());
        assertEquals(2, c.damageMultiplier());
        assertFalse(c.schoolEnabled("fire"));
        assertTrue(c.schoolEnabled("ice_make"));
        assertEquals(List.of(), warnings);
    }

    @Test
    void badValuesKeepDefaultsAndWarn() {
        var warnings = new ArrayList<String>();
        var c = ServerConfig.parse("""
                magicPvP = maybe
                cooldownMultiplier = 0
                damageMultiplier = lots
                speed = 3
                [schools]
                lightning = false
                fire = nope
                """, IDS, warnings);
        assertEquals(ServerConfig.defaults(IDS), c);
        assertEquals(6, warnings.size(), warnings.toString());
    }

    @Test
    void schoolMissingFromTheFileStaysOn() {
        var c = ServerConfig.parse("[schools]\nfire = false\n", IDS, new ArrayList<>());
        assertTrue(c.schoolEnabled("demon"));
        assertTrue(c.schoolEnabled("a_school_added_later"));
    }
}
