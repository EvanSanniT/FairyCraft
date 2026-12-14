package com.arcaneguilds.magic.kit;

import com.arcaneguilds.core.ArcaneGuilds;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;

public record WeaponTuning(Map<ArsenalEntry.Kind, Attack> kinds, Map<ArsenalEntry.Rarity, Double> rarities,
                           int comboTimeout, double finisherKnockback, int markTicks, double markDamage,
                           int requipWindow, double requipDamage, int requipCooldown,
                           int fireTicks, int iceTicks, double arcRange, double arcDamage, double shotSpeed) {
    public record Attack(double damage, double rate, double reach, int combo, double lastMultiplier,
                         int lastTargets, int slowTicks, int mana, String art) {
        public Attack {
            if (damage <= 0 || rate <= 0 || reach <= 0 || lastTargets <= 0)
                throw new IllegalArgumentException("Weapon damage, attack rate, reach and target limit must be positive");
        }

        public int cooldown() { return Math.max(1, (int) Math.round(20 / rate)); }
    }

    private static class Bundled {
        static final WeaponTuning VALUE = read();
        private static WeaponTuning read() {
            try (var input = WeaponTuning.class.getResourceAsStream("/data/arcaneguilds/magic/weapons.json");
                 var reader = new InputStreamReader(java.util.Objects.requireNonNull(input), StandardCharsets.UTF_8)) {
                return parse(JsonParser.parseReader(reader).getAsJsonObject());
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
                    return parse(JsonParser.parseReader(reader).getAsJsonObject());
                }
            }
        } catch (Exception ex) {
            com.mojang.logging.LogUtils.getLogger().warn("FairyCraft weapons.json skipped", ex);
        }
        return bundled();
    }

    private static WeaponTuning parse(JsonObject root) {
        var kinds = new EnumMap<ArsenalEntry.Kind, Attack>(ArsenalEntry.Kind.class);
        var rarities = new EnumMap<ArsenalEntry.Rarity, Double>(ArsenalEntry.Rarity.class);
        for (var kind : ArsenalEntry.Kind.values()) {
            var row = root.getAsJsonObject("kinds").getAsJsonObject(kind.id());
            kinds.put(kind, new Attack(number(row, "damage"), number(row, "rate"), number(row, "reach"), ticks(row, "combo"),
                    number(row, "last_multiplier"), ticks(row, "last_targets"), ticks(row, "slow_ticks"),
                    ticks(row, "mana"), row.get("art").getAsString()));
        }
        for (var rarity : ArsenalEntry.Rarity.values())
            rarities.put(rarity, number(root.getAsJsonObject("rarities"), rarity.name().toLowerCase(java.util.Locale.ROOT)));
        return new WeaponTuning(Map.copyOf(kinds), Map.copyOf(rarities), ticks(root, "combo_timeout"),
                number(root, "finisher_knockback"), ticks(root, "mark_ticks"), number(root, "mark_damage"),
                ticks(root, "requip_window"), number(root, "requip_damage"), ticks(root, "requip_cooldown"),
                ticks(root, "fire_ticks"), ticks(root, "ice_ticks"), number(root, "arc_range"),
                number(root, "arc_damage"), number(root, "shot_speed"));
    }

    private static int ticks(JsonObject object, String key) { return (int) number(object, key); }

    private static double number(JsonObject object, String key) {
        double value = object.get(key).getAsDouble();
        if (!Double.isFinite(value) || value < 0 || value > 2000)
            throw new IllegalArgumentException("Invalid weapon value " + key);
        return value;
    }
}
