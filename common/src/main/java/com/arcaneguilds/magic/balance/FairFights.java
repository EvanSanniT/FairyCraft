package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.MoveRole;

/**
 * Phase 4 Part 4 ("Fair fights, v3"): anti-spam cooldown floors, shared cast gap,
 * 3x hold cooldown rule, post-hold free window, PvP 3-hit break on long holds,
 * and quest boss party health scaling. Applied AFTER Mastery, prestige and server multipliers.
 */
public final class FairFights {
    private FairFights() {}

    /** Shared minimum gap between any two spell casts (0.4 s = 8 ticks). Weapon Arts swings keep their own timing. */
    public static final int CAST_GAP_TICKS = 8;
    /** Free window after any hold ends during which the same target cannot be held again (1.5 s = 30 ticks). */
    public static final int FREE_WINDOW_TICKS = 30;
    /** Holds strictly longer than 2 s (40 ticks) break early in PvP once the held player takes 3 hits. */
    public static final int LONG_HOLD_TICKS = 40;
    public static final int LONG_HOLD_BREAK_HITS = 3;

    /** Cooldown floors by role (ticks). Applied after Mastery, prestige, and server multipliers. */
    public static final int POKE_FLOOR_TICKS = 20;           // 1 s
    public static final int SINGLE_TARGET_FLOOR_TICKS = 40;  // 2 s
    public static final int AREA_FLOOR_TICKS = 80;           // 4 s
    public static final int HOLD_FLOOR_TICKS = 120;          // 6 s (+ 3x hold duration)
    public static final int FINISHER_FLOOR_TICKS = 200;      // 10 s

    /** Quest boss health multipliers for party sizes 1..4. */
    public static final double[] BOSS_PARTY_HEALTH = {1.0, 1.7, 2.3, 2.8};

    public static double partyHealthMult(int partySize) {
        int idx = Math.clamp(partySize, 1, BOSS_PARTY_HEALTH.length) - 1;
        return BOSS_PARTY_HEALTH[idx];
    }

    /** True for movement dodges, teleports, shields, and walls (keep their existing dedicated cooldown rules). */
    public static boolean isCooldownExempt(MoveDef m) {
        if (m == null) return true;
        BehaviorDef b = m.behavior();
        String type = b.type();
        return b.flag("dodge", false)
                || b.flag("teleport", false)
                || type.endsWith(":blink")
                || type.endsWith(":shield")
                || type.endsWith(":wall")
                || type.endsWith(":form");
    }

    /** True for hard holds (stun, bind, freeze, root, pin). */
    public static boolean isHardHold(MoveDef m) {
        if (m == null) return false;
        BehaviorDef b = m.behavior();
        String type = b.type();
        if (type.endsWith(":bind") && b.flag("pin", true) && b.num("slow_fraction", 0) <= 0) return true;
        return b.integer("stun_ticks", 0) > 0
                || b.integer("pin_ticks", 0) > 0
                || b.integer("freeze_ticks", 0) > 0
                || b.integer("root_ticks", 0) > 0;
    }

    /** Duration in ticks that this move holds, stuns, binds, freezes, roots, pins, slows, or knocks up a target. */
    public static int holdTicks(MoveDef m) {
        if (m == null) return 0;
        BehaviorDef b = m.behavior();
        String type = b.type();
        int best = 0;
        if (type.endsWith(":bind") && (b.flag("pin", true) || b.num("slow_fraction", 0) > 0 || b.integer("slow_ticks", 0) > 0)) {
            best = Math.max(best, b.integer("duration_ticks", 60));
        }
        best = Math.max(best, b.integer("stun_ticks", 0));
        best = Math.max(best, b.integer("pin_ticks", 0));
        best = Math.max(best, b.integer("freeze_ticks", 0));
        best = Math.max(best, b.integer("root_ticks", 0));
        best = Math.max(best, b.integer("slow_ticks", 0));
        best = Math.max(best, b.integer("slow_players_ticks", 0));
        String effects = b.text("effects", "");
        if (!effects.isEmpty()) {
            for (String part : effects.split(",")) {
                String trimmed = part.trim();
                if (trimmed.startsWith("slowness:") || trimmed.startsWith("levitation:")) {
                    String[] bits = trimmed.split(":");
                    if (bits.length >= 2) {
                        try {
                            best = Math.max(best, Integer.parseInt(bits[1]));
                        } catch (NumberFormatException ignored) {}
                    }
                }
            }
        }
        if (b.num("launch_y", 0) > 0) best = Math.max(best, 10);
        return Math.max(0, best);
    }

    /** True for spells that are hard to dodge (hitscan, homing, or instant lane shot). */
    public static boolean isHardToDodge(MoveDef m) {
        if (m == null) return false;
        BehaviorDef b = m.behavior();
        String type = b.type();
        return type.endsWith(":hitscan")
                || b.flag("homing", false)
                || (type.endsWith(":lane") && "shot".equals(b.text("kind", "shot")));
    }

    /** True for finishers (signature moves or prestige ladder capstones). */
    public static boolean isFinisher(MoveDef m) {
        if (m == null) return false;
        return m.signature() || m.behavior().integer("ladder_prestige", 0) > 0;
    }

    /** True for area-of-effect damage moves. */
    public static boolean isAreaMove(MoveDef m) {
        if (m == null) return false;
        String type = m.behavior().type();
        return m.role() == MoveRole.AOE
                || type.endsWith(":rain")
                || type.endsWith(":cone")
                || type.endsWith(":burst")
                || type.endsWith(":delayed_burst");
    }

    /** Minimum runtime cooldown ticks for {@code m} based on its role, hold duration, and dodgeability. */
    public static int roleCooldownFloor(MoveDef m) {
        if (isCooldownExempt(m)) return 0;
        int floor;
        if (isFinisher(m)) {
            floor = FINISHER_FLOOR_TICKS;
        } else if (isHardHold(m)) {
            floor = HOLD_FLOOR_TICKS;
        } else if (isAreaMove(m)) {
            floor = AREA_FLOOR_TICKS;
        } else if (m.damage() <= 0) {
            floor = POKE_FLOOR_TICKS;
        } else if (m.damage() <= 8.0 && m.cost() <= 7) {
            floor = POKE_FLOOR_TICKS;
        } else {
            floor = SINGLE_TARGET_FLOOR_TICKS;
        }
        int ht = holdTicks(m);
        if (ht > 0) floor = Math.max(floor, ht * 3);
        if (isHardToDodge(m) && m.damage() >= 12.0 && !isFinisher(m)) {
            floor = Math.max(floor, isAreaMove(m) ? 100 : 60);
        }
        return floor;
    }

    /**
     * Applies the Fair Fights cooldown floor AFTER Mastery, prestige, and server multipliers
     * so nothing can drop below its role floor or 3x its hold duration.
     */
    public static int applyCooldownFloor(MoveDef m, int scaledTicks) {
        if (isCooldownExempt(m)) return Math.max(0, scaledTicks);
        return Math.max(Math.max(0, scaledTicks), roleCooldownFloor(m));
    }

    /**
     * Effective role label used in Fair Fights reports and documentation.
     */
    public static String category(MoveDef m) {
        if (isCooldownExempt(m)) {
            String t = m.behavior().type();
            if (m.behavior().flag("dodge", false)) return "dodge";
            if (m.behavior().flag("teleport", false) || t.endsWith(":blink")) return "teleport";
            if (t.endsWith(":shield") || t.endsWith(":wall")) return "shield/wall";
            return "form";
        }
        if (isFinisher(m)) return "finisher";
        if (isHardHold(m)) return "hold";
        if (isAreaMove(m)) return "area";
        if (m.damage() <= 0 || (m.damage() <= 8.0 && m.cost() <= 7)) return "poke";
        return "single_target";
    }
}
