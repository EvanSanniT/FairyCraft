package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.neoforge.test.ReleasePlaytest;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
abstract class PlaytestBlockWritesMixin {
    @Unique private static final boolean fairyCraft$auditWrites = Boolean.getBoolean("fairycraft.playtest");

    @Inject(method = "setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;", at = @At("RETURN"))
    private void fairyCraft$recordWrite(BlockPos pos, BlockState state, boolean moving,
                                       CallbackInfoReturnable<BlockState> result) {
        if (fairyCraft$auditWrites && result.getReturnValue() != null && result.getReturnValue() != state
                && ((LevelChunk) (Object) this).getLevel() instanceof ServerLevel level)
            ReleasePlaytest.blockChanged(level, pos);
    }
}
