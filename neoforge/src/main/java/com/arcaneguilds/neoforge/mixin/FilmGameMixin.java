package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.neoforge.film.Film;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Film mode only (see {@link Film}). */
@Mixin(GameRenderer.class)
abstract class FilmGameMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void fairycraft$film(DeltaTracker delta, boolean level, CallbackInfo ci) {
        if (Film.ON) Film.frame(Minecraft.getInstance());
    }
}
