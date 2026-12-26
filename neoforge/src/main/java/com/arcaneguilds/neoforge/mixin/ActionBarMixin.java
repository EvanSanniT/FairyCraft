package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.client.ActionBarDodge;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps the message above the hotbar off the chat ({@link ActionBarDodge}). */
@Mixin(Gui.class)
abstract class ActionBarMixin {
    @Shadow
    private Component overlayMessageString;

    @Inject(method = "renderOverlayMessage", at = @At("HEAD"))
    private void fairycraftDodge(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        int[] by = ActionBarDodge.shift(this.overlayMessageString);
        g.pose().pushPose();
        g.pose().translate(by[0], by[1], 0);
    }

    @Inject(method = "renderOverlayMessage", at = @At("RETURN"))
    private void fairycraftDodged(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        g.pose().popPose();
    }
}
