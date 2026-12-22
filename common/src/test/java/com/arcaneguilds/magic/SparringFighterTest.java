package com.arcaneguilds.magic;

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
}
