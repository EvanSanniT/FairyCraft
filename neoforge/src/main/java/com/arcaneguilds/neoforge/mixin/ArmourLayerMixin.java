package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.client.ArmourLook;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Players never draw worn vanilla armour (Evan, Dec 20): see {@link ArmourLook}. */
@Mixin(HumanoidArmorLayer.class)
abstract class ArmourLayerMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void hideVanillaArmour(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity,
                                   float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                                   float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (ArmourLook.hideWornArmour(entity)) ci.cancel();
    }
}
