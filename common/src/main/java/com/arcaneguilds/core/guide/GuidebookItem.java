package com.arcaneguilds.core.guide;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.quest.Quests;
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

/** The Mage's Guidebook: right-click opens the Guide tab. New mages get one with their first magic; it can be crafted. */
public final class GuidebookItem extends Item {
    /** Set by the client, which owns the screen. */
    public static volatile Runnable opener = () -> {};

    public GuidebookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) opener.run();
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.arcaneguilds.guidebook.desc").withStyle(ChatFormatting.GRAY));
    }

    /** Hands a new mage their first book. */
    public static void welcome(ServerPlayer p) {
        Quests.give(p, new ItemStack(ModRegistry.GUIDEBOOK.get()));
        p.sendSystemMessage(Guidebook.received());
    }
}
