package com.arcaneguilds.fabric.mixin;

import com.arcaneguilds.fabric.FabricStore;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class EntitySaveMixin {
    @Inject(method = "load", at = @At("RETURN"))
    private void readPortedData(CompoundTag data, CallbackInfo ci) {
        FabricStore.readLegacy((Entity) (Object) this, data);
    }
}
