package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.neoforge.film.Film;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Film mode only (see {@link Film}). */
@Mixin(Camera.class)
abstract class FilmCameraMixin {
    @Shadow private boolean detached;
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Shadow protected abstract void setPosition(double x, double y, double z);

    @Inject(method = "setup", at = @At("TAIL"))
    private void fairycraft$film(BlockGetter level, Entity entity, boolean thirdPerson, boolean mirrored, float partial,
            CallbackInfo ci) {
        if (!Film.ON || !Film.camera()) return;
        double[] v = Film.view(partial);
        setRotation((float) v[3], (float) v[4]);
        setPosition(v[0], v[1], v[2]);
        detached = true;
    }
}
