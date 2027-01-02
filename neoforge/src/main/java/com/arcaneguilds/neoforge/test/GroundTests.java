package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestNpc;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.QuestWorld;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.world.Ground;
import com.arcaneguilds.world.edolas.wanted.Wanted;
import com.arcaneguilds.world.edolas.wanted.WantedRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Nobody comes into the world on top of a building ({@link Ground}): not soldiers, not quest foes, not quest people. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class GroundTests {
    /** Out of the way of every other test, each at a place of its own. */
    private static BlockPos ground(ServerLevel level, int i) {
        var at = new BlockPos(-31000, 0, 31000 + i * 400);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true);
            level.getChunk((at.getX() >> 4) + x, (at.getZ() >> 4) + z);
        }
        return level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
    }

    private static void free(ServerLevel level, BlockPos at) {
        level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new AABB(at).inflate(40), e -> !(e instanceof ServerPlayer)).forEach(net.minecraft.world.entity.Entity::discard);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, false);
    }

    /** A house round a spot: a stone floor, walls, and a roof whose top is five blocks up. */
    private static void house(ServerLevel level, BlockPos at, int r) {
        for (var p : BlockPos.betweenClosed(at.offset(-r, -1, -r), at.offset(r, 4, r))) {
            boolean side = Math.abs(p.getX() - at.getX()) == r || Math.abs(p.getZ() - at.getZ()) == r, floor = p.getY() < at.getY(), roof = p.getY() == at.getY() + 4;
            if (side || floor || roof) level.setBlock(p, (roof ? Blocks.SPRUCE_PLANKS : Blocks.STONE_BRICKS).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @GameTest(template = "empty", batch = "ground", timeoutTicks = 200)
    public static void roofsWallsAndTreesAreNoGround(GameTestHelper h) {
        var level = h.getLevel();
        var at = ground(level, 0);
        house(level, at, 5);
        h.assertTrue(Ground.building(level, at.above(5)), "the roof is a building");
        h.assertTrue(Ground.open(level, at.getX(), at.getZ()) == null, "nobody comes onto it");
        h.assertFalse(Ground.building(level, at.offset(9, 0, 0)), "the grass beside it is not");
        level.setBlock(at.offset(9, -1, 9), Blocks.COBBLESTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        h.assertFalse(Ground.building(level, at.offset(9, 0, 9)), "a paved street is not");
        for (int y = 0; y < 5; y++) for (int x = -6; x <= 6; x++) level.setBlock(at.offset(x, y, 15), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        h.assertTrue(Ground.building(level, at.offset(0, 5, 15)), "a solid wall is");
        for (int y = 0; y < 6; y++) level.setBlock(at.offset(-15, y, 0), Blocks.OAK_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
        h.assertTrue(Ground.building(level, at.offset(-15, 6, 0)), "so is the top of a trunk");

        h.assertTrue(Ground.settle(level, at).equals(at), "whoever belongs indoors stays indoors");
        h.assertTrue(Ground.settle(level, at.offset(5, 0, 0)).getY() == at.getY(), "whoever would be in the wall comes out at its foot");
        var street = Ground.nearest(level, at.above(5), 24, 48);
        h.assertTrue(street != null && street.getY() == at.getY(), "from the roof the way leads down: " + street);
        for (var p : Ground.round(level, at, 9))
            h.assertTrue(p.getY() == at.getY() && Math.abs(p.getX() - at.getX()) < 5 && Math.abs(p.getZ() - at.getZ()) < 5, "the house is shut, so nobody is put outside it: " + p);
        free(level, at);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ground", timeoutTicks = 200)
    public static void soldiersAndQuestFoesKeepOffTheRoof(GameTestHelper h) {
        var level = h.getLevel();
        var at = ground(level, 1);
        house(level, at, 9);
        var p = MagicTrainingTests.survivalPlayer(h);
        p.teleportTo(level, at.getX() + .5, at.getY() + 5, at.getZ() + .5, 0, 0);                  // the player is up there
        int came = 0;
        for (int i = 0; i < 60; i++) {
            var s = Wanted.place(level, WantedRegistry.ROYAL_SOLDIER.get(), p, 2, 24, 12);
            if (s == null) continue;
            came++;
            h.assertTrue(s.blockPosition().getY() == at.getY(), "a soldier came onto the roof: " + s.blockPosition().subtract(at));
        }
        h.assertTrue(came > 20, "they still come: " + came);
        var quest = QuestCatalog.active().quest("side_lighthouse/the_keeper");
        var task = quest.tasks().get(quest.tasks().size() - 1);
        for (int dx = -8; dx <= 8; dx += 4) {
            var foe = Quests.spawnFoe(level, task, quest, p.getUUID(), at.offset(dx, 0, 0));
            h.assertTrue(foe != null && foe.blockPosition().getY() == at.getY(), "a foe of a quest in the house is in the house, not on it");
        }
        p.discard();
        free(level, at);
        h.succeed();
    }

    /** Worlds set up by an earlier version have people on roofs. */
    @GameTest(template = "empty", batch = "ground", timeoutTicks = 400)
    public static void questPeopleComeDownFromTheRoof(GameTestHelper h) {
        var level = h.getLevel();
        var places = QuestPlaces.of(level.getServer());
        String clerk = QuestPlaces.NPC + "council_clerk";
        var at = ground(level, 2);
        house(level, at, 5);
        places.remove(clerk);
        QuestWorld.setAsBefore(level, clerk, at.above(5));
        h.assertTrue(places.get(clerk).pos().equals(at.above(5)), "up on the roof");
        h.succeedWhen(() -> {
            QuestWorld.down(level.getServer());
            var now = places.get(clerk);
            h.assertTrue(now != null && now.pos().getY() == at.getY(), "down on the ground: " + (now == null ? null : now.pos().subtract(at)));
            h.assertTrue(level.getEntitiesOfClass(QuestNpc.class, new AABB(at).inflate(30), n -> n.person().equals("council_clerk")).size() == 1, "and only once");
            places.remove(clerk);
            free(level, at);
        });
    }
}
