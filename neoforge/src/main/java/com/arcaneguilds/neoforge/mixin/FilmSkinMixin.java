package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.neoforge.film.Film;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Film mode only (see {@link Film}). */
@Mixin(AbstractClientPlayer.class)
abstract class FilmSkinMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void fairycraft$film(CallbackInfoReturnable<PlayerSkin> cir) {
        if (Film.ON) cir.setReturnValue(Film.skin(cir.getReturnValue()));
    }
}
