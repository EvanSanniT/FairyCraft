package com.arcaneguilds.neoforge.mixin;

import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Minecraft's own lessons ("Move with W, A, S and D") and recipe notes sat on top of the quest panel, which has better ones. */
@Mixin(ToastComponent.class)
abstract class ToastMixin {
    @Inject(method = "addToast", at = @At("HEAD"), cancellable = true)
    private void fairycraftQuiet(Toast toast, CallbackInfo ci) {
        if (toast instanceof TutorialToast || toast instanceof RecipeToast) ci.cancel();
    }
}
