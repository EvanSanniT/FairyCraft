package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.LoadTestMeter;
import com.arcaneguilds.quest.QuestWorld;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Fills one server with simulated players in stages and measures how long its ticks take at each. Run with
 * {@code :neoforge:runCrowdTestServer}; docs/CROWD-TEST.md says how to read it. It reports numbers and never fails on them,
 * because they depend on the machine.
 */
@GameTestHolder("arcaneguilds_crowd")
@PrefixGameTestTemplate(false)
public final class CrowdTest {
    private static final int VIEW = 8, SIMULATION = 6;                        // server.properties.example
    private static final int JOIN_EVERY = 4, SETTLE = 400, SETTLE_MOST = 6000;
    /** An overloaded server is not waited for longer than this, in nanoseconds: five minutes to load land, two to measure. */
    private static final long WAIT_MOST = 300_000_000_000L, MEASURE_MOST = 120_000_000_000L;
    private static final boolean PREPARE = Boolean.getBoolean("fairycraft.crowd.prepare");
    private static final int[] STAGES = Arrays.stream(System.getProperty("fairycraft.crowd.players", "50,100,200").split(","))
            .mapToInt(s -> Integer.parseInt(s.trim())).sorted().toArray();
    private static final int TICKS = Integer.getInteger("fairycraft.crowd.seconds", 60) * 20;

    private final MinecraftServer server;
    private final List<CrowdBot> bots = new ArrayList<>();
    private final StringBuilder report = new StringBuilder();
    private final Random random = new Random(161_803);
    private int stage = -1;
    private long joinedAt, joinedNanos, startedAt, startedNanos, packets, bytes, worstBacklog;
    private boolean measuring, done;
    private Runnable pace = () -> {};
    private LoadTestMeter meter;
    private ServerLoadClock clock;
    private Sampler sampler;

    private CrowdTest(MinecraftServer server) {
        this.server = server;
    }

    @GameTest(template = "empty", batch = "crowd", timeoutTicks = 2_000_000)
    public static void crowd(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var rules = server.getGameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(true, server);
        rules.getRule(GameRules.RULE_RANDOMTICKING).set(3, server);
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        server.overworld().setDayTime(18_000);                                 // midnight: the most monsters
        server.getPlayerList().setViewDistance(VIEW);
        server.getPlayerList().setSimulationDistance(SIMULATION);
        var test = new CrowdTest(server);
        if (PREPARE) {
            markHub(server);
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "fc quest setup");
        } else {
            PrivateBattleLoadTest.keepTime(server, pace -> test.pace = pace);
        }
        // Not helper.onEachTick: it keeps an entry for every tick up to the time limit and walks them all each tick, 40 ms here.
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Pre.class, new Consumer<ServerTickEvent.Pre>() {
            @Override
            public void accept(ServerTickEvent.Pre e) {                        // inside the measured tick, like real connections
                test.pace.run();
                test.tick();
                if (!test.done) return;
                NeoForge.EVENT_BUS.unregister(this);
                test.bots.forEach(b -> server.getPlayerList().remove(b.player));
                helper.succeed();
            }
        });
    }

    /** Some saves of the Fiore hub lack the lodestones of fiore_v15.json, which tell the quest world where it is. */
    private static void markHub(MinecraftServer server) {
        int[][] lodestones = {{0, -15}, {-157, -58}, {135, -18}, {62, -109}, {-2, 90}, {123, 152}};
        var level = server.overworld();
        if (!level.getBlockState(new BlockPos(0, 63, -15)).is(Blocks.LODESTONE)) return;
        for (int[] at : lodestones) level.setBlockAndUpdate(new BlockPos(at[0], 63, at[1]), Blocks.LODESTONE.defaultBlockState());
    }

    private void tick() {
        if (done) return;
        long now = server.getTickCount();
        for (var bot : bots) bot.tick(now);
        if (PREPARE && QuestWorld.busy()) {
            if (now % 100 == 0) server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "fc quest setup status");
            return;
        }
        if (measuring) {
            worstBacklog = Math.max(worstBacklog, CrowdBot.BACKLOG.get());
            if (now - startedAt > TICKS || System.nanoTime() - startedNanos > MEASURE_MOST) finishStage();
            return;
        }
        if (stage < 0) stage = PREPARE ? STAGES.length - 1 : 0;
        if (bots.size() < STAGES[stage]) {
            if (now % JOIN_EVERY == 0) join();
            joinedAt = now;
            joinedNanos = System.nanoTime();
            return;
        }
        long waited = now - joinedAt;
        boolean late = waited >= SETTLE_MOST || System.nanoTime() - joinedNanos > WAIT_MOST;
        if (waited < SETTLE || !late && now % 20 != 0) return;
        long unsettled = bots.stream().filter(b -> !b.settled()).count();
        if (unsettled > 0 && !late) return;
        if (PREPARE) {
            if (waited < SETTLE_MOST / 2) return;                              // they walk about, so the land they will cross is made
            server.saveEverything(false, true, true);
            LogUtils.getLogger().info("CROWD world ready, {} players still waiting for land", unsettled);
            done = true;
            return;
        }
        if (unsettled > 0) report.append(unsettled).append(" players were still waiting for land.\n");
        startStage(now);
    }

    /** Of ten players four are in town, three hunt in parties, two travel far out and one duels. */
    private void join() {
        int i = bots.size(), ten = i / 10;
        var level = server.overworld();
        CrowdBot bot = switch (i % 10) {
            case 0, 1, 2, 3 -> new CrowdBot(server, i, CrowdBot.Role.TOWN, street());
            case 4, 5, 6 -> new CrowdBot(server, i, CrowdBot.Role.FIGHT, CrowdBot.dryLand(level, ten / 2 * 0.63, 5200).add(i % 10, 1, ten % 2 * 3));
            case 7, 8 -> new CrowdBot(server, i, CrowdBot.Role.EXPLORE, CrowdBot.dryLand(level, (ten * 2 + i % 2) * 2.4, 6000).add(0, 1, 0));
            default -> new CrowdBot(server, i, CrowdBot.Role.DUEL, CrowdBot.dryLand(level, 0.3 + ten / 2 * 0.63, 5600).add(ten % 2 * 8, 1, 0));
        };
        if (bot.role == CrowdBot.Role.DUEL && ten % 2 == 1) bot.fights(bots.get(i - 10));
        bots.add(bot);
    }

    /** A spot in the open near the middle of the map, where the city's main streets are. */
    private Vec3 street() {
        var level = server.overworld();
        var best = new BlockPos(0, 400, 0);
        for (int i = 0; i < 12; i++) {                                         // the lowest of a few is a street and not a roof
            int x = random.nextInt(241) - 120, z = random.nextInt(241) - 120;
            level.getChunk(x >> 4, z >> 4);
            var at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (at.getY() < best.getY() && level.getFluidState(at.below()).isEmpty()) best = at;
        }
        return Vec3.atBottomCenterOf(best);
    }

    private void startStage(long now) {
        System.gc();
        meter = new LoadTestMeter(TICKS + 1);
        bots.forEach(b -> meter.addConnected(b.player));
        clock = new ServerLoadClock(server, meter, () -> 0);
        packets = CrowdBot.PACKETS.get();
        bytes = CrowdBot.BYTES.get();
        worstBacklog = 0;
        startedAt = now;
        startedNanos = System.nanoTime();
        clock.start();
        sampler = new Sampler(server.getRunningThread());
        sampler.start();
        measuring = true;
    }

    private void finishStage() {
        double seconds = (System.nanoTime() - startedNanos) / 1e9;
        clock.stop();
        meter.stop();
        sampler.interrupt();
        measuring = false;
        System.gc();
        var runtime = Runtime.getRuntime();
        int entities = 0, chunks = 0;
        var kinds = new HashMap<String, Integer>();
        for (var level : server.getAllLevels()) {
            chunks += level.getChunkSource().getLoadedChunksCount();
            for (var entity : level.getAllEntities()) {
                entities++;
                kinds.merge(entity.getType().toShortString(), 1, Integer::sum);
            }
        }
        report.append(String.format(Locale.ROOT, """
                ## %d players

                %.1f updates a second (20 is full speed) over %.0f seconds.
                %d entities, %d chunks loaded, %.1f GB of memory in use after a clean-up.
                Sent %.0f packets and %.1f Mbit a second in all; at most %d packets waiting; %d could not be encoded.
                Most common entities: %s

                %s
                | Where the server's time went | Share |
                | --- | ---: |
                %s
                """, bots.size(), meter.samples() / seconds, seconds, entities, chunks,
                (runtime.totalMemory() - runtime.freeMemory()) / 1e9,
                (CrowdBot.PACKETS.get() - packets) / seconds, (CrowdBot.BYTES.get() - bytes) * 8 / seconds / 1e6,
                worstBacklog, CrowdBot.FAILED.get(),
                kinds.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(8)
                        .map(e -> e.getKey() + " " + e.getValue()).toList(),
                meter.report(), sampler.report()));
        LogUtils.getLogger().info("\n===== CROWD TEST =====\n{}===== END CROWD TEST =====", report);
        try {
            Files.writeString(Path.of("crowd-test.md"), report);
        } catch (IOException e) {
            LogUtils.getLogger().warn("Could not write crowd-test.md", e);
        }
        if (++stage < STAGES.length) return;
        // The world is a throwaway copy. Closing it properly while land is still being made once span forever in ChunkMap.processUnloads.
        LogUtils.getLogger().info("CROWD test finished");
        Runtime.getRuntime().halt(0);
    }

    /** Looks at what the server thread is doing 50 times a second. Waiting for the next tick is left out. */
    private static final class Sampler extends Thread {
        private final Thread target;
        private final Map<String, Integer> seen = new HashMap<>();
        private int busy;

        Sampler(Thread target) {
            super("Crowd sampler");
            this.target = target;
            setDaemon(true);
        }

        @Override
        public void run() {
            try {
                while (true) {
                    sleep(20);
                    look(target.getStackTrace());
                }
            } catch (InterruptedException e) {
                // the stage is over
            }
        }

        private synchronized void look(StackTraceElement[] stack) {
            var here = new HashSet<String>();
            for (var frame : stack) {
                String type = frame.getClassName(), method = frame.getMethodName();
                if (type.startsWith("com.arcaneguilds") && !type.startsWith("com.arcaneguilds.neoforge.test")) here.add("(everything FairyCraft does)");
                if (method.contains("keepTime")) return;
                if (type.startsWith("com.arcaneguilds.neoforge.test")) here.add("(all of the simulated players' own work)");
                else if (type.startsWith("com.arcaneguilds") || type.startsWith("net.minecraft") || type.startsWith("net.neoforged.neoforge")) here.add(type.substring(type.lastIndexOf('.') + 1) + "." + method);
            }
            if (here.isEmpty()) return;
            busy++;
            here.forEach(name -> seen.merge(name, 1, Integer::sum));
        }

        synchronized String report() {
            var out = new StringBuilder();
            seen.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())).limit(45)
                    .forEach(e -> out.append(String.format(Locale.ROOT, "| %s | %.0f%% |%n", e.getKey(), 100.0 * e.getValue() / Math.max(1, busy))));
            return out.toString();
        }
    }
}
