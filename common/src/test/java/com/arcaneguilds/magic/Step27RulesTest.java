package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.progress.Mastery;
import com.arcaneguilds.magic.progress.XpCurve;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

import org.junit.jupiter.api.Test;

import java.util.List;

/** Step 2.7: mastery (move levels since 2.11), moves that grow, Spell Scroll rules, the Arsenal shelf and schema 8. */
class Step27RulesTest {
    static final String EAGLE = "arcaneguilds:ice_make_eagle", SHIELD = "arcaneguilds:ice_make_shield",
            LANCE = "arcaneguilds:ice_make_lance", DRAGON = "arcaneguilds:ice_make_snow_dragon",
            APE = "arcaneguilds:creature_ape", TIGER = "arcaneguilds:creature_snow_tiger";

    private static MagicData mage(School s, int level, int prestige) {
        var d = new MagicData();
        assertTrue(d.bind(s, 0));
        d.setProgress(level, XpCurve.xpForLevel(level, prestige, MagicKits.progression()), prestige);
        return d;
    }

    @Test
    void moveLevelsFollowTheCharacterCurve() {
        // Step 2.11 (Evan, Dec 10): Levels 1-5 on the character XP curve (level^3 / 20), scaled to 2000 at Level 5.
        assertEquals(1, Mastery.level(0));
        assertEquals(1, Mastery.level(127));
        assertEquals(2, Mastery.level(128));
        assertEquals(3, Mastery.level(432));
        assertEquals(4, Mastery.level(1024));
        assertEquals(5, Mastery.level(2000));
        assertEquals(5, Mastery.level(50000));
        for (int lv = 2; lv <= 5; lv++) {
            double characterXp = Math.pow(lv, 3) / MagicKits.progression().xpDivisor();
            assertEquals(Math.round(characterXp * Mastery.USE_SCALE), Mastery.usesFor(lv), "same curve at Lv " + lv);
        }
        assertEquals(1, Mastery.toNext(127));
        assertEquals(304, Mastery.toNext(128));
        assertEquals(0, Mastery.toNext(2000));
        assertEquals(0.5f, Mastery.progress(280), 1e-6);
        assertEquals("Lv 2", Mastery.label(2));
    }

    @Test
    void eachLevelTakesOneManaOffButNeverBelowHalf() {
        assertEquals(8, Mastery.cost(8, 1));
        assertEquals(7, Mastery.cost(8, 2));
        assertEquals(5, Mastery.cost(8, 4));
        assertEquals(2, Mastery.cost(3, 4), "Half of 3, rounded up");
        assertEquals(0, Mastery.cost(0, 4));
        assertEquals(1.0f, Mastery.damageMultiplier(1));
        assertEquals(1.10f, Mastery.damageMultiplier(3), 1e-6);
        assertEquals(1.20f, Mastery.damageMultiplier(5), 1e-6);
        assertEquals(1.20f, Mastery.damageMultiplier(9), 1e-6, "Capped at Level 5");
        assertEquals(4, Mastery.cost(8, 5), "Level 5: half of 8");
    }

    @Test
    void oneUsePerCooldownWindow() {
        assertTrue(Mastery.counts(null, 100, 20));
        assertFalse(Mastery.counts(100L, 110, 20), "Same cast (area hit or damage over time)");
        assertTrue(Mastery.counts(100L, 120, 20));
        assertFalse(Mastery.counts(100L, 105, 0), "At least 10 ticks even with no cooldown");
    }

    @Test
    void masteryLowersTheCostTheMageReallyPays() {
        var d = mage(School.ICE_MAKE, 20, 0);
        var eagle = MagicKits.def(EAGLE);
        int base = eagle.cost();
        Mastery.addUses(null, d, eagle, 432);
        assertEquals(3, Mastery.level(d, eagle));
        assertEquals(Math.max((base + 1) / 2, base - 2), Mastery.cost(d, eagle));
        float before = d.mana();
        d.commit(eagle, 1000);
        assertEquals(before - Mastery.cost(d, eagle), d.mana(), 1e-4);
    }

    @Test
    void movesGrowFromTheirParentAtTwoStars() {
        var c = MagicKits.active();
        assertEquals(List.of(LANCE), MoveGrowth.children(c, EAGLE));
        assertEquals(List.of(DRAGON), MoveGrowth.children(c, SHIELD));
        assertEquals(2, MoveGrowth.growsAt(c, EAGLE));
        assertEquals(0, MoveGrowth.growsAt(c, LANCE), "Nothing grows from Lance yet");
        var d = mage(School.ICE_MAKE, 20, 0);
        assertTrue(MoveGrowth.due(c, d, EAGLE, 1).isEmpty(), "Not at Level 1");
        assertEquals(List.of(LANCE), MoveGrowth.due(c, d, EAGLE, 2));
        LoadoutRules.learn(c, d, LANCE);
        assertTrue(MoveGrowth.due(c, d, EAGLE, 3).isEmpty(), "Already learned");
        var fire = mage(School.FIRE, 20, 0);
        assertTrue(MoveGrowth.due(c, fire, EAGLE, 2).isEmpty(), "Another magic's growth");
    }

    @Test
    void scrollsTeachOnlyTheirOwnMagic() {
        var c = MagicKits.active();
        var lance = MagicKits.def(LANCE);
        var ice = mage(School.ICE_MAKE, 10, 0);
        var fire = mage(School.FIRE, 10, 0);
        assertNull(LoadoutRules.scrollProblem(c, ice, lance));
        assertTrue(LoadoutRules.scrollProblem(c, fire, lance).startsWith("Written in"), "Fire can't read it");
        assertNotNull(LoadoutRules.scrollProblem(c, new MagicData(), lance), "No magic yet");
        assertNotNull(LoadoutRules.scrollProblem(c, ice, MagicKits.def(EAGLE)), "Starters are known already");
        LoadoutRules.learn(c, ice, LANCE);
        assertEquals("You already know this move.", LoadoutRules.scrollProblem(c, ice, lance));
        assertNotNull(LoadoutRules.scrollProblem(c, ice, null));
    }

    @Test
    void arsenalHoldsMoreAtEachRank() {
        assertEquals(3, ArsenalRules.capacity(1, 0));
        assertEquals(5, ArsenalRules.capacity(50, 0));
        assertEquals(8, ArsenalRules.capacity(60, 0));
        assertEquals(12, ArsenalRules.capacity(70, 0));
        assertEquals(16, ArsenalRules.capacity(85, 0));
        assertEquals(16, ArsenalRules.capacity(1, 2), "Prestige keeps 16");
        assertEquals("C", ArsenalRules.rankFor(4));
        assertEquals("S", ArsenalRules.rankFor(16));
    }

    @Test
    void arsenalTakesOnlyYourMagicsEntries() {
        var c = MagicKits.active();
        var d = mage(School.ICE_MAKE, 10, 0);
        assertTrue(ArsenalRules.grant(c, d, TIGER));
        assertFalse(ArsenalRules.grant(c, d, TIGER), "Once each");
        assertNotNull(ArsenalRules.problem(c, d, "arcaneguilds:no_such_entry"));
        var fire = mage(School.FIRE, 10, 0);
        assertNotNull(ArsenalRules.problem(c, fire, APE), "Another magic's entry");
        assertTrue(ArsenalRules.grant(c, d, APE));
        assertEquals(2, ArsenalRules.shelf(c, d).size());
        assertEquals("Snow Tiger", ArsenalRules.shelf(c, d).getFirst().title());
        assertTrue(ArsenalRules.remove(d, APE));
        assertEquals(1, ArsenalRules.shelf(c, d).size());
    }

    @Test
    void schemaSevenSavesGainAnEmptyCollectionAndEightRoundTrips() {
        var s7 = new CompoundTag();
        s7.putInt("ledger_schema", 7);
        s7.putString("school", School.ICE_MAKE.id);
        var d = MagicData.CODEC.parse(NbtOps.INSTANCE, s7).getOrThrow();
        assertEquals(MagicData.Collection.EMPTY, d.collection());
        Mastery.addUses(null, d, MagicKits.def(EAGLE), 30);
        ArsenalRules.grant(MagicKits.active(), d, TIGER);
        var tag = (CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow();
        assertEquals(10, MagicData.SCHEMA);
        assertEquals(MagicData.SCHEMA, tag.getInt("ledger_schema"));
        assertTrue(tag.contains("collection"), "Own nested block");
        var back = MagicData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals(30, back.collection().uses(EAGLE));
        assertEquals(List.of(TIGER), back.collection().arsenal());
        assertTrue(back.rebind(School.FIRE));
        assertEquals(30, back.collection().uses(EAGLE), "An op rebind keeps mastery");
        assertTrue(back.unbind());
        assertEquals(MagicData.Collection.EMPTY, back.collection(), "A full reset clears it");
    }
}
