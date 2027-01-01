package com.arcaneguilds.quest;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A quest for something the wild's monsters drop has to call the ones that really drop it. */
class WildSpawnsTest {
    @Test
    void thoseSentForAnItemDropIt() throws Exception {
        for (var e : WildSpawns.DROPPED_BY.entrySet()) for (String kind : e.getValue())
            try (var in = getClass().getResourceAsStream("/data/arcaneguilds/loot_table/entities/" + kind + ".json")) {
                assertNotNull(in, kind);
                assertTrue(new String(in.readAllBytes(), StandardCharsets.UTF_8).contains('"' + e.getKey() + '"'), kind + " drops no " + e.getKey());
            }
    }
}
