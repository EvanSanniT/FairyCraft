package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.neoforge.film.Film;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Film mode only (see {@link Film}): with Iris installed, water and leaves in shader packs move at film speed too. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.SystemTimeUniforms$Timer", remap = false)
abstract class FilmShaderClockMixin {
    @ModifyVariable(method = "beginFrame", at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private long fairycraft$film(long nanos) {
        return Film.ON ? Film.shaderClock(nanos) : nanos;
    }
}
