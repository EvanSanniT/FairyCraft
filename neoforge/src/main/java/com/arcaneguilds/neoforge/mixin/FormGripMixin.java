package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.client.PlayerFormLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

@Mixin(ItemInHandRenderer.class)
abstract class FormGripMixin {
    @Inject(method = "renderItem", at = @At("HEAD"))
    private void drawFormGrip(LivingEntity owner, ItemStack item, ItemDisplayContext display, boolean left,
                              PoseStack stack, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (!item.isEmpty()) PlayerFormLayer.heldItem(owner, display, stack, light);
    }
}
