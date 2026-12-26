package com.arcaneguilds.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

import java.util.Comparator;

/**
 * Land is loaded (or made) in the background before somebody is sent there. Asking for a chunk that isn't there yet
 * holds up the whole server until it is; a ticket and a little patience holds up nobody.
 */
public final class Ahead {
    private Ahead() {}

    private static final int KEEP = 20 * 20;
    private static final TicketType<ChunkPos> TICKET =
            TicketType.create("arcaneguilds_ahead", Comparator.comparingLong(ChunkPos::toLong), KEEP);

    /** Starts loading the chunks within {@code reach} chunks of {@code at}, and keeps them for {@value #KEEP} ticks. */
    public static void load(ServerLevel level, BlockPos at, int reach) {
        var c = new ChunkPos(at);
        level.getChunkSource().addRegionTicket(TICKET, c, reach, c);
    }

    /** Whether all of them are there. Never waits. */
    public static boolean ready(ServerLevel level, BlockPos at, int reach) {
        int x = at.getX() >> 4, z = at.getZ() >> 4;
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++)
                if (level.getChunkSource().getChunkNow(x + dx, z + dz) == null) return false;
        return true;
    }
}
