package com.arcaneguilds.crate;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Opens its crate once. It belongs to whoever earned it ({@link Crates#owner}). */
public final class CrateKeyItem extends Item {
    public final CrateKind kind;

    public CrateKeyItem(CrateKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("crate.arcaneguilds.key.use", Component.translatable("block.arcaneguilds.crate_" + kind.id())).withStyle(ChatFormatting.GRAY));
        if (Crates.owner(stack) != null) lines.add(Component.translatable("crate.arcaneguilds.key.bound").withStyle(ChatFormatting.DARK_GRAY));
    }
}
