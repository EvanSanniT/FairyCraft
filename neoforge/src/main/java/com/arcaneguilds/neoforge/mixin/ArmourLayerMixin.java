package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.client.GearLook;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Players show only their cosmetic column (Evan, Dec 20); mobs keep their armour. See {@link GearLook}.
 * <p>The method is named with full descriptors, never a wildcard: the build's mixin remapper turned
 * {@code "renderArmorPiece*"} into the vanilla 6-argument descriptor, which NeoForge 21.1.268 no longer has (it
 * only has its 12-argument overload), and the client crashed on launch (0.9.2.1, Dec 20 2026). Both are listed so
 * either NeoForge shape works; one hit is enough.
 */
@Mixin(HumanoidArmorLayer.class)
abstract class ArmourLayerMixin {
    @Redirect(method = {
            "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V",
            "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;)V"},
            require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack fairycraftLook(LivingEntity entity, EquipmentSlot slot) {
        return GearLook.drawn(entity, slot, entity.getItemBySlot(slot));
    }
}
