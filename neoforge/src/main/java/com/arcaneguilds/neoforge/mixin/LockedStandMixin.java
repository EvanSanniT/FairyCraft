package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.land.Land;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nobody dresses or strips armour stands on locked land. */
@Mixin(ArmorStand.class)
abstract class LockedStandMixin {
    @Inject(method = "interactAt", at = @At("HEAD"), cancellable = true)
    private void keepStand(Player player, Vec3 at, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (Land.blocksDecor((Entity) (Object) this, player)) cir.setReturnValue(InteractionResult.FAIL);
    }
}
