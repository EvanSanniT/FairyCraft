package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.ArsenalEntry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Step 4.9: a sealed Magic Item Satchel of one rarity, dropped by bosses and monsters, found in chests or given by
 * quests. Opening it (use) adds one item of that rarity from the opener's own magic to their Arsenal; see
 * {@link ItemFinds#open}. Satchels can be traded.
 */
public final class ItemSatchel extends Item {
    private final ArsenalEntry.Rarity rarity;

    public ItemSatchel(ArsenalEntry.Rarity rarity, Properties properties) {
        super(properties);
        this.rarity = rarity;
    }

    public ArsenalEntry.Rarity rarity() { return rarity; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!stack.is(this) || stack.isEmpty()) return InteractionResultHolder.fail(stack);
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        if (ItemFinds.open(sp, rarity, sp.getRandom(), ItemFinds.fromQuest(stack)) == null) return InteractionResultHolder.fail(stack);
        stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        if (ItemFinds.fromQuest(stack))
            lines.add(net.minecraft.network.chat.Component.translatable("satchel.arcaneguilds.quest").withStyle(net.minecraft.ChatFormatting.GOLD));
    }
}
