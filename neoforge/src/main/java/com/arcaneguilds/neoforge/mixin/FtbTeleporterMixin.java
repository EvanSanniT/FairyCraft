package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.neoforge.compat.FtbEssentials;
import com.arcaneguilds.world.edolas.warp.OutsideTravel;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;
import java.util.function.ToIntFunction;

/**
 * Every FTB Essentials teleport passes through this class. It keeps moving the players; {@link OutsideTravel} decides
 * whether and when, and what they read. Skipped without that mod, and a hook that no longer fits a newer version of
 * it is left out rather than stopping the server.
 */
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbessentials.util.WarmupCooldownTeleporter", remap = false)
abstract class FtbTeleporterMixin {
    private static final String RESULT = "Ldev/ftb/mods/ftbessentials/util/TeleportPos$TeleportResult;";
    private static final String TELEPORT = "teleport(Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Function;)" + RESULT;
    private static final String TELEPORT_NOW = "teleportNow(Lnet/minecraft/server/level/ServerPlayer;Ldev/ftb/mods/ftbessentials/util/TeleportPos;)" + RESULT;
    private static final String APPLY = "Ljava/util/function/ToIntFunction;applyAsInt(Ljava/lang/Object;)I";
    private static final String TELL = "Lnet/minecraft/server/level/ServerPlayer;displayClientMessage(Lnet/minecraft/network/chat/Component;Z)V";

    @Inject(method = TELEPORT, at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void mayTheyLeave(ServerPlayer p, Function<?, ?> to, CallbackInfoReturnable<Object> cir) {
        refuse(OutsideTravel.refusal(p), cir);
    }

    /** It has looked for the place and nothing has started yet. */
    @Inject(method = TELEPORT, at = @At(value = "INVOKE", target = "Ljava/util/function/Function;apply(Ljava/lang/Object;)Ljava/lang/Object;", shift = At.Shift.AFTER),
            cancellable = true, require = 0, remap = false)
    private void isThereAPlace(ServerPlayer p, Function<?, ?> to, CallbackInfoReturnable<Object> cir) {
        refuse(OutsideTravel.lost(), cir);
    }

    @Redirect(method = TELEPORT, at = @At(value = "INVOKE", target = APPLY), require = 0, remap = false)
    private int ourWarmUp(ToIntFunction<Object> config, Object p) {
        OutsideTravel.warmUp((ServerPlayer) p);
        return OutsideTravel.WARMUP_SECONDS;
    }

    /** Our shared wait stands in for its cooldown per command, except where that is there to be long. */
    @Redirect(method = "checkCooldown(Lnet/minecraft/server/level/ServerPlayer;)" + RESULT, at = @At(value = "INVOKE", target = APPLY), require = 0, remap = false)
    private int ourCooldown(ToIntFunction<Object> config, Object p) {
        return OutsideTravel.ownCooldown() ? config.applyAsInt(p) : 0;
    }

    @Inject(method = TELEPORT_NOW, at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void stillNoFight(ServerPlayer p, @Coerce Object to, CallbackInfoReturnable<Object> cir) {
        refuse(OutsideTravel.stopped(p), cir);
    }

    @Inject(method = TELEPORT_NOW, at = @At("RETURN"), require = 0, remap = false)
    private void theyArrived(ServerPlayer p, @Coerce Object to, CallbackInfoReturnable<Object> cir) {
        if (FtbEssentials.succeeded(cir.getReturnValue())) OutsideTravel.arrived(p);
        else OutsideTravel.forget(p);
    }

    @Redirect(method = {"tickWarmups(Lnet/minecraft/server/MinecraftServer;)V", "cancelWarmup(Lnet/minecraft/server/level/ServerPlayer;)V"},
            at = @At(value = "INVOKE", target = TELL), require = 0, remap = false)
    private static void ourWords(ServerPlayer p, Component theirs, boolean bar) {
        if (!(theirs.getContents() instanceof TranslatableContents text)) p.displayClientMessage(theirs, bar);
        else if (text.getKey().equals("ftbessentials.teleport.interrupted")) OutsideTravel.cancelled(p);
        else if (text.getKey().equals("ftbessentials.teleport.notify")) OutsideTravel.countdown(p, 1);
        else p.displayClientMessage(theirs, bar);
    }

    private static void refuse(String why, CallbackInfoReturnable<Object> cir) {
        Object failed = why == null ? null : FtbEssentials.failed(why);
        if (failed != null) cir.setReturnValue(failed);
    }
}
