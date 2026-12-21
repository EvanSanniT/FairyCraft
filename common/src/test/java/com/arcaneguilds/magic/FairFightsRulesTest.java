package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.magic.balance.SpellReach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FairFightsRulesTest {
    @Test
    void constantsAndPartyBossScalingMatchSpec() {
        assertEquals(8, FairFights.CAST_GAP_TICKS);
        assertEquals(8, MagicData.CAST_GAP);
        assertEquals(30, FairFights.FREE_WINDOW_TICKS);
        assertEquals(40, FairFights.LONG_HOLD_TICKS);
        assertEquals(3, FairFights.LONG_HOLD_BREAK_HITS);
        assertEquals(1.0, FairFights.partyHealthMult(1), 1e-6);
        assertEquals(1.7, FairFights.partyHealthMult(2), 1e-6);
        assertEquals(2.3, FairFights.partyHealthMult(3), 1e-6);
        assertEquals(2.8, FairFights.partyHealthMult(4), 1e-6);
        assertEquals(2.8, FairFights.partyHealthMult(6), 1e-6);
    }

    @Test
    void everyMoveRespectsReachAndFlooredCooldownRules() {
        var catalog = MagicKits.bundled();
        for (var m : catalog.moves().values()) {
            assertTrue(m.range() <= SpellReach.maxReach(m) + 1e-6,
                    m.id() + " exceeds reach rule: " + m.range() + " > " + SpellReach.maxReach(m));
            int cd = FairFights.applyCooldownFloor(m, 1);
            if (FairFights.isCooldownExempt(m)) {
                assertEquals(1, cd, m.id() + " should stay exempt");
                continue;
            }
            if (FairFights.isFinisher(m)) {
                assertTrue(cd >= FairFights.FINISHER_FLOOR_TICKS, m.id() + " finisher floor: " + cd);
            } else if (FairFights.isHardHold(m)) {
                assertTrue(cd >= Math.max(FairFights.HOLD_FLOOR_TICKS, FairFights.holdTicks(m) * 3),
                        m.id() + " hold floor / 3x rule: " + cd);
            } else if (FairFights.isAreaMove(m)) {
                assertTrue(cd >= FairFights.AREA_FLOOR_TICKS, m.id() + " area floor: " + cd);
            } else if (m.damage() <= 0 || (m.damage() <= 8 && m.cost() <= 7)) {
                assertTrue(cd >= FairFights.POKE_FLOOR_TICKS, m.id() + " poke floor: " + cd);
            } else {
                assertTrue(cd >= FairFights.SINGLE_TARGET_FLOOR_TICKS, m.id() + " single-target floor: " + cd);
            }
            int ht = FairFights.holdTicks(m);
            if (ht > 0) {
                assertTrue(cd >= ht * 3, m.id() + " must satisfy 3x hold duration: " + cd + " < " + (ht * 3));
            }
        }
    }

    @Test
    void sparringSimulationRunsAndReportsMatchups() throws Exception {
        var r = com.arcaneguilds.magic.balance.SparringSim.run(MagicKits.bundled());
        assertEquals(38 * 37 / 2, r.matchups().size());
        var sb = new StringBuilder();
        sb.append("MATCHUPS=").append(r.matchups().size()).append(" OVER_70=").append(r.overSeventy().size()).append("\n");
        var wins = new java.util.TreeMap<String, Integer>();
        var games = new java.util.TreeMap<String, Integer>();
        for (var mu : r.matchups()) {
            wins.merge(mu.a(), mu.aWins(), Integer::sum);
            wins.merge(mu.b(), mu.bWins(), Integer::sum);
            int total = mu.aWins() + mu.bWins() + mu.draws();
            games.merge(mu.a(), total, Integer::sum);
            games.merge(mu.b(), total, Integer::sum);
        }
        sb.append("SCHOOL_RATES:\n");
        for (var s : games.keySet()) {
            int w = wins.getOrDefault(s, 0), g = games.get(s);
            sb.append(String.format(java.util.Locale.ROOT, "  %s\t%d\t%d\t%.1f%%\t%s%n",
                    s, w, g, 100.0 * w / Math.max(1, g), String.join(",", r.loadouts().getOrDefault(s, java.util.List.of()))));
        }
        sb.append("TOP_DAMAGE:\n");
        for (var e : r.topDamage()) sb.append(String.format(java.util.Locale.ROOT, "  %s\t%.1f%n", e.getKey(), e.getValue()));
        sb.append("TOP_HOLD_TICKS:\n");
        for (var e : r.topHoldTicks()) sb.append(String.format(java.util.Locale.ROOT, "  %s\t%d%n", e.getKey(), e.getValue()));
        sb.append("SAMPLE_OVER_70:\n");
        for (var mu : r.overSeventy().stream().limit(40).toList()) {
            sb.append(String.format(java.util.Locale.ROOT, "  %s vs %s: %d-%d-%d (%.0f%%)%n",
                    mu.a(), mu.b(), mu.aWins(), mu.bWins(), mu.draws(), mu.maxWinRate() * 100.0));
        }
        java.nio.file.Path out = java.nio.file.Path.of("build/sparring-summary.txt");
        java.nio.file.Files.createDirectories(out.getParent());
        java.nio.file.Files.writeString(out, sb.toString());
    }
}
