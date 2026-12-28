package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.LoadTestMeter;
import com.arcaneguilds.magic.PowerUps;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.world.tartaros.CubeRunRules;
import com.arcaneguilds.world.tartaros.CubeRuns;
import com.arcaneguilds.world.tartaros.GateBosses;
import com.arcaneguilds.world.tartaros.GateDemon;
import com.arcaneguilds.world.tartaros.Tartaros;
import com.arcaneguilds.world.tartaros.TartarosBuilds;
import com.mojang.logging.LogUtils;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Ten connected mages in four parties, each fighting a live gate boss in its own copy of the Cube, while a fifth party
 * opens another copy, and the last copies are still being raised, in the middle of it all. Run with {@code :neoforge:runLoadTestServer}.
 */
@GameTestHolder("arcaneguilds_load")
@PrefixGameTestTemplate(false)
public final class PrivateBattleLoadTest {
    private static final int TICKS = 1200, WARMUP = 100, FIFTH_PARTY = WARMUP + 600, BUILDING = 3000;
    private static final int[] PARTIES = {3, 3, 2, 2};
    private static final List<School> SCHOOLS = List.of(
            School.FIRE_DRAGON_SLAYER, School.WATER, School.ICE_MAKE, School.LIGHTNING, School.CELESTIAL_SPIRIT,
            School.SWORD_MAGIC, School.DEMON, School.SKY_GOD_SLAYER, School.CARD_MAGIC, School.WIND);

    /** Real players come one after another, and each party opens its copy a little after the last. */
    private static final int JOIN_EVERY = 10, OPEN_EVERY = 40;

    private record Party(int run, List<LoadTest.Mage> mages, AABB arena) {}

    /** The whole run, one step a tick. The copies go up in the background first; parties come once five stand. */
    private static final class Fight {
        final GameTestHelper helper;
        final MinecraftServer server;
        final LoadTestMeter meter = new LoadTestMeter(TICKS);
        final ServerLoadClock clock;
        final List<ServerPlayer> waiting = new ArrayList<>(), all = new ArrayList<>();
        final List<Party> parties = new ArrayList<>();
        final StringBuilder opening = new StringBuilder();
        ServerPlayer fifth;
        long ready = -1, began = -1, worst;
        int bossTicks;

        Fight(GameTestHelper helper) {
            this.helper = helper;
            server = helper.getLevel().getServer();
            clock = new ServerLoadClock(server, meter, () -> 0);
            for (int k = 1; k <= CubeRunRules.MAX_RUNS; k++) CubeRuns.end(server, k);
        }

        void tick() {
            long now = helper.getTick();
            for (var player : all) {
                player.connection.chunkSender.onChunkBatchReceivedByClient(9);   // as a client answers, so chunks keep flowing
                player.doTick();
            }
            if (ready < 0) {
                if (now > 20) worst = Math.max(worst, server.getTickTimesNanos()[(server.getTickCount() - 1) % 100]);
                for (int k = 1; k <= PARTIES.length + 1; k++) if (!Tartaros.built(server, k)) return;
                ready = now;
                opening.append(String.format(Locale.ROOT, "| Worst tick while five copies were raised (%d ticks) | %.1f |%n", now, worst / 1e6));
                return;
            }
            if (all.size() <= SCHOOLS.size()) {
                if ((now - ready) % JOIN_EVERY == 0) gather();
                return;
            }
            if (parties.size() < PARTIES.length) {
                if ((now - ready) % OPEN_EVERY == 0) openParty();
                if (parties.size() == PARTIES.length) began = now;
                return;
            }
            fight(now - began);
        }

        /** One more mage joins, standing with their party. The last to come leads the fifth party. */
        void gather() {
            int i = all.size();
            if (i == SCHOOLS.size()) {
                all.add(fifth = join(helper, SCHOOLS.get(0), 400));
                return;
            }
            int party = 0, first = 0;
            while (i >= first + PARTIES[party]) first += PARTIES[party++];
            all.add(join(helper, SCHOOLS.get(i), party * 60 + i - first));
        }

        void openParty() {
            int first = 0;
            for (var party : parties) first += party.mages.size();
            var members = all.subList(first, first + PARTIES[parties.size()]);
            int run = open(members.getFirst());
            for (var friend : members.subList(1, members.size()))
                helper.assertTrue(CubeRuns.join(friend, members.getFirst()), "The party joins its leader");
            var spot = TartarosBuilds.BUILDS.layout(server).spot("arena_0_entry").offset(CubeRunRules.offsetX(run), 0, 0);
            Vec3 home = spot.getBottomCenter();
            List<LoadTest.Mage> mages = new ArrayList<>();
            for (var member : members) {
                member.hasChangedDimension();
                member.getAbilities().invulnerable = true;   // the bosses fight back; the test is about cost, not survival
                member.teleportTo(member.serverLevel(), home.x, home.y, home.z, 0, 0);
                mages.add(LoadTest.ready(member, home, WARMUP, all.indexOf(member)));
                meter.addBot(member);
            }
            parties.add(new Party(run, mages, new AABB(spot).inflate(24, 12, 24)));
        }

        int open(ServerPlayer leader) {
            long start = System.nanoTime();
            int run = CubeRuns.start(leader);
            opening.append(String.format(Locale.ROOT, "| Opening private copy %d | %.1f |%n", run, (System.nanoTime() - start) / 1e6));
            helper.assertTrue(run > 0, "The leader gets a private copy");
            return run;
        }

        void fight(long tick) {
            if (tick == WARMUP) {
                clock.start();
                ModNetwork.setEffectSinkForTest(LoadTestMeter::effect);
            }
            if (tick == FIFTH_PARTY) open(fifth);
            if (tick == WARMUP + TICKS + 1) {
                clock.stop();
                meter.stop();
                ModNetwork.setEffectSinkForTest(null);
                finish();
                return;
            }
            if (tick <= WARMUP) return;
            for (var party : parties) {
                List<GateDemon> demons = GateBosses.activeIn(party.run);
                if (!demons.isEmpty()) bossTicks++;
                for (var demon : demons) if (demon.getHealth() < demon.getMaxHealth() / 2) demon.setHealth(demon.getMaxHealth());
                for (var mage : party.mages) LoadTest.drive(mage, demons, party.arena, tick);
            }
        }

        void finish() {
            LogUtils.getLogger().info("\n===== PRIVATE BATTLES =====\n| Server stopped for | ms |\n| --- | ---: |\n{}\n{}"
                    + "\nBoss fights ran {}% of the time.\n===== END PRIVATE BATTLES =====",
                    opening, meter.report(), bossTicks * 100 / (TICKS * parties.size()));
            for (var party : parties) for (var mage : party.mages) {
                Casting.clear(mage.player);
                PowerUps.stop(mage.player, false);
            }
            for (int k = 1; k <= CubeRunRules.MAX_RUNS; k++) CubeRuns.end(server, k);
            for (var player : all) server.getPlayerList().remove(player);
            helper.assertTrue(meter.samples() == TICKS, "Expected precisely " + TICKS + " server tick samples");
            helper.assertTrue(meter.casts() >= 150 && meter.hits() > 0, "Expected the parties to fight");
            helper.assertTrue(bossTicks >= TICKS * parties.size() * 9 / 10, "Every party has a live boss to fight");
            helper.assertTrue(meter.tickMax() < 500, "Opening a private copy must not stop the server");
            helper.assertTrue(meter.tickP95() < 25, "Server tick p95 must be under 25 ms");
            helper.succeed();
        }
    }

    @GameTest(template = "empty", batch = "load-test-private", timeoutTicks = BUILDING + WARMUP + TICKS + 400)
    public static void tenMagesInFourPrivateBattles(GameTestHelper helper) {
        helper.assertTrue(Boolean.getBoolean("fairycraft.loadTest"), "Run via :neoforge:runLoadTestServer");
        var fight = new Fight(helper);
        keepTime(fight.server, helper::onEachTick);
        helper.onEachTick(fight::tick);
    }

    /**
     * The GameTest server ticks as fast as it can, which piles chunk loading and saving into single ticks. This holds it
     * to a real server's 20 ticks a second, waiting between ticks so the wait is in no measurement. The server also has to
     * believe it: it only spreads chunk saving over ticks when it thinks the next tick is due.
     */
    static void keepTime(MinecraftServer server, Consumer<Runnable> eachTick) {
        long[] due = {System.nanoTime()};
        var nextTick = ObfuscationReflectionHelper.findField(MinecraftServer.class, "nextTickTimeNanos");
        eachTick.accept(() -> server.tell(new TickTask(server.getTickCount(), () -> {
            due[0] = Math.max(due[0] + 50_000_000, System.nanoTime() - 50_000_000);
            server.managedBlock(() -> System.nanoTime() >= due[0]);
            try {
                nextTick.setLong(server, Util.getNanos());
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        })));
    }

    private static ServerPlayer join(GameTestHelper helper, School school, int dx) {
        var player = MagicTrainingTests.survivalPlayer(helper);
        LoadTest.arm(helper, player, school);
        var at = helper.absolutePos(new BlockPos(1, 1, 1));
        player.teleportTo(helper.getLevel(), at.getX() + dx, at.getY(), at.getZ(), 0, 0);
        return player;
    }
}
