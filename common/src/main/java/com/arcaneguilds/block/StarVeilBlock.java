package com.arcaneguilds.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The starlight in the ring of the Gate of Keys ({@link com.arcaneguilds.world.spirit.SpiritEntrance}). You can walk
 * into it; whether you come out in the Spirit World or back where you stood is the gate's to say. It drops nothing and
 * only creative players can take it away.
 */
public class StarVeilBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 0, 7, 16, 16, 9);

    public StarVeilBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(14) != 0) return;
        double out = random.nextBoolean() ? .35 : -.35;
        level.addParticle(ParticleTypes.END_ROD, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                pos.getZ() + .5 + out, 0, .008, out * .03);
    }
}
