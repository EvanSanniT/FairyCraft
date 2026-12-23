package com.arcaneguilds.quest;

import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure rules and JSON config for Part 2B boss rematches (Normal, Hard, Nightmare).
 * Loaded from {@code data/arcaneguilds/quest_rematch.json}.
 */
public record BossRematchRules(List<LevelDef> levels) {
    public static final int NORMAL = 1, HARD = 2, NIGHTMARE = 3;
    public static final double REPEAT_FLOOR = 0.1;

    public record LevelDef(int id, String name, double hpMult, double damageMult, int extraPatterns) {}

    public static final BossRematchRules DEFAULT = new BossRematchRules(List.of(
            new LevelDef(NORMAL, "Normal", 1.0, 1.0, 0),
            new LevelDef(HARD, "Hard", 1.5, 1.25, 1),
            new LevelDef(NIGHTMARE, "Nightmare", 2.0, 1.5, 2)
    ));

    private static volatile BossRematchRules active;
    private static volatile BossRematchRules bundled;

    public static BossRematchRules active() {
        var a = active;
        return a != null ? a : bundled();
    }

    public static BossRematchRules bundled() {
        var b = bundled;
        if (b == null) {
            try (InputStream in = BossRematchRules.class.getClassLoader()
                    .getResourceAsStream("data/arcaneguilds/quest_rematch.json")) {
                if (in != null) {
                    var json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                    b = parse(json);
                } else {
                    b = DEFAULT;
                }
            } catch (Exception ex) {
                b = DEFAULT;
            }
            bundled = b;
        }
        return b;
    }

    public static void reload(ResourceManager manager) {
        try {
            var res = manager.getResource(ResourceLocation.fromNamespaceAndPath("arcaneguilds", "quest_rematch.json"));
            if (res.isPresent()) {
                try (InputStream in = res.get().open()) {
                    var json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                    active = parse(json);
                    return;
                }
            }
        } catch (Exception ignored) {
        }
        active = DEFAULT;
    }

    static BossRematchRules parse(JsonObject root) {
        var out = new ArrayList<LevelDef>();
        if (root.has("levels")) {
            for (JsonElement e : root.getAsJsonArray("levels")) {
                var o = e.getAsJsonObject();
                out.add(new LevelDef(
                        o.get("id").getAsInt(),
                        o.get("name").getAsString(),
                        o.get("hp_mult").getAsDouble(),
                        o.get("damage_mult").getAsDouble(),
                        o.get("extra_patterns").getAsInt()
                ));
            }
        }
        return out.isEmpty() ? DEFAULT : new BossRematchRules(List.copyOf(out));
    }

    public LevelDef level(int id) {
        for (LevelDef l : levels) if (l.id == id) return l;
        return levels.get(0);
    }

    /** Normal (1) is open once the story boss is beaten; Hard (2) needs Normal; Nightmare (3) needs Hard. */
    public static boolean unlocked(int bestBeaten, int level) {
        if (level < NORMAL || level > NIGHTMARE) return false;
        return level == NORMAL || bestBeaten >= level - 1;
    }

    /** Once per UTC day the first rematch pays 100% XP; otherwise XP halves each run (floor 10%). */
    public static double xpShare(int priorRematchWins, boolean dailyFirst) {
        if (dailyFirst) return 1.0;
        return Math.max(REPEAT_FLOOR, Math.pow(0.5, Math.max(0, priorRematchWins)));
    }

    /** Jewel pays in full once per UTC day per player per boss quest. */
    public static int jewelPay(int baseJewel, boolean dailyFirst) {
        return dailyFirst ? Math.max(0, baseJewel) : 0;
    }

    /** First-win Hard keeps the boss's rarity band; Nightmare steps +1 band higher (capped at LEGENDARY). */
    public static Rarity rewardRarity(Rarity base, int level) {
        Rarity b = base == null ? Rarity.COMMON : base;
        if (level < NIGHTMARE) return b;
        Rarity[] all = Rarity.values();
        return all[Math.min(all.length - 1, b.ordinal() + 1)];
    }

    /** Maps quest difficulty rating to a rarity band when the quest itself doesn't carry a cache/satchel reward. */
    public static Rarity rarityForRating(int rating) {
        if (rating >= 400) return Rarity.LEGENDARY;
        if (rating >= 220) return Rarity.EPIC;
        if (rating >= 100) return Rarity.RARE;
        if (rating >= 40) return Rarity.UNCOMMON;
        return Rarity.COMMON;
    }

    public static String label(int level) {
        return switch (level) {
            case NORMAL -> "Normal";
            case HARD -> "Hard";
            case NIGHTMARE -> "Nightmare";
            default -> "";
        };
    }

    /** Special-attack cooldown multiplier derived from {@code extra_patterns}. */
    public double specialCooldownMult(int level) {
        int extra = Math.max(0, level(level).extraPatterns());
        return switch (extra) {
            case 0 -> 1.0;
            case 1 -> 0.75;
            default -> 0.55;
        };
    }
}
