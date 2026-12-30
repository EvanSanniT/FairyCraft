package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.quest.RandomTeleport;
import com.arcaneguilds.world.edolas.warp.OutsideTravel;
import com.arcaneguilds.world.edolas.warp.OutsideTravel.Trip;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Names where FTB Essentials' /spawn, /playerspawn, /back and /rtp go ({@link FtbTeleporterMixin}), keeps /rtp out in the
 * wilds and on dry, open ground ({@link RandomTeleport}), and has it speak in our words. Skipped without that mod.
 */
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbessentials.commands.groups.TeleportingCommands", remap = false)
abstract class FtbTravelCommandsMixin {
    private static final String FIND = "findBlockPos(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;II)"
            + "Ldev/ftb/mods/ftbessentials/util/TeleportPos;";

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
        RandomTeleport.begin();
    }

    @Inject(method = "rtp(Lnet/minecraft/server/level/ServerPlayer;II)I", at = @At("RETURN"), require = 0, remap = false)
    private static void rtpEnds(ServerPlayer p, int a, int b, CallbackInfoReturnable<Integer> cir) {
        OutsideTravel.end();
    }

    @ModifyVariable(method = FIND, at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0, remap = false)
    private static int rtpNearest(int min, ServerLevel level) {
        return RandomTeleport.nearest(level, min);
    }

    @ModifyVariable(method = FIND, at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0, remap = false)
    private static int rtpFarthest(int max, ServerLevel level, ServerPlayer p, int min) {
        return RandomTeleport.farthest(level, min, max);
    }

    /** Its first check of each spot it rolls, before it loads any land. */
    @Redirect(method = FIND, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/border/WorldBorder;isWithinBounds(Lnet/minecraft/core/BlockPos;)Z"),
            require = 0, remap = false)
    private static boolean rtpAllows(WorldBorder border, BlockPos pos, ServerLevel level) {
        return border.isWithinBounds(pos) && RandomTeleport.promising(level, pos);
    }

    /** Its idea of the ground is anything that isn't leaves, water too. It takes nothing at y 0 or below. */
    @Redirect(method = FIND, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getHeightmapPos(Lnet/minecraft/world/level/levelgen/Heightmap$Types;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/BlockPos;"),
            require = 0, remap = false)
    private static BlockPos rtpGround(ServerLevel level, Heightmap.Types type, BlockPos pos) {
        return RandomTeleport.landing(level, type, pos);
    }

    /** Under a roof (the Nether) it looks round for a floor with three empty blocks over it. That floor mustn't hurt. */
    @Redirect(method = FIND, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;isEmptyBlock(Lnet/minecraft/core/BlockPos;)Z"),
            require = 0, remap = false)
    private static boolean rtpFloor(ServerLevel level, BlockPos pos) {
        return level.isEmptyBlock(pos) && level.getWorldBorder().isWithinBounds(pos) && !RandomTeleport.hurts(level.getBlockState(pos.below()));
    }

    /** "Looking for...", "Found good location after..." and the rest: ours is the countdown. */
    @Redirect(method = {"rtp(Lnet/minecraft/server/level/ServerPlayer;II)I", FIND, "name=/^lambda\\$rtp\\$/"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;displayClientMessage(Lnet/minecraft/network/chat/Component;Z)V"),
            require = 0, remap = false)
    private static void rtpWords(ServerPlayer p, Component theirs, boolean bar) {
        String key = theirs.getContents() instanceof TranslatableContents text ? text.getKey() : "";
        switch (key) {
            case "ftbessentials.rtp.looking", "ftbessentials.rtp.found" -> {}
            case "ftbessentials.rtp.failed" -> OutsideTravel.foundNowhere();
            case "ftbessentials.rtp.not_here" -> p.displayClientMessage(Component.literal("/rtp doesn't work in this world."), bar);
            default -> p.displayClientMessage(Component.literal("/rtp isn't set up right. Please tell staff."), bar);
        }
    }
}
