package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.BalanceBands;
import com.arcaneguilds.magic.kit.ArmourCatalog;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.PowerUpDef;
import com.mojang.serialization.JsonOps;
import com.arcaneguilds.magic.kit.KitJson;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.PowerConfig;
import com.arcaneguilds.magic.kit.SchoolDef;
import com.arcaneguilds.magic.progress.ProgressionConfig;
import com.arcaneguilds.magic.progress.StatsConfig;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

import java.io.InputStreamReader;
import java.net.JarURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Loads the move and school data ({@code data/<ns>/magic/moves} and {@code .../schools}) on every
 * data load and {@code /reload}, and checks the two-move kit rule. Falls back to the bundled
 * classpath resources in unit tests and before the first server sync.
 */
public final class MagicKits {
    private MagicKits() {}

    private static volatile KitCatalog catalog = KitCatalog.empty();
    private static volatile KitCatalog clientCatalog = null;
    private static volatile KitCatalog bundledCache = null;
    private static volatile PowerConfig serverPower = null;
    private static volatile com.arcaneguilds.magic.kit.WeaponTuning serverWeapons;

    private static volatile ArmourCatalog serverArmour;

    public static ArmourCatalog armour() {
        var current = serverArmour;
        return current == null ? ArmourCatalog.bundled() : current;
    }

    public static com.arcaneguilds.magic.kit.WeaponTuning weapons() {
        var current = serverWeapons;
        return current == null ? com.arcaneguilds.magic.kit.WeaponTuning.bundled() : current;
    }
    private static volatile PowerConfig clientPower = null;
    private static volatile PowerConfig bundledPower = null;
    private static volatile ProgressionConfig serverProgression = null;
    private static volatile ProgressionConfig clientProgression = null;
    private static volatile ProgressionConfig bundledProgression = null;
    private static volatile StatsConfig serverStats = null;
    private static volatile StatsConfig clientStats = null;
    private static volatile StatsConfig bundledStats = null;
    private static volatile BalanceBands balanceBands = BalanceBands.DEFAULT;
    private static volatile Runnable onReload;

    public static void setOnReload(Runnable hook) {
        onReload = hook;
    }

    public static KitCatalog catalog() {
        return catalog;
    }

    /** Temporarily stages a validated catalog for a GameTest batch. */
    public static Runnable useCatalogForTests(KitCatalog fixture) {
        var previous = catalog;
        catalog = fixture;
        return () -> catalog = previous;
    }

    public static BalanceBands balanceBands() {
        return balanceBands;
    }

    /** Active power scale: server datapack -> client synced -> bundled classpath -> default. */
    public static PowerConfig power() {
        PowerConfig p = serverPower;
        if (p != null) return p;
        PowerConfig c = clientPower;
        if (c != null) return c;
        PowerConfig b = bundledPower();
        return b != null ? b : PowerConfig.DEFAULT;
    }

    public static void setClientPower(PowerConfig synced) {
        clientPower = synced;
    }

    /** Active XP & rank progression config: server -> client synced -> bundled -> default. */
    public static ProgressionConfig progression() {
        ProgressionConfig p = serverProgression;
        if (p != null) return p;
        ProgressionConfig c = clientProgression;
        if (c != null) return c;
        ProgressionConfig b = bundledProgression();
        return b != null ? b : ProgressionConfig.DEFAULT;
    }

    public static void setClientProgression(ProgressionConfig synced) {
        clientProgression = synced;
    }

    /** Active stats scaling config: server -> client synced -> bundled -> default. */
    public static StatsConfig stats() {
        StatsConfig s = serverStats;
        if (s != null) return s;
        StatsConfig c = clientStats;
        if (c != null) return c;
        StatsConfig b = bundledStats();
        return b != null ? b : StatsConfig.DEFAULT;
    }

    public static void setClientStats(StatsConfig synced) {
        clientStats = synced;
    }

    /** Returns the active server catalog, client-synced catalog, or bundled fallback (JUnit/client pre-join). */
    public static KitCatalog active() {
        if (!catalog.schools().isEmpty()) return catalog;
        var client = clientCatalog;
        if (client != null && !client.schools().isEmpty()) return client;
        return bundled();
    }

    public static void setClientCatalog(KitCatalog synced) {
        clientCatalog = synced == null ? null : synced;
    }

    public static void init() {
        dev.architectury.registry.ReloadListenerRegistry.register(
                PackType.SERVER_DATA, (ResourceManagerReloadListener) MagicKits::reload);
    }

    private static void reload(ResourceManager manager) {
        catalog = load(manager);
        serverPower = loadPower(manager);
        serverWeapons = com.arcaneguilds.magic.kit.WeaponTuning.load(manager);
        serverArmour = ArmourCatalog.load(manager);
        serverProgression = loadProgression(manager);
        serverStats = loadStats(manager);
        balanceBands = loadBalanceBands(manager);
        UnisonRaids.reload(manager);
        var log = LogUtils.getLogger();
        log.info("FairyCraft magic: {} moves, {} of {} schools enabled (mageMaxHp={}, monsterBonus={}x, maxLv={}, ptsPerLv={})",
                catalog.moves().size(), catalog.enabled().size(), catalog.schools().size(),
                serverPower.mageMaxHealth(), serverPower.monsterBonus(), serverProgression.maxLevel(),
                serverStats.pointsPerLevel());
        catalog.warnings().forEach(w -> log.warn("FairyCraft magic: {}", w));
        catalog.problems().forEach(p -> log.error("FairyCraft magic: {}", p));
        if (onReload != null) onReload.run();
    }

    private static BalanceBands loadBalanceBands(ResourceManager manager) {
        try {
            var res = manager.getResource(com.arcaneguilds.core.ArcaneGuilds.id("magic/balance.json"));
            if (res.isPresent()) {
                try (var reader = res.get().openAsReader()) {
                    var json = JsonParser.parseReader(reader).getAsJsonObject();
                    com.arcaneguilds.magic.balance.FairFights.reload(json);
                    return BalanceBands.parse(json);
                }
            }
        } catch (Exception ex) {
            LogUtils.getLogger().warn("FairyCraft magic/balance.json skipped: {}", ex.getMessage());
        }
        try {
            return BalanceBands.bundled();
        } catch (Exception ex) {
            LogUtils.getLogger().warn("FairyCraft bundled balance.json skipped: {}", ex.getMessage());
            return BalanceBands.DEFAULT;
        }
    }

    static StatsConfig loadStats(ResourceManager manager) {
        try {
            var res = manager.getResource(com.arcaneguilds.core.ArcaneGuilds.id("magic/stats.json"));
            if (res.isPresent()) {
                try (var reader = res.get().openAsReader()) {
                    return StatsConfig.parse(JsonParser.parseReader(reader).getAsJsonObject());
                }
            }
        } catch (Exception ex) {
            LogUtils.getLogger().warn("FairyCraft magic/stats.json skipped: {}", ex.getMessage());
        }
        return bundledStats();
    }

    public static synchronized StatsConfig bundledStats() {
        if (bundledStats != null) return bundledStats;
        try (var in = MagicKits.class.getClassLoader().getResourceAsStream("data/arcaneguilds/magic/stats.json")) {
            if (in != null) {
                try (var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    bundledStats = StatsConfig.parse(JsonParser.parseReader(reader).getAsJsonObject());
                    return bundledStats;
                }
            }
        } catch (Exception ex) {
            LogUtils.getLogger().warn("FairyCraft bundled stats.json skipped: {}", ex.getMessage());
        }
        bundledStats = StatsConfig.DEFAULT;
        return bundledStats;
    }

    static ProgressionConfig loadProgression(ResourceManager manager) {
        try {
            var res = manager.getResource(com.arcaneguilds.core.ArcaneGuilds.id("magic/progression.json"));
            if (res.isPresent()) {
                try (var reader = res.get().openAsReader()) {
                    return ProgressionConfig.parse(JsonParser.parseReader(reader).getAsJsonObject());
                }
            }
        } catch (Exception ex) {
            LogUtils.getLogger().warn("FairyCraft magic/progression.json skipped: {}", ex.getMessage());
        }
        return bundledProgression();
    }

    public static synchronized ProgressionConfig bundledProgression() {
        if (bundledProgression != null) return bundledProgression;
        try (var in = MagicKits.class.getClassLoader().getResourceAsStream("data/arcaneguilds/magic/progression.json")) {
            if (in != null) {
                try (var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    bundledProgression = ProgressionConfig.parse(JsonParser.parseReader(reader).getAsJsonObject());
                    return bundledProgression;
                }
            }
        } catch (Exception ex) {
            LogUtils.getLogger().warn("FairyCraft bundled progression.json skipped: {}", ex.getMessage());
        }
        bundledProgression = ProgressionConfig.DEFAULT;
        return bundledProgression;
    }

    static PowerConfig loadPower(ResourceManager manager) {
        try {
            var res = manager.getResource(com.arcaneguilds.core.ArcaneGuilds.id("magic/power.json"));
            if (res.isPresent()) {
                try (var reader = res.get().openAsReader()) {
                    return PowerConfig.parse(JsonParser.parseReader(reader).getAsJsonObject());
                }
            }
        } catch (Exception ex) {
            LogUtils.getLogger().warn("FairyCraft magic/power.json skipped: {}", ex.getMessage());
        }
        return bundledPower();
    }

    public static synchronized PowerConfig bundledPower() {
        if (bundledPower != null) return bundledPower;
        try (var in = MagicKits.class.getClassLoader().getResourceAsStream("data/arcaneguilds/magic/power.json")) {
            if (in != null) {
                try (var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    bundledPower = PowerConfig.parse(JsonParser.parseReader(reader).getAsJsonObject());
                    return bundledPower;
                }
            }
        } catch (Exception ex) {
            LogUtils.getLogger().warn("FairyCraft bundled power.json skipped: {}", ex.getMessage());
        }
        bundledPower = PowerConfig.DEFAULT;
        return bundledPower;
    }

    static KitCatalog load(ResourceManager manager) {
        List<String> errors = new ArrayList<>();
        Map<String, MoveDef> moves = new LinkedHashMap<>();
        Map<String, SchoolDef> schools = new LinkedHashMap<>();
        read(manager, "magic/moves", errors, (id, json) -> moves.put(id, KitJson.move(id, json)));
        read(manager, "magic/schools", errors, (id, json) -> schools.put(id, KitJson.school(id, json)));
        Map<String, PowerUpDef> powerUps = new LinkedHashMap<>();
        read(manager, "magic/powerups", errors,
                (id, json) -> powerUps.put(id, PowerUpDef.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow()));
        return new KitCatalog(moves, schools, powerUps, errors);
    }

    /** Loads the shipped classpath {@code data/arcaneguilds/magic} JSONs without needing a MinecraftServer. */
    public static synchronized KitCatalog bundled() {
        if (bundledCache != null) return bundledCache;
        List<String> errors = new ArrayList<>();
        Map<String, MoveDef> moves = new TreeMap<>();
        Map<String, SchoolDef> schools = new TreeMap<>();
        readClasspath("data/arcaneguilds/magic/moves", errors,
                (id, json) -> moves.put(id, KitJson.move(id, json)));
        readClasspath("data/arcaneguilds/magic/schools", errors,
                (id, json) -> schools.put(id, KitJson.school(id, json)));
        Map<String, PowerUpDef> powerUps = new TreeMap<>();
        readClasspath("data/arcaneguilds/magic/powerups", errors,
                (id, json) -> powerUps.put(id, PowerUpDef.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow()));
        bundledCache = new KitCatalog(moves, schools, powerUps, errors);
        return bundledCache;
    }

    public interface Entry {
        void accept(String id, com.google.gson.JsonObject json);
    }

    public static void read(ResourceManager manager, String folder, List<String> errors, Entry entry) {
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

    public static void readClasspath(String folder, List<String> errors, Entry entry) {
        try {
            ClassLoader cl = MagicKits.class.getClassLoader();
            Enumeration<URL> urls = cl.getResources(folder);
            while (urls.hasMoreElements()) {
                URL url = urls.nextElement();
                String protocol = url.getProtocol();
                if ("file".equals(protocol)) {
                    Path dir = Path.of(url.toURI());
                    if (!Files.isDirectory(dir)) continue;
                    try (var stream = Files.list(dir)) {
                        for (Path p : stream.sorted().toList()) {
                            String name = p.getFileName().toString();
                            if (!name.endsWith(".json")) continue;
                            String id = "arcaneguilds:" + name.substring(0, name.length() - 5);
                            try (var reader = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
                                entry.accept(id, JsonParser.parseReader(reader).getAsJsonObject());
                            } catch (Exception ex) {
                                errors.add(p + " skipped: " + ex.getMessage());
                            }
                        }
                    }
                } else if ("jar".equals(protocol)) {
                    JarURLConnection conn = (JarURLConnection) url.openConnection();
                    String prefix = folder.endsWith("/") ? folder : folder + "/";
                    try (JarFile jar = conn.getJarFile()) {
                        var names = new TreeMap<String, JarEntry>();
                        var entries = jar.entries();
                        while (entries.hasMoreElements()) {
                            JarEntry je = entries.nextElement();
                            if (!je.isDirectory() && je.getName().startsWith(prefix) && je.getName().endsWith(".json"))
                                names.put(je.getName(), je);
                        }
                        for (var e : names.entrySet()) {
                            String file = e.getKey().substring(prefix.length());
                            if (file.contains("/")) continue;
                            String id = "arcaneguilds:" + file.substring(0, file.length() - 5);
                            try (var reader = new InputStreamReader(jar.getInputStream(e.getValue()), StandardCharsets.UTF_8)) {
                                entry.accept(id, JsonParser.parseReader(reader).getAsJsonObject());
                            } catch (Exception ex) {
                                errors.add(e.getKey() + " skipped: " + ex.getMessage());
                            }
                        }
                    }
                }
            }
        } catch (Exception ex) {
            errors.add(folder + " classpath scan skipped: " + ex.getMessage());
        }
    }

    /** The loaded (or bundled) data for a move id ({@code arcaneguilds:ice_make_lance}), or null. */
    public static MoveDef def(String id) {
        return id == null ? null : active().move(id);
    }

    /** Step 2.8: the role of a magic (by school id), NONE when unknown. */
    public static com.arcaneguilds.magic.kit.MagicRole role(String schoolId) {
        if (schoolId == null || schoolId.isEmpty()) return com.arcaneguilds.magic.kit.MagicRole.NONE;
        var s = active().schools().get(schoolId);
        return s == null ? com.arcaneguilds.magic.kit.MagicRole.NONE : s.role();
    }

    /** Step 2.8: the role of a mage's magic. */
    public static com.arcaneguilds.magic.kit.MagicRole role(MagicData d) {
        if (d == null || !d.hasChosen()) return com.arcaneguilds.magic.kit.MagicRole.NONE;
        // Step 2.10 (Evan, Dec 9): a full transformation (or soul) can have its own power type.
        if (d.formRole != null && d.formRole != com.arcaneguilds.magic.kit.MagicRole.NONE) return d.formRole;
        return role(d.schoolId());
    }
}
