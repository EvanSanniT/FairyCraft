package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.Exceeds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Let vanilla reset its floating counter while the server is setting a Slayer down. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ExceedLandingMixin {
    @Shadow public ServerPlayer player;
    @Shadow private boolean clientIsFloating;

    @Inject(method = "tick", at = @At("HEAD"))
    private void arcaneguilds$exceedLanding(CallbackInfo ci) {
        if (clientIsFloating && Exceeds.landing(player)) clientIsFloating = false;
    }
}
