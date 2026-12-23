package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.land.Land;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fire on locked land spreads to nothing and burns nothing. */
@Mixin(FireBlock.class)
abstract class LockedFireMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void tameFire(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (Land.tamesFire(level, pos)) ci.cancel();
    }
}
