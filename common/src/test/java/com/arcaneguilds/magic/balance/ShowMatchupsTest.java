package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.MagicRole;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/** Whoever wins in the show wins more often here too; the list is docs/magic/balance/show-matchups.md. */
class ShowMatchupsTest {
    private static final String DEMON = "arcaneguilds:demon", SCRIPT = "arcaneguilds:script_magic";

    @Test
    void theShowsWinnersWinMoreOftenWithoutCrushingTheOther() {
        var catalog = MagicKits.bundled();
        var pairs = FairFights.settings().showEdges().entrySet().stream()
                .flatMap(w -> w.getValue().keySet().stream().map(l -> List.of(w.getKey(), l))).toList();
        assertTrue(pairs.size() >= 28, "the list from the show is loaded");
        var wrong = pairs.parallelStream().map(pair -> {
            var winner = catalog.schools().get(pair.get(0));
            var loser = catalog.schools().get(pair.get(1));
            assertNotNull(winner, pair.get(0));
            assertNotNull(loser, pair.get(1));
            double sum = 0;
            int n = 0;
            for (int prestige : new int[]{0, 1, 3})
                for (int level : new int[]{50, 100}) {
                    var at = Fighter.Setup.at(level).withPrestige(prestige);
                    sum += SparringSim.winRate(catalog, winner, at, loser, at, 200);
                    n++;
                }
            double rate = sum / n;
            return rate > 0.52 && rate < 0.75 ? "" : String.format(Locale.ROOT, "%s v %s: %.0f%%", pair.get(0), pair.get(1), 100 * rate);
        }).filter(s -> !s.isEmpty()).toList();
        assertEquals(List.of(), wrong);
    }

    @Test
    void theEdgeHelpsTheWinnerAndHurtsTheLoser() {
        assertTrue(FairFights.showEdge(DEMON, SCRIPT) > 1);
        assertEquals(1, FairFights.showEdge(DEMON, SCRIPT) * FairFights.showEdge(SCRIPT, DEMON), 1e-9);
        assertEquals(1, FairFights.showEdge(DEMON, "arcaneguilds:teleport"));
        assertEquals(1, FairFights.showEdge(null, SCRIPT));
    }

    @Test
    void highLevelDialsGrowFromLevelFifty() {
        assertEquals(FairFights.pvpDealt(DEMON, false), FairFights.pvpDealt(DEMON, false, 50), 1e-9);
        assertTrue(FairFights.pvpDealt(DEMON, false, 100) < FairFights.pvpDealt(DEMON, false, 75));
        assertTrue(FairFights.pvpDealt(DEMON, false, 75) < FairFights.pvpDealt(DEMON, false, 50));
        assertEquals(1, FairFights.pvpDealt(DEMON, false, 100) * FairFights.pvpTaken(DEMON, MagicRole.NONE, false, 100), 1e-9);
        String form = "arcaneguilds:dark_ecriture_darkness_full";
        assertEquals(FairFights.settings().highLevelDials().get(form),
                FairFights.formDial(form, 100) / FairFights.formDial(form, 50), 1e-9);
    }
}
