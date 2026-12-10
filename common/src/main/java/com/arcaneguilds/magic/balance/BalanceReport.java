package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.SchoolDef;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Shared report and calibration logic for the server commands and the catalog test. */
public final class BalanceReport {
    private BalanceReport() {}

    public record Row(String move, String school, String tier, double score, BalanceBands.Band band) {
        public double percentOff() {
            return band == null ? Double.NaN : band.percentOff(score);
        }

        public String csv() {
            return move + "," + school + "," + tier + "," + score + ","
                    + (band == null ? "," : band.mid() + "," + percentOff());
        }

        public String tooltip() {
            if (band == null) return "Power " + number(score) + " · band pending";
            return "Power " + number(score) + " · band " + number(band.lo()) + "-" + number(band.hi())
                    + String.format(Locale.ROOT, " (%+.0f%%)", percentOff());
        }

        private static String number(double value) {
            return BigDecimal.valueOf(value).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        }
    }

    public static Row row(MoveDef move, String tier, BalanceBands bands) {
        return new Row(move.id(), move.school(), tier, PowerScore.score(move), bands.band(tier));
    }

    public static List<Row> rows(KitCatalog catalog, BalanceBands bands) {
        List<Row> rows = new ArrayList<>();
        for (MoveDef move : new TreeMap<>(catalog.moves()).values()) {
            SchoolDef school = catalog.schools().get(move.school());
            for (String tier : tiers(move, school)) rows.add(row(move, tier, bands));
        }
        return rows;
    }

    /** An item spell shared by several entries contributes once to each applicable rarity tier. */
    private static Set<String> tiers(MoveDef move, SchoolDef school) {
        Set<String> tiers = new TreeSet<>();
        if (school != null) {
            for (var item : school.arsenal()) {
                if (itemMove(move, item)) {
                    tiers.add(PowerScore.tier(move, school, item));
                }
            }
        }
        if (tiers.isEmpty()) {
            tiers.add(PowerScore.tier(move, school, null));
        }
        return tiers;
    }

    public static boolean itemMove(MoveDef move, ArsenalEntry item) {
        boolean itemSpell = move.behavior().flag("item", false) && move.behavior().flag("form_only", false)
                && item.id().equals(move.form());
        return itemSpell || item.moves().contains(move.id()) || item.fullMoves().contains(move.id());
    }

    public static BalanceBands calibrate(List<Row> rows, BalanceBands settings) {
        var samples = new TreeMap<String, List<Double>>();
        for (Row row : rows) {
            if (!settings.ignore().contains(row.move())) {
                samples.computeIfAbsent(row.tier(), tier -> new ArrayList<>()).add(row.score());
            }
        }
        var medians = new TreeMap<String, Double>();
        samples.forEach((tier, scores) -> {
            scores.sort(Double::compare);
            int n = scores.size();
            medians.put(tier, (scores.get((n - 1) / 2) + scores.get(n / 2)) / 2);
        });
        return new BalanceBands(settings.tolerance(), medians, settings.ignore());
    }

    public static List<Row> furthest(List<Row> rows) {
        Set<String> shown = new HashSet<>();
        return rows.stream().filter(row -> row.band() != null)
                .sorted(Comparator.comparingDouble((Row row) -> Math.abs(row.percentOff())).reversed()
                        .thenComparing(Row::move).thenComparing(Row::tier))
                .filter(row -> shown.add(row.move())).limit(10).toList();
    }

    public static String csv(List<Row> rows) {
        var csv = new StringBuilder("move,school,tier,score,band_mid,percent_off\n");
        for (Row row : rows) csv.append(row.csv()).append('\n');
        return csv.toString();
    }
}
