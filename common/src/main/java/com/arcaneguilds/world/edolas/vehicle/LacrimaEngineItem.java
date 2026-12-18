package com.arcaneguilds.world.edolas.vehicle;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/** E2.4: a Lacrima Engine. Fit it into a vehicle frame by right-clicking the vehicle with it. */
public class LacrimaEngineItem extends Item {
    public static final String OVERCLOCKED = "overclocked";
    public final EngineTier tier;

    public LacrimaEngineItem(EngineTier tier, Properties properties) {
        super(properties.stacksTo(1));
        this.tier = tier;
    }

    public static boolean overclocked(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBoolean(OVERCLOCKED);
    }

    public static ItemStack overclock(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, (CompoundTag tag) -> tag.putBoolean(OVERCLOCKED, true));
        return stack;
    }

    public static EngineTier tierOf(ItemStack stack) {
        return stack.getItem() instanceof LacrimaEngineItem e ? e.tier : null;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return overclocked(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Tier " + tier.numeral() + " · " + (int) tier.shardsPer100
                + (tier.shardsPer100 == 1 ? " Shard" : " Shards") + " per 100 blocks").withStyle(ChatFormatting.GRAY));
        if (overclocked(stack))
            lines.add(Component.literal("Overclocked: +25% speed. Illegal in the Royal City.").withStyle(ChatFormatting.RED));
        lines.add(Component.literal("Right-click a vehicle frame to fit it.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
