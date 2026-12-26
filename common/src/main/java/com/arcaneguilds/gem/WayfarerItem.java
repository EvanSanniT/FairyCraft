package com.arcaneguilds.gem;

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

import java.util.List;

/** The Wayfarer's Lacrima: carried, not worn; a right-click lights it or puts it out. See {@link Wayfarer}. */
public final class WayfarerItem extends Item {
    public WayfarerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer p) Wayfarer.flip(p, stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        for (int i = 1; i <= 5; i++) lines.add(Gems.text("lacrima.about." + i).withStyle(ChatFormatting.GRAY));
        lines.add(Gems.text("lacrima.pve").withStyle(ChatFormatting.GOLD));
        lines.add(Gems.text("lacrima.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
