package com.arcaneguilds.world.edolas.terrain;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;

/**
 * Edolas grass. It behaves like vanilla grass (bone meal, snowy tops), but it spreads only onto Edolas dirt and dies
 * back to Edolas dirt, so carrying it home never turns vanilla dirt jade.
 */
public class EdolasGrassBlock extends GrassBlock {
    private static final MapCodec<EdolasGrassBlock> CODEC = simpleCodec(EdolasGrassBlock::new);

    public EdolasGrassBlock(Properties props) {
        super(props);
    }

    @Override
    @SuppressWarnings("unchecked")
    public MapCodec<GrassBlock> codec() {
        return (MapCodec<GrassBlock>) (MapCodec<?>) CODEC;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canBeGrass(state, level, pos)) {
            level.setBlockAndUpdate(pos, EdolasTerrain.DIRT.get().defaultBlockState());
            return;
        }
        if (level.getMaxLocalRawBrightness(pos.above()) < 9) return;
        BlockState grass = defaultBlockState();
        for (int i = 0; i < 4; i++) {
            BlockPos next = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
            if (EdolasTerrain.isDirt(level.getBlockState(next)) && canPropagate(grass, level, next))
                level.setBlockAndUpdate(next, grass.setValue(SNOWY, level.getBlockState(next.above()).is(Blocks.SNOW)));
        }
    }

    /** As vanilla: grass survives under snow layers and transparent blocks, not under a full opaque block. */
    static boolean canBeGrass(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState top = level.getBlockState(above);
        if (top.is(Blocks.SNOW) && top.getValue(SnowLayerBlock.LAYERS) == 1) return true;
        if (top.getFluidState().getAmount() == 8) return false;
        int light = LightEngine.getLightBlockInto(level, state, pos, top, above, Direction.UP, top.getLightBlock(level, above));
        return light < level.getMaxLightLevel();
    }

    static boolean canPropagate(BlockState state, LevelReader level, BlockPos pos) {
        return canBeGrass(state, level, pos) && !level.getFluidState(pos.above()).is(FluidTags.WATER);
    }
}
