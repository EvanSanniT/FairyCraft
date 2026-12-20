package com.arcaneguilds.magic;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Step 4.11: YUNG's and Dungeons and Taverns chests get FairyCraft finds through prefix entries. */
class Step411LootTest {
    @Test
    void aStarEntryMatchesEveryChestOfThatMod() {
        var t = List.of("betterdungeons:*");
        assertTrue(LostHooks.matches("betterdungeons:skeleton_dungeon/chests/common", t));
        assertTrue(LostHooks.matches("ResourceKey[minecraft:loot_table / betterdungeons:zombie_dungeon/chests/special]", t));
        assertFalse(LostHooks.matches("betterdungeons:entities/skeleton", t), "only chests");
        assertFalse(LostHooks.matches("minecraft:chests/simple_dungeon", t));
    }

    @Test
    void theModChestsAreInTheGroups() {
        var all = ItemFinds.groups().values().stream().flatMap(List::stream).toList();
        for (String mod : List.of("betterdungeons:*", "bettermineshafts:*", "betterstrongholds:*", "nova_structures:*"))
            assertTrue(all.contains(mod), mod);
    }
}
