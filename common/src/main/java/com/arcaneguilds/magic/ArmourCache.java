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
 * Step 4.7 fix round (Evan, Dec 19: armour must also come from quests and from finding it, not only the story).
 * A sealed armour cache found in a chest, dropped by a monster or given by a quest. Opening it (use) adds one hidden
 * armour piece of its rarity, picked for the opener's story rating, to their Armour tab. Caches can be traded.
 */
public final class ArmourCache extends Item {
    private final ArsenalEntry.Rarity rarity;

    public ArmourCache(ArsenalEntry.Rarity rarity, Properties properties) {
        super(properties);
        this.rarity = rarity;
    }

    public ArsenalEntry.Rarity rarity() { return rarity; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!stack.is(this) || stack.isEmpty()) return InteractionResultHolder.fail(stack);
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        if (Armour.grantFind(sp, rarity, sp.getRandom()) == null) return InteractionResultHolder.fail(stack);
        stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }
}
