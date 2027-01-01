package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.quest.VanillaMobs;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Minecraft's structures are built without the monsters that come with them: witches, guardians, mansion illagers. */
@Mixin(WorldGenRegion.class)
abstract class StructureMonstersMixin {
    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void leaveMonstersOut(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (VanillaMobs.banned(((WorldGenRegion) (Object) this).getLevel(), entity.getType())) cir.setReturnValue(false);
    }
}
