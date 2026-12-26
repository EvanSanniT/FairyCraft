package com.arcaneguilds.neoforge.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Switches off FTB Essentials' /home, /sethome, /delhome and /listhomes: {@link com.arcaneguilds.gem.Homes} has the same
 * names, and Minecraft would mix the two. Skipped without that mod.
 */
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbessentials.commands.impl.teleporting.HomeCommand", remap = false)
abstract class FtbHomeMixin {

    @Inject(method = "enabled()Z", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void oursInstead(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }
}
