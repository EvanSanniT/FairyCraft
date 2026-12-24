package com.arcaneguilds.magic.kit;

import com.arcaneguilds.core.ArcaneGuilds;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** Data for the four hidden slots and the sets that can occupy them. */
public record ArmourCatalog(Map<String, TownSet> town, Map<String, RequipSet> requip,
                            Map<String, BossReward> bossRewards) {
    public enum Slot {
        HEAD(0, 20), CHEST(20, 55), LEGS(55, 85), FEET(85, 100);

        private final int from, to;

        Slot(int from, int to) {
            this.from = from;
            this.to = to;
        }

        public String id() { return name().toLowerCase(Locale.ROOT); }

        /** Percent of a set's protection this slot gives. */
        public int share() { return to - from; }

        public Piece piece(int defense, int toughness) {
            return new Piece(defense * to / 100 - defense * from / 100, toughness * (to - from) / 100.0);
        }
    }

    public enum Bonus {
        HEAVENS_WHEEL, MORNING_STAR, BLACK_WING, FLAME_EMPRESS, SEA_EMPRESS, LIGHTNING_EMPRESS,
        ADAMANTINE, PURGATORY, CLEAR_HEART, ATARAXIA, NAKAGAMI, ARMADURA_FAIRY, HEART_KREUZ,
        PIERCING, RABBIT, GIANTS, WIND_GOD, YUEN, THOUSAND_ARMS, SEDUCTION;

        public String id() { return name().toLowerCase(Locale.ROOT); }
    }

    public record Piece(int defense, double toughness) {}
    /**
     * A wearable set for the hidden slots. {@code shop} sets are sold piece by piece in town once the rating is met;
     * the rest (step 4.7, Evan Dec 19: armour must not come only from the story) are found in the world or given by
     * quests, and carry a {@code rarity}.
     */
    public record TownSet(String id, int rating, int defense, int toughness, int price, boolean shop,
                          ArsenalEntry.Rarity rarity) {
        public TownSet(String id, int rating, int defense, int toughness, int price) {
            this(id, rating, defense, toughness, price, true, null);
        }

        public Piece piece(Slot slot) { return slot.piece(defense, toughness); }

        /** One piece's part of the set's price, by how much of the protection it gives (Evan, Dec 24). */
        public int price(Slot slot) { return (int) ((long) price * slot.share() / 100); }
    }
    public record RequipSet(String id, Bonus bonus, int defense, int toughness) {
        public Piece piece(Slot slot) { return slot.piece(defense, toughness); }
    }

    public record BossReward(String armour, Map<String, String> arsenal) {}

    public ArmourCatalog {
        town = Collections.unmodifiableMap(new LinkedHashMap<>(town));
        requip = Map.copyOf(requip);
        bossRewards = Map.copyOf(bossRewards);
    }

    public static ArmourCatalog bundled() { return Bundled.DATA; }

    /** The found and quest-given sets of {@code rarity}, lowest rating first. */
    public java.util.List<TownSet> world(ArsenalEntry.Rarity rarity) {
        return town.values().stream().filter(s -> !s.shop() && s.rarity() == rarity)
                .sorted(java.util.Comparator.comparingInt(TownSet::rating)).toList();
    }

    private static class Bundled {
        static final ArmourCatalog DATA = read();

        private static ArmourCatalog read() {
            try (var reader = new InputStreamReader(Objects.requireNonNull(
                    ArmourCatalog.class.getResourceAsStream("/data/arcaneguilds/magic/armour.json")), StandardCharsets.UTF_8)) {
                return parse(JsonParser.parseReader(reader).getAsJsonObject());
            } catch (Exception ex) {
                throw new IllegalStateException("Missing or invalid bundled armour.json", ex);
            }
        }
    }

    public static ArmourCatalog load(ResourceManager manager) {
        try {
            var resource = manager.getResource(ArcaneGuilds.id("magic/armour.json"));
            if (resource.isPresent()) {
                try (var reader = resource.get().openAsReader()) {
                    return parse(JsonParser.parseReader(reader).getAsJsonObject());
                }
            }
        } catch (Exception ex) {
            LogUtils.getLogger().warn("FairyCraft armour.json skipped", ex);
        }
        return bundled();
    }

    private static ArmourCatalog parse(JsonObject root) {
        var town = new LinkedHashMap<String, TownSet>();
        for (var value : root.getAsJsonArray("town_sets")) {
            var row = value.getAsJsonObject();
            String id = location(row);
            if (town.putIfAbsent(id, new TownSet(id, number(row, "rating", 600), number(row, "defense", 160),
                    number(row, "toughness", 20), number(row, "price", 1_000_000))) != null)
                throw new IllegalArgumentException("Duplicate town armour " + id);
        }
        // Step 4.7 (Evan, Dec 19): gear found in the world and given by quests, by rarity, over every rating band.
        var world = root.getAsJsonArray("world_sets");
        if (world != null) for (var value : world) {
            var row = value.getAsJsonObject();
            String id = location(row);
            var rarity = ArsenalEntry.Rarity.parse(row.get("rarity").getAsString());
            if (town.putIfAbsent(id, new TownSet(id, number(row, "rating", 600), number(row, "defense", 160),
                    number(row, "toughness", 20), 0, false, rarity)) != null)
                throw new IllegalArgumentException("Duplicate world armour " + id);
        }
        var rarities = new EnumMap<ArsenalEntry.Rarity, Piece>(ArsenalEntry.Rarity.class);
        for (var rarity : ArsenalEntry.Rarity.values()) {
            var row = root.getAsJsonObject("rarities").getAsJsonObject(rarity.name().toLowerCase(Locale.ROOT));
            rarities.put(rarity, new Piece(number(row, "defense", 160), number(row, "toughness", 20)));
        }
        var requip = new LinkedHashMap<String, RequipSet>();
        for (var value : root.getAsJsonArray("requip_sets")) {
            var row = value.getAsJsonObject();
            String id = location(row);
            var base = rarities.get(ArsenalEntry.Rarity.parse(row.get("rarity").getAsString()));
            int defense = row.has("defense") ? number(row, "defense", 160) : base.defense();
            int toughness = row.has("toughness") ? number(row, "toughness", 20) : (int) base.toughness();
            var bonus = Bonus.valueOf(row.get("bonus").getAsString().toUpperCase(Locale.ROOT));
            if (town.containsKey(id) || requip.putIfAbsent(id, new RequipSet(id, bonus, defense, toughness)) != null)
                throw new IllegalArgumentException("Duplicate Requip armour " + id);
        }
        var rewards = new LinkedHashMap<String, BossReward>();
        var rewardData = root.getAsJsonObject("boss_rewards");
        if (rewardData != null) for (var entry : rewardData.entrySet()) {
            var row = entry.getValue().getAsJsonObject();
            String armour = row.get("armour").getAsString();
            if (!town.containsKey(armour)) throw new IllegalArgumentException("Unknown armour reward " + armour);
            var arsenal = new LinkedHashMap<String, String>();
            row.getAsJsonObject("arsenal").entrySet().forEach(weapon ->
                    arsenal.put(weapon.getKey(), ResourceLocation.parse(weapon.getValue().getAsString()).toString()));
            rewards.put(entry.getKey(), new BossReward(armour, Map.copyOf(arsenal)));
        }
        return new ArmourCatalog(town, requip, rewards);
    }

    private static String location(JsonObject row) {
        return ResourceLocation.parse(row.get("id").getAsString()).toString();
    }

    private static int number(JsonObject row, String field, int max) {
        double value = row.get(field).getAsDouble();
        if (!Double.isFinite(value) || value != (int) value || value < 0 || value > max)
            throw new IllegalArgumentException("Invalid armour value " + field);
        return (int) value;
    }
}
