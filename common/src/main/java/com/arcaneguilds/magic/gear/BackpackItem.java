package com.arcaneguilds.magic.gear;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/** A physical pack. Save each change immediately so dropping the pack or dying cannot roll it back. */
public final class BackpackItem extends Item {
    private static final int SIZE = 27;

    public BackpackItem() {
        super(new Properties().stacksTo(1).component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
    }

    @Override
    public boolean canFitInsideContainerItems() { return false; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack bag = player.getItemInHand(hand);
        if (!bag.is(this) || bag.getCount() != 1) return InteractionResultHolder.fail(bag);
        if (!level.isClientSide()) {
            int index = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : Inventory.SLOT_OFFHAND;
            player.openMenu(new SimpleMenuProvider((id, inv, owner) -> new PackMenu(id, inv, index, bag), bag.getHoverName()));
        }
        return InteractionResultHolder.sidedSuccess(bag, level.isClientSide());
    }

    /** Only packs carried directly in inventory or offhand. No nesting or remote storage. */
    public static int stored(Player player, Item item) {
        var inv = player.getInventory();
        int count = 0;
        for (int i = 0; i <= inv.items.size(); i++) {
            var bag = inv.getItem(i == inv.items.size() ? Inventory.SLOT_OFFHAND : i);
            if (!(bag.getItem() instanceof BackpackItem)) continue;
            for (var stack : bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems())
                if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    /** Called on the server after validating every objective. An open pack must use its live slots. */
    public static void takeStored(Player player, Item item, int remaining) {
        var inv = player.getInventory();
        for (int i = 0; i <= inv.items.size() && remaining > 0; i++) {
            var bag = inv.getItem(i == inv.items.size() ? Inventory.SLOT_OFFHAND : i);
            if (!(bag.getItem() instanceof BackpackItem)) continue;
            var contents = player.containerMenu instanceof PackMenu menu && menu.bag == bag
                    ? menu.contents : contentsOf(bag);
            int before = remaining;
            for (var stack : contents.getItems()) {
                if (remaining == 0) break;
                if (!stack.is(item)) continue;
                int amount = Math.min(remaining, stack.getCount());
                stack.shrink(amount);
                remaining -= amount;
            }
            if (remaining != before) contents.setChanged();
        }
        inv.setChanged();
        player.containerMenu.broadcastChanges();
    }

    private static SimpleContainer contentsOf(ItemStack bag) {
        var contents = new SimpleContainer(SIZE);
        bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(contents.getItems());
        contents.addListener(c -> bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents.getItems())));
        return contents;
    }

    static final class PackMenu extends AbstractContainerMenu {
        private final int index;
        private final ItemStack bag;
        private final SimpleContainer contents;

        PackMenu(int id, Inventory inv, int index, ItemStack bag) {
            super(MenuType.GENERIC_9x3, id);
            this.index = index;
            this.bag = bag;
            this.contents = contentsOf(bag);
            for (int i = 0; i < SIZE; i++) {
                addSlot(new Slot(contents, i, 8 + 18 * (i % 9), 18 + 18 * (i / 9)) {
                    @Override public boolean mayPlace(ItemStack stack) {
                        return stack.getItem().canFitInsideContainerItems() && !stack.has(DataComponents.CONTAINER);
                    }
                });
            }
            for (int i = 0; i < 36; i++) {
                int slot = (i + 9) % 36;
                addSlot(new Slot(inv, slot, 8 + 18 * (i % 9), i < 27 ? 85 + 18 * (i / 9) : 143) {
                    @Override public boolean mayPickup(Player p) { return slot != index; }
                    @Override public boolean mayPlace(ItemStack stack) { return slot != index; }
                });
            }
        }

        @Override public boolean stillValid(Player p) {
            return p.isAlive() && !bag.isEmpty() && p.getInventory().getItem(index) == bag;
        }

        @Override public void clicked(int slot, int button, ClickType type, Player p) {
            if (!stillValid(p) || (type == ClickType.SWAP && button == index)) return;
            super.clicked(slot, button, type, p);
        }

        @Override public ItemStack quickMoveStack(Player p, int i) {
            if (!stillValid(p) || i < 0 || i >= slots.size()) return ItemStack.EMPTY;
            Slot slot = slots.get(i);
            if (!slot.hasItem() || !slot.mayPickup(p)) return ItemStack.EMPTY;
            ItemStack stack = slot.getItem(), before = stack.copy();
            if (!(i < SIZE ? moveItemStackTo(stack, SIZE, slots.size(), true)
                    : moveItemStackTo(stack, 0, SIZE, false))) return ItemStack.EMPTY;
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
            else slot.setChanged();
            slot.onTake(p, stack);
            return before;
        }
    }
}
