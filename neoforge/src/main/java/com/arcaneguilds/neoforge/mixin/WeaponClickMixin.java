package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.client.ClientEvents;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class WeaponClickMixin {
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void fairycraftWeaponSwing(CallbackInfoReturnable<Boolean> callback) {
        if (ClientEvents.drawnWeapon()) {
            ClientEvents.weaponSwing();
            callback.setReturnValue(true);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void fairycraftWeaponHold(boolean attacking, CallbackInfo callback) {
        if (ClientEvents.drawnWeapon()) callback.cancel();
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void fairycraftWeaponArt(CallbackInfo callback) {
        if (ClientEvents.weaponArtClick()) callback.cancel();
    }
}
