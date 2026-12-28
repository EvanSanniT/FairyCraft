package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.client.AdFilm;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Records finished frames and sets the lens for the film director ({@link AdFilm}); does nothing in a normal game. */
@Mixin(GameRenderer.class)
abstract class FilmFrameMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void arcaneguilds$film(DeltaTracker delta, boolean level, CallbackInfo ci) {
        AdFilm.frame();
    }

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void arcaneguilds$lens(Camera camera, float partial, boolean setting, CallbackInfoReturnable<Double> cir) {
        if (setting && AdFilm.fov() > 0) cir.setReturnValue(AdFilm.fov());
    }
}
