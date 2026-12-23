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

    private static String list(List<SchoolDef> schools, double[] wins, List<Integer> foes) {
        return String.join(", ", foes.stream().map(b -> name(schools.get(b)) + " " + Math.round(100 * wins[b])).toList());
    }

    private static String name(SchoolDef school) {
        return school.id().substring(school.id().indexOf(':') + 1);
    }

    private static String mainElement(KitCatalog catalog, SchoolDef school) {
        var counts = new java.util.TreeMap<String, Integer>();
        Stream.concat(school.starterMoves().stream(), school.poolMoves().stream()).map(catalog::move)
                .filter(m -> m != null && m.damage() > 0).forEach(m -> counts.merge(m.element(), 1, Integer::sum));
        return counts.entrySet().stream().max(java.util.Map.Entry.comparingByValue()).orElseThrow().getKey();
    }
}
