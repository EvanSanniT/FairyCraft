package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.quest.VanillaMobs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.VillageSiege;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No zombie sieges where Minecraft's monsters stay out. There is no game rule for them. */
@Mixin(VillageSiege.class)
abstract class VillageSiegeMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void noSiege(ServerLevel level, boolean enemies, boolean friendlies, CallbackInfoReturnable<Integer> cir) {
        if (VanillaMobs.off(level.dimension())) cir.setReturnValue(0);
    }
}
