package com.arcaneguilds.world.edolas.counterpart;

import com.arcaneguilds.world.edolas.counterpart.CounterpartRules.Style;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CounterpartRulesTest {
    @Test
    void theDataFileMatchesTheDefaults() throws Exception {
        var json = Files.readString(Path.of("src/main/resources/data/arcaneguilds/edolas/counterpart_traits.json"));
        assertEquals(CounterpartRules.DEFAULT_TRAITS, CounterpartRules.parse(json));
        assertEquals(CounterpartRules.DEFAULT_TRAITS, CounterpartRules.parse("{not json"), "bad data falls back");
        for (Style s : Style.values())
            assertEquals(s, CounterpartRules.traitFor(s, CounterpartRules.DEFAULT_TRAITS).opposite(), "every style has an opposite");
    }

    @Test
    void theOppositeOfHowYouPlay() {
        assertEquals(Style.WANDERER, CounterpartRules.mostUsed(Map.of()), "no data: a wanderer");
        assertEquals(Style.DUELLIST, CounterpartRules.mostUsed(Map.of(Style.DUELLIST, 4L, Style.HUNTER, 60L)));
        assertEquals(Style.HUNTER, CounterpartRules.mostUsed(Map.of(Style.DUELLIST, 1L, Style.HUNTER, 60L)));
        assertEquals(Style.MINER, CounterpartRules.mostUsed(Map.of(Style.MINER, 5000L, Style.WANDERER, 1_000_000L)));
        assertEquals("pacifist", CounterpartRules.traitFor(Style.DUELLIST, CounterpartRules.DEFAULT_TRAITS).id());
        assertEquals("gardener", CounterpartRules.traitFor(Style.MINER, CounterpartRules.DEFAULT_TRAITS).id());
    }

    @Test
    void fortySpreadOutSpots() {
        var spots = CounterpartRules.spots(42);
        assertEquals(40, spots.size());
        var seen = new HashSet<String>();
        for (int[] s : spots) {
            double r = Math.hypot(s[0], s[1]);
            assertTrue(r >= CounterpartRules.MIN_RING - 61 && r <= CounterpartRules.MAX_RING + 61, "in the rings: " + r);
            seen.add(s[0] / 50 + "," + s[1] / 50);
        }
        assertEquals(40, seen.size(), "no two spots share a 50-block cell");
        int a = CounterpartRules.spotFor(42, new UUID(1, 2));
        assertEquals(a, CounterpartRules.spotFor(42, new UUID(1, 2)), "stable per player");
        var used = new HashSet<Integer>();
        for (int i = 0; i < 200; i++) used.add(CounterpartRules.spotFor(42, new UUID(i * 7919L, i)));
        assertTrue(used.size() > 25, "players spread across the spots (" + used.size() + ")");
    }

    @Test
    void rumoursGetSharper() {
        assertEquals("south", CounterpartRules.direction(0, 0, 0, 100));
        assertEquals("north-east", CounterpartRules.direction(0, 0, 100, -100));
        assertEquals("west", CounterpartRules.direction(0, 0, -100, 0));
        String r0 = CounterpartRules.rumour(0, "Ash", "east", 600, "Lacrima Woods", 610, 12);
        String r3 = CounterpartRules.rumour(9, "Ash", "east", 600, "Lacrima Woods", 610, 12);
        assertTrue(r0.contains("east") && !r0.contains("610"));
        assertTrue(r3.contains("600") || r3.contains("625"), r3);
        assertTrue(CounterpartRules.rumour(2, "Ash", "east", 600, "Lacrima Woods", 0, 0).contains("Lacrima Woods"));
        assertEquals("Ash's Mirror Charm", CounterpartRules.charmName("Ash"));
    }

    @Test
    void hueTurnsHalfWayRound() {
        assertEquals(0xFF00FFFF, CounterpartRules.invertHue(0xFFFF0000), "red becomes cyan");
        assertEquals(0x80808080, CounterpartRules.invertHue(0x80808080), "greys and alpha stay");
        int skin = 0xFF3A6EC8;   // a blue
        int back = CounterpartRules.invertHue(CounterpartRules.invertHue(skin));
        assertEquals(skin, back, "twice is the original");
    }
}
