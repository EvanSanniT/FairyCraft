package com.arcaneguilds.neoforge.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;

/** The few FTB Essentials calls our mixins need, looked up by name: the mod runs on the server but isn't built against. */
public final class FtbEssentials {
    private FtbEssentials() {}

    private static final String RESULT = "dev.ftb.mods.ftbessentials.util.TeleportPos$TeleportResult";

    /** Its "teleport failed, because" answer, shown to whoever typed the command. Null if this version has none. */
    public static Object failed(String why) {
        try {
            return Class.forName(RESULT).getMethod("failed", Component.class).invoke(null, Component.literal(why));
        } catch (ReflectiveOperationException e) {
            com.mojang.logging.LogUtils.getLogger().warn("FTB Essentials has changed: a teleport could not be refused", e);
            return null;
        }
    }

    public static boolean succeeded(Object result) {
        try {
            return result != null && (boolean) Class.forName(RESULT).getMethod("isSuccess").invoke(result);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    /** Whom the accepted request {@code id} takes someone to: the one who accepts a /tpa, the one who sent a /tpahere. */
    public static String destination(Map<UUID, ?> requests, ServerPlayer accepting, String id) {
        try {
            Object request = requests.get(UUID.fromString(id));
            if (request != null && (boolean) request.getClass().getMethod("here").invoke(request)) {
                Object source = request.getClass().getMethod("source").invoke(request);
                var p = accepting.server.getPlayerList().getPlayer((UUID) source.getClass().getMethod("getUuid").invoke(source));
                if (p != null) return p.getGameProfile().getName();
            }
        } catch (IllegalArgumentException | ReflectiveOperationException e) {
            // not a request it knows: it says so itself
        }
        return accepting.getGameProfile().getName();
    }
}
