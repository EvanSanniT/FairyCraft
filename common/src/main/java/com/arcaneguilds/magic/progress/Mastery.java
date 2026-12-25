package com.arcaneguilds.magic.progress;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Step 2.7 move mastery (Evan's pick 1, Dec 9): a move grows as it is used. A use is a cast that hit a
 * living target, counted once per cast however many it hit. Step 2.11 (Evan, Dec 10): moves have LEVELS 1-5
 * instead of stars, on the same cubic curve as character levels (level^3 / xp divisor), scaled so Level 5
 * lands where five stars did: Lv 2 at 128 uses, Lv 3 at 432, Lv 4 at 1024, Lv 5 at 2000. Each level above 1
 * takes 1 Mana off the cost (never below half) and adds 5% damage (+20% at Level 5, as before).
 */
public final class Mastery {
    private Mastery() {}

    public static final int MAX_LEVEL = 5;
    /** Character XP is level^3 / divisor; a move's uses are that times this scale (2000 at Level 5). */
    public static final double USE_SCALE = 2000.0 * ProgressionConfig.DEFAULT.xpDivisor() / Math.pow(MAX_LEVEL, 3);
    /** Uses to reach each level, index 0 = Level 1. */
    public static final int[] LEVEL_USES = new int[MAX_LEVEL];

    static {
        for (int lv = 2; lv <= MAX_LEVEL; lv++)
            LEVEL_USES[lv - 1] = (int) Math.round(Math.pow(lv, 3) / ProgressionConfig.DEFAULT.xpDivisor() * USE_SCALE);
    }

    public static final double DAMAGE_PER_LEVEL = 0.05;

    /** Uses needed to reach {@code level} (0 for Level 1). */
    public static int usesFor(int level) {
        return LEVEL_USES[Math.clamp(level, 1, MAX_LEVEL) - 1];
    }

    /** The level for a use count: 1-5. */
    public static int level(int uses) {
        int lv = 1;
        for (int i = 1; i < MAX_LEVEL; i++) if (uses >= LEVEL_USES[i]) lv = i + 1;
        return lv;
    }

    public static int level(MagicData d, MoveDef m) {
        return d == null || m == null ? 1 : level(d.collection().uses(m.id()));
    }

    /** Uses still needed for the next level, or 0 at Level 5. */
    public static int toNext(int uses) {
        for (int i = 1; i < MAX_LEVEL; i++) if (uses < LEVEL_USES[i]) return LEVEL_USES[i] - uses;
        return 0;
    }

    /** Fraction toward the next level (1 at Level 5), for progress bars. */
    public static float progress(int uses) {
        int lv = level(uses);
        if (lv >= MAX_LEVEL) return 1f;
        int from = usesFor(lv), to = usesFor(lv + 1);
        return Math.clamp((uses - from) / (float) (to - from), 0f, 1f);
    }

    /** Pure rule: the Mana a move costs at {@code level}: 1 less per level above 1, never below half (rounded up). */
    public static int cost(int base, int level) {
        if (base <= 0) return base;
        int floor = (base + 1) / 2;
        return Math.max(floor, base - Math.max(0, Math.clamp(level, 1, MAX_LEVEL) - 1));
    }

    public static int cost(MagicData d, MoveDef m) {
        return m == null ? 0 : cost(m.cost(), level(d, m));
    }

    public static float damageMultiplier(int level) {
        return (float) (1.0 + DAMAGE_PER_LEVEL * (Math.clamp(level, 1, MAX_LEVEL) - 1));
    }

    public static float damageMultiplier(MagicData d, MoveDef m) {
        int lv = level(d, m);
        return damageMultiplier(lv) * (float) rookieDamage(m, lv);
    }

    // ---------------------------------------------------------------- step 2.16: rookie limits

    /**
     * Step 2.16 (Evan + Brad's playtest, Dec 10): a starter that felt too strong (Homing Shot, Direct
     * Line) carries rookie limits in its behavior JSON, and earns its power back as it levels (Evan:
     * "as they get stronger the moves can go back to being semi-overpowered"). Until {@link
     * #ROOKIE_COOLDOWN_UNTIL} it uses {@code rookie_cooldown_ticks} and {@code rookie_damage_mult};
     * until {@link #ROOKIE_DRAWBACK_UNTIL} it keeps its drawback ({@code rookie_turn}, {@code
     * rookie_self_slow_ticks}).
     */
    public static final int ROOKIE_COOLDOWN_UNTIL = 3, ROOKIE_DRAWBACK_UNTIL = 5;

    /** The cooldown at {@code level}: the rookie cooldown below Level 3, then the move's own. */
    public static int cooldownTicks(MoveDef m, int level) {
        if (m == null) return 0;
        int rookie = m.behavior().integer("rookie_cooldown_ticks", 0);
        return rookie > 0 && level < ROOKIE_COOLDOWN_UNTIL ? rookie : m.cooldownTicks();
    }

    public static int cooldownTicks(MagicData d, MoveDef m) {
        return cooldownTicks(m, level(d, m));
    }

    /** The rookie damage cut below Level 3 (1 otherwise). */
    public static double rookieDamage(MoveDef m, int level) {
        if (m == null || level >= ROOKIE_COOLDOWN_UNTIL) return 1.0;
        return Math.clamp(m.behavior().num("rookie_damage_mult", 1.0), 0.1, 1.0);
    }

    /** How hard a homing shot turns after its target: {@code rookie_turn} below Level 5, then fully (1). */
    public static double homingTurn(MoveDef m, int level) {
        if (m == null || level >= ROOKIE_DRAWBACK_UNTIL) return 1.0;
        return Math.clamp(m.behavior().num("rookie_turn", 1.0), 0.0, 1.0);
    }

    /** Ticks the caster is slowed after the move lands: {@code rookie_self_slow_ticks} below Level 5. */
    public static int selfSlowTicks(MoveDef m, int level) {
        if (m == null || level >= ROOKIE_DRAWBACK_UNTIL) return 0;
        return Math.max(0, m.behavior().integer("rookie_self_slow_ticks", 0));
    }

    /**
     * Step 2.12 (Evan's pick 4): what the next level gives, e.g. " (80 → 70 Mana, +5% damage)" in shown (x10)
     * numbers, or "" at Level 5.
     */
    public static String nextLevelGain(MoveDef m, int level) {
        if (m == null || level >= MAX_LEVEL) return "";
        int now = cost(m.cost(), level), next = cost(m.cost(), level + 1);
        var parts = new java.util.ArrayList<String>();
        if (next < now)
            parts.add(com.arcaneguilds.magic.Power.shown(now) + " → " + com.arcaneguilds.magic.Power.shown(next) + " Mana");
        if (m.damage() > 0) parts.add("+" + Math.round(DAMAGE_PER_LEVEL * 100) + "% damage");
        // Step 2.16: say when a rookie limit comes off.
        if (cooldownTicks(m, level + 1) < cooldownTicks(m, level)) parts.add("shorter cooldown");
        if (rookieDamage(m, level + 1) > rookieDamage(m, level)) parts.add("full damage");
        if (level + 1 >= ROOKIE_DRAWBACK_UNTIL
                && (homingTurn(m, level) < 1.0 || selfSlowTicks(m, level) > 0)) parts.add("drawback gone");
        return parts.isEmpty() ? "" : " (" + String.join(", ", parts) + ")";
    }

    /** "Lv 3". */
    public static String label(int level) {
        return "Lv " + Math.clamp(level, 1, MAX_LEVEL);
    }

    // ---------------------------------------------------------------- counting uses on the server

    private static final Map<UUID, Map<String, Long>> COUNTED = new HashMap<>();
    /** Listeners told when a move reaches a new level (step 2.7 moves that grow). */
    private static final java.util.List<LevelListener> LISTENERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    public interface LevelListener {
        void onLevel(ServerPlayer p, MagicData d, MoveDef m, int level);
    }

    public static void addListener(LevelListener l) {
        if (l != null && !LISTENERS.contains(l)) LISTENERS.add(l);
    }

    public static void reset() {
        COUNTED.clear();
    }

    /**
     * A cast of {@code m} hit something at game time {@code now}. Counts at most one use per cooldown
     * window (a move can't be cast faster), so an area hit or damage over time counts once. Mastery is
     * kept on the mage's saved data, so practice casts count too.
     */
    public static void onHit(ServerPlayer p, MoveDef m, long now) {
        onHit(p, m, now, "");
    }

    /**
     * Step 4.18: target-aware mastery hit. Non-empty {@code targetTypeId} applies {@link AntiFarm}
     * repeat falloff (halve each repeat, floor 10%, accumulated fractionally so 10 hits grant 1 use).
     */
    public static void onHit(ServerPlayer p, MoveDef m, long now, String targetTypeId) {
        if (p == null || m == null) return;
        MagicData d = PlayerStore.INSTANCE.magic(p);
        if (!d.hasChosen() || !m.school().equals(d.schoolId())) return;
        if (COUNTED.size() > 512) COUNTED.clear();
        var seen = COUNTED.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
        Long last = seen.get(m.id());
        if (!counts(last, now, m.cooldownTicks())) return;
        seen.put(m.id(), now);
        if (targetTypeId == null || targetTypeId.isBlank()) {
            addUses(p, d, m, 1);
            return;
        }
        long day = p.server != null ? p.server.overworld().getGameTime() / 24000L : 0L;
        double mult = AntiFarm.lastHitMult(p.getUUID(), day, targetTypeId);
        int earned = AntiFarm.addMasteryCredit(p.getUUID(), m.id(), mult);
        if (earned > 0) addUses(p, d, m, earned);
    }

    /** Pure rule: a hit at {@code now} is a new use when the last counted one is a cooldown (at least 10 t) ago. */
    public static boolean counts(Long last, long now, int cooldownTicks) {
        return last == null || now - last >= Math.max(10, cooldownTicks);
    }

    /** Adds uses (also {@code /fc mastery add}); announces a new level and tells the listeners. */
    public static void addUses(ServerPlayer p, MagicData d, MoveDef m, int count) {
        int before = d.collection().uses(m.id());
        int after = (int) Math.min(Integer.MAX_VALUE, (long) before + Math.max(0, count));
        d.setCollection(d.collection().withUse(m.id(), after));
        int was = level(before), now = level(after);
        var item = p == null ? null : com.arcaneguilds.magic.ItemKits.owner(com.arcaneguilds.magic.MagicKits.active(), m);
        if (item != null) com.arcaneguilds.magic.HolderItems.used(p, d, item, Math.max(0, count));
        if (now <= was || p == null) return;
        com.arcaneguilds.guild.MagicRequests.onMasteryLevel(p, now);
        String name = Component.translatableWithFallback(m.translationKey(), m.title()).getString();
        banner(p, name + " reached " + label(now) + (now >= MAX_LEVEL ? " (mastered)" : ""));
        for (var l : LISTENERS) l.onLevel(p, d, m, now);
        com.arcaneguilds.magic.cosmetic.Wardrobe.onMoveMastery(p, now);
        ModNetwork.sync(p);
    }

    /** Puts every spell of a mage's magic at one level, with no fanfare ({@code /staff mastery}). Returns how many. */
    public static int setAll(MagicData d, int level) {
        var school = com.arcaneguilds.magic.MagicKits.active().schools().get(d.schoolId());
        if (school == null) return 0;
        var ids = new java.util.LinkedHashSet<>(school.poolMoves());
        for (String id : d.loadout().learned()) {
            var m = com.arcaneguilds.magic.MagicKits.def(id);
            if (m != null && m.school().equals(d.schoolId())) ids.add(id);
        }
        for (String id : ids) d.setCollection(d.collection().withUse(id, usesFor(level)));
        return ids.size();
    }

    /** The gold banner on the mage's own screen (same look as a new best). */
    public static void banner(ServerPlayer p, String text) {
        if (p == null || p.server == null) return;
        var t = new CompoundTag();
        t.putString("phase", "banner");
        t.putInt("owner", p.getId());
        t.putString("text", text);
        ModNetwork.sendEffect(p, t);
    }
}
