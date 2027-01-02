package com.arcaneguilds.magic;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** What a boss drops to upgrade armour with; the tooltip says which armour and which bosses. */
public class BossMaterial extends Item {
    private final ArmourUpgrades.Family family;

    public BossMaterial(ArmourUpgrades.Family family, Properties properties) {
        super(properties);
        this.family = family;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        String key = "item.arcaneguilds.boss_material." + family.name().toLowerCase(java.util.Locale.ROOT);
        lines.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(key + ".from").withStyle(ChatFormatting.DARK_GRAY));
    }
}
