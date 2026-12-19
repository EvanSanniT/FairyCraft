package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.ArmourCatalog;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.WeaponTuning;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class Step47RulesTest {
    @Test
    void fourPiecesAddUpAndEveryRequipSetUsesAnExistingArsenalId() {
        var kits = MagicKits.bundled();
        var armour = ArmourCatalog.bundled();
        var requip = kits.schools().get(School.SWORD_MAGIC.id);
        var expectedSets = requip.arsenal().stream()
                .map(ArsenalEntry::id)
                .filter(id -> id.startsWith("arcaneguilds:armor_") || id.equals("arcaneguilds:clothing_clear_heart"))
                .collect(Collectors.toSet());
        assertEquals(expectedSets, armour.requip().keySet());
        assertFalse(armour.requip().containsKey("arcaneguilds:blade_benizakura"));

        for (var set : armour.requip().values()) {
            assertEquals(set.defense(), Arrays.stream(Slot.values()).map(set::piece)
                    .mapToInt(ArmourCatalog.Piece::defense).sum());
            assertEquals(set.toughness(), Arrays.stream(Slot.values()).map(set::piece)
                    .mapToDouble(ArmourCatalog.Piece::toughness).sum(), 1e-6);
            assertFalse(ItemKits.spells(kits, requip.arsenalEntry(set.id())).isEmpty());
        }
        int highestDefense = armour.requip().values().stream().mapToInt(ArmourCatalog.RequipSet::defense).max().orElseThrow();
        assertEquals(highestDefense, armour.requip().get("arcaneguilds:armor_adamantine").defense());
        assertEquals(0, armour.requip().get("arcaneguilds:clothing_clear_heart").defense());
        assertEquals(Set.of("fairy_hunter", "underworld_king"), armour.bossRewards().keySet());
        for (var reward : armour.bossRewards().values()) {
            assertTrue(armour.town().containsKey(reward.armour()));
            reward.arsenal().forEach((school, item) -> assertNotNull(kits.schools().get(school).arsenalEntry(item).weapon()));
        }
    }

    @Test
    void storyTiersAndFoundRaritiesCoverTheWholeRatingCurve() {
        var armour = ArmourCatalog.bundled();
        var shopRatings = armour.town().values().stream().filter(ArmourCatalog.TownSet::shop)
                .map(ArmourCatalog.TownSet::rating).collect(Collectors.toSet());
        assertTrue(shopRatings.containsAll(Set.of(125, 193, 279, 354, 394, 473, 529)));
        for (var rarity : ArsenalEntry.Rarity.values()) {
            var bands = armour.world(rarity).stream()
                    .map(set -> (set.rating() - 1) / 100).collect(Collectors.toSet());
            assertEquals(Set.of(0, 1, 2, 3, 4, 5), bands, rarity.name());
        }
    }

    @Test
    void everyWeaponHasAProfileAndMasteryImprovesAllThreeStats() {
        var kits = MagicKits.bundled();
        var tuning = WeaponTuning.bundled();
        for (var school : List.of(School.SWORD_MAGIC, School.GUNS_MAGIC, School.CARD_MAGIC)) {
            for (var entry : kits.schools().get(school.id).arsenal()) {
                var starter = tuning.stats(entry, 1);
                var master = tuning.stats(entry, 5);
                assertTrue(tuning.profiles().containsKey(entry.id()), entry.id());
                assertNotEquals(WeaponTuning.Perk.NONE, starter.perk(), entry.id());
                assertTrue(master.damage() > starter.damage(), entry.id());
                assertTrue(master.rate() > starter.rate(), entry.id());
                assertTrue(master.reach() > starter.reach(), entry.id());
            }
        }
        var guns = kits.schools().get(School.GUNS_MAGIC.id);
        var flame = tuning.stats(guns.arsenalEntry("arcaneguilds:gun_ember_carbine"), 1);
        var musket = tuning.stats(guns.arsenalEntry("arcaneguilds:gun_storm_musket"), 1);
        assertTrue(flame.rate() > musket.rate());
        assertTrue(flame.reach() < musket.reach());
        assertEquals(WeaponTuning.Perk.BURN, flame.perk());
        assertEquals(WeaponTuning.Perk.SHOCK, musket.perk());
    }
}
