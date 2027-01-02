package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.LostDef;
import com.arcaneguilds.magic.kit.MagicRole;
import com.arcaneguilds.magic.kit.PowerConfig;
import com.arcaneguilds.magic.kit.PowerUpDef;
import com.arcaneguilds.magic.kit.SchoolDef;
import com.arcaneguilds.magic.kit.WeaponTuning;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.StatPower;
import com.arcaneguilds.magic.progress.StatWeights;
import com.arcaneguilds.magic.progress.Stats;
import com.arcaneguilds.magic.progress.StatsConfig;

import java.util.List;

/**
 * What one sparring bot brings to a duel besides its spells (power balance step B1). The numbers follow the live
 * rules: {@link Stats} for growth, {@link MagicRole} for role edges, {@link MageRank#prestigeDamage} for prestige and
 * {@code Power} for how damage and Defense combine. {@link SparringSim} used to give every bot the same 120 health and
 * no stats, which hid how far schools drift apart.
 *
 * @param damage     multiplier on spell damage dealt
 * @param taken      multiplier on all damage taken (Defense and the tank edge)
 * @param regen      Mana per tick
 * @param speed      movement multiplier
 * @param windup     wind-up multiplier (Focus)
 * @param strike     damage of one weapon swing or punch, 0 for none
 * @param strikeTicks ticks between swings
 * @param strikeReach blocks a swing reaches
 * @param strikeCost Mana a gun shot or thrown card costs, 0 for a melee swing
 * @param shot       true when the weapon shoots, so Magic Power counts instead of Strength
 * @param lost       Slayer rules (what it eats), or null
 * @param power      a power-up it turns on when hurt, or null
 * @param everyStat  true from the prestige where every stat fights ({@link Stats#everyStatFights})
 * @param strength   Strength multiplier, for the punches of a transformation
 * @param level      its mage level
 * @param extra      what its Speed, Defense and Health do for spells ({@link StatPower})
 * @param draws      souls, full forms or Celestial keys it can bring ({@link Allies})
 */
public record Fighter(String school, double health, double mana, double regen, double damage, double taken,
                      double speed, double windup, double strike, int strikeTicks, double strikeReach, int strikeCost,
                      boolean shot, LostDef lost, PowerUp power, Skill skill, boolean everyStat, double strength,
                      List<Allies.Draw> draws, int level, int prestige, MoveDef dodge, Extra extra) {

    /** What Speed, Defense and Health do for its spells: faster waits, longer shields, stronger heals. */
    public record Extra(double haste, double shield, double heal) {}

    /** A power-up as the duel sees it; {@code drain} is Mana a tick, and recovery stops while it is on. */
    public record PowerUp(double damage, double speed, double defensePierce, double start, double drain) {}

    /**
     * How well a player plays. These are estimates, not measurements: {@code react} is the chance to answer a big
     * spell in time, {@code aim} multiplies the chance to hit and {@code evade} the chance to be hit.
     */
    public enum Skill {
        NEW(.15, .85, 1.10), AVERAGE(.45, 1, 1), GOOD(.75, 1.12, .90), EXPERT(.95, 1.22, .82);

        public final double react, aim, evade;

        Skill(double react, double aim, double evade) {
            this.react = react;
            this.aim = aim;
            this.evade = evade;
        }
    }

    /**
     * Who is fighting: level, prestige, skill, armour Defense points, and whether weapons, eating and power-ups count.
     */
    public record Setup(int level, int prestige, Skill skill, int armour, boolean strikes, boolean eating,
                        boolean powerUps) {
        /** Same level, average skill, everything on. */
        public static Setup at(int level) {
            return new Setup(level, 0, Skill.AVERAGE, 0, true, true, true);
        }

        public Setup withPrestige(int p) { return new Setup(level, p, skill, armour, strikes, eating, powerUps); }
        public Setup withSkill(Skill s) { return new Setup(level, prestige, s, armour, strikes, eating, powerUps); }
        public Setup withArmour(int points) { return new Setup(level, prestige, skill, points, strikes, eating, powerUps); }
        public Setup spellsOnly() { return new Setup(level, prestige, skill, armour, false, false, false); }
    }

    /** Mana a second before stats, as in {@code CommonEvents.baseRegen}. */
    static final double BASE_REGEN = 6.0;
    /** A vanilla bare hand. */
    static final double FIST = 1.0;
    static final double FIST_REACH = 3.0;
    static final int FIST_TICKS = 12;
    static final double SECOND_ORIGIN = 1.25;

    public static Fighter of(SchoolDef school, Setup s, StatsConfig stats, PowerConfig power, WeaponTuning weapons,
                             Iterable<PowerUpDef> powerUps) {
        return of(school, school.statWeights(), s, stats, power, weapons, powerUps);
    }

    /** @param usual how this magic's points are placed for a normal player; {@code school} can carry a build of its own */
    static Fighter of(SchoolDef school, StatWeights usual, Setup s, StatsConfig stats, PowerConfig power,
                      WeaponTuning weapons, Iterable<PowerUpDef> powerUps) {
        MagicRole role = school.role();
        // From the given school, not the active catalog, so a test can duel changed schools.
        var points = Stats.allocateAuto(s.level(), school.statWeights(), stats);
        Stats.roleBase(role).forEach((stat, n) -> points.merge(stat, n, Integer::sum));
        double dial = FairFights.pvpDealt(school.id(), Stats.everyStatFights(s.prestige(), stats), s.level(), s.prestige());
        double origin = s.prestige() >= 1 ? SECOND_ORIGIN : 1;
        double even = StatPower.even(school.id(), usual, role, s.level(), s.prestige(), stats);
        double haste = StatPower.haste(points.get(Stat.SPEED), school.id());
        double damage = StatPower.spell(points::get, 0, school.id(), stats) * even
                * (role == MagicRole.ATTACKER ? MagicRole.ATTACK_BONUS : 1) * MageRank.prestigeDamage(s.prestige()) * dial;
        double taken = (1 - Stats.defenseReduction(points.get(Stat.DEFENSE) + s.armour(), stats))
                * (role == MagicRole.TANK ? MagicRole.TANK_TAKEN : 1)
                * FairFights.pvpTaken(school.id(), role, Stats.everyStatFights(s.prestige(), stats), s.level(), s.prestige());
        double regen = BASE_REGEN / 20 * Stats.regenMultiplier(points.get(Stat.FOCUS), stats) * origin
                * (role == MagicRole.SUPPORT ? MagicRole.SUPPORT_REGEN : 1);
        double speed = 1 + Stats.speedBonus(points.get(Stat.SPEED), stats)
                + (role == MagicRole.SPEED ? MagicRole.SPEED_BONUS : 0);

        double strike = 0, reach = FIST_REACH;
        int ticks = FIST_TICKS, cost = 0;
        boolean shot = false, armed = false;
        if (s.strikes()) {
            double strength = Stats.strengthMultiplier(points.get(Stat.STRENGTH), stats) * dial;
            // Prestige and the attacker edge only count for spells, not for gun shots.
            double shotPower = StatPower.spell(points::get, 0, school.id(), stats) * even * dial;
            strike = (FIST + power.fistBonusVsPlayers()) * strength;
            // The strongest common weapon this magic can draw, if it uses weapons at all.
            for (var entry : school.arsenal()) {
                if (entry.weapon() == null) continue;
                var w = weapons.kinds().get(entry.weapon().kind());
                if (w == null) continue;
                boolean shoots = entry.weapon().kind().ranged();
                double hit = w.damage() * (shoots ? shotPower : strength * comboAverage(w));
                // Any weapon beats bare hands: a card thrown from 16 blocks is worth more than a slightly quicker punch.
                if (armed && hit / w.cooldown() <= strike / ticks) continue;
                armed = true;
                strike = hit;
                ticks = w.cooldown();
                reach = w.reach();
                cost = w.mana();
                shot = shoots;
            }
        }

        PowerUp up = null;
        if (s.powerUps()) for (PowerUpDef def : powerUps) {
            if (!def.locked().isEmpty() || !def.matches(school.id())) continue;
            if (s.prestige() < Math.max(1, def.unlock().prestige())) continue;
            var m = def.mods();
            if (up != null && up.damage() >= m.damage()) continue;
            up = new PowerUp(m.damage(), m.speed(), m.defensePierce(), def.startCost(), def.drainPerSec() / 20.0);
        }
        return new Fighter(school.id(),
                Stats.maxHealth(points::get, s.prestige(), power, stats),
                Stats.maxMana(true, points.get(Stat.ETHERNANO), power, stats) * origin,
                regen, damage, taken, speed, (1 - Stats.windupReduction(points.get(Stat.FOCUS), stats)) / haste,
                strike, ticks, reach, cost, shot,
                s.eating() && school.lost() != null && school.lost().slayer() ? school.lost() : null,
                up, s.skill(), Stats.everyStatFights(s.prestige(), stats),
                Stats.strengthMultiplier(points.get(Stat.STRENGTH), stats) * dial, List.of(), s.level(), s.prestige(), null,
                new Extra(haste, StatPower.shield(points.get(Stat.DEFENSE)), StatPower.heal(points.get(Stat.HEALTH))));
    }

    Fighter withDraws(List<Allies.Draw> all) {
        return new Fighter(school, health, mana, regen, damage, taken, speed, windup, strike, strikeTicks, strikeReach,
                strikeCost, shot, lost, power, skill, everyStat, strength, all, level, prestige, dodge, extra);
    }

    /** {@code spell} is what the dodge key casts, on top of the four spells in the loadout; null for none. */
    Fighter withDodge(MoveDef spell) {
        return new Fighter(school, health, mana, regen, damage, taken, speed, windup, strike, strikeTicks, strikeReach,
                strikeCost, shot, lost, power, skill, everyStat, strength, draws, level, prestige, spell, extra);
    }

    /** The last hit of a combo is stronger; this spreads it over the whole combo. */
    private static double comboAverage(WeaponTuning.Attack w) {
        return w.combo() > 0 ? (w.combo() - 1 + w.lastMultiplier()) / w.combo() : 1;
    }

    /** True when this fighter's body eats a spell of {@code element} cast by {@code from} (SlayerPassives.immune). */
    boolean eats(String element, Fighter from, boolean anyPowered) {
        return lost != null && lost.elements().contains(element) && !lost.notFrom().contains(from.school)
                && !(from.lost != null && anyPowered);
    }
}
