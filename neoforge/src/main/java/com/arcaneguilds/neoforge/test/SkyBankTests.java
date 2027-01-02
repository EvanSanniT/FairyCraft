package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.bank.SkyBank;
import com.arcaneguilds.world.bank.SkyBankRules;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import com.arcaneguilds.world.edolas.warp.WarpRules;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Sky Bank: it builds with its tellers, /warp bank goes there, and the pad, the wards and the protection work. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class SkyBankTests {
    /** Far from every other test, with room for the whole island. */
    static final BlockPos ANCHOR = new BlockPos(24000, 220, 24000);

    static void ensureBuilt(GameTestHelper h) {
        var server = h.getLevel().getServer();
        if (!ANCHOR.equals(SkyBank.anchor(server))) SkyBank.buildNow(server.overworld(), ANCHOR);
    }

    static ServerPlayer visitor(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        EdolasSpawn.clearTimers(p);
        return p;
    }

    @GameTest(template = "empty", batch = "sky_bank_1", timeoutTicks = 600)
    public static void theBankStandsWithItsTellers(GameTestHelper h) {
        var level = h.getLevel().getServer().overworld();
        // The other batch may have built it first, and villagers in chunks loaded this very tick can't be found yet:
        // load the place, then build a moment later.
        level.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL,
                new net.minecraft.world.level.ChunkPos(ANCHOR), 5, ANCHOR);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(net.minecraft.world.level.ChunkPos.rangeClosed(
                new net.minecraft.world.level.ChunkPos(ANCHOR), 3).allMatch(c -> level.areEntitiesLoaded(c.toLong())
                && level.isPositionEntityTicking(c.getWorldPosition())), "the place is loaded")).thenIdle(5).thenExecute(() -> {
            int pieces = SkyBank.buildNow(level, ANCHOR);
            h.assertTrue(pieces == 5, "all five pieces placed (" + pieces + ")");
            h.assertTrue(ANCHOR.equals(SkyBank.anchor(level.getServer())), "the anchor is saved");
            BlockPos pad = SkyBank.spot(level.getServer(), "return_pad");
            h.assertTrue(level.getBlockState(pad.below()).is(Blocks.LODESTONE), "the return pad is a lodestone");
            BlockPos arrival = SkyBank.spot(level.getServer(), "arrival");
            h.assertTrue(!level.getBlockState(arrival.below()).isAir() && level.getBlockState(arrival).isAir()
                    && level.getBlockState(arrival.above()).isAir(), "the arrival point has ground and headroom");
            h.assertTrue(level.getBlockState(ANCHOR.offset(0, 5, -8)).isAir(), "the hall under the dome is open");
            h.assertTrue(level.getBlockState(ANCHOR.offset(0, -15, -11)).is(Blocks.GLASS), "the vault's glass floor");
            h.assertTrue(level.getBlockState(ANCHOR.offset(0, -14, -11)).isAir(), "with the vault above it");
            h.assertTrue(level.getBlockState(ANCHOR.offset(0, -30, -11)).isAir(), "and the shaft below it");
            var tellers = SkyBank.tellers(level);
            h.assertTrue(tellers.size() == 5, "five tellers (" + tellers.size() + ")");
            for (var t : tellers) {
                h.assertTrue(t.getTags().contains(SkyBank.JEWEL_BANK_TAG), "each is a Jewel Economy banker");
                h.assertTrue(t.isNoAi() && t.isInvulnerable() && t.isPersistenceRequired(), "and stays put, unhurt");
                h.assertTrue(SkyBankRules.TELLER.equals(t.getCustomName().getString()), "named by role");
            }
            h.assertTrue(SkyBank.placeTellers(level) == 5 && SkyBank.tellers(level).size() == 5,
                    "placing them again replaces them, never doubles them");
        }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "sky_bank_2", timeoutTicks = 450)
    public static void warpBankThenTheWardsThenThePadHome(GameTestHelper h) {
        ensureBuilt(h);
        var p = visitor(h);
        p.setInvulnerable(true);  // a hit cancels the warm-up, and mobs left over from other tests may still be about
        var server = p.server;
        h.assertTrue(EdolasSpawn.warpBank(p) == 1, "/warp bank starts: " + EdolasSpawn.bankRefusal(p));
        // Sky Bank chunks load asynchronously while GameTestServer ticks uncapped, so wait past 45 ticks
        // (up to EdolasSpawn's 300-tick patience) before running the ward and return-pad checks.
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(SkyBank.at(p), "at the Sky Bank after the warm-up"))
                .thenExecute(() -> {
                    BlockPos arrival = SkyBank.spot(server, "arrival");
                    h.assertTrue(p.blockPosition().distSqr(arrival) <= 2, "on the arrival point");
                    h.assertTrue(WarpRules.AT_BANK.equals(EdolasSpawn.bankRefusal(p)), "no warping again from there");
                    EdolasSpawn.clearTimers(p);
                    h.assertTrue(EdolasSpawn.refusal(p) == null, "/spawn works from the bank");
                    // falling off the edge: the wards set you down on the plaza
                    p.teleportTo(ANCHOR.getX() + 60.5, ANCHOR.getY() - 30, ANCHOR.getZ() + 0.5);
                    p.fallDistance = 25;
                })
                .thenIdle(10)
                .thenExecute(() -> {
                    BlockPos arrival = SkyBank.spot(server, "arrival");
                    h.assertTrue(p.blockPosition().distSqr(arrival) <= 2, "caught and set down on the plaza, at " + p.blockPosition());
                    h.assertTrue(p.fallDistance == 0, "with no fall to hurt");
                    // the lodestone pad: stand on it and you go home
                    BlockPos pad = SkyBank.spot(server, "return_pad");
                    p.teleportTo(pad.getX() + 0.5, pad.getY(), pad.getZ() + 0.5);
                    p.setOnGround(true);
                })
                .thenIdle(10 + SkyBankRules.RETURN_TICKS)
                .thenExecute(() -> {
                    h.assertFalse(SkyBank.at(p), "the pad sent them back to spawn, now at " + p.blockPosition());
                    EdolasSpawn.clearTimers(p);
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", batch = "sky_bank_2", timeoutTicks = 120)
    public static void protectedAndNoMonsters(GameTestHelper h) {
        ensureBuilt(h);
        var level = h.getLevel().getServer().overworld();
        var p = visitor(h);
        h.assertTrue(SkyBank.protects(level, ANCHOR.offset(0, -1, 30), p), "survival players can't break the plaza");
        h.assertFalse(SkyBank.protects(level, ANCHOR.offset(500, 0, 0), p), "far away is untouched");
        var zombie = EntityType.ZOMBIE.create(level);
        var cow = EntityType.COW.create(level);
        h.assertTrue(SkyBank.blocksSpawn(zombie, level, ANCHOR.getX() + 30, ANCHOR.getY(), ANCHOR.getZ() + 20),
                "no zombies on the island");
        h.assertFalse(SkyBank.blocksSpawn(cow, level, ANCHOR.getX() + 30, ANCHOR.getY(), ANCHOR.getZ() + 20),
                "animals are fine");
        h.assertFalse(SkyBank.blocksSpawn(zombie, level, ANCHOR.getX() + 500, ANCHOR.getY(), ANCHOR.getZ()),
                "and nothing changes elsewhere");
        // The same through the game's own spawning, which is what counts.
        for (var at : new BlockPos[] {ANCHOR.offset(30, 0, 20), ANCHOR.offset(500, 0, 0)}) {
            var night = com.arcaneguilds.quest.WildMobs.BANDIT.get().create(level);      // Minecraft's own no longer come anywhere in the Overworld
            night.moveTo(at.getX(), at.getY(), at.getZ(), 0, 0);
            net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(night, level, level.getCurrentDifficultyAt(at),
                    net.minecraft.world.entity.MobSpawnType.NATURAL, null);
            h.assertTrue(night.isSpawnCancelled() == SkyBank.blocksSpawn(night, level, at.getX(), at.getY(), at.getZ()),
                    "a night spawn at " + at.toShortString() + " is " + (night.isSpawnCancelled() ? "refused" : "let through"));
        }
        var far = ANCHOR.offset(500, 0, 0);
        var old = EntityType.ZOMBIE.create(level);
        old.moveTo(far.getX(), far.getY(), far.getZ(), 0, 0);
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(old, level, level.getCurrentDifficultyAt(far), net.minecraft.world.entity.MobSpawnType.NATURAL, null);
        h.assertTrue(old.isSpawnCancelled(), "Minecraft's monsters stay out of the Overworld, away from the bank too");
        // The tellers stood in an earlier batch. With no player near, the bank's chunk can unload in between, and
        // entities in an unloaded chunk aren't found. Keep the chunk loaded, wait for its entities, and stand the
        // tellers again if they still aren't there.
        BlockPos desk = SkyBank.spot(level.getServer(), "banker_0");
        h.assertTrue(desk != null, "the bank has a teller's desk");
        int cx = desk.getX() >> 4, cz = desk.getZ() >> 4;
        level.setChunkForced(cx, cz, true);
        TestWait.until(h, 1, 30, () -> !SkyBank.tellers(level).isEmpty(), () -> {
            if (SkyBank.tellers(level).isEmpty()) SkyBank.placeTellers(level);
            TestWait.until(h, 1, 30, () -> !SkyBank.tellers(level).isEmpty(), () -> {
                try {
                    var tellers = SkyBank.tellers(level);
                    h.assertFalse(tellers.isEmpty(), "the bank has a teller to talk to");
                    h.assertTrue(SkyBank.interact(p, tellers.get(0)), "without Jewel Economy a teller explains instead of trading");
                    h.assertFalse(SkyBank.interact(p, zombie), "other mobs are left alone");
                    h.assertTrue(WarpRules.BANK_FROM_EARTH.equals(WarpRules.bank(true, false, false, false, 0, 0)),
                            "from Edolas you go home first");
                } finally {
                    level.setChunkForced(cx, cz, false);
                }
                h.succeed();
            });
        });
    }
}
