package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.client.GearPanel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Draws the panel behind the gear columns and keeps clicks on it from dropping items (Evan, Dec 20), and the My Look button. */
@Mixin(InventoryScreen.class)
abstract class GearScreenMixin extends AbstractContainerScreen<InventoryMenu> {
    protected GearScreenMixin(InventoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "renderBg", at = @At("TAIL"))
    private void fairycraftPanel(GuiGraphics g, float partialTick, int mouseX, int mouseY, CallbackInfo ci) {
        if (com.arcaneguilds.magic.gear.GearSlots.hideSlots.getAsBoolean()) return;
        GearPanel.draw(g, this.leftPos, this.topPos, mouseX, mouseY);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void fairycraftTooltip(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (com.arcaneguilds.magic.gear.GearSlots.hideSlots.getAsBoolean()) return;
        GearPanel.tooltip(g, this.font, this.hoveredSlot, mouseX, mouseY);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void fairycraftMyLook(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (com.arcaneguilds.magic.gear.GearSlots.hideSlots.getAsBoolean()) return;
        if (GearPanel.clicked(mouseX, mouseY, button, this.leftPos, this.topPos)) cir.setReturnValue(true);
    }

    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
    private void fairycraftInside(double mouseX, double mouseY, int left, int top, int button,
                                  CallbackInfoReturnable<Boolean> cir) {
        if (com.arcaneguilds.magic.gear.GearSlots.hideSlots.getAsBoolean()) return;
        if (GearPanel.inside(mouseX, mouseY, left, top)) cir.setReturnValue(false);
    }
}
