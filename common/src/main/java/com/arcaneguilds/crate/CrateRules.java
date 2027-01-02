package com.arcaneguilds.crate;

import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** The numbers and sums behind the crates: tables, chances, drops. Plain Java, so JUnit can check it without the game. */
public final class CrateRules {
    private CrateRules() {}

    /** This many matching fragments make a key (Brad, Dec 25 2026). */
    public static final int FRAGMENTS = 12;
    /** How long an opening lasts, in ticks. The prize is already the player's when it starts. */
    public static final int OPEN_TICKS = 84;
    /** Keys, and crates, in one big opening (Brad, Jan 2 2027), and how much longer it shows its prizes. */
    public static final int MANY = 3, MANY_TICKS = 30;

    public static int ticks(int openings) {
        return openings > 1 ? OPEN_TICKS + MANY_TICKS : OPEN_TICKS;
    }
    public static final int LOG_SIZE = 20;
    /** Chances are read to a hundredth of a percent. */
    static final double SLACK = .005;

    /** What a mage has just beaten. */
    public enum Foe { MONSTER, MINI_BOSS, BOSS }

    /** The chance that this foe drops one fragment of this crate's key, before the anti-farming share. */
    public static float drop(CrateKind kind, Foe foe) {
        return switch (kind) {
            case RARE -> foe == Foe.MONSTER ? .015f : 0;
            case EPIC -> foe == Foe.BOSS ? .5f : foe == Foe.MINI_BOSS ? .2f : 0;
            case LEGENDARY -> foe == Foe.BOSS ? .1f : 0;
            case COSMETIC -> foe == Foe.BOSS ? .1f : foe == Foe.MINI_BOSS ? .05f : .0025f;
            default -> 0;
        };
    }

    public static final int COMMON = 0, UNCOMMON = 1, RARE = 2, EPIC = 3, LEGENDARY = 4;
    private static final List<String> RARITIES = List.of("common", "uncommon", "rare", "epic", "legendary");

    /**
     * One line of a crate's table: Jewel, an item, or a show piece ({@code look}). {@code orJewel} is paid instead when
     * the item's mod isn't installed; 0 means the item must exist.
     */
    public record Prize(String item, String look, int count, double chance, int rarity, int orJewel) {
        public boolean jewel() {
            return item.equals("jewel");
        }

        public boolean isLook() {
            return !look.isEmpty();
        }
    }

    /** A crate's prizes. {@code complete}: Jewel for a key when the player already owns every look in it. */
    public record Table(List<Prize> prizes, int complete) {}

    /** Reads one crate's file and adds everything wrong with it to {@code problems}. */
    public static Table read(JsonObject json, Predicate<String> itemExists, Predicate<String> lookExists, List<String> problems) {
        var out = new ArrayList<Prize>();
        double total = 0;
        int line = 0;
        if (!json.has("prizes") || !json.get("prizes").isJsonArray()) {
            problems.add("it has no \"prizes\" list");
            return new Table(List.of(), 0);
        }
        for (var e : json.getAsJsonArray("prizes")) {
            line++;
            try {
                var o = e.getAsJsonObject();
                String item = o.has("item") ? o.get("item").getAsString() : "", look = o.has("look") ? o.get("look").getAsString() : "";
                int count = o.has("count") ? o.get("count").getAsInt() : 1, or = o.has("or_jewel") ? o.get("or_jewel").getAsInt() : 0;
                double chance = o.get("chance").getAsDouble();
                int rarity = RARITIES.indexOf(o.has("rarity") ? o.get("rarity").getAsString() : "common");
                if (item.isEmpty() == look.isEmpty()) problems.add("prize " + line + " needs either an \"item\" or a \"look\"");
                else if (!look.isEmpty() && !lookExists.test(look)) problems.add("prize " + line + ": there is no look called " + look);
                else if (!item.isEmpty() && !item.equals("jewel") && or <= 0 && !itemExists.test(item))
                    problems.add("prize " + line + ": there is no item called " + item);
                if (count < 1) problems.add("prize " + line + ": the count must be 1 or more");
                if (!(chance > 0)) problems.add("prize " + line + ": the chance must be more than 0");
                if (rarity < 0) problems.add("prize " + line + ": the rarity must be one of " + String.join(", ", RARITIES));
                total += chance;
                boolean gone = !item.isEmpty() && !item.equals("jewel") && or > 0 && !itemExists.test(item);
                out.add(gone ? new Prize("jewel", "", or, chance, Math.max(0, rarity), 0) : new Prize(item, look, count, chance, Math.max(0, rarity), or));
            } catch (RuntimeException bad) {
                problems.add("prize " + line + " can't be read");
            }
        }
        if (Math.abs(total - 100) > SLACK) problems.add("the chances add up to " + percent(total) + ", not 100%");
        int complete = 0;
        try {
            complete = json.has("complete_jewel") ? json.get("complete_jewel").getAsInt() : 0;
        } catch (RuntimeException bad) {
            problems.add("\"complete_jewel\" must be a whole number");
        }
        if (complete <= 0 && !out.isEmpty() && out.stream().allMatch(Prize::isLook))
            problems.add("a crate of only looks needs \"complete_jewel\", for players who own them all");
        return new Table(List.copyOf(out), complete);
    }

    /**
     * Each prize's real chance for this player, in percent and in the table's order. A look they own drops out (0), and
     * the others share its chance. All zeros when nothing is left to win.
     */
    public static double[] chances(Table t, Set<String> owned) {
        double[] out = new double[t.prizes().size()];
        double left = 0;
        for (int i = 0; i < out.length; i++) {
            var p = t.prizes().get(i);
            if (p.isLook() && owned.contains(p.look())) continue;
            left += out[i] = p.chance();
        }
        if (left > 0) for (int i = 0; i < out.length; i++) out[i] = out[i] * 100 / left;
        return out;
    }

    /** What the chances of each rarity add up to, from common to legendary. */
    public static double[] byRarity(double[] chances, int[] rarities) {
        double[] out = new double[RARITIES.size()];
        for (int i = 0; i < chances.length; i++) out[rarities[i]] += chances[i];
        return out;
    }

    /** The prize for a roll from 0 (inclusive) to 1 (exclusive), or -1 when nothing is left to win. */
    public static int pick(double[] chances, double roll) {
        double total = 0;
        for (double c : chances) total += c;
        double at = roll * total;
        int last = -1;
        for (int i = 0; i < chances.length; i++) {
            if (chances[i] <= 0) continue;
            last = i;
            if (at < chances[i]) return i;
            at -= chances[i];
        }
        return last;
    }

    /** "2.5%", "22%", "10.71%". */
    public static String percent(double p) {
        String s = String.format(java.util.Locale.ROOT, "%.2f", p);
        return s.replaceAll("\\.?0+$", "") + "%";
    }
}
