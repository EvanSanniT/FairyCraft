package com.arcaneguilds.land;

import com.arcaneguilds.auction.AuctionItems;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Money at a shop counter: {@link Jewels}, plus the bills a player carries when their accounts fall short. */
final class TradeMoney {
    private TradeMoney() {}

    static long balance(ServerPlayer p) {
        return Jewels.balance(p) + Jewels.bills(p);
    }

    /** Takes the price from the bank, then the purse, then the bills carried. False, and nothing taken, if short. */
    static boolean charge(ServerPlayer p, long price, String reason) {
        if (price <= 0 || balance(p) < price) return false;
        if (Jewels.balance(p) < price) Jewels.depositBills(p, reason);
        return Jewels.charge(p, price, reason);
    }

    static boolean fits(Inventory inv, ItemStack stack) {
        return AuctionItems.fits(inv, stack);
    }
}
