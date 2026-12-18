package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.world.edolas.client.EdolasFog;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Thickens the Edolas terrain fog near the ground, after vanilla has set it up. */
@Mixin(FogRenderer.class)
abstract class EdolasFogMixin {
    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void edolasGroundHaze(Camera camera, FogRenderer.FogMode mode, float far, boolean thick,
                                         float partialTick, CallbackInfo ci) {
        EdolasFog.apply(camera, mode, far);
    }
}
