package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.kit.MoveDef;

/**
 * Reach rule (Evan, Dec 11: "all the range for the spells need to be relative"). How far a spell reaches
 * depends on what it does there:
 * <ul>
 *   <li>a blast aimed at a spot (summon wave, rain, delayed or aimed burst) trades reach for size: every
 *       block of blast radius costs three blocks of reach ({@code 26 - 3 x radius}, rounded down to even),
 *       so Aquarius's 4.5-block wave lands at most 12 blocks out while a 2.6-block pop reaches 18;</li>
 *   <li>a single shot or lane reaches 24 blocks;</li>
 *   <li>Guns Magic is the long-range school: guns reach 28, and Bisca's rifle 32;</li>
 *   <li>anything that holds its target for a second or more reaches at most 16, guns included, because being held from
 *       far away feels unfair (Evan, Dec 22). A shorter stun on a shot or a blink keeps the shot's reach.</li>
 * </ul>
 * Data authors: keep a move's {@code range} at or under {@link #maxReach}. {@code SpellReachTest} checks
 * every bundled move.
 */
public final class SpellReach {
    public static final double SHOT_MAX = 24;
    public static final double GUN_MAX = 28;
    public static final double RIFLE_MAX = 32;
    public static final double HOLD_MAX = 16;
    private static final int LONG_HOLD_TICKS = 20;

    private SpellReach() {}

    /** True for a move that drops an area blast at an aimed spot. */
    public static boolean aimedArea(MoveDef m) {
        if (m.range() <= 0) return false;
        String type = m.behavior().type();
        var b = m.behavior();
        if (type.endsWith("rain") || type.endsWith("delayed_burst")) return true;
        if (type.endsWith("summon")) return "wave".equals(b.text("kind", "single_shot")) && areaRadius(m) > 0;
        if (type.endsWith("burst")) return b.flag("aimed_ground", false) || b.flag("aimed_lane_spot", false);
        return false;
    }

    public static double areaRadius(MoveDef m) {
        return Math.max(m.radius(), m.behavior().num("area_radius", 0));
    }

    /** True for a move that pins, stuns, freezes or roots its target for a second or more. */
    public static boolean longHold(MoveDef m) {
        if (!FairFights.isHardHold(m)) return false;
        var b = m.behavior();
        if (b.type().endsWith(":bind") && b.flag("pin", true) && b.num("slow_fraction", 0) <= 0
                && b.integer("duration_ticks", 60) >= LONG_HOLD_TICKS) return true;
        return Math.max(Math.max(b.integer("stun_ticks", 0), b.integer("pin_ticks", 0)),
                Math.max(b.integer("freeze_ticks", 0), b.integer("root_ticks", 0))) >= LONG_HOLD_TICKS;
    }

    /** The farthest this move may reach, in blocks. */
    public static double maxReach(MoveDef m) {
        double reach = shotReach(m);
        return longHold(m) ? Math.min(reach, HOLD_MAX) : reach;
    }

    private static double shotReach(MoveDef m) {
        if (aimedArea(m)) return Math.min(SHOT_MAX, 2 * Math.floor((26 - 3 * areaRadius(m)) / 2));
        if (m.form() != null && m.form().contains("rifle")) return RIFLE_MAX;
        if ("arcaneguilds:guns_magic".equals(m.school())) return GUN_MAX;
        return SHOT_MAX;
    }
}
