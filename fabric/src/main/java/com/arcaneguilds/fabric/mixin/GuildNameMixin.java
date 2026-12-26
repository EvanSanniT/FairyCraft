package com.arcaneguilds.fabric.mixin;

import com.arcaneguilds.core.event.CommonEvents;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class GuildNameMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void guildName(CallbackInfoReturnable<Component> cir) {
        if ((Object) this instanceof ServerPlayer p)
            cir.setReturnValue(CommonEvents.displayName(p, cir.getReturnValue()));
        else if (((Player) (Object) this).level().isClientSide)
            cir.setReturnValue(com.arcaneguilds.law.client.LawClient.name((Player) (Object) this, cir.getReturnValue()));
    }
}
