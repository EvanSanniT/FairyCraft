package com.arcaneguilds.fabric.mixin;

import com.arcaneguilds.world.DayCycle;

import net.minecraft.server.level.ServerLevel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Long days and short nights ({@link DayCycle}), on the server. */
@Mixin(ServerLevel.class)
abstract class ServerDayCycleMixin {
    @ModifyArg(
            method = "tickTime",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setDayTime(J)V"))
    private long longDays(long vanillaNext) {
        return DayCycle.next(vanillaNext - 1, ((ServerLevel) (Object) this).getGameTime());
    }
}
