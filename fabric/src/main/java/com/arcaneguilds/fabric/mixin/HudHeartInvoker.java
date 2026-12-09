package com.arcaneguilds.fabric.mixin;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Gui.class)
interface HudHeartInvoker {
    @Invoker("renderHearts")
    void invokeRenderHearts(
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
            boolean blinking);
}
