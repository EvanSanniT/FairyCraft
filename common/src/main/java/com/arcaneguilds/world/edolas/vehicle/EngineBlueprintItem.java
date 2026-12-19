package com.arcaneguilds.world.edolas.vehicle;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** E2.4: an engine blueprint. Hold it at a Lacrima Refinery to build that engine; the blueprint is kept. */
public class EngineBlueprintItem extends Item {
    public final EngineTier tier;

    public EngineBlueprintItem(EngineTier tier, Properties properties) {
        super(properties.stacksTo(1));
        this.tier = tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Use at a Lacrima Refinery with " + tier.cores + " Refined Lacrima Core"
                + (tier.cores == 1 ? "" : "s") + " and " + tier.ironBlocks + " Iron Blocks.").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("engineering.arcaneguilds.engine_bench", tier.cores, tier.ironBlocks)
                .withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("engineering.arcaneguilds.kept").withStyle(ChatFormatting.DARK_GRAY));
    }
}
