package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.gear.GearSlots;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the FairyCraft armour and cosmetic columns to the player's own inventory (Evan, Dec 20). */
@Mixin(InventoryMenu.class)
abstract class GearMenuMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void fairycraftGear(Inventory inventory, boolean active, Player owner, CallbackInfo ci) {
        var menu = (MenuSlotInvoker) (Object) this;
        for (Slot slot : GearSlots.slots(owner)) menu.fairycraft$addSlot(slot);
    }
}
