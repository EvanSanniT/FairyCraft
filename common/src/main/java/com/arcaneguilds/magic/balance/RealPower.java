package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.kit.MagicRole;
import com.arcaneguilds.magic.kit.PowerConfig;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.StatPower;
import com.arcaneguilds.magic.progress.Stats;
import com.arcaneguilds.magic.progress.StatsConfig;

import java.util.Map;

/**
 * How strong a mage really is against another player (power balance step B5). Prestige sends a mage back to Level 1, so a
 * Prestige I badge can belong to someone far weaker than a Level 100 mage. This looks at what decides a fight instead:
 * damage dealt, health and damage taken.
 */
public record RealPower(double magic, double haste, double melee, double health, double taken) {
    /** From this ratio up, the stronger player gets no XP and no recorded win for beating the weaker one. */
    public static final double FAR = 1.6;
    private static final double NEAR = 1.2;

    /** @param armour Defense points from gear */
    public static RealPower of(Map<Stat, Integer> points, int prestige, MagicRole role, String school, int armour,
                               PowerConfig power, StatsConfig cfg) {
        return new RealPower(
                StatPower.spell(s -> points.getOrDefault(s, 0), 0, school, cfg) * MageRank.prestigeDamage(prestige)
                        * (role == MagicRole.ATTACKER ? MagicRole.ATTACK_BONUS : 1),
                StatPower.haste(points.getOrDefault(Stat.SPEED, 0), school),
                Stats.strengthMultiplier(points.getOrDefault(Stat.STRENGTH, 0), cfg),
                Stats.maxHealth(s -> points.getOrDefault(s, 0), prestige, power, cfg),
                (1 - Stats.defenseReduction(Stats.pointsWithGear(points.getOrDefault(Stat.DEFENSE, 0), armour), cfg))
                        * (role == MagicRole.TANK ? MagicRole.TANK_TAKEN : 1));
    }

    /** The one number players see; a new mage has roughly 120. */
    public int score() {
        return (int) Math.round(100 * Math.sqrt(magic * haste * health / 100 / taken));
    }

    /** True when this mage is so much stronger than {@code other} that beating them proves nothing. */
    public boolean farAbove(RealPower other) {
        return score() >= other.score() * FAR;
    }

    /** How {@code other} looks to this mage, for the duel challenge. */
    public String compare(RealPower other) {
        double r = other.score() / (double) score();
        if (r >= FAR) return "far stronger than you";
        if (r >= NEAR) return "stronger than you";
        if (r > 1 / NEAR) return "about as strong as you";
        if (r > 1 / FAR) return "weaker than you";
        return "far weaker than you";
    }

    /**
     * What to multiply a hit by so that it takes the same share of the victim's health as it would between two mages
     * with the {@code even} builds of the same schools. Used in fair duels.
     */
    public static double evenHit(RealPower attacker, RealPower attackerEven, RealPower victim, RealPower victimEven,
                                 boolean melee) {
        double dealt = melee ? attackerEven.melee / attacker.melee : attackerEven.magic / attacker.magic;
        return dealt * (victimEven.taken / victim.taken) * (victim.health / victimEven.health);
    }
}
