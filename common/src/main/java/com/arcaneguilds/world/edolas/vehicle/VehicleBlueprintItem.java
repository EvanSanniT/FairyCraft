package com.arcaneguilds.world.edolas.vehicle;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Kept like an engine blueprint. Use it at the Engineering Bench to assemble its frame. */
public final class VehicleBlueprintItem extends Item {
    public final VehicleFrame frame;

    public VehicleBlueprintItem(VehicleFrame frame, Properties properties) {
        super(properties.stacksTo(1));
        this.frame = frame;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("engineering.arcaneguilds.parts", frame.runningGearCount(),
                EngineeringBench.runningGear(frame).item().getDescription(), frame.seats.length, frame.minTier.numeral())
                .withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("engineering.arcaneguilds.kept").withStyle(ChatFormatting.DARK_GRAY));
    }
}
