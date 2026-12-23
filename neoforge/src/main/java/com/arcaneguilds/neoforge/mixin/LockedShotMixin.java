package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.land.Land;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Arrows and other shots change no blocks on locked land. */
@Mixin(Projectile.class)
abstract class LockedShotMixin {
    @Inject(method = "mayInteract", at = @At("HEAD"), cancellable = true)
    private void keepBlocks(Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        var shot = (Projectile) (Object) this;
        if (Land.blocksShot(shot, shot.getOwner(), pos)) cir.setReturnValue(false);
    }
}
