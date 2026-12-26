package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.world.edolas.warp.OutsideTravel;
import com.arcaneguilds.world.edolas.warp.OutsideTravel.Trip;

import net.minecraft.server.level.ServerPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Names where FTB Essentials' /spawn, /playerspawn, /back and /rtp go ({@link FtbTeleporterMixin}). Skipped without that mod. */
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbessentials.commands.groups.TeleportingCommands", remap = false)
abstract class FtbTravelCommandsMixin {

    @Inject(method = "spawn(Lnet/minecraft/server/level/ServerPlayer;)I", at = @At("HEAD"), require = 0, remap = false)
    private static void spawnBegins(ServerPlayer p, CallbackInfoReturnable<Integer> cir) {
        OutsideTravel.begin(p, Trip.spawn());
    }

    @Inject(method = "spawn(Lnet/minecraft/server/level/ServerPlayer;)I", at = @At("RETURN"), require = 0, remap = false)
    private static void spawnEnds(ServerPlayer p, CallbackInfoReturnable<Integer> cir) {
        OutsideTravel.end();
    }

    @Inject(method = "playerSpawn(Lnet/minecraft/server/level/ServerPlayer;)I", at = @At("HEAD"), require = 0, remap = false)
    private static void playerSpawnBegins(ServerPlayer p, CallbackInfoReturnable<Integer> cir) {
        OutsideTravel.begin(p, Trip.bed());
    }

    @Inject(method = "playerSpawn(Lnet/minecraft/server/level/ServerPlayer;)I", at = @At("RETURN"), require = 0, remap = false)
    private static void playerSpawnEnds(ServerPlayer p, CallbackInfoReturnable<Integer> cir) {
        OutsideTravel.end();
    }

    @Inject(method = "back(Lnet/minecraft/server/level/ServerPlayer;)I", at = @At("HEAD"), require = 0, remap = false)
    private static void backBegins(ServerPlayer p, CallbackInfoReturnable<Integer> cir) {
        OutsideTravel.begin(p, Trip.back());
    }

    @Inject(method = "back(Lnet/minecraft/server/level/ServerPlayer;)I", at = @At("RETURN"), require = 0, remap = false)
    private static void backEnds(ServerPlayer p, CallbackInfoReturnable<Integer> cir) {
        OutsideTravel.end();
    }

    @Inject(method = "rtp(Lnet/minecraft/server/level/ServerPlayer;II)I", at = @At("HEAD"), require = 0, remap = false)
    private static void rtpBegins(ServerPlayer p, int a, int b, CallbackInfoReturnable<Integer> cir) {
        OutsideTravel.begin(p, Trip.wilds());
    }

    @Inject(method = "rtp(Lnet/minecraft/server/level/ServerPlayer;II)I", at = @At("RETURN"), require = 0, remap = false)
    private static void rtpEnds(ServerPlayer p, int a, int b, CallbackInfoReturnable<Integer> cir) {
        OutsideTravel.end();
    }
}
