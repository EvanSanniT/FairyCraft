package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.client.AdFilm;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The film director's camera ({@link AdFilm}); does nothing in a normal game. */
@Mixin(Camera.class)
abstract class FilmCameraMixin {
    @Shadow protected abstract void setPosition(double x, double y, double z);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "setup", at = @At("TAIL"))
    private void arcaneguilds$film(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partial, CallbackInfo ci) {
        double[] at = AdFilm.camera(partial);
        if (at == null) return;
        setRotation((float) at[3], (float) at[4]);
        setPosition(at[0], at[1], at[2]);
    }
}
