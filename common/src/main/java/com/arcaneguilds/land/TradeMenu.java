package com.arcaneguilds.land;

import com.arcaneguilds.core.registry.ModRegistry;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * A shopkeeper's trades, laid out like a villager's: pick a trade on the left, then take the item on the right. Taking
 * it is what pays, so choosing the wrong row costs nothing. The server alone moves items and Jewels: the item in the
 * result slot is a picture, and a click there buys one trade.
 */
public final class TradeMenu extends AbstractContainerMenu {
    public static final int RESULT = 0;
    /** How much wider than a villager's the list is, so a price in the millions fits. */
    public static final int EXTRA = 28;

    private final List<TradeShops.Offer> offers;
    /** Null on the client. */
    private final AbstractVillager keeper;
    private final SimpleContainer shown = new SimpleContainer(1);
    private final int[] money = new int[4];
    private int chosen = -1;

    public static TradeMenu read(int id, Inventory inv, FriendlyByteBuf buf) {
        var in = new RegistryFriendlyByteBuf(buf, inv.player.registryAccess());
        int n = in.readVarInt();
        var offers = new ArrayList<TradeShops.Offer>();
        for (int i = 0; i < n; i++) offers.add(TradeShops.Offer.read(in));
        return new TradeMenu(id, inv, offers, null);
    }

    public TradeMenu(int id, Inventory inv, List<TradeShops.Offer> offers, AbstractVillager keeper) {
        super(ModRegistry.TRADE_MENU.get(), id);
        this.offers = List.copyOf(offers);
        this.keeper = keeper;
        addSlot(new Slot(shown, 0, 220 + EXTRA, 37) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new Slot(inv, col + row * 9 + 9, 108 + EXTRA + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 108 + EXTRA + col * 18, 142));
        // Menu numbers travel as 16 bits each, so the balance goes in four parts.
        addDataSlots(new ContainerData() {
            @Override
            public int get(int i) {
                if (inv.player instanceof ServerPlayer p) return (int) (TradeMoney.balance(p) >>> 16 * i & 0xFFFF);
                return money[i];
            }

            @Override
            public void set(int i, int value) {
                money[i] = value & 0xFFFF;
            }

            @Override
            public int getCount() {
                return money.length;
            }
        });
    }

    public List<TradeShops.Offer> offers() {
        return offers;
    }

    /** What the player can spend here, as the client last heard. */
    public long balance() {
        long all = 0;
        for (int i = 0; i < money.length; i++) all |= (long) money[i] << 16 * i;
        return all;
    }

    /** The trade picked on the left, or null. */
    public TradeShops.Offer chosen() {
        return chosen < 0 ? null : offers.get(chosen);
    }

    /** Picks a trade: the client asks with a button click, and shows its own pick at once. */
    @Override
    public boolean clickMenuButton(Player player, int index) {
        if (index < 0 || index >= offers.size()) return false;
        chosen = index;
        shown.setItem(0, offers.get(index).stack().copy());
        return true;
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (slot != RESULT) {
            super.clicked(slot, button, type, player);
            return;
        }
        // The client waits for the server's answer instead of guessing.
        if (!(player instanceof ServerPlayer p) || button > 1 || type != ClickType.PICKUP && type != ClickType.QUICK_MOVE) return;
        buy(p, type == ClickType.QUICK_MOVE);
    }

    /** Buys the chosen trade once, onto the cursor or straight into the bag. Nothing is taken when it can't. */
    private void buy(ServerPlayer p, boolean toBag) {
        var offer = chosen();
        if (offer == null || keeper == null || !stillValid(p)) return;
        if (!offer.entry().isEmpty()) {
            if (Jewels.balance(p) < offer.price() && TradeMoney.balance(p) >= offer.price()) Jewels.depositBills(p, "shop");
            HolderShop.buy(p, offer.entry());     // checks and charges by itself
            return;
        }
        ItemStack out = offer.stack().copy(), held = getCarried();
        boolean starterBike = com.arcaneguilds.world.edolas.vehicle.StarterBike.isStarterItem(out);
        if (starterBike && com.arcaneguilds.world.edolas.vehicle.StarterBike.owns(p)) {
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("bike.arcaneguilds.already_owned"), true);
            p.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, .6f, 1);
            return;
        }
        boolean room = toBag ? TradeMoney.fits(p.getInventory(), out)
                : held.isEmpty() || ItemStack.isSameItemSameComponents(held, out) && held.getCount() + out.getCount() <= held.getMaxStackSize();
        if (!room || !TradeMoney.charge(p, offer.price(), "Shop: " + out.getCount() + "x " + out.getHoverName().getString()
                + " from " + keeper.getDisplayName().getString())) {
            p.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, .6f, 1);
            return;
        }
        if (starterBike) {
            com.arcaneguilds.world.edolas.vehicle.StarterBike.markOwned(p);
            p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("bike.arcaneguilds.bought")
                    .withStyle(net.minecraft.ChatFormatting.AQUA));
        }
        if (toBag) {
            if (!p.getInventory().add(out) && !out.isEmpty()) p.drop(out, false);
        } else if (held.isEmpty()) setCarried(out);
        else held.grow(out.getCount());
        p.playNotifySound(SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, .6f, 1);
        com.arcaneguilds.core.network.ModNetwork.sync(p);
    }

    /** Shift-click in the bag moves between the bag and the hotbar, as at a villager. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (index == RESULT || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack in = slot.getItem(), was = in.copy();
        if (index < 28 ? !moveItemStackTo(in, 28, 37, false) : !moveItemStackTo(in, 1, 28, false)) return ItemStack.EMPTY;
        if (in.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return was;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != shown;
    }

    @Override
    public boolean stillValid(Player player) {
        return keeper == null || player.isAlive() && keeper.isAlive() && keeper.level() == player.level()
                && player.distanceToSqr(keeper) <= 64;
    }
}
