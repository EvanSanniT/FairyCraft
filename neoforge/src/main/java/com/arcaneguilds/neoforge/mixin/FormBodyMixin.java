package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.client.TakeOverWorn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;

@Mixin(PlayerRenderer.class)
abstract class FormBodyMixin {
    /** Take Over magic: the mage's own body is hidden while the creature's stands in for it (Evan, Dec 24). */
    @Inject(method = "setModelProperties", at = @At("TAIL"))
    private void hideTakenOverBody(AbstractClientPlayer player, CallbackInfo ci) {
        TakeOverWorn.hideBody(((PlayerRenderer) (Object) this).getModel(), player);
    }
}
