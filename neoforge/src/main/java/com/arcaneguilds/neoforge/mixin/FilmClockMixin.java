package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.neoforge.film.Film;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Film mode only (see {@link Film}). */
@Mixin(targets = "net.minecraft.client.DeltaTracker$Timer")
abstract class FilmClockMixin {
    @ModifyVariable(method = "advanceTime", at = @At("HEAD"), argsOnly = true)
    private long fairycraft$film(long time) {
        return Film.ON ? Film.clock(time) : time;
    }
}
