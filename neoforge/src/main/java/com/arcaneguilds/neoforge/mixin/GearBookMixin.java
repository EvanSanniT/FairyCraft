package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.gear.GearLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RecipeBookComponent.class)
abstract class GearBookMixin {
    // Vanilla uses this result for the menu, hit tests and the recipe toggle on init and reopen.
    @Inject(method = "updateScreenPosition", at = @At("RETURN"), cancellable = true)
    private void fairycraftReserveGear(int width, int imageWidth, CallbackInfoReturnable<Integer> result) {
        if (Minecraft.getInstance().screen instanceof InventoryScreen inv && inv.getRecipeBookComponent() == (Object) this)
            result.setReturnValue(GearLayout.left(result.getReturnValue(), width, inv.getRecipeBookComponent().isVisible()));
    }
}
