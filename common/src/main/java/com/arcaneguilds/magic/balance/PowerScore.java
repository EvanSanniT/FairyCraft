package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.Stigma;

import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.MoveRole;
import com.arcaneguilds.magic.kit.SchoolDef;

import java.util.Locale;
import java.util.Map;

/**
 * Compares authored move definitions without any player stats or server gameplay multipliers.
 *
 * <p>Attacks, defensives and transformations are measured differently and get their own bands, so a
 * shield is only ever compared with other shields. All three formulas divide by Mana cost, cooldown
 * (floor 0.5 s) and wind-up, so a cheap fast spell scores higher than a slow expensive one.
 *
 * <p>Behavior keys not counted yet (no clear power value, or visual/aim only): width, speed, kind,
 * vertical_push, area_radius (radius is read from the move), stop_offset, slow_amp, spread_rad,
 * centered_on_caster, persist, aimed_ground, already_hint, launch_y, fx_height, per_tick_fx,
 * lock_width, reset_immunity, delay_ticks, rush_speed, momentum_ticks, max_homing_ticks,
 * aimed_lane_spot, form_ticks, hop_y, prestige, role, behind_offset, require_target,
 * rookie_cooldown_ticks, rookie_turn, combo_gap, dash_offset, heavy_gravity, damped_motion,
 * follow_up_delay, require_ground, spike_radius, spike_height, blitz_ticks, overshoot, look, scale,
 * anchor_target, item, replace_on_other_cast, waves and wave_interval_ticks (rain splits its damage),
 * reset_immunity (read only to decide whether volley shots stack).
 */
public final class PowerScore {
    private PowerScore() {}

    /** Displayed power is the raw score times this, rounded, so "Power 44" reads better than 2.2. */
    public static final double DISPLAY_SCALE = 20;
    /** Seconds a wall or shield is assumed to stand (the large size: small 1 s, medium 2 s, large 3 s since Dec 11). */
    private static final double GUARD_SECONDS = 3;
    /** HP one blocked hit is worth (a starter hit is 10 to 14). */
    private static final double HP_PER_BLOCKED_HIT = 12;
    /** A wall with no hit limit stands until it times out: worth this many blocked hits. */
    private static final double UNBREAKABLE_HITS = 3;
    /** Brings defensive protection (HP-like numbers) onto the same scale as attack scores. */
    private static final double PROTECT_SCALE = 0.55;
    /** Damage-equivalent of a zero-damage control spell, multiplied by its effects alone. */
    private static final double CONTROL_HIT = 10;
    /** Brings transformation value onto the same scale as attack scores. */
    private static final double TRANSFORM_SCALE = 15;

    public enum Kind {
        ATTACK, DEFENSE, TRANSFORM, WEAPON;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static Kind kind(MoveDef move) {
        String type = move.behavior().type();
        if (type.equals(KnownBehaviors.FORM)) {
            // Attack-only forms (Cat) and held fists (Iron Bull) hit things: they are attacks.
            return move.damage() <= 0 || move.behavior().flag("full", false) ? Kind.TRANSFORM : Kind.ATTACK;
        }
        if (type.equals(KnownBehaviors.WALL) || type.equals(KnownBehaviors.SHIELD) || type.equals(KnownBehaviors.AURA)
                || move.role() == MoveRole.DEFENSIVE) {
            return Kind.DEFENSE;
        }
        return Kind.ATTACK;
    }

    public static double weaponScore(com.arcaneguilds.magic.kit.WeaponTuning.Attack attack, double rarity) {
        return weaponScore(attack.damage() * rarity, attack.cooldown(), attack.reach(), attack.mana());
    }

    static double weaponScore(double damage, int cooldown, double reach, int mana) {
        return damage * (20.0 / cooldown) * (1 + reach / 40) / Math.max(1, mana);
    }

    public static double score(MoveDef move) {
        return score(move, Map.of());
    }

    public static double score(MoveDef move, Map<String, MoveDef> moves) {
        return score(move, null, moves);
    }

    /**
     * @param school the move's school (adds 1st-gen Dragon Slayer's +10% move damage when eligible)
     * @param moves  the whole catalog, for once-per-form finishers and the spells a full form unlocks
     */
    public static double score(MoveDef move, SchoolDef school, Map<String, MoveDef> moves) {
        BehaviorDef b = move.behavior();
        double cost = Math.max(move.cost(), 1);
        double cooldownTicks = move.cooldownTicks();
        if (b.flag("cooldown_until_end", false)) {
            cooldownTicks += b.integer("cooldown_after_end_ticks", 0) / 6.0;
        }
        // Once per form entry (Soul Extinctor): the real price is re-entering the form.
        String required = b.text("required_form", "");
        if (!required.isEmpty() && cooldownTicks == 0) {
            MoveDef entry = formEntry(required, moves);
            if (entry != null) {
                cost += Math.max(entry.cost(), 1);
                cooldownTicks = Math.max(entry.cooldownTicks(), entry.windupTicks());
            }
        }
        double cooldown = Math.max(cooldownTicks / 20.0, 0.5);
        double windup = 1 + Math.max(move.windupTicks(), 0) / 40.0;
        double utility = utility(move) + (schoolSpell(move, school) ? 0.1 : 0);   // no "only in this form" discount
        double value = switch (kind(move)) {
            case ATTACK, WEAPON -> attackValue(move, school);
            case DEFENSE -> protect(move) * PROTECT_SCALE;
            case TRANSFORM -> transformValue(move, moves) * TRANSFORM_SCALE;
        };
        double drain = b.num("drain_per_sec", 0);
        double price = kind(move) == Kind.TRANSFORM ? Math.max(Math.max(drain, cost), 1) : cost * cooldown;
        // A zero-damage control spell (Stink Flame, Skyscraper) is worth only its effects.
        double gain = pureControl(move) ? utility : 1 + utility;
        return Math.max(value * Math.max(gain, 0.05) / (price * windup), 1e-4);
    }

    private static boolean pureControl(MoveDef move) {
        return kind(move) == Kind.ATTACK && move.damage() <= 0 && move.behavior().num("melee_damage", 0) <= 0;
    }

    public static int display(double raw) {
        return (int) Math.round(raw * DISPLAY_SCALE);
    }

    private static double attackValue(MoveDef move, SchoolDef school) {
        BehaviorDef b = move.behavior();
        double targets = Math.min(2.5, 1 + 0.15 * (Math.max(move.maxTargets(), 1) - 1));
        double range = 1 + Math.max(move.range(), move.radius()) / 40;
        double hits = 1;
        int count = b.integer("count", 1);
        if (count > 1 && b.flag("reset_immunity", false)) {
            // Shots that land together only stack when the move resets hit immunity; otherwise a target
            // takes the first one (Minecraft's half-second damage immunity) and the rest only widen the spread.
            int cap = b.integer("max_hits_per_target", 0);
            hits = cap > 0 ? Math.min(count, cap) : count;
        }
        // Rain "waves" split the move's damage (BehaviorMath.splitWaveDamage), so they don't multiply it.
        hits *= Math.max(b.integer("combo_hits", 1), 1);
        // Persistent melee forms (Iron Bull, partial Take Over souls) stay active across multiple strikes.
        if (b.type().equals(KnownBehaviors.FORM) && b.flag("persist", false) && b.num("melee_damage", 0) > 0) {
            hits = Math.max(hits, 2);
        }
        int interval = b.integer("interval_ticks", 0);
        int duration = b.integer("duration_ticks", 0);
        if (interval > 0 && duration > 0) hits *= Math.max(1, (double) duration / interval);
        double base = Math.max(move.damage(), b.num("melee_damage", 0));
        // A zero-damage control move is scored as a starter-sized hit times its effects only (see score()).
        double genMult = base > 0 && school != null && school.lostMagic() && school.lost() != null
                && "dragon".equals(school.lost().family()) && school.lost().generations().contains(1) ? 1.1 : 1.0;
        double damage = base <= 0 ? CONTROL_HIT : (base * hits + b.num("follow_up_damage", 0)) * genMult;
        return damage * targets * range;
    }

    /** Defensive protection in HP-like units. */
    private static double protect(MoveDef move) {
        BehaviorDef b = move.behavior();
        String type = b.type();
        double seconds = b.integer("duration_ticks", 0) > 0 ? b.integer("duration_ticks", 0) / 20.0 : GUARD_SECONDS;
        double protect = 0;
        if (type.equals(KnownBehaviors.WALL) || type.equals(KnownBehaviors.SHIELD)) {
            int hits = b.integer("hits", 0);
            double blocked = (hits > 0 ? hits : UNBREAKABLE_HITS) * HP_PER_BLOCKED_HIT;
            double size = Math.max(1, Math.max(move.radius() * 2, b.num("width", 0))) / 2;
            protect += blocked * Math.max(size, 1) * (GUARD_SECONDS / 2);
        }
        double cuts = b.num("melee_cut", 0) + b.num("projectile_cut", 0) + b.num("spell_cut", 0) + b.num("other_cut", 0);
        // A uniform aura protects against all four damage channels, using a reduction fraction.
        cuts += 4 * Math.clamp(b.num("damage_reduction", 0), 0, 1);
        protect += cuts * 100 * seconds / 10;
        // Estimate a Mana aura over its live duration and expected party size.
        if (b.num("mana_regen_bonus", 0) > 0) {
            protect += 5 * seconds * move.maxTargets()
                    * (b.num("mana_regen_bonus", 0) + .5 * b.num("mana_discount", 0));
        }
        int plates = b.integer("plates", 0);
        if (plates > 0) protect += plates * HP_PER_BLOCKED_HIT * (GUARD_SECONDS / 2);
        if (b.flag("swap_ally", false)) protect = Math.max(protect, 20) + HP_PER_BLOCKED_HIT * 2;
        if (b.flag("dodge", false))
            protect += HP_PER_BLOCKED_HIT * (b.integer("dodge_tier", 1) >= 2 ? 2.9 : 1.5);
        // Escapes and self-buffs (blinks, Iron Hide, Mist Veil) start from a small base; utility does the rest.
        return Math.max(protect, 20);
    }

    /** Transformations: what the form gives per point of Mana drain. */
    private static double transformValue(MoveDef move, Map<String, MoveDef> moves) {
        BehaviorDef b = move.behavior();
        double value = 1 + Math.max(0, b.num("melee_bonus", 1) - 1) + b.num("melee_damage", 0) / 20
                + (b.num("melee_cut", 0) + b.num("other_cut", 0)) / 2;
        if (b.flag("wings", false)) value += 0.3;
        if (b.flag("full", false) && move.form() != null) {
            long spells = moves.values().stream()
                    .filter(m -> m.behavior().flag("form_only", false) && !m.behavior().flag("item", false))
                    .filter(m -> move.form().equals(m.form()))
                    .count();
            value += 0.2 * spells;
        }
        return value;
    }

    private static double utility(MoveDef move) {
        BehaviorDef b = move.behavior();
        double slowTicks = Math.max(b.num("slow_ticks", 0), b.num("slow_players_ticks", 0));
        double utility = 0;
        // Estimate recent-health healing as a starter-sized hit over the 3-second history.
        if (b.integer("restore_ticks", 0) > 0) utility += 12 * .04;
        if (b.num("slow_fraction", 0) > 0) slowTicks = Math.max(slowTicks, b.integer("duration_ticks", 0));
        // Target effects use effect:ticks:amplifier. Count the longest slow once.
        for (String[] e : effects(b.text("effects", ""))) {
            double seconds = Double.parseDouble(e[1]) / 20;
            int level = Integer.parseInt(e[2]) + 1;
            switch (e[0]) {
                case "slowness" -> slowTicks = Math.max(slowTicks, Double.parseDouble(e[1]));
                case "poison", "wither" -> utility += 0.05 * seconds * level;
                case "nausea", "blindness", "weakness" -> utility += 0.1 * seconds;
                default -> { }
            }
        }
        for (String[] e : effects(b.text("self_effects", ""))) {
            double seconds = Double.parseDouble(e[1]) / 20;
            int level = Integer.parseInt(e[2]) + 1;
            switch (e[0]) {
                case "speed" -> utility += 0.03 * seconds * level;
                case "resistance" -> utility += 0.08 * seconds * level;
                case "invisibility" -> utility += 0.08 * seconds;
                default -> utility += 0.02 * seconds;
            }
        }

        double bindTicks = b.num("pin_ticks", 0);
        if (b.type().equals(KnownBehaviors.BIND) && b.flag("pin", true)) {
            bindTicks = Math.max(bindTicks, b.num("duration_ticks", 0));
        }
        utility += slowTicks / 20 * 0.1 + bindTicks / 20 * 0.3;
        utility += Math.max(b.num("burn_ticks", 0), 0) / 20 * 0.04;
        utility += Math.max(b.num("heal_hp", 0), 0) * 0.04;
        utility += Math.max(b.num("stun_ticks", 0), 0) / 20 * 0.25;
        if (b.integer("stigma_ticks", 0) > 0) utility += Stigma.BONUS;
        if (b.flag("armor_piercing", false)) utility += 0.1;
        if (b.flag("homing", false)) utility += 0.2;
        if (b.type().equals(KnownBehaviors.DASH) || b.type().equals(KnownBehaviors.BLINK)) utility += 0.2;
        if (b.flag("pierce", false)) utility += 0.1;
        utility += Math.min(0.2, b.num("knockback", 0) * 0.2);
        if (b.flag("reflect", false)) utility += 0.3;
        if (b.num("thorns", 0) > 0) utility += 0.2;
        if (b.flag("swap_ally", false)) utility += 0.2;
        if (b.flag("link_share", false)) utility += 0.2;
        if (b.flag("form_only", false)) utility -= 0.1;
        double selfDamage = b.num("self_damage", 0);
        if (selfDamage > 0) utility -= selfDamage / Math.max(move.damage(), 1);
        return utility;
    }

    /** Parses "effect:ticks:amplifier,..." and skips malformed entries. */
    private static java.util.List<String[]> effects(String list) {
        var out = new java.util.ArrayList<String[]>();
        for (String effect : list.split(",")) {
            String[] parts = effect.trim().split(":");
            if (parts.length != 3) continue;
            try {
                Double.parseDouble(parts[1]);
                Integer.parseInt(parts[2]);
                out.add(parts);
            } catch (NumberFormatException ignored) {
                // An invalid effect provides no utility.
            }
        }
        return out;
    }

    /** The cheapest move that enters {@code form} (the partial form, not the full one). */
    private static MoveDef formEntry(String form, Map<String, MoveDef> moves) {
        MoveDef best = null;
        for (MoveDef m : moves.values()) {
            if (!m.behavior().type().equals(KnownBehaviors.FORM) || !form.equals(m.form())) continue;
            if (best == null || m.cost() < best.cost()) best = m;
        }
        return best;
    }

    /** Holder items: one of the magic's own spells, which kept its power when it moved onto an item. */
    private static boolean schoolSpell(MoveDef move, SchoolDef school) {
        return school != null && school.itemsOnly() && move.behavior().flag("form_only", false)
                && (school.starterMoves().contains(move.id()) || school.poolMoves().contains(move.id()));
    }

    public static String tier(MoveDef move, SchoolDef school, ArsenalEntry item) {
        boolean starter = school != null && school.starterMoves().contains(move.id());
        String tier = starter ? "starter" : "pool";
        if (schoolSpell(move, school)) return tier;
        if (item != null) return "item_" + item.rarity().name().toLowerCase(Locale.ROOT);
        if (move.behavior().flag("form_only", false) || move.behavior().flag("full", false)) return "form";
        return school != null && school.lostMagic() ? "lost_" + tier : tier;
    }
}
