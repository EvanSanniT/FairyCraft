package com.arcaneguilds.fabric.mixin;

import com.arcaneguilds.world.DayCycle;

import net.minecraft.client.multiplayer.ClientLevel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Long days and short nights ({@link DayCycle}), on the client. */
@Mixin(ClientLevel.class)
abstract class ClientDayCycleMixin {
    @ModifyArg(
            method = "tickTime",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;setDayTime(J)V"))
    private long longDays(long vanillaNext) {
        return DayCycle.next(vanillaNext - 1, ((ClientLevel) (Object) this).getGameTime());
    }
}
