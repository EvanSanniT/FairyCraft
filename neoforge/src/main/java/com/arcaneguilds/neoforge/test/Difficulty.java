package com.arcaneguilds.neoforge.test;

import net.minecraft.server.MinecraftServer;

/**
 * Tests run side by side, so one that needs Normal difficulty (on Peaceful, mobs can't hurt players) must not set it
 * back while another still needs it. Each {@link #normal} is paired with a {@link #release}; the last release
 * restores what the server had.
 */
final class Difficulty {
    private static int holders;
    private static net.minecraft.world.Difficulty before;

    private Difficulty() {}

    static void normal(MinecraftServer server) {
        if (holders++ == 0) before = server.getWorldData().getDifficulty();
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
    }

    static void release(MinecraftServer server) {
        if (holders > 0 && --holders == 0 && before != null) server.setDifficulty(before, true);
    }
}
