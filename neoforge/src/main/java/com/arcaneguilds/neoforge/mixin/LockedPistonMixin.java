package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.land.Land;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A piston can't push into, pull out of or break blocks on another guild's land, or a zone it stands outside. */
@Mixin(PistonStructureResolver.class)
abstract class LockedPistonMixin {
    @Shadow @Final private Level level;
    @Shadow @Final private BlockPos pistonPos;
    @Shadow @Final private Direction pushDirection;
    @Shadow @Final private List<BlockPos> toPush;
    @Shadow @Final private List<BlockPos> toDestroy;

    @Inject(method = "resolve", at = @At("RETURN"), cancellable = true)
    private void keepOut(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && Land.blocksPush(level, pistonPos, toPush, toDestroy, pushDirection)) cir.setReturnValue(false);
    }
}
