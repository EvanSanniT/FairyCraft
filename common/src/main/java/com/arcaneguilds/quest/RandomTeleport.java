package com.arcaneguilds.quest;

import com.arcaneguilds.land.LandData;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/**
 * Where a random teleport (FTB Essentials' /rtp) may land: out in the wilds, well past Fiore, and clear of everything
 * built or watched over. The other mod still rolls the spots; this says how far out and which of them will do. Every
 * check works from saved data and the land's own pattern, so a refused spot never makes the server load a chunk.
 */
public final class RandomTeleport {
    private RandomTeleport() {}

    /** On the Fiore map nobody lands nearer to the middle of the world than this: Fiore ends 500 blocks before it. */
    public static final int NEAREST = Provinces.OUTER + 500;
    /** Blocks kept clear round quest places, zones and guild land. */
    public static final int AWAY = 150;
    private static final int AWAY_CHUNKS = (AWAY + 15) / 16;
    /** The least room between the nearest and the farthest spot on the Fiore map, whatever the other mod's config says. */
    private static final int ROOM = 3000;

    /** The least distance from the middle of the world, in place of the configured {@code min}. */
    public static int nearest(ServerLevel level, int min) {
        return fiore(level) ? Math.max(min, NEAREST) : min;
    }

    /** The greatest distance, in place of the configured {@code max}: never past the corners of the world border. */
    public static int farthest(ServerLevel level, int min, int max) {
        if (!fiore(level)) return max;
        int least = nearest(level, min);
        var border = level.getWorldBorder();
        double corner = Math.hypot(Math.max(Math.abs(border.getMinX()), Math.abs(border.getMaxX())),
                Math.max(Math.abs(border.getMinZ()), Math.abs(border.getMaxZ())));
        return Math.max(least, (int) Math.min(Math.max(max, least + ROOM), corner));
    }

    /** Whether a spot will do. Only its x and z count. */
    public static boolean allows(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD) return true;
        int x = pos.getX(), z = pos.getZ();
        if (fiore(level) && Math.hypot(x, z) < NEAREST) return false;
        for (var s : QuestWorld.Data.get(level.getServer()).stands.values()) if (s.near(x, z, x, z, AWAY)) return false;
        var land = LandData.get(level.getServer());
        String dim = level.dimension().location().toString();
        int cx = x >> 4, cz = z >> 4;
        for (var zone : land.zones()) if (zone.box().touchesChunk(dim, cx, cz, AWAY_CHUNKS)) return false;
        for (int dx = -AWAY_CHUNKS; dx <= AWAY_CHUNKS; dx++)
            for (int dz = -AWAY_CHUNKS; dz <= AWAY_CHUNKS; dz++) if (land.owner(ChunkPos.asLong(cx + dx, cz + dz)) != null) return false;
        return !WildLands.seaOrLandmark(level, x, z, AWAY);
    }

    private static boolean fiore(ServerLevel level) {
        return level.dimension() == Level.OVERWORLD && QuestWorld.hub();
    }
}
