package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.world.DayCycle;

import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Long days and short nights ({@link DayCycle}), on server and client. A speed set with NeoForge's own option wins. */
@Mixin(Level.class)
abstract class DayCycleMixin {
    @Inject(method = "advanceDaytime", at = @At("HEAD"), cancellable = true)
    private void longDays(CallbackInfoReturnable<Long> cir) {
        Level level = (Level) (Object) this;
        if (level.getDayTimePerTick() >= 0) return;
        long now = level.getDayTime();
        cir.setReturnValue(DayCycle.next(now, level.getGameTime()) - now);
    }
}
