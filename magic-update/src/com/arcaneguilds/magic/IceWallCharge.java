package com.arcaneguilds.magic;

import com.arcaneguilds.registry.ModRegistry;
import java.util.WeakHashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

public final class IceWallCharge {
    private record Hold(long start, ServerLevel level, MagicType type, boolean staff) {}
    private static final Map<ServerPlayer, Hold> HOLDS = new WeakHashMap<>();

    private IceWallCharge() {}

    static boolean active(ServerPlayer player) { return HOLDS.containsKey(player); }

    static void begin(ServerPlayer player, MagicData data, boolean staff) {
        HOLDS.put(player, new Hold(Spells.clock(player), player.serverLevel(), data.type(), staff));
        feedback(player, data, 0);
    }

    private static boolean valid(ServerPlayer player, Hold hold) {
        MagicData data = player.getData(ModRegistry.MAGIC);
        return player.isAlive() && !player.isSpectator() && player.serverLevel() == hold.level()
            && data.element() == Element.ICE && data.type() == hold.type()
            && (hold.type() != MagicType.HOLDER || Spells.hasFocus(player, Element.ICE));
    }

    public static void release(ServerPlayer player, boolean staff) {
        Hold hold = HOLDS.get(player);
        if (hold == null || hold.staff() != staff) return;
        HOLDS.remove(player);
        if (valid(player, hold)) {
            long elapsed = Spells.clock(player) - hold.start();
            Spells.finish(player, 1, stage(elapsed));
        }
    }

    public static void cancelKey(ServerPlayer player) {
        Hold hold = HOLDS.get(player);
        if (hold != null && !hold.staff()) clear(player);
    }

    static void clear(ServerPlayer player) { HOLDS.remove(player); }

    static void tick(ServerPlayer player) {
        Hold hold = HOLDS.get(player);
        if (hold == null) return;
        long elapsed = Spells.clock(player) - hold.start();
        if (!valid(player, hold) || elapsed > 1200 || hold.staff() &&
                (!player.isUsingItem() || player.getUsedItemHand() != InteractionHand.MAIN_HAND)) {
            clear(player);
        } else if (elapsed == 12 || elapsed == 24) {
            feedback(player, player.getData(ModRegistry.MAGIC), stage(elapsed));
        }
    }

    private static int stage(long ticks) { return (int) Math.clamp(ticks / 12, 0L, 2L); }

    private static void feedback(ServerPlayer player, MagicData data, int stage) {
        CastCircles.show(player, data, 1, true);
        int width = 3 + stage * 2 + (data.tier(1) == 2 ? 2 : 0);
        Spells.message(player, "message.arcaneguilds.wall_size", width, 2 + stage, 3 + 2 * stage);
    }
}
