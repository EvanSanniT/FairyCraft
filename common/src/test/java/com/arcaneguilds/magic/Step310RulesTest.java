package com.arcaneguilds.magic;

import com.arcaneguilds.magic.client.fx.SoulShapes;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.ItemLooks;
import com.arcaneguilds.magic.kit.KitCatalogNbt;
import com.arcaneguilds.magic.kit.KitRules;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.SchoolDef;
import com.arcaneguilds.magic.progress.XpCurve;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Step 3.10: Common & Uncommon items, keys and souls, arsenal_target per-rarity validation,
 * kind sorting metadata, and the Take Over Soul Picker.
 */
class Step310RulesTest {
    private static final Map<School, Integer> EXPECTED_TOTALS = Map.of(
            School.SWORD_MAGIC, 24,
            School.GUNS_MAGIC, 20,
            School.CARD_MAGIC, 20,
            School.CELESTIAL_SPIRIT, 42,
            School.DEMON, 16,
            School.BEAST, 16,
            School.ANIMAL_SOUL, 16);

    private static MagicData mage(School s, int level, int prestige) {
        var d = new MagicData();
        assertTrue(d.bind(s, 0));
        d.setProgress(level, XpCurve.xpForLevel(level, prestige, MagicKits.progression()), prestige);
        return d;
    }

    @Test
    void everyItemSchoolMeetsItsArsenalTargetAndCommonUncommonKinds() {
        var catalog = MagicKits.bundled();
        var synced = KitCatalogNbt.read(KitCatalogNbt.write(catalog));
        for (var entry : EXPECTED_TOTALS.entrySet()) {
            SchoolDef school = catalog.schools().get(entry.getKey().id);
            assertNotNull(school, entry.getKey().id);
            assertFalse(school.arsenalTarget().isEmpty(), school.id() + " sets arsenal_target");
            int targetSum = school.arsenalTarget().values().stream().mapToInt(Integer::intValue).sum();
            assertEquals(entry.getValue(), targetSum, school.id() + " arsenal_target total");
            assertEquals(entry.getValue(), school.arsenal().size(), school.id() + " actual arsenal count");
            assertEquals(List.of(), KitRules.validate(school, catalog.moves()), school.id());
            assertEquals(school.arsenalTarget(), synced.schools().get(school.id()).arsenalTarget());

            for (ArsenalEntry item : school.arsenal()) {
                if (item.rarity() == ArsenalEntry.Rarity.COMMON || item.rarity() == ArsenalEntry.Rarity.UNCOMMON) {
                    assertFalse(item.kind().isEmpty(), item.id() + " must carry kind for sorting");
                }
                int expectedSpells = switch (item.rarity()) {
                    case COMMON -> 1;
                    case UNCOMMON -> 2;
                    case RARE -> school.path() == SchoolDef.Path.TRANSFORMATION ? 1 : 2;
                    case EPIC -> entry.getKey() == School.CELESTIAL_SPIRIT || school.path() == SchoolDef.Path.TRANSFORMATION ? 2 : 3;
                    case LEGENDARY -> entry.getKey() == School.CELESTIAL_SPIRIT || school.path() == SchoolDef.Path.TRANSFORMATION ? 2 : 4;
                };
                if (school.itemsOnly()) expectedSpells = Step38bRulesTest.linkedSpells(item);
                assertEquals(expectedSpells, ItemKits.spells(catalog, item).size(),
                        item.id() + " (" + item.rarity() + ") own item/partial spells");
                if (item.isSoul()) {
                    MoveDef partial = catalog.move(item.form());
                    MoveDef full = catalog.move(item.fullForm());
                    assertNotNull(partial, item.id() + " partial form");
                    assertNotNull(full, item.id() + " full form");
                    assertFalse(partial.behavior().flag("fly", false), partial.id() + " must never fly");
                    assertFalse(partial.behavior().flag("wings", false), partial.id() + " must never have flight wings");
                    assertEquals(4, LoadoutRules.formSpells(catalog, full).size(), item.id() + " 4 full-form spells");
                    assertFalse(school.poolMoves().contains(item.form()), item.form() + " stays out of pool_moves");
                }
            }
        }
    }

    @Test
    void kitRulesRejectsArsenalRarityMismatch() {
        var catalog = MagicKits.bundled();
        SchoolDef sword = catalog.schools().get(School.SWORD_MAGIC.id);
        var wrongTarget = new HashMap<>(sword.arsenalTarget());
        wrongTarget.put(ArsenalEntry.Rarity.COMMON, 99);
        var broken = new SchoolDef(sword.id(), sword.path(), sword.lostMagic(), sword.starterMoves(),
                sword.legacyKit(), sword.poolMoves(), sword.statWeights(), sword.grows(), sword.arsenal(),
                sword.role(), sword.fullForms(), sword.wip(), sword.lost(), wrongTarget);
        var problems = KitRules.validate(broken, catalog.moves());
        assertTrue(problems.stream().anyMatch(p -> p.contains("Common")), problems.toString());
    }

    @Test
    void allFortyEightSoulsHaveOwnBodiesAndLooks() {
        var slugs = new HashSet<>(Arrays.asList(SoulShapes.SLUGS));
        assertEquals(48, SoulShapes.SLUGS.length, "48 soul bodies in SoulShapes");
        assertEquals(48, slugs.size(), "unique soul slugs");
        var catalog = MagicKits.bundled();
        for (School s : List.of(School.DEMON, School.BEAST, School.ANIMAL_SOUL)) {
            for (ArsenalEntry soul : catalog.schools().get(s.id).arsenal()) {
                MoveDef partial = catalog.move(soul.form());
                MoveDef full = catalog.move(soul.fullForm());
                String lookFull = full.behavior().text("look", "");
                String lookPartial = partial.behavior().text("look", "");
                assertTrue(SoulShapes.is("arcaneguilds:" + lookFull), full.id() + " uses SoulShapes");
                assertTrue(SoulShapes.is("arcaneguilds:" + lookPartial) && SoulShapes.partial("arcaneguilds:" + lookPartial),
                        partial.id() + " uses partial SoulShapes");
                String slug = lookFull.substring("soul_".length());
                assertTrue(slugs.contains(slug), "SoulShapes.SLUGS contains " + slug);
            }
        }
        assertFalse(ItemLooks.BASE.isEmpty());
    }

    @Test
    void takeOverSoulsWorkLikeRequipItemsInLoadoutsAndCycleOrder() {
        var catalog = MagicKits.bundled();
        var d = mage(School.DEMON, 63, 1);
        String goblin = "arcaneguilds:soul_goblin";
        String kobold = "arcaneguilds:soul_kobold";
        assertTrue(ArsenalRules.grant(catalog, d, goblin));
        assertTrue(ArsenalRules.grant(catalog, d, kobold));

        // Partial spells and partial forms stay out of the normal bar and normal known cards.
        var knownIds = LoadoutRules.known(catalog, d).stream().map(MoveDef::id).toList();
        assertFalse(knownIds.contains("arcaneguilds:goblin_partial"), "Drawn soul partial form stays out of normal known");
        assertTrue(knownIds.contains("arcaneguilds:goblin_sneak_bite"), "Partial spell is known via shelf item");
        assertNotNull(LoadoutRules.problem(catalog, d, List.of("arcaneguilds:goblin_sneak_bite")),
                "Drawn soul spell cannot go in normal bar");

        // ItemKits treats collected souls as swappable items.
        assertEquals(goblin, ItemKits.next(catalog, d, ""));
        assertEquals(kobold, ItemKits.next(catalog, d, goblin));
        assertEquals("", ItemKits.next(catalog, d, kobold));

        var goblinEntry = ItemKits.item(catalog, d, goblin);
        assertTrue(ItemKits.isSoul(goblinEntry));
        assertEquals(List.of("arcaneguilds:goblin_sneak_bite"),
                ItemKits.spells(catalog, goblinEntry).stream().map(MoveDef::id).toList());
        var active = ItemKits.active(catalog, d, goblinEntry).stream().map(MoveDef::id).toList();
        assertEquals("arcaneguilds:goblin_sneak_bite", active.getFirst());

        // Base full form and soul full forms stay distinct and selectable.
        var fullIds = FormSlots.equippable(catalog, d).stream().map(MoveDef::id).toList();
        assertTrue(fullIds.contains("arcaneguilds:satan_soul_full"));
        assertTrue(fullIds.contains("arcaneguilds:goblin_full"));
        assertTrue(fullIds.contains("arcaneguilds:kobold_full"));
    }
}
