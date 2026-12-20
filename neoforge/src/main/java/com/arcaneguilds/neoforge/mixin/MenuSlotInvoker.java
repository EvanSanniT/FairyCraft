package com.arcaneguilds.neoforge.mixin;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets the gear mixin call the protected {@code addSlot} on a menu. */
@Mixin(AbstractContainerMenu.class)
public interface MenuSlotInvoker {
    @Invoker("addSlot")
    Slot fairycraft$addSlot(Slot slot);
}
