package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.MagicRole;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.MoveRole;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;

/**
 * Phase 4 Part 4 ("Fair fights, v3"): anti-spam cooldown floors, shared cast gap,
 * 3x hold cooldown rule, post-hold free window, PvP 3-hit break on long holds,
 * and quest boss party health scaling. Applied AFTER Mastery, prestige and server multipliers.
 *
 * <p>All tunable numbers live in {@code data/arcaneguilds/magic/balance.json} under
 * {@code "fair_fights"} so they can be adjusted without code changes; defaults match Evan's
 * Dec 21 softer-floor decision.
 */
public final class FairFights {
    private FairFights() {}

    /** A dial outside this range would be a sign that the school's spells or stats need fixing instead. */
    public static final double MIN_DIAL = 0.5, MAX_DIAL = 1.4;
    /** The most a Slayer can gain over a school of the element it eats. */
    public static final double MAX_EDGE = 1.4;
    /** No spell's wait ever shrinks by more than this share, however far its mage gets. */
    public static final double MAX_COOLDOWN_CUT = 0.6;

    public record Settings(
            int castGapTicks,
            int freeWindowTicks,
            int longHoldTicks,
            int longHoldBreakHits,
            int pokeFloorTicks,
            int singleTargetFloorTicks,
            int areaFloorTicks,
            int holdFloorTicks,
            int hardToDodgeSingleFloorTicks,
            int hardToDodgeAreaFloorTicks,
            int finisherFloorTicks,
            double[] bossPartyHealth,
            Map<String, Double> pvpDials,
            Map<String, Map<String, Double>> slayerEdges,
            Map<String, Map<String, Double>> prestigeEdges,
            Map<String, Double> tankPierce,
            Map<String, Double> formDials,
            double formPunch,
            double spiritDealt,
            double spiritPairRest,
            Map<String, Double> pvpDialsPrestige,
            Map<String, Map<String, Double>> edgeFade,
            Map<String, Map<String, Double>> earlyEdgeFade,
            Map<String, Map<String, Double>> originEdges,
            Map<String, Map<String, Double>> showEdges,
            Map<String, Double> highLevelDials,
            Map<String, Double> highLevelDialsPrestige,
            Map<String, Double> cooldownGrowth,
            Map<String, Double> openings,
            Map<String, Double> monsterDials,
            Map<String, Double> earlyPrestigeDials,
            Map<String, Double> breath) {
        public static final Settings DEFAULT = new Settings(
                8,   // 0.4 s shared cast gap
                30,  // 1.5 s post-hold free window
                40,  // > 2 s holds break early in PvP
                3,   // 3 attacker hits to break a long hold
                10,  // 0.5 s pokes / quick shots
                30,  // 1.5 s single-target damage
                60,  // 3 s area
                120, // 6 s hard hold (+ 3x duration)
                40,  // 2 s hard-to-dodge + high-damage single-target
                70,  // 3.5 s hard-to-dodge + high-damage area
                200, // 10 s finishers
                new double[]{1.0, 1.7, 2.3, 2.8},
                Map.of(), // everyone at 100%
                Map.of(),
                Map.of(),
                Map.of(),
                Map.of(),
                1,
                1,
                1,
                Map.of(),
                Map.of(),
                Map.of(),
                Map.of(),
                Map.of(),
                Map.of(),
                Map.of(),
                Map.of(),
                Map.of(),
                Map.of(),
                Map.of(),
                Map.of()
        );

        public static Settings parse(JsonObject root) {
            if (root == null || !root.has("fair_fights") || !root.get("fair_fights").isJsonObject()) {
                return DEFAULT;
            }
            JsonObject ff = root.getAsJsonObject("fair_fights");
            Settings d = DEFAULT;
            double[] party = d.bossPartyHealth;
            if (ff.has("boss_party_health") && ff.get("boss_party_health").isJsonArray()) {
                JsonArray arr = ff.getAsJsonArray("boss_party_health");
                if (arr.size() > 0) {
                    party = new double[arr.size()];
                    for (int i = 0; i < arr.size(); i++) party[i] = arr.get(i).getAsDouble();
                }
            }
            return new Settings(
                    intOr(ff, "cast_gap_ticks", d.castGapTicks),
                    intOr(ff, "free_window_ticks", d.freeWindowTicks),
                    intOr(ff, "long_hold_ticks", d.longHoldTicks),
                    intOr(ff, "long_hold_break_hits", d.longHoldBreakHits),
                    intOr(ff, "poke_floor_ticks", d.pokeFloorTicks),
                    intOr(ff, "single_target_floor_ticks", d.singleTargetFloorTicks),
                    intOr(ff, "area_floor_ticks", d.areaFloorTicks),
                    intOr(ff, "hold_floor_ticks", d.holdFloorTicks),
                    intOr(ff, "hard_to_dodge_single_floor_ticks", d.hardToDodgeSingleFloorTicks),
                    intOr(ff, "hard_to_dodge_area_floor_ticks", d.hardToDodgeAreaFloorTicks),
                    intOr(ff, "finisher_floor_ticks", d.finisherFloorTicks),
                    party,
                    numbers(ff, "pvp_dials", MIN_DIAL, MAX_DIAL),
                    edges(ff, "slayer_edges", 1, MAX_EDGE),
                    edges(ff, "slayer_edges_prestige", 1, MAX_EDGE),
                    numbers(ff, "tank_pierce", 0, 1),
                    numbers(ff, "form_dials", MIN_DIAL, MAX_DIAL),
                    ff.has("form_punch") ? Math.clamp(ff.get("form_punch").getAsDouble(), MIN_DIAL, 1) : d.formPunch,
                    ff.has("spirit_dealt") ? Math.clamp(ff.get("spirit_dealt").getAsDouble(), MIN_DIAL, 1) : d.spiritDealt,
                    ff.has("spirit_pair_rest") ? Math.clamp(ff.get("spirit_pair_rest").getAsDouble(), 1, 3) : d.spiritPairRest,
                    numbers(ff, "pvp_dials_prestige", MIN_DIAL, MAX_DIAL),
                    edges(ff, "slayer_edge_fade", 0, 1),
                    edges(ff, "slayer_edge_fade_early", 0, 1),
                    edges(ff, "slayer_edges_origin", 1, MAX_EDGE),
                    edges(ff, "show_edges", 1, MAX_EDGE),
                    numbers(ff, "pvp_dials_high_level", MIN_DIAL, MAX_DIAL),
                    numbers(ff, "pvp_dials_high_level_prestige", MIN_DIAL, MAX_DIAL),
                    numbers(ff, "cooldown_growth", 0, MAX_COOLDOWN_CUT),
                    numbers(ff, "openings", 0, 200),
                    numbers(ff, "monster_dials", MIN_DIAL, MAX_DIAL),
                    numbers(ff, "pvp_dials_early_prestige", MIN_DIAL, MAX_DIAL),
                    numbers(ff, "breath", 0, 200)
            );
        }

        private static Map<String, Double> numbers(JsonObject ff, String key, double min, double max) {
            var numbers = new TreeMap<String, Double>();
            if (ff.has(key) && ff.get(key).isJsonObject())
                for (var e : ff.getAsJsonObject(key).entrySet())
                    numbers.put(e.getKey(), Math.clamp(e.getValue().getAsDouble(), min, max));
            return Map.copyOf(numbers);
        }

        private static Map<String, Map<String, Double>> edges(JsonObject ff, String key, double min, double max) {
            var edges = new TreeMap<String, Map<String, Double>>();
            if (ff.has(key) && ff.get(key).isJsonObject())
                for (var slayer : ff.getAsJsonObject(key).entrySet()) {
                    var against = new TreeMap<String, Double>();
                    for (var e : slayer.getValue().getAsJsonObject().entrySet())
                        against.put(e.getKey(), Math.clamp(e.getValue().getAsDouble(), min, max));
                    edges.put(slayer.getKey(), Map.copyOf(against));
                }
            return Map.copyOf(edges);
        }

        private static int intOr(JsonObject obj, String key, int fallback) {
            return obj.has(key) ? Math.max(0, obj.get(key).getAsInt()) : fallback;
        }
    }

    private static volatile Settings active = loadBundled();

    private static Settings loadBundled() {
        try (var in = FairFights.class.getClassLoader().getResourceAsStream(BalanceBands.RESOURCE)) {
            if (in == null) return Settings.DEFAULT;
            try (var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return Settings.parse(JsonParser.parseReader(reader).getAsJsonObject());
            }
        } catch (Exception ignored) {
            return Settings.DEFAULT;
        }
    }

    public static void reload(JsonObject root) {
        active = Settings.parse(root);
    }

    public static Settings settings() {
        return active;
    }

    private static volatile boolean dialsOff = false;

    /** GameTest hook: tests that measure exact player-against-player damage run with every dial at 100%. */
    public static void dialsOffForTests(boolean off) {
        dialsOff = off;
    }

    /**
     * Power balance step B3: a school's dial against other players, from balance.json {@code pvp_dials}. Monsters,
     * quests and bosses never see it. Most schools deal {@code dial} times their damage and take the inverse. A tank's
     * dial only touches the damage it deals, so tanks keep all of their toughness and pay with softer hits.
     */
    public static double pvpDealt(String school) {
        return dialsOff || school == null ? 1 : active.pvpDials().getOrDefault(school, 1.0);
    }

    /**
     * What a school's spells are multiplied by against anything that isn't a player ({@code monster_dials}). Another
     * player's {@code StatPower.even} makes up for points spent on Speed or Health; a monster has no such thing, so the
     * few schools that beat it far slower or faster than their role should are nudged here.
     */
    public static double monsterDealt(String school) {
        return dialsOff || school == null ? 1 : active.monsterDials().getOrDefault(school, 1.0);
    }

    /**
     * @param everyStat the mage is at the prestige where every stat fights ({@code Stats.everyStatFights}), so
     *                  {@code pvp_dials_prestige} counts, for the schools it lists, in place of {@code pvp_dials}
     */
    public static double pvpDealt(String school, boolean everyStat) {
        double plain = pvpDealt(school);
        return dialsOff || school == null || !everyStat ? plain : active.pvpDialsPrestige().getOrDefault(school, plain);
    }

    /**
     * @param level the mage's level: some schools' spells grow faster than others, so from Level 50 on their dial moves
     *              towards {@code dial} times {@code pvp_dials_high_level}, which counts in full at Level 100. Once
     *              every stat fights, {@code pvp_dials_high_level_prestige} counts instead.
     */
    public static double pvpDealt(String school, boolean everyStat, int level) {
        return dialsOff || school == null ? 1 : pvpDealt(school, everyStat) * highLevel(school, everyStat, level);
    }

    /** Second Origin changes duel pacing before manual stats unlock. Leave starter and manual builds alone. */
    public static double pvpDealt(String school, boolean everyStat, int level, int prestige) {
        if (prestige < 1 || everyStat || dialsOff || school == null) return pvpDealt(school, everyStat, level);
        return active.earlyPrestigeDials().getOrDefault(school, pvpDealt(school)) * highLevel(school, false, level);
    }

    public static double pvpTaken(String school, MagicRole role, boolean everyStat, int level, int prestige) {
        return role == MagicRole.TANK ? 1 : 1 / pvpDealt(school, everyStat, level, prestige);
    }

    private static double highLevel(String id, boolean everyStat, int level) {
        var high = everyStat ? active.highLevelDialsPrestige() : active.highLevelDials();
        return Math.pow(high.getOrDefault(id, 1.0), Math.clamp((level - 50) / 50.0, 0, 1));
    }

    /** How much of another player's damage this school takes; see {@link #pvpDealt}. */
    public static double pvpTaken(String school, MagicRole role) {
        return pvpTaken(school, role, false);
    }

    public static double pvpTaken(String school, MagicRole role, boolean everyStat) {
        return pvpTaken(school, role, everyStat, 1);
    }

    public static double pvpTaken(String school, MagicRole role, boolean everyStat, int level) {
        return role == MagicRole.TANK ? 1 : 1 / pvpDealt(school, everyStat, level);
    }

    /**
     * Who beats whom in the show: balance.json {@code show_edges} gives the winner's school the same kind of edge a
     * Slayer has over its element, only smaller. The list and its reasons: docs/magic/balance/show-matchups.md.
     */
    public static double showEdge(String attacker, String victim) {
        if (dialsOff || attacker == null || victim == null) return 1;
        return active.showEdges().getOrDefault(attacker, Map.of()).getOrDefault(victim, 1.0)
                / active.showEdges().getOrDefault(victim, Map.of()).getOrDefault(attacker, 1.0);
    }

    /**
     * A Slayer always has the upper hand over mages of the element it eats, as in the show: balance.json
     * {@code slayer_edges} makes it deal that much more to them and take that much less. 1 for every other pair.
     */
    public static double slayerEdge(String attacker, String victim) {
        return slayerEdge(attacker, victim, false, 1);
    }

    /**
     * @param everyStat both mages are at the prestige where every stat fights ({@code Stats.everyStatFights}), so
     *                  {@code slayer_edges_prestige} counts, for the pairs it lists, in place of {@code slayer_edges}
     * @param level     the lower of the two levels: with {@code everyStat} the edge of the pairs in
     *                  {@code slayer_edge_fade} shrinks by that share on the way to Level 100, before that the edge of
     *                  the pairs in {@code slayer_edge_fade_early}
     */
    public static double slayerEdge(String attacker, String victim, boolean everyStat, int level) {
        if (dialsOff || attacker == null || victim == null) return 1;
        double edge = edge(attacker, victim, everyStat) / edge(victim, attacker, everyStat);
        if (edge == 1) return edge;
        // Strong mages fight for longer and Dragon Force never runs dry, so for some pairs the same edge decides far more.
        double fade = Math.max(fade(attacker, victim, everyStat), fade(victim, attacker, everyStat));
        return Math.pow(edge, 1 - fade * Math.clamp((level - 1) / 99.0, 0, 1));
    }

    /**
     * Bullets punch through a tank: balance.json {@code tank_pierce} is the share of the tank's 25% damage reduction
     * that the attacker's school ignores, against other players only. 1 against anyone who isn't a tank.
     */
    public static double tankPierce(String attacker, MagicRole victim) {
        if (dialsOff || attacker == null || victim != MagicRole.TANK) return 1;
        double share = active.tankPierce().getOrDefault(attacker, 0.0);
        return (MagicRole.TANK_TAKEN + (1 - MagicRole.TANK_TAKEN) * share) / MagicRole.TANK_TAKEN;
    }

    /**
     * A full transformation's own dial against other players (balance.json {@code form_dials}), on top of its school's:
     * the mage deals this many times their damage while in it and takes the inverse.
     */
    public static double formDial(String form) {
        return dialsOff || form == null ? 1 : active.formDials().getOrDefault(form, 1.0);
    }

    /** {@code level} the mage's: a form can be listed in {@code pvp_dials_high_level} like a school. */
    public static double formDial(String form, int level) {
        return dialsOff || form == null ? 1 : formDial(form) * highLevel(form, false, level);
    }

    /**
     * The share of a transformed punch that reaches another player (balance.json {@code form_punch}); a punch in any
     * form lands twice a second, so at full strength it out-damaged every weapon. Never weaker than a bare
     * {@code fist}. Monsters take the full punch.
     */
    public static double formPunch(double punch, double fist) {
        return dialsOff || punch <= 0 ? 1 : Math.min(1, Math.max(active.formPunch(), fist / punch));
    }

    /** The share of a Celestial spirit's damage that reaches another player (balance.json {@code spirit_dealt}). */
    public static double spiritDealt() {
        return dialsOff ? 1 : active.spiritDealt();
    }

    /**
     * How much longer each spirit rests between moves in a fight with another player while {@code out} of them are out
     * (balance.json {@code spirit_pair_rest}): a pair takes turns, so one player never faces three mages at once.
     */
    public static double spiritRest(int out) {
        return dialsOff || out < 2 ? 1 : active.spiritPairRest();
    }

    /**
     * The same for two mages whose lower prestige is {@code prestige}. From Prestige I Second Origin gives a prey the
     * Mana to answer with, so {@code slayer_edges_origin} is what some Slayers have on top until every stat fights.
     */
    public static double slayerEdge(String attacker, String victim, boolean everyStat, int level, int prestige) {
        double edge = slayerEdge(attacker, victim, everyStat, level);
        if (dialsOff || everyStat || prestige < 1 || attacker == null || victim == null) return edge;
        return edge * active.originEdges().getOrDefault(attacker, Map.of()).getOrDefault(victim, 1.0)
                / active.originEdges().getOrDefault(victim, Map.of()).getOrDefault(attacker, 1.0);
    }

    private static double fade(String slayer, String prey, boolean everyStat) {
        return (everyStat ? active.edgeFade() : active.earlyEdgeFade()).getOrDefault(slayer, Map.of()).getOrDefault(prey, 0.0);
    }

    private static double edge(String slayer, String prey, boolean everyStat) {
        Double late = everyStat ? active.prestigeEdges().getOrDefault(slayer, Map.of()).get(prey) : null;
        return late != null ? late : active.slayerEdges().getOrDefault(slayer, Map.of()).getOrDefault(prey, 1.0);
    }

    /** Shared minimum gap between any two spell casts (0.4 s = 8 ticks). Weapon Arts swings keep their own timing. */
    public static final int CAST_GAP_TICKS = active.castGapTicks();
    /** Free window after any hold ends during which the same target cannot be held again (1.5 s = 30 ticks). */
    public static final int FREE_WINDOW_TICKS = active.freeWindowTicks();
    /** Holds strictly longer than 2 s (40 ticks) break early in PvP once the held player takes 3 hits. */
    public static final int LONG_HOLD_TICKS = active.longHoldTicks();
    public static final int LONG_HOLD_BREAK_HITS = active.longHoldBreakHits();

    /** Cooldown floors by role (ticks). Loaded from balance.json "fair_fights". */
    public static final int POKE_FLOOR_TICKS = active.pokeFloorTicks();
    public static final int SINGLE_TARGET_FLOOR_TICKS = active.singleTargetFloorTicks();
    public static final int AREA_FLOOR_TICKS = active.areaFloorTicks();
    public static final int HOLD_FLOOR_TICKS = active.holdFloorTicks();
    public static final int HARD_TO_DODGE_SINGLE_FLOOR_TICKS = active.hardToDodgeSingleFloorTicks();
    public static final int HARD_TO_DODGE_AREA_FLOOR_TICKS = active.hardToDodgeAreaFloorTicks();
    public static final int FINISHER_FLOOR_TICKS = active.finisherFloorTicks();

    /** Quest boss health multipliers for party sizes 1..4. */
    public static final double[] BOSS_PARTY_HEALTH = active.bossPartyHealth().clone();

    public static double partyHealthMult(int partySize) {
        double[] table = active.bossPartyHealth();
        int idx = Math.clamp(partySize, 1, table.length) - 1;
        return table[idx];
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

    /** A slow's cooldown is at least this many times its length (hard holds keep 3x). */
    public static final double SLOW_COOLDOWN = 1.5;

    /** A timed guard's or buff's cooldown is at least this many times the time it is up, so it can never be up for good. */
    public static final double GUARD_COOLDOWN = 1.5;

    /** How long a guard or buff the mage wears ({@code aura}) is up, or 0 for anything else (heals work at once). */
    public static int guardTicks(MoveDef m) {
        if (m == null || isCooldownExempt(m) || !m.behavior().type().endsWith(":aura") || m.damage() > 0) return 0;
        BehaviorDef b = m.behavior();
        if (b.integer("restore_ticks", 0) > 0 || b.num("heal_hp", 0) > 0) return 0;
        return b.integer("duration_ticks", 160);
    }

    // ---------------------------------------------------------------- breath: no endless chains (Evan, Jan 1)

    /**
     * How many attacks a mage can chain before they have to catch their breath (balance.json {@code breath}
     * {@code spells}). Every spell has its own wait, so without this a mage with four attacks never had to stop.
     */
    public static double breathSpells() {
        return active.breath().getOrDefault("spells", 0.0);
    }

    /** Ticks for the breath of one attack to come back: {@code rest_ticks}, shorter for a mage who has come far. */
    public static double breathTicks(int prestige, int level) {
        var b = active.breath();
        return Math.max(1, b.getOrDefault("rest_ticks", 20.0) * (1 - b.getOrDefault("growth", 0.0) * cooldownProgress(prestige, level)));
    }

    /** What one cast takes: 1 for an attack or hold, less for a poke, nothing for guards, heals, dodges and forms. */
    public static double breathCost(MoveDef m) {
        if (m == null || breathSpells() <= 0 || isCooldownExempt(m) || m.behavior().flag("weapon_art", false)) return 0;
        return switch (category(m)) {
            case "poke" -> m.damage() > 0 ? active.breath().getOrDefault("poke", 1.0) : 0;
            case "support" -> 0;
            default -> 1;
        };
    }

    /** Minimum runtime cooldown ticks for {@code m} based on its role, hold duration, and dodgeability. */
    public static int roleCooldownFloor(MoveDef m) {
        if (isCooldownExempt(m)) return 0;
        Settings s = active;
        int floor;
        if (isFinisher(m)) {
            floor = s.finisherFloorTicks();
        } else if (isHardHold(m)) {
            floor = s.holdFloorTicks();
        } else if (isAreaMove(m)) {
            floor = s.areaFloorTicks();
        } else if (m.damage() <= 0) {
            floor = s.pokeFloorTicks();
        } else if (m.damage() <= 8.0 && m.cost() <= 7) {
            floor = s.pokeFloorTicks();
        } else {
            floor = s.singleTargetFloorTicks();
        }
        int ht = holdTicks(m);
        // A slowed foe can still move and cast, so a slow only has to run out well before it can come back.
        if (ht > 0) floor = Math.max(floor, isHardHold(m) ? ht * 3 : (int) Math.ceil(ht * SLOW_COOLDOWN));
        if (isHardToDodge(m) && m.damage() >= 12.0 && !isFinisher(m)) {
            floor = Math.max(floor, isAreaMove(m) ? s.hardToDodgeAreaFloorTicks() : s.hardToDodgeSingleFloorTicks());
        }
        return floor;
    }

    /**
     * Applies the Fair Fights cooldown floor AFTER Mastery, prestige, and server multipliers
     * so nothing can drop below its role floor or 3x its hold duration.
     */
    public static int applyCooldownFloor(MoveDef m, int scaledTicks) {
        if (isCooldownExempt(m)) return Math.max(0, scaledTicks);
        int guard = (int) Math.ceil(guardTicks(m) * GUARD_COOLDOWN);   // here, so the written waits keep their Power score
        return Math.max(Math.max(0, scaledTicks), Math.max(guard, roleCooldownFloor(m)));
    }

    /**
     * How far a mage has come, 0 to (never quite) 1, for {@code cooldown_growth}. Prestige counts first, so starting a
     * new prestige at Level 1 never makes a spell slower again: half way at Level 100, three quarters
     * at Prestige III and still creeping up at Prestige X.
     */
    public static double cooldownProgress(int prestige, int level) {
        double runs = Math.max(0, prestige) + Math.clamp((level - 1) / 100.0, 0, 1);
        return runs / (runs + 1);
    }

    /** The two ways to open a foe up for the next attack; the ids are the keys of balance.json {@code openings}. */
    public enum Opening {
        MOVEMENT("movement"), CONTROL("control");

        public final String id;

        Opening(String id) {
            this.id = id;
        }
    }

    /**
     * What {@code m} opens: a movement spell from the loadout as it is cast, a hold or slow once it lands, else null.
     * These spells never use an opening up themselves, so two of them can't feed each other.
     */
    public static Opening opens(MoveDef m) {
        if (m == null) return null;
        BehaviorDef b = m.behavior();
        if (b.flag("dodge", false) || b.flag("teleport", false) || b.type().endsWith(":blink")) return Opening.MOVEMENT;
        return isHardHold(m) || holdTicks(m) >= 20 ? Opening.CONTROL : null;
    }

    /**
     * How much more the next attack does after an opening (balance.json {@code openings}), so a spell slot spent on a
     * movement spell, hold or slow is worth as much as one more attack. 1 for null. Shields need no such help: a
     * loadout with one already wins as often as four attacks.
     */
    public static double openingDamage(Opening by) {
        return by == null ? 1 : 1 + Math.min(1, active.openings().getOrDefault(by.id, 0.0));
    }

    /** How long an opening waits for that attack. */
    public static int openingTicks() {
        return active.openings().getOrDefault("ticks", 60.0).intValue();
    }

    /** The spell's wait for a mage this far: its category's {@code cooldown_growth} share shorter at full progress. */
    public static int grownCooldown(MoveDef m, int scaledTicks, int prestige, int level) {
        return grownCooldown(m, scaledTicks, prestige, level, 1);
    }

    /** The same, divided by the mage's Speed ({@code haste}, StatPower.haste) for the spells whose waits grow. */
    public static int grownCooldown(MoveDef m, int scaledTicks, int prestige, int level, double haste) {
        int floored = applyCooldownFloor(m, scaledTicks);
        double cut = cooldownCut(m, prestige, level);
        if (haste > 1 && growsShorter(m)) cut = 1 - (1 - cut) / haste;
        if (cut <= 0) return floored;
        int least = Math.min(floored, 10);
        int ht = isCooldownExempt(m) ? 0 : holdTicks(m);
        if (ht > 0) least = Math.max(least, Math.min(floored, isHardHold(m) ? ht * 3 : (int) Math.ceil(ht * SLOW_COOLDOWN)));
        int up = guardTicks(m);
        if (up > 0) least = Math.max(least, Math.min(floored, (int) Math.ceil(up * GUARD_COOLDOWN)));
        return Math.max(least, (int) Math.round(floored * (1 - cut)));
    }

    private static boolean growsShorter(MoveDef m) {
        return m != null && !m.behavior().flag("fixed_cooldown", false)
                && active.cooldownGrowth().getOrDefault(category(m), 0.0) > 0;
    }

    /** How much further attacks reach in the end; they get there along the same curve as the waits. */
    public static final double RANGE_GROWTH = .25;

    /**
     * How many times further {@code m} reaches for a mage this far (Evan, Dec 26). Attacks only: holds, dodges, shields
     * and the size of an area stay as they are.
     */
    public static double rangeGrowth(MoveDef m, int prestige, int level) {
        if (m == null || m.range() <= 0 || m.damage() <= 0) return 1;
        return switch (category(m)) {
            case "poke", "single_target", "area", "finisher" -> 1 + RANGE_GROWTH * cooldownProgress(prestige, level);
            default -> 1;
        };
    }

    /** {@code m} as this mage casts it: the same spell, reaching further. */
    public static MoveDef grown(MoveDef m, int prestige, int level) {
        double more = rangeGrowth(m, prestige, level);
        return more <= 1 ? m : m.withRange(m.range() * more);
    }

    public static double cooldownCut(MoveDef m, int prestige, int level) {
        if (m == null || m.behavior().flag("fixed_cooldown", false)) return 0;
        return active.cooldownGrowth().getOrDefault(category(m), 0.0) * cooldownProgress(prestige, level);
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
        if (m.damage() <= 0 && m.role() == MoveRole.DEFENSIVE) return "support";
        if (isAreaMove(m)) return "area";
        if (m.damage() <= 0 || (m.damage() <= 8.0 && m.cost() <= 7)) return "poke";
        return "single_target";
    }
}
