package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.world.edolas.warp.OutsideTravel;
import com.arcaneguilds.world.edolas.warp.OutsideTravel.Trip;

import net.minecraft.server.level.ServerPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Names the home FTB Essentials' /home goes to ({@link FtbTeleporterMixin}). Skipped without that mod. */
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbessentials.commands.impl.teleporting.HomeCommand", remap = false)
abstract class FtbHomeMixin {

    @Inject(method = "home(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;)I", at = @At("HEAD"), require = 0, remap = false)
    private void homeBegins(ServerPlayer p, String name, CallbackInfoReturnable<Integer> cir) {
        OutsideTravel.begin(p, Trip.home(name));
    }

    @Inject(method = "home(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;)I", at = @At("RETURN"), require = 0, remap = false)
    private void homeEnds(ServerPlayer p, String name, CallbackInfoReturnable<Integer> cir) {
        OutsideTravel.end();
    }
}
