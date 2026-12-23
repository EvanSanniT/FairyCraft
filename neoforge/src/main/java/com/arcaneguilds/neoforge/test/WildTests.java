package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.quest.Mainland;
import com.arcaneguilds.quest.QuestNpc;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.WildBandit;
import com.arcaneguilds.quest.WildMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Consumer;

/** The people and beasts of the wilds fight, and the mainland only ever fills open water. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class WildTests {
    /** Puts a player and a mob on a stone floor this far apart and waits until the player is hurt by it. */
    private static <T extends Monster> void fights(GameTestHelper h, EntityType<T> type, int x0, int apart, Consumer<T> ready) {
        var level = h.getLevel();
        Difficulty.normal(level.getServer());
        var floor = new BlockPos(x0, 200, 24008);
        for (int x = -12; x <= apart + 12; x++) for (int z = -14; z <= 14; z++) {
            level.getChunk(floor.offset(x, 0, z));
            level.setBlockAndUpdate(floor.offset(x, 0, z), Blocks.STONE.defaultBlockState());
        }
        for (int x = -4; x <= apart + 4; x += 4) level.setChunkForced(x0 + x >> 4, 1500, true);
        ServerPlayer p = MagicTrainingTests.survivalPlayer(h);
        p.teleportTo(level, x0 + .5, 201, 24008.5, -90, 0);
        var mob = type.create(level);
        mob.moveTo(x0 + apart + .5, 201, 24008.5, 90, 0);
        ready.accept(mob);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        h.succeedWhen(() -> {
            h.assertTrue(mob.isAlive() && mob.getTarget() == p, "it goes for the player: " + mob.getHealth() + " HP at " + mob.position() + " age " + mob.tickCount + ", player at " + p.position() + " " + p.gameMode.getGameModeForPlayer());
            h.assertTrue(p.getLastHurtByMob() == mob, "and hurts them, from " + mob.position());
            mob.discard();
            p.discard();
            Difficulty.release(level.getServer());
            for (int x = -4; x <= apart + 4; x += 4) level.setChunkForced(x0 + x >> 4, 1500, false);
        });
    }

    @GameTest(template = "empty", batch = "wild_mobs", timeoutTicks = 500)
    public static void aBanditRaiderFights(GameTestHelper h) {
        fights(h, WildMobs.BANDIT.get(), 24000, 8, b -> b.become(WildBandit.Role.RAIDER));
    }

    @GameTest(template = "empty", batch = "wild_mobs", timeoutTicks = 500)
    public static void aBanditArcherShoots(GameTestHelper h) {
        fights(h, WildMobs.BANDIT.get(), 24100, 12, b -> b.become(WildBandit.Role.ARCHER));
    }

    @GameTest(template = "empty", batch = "wild_mobs", timeoutTicks = 500)
    public static void aDarkMagesBoltHits(GameTestHelper h) {
        fights(h, WildMobs.DARK_MAGE.get(), 24200, 12, b -> {});
    }

    @GameTest(template = "empty", batch = "wild_mobs", timeoutTicks = 500)
    public static void aVulcanSwats(GameTestHelper h) {
        fights(h, WildMobs.VULCAN.get(), 24300, 8, b -> {});
    }

    @GameTest(template = "empty", batch = "wild_mainland")
    public static void theMainlandFillsOpenWaterAndNothingElse(GameTestHelper h) {
        var level = h.getLevel().getServer().overworld();
        int half = 1264, wide = half * 2, top = 66;
        var heights = new byte[wide * wide];
        Arrays.fill(heights, (byte) top);
        var shape = new Mainland.Shape(half, new String[]{"magnolia"}, 100, 101, 102, 128, heights, new byte[wide * wide], Map.of(), Map.of());
        var chunk = level.getChunk(76, 76);
        int x0 = 76 * 16, z0 = 76 * 16;
        var p = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 45; y < 75; y++)
            level.setBlock(p.set(x0 + x, y, z0 + z), (y < 50 ? Blocks.STONE : y <= 62 ? Blocks.WATER : Blocks.AIR).defaultBlockState(), 2);
        // a pier over the water, a chest on the sea bed, a sunken plank floor, and a bit of dry land
        level.setBlock(p.set(x0 + 2, 64, z0 + 2), Blocks.OAK_PLANKS.defaultBlockState(), 2);
        level.setBlock(p.set(x0 + 5, 50, z0 + 5), Blocks.CHEST.defaultBlockState(), 2);
        level.setBlock(p.set(x0 + 8, 55, z0 + 8), Blocks.OAK_PLANKS.defaultBlockState(), 2);
        level.setBlock(p.set(x0 + 11, 62, z0 + 11), Blocks.SAND.defaultBlockState(), 2);
        Mainland.fill(level, chunk, shape);
        h.assertTrue(level.getBlockState(p.set(x0 + 14, top, z0 + 3)).is(Blocks.GRASS_BLOCK), "open water becomes land");
        h.assertTrue(level.getBlockState(p.set(x0 + 14, 50, z0 + 3)).is(Blocks.STONE), "right down to the sea bed");
        h.assertTrue(level.getHeight(Heightmap.Types.WORLD_SURFACE, x0 + 14, z0 + 3) == top + 1, "and the world knows how high it is");
        for (int[] at : new int[][]{{2, 2}, {5, 5}, {8, 8}}) h.assertTrue(level.getBlockState(p.set(x0 + at[0], 62, z0 + at[1])).is(Blocks.WATER), "water at something built stays: " + at[0]);
        h.assertTrue(level.getBlockState(p.set(x0 + 2, 64, z0 + 2)).is(Blocks.OAK_PLANKS) && level.getBlockState(p.set(x0 + 5, 50, z0 + 5)).is(Blocks.CHEST) && level.getBlockState(p.set(x0 + 8, 55, z0 + 8)).is(Blocks.OAK_PLANKS), "and so does what was built");
        h.assertTrue(level.getBlockState(p.set(x0 + 11, 63, z0 + 11)).isAir(), "dry land stays as it is");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wild_landmark", timeoutTicks = 400)
    public static void aWildLandmarkHasItsPeopleAndCountsForQuests(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var level = p.server.overworld();
        var at = new BlockPos(-26000, 0, 28000);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) level.getChunk((at.getX() >> 4) + x, (at.getZ() >> 4) + z);
        p.teleportTo(level, at.getX() + .5, level.getMaxBuildHeight() - 20, at.getZ() + .5, 0, 0);
        p.setNoGravity(true);
        p.setInvulnerable(true);
        // as the world does it: the landmark starts in one chunk, and every chunk it reaches knows of it
        var source = level.getChunkSource();
        var mark = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, ArcaneGuilds.id("councillor_house")));
        var c = new ChunkPos(at);
        var start = mark.generate(level.registryAccess(), source.getGenerator(), source.getGenerator().getBiomeSource(), source.randomState(), level.getStructureManager(), level.getSeed(), c, 0, level, b -> true);
        h.assertTrue(start.isValid(), "it finds its ground");
        level.getChunk(c.x, c.z).setStartForStructure(mark, start);
        var box = start.getBoundingBox();
        ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4), new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4)).forEach(q -> {
            level.getChunk(q.x, q.z).addReferenceForStructure(mark, c.toLong());
            start.placeInChunk(level, level.structureManager(), source.getGenerator(), level.getRandom(), new BoundingBox(q.getMinBlockX(), level.getMinBuildHeight(), q.getMinBlockZ(), q.getMaxBlockX(), level.getMaxBuildHeight(), q.getMaxBlockZ()), q);
        });
        h.succeedWhen(() -> {
            var place = QuestPlaces.near(p, "councillor_house");
            h.assertTrue(place != null && place.pos().distManhattan(at.atY(place.pos().getY())) < 90, "the quest place is the wild one here: " + place);
            h.assertTrue(level.getBlockState(place.pos()).isAir() && !level.getBlockState(place.pos().below()).isAir(), "you can stand there");
            var who = level.getEntitiesOfClass(QuestNpc.class, new AABB(place.pos()).inflate(60), n -> n.person().equals("last_council_survivor"));
            h.assertTrue(who.size() == 1, "one Last Council Survivor (" + who.size() + ")");
            who.forEach(QuestNpc::discard);
            p.teleportTo(level, at.getX() + 3000.5, 200, at.getZ() + .5, 0, 0);
            var far = QuestPlaces.near(p, "councillor_house");
            h.assertTrue(far == null || !far.equals(place), "and far away it is not");
            p.discard();
        });
    }

    @GameTest(template = "empty", batch = "wild_mainland")
    public static void aWorldThatIsNotTheHubHasNoMainland(GameTestHelper h) {
        h.assertTrue(Mainland.height(h.getLevel().getServer(), -330, -28) == 0, "no mainland here");
        h.succeed();
    }
}
