package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.Allies;
import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.magic.balance.Fighter;
import com.arcaneguilds.magic.balance.Fighter.Setup;
import com.arcaneguilds.magic.balance.Fighter.Skill;
import com.arcaneguilds.magic.balance.SparringSim;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.SchoolDef;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Power balance step B1: the duel test uses each school's real stats and favours nobody by itself. */
class SparringFighterTest {
    private static final int DUELS = 600;
    private static final KitCatalog CATALOG = MagicKits.bundled();

    private static SchoolDef school(String path) {
        return CATALOG.schools().get("arcaneguilds:" + path);
    }

    private static Fighter fighter(String path, Setup setup) {
        return Fighter.of(school(path), setup, MagicKits.bundledStats(), MagicKits.bundledPower(), MagicKits.weapons(),
                CATALOG.powerUps().values());
    }

    private static double wins(String a, Setup sa, String b, Setup sb) {
        return SparringSim.winRate(CATALOG, school(a), sa, school(b), sb, DUELS);
    }

    @Test
    void theSameMageOnBothSidesIsACoinFlip() {
        for (String id : new String[]{"wind", "fire_dragon_slayer", "earth", "guns_magic"})
            assertEquals(0.5, wins(id, Setup.at(50), id, Setup.at(50)), 0.08, id);
    }

    @Test
    void levelsAndSkillWinFights() {
        assertTrue(wins("wind", Setup.at(70), "wind", Setup.at(50)) > 0.6, "20 levels must matter");
        assertTrue(wins("wind", Setup.at(50).withSkill(Skill.GOOD), "wind", Setup.at(50)) > 0.6, "skill must matter");
        assertTrue(wins("wind", Setup.at(50).withPrestige(2), "wind", Setup.at(50)) > 0.6, "prestige must matter");
    }

    @Test
    void fightersCarryTheirSchoolsRealStats() {
        var low = fighter("wind", Setup.at(1));
        var high = fighter("wind", Setup.at(100));
        assertTrue(high.health() > low.health() && high.damage() > low.damage() && high.mana() > low.mana());
        assertTrue(high.taken() <= low.taken());
        assertTrue(fighter("wind", Setup.at(50).withArmour(40)).taken() < fighter("wind", Setup.at(50)).taken());
        assertEquals(0, fighter("wind", Setup.at(50).spellsOnly()).strike());
        assertTrue(fighter("sword_magic", Setup.at(50)).strike() > fighter("wind", Setup.at(50)).strike(),
                "a sword mage swings a sword");
        for (int level : new int[]{1, 50, 100})
            assertTrue(fighter("card_magic", Setup.at(level)).shot(), "a card mage throws cards at Level " + level);
    }

    @Test
    void onlySlayersEatAndPowerUpsWaitForTheirPrestige() {
        assertNotNull(fighter("sky_dragon_slayer", Setup.at(50)).lost());
        assertNull(fighter("wind", Setup.at(50)).lost());
        assertNull(fighter("sky_dragon_slayer", Setup.at(50).spellsOnly()).lost());
        assertNull(fighter("fire_dragon_slayer", Setup.at(100)).power());
        assertNotNull(fighter("fire_dragon_slayer", Setup.at(100).withPrestige(3)).power());
    }

    /** Power balance step B7: Take Over mages transform and Celestial mages bring spirits, from the right prestige. */
    @Test
    void transformationsAndSpiritsWaitForTheirPrestige() {
        var souls = Allies.of(CATALOG, school("demon"), Setup.at(50));
        assertTrue(souls.stream().allMatch(d -> d.partial() != null && d.full() == null), "only partial souls before Prestige I");
        assertTrue(Allies.of(CATALOG, school("demon"), Setup.at(50).withPrestige(1)).stream()
                .anyMatch(d -> d.id().equals("arcaneguilds:satan_soul_full") && !d.fullOwn().isEmpty()));
        assertTrue(Allies.of(CATALOG, school("celestial_spirit"), Setup.at(50)).stream().allMatch(d -> d.spirits().isEmpty()));
        var keys = Allies.of(CATALOG, school("celestial_spirit"), Setup.at(50).withPrestige(1));
        assertTrue(keys.size() > 30 && keys.stream().allMatch(d -> d.spirits().size() == 1), "every key brings its spirit");
        assertTrue(Allies.of(CATALOG, school("wind"), Setup.at(50).withPrestige(3)).isEmpty());
    }

    @Test
    void formAndSpiritDialsOnlySoftenWhatReachesAPlayer() {
        assertEquals(0.65, FairFights.formPunch(16, 5), 1e-9);
        assertEquals(5 / 7.0, FairFights.formPunch(7, 5), 1e-9, "never weaker than a bare fist");
        assertTrue(FairFights.formDial("arcaneguilds:dark_ecriture_darkness_full") < 1);
        assertEquals(1, FairFights.formDial("arcaneguilds:animal_soul_harpy"));
        assertEquals(1, FairFights.spiritRest(1));
        assertTrue(FairFights.spiritRest(2) > 1 && FairFights.spiritDealt() < 1);
    }

    /** Every school that can transform or call spirits stays inside the band of the others at Prestige I. */
    @Test
    void transformedMagesAndSpiritsStayFair() {
        var at = Setup.at(50).withPrestige(1);
        var foes = CATALOG.schools().values().stream().filter(s -> CATALOG.isEnabled(s.id())).toList();
        for (String id : new String[]{"demon", "celestial_spirit", "animal_soul", "beast", "script_magic", "heavenly_body"}) {
            double wins = foes.stream().filter(f -> !f.id().equals(school(id).id()))
                    .mapToDouble(f -> SparringSim.winRate(CATALOG, school(id), at, f, at, 60)).average().orElseThrow();
            assertTrue(wins > 0.4 && wins < 0.66, id + " wins " + wins + " at Prestige I");
        }
    }

    @Test
    void aSpiritGrowsWithItsMage() {
        assertEquals(38, com.arcaneguilds.magic.SpiritCompanions.maxHealth(1, 120), 1e-3, "a new mage's spirit keeps the usual health");
        assertEquals(90, com.arcaneguilds.magic.SpiritCompanions.maxHealth(3, 600), 1e-3);
        assertEquals(1024, com.arcaneguilds.magic.SpiritCompanions.maxHealth(3, 50_000), 1e-3, "Minecraft's cap");
    }
}
