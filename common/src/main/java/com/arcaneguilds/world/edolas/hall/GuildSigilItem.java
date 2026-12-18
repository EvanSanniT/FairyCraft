package com.arcaneguilds.world.edolas.hall;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** E2.2: the Guild Sigil. Held in either hand in Edolas, it points to wherever the guild hall stands now. */
public class GuildSigilItem extends Item {
    public GuildSigilItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        if (selected || p.getOffhandItem() == stack)
            p.displayClientMessage(Component.literal(GuildHall.sigil(p)), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Hold it in Edolas to find the guild hall, wherever it has moved.").withStyle(ChatFormatting.GRAY));
    }
}
