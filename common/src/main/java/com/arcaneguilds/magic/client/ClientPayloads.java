package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.network.ModNetwork;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

public final class ClientPayloads {
    static CompoundTag state = new CompoundTag();
    static long syncedAt;
    static boolean open;
    private static long sequence;

    static void intent(String action, String school) {
        dev.architectury.networking.NetworkManager.sendToServer(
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

    public static void catalog(CompoundTag t) {
        com.arcaneguilds.magic.MagicKits.setClientCatalog(com.arcaneguilds.magic.kit.KitCatalogNbt.read(t));
        com.arcaneguilds.magic.MagicKits.setClientPower(com.arcaneguilds.magic.kit.KitCatalogNbt.readPower(t));
        com.arcaneguilds.magic.MagicKits.setClientProgression(com.arcaneguilds.magic.kit.KitCatalogNbt.readProgression(t));
    }

    static void clear() {
        state = new CompoundTag();
        open = false;
        sequence = 0;
        LedgerEffects.clear();
        com.arcaneguilds.magic.MagicKits.setClientCatalog(null);
        com.arcaneguilds.magic.MagicKits.setClientPower(null);
        com.arcaneguilds.magic.MagicKits.setClientProgression(null);
    }
}
