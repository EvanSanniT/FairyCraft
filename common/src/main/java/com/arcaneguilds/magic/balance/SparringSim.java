package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.Elements;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.SchoolDef;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Equal-level bot sparring report (Phase 4 Part 4: Fair fights, v3).
 * Picks each school's top 4 available spells and fights every other school 10 times under FairFights
 * cooldown floors, shared 0.4 s cast gap, 1.5 s post-hold free window, and 3-hit break on holds &gt; 2 s.
 */
public final class SparringSim {
    private SparringSim() {}

    public static final int MATCHES_PER_PAIR = 10;
    private static final double BOT_HP = 120.0;
    private static final double BOT_MANA = 120.0;
    private static final double MANA_REGEN_PER_TICK = 0.35; // 7/s
    private static final int MAX_TICKS = 1600;              // 80 s max duel

    public record Matchup(String a, String b, int aWins, int bWins, int draws) {
        public double maxWinRate() {
            return Math.max(aWins, bWins) / (double) Math.max(1, aWins + bWins + draws);
        }
    }

    public record Report(List<Matchup> matchups, List<Matchup> overSeventy,
                         List<Map.Entry<String, Double>> topDamage,
                         List<Map.Entry<String, Long>> topHoldTicks,
                         Map<String, List<String>> loadouts) {}

    public static List<MoveDef> topFour(KitCatalog catalog, SchoolDef school) {
        var candidates = new ArrayList<MoveDef>();
        for (var m : catalog.moves().values()) {
            if (!m.school().equals(school.id())) continue;
            if (m.behavior().flag("dodge", false) || m.behavior().type().endsWith(":form")) continue;
            if (LoadoutRules.isFormOnly(m) || m.behavior().flag("item", false)) continue;
            if (m.damage() <= 0 && !FairFights.isHardHold(m)) continue;
            candidates.add(m);
        }
        candidates.sort(Comparator.comparingDouble(SparringSim::scoreMove).reversed().thenComparing(MoveDef::id));
        if (candidates.size() > 4) return new ArrayList<>(candidates.subList(0, 4));
        return candidates;
    }

    private static double scoreMove(MoveDef m) {
        int cd = Math.max(10, FairFights.applyCooldownFloor(m, m.cooldownTicks()));
        double dps = (m.damage() * (FairFights.isHardToDodge(m) ? 1.15 : 0.9)) / (cd / 20.0);
        double cc = FairFights.isHardHold(m) ? FairFights.holdTicks(m) * 0.08 : 0;
        return dps + cc;
    }

    private static final class Bot {
        final String school;
        final List<MoveDef> spells;
        final long[] ready;
        double hp = BOT_HP;
        double mana = BOT_MANA;
        long lastCast = -100;
        long pinUntil = 0;
        long pinDuration = 0;
        int pinHits = 0;
        long freeUntil = 0;

        Bot(String school, List<MoveDef> spells) {
            this.school = school;
            this.spells = spells;
            this.ready = new long[spells.size()];
        }
    }

    public static Report run(KitCatalog catalog) {
        var schools = catalog.schools().values().stream()
                .filter(s -> catalog.isEnabled(s.id()))
                .sorted(Comparator.comparing(SchoolDef::id))
                .toList();
        var loadouts = new HashMap<String, List<MoveDef>>();
        var loadoutNames = new HashMap<String, List<String>>();
        for (var s : schools) {
            var top = topFour(catalog, s);
            loadouts.put(s.id(), top);
            loadoutNames.put(s.id(), top.stream().map(MoveDef::id).toList());
        }
        var damageBySpell = new HashMap<String, Double>();
        var holdBySpell = new HashMap<String, Long>();
        var matchups = new ArrayList<Matchup>();
        var over = new ArrayList<Matchup>();
        Random rng = new Random(42L);

        for (int i = 0; i < schools.size(); i++) {
            for (int j = i + 1; j < schools.size(); j++) {
                String sa = schools.get(i).id();
                String sb = schools.get(j).id();
                int wa = 0, wb = 0, dr = 0;
                for (int m = 0; m < MATCHES_PER_PAIR; m++) {
                    int winner = fight(sa, loadouts.get(sa), sb, loadouts.get(sb), rng, damageBySpell, holdBySpell);
                    if (winner > 0) wa++;
                    else if (winner < 0) wb++;
                    else dr++;
                }
                Matchup mu = new Matchup(sa, sb, wa, wb, dr);
                matchups.add(mu);
                if (mu.maxWinRate() > 0.70) over.add(mu);
            }
        }
        var topDmg = damageBySpell.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed()).limit(15).toList();
        var topHold = holdBySpell.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(15).toList();
        return new Report(matchups, over, topDmg, topHold, loadoutNames);
    }

    private static int fight(String sa, List<MoveDef> la, String sb, List<MoveDef> lb,
                             Random rng, Map<String, Double> dmgTotals, Map<String, Long> holdTotals) {
        Bot a = new Bot(sa, la);
        Bot b = new Bot(sb, lb);
        for (int t = 0; t < MAX_TICKS; t++) {
            a.mana = Math.min(BOT_MANA, a.mana + MANA_REGEN_PER_TICK);
            b.mana = Math.min(BOT_MANA, b.mana + MANA_REGEN_PER_TICK);
            if (a.pinUntil > 0 && t >= a.pinUntil) {
                a.pinUntil = 0;
                a.freeUntil = t + FairFights.FREE_WINDOW_TICKS;
            }
            if (b.pinUntil > 0 && t >= b.pinUntil) {
                b.pinUntil = 0;
                b.freeUntil = t + FairFights.FREE_WINDOW_TICKS;
            }
            act(a, b, t, rng, dmgTotals, holdTotals);
            if (b.hp <= 0) return 1;
            act(b, a, t, rng, dmgTotals, holdTotals);
            if (a.hp <= 0) return -1;
        }
        return Double.compare(a.hp, b.hp);
    }

    private static void act(Bot atk, Bot def, int t, Random rng,
                            Map<String, Double> dmgTotals, Map<String, Long> holdTotals) {
        if (t < atk.pinUntil) return;
        if (t < atk.lastCast + FairFights.CAST_GAP_TICKS) return;
        int best = -1;
        double bestVal = -1;
        for (int i = 0; i < atk.spells.size(); i++) {
            MoveDef m = atk.spells.get(i);
            if (t < atk.ready[i] || atk.mana < m.cost()) continue;
            double v = m.damage() + (FairFights.isHardHold(m) && t >= def.freeUntil ? 6 : 0) + rng.nextDouble() * 4.0;
            if (v > bestVal) {
                bestVal = v;
                best = i;
            }
        }
        if (best < 0) return;
        MoveDef m = atk.spells.get(best);
        atk.mana -= m.cost();
        int cd = FairFights.applyCooldownFloor(m, m.cooldownTicks());
        atk.ready[best] = t + cd;
        atk.lastCast = t;

        double hitChance = t < def.pinUntil ? 0.95 : FairFights.isHardToDodge(m) ? 0.85 : (FairFights.isAreaMove(m) ? 0.72 : 0.62);
        if (rng.nextDouble() > hitChance) return;

        double dealt = m.damage();
        if (dealt > 0) {
            def.hp -= dealt;
            dmgTotals.merge(m.id(), dealt, Double::sum);
            if (t < def.pinUntil && def.pinDuration > FairFights.LONG_HOLD_TICKS) {
                def.pinHits++;
                if (def.pinHits >= FairFights.LONG_HOLD_BREAK_HITS) {
                    def.pinUntil = 0;
                    def.freeUntil = t + FairFights.FREE_WINDOW_TICKS;
                }
            }
        }
        if (FairFights.isHardHold(m) && t >= def.freeUntil && t >= def.pinUntil) {
            int ht = FairFights.holdTicks(m);
            def.pinUntil = t + ht;
            def.pinDuration = ht;
            def.pinHits = 0;
            holdTotals.merge(m.id(), (long) ht, Long::sum);
        }
    }

    public static void main(String[] args) {
        Report r = run(MagicKits.bundled());
        System.out.printf(Locale.ROOT, "MATCHUPS=%d OVER_70=%d%n", r.matchups().size(), r.overSeventy().size());
        System.out.println("--- TOP DAMAGE ---");
        for (var e : r.topDamage()) System.out.printf(Locale.ROOT, "  %s: %.1f%n", e.getKey(), e.getValue());
        System.out.println("--- TOP HOLD TICKS ---");
        for (var e : r.topHoldTicks()) System.out.printf(Locale.ROOT, "  %s: %d%n", e.getKey(), e.getValue());
        System.out.println("--- OVER 70% MATCHUPS ---");
        for (var mu : r.overSeventy()) {
            System.out.printf(Locale.ROOT, "  %s vs %s: %d-%d-%d (%.0f%%)%n",
                    mu.a(), mu.b(), mu.aWins(), mu.bWins(), mu.draws(), mu.maxWinRate() * 100.0);
        }
    }
}
