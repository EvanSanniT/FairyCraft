package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.client.CastFx;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Third-person cast poses: after vanilla sets up the arms, CastFx blends in the move's pose. */
@Mixin(HumanoidModel.class)
abstract class CastPoseMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void arcaneguilds$castPose(
            LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch, CallbackInfo ci) {
        CastFx.apply((HumanoidModel<?>) (Object) this, entity, ageInTicks);
    }
}
