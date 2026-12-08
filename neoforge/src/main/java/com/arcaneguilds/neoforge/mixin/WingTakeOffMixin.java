package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.Wings;

import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Satan Soul's wings let a player start gliding without an elytra (see Wings). */
@Mixin(Player.class)
abstract class WingTakeOffMixin {
    @Inject(method = "tryToStartFallFlying", at = @At("HEAD"), cancellable = true)
    private void arcaneguilds$wings(CallbackInfoReturnable<Boolean> cir) {
        Player p = (Player) (Object) this;
        if (!Wings.canTakeOff(p)) return;
        p.startFallFlying();
        cir.setReturnValue(true);
    }
}
