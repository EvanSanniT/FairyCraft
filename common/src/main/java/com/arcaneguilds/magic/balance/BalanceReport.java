package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.SchoolDef;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Shared report and calibration logic for the server commands and the catalog test. */
public final class BalanceReport {
    private BalanceReport() {}

    /** Minimum moves a {@code <tier>.<kind>} group needs for its own band; smaller groups use {@code any.<kind>}. */
    public static final int MIN_BAND_SAMPLES = 3;

    public record Row(String move, String school, String tier, String kind, double score, BalanceBands.Band band) {
        public String key() {
            return BalanceBands.key(tier, kind);
        }

        public double percentOff() {
            return band == null ? Double.NaN : band.percentOff(score);
        }

        public String csv() {
            return move + "," + school + "," + tier + "," + kind + "," + score + "," + PowerScore.display(score) + ","
                    + (band == null ? "," : band.mid() + "," + percentOff());
        }

        public String tooltip() {
            if (band == null) return "Power " + PowerScore.display(score) + " · band pending";
            return "Power " + PowerScore.display(score) + " · band " + PowerScore.display(band.lo()) + "-"
                    + PowerScore.display(band.hi()) + String.format(Locale.ROOT, " (%+.0f%%)", percentOff());
        }
    }

    public static Row row(MoveDef move, String tier, BalanceBands bands, Map<String, MoveDef> moves) {
        return row(move, null, tier, bands, moves);
    }

    public static Row row(MoveDef move, SchoolDef school, String tier, BalanceBands bands, Map<String, MoveDef> moves) {
        String kind = PowerScore.kind(move).key();
        return new Row(move.id(), move.school(), tier, kind, PowerScore.score(move, school, moves), bands.band(tier, kind));
    }

    public static List<Row> rows(KitCatalog catalog, BalanceBands bands) {
        List<Row> rows = new ArrayList<>();
        for (MoveDef move : new TreeMap<>(catalog.moves()).values()) {
            SchoolDef school = catalog.schools().get(move.school());
            for (String tier : tiers(move, school)) rows.add(row(move, school, tier, bands, catalog.moves()));
        }
        var tuning = com.arcaneguilds.magic.MagicKits.weapons();
        for (var kind : ArsenalEntry.Kind.values()) {
            var attack = tuning.kinds().get(kind);
            for (var rarity : ArsenalEntry.Rarity.values()) {
                String tier = "item_" + rarity.name().toLowerCase(Locale.ROOT);
                String type = PowerScore.Kind.WEAPON.key();
                rows.add(new Row("arcaneguilds:weapon_" + kind.id(), kind.school(),
                        tier, type, PowerScore.weaponScore(attack, tuning.rarities().get(rarity)), bands.band(tier, type)));
            }
        }
        for (var school : new TreeMap<>(catalog.schools()).values()) {
            for (var entry : school.arsenal()) {
                if (entry.weapon() == null) continue;
                var stats = tuning.stats(entry, 1);
                var kind = tuning.kinds().get(entry.weapon().kind());
                String tier = "item_" + entry.rarity().name().toLowerCase(Locale.ROOT);
                String type = PowerScore.Kind.WEAPON.key();
                double score = PowerScore.weaponScore(stats.damage(), stats.cooldown(), stats.reach(), kind.mana());
                rows.add(new Row(entry.id(), school.id(), tier, type, score, bands.band(tier, type)));
            }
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
            tiers.add(move.behavior().flag("weapon_art", false) ? "weapon_art" : PowerScore.tier(move, school, null));
        }
        return tiers;
    }

    public static boolean itemMove(MoveDef move, ArsenalEntry item) {
        boolean itemSpell = move.behavior().flag("item", false) && move.behavior().flag("form_only", false)
                && item.id().equals(move.form());
        boolean partialSoul = item.isSoul() && item.form().equals(move.id());
        return itemSpell || partialSoul || item.moves().contains(move.id()) || item.fullMoves().contains(move.id());
    }

    /**
     * Each {@code <tier>.<kind>} group with at least {@link #MIN_BAND_SAMPLES} moves gets its median as its
     * band; every kind also gets an {@code any.<kind>} band from all its moves, used by the small groups.
     */
    public static BalanceBands calibrate(List<Row> rows, BalanceBands settings) {
        var samples = new TreeMap<String, List<Double>>();
        for (Row row : rows) {
            if (settings.ignore().contains(row.move())) continue;
            samples.computeIfAbsent(row.key(), key -> new ArrayList<>()).add(row.score());
            samples.computeIfAbsent(BalanceBands.key("any", row.kind()), key -> new ArrayList<>()).add(row.score());
        }
        var medians = new TreeMap<String, Double>();
        samples.forEach((key, scores) -> {
            if (!key.startsWith("any.") && scores.size() < MIN_BAND_SAMPLES) return;
            medians.put(key, median(scores));
        });
        return new BalanceBands(settings.tolerance(), medians, settings.ignore());
    }

    private static double median(List<Double> scores) {
        scores.sort(Double::compare);
        int n = scores.size();
        return (scores.get((n - 1) / 2) + scores.get(n / 2)) / 2;
    }

    /** Item rarities whose attack band is not above the rarity before it (diagnostic warning only). */
    public static List<String> rarityOrderProblems(BalanceBands bands) {
        List<String> problems = new ArrayList<>();
        String previous = null;
        double previousMid = 0;
        for (var rarity : ArsenalEntry.Rarity.values()) {
            String tier = "item_" + rarity.name().toLowerCase(Locale.ROOT);
            var band = bands.band(BalanceBands.key(tier, PowerScore.Kind.ATTACK.key()));
            if (band == null) continue;
            if (previous != null && band.mid() <= previousMid) {
                problems.add(tier + " attack band " + PowerScore.display(band.mid()) + " is not above "
                        + previous + " " + PowerScore.display(previousMid));
            }
            previous = tier;
            previousMid = band.mid();
        }
        return problems;
    }

    public static List<Row> furthest(List<Row> rows) {
        Set<String> shown = new HashSet<>();
        return rows.stream().filter(row -> row.band() != null)
                .sorted(Comparator.comparingDouble((Row row) -> Math.abs(row.percentOff())).reversed()
                        .thenComparing(Row::move).thenComparing(Row::key))
                .filter(row -> shown.add(row.move())).limit(10).toList();
    }

    public static String csv(List<Row> rows) {
        var csv = new StringBuilder("move,school,tier,kind,score,display,band_mid,percent_off\n");
        for (Row row : rows) csv.append(row.csv()).append('\n');
        return csv.toString();
    }
}
