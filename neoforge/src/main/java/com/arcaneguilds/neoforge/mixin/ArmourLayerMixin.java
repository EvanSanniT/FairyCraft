package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.client.GearLook;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Players show only their cosmetic column (Evan, Dec 20); mobs keep their armour. See {@link GearLook}.
 * NeoForge adds a renderArmorPiece overload, so the wildcard reaches the one that reads the slot. */
@Mixin(HumanoidArmorLayer.class)
abstract class ArmourLayerMixin {
    @Redirect(method = "renderArmorPiece*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack fairycraftLook(LivingEntity entity, EquipmentSlot slot) {
        return GearLook.drawn(entity, slot, entity.getItemBySlot(slot));
    }
}
