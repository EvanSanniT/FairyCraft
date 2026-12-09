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
 * Step 2.7 move mastery (Evan's pick 1, Dec 9): a move earns stars as it is used. A use is a cast that
 * hit a living target, counted once per cast however many it hit. Step 2.8: five stars at 50 / 200 / 500 /
 * 1000 / 2000 uses (Evan, Dec 9: "inflate the hits to master moves"); each
 * star takes 1 Mana off the cost (never below half) and adds 4% damage.
 */
public final class Mastery {
    private Mastery() {}

    public static final int[] STAR_USES = {50, 200, 500, 1000, 2000};
    public static final int MAX_STARS = STAR_USES.length;
    public static final double DAMAGE_PER_STAR = 0.04;

    /** Stars for a use count: 0-5. */
    public static int stars(int uses) {
        int s = 0;
        for (int need : STAR_USES) if (uses >= need) s++;
        return s;
    }

    public static int stars(MagicData d, MoveDef m) {
        return d == null || m == null ? 0 : stars(d.collection().uses(m.id()));
    }

    /** Uses still needed for the next star, or 0 at full stars. */
    public static int toNext(int uses) {
        for (int need : STAR_USES) if (uses < need) return need - uses;
        return 0;
    }

    /** Pure rule: the Mana a move costs at {@code stars}: 1 less per star, never below half (rounded up). */
    public static int cost(int base, int stars) {
        if (base <= 0) return base;
        int floor = (base + 1) / 2;
        return Math.max(floor, base - Math.max(0, stars));
    }

    public static int cost(MagicData d, MoveDef m) {
        return m == null ? 0 : cost(m.cost(), stars(d, m));
    }

    public static float damageMultiplier(int stars) {
        return (float) (1.0 + DAMAGE_PER_STAR * Math.clamp(stars, 0, MAX_STARS));
    }

    public static float damageMultiplier(MagicData d, MoveDef m) {
        return damageMultiplier(stars(d, m));
    }

    /** "★★☆" style marks, or "" before the first star. */
    public static String marks(int stars) {
        if (stars <= 0) return "";
        return "★".repeat(Math.min(stars, MAX_STARS));
    }

    // ---------------------------------------------------------------- counting uses on the server

    private static final Map<UUID, Map<String, Long>> COUNTED = new HashMap<>();
    /** Listeners told when a move reaches a new star (step 2.7 moves that grow). */
    private static final java.util.List<StarListener> LISTENERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    public interface StarListener {
        void onStar(ServerPlayer p, MagicData d, MoveDef m, int stars);
    }

    public static void addListener(StarListener l) {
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
        if (p == null || m == null) return;
        MagicData d = PlayerStore.INSTANCE.magic(p);
        if (!d.hasChosen() || !m.school().equals(d.schoolId())) return;
        if (COUNTED.size() > 512) COUNTED.clear();
        var seen = COUNTED.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
        Long last = seen.get(m.id());
        if (!counts(last, now, m.cooldownTicks())) return;
        seen.put(m.id(), now);
        addUses(p, d, m, 1);
    }

    /** Pure rule: a hit at {@code now} is a new use when the last counted one is a cooldown (at least 10 t) ago. */
    public static boolean counts(Long last, long now, int cooldownTicks) {
        return last == null || now - last >= Math.max(10, cooldownTicks);
    }

    /** Adds uses (also {@code /fc mastery add}); announces a new star and tells the listeners. */
    public static void addUses(ServerPlayer p, MagicData d, MoveDef m, int count) {
        int before = d.collection().uses(m.id());
        int after = (int) Math.min(Integer.MAX_VALUE, (long) before + Math.max(0, count));
        d.setCollection(d.collection().withUse(m.id(), after));
        int was = stars(before), now = stars(after);
        if (now <= was || p == null) return;
        String name = Component.translatableWithFallback(m.translationKey(), m.title()).getString();
        banner(p, name + " reached " + marks(now));
        for (var l : LISTENERS) l.onStar(p, d, m, now);
        ModNetwork.sync(p);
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
