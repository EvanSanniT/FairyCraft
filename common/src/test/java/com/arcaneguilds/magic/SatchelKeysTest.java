package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Gold Zodiac keys come only from story, rare and S-rank quests, and only a Celestial mage gets a key at all. */
class SatchelKeysTest {
    private static final String CELESTIAL = "arcaneguilds:celestial_spirit";

    @Test
    void onlyQuestSatchelsHoldGoldKeys() {
        var arsenal = MagicKits.active().schools().get(CELESTIAL).arsenal();
        assertEquals(12, arsenal.stream().filter(e -> ItemFinds.goldKey(CELESTIAL, e)).count());
        for (var rarity : new Rarity[]{Rarity.EPIC, Rarity.LEGENDARY}) {
            var quest = ItemFinds.choices(CELESTIAL, arsenal, rarity, id -> false, true);
            assertTrue(!quest.isEmpty() && quest.stream().allMatch(e -> e.rarity() == rarity && ItemFinds.goldKey(CELESTIAL, e)));
            var other = ItemFinds.choices(CELESTIAL, arsenal, rarity, id -> false, false);
            assertTrue(!other.isEmpty() && other.stream().allMatch(e -> e.rarity() == Rarity.RARE), "the best silver keys in their place");
            assertTrue(ItemFinds.choices(CELESTIAL, arsenal, rarity, id -> true, false).isEmpty(), "Jewel once every silver key is earned");
        }
        assertTrue(ItemFinds.choices(CELESTIAL, arsenal, Rarity.COMMON, id -> false, false).stream().allMatch(e -> e.rarity() == Rarity.COMMON));
    }

    @Test
    void everyOtherMagicGetsItsOwnItemsAndNeverAKey() {
        for (var school : MagicKits.active().schools().values()) {
            if (school.id().equals(CELESTIAL)) continue;
            for (var rarity : Rarity.values()) for (boolean quest : new boolean[]{true, false})
                for (var e : ItemFinds.choices(school.id(), school.arsenal(), rarity, id -> false, quest)) {
                    assertEquals(rarity, e.rarity());
                    assertFalse(e.id().contains(":key_"), school.id() + " gets " + e.id());
                }
        }
    }
}
