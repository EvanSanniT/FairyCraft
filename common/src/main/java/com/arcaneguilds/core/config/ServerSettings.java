package com.arcaneguilds.core.config;

import com.arcaneguilds.magic.School;
import com.mojang.logging.LogUtils;

import dev.architectury.platform.Platform;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Loads {@link ServerConfig} when a server starts and answers the questions gameplay asks of it. */
public final class ServerSettings {
    private ServerSettings() {}

    public static final String MAGIC_PVP_RULE = "arcaneguildsMagicPvP";

    /**
     * Game rule {@value #MAGIC_PVP_RULE} (default true). Each loader registers it at start-up,
     * because vanilla keeps the boolean rule factory package-private.
     */
    public static GameRules.Key<GameRules.BooleanValue> magicPvPRule;

    private static volatile ServerConfig current = ServerConfig.defaults(List.of());

    public static ServerConfig get() {
        return current;
    }

    public static List<String> schoolIds() {
        return Arrays.stream(School.values()).map(ServerSettings::key).toList();
    }

    /** A school's name in the config file: its id without the {@code arcaneguilds:} namespace. */
    public static String key(School school) {
        return school.id.substring(school.id.indexOf(':') + 1);
    }

    public static void load(MinecraftServer server) {
        var log = LogUtils.getLogger();
        var path = Platform.getConfigFolder().resolve(ServerConfig.FILE);
        var ids = schoolIds();
        var warnings = new ArrayList<String>();
        ServerConfig cfg = ServerConfig.defaults(ids);
        boolean rewrite = true;
        try {
            if (Files.exists(path)) {
                String text = Files.readString(path);
                cfg = ServerConfig.parse(text, ids, warnings);
                rewrite = ids.stream().anyMatch(id -> !text.contains(id)); // add schools new in this version
            }
            if (rewrite) {
                Files.createDirectories(path.getParent());
                Files.writeString(path, cfg.write());
            }
        } catch (IOException e) {
            log.warn("FairyCraft: could not read or write {}, using defaults", path, e);
        }
        for (String w : warnings) log.warn("FairyCraft {}: {}", ServerConfig.FILE, w);
        current = cfg;
        log.info("FairyCraft server settings: magicPvP={}, cooldown x{}, damage x{}, {} of {} schools on",
                cfg.magicPvP(), cfg.cooldownMultiplier(), cfg.damageMultiplier(),
                ids.stream().filter(cfg::schoolEnabled).count(), ids.size());
    }

    /** Swap the settings in place (GameTests). */
    public static void use(ServerConfig config) {
        current = config;
    }

    /** Back to defaults when the server stops, so the next singleplayer world starts clean. */
    public static void reset() {
        current = ServerConfig.defaults(List.of());
    }

    /** Magic may hit players: the config and the game rule both allow it (server PvP is checked by the caller). */
    public static boolean magicPvP(MinecraftServer server) {
        return current.magicPvP()
                && (magicPvPRule == null || server.getGameRules().getBoolean(magicPvPRule));
    }

    public static boolean schoolEnabled(School school) {
        return school == null || current.schoolEnabled(key(school));
    }

    public static double cooldownMultiplier() {
        return current.cooldownMultiplier();
    }

    public static double damageMultiplier() {
        return current.damageMultiplier();
    }
}
