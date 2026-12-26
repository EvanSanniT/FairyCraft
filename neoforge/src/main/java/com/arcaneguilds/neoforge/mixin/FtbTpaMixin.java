package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.world.edolas.warp.OutsideTravel;
import com.arcaneguilds.world.edolas.warp.OutsideTravel.Trip;

import net.minecraft.server.level.ServerPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.UUID;

/** Names whom an accepted FTB Essentials /tpa or /tpahere goes to ({@link FtbTeleporterMixin}). Skipped without that mod. */
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbessentials.commands.impl.teleporting.TPACommand", remap = false)
abstract class FtbTpaMixin {
    @org.spongepowered.asm.mixin.Shadow(remap = false)
    private static HashMap<UUID, ?> requests() {
        throw new AssertionError();
    }

    @Inject(method = "tpaccept(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;)I", at = @At("HEAD"), require = 0, remap = false)
    private void tpacceptBegins(ServerPlayer p, String id, CallbackInfoReturnable<Integer> cir) {
        String to = com.arcaneguilds.neoforge.compat.FtbEssentials.destination(requests(), p, id);
        OutsideTravel.begin(p, Trip.player(to));
    }

    @Inject(method = "tpaccept(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;)I", at = @At("RETURN"), require = 0, remap = false)
    private void tpacceptEnds(ServerPlayer p, String id, CallbackInfoReturnable<Integer> cir) {
        OutsideTravel.end();
    }
}
