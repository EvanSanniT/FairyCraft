package com.arcaneguilds.pet;

import com.arcaneguilds.pet.EggRules.Deed;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class EggRulesTest {
    private static final Set<PetKind> NONE = Set.of();

    @Test
    void whatYouDidMostDecides() {
        assertEquals(PetKind.BAT, EggRules.hatch(Map.of(Deed.NIGHT, 600, Deed.FIGHT, 400), NONE, .5));
        // both kinds of water count together
        assertEquals(PetKind.TURTLE, EggRules.hatch(Map.of(Deed.SWIM, 300, Deed.FISH, 300, Deed.QUEST, 400), NONE, .5));
        assertNull(EggRules.likes(Map.of(), NONE));
    }

    @Test
    void aChickenIsAboutOneEggInFifty() {
        var r = new Random(7);
        int n = 0;
        for (int i = 0; i < 100_000; i++) if (EggRules.hatch(Map.of(Deed.BOSS, 1000), NONE, r.nextDouble()) == PetKind.CHICKEN) n++;
        assertEquals(2000, n, 200);
        assertNotEquals(PetKind.CHICKEN, EggRules.hatch(Map.of(Deed.BOSS, 1000), Set.of(PetKind.CHICKEN), 0), "nobody gets it twice");
    }

    @Test
    void noPetComesTwice() {
        var owned = EnumSet.noneOf(PetKind.class);
        for (int i = 0; i < 7; i++) {
            var k = EggRules.hatch(Map.of(Deed.FIGHT, 900, Deed.TRAVEL, 100), owned, .9);
            assertTrue(k != null && k.hatches() && k != PetKind.CHICKEN && owned.add(k), "egg " + i + ": " + k);
        }
        assertNull(EggRules.hatch(Map.of(Deed.FIGHT, 1000), owned, .9));
        assertEquals(PetKind.CHICKEN, EggRules.hatch(Map.of(), owned, .01));
    }

    @Test
    void everyHatchlingHasItsDeedAndNoShopPetHatches() {
        var pets = EnumSet.of(PetKind.CHICKEN);
        for (var d : Deed.values()) pets.add(d.pet);
        for (var k : PetKind.values()) assertEquals(k.hatches(), pets.contains(k), k.id());
    }

    @Test
    void stagesAndLuck() {
        assertEquals(0, EggRules.stage(0));
        assertEquals(1, EggRules.stage(1));
        assertEquals(2, EggRules.stage(400));
        assertEquals(3, EggRules.stage(EggRules.HATCH));
        assertEquals(.15, EggRules.chance(.15, 0), 1e-9);
        assertEquals(1, EggRules.chance(.04, 5));
    }

    @Test void smallerFindsAndSlowerEarlyLuck() {
        assertEquals(.005, EggRules.FROM_BOSS);
        assertEquals(.01, EggRules.FROM_TREASURE);
        assertEquals(.02, EggRules.FROM_DUNGEON);
        assertEquals(.05, EggRules.FROM_VAULT);
        assertEquals(288_000L, EggRules.FIND_INTERVAL);
        double missed = 0;
        for (int i = 0; i < 100; i++) missed = EggRules.afterMiss(missed, EggRules.FROM_BOSS);
        assertTrue(EggRules.chance(EggRules.FROM_BOSS, missed) < .01, "Even after 100 boss misses, still below 1%");
        assertEquals(.03, EggRules.chance(.02, .2), 1e-9);
        assertEquals(1, EggRules.chance(.02, 2));
    }
}
