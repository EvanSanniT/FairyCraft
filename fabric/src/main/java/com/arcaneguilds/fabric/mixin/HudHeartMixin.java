package com.arcaneguilds.fabric.mixin;

import com.arcaneguilds.magic.client.ClientEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Hides the vanilla red health hearts for chosen mages while keeping absorption hearts and
 * positioning armor cleanly right above absorption rows (or above the hotbar when absorption is 0).
 */
@Mixin(Gui.class)
abstract class HudHeartMixin {
    @ModifyArg(
            method = "renderPlayerHealth",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/Gui;renderArmor(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/entity/player/Player;IIII)V"),
            index = 3)
    private int compactArmorRows(int numRows) {
        if (!ClientEvents.shouldHideVanillaHearts()) return numRows;
        var player = Minecraft.getInstance().player;
        return player == null ? 0 : Mth.ceil(player.getAbsorptionAmount() / 20.0f);
    }

    @Redirect(
            method = "renderPlayerHealth",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/Gui;renderHearts(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/entity/player/Player;IIIIFIIIZ)V"))
    private void skipVanillaHealthHearts(
            Gui instance,
            GuiGraphics graphics,
            Player player,
            int x,
            int y,
            int rowHeight,
            int regenIndex,
            float maxHealth,
            int health,
            int displayHealth,
            int absorption,
            boolean blinking) {
        if (!ClientEvents.shouldHideVanillaHearts()) {
            ((HudHeartInvoker) instance)
                    .invokeRenderHearts(
                            graphics, player, x, y, rowHeight, regenIndex, maxHealth, health, displayHealth, absorption, blinking);
        } else if (absorption > 0) {
            ((HudHeartInvoker) instance)
                    .invokeRenderHearts(
                            graphics, player, x, y, rowHeight, -1, 0f, 0, 0, absorption, false);
        }
    }
}
