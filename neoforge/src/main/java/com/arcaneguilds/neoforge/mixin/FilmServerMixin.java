package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.neoforge.film.Film;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.function.BooleanSupplier;

/** Film mode only (see {@link Film}). */
@Mixin(MinecraftServer.class)
abstract class FilmServerMixin {
    @Inject(method = "tickServer", at = @At("HEAD"))
    private void fairycraft$gate(BooleanSupplier time, CallbackInfo ci) {
        if (Film.ON) Film.serverGate();
    }

    @Inject(method = "tickServer", at = @At("RETURN"))
    private void fairycraft$done(BooleanSupplier time, CallbackInfo ci) {
        if (Film.ON) Film.serverTicked();
    }
}
