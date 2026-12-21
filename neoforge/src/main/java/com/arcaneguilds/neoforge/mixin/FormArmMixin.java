package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.client.PlayerFormLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;

@Mixin(PlayerRenderer.class)
abstract class FormArmMixin {
    @Inject(method = "renderHand", at = @At("TAIL"))
    private void drawFormArm(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                             ModelPart arm, ModelPart sleeve, CallbackInfo ci) {
        PlayerFormLayer.firstPerson((PlayerRenderer) (Object) this, stack, buffers, player, arm, light);
    }
}
