package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.KitJson;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.SchoolDef;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Loads the move and school data ({@code data/<ns>/magic/moves} and {@code .../schools}) on every
 * data load and {@code /reload}, and checks the two-move kit rule. Bad files and broken schools are
 * logged and left out; the server keeps running.
 */
public final class MagicKits {
    private MagicKits() {}

    private static volatile KitCatalog catalog = KitCatalog.empty();

    public static KitCatalog catalog() {
        return catalog;
    }

    public static void init() {
        dev.architectury.registry.ReloadListenerRegistry.register(
                PackType.SERVER_DATA, (ResourceManagerReloadListener) MagicKits::reload);
    }

    private static void reload(ResourceManager manager) {
        catalog = load(manager);
        var log = LogUtils.getLogger();
        log.info("FairyCraft magic: {} moves, {} of {} schools enabled",
                catalog.moves().size(), catalog.enabled().size(), catalog.schools().size());
        catalog.warnings().forEach(w -> log.warn("FairyCraft magic: {}", w));
        catalog.problems().forEach(p -> log.error("FairyCraft magic: {}", p));
    }

    static KitCatalog load(ResourceManager manager) {
        List<String> errors = new ArrayList<>();
        Map<String, MoveDef> moves = new LinkedHashMap<>();
        Map<String, SchoolDef> schools = new LinkedHashMap<>();
        read(manager, "magic/moves", errors, (id, json) -> moves.put(id, KitJson.move(id, json)));
        read(manager, "magic/schools", errors, (id, json) -> schools.put(id, KitJson.school(id, json)));
        return new KitCatalog(moves, schools, errors);
    }

    private interface Entry {
        void accept(String id, com.google.gson.JsonObject json);
    }

    private static void read(ResourceManager manager, String folder, List<String> errors, Entry entry) {
        // Sorted so the load order (and any duplicate warnings) are the same on every machine.
        var found = new TreeMap<ResourceLocation, net.minecraft.server.packs.resources.Resource>(
                manager.listResources(folder, rl -> rl.getPath().endsWith(".json")));
        for (var e : found.entrySet()) {
            String path = e.getKey().getPath();
            String id = e.getKey().getNamespace() + ":"
                    + path.substring(folder.length() + 1, path.length() - ".json".length());
            try (var reader = e.getValue().openAsReader()) {
                entry.accept(id, JsonParser.parseReader(reader).getAsJsonObject());
            } catch (Exception ex) {
                errors.add(e.getKey() + " skipped: " + ex.getMessage());
            }
        }
    }

    /** The loaded data for a built-in move, or null before the first load. */
    public static MoveDef def(Move m) {
        return catalog.move(m.id);
    }
}
