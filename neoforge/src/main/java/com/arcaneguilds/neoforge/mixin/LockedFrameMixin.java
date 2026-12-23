package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.land.Land;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nobody turns or fills item frames on locked land. */
@Mixin(ItemFrame.class)
abstract class LockedFrameMixin {
    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void keepFrame(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (Land.blocksDecor((Entity) (Object) this, player)) cir.setReturnValue(InteractionResult.FAIL);
    }
}
