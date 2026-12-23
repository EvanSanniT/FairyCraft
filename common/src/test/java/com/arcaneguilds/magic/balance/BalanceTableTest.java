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
        double[][] wins = new double[size][size];
        IntStream.range(0, size * size).parallel().filter(k -> k / size < k % size).forEach(k -> {
            int a = k / size, b = k % size;
            wins[a][b] = SparringSim.winRate(catalog, schools.get(a), at, schools.get(b), at, duels);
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
        hopeless(out, catalog, schools, wins, at, level, duels);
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

    /** The fights a school wins under a quarter of the time, and whether 15 more levels or an expert player turn them. */
    private static void hopeless(StringBuilder out, KitCatalog catalog, List<SchoolDef> schools, double[][] wins,
                                 Fighter.Setup at, int level, int duels) {
        var higher = Fighter.Setup.at(Math.min(100, level + 15)).withPrestige(at.prestige());
        var expert = at.withSkill(Fighter.Skill.EXPERT);
        int size = schools.size();
        var lines = IntStream.range(0, size * size).parallel().filter(k -> k / size != k % size && wins[k / size][k % size] < 0.25)
                .mapToObj(k -> {
                    var me = schools.get(k / size);
                    var foe = schools.get(k % size);
                    double up = SparringSim.winRate(catalog, me, higher, foe, at, duels);
                    double better = SparringSim.winRate(catalog, me, expert, foe, at, duels);
                    return String.format("| %s v %s | %.0f%% | %.0f%% | %.0f%% |%s%n", name(me), name(foe),
                            100 * wins[k / size][k % size], 100 * up, 100 * better, up < 0.5 && better < 0.5 ? " **hopeless**" : "");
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
