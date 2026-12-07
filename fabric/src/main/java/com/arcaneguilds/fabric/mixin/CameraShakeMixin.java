package com.arcaneguilds.fabric.mixin;

import com.arcaneguilds.magic.client.ImpactFx;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric's hook for the light camera shake on heavy magic impacts (NeoForge uses ViewportEvent). */
@Mixin(Camera.class)
abstract class CameraShakeMixin {
    @Unique private static final double[] arcaneguilds$shake = new double[2];

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    public abstract float getYRot();

    @Shadow
    public abstract float getXRot();

    @Inject(method = "setup", at = @At("TAIL"))
    private void arcaneguilds$shake(
            BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partial, CallbackInfo ci) {
        ImpactFx.cameraShake(partial, arcaneguilds$shake);
        if (arcaneguilds$shake[0] == 0 && arcaneguilds$shake[1] == 0) return;
        setRotation(getYRot() + (float) arcaneguilds$shake[0], getXRot() + (float) arcaneguilds$shake[1]);
    }
}
