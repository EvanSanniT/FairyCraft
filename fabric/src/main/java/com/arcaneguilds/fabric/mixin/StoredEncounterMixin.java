package com.arcaneguilds.fabric.mixin;

import com.arcaneguilds.guild.DefenseRequests;
import com.arcaneguilds.magic.PracticeArena;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PersistentEntitySectionManager.class)
abstract class StoredEncounterMixin {
    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void discardExpiredEncounter(
            EntityAccess entry, boolean fromDisk, CallbackInfoReturnable<Boolean> cir) {
        if (fromDisk && entry instanceof Entity entity
                && (DefenseRequests.encounterMob(entity) || PracticeArena.isDummy(entity)))
            cir.setReturnValue(false);
    }
}
