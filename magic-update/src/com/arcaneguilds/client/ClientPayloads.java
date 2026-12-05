package com.arcaneguilds.client;

import com.arcaneguilds.network.ModNetwork;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ClientPayloads {
    static CompoundTag state = new CompoundTag();
    static long syncedAt;
    static boolean open;
    private static long sequence;

    static void intent(String action, String school) {
        PacketDistributor.sendToServer(
                new ModNetwork.Intent(action, school, state.getInt("revision"), ++sequence));
    }

    public static void sync(CompoundTag t) {
        var mc = Minecraft.getInstance();
        state = t;
        syncedAt = mc.level == null ? 0 : mc.level.getGameTime();
        if (t.getBoolean("open")) open = true;
        if (mc.screen instanceof MagicChoiceScreen screen)
            screen.ack(t.getBoolean("enrollment_reply"));
    }

    public static void effect(CompoundTag t) {
        LedgerEffects.receive(t);
    }

    static void clear() {
        state = new CompoundTag();
        open = false;
        sequence = 0;
        LedgerEffects.clear();
    }
}
