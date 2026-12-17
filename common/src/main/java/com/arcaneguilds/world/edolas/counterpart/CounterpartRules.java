package com.arcaneguilds.world.edolas.counterpart;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * E3.6: Edolas counterparts as pure rules. After an hour in Edolas each player gets a counterpart: someone who
 * looks like them with the colours turned around, whose trait is the opposite of how they play, hiding at one of
 * about 40 spots. Rumours narrow down where; meeting them ends in helping them or fighting them.
 */
public final class CounterpartRules {
    /** Ticks in Edolas before the counterpart appears: one hour. */
    public static final long WAKE_TICKS = 20L * 60 * 60;
    public static final int SPOTS = 40;
    /** A counterpart exists only while a player is this close, so they cost nothing elsewhere. */
    public static final double PRESENCE = 64;
    public static final int MIN_RING = 250, MAX_RING = 1400;
    /** How many rumours it takes to get the most precise hint. */
    public static final int MAX_PRECISION = 3;

    public enum State { HIDDEN, MET, HELPED, FOUGHT }

    /** The ways of playing we measure, from vanilla statistics. */
    public enum Style { DUELLIST, HUNTER, WANDERER, MINER, MERCHANT }

    /** A trait from {@code data/arcaneguilds/edolas/counterpart_traits.json}. */
    public record Trait(String id, String title, Style opposite, String greeting, String wishItem, int wishCount,
                        String wishLine, String helpLine, String fightLine) {}

    public static final List<Trait> DEFAULT_TRAITS = List.of(
            new Trait("pacifist", "the Pacifist", Style.DUELLIST, "You've fought people. I can tell. I never have.",
                    "minecraft:poppy", 6, "Bring me six poppies for the graves by the road.",
                    "Thank you. Maybe one of us can stay gentle.", "Fine. If that's who you are, show me."),
            new Trait("beast_friend", "the Beast-Friend", Style.HUNTER, "The creatures here trust me. They run from you.",
                    "minecraft:wheat", 16, "Sixteen wheat would feed my flock through the dry spell.",
                    "They'll eat well tonight. So will I.", "Then come on, hunter. I bite back."),
            new Trait("homebody", "the Homebody", Style.WANDERER, "You never stop walking, do you? I've hardly left this spot.",
                    "minecraft:candle", 4, "Four candles, and my little corner of the world will feel like home.",
                    "Warm light. You should try staying still sometime.", "Wander off, or fight. Your choice."),
            new Trait("gardener", "the Gardener", Style.MINER, "You dig the world hollow. I help it grow back.",
                    "minecraft:bone_meal", 8, "Eight bone meal, for the seedlings on the slope.",
                    "Look at them go. The ground thanks you.", "Then I'll put you in the ground myself."),
            new Trait("giver", "the Giver", Style.MERCHANT, "You count every coin. I give mine away.",
                    "arcaneguilds:lacrima_shard", 12, "Twelve Lacrima Shards for the families under the palace walls.",
                    "They'll keep the lamps lit a while longer.", "Keep your shards, then. Earn them back from me."));

    private CounterpartRules() {}

    /** Reads traits from JSON, falling back to the defaults for anything malformed. */
    public static List<Trait> parse(String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            var out = new ArrayList<Trait>();
            for (var e : root.getAsJsonArray("traits")) {
                var o = e.getAsJsonObject();
                var wish = o.getAsJsonObject("wish");
                out.add(new Trait(o.get("id").getAsString(), o.get("title").getAsString(),
                        Style.valueOf(o.get("opposite_of").getAsString().toUpperCase(Locale.ROOT)),
                        o.get("greeting").getAsString(), wish.get("item").getAsString(), wish.get("count").getAsInt(),
                        o.get("wish_line").getAsString(), o.get("help_line").getAsString(), o.get("fight_line").getAsString()));
            }
            return out.isEmpty() ? DEFAULT_TRAITS : List.copyOf(out);
        } catch (RuntimeException ex) {
            return DEFAULT_TRAITS;
        }
    }

    /**
     * The player's most-used style. Scores are scaled so one of each "counts" about the same: a player kill is worth
     * 25 mob kills, 2 km walked, 200 blocks mined or 20 trades. Ties and no data at all go to {@link Style#WANDERER}.
     */
    public static Style mostUsed(Map<Style, Long> stats) {
        Style best = Style.WANDERER;
        double bestScore = 0;
        for (Style s : Style.values()) {
            double v = stats.getOrDefault(s, 0L) * weight(s);
            if (v > bestScore) {
                best = s;
                bestScore = v;
            }
        }
        return best;
    }

    static double weight(Style s) {
        return switch (s) {
            case DUELLIST -> 25;
            case HUNTER -> 1;
            case WANDERER -> 1 / 8000.0;   // centimetres: 2 km ≈ 25 mob kills
            case MINER -> 0.125;
            case MERCHANT -> 1.25;
        };
    }

    /** The trait that is the opposite of {@code style}: the first that names it, else the first trait. */
    public static Trait traitFor(Style style, List<Trait> traits) {
        for (Trait t : traits) if (t.opposite() == style) return t;
        return traits.get(0);
    }

    /** The hidden spots, as (x, z) offsets from the Edolas arrival point: a jittered spiral out to the far rings. */
    public static List<int[]> spots(long seed) {
        var out = new ArrayList<int[]>();
        double golden = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < SPOTS; i++) {
            double t = (i + 0.5) / SPOTS;
            double r = MIN_RING + (MAX_RING - MIN_RING) * Math.sqrt(t) + jitter(seed, i, 0) * 60;
            double a = i * golden + jitter(seed, i, 1) * 0.3;
            out.add(new int[]{(int) Math.round(Math.cos(a) * r), (int) Math.round(Math.sin(a) * r)});
        }
        return out;
    }

    /** Which spot a player's counterpart hides at: stable per player, spread across the spots. */
    public static int spotFor(long seed, java.util.UUID player) {
        long h = seed ^ player.getMostSignificantBits() * 31 ^ player.getLeastSignificantBits();
        return (int) Math.floorMod(mix(h), SPOTS);
    }

    static double jitter(long seed, int i, int k) {
        return (Math.floorMod(mix(seed * 1_000_003L + i * 31L + k), 2001) - 1000) / 1000.0;
    }

    static long mix(long h) {
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        h *= 0xc4ceb9fe1a85ec53L;
        return h ^ (h >>> 33);
    }

    static final String[] DIRS = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};

    /** The eight-way direction from (fx, fz) to (tx, tz), Minecraft style (+z is south). */
    public static String direction(double fx, double fz, double tx, double tz) {
        double yaw = Math.toDegrees(Math.atan2(-(tx - fx), tz - fz));  // 0 = south, 90 = west
        int i = (int) Math.floorMod(Math.round(yaw / 45.0), 8);
        return DIRS[i];
    }

    public static String distanceBand(double d) {
        if (d < 150) return "close by";
        if (d < 400) return "a short walk off";
        if (d < 800) return "a long walk off";
        return "far off";
    }

    /** A rumour about a counterpart, more precise the more the player has heard ({@code precision} 0..3). */
    public static String rumour(int precision, String name, String dir, double distance, String biome, int x, int z) {
        String who = "someone who looks just like you, " + name + ", only... wrong somehow";
        return switch (Math.min(precision, MAX_PRECISION)) {
            case 0 -> "I saw " + who + ". Off to the " + dir + ".";
            case 1 -> "That double of yours? " + capital(distanceBand(distance)) + ", " + dir + " of here.";
            case 2 -> "Your double keeps to the " + biome + ", " + dir + " of here, " + distanceBand(distance) + ".";
            default -> "Your double was near " + round(x) + ", " + round(z) + " last I heard. Go carefully.";
        };
    }

    static int round(int v) {
        return Math.round(v / 25f) * 25;
    }

    static String capital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** "<Name>'s Mirror Charm". */
    public static String charmName(String name) {
        return name + "'s Mirror Charm";
    }

    /** Share of melee damage a Mirror Charm in the offhand sends back to the attacker. */
    public static final float REFLECT = 0.2f;

    /**
     * Turns the hue half way round while keeping lightness and saturation: each channel c becomes max + min - c.
     * The same for any channel order, so it works on the packed ABGR pixels as they are. Alpha is kept.
     */
    public static int invertHue(int pixel) {
        int a = pixel >>> 24 & 255, c0 = pixel >> 16 & 255, c1 = pixel >> 8 & 255, c2 = pixel & 255;
        int max = Math.max(c0, Math.max(c1, c2)), min = Math.min(c0, Math.min(c1, c2));
        int s = max + min;
        return a << 24 | (s - c0) << 16 | (s - c1) << 8 | (s - c2);
    }

}
