package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.land.Land;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Paintings, item frames, armour stands, carts and boats on locked land, or on a guild's land for strangers, can't be broken, by hand, arrow or blast. */
@Mixin({BlockAttachedEntity.class, ItemFrame.class, ArmorStand.class, net.minecraft.world.entity.vehicle.VehicleEntity.class})
abstract class LockedDecorMixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void keepDecor(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (Land.blocksDecor((Entity) (Object) this, source)) cir.setReturnValue(false);
    }
}
