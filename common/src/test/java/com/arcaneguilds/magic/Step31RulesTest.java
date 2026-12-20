package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.*;
import com.arcaneguilds.magic.progress.Stat;
import net.minecraft.nbt.NbtOps;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class Step31RulesTest {
    @Test void rosterIsDiscoverableOnlyAndUsesValidRoleWeights() {
        int count = 0;
        for (School school : School.values()) {
            if (!school.lostMagic) continue;
            count++;
            var kit = MagicKits.bundled().schools().get(school.id);
            assertTrue(kit.lostMagic());
            assertFalse(new MagicData().bind(school, 0));
            assertEquals(2, kit.starterMoves().size());
            assertEquals(10, PoolLadder.laddered(kit).size(), "2 pool moves + 8 from pool wave A (step 4.6)");
            assertTrue(com.arcaneguilds.magic.kit.Elements.VALID_ELEMENTS.contains(kit.lost().element()));
            assertEquals(List.of(), com.arcaneguilds.magic.kit.KitRules.validate(kit, MagicKits.bundled().moves()));
        }
        assertEquals(15, count);
    }

    @Test void switchPreservesProgressButDropsTheEntireOldKit() {
        for (boolean manual : new boolean[]{false, true}) {
            var d = new MagicData();
            d.bind(School.DEMON, 0);
            d.setProgress(70, 120, 3);
            d.setManualStats(manual, manual ? 4 : 0);
            d.setStat(Stat.ETHERNANO, 52);
            d.earnJewel(110);
            // setProgress stores lifetime XP clamped to the level's minimum, so compare against what the mage really has.
            long xpBefore = d.xp();
            var stats = d.statsView();
            var records = new MagicData.Records(22, 9, 3, 1, 70, List.of("raid_one"));
            d.setRecords(records);
            d.setForms(new MagicData.Forms("old", List.of("old")));
            d.setCollection(new MagicData.Collection(Map.of("old", 44), List.of("old")));
            d.setLost(d.lost().withOffer(School.FIRE_DRAGON_SLAYER.id, 71, "shrine", 1));
            LostMagic.switchSchool(d, School.FIRE_DRAGON_SLAYER);
            if (!manual) d.recomputeAutoStats(MagicKits.stats());
            var back = MagicData.CODEC.parse(NbtOps.INSTANCE, MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow()).getOrThrow();
            assertEquals(52, back.stat(Stat.ETHERNANO));
            if (manual) assertEquals(stats, back.statsView());
            assertEquals(70, back.level()); assertEquals(xpBefore, back.xp());
            assertEquals(3, back.prestige()); assertEquals(110, back.jewel());
            assertEquals(records, back.records());
            assertEquals(MagicData.Collection.EMPTY, back.collection());
            assertEquals(MagicData.Forms.EMPTY, back.forms());
            assertEquals(1, back.lost().generation());
            assertEquals(MagicKits.bundled().schools().get(back.schoolId()).starterMoves(), back.loadout().slots());
        }
    }

    @Test void godExceptionsAndPoweredSlayersApplyInBothDirections() {
        for (String pair : List.of("fire", "sky", "lightning")) {
            var dragon = School.find("arcaneguilds:" + pair + "_dragon_slayer");
            var god = School.find("arcaneguilds:" + pair + "_god_slayer");
            var dr = LostMagic.rules(dragon); var gr = LostMagic.rules(god);
            assertFalse(SlayerPassives.immune(dr, dr.element(), god.id, true, false, false));
            assertTrue(SlayerPassives.immune(gr, gr.element(), dragon.id, true, false, false));
            assertTrue(SlayerPassives.immune(dr, dr.element(), School.FIRE.id, false, false, true));
            assertFalse(SlayerPassives.immune(gr, gr.element(), dragon.id, true, true, false));
            assertFalse(SlayerPassives.immune(gr, gr.element(), dragon.id, true, false, true));
        }
    }

    @Test void thirdHitWithinRollingWindowMakesSlayerFullFor200Ticks() {
        var w = new SlayerPassives.Meals(School.FIRE_DRAGON_SLAYER);
        assertTrue(w.hit(0)); assertTrue(w.hit(190)); assertTrue(w.hit(201));
        assertFalse(w.full(201)); assertTrue(w.hit(250)); assertTrue(w.full(250));
        assertFalse(w.hit(449)); assertTrue(w.hit(450)); assertFalse(w.full(450));
    }

    @Test void offersExpireAndDeclinesAreSourceSpecific() {
        var l = MagicData.Lost.EMPTY.withOffer(School.CRASH.id, 700, "tome:a", 0);
        assertTrue(l.pending(699)); assertFalse(l.pending(700));
        assertEquals(List.of("tome:a"), l.dismiss(true).declined());
        assertTrue(l.dismiss(false).declined().isEmpty());
    }
}
