package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.world.spirit.client.SpiritSky;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In the Celestial Spirit World its own starfield replaces the vanilla sky, and there are no block clouds. */
@Mixin(LevelRenderer.class)
abstract class SpiritSkyMixin {
    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void spiritSky(Matrix4f frustum, Matrix4f projection, float partialTick, Camera camera,
                           boolean foggy, Runnable fogSetup, CallbackInfo ci) {
        if (!SpiritSky.active()) return;
        fogSetup.run();
        if (SpiritSky.render(frustum, partialTick)) ci.cancel();
    }

    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void spiritClouds(CallbackInfo ci) {
        if (SpiritSky.active()) ci.cancel();
    }
}
