package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.MoveRole;
import com.arcaneguilds.magic.kit.SchoolDef;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Equal-level bot sparring report (Phase 4 Part 4: Fair fights, v3 — upgraded bots).
 * Each school picks a role-balanced 4-spell loadout (damage, area/control, defense, movement
 * where available). Bots strafe, keep their school's preferred range, respect wind-ups, and react
 * with shields/walls/dodges against big hits or while held — all under FairFights cooldown floors,
 * 0.4 s shared cast gap, 1.5 s post-hold free window, and 3-hit break on holds &gt; 2 s.
 */
public final class SparringSim {
    private SparringSim() {}

    public static final int MATCHES_PER_PAIR = 10;
    private static final double BOT_HP = 120.0;
    private static final double BOT_MANA = 120.0;
    private static final double MANA_REGEN_PER_TICK = 0.35; // 7/s
    private static final int MAX_TICKS = 1800;              // 90 s max duel
    private static final double ARENA_RADIUS = 20.0;
    private static final double MOVE_SPEED = 0.21;          // ~4.2 blocks/s
    private static final double WINDUP_SPEED = 0.08;
    private static final double DODGE_DASH_BLOCKS = 3.5;
    private static final int DODGE_IFRAMES = 6;

    public record Matchup(String a, String b, int aWins, int bWins, int draws, List<String> topCauses) {
        public double maxWinRate() {
            return Math.max(aWins, bWins) / (double) Math.max(1, aWins + bWins + draws);
        }

        public String winner() {
            return aWins >= bWins ? a : b;
        }
    }

    public record Report(List<Matchup> matchups, List<Matchup> overSeventy, List<Matchup> overSeventyFive,
                         List<Map.Entry<String, Double>> topDamage,
                         List<Map.Entry<String, Long>> topHoldTicks,
                         Map<String, List<String>> loadouts,
                         Map<String, Double> preferredRanges) {}

    private static boolean isDefense(MoveDef m) {
        if (m == null) return false;
        String t = m.behavior().type();
        return t.endsWith(":shield") || t.endsWith(":wall") || m.role() == MoveRole.DEFENSIVE;
    }

    private static boolean isMovement(MoveDef m) {
        if (m == null) return false;
        BehaviorDef b = m.behavior();
        String t = b.type();
        return b.flag("dodge", false) || b.flag("teleport", false) || t.endsWith(":blink");
    }

    private static boolean isAreaOrControl(MoveDef m) {
        return FairFights.isAreaMove(m) || FairFights.isHardHold(m) || FairFights.holdTicks(m) >= 20;
    }

    private static boolean isEligible(MoveDef m, SchoolDef school) {
        if (!m.school().equals(school.id())) return false;
        if (m.behavior().type().endsWith(":form")) return false;
        if (LoadoutRules.isFormOnly(m) || m.behavior().flag("item", false)) return false;
        return true;
    }

    /** Role-balanced 4-spell loadout: damage, area/control, defense, movement (filling gaps with best combat spells). */
    public static List<MoveDef> roleLoadout(KitCatalog catalog, SchoolDef school) {
        var all = new ArrayList<MoveDef>();
        for (var m : catalog.moves().values()) {
            if (isEligible(m, school)) all.add(m);
        }
        var picked = new ArrayList<MoveDef>();
        var used = new HashSet<String>();

        // 1. Damage (pure damage DPS, non-hold single-target/poke/finisher; fall back to any damage spell)
        all.stream()
                .filter(m -> !isMovement(m) && !isDefense(m) && m.damage() > 0 && !FairFights.isAreaMove(m) && !FairFights.isHardHold(m))
                .max(Comparator.comparingDouble(SparringSim::scoreDamage).thenComparing(MoveDef::id))
                .or(() -> all.stream()
                        .filter(m -> !isMovement(m) && !isDefense(m) && m.damage() > 0 && !FairFights.isAreaMove(m))
                        .max(Comparator.comparingDouble(SparringSim::scoreDamage).thenComparing(MoveDef::id)))
                .ifPresent(m -> { picked.add(m); used.add(m.id()); });

        // 2. Area or Control
        all.stream()
                .filter(m -> !used.contains(m.id()) && !isMovement(m) && !isDefense(m) && isAreaOrControl(m))
                .max(Comparator.comparingDouble(SparringSim::scoreOffense).thenComparing(MoveDef::id))
                .ifPresent(m -> { picked.add(m); used.add(m.id()); });

        // 3. Defense (shield / wall / defensive aura)
        all.stream()
                .filter(m -> !used.contains(m.id()) && isDefense(m) && !isMovement(m))
                .max(Comparator.comparingDouble(SparringSim::scoreDefense).thenComparing(MoveDef::id))
                .ifPresent(m -> { picked.add(m); used.add(m.id()); });

        // 4. Movement (dodge / blink / teleport)
        all.stream()
                .filter(m -> !used.contains(m.id()) && isMovement(m))
                .max(Comparator.comparingDouble(SparringSim::scoreMovement).thenComparing(MoveDef::id))
                .ifPresent(m -> { picked.add(m); used.add(m.id()); });

        // Fill remaining slots with best distinct combat spells
        all.stream()
                .filter(m -> !used.contains(m.id()) && !isMovement(m) && (m.damage() > 0 || FairFights.isHardHold(m)))
                .sorted(Comparator.comparingDouble(SparringSim::scoreOffense).reversed().thenComparing(MoveDef::id))
                .forEach(m -> {
                    if (picked.size() < 4) {
                        picked.add(m);
                        used.add(m.id());
                    }
                });
        return picked;
    }

    /** Backwards-compatible alias kept for callers expecting topFour. */
    public static List<MoveDef> topFour(KitCatalog catalog, SchoolDef school) {
        return roleLoadout(catalog, school);
    }

    private static double scoreDamage(MoveDef m) {
        int cd = Math.max(10, FairFights.applyCooldownFloor(m, m.cooldownTicks()));
        return (m.damage() * (FairFights.isHardToDodge(m) ? 1.15 : 0.95)) / (cd / 20.0);
    }

    private static double scoreOffense(MoveDef m) {
        int cd = Math.max(10, FairFights.applyCooldownFloor(m, m.cooldownTicks()));
        double dps = (m.damage() * (FairFights.isHardToDodge(m) ? 1.15 : 0.92)) / (cd / 20.0);
        double cc = FairFights.isHardHold(m) ? FairFights.holdTicks(m) * 0.06 : FairFights.holdTicks(m) * 0.02;
        return dps + cc;
    }

    private static double scoreDefense(MoveDef m) {
        int dur = Math.clamp(m.behavior().integer("duration_ticks", 40), 20, 60);
        int cd = Math.max(20, m.cooldownTicks());
        String t = m.behavior().type();
        double typeBonus = t.endsWith(":shield") ? 1.5 : t.endsWith(":wall") ? 1.25 : 0.7;
        return (dur * typeBonus) / (cd / 20.0) + (m.damage() > 0 ? 0.5 : 0.0);
    }

    private static double scoreMovement(MoveDef m) {
        int cd = Math.max(10, m.cooldownTicks());
        double teleportBonus = (m.behavior().flag("teleport", false) || m.behavior().type().endsWith(":blink")) ? 1.25 : 1.0;
        double dodgeBonus = m.behavior().flag("dodge", false) ? 1.25 : 1.0;
        double dmgBonus = m.damage() > 0 ? 0.6 : 0.0;
        return (teleportBonus * dodgeBonus) / (cd / 40.0) + dmgBonus;
    }

    private static double preferredRange(List<MoveDef> loadout) {
        // Fight within reach of ALL offensive spells (using effectiveRange so self-bursts stay close).
        double minOff = 999.0;
        double sum = 0;
        int n = 0;
        for (var m : loadout) {
            if (!isDefense(m) && !isMovement(m) && (m.damage() > 0 || FairFights.isHardHold(m))) {
                double er = effectiveRange(m);
                minOff = Math.min(minOff, er);
                sum += er;
                n++;
            }
        }
        if (n == 0) return 6.0;
        double avg = (sum / n) * 0.68;
        // Never camp outside our primary offensive spell's reach
        return Math.clamp(Math.min(avg, minOff * 0.9), 3.5, 13.0);
    }

    private static double effectiveRange(MoveDef m) {
        if (m.range() > 0) return m.range();
        if (FairFights.isAreaMove(m)) return Math.max(4.5, m.behavior().num("radius", 4.5));
        return 5.0;
    }

    private static int windupOf(MoveDef m) {
        int w = m.windupTicks();
        if (w <= 0) w = FairFights.isFinisher(m) ? 14 : FairFights.isAreaMove(m) ? 10 : 6;
        return Math.clamp(w, 4, 20);
    }

    private static final class Bot {
        final String school;
        final List<MoveDef> spells;
        final long[] ready;
        final double prefRange;
        double x, z;
        int strafeSign;
        int strafeFlipAt;
        double hp = BOT_HP;
        double mana = BOT_MANA;
        long lastCast = -100;
        long pinUntil = 0;
        long pinDuration = 0;
        int pinHits = 0;
        long freeUntil = 0;
        long slowUntil = 0;
        long iframeUntil = 0;
        long shieldUntil = 0;
        double shieldBlock = 0.0;
        MoveDef pendingMove = null;
        int pendingSlot = -1;
        long pendingFireAt = -1;

        Bot(String school, List<MoveDef> spells, double prefRange, double x, double z, int strafeSign, int strafeFlipAt) {
            this.school = school;
            this.spells = spells;
            this.ready = new long[spells.size()];
            this.prefRange = prefRange;
            this.x = x;
            this.z = z;
            this.strafeSign = strafeSign;
            this.strafeFlipAt = strafeFlipAt;
        }

        double distTo(Bot other) {
            double dx = x - other.x, dz = z - other.z;
            return Math.hypot(dx, dz);
        }

        void move(Bot other, int t, Random rng) {
            if (t < pinUntil) return;
            if (t >= strafeFlipAt) {
                strafeSign = -strafeSign;
                strafeFlipAt = t + 25 + rng.nextInt(25);
            }
            double dx = other.x - x, dz = other.z - z;
            double d = Math.hypot(dx, dz);
            if (d < 0.001) { dx = 1; dz = 0; d = 1; }
            double nx = dx / d, nz = dz / d;
            double tx = -nz * strafeSign, tz = nx * strafeSign;
            double radial = 0;
            if (d > prefRange + 1.0) radial = 1.0;
            else if (d < prefRange - 1.5) radial = -0.65;
            double strafeWeight = radial > 0 ? 0.35 : (radial < 0 ? 0.65 : 1.0);
            double mx = nx * radial + tx * strafeWeight;
            double mz = nz * radial + tz * strafeWeight;
            double ml = Math.hypot(mx, mz);
            double spd = pendingMove != null ? WINDUP_SPEED : MOVE_SPEED;
            if (t < slowUntil) spd *= 0.65;
            if (ml > 0.001) {
                x += (mx / ml) * spd;
                z += (mz / ml) * spd;
            }
            double r = Math.hypot(x, z);
            if (r > ARENA_RADIUS) {
                x = x / r * ARENA_RADIUS;
                z = z / r * ARENA_RADIUS;
            }
        }
    }

    public static Report run(KitCatalog catalog) {
        var schools = catalog.schools().values().stream()
                .filter(s -> catalog.isEnabled(s.id()))
                .sorted(Comparator.comparing(SchoolDef::id))
                .toList();
        var loadouts = new HashMap<String, List<MoveDef>>();
        var loadoutNames = new HashMap<String, List<String>>();
        var prefRanges = new HashMap<String, Double>();
        for (var s : schools) {
            var pick = roleLoadout(catalog, s);
            loadouts.put(s.id(), pick);
            loadoutNames.put(s.id(), pick.stream().map(MoveDef::id).toList());
            prefRanges.put(s.id(), preferredRange(pick));
        }
        var damageBySpell = new HashMap<String, Double>();
        var holdBySpell = new HashMap<String, Long>();
        var matchups = new ArrayList<Matchup>();
        var over70 = new ArrayList<Matchup>();
        var over75 = new ArrayList<Matchup>();
        Random rng = new Random(42L);

        for (int i = 0; i < schools.size(); i++) {
            for (int j = i + 1; j < schools.size(); j++) {
                String sa = schools.get(i).id();
                String sb = schools.get(j).id();
                int wa = 0, wb = 0, dr = 0;
                var aSpellScore = new HashMap<String, Double>();
                var bSpellScore = new HashMap<String, Double>();
                for (int m = 0; m < MATCHES_PER_PAIR; m++) {
                    int winner = fight(sa, loadouts.get(sa), prefRanges.get(sa),
                            sb, loadouts.get(sb), prefRanges.get(sb),
                            rng, damageBySpell, holdBySpell, aSpellScore, bSpellScore);
                    if (winner > 0) wa++;
                    else if (winner < 0) wb++;
                    else dr++;
                }
                Map<String, Double> winScores = wa >= wb ? aSpellScore : bSpellScore;
                List<String> causes = winScores.entrySet().stream()
                        .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                        .limit(3)
                        .map(Map.Entry::getKey)
                        .toList();
                Matchup mu = new Matchup(sa, sb, wa, wb, dr, causes);
                matchups.add(mu);
                if (mu.maxWinRate() > 0.70) over70.add(mu);
                if (mu.maxWinRate() > 0.75) over75.add(mu);
            }
        }
        var topDmg = damageBySpell.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed()).limit(15).toList();
        var topHold = holdBySpell.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(15).toList();
        return new Report(matchups, over70, over75, topDmg, topHold, loadoutNames, prefRanges);
    }

    private static int fight(String sa, List<MoveDef> la, double pa,
                             String sb, List<MoveDef> lb, double pb,
                             Random rng, Map<String, Double> dmgTotals, Map<String, Long> holdTotals,
                             Map<String, Double> aSpellScore, Map<String, Double> bSpellScore) {
        double startHalf = Math.min(8.0, Math.max(4.0, (pa + pb) * 0.5));
        Bot a = new Bot(sa, la, pa, -startHalf, 0, rng.nextBoolean() ? 1 : -1, 30 + rng.nextInt(20));
        Bot b = new Bot(sb, lb, pb, startHalf, 0, rng.nextBoolean() ? 1 : -1, 30 + rng.nextInt(20));
        for (int t = 0; t < MAX_TICKS; t++) {
            a.mana = Math.min(BOT_MANA, a.mana + MANA_REGEN_PER_TICK);
            b.mana = Math.min(BOT_MANA, b.mana + MANA_REGEN_PER_TICK);
            expireStates(a, t);
            expireStates(b, t);

            a.move(b, t, rng);
            b.move(a, t, rng);

            resolvePending(a, b, t, rng, dmgTotals, holdTotals, aSpellScore);
            if (b.hp <= 0) return 1;
            resolvePending(b, a, t, rng, dmgTotals, holdTotals, bSpellScore);
            if (a.hp <= 0) return -1;

            tryReactOrCast(a, b, t, rng);
            tryReactOrCast(b, a, t, rng);
        }
        return Double.compare(a.hp, b.hp);
    }

    private static void expireStates(Bot bot, int t) {
        if (bot.pinUntil > 0 && t >= bot.pinUntil) {
            bot.pinUntil = 0;
            bot.freeUntil = t + FairFights.settings().freeWindowTicks();
        }
        if (bot.shieldUntil > 0 && t >= bot.shieldUntil) {
            bot.shieldUntil = 0;
            bot.shieldBlock = 0;
        }
    }

    private static void tryReactOrCast(Bot atk, Bot def, int t, Random rng) {
        var cfg = FairFights.settings();
        if (t < atk.lastCast + cfg.castGapTicks()) return;

        // Reactive defense against an incoming big hit or hold winding up (<= 6 ticks away)
        boolean dangerIncoming = def.pendingMove != null
                && (def.pendingFireAt - t) <= 6
                && (def.pendingMove.damage() >= 10.0 || FairFights.isHardHold(def.pendingMove));
        boolean pinned = t < atk.pinUntil;

        if (pinned || dangerIncoming) {
            if (!pinned && dangerIncoming && tryUseMovement(atk, def, t, false)) return;
            if (atk.shieldUntil <= t && tryUseDefense(atk, t)) return;
        }

        if (pinned || atk.pendingMove != null) return;

        double dist = atk.distTo(def);
        int best = -1;
        double bestVal = -1;
        for (int i = 0; i < atk.spells.size(); i++) {
            MoveDef m = atk.spells.get(i);
            if (isDefense(m) || isMovement(m)) continue;
            if (t < atk.ready[i] || atk.mana < m.cost()) continue;
            if (dist > effectiveRange(m) + 0.5) continue;
            double v = m.damage()
                    + (FairFights.isHardHold(m) && t >= def.freeUntil ? 8.0 : 0.0)
                    + (FairFights.isHardToDodge(m) ? 3.0 : 0.0)
                    + rng.nextDouble() * 3.5;
            if (v > bestVal) {
                bestVal = v;
                best = i;
            }
        }
        if (best >= 0) {
            MoveDef m = atk.spells.get(best);
            atk.pendingMove = m;
            atk.pendingSlot = best;
            atk.pendingFireAt = t + windupOf(m);
            atk.lastCast = t;
            return;
        }

        // No offensive spell in range: use a movement spell to close/reposition
        if (dist > atk.prefRange + 1.5) {
            tryUseMovement(atk, def, t, true);
        }
    }

    private static boolean tryUseDefense(Bot bot, int t) {
        for (int i = 0; i < bot.spells.size(); i++) {
            MoveDef m = bot.spells.get(i);
            if (!isDefense(m) || isMovement(m)) continue;
            if (t < bot.ready[i] || bot.mana < m.cost()) continue;
            bot.mana -= m.cost();
            int cd = Math.max(20, m.cooldownTicks());
            bot.ready[i] = t + cd;
            bot.lastCast = t;
            int dur = Math.clamp(m.behavior().integer("duration_ticks", 40), 20, 60);
            bot.shieldUntil = t + dur;
            bot.shieldBlock = m.behavior().type().endsWith(":shield") ? 0.72 : m.behavior().type().endsWith(":wall") ? 0.62 : 0.45;
            return true;
        }
        return false;
    }

    private static boolean tryUseMovement(Bot bot, Bot other, int t, boolean inward) {
        for (int i = 0; i < bot.spells.size(); i++) {
            MoveDef m = bot.spells.get(i);
            if (!isMovement(m)) continue;
            if (t < bot.ready[i] || bot.mana < m.cost()) continue;
            bot.mana -= m.cost();
            int cd = Math.max(20, FairFights.applyCooldownFloor(m, m.cooldownTicks()));
            bot.ready[i] = t + cd;
            bot.lastCast = t;
            bot.iframeUntil = t + DODGE_IFRAMES;
            double dx = other.x - bot.x, dz = other.z - bot.z;
            double d = Math.max(0.001, Math.hypot(dx, dz));
            double nx = dx / d, nz = dz / d;
            double dash = m.behavior().flag("teleport", false) || m.behavior().type().endsWith(":blink")
                    ? Math.min(8.0, Math.max(DODGE_DASH_BLOCKS, m.range() * 0.5)) : DODGE_DASH_BLOCKS;
            if (inward) {
                bot.x += nx * dash;
                bot.z += nz * dash;
            } else {
                // Dodge tangentially (keeping range instead of blindly retreating forever)
                bot.x += (-nz * bot.strafeSign * 0.95 - nx * 0.2) * dash;
                bot.z += (nx * bot.strafeSign * 0.95 - nz * 0.2) * dash;
            }
            double r = Math.hypot(bot.x, bot.z);
            if (r > ARENA_RADIUS) {
                bot.x = bot.x / r * ARENA_RADIUS;
                bot.z = bot.z / r * ARENA_RADIUS;
            }
            return true;
        }
        return false;
    }

    private static void resolvePending(Bot atk, Bot def, int t, Random rng,
                                       Map<String, Double> dmgTotals, Map<String, Long> holdTotals,
                                       Map<String, Double> matchupSpellScore) {
        if (atk.pendingMove == null || t < atk.pendingFireAt) return;
        MoveDef m = atk.pendingMove;
        int slot = atk.pendingSlot;
        atk.pendingMove = null;
        atk.pendingSlot = -1;
        if (t < atk.pinUntil) return; // interrupted by a hold landing during wind-up
        if (atk.mana < m.cost()) return;

        var cfg = FairFights.settings();
        atk.mana -= m.cost();
        int cd = FairFights.applyCooldownFloor(m, m.cooldownTicks());
        atk.ready[slot] = t + cd;

        double dist = atk.distTo(def);
        if (dist > effectiveRange(m) + 2.5) return;
        if (t < def.iframeUntil && rng.nextDouble() < 0.82) return; // dodge pass-through window (not guaranteed)

        double distPenalty = Math.max(0.0, (dist - 5.0) * 0.012);
        double hitChance;
        if (t < def.pinUntil) hitChance = 0.94;
        else if (FairFights.isHardToDodge(m)) hitChance = 0.82 - distPenalty * 0.4;
        else if (FairFights.isAreaMove(m)) hitChance = 0.72 - distPenalty * 0.5;
        else hitChance = 0.65 - distPenalty;
        if (rng.nextDouble() > Math.clamp(hitChance, 0.30, 0.95)) return;

        double dealt = m.damage();
        boolean shielded = t < def.shieldUntil;
        if (shielded) dealt *= (1.0 - def.shieldBlock);

        if (dealt > 0) {
            def.hp -= dealt;
            dmgTotals.merge(m.id(), dealt, Double::sum);
            matchupSpellScore.merge(m.id(), dealt, Double::sum);
            if (t < def.pinUntil && def.pinDuration > cfg.longHoldTicks()) {
                def.pinHits++;
                if (def.pinHits >= cfg.longHoldBreakHits()) {
                    def.pinUntil = 0;
                    def.freeUntil = t + cfg.freeWindowTicks();
                }
            }
        }
        int ht = FairFights.holdTicks(m);
        if (!shielded && FairFights.isHardHold(m) && t >= def.freeUntil && t >= def.pinUntil && ht > 0) {
            def.pinUntil = t + ht;
            def.pinDuration = ht;
            def.pinHits = 0;
            holdTotals.merge(m.id(), (long) ht, Long::sum);
            matchupSpellScore.merge(m.id(), ht * 0.25, Double::sum);
        } else if (!shielded && ht >= 20) {
            def.slowUntil = Math.max(def.slowUntil, t + ht);
        }
    }

    public static void main(String[] args) {
        Report r = run(MagicKits.bundled());
        System.out.printf(Locale.ROOT, "MATCHUPS=%d OVER_70=%d OVER_75=%d%n",
                r.matchups().size(), r.overSeventy().size(), r.overSeventyFive().size());
        System.out.println("--- TOP DAMAGE ---");
        for (var e : r.topDamage()) System.out.printf(Locale.ROOT, "  %s: %.1f%n", e.getKey(), e.getValue());
        System.out.println("--- TOP HOLD TICKS ---");
        for (var e : r.topHoldTicks()) System.out.printf(Locale.ROOT, "  %s: %d%n", e.getKey(), e.getValue());
        System.out.println("--- OVER 75% MATCHUPS ---");
        for (var mu : r.overSeventyFive()) {
            System.out.printf(Locale.ROOT, "  %s vs %s: %d-%d-%d (%.0f%%) winner=%s causes=%s%n",
                    mu.a(), mu.b(), mu.aWins(), mu.bWins(), mu.draws(),
                    mu.maxWinRate() * 100.0, mu.winner(), String.join(", ", mu.topCauses()));
        }
    }
}
