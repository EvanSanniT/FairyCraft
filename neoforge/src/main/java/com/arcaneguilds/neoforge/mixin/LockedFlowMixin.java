package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.land.Land;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Water and lava stop at the edge of another guild's land, and at a zone's edge from outside. */
@Mixin(FlowingFluid.class)
abstract class LockedFlowMixin {
    @Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true)
    private void stopAtBorder(LevelAccessor level, BlockPos pos, BlockState state, Direction direction, FluidState fluid, CallbackInfo ci) {
        if (Land.blocksFlow(level, pos.relative(direction.getOpposite()), pos)) ci.cancel();
    }
}
