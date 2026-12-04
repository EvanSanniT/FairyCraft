package com.arcaneguilds.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class SealedItem extends Item {
   private final String magicKind;

   public SealedItem(String magicKind, Properties properties) {
      super(properties);
      this.magicKind = magicKind;
   }

   @Override
   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("tooltip.arcaneguilds.sealed." + this.magicKind).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
      tooltip.add(Component.translatable("tooltip.arcaneguilds.sealed").withStyle(ChatFormatting.GRAY));
   }
}
