package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.world.spirit.client.SpiritSky;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The Spirit World's terrain fog takes the violet of its horizon, after vanilla has set the fog up. */
@Mixin(FogRenderer.class)
abstract class SpiritFogMixin {
    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void spiritFog(Camera camera, FogRenderer.FogMode mode, float far, boolean thick, float partialTick,
                                  CallbackInfo ci) {
        SpiritSky.applyFog(camera, mode);
    }
}
