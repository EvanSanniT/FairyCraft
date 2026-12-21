package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.magic.balance.SparringSim;
import com.arcaneguilds.magic.balance.SpellReach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.*;

class FairFightsRulesTest {
    @Test
    void constantsAndPartyBossScalingMatchSpec() {
        var s = FairFights.settings();
        assertEquals(8, s.castGapTicks());
        assertEquals(8, MagicData.CAST_GAP);
        assertEquals(30, s.freeWindowTicks());
        assertEquals(40, s.longHoldTicks());
        assertEquals(3, s.longHoldBreakHits());
        assertEquals(10, s.pokeFloorTicks());
        assertEquals(30, s.singleTargetFloorTicks());
        assertEquals(60, s.areaFloorTicks());
        assertEquals(120, s.holdFloorTicks());
        assertEquals(40, s.hardToDodgeSingleFloorTicks());
        assertEquals(70, s.hardToDodgeAreaFloorTicks());
        assertEquals(200, s.finisherFloorTicks());
        assertEquals(1.0, FairFights.partyHealthMult(1), 1e-6);
        assertEquals(1.7, FairFights.partyHealthMult(2), 1e-6);
        assertEquals(2.3, FairFights.partyHealthMult(3), 1e-6);
        assertEquals(2.8, FairFights.partyHealthMult(4), 1e-6);
        assertEquals(2.8, FairFights.partyHealthMult(6), 1e-6);
    }

    @Test
    void everyMoveRespectsReachAndFlooredCooldownRules() {
        var catalog = MagicKits.bundled();
        var s = FairFights.settings();
        for (var m : catalog.moves().values()) {
            assertTrue(m.range() <= SpellReach.maxReach(m) + 1e-6,
                    m.id() + " exceeds reach rule: " + m.range() + " > " + SpellReach.maxReach(m));
            int cd = FairFights.applyCooldownFloor(m, 1);
            if (FairFights.isCooldownExempt(m)) {
                assertEquals(1, cd, m.id() + " should stay exempt");
                continue;
            }
            if (FairFights.isFinisher(m)) {
                assertTrue(cd >= s.finisherFloorTicks(), m.id() + " finisher floor: " + cd);
            } else if (FairFights.isHardHold(m)) {
                assertTrue(cd >= Math.max(s.holdFloorTicks(), FairFights.holdTicks(m) * 3),
                        m.id() + " hold floor / 3x rule: " + cd);
            } else if (FairFights.isAreaMove(m)) {
                assertTrue(cd >= s.areaFloorTicks(), m.id() + " area floor: " + cd);
            } else if (m.damage() <= 0 || (m.damage() <= 8 && m.cost() <= 7)) {
                assertTrue(cd >= s.pokeFloorTicks(), m.id() + " poke floor: " + cd);
            } else {
                assertTrue(cd >= s.singleTargetFloorTicks(), m.id() + " single-target floor: " + cd);
            }
            if (FairFights.isHardToDodge(m) && m.damage() >= 12.0 && !FairFights.isFinisher(m)) {
                int htd = FairFights.isAreaMove(m) ? s.hardToDodgeAreaFloorTicks() : s.hardToDodgeSingleFloorTicks();
                assertTrue(cd >= htd, m.id() + " hard-to-dodge floor: " + cd + " < " + htd);
            }
            int ht = FairFights.holdTicks(m);
            if (ht > 0) {
                assertTrue(cd >= ht * 3, m.id() + " must satisfy 3x hold duration: " + cd + " < " + (ht * 3));
            }
        }
    }

    @Test
    void sparringSimulationRunsAndReportsMatchups() throws Exception {
        var catalog = MagicKits.bundled();
        var s = FairFights.settings();

        // Compute per-floor raised spell counts
        int totalMoves = catalog.moves().size();
        int raised = 0, finisher = 0, hold = 0, area = 0, st = 0, poke = 0, threeX = 0, htd = 0;
        var changedLines = new StringBuilder();
        var sortedMoves = catalog.moves().values().stream()
                .sorted(java.util.Comparator.comparing(com.arcaneguilds.magic.kit.MoveDef::id))
                .toList();
        for (var m : sortedMoves) {
            int oldCd = m.cooldownTicks();
            int newCd = FairFights.applyCooldownFloor(m, oldCd);
            if (newCd > oldCd) {
                raised++;
                var reasons = new java.util.ArrayList<String>();
                if (FairFights.isFinisher(m)) { finisher++; reasons.add("finisher floor 10 s"); }
                else if (FairFights.isHardHold(m)) { hold++; reasons.add("hold floor 6 s"); }
                else if (FairFights.isAreaMove(m)) { area++; reasons.add("area floor 3 s"); }
                else if (m.damage() <= 0 || (m.damage() <= 8.0 && m.cost() <= 7)) { poke++; reasons.add("poke floor 0.5 s"); }
                else { st++; reasons.add("single-target floor 1.5 s"); }
                int ht = FairFights.holdTicks(m);
                if (ht > 0 && ht * 3 > oldCd) { threeX++; reasons.add(String.format(Locale.ROOT, "3x hold (%dt -> %dt)", ht, ht * 3)); }
                if (FairFights.isHardToDodge(m) && m.damage() >= 12.0 && !FairFights.isFinisher(m)) {
                    int htdFloor = FairFights.isAreaMove(m) ? s.hardToDodgeAreaFloorTicks() : s.hardToDodgeSingleFloorTicks();
                    if (htdFloor > oldCd) { htd++; reasons.add("hard-to-dodge + high damage"); }
                }
                changedLines.append(String.format(Locale.ROOT, "| `%s` | `%s` | %dt (%.2fs) | **%dt (%.2fs)** | %d | %s |%n",
                        m.id(), m.school(), oldCd, oldCd / 20.0, newCd, newCd / 20.0, ht, String.join("; ", reasons)));
            }
        }

        var r = SparringSim.run(catalog);
        assertEquals(38 * 37 / 2, r.matchups().size());

        var sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT,
                "RAISED=%d TOTAL=%d FINISHER=%d HOLD=%d AREA=%d ST=%d POKE=%d THREEX=%d HTD=%d%n",
                raised, totalMoves, finisher, hold, area, st, poke, threeX, htd));
        sb.append(String.format(Locale.ROOT,
                "MATCHUPS=%d OVER_70=%d OVER_75=%d%n",
                r.matchups().size(), r.overSeventy().size(), r.overSeventyFive().size()));
        var wins = new TreeMap<String, Integer>();
        var games = new TreeMap<String, Integer>();
        for (var mu : r.matchups()) {
            wins.merge(mu.a(), mu.aWins(), Integer::sum);
            wins.merge(mu.b(), mu.bWins(), Integer::sum);
            int total = mu.aWins() + mu.bWins() + mu.draws();
            games.merge(mu.a(), total, Integer::sum);
            games.merge(mu.b(), total, Integer::sum);
        }
        sb.append("SCHOOL_RATES:\n");
        for (var id : games.keySet()) {
            int w = wins.getOrDefault(id, 0), g = games.get(id);
            sb.append(String.format(Locale.ROOT, "  %s\t%d\t%d\t%.1f%%\t%.1f\t%s%n",
                    id, w, g, 100.0 * w / Math.max(1, g),
                    r.preferredRanges().getOrDefault(id, 8.0),
                    String.join(",", r.loadouts().getOrDefault(id, java.util.List.of()))));
        }
        sb.append("TOP_DAMAGE:\n");
        for (var e : r.topDamage()) sb.append(String.format(Locale.ROOT, "  %s\t%.1f%n", e.getKey(), e.getValue()));
        sb.append("TOP_HOLD_TICKS:\n");
        for (var e : r.topHoldTicks()) sb.append(String.format(Locale.ROOT, "  %s\t%d%n", e.getKey(), e.getValue()));
        sb.append("OVER_75:\n");
        for (var mu : r.overSeventyFive()) {
            sb.append(String.format(Locale.ROOT, "  %s vs %s\t%d-%d-%d\t%.0f%%\t%s\t%s%n",
                    mu.a(), mu.b(), mu.aWins(), mu.bWins(), mu.draws(),
                    mu.maxWinRate() * 100.0, mu.winner(), String.join(",", mu.topCauses())));
        }
        Path out = Path.of("build/sparring-summary.txt");
        Files.createDirectories(out.getParent());
        Files.writeString(out, sb.toString());
        Files.writeString(Path.of("build/fair-fights-changed.txt"), changedLines.toString());
    }
}
