package com.arcaneguilds.fabric.mixin;

import com.arcaneguilds.magic.client.OverheadBars;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A boss whose bar shows its name needs no name tag too ({@link OverheadBars}). */
@Mixin(EntityRenderer.class)
abstract class BossNameMixin {
    @Inject(method = "renderNameTag", at = @At("HEAD"), cancellable = true)
    private void fairycraftNamed(Entity entity, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partial, CallbackInfo ci) {
        if (OverheadBars.named(entity)) ci.cancel();
    }
}
