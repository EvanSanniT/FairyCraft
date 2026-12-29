package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.magic.balance.Fighter;
import com.arcaneguilds.magic.balance.SparringSim;
import com.arcaneguilds.magic.balance.SpellReach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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
                // Part 9: only holds that stop you keep the 3x rule; a slow keeps 1.5x.
                double times = FairFights.isHardHold(m) ? 3 : FairFights.SLOW_COOLDOWN;
                assertTrue(cd >= ht * times, m.id() + " must satisfy its hold rule: " + cd + " < " + ht * times);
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
                int rule = FairFights.isHardHold(m) ? ht * 3 : (int) Math.ceil(ht * FairFights.SLOW_COOLDOWN);
                if (ht > 0 && rule > oldCd) { threeX++; reasons.add(String.format(Locale.ROOT, "hold rule (%dt -> %dt)", ht, rule)); }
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
        long highOut = r.schools().stream().filter(SparringSim.SchoolSummary::isHighOutlier).count();
        long lowOut = r.schools().stream().filter(SparringSim.SchoolSummary::isLowOutlier).count();
        sb.append(String.format(Locale.ROOT,
                "MATCHUPS=%d OVER_75=%d HIGH_OUTLIERS=%d LOW_OUTLIERS=%d%n",
                r.matchups().size(), r.overSeventyFive().size(), highOut, lowOut));
        // Schools drift apart as they level, so the same test runs at both ends too (power balance step B1).
        var ends = java.util.stream.Stream.of(1, 100).parallel()
                .map(level -> SparringSim.run(catalog, Fighter.Setup.at(level))).toList();
        sb.append(String.format(Locale.ROOT, "OVER_75_LEVEL_1=%d OVER_75_LEVEL_100=%d%n",
                ends.get(0).overSeventyFive().size(), ends.get(1).overSeventyFive().size()));
        // Steps B2 and B3: nobody runs away and nobody is left behind at any level. Before them, 350 to 503 of the 703
        // matchups were lopsided. What is left is mostly a Slayer eating the only element the other school has.
        for (var report : java.util.List.of(ends.get(0), r, ends.get(1))) {
            assertTrue(report.overSeventyFive().size() <= 60, "lopsided matchups: " + report.overSeventyFive().size());
            for (var sc : report.schools())
                assertTrue(sc.avgWinRate() > 0.35 && sc.avgWinRate() < 0.68, sc.school() + (report == r ? "" : report == ends.get(0) ? " at Level 1" : " at Level 100") + " wins " + sc.avgWinRate());
            assertEquals(0.60, slayersAgainstOthers(catalog, report), 0.05, "Slayers win about 60% of even fights");
        }
        sb.append("SCHOOL_RATES:\n");
        for (var sc : r.schools()) {
            sb.append(String.format(Locale.ROOT, "  %s\t%d\t%d\t%.1f%%\t%.1f%%\t%.1f%%\t%.1f\t%s\t%s%n",
                    sc.school(), sc.wins(), sc.games(),
                    sc.avgWinRate() * 100.0, sc.bestWinRate() * 100.0, sc.worstWinRate() * 100.0,
                    sc.avgPrefRange(),
                    String.join(",", sc.bestLoadout()),
                    String.join(",", sc.worstLoadout())));
        }
        sb.append("TOP_CAUSES:\n");
        for (var e : r.topCauses()) {
            sb.append(String.format(Locale.ROOT, "  %s\t%s\t%d\t%d\t%.1f%%\t%+.1f%%\t%.1f\t%d%n",
                    e.spell(), e.school(), e.wins(), e.games(), e.winRate() * 100.0, e.liftVsSchool() * 100.0,
                    e.totalDamage(), e.totalHoldTicks()));
        }
        sb.append("TOP_DAMAGE:\n");
        for (var e : r.topDamage()) {
            sb.append(String.format(Locale.ROOT, "  %s\t%.1f%n", e.spell(), e.totalDamage()));
        }
        sb.append("TOP_HOLD_TICKS:\n");
        for (var e : r.topHoldTicks()) {
            sb.append(String.format(Locale.ROOT, "  %s\t%d%n", e.spell(), e.totalHoldTicks()));
        }
        Path out = Path.of("build/sparring-summary.txt");
        Files.createDirectories(out.getParent());
        Files.writeString(out, sb.toString());
        Files.writeString(Path.of("build/fair-fights-changed.txt"), changedLines.toString());
    }

    private static double slayersAgainstOthers(com.arcaneguilds.magic.kit.KitCatalog catalog, SparringSim.Report report) {
        double wins = 0, games = 0;
        for (var m : report.matchups()) {
            boolean a = slayer(catalog, m.a()), b = slayer(catalog, m.b());
            if (a == b || catalog.schools().get(a ? m.b() : m.a()).lostMagic()) continue;
            wins += (a ? m.aWins() : m.bWins()) + m.draws() / 2.0;
            games += m.aWins() + m.bWins() + m.draws();
        }
        return wins / games;
    }

    private static boolean slayer(com.arcaneguilds.magic.kit.KitCatalog catalog, String school) {
        var lost = catalog.schools().get(school).lost();
        return lost != null && lost.slayer();
    }

    @Test
    void pvpDialsCoverEverySchoolAndTanksKeepTheirToughness() {
        var catalog = MagicKits.bundled();
        for (var school : catalog.schools().values()) {
            if (!catalog.isEnabled(school.id())) continue;
            assertTrue(FairFights.settings().pvpDials().containsKey(school.id()), school.id() + " needs a pvp dial");
            double dealt = FairFights.pvpDealt(school.id()), taken = FairFights.pvpTaken(school.id(), school.role());
            assertTrue(dealt >= FairFights.MIN_DIAL && dealt <= FairFights.MAX_DIAL, school.id() + " " + dealt);
            assertEquals(school.role() == com.arcaneguilds.magic.kit.MagicRole.TANK ? 1 : 1 / dealt, taken, 1e-9, school.id());
        }
        assertEquals(1, FairFights.pvpDealt("arcaneguilds:unknown"));
    }

    /** From Prestige III every stat fights, so the schools listed in {@code pvp_dials_prestige} use their own dial. */
    @Test
    void prestigeDialsOnlyCountFromPrestigeThree() {
        String iron = "arcaneguilds:iron_dragon_slayer", guns = "arcaneguilds:guns_magic";
        assertTrue(FairFights.pvpDealt(iron, true) > FairFights.pvpDealt(iron, false));
        assertEquals(FairFights.pvpDealt(iron), FairFights.pvpDealt(iron, false));
        assertEquals(FairFights.pvpDealt(guns), FairFights.pvpDealt(guns, true), "a school that isn't listed keeps its dial");
        assertEquals(1, FairFights.pvpTaken(iron, com.arcaneguilds.magic.kit.MagicRole.TANK, true), "tanks stay as tough");
    }

    /** Evan (Dec 23): the toughest schools should beat Demon and Celestial Spirit, but not hopelessly. */
    @Test
    void theToughestSchoolsWinWithoutCrushingDemonAndCelestial() {
        var catalog = MagicKits.bundled();
        for (int prestige : new int[]{1, 3}) for (String weak : new String[]{"demon", "celestial_spirit"})
            for (String tough : new String[]{"titan", "iron_dragon_slayer", "lightning_god_slayer"}) {
                var at = com.arcaneguilds.magic.balance.Fighter.Setup.at(50).withPrestige(prestige);
                double wins = com.arcaneguilds.magic.balance.SparringSim.winRate(catalog,
                        catalog.schools().get("arcaneguilds:" + weak), at, catalog.schools().get("arcaneguilds:" + tough), at, 300);
                assertTrue(wins > 0.24 && wins < 0.6, weak + " wins " + wins + " against " + tough + " at Prestige " + prestige);
            }
    }

    /** Evan, Dec 22 2026: bullets pierce half of a tank's 25% protection. Dec 23: Demon's curses nearly half. */
    @Test
    void gunsPierceHalfOfATanksProtection() {
        var tank = com.arcaneguilds.magic.kit.MagicRole.TANK;
        String guns = "arcaneguilds:guns_magic";
        assertEquals(0.875, com.arcaneguilds.magic.kit.MagicRole.TANK_TAKEN * FairFights.tankPierce(guns, tank), 1e-9);
        assertEquals(1, FairFights.tankPierce(guns, com.arcaneguilds.magic.kit.MagicRole.ATTACKER));
        assertEquals(1, FairFights.tankPierce("arcaneguilds:fire", tank));
        assertTrue(FairFights.tankPierce("arcaneguilds:demon", tank) > 1);
        assertEquals(1, FairFights.tankPierce(null, tank));
        var catalog = MagicKits.bundled();
        var at = com.arcaneguilds.magic.balance.Fighter.Setup.at(50);
        double wins = com.arcaneguilds.magic.balance.SparringSim.winRate(catalog, catalog.schools().get(guns), at,
                catalog.schools().get("arcaneguilds:titan"), at, 600);
        assertTrue(wins > 0.28 && wins < 0.5, "Guns wins " + wins + " against Titan");
    }

    /** Evan (Dec 22): from Prestige III nobody wins just by putting every point into Health, Defense and Magic Power. */
    @Test
    void stackingThreeStatsIsNoAutomaticWinFromPrestigeThree() {
        var catalog = MagicKits.bundled();
        var setup = com.arcaneguilds.magic.balance.Fighter.Setup.at(100).withPrestige(3);
        double[] stack = {0, .3, .2, 0, .5, 0, 0};  // Strength, Health, Defense, Mana, Magic Power, Focus, Speed
        double wins = 0;
        int pairs = 0;
        var names = List.of("wind", "fire", "titan", "fire_dragon_slayer", "guns_magic", "water", "teleport", "seith_magic");
        for (var a : names)
            for (var b : names) {
                var stacked = withWeights(catalog.schools().get("arcaneguilds:" + a), stack);
                var plain = catalog.schools().get("arcaneguilds:" + b);
                wins += SparringSim.winRate(catalog, stacked, setup, plain, setup, 30);
                wins += 1 - SparringSim.winRate(catalog, plain, setup, stacked, setup, 30);
                pairs += 2;
            }
        double rate = wins / pairs;
        // With short waits a mage without a single Mana or Focus point runs dry, so this build loses more than it wins.
        assertTrue(rate > .25 && rate < .75, "Stacking should be playable, never an automatic win: " + rate);
    }

    /** Evan (Dec 26): every stat powers your magic, but leaning on one is a choice, never an automatic win. */
    @Test
    void leaningOnTheMainStatIsNoAutomaticWin() {
        var catalog = MagicKits.bundled();
        var setup = com.arcaneguilds.magic.balance.Fighter.Setup.at(100).withPrestige(3);
        var foes = List.of("wind", "fire", "titan", "fire_dragon_slayer", "guns_magic", "water");
        for (var a : List.of("high_speed", "sword_magic", "beast", "titan", "arc_of_time", "script_magic", "fire")) {
            var school = catalog.schools().get("arcaneguilds:" + a);
            // Half of every point goes into the main stat, the rest as usual; all of them in one stat loses nearly every duel.
            double[] one = new double[7];
            for (var stat : com.arcaneguilds.magic.progress.Stat.values()) one[stat.ordinal()] = school.statWeights().get(stat) / school.statWeights().sum() / 2;
            one[com.arcaneguilds.magic.progress.StatPower.main(school.id()).ordinal()] += .5;
            double wins = 0, before = 0;
            for (var b : foes) {
                var foe = catalog.schools().get("arcaneguilds:" + b);
                wins += SparringSim.winRate(catalog, withWeights(school, one), setup, foe, setup, 60);
                before += SparringSim.winRate(catalog, school, setup, foe, setup, 60);
            }
            assertTrue(wins / foes.size() < .75, a + " with one stat wins " + wins / foes.size() + ", usually " + before / foes.size());
        }
    }

    @Test
    void theMonsterDialsNameRealSchoolsAndStaySmall() {
        MagicKits.bundled();   // loads balance.json
        var dials = FairFights.settings().monsterDials();
        assertFalse(dials.isEmpty());
        dials.forEach((school, dial) -> {
            assertTrue(MagicKits.bundled().schools().containsKey(school), school);
            assertTrue(dial >= .85 && dial <= 1.35, school + " " + dial);
            assertEquals(dial, FairFights.monsterDealt(school), 1e-9);
        });
        assertEquals(1, FairFights.monsterDealt("arcaneguilds:fire"));
        assertEquals(1, FairFights.monsterDealt(null));
    }

    private static com.arcaneguilds.magic.kit.SchoolDef withWeights(com.arcaneguilds.magic.kit.SchoolDef s, double[] w) {
        return new com.arcaneguilds.magic.kit.SchoolDef(s.id(), s.path(), s.lostMagic(), s.starterMoves(), s.legacyKit(),
                s.poolMoves(), new com.arcaneguilds.magic.progress.StatWeights(w), s.grows(), s.arsenal(), s.role(),
                s.fullForms(), s.wip(), s.lost(), s.arsenalTarget(), s.chainName(), s.movementMoves(), s.startItems());
    }
}
