package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.world.edolas.client.EdolasSky;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the Edolas moons after the vanilla sky (skipped on vanilla's early returns, e.g. in lava). */
@Mixin(LevelRenderer.class)
abstract class EdolasSkyMixin {
    @Inject(method = "renderSky", at = @At("TAIL"))
    private void edolasMoons(Matrix4f frustum, Matrix4f projection, float partialTick, Camera camera,
                             boolean foggy, Runnable fogSetup, CallbackInfo ci) {
        EdolasSky.render(frustum, partialTick);
    }
}
