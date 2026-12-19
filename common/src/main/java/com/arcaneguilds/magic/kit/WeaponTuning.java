package com.arcaneguilds.magic.kit;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.progress.Mastery;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public record WeaponTuning(Map<ArsenalEntry.Kind, Attack> kinds, Map<ArsenalEntry.Rarity, Double> rarities,
                           int comboTimeout, double finisherKnockback, int markTicks, double markDamage,
                           int requipWindow, double requipDamage, int requipCooldown,
                           int fireTicks, int iceTicks, double arcRange, double arcDamage, double shotSpeed,
                           Map<String, Profile> profiles) {
    public record Attack(double damage, double rate, double reach, int combo, double lastMultiplier,
                         int lastTargets, int slowTicks, int mana, String art) {
        public Attack {
            if (damage <= 0 || rate <= 0 || reach <= 0 || lastTargets <= 0)
                throw new IllegalArgumentException("Weapon damage, attack rate, reach and target limit must be positive");
        }

        public int cooldown() { return Math.max(1, (int) Math.round(20 / rate)); }
    }

    public enum Perk {
        NONE, KEEN, PIERCE, REPEL, BURN, CHILL, SHOCK, DEMON, PRECISION, VENOM;

        public String id() { return name().toLowerCase(Locale.ROOT); }
    }

    public record Profile(double damage, double rate, double reach, Perk perk) {
        public static final Profile DEFAULT = new Profile(1, 1, 1, Perk.NONE);
    }

    public record Stats(double damage, double rate, double reach, Perk perk) {
        public int cooldown() { return Math.max(1, (int) Math.round(20 / rate)); }
    }

    public Stats stats(ArsenalEntry entry, int level) {
        var kind = kinds.get(entry.weapon().kind());
        var profile = profiles.getOrDefault(entry.id(), Profile.DEFAULT);
        int mastery = Math.clamp(level, 1, Mastery.MAX_LEVEL) - 1;
        int rarity = profile == Profile.DEFAULT ? 0 : entry.rarity().ordinal();
        int handling = profile == Profile.DEFAULT ? 0 : mastery;
        return new Stats(
                kind.damage() * profile.damage() * rarities.get(entry.rarity()) * (1 + Mastery.DAMAGE_PER_LEVEL * mastery),
                kind.rate() * profile.rate() * (1 + .025 * rarity + .02 * handling),
                kind.reach() * profile.reach() * (1 + .02 * rarity + .015 * handling), profile.perk());
    }

    private static class Bundled {
        static final WeaponTuning VALUE = read();
        private static WeaponTuning read() {
            try (var input = WeaponTuning.class.getResourceAsStream("/data/arcaneguilds/magic/weapons.json");
                 var reader = new InputStreamReader(java.util.Objects.requireNonNull(input), StandardCharsets.UTF_8)) {
                return parse(JsonParser.parseReader(reader).getAsJsonObject(), Map.of());
            } catch (Exception ex) {
                throw new IllegalStateException("Missing or invalid bundled weapons.json", ex);
            }
        }
    }

    public static WeaponTuning bundled() { return Bundled.VALUE; }

    public static WeaponTuning load(ResourceManager manager) {
        try {
            var resource = manager.getResource(ArcaneGuilds.id("magic/weapons.json"));
            if (resource.isPresent()) {
                try (var reader = resource.get().openAsReader()) {
                    return parse(JsonParser.parseReader(reader).getAsJsonObject(), bundled().profiles());
                }
            }
        } catch (Exception ex) {
            com.mojang.logging.LogUtils.getLogger().warn("FairyCraft weapons.json skipped", ex);
        }
        return bundled();
    }

    private static WeaponTuning parse(JsonObject root, Map<String, Profile> inheritedProfiles) {
        var kinds = new EnumMap<ArsenalEntry.Kind, Attack>(ArsenalEntry.Kind.class);
        var rarities = new EnumMap<ArsenalEntry.Rarity, Double>(ArsenalEntry.Rarity.class);
        for (var kind : ArsenalEntry.Kind.values()) {
            var row = root.getAsJsonObject("kinds").getAsJsonObject(kind.id());
            if (row == null && kind == ArsenalEntry.Kind.CARD) {
                kinds.put(kind, new Attack(5, 1.6, 16, 0, 1, 1, 0, 1, ""));
                continue;
            }
            kinds.put(kind, new Attack(number(row, "damage"), number(row, "rate"), number(row, "reach"), ticks(row, "combo"),
                    number(row, "last_multiplier"), ticks(row, "last_targets"), ticks(row, "slow_ticks"),
                    ticks(row, "mana"), row.get("art").getAsString()));
        }
        for (var rarity : ArsenalEntry.Rarity.values())
            rarities.put(rarity, number(root.getAsJsonObject("rarities"), rarity.name().toLowerCase(java.util.Locale.ROOT)));
        var profiles = new HashMap<>(inheritedProfiles);
        var entries = root.getAsJsonObject("profiles");
        if (entries != null) for (var entry : entries.entrySet()) {
            var row = entry.getValue().getAsJsonObject();
            var perk = Perk.valueOf(row.get("perk").getAsString().toUpperCase(Locale.ROOT));
            profiles.put(entry.getKey(), new Profile(multiplier(row, "damage"), multiplier(row, "rate"),
                    multiplier(row, "reach"), perk));
        }
        return new WeaponTuning(Map.copyOf(kinds), Map.copyOf(rarities), ticks(root, "combo_timeout"),
                number(root, "finisher_knockback"), ticks(root, "mark_ticks"), number(root, "mark_damage"),
                ticks(root, "requip_window"), number(root, "requip_damage"), ticks(root, "requip_cooldown"),
                ticks(root, "fire_ticks"), ticks(root, "ice_ticks"), number(root, "arc_range"),
                number(root, "arc_damage"), number(root, "shot_speed"), Map.copyOf(profiles));
    }

    private static double multiplier(JsonObject row, String field) {
        double value = number(row, field);
        if (value < .75 || value > 1.35) throw new IllegalArgumentException("Invalid weapon profile " + field);
        return value;
    }

    private static int ticks(JsonObject object, String key) { return (int) number(object, key); }

    private static double number(JsonObject object, String key) {
        double value = object.get(key).getAsDouble();
        if (!Double.isFinite(value) || value < 0 || value > 2000)
            throw new IllegalArgumentException("Invalid weapon value " + key);
        return value;
    }
}
