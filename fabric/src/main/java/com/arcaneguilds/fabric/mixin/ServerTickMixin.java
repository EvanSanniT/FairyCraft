package com.arcaneguilds.fabric.mixin;

import com.arcaneguilds.magic.Casting;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
abstract class ServerTickMixin {
    @Inject(method = "tickNonPassenger", at = @At("HEAD"))
    private void beforeTick(Entity e, CallbackInfo ci) {
        Casting.entityTick(e);
    }

    @Inject(method = "tickNonPassenger", at = @At("RETURN"))
    private void afterTick(Entity e, CallbackInfo ci) {
        Casting.holdPinned(e);
    }

    @Inject(
            method = "tickPassenger",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;rideTick()V"))
    private void beforeRide(Entity mount, Entity rider, CallbackInfo ci) {
        Casting.entityTick(rider);
    }

    @Inject(
            method = "tickPassenger",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/entity/Entity;rideTick()V",
                            shift = At.Shift.AFTER))
    private void afterRide(Entity mount, Entity rider, CallbackInfo ci) {
        Casting.holdPinned(rider);
    }
}
