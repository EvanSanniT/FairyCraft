package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.kit.KitRules;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.progress.XpCurve;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;

/**
 * Step 2.11 (Evan picked all five, Dec 9): each full transformation brings one spell that only casts in it
 * (Evil Spark in Satan Soul, Beast Soul: Rampage in Beast Soul), and Beast Soul grows the mage with its own look.
 */
class Step211RulesTest {
    static final String SATAN_FULL = "arcaneguilds:satan_soul_full", BEAST_FULL = "arcaneguilds:beast_soul_full",
            SPARK = "arcaneguilds:evil_spark", RAMPAGE = "arcaneguilds:beast_soul_rampage",
            EXTINCTOR = "arcaneguilds:soul_extinctor", EVIL = "arcaneguilds:evil_explosion";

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
    void eachFullFormHasOneSpellOfItsOwn() {
        var c = MagicKits.active();
        assertTrue(LoadoutRules.belongsTo(c.move(SPARK), c.move(SATAN_FULL)), "Evil Spark is Satan Soul's");
        assertTrue(LoadoutRules.belongsTo(c.move(RAMPAGE), c.move(BEAST_FULL)), "Rampage is Beast Soul's");
        assertFalse(LoadoutRules.belongsTo(c.move(SPARK), c.move(BEAST_FULL)));
    }

    @Test
    void theSpellComesWithTheFormAtPrestigeOne() {
        var c = MagicKits.active();
        assertFalse(LoadoutRules.known(c, mage(School.DEMON, 63, 0)).contains(c.move(SPARK)), "Not before Prestige I");
        var d = mage(School.DEMON, 20, 1);
        assertTrue(LoadoutRules.known(c, d).contains(c.move(SPARK)), "Known once Satan Soul can be equipped");
        assertFalse(LoadoutRules.known(c, d).contains(c.move(RAMPAGE)), "Not another magic's spell");
        assertEquals(List.of(EXTINCTOR, EVIL), ids(LoadoutRules.active(c, d)), "Never in the normal bar");
        assertNotNull(LoadoutRules.problem(c, d, List.of(SPARK, EXTINCTOR)), "Can't be slotted outside the form");
        assertEquals(SPARK, LoadoutRules.activeInForm(c, d, c.move(SATAN_FULL)).getFirst().id(),
                "First on the bar in full Satan Soul");
        var beast = mage(School.BEAST, 20, 1);
        assertEquals(RAMPAGE, LoadoutRules.activeInForm(c, beast, c.move(BEAST_FULL)).getFirst().id(),
                "First on the bar in Beast Soul");
    }

    @Test
    void beastSoulHasItsOwnLookAndSize() {
        var b = MagicKits.def(BEAST_FULL).behavior();
        assertEquals("beast_soul", b.text("look", ""), "Fur, horns and claws (PlayerFormLayer)");
        assertEquals(1.2, b.num("scale", 1.0), 1e-9, "About a fifth bigger");
        assertEquals(1.15, MagicKits.def(SATAN_FULL).behavior().num("scale", 1.0), 1e-9,
                "Full Satan Soul is a bit bigger than the partial form (Evan, Dec 11: full forms look clearly different)");
    }

    @Test
    void aFullFormSpellMustNameAFullFormOfItsMagic() {
        var live = MagicKits.active();
        var moves = new HashMap<>(live.moves());
        var spark = live.move(SPARK);
        // The same spell pointed at Iron Bull, a partial form: not allowed.
        moves.put(SPARK, new MoveDef(spark.id(), spark.school(), spark.slot(), spark.role(), spark.shape(),
                spark.charge(), spark.windupTicks(), spark.cost(), spark.cooldownTicks(), spark.damage(),
                spark.range(), spark.radius(), spark.maxTargets(), spark.requiresItems(), spark.inventoryFocus(),
                "arcaneguilds:beast_arm", spark.title(), spark.behavior(), spark.fx(), spark.element(),
                spark.damageType(), spark.signature()));
        var found = KitRules.validate(live.schools().get(School.DEMON.id), moves);
        assertTrue(found.stream().anyMatch(p -> p.contains("full-form spell")), found.toString());
        assertTrue(KitRules.validate(live.schools().get(School.DEMON.id), live.moves()).isEmpty());
    }

    @Test
    void aquariusSplashesItsCasterUntilLevelFive() {
        // Evan (Dec 10): "that's funny, leave it in", and a Level 5 Aquarius no longer hurts you.
        var aquarius = MagicKits.def("arcaneguilds:open_gate_aquarius");
        double self = aquarius.behavior().num("self_damage", 0);
        assertTrue(self > 0, "Aquarius keeps her temper");
        for (int lv = 1; lv < 5; lv++)
            assertTrue(com.arcaneguilds.magic.behavior.SummonBehavior.splashesCaster(self, lv), "Splashes at Lv " + lv);
        assertFalse(com.arcaneguilds.magic.behavior.SummonBehavior.splashesCaster(self, 5), "Not once mastered");
        var taurus = MagicKits.def("arcaneguilds:open_gate_taurus");
        assertFalse(com.arcaneguilds.magic.behavior.SummonBehavior.splashesCaster(
                taurus.behavior().num("self_damage", 0), 1), "Taurus never hurts his caster");
        // No other move hurts its caster.
        for (var m : MagicKits.active().moves().values())
            if (!m.id().equals(aquarius.id()))
                assertEquals(0.0, m.behavior().num("self_damage", 0), 1e-9, m.id() + " must not hurt its caster");
    }

    @Test
    void eachFullFormNowHasTwoSpellsInOrder() {
        // Step 2.12 (Evan picked the names): Demon Blast and Beast Soul: Charge; the goal is four per form.
        var c = MagicKits.active();
        assertEquals(List.of(SPARK, "arcaneguilds:demon_blast"),
                ids(LoadoutRules.activeInForm(c, mage(School.DEMON, 20, 1), c.move(SATAN_FULL))).subList(0, 2));
        assertEquals(List.of(RAMPAGE, "arcaneguilds:beast_soul_charge"),
                ids(LoadoutRules.activeInForm(c, mage(School.BEAST, 20, 1), c.move(BEAST_FULL))).subList(0, 2));
    }

    @Test
    void eachFullFormHoldsFourSpellsOfItsOwn() {
        // Step 2.13 (Evan, Dec 10): a full form holds 4 spells of its own, filling every slot.
        var c = MagicKits.active();
        assertEquals(List.of(SPARK, "arcaneguilds:demon_blast", "arcaneguilds:darkness_wave", "arcaneguilds:demon_grip"),
                ids(LoadoutRules.formSpells(c, c.move(SATAN_FULL))));
        assertEquals(List.of(RAMPAGE, "arcaneguilds:beast_soul_charge", "arcaneguilds:beast_soul_roar",
                "arcaneguilds:beast_soul_iron_hide"), ids(LoadoutRules.formSpells(c, c.move(BEAST_FULL))));
        assertEquals(LoadoutRules.FULL_FORM_SPELLS, LoadoutRules.formSpells(c, c.move(SATAN_FULL)).size());
        assertEquals(ids(LoadoutRules.formSpells(c, c.move(BEAST_FULL))),
                ids(LoadoutRules.activeInForm(c, mage(School.BEAST, 20, 1), c.move(BEAST_FULL))),
                "Unsaved, the bar in Beast Soul is its own four spells");
        // Step 3.12b (Evan, Dec 11): Iron Hide raises 5 iron plates for 3 s (each hit removes 1 plate and is blocked).
        assertEquals(5, c.move("arcaneguilds:beast_soul_iron_hide").behavior().integer("plates", 0),
                "Iron Hide carries 5 plates");
        assertEquals(IceGuard.SIZELESS_LIFE_TICKS,
                c.move("arcaneguilds:beast_soul_iron_hide").behavior().integer("duration_ticks", 0),
                "Iron Hide lasts 3 s");
    }
}
