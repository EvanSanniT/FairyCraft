package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.RandomTeleport;
import com.arcaneguilds.world.edolas.EdolasData;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import com.arcaneguilds.world.edolas.warp.OutsideTravel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What /rtp takes for ground, without FTB Essentials. Each test has a chunk of the flat test world to itself, far from
 * the others: grass at y -61 with dirt and bedrock under it.
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class RandomLandingTests {
    private static final int GRASS = -61;

    /** A patch of land to change. Coordinates count from the chunk's corner and from the grass. */
    private record Land(GameTestHelper h, ServerLevel level, BlockPos corner) {
        static Land of(GameTestHelper h, int number) {
            var level = h.getLevel().getServer().overworld();
            var corner = new BlockPos(30000 + number * 160, GRASS, 30000);
            level.getChunk(corner);
            var land = new Land(h, level, corner);
            land.fill(0, 0, 0, 15, 30, 15, Blocks.AIR.defaultBlockState());
            land.fill(0, 0, 0, 15, 0, 15, Blocks.GRASS_BLOCK.defaultBlockState());
            return land;
        }

        void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
            for (var p : BlockPos.betweenClosed(corner.offset(x0, y0, z0), corner.offset(x1, y1, z1)))
                level.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }

        void put(int y, BlockState s) {
            fill(8, y, 8, 8, y, 8, s);
        }

        void put(int y, Block b) {
            put(y, b.defaultBlockState());
        }

        BlockPos middle() {
            return RandomTeleport.surface(level, corner.getX() + 8, corner.getZ() + 8);
        }

        void lands(int y, String why) {
            h.assertTrue(corner.offset(8, y, 8).equals(middle()), why + ", was: " + middle());
        }

        void refuses(String why) {
            h.assertTrue(middle() == null, why + ", was: " + middle());
        }
    }

    @GameTest(template = "empty", batch = "random-landing")
    public static void openGroundWillDo(GameTestHelper h) {
        var land = Land.of(h, 0);
        land.lands(0, "on the grass");
        land.put(1, Blocks.SHORT_GRASS);
        land.lands(0, "through short grass");
        land.put(1, Blocks.SNOW);
        land.lands(0, "through a dusting of snow");
        land.fill(0, 1, 0, 15, 12, 15, Blocks.STONE.defaultBlockState());
        land.lands(12, "on top of a hill, not inside it");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "random-landing")
    public static void neverInACaveARavineOrTheGround(GameTestHelper h) {
        var land = Land.of(h, 1);
        land.fill(0, 1, 0, 15, 12, 15, Blocks.STONE.defaultBlockState());
        land.fill(4, 3, 4, 12, 7, 12, Blocks.AIR.defaultBlockState());
        land.lands(12, "over the cave, not in it");
        land.fill(0, 1, 0, 15, 30, 15, Blocks.AIR.defaultBlockState());
        land.fill(0, 5, 0, 15, 5, 15, Blocks.STONE.defaultBlockState());
        land.lands(5, "over the overhang, not under it");
        land.fill(8, 5, 8, 8, 5, 8, Blocks.OAK_SLAB.defaultBlockState());
        land.refuses("no slab for a roof either");
        h.succeed();
    }

    /** The flat land is four blocks thick, too thin for a ravine: the Nether's roof stands in as land made higher. */
    @GameTest(template = "empty", batch = "random-landing")
    public static void aPitUnderTheLandAsItWasMadeIsNoSurface(GameTestHelper h) {
        var nether = h.getLevel().getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        if (nether == null) {
            h.succeed();
            return;
        }
        var at = new BlockPos(30008, 0, 30008);
        var chunk = nether.getChunk(at);
        var bare = nether.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ());
        h.assertTrue(RandomTeleport.surface(nether, at.getX(), at.getZ()) != null, "the top itself would do");
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 60; y < bare; y++)
            chunk.setBlockState(chunk.getPos().getBlockAt(x, y, z), Blocks.AIR.defaultBlockState(), false);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 57; y < 60; y++)
            chunk.setBlockState(chunk.getPos().getBlockAt(x, y, z), Blocks.STONE.defaultBlockState(), false);
        h.assertTrue(nether.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()) == 60, "a shaft open to the sky");
        h.assertTrue(RandomTeleport.surface(nether, at.getX(), at.getZ()) == null, "its floor is deep in the ground");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "random-landing")
    public static void neverInOrOnWater(GameTestHelper h) {
        var land = Land.of(h, 2);
        land.put(0, Blocks.WATER);
        land.refuses("not in a pond one block wide");
        land.put(0, Blocks.GRASS_BLOCK);
        land.fill(9, 0, 8, 9, 0, 8, Blocks.WATER.defaultBlockState());
        land.refuses("not on its very edge");
        land.fill(0, 0, 0, 15, 0, 15, Blocks.WATER.defaultBlockState());
        for (var ice : new Block[]{Blocks.ICE, Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.FROSTED_ICE}) {
            land.fill(0, 0, 0, 15, 0, 15, ice.defaultBlockState());
            land.refuses("not on " + ice);
        }
        land.put(1, Blocks.SNOW);
        land.refuses("not on ice with snow on it");
        land.fill(0, 0, 0, 15, 0, 15, Blocks.WATER.defaultBlockState());
        land.put(1, Blocks.LILY_PAD);
        land.refuses("not on a lily pad");
        land.fill(0, 1, 0, 15, 2, 15, Blocks.WATER.defaultBlockState());
        land.fill(0, 0, 0, 15, 0, 15, Blocks.SAND.defaultBlockState());
        for (var plant : new Block[]{Blocks.SEAGRASS, Blocks.KELP}) {
            land.put(1, plant);
            land.refuses("not among " + plant);
        }
        land.fill(0, 3, 0, 15, 3, 15, Blocks.GRASS_BLOCK.defaultBlockState());
        land.refuses("not on a crust over water");
        land.fill(0, 1, 0, 15, 3, 15, Blocks.AIR.defaultBlockState());
        land.lands(0, "and fine once it is dry");
        land.put(1, Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true));
        land.refuses("not on a waterlogged slab");
        land.put(1, Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
        land.refuses("nor on waterlogged leaves");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "random-landing")
    public static void neverOnTreesOrWhatHurts(GameTestHelper h) {
        var land = Land.of(h, 3);
        for (var top : new Block[]{Blocks.OAK_LEAVES, Blocks.AZALEA_LEAVES, Blocks.OAK_LOG, Blocks.RED_MUSHROOM_BLOCK}) {
            land.put(6, top);
            land.refuses("not on or under " + top);
        }
        land.put(6, Blocks.AIR);
        for (var bad : new Block[]{Blocks.LAVA, Blocks.MAGMA_BLOCK, Blocks.POWDER_SNOW, Blocks.CACTUS, Blocks.CAMPFIRE, Blocks.OAK_FENCE}) {
            land.put(0, bad);
            land.refuses("not on " + bad);
            land.put(0, Blocks.GRASS_BLOCK);
        }
        for (var bad : new Block[]{Blocks.FIRE, Blocks.SWEET_BERRY_BUSH, Blocks.WITHER_ROSE, Blocks.POWDER_SNOW, Blocks.NETHER_PORTAL}) {
            land.put(1, bad);
            land.refuses("not in " + bad);
            land.put(1, Blocks.AIR);
        }
        land.fill(9, 1, 8, 9, 1, 8, Blocks.CACTUS.defaultBlockState());
        land.refuses("not beside a cactus");
        land.fill(9, 1, 8, 9, 1, 8, Blocks.AIR.defaultBlockState());
        land.put(3, Blocks.SAND);
        land.refuses("not on sand with nothing under it");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "random-landing")
    public static void itFindsTheOneDrySpotInAChunk(GameTestHelper h) {
        var land = Land.of(h, 4);
        var near = land.corner.offset(8, 0, 8);
        h.assertTrue(near.equals(RandomTeleport.ground(land.level, near)), "right where it was rolled");
        land.fill(7, 1, 7, 9, 8, 9, Blocks.SEA_LANTERN.defaultBlockState());
        var beside = RandomTeleport.ground(land.level, near);
        h.assertTrue(beside != null && beside.getY() == GRASS, "on the ground beside a crystal, not on top, was: " + beside);
        land.fill(7, 1, 7, 9, 8, 9, Blocks.AIR.defaultBlockState());
        land.fill(0, 0, 0, 15, 0, 15, Blocks.WATER.defaultBlockState());
        h.assertTrue(RandomTeleport.ground(land.level, near) == null, "nothing in open water");
        h.assertTrue(RandomTeleport.landing(land.level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near).getY() == 0, "which FTB Essentials reads as no");
        land.fill(1, 0, 11, 3, 0, 13, Blocks.GRASS_BLOCK.defaultBlockState());
        var dry = RandomTeleport.ground(land.level, near);
        h.assertTrue(land.corner.offset(2, 0, 12).equals(dry), "the middle of the islet, was: " + dry);
        h.succeed();
    }

    /** Six chunks and no more, so that a run of bad luck can't hold the server up. */
    @GameTest(template = "empty", batch = "random-landing")
    public static void aSearchLoadsAFewChunksAtMost(GameTestHelper h) {
        var land = Land.of(h, 5);
        var near = land.corner.offset(8, 0, 8);
        land.fill(0, 0, 0, 15, 0, 15, Blocks.WATER.defaultBlockState());
        RandomTeleport.begin();
        for (int i = 0; i < RandomTeleport.MAX_CHUNKS; i++) {
            h.assertTrue(RandomTeleport.promising(land.level, near), "chunk " + (i + 1) + " may load");
            RandomTeleport.ground(land.level, near);
        }
        h.assertFalse(RandomTeleport.promising(land.level, near), "and then it is over");
        RandomTeleport.begin();
        h.assertTrue(RandomTeleport.promising(land.level, near), "until the next search");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "random-landing")
    public static void seasAndRiversAreSkippedByBiome(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (String id : new String[]{"ocean", "deep_ocean", "warm_ocean", "frozen_ocean", "river", "frozen_river", "arcaneguilds:sunlit_sea", "arcaneguilds:storm_sea"})
            h.assertTrue(biomes.getHolderOrThrow(ResourceKey.create(Registries.BIOME, ResourceLocation.parse(id))).is(RandomTeleport.WATERY), id + " is water");
        for (String id : new String[]{"plains", "beach", "arcaneguilds:clover_hills"})
            h.assertFalse(biomes.getHolderOrThrow(ResourceKey.create(Registries.BIOME, ResourceLocation.parse(id))).is(RandomTeleport.WATERY), id + " is land");
        h.succeed();
    }

    /** Beyond what {@link RandomTeleportTests} covers: places staff set by hand, the Rift Gate, the rifts and spawn. */
    @GameTest(template = "empty", batch = "random-landing")
    public static void itKeepsAwayFromQuestPlacesGatesAndSpawn(GameTestHelper h) {
        var level = h.getLevel().getServer().overworld();
        var spot = new BlockPos(32000, 64, 32000);
        h.assertTrue(RandomTeleport.allows(level, spot), "open land");
        h.assertFalse(RandomTeleport.allows(level, level.getSharedSpawnPos().offset(100, 0, 0)), "not at spawn");
        var p = MagicTrainingTests.survivalPlayer(h);
        var places = QuestPlaces.of(level.getServer());
        p.setPos(spot.getX() + 190.5, 64, spot.getZ() + .5);
        places.set("fc_rtp", p, 50);
        boolean place = RandomTeleport.allows(level, spot);
        places.remove("fc_rtp");
        h.assertFalse(place, "not beside a quest place, counted from its edge");
        var edolas = EdolasData.get(level.getServer());
        var gate = edolas.gate();
        edolas.setGate(spot.offset(0, 0, 120));
        boolean beside = RandomTeleport.allows(level, spot);
        edolas.setGate(gate);
        h.assertFalse(beside, "not beside the Rift Gate");
        h.assertTrue(RandomTeleport.allows(level, spot), "and fine again without them");
        h.succeed();
    }

    /** No safe spot: a clear reason, no warm-up, and none of the three goes used up. */
    @GameTest(template = "empty", batch = "random-landing")
    public static void nowhereSafeCostsNothing(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        for (int i = 0; i < 5; i++) {
            EdolasSpawn.clearTimers(p);
            OutsideTravel.begin(p, OutsideTravel.Trip.wilds());
            String no = OutsideTravel.refusal(p);
            h.assertTrue(no == null, "it may look, was: " + no);
            h.assertTrue(OutsideTravel.lost() == null, "nothing is lost yet");
            OutsideTravel.foundNowhere();
            h.assertTrue(OutsideTravel.lost().contains("didn't count"), "it says so");
            OutsideTravel.end();
            h.assertTrue(OutsideTravel.lost() == null, "and forgets");
            h.assertFalse(EdolasSpawn.warmingUp(p), "nobody goes anywhere");
        }
        OutsideTravel.begin(p, OutsideTravel.Trip.wilds());
        OutsideTravel.warmUp(p);
        h.assertTrue(OutsideTravel.going(p).equals("Warp wild"), "what the countdown says, was: " + OutsideTravel.going(p));
        OutsideTravel.end();
        OutsideTravel.forget(p);
        h.succeed();
    }
}
