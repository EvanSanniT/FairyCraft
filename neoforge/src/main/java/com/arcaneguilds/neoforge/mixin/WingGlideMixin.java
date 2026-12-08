package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.Wings;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Satan Soul's wings keep a glide going without an elytra (see Wings). */
@Mixin(LivingEntity.class)
abstract class WingGlideMixin {
    @Inject(method = "updateFallFlying", at = @At("HEAD"), cancellable = true)
    private void arcaneguilds$wings(CallbackInfo ci) {
        if (!((Object) this instanceof Player p) || !p.isFallFlying() || !Wings.active(p)) return;
        if (Wings.mustLand(p) && !p.level().isClientSide) p.stopFallFlying();
        ci.cancel();
    }
}
