package com.arcaneguilds.magic.progress;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.PowerConfig;
import com.arcaneguilds.magic.kit.SchoolDef;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * Seven-stat allocation, pure scaling calculations, tooltip descriptions, and server sync helpers
 * for Step 2.4.
 */
public final class Stats {
    private Stats() {}

    private static volatile ToIntFunction<Player> clientSpeedPoints = p -> 0;

    public static void setClientSpeedProvider(ToIntFunction<Player> provider) {
        clientSpeedPoints = provider == null ? p -> 0 : provider;
    }

    /** True for chosen/trial mages (vanilla health hearts are skipped while armor and absorption stay). */
    public static boolean hideVanillaHearts(boolean hasChosenMagic) {
        return hasChosenMagic;
    }

    public static StatsConfig config() {
        return MagicKits.stats();
    }

    public static StatWeights weightsFor(School school) {
        return school == null ? StatWeights.BALANCED : weightsFor(school.id);
    }

    public static StatWeights weightsFor(String schoolId) {
        if (schoolId == null || schoolId.isBlank()) return StatWeights.BALANCED;
        SchoolDef def = MagicKits.active().schools().get(schoolId);
        return def != null && def.statWeights() != null ? def.statWeights() : StatWeights.BALANCED;
    }

    /**
     * Step 2.17: points every mage starts with at Level 1, spread by the school's weights, so a magic's
     * strengths show from the first minute (Evan, Dec 10: "speed magic characters should have naturally
     * high speed stats").
     */
    public static final int BASE_POINTS = 80;
    private static volatile int basePointsOverride = -1;

    /**
     * GameTest hook: older gametests measure exact damage, mana and HP from a bare mage, so they run with
     * no Level 1 base points. Pass -1 to go back to {@link #BASE_POINTS}. Never called by game code.
     */
    public static void overrideBasePointsForTests(int points) {
        basePointsOverride = points;
    }

    /** The Level 1 base points in effect ({@link #BASE_POINTS} unless a gametest overrides it). */
    public static int basePoints() {
        int o = basePointsOverride;
        return o >= 0 ? o : BASE_POINTS;
    }
    /** Step 2.17: each rank above D gives this many more points per level (D 4, C 6, B 8, A 10, S 12). */
    public static final int RANK_POINT_STEP = 2;

    /** Points gained on reaching {@code level}: the rank-D rate plus {@link #RANK_POINT_STEP} per rank above D. */
    public static int pointsAtLevel(int level, StatsConfig cfg) {
        StatsConfig c = cfg == null ? StatsConfig.DEFAULT : cfg;
        return c.pointsPerLevel() + RANK_POINT_STEP * MageRank.forLevel(level).ordinal();
    }

    /** Points earned going from {@code fromLevel} up to {@code toLevel} (0 when not higher). */
    public static int pointsBetween(int fromLevel, int toLevel, StatsConfig cfg) {
        int sum = 0;
        for (int lv = Math.max(1, fromLevel) + 1; lv <= toLevel; lv++) sum += pointsAtLevel(lv, cfg);
        return sum;
    }

    /** All points a mage holds at {@code level}: the Level 1 base plus every level's gain. */
    public static int totalPoints(int level, StatsConfig cfg) {
        return basePoints() + pointsBetween(1, level, cfg);
    }

    /**
     * Step 2.17 (Evan's pick 2): each role starts with its own 40 extra points at Level 1 on top of the school's
     * 80, so roles feel distinct from the first minute (tanks clearly tougher, speed mages clearly faster).
     */
    public static final int ROLE_BASE_POINTS = 40;

    /** The role's Level 1 extra points (empty for no role); scaled down with {@link #basePoints()} in gametests. */
    public static EnumMap<Stat, Integer> roleBase(com.arcaneguilds.magic.kit.MagicRole role) {
        EnumMap<Stat, Integer> out = new EnumMap<>(Stat.class);
        if (role == null) return out;
        switch (role) {
            case ATTACKER -> { out.put(Stat.MAGIC_POWER, 30); out.put(Stat.STRENGTH, 10); }
            case TANK -> { out.put(Stat.DEFENSE, 25); out.put(Stat.HEALTH, 15); } // Evan, Dec 11: strong defense
            case SPEED -> { out.put(Stat.SPEED, 30); out.put(Stat.FOCUS, 10); }
            case CONTROL -> { out.put(Stat.FOCUS, 30); out.put(Stat.ETHERNANO, 10); }
            case SUPPORT -> { out.put(Stat.ETHERNANO, 30); out.put(Stat.FOCUS, 10); }
            default -> {}
        }
        int base = basePoints();
        if (base != BASE_POINTS) out.replaceAll((k, v) -> (int) Math.round(v * (double) base / BASE_POINTS));
        return out;
    }

    /** Automatic stats for a mage of this school: the school-weighted points plus its role's Level 1 extra. */
    public static EnumMap<Stat, Integer> allocateFor(int level, String schoolId, StatsConfig cfg) {
        EnumMap<Stat, Integer> result = allocateAuto(level, weightsFor(schoolId), cfg);
        roleBase(com.arcaneguilds.magic.MagicKits.role(schoolId)).forEach((k, v) -> result.merge(k, v, Integer::sum));
        return result;
    }

    public static EnumMap<Stat, Integer> allocateFor(int level, School school, StatsConfig cfg) {
        return school == null ? allocateAuto(level, StatWeights.BALANCED, cfg) : allocateFor(level, school.id, cfg);
    }

    /**
     * Distributes {@link #totalPoints} deterministically across the seven
     * stats according to {@code weights}, carrying fractional remainders step by step so rounding
     * is fair and monotonically non-decreasing with level.
     */
    public static EnumMap<Stat, Integer> allocateAuto(int level, StatWeights weights, StatsConfig cfg) {
        EnumMap<Stat, Integer> result = new EnumMap<>(Stat.class);
        Stat[] all = Stat.values();
        for (Stat s : all) result.put(s, 0);
        int totalPoints = totalPoints(Math.max(1, level), cfg);
        if (totalPoints <= 0) return result;
        double[] norm = (weights == null ? StatWeights.BALANCED : weights).normalized();
        int[] counts = new int[all.length];
        double[] carry = new double[all.length];
        for (int p = 0; p < totalPoints; p++) {
            int best = 0;
            double bestCarry = -Double.MAX_VALUE;
            for (int i = 0; i < all.length; i++) {
                carry[i] += norm[i];
                if (carry[i] > bestCarry + 1e-12
                        || (Math.abs(carry[i] - bestCarry) <= 1e-12 && norm[i] > norm[best] + 1e-12)) {
                    best = i;
                    bestCarry = carry[i];
                }
            }
            counts[best]++;
            carry[best] -= 1.0;
        }
        for (int i = 0; i < all.length; i++) result.put(all[i], counts[i]);
        return result;
    }

    /** Fist and form melee multiplier ({@code 1 + pts * 0.01}). */
    public static float strengthMultiplier(int strengthPts, StatsConfig cfg) {
        StatsConfig c = cfg == null ? StatsConfig.DEFAULT : cfg;
        return 1.0f + Math.max(0, strengthPts) * (float) c.strengthPerPoint();
    }

    public static float strengthMultiplier(ServerPlayer player) {
        if (player == null) return 1.0f;
        MagicData d = dataOf(player);
        return d != null && d.hasChosen() ? strengthMultiplier(pointsWithGear(d.stat(Stat.STRENGTH), Armour.strength(player)), config()) : 1.0f;
    }

    /** Total max HP for a chosen mage ({@code min(400, base + healthPts * 1)}), or 20 for non-mages. */
    public static double maxHealth(boolean chosen, int healthPts, PowerConfig power, StatsConfig cfg) {
        if (!chosen) return 20.0;
        PowerConfig p = power == null ? PowerConfig.DEFAULT : power;
        StatsConfig c = cfg == null ? StatsConfig.DEFAULT : cfg;
        return Math.min(c.healthTotalCap(), p.mageMaxHealth() + Math.max(0, healthPts) * c.healthPerPoint());
    }

    public static double maxHealth(MagicData d, PowerConfig power, StatsConfig cfg) {
        return d != null && d.hasChosen() ? maxHealth(d::stat, d.prestige(), power, cfg) : 20.0;
    }

    /**
     * True once every stat also helps a mage hit or last (Evan, Dec 22): from the prestige where players place their own
     * points, Mana and Speed add a little health, and health has no cap (what stats do for spells counts from Level 1, see
     * {@link StatPower}).
     * Without it, Health, Defense and Magic Power won 99% of even bot duels. Below that prestige nothing changes,
     * because the schools' PvP dials are tuned for the plain stats.
     */
    public static boolean everyStatFights(int prestige, StatsConfig cfg) {
        return prestige >= (cfg == null ? StatsConfig.DEFAULT : cfg).manualPrestige();
    }

    /** A chosen mage's total health from all of their points. It can pass {@link #GAME_HEALTH_CAP}. */
    public static double maxHealth(ToIntFunction<Stat> points, int prestige, PowerConfig power, StatsConfig cfg) {
        if (!everyStatFights(prestige, cfg)) return maxHealth(true, points.applyAsInt(Stat.HEALTH), power, cfg);
        PowerConfig p = power == null ? PowerConfig.DEFAULT : power;
        StatsConfig c = cfg == null ? StatsConfig.DEFAULT : cfg;
        return p.mageMaxHealth() + Math.max(0, points.applyAsInt(Stat.HEALTH)) * c.healthPerPoint()
                + Math.max(0, points.applyAsInt(Stat.ETHERNANO)) * c.ethernanoHealthPerPoint()
                + Math.max(0, points.applyAsInt(Stat.SPEED)) * c.speedHealthPerPoint();
    }

    /** The most health Minecraft lets anything have. */
    public static final double GAME_HEALTH_CAP = 1024;

    /**
     * How many points of {@link #maxHealth} each point of the player's Minecraft health stands for: 1 up to the game's
     * cap, more past it. Damage taken is divided by it, so health keeps growing for as long as the points do.
     */
    public static double healthScale(MagicData d) {
        return d == null || !d.hasChosen() ? 1 : Math.max(1, maxHealth(d, Power.config(), config()) / GAME_HEALTH_CAP);
    }

    /**
     * What a mage's points gave their spells before every stat powered magic (Evan, Dec 26). Spells use
     * {@link StatPower#spell} now; {@link StatPower#even} still needs this to keep fights between players as they were.
     */
    public static float spellMultiplier(ToIntFunction<Stat> points, int gear, int prestige, StatsConfig cfg) {
        float power = magicPowerMultiplier(pointsWithGear(points.applyAsInt(Stat.MAGIC_POWER), gear), cfg);
        if (!everyStatFights(prestige, cfg)) return power;
        StatsConfig c = cfg == null ? StatsConfig.DEFAULT : cfg;
        return power + (float) (Math.max(0, points.applyAsInt(Stat.FOCUS)) * c.focusSpellPerPoint()
                + Math.max(0, points.applyAsInt(Stat.STRENGTH)) * c.strengthSpellPerPoint());
    }

    /**
     * Defense damage-taken reduction in {@code [0, 0.60]}: linear {@code -0.3%/pt} up to 100
     * points ({@code 30%}), then C1-smooth hyperbolic diminishing returns toward the {@code 60%} cap.
     */
    public static double defenseReduction(int defensePts, StatsConfig cfg) {
        StatsConfig c = cfg == null ? StatsConfig.DEFAULT : cfg;
        int p = Math.max(0, defensePts);
        double per = c.defensePerPoint();
        double cap = c.defenseMaxReduction();
        if (p == 0 || per <= 0.0 || cap <= 0.0) return 0.0;
        int soft = c.defenseSoftCapPoints();
        double baseAtSoft = soft * per;
        if (p <= soft || baseAtSoft >= cap) return Math.min(cap, p * per);
        double headroom = cap - baseAtSoft;
        double k = headroom / per;
        double excess = p - soft;
        return Math.min(cap, baseAtSoft + headroom * (excess / (excess + k)));
    }

    public static double defenseReduction(ServerPlayer player) {
        if (player == null) return 0.0;
        MagicData d = dataOf(player);
        return defenseReduction(pointsWithGear(d != null && d.hasChosen() ? d.stat(Stat.DEFENSE) : 0,
                Armour.totals(player).defense()), config());
    }

    public static int pointsWithGear(int points, int bonus) {
        return Math.clamp((long) points + bonus, 0, Integer.MAX_VALUE);
    }

    /** Max Ethernano: {@code min(400, power.maxMana + ethernanoPts * 1)} for chosen mages. */
    public static float maxMana(boolean chosen, int ethPts, PowerConfig power, StatsConfig cfg) {
        PowerConfig p = power == null ? PowerConfig.DEFAULT : power;
        if (!chosen) return p.maxMana();
        StatsConfig c = cfg == null ? StatsConfig.DEFAULT : cfg;
        return Math.min(c.ethernanoTotalCap(), p.maxMana() + Math.max(0, ethPts) * c.ethernanoPerPoint());
    }

    public static float maxMana(MagicData d, PowerConfig power, StatsConfig cfg) {
        if (d == null) return power == null ? 100 : power.maxMana();
        float base = maxMana(d.hasChosen(), d.stat(Stat.ETHERNANO), power, cfg);
        // Step 4.8: a released Second Origin (Prestige I+) adds 25%, on top of the Ethernano cap.
        return com.arcaneguilds.magic.SecondOrigin.open(d) ? base * com.arcaneguilds.magic.SecondOrigin.MANA_MULT : base;
    }

    /** Spell damage multiplier from Magic Power ({@code 1 + pts * magic_power_per_point}, 0.6% in 2.17). */
    public static float magicPowerMultiplier(int magicPowerPts, StatsConfig cfg) {
        StatsConfig c = cfg == null ? StatsConfig.DEFAULT : cfg;
        return 1.0f + Math.max(0, magicPowerPts) * (float) c.magicPowerPerPoint();
    }

    public static float magicPowerMultiplier(ServerPlayer player) {
        if (player == null) return 1.0f;
        MagicData d = dataOf(player);
        return d != null && d.hasChosen() ? StatPower.spell(d::stat, Armour.magicPower(player), d.schoolId(), config())
                * com.arcaneguilds.law.Law.masterBoost(player) : 1.0f;
    }

    /** Ethernano recovery rate multiplier from Focus ({@code 1 + pts * 0.01}). */
    public static float regenMultiplier(int focusPts, StatsConfig cfg) {
        StatsConfig c = cfg == null ? StatsConfig.DEFAULT : cfg;
        return 1.0f + Math.max(0, focusPts) * (float) c.focusRegenPerPoint();
    }

    public static float regenMultiplier(MagicData d) {
        if (d == null || !d.hasChosen()) return 1.0f;
        float role = com.arcaneguilds.magic.MagicKits.role(d) == com.arcaneguilds.magic.kit.MagicRole.SUPPORT
                ? com.arcaneguilds.magic.kit.MagicRole.SUPPORT_REGEN : 1.0f;
        float origin = com.arcaneguilds.magic.SecondOrigin.open(d) ? com.arcaneguilds.magic.SecondOrigin.REGEN_MULT : 1f;
        return regenMultiplier(d.stat(Stat.FOCUS), config()) * role * origin;
    }

    /** Cast wind-up reduction ratio in {@code [0, 0.30]} from Focus ({@code -0.3%/pt}). */
    public static double windupReduction(int focusPts, StatsConfig cfg) {
        StatsConfig c = cfg == null ? StatsConfig.DEFAULT : cfg;
        return Math.min(c.focusWindupMaxReduction(), Math.max(0, focusPts) * c.focusWindupPerPoint());
    }

    public static int windupTicks(int baseTicks, int focusPts, StatsConfig cfg) {
        if (baseTicks <= 0) return 0;
        return Math.max(1, (int) Math.round(baseTicks * (1.0 - windupReduction(focusPts, cfg))));
    }

    /** The same with Speed, which makes casts quicker for every magic ({@link StatPower#haste}). */
    public static int windupTicks(int baseTicks, int focusPts, int speedPts, String school, StatsConfig cfg) {
        if (baseTicks <= 0) return 0;
        return Math.max(1, (int) Math.round(baseTicks * (1.0 - windupReduction(focusPts, cfg))
                / StatPower.haste(speedPts, school)));
    }

    public static int windupTicks(MagicData d, MoveDef m) {
        if (m == null) return 0;
        int base = m.windupTicks();
        if (d == null || !d.hasChosen()) return base;
        return windupTicks(base, d.stat(Stat.FOCUS), d.stat(Stat.SPEED), d.schoolId(), config());
    }

    /** Movement speed bonus ratio in {@code [0, 0.25]} from Speed ({@code +0.2%/pt}). */
    public static double speedBonus(int speedPts, StatsConfig cfg) {
        StatsConfig c = cfg == null ? StatsConfig.DEFAULT : cfg;
        return Math.min(c.speedMaxBonus(), Math.max(0, speedPts) * c.speedPerPoint());
    }

    public static double speedBonus(ServerPlayer player) {
        if (player == null) return 0.0;
        MagicData d = dataOf(player);
        return d != null && d.hasChosen() ? speedBonus(d.stat(Stat.SPEED), config()) : 0.0;
    }

    /**
     * Hook for Brad's dodge work: movement/dodge speed multiplier ({@code 1.0 .. 1 + speed_max_bonus}, up to 1.40 in 2.17). Works both
     * server-side (via {@link PlayerStore}) and client-side (via registered client state provider).
     */
    public static double speed(Player player) {
        if (player instanceof ServerPlayer sp) return 1.0 + speedBonus(sp) + Armour.speedBonus(sp);
        if (player != null && player.level().isClientSide) {
            return 1.0 + speedBonus(clientSpeedPoints.applyAsInt(player), config());
        }
        return 1.0;
    }

    /**
     * Recomputes automatic stat allocation if the player has not switched to manual Prestige III
     * allocation, syncs attributes (HP & Speed), and updates clients if requested.
     */
    public static void recompute(ServerPlayer player) {
        if (player == null) return;
        MagicData d = PlayerStore.INSTANCE.magic(player);
        StatsConfig cfg = config();
        if (d.hasChosen() && !d.isManualStats() && d.prestige() >= cfg.manualPrestige()) {
            // Evan (Dec 21): a Prestige III+ mage who got there without the K-menu prestige (op commands, an older
            // save) never switched to placing points, so the Character tab had nothing to spend. Start them from the
            // Level 1 spread and hand back every level's points, the same total a real Prestige III run has.
            int level = d.level(), prestige = d.prestige();
            long xp = d.xp();
            d.setProgress(1, 0L, prestige);
            d.recomputeAutoStats(cfg);
            d.setProgress(level, xp, prestige);
            d.setManualStats(true, pointsBetween(1, level, cfg));
        } else if (d.hasChosen() && !d.isManualStats()) {
            d.recomputeAutoStats(cfg);
        } else if (!d.hasChosen() && !d.isManualStats()) {
            d.clearStats();
        }
        d.clampMana();
    }

    public static void recomputeAll(MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) recompute(p);
    }

    /** Evan (Dec 18): from Prestige III a player spends their own points, one at a time, from the K menu. */
    public static boolean spend(ServerPlayer player, Stat stat) {
        if (player == null || stat == null) return false;
        MagicData d = PlayerStore.INSTANCE.magic(player);
        if (!d.isManualStats() || d.unspentPoints() <= 0) return false;
        d.setStat(stat, d.stat(stat) + 1);
        d.setManualStats(true, d.unspentPoints() - 1);
        Power.syncAttributes(player);
        ModNetwork.sync(player);
        return true;
    }

    /** Op / test helper: assigns an exact point value cleanly and preserves it during combat XP gains. */
    public static void setStat(ServerPlayer player, Stat stat, int points) {
        if (player == null || stat == null) return;
        MagicData d = PlayerStore.INSTANCE.magic(player);
        d.setStat(stat, Math.max(0, points));
        d.setManualStats(true, d.unspentPoints());
        d.clampMana();
        Power.syncAttributes(player);
        ModNetwork.sync(player);
    }

    /** Human-readable effect description for HUD & Character tab hover tooltips. */
    public static String describe(Stat stat, int points) {
        return describe(stat, points, config(), Power.config());
    }

    /** The same, with what the stat also gives from Prestige III ({@link #everyStatFights}). */
    public static String describe(Stat stat, int points, int prestige) {
        return describe(stat, points, prestige, config(), Power.config());
    }

    /**
     * The same with what the stat does for this magic's spells ({@link StatPower}), and on a second line what the next
     * point gives them.
     */
    public static String describe(Stat stat, int points, int prestige, String school) {
        if (stat == null) return "";
        StatsConfig cfg = config();
        String text = stat == Stat.FOCUS || stat == Stat.STRENGTH || stat == Stat.MAGIC_POWER
                ? describe(stat, points, cfg, Power.config()) : describe(stat, points, prestige, cfg, Power.config());
        String spells = stat == Stat.MAGIC_POWER ? "" : StatPower.describe(stat, points, school, cfg);
        return text + (spells.isEmpty() ? "" : ", " + spells)
                + (StatPower.main(school) == stat ? " (your magic's main stat)" : "");
    }

    public static String describe(Stat stat, int points, int prestige, StatsConfig cfg, PowerConfig power) {
        String plain = describe(stat, points, cfg, power);
        if (stat == null || !everyStatFights(prestige, cfg)) return plain;
        StatsConfig c = cfg == null ? StatsConfig.DEFAULT : cfg;
        PowerConfig p = power == null ? PowerConfig.DEFAULT : power;
        int pts = Math.max(0, points);
        return switch (stat) {
            case FOCUS -> plain + ", spells +" + pct(pts * c.focusSpellPerPoint() * 100.0) + " %";
            case STRENGTH -> plain + ", spells +" + pct(pts * c.strengthSpellPerPoint() * 100.0) + " %";
            case ETHERNANO -> plain + ", +" + shown(p, pts * c.ethernanoHealthPerPoint()) + " max HP";
            case SPEED -> plain + ", +" + shown(p, pts * c.speedHealthPerPoint()) + " max HP";
            // Other stats add health too, so a total from Health alone would be wrong here.
            case HEALTH -> "Health " + pts + ": +" + shown(p, pts * c.healthPerPoint()) + " max HP";
            default -> plain;
        };
    }

    public static String describe(Stat stat, int points, StatsConfig cfg) {
        return describe(stat, points, cfg, Power.config());
    }

    public static String describe(Stat stat, int points, StatsConfig cfg, PowerConfig power) {
        if (stat == null) return "";
        StatsConfig c = cfg == null ? StatsConfig.DEFAULT : cfg;
        PowerConfig p = power == null ? PowerConfig.DEFAULT : power;
        int pts = Math.max(0, points);
        return switch (stat) {
            case STRENGTH -> "Strength " + pts + ": melee +" + pct(pts * c.strengthPerPoint() * 100.0) + " %";
            case HEALTH -> {
                int total = (int) Math.round(maxHealth(true, pts, p, c));
                int gain = Math.max(0, total - (int) Math.round(p.mageMaxHealth()));
                yield "Health " + pts + ": +" + shown(p, gain) + " max HP (total " + shown(p, total) + ")";
            }
            case DEFENSE -> "Defense " + pts + ": dmg taken -" + pct(defenseReduction(pts, c) * 100.0) + " %";
            case ETHERNANO -> {
                int total = (int) Math.round(maxMana(true, pts, p, c));
                int gain = Math.max(0, total - p.maxMana());
                yield "Mana " + pts + ": +" + shown(p, gain) + " max Mana (total " + shown(p, total) + ")";
            }
            case MAGIC_POWER -> "Magic Power " + pts + ": spells +" + pct(pts * c.magicPowerPerPoint() * 100.0) + " %";
            case FOCUS -> "Focus " + pts + ": regen +" + pct(pts * c.focusRegenPerPoint() * 100.0)
                    + " %, wind-up -" + pct(windupReduction(pts, c) * 100.0) + " %";
            case SPEED -> "Speed " + pts + ": run speed +" + pct(speedBonus(pts, c) * 100.0) + " %";
        };
    }

    /** Step 2.8: a number as players read it (x display_scale, with thousands commas). */
    private static String shown(PowerConfig p, double raw) {
        return String.format(java.util.Locale.ROOT, "%,d", p.shown(raw));
    }

    static String pct(double val) {
        double rounded = Math.round(val * 10.0) / 10.0;
        if (Math.abs(rounded - Math.rint(rounded)) < 1e-6) return Long.toString(Math.round(rounded));
        return String.format(Locale.ROOT, "%.1f", rounded);
    }

    private static MagicData dataOf(ServerPlayer player) {
        MagicData trial = PracticeArena.magic(player);
        return trial != null ? trial : PlayerStore.INSTANCE.magic(player);
    }

    public static EnumMap<Stat, Integer> emptyMap() {
        EnumMap<Stat, Integer> out = new EnumMap<>(Stat.class);
        for (Stat s : Stat.values()) out.put(s, 0);
        return out;
    }

    public static void copyFromMap(Map<String, Integer> raw, EnumMap<Stat, Integer> dest) {
        for (Stat s : Stat.values()) {
            int val = raw != null && raw.containsKey(s.id) ? Math.max(0, raw.get(s.id)) : 0;
            dest.put(s, val);
        }
    }
}
