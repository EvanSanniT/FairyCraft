package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.edolas.Edolas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BedBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E1.1: the Edolas dimension loads from data and its biome layering is right. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class EdolasTests {
    private static ServerLevel edolas(GameTestHelper h) {
        var level = h.getLevel().getServer().getLevel(Edolas.LEVEL);
        h.assertTrue(level != null, "Edolas dimension must be registered from data");
        return level;
    }

    private static Holder<Biome> biomeAt(ServerLevel level, int x, int y, int z) {
        var source = level.getChunkSource().getGenerator().getBiomeSource();
        var sampler = level.getChunkSource().randomState().sampler();
        return source.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), sampler);
    }

    @GameTest(template = "empty", batch = "edolas")
    public static void dimensionLoadsWithEdolasRules(GameTestHelper h) {
        var level = edolas(h);
        h.assertFalse(BedBlock.canSetSpawn(level), "Beds must not work in Edolas");
        h.assertFalse(level.dimensionType().natural(), "Edolas is not a natural dimension");
        h.assertFalse(level.dimensionType().hasRaids(), "No raids in Edolas");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "edolas")
    public static void skyIslesSitAboveTheMainland(GameTestHelper h) {
        var level = edolas(h);
        int high = 0, low = 0;
        for (int i = 0; i < 16; i++) {
            int x = i * 997 - 8000, z = i * 613 - 5000;
            if (biomeAt(level, x, 220, z).is(Edolas.SKY_ISLES)) high++;
            if (biomeAt(level, x, 70, z).is(Edolas.SKY_ISLES)) low++;
        }
        h.assertTrue(high == 16, "y=220 must always be sky_isles, was " + high + "/16");
        h.assertTrue(low == 0, "y=70 must never be sky_isles, was " + low + "/16");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "edolas", timeoutTicks = 400)
    public static void terrainGeneratesWithoutErrors(GameTestHelper h) {
        var level = edolas(h);
        var chunk = level.getChunk(0, 0);
        int top = chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, 8, 8);
        h.assertTrue(top > level.getMinBuildHeight(), "Chunk 0,0 must generate some ground, top=" + top);
        h.assertTrue(level.getBlockState(new BlockPos(8, level.getMinBuildHeight(), 8)).is(net.minecraft.world.level.block.Blocks.BEDROCK),
            "Edolas has a bedrock floor");
        h.succeed();
    }
}
