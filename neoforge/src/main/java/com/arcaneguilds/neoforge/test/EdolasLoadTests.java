package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasData;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * E1 exit gate: server ticks per second with 10 players spread across Edolas. Opt-in
 * ({@code -Dfairycraft.edolasTps=true}) because it generates a lot of terrain. It records the numbers
 * in {@code build/gametest/edolas-tps.txt} rather than failing, since the result depends on the machine.
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class EdolasLoadTests {
    static final int PLAYERS = 10, WARMUP = 1200, MEASURE = 600, SPREAD = 640;

    @GameTest(template = "empty", batch = "edolas-load", timeoutTicks = WARMUP + MEASURE + 200)
    public static void tenPlayersSpreadAcrossEdolas(GameTestHelper h) {
        if (!Boolean.getBoolean("fairycraft.edolasTps")) {
            h.succeed();
            return;
        }
        var server = h.getLevel().getServer();
        var edolas = server.getLevel(Edolas.LEVEL);
        var centre = EdolasData.get(server).arrival(edolas);
        List<ServerPlayer> players = new ArrayList<>();
        for (int i = 0; i < PLAYERS; i++) {
            var p = MagicTrainingTests.survivalPlayer(h);
            double a = 2 * Math.PI * i / PLAYERS;
            p.setNoGravity(true);
            p.teleportTo(edolas, centre.getX() + Math.cos(a) * SPREAD, 120, centre.getZ() + Math.sin(a) * SPREAD, 0, 0);
            p.hasChangedDimension();
            players.add(p);
        }
        long[] marks = new long[3];
        long[] work = new long[2];
        marks[0] = System.nanoTime();
        h.runAfterDelay(WARMUP, () -> {
            marks[1] = System.nanoTime();
            work[0] = server.getAverageTickTimeNanos();
        });
        h.runAfterDelay(WARMUP + MEASURE, () -> {
            marks[2] = System.nanoTime();
            work[1] = server.getAverageTickTimeNanos();
            double tpsWarm = WARMUP / ((marks[1] - marks[0]) / 1e9);
            double tpsSteady = MEASURE / ((marks[2] - marks[1]) / 1e9);
            String report = String.format(Locale.ROOT,
                    "players=%d spread=%d warmupTicks=%d tpsWhileGenerating=%.2f msptEndOfWarmup=%.1f "
                            + "steadyTicks=%d tpsSteady=%.2f msptSteady=%.1f loadedChunks=%d viewDistance=%d cpus=%d result=%s",
                    PLAYERS, SPREAD, WARMUP, Math.min(20, tpsWarm), work[0] / 1e6, MEASURE, Math.min(20, tpsSteady),
                    work[1] / 1e6, edolas.getChunkSource().getLoadedChunksCount(), server.getPlayerList().getViewDistance(),
                    Runtime.getRuntime().availableProcessors(), tpsSteady >= 19.5 ? "PASS" : "BELOW_19.5");
            com.mojang.logging.LogUtils.getLogger().info("[Edolas load] {}", report);
            try {
                Files.writeString(Path.of("edolas-tps.txt"), report + "\n");
            } catch (java.io.IOException e) {
                com.mojang.logging.LogUtils.getLogger().warn("could not write edolas-tps.txt", e);
            }
            players.forEach(p -> server.getPlayerList().remove(p));
            h.succeed();
        });
    }
}
