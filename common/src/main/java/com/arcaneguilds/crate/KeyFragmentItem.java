package com.arcaneguilds.crate;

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

/** A broken piece of a crate key. Using it joins {@link CrateRules#FRAGMENTS} of them into the key. */
public final class KeyFragmentItem extends Item {
    public final CrateKind kind;

    public KeyFragmentItem(CrateKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer p)) return InteractionResultHolder.success(stack);
        return Crates.join(p, kind) ? InteractionResultHolder.consume(player.getItemInHand(hand)) : InteractionResultHolder.fail(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("crate.arcaneguilds.fragment.use", CrateRules.FRAGMENTS,
                Component.translatable("item.arcaneguilds.crate_key_" + kind.id())).withStyle(ChatFormatting.GRAY));
        if (Crates.owner(stack) != null) lines.add(Component.translatable("crate.arcaneguilds.key.bound").withStyle(ChatFormatting.DARK_GRAY));
    }
}
