package com.arcaneguilds.crate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds nothing: it is only here so the crate can be drawn in 3D and move (CrateRenderer). */
public final class CrateBlockEntity extends BlockEntity {
    public CrateBlockEntity(BlockPos pos, BlockState state) {
        super(CrateRegistry.BLOCK_ENTITY.get(), pos, state);
    }

    public CrateKind kind() {
        return getBlockState().getBlock() instanceof CrateBlock b ? b.kind : CrateKind.VOTE;
    }
}
