package com.arcaneguilds.magic.cosmetic;

import com.arcaneguilds.core.network.ModNetwork;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Grand entrances (Evan's pick, Dec 27): what everyone near sees when a mage arrives from a warp. Only a show: nothing is
 * hurt, pushed or changed, so it is safe in the spawn city too. Earned like the spell styles (docs/magic/grand-entrances.md).
 */
public final class Entrances {
    private Entrances() {}

    public static final String PHASE = "entrance";
    /** The land has to be on screen before anything lands on it. */
    private static final int WAIT = 8;
    private static final double RANGE = 64;

    private static final Map<UUID, Integer> COMING = new HashMap<>();

    public static void init() {
        TickEvent.SERVER_POST.register(s -> {
            if (COMING.isEmpty()) return;
            COMING.entrySet().removeIf(e -> {
                if (s.getTickCount() < e.getValue()) return false;
                var p = s.getPlayerList().getPlayer(e.getKey());
                if (p != null) show(p);
                return true;
            });
        });
        PlayerEvent.PLAYER_QUIT.register(p -> COMING.remove(p.getUUID()));
    }

    /** A teleport of any kind just took this player somewhere. */
    public static void arrived(ServerPlayer p) {
        if (of(p) != null) COMING.put(p.getUUID(), p.server.getTickCount() + WAIT);
    }

    /** What this player shows on arrival, or null. Whoever can't be seen makes no entrance. */
    public static String of(ServerPlayer p) {
        String id = Wardrobe.picks(p).style().entrance();
        return id.isEmpty() || p.isSpectator() || p.isInvisible() ? null : id;
    }

    static void show(ServerPlayer p) {
        String id = of(p);
        if (id == null || !p.isAlive()) return;
        var t = new CompoundTag();
        t.putString("phase", PHASE);
        t.putInt("owner", p.getId());
        t.putString("entrance", id);
        t.putDouble("x", p.getX());
        t.putDouble("y", p.getY());
        t.putDouble("z", p.getZ());
        t.putFloat("yaw", p.getYRot());
        for (var viewer : p.serverLevel().players()) if (viewer.distanceToSqr(p) < RANGE * RANGE) ModNetwork.sendEffect(viewer, t.copy());
    }
}
