package com.arcaneguilds.client;

import com.arcaneguilds.network.ModNetwork;
import net.minecraft.client.Minecraft;

public final class ClientPayloads {
    private static ModNetwork.SyncMagic stats;

    private ClientPayloads() {}

    public static void openChoice() {
        Minecraft client = Minecraft.getInstance();
        if (!(client.screen instanceof MagicChoiceScreen)) {
            client.setScreen(new MagicChoiceScreen());
        }
    }

    public static void sync(ModNetwork.SyncMagic update) {
        stats = update;
    }

    static ModNetwork.SyncMagic stats() { return stats; }

    static void clear() { stats = null; }
}
