package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.ItemKits;
import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.MovementSpells;
import com.arcaneguilds.magic.SpiritCompanions;
import com.arcaneguilds.magic.kit.ArsenalEntry;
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
import java.util.TreeMap;

/**
 * Multi-loadout bot sparring report (Phase 4 Part 4: Fair fights, v3; real stats since power balance step B1).
 *
 * <p>Each school samples {@value #LOADOUTS_PER_SCHOOL} role-balanced 4-spell loadouts (damage,
 * area/control, defense, movement where available) from its full eligible pool (including {@code pool_b}),
 * and plays {@value #MATCHES_PER_PAIR} duels per school pair (84,360 duels total) with a fixed seed.
 * Each bot is a {@link Fighter}: its school's real health, damage, Defense, Mana and speed at the {@link Fighter.Setup}
 * level, plus punches or weapons, Slayer eating and power-ups. The two schools take turns acting first.
 * Bots strafe, keep preferred range, respect wind-ups, and react with shields/walls/dodges under
 * the live {@link FairFights} cooldown floors, shared cast gap, free window, and 3-hit break.
 *
 * <p>A school is only an outlier when its <b>average</b> win rate across all sampled loadouts is
 * above 65% or below 35%. A spell only counts as a cause when its win rate in loadouts containing it
 * beats the baseline noticeably.
 */
public final class SparringSim {
    private SparringSim() {}

    public static final int LOADOUTS_PER_SCHOOL = 40;
    public static final int MATCHES_PER_PAIR = 120;
    private static final int MAX_TICKS = 1800;              // 90 s max duel
    private static final double ARENA_RADIUS = 20.0;
    private static final double MOVE_SPEED = 0.21;          // ~4.2 blocks/s
    private static final double WINDUP_SPEED = 0.08;
    private static final double DODGE_DASH_BLOCKS = 3.5;
    private static final int DODGE_IFRAMES = 6;
    /** A power-up goes on once a bot is below this share of its health. */
    private static final double POWER_UP_AT = 0.7;
    private static final int DRAINED_TICKS = 100;
    /** A full form goes on above this share of Mana and off below the other. */
    private static final double FORM_ON = 0.55, FORM_OFF = 0.10;
    /** Guesses: how often a spirit's move lands, and how often an area spell catches a spirit. */
    private static final double SPIRIT_HITS = 0.8, SPIRIT_CAUGHT = 0.4;
    /** Blocks a melee hit pushes its target. */
    private static final double MELEE_PUSH = 1.2;
    /** Slayer eating, as in {@code SlayerPassives}: three meals in 200 ticks fill it for 200 ticks. */
    private static final int MEAL_WINDOW = 200;

    public record SchoolSummary(String school, double avgWinRate, double bestWinRate, double worstWinRate,
                                int wins, int games, List<String> bestLoadout, List<String> worstLoadout,
                                double avgPrefRange) {
        public boolean isHighOutlier() { return avgWinRate > 0.65; }
        public boolean isLowOutlier() { return avgWinRate < 0.35; }
    }

    public record SpellStat(String spell, String school, int wins, int games, double winRate, double liftVsSchool,
                            double totalDamage, long totalHoldTicks) {}

    public record Matchup(String a, String b, int aWins, int bWins, int draws) {
        public double maxWinRate() {
            return Math.max(aWins, bWins) / (double) Math.max(1, aWins + bWins + draws);
        }
    }

    public record Report(List<Matchup> matchups, List<Matchup> overSeventyFive,
                         List<SchoolSummary> schools,
                         List<SpellStat> topCauses,
                         List<SpellStat> topDamage,
                         List<SpellStat> topHoldTicks) {}

    /** True when the move is defensive (shield, wall or defensive role). */
    static boolean isDefense(MoveDef m) {
        if (m == null) return false;
        String t = m.behavior().type();
        return t.endsWith(":shield") || t.endsWith(":wall") || m.role() == MoveRole.DEFENSIVE;
    }

    /** True when the move is a movement spell (dodge, teleport or blink). */
    static boolean isMovement(MoveDef m) {
        if (m == null) return false;
        BehaviorDef b = m.behavior();
        String t = b.type();
        return b.flag("dodge", false) || b.flag("teleport", false) || t.endsWith(":blink");
    }

    private static boolean isAreaOrControl(MoveDef m) {
        return FairFights.isAreaMove(m) || FairFights.isHardHold(m) || FairFights.holdTicks(m) >= 20;
    }

    static boolean isEligible(MoveDef m, SchoolDef school) {
        if (!m.school().equals(school.id()) || school.movementMoves().contains(m.id())) return false;
        if (m.behavior().type().endsWith(":form")) return false;
        if (school.itemsOnly()) return school.arsenalEntry(m.form()) != null;   // every spell sits on an item
        if (LoadoutRules.isFormOnly(m) || m.behavior().flag("item", false)) return false;
        return true;
    }

    /**
     * Damage of one full cast matching PowerScore: volleys stack when reset_immunity is true, binds tick
     * every interval, and burns, poison and follow-up hits count too.
     */
    public static double castDamage(MoveDef m) {
        BehaviorDef b = m.behavior();
        double extra = b.num("follow_up_damage", 0) + b.integer("burn_ticks", 0) / 20.0
                + effectTicks(m, "poison") / 25.0 + effectTicks(m, "wither") / 40.0;
        if (m.damage() <= 0) return extra;
        double hits = 1;
        int count = b.integer("count", 1);
        if (count > 1 && b.flag("reset_immunity", false)) {
            int cap = b.integer("max_hits_per_target", 0);
            hits = cap > 0 ? Math.min(count, cap) : count;
        }
        hits *= Math.max(1, b.integer("combo_hits", 1));
        int interval = b.integer("interval_ticks", 0), duration = b.integer("duration_ticks", 0);
        if (interval > 0 && duration > 0) hits *= Math.max(1, (double) duration / interval);
        return m.damage() * hits + extra;
    }

    /** How long this move puts {@code effect} on its target. */
    private static int effectTicks(MoveDef m, String effect) {
        return effectTicks(m, "effects", effect);
    }

    private static int effectTicksSelf(MoveDef m, String effect) {
        return effectTicks(m, "self_effects", effect);
    }

    private static int effectTicks(MoveDef m, String key, String effect) {
        int best = 0;
        for (String part : m.behavior().text(key, "").split(",")) {
            String[] bits = part.trim().split(":");
            if (bits.length < 2 || !bits[0].equals(effect)) continue;
            try {
                best = Math.max(best, Integer.parseInt(bits[1]));
            } catch (NumberFormatException ignored) {}
        }
        return best;
    }

    /** Ticks a target can't aim well: blindness, darkness or nausea. */
    private static int blurTicks(MoveDef m) {
        return Math.max(effectTicks(m, "blindness"), Math.max(effectTicks(m, "darkness"), effectTicks(m, "nausea") / 2));
    }

    /** True when the move does something to a foe, so bots will cast it. */
    private static boolean isOffense(MoveDef m) {
        return castDamage(m) > 0 || FairFights.isHardHold(m) || blurTicks(m) > 0;
    }

    /** An attack or hold, as opposed to a shield or an escape. */
    static boolean isAttack(MoveDef m) {
        return isOffense(m) && !isDefense(m) && !isMovement(m);
    }

    /** Samples {@value #LOADOUTS_PER_SCHOOL} distinct role-balanced 4-spell loadouts from the school's pool. */
    public static List<List<MoveDef>> sampleLoadouts(KitCatalog catalog, SchoolDef school, Random rng) {
        if (school.itemsOnly()) return itemLoadouts(catalog, school, school.arsenal(), rng);
        var all = new ArrayList<MoveDef>();
        for (var m : catalog.moves().values()) {
            if (isEligible(m, school)) all.add(m);
        }
        var dmgPool = all.stream()
                .filter(m -> !isMovement(m) && !isDefense(m) && castDamage(m) > 0 && !FairFights.isAreaMove(m) && !FairFights.isHardHold(m))
                .sorted(Comparator.comparingDouble(SparringSim::scoreDamage).reversed().thenComparing(MoveDef::id))
                .toList();
        if (dmgPool.isEmpty()) {
            dmgPool = all.stream()
                    .filter(m -> !isMovement(m) && !isDefense(m) && castDamage(m) > 0 && !FairFights.isAreaMove(m))
                    .sorted(Comparator.comparingDouble(SparringSim::scoreDamage).reversed().thenComparing(MoveDef::id))
                    .toList();
        }
        var ccPool = all.stream()
                .filter(m -> !isMovement(m) && !isDefense(m) && isAreaOrControl(m))
                .sorted(Comparator.comparingDouble(SparringSim::scoreOffense).reversed().thenComparing(MoveDef::id))
                .toList();
        var defPool = all.stream()
                .filter(m -> isDefense(m) && !isMovement(m))
                .sorted(Comparator.comparingDouble(SparringSim::scoreDefense).reversed().thenComparing(MoveDef::id))
                .toList();
        var movPool = all.stream()
                .filter(SparringSim::isMovement)
                .sorted(Comparator.comparingDouble(SparringSim::scoreMovement).reversed().thenComparing(MoveDef::id))
                .toList();
        var fillPool = all.stream()
                .filter(m -> !isMovement(m) && isOffense(m))
                .sorted(Comparator.comparingDouble(SparringSim::scoreOffense).reversed().thenComparing(MoveDef::id))
                .toList();

        var result = new ArrayList<List<MoveDef>>();
        for (int k = 0; k < LOADOUTS_PER_SCHOOL; k++) {
            var picked = new ArrayList<MoveDef>();
            var used = new HashSet<String>();
            // Loadout 0 is always the top-scored role pick; 1..4 sample broadly across the full pool.
            pickFrom(dmgPool, used, picked, k == 0 ? 0 : rng.nextInt(Math.max(1, dmgPool.size())));
            pickFrom(ccPool, used, picked, k == 0 ? 0 : rng.nextInt(Math.max(1, ccPool.size())));
            pickFrom(defPool, used, picked, k == 0 ? 0 : rng.nextInt(Math.max(1, defPool.size())));
            pickFrom(movPool, used, picked, k == 0 ? 0 : rng.nextInt(Math.max(1, movPool.size())));
            int startFill = k == 0 ? 0 : rng.nextInt(Math.max(1, fillPool.size()));
            for (int step = 0; picked.size() < 4 && step < fillPool.size(); step++) {
                pickFrom(fillPool, used, picked, (startFill + step) % fillPool.size());
            }
            if (!picked.isEmpty()) result.add(picked);
        }
        return result;
    }

    /**
     * Bars of a magic whose spells all sit on items: spells of the item in hand and one of another item, which fills
     * what the first can't do (a guard or an escape, else a hold). {@code hands}: the items to hold.
     */
    static List<List<MoveDef>> itemLoadouts(KitCatalog catalog, SchoolDef school, List<ArsenalEntry> hands, Random rng) {
        var all = new ArrayList<MoveDef>();
        for (var e : school.arsenal()) all.addAll(ItemKits.spells(catalog, e));
        var result = new ArrayList<List<MoveDef>>();
        for (int k = 0; k < LOADOUTS_PER_SCHOOL; k++) {
            var item = hands.get(k % hands.size());
            var own = new ArrayList<>(ItemKits.spells(catalog, item));
            java.util.Collections.shuffle(own, rng);
            var picked = new ArrayList<>(own.subList(0, Math.min(3, own.size())));
            boolean guarded = picked.stream().anyMatch(m -> isDefense(m) || isMovement(m));
            var others = all.stream().filter(m -> !item.id().equals(m.form())
                    && (guarded ? isAreaOrControl(m) : isDefense(m) || isMovement(m))).toList();
            if (!others.isEmpty()) picked.add(others.get(rng.nextInt(others.size())));
            // A small item leaves room for more quick draws: attacks fill the bar.
            var attacks = all.stream().filter(m -> !item.id().equals(m.form()) && isAttack(m)).toList();
            while (picked.size() < 4 && picked.size() < own.size() + com.arcaneguilds.magic.HolderItems.quickDrawRoom(own.size())) {
                var m = attacks.get(rng.nextInt(attacks.size()));
                if (!picked.contains(m)) picked.add(m);
            }
            result.add(picked);
        }
        return result;
    }

    /**
     * What a mage brings when they know a Slayer that eats their element is coming: every attack it would eat is swapped
     * for one it can't, as far as the school has any (power balance step B4). Others keep their loadout.
     */
    private static List<MoveDef> prepared(KitCatalog catalog, SchoolDef school, List<MoveDef> loadout, Fighter foe) {
        if (foe.lost() == null || foe.lost().notFrom().contains(school.id())) return loadout;
        if (school.itemsOnly()) return preparedItems(catalog, school, loadout, foe.lost().elements());
        var eaten = foe.lost().elements();
        if (loadout.stream().noneMatch(m -> isOffense(m) && eaten.contains(m.element()))) return loadout;
        var spare = catalog.moves().values().stream()
                .filter(m -> isEligible(m, school) && isOffense(m) && !isDefense(m) && !isMovement(m)
                        && !eaten.contains(m.element()) && !loadout.contains(m))
                .sorted(Comparator.comparingDouble(SparringSim::scoreOffense).reversed().thenComparing(MoveDef::id))
                .iterator();
        var out = new ArrayList<>(loadout);
        for (int i = 0; i < out.size() && spare.hasNext(); i++) {
            var m = out.get(i);
            if (isOffense(m) && !isDefense(m) && !isMovement(m) && eaten.contains(m.element())) out.set(i, spare.next());
        }
        return out;
    }

    /** The same with items: another item goes in hand when it brings more attacks the Slayer can't eat. */
    private static List<MoveDef> preparedItems(KitCatalog catalog, SchoolDef school, List<MoveDef> loadout, java.util.Collection<String> eaten) {
        java.util.function.ToLongFunction<List<MoveDef>> safe = l -> l.stream().filter(m -> isAttack(m) && !eaten.contains(m.element())).count();
        if (loadout.stream().noneMatch(m -> isOffense(m) && eaten.contains(m.element()))) return loadout;
        var quick = loadout.getLast();
        var rarity = school.arsenalEntry(loadout.getFirst().form()).rarity();
        var best = loadout;
        for (var item : school.arsenal()) {
            if (item.rarity() != rarity) continue;
            var own = new ArrayList<>(ItemKits.spells(catalog, item));
            own.removeIf(m -> isOffense(m) && eaten.contains(m.element()) || m.equals(quick));
            var bar = new ArrayList<>(own.subList(0, Math.min(3, own.size())));
            bar.add(quick);
            if (safe.applyAsLong(bar) > safe.applyAsLong(best)) best = bar;
        }
        return best;
    }

    private static List<List<MoveDef>> prepareAll(KitCatalog catalog, SchoolDef school, List<List<MoveDef>> loadouts, Fighter foe) {
        return loadouts.stream().map(l -> prepared(catalog, school, l, foe)).toList();
    }

    private static double[] ranges(List<List<MoveDef>> loadouts) {
        return loadouts.stream().mapToDouble(SparringSim::preferredRange).toArray();
    }

    private static void pickFrom(List<MoveDef> pool, HashSet<String> used, List<MoveDef> picked, int startIdx) {
        if (pool.isEmpty()) return;
        for (int step = 0; step < pool.size(); step++) {
            MoveDef m = pool.get((startIdx + step) % pool.size());
            if (used.add(m.id())) {
                picked.add(m);
                return;
            }
        }
    }

    /** Backwards-compatible single-loadout helper. */
    public static List<MoveDef> topFour(KitCatalog catalog, SchoolDef school) {
        return sampleLoadouts(catalog, school, new Random(42L)).get(0);
    }

    private static double scoreDamage(MoveDef m) {
        int cd = Math.max(10, FairFights.applyCooldownFloor(m, m.cooldownTicks()));
        return (castDamage(m) * (FairFights.isHardToDodge(m) ? 1.15 : 0.95)) / (cd / 20.0);
    }

    static double scoreOffense(MoveDef m) {
        int cd = Math.max(10, FairFights.applyCooldownFloor(m, m.cooldownTicks()));
        double dps = (castDamage(m) * (FairFights.isHardToDodge(m) ? 1.15 : 0.92)) / (cd / 20.0);
        double cc = FairFights.isHardHold(m) ? FairFights.holdTicks(m) * 0.06 : FairFights.holdTicks(m) * 0.02;
        return dps + cc;
    }

    private static double scoreDefense(MoveDef m) {
        int dur = Math.clamp(m.behavior().integer("duration_ticks", 40), 20, 60);
        int cd = Math.max(20, m.cooldownTicks());
        String t = m.behavior().type();
        double typeBonus = t.endsWith(":shield") ? 1.5 : t.endsWith(":wall") ? 1.25 : 0.7;
        return (dur * typeBonus) / (cd / 20.0) + (castDamage(m) > 0 ? 0.5 : 0.0);
    }

    private static double scoreMovement(MoveDef m) {
        int cd = Math.max(10, m.cooldownTicks());
        double teleportBonus = (m.behavior().flag("teleport", false) || m.behavior().type().endsWith(":blink")) ? 1.25 : 1.0;
        double dodgeBonus = m.behavior().flag("dodge", false) ? 1.25 : 1.0;
        double dmgBonus = castDamage(m) > 0 ? 0.6 : 0.0;
        return (teleportBonus * dodgeBonus) / (cd / 40.0) + dmgBonus;
    }

    private static double preferredRange(List<MoveDef> loadout) {
        double minOff = 999.0;
        double sum = 0;
        int n = 0;
        for (var m : loadout) {
            if (!isDefense(m) && !isMovement(m) && isOffense(m)) {
                double er = effectiveRange(m);
                minOff = Math.min(minOff, er);
                sum += er;
                n++;
            }
        }
        if (n == 0) return 6.0;
        double avg = (sum / n) * 0.68;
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
        final Fighter f;
        /** What casts right now: the normal bar, or the full form's. */
        List<MoveDef> spells;
        double prefRange;
        final List<MoveDef> normalBar, formBar;
        final double normalRange, formRange;
        /** Cooldowns belong to the spell, so they carry over between the two bars. */
        final Map<String, Long> ready = new HashMap<>();
        final Allies.Draw draw;
        final boolean canTransform;
        final List<Ally> allies = new ArrayList<>();
        /** The full transformation while it is on, else null. */
        MoveDef form = null;
        long formReady = 0;
        MoveDef lastSpell = null;
        long guardUntil = 0, shelterUntil = 0;
        int shelterHits = 0;
        long hurtAt = -1000;
        double x, z;
        int strafeSign;
        int strafeFlipAt;
        double hp;
        double mana;
        long regenAfter = 0;
        long nextStrike = 0;
        boolean holdFire = false;
        long safeUntil = 0;
        double lastHurt = 0;
        boolean powered = false, powerUsed = false;
        long drainedUntil = 0;
        long olderMeal = -1000, newerMeal = -1000, fullUntil = 0, mealReady = 0;
        long dangerSeen = -1;
        boolean dangerNoticed = false;
        long lastCast = -100;
        /** As in {@code MagicData}: attacks in a row use it up. */
        double breath = 0;
        int breathAt = 0;
        long pinUntil = 0;
        long pinDuration = 0;
        int pinHits = 0;
        long freeUntil = 0;
        long slowUntil = -1000;
        long blurUntil = 0;
        long iframeUntil = 0;
        long shieldUntil = 0;
        double shieldBlock = 0.0;
        /** Set by a movement spell or a landed hold or slow: the next attack hits harder. */
        FairFights.Opening opening = null;
        long openUntil = 0;
        MoveDef pendingMove = null;
        long pendingFireAt = -1;

        Bot(Fighter f, List<MoveDef> spells, double prefRange, Allies.Draw draw, Fighter foe, double x, double z,
            int strafeSign, int strafeFlipAt) {
            this.draw = draw;
            this.normalBar = spells;
            this.normalRange = prefRange;
            // Nobody turns into a body whose every spell the foe eats.
            boolean full = draw != null && draw.full() != null && (draw.fullOwn().isEmpty()
                    || draw.fullOwn().stream().anyMatch(m -> isAttack(m) && !Allies.eaten(foe, f.school(), m)));
            this.canTransform = full;
            this.formBar = full ? grown(f, Allies.bar(spells, draw.fullOwn(), foe, f.school())) : normalBar;
            this.formRange = full ? preferredRange(formBar) : normalRange;
            if (draw != null) for (var s : draw.spirits()) allies.add(new Ally(s, f.health()));
            this.f = f;
            this.hp = f.health();
            this.mana = f.mana();
            this.spells = normalBar;
            this.prefRange = normalRange;
            this.x = x;
            this.z = z;
            this.strafeSign = strafeSign;
            this.strafeFlipAt = strafeFlipAt;
        }

        /** How long {@code m} rests after this mage casts it, never less than {@code least} before their progress counts. */
        int cooldown(MoveDef m, int least) {
            return FairFights.grownCooldown(m, Math.max(least, m.cooldownTicks()), f.prestige(), f.level(), f.extra().haste());
        }

        boolean outOfBreath(MoveDef m, int t) {
            double cost = FairFights.breathCost(m);
            return cost > 0 && breathUsed(t) + cost > FairFights.breathSpells() + 1e-6;
        }

        void breathe(MoveDef m, int t) {
            breath = breathUsed(t) + FairFights.breathCost(m);
            breathAt = t;
        }

        private double breathUsed(int t) {
            return Math.max(0, breath - (t - breathAt) / FairFights.breathTicks(f.prestige(), f.level()));
        }

        long readyAt(MoveDef m) {
            return ready.getOrDefault(m.id(), 0L);
        }

        /** The body it fights with: the full form, else a drawn soul's partial form, else null. */
        MoveDef body() {
            return form != null ? form : draw == null ? null : draw.partial();
        }

        /** Damage of one punch in the current body, 0 when the usual weapon or fist is better or it has no claws. */
        double clawDamage() {
            double punch = body() == null ? 0 : body().behavior().num("melee_damage", 0);
            double fist = Fighter.FIST + MagicKits.bundledPower().fistBonusVsPlayers();
            if (punch <= 0) punch = body() == null ? 0 : fist * body().behavior().num("melee_bonus", 1);
            return punch * FairFights.formPunch(punch, fist) * f.strength() * (form == null ? 1 : FairFights.formDial(form.id(), f.level()));
        }

        double dealt() {
            return f.damage() * (form == null ? 1 : Allies.roleDealt(f.school(), form, f.level()));
        }

        /** Takes the full form with Mana to spare and lets it go before running dry, which would exhaust it. */
        void tickForm(int t) {
            if (!canTransform) return;
            MoveDef full = draw.full();
            if (form == null) {
                if (t < formReady || t < pinUntil || pendingMove != null || mana < f.mana() * FORM_ON) return;
                spend(full.cost(), t);
                lastCast = t + full.windupTicks();
                form = full;
                spells = formBar;
                prefRange = formRange;
                return;
            }
            mana -= form.behavior().num("drain_per_sec", 6) / 20;
            regenAfter = Math.max(regenAfter, t + 20);
            if (mana < f.mana() * FORM_OFF && pendingMove == null) {
                form = null;
                formReady = t + full.cooldownTicks();
                spells = normalBar;
                prefRange = normalRange;
            }
        }

        double speed() {
            return f.speed() + (powered ? f.power().speed() : 0);
        }

        void spend(double cost, int t) {
            mana -= cost;
            regenAfter = Math.max(regenAfter, t + 20);
        }

        /** Mana recovery, and a power-up's drain, which also stops recovery. */
        void tickMana(int t) {
            if (powered) {
                mana -= f.power().drain();
                regenAfter = Math.max(regenAfter, t + 20);
                if (mana <= 0) {
                    mana = 0;
                    powered = false;
                    drainedUntil = t + DRAINED_TICKS;
                    slowUntil = Math.max(slowUntil, drainedUntil);
                }
            } else if (!powerUsed && f.power() != null && hp < f.health() * POWER_UP_AT
                    && mana >= f.power().start() + f.power().drain()) {
                powered = powerUsed = true;
                spend(f.power().start(), t);
            }
            if (t >= regenAfter) mana = Math.min(f.mana(), mana + f.regen());
        }

        /** A punch or swing pushes its target back, as every melee hit in Minecraft does, so claws must close in again. */
        void knock(Bot from) {
            double d = Math.max(0.001, distTo(from));
            x += (x - from.x) / d * MELEE_PUSH;
            z += (z - from.z) / d * MELEE_PUSH;
        }

        void open(FairFights.Opening by, int t) {
            opening = by;
            openUntil = t + FairFights.openingTicks();
        }

        /** Uses up the opening on the attack being cast now. */
        double takeOpening(int t) {
            double more = t < openUntil ? FairFights.openingDamage(opening) : 1;
            opening = null;
            return more;
        }

        void heal(double amount) {
            hp = Math.min(f.health(), hp + amount * f.extra().heal());
        }

        /** True when this bot eats the hit instead of taking it. */
        boolean eat(MoveDef m, Bot from, int t) {
            if (t < fullUntil || !f.eats(m.element(), from.f, powered || from.powered)) return false;
            if (t - olderMeal < MEAL_WINDOW) {
                fullUntil = t + MEAL_WINDOW;
                olderMeal = newerMeal = -1000;
            } else {
                olderMeal = newerMeal;
                newerMeal = t;
            }
            if (t >= mealReady) {
                mana = Math.min(f.mana(), mana + f.lost().mana());
                mealReady = t + f.lost().mealCooldown();
            }
            return true;
        }

        /**
         * Damage this bot takes from a hit of {@code raw} (already scaled by the attacker). As in Minecraft, a hit
         * within 10 ticks of the last one only counts for the part that is stronger, unless it is {@code fresh}.
         */
        void hurt(double raw, Bot from, int t, boolean fresh, boolean melee) {
            if (t < shelterUntil) {
                if (--shelterHits <= 0) shelterUntil = 0;
                return;
            }
            hurtAt = t;
            double counted = raw;
            if (!fresh && t < safeUntil) {
                counted = raw - lastHurt;
                if (counted <= 0) return;
            } else safeUntil = t + 10;
            lastHurt = raw;
            double taken = f.taken();
            if (from.powered && from.f.power().defensePierce() > 0)
                taken += (1 - taken) * from.f.power().defensePierce();
            if (body() != null) taken *= body().behavior().num(melee ? "melee_cut" : "other_cut", 1);
            if (form != null) taken *= Allies.roleTaken(f.school(), form, f.level());
            if (t < guardUntil) taken *= 0.8;
            hp -= counted * taken * FairFights.slayerEdge(from.f.school(), f.school(), from.f.everyStat() && f.everyStat(),
                    Math.min(from.f.level(), f.level()), Math.min(from.f.prestige(), f.prestige()))
                    * FairFights.showEdge(from.f.school(), f.school())
                    * FairFights.tankPierce(from.f.school(), MagicKits.role(f.school()));
        }

        double distTo(Bot other) {
            return Math.hypot(x - other.x, z - other.z);
        }

        void move(Bot other, int t, Random rng) {
            if (t < pinUntil || t < shelterUntil) return;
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
            double spd = (pendingMove != null ? WINDUP_SPEED : MOVE_SPEED) * speed();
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

    /** One Celestial spirit in a duel. It keeps up with the foe, so only its reach at the start and its gaps matter. */
    private static final class Ally {
        final Allies.Spirit s;
        final double full;
        double hp;
        long nextMove = 20, restUntil = 0;
        int turn = 0;

        Ally(Allies.Spirit s, double mageHealth) {
            this.s = s;
            this.full = s.health(mageHealth);
            this.hp = full;
        }
    }

    /** What the spirits of {@code me} do this tick; the numbers follow {@code SpiritCompanions.executeSpiritMove}. */
    private static void tickAllies(Bot me, Bot foe, int t, Random rng, Map<String, Double> dmg, Map<String, Long> hold) {
        for (var a : me.allies) {
            if (t < a.restUntil) continue;
            if (a.hp <= 0) a.hp = a.full;
            if (me.mana <= a.s.drain()) continue;      // the gate stays shut until there is Mana again
            if (t >= me.shelterUntil) me.mana -= a.s.drain();
            if (t < a.nextMove) continue;
            var moves = a.s.moves();
            boolean pressed = t - me.hurtAt < 40;
            var guard = SpiritCompanions.role(a.s.key()) == SpiritCompanions.Role.GUARD;
            MoveDef m = moves.get(a.turn % moves.size());
            if (guard && pressed) for (var g : moves) if (g.damage() <= 0) {
                m = g;
                break;
            }
            a.turn++;
            a.nextMove = t + Math.round(SpiritCompanions.restAfter(a.s.key(), m) * FairFights.spiritRest(me.allies.size()));
            String id = m.id().substring(m.id().indexOf(':') + 1);
            MoveDef used = id.equals("gemini_copy") ? me.lastSpell : m;
            if (used == null || used.damage() <= 0) {
                support(me, foe, id, m, t);
                continue;
            }
            // Hits land where the foe stands, but a quick dodge or running still beats some of them.
            if (t < foe.iframeUntil || rng.nextDouble() > SPIRIT_HITS * foe.f.skill().evade || foe.eat(used, me, t)) continue;
            double share = FairFights.spiritDealt()
                    * (used != m ? SpiritCompanions.GEMINI_COPY_POWER : SpiritCompanions.strikeShare(a.s.key(), m));
            double dealt = used.damage() * share * me.dealt() + (share > 0 ? castDamage(used) - used.damage() * hits(used) : 0);
            if (t < foe.shieldUntil) dealt *= 1 - foe.shieldBlock;
            if (dealt > 0) {
                foe.hurt(dealt, me, t, false, false);
                dmg.merge(used.id(), dealt, Double::sum);
            }
            if (t < foe.shieldUntil) continue;
            foe.blurUntil = Math.max(foe.blurUntil, t + blurTicks(used));
            int slow = id.equals("wool_bomb") || id.equals("lyra_lullaby") ? 80 : id.equals("horologium_chime") ? 70
                    : id.equals("plue_shiver") ? 20 : 0;
            int pin = id.equals("ophiuchus_coil") ? 40 : id.equals("plue_shiver") ? 10 : id.equals("horologium_chime") ? 0
                    : used.behavior().flag("pin", false) ? Math.max(20, used.behavior().integer("duration_ticks", 30))
                    : used.behavior().integer("stun_ticks", 0);
            if (pin > 0 && t >= foe.freeUntil && t >= foe.pinUntil) {
                foe.pinUntil = t + pin;
                foe.pinDuration = pin;
                foe.pinHits = 0;
                hold.merge(used.id(), (long) pin, Long::sum);
            } else if (slow > 0 && t >= foe.slowUntil + FairFights.settings().freeWindowTicks()) foe.slowUntil = t + slow;
        }
    }

    private static double hits(MoveDef m) {
        double extra = m.behavior().num("follow_up_damage", 0) + m.behavior().integer("burn_ticks", 0) / 20.0
                + effectTicks(m, "poison") / 25.0 + effectTicks(m, "wither") / 40.0;
        return m.damage() <= 0 ? 0 : (castDamage(m) - extra) / m.damage();
    }

    /** A spirit's help for its own mage. */
    private static void support(Bot me, Bot foe, String id, MoveDef m, int t) {
        switch (id) {
            case "horologium_shelter" -> {
                me.shelterUntil = t + SpiritCompanions.SHELTER_TICKS / 2;  // the mage steps out once it is safe to
                me.shelterHits = SpiritCompanions.SHELTER_MAX_HITS;
            }
            case "lyra_song" -> {
                me.heal(5);
                me.mana = Math.min(me.f.mana(), me.mana + 11.5);
            }
            case "plue_cheer" -> me.heal(3);
            case "gemini_copy" -> {}
            case "wool_wall" -> me.guardUntil = t + 80;
            default -> {
                me.heal(m.behavior().num("heal_hp", 0) + effectTicksSelf(m, "regeneration") / 50.0);
                String self = m.behavior().text("self_effects", "");
                if (self.isEmpty()) me.guardUntil = t + 80;
                else me.guardUntil = Math.max(me.guardUntil, t + effectTicksSelf(m, "resistance"));
            }
        }
    }

    /** Everyone at Level 50 with average skill. */
    public static Report run(KitCatalog catalog) {
        return run(catalog, Fighter.Setup.at(50));
    }

    static Fighter fighter(KitCatalog catalog, SchoolDef school, Fighter.Setup setup) {
        var known = catalog.schools().get(school.id());
        return Fighter.of(school, known == null ? school.statWeights() : known.statWeights(), setup, MagicKits.bundledStats(), MagicKits.bundledPower(), MagicKits.weapons(),
                catalog.powerUps().values()).withDraws(Allies.of(catalog, school, setup))
                .withDodge(dodgeKey(catalog, school, setup));
    }

    /** Every mage has their school's movement spell on the dodge key: the Rank C one once it is unlocked. */
    private static MoveDef dodgeKey(KitCatalog catalog, SchoolDef school, Fighter.Setup setup) {
        var moves = MovementSpells.forSchool(catalog, school.id());
        if (moves.isEmpty()) return null;
        MoveDef last = moves.getLast();
        return !MovementSpells.isRankC(last) || MovementSpells.unlockedRankC(setup.level(), setup.prestige())
                ? last : moves.getFirst();
    }

    /**
     * How often {@code a} beats {@code b} when their setups differ, such as a Level 60 Wind mage against a Level 50
     * Slayer. A draw counts as half a win.
     */
    public static double winRate(KitCatalog catalog, SchoolDef a, Fighter.Setup sa, SchoolDef b, Fighter.Setup sb,
                                 int duels) {
        return winRateWithLoadouts(catalog, a, sa, sampleLoadouts(catalog, a, new Random(42L)), b, sb, duels);
    }

    /** Same duel loop as {@link #winRate}, testing caller-supplied loadouts for {@code a} against {@code b}'s usual mix. */
    static double winRateWithLoadouts(KitCatalog catalog, SchoolDef a, Fighter.Setup sa, List<List<MoveDef>> loadoutsA,
                                      SchoolDef b, Fighter.Setup sb, int duels) {
        return winRatePrepared(catalog, a, fighter(catalog, a, sa), loadoutsA,
                b, fighter(catalog, b, sb), sampleLoadouts(catalog, b, new Random(42L)), duels);
    }

    /** Fast path for reports that reuse precomputed {@link Fighter} and {@code sampleLoadouts} across many pairs. */
    static double winRatePrepared(KitCatalog catalog, SchoolDef a, Fighter fa, List<List<MoveDef>> loadoutsA,
                                  SchoolDef b, Fighter fb, List<List<MoveDef>> loadoutsB, int duels) {
        var rng = new Random(42L);
        var la = prepareAll(catalog, a, loadoutsA, fb);
        var lb = prepareAll(catalog, b, loadoutsB, fa);
        double[] ra = ranges(la), rb = ranges(lb);
        double wins = 0;
        boolean randomPick = la.size() == SparringSim.LOADOUTS_PER_SCHOOL && lb.size() == SparringSim.LOADOUTS_PER_SCHOOL;
        for (int m = 0; m < duels; m++) {
            int ka = randomPick ? rng.nextInt(la.size()) : m % la.size();
            int kb = randomPick ? rng.nextInt(lb.size()) : (m / la.size() + m) % lb.size();
            int won = duel(fa, la.get(ka), ra[ka], fb, lb.get(kb), rb[kb], m % 2 == 1, rng,
                    new HashMap<>(), new HashMap<>());
            wins += won > 0 ? 1 : won == 0 ? 0.5 : 0;
        }
        return wins / duels;
    }

    /** One duel; {@code swap} lets the second fighter act first, since acting first is an edge. */
    private static int duel(Fighter fa, List<MoveDef> la, double pa, Fighter fb, List<MoveDef> lb, double pb,
                            boolean swap, Random rng, Map<String, Double> dmg, Map<String, Long> hold) {
        return swap ? -fight(fb, lb, pb, fa, la, pa, rng, dmg, hold) : fight(fa, la, pa, fb, lb, pb, rng, dmg, hold);
    }

    /** Both sides use the same {@code setup}: only the school and the spells differ. */
    public static Report run(KitCatalog catalog, Fighter.Setup setup) {
        var schools = catalog.schools().values().stream()
                .filter(s -> catalog.isEnabled(s.id()))
                .sorted(Comparator.comparing(SchoolDef::id))
                .toList();
        Random rng = new Random(42L);
        var schoolLoadouts = new HashMap<String, List<List<MoveDef>>>();
        var schoolRanges = new HashMap<String, double[]>();
        var fighters = new HashMap<String, Fighter>();
        var loadoutWins = new HashMap<String, int[]>();
        var loadoutGames = new HashMap<String, int[]>();
        var schoolWins = new TreeMap<String, Integer>();
        var schoolGames = new TreeMap<String, Integer>();
        var spellWins = new HashMap<String, Integer>();
        var spellGames = new HashMap<String, Integer>();
        var spellSchool = new HashMap<String, String>();
        var damageBySpell = new HashMap<String, Double>();
        var holdBySpell = new HashMap<String, Long>();

        for (var s : schools) {
            var lists = sampleLoadouts(catalog, s, rng);
            schoolLoadouts.put(s.id(), lists);
            fighters.put(s.id(), fighter(catalog, s, setup));
            double[] ranges = new double[lists.size()];
            for (int k = 0; k < lists.size(); k++) ranges[k] = preferredRange(lists.get(k));
            schoolRanges.put(s.id(), ranges);
            loadoutWins.put(s.id(), new int[lists.size()]);
            loadoutGames.put(s.id(), new int[lists.size()]);
            for (var m : catalog.moves().values()) {
                if (m.school().equals(s.id())) spellSchool.put(m.id(), s.id());
            }
        }

        var matchups = new ArrayList<Matchup>();
        var over75 = new ArrayList<Matchup>();

        for (int i = 0; i < schools.size(); i++) {
            for (int j = i + 1; j < schools.size(); j++) {
                String sa = schools.get(i).id();
                String sb = schools.get(j).id();
                var laList = prepareAll(catalog, schools.get(i), schoolLoadouts.get(sa), fighters.get(sb));
                var lbList = prepareAll(catalog, schools.get(j), schoolLoadouts.get(sb), fighters.get(sa));
                double[] ra = ranges(laList);
                double[] rb = ranges(lbList);
                int wa = 0, wb = 0, dr = 0;
                for (int m = 0; m < MATCHES_PER_PAIR; m++) {
                    int ka = m % laList.size();
                    int kb = (m / laList.size() + m) % lbList.size();
                    var la = laList.get(ka);
                    var lb = lbList.get(kb);
                    int winner = duel(fighters.get(sa), la, ra[ka], fighters.get(sb), lb, rb[kb], m % 2 == 1, rng,
                            damageBySpell, holdBySpell);
                    loadoutGames.get(sa)[ka]++;
                    loadoutGames.get(sb)[kb]++;
                    schoolGames.merge(sa, 1, Integer::sum);
                    schoolGames.merge(sb, 1, Integer::sum);
                    for (var mv : la) spellGames.merge(mv.id(), 1, Integer::sum);
                    for (var mv : lb) spellGames.merge(mv.id(), 1, Integer::sum);
                    if (winner > 0) {
                        wa++;
                        loadoutWins.get(sa)[ka]++;
                        schoolWins.merge(sa, 1, Integer::sum);
                        for (var mv : la) spellWins.merge(mv.id(), 1, Integer::sum);
                    } else if (winner < 0) {
                        wb++;
                        loadoutWins.get(sb)[kb]++;
                        schoolWins.merge(sb, 1, Integer::sum);
                        for (var mv : lb) spellWins.merge(mv.id(), 1, Integer::sum);
                    } else {
                        dr++;
                    }
                }
                Matchup mu = new Matchup(sa, sb, wa, wb, dr);
                matchups.add(mu);
                if (mu.maxWinRate() > 0.75) over75.add(mu);
            }
        }

        var schoolAvgMap = new HashMap<String, Double>();
        var summaries = new ArrayList<SchoolSummary>();
        for (var s : schools) {
            String id = s.id();
            var lists = schoolLoadouts.get(id);
            int[] lw = loadoutWins.get(id);
            int[] lg = loadoutGames.get(id);
            double bestWr = -1, worstWr = 2;
            int bestIdx = 0, worstIdx = 0;
            double sumRange = 0;
            for (int k = 0; k < lists.size(); k++) {
                double wr = lw[k] / (double) Math.max(1, lg[k]);
                if (wr > bestWr) { bestWr = wr; bestIdx = k; }
                if (wr < worstWr) { worstWr = wr; worstIdx = k; }
                sumRange += schoolRanges.get(id)[k];
            }
            int tw = schoolWins.getOrDefault(id, 0);
            int tg = schoolGames.getOrDefault(id, 0);
            double avg = tw / (double) Math.max(1, tg);
            schoolAvgMap.put(id, avg);
            summaries.add(new SchoolSummary(
                    id, avg, Math.max(0, bestWr), Math.min(1, worstWr), tw, tg,
                    lists.get(bestIdx).stream().map(MoveDef::id).toList(),
                    lists.get(worstIdx).stream().map(MoveDef::id).toList(),
                    sumRange / Math.max(1, lists.size())
            ));
        }

        var spellStats = new ArrayList<SpellStat>();
        for (var e : spellGames.entrySet()) {
            String id = e.getKey();
            int g = e.getValue();
            int w = spellWins.getOrDefault(id, 0);
            double wr = w / (double) Math.max(1, g);
            String sc = spellSchool.getOrDefault(id, "");
            double lift = wr - schoolAvgMap.getOrDefault(sc, 0.5);
            spellStats.add(new SpellStat(id, sc, w, g, wr, lift,
                    damageBySpell.getOrDefault(id, 0.0), holdBySpell.getOrDefault(id, 0L)));
        }

        var topCauses = spellStats.stream()
                .filter(st -> st.games() >= 180 && st.winRate() >= 0.58 && st.liftVsSchool() >= 0.06)
                .sorted(Comparator.comparingDouble(SpellStat::liftVsSchool).reversed()
                        .thenComparing(Comparator.comparingDouble(SpellStat::winRate).reversed()))
                .limit(20)
                .toList();
        var topDmg = spellStats.stream()
                .sorted(Comparator.comparingDouble(SpellStat::totalDamage).reversed())
                .limit(15)
                .toList();
        var topHold = spellStats.stream()
                .sorted(Comparator.comparingLong(SpellStat::totalHoldTicks).reversed())
                .filter(st -> st.totalHoldTicks() > 0)
                .limit(15)
                .toList();

        return new Report(matchups, over75, summaries, topCauses, topDmg, topHold);
    }

    /** The spells with the reach this fighter's progress gives them. */
    private static List<MoveDef> grown(Fighter f, List<MoveDef> spells) {
        return spells.stream().map(m -> FairFights.grown(m, f.prestige(), f.level())).toList();
    }

    private static int fight(Fighter fa, List<MoveDef> la, double pa, Fighter fb, List<MoveDef> lb, double pb,
                             Random rng, Map<String, Double> dmgTotals, Map<String, Long> holdTotals) {
        la = grown(fa, la);
        lb = grown(fb, lb);
        pa = preferredRange(la);
        pb = preferredRange(lb);
        double startHalf = Math.min(8.0, Math.max(4.0, (pa + pb) * 0.5));
        Bot a = new Bot(fa, la, pa, Allies.pick(fa, fb, rng), fb, -startHalf, 0, rng.nextBoolean() ? 1 : -1, 30 + rng.nextInt(20));
        Bot b = new Bot(fb, lb, pb, Allies.pick(fb, fa, rng), fa, startHalf, 0, rng.nextBoolean() ? 1 : -1, 30 + rng.nextInt(20));
        for (int t = 0; t < MAX_TICKS; t++) {
            a.tickMana(t);
            b.tickMana(t);
            a.tickForm(t);
            b.tickForm(t);
            expireStates(a, t);
            expireStates(b, t);

            a.move(b, t, rng);
            b.move(a, t, rng);

            resolvePending(a, b, t, rng, dmgTotals, holdTotals);
            if (b.hp <= 0) return 1;
            resolvePending(b, a, t, rng, dmgTotals, holdTotals);
            if (a.hp <= 0) return -1;
            strike(a, b, t, rng);
            if (b.hp <= 0) return 1;
            strike(b, a, t, rng);
            if (a.hp <= 0) return -1;

            tickAllies(a, b, t, rng, dmgTotals, holdTotals);
            if (b.hp <= 0) return 1;
            tickAllies(b, a, t, rng, dmgTotals, holdTotals);
            if (a.hp <= 0) return -1;

            tryReactOrCast(a, b, t, rng);
            tryReactOrCast(b, a, t, rng);
        }
        return Double.compare(a.hp / a.f.health(), b.hp / b.f.health());
    }

    /** A punch, weapon swing or gun shot between spells, when the other bot is in reach. */
    private static void strike(Bot atk, Bot def, int t, Random rng) {
        Fighter f = atk.f;
        if (t < atk.nextStrike || t < atk.pinUntil || t < atk.shelterUntil || atk.pendingMove != null) return;
        double dist = atk.distTo(def);
        // Claws need empty hands, so a transformed mage uses whichever hits harder.
        double claws = atk.clawDamage();
        if (claws / Fighter.FIST_TICKS > f.strike() / Math.max(1, f.strikeTicks())) {
            if (dist > Fighter.FIST_REACH + 0.6) return;
            atk.nextStrike = t + Fighter.FIST_TICKS;
            if (t < def.iframeUntil || rng.nextDouble() > 0.65 * f.skill().aim * def.f.skill().evade) return;
            if (t < atk.drainedUntil) claws *= 0.6;
            if (t < def.shieldUntil) claws *= 1 - def.shieldBlock;
            def.hurt(claws, atk, t, false, true);
            def.knock(atk);
            return;
        }
        if (f.strike() <= 0) return;
        if (dist > f.strikeReach() + (f.shot() ? 0 : 0.6)) return;
        if (f.strikeCost() > 0) {
            // Every shot pauses Mana recovery, so a shooter holds fire when low and lets it come back.
            if (atk.mana < f.mana() * 0.25) atk.holdFire = true;
            else if (atk.mana > f.mana() * 0.6) atk.holdFire = false;
            if (atk.holdFire || atk.mana < f.strikeCost()) return;
            atk.spend(f.strikeCost(), t);
        }
        atk.nextStrike = t + f.strikeTicks();
        double chance = 0.65 - (f.shot() ? Math.max(0, dist - 5) * 0.012 : 0);
        if (t < def.iframeUntil || rng.nextDouble() > chance * f.skill().aim * def.f.skill().evade) return;
        double dealt = f.strike() * (t < atk.drainedUntil ? 0.6 : 1)
                * (f.shot() && atk.powered ? 1 + f.power().damage() : 1);
        if (t < def.shieldUntil) dealt *= 1 - def.shieldBlock;
        def.hurt(dealt, atk, t, false, !f.shot());
        if (!f.shot()) def.knock(atk);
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
        if (t < atk.lastCast + cfg.castGapTicks() || t < atk.shelterUntil) return;

        boolean dangerIncoming = def.pendingMove != null
                && (def.pendingFireAt - t) <= 6
                && (castDamage(def.pendingMove) >= 10.0 || FairFights.isHardHold(def.pendingMove));
        if (dangerIncoming) {
            // One roll per spell: a player either sees it coming or doesn't.
            if (atk.dangerSeen != def.pendingFireAt) {
                atk.dangerSeen = def.pendingFireAt;
                atk.dangerNoticed = rng.nextDouble() < atk.f.skill().react;
            }
            dangerIncoming = atk.dangerNoticed;
        }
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
            if (t < atk.readyAt(m) || atk.mana < m.cost() || atk.outOfBreath(m, t)) continue;
            if (dist > effectiveRange(m) + 0.5) continue;
            double v = castDamage(m)
                    + (FairFights.isHardHold(m) && t >= def.freeUntil ? 8.0 : 0.0)
                    + (FairFights.isHardToDodge(m) ? 3.0 : 0.0)
                    + (blurTicks(m) > 0 && t >= def.blurUntil ? 6.0 : 0.0)
                    + rng.nextDouble() * 3.5;
            if (v > bestVal) {
                bestVal = v;
                best = i;
            }
        }
        if (best >= 0) {
            MoveDef m = atk.spells.get(best);
            atk.pendingMove = m;
            atk.pendingFireAt = t + Math.max(1, (int) Math.round(windupOf(m) * atk.f.windup()));
            atk.lastCast = t;
            return;
        }

        if (dist > atk.prefRange + 1.5) {
            tryUseMovement(atk, def, t, true);
        }
    }

    private static boolean tryUseDefense(Bot bot, int t) {
        for (int i = 0; i < bot.spells.size(); i++) {
            MoveDef m = bot.spells.get(i);
            if (!isDefense(m) || isMovement(m)) continue;
            if (t < bot.readyAt(m) || bot.mana < m.cost()) continue;
            bot.spend(m.cost(), t);
            int cd = bot.cooldown(m, 20);
            bot.ready.put(m.id(), (long) t + cd);
            bot.lastCast = t;
            String type = m.behavior().type();
            // Shields use IceGuard small/medium/large life (20t on tap, up to 60t held); model 20t–40t.
            int dur = type.endsWith(":shield") ? 24 : Math.clamp(m.behavior().integer("duration_ticks", 40), 20, 60);
            bot.shieldUntil = t + Math.max(dur, Math.round(Math.min(dur * bot.f.extra().shield(), cd * .6)));
            bot.shieldBlock = type.endsWith(":shield") ? 0.72 : type.endsWith(":wall") ? 0.62 : 0.40;
            return true;
        }
        return false;
    }

    private static boolean tryUseMovement(Bot bot, Bot other, int t, boolean inward) {
        // A movement spell in the loadout goes first, because it opens the foe up; the dodge key never does.
        for (int i = 0; i <= bot.spells.size(); i++) {
            boolean key = i == bot.spells.size();
            MoveDef m = key ? bot.f.dodge() : bot.spells.get(i);
            if (m == null || !isMovement(m)) continue;
            if (t < bot.readyAt(m) || bot.mana < m.cost()) continue;
            bot.spend(m.cost(), t);
            int cd = bot.cooldown(m, 20);
            bot.ready.put(m.id(), (long) t + cd);
            bot.lastCast = t;
            bot.iframeUntil = t + DODGE_IFRAMES;
            if (!key) bot.open(FairFights.Opening.MOVEMENT, t);
            double dx = other.x - bot.x, dz = other.z - bot.z;
            double d = Math.max(0.001, Math.hypot(dx, dz));
            double nx = dx / d, nz = dz / d;
            double dash = m.behavior().flag("teleport", false) || m.behavior().type().endsWith(":blink")
                    ? Math.min(8.0, Math.max(DODGE_DASH_BLOCKS, m.range() * 0.5)) : DODGE_DASH_BLOCKS;
            if (inward) {
                bot.x += nx * dash;
                bot.z += nz * dash;
            } else {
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
                                       Map<String, Double> dmgTotals, Map<String, Long> holdTotals) {
        if (atk.pendingMove == null || t < atk.pendingFireAt) return;
        MoveDef m = atk.pendingMove;
        atk.pendingMove = null;
        if (t < atk.pinUntil) return;
        if (atk.mana < m.cost()) return;

        var cfg = FairFights.settings();
        atk.spend(m.cost(), t);
        int cd = atk.cooldown(m, 0);
        atk.ready.put(m.id(), (long) t + cd);
        atk.breathe(m, t);
        atk.lastSpell = m;
        double opened = castDamage(m) > 0 && FairFights.opens(m) == null ? atk.takeOpening(t) : 1;

        double dist = atk.distTo(def);
        // An area spell on the foe also catches a spirit fighting next to them.
        if (FairFights.isAreaMove(m)) for (var ally : def.allies) if (t >= ally.restUntil && ally.hp > 0
                && rng.nextDouble() < SPIRIT_CAUGHT) {
            ally.hp -= castDamage(m) * atk.dealt();
            if (ally.hp <= 0) ally.restUntil = t + SpiritCompanions.REST_TICKS;
        }
        if (dist > effectiveRange(m) + 2.5) return;
        if (t < def.iframeUntil && rng.nextDouble() < 0.82) return;

        double distPenalty = Math.max(0.0, (dist - 5.0) * 0.012);
        double hitChance;
        if (t < def.pinUntil) hitChance = 0.94;
        else if (FairFights.isHardToDodge(m)) hitChance = 0.82 - distPenalty * 0.4;
        else if (FairFights.isAreaMove(m)) hitChance = 0.72 - distPenalty * 0.5;
        else hitChance = 0.65 - distPenalty;
        // A slowed foe is easier to hit; a blinded caster misses more.
        if (t < def.slowUntil) hitChance += 0.08;
        if (t < atk.blurUntil) hitChance *= 0.6;
        // Better players land more and dodge more, and a faster foe is harder to catch.
        double faster = Math.clamp(def.speed() - atk.speed(), 0.0, 0.5);
        hitChance *= atk.f.skill().aim * def.f.skill().evade * (1 - 0.35 * faster);
        if (rng.nextDouble() > Math.clamp(hitChance, 0.10, 0.95)) return;
        if (def.eat(m, atk, t)) return;

        double dealt = castDamage(m) * atk.dealt() * (atk.powered ? 1 + atk.f.power().damage() : 1) * opened;
        boolean shielded = t < def.shieldUntil;
        if (shielded) dealt *= (1.0 - def.shieldBlock);

        if (dealt > 0) {
            def.hurt(dealt, atk, t, m.behavior().flag("reset_immunity", false), false);
            dmgTotals.merge(m.id(), dealt, Double::sum);
            if (t < def.pinUntil && def.pinDuration > cfg.longHoldTicks()) {
                def.pinHits++;
                if (def.pinHits >= cfg.longHoldBreakHits()) {
                    def.pinUntil = 0;
                    def.freeUntil = t + cfg.freeWindowTicks();
                }
            }
        }
        if (!shielded) def.blurUntil = Math.max(def.blurUntil, t + blurTicks(m));
        int ht = FairFights.holdTicks(m);
        if (!shielded && FairFights.isHardHold(m) && t >= def.freeUntil && t >= def.pinUntil && ht > 0) {
            def.pinUntil = t + ht;
            def.pinDuration = ht;
            def.pinHits = 0;
            holdTotals.merge(m.id(), (long) ht, Long::sum);
            atk.open(FairFights.Opening.CONTROL, t);
        } else if (!shielded && ht >= 20 && t >= def.slowUntil + cfg.freeWindowTicks()) {
            // A slow never extends another one, and the foe gets the free window after it (SlowBreak).
            def.slowUntil = t + ht;
            atk.open(FairFights.Opening.CONTROL, t);
        }
    }

    public static void main(String[] args) {
        for (int level : new int[]{1, 50, 100}) {
            Report r = run(MagicKits.bundled(), Fighter.Setup.at(level));
            System.out.printf(Locale.ROOT, "LEVEL=%d MATCHUPS=%d OVER_75=%d%n",
                    level, r.matchups().size(), r.overSeventyFive().size());
            for (var s : r.schools()) {
                System.out.printf(Locale.ROOT, "  %s avg=%.1f%% best=%.1f%% worst=%.1f%%%n",
                        s.school(), s.avgWinRate() * 100.0, s.bestWinRate() * 100.0, s.worstWinRate() * 100.0);
            }
        }
    }
}
