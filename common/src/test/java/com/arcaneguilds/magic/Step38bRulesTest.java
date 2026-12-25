package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.KitCatalogNbt;
import com.arcaneguilds.magic.kit.WeaponTuning;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class Step38bRulesTest {
    @Test
    void weaponDataSyncsAndLeavesTheOriginalRLoadoutsInPlace() {
        var catalog = MagicKits.bundled();
        var synced = KitCatalogNbt.read(KitCatalogNbt.write(catalog));
        for (var school : List.of(School.SWORD_MAGIC, School.GUNS_MAGIC, School.CARD_MAGIC, School.CELESTIAL_SPIRIT)) {
            var kit = catalog.schools().get(school.id);
            assertEquals(switch (school) {
                case SWORD_MAGIC -> 24;
                case GUNS_MAGIC, CARD_MAGIC -> 20;
                default -> 42; // Celestial: 12 gold + 30 silver
            }, kit.arsenal().size());
            assertEquals(kit.arsenal(), synced.schools().get(school.id).arsenal());
            for (var entry : kit.arsenal()) {
                // Rarity spell rule: Common 1, Uncommon 2, Rare 2, Epic 3, Legendary 4.
                int spells = switch (entry.rarity()) {
                    case COMMON -> 1;
                    case EPIC -> 3;
                    case LEGENDARY -> 4;
                    default -> 2;
                };
                if (school == School.CELESTIAL_SPIRIT)
                    spells = entry.rarity() == ArsenalEntry.Rarity.COMMON ? 1 : 2;
                if (kit.itemsOnly()) spells = linkedSpells(entry);
                assertEquals(spells, ItemKits.spells(catalog, entry).size(), entry.id());
                assertEquals(school != School.CELESTIAL_SPIRIT, entry.weapon() != null);
            }
        }
        for (var row : WeaponTuning.bundled().kinds().entrySet()) {
            if (row.getKey() == ArsenalEntry.Kind.CARD) {
                assertTrue(row.getValue().art().isEmpty());
                continue;
            }
            var move = catalog.move(row.getValue().art());
            assertEquals(15, move.cost());
            assertEquals(120, move.cooldownTicks());
            assertTrue(move.behavior().flag("item", false));
        }
    }

    /** Holder items: every spell of the magic sits on an item, so the items hold more. A few differ from their rarity: Heaven's
     * Wheel Armor keeps all five of its own spells, and the elemental armours have three. */
    static int linkedSpells(ArsenalEntry entry) {
        String id = entry.id().substring(entry.id().indexOf(':') + 1);
        if (id.startsWith("key_")) return switch (entry.rarity()) {   // gold keys four, silver keys two, four small ones one
            case EPIC, LEGENDARY -> 4;
            default -> List.of("key_delphinus", "key_lacerta", "key_tucana", "key_apus").contains(id) ? 1 : 2;
        };
        return switch (entry.rarity()) {
            case COMMON -> 3;
            case UNCOMMON -> List.of("gun_alzack_revolvers", "gun_hunter_rifle", "card_squall", "card_rain").contains(id) ? 4 : 3;
            case RARE -> id.equals("armor_heavens_wheel") ? 5 : id.startsWith("armor_") ? 3 : 4;
            case EPIC -> 4;
            case LEGENDARY -> 5;
        };
    }

    @Test
    void allKindsUseTheRarityAndLevelCurve() {
        var tuning = WeaponTuning.bundled();
        for (var kind : ArsenalEntry.Kind.values()) {
            double[] multipliers = {1, 1.15, 1.3, 1.5, 1.75};
            for (var rarity : ArsenalEntry.Rarity.values()) {
                var entry = new ArsenalEntry("arcaneguilds:fixture", "", rarity, "", "", List.of(),
                        "", List.of(), "", "", new ArsenalEntry.Weapon(kind, "", ""));
                double base = tuning.kinds().get(kind).damage() * multipliers[rarity.ordinal()];
                assertEquals(base, WeaponArts.baseDamage(entry, 1), 1e-7);
                assertEquals(base * 1.2, WeaponArts.baseDamage(entry, 5), 1e-7);
            }
        }
    }

    @Test
    void versionTenSavesMigrateAndWeaponHitsSurviveACodecRoundTrip() {
        String id = "arcaneguilds:armor_heavens_wheel";
        var save = new CompoundTag();
        save.putInt("ledger_schema", 10);
        save.putString("school", School.SWORD_MAGIC.id);
        var data = MagicData.CODEC.parse(NbtOps.INSTANCE, save).getOrThrow();
        assertEquals(1, WeaponArts.level(data, id));
        for (int i = 0; i < 128; i++) data.setCollection(data.collection().withWeaponHit(id));
        var encoded = (CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        assertEquals(11, encoded.getInt("ledger_schema"));
        var roundTrip = MagicData.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        assertEquals(128, roundTrip.collection().weaponHits().get(id));
        assertEquals(2, WeaponArts.level(roundTrip, id));
    }
}
