package com.arcaneguilds.fabric.mixin;

import com.arcaneguilds.core.event.CommonEvents;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
abstract class GuildTabMixin {
    @Inject(method = "getTabListDisplayName", at = @At("RETURN"), cancellable = true)
    private void guildTab(CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(
                CommonEvents.displayName((ServerPlayer) (Object) this, cir.getReturnValue()));
    }
}
