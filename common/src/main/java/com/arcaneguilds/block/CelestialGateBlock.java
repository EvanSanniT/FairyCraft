package com.arcaneguilds.block;

import com.arcaneguilds.world.spirit.GateRitual;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Step S1.8: the Celestial Gate, a physical gate to the Spirit World. A Celestial Spirit mage with a gold key opens it
 * with a short ritual ({@link GateRitual#useGate}) and may bring guests who stand in the circle around it; inside the
 * Spirit World the same gate takes you home. Crafted, so a guild can set one in its hall.
 */
public class CelestialGateBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<CelestialGateBlock> CODEC = simpleCodec(CelestialGateBlock::new);

    // base and step, then the two posts, the lintel and the star panel (facing north; the model matches)
    private static final VoxelShape BASE = Shapes.or(Block.box(0, 0, 0, 16, 3, 16), Block.box(2, 3, 2, 14, 5, 14));
    private static final VoxelShape NS = Shapes.or(BASE, Block.box(2, 5, 6, 4, 16, 10), Block.box(12, 5, 6, 14, 16, 10),
            Block.box(4, 14, 6, 12, 16, 10), Block.box(4, 5, 7.5, 12, 14, 8.5));
    private static final VoxelShape EW = Shapes.or(BASE, Block.box(6, 5, 2, 10, 16, 4), Block.box(6, 5, 12, 10, 16, 14),
            Block.box(6, 14, 4, 10, 16, 12), Block.box(7.5, 5, 4, 8.5, 14, 12));

    public CelestialGateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NS : EW;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) GateRitual.useGate(sp, pos);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** A slow drift of starlight through the arch. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) != 0) return;
        boolean z = state.getValue(FACING).getAxis() == Direction.Axis.Z;
        double across = .3 + random.nextDouble() * .4, up = .4 + random.nextDouble() * .5;
        double x = pos.getX() + (z ? across : .5), zz = pos.getZ() + (z ? .5 : across);
        level.addParticle(ParticleTypes.END_ROD, x, pos.getY() + up, zz, 0, .01, 0);
    }
}
