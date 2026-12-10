package com.arcaneguilds.magic;

import net.minecraft.server.level.ServerPlayer;

/** Timed power-ups arrive in 3.7. An equipped power-up alone is never an active one. */
public final class PowerUps {
    private PowerUps() {}
    public static boolean active(ServerPlayer player) { return false; }
}
