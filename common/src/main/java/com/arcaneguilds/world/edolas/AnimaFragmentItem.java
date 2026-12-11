package com.arcaneguilds.world.edolas;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** E1.6: a piece of the other world, dropped by a Rift Guardian. Three different ones open the Anima Gate. */
public final class AnimaFragmentItem extends Item {
    public AnimaFragmentItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        int rift = GateQuest.riftOf(stack);
        if (rift >= 0) lines.add(Component.literal("From rift " + (rift + 1)).withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.add(Component.translatableWithFallback("item.arcaneguilds.anima_fragment.desc",
                "Carry three different fragments through the Anima Gate.").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
