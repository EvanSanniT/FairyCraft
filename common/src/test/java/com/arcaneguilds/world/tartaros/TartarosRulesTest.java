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
        assertEquals(85, ok, "rank S (release plan, Dec 18)");
        assertNull(TartarosRules.entryRefusal(false, true, 1, 1, true, false), "a prestiged mage may enter at any level");
        assertNotNull(TartarosRules.entryRefusal(false, true, ok - 1, 0, true, false));
    }

    @Test
    void fallingNeverKills() {
        assertEquals(TartarosRules.RESCUE_COST, TartarosRules.rescueDamage(20f));
        assertEquals(1f, TartarosRules.rescueDamage(3f));
        assertEquals(0f, TartarosRules.rescueDamage(2f));
        assertEquals(0f, TartarosRules.rescueDamage(1f));
    }

    @Test
    void floors() {
        int[] ys = {101, 110, 119, 131, 141, 157};
        assertEquals(-1, TartarosRules.floorAt(99, ys));
        assertEquals(0, TartarosRules.floorAt(101, ys));
        assertEquals(0, TartarosRules.floorAt(109.4, ys), "on the stair below floor 2 you are still on floor 1");
        assertEquals(1, TartarosRules.floorAt(110, ys));
        assertEquals(5, TartarosRules.floorAt(160, ys));
        assertEquals("Floor 3 of 5", TartarosRules.floorLine(2));
        assertEquals("The roof of the Cube", TartarosRules.floorLine(5));
    }

    static String json() throws Exception {
        return Files.readString(Path.of("src/main/resources/data/arcaneguilds/tartaros/layout.json"));
    }

    @Test
    void layoutFloorsMatchTheRules() throws Exception {
        var names = com.google.gson.JsonParser.parseString(json()).getAsJsonObject().getAsJsonArray("floors");
        assertEquals(TartarosRules.FLOOR_NAMES.size(), names.size());
        for (int i = 0; i < names.size(); i++) assertEquals(TartarosRules.FLOOR_NAMES.get(i), names.get(i).getAsString());
        var l = BuildLayout.parse(json());
        int last = Integer.MIN_VALUE;
        for (int i = 0; i < names.size(); i++) {
            var f = l.spot("floor_" + i);
            assertNotNull(f, "floor_" + i);
            assertTrue(f.getY() > last, "floors go up");
            last = f.getY();
        }
        assertEquals(l.spot("arrival").getY(), l.spot("floor_0").getY(), "the Gate Hall is level with the ledge");
    }

    @Test
    void layout() throws Exception {
        var l = BuildLayout.parse(json());
        assertTrue(l.version() >= 1);
        assertTrue(l.pieces().containsKey("cube"));
        assertEquals(new net.minecraft.core.BlockPos(0, 101, 0), l.spot("arrival"));
        assertTrue(l.spot("hall").getZ() < l.spot("gate").getZ(), "the hall is past the gate");
        assertTrue(l.spot("gate").getZ() < 0, "the Cube is north of the ledge");
    }

    @Test
    void barrierClouds() {
        assertTrue(TartarosRules.inCloud(0, 0, 0));
        assertTrue(TartarosRules.inCloud(TartarosRules.CLOUD_RADIUS - .1, 0, 0));
        assertFalse(TartarosRules.inCloud(TartarosRules.CLOUD_RADIUS + .1, 0, 0));
        assertFalse(TartarosRules.inCloud(0, TartarosRules.CLOUD_HALF_HEIGHT + .1, 0));
        for (int i = 0; i < 11; i++)
            for (long t = 0; t < 5000; t += 97) {
                double[] d = TartarosRules.drift(i, t);
                assertTrue(Math.hypot(d[0], d[1]) <= TartarosRules.CLOUD_DRIFT + 1e-9, "clouds stay near their spot");
            }
        assertEquals(TartarosRules.CLOUD_DRAIN_MIN, TartarosRules.cloudDrain(10), 1e-6, "a floor on the drain");
        assertEquals(5f, TartarosRules.cloudDrain(200), 1e-6);
        assertTrue(TartarosRules.canInhale("arcaneguilds:lightning_dragon_slayer"));
        assertTrue(TartarosRules.canInhale("arcaneguilds:poison_dragon_slayer"));
        assertFalse(TartarosRules.canInhale("arcaneguilds:fire_god_slayer"), "only Dragon Slayers eat the air");
        assertFalse(TartarosRules.canInhale("arcaneguilds:ice_devil_slayer"));
        assertFalse(TartarosRules.canInhale(""));
        assertTrue(TartarosRules.shrugsOffPoison("arcaneguilds:poison_dragon_slayer"));
        assertFalse(TartarosRules.shrugsOffPoison("arcaneguilds:iron_dragon_slayer"));
        assertTrue(TartarosRules.inhaleLine(2).contains("■■□□□□"));
    }

    @Test
    void cloudsHangOverEveryFloorButTheGateHall() throws Exception {
        var l = BuildLayout.parse(json());
        int[] ys = new int[TartarosRules.FLOOR_NAMES.size()];
        for (int i = 0; i < ys.length; i++) ys[i] = l.spot("floor_" + i).getY();
        boolean[] has = new boolean[ys.length];
        int n = 0;
        for (; l.spot("cloud_" + n) != null; n++) {
            var c = l.spot("cloud_" + n);
            int floor = TartarosRules.floorAt(c.getY() - 1, ys);
            assertTrue(floor >= 1, "cloud_" + n + " must not be in the Gate Hall");
            has[floor] = true;
        }
        assertTrue(n >= 8, "clouds: " + n);
        for (int f = 1; f < ys.length; f++) assertTrue(has[f], "a cloud on " + TartarosRules.FLOOR_NAMES.get(f));
    }
}
