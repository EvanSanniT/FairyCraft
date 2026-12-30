package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.edolas.EdolasSpawn;

import com.arcaneguilds.world.edolas.warp.OutsideTravel;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The real FTB Essentials, held to our teleport rules. It isn't part of the build, so these pass without checking
 * anything unless its jar and FTB Library's are in {@code neoforge/build/gametest/mods}.
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class FtbTravelTests {
    private static ServerPlayer traveller(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setNoGravity(true);
        p.setInvulnerable(true);
        put(h, p, 1);
        EdolasSpawn.clearTimers(p);
        return p;
    }

    private static void put(GameTestHelper h, ServerPlayer p, int x) {
        var at = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(x, 2, 1)));
        p.teleportTo(h.getLevel(), at.x, at.y, at.z, 0, 0);
        p.setDeltaMovement(Vec3.ZERO);
    }

    private static void run(ServerPlayer p, String command, int level) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(level), command);
    }

    private static boolean missing(GameTestHelper h) {
        if (ModList.get().isLoaded("ftbessentials")) return false;
        h.succeed();
        return true;
    }

    @GameTest(template = "empty", batch = "ftb-travel", timeoutTicks = 400)
    public static void itsWarpsTakeOneSecondThenWaitFive(GameTestHelper h) {
        if (missing(h)) return;
        var p = traveller(h);
        run(p, "setwarp fc_test", 4);
        var warp = p.position();
        put(h, p, 7);
        var start = p.position();
        run(p, "warp fc_test", 0);
        h.assertTrue(EdolasSpawn.warmingUp(p), "the warm-up is ours to see");
        h.assertTrue(OutsideTravel.going(p).equals("Warping to fc_test"), "named by the warp, was: " + OutsideTravel.going(p));
        h.assertTrue(p.position().closerThan(start, 1), "not gone at once");
        h.startSequence().thenWaitUntil(() -> arrived(h, p, warp))
                .thenExecute(() -> {
                    String no = EdolasSpawn.refusal(p);
                    h.assertTrue(no != null && no.contains("teleport again in"), "/spawn has to wait too, was: " + no);
                    put(h, p, 7);
                    run(p, "warp fc_test", 0);
                    h.assertFalse(EdolasSpawn.warmingUp(p), "and so does the next warp");
                    EdolasSpawn.clearTimers(p);
                    EdolasSpawn.hurt(p, p.damageSources().playerAttack(traveller(h)));
                    run(p, "warp fc_test", 0);
                    h.assertFalse(EdolasSpawn.warmingUp(p), "no warp during a fight");
                    run(p, "delwarp fc_test", 4);
                    EdolasSpawn.clearTimers(p);
                }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "ftb-travel", timeoutTicks = 100)
    public static void itsWarpsCountTowardsTheKick(GameTestHelper h) {
        if (missing(h)) return;
        var p = traveller(h);
        run(p, "setwarp fc_kick", 4);
        for (int i = 0; i < 10; i++) run(p, "warp fc_kick", 0);
        run(p, "delwarp fc_kick", 4);
        h.runAfterDelay(5, () -> {
            h.assertTrue(p.hasDisconnected(), "ten tries kick");
            h.succeed();
        });
    }

    /** Ours do the same and more, and two of a name would answer each other's calls. */
    @GameTest(template = "empty", batch = "ftb-travel")
    public static void itsHomesMakeWayForOurs(GameTestHelper h) {
        if (missing(h)) return;
        var root = h.getLevel().getServer().getCommands().getDispatcher().getRoot();
        for (String c : new String[]{"home", "sethome", "delhome"}) {
            var names = root.getChild(c).getChildren().stream().map(n -> n.getName()).toList();
            h.assertTrue(names.equals(java.util.List.of("home")), "only our /" + c + ", was: " + names);
        }
        h.assertTrue(root.getChild("listhomes") == null, "and no list of homes nobody can reach");
        h.succeed();
    }

    /** Through its own file: it writes the homes, reads them back as the player joins, and we copy them. */
    @GameTest(template = "empty", batch = "ftb-travel")
    public static void itsHomesComeAlongAtLogin(GameTestHelper h) throws ReflectiveOperationException {
        if (missing(h)) return;
        var p = traveller(h);
        h.assertTrue(GemTests.names(p).isEmpty(), "none yet");
        var type = Class.forName("dev.ftb.mods.ftbessentials.util.FTBEPlayerData");
        Object data = ((java.util.Optional<?>) type.getMethod("getOrCreate", net.minecraft.world.entity.player.Player.class).invoke(null, p)).orElseThrow();
        Object homes = type.getMethod("homeManager").invoke(data);
        var read = homes.getClass().getMethod("readNBT", net.minecraft.nbt.CompoundTag.class);
        read.invoke(homes, GemTests.oldHomes(p.blockPosition()));
        type.getMethod("markDirty").invoke(data);
        type.getMethod("saveIfChanged").invoke(data);
        read.invoke(homes, new net.minecraft.nbt.CompoundTag());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(p));
        h.assertTrue(java.util.Set.copyOf(GemTests.names(p)).equals(java.util.Set.of("home", "my_base", "three")), "copied, was: " + GemTests.names(p));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ftb-travel", timeoutTicks = 400)
    public static void tpaTakesTheOneWhoAsked(GameTestHelper h) throws ReflectiveOperationException {
        tpa(h, false);
    }

    @GameTest(template = "empty", batch = "ftb-travel", timeoutTicks = 400)
    public static void tpahereTakesTheOneWhoAccepts(GameTestHelper h) throws ReflectiveOperationException {
        tpa(h, true);
    }

    private static void tpa(GameTestHelper h, boolean here) throws ReflectiveOperationException {
        if (missing(h)) return;
        var asks = traveller(h);
        var accepts = traveller(h);
        put(h, accepts, 7);
        var goes = here ? accepts : asks;
        var to = here ? asks : accepts;
        var requests = (java.util.Map<?, ?>) Class.forName("dev.ftb.mods.ftbessentials.commands.impl.teleporting.TPACommand")
                .getMethod("requests").invoke(null);
        var before = java.util.Set.copyOf(requests.keySet());
        run(asks, (here ? "tpahere " : "tpa ") + accepts.getGameProfile().getName(), 0);
        var sent = requests.keySet().stream().filter(id -> !before.contains(id)).findFirst();
        h.assertTrue(sent.isPresent(), "the request is sent");
        run(accepts, "tpaccept " + sent.get(), 0);
        h.assertTrue(OutsideTravel.going(goes).equals("Teleporting to " + to.getGameProfile().getName()),
                "names who they go to, was: " + OutsideTravel.going(goes));
        var there = to.position();
        h.startSequence().thenWaitUntil(() -> arrived(h, goes, there)).thenExecute(() -> {
            String no = EdolasSpawn.refusal(goes);
            h.assertTrue(no != null && no.contains("teleport again in"), "and waits before the next, was: " + no);
        }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "ftb-travel", timeoutTicks = 1200)
    public static void rtpLandsInTheWildsThreeTimes(GameTestHelper h) {
        if (missing(h)) return;
        var p = traveller(h);
        var level = p.serverLevel();
        var steps = h.startSequence();
        for (int i = 1; i <= 3; i++) {
            var from = new Vec3[1];
            steps = steps.thenExecute(() -> {
                EdolasSpawn.clearTimers(p);
                from[0] = p.position();
                var said = rtp(p, net.minecraft.world.level.block.Blocks.STONE);
                h.assertTrue(said.stream().noneMatch(m -> m.startsWith("ftbessentials.")), "in our words alone, was: " + said);
                h.assertTrue(said.contains("Warp wild in 1s. Don't move."), "with a countdown, was: " + said);
                h.assertTrue(OutsideTravel.going(p).equals("Warp wild"), "it starts, was: " + OutsideTravel.going(p));
            }).thenWaitUntil(() -> {
                pause();
                h.assertFalse(EdolasSpawn.warmingUp(p), "still on the way");
            }).thenExecute(() -> {
                double far = Math.hypot(p.getX(), p.getZ());
                h.assertFalse(p.position().closerThan(from[0], 1.5), "it goes somewhere");
                h.assertTrue(far >= 4999 && Math.abs(p.getX()) <= 8001 && Math.abs(p.getZ()) <= 8001, "past Fiore and inside the border, was " + p.position());
                h.assertTrue(com.arcaneguilds.quest.RandomTeleport.allows(level, p.blockPosition()), "clear of everything");
                var under = net.minecraft.core.BlockPos.containing(p.getX(), p.getY() - .5, p.getZ());
                h.assertTrue(under.equals(com.arcaneguilds.quest.RandomTeleport.surface(level, under.getX(), under.getZ())), "on open ground, was " + p.position());
            });
        }
        steps.thenExecute(() -> {
            EdolasSpawn.clearTimers(p);
            rtp(p, net.minecraft.world.level.block.Blocks.STONE);
            h.assertFalse(EdolasSpawn.warmingUp(p), "the fourth has to wait");
        }).thenSucceed();
    }

    /** Water wherever it looks: it gives up, says so, and the player stays with all three goes left. */
    @GameTest(template = "empty", batch = "ftb-travel", timeoutTicks = 200)
    public static void rtpOverWaterTakesNobodyAnywhere(GameTestHelper h) {
        if (missing(h)) return;
        var p = traveller(h);
        var start = p.position();
        for (int i = 0; i < 4; i++) {
            EdolasSpawn.clearTimers(p);
            var said = rtp(p, net.minecraft.world.level.block.Blocks.WATER);
            h.assertTrue(said.size() == 1 && said.getFirst().startsWith("No safe place turned up"), "one clear reason, was: " + said);
            h.assertFalse(EdolasSpawn.warmingUp(p), "no warm-up");
        }
        h.assertTrue(p.position().equals(start), "still there");
        h.succeed();
    }

    /** What the player reads, FTB Essentials' own words by their key. On the Fiore map with its border. The spot is picked while the command runs, so other tests never see either. */
    private static java.util.List<String> rtp(ServerPlayer p, net.minecraft.world.level.block.Block top) {
        var border = p.server.overworld().getWorldBorder();
        double size = border.getSize();
        // It only takes ground above y 0, and the test world is flat at -60: give the land it looks at some height.
        java.util.function.Consumer<net.neoforged.neoforge.event.level.ChunkEvent.Load> hill = e -> {
            var c = e.getChunk();
            if (e.getLevel() != p.server.overworld() || Math.abs(c.getPos().x) > 501 || Math.abs(c.getPos().z) > 501) return;
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++)
                c.setBlockState(c.getPos().getBlockAt(x, 70, z), top.defaultBlockState(), false);
        };
        com.arcaneguilds.quest.QuestWorld.hub(true);
        border.setSize(16000);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.level.ChunkEvent.Load.class, hill);
        var sent = ((io.netty.channel.embedded.EmbeddedChannel) p.connection.getConnection().channel()).outboundMessages();
        p.connection.resumeFlushing();                          // held back until the tick ends otherwise
        sent.clear();
        try {
            run(p, "rtp", 0);
        } finally {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(hill);
            com.arcaneguilds.quest.QuestWorld.hub(false);
            border.setSize(size);
        }
        return sent.stream().filter(net.minecraft.network.protocol.game.ClientboundSystemChatPacket.class::isInstance)
                .map(m -> ((net.minecraft.network.protocol.game.ClientboundSystemChatPacket) m).content())
                .map(c -> c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t ? t.getKey() : c.getString()).toList();
    }

    /** Its warm-up runs on the real clock, and test ticks can run far faster: hold each tick back while waiting. */
    private static void pause() {
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void arrived(GameTestHelper h, ServerPlayer p, Vec3 there) {
        pause();
        h.assertTrue(p.position().closerThan(there, 1.5), "arrives, was at " + p.position() + " and not " + there);
    }
}
