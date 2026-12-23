package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.SchoolDef;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Not a check but a report for whoever tunes balance.json: every school against every other. It only runs when asked:
 * {@code BALANCE_TABLE="50:1,100:1" ./gradlew :common:test --tests '*BalanceTableTest'} (level:prestige, any number of
 * them), and writes {@code common/build/balance-table.md}. {@code BALANCE_DUELS} is the number of duels a pair, 120
 * unless set.
 */
@EnabledIfEnvironmentVariable(named = "BALANCE_TABLE", matches = ".+")
class BalanceTableTest {
    @Test
    void writeTheTable() throws Exception {
        String duels = System.getenv("BALANCE_DUELS");
        int n = duels == null || duels.isBlank() ? 120 : Integer.parseInt(duels.trim());
        var out = new StringBuilder("# Balance table, " + n + " duels a pair\n");
        for (String at : System.getenv("BALANCE_TABLE").split(",")) {
            String[] parts = at.trim().split(":");
            table(out, Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), n);
        }
        Path file = Path.of("build/balance-table.md");
        Files.createDirectories(file.getParent());
        Files.writeString(file, out);
        assertTrue(Files.size(file) > 0);
    }

    private static void table(StringBuilder out, int level, int prestige, int duels) {
        KitCatalog catalog = MagicKits.bundled();
        var at = Fighter.Setup.at(level).withPrestige(prestige);
        List<SchoolDef> schools = catalog.schools().values().stream().filter(s -> catalog.isEnabled(s.id()))
                .sorted(Comparator.comparing(SchoolDef::id)).toList();
        int size = schools.size();
        var fighters = schools.stream().map(s -> SparringSim.fighter(catalog, s, at)).toList();
        var usual = schools.stream().map(s -> SparringSim.sampleLoadouts(catalog, s, new java.util.Random(42L))).toList();
        double[][] wins = new double[size][size];
        IntStream.range(0, size * size).parallel().filter(k -> k / size < k % size).forEach(k -> {
            int a = k / size, b = k % size;
            wins[a][b] = SparringSim.winRatePrepared(catalog, schools.get(a), fighters.get(a), usual.get(a),
                    schools.get(b), fighters.get(b), usual.get(b), duels);
            wins[b][a] = 1 - wins[a][b];
        });
        int lopsided = 0;
        var rows = new ArrayList<String[]>();
        for (int a = 0; a < size; a++) {
            final int me = a;
            for (int b = 0; b < a; b++) if (Math.abs(wins[a][b] - 0.5) > 0.25) lopsided++;
            var foes = IntStream.range(0, size).filter(b -> b != me).boxed()
                    .sorted(Comparator.comparingDouble(b -> wins[me][b])).toList();
            rows.add(new String[]{String.format("%.1f", 100 * Arrays.stream(wins[a]).sum() / (size - 1)), name(schools.get(a)),
                    list(schools, wins[a], foes.subList(0, 4)), list(schools, wins[a], foes.subList(size - 5, size - 1))});
        }
        rows.sort(Comparator.comparingDouble(r -> -Double.parseDouble(r[0])));
        out.append("\n## Level ").append(level).append(", Prestige ").append(prestige).append(": ").append(lopsided)
                .append(" lopsided pairs (over 75%)\n\n| School | Average | Worst fights | Best fights |\n| --- | ---: | --- | --- |\n");
        for (var r : rows) out.append("| ").append(r[1]).append(" | ").append(r[0]).append("% | ").append(r[2]).append(" | ")
                .append(r[3]).append(" |\n");
        loadouts(out, catalog, at);
        if (!"0".equals(System.getenv("BALANCE_STYLES"))) loadoutStyles(out, catalog, schools, fighters, usual, at, duels);
        hopeless(out, catalog, schools, fighters, usual, wins, at, level, duels);
        out.append("\nSlayers and the element they eat (the mage must stay under 48%):\n\n");
        for (int s = 0; s < size; s++) {
            var lost = schools.get(s).lost();
            if (lost == null || !lost.slayer()) continue;
            for (int q = 0; q < size; q++)
                if (!schools.get(q).lostMagic() && lost.elements().contains(mainElement(catalog, schools.get(q))))
                    out.append("- ").append(name(schools.get(q))).append(" v ").append(name(schools.get(s)))
                            .append(String.format(": %.0f%%%n", 100 * wins[q][s]));
        }
    }

    /** An average hides this: how a school does with its worst and best four spells, and which spells carry it. */
    private static void loadouts(StringBuilder out, KitCatalog catalog, Fighter.Setup at) {
        var report = SparringSim.run(catalog, at);
        out.append("\n| School | Worst loadout | Average | Best loadout | Best four spells |\n| --- | ---: | ---: | ---: | --- |\n");
        report.schools().stream().sorted(Comparator.comparingDouble(r -> -r.bestWinRate())).forEach(r ->
                out.append(String.format("| %s | %.0f%% | %.0f%% | %.0f%% | %s |%n", shortId(r.school()), 100 * r.worstWinRate(),
                        100 * r.avgWinRate(), 100 * r.bestWinRate(),
                        String.join(", ", r.bestLoadout().stream().map(BalanceTableTest::shortId).toList()))));
        out.append("\nSpells that carry their school (win rate with it, minus the school's average):\n\n");
        report.topCauses().stream().limit(20).forEach(c -> out.append(String.format("- %s (%s): %+.0f%n", shortId(c.spell()),
                shortId(c.school()), 100 * c.liftVsSchool())));
    }

    /** Step 0: test 40 random loadouts per school of each style against every other school's usual mix. */
    private static void loadoutStyles(StringBuilder out, KitCatalog catalog, List<SchoolDef> schools,
                                      List<Fighter> fighters, List<List<List<com.arcaneguilds.magic.kit.MoveDef>>> usual,
                                      Fighter.Setup at, int duels) {
        String envStyle = System.getenv("BALANCE_STYLE_DUELS");
        int styleDuels = envStyle == null || envStyle.isBlank() ? 40 : Integer.parseInt(envStyle.trim());
        int size = schools.size();
        record StyleResult(String school, double fourAtk, double threeAtkMov, double twoAtkMovDef) {}
        var results = IntStream.range(0, size).parallel().mapToObj(a -> {
            SchoolDef school = schools.get(a);
            var four = sampleStyle(catalog, school, 4, 0, 0, new java.util.Random(101L + a));
            var three = sampleStyle(catalog, school, 3, 1, 0, new java.util.Random(202L + a));
            var two = sampleStyle(catalog, school, 2, 1, 1, new java.util.Random(303L + a));
            double w4 = avgVsMix(catalog, schools, fighters, usual, a, four, styleDuels);
            double w3 = avgVsMix(catalog, schools, fighters, usual, a, three, styleDuels);
            double w2 = avgVsMix(catalog, schools, fighters, usual, a, two, styleDuels);
            return new StyleResult(shortId(school.id()), w4, w3, w2);
        }).toList();
        double avg4 = results.stream().mapToDouble(StyleResult::fourAtk).average().orElse(0);
        double avg3 = results.stream().mapToDouble(StyleResult::threeAtkMov).average().orElse(0);
        double avg2 = results.stream().mapToDouble(StyleResult::twoAtkMovDef).average().orElse(0);
        out.append("\n### Loadout styles vs usual mix (40 random loadouts each, ").append(styleDuels).append(" duels/pair)\n\n");
        out.append(String.format("| Style | Average | Strongest | Weakest |%n| --- | ---: | --- | --- |%n"));
        var top4 = results.stream().max(Comparator.comparingDouble(StyleResult::fourAtk)).orElseThrow();
        var bot4 = results.stream().min(Comparator.comparingDouble(StyleResult::fourAtk)).orElseThrow();
        var top3 = results.stream().max(Comparator.comparingDouble(StyleResult::threeAtkMov)).orElseThrow();
        var bot3 = results.stream().min(Comparator.comparingDouble(StyleResult::threeAtkMov)).orElseThrow();
        var top2 = results.stream().max(Comparator.comparingDouble(StyleResult::twoAtkMovDef)).orElseThrow();
        var bot2 = results.stream().min(Comparator.comparingDouble(StyleResult::twoAtkMovDef)).orElseThrow();
        out.append(String.format("| Four attacks | %.1f%% | %s %.1f%% | %s %.1f%% |%n",
                100 * avg4, top4.school(), 100 * top4.fourAtk(), bot4.school(), 100 * bot4.fourAtk()));
        out.append(String.format("| Three attacks + movement | %.1f%% | %s %.1f%% | %s %.1f%% |%n",
                100 * avg3, top3.school(), 100 * top3.threeAtkMov(), bot3.school(), 100 * bot3.threeAtkMov()));
        out.append(String.format("| Two attacks + movement + defence | %.1f%% | %s %.1f%% | %s %.1f%% |%n",
                100 * avg2, top2.school(), 100 * top2.twoAtkMovDef(), bot2.school(), 100 * bot2.twoAtkMovDef()));
        out.append("\n| School | 4 attacks | 3 atk + mov | 2 atk + mov + def |\n| --- | ---: | ---: | ---: |\n");
        results.stream().sorted(Comparator.comparingDouble(r -> -r.fourAtk())).forEach(r ->
                out.append(String.format("| %s | %.1f%% | %.1f%% | %.1f%% |%n",
                        r.school(), 100 * r.fourAtk(), 100 * r.threeAtkMov(), 100 * r.twoAtkMovDef())));
    }

    private static double avgVsMix(KitCatalog catalog, List<SchoolDef> schools, List<Fighter> fighters,
                                   List<List<List<com.arcaneguilds.magic.kit.MoveDef>>> usual, int me,
                                   List<List<com.arcaneguilds.magic.kit.MoveDef>> loadouts, int duels) {
        if (loadouts.isEmpty()) return 0.5;
        SchoolDef a = schools.get(me);
        Fighter fa = fighters.get(me);
        double sum = 0;
        int n = 0;
        for (int b = 0; b < schools.size(); b++) {
            if (b == me) continue;
            sum += SparringSim.winRatePrepared(catalog, a, fa, loadouts, schools.get(b), fighters.get(b), usual.get(b), duels);
            n++;
        }
        return sum / Math.max(1, n);
    }

    private static List<List<com.arcaneguilds.magic.kit.MoveDef>> sampleStyle(
            KitCatalog catalog, SchoolDef school, int attacks, int moves, int defs, java.util.Random rng) {
        var all = catalog.moves().values().stream().filter(m -> SparringSim.isEligible(m, school))
                .sorted(Comparator.comparing(com.arcaneguilds.magic.kit.MoveDef::id)).toList();
        var atkPool = all.stream().filter(SparringSim::isAttack).toList();
        var movPool = all.stream().filter(SparringSim::isMovement).toList();
        var defPool = all.stream().filter(m -> SparringSim.isDefense(m) && !SparringSim.isMovement(m)).toList();
        var out = new ArrayList<List<com.arcaneguilds.magic.kit.MoveDef>>();
        for (int k = 0; k < SparringSim.LOADOUTS_PER_SCHOOL; k++) {
            var picked = new ArrayList<com.arcaneguilds.magic.kit.MoveDef>();
            var used = new java.util.HashSet<String>();
            pickRandom(atkPool, used, picked, attacks, rng);
            pickRandom(movPool, used, picked, moves, rng);
            pickRandom(defPool, used, picked, defs, rng);
            if (picked.size() < 4) pickRandom(atkPool, used, picked, 4 - picked.size(), rng);
            if (!picked.isEmpty()) out.add(picked);
        }
        return out;
    }

    private static void pickRandom(List<com.arcaneguilds.magic.kit.MoveDef> pool, java.util.HashSet<String> used,
                                   List<com.arcaneguilds.magic.kit.MoveDef> picked, int count, java.util.Random rng) {
        if (pool.isEmpty() || count <= 0) return;
        int added = 0;
        for (int tries = 0; tries < pool.size() * 3 && added < count; tries++) {
            var m = pool.get(rng.nextInt(pool.size()));
            if (used.add(m.id())) {
                picked.add(m);
                added++;
            }
        }
    }

    /** The fights a school wins under a quarter of the time, and whether 15 more levels or an expert player turn them. */
    private static void hopeless(StringBuilder out, KitCatalog catalog, List<SchoolDef> schools, List<Fighter> fighters,
                                 List<List<List<com.arcaneguilds.magic.kit.MoveDef>>> usual, double[][] wins,
                                 Fighter.Setup at, int level, int duels) {
        var higher = Fighter.Setup.at(Math.min(100, level + 15)).withPrestige(at.prestige());
        var expert = at.withSkill(Fighter.Skill.EXPERT);
        int size = schools.size();
        var lines = IntStream.range(0, size * size).parallel().filter(k -> k / size != k % size && wins[k / size][k % size] < 0.25)
                .mapToObj(k -> {
                    int ai = k / size, bi = k % size;
                    var me = schools.get(ai);
                    var foe = schools.get(bi);
                    double up = SparringSim.winRatePrepared(catalog, me, SparringSim.fighter(catalog, me, higher), usual.get(ai),
                            foe, fighters.get(bi), usual.get(bi), duels);
                    double better = SparringSim.winRatePrepared(catalog, me, SparringSim.fighter(catalog, me, expert), usual.get(ai),
                            foe, fighters.get(bi), usual.get(bi), duels);
                    return String.format("| %s v %s | %.0f%% | %.0f%% | %.0f%% |%s%n", name(me), name(foe),
                            100 * wins[ai][bi], 100 * up, 100 * better, up < 0.5 && better < 0.5 ? " **hopeless**" : "");
                }).toList();
        out.append("\n| Fights under 25% | Even | ").append(higher.level() == level ? "same level" : "15 levels higher")
                .append(" | Expert player |\n| --- | ---: | ---: | ---: |\n");
        lines.forEach(out::append);
    }

    private static String shortId(String id) {
        return id.substring(id.indexOf(':') + 1);
    }

    private static String list(List<SchoolDef> schools, double[] wins, List<Integer> foes) {
        return String.join(", ", foes.stream().map(b -> name(schools.get(b)) + " " + Math.round(100 * wins[b])).toList());
    }

    private static String name(SchoolDef school) {
        return shortId(school.id());
    }

    private static String mainElement(KitCatalog catalog, SchoolDef school) {
        var counts = new java.util.TreeMap<String, Integer>();
        Stream.concat(school.starterMoves().stream(), school.poolMoves().stream()).map(catalog::move)
                .filter(m -> m != null && m.damage() > 0).forEach(m -> counts.merge(m.element(), 1, Integer::sum));
        return counts.entrySet().stream().max(java.util.Map.Entry.comparingByValue()).orElseThrow().getKey();
    }
}
