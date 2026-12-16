package com.arcaneguilds.world.tartaros;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.world.BuildLayout;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** T1.1: who may enter, what a fall costs, and the Cube's layout. */
class TartarosRulesTest {
    @Test
    void entry() {
        int ok = TartarosRules.MIN_LEVEL;
        assertNull(TartarosRules.entryRefusal(false, true, ok, true, false));
        assertEquals(TartarosRules.ALREADY_THERE, TartarosRules.entryRefusal(true, true, ok, true, true));
        assertEquals(TartarosRules.CLOSED, TartarosRules.entryRefusal(false, true, ok, false, false));
        assertEquals(TartarosRules.NO_MAGIC, TartarosRules.entryRefusal(false, false, 0, true, false));
        assertTrue(TartarosRules.entryRefusal(false, true, ok - 1, true, false).contains("level " + (ok - 1)));
        assertNull(TartarosRules.entryRefusal(true, false, 0, false, false), "staff pass when sealed");
    }

    @Test
    void fallingNeverKills() {
        assertEquals(TartarosRules.RESCUE_COST, TartarosRules.rescueDamage(20f));
        assertEquals(1f, TartarosRules.rescueDamage(3f));
        assertEquals(0f, TartarosRules.rescueDamage(2f));
        assertEquals(0f, TartarosRules.rescueDamage(1f));
    }

    @Test
    void layout() throws Exception {
        var l = BuildLayout.parse(Files.readString(Path.of("src/main/resources/data/arcaneguilds/tartaros/layout.json")));
        assertTrue(l.version() >= 1);
        assertTrue(l.pieces().containsKey("cube"));
        assertEquals(new net.minecraft.core.BlockPos(0, 101, 0), l.spot("arrival"));
        assertTrue(l.spot("hall").getZ() < l.spot("gate").getZ(), "the hall is past the gate");
        assertTrue(l.spot("gate").getZ() < 0, "the Cube is north of the ledge");
    }
}
