package com.arcaneguilds.quest.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Optional client-side manifest hook ({@code arcaneguilds:textures/entity/quest/skin_pack.json}) so a local
 * resource pack can supply Classic or Slim replacement skins without committing third-party assets to Git.
 * When no pack supplies the manifest, every map is empty and the built-in original skins/layers render unchanged.
 */
public final class StorySkinPack {
    private static final Logger LOG = LogUtils.getLogger();
    static final ResourceLocation MANIFEST =
            ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/quest/skin_pack.json");

    public record Entry(String texture, boolean slim, boolean hideLayer, boolean hideExtra, float scale) {
        public Entry(String texture, boolean slim, boolean hideLayer, boolean hideExtra) {
            this(texture, slim, hideLayer, hideExtra, 1.0f);
        }

        public ResourceLocation location() {
            return ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/quest/pack/" + texture + ".png");
        }
    }

    private static volatile Map<String, Entry> residents = Map.of();
    private static volatile Map<String, Entry> fighters = Map.of();
    private static volatile Map<String, Entry> encounters = Map.of();

    private StorySkinPack() {}

    public static void reload(ResourceManager manager) {
        if (manager == null) {
            clear();
            return;
        }
        var found = manager.getResource(MANIFEST);
        if (found.isEmpty()) {
            clear();
            return;
        }
        try (var reader = new InputStreamReader(found.get().open(), StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            residents = parseSection(root, "residents", true);
            fighters = parseSection(root, "fighters", false);
            encounters = parseSection(root, "encounters", false);
            LOG.info("[FairyCraft] Loaded local story skin pack: {} residents, {} fighters, {} encounters",
                    residents.size(), fighters.size(), encounters.size());
        } catch (Exception e) {
            LOG.warn("[FairyCraft] Failed to load {}: {}", MANIFEST, e.toString());
            clear();
        }
    }

    static void clear() {
        residents = Map.of();
        fighters = Map.of();
        encounters = Map.of();
    }

    static Map<String, Entry> parseSection(JsonObject root, String section, boolean defaultHideLayer) {
        if (!root.has(section) || !root.get(section).isJsonObject()) return Map.of();
        var out = new HashMap<String, Entry>();
        for (var e : root.getAsJsonObject(section).entrySet()) {
            JsonElement val = e.getValue();
            if (!val.isJsonObject()) continue;
            var obj = val.getAsJsonObject();
            String tex = obj.has("texture") ? obj.get("texture").getAsString() : "";
            if (tex.isBlank() || !tex.matches("[a-z0-9_]+")) continue;
            boolean slim = obj.has("slim") && obj.get("slim").getAsBoolean();
            boolean hideLayer = obj.has("hide_layer") ? obj.get("hide_layer").getAsBoolean() : defaultHideLayer;
            boolean hideExtra = obj.has("hide_extra") && obj.get("hide_extra").getAsBoolean();
            float scale = obj.has("scale") ? Math.clamp(obj.get("scale").getAsFloat(), 0.45f, 1.6f) : 1.0f;
            out.put(e.getKey(), new Entry(tex, slim, hideLayer, hideExtra, scale));
        }
        return Map.copyOf(out);
    }

    /** Test/helper lookup by stable person ID. */
    public static Entry resident(String person) {
        return person == null ? null : residents.get(person);
    }

    /** Looks up an encounter override by exact stripped title first, then falls back to fighter look key. */
    public static Entry fighter(String customName, String look) {
        if (customName != null && !customName.isBlank()) {
            var exact = encounters.get(customName);
            if (exact != null) return exact;
        }
        return look == null ? null : fighters.get(look);
    }

    public static boolean hideResidentLayer(String person) {
        var e = resident(person);
        return e != null && e.hideLayer();
    }

    public static boolean hideResidentExtra(String person) {
        var e = resident(person);
        return e != null && e.hideExtra();
    }

    public static boolean hideFighterExtra(String customName, String look) {
        var e = fighter(customName, look);
        return e != null && e.hideExtra();
    }

    /** Installs parsed maps directly (unit tests only). */
    static void setForTests(Map<String, Entry> r, Map<String, Entry> f, Map<String, Entry> enc) {
        residents = Map.copyOf(r);
        fighters = Map.copyOf(f);
        encounters = Map.copyOf(enc);
    }
}
