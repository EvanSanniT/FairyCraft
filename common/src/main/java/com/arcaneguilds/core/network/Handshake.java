package com.arcaneguilds.core.network;

import com.arcaneguilds.core.ArcaneGuilds;
import com.mojang.logging.LogUtils;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;

import io.netty.buffer.ByteBuf;

import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Turns away clients whose FairyCraft build differs from the server's. A client sends its
 * protocol, version and loader right after joining; a wrong build, or no answer within 10 s
 * (an older FairyCraft or none), gets a disconnect screen naming the version to install.
 * The singleplayer host and GameTest players are never checked.
 */
public final class Handshake {
    private Handshake() {}

    public static final int TIMEOUT_TICKS = 200;

    public record Hello(int protocol, String version, String loader) implements CustomPacketPayload {
        static final Type<Hello> TYPE = new Type<>(ArcaneGuilds.id("hello"));
        static final StreamCodec<ByteBuf, Hello> CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, Hello::protocol,
                        ByteBufCodecs.stringUtf8(64), Hello::version,
                        ByteBufCodecs.stringUtf8(16), Hello::loader,
                        Hello::new);

        public Type<Hello> type() {
            return TYPE;
        }
    }

    private static final Map<UUID, Integer> pending = new ConcurrentHashMap<>();
    private static final Set<UUID> verified = ConcurrentHashMap.newKeySet();

    /** This game's own build. */
    public static BuildCheck.Build local() {
        String version = Platform.getMod("arcaneguilds").getVersion();
        return new BuildCheck.Build(BuildCheck.PROTOCOL, version, Platform.isFabric() ? "Fabric" : "NeoForge");
    }

    static void register() {
        NetworkManager.registerReceiver(
                NetworkManager.c2s(),
                Hello.TYPE,
                Hello.CODEC,
                (m, c) -> c.queue(() -> {
                    if (c.getPlayer() instanceof ServerPlayer p)
                        received(p, new BuildCheck.Build(m.protocol, m.version, m.loader));
                }));
    }

    /** Client side, on joining a world: tell the server which build this is. */
    public static void hello() {
        if (!NetworkManager.canServerReceive(Hello.TYPE.id())) return;
        var b = local();
        NetworkManager.sendToServer(new Hello(b.protocol(), b.version(), b.loader()));
    }

    static void received(ServerPlayer p, BuildCheck.Build client) {
        if (exempt(p)) return;
        String why = BuildCheck.verdict(local(), client);
        if (why != null) {
            kick(p, why);
            return;
        }
        pending.remove(p.getUUID());
        verified.add(p.getUUID());
    }

    public static void join(ServerPlayer p) {
        if (exempt(p) || verified.contains(p.getUUID())) return;
        pending.put(p.getUUID(), p.server.getTickCount() + TIMEOUT_TICKS);
    }

    public static void quit(ServerPlayer p) {
        pending.remove(p.getUUID());
        verified.remove(p.getUUID());
    }

    public static void tick(MinecraftServer server) {
        if (pending.isEmpty() || server.getTickCount() % 20 != 0) return;
        int now = server.getTickCount();
        pending.entrySet().removeIf(e -> {
            if (e.getValue() > now) return false;
            var p = server.getPlayerList().getPlayer(e.getKey());
            if (p != null) kick(p, BuildCheck.verdict(local(), null));
            return true;
        });
    }

    public static void clear() {
        pending.clear();
        verified.clear();
    }

    /** Whether the server is still waiting to hear this player's build (for GameTests). */
    public static boolean waitingFor(ServerPlayer p) {
        return pending.containsKey(p.getUUID());
    }

    static boolean exempt(ServerPlayer p) {
        return p.server instanceof GameTestServer || p.server.isSingleplayerOwner(p.getGameProfile());
    }

    private static void kick(ServerPlayer p, String why) {
        LogUtils.getLogger().info("FairyCraft: turned away {}: {}", p.getGameProfile().getName(), why);
        p.connection.disconnect(Component.literal(why));
    }
}
