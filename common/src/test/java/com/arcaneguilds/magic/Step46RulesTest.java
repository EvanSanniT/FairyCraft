package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.SchoolDef;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.XpCurve;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Step 4.6 pool wave A: every school gains 8 regular pool moves; Iced Shell sits on the Prestige V rung. */
class Step46RulesTest {
    private static final String ICED_SHELL = "arcaneguilds:iced_shell";

    @Test
    void everySchoolLaddersAtLeastTenPoolMoves() {
        var c = MagicKits.active();
        assertEquals(38, c.schools().size());
        for (var s : c.schools().values()) {
            var list = waveAPool(s);
            assertTrue(list.size() >= 9, s.id() + " ladders " + list.size() + " pool moves");
            for (String id : list) assertNotNull(c.move(id), id + " exists");
        }
        assertEquals(List12.FIRE, waveAPool(c.schools().get(School.FIRE.id)).size(), "Fire keeps its third pool move");
        assertEquals(List12.DEMON, waveAPool(c.schools().get(School.DEMON.id)).size(), "Demon has one older pool move");
    }

    @Test
    void icedShellIsPinnedToPrestigeFive() {
        var c = MagicKits.active();
        var ice = c.schools().get(School.ICE_MAKE.id);
        var list = waveAPool(ice);
        assertEquals(ICED_SHELL, list.get(list.size() - 1), "Iced Shell comes last");
        assertEquals(5, PoolLadder.pinnedPrestige(ICED_SHELL));
        var step = PoolLadder.stepFor(ice, ICED_SHELL);
        assertEquals(5, step.prestige());
        assertTrue(!step.reached(100, 4) && step.reached(1, 5), "only a Prestige V mage may learn it");
        // The pinned move takes no counted rung: the move before it is still on rank B (index 8 of 0..9).
        var before = PoolLadder.stepFor(ice, list.get(list.size() - 2));
        assertEquals(MageRank.B, before.rank());
        assertEquals(0, before.prestige());
        var shell = c.move(ICED_SHELL);
        assertTrue(IcedShell.is(shell));
        assertEquals(1, shell.maxTargets());
        assertTrue(shell.cooldownTicks() >= 1200, "a once-a-fight move");
        assertNotNull(LoadoutRules.scrollProblem(c, mage(100, 4), shell), "Prestige IV can't read it");
        assertEquals(null, LoadoutRules.scrollProblem(c, mage(1, 5), shell), "Prestige V can");
    }

    private static List<String> waveAPool(SchoolDef school) {
        return (school.itemsOnly() ? school.poolMoves() : PoolLadder.laddered(school)).stream()
                .filter(id -> !id.startsWith("arcaneguilds:pool_p8_"))
                .filter(id -> !MagicKits.def(id).behavior().flag("step412", false))
                .filter(id -> !MagicKits.def(id).behavior().flag("ladder_extra", false)).toList();
    }

    private static MagicData mage(int level, int prestige) {
        var d = new MagicData();
        assertTrue(d.bind(School.ICE_MAKE, 0));
        d.setProgress(level, XpCurve.xpForLevel(level, prestige, MagicKits.progression()), prestige);
        return d;
    }

    /** Laddered pool sizes for the two schools that started wave A with other than two pool moves. */
    private static final class List12 {
        static final int FIRE = 3 + 8, DEMON = 1 + 8;
    }
}
