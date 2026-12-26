package com.arcaneguilds.magic.progress;

import com.arcaneguilds.magic.kit.MagicRole;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * What each stat does for a mage's spells (Evan, Dec 26: "when you increase your stats it should affect your magic").
 * Every stat helps every magic, and each magic has one main stat that helps it more: the faster a High Speed mage is,
 * the faster they cast. Nothing here has an upper limit, because growth never ends.
 *
 * <p>In fights between players {@link #even} takes the usual build's gain back out, so two mages who grew the usual way
 * meet exactly as strong as before; what a player's own choice of points adds stays.
 */
public final class StatPower {
    /** Spell damage a point of the main stat adds on top of what it gives every magic. */
    static final double MAIN_STRENGTH = .003, MAIN_FOCUS = .003, MAIN_MANA = .004, MAIN_DEFENSE = .002, MAIN_HEALTH = .002;
    /** How much faster spells come round for each point of Speed, and with Speed as the main stat. */
    public static final double WAIT = .001, MAIN_WAIT = .002;
    /** How much longer walls and shields stand per point of Defense, and how much more spells heal per point of Health. */
    public static final double SHIELD = .004, HEAL = .003;

    /**
     * What faster waits are worth in a duel, as a share of the same gain in damage: Mana doesn't come any faster, so less
     * than all of it, and more once Second Origin (Prestige I) brings Mana to spend.
     */
    private static final double HASTE_WORTH = .4, HASTE_WORTH_PRESTIGE = .47;

    private static final Map<String, Stat> MAIN = Map.ofEntries(
            Map.entry("high_speed", Stat.SPEED), Map.entry("lightning", Stat.SPEED), Map.entry("wind", Stat.SPEED),
            Map.entry("teleport", Stat.SPEED), Map.entry("animal_soul", Stat.SPEED),
            Map.entry("shadow_dragon_slayer", Stat.SPEED),
            Map.entry("sword_magic", Stat.STRENGTH), Map.entry("gravity_sword", Stat.STRENGTH),
            Map.entry("demon", Stat.STRENGTH), Map.entry("lightning_god_slayer", Stat.STRENGTH),
            Map.entry("beast", Stat.DEFENSE), Map.entry("earth", Stat.DEFENSE),
            Map.entry("titan", Stat.HEALTH), Map.entry("iron_dragon_slayer", Stat.HEALTH),
            Map.entry("arc_of_time", Stat.ETHERNANO), Map.entry("celestial_spirit", Stat.ETHERNANO),
            Map.entry("card_magic", Stat.ETHERNANO), Map.entry("sensory_link", Stat.ETHERNANO),
            Map.entry("solid_script", Stat.ETHERNANO), Map.entry("sky_dragon_slayer", Stat.ETHERNANO),
            Map.entry("sky_god_slayer", Stat.ETHERNANO),
            Map.entry("edolas_staves", Stat.FOCUS), Map.entry("script_magic", Stat.FOCUS));

    private StatPower() {}

    /** The stat that helps this magic most; Magic Power unless it has one of its own. */
    public static Stat main(String school) {
        return school == null ? Stat.MAGIC_POWER
                : MAIN.getOrDefault(school.substring(school.indexOf(':') + 1), Stat.MAGIC_POWER);
    }

    /** Spell damage one point of {@code stat} adds for this magic. */
    public static double perPoint(Stat stat, String school, StatsConfig cfg) {
        StatsConfig c = cfg == null ? StatsConfig.DEFAULT : cfg;
        boolean main = main(school) == stat;
        return switch (stat) {
            case MAGIC_POWER -> c.magicPowerPerPoint();
            case STRENGTH -> c.strengthSpellPerPoint() + (main ? MAIN_STRENGTH : 0);
            case FOCUS -> c.focusSpellPerPoint() + (main ? MAIN_FOCUS : 0);
            case ETHERNANO -> main ? MAIN_MANA : 0;
            case DEFENSE -> main ? MAIN_DEFENSE : 0;
            case HEALTH -> main ? MAIN_HEALTH : 0;
            case SPEED -> 0;   // Speed makes spells come faster instead
        };
    }

    /** Spell damage multiplier from all of a mage's points; {@code gear} is Magic Power worn. */
    public static float spell(ToIntFunction<Stat> points, int gear, String school, StatsConfig cfg) {
        double more = 0;
        for (Stat s : Stat.values()) {
            int n = Math.max(0, points.applyAsInt(s));
            more += (s == Stat.MAGIC_POWER ? Stats.pointsWithGear(n, gear) : n) * perPoint(s, school, cfg);
        }
        return (float) (1 + more);
    }

    /** Waits and cast times are divided by this. */
    public static double haste(int speed, String school) {
        return 1 + Math.max(0, speed) * (main(school) == Stat.SPEED ? MAIN_WAIT : WAIT);
    }

    public static double shield(int defense) {
        return 1 + Math.max(0, defense) * SHIELD;
    }

    public static double heal(int health) {
        return 1 + Math.max(0, health) * HEAL;
    }

    /** What a spell deals to another player, times this, is what the usual build dealt before every stat helped. */
    public static double even(String school, StatWeights weights, MagicRole role, int level, int prestige, StatsConfig cfg) {
        var usual = Stats.allocateAuto(level, weights, cfg);
        Stats.roleBase(role).forEach((stat, n) -> usual.merge(stat, n, Integer::sum));
        return even(usual, school, prestige, cfg);
    }

    private static double even(EnumMap<Stat, Integer> usual, String school, int prestige, StatsConfig cfg) {
        return Stats.spellMultiplier(usual::get, 0, prestige, cfg)
                / (spell(usual::get, 0, school, cfg) * Math.pow(haste(usual.get(Stat.SPEED), school),
                prestige > 0 ? HASTE_WORTH_PRESTIGE : HASTE_WORTH));
    }

    /** What the stat does for this magic's spells at {@code points}, for example "spells +30 %, waits -9 %". */
    public static String describe(Stat stat, int points, String school, StatsConfig cfg) {
        int n = Math.max(0, points);
        String text = switch (stat) {
            case SPEED -> "spell waits and cast times -" + Stats.pct((1 - 1 / haste(n, school)) * 100) + " %";
            case DEFENSE -> "shields and walls last +" + Stats.pct((shield(n) - 1) * 100) + " %";
            case HEALTH -> "healing spells +" + Stats.pct((heal(n) - 1) * 100) + " %";
            default -> "";
        };
        double each = perPoint(stat, school, cfg);
        if (each > 0) text += (text.isEmpty() ? "" : ", ") + "spells +" + Stats.pct(n * each * 100) + " %";
        return text;
    }

    /** What one more point gives this magic's spells, or "" when it gives them nothing. */
    public static String next(Stat stat, int points, String school, StatsConfig cfg) {
        double each = perPoint(stat, school, cfg);
        String text = each > 0 ? "+" + Stats.pct(each * 100) + " % spell damage" : "";
        String own = switch (stat) {
            case SPEED -> "spells come round " + Stats.pct((haste(points + 1, school) / haste(points, school) - 1) * 100)
                    + " % faster";
            case DEFENSE -> "shields and walls last " + Stats.pct(SHIELD * 100) + " % longer";
            case HEALTH -> "+" + Stats.pct(HEAL * 100) + " % healing";
            case ETHERNANO -> "more Mana to cast with";
            default -> "";
        };
        return text.isEmpty() ? own : own.isEmpty() ? text : text + ", " + own;
    }
}
