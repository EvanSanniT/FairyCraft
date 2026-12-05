package com.arcaneguilds.item;

import com.arcaneguilds.magic.Element;
import com.arcaneguilds.magic.IceWallCharge;
import net.minecraft.world.entity.LivingEntity;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicType;
import com.arcaneguilds.magic.Spells;
import com.arcaneguilds.registry.ModRegistry;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class FocusItem extends Item {
   private final Element element;

   public FocusItem(Element element, Properties properties) {
      super(properties);
      this.element = element;
   }

   public Element element() {
      return this.element;
   }

   @Override
   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
      boolean wall = element == Element.ICE && player.isShiftKeyDown();
      if (!level.isClientSide() && player instanceof ServerPlayer sp) {
         MagicData data = (MagicData)sp.getData(ModRegistry.MAGIC);
         if (data.type() != MagicType.HOLDER || data.element() != this.element) {
            sp.displayClientMessage(
               Component.translatable("message.arcaneguilds.staff_refuses", Component.translatable(this.element.translationKey()))
                  .withStyle(ChatFormatting.GRAY),
               true
            );
            return InteractionResultHolder.fail(stack);
         }

         if (wall) {
            if (!Spells.beginStaffWall(sp)) return InteractionResultHolder.fail(stack);
         } else {
            Spells.cast(sp, sp.isShiftKeyDown() ? 1 : 0);
         }
      }

      if (wall) {
         player.startUsingItem(hand);
         return InteractionResultHolder.consume(stack);
      }
      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
   }

   @Override
   public int getUseDuration(ItemStack stack, LivingEntity user) {
      return element == Element.ICE ? 72000 : super.getUseDuration(stack, user);
   }

   @Override
   public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
      if (element == Element.ICE && user instanceof ServerPlayer player) IceWallCharge.release(player, true);
   }

   @Override
   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(
         Component.translatable("tooltip.arcaneguilds.staff.element", Component.translatable(this.element.translationKey())).withStyle(this.element.chatColor)
      );
      tooltip.add(Component.translatable("tooltip.arcaneguilds.staff.use").withStyle(ChatFormatting.GRAY));
   }
}
