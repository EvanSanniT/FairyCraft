package com.arcaneguilds.magic;

import com.arcaneguilds.land.HolderShop;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.KitCatalogNbt;
import com.arcaneguilds.magic.kit.KitRules;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.progress.XpCurve;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Holder items (Evan, Dec 24): every spell of Guns Magic belongs to a gun. */
class HolderItemsTest {
    private static final String NS = "arcaneguilds:";
    private static final String IRON = NS + "gun_iron_pistol", BRASS = NS + "gun_brass_revolver",
            OAK = NS + "gun_oak_musket", SCOUT = NS + "gun_scout_carbine", BISCA = NS + "gun_bisca_rifle",
            VIPERS = NS + "gun_twin_vipers";
    private static final String HOMING = NS + "homing_shot", TORNADO = NS + "tornado_shot", VAULT = NS + "pool_p8_recoil_vault",
            SNAP = NS + "iron_pistol_snap_shot", QUICK_SIX = NS + "brass_revolver_quick_six",
            COVER = NS + "pool_p8_covering_fire", RICOCHET = NS + "ricochet", SNIPER = NS + "sniper_shot", RAPID = NS + "rapid_fire";

    private final KitCatalog catalog = MagicKits.active();

    private static MagicData gunner(int level) {
        var d = new MagicData();
        assertTrue(d.bind(School.GUNS_MAGIC, 0));
        d.setProgress(level, XpCurve.xpForLevel(level, 0, MagicKits.progression()), 0);
        return d;
    }

    private static List<String> ids(List<MoveDef> moves) {
        return moves.stream().map(MoveDef::id).toList();
    }

    private static List<String> items(List<ArsenalEntry> items) {
        return items.stream().map(ArsenalEntry::id).toList();
    }

    private List<String> bar(MagicData d, String item) {
        return ids(ItemKits.active(catalog, d, ItemKits.item(catalog, d, item)));
    }

    private static MagicData reload(MagicData d) {
        return MagicData.CODEC.parse(NbtOps.INSTANCE, MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow()).getOrThrow();
    }

    @Test
    void startingGunsLeaveTheShelfItsNormalRoom() {
        var d = gunner(1);
        assertEquals(ArsenalRules.capacity(1, 0) + 2, ArsenalRules.capacity(d));
        for (String id : List.of(OAK, SCOUT, BISCA)) assertTrue(ArsenalRules.grant(catalog, d, id), id);
        assertFalse(ArsenalRules.grant(catalog, d, VIPERS), "Full at Rank D");
    }

    @Test
    void everyGunSpellSitsOnOneGun() {
        var guns = catalog.schools().get(School.GUNS_MAGIC.id);
        assertTrue(guns.itemsOnly());
        assertEquals(List.of(), KitRules.validate(guns, catalog.moves()));
        var seen = new HashSet<String>();
        for (var gun : guns.arsenal())
            for (var m : ItemKits.spells(catalog, gun)) {
                assertTrue(seen.add(m.id()), m.id());
                assertFalse(m.needsItem(), m.id() + " casts from its gun, not from a focus");
            }
        for (var m : catalog.moves().values())
            if (guns.id().equals(m.school()) && !guns.movementMoves().contains(m.id()) && !m.behavior().flag("weapon_art", false))
                assertTrue(seen.contains(m.id()), m.id() + " sits on no gun");
        assertEquals(73, seen.size());
        assertTrue(PoolLadder.laddered(guns).isEmpty(), "No scroll ladder: a scroll can't teach a gun spell without its gun");
        assertEquals(guns.startItems(), KitCatalogNbt.read(KitCatalogNbt.write(catalog)).schools().get(guns.id()).startItems());
    }

    @Test
    void aNewGunnerStartsWithTwoCommonGunsAndNoLooseSpells() {
        var d = gunner(1);
        assertEquals(List.of(IRON, BRASS), items(ArsenalRules.shelf(catalog, d)));
        assertEquals(0, d.pending, "No focus to claim");
        assertEquals(List.of(), LoadoutRules.active(catalog, d), "Empty hands cast nothing");
        assertEquals(List.of(HOMING, VAULT), bar(d, IRON));
        assertEquals(List.of(TORNADO, QUICK_SIX), bar(d, BRASS));
        assertNotNull(LoadoutRules.problem(catalog, d, List.of(HOMING)));
        assertTrue(HolderItems.start(catalog, d).isEmpty(), "Only once");
        for (String start : List.of(IRON, BRASS))
            assertTrue(ItemKits.spells(catalog, ItemKits.item(catalog, d, start)).stream().anyMatch(m -> m.damage() > 0));
    }

    @Test
    void weaponLevelsAndScrollsOpenTheOtherSpells() {
        var d = gunner(1);
        var iron = ItemKits.item(catalog, d, IRON);
        assertEquals(List.of(SNAP, COVER), ids(HolderItems.closed(catalog, d)));
        assertNotNull(LoadoutRules.scrollProblem(catalog, d, catalog.move(HOMING)), "Open already");
        assertTrue(LoadoutRules.scrollProblem(catalog, d, catalog.move(RICOCHET)).contains("Twin Vipers"), "Needs its gun");
        assertNull(LoadoutRules.scrollProblem(catalog, d, catalog.move(SNAP)));
        assertTrue(LoadoutRules.learn(catalog, d, SNAP));
        assertEquals(3, HolderItems.opened(catalog, d, iron).size());

        var e = gunner(1);
        e.setCollection(new MagicData.Collection(Map.of(), e.collection().arsenal(), Map.of(IRON, 128),
                List.of(), e.collection().linked()));
        assertEquals(List.of(HOMING, VAULT, SNAP), ids(HolderItems.opened(catalog, e, iron)), "Weapon level 2");
        assertEquals(List.of(1, 1, 2, 3, 4), List.of(0, 1, 2, 3, 4).stream().map(HolderItems::opensAt).toList());
    }

    @Test
    void theBarTakesOneSpellOfAnotherCarriedGun() {
        var d = gunner(60);   // four slots
        ArsenalRules.grant(catalog, d, OAK);
        var iron = ItemKits.item(catalog, d, IRON);
        assertEquals(List.of(HOMING, VAULT, TORNADO), bar(d, IRON), "Its own spells, then one quick draw");
        assertNotNull(ItemKits.problem(catalog, d, iron, List.of(HOMING, TORNADO, QUICK_SIX)), "Never two");
        assertNotNull(ItemKits.problem(catalog, d, iron, List.of(HOMING, SNIPER)), "Not a gun they don't have");
        assertTrue(ItemKits.set(catalog, d, iron, List.of(QUICK_SIX, HOMING)));
        assertEquals(List.of(QUICK_SIX, HOMING, VAULT), bar(d, IRON), "Open spells fill what is left");
        assertTrue(ItemKits.quickDraw(catalog, d, catalog.move(QUICK_SIX)));
        assertFalse(ItemKits.quickDraw(catalog, d, catalog.move(COVER)), "Not open yet");
    }

    @Test
    void fourGunsAreCarriedAndCycledBothWays() {
        var d = gunner(100);
        for (String gun : List.of(OAK, SCOUT, BISCA)) assertTrue(ArsenalRules.grant(catalog, d, gun));
        assertEquals(List.of(IRON, BRASS, OAK, SCOUT), items(HolderItems.carried(catalog, d)));
        assertFalse(ItemKits.quickDraw(catalog, d, catalog.move(SNIPER)), "Bisca's Rifle stays home");
        assertTrue(HolderItems.carry(catalog, d, 1, BISCA));
        assertEquals(List.of(IRON, BISCA, OAK, SCOUT), items(HolderItems.carried(catalog, d)));
        assertTrue(HolderItems.carry(catalog, d, 0, SCOUT));
        assertEquals(List.of(SCOUT, BISCA, OAK, IRON), items(HolderItems.carried(catalog, d)), "They trade places");
        assertFalse(HolderItems.carry(catalog, d, 0, VIPERS), "Not on the shelf");
        assertFalse(HolderItems.carry(catalog, d, 4, BRASS));
        var copy = reload(d);
        assertEquals(List.of(SCOUT, BISCA, OAK, IRON), items(HolderItems.carried(catalog, copy)));
        assertEquals(SCOUT, ItemKits.next(catalog, d, ""));
        assertEquals("", ItemKits.next(catalog, d, IRON));
        assertEquals(IRON, ItemKits.previous(catalog, d, ""));
        assertEquals("", ItemKits.previous(catalog, d, SCOUT));
    }

    @Test
    void anOlderSaveKeepsEverySpellOnItsBar() {
        var loadout = new CompoundTag();
        var old = new MagicData.Loadout(List.of(RICOCHET, HOMING, SNIPER), List.of(), List.of(RICOCHET, SNIPER, RAPID));
        loadout.put("loadout", MagicData.Loadout.CODEC.encodeStart(NbtOps.INSTANCE, old).getOrThrow());
        loadout.putString("school", School.GUNS_MAGIC.id);
        loadout.putInt("ledger_schema", 11);
        var d = MagicData.CODEC.parse(NbtOps.INSTANCE, loadout).getOrThrow();
        d.setCollection(d.collection().withArsenal(List.of(OAK, SCOUT, NS + "gun_buckshot_pistol")));   // rank D: full
        var added = items(HolderItems.start(catalog, d));
        assertEquals(List.of(VIPERS, IRON, BISCA, BRASS), added, "An Epic gun and a full shelf don't matter");
        assertEquals(List.of(VIPERS, IRON, BISCA), items(HolderItems.carried(catalog, d)).subList(0, 3), "In hand's reach");
        for (String spell : List.of(RICOCHET, HOMING, SNIPER)) assertTrue(LoadoutRules.known(catalog, d).contains(catalog.move(spell)), spell);
        assertTrue(bar(d, VIPERS).contains(RICOCHET));
        assertFalse(LoadoutRules.known(catalog, d).contains(catalog.move(RAPID)));

        var again = reload(d);
        assertTrue(HolderItems.start(catalog, again).isEmpty(), "Safe to run twice");
        assertEquals(d.collection().arsenal(), again.collection().arsenal());
        again.setProgress(100, XpCurve.xpForLevel(100, 0, MagicKits.progression()), 0);
        ArsenalRules.grant(catalog, again, NS + "gun_twin_hunter");
        assertTrue(LoadoutRules.known(catalog, again).contains(catalog.move(RAPID)), "A spell they knew is open when its gun turns up");
    }

    @Test
    void theShopSellsCommonsUncommonsAndOneRareADay() {
        var guns = catalog.schools().get(School.GUNS_MAGIC.id);
        var rares = new HashSet<String>();
        for (long day = 20_000; day < 20_005; day++) {
            var stock = HolderShop.stock(guns, day);
            assertEquals(11, stock.size());
            assertTrue(stock.stream().allMatch(e -> HolderShop.price(e.rarity()) > 0), "Never Epic or Legendary");
            stock.stream().filter(e -> e.rarity() == Rarity.RARE).forEach(e -> rares.add(e.id()));
        }
        assertEquals(5, rares.size(), "Each Rare gets its day");
        assertEquals(List.of(20_000, 60_000, 200_000, 0, 0), java.util.Arrays.stream(Rarity.values()).map(HolderShop::price).toList());
        assertTrue(HolderShop.stock(catalog.schools().get(School.FIRE.id), 1).isEmpty());
    }

    /** Cards and Requip follow the same rules as guns: one item for every spell, and start items that can fight. */
    @Test
    void everyItemSchoolStartsReadyToFight() {
        for (var school : catalog.schools().values()) {
            if (!school.itemsOnly()) continue;
            assertEquals(2, school.startItems().size(), school.id());
            for (String id : school.startItems()) {
                var item = school.arsenalEntry(id);
                assertEquals(id.equals(NS + "key_taurus") ? ArsenalEntry.Rarity.EPIC : id.equals(NS + "key_canis_minor")
                        ? ArsenalEntry.Rarity.RARE : school.arsenal().size() == 5 && id.equals(school.startItems().getLast())
                        ? ArsenalEntry.Rarity.UNCOMMON : ArsenalEntry.Rarity.COMMON, item.rarity(), id);
                var spells = ItemKits.spells(catalog, item);
                assertTrue(spells.subList(0, 2).stream().anyMatch(m -> m.damage() > 0), id + " opens with an attack");
            }
        }
    }

    @Test
    void oldRequipMagesKeepTheirBar() {
        String moon = NS + "black_wing_moon_flash", storm = NS + "requip_sword_storm";
        var d = new MagicData();
        assertTrue(d.bind(School.SWORD_MAGIC, 0));
        d.setProgress(90, XpCurve.xpForLevel(90, 0, MagicKits.progression()), 0);
        d.setCollection(MagicData.Collection.EMPTY);   // a save from before items
        d.setLoadout(new MagicData.Loadout(List.of(moon, storm), List.of(), List.of(storm)));
        HolderItems.start(catalog, d);
        assertEquals(moon, bar(d, NS + "armor_black_wing").getFirst());
        assertEquals(storm, bar(d, NS + "armor_nakagami").getFirst(), "Even a Legendary armour comes with its spell");
    }
}
