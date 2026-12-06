package com.arcaneguilds.magic.client.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Loads and caches spell shapes from {@code assets/arcaneguilds/vfx_models/<name>.json}. */
public final class FxModels {
    private FxModels() {}

    private static final Map<String, FxModel> CACHE = new HashMap<>();
    private static final FxModel MISSING = new FxModel(java.util.List.of());

    /** The named model, or an empty one (logged once) if it is missing or broken. */
    public static FxModel get(String name) {
        FxModel model = CACHE.get(name);
        if (model != null) return model;
        var id = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "vfx_models/" + name + ".json");
        try (var reader =
                new InputStreamReader(
                        Minecraft.getInstance().getResourceManager().open(id), StandardCharsets.UTF_8)) {
            model = FxModel.parse(reader);
        } catch (IOException | RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().error("Spell shape {} failed to load", id, e);
            model = MISSING;
        }
        CACHE.put(name, model);
        return model;
    }

    /** Forget loaded shapes (on resource reload). */
    public static void clear() {
        CACHE.clear();
    }
}
