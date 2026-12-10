package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.SchoolDef;

import java.util.Locale;

/** Compares authored move definitions without any player stats or server gameplay multipliers. */
public final class PowerScore {
    private PowerScore() {}

    public static double score(MoveDef move) {
        double targets = Math.min(2.5, 1 + 0.15 * (Math.max(move.maxTargets(), 1) - 1));
        double range = 1 + Math.max(move.range(), move.radius()) / 40;
        double cooldown = Math.max(move.cooldownTicks() / 20.0, 0.5);
        // A zero-damage utility move needs a positive baseline for the multiplier to measure it.
        double damage = move.damage() == 0 ? 1 : move.damage();
        return damage * targets * range * (1 + utility(move.behavior())) / (Math.max(move.cost(), 1) * cooldown);
    }

    private static double utility(BehaviorDef behavior) {
        double slowTicks = Math.max(behavior.num("slow_ticks", 0), behavior.num("slow_players_ticks", 0));
        // Target effects use effect:ticks:amplifier. Count the longest slow once.
        for (String effect : behavior.text("effects", "").split(",")) {
            String[] parts = effect.trim().split(":");
            if (parts.length != 3 || !parts[0].equals("slowness")) continue;
            try {
                slowTicks = Math.max(slowTicks, Integer.parseInt(parts[1]));
            } catch (NumberFormatException ignored) {
                // An invalid effect duration provides no utility.
            }
        }

        double bindTicks = behavior.num("pin_ticks", 0);
        if (behavior.type().equals(KnownBehaviors.BIND) && behavior.flag("pin", true)) {
            bindTicks = Math.max(bindTicks, behavior.num("duration_ticks", 0));
        }
        double utility = slowTicks / 20 * 0.1 + bindTicks / 20 * 0.3;
        if (behavior.flag("homing", false)) utility += 0.2;
        if (behavior.type().equals(KnownBehaviors.DASH) || behavior.type().equals(KnownBehaviors.BLINK)) utility += 0.2;
        if (behavior.flag("form_only", false)) utility -= 0.1;
        // No separate stun duration, shield HP or heal HP is authored yet. Shield "hits" is a
        // hit count. It does not measure absorbed HP.
        return utility;
    }

    public static String tier(MoveDef move, SchoolDef school, ArsenalEntry item) {
        if (item != null) return "item_" + item.rarity().name().toLowerCase(Locale.ROOT);
        if (move.behavior().flag("form_only", false)) return "form";
        boolean starter = school != null && school.starterMoves().contains(move.id());
        String tier = starter ? "starter" : "pool";
        return school != null && school.lostMagic() ? "lost_" + tier : tier;
    }
}
