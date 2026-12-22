package com.arcaneguilds.quest;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.world.spirit.SpiritWorld;
import com.arcaneguilds.world.tartaros.Tartaros;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Step 4.14: one fight at a time in the town arena, for the Magnolia Magic Cup and the Wizard Saint seats. Staff set the
 * middle of its floor with {@code /fc quest place cup_arena 24}. Both mages are brought in, duel, and go back to exactly
 * where they stood. Where they came from is saved with them, so a log-out or a restart never strands anyone here.
 */
public final class Arena {
    private Arena() {}

    public static final String PLACE = "cup_arena";
    private static final String HOME = "arcaneguilds.arena_home";
    /** Blocks each mage starts from the middle, and the pause before they go home. */
    private static final double APART = 7;
    private static final int LEAVE_TICKS = 20 * 4;

    private static boolean busy;
    private static final Map<UUID, Long> LEAVING = new HashMap<>();

    static void init() {
        PlayerEvent.PLAYER_JOIN.register(Arena::home);
        LifecycleEvent.SERVER_STOPPED.register(s -> {
            busy = false;
            LEAVING.clear();
        });
    }

    public static boolean busy() {
        return busy;
    }

    /** Why this mage can't be brought to a fight right now, or null. */
    public static String refusal(ServerPlayer p) {
        if (!p.isAlive()) return "is down";
        if (p.isCreative() || p.isSpectator()) return "isn't in survival mode";
        if (Duels.inDuel(p)) return "is in another duel";
        if (PracticeArena.active(p)) return "is in the practice arena";
        if (Tartaros.contains(p)) return "is in Tartaros";
        if (SpiritWorld.contains(p)) return "is in the Spirit World";
        return null;
    }

    /**
     * Brings two mages in and starts their duel; {@code after} gets the winner, or null for a draw. False if the arena
     * is busy or isn't set, or either can't come.
     */
    public static boolean bout(ServerPlayer a, ServerPlayer b, Consumer<UUID> after) {
        var place = QuestPlaces.of(a.server).get(PLACE);
        if (busy || place == null || a == b || refusal(a) != null || refusal(b) != null) return false;
        var level = a.server.getLevel(place.dimension());
        if (level == null) return false;
        Vec3 mid = place.pos().getBottomCenter();
        remember(a);
        remember(b);
        a.teleportTo(level, mid.x - APART, mid.y, mid.z, -90, 0);
        b.teleportTo(level, mid.x + APART, mid.y, mid.z, 90, 0);
        busy = true;
        UUID ia = a.getUUID(), ib = b.getUUID();
        boolean on = Duels.match(a, b, mid, winner -> {
            busy = false;
            long due = level.getServer().getTickCount() + LEAVE_TICKS;
            LEAVING.put(ia, due);
            LEAVING.put(ib, due);
            after.accept(winner);
        });
        if (!on) {
            busy = false;
            home(a);
            home(b);
        }
        return on;
    }

    static void tick(MinecraftServer server) {
        if (LEAVING.isEmpty()) return;
        long now = server.getTickCount();
        for (var e : Map.copyOf(LEAVING).entrySet()) {
            if (now < e.getValue()) continue;
            LEAVING.remove(e.getKey());
            var p = server.getPlayerList().getPlayer(e.getKey());
            if (p != null) home(p);
        }
    }

    private static void remember(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        if (extra.contains(HOME)) return;              // called again before going home: the first spot is the real one
        var t = new CompoundTag();
        t.putString("dim", p.level().dimension().location().toString());
        t.putDouble("x", p.getX());
        t.putDouble("y", p.getY());
        t.putDouble("z", p.getZ());
        t.putFloat("yaw", p.getYRot());
        t.putFloat("pitch", p.getXRot());
        extra.put(HOME, t);
    }

    /** Sends a mage back to where they were before their fight, healed; nothing if they weren't brought here. */
    static void home(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        if (!extra.contains(HOME) || Duels.inDuel(p)) return;
        var t = extra.getCompound(HOME);
        extra.remove(HOME);
        LEAVING.remove(p.getUUID());
        var level = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim"))));
        if (level == null) level = p.server.overworld();
        p.teleportTo(level, t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getFloat("yaw"), t.getFloat("pitch"));
        p.resetFallDistance();
        if (p.isAlive()) p.setHealth(p.getMaxHealth());
    }
}
