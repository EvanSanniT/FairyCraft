package com.arcaneguilds.magic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Step 3.2 items. Dragon Lacrima (2nd generation: use it to get the offer), lost tomes (use to start the
 * tome's trial) and teacher mementos (a cosmetic scarf for the head slot: no armour, no stats, kept on switch).
 * Lacrima and tomes are ordinary items: they can be traded; the loot chance keeps them rare.
 */
public class LostItem extends Item {
    public enum Kind { LACRIMA, TOME, MEMENTO }

    private final Kind kind;
    /** The lacrima's element, or the tome's source id. */
    private final String key;

    public LostItem(Kind kind, String key, Properties props) {
        super(props);
        this.kind = kind;
        this.key = key;
    }

    public Kind kind() { return kind; }
    public String key() { return key; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!stack.is(this) || stack.isEmpty()) return InteractionResultHolder.fail(stack);
        if (kind == Kind.MEMENTO) return Memento.swap(this, level, player, hand);
        if (!(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        boolean used = kind == Kind.LACRIMA ? LostSources.useLacrima(sp, key) : LostSources.useTome(sp, key);
        if (kind == Kind.LACRIMA && !used)
            sp.displayClientMessage(net.minecraft.network.chat.Component.translatable("lost.arcaneguilds.trial.lacrima_dull"), false);
        if (used) stack.shrink(1);
        return used ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }

    /** Mementos are worn on the head (rendered as the item, like any non-armour head item). */
    public static class Memento extends LostItem implements Equipable {
        public Memento(String key, Properties props) {
            super(Kind.MEMENTO, key, props);
        }

        @Override
        public EquipmentSlot getEquipmentSlot() { return EquipmentSlot.HEAD; }

        static InteractionResultHolder<ItemStack> swap(LostItem item, Level level, Player player, InteractionHand hand) {
            return ((Memento) item).swapWithEquipmentSlot(item, level, player, hand);
        }
    }
}
