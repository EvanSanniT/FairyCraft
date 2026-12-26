package com.arcaneguilds.crate;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.cosmetic.ShowPieces;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import dev.architectury.registry.ReloadListenerRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * What is in each crate: {@code data/arcaneguilds/crates/<id>.json}, which a datapack can replace. A crate whose file has
 * a mistake stays shut, and the log says why.
 */
public final class CrateTables {
    private CrateTables() {}

    private static volatile Map<CrateKind, CrateRules.Table> tables = Map.of();
    private static volatile Map<CrateKind, List<String>> problems = Map.of();

    static void init() {
        ReloadListenerRegistry.register(PackType.SERVER_DATA, (ResourceManagerReloadListener) CrateTables::load, ArcaneGuilds.id("crates"));
    }

    /** Reads every file again. */
    public static void load(ResourceManager files) {
        var good = new EnumMap<CrateKind, CrateRules.Table>(CrateKind.class);
        var bad = new EnumMap<CrateKind, List<String>>(CrateKind.class);
        for (var kind : CrateKind.values()) {
            var wrong = new ArrayList<String>();
            var file = files.getResource(ArcaneGuilds.id("crates/" + kind.id() + ".json"));
            if (file.isEmpty()) wrong.add("its file is missing");
            else try (var in = file.get().openAsReader()) {
                var table = CrateRules.read(JsonParser.parseReader(in).getAsJsonObject(), CrateTables::item, ShowPieces::is, wrong);
                if (wrong.isEmpty()) good.put(kind, table);
            } catch (Exception e) {
                wrong.add("its file can't be read: " + e.getMessage());
            }
            if (wrong.isEmpty()) continue;
            bad.put(kind, List.copyOf(wrong));
            LogUtils.getLogger().error("The {} stays shut: {}", kind.title, String.join("; ", wrong));
        }
        tables = good;
        problems = bad;
    }

    private static boolean item(String id) {
        var at = ResourceLocation.tryParse(id);
        return at != null && BuiltInRegistries.ITEM.containsKey(at);
    }

    /** The crate's prizes, or null while its file has a mistake. */
    public static CrateRules.Table get(CrateKind kind) {
        return tables.get(kind);
    }

    /** What is wrong, crate by crate. Empty when every file is fine. */
    public static Map<CrateKind, List<String>> problems() {
        return problems;
    }
}
