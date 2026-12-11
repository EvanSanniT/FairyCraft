package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.progress.XpCurve;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;

/** Step 2.6: slots by rank, what may go in them, presets and the schema 7 block. */
class LoadoutRulesTest {
    static final String EAGLE = "arcaneguilds:ice_make_eagle", SHIELD = "arcaneguilds:ice_make_shield",
            DRAGON = "arcaneguilds:ice_make_snow_dragon";

    private static MagicData mage(School s, int level, int prestige) {
        var d = new MagicData();
        assertTrue(d.bind(s, 0));
        d.setProgress(level, XpCurve.xpForLevel(level, prestige, MagicKits.progression()), prestige);
        return d;
    }

    private static List<String> ids(List<MoveDef> moves) {
        return moves.stream().map(MoveDef::id).toList();
    }

    @Test
    void slotsGrowWithRankAndPrestigeKeepsFour() {
        assertEquals(2, LoadoutRules.slots(1, 0));
        assertEquals(2, LoadoutRules.slots(49, 0));
        assertEquals(3, LoadoutRules.slots(50, 0), "Rank C");
        assertEquals(4, LoadoutRules.slots(60, 0), "Rank B");
        assertEquals(4, LoadoutRules.slots(100, 0));
        assertEquals(4, LoadoutRules.slots(1, 1), "A prestiged mage starts over at D but keeps 4");
        assertEquals("C", LoadoutRules.rankFor(3));
        assertEquals("B", LoadoutRules.rankFor(4));
    }

    @Test
    void startersCastUntilAMageSavesALoadout() {
        var c = MagicKits.active();
        var d = mage(School.ICE_MAKE, 1, 0);
        assertEquals(List.of(EAGLE, SHIELD), ids(LoadoutRules.active(c, d)));
        assertEquals(EAGLE, Casting.slotDef(d, 1).id());
        assertEquals(SHIELD, Casting.slotDef(d, 2).id());
        assertNull(Casting.slotDef(d, 3), "No third slot at D");
    }

    @Test
    void onlyLearnedMovesOfYourOwnMagic() {
        var c = MagicKits.active();
        var d = mage(School.ICE_MAKE, 55, 0);
        assertNotNull(LoadoutRules.problem(c, d, List.of(EAGLE, SHIELD, DRAGON)), "Snow Dragon not learned yet");
        assertFalse(LoadoutRules.learn(c, d, "arcaneguilds:soul_extinctor"), "Another magic's move");
        assertFalse(LoadoutRules.learn(c, d, "arcaneguilds:no_such_move"));
        assertTrue(LoadoutRules.learn(c, d, DRAGON));
        assertTrue(LoadoutRules.learn(c, d, DRAGON), "Learning twice is harmless");
        assertEquals(1, d.loadout().learned().size());
        assertEquals(List.of(EAGLE, SHIELD, DRAGON), ids(LoadoutRules.known(c, d)));
        assertNull(LoadoutRules.problem(c, d, List.of(DRAGON, EAGLE, SHIELD)));
        assertTrue(LoadoutRules.set(c, d, List.of(DRAGON, EAGLE, SHIELD)));
        assertEquals(DRAGON, Casting.slotDef(d, 1).id(), "Slot order is the player's");
        assertEquals(SHIELD, Casting.slotDef(d, 3).id(), "Slot 3 casts at rank C");
        assertNotNull(LoadoutRules.problem(c, d, List.of(EAGLE, EAGLE)), "Duplicates");
        assertNotNull(LoadoutRules.problem(c, d, List.of()), "Empty");
        assertNotNull(LoadoutRules.problem(c, d, List.of(EAGLE, "arcaneguilds:soul_extinctor")), "Foreign move");
    }

    @Test
    void aRankDMageCannotCarryThree() {
        var c = MagicKits.active();
        var d = mage(School.ICE_MAKE, 10, 0);
        assertTrue(LoadoutRules.learn(c, d, DRAGON));
        assertNotNull(LoadoutRules.problem(c, d, List.of(EAGLE, SHIELD, DRAGON)));
        assertFalse(LoadoutRules.set(c, d, List.of(EAGLE, SHIELD, DRAGON)));
        assertTrue(LoadoutRules.set(c, d, List.of(DRAGON, SHIELD)));
        assertEquals(List.of(DRAGON, SHIELD), ids(LoadoutRules.active(c, d)));
    }

    @Test
    void savedThreeCutToTwoWithoutLosingTheSave() {
        var c = MagicKits.active();
        var d = mage(School.ICE_MAKE, 55, 0);
        LoadoutRules.learn(c, d, DRAGON);
        assertTrue(LoadoutRules.set(c, d, List.of(EAGLE, SHIELD, DRAGON)));
        d.setProgress(1, 0, 1); // prestige keeps 4
        assertEquals(3, LoadoutRules.active(c, d).size());
        d.setProgress(20, XpCurve.xpForLevel(20, 0, MagicKits.progression()), 0); // an op drops the level
        assertEquals(List.of(EAGLE, SHIELD), ids(LoadoutRules.active(c, d)), "Extras wait, not deleted");
        assertEquals(3, d.loadout().slots().size());
    }

    @Test
    void forgettingAMoveTakesItOutOfItsSlot() {
        var c = MagicKits.active();
        var d = mage(School.ICE_MAKE, 55, 0);
        LoadoutRules.learn(c, d, DRAGON);
        LoadoutRules.set(c, d, List.of(DRAGON, EAGLE));
        assertTrue(LoadoutRules.forget(d, DRAGON));
        assertFalse(LoadoutRules.forget(d, DRAGON));
        assertEquals(List.of(EAGLE), d.loadout().slots());
        assertEquals(List.of(EAGLE), ids(LoadoutRules.active(c, d)));
    }

    @Test
    void oneSignatureMoveAtATime() {
        var base = MagicKits.active();
        var moves = new LinkedHashMap<>(base.moves());
        moves.put(DRAGON, signature(base.move(DRAGON)));
        moves.put(EAGLE, signature(base.move(EAGLE)));
        var c = new KitCatalog(moves, base.schools(), List.of());
        var d = mage(School.ICE_MAKE, 60, 0);
        LoadoutRules.learn(c, d, DRAGON);
        assertEquals("Only one signature move at a time.", LoadoutRules.problem(c, d, List.of(EAGLE, DRAGON)));
        assertNull(LoadoutRules.problem(c, d, List.of(EAGLE, SHIELD)));
        assertNull(LoadoutRules.problem(c, d, List.of(DRAGON, SHIELD)));
    }

    @Test
    void presetsSaveAndLoad() {
        var c = MagicKits.active();
        var d = mage(School.ICE_MAKE, 55, 0);
        LoadoutRules.learn(c, d, DRAGON);
        LoadoutRules.set(c, d, List.of(DRAGON, SHIELD, EAGLE));
        assertTrue(LoadoutRules.savePreset(c, d, 2));
        assertFalse(LoadoutRules.savePreset(c, d, 3), "Only 3 presets");
        LoadoutRules.set(c, d, List.of(EAGLE, SHIELD));
        assertFalse(LoadoutRules.loadPreset(c, d, 0), "Empty preset");
        assertTrue(LoadoutRules.loadPreset(c, d, 2));
        assertEquals(List.of(DRAGON, SHIELD, EAGLE), d.loadout().slots());
    }

    @Test
    void schemaSixSavesGainAnEmptyLoadoutAndSevenRoundTrips() {
        var s6 = new CompoundTag();
        s6.putInt("ledger_schema", 6);
        s6.putString("school", School.ICE_MAKE.id);
        s6.putInt("level", 55);
        s6.putLong("xp", XpCurve.xpForLevel(55, 0, MagicKits.progression()));
        var d = MagicData.CODEC.parse(NbtOps.INSTANCE, s6).getOrThrow();
        assertEquals(MagicData.Loadout.EMPTY, d.loadout());
        assertEquals(List.of(EAGLE, SHIELD), ids(LoadoutRules.active(MagicKits.active(), d)), "Old saves cast their starters");
        var c = MagicKits.active();
        LoadoutRules.learn(c, d, DRAGON);
        LoadoutRules.set(c, d, List.of(DRAGON, EAGLE, SHIELD));
        LoadoutRules.savePreset(c, d, 1);
        var tag = (CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow();
        assertEquals(MagicData.SCHEMA, tag.getInt("ledger_schema"));
        assertTrue(tag.contains("loadout"), "Own nested block");
        var back = MagicData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals(d.loadout(), back.loadout());
        assertEquals(List.of(DRAGON, EAGLE, SHIELD), back.loadout().presets().get(1));
        assertTrue(back.rebind(School.FIRE));
        assertEquals(MagicData.Loadout.EMPTY, back.loadout(), "A new magic starts with its own starters");
    }

    private static MoveDef signature(MoveDef m) {
        return new MoveDef(m.id(), m.school(), m.slot(), m.role(), m.shape(), m.charge(), m.windupTicks(), m.cost(),
                m.cooldownTicks(), m.damage(), m.range(), m.radius(), m.maxTargets(), m.requiresItems(),
                m.inventoryFocus(), m.form(), m.title(), m.behavior(), m.fx(), m.element(), m.damageType(), true);
    }
}
