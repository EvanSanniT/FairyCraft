package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import com.arcaneguilds.world.edolas.hall.GuildHall;
import com.arcaneguilds.world.edolas.hall.GuildHallData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * E2.2: the moving guild hall, run in the GameTest world (the hall's dimension is pointed at it for the test).
 * Each test has its own batch: the hall is far bigger than the test area, and the hall's data is server-wide.
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class GuildHallTests {
    /** A fingerprint of every block in a hall-sized box. */
    static long fingerprint(GameTestHelper h, BlockPos origin) {
        var server = h.getLevel().getServer();
        var size = GuildHall.size(server);
        long hash = 17;
        for (var pos : BlockPos.betweenClosed(origin, origin.offset(size.getX() - 1, size.getY() - 1, size.getZ() - 1)))
            hash = hash * 31 + h.getLevel().getBlockState(pos).hashCode();
        return hash;
    }

    static BlockPos settledOrigin(GameTestHelper h, BlockPos site) {
        var server = h.getLevel().getServer();
        return GuildHall.origin(server, GuildHall.settle(h.getLevel(), site, GuildHall.size(server)));
    }

    static void cleanUp(GameTestHelper h) {
        var server = h.getLevel().getServer();
        GuildHall.remove(server);
        GuildHallData.get(server).configure(Edolas.LEVEL, List.of());
    }

    @GameTest(template = "empty", batch = "guild-hall-move", timeoutTicks = 200)
    public static void hallMovesOnScheduleWithPlayersAndContents(GameTestHelper h) {
        var server = h.getLevel().getServer();
        ServerLevel level = h.getLevel();
        BlockPos a = h.absolutePos(new BlockPos(2, 0, 45)), b = h.absolutePos(new BlockPos(2, 0, 100));
        BlockPos aOrigin = settledOrigin(h, a), bOrigin = settledOrigin(h, b);
        long aBefore = fingerprint(h, aOrigin), bBefore = fingerprint(h, bOrigin);
        // Keep both sites loaded, so the barkeep can be found wherever it goes.
        var forced = new java.util.ArrayList<net.minecraft.world.level.ChunkPos>();
        for (int cx = aOrigin.getX() >> 4; cx <= (bOrigin.getX() + 48) >> 4; cx++)
            for (int cz = aOrigin.getZ() >> 4; cz <= (bOrigin.getZ() + 48) >> 4; cz++) {
                if (level.setChunkForced(cx, cz, true)) forced.add(new net.minecraft.world.level.ChunkPos(cx, cz));
            }
        var data = GuildHallData.get(server);
        data.configure(level.dimension(), List.of(a, b));

        h.assertTrue(GuildHall.placeFresh(server), "the hall rises at site 1");
        var layout = GuildHall.layout();
        h.assertTrue(level.getBlockState(aOrigin.offset(layout.hearth())).is(Blocks.LODESTONE), "its hearth is there");
        BlockPos barrel = aOrigin.offset(7, layout.groundLevel(), 22);
        h.assertTrue(level.getBlockEntity(barrel) instanceof Container, "and the bar's barrels");
        ((Container) level.getBlockEntity(barrel)).setItem(0, new ItemStack(Items.DIAMOND, 3));

        var p = MagicTrainingTests.survivalPlayer(h);
        var spot = Vec3.atBottomCenterOf(GuildHall.spawnPoint(server));
        p.teleportTo(level, spot.x, spot.y, spot.z, 0, 0);
        Vec3 offset = p.position().subtract(Vec3.atLowerCornerOf(aOrigin));
        // E3.1: the guild barkeep stands at the bar and moves with the hall.
        var barkeep = com.arcaneguilds.world.edolas.faction.Factions.spawnHallBarkeep(server, level, spot.add(2, 0, 0), 0);
        Vec3 barkeepOffset = barkeep.position().subtract(Vec3.atLowerCornerOf(aOrigin));
        h.assertTrue(GuildHall.box(server, GuildHall.currentSite(server)).contains(barkeep.position()), "the barkeep is inside the hall " + GuildHall.box(server, GuildHall.currentSite(server)) + " at " + barkeep.position());
        h.assertTrue(!level.getEntities((net.minecraft.world.entity.Entity) null, GuildHall.box(server, GuildHall.currentSite(server)),
                e -> e.getTags().contains(com.arcaneguilds.world.edolas.faction.Factions.HALL_NPC)).isEmpty(), "and found by the hall");

        data.schedule(true, GuildHall.now() - 1);  // overdue: the next server tick that checks moves it
        h.runAfterDelay(45, () -> {
            h.assertTrue(data.current() == 1, "the scheduled move happened (site " + (data.current() + 1) + ")");
            h.assertTrue(data.nextMove() > GuildHall.now(), "and the next one is scheduled");
            h.assertTrue(level.getBlockState(bOrigin.offset(layout.hearth())).is(Blocks.LODESTONE), "the hall stands at site 2");
            Vec3 expected = Vec3.atLowerCornerOf(bOrigin).add(offset);
            h.assertTrue(p.position().distanceTo(expected) < 0.01, "the player inside came along (" + p.position() + " vs " + expected + ")");
            Vec3 barkeepAt = Vec3.atLowerCornerOf(bOrigin).add(barkeepOffset);
            var fw = com.arcaneguilds.world.edolas.faction.FactionWorld.get(server);
            h.assertTrue(barkeep.isAlive() && barkeep.getUUID().equals(fw.barkeep), "the barkeep was carried");
            h.assertTrue(barkeep.position().distanceTo(barkeepAt) < 0.01,
                    "the barkeep came along (" + barkeep.position() + " vs " + barkeepAt + ")");
            // Had its chunk been unloaded, it couldn't have been carried: the hall seats a fresh one instead.
            com.arcaneguilds.world.edolas.faction.Factions.hallMoved(server, level, bOrigin, List.of());
            var fresh = level.getEntity(fw.barkeep);
            h.assertTrue(fresh != null && fresh != barkeep && fresh.position().distanceTo(barkeepAt) < 0.01,
                    "a fresh barkeep stands at the new site (" + (fresh == null ? "none" : fresh.position()) + ")");
            h.assertTrue(barkeep.isRemoved() || com.arcaneguilds.world.edolas.faction.Factions.keepOut(barkeep), "and the old one goes");
            if (fresh != null) fresh.discard();
            if (!barkeep.isRemoved()) barkeep.discard();
            fw.barkeep = null;
            for (var c : forced) level.setChunkForced(c.x, c.z, false);
            var moved = level.getBlockEntity(bOrigin.offset(7, layout.groundLevel(), 22));
            h.assertTrue(moved instanceof Container c && c.getItem(0).is(Items.DIAMOND) && c.getItem(0).getCount() == 3,
                    "the barrel's diamonds came too");
            h.assertTrue(fingerprint(h, aOrigin) == aBefore, "site 1 has its own ground back, block for block");
            cleanUp(h);
            h.assertTrue(fingerprint(h, bOrigin) == bBefore, "and taking the hall away gives site 2 its ground back");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "guild-hall-life", timeoutTicks = 80)
    public static void hearthProtectionSigilAndReturnRing(GameTestHelper h) {
        var server = h.getLevel().getServer();
        ServerLevel level = h.getLevel();
        BlockPos a = h.absolutePos(new BlockPos(2, 0, 45)), b = h.absolutePos(new BlockPos(2, 0, 100));
        var data = GuildHallData.get(server);
        data.configure(level.dimension(), List.of(a, b));
        h.assertTrue(GuildHall.placeFresh(server), "the hall rises");
        var hearth = GuildHall.hearth(server);
        var origin = GuildHall.origin(server, data.sites().get(0));

        h.assertTrue(GuildHall.protects(level, hearth), "the hall's blocks are protected");
        h.assertFalse(GuildHall.protects(level, origin.offset(-3, 5, -3)), "the woods outside aren't");
        var blast = new net.minecraft.world.level.Explosion(level, null, hearth.getX(), hearth.getY(), hearth.getZ(), 4, false,
                net.minecraft.world.level.Explosion.BlockInteraction.DESTROY, new java.util.ArrayList<>(List.of(hearth, origin.offset(-3, 5, -3))));
        dev.architectury.event.events.common.ExplosionEvent.DETONATE.invoker().explode(level, blast, new java.util.ArrayList<>());
        h.assertTrue(blast.getToBlow().equals(List.of(origin.offset(-3, 5, -3))), "and explosions leave the hall alone: " + blast.getToBlow());

        var p = MagicTrainingTests.survivalPlayer(h);
        p.teleportTo(level, origin.getX() - 40, origin.getY() + 5, origin.getZ() + 16, 0, 0);
        h.assertTrue(GuildHall.respawn(p) == null, "no hall respawn by default");
        h.assertFalse(GuildHall.useHearth(p, hearth.above()), "only the hearth itself answers");
        h.assertTrue(GuildHall.useHearth(p, hearth), "right-clicking the hearth sets the hall respawn");
        h.assertTrue(GuildHall.spawnPoint(server).equals(GuildHall.respawn(p)), "which is the hall's spawn spot");
        String sigil = GuildHall.sigil(p);
        h.assertTrue(sigil.startsWith("Guild hall") && sigil.contains("blocks"), "the sigil points the way: " + sigil);
        h.assertTrue(GuildHall.useHearth(p, hearth) && GuildHall.respawn(p) == null, "a second click clears it");

        var layout = GuildHall.layout();
        var ring = Vec3.atLowerCornerOf(origin.offset(layout.ringMin())).add(0.5, 0, 1.5);
        p.teleportTo(level, ring.x, ring.y, ring.z, 90, 0);
        h.runAfterDelay(10, () -> {
            var home = EdolasSpawn.destination(server);
            h.assertTrue(p.blockPosition().distManhattan(home) <= 1,
                    "walking into the return ring sends you to Earth Land's spawn (" + p.blockPosition() + " vs " + home + ")");
            cleanUp(h);
            h.succeed();
        });
    }
}
