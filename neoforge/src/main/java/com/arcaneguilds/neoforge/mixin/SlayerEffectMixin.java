package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.MotionSickness;
import com.arcaneguilds.magic.SlayerPassives;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class SlayerEffectMixin {
    @Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
    private void slayerImmunity(MobEffectInstance effect, CallbackInfoReturnable<Boolean> result) {
        if (SlayerPassives.rejectsEffect((LivingEntity)(Object)this, effect)) result.setReturnValue(false);
    }

    @Inject(method = "completeUsingItem", at = @At("HEAD"))
    private void drinkCure(CallbackInfo ci) {
        if ((Object)this instanceof ServerPlayer p) MotionSickness.drink(p, p.getUseItem());
    }
}
