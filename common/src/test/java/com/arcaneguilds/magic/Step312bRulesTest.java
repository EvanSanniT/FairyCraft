package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.progress.XpCurve;

import org.junit.jupiter.api.Test;

import java.util.List;

/** Step 3.12b unit rules: 2 movement spells per school (Lv 1 + Rank C gate), plus Darkness and Astral Body full forms. */
class Step312bRulesTest {
    @Test
    void everySchoolHasTwoZeroDamageMovementSpellsOutsideSlots() {
        var catalog = MagicKits.bundled();
        assertEquals(38, catalog.schools().size());
        for (var s : catalog.schools().values()) {
            assertEquals(2, s.movementMoves().size(), s.id() + " has 2 movement spells");
            var moves = MovementSpells.forSchool(catalog, s.id());
            assertEquals(2, moves.size());
            MoveDef lv1 = moves.get(0);
            MoveDef rankC = moves.get(1);
            assertTrue(MovementSpells.isMovementSpell(lv1) && !MovementSpells.isRankC(lv1), lv1.id() + " is Level 1 dodge");
            assertTrue(MovementSpells.isMovementSpell(rankC) && MovementSpells.isRankC(rankC), rankC.id() + " is Rank C dodge");
            assertEquals(0.0, lv1.damage(), 1e-9);
            assertEquals(0.0, rankC.damage(), 1e-9);
            assertTrue(lv1.range() >= 3.0 && lv1.range() <= 4.0, lv1.id() + " 3-4 block dash");
            assertTrue(lv1.cooldownTicks() <= 30, lv1.id() + " ~1.5s cooldown");
            assertEquals(0, lv1.slot());
            assertEquals(0, rankC.slot());
        }
    }

    @Test
    void rankCDodgeIsLockedUntilRankC() {
        var catalog = MagicKits.bundled();
        var d = new MagicData();
        assertTrue(d.bind(School.FIRE, 0));
        var moves = MovementSpells.forSchool(catalog, School.FIRE.id);
        assertTrue(MovementSpells.unlocked(d, moves.get(0)), "Lv 1 dodge unlocked at D");
        assertFalse(MovementSpells.unlocked(d, moves.get(1)), "Rank C dodge locked at D");
        assertEquals(moves.get(0), MovementSpells.resolve(catalog, d, "dodge", null, null));

        d.setProgress(49, XpCurve.xpForLevel(49, 0, MagicKits.progression()), 0);
        assertFalse(MovementSpells.unlocked(d, moves.get(1)), "Rank C dodge still locked at Lv 49 (Rank D)");

        d.setProgress(50, XpCurve.xpForLevel(50, 0, MagicKits.progression()), 0);
        assertTrue(MovementSpells.unlocked(d, moves.get(1)), "Rank C dodge unlocked at Lv 50 (Rank C)");
        assertEquals(moves.get(1), MovementSpells.resolve(catalog, d, "dodge", null, null));
    }

    @Test
    void darknessAndAstralBodyFullFormsHaveFourOwnSpellsEach() {
        var c = MagicKits.bundled();
        var darkness = c.move("arcaneguilds:dark_ecriture_darkness_full");
        var astral = c.move("arcaneguilds:astral_body_full");
        assertNotNull(darkness);
        assertNotNull(astral);
        assertTrue(FormSlots.isFullForm(darkness) && darkness.behavior().flag("wings", false) && darkness.behavior().flag("fly", false));
        assertTrue(FormSlots.isFullForm(astral) && astral.behavior().flag("wings", false) && astral.behavior().flag("fly", false));
        assertEquals(List.of("arcaneguilds:dark_ecriture_death", "arcaneguilds:dark_ecriture_destruction",
                        "arcaneguilds:dark_ecriture_absolute_shadow", "arcaneguilds:dark_ecriture_doom"),
                LoadoutRules.formSpells(c, darkness).stream().map(MoveDef::id).toList());
        assertEquals(List.of("arcaneguilds:heavenly_body_jiu_leixing", "arcaneguilds:heavenly_body_sema",
                        "arcaneguilds:heavenly_body_abyss_break", "arcaneguilds:heavenly_body_bind_snake"),
                LoadoutRules.formSpells(c, astral).stream().map(MoveDef::id).toList());
    }
}
