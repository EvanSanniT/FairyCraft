package com.arcaneguilds.gem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GemRulesTest {
    @Test
    void pricesAreTheOnesInTheDesign() {
        assertEquals(500, GemGood.FESTIVAL.price);
        assertEquals(300, GemGood.HOME.price);
        assertEquals(1000, GemGood.LACRIMA.price);
        for (var pet : com.arcaneguilds.pet.PetKind.values())
            assertEquals(pet.hatches() ? 0 : 1, java.util.Arrays.stream(GemGood.values()).filter(g -> g.pet == pet).count(), pet + " is for sale once, or never if it hatches");
        for (var g : GemGood.values()) assertSame(g, GemGood.of(g.id()));
        assertNull(GemGood.of("key"), "keys are never sold");
    }

    @Test
    void homesGrowWithRank() {
        assertArrayEquals(new int[]{2, 3, 4, 5, 5}, new int[]{GemRules.homes(0), GemRules.homes(1), GemRules.homes(2), GemRules.homes(3), GemRules.homes(4)});
    }

    @Test
    void oneFestivalEveryTwoHours() {
        long now = 1_000_000_000_000L;
        assertEquals(0, GemRules.festivalWait(0, now));
        assertEquals(120, GemRules.festivalWait(now, now));
        assertEquals(1, GemRules.festivalWait(now - GemRules.FESTIVAL_WAIT + 1, now));
        assertEquals(0, GemRules.festivalWait(now - GemRules.FESTIVAL_WAIT, now));
        assertEquals(0, GemRules.festivalWait(now + 999_999_999, now), "a clock set back doesn't shut the festivals");
    }

    @Test
    void theLacrimaSavesAQuarterOfHunger() {
        assertEquals(1.75f, GemRules.exhaustion(1, 2), 1e-6);
        assertEquals(.5f, GemRules.exhaustion(4.2f, .5f), 1e-6, "eating into the bar resets it, that is no exhaustion to save");
        assertEquals(0, GemRules.naturalHealing(17, 5));
        assertEquals(1 / 80f, GemRules.naturalHealing(18, 0), 1e-6);
        assertEquals(.1f, GemRules.naturalHealing(20, 9), 1e-6);
    }

    @Test
    void namesAndLinesAreSafe() {
        assertEquals("base_2", GemRules.homeName(" Base_2 "));
        for (String bad : new String[]{"", "a b", "a|b", "§4x", "aaaaaaaaaaaaaaaaa"}) assertEquals("", GemRules.homeName(bad));
        assertEquals("Hi there", GemRules.line("§cHi \nthere\u202e"));
        assertEquals(GemRules.WELCOME_LENGTH, GemRules.line("x".repeat(500)).length());
    }

    @Test
    void namesFromAnotherModBecomeOurs() {
        var taken = new java.util.HashSet<String>();
        for (String[] n : new String[][]{{"home", "home"}, {"My Base!", "my_base"}, {"my base", "my_base_2"}, {"§§", "home_2"},
                {"a very long name for a home", "a_very_long_name"}, {"a very long name indeed", "a_very_long_na_2"}}) {
            String name = GemRules.freeHomeName(n[0], taken);
            assertEquals(n[1], name);
            assertEquals(name, GemRules.homeName(name), "can be typed");
            taken.add(name);
        }
    }

    @Test
    void onlySafeStoreAddresses() {
        assertEquals("https://shop.example.com/a", StoreLink.clean(" https://shop.example.com/a "));
        for (String bad : new String[]{"", "http://shop.example.com", "javascript:alert(1)", "shop.example.com", "https://", "https://a b"}) assertEquals("", StoreLink.clean(bad), bad);
    }
}
