package com.arcaneguilds.fabric.mixin;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.guild.DefenseRequests;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.PracticeArena;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class DamageMixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true, order = 900)
    private void guardDamage(
            DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        var target = (LivingEntity) (Object) this;
        if (!target.level().isClientSide && ArcaneGuilds.blocksDamage(target, source))
            cir.setReturnValue(false);
    }

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float punch(float amount, DamageSource source, float original) {
        return Casting.punch((LivingEntity) (Object) this, source, amount);
    }

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
    private void skipJobLoot(ServerLevel level, DamageSource source, CallbackInfo ci) {
        var entity = (LivingEntity) (Object) this;
        if (DefenseRequests.encounterMob(entity) || PracticeArena.isDummy(entity)) ci.cancel();
    }
}
