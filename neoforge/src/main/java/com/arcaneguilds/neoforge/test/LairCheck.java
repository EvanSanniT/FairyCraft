package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.LostSources;
import com.arcaneguilds.magic.TeacherSpawns;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.util.Comparator;

/**
 * Lost Magic playtest, natural lairs: on a normal (not flat) world, asks the natural spawner where each Lost Magic
 * teacher could appear (deep caves near spawn, mountain peaks at the nearest peak biome), logs it between
 * "===== LAIRS =====" markers and stops the server. Only with {@code -Dfairycraft.lairCheck=true}
 * ({@code :neoforge:runLairServer}); nothing is spawned or changed.
 */
@EventBusSubscriber(modid = ArcaneGuilds.MODID)
public final class LairCheck {
    private LairCheck() {}

    @SubscribeEvent
    public static void started(ServerStartedEvent e) {
        if (!Boolean.getBoolean("fairycraft.lairCheck")) return;
        MinecraftServer server = e.getServer();
        var level = server.overworld();
        StringBuilder out = new StringBuilder("source\twhere\tsearched near\tlair\n");
        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos peak = null;
        try {
            var found = level.findClosestBiome3d(h -> h.is(Biomes.JAGGED_PEAKS) || h.is(Biomes.FROZEN_PEAKS)
                    || h.is(Biomes.STONY_PEAKS), spawn.atY(200), 6400, 32, 64);
            if (found != null) peak = found.getFirst();
        } catch (Throwable t) {
            out.append("peak search failed: ").append(t).append('\n');
        }
        for (var s : LostSources.all().values().stream().sorted(Comparator.comparing(LostSources.Source::id)).toList()) {
            if (s.spawn() == null) continue;
            BlockPos centre = s.spawn().where().equals("peak") ? peak : spawn;
            if (centre == null) {
                out.append(s.key()).append('\t').append(s.spawn().where()).append("\t-\tno peak biome within 6400 blocks\n");
                continue;
            }
            for (int cx = (centre.getX() >> 4) - 7; cx <= (centre.getX() >> 4) + 7; cx++)
                for (int cz = (centre.getZ() >> 4) - 7; cz <= (centre.getZ() >> 4) + 7; cz++)
                    level.getChunk(cx, cz);
            BlockPos pos = null;
            int tries = 0;
            while (pos == null && tries++ < 20)
                pos = TeacherSpawns.place(level, centre, s.spawn(), s.kind().equals("dragon"));
            out.append(s.key()).append('\t').append(s.spawn().where()).append('\t').append(centre.toShortString())
                    .append('\t').append(pos == null ? "NONE in 20 tries" : pos.toShortString() + " (try " + tries + ")").append('\n');
        }
        // Peak diagnosis: why a peak lair is or isn't found, at three peak sites.
        out.append("peak-site\tsamples\ty>=180\tsturdy floor\troomy small\troomy big\tmax y\n");
        for (BlockPos from : java.util.List.of(spawn, spawn.offset(3000, 0, 0), spawn.offset(0, 0, -3000))) {
            BlockPos site = null;
            try {
                var f = level.findClosestBiome3d(h -> h.is(Biomes.JAGGED_PEAKS) || h.is(Biomes.FROZEN_PEAKS)
                        || h.is(Biomes.STONY_PEAKS), from.atY(200), 6400, 32, 64);
                if (f != null) site = f.getFirst();
            } catch (Throwable ignored) {
            }
            if (site == null) continue;
            for (int cx = (site.getX() >> 4) - 7; cx <= (site.getX() >> 4) + 7; cx++)
                for (int cz = (site.getZ() >> 4) - 7; cz <= (site.getZ() >> 4) + 7; cz++)
                    level.getChunk(cx, cz);
            var rng = level.getRandom();
            int samples = 400, high = 0, sturdy = 0, small = 0, big = 0, maxY = 0;
            for (int i = 0; i < samples; i++) {
                double a = rng.nextDouble() * Math.PI * 2, r = 32 + rng.nextDouble() * 64;
                int x = site.getX() + (int) (Math.cos(a) * r), z = site.getZ() + (int) (Math.sin(a) * r);
                int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                maxY = Math.max(maxY, y);
                var pos = new BlockPos(x, y, z);
                if (y < 180) continue;
                high++;
                if (level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) sturdy++;
                if (TeacherSpawns.roomyForTests(level, pos, false, false)) small++;
                if (TeacherSpawns.roomyForTests(level, pos, false, true)) big++;
            }
            out.append(site.toShortString()).append('\t').append(samples).append('\t').append(high).append('\t')
                    .append(sturdy).append('\t').append(small).append('\t').append(big).append('\t').append(maxY).append('\n');
        }
        LogUtils.getLogger().info("\n===== LAIRS =====\n{}===== END LAIRS =====", out);
        server.halt(false);
    }
}
