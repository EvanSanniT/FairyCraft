package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.SchoolDef;
import com.arcaneguilds.magic.progress.XpCurve;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** Step 2.9: each transformation's own loadout, moves that only work in a form, and souls that teach. */
class Step29RulesTest {
    static final String SATAN = "arcaneguilds:satan_soul", EXTINCTOR = "arcaneguilds:soul_extinctor",
            EVIL = "arcaneguilds:evil_explosion", STREAM = "arcaneguilds:darkness_stream",
            IRON_BULL = "arcaneguilds:beast_arm_iron_bull", LIZARD = "arcaneguilds:beast_soul_lizardman",
            BLACK_BULL = "arcaneguilds:beast_arm_black_bull", BEAR = "arcaneguilds:beast_arm_bear";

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
    void someMovesOnlyWorkInTheirTransformation() {
        assertTrue(LoadoutRules.isFormOnly(MagicKits.def(EVIL)));
        assertTrue(LoadoutRules.isFormOnly(MagicKits.def(STREAM)));
        assertTrue(LoadoutRules.isFormOnly(MagicKits.def(BLACK_BULL)));
        assertTrue(LoadoutRules.isFormOnly(MagicKits.def(BEAR)));
        assertFalse(LoadoutRules.isFormOnly(MagicKits.def(EXTINCTOR)), "Demon keeps two moves out of form");
        assertFalse(LoadoutRules.isFormOnly(MagicKits.def(SATAN)));
        assertTrue(LoadoutRules.belongsTo(MagicKits.def(BEAR), MagicKits.def(IRON_BULL)));
        assertFalse(LoadoutRules.belongsTo(MagicKits.def(BEAR), MagicKits.def(LIZARD)));
    }

    @Test
    void formOnlyMovesStayOutOfTheNormalLoadout() {
        var c = MagicKits.active();
        var d = mage(School.DEMON, 63, 0);
        assertTrue(LoadoutRules.learn(c, d, EVIL));
        assertNotNull(LoadoutRules.problem(c, d, List.of(EVIL, SATAN)));
        assertFalse(LoadoutRules.set(c, d, List.of(EVIL, SATAN)));
        // Even a save that holds one (an older save, a preset) never casts it outside the form.
        d.setLoadout(d.loadout().withSlots(List.of(EVIL, EXTINCTOR, SATAN)));
        assertEquals(List.of(EXTINCTOR, SATAN), ids(LoadoutRules.active(c, d)));
    }

    @Test
    void aFreshDemonCastsAsBeforeInSatanSoul() {
        var c = MagicKits.active();
        var d = mage(School.DEMON, 1, 0);
        assertEquals(List.of(EXTINCTOR, SATAN), ids(LoadoutRules.activeInForm(c, d, MagicKits.def(SATAN))),
                "Slot 1 Soul Extinctor, slot 2 the form (cast again to let go)");
    }

    @Test
    void theFormLoadoutFillsWithItsOwnMovesFirst() {
        var c = MagicKits.active();
        var d = mage(School.DEMON, 63, 0); // rank B: 4 slots, 3 besides the form
        LoadoutRules.learn(c, d, EVIL);
        LoadoutRules.learn(c, d, STREAM);
        var satan = MagicKits.def(SATAN);
        assertEquals(List.of(EVIL, STREAM, EXTINCTOR, SATAN), ids(LoadoutRules.activeInForm(c, d, satan)));
        assertEquals(List.of(EVIL, STREAM, EXTINCTOR), ids(LoadoutRules.formChoices(c, d, satan)));
        assertTrue(LoadoutRules.setForm(c, d, satan, List.of(STREAM)));
        assertEquals(List.of(STREAM, SATAN), ids(LoadoutRules.activeInForm(c, d, satan)), "Saved form loadout");
        assertEquals(List.of(EXTINCTOR, SATAN), ids(LoadoutRules.active(c, d)), "Normal loadout untouched");
        assertNotNull(LoadoutRules.formProblem(c, d, satan, List.of(EVIL, STREAM, EXTINCTOR, SATAN)),
                "The form already has its own slot");
        assertNotNull(LoadoutRules.formProblem(c, d, satan, List.of(STREAM, STREAM)));
        var low = mage(School.DEMON, 1, 0);
        LoadoutRules.learn(c, low, EVIL);
        assertNotNull(LoadoutRules.formProblem(c, low, satan, List.of(EVIL, EXTINCTOR)),
                "Rank D: one move besides the form");
    }

    @Test
    void eachFormHasItsOwnLoadout() {
        var c = MagicKits.active();
        var d = mage(School.BEAST, 63, 0);
        LoadoutRules.learn(c, d, BLACK_BULL);
        LoadoutRules.learn(c, d, BEAR);
        var bull = MagicKits.def(IRON_BULL);
        var lizard = MagicKits.def(LIZARD);
        assertEquals(List.of(IRON_BULL, LIZARD), ids(LoadoutRules.loadoutForms(c, d)));
        assertEquals(List.of(BLACK_BULL, BEAR, LIZARD, IRON_BULL), ids(LoadoutRules.activeInForm(c, d, bull)),
                "Iron Bull's own moves, then Lizardman to swap forms, then Iron Bull to let go");
        assertEquals(List.of(IRON_BULL, LIZARD), ids(LoadoutRules.activeInForm(c, d, lizard)),
                "Iron Bull's moves never show up in Lizardman");
        assertEquals("That move belongs to another form.",
                LoadoutRules.formProblem(c, d, lizard, List.of(BEAR)));
        assertTrue(LoadoutRules.setForm(c, d, bull, List.of(BEAR)));
        assertTrue(LoadoutRules.setForm(c, d, lizard, List.of(IRON_BULL)));
        assertEquals(List.of(BEAR), d.loadout().formSlots(IRON_BULL));
        assertEquals(List.of(IRON_BULL), d.loadout().formSlots(LIZARD));
        assertNotNull(LoadoutRules.formProblem(c, d, MagicKits.def(SATAN), List.of()), "Another magic's form");
    }

    @Test
    void forgettingAMoveTakesItOutOfEveryFormLoadout() {
        var c = MagicKits.active();
        var d = mage(School.DEMON, 63, 0);
        LoadoutRules.learn(c, d, EVIL);
        LoadoutRules.setForm(c, d, MagicKits.def(SATAN), List.of(EVIL, EXTINCTOR));
        assertTrue(LoadoutRules.forget(d, EVIL));
        assertEquals(List.of(EXTINCTOR), d.loadout().formSlots(SATAN));
    }

    @Test
    void formLoadoutsSurviveARestart() {
        var c = MagicKits.active();
        var d = mage(School.DEMON, 63, 0);
        LoadoutRules.learn(c, d, STREAM);
        LoadoutRules.setForm(c, d, MagicKits.def(SATAN), List.of(STREAM, EXTINCTOR));
        var tag = (CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow();
        var back = MagicData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals(List.of(STREAM, EXTINCTOR), back.loadout().formSlots(SATAN));
        var old = new CompoundTag();
        old.putInt("ledger_schema", 8);
        old.putString("school", School.DEMON.id);
        assertTrue(MagicData.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow().loadout().formSlots().isEmpty(),
                "Older saves start with no form loadouts");
    }

    /** The live catalog with one soul added to Demon (the real souls arrive as data in step 2.14). */
    private static KitCatalog withSoul(ArsenalEntry soul) {
        var live = MagicKits.active();
        var schools = new HashMap<>(live.schools());
        var demon = schools.get(School.DEMON.id);
        var arsenal = new ArrayList<>(demon.arsenal());
        arsenal.add(soul);
        schools.put(School.DEMON.id, new SchoolDef(demon.id(), demon.path(), demon.lostMagic(), demon.starterMoves(),
                demon.legacyKit(), demon.poolMoves(), demon.statWeights(), demon.grows(), arsenal, demon.role()));
        return new KitCatalog(live.moves(), schools, List.of());
    }

    @Test
    void aDefeatedBossGivesItsSoulAndTheSoulTeachesItsSpells() {
        var soul = new ArsenalEntry("arcaneguilds:soul_test_demon", "Test Demon Soul", ArsenalEntry.Rarity.EPIC,
                "A test boss", SATAN, List.of(EVIL), "", List.of(STREAM), "#arcaneguilds:test_soul_bosses");
        var c = withSoul(soul);
        var d = mage(School.DEMON, 20, 0);
        assertTrue(soul.teaches());
        assertNull(ArsenalRules.forMob(c, d, "minecraft:zombie", List.of()), "Not a soul boss");
        assertEquals(soul, ArsenalRules.forMob(c, d, "minecraft:warden", List.of("arcaneguilds:test_soul_bosses")));
        assertNull(ArsenalRules.forMob(c, mage(School.FIRE, 20, 0), "minecraft:warden",
                List.of("arcaneguilds:test_soul_bosses")), "Only Take Over mages take souls");
        assertFalse(LoadoutRules.known(c, d).contains(MagicKits.def(EVIL)));
        assertTrue(ArsenalRules.grant(c, d, soul.id()));
        assertNull(ArsenalRules.forMob(c, d, "minecraft:warden", List.of("arcaneguilds:test_soul_bosses")),
                "Each soul once");
        assertEquals(List.of(EVIL), ArsenalRules.taughtMoves(c, d), "Partial-form spells now");
        assertTrue(LoadoutRules.known(c, d).contains(MagicKits.def(EVIL)));
        assertFalse(LoadoutRules.known(c, d).contains(MagicKits.def(STREAM)), "Full-form spells wait");
        var prestiged = mage(School.DEMON, 20, 1);
        ArsenalRules.grant(c, prestiged, soul.id());
        assertEquals(List.of(EVIL, STREAM), ArsenalRules.taughtMoves(c, prestiged), "Prestige I opens full-form spells");
        assertEquals(List.of(SATAN), ArsenalRules.taughtForms(c, d));
    }
}
