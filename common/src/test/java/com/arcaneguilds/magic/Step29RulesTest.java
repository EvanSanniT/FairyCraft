package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.KitJson;
import com.arcaneguilds.magic.kit.MagicRole;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.SchoolDef;
import com.arcaneguilds.magic.progress.XpCurve;

import com.google.gson.JsonParser;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Steps 2.9 and 2.10 (Evan, Dec 9): partial transformations are spells in slots; a FULL transformation takes
 * no slot, is equipped in the Forms tab, taken with V, and brings its own loadout; some spells work only in
 * a full form; souls teach spells and forms.
 */
class Step29RulesTest {
    static final String SATAN = "arcaneguilds:satan_soul", SATAN_FULL = "arcaneguilds:satan_soul_full",
            EXTINCTOR = "arcaneguilds:soul_extinctor", EVIL = "arcaneguilds:evil_explosion",
            STREAM = "arcaneguilds:darkness_stream", IRON_BULL = "arcaneguilds:beast_arm_iron_bull",
            LIZARD = "arcaneguilds:beast_soul_lizardman", BEAST_FULL = "arcaneguilds:beast_soul_full",
            BLACK_BULL = "arcaneguilds:beast_arm_black_bull", FULL_SPELL = "arcaneguilds:test_full_spell",
            SPARK = "arcaneguilds:evil_spark", BLAST = "arcaneguilds:demon_blast",
            WAVE = "arcaneguilds:darkness_wave", GRIP = "arcaneguilds:demon_grip";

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
    void partialFormSpellsCastAnywhere() {
        for (String id : List.of(EVIL, STREAM, BLACK_BULL, EXTINCTOR, IRON_BULL, LIZARD))
            assertFalse(LoadoutRules.isFormOnly(MagicKits.def(id)), id + " is not full-form only");
        // Evan (Dec 11): the partial Satan Soul spell is gone; Soul Extinctor brings a short Satan Soul instead.
        assertNull(MagicKits.def(SATAN), "No partial Satan Soul spell");
        assertFalse(FormSlots.isFullForm(MagicKits.def(IRON_BULL)), "Iron Bull is a spell in a slot");
        assertFalse(LoadoutRules.slotless(MagicKits.def(IRON_BULL)), "Iron Bull is a spell in a slot");
        var c = MagicKits.active();
        var d = mage(School.DEMON, 1, 0);
        assertEquals(List.of(EXTINCTOR, EVIL), ids(LoadoutRules.active(c, d)), "Demon's starters");
        LoadoutRules.learn(c, d, STREAM);
        assertTrue(LoadoutRules.set(c, d, List.of(STREAM, EXTINCTOR)), "Satan Soul's spells go in normal slots");
    }

    @Test
    void fullTransformationsOpenAtPrestigeOneAndTakeNoSlot() {
        var c = MagicKits.active();
        assertTrue(FormSlots.isFullForm(MagicKits.def(SATAN_FULL)));
        assertTrue(FormSlots.isFullForm(MagicKits.def(BEAST_FULL)));
        assertTrue(FormSlots.equippable(c, mage(School.DEMON, 63, 0)).isEmpty(), "Not before Prestige I");
        var d = mage(School.DEMON, 20, 1);
        assertEquals(List.of(SATAN_FULL), ids(FormSlots.equippable(c, d)));
        assertEquals(SATAN_FULL, FormSlots.equipped(c, d).id());
        assertNotNull(LoadoutRules.problem(c, d, List.of(SATAN_FULL)), "A full form never goes in a slot");
        assertFalse(FormSlots.equip(c, d, EXTINCTOR), "Soul Extinctor isn't equipped, it's a spell");
        assertFalse(FormSlots.equip(c, d, BEAST_FULL), "Another magic's full form");
        assertTrue(FormSlots.equip(c, d, SATAN_FULL));
    }

    @Test
    void eachFullFormHasItsOwnLoadoutUsingEverySlot() {
        var c = MagicKits.active();
        var d = mage(School.DEMON, 63, 1); // 4 slots
        LoadoutRules.learn(c, d, EVIL);
        LoadoutRules.learn(c, d, STREAM);
        var full = MagicKits.def(SATAN_FULL);
        assertEquals(List.of(SPARK, BLAST, WAVE, GRIP), ids(LoadoutRules.activeInForm(c, d, full)),
                "Unsaved: its own four spells (steps 2.11-2.13) fill the bar, and no slot for the form itself");
        assertEquals(List.of(SPARK, BLAST, WAVE, GRIP, EXTINCTOR, EVIL, STREAM),
                ids(LoadoutRules.formChoices(c, d, full)));
        assertTrue(LoadoutRules.setForm(c, d, full, List.of(EVIL, STREAM, EXTINCTOR, SPARK)), "All four slots");
        assertEquals(List.of(EVIL, STREAM, EXTINCTOR, SPARK), ids(LoadoutRules.activeInForm(c, d, full)));
        assertEquals(List.of(EXTINCTOR, EVIL), ids(LoadoutRules.active(c, d)), "Normal loadout untouched");
        assertNotNull(LoadoutRules.formProblem(c, d, full, List.of(EVIL, SATAN_FULL)), "Not the full form itself");
        assertNotNull(LoadoutRules.formProblem(c, d, MagicKits.def(BEAST_FULL), List.of()), "Another magic's form");
        assertNotNull(LoadoutRules.formProblem(c, mage(School.DEMON, 63, 0), full, List.of(EVIL)),
                "Not before Prestige I");
    }

    @Test
    void aFullFormCanHaveItsOwnRole() {
        assertEquals(MagicRole.TANK, MagicRole.of(MagicKits.def(BEAST_FULL).behavior().text("role", null)));
        var d = mage(School.DEMON, 20, 1);
        assertEquals(MagicRole.ATTACKER, MagicKits.role(d));
        d.formRole = MagicRole.TANK;
        assertEquals(MagicRole.TANK, MagicKits.role(d), "In the form, its role wins");
        d.formRole = null;
        assertEquals(MagicRole.ATTACKER, MagicKits.role(d));
    }

    /** The live catalog plus a test spell that works only in full Satan Soul, and optionally a soul. */
    private static KitCatalog testCatalog(ArsenalEntry soul) {
        var live = MagicKits.active();
        var moves = new HashMap<>(live.moves());
        var json = JsonParser.parseString("""
                {"title": "Test Full Spell", "school": "arcaneguilds:demon", "slot": 1, "role": "single_target",
                 "shape": "bolt", "cast": {"type": "instant", "windup_ticks": 5}, "cost": 10, "cooldown_ticks": 20,
                 "damage": 10, "range": 20, "radius": 0, "max_targets": 1, "form": "arcaneguilds:satan_soul",
                 "behavior": {"type": "arcaneguilds:lane", "form_only": true},
                 "fx": {"preset": "arcaneguilds:purple_rain"}, "element": "dark", "damage_type": "magic"}
                """).getAsJsonObject();
        moves.put(FULL_SPELL, KitJson.move(FULL_SPELL, json));
        var schools = new HashMap<>(live.schools());
        var demon = schools.get(School.DEMON.id);
        var pool = new ArrayList<>(demon.poolMoves());
        pool.add(FULL_SPELL);
        var arsenal = new ArrayList<>(demon.arsenal());
        if (soul != null) arsenal.add(soul);
        schools.put(School.DEMON.id, new SchoolDef(demon.id(), demon.path(), demon.lostMagic(), demon.starterMoves(),
                demon.legacyKit(), pool, demon.statWeights(), demon.grows(), arsenal, demon.role(), demon.fullForms()));
        return new KitCatalog(moves, schools, List.of());
    }

    @Test
    void fullFormOnlySpellsStayOutOfTheNormalLoadout() {
        var c = testCatalog(null);
        var spell = c.move(FULL_SPELL);
        assertTrue(LoadoutRules.isFormOnly(spell));
        var d = mage(School.DEMON, 63, 1);
        assertTrue(LoadoutRules.learn(c, d, FULL_SPELL));
        assertNotNull(LoadoutRules.problem(c, d, List.of(FULL_SPELL, EVIL)));
        d.setLoadout(d.loadout().withSlots(List.of(FULL_SPELL, EXTINCTOR)));
        assertEquals(List.of(EXTINCTOR), ids(LoadoutRules.active(c, d)), "Never casts outside its form");
        var full = c.move(SATAN_FULL);
        assertTrue(LoadoutRules.belongsTo(spell, full));
        assertEquals(List.of(FULL_SPELL, SPARK, BLAST, WAVE), ids(LoadoutRules.activeInForm(c, d, full)),
                "In the full form its own spells come first");
    }

    @Test
    void forgettingAMoveTakesItOutOfEveryFormLoadout() {
        var c = MagicKits.active();
        var d = mage(School.DEMON, 63, 1);
        LoadoutRules.learn(c, d, EVIL);
        LoadoutRules.setForm(c, d, MagicKits.def(SATAN_FULL), List.of(EVIL, EXTINCTOR));
        assertTrue(LoadoutRules.forget(d, EVIL));
        assertEquals(List.of(EXTINCTOR), d.loadout().formSlots(SATAN_FULL));
    }

    @Test
    void formLoadoutsSurviveARestart() {
        var c = MagicKits.active();
        var d = mage(School.DEMON, 63, 1);
        LoadoutRules.learn(c, d, STREAM);
        LoadoutRules.setForm(c, d, MagicKits.def(SATAN_FULL), List.of(STREAM, EXTINCTOR));
        var tag = (CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow();
        var back = MagicData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals(List.of(STREAM, EXTINCTOR), back.loadout().formSlots(SATAN_FULL));
        var old = new CompoundTag();
        old.putInt("ledger_schema", 8);
        old.putString("school", School.DEMON.id);
        assertTrue(MagicData.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow().loadout().formSlots().isEmpty(),
                "Older saves start with no form loadouts");
    }

    @Test
    void aDefeatedBossGivesItsSoulAndTheSoulTeachesItsSpells() {
        var soul = new ArsenalEntry("arcaneguilds:soul_test_demon", "Test Demon Soul", ArsenalEntry.Rarity.EPIC,
                "A test boss", SATAN, List.of(STREAM), SATAN_FULL, List.of(WAVE), "#arcaneguilds:test_soul_bosses");
        var c = testCatalog(soul);
        var d = mage(School.DEMON, 20, 0);
        assertTrue(soul.teaches());
        assertNull(ArsenalRules.forMob(c, d, "minecraft:zombie", List.of()), "Not a soul boss");
        assertEquals(soul, ArsenalRules.forMob(c, d, "minecraft:warden", List.of("arcaneguilds:test_soul_bosses")));
        assertNull(ArsenalRules.forMob(c, mage(School.FIRE, 20, 0), "minecraft:warden",
                List.of("arcaneguilds:test_soul_bosses")), "Only its own magic takes the soul");
        assertFalse(LoadoutRules.known(c, d).contains(c.move(STREAM)));
        assertTrue(ArsenalRules.grant(c, d, soul.id()));
        assertNull(ArsenalRules.forMob(c, d, "minecraft:warden", List.of("arcaneguilds:test_soul_bosses")),
                "Each soul once");
        assertEquals(List.of(SATAN, STREAM), ArsenalRules.taughtMoves(c, d), "Partial form and its spells now");
        assertTrue(LoadoutRules.known(c, d).contains(c.move(STREAM)));
        assertFalse(LoadoutRules.known(c, d).contains(c.move(WAVE)), "Full-form spells wait");
        assertTrue(ArsenalRules.taughtForms(c, d).isEmpty(), "The full form waits for Prestige I");
        var prestiged = mage(School.DEMON, 20, 1);
        ArsenalRules.grant(c, prestiged, soul.id());
        assertEquals(List.of(SATAN, STREAM, WAVE), ArsenalRules.taughtMoves(c, prestiged), "Prestige I opens full-form spells");
        assertEquals(List.of(SATAN_FULL), ArsenalRules.taughtForms(c, prestiged));
    }
}
