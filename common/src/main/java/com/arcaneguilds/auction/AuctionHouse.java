package com.arcaneguilds.auction;

import com.arcaneguilds.land.Duels;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.land.LandRules;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.staff.StaffSetups;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;

/**
 * The auction house, {@code /ah}: players sell the stack in their hand for Jewels, others buy it from a menu
 * ({@link AuctionMenu}). Money goes through {@link Jewels}, so it uses Jewel Economy's bank and purse when that is
 * installed, and pays sellers who are offline.
 *
 * <p>Server cost: nothing ticks. Listings end by the clock and are only looked at when someone opens the menu.
 */
public final class AuctionHouse {
    private AuctionHouse() {}

    private static final int GOLD = 0xE8B84A;

    public static void commands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ah")
                .executes(c -> open(c.getSource().getPlayerOrException(), "", false))
                .then(Commands.literal("sell")
                        .executes(c -> {
                            c.getSource().sendFailure(Component.literal(
                                    "Hold an item and type /ah sell <price>, for example /ah sell 500 or /ah sell 10k."));
                            return 0;
                        })
                        .then(Commands.argument("price", StringArgumentType.word())
                                .executes(c -> sell(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "price"), 0) ? 1 : 0)
                                .then(Commands.argument("count", IntegerArgumentType.integer(1, 99)).executes(c ->
                                        sell(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "price"),
                                                IntegerArgumentType.getInteger(c, "count")) ? 1 : 0))))
                .then(Commands.literal("search").then(Commands.argument("text", StringArgumentType.greedyString()).executes(c ->
                        open(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "text"), false))))
                .then(Commands.literal("listings").executes(c -> open(c.getSource().getPlayerOrException(), "", true)))
                .then(Commands.literal("help").executes(c -> {
                    c.getSource().sendSuccess(AuctionHouse::help, false);
                    return 1;
                }))
                .then(Commands.literal("remove").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(c ->
                                staffRemove(c.getSource(), IntegerArgumentType.getInteger(c, "id"))))));
    }

    private static Component help() {
        return Component.literal("Auction house").withStyle(s -> s.withColor(GOLD).withBold(true))
                .append(Component.literal("""

                        /ah: browse and buy
                        /ah sell <price>: sell the whole stack in your hand (500, 10k and 1.5m all work)
                        /ah sell <price> <count>: sell only some of it, <price> for the lot
                        /ah search <text>: find an item or a seller
                        /ah listings: your own listings; click one to take it back""")
                        .withStyle(s -> s.withColor(ChatFormatting.WHITE).withBold(false)))
                .append(Component.literal("\nListings last " + AuctionRules.DURATION / AuctionRules.HOUR + " hours, up to "
                        + AuctionRules.MAX_LISTINGS + " at a time, and up to " + AuctionRules.TOP_LISTINGS + " as your mage rank grows.").withStyle(s -> s.withColor(ChatFormatting.GRAY).withBold(false)));
    }

    /** Why this player can't trade right now, or null. */
    private static String busy(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator()) return "You can't use the auction house right now.";
        if (PracticeArena.active(p)) return "Leave the practice arena first: /ledger leave.";
        if (Duels.inDuel(p)) return "Finish your duel first.";
        if (EdolasSpawn.foughtWithin(p, AuctionRules.FIGHT_TICKS)) return "You're in a fight. Try again when it has been quiet for 15 seconds.";
        if (StaffSetups.testing(p)) return "Test characters can't trade. Bring your own character back first.";
        return null;
    }

    /** How many listings this player may have up. */
    static int maxListings(ServerPlayer p) {
        var magic = PlayerStore.INSTANCE.magic(p);
        return AuctionRules.maxListings(magic.level(), magic.prestige());
    }

    private static int open(ServerPlayer p, String search, boolean mine) {
        String no = busy(p);
        if (no != null) {
            refuse(p, no);
            return 0;
        }
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> new AuctionMenu(id, inv, p, search, mine),
                Component.literal("Auction House")));
        return 1;
    }

    /** {@code /ah sell}: {@code count} 0 sells the whole held stack. The price is for everything listed together. */
    public static boolean sell(ServerPlayer p, String typedPrice, int count) {
        AuctionData data = AuctionData.get(p.server);
        ItemStack held = p.getMainHandItem();
        long price = AuctionRules.parsePrice(typedPrice);
        String no = busy(p);
        if (no == null && p.isCreative()) no = "You can't sell items in creative mode.";
        if (no == null && price < 0) no = "\"" + typedPrice + "\" isn't a price. Use whole Jewels from "
                + LandRules.jewels(AuctionRules.MIN_PRICE) + " to " + LandRules.jewels(AuctionRules.MAX_PRICE) + ", like 500, 10k or 1.5m.";
        if (no == null) no = AuctionItems.refusal(held, p.registryAccess());
        if (no == null && count > held.getCount()) no = "You are only holding " + held.getCount() + ".";
        if (no == null && data.of(p.getUUID()).size() >= maxListings(p))
            no = "You already have " + maxListings(p) + " listings. Take one back with /ah listings first.";
        if (no != null) {
            refuse(p, no);
            return false;
        }
        ItemStack sold = held.split(count <= 0 ? held.getCount() : count);
        data.add(p.getUUID(), p.getGameProfile().getName(), sold, price, System.currentTimeMillis() + AuctionRules.DURATION);
        p.inventoryMenu.broadcastChanges();
        tell(p, Component.literal("Listed ").append(name(sold)).append(" for " + LandRules.jewels(price)
                + ". It stays up for " + AuctionRules.DURATION / AuctionRules.HOUR + " hours; /ah listings takes it back."));
        p.playNotifySound(SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, .6f, 1);
        return true;
    }

    /** Buys a listing: the item and the money change hands together, or nothing does. */
    public static boolean buy(ServerPlayer p, int id) {
        MinecraftServer server = p.server;
        AuctionData data = AuctionData.get(server);
        var l = data.get(id);
        String no = busy(p);
        if (no == null && (l == null || l.expired(System.currentTimeMillis()))) no = "Someone got there first: that listing is gone.";
        if (no == null && l.seller().equals(p.getUUID())) no = "That is your own listing. Take it back from My listings.";
        if (no == null && !AuctionItems.fits(p.getInventory(), l.stack())) no = "Make room in your inventory first.";
        if (no == null && Jewels.balance(server, p.getUUID()) < l.price())
            no = "That costs " + LandRules.jewels(l.price()) + "; you have " + LandRules.jewels(Jewels.balance(server, p.getUUID())) + ".";
        if (no != null) {
            refuse(p, no);
            return false;
        }
        data.remove(id);
        String what = l.count() + "x " + l.stack().getHoverName().getString();
        if (!Jewels.charge(server, p.getUUID(), l.price(), "FairyCraft: bought " + what + " from " + l.sellerName())) {
            data.restore(l);
            refuse(p, "The payment didn't go through. Nothing was taken.");
            return false;
        }
        Jewels.pay(server, l.seller(), l.price(), "FairyCraft: sold " + what + " to " + p.getGameProfile().getName());
        give(p, l.stack());
        tell(p, Component.literal("Bought ").append(name(l.stack())).append(" from " + l.sellerName() + " for "
                + LandRules.jewels(l.price()) + "."));
        p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, .6f, 1);
        ServerPlayer seller = server.getPlayerList().getPlayer(l.seller());
        if (seller == null) data.soldWhileAway(l.seller(), l.price());
        else {
            tell(seller, Component.literal(p.getGameProfile().getName() + " bought your ").append(name(l.stack()))
                    .append(" for " + LandRules.jewels(l.price()) + "."));
            seller.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, .6f, 1.2f);
        }
        return true;
    }

    /** Hands a seller's own listing back, whether or not it has expired. */
    public static boolean takeBack(ServerPlayer p, int id) {
        AuctionData data = AuctionData.get(p.server);
        var l = data.get(id);
        String no = busy(p);
        if (no == null && (l == null || !l.seller().equals(p.getUUID()))) no = "That listing is gone: it was sold or taken back.";
        if (no == null && !AuctionItems.fits(p.getInventory(), l.stack())) no = "Make room in your inventory first.";
        if (no != null) {
            refuse(p, no);
            return false;
        }
        data.remove(id);
        give(p, l.stack());
        tell(p, Component.literal("Took back ").append(name(l.stack())).append("."));
        return true;
    }

    private static void give(ServerPlayer p, ItemStack stack) {
        ItemStack out = stack.copy();
        if (!p.getInventory().add(out) && !out.isEmpty()) p.drop(out, false);
    }

    private static int staffRemove(CommandSourceStack src, int id) {
        AuctionData data = AuctionData.get(src.getServer());
        var l = data.expire(id, System.currentTimeMillis());
        if (l == null) {
            src.sendFailure(Component.literal("There is no live listing #" + id + "."));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Took down listing #" + id + " (").append(name(l.stack())).append(") by "
                + l.sellerName() + ". They can collect the item with /ah listings."), true);
        ServerPlayer seller = src.getServer().getPlayerList().getPlayer(l.seller());
        if (seller != null) tell(seller, Component.literal("Staff took down your listing of ").append(name(l.stack()))
                .append(". Collect it with /ah listings."));
        return 1;
    }

    /** On joining: what sold while they were away, and anything waiting to be collected. */
    public static void login(ServerPlayer p) {
        AuctionData data = AuctionData.get(p.server);
        var sales = data.takeSales(p.getUUID());
        if (sales != null) tell(p, Component.literal("While you were away, " + sales.count() + (sales.count() == 1 ? " auction" : " auctions")
                + " sold for " + LandRules.jewels(sales.jewels()) + "."));
        long now = System.currentTimeMillis();
        long ended = data.of(p.getUUID()).stream().filter(l -> l.expired(now)).count();
        if (ended > 0) tell(p, Component.literal(ended + (ended == 1 ? " auction" : " auctions")
                + " ended without a buyer. Collect with /ah listings."));
    }

    /**
     * On leaving, after anything was listed, bought or taken back since the last save: the bags, the listings and the
     * money are written together. The game saves whoever leaves at once but the listings only every few minutes, so a
     * crash in between used to leave an item in both places, or in neither.
     */
    public static void quit(ServerPlayer p) {
        if (!AuctionData.get(p.server).isDirty()) return;
        p.server.getPlayerList().saveAll();
        p.server.overworld().getDataStorage().save();
    }

    static MutableComponent name(ItemStack s) {
        return Component.literal(s.getCount() + "x ").append(s.getHoverName());
    }

    private static void tell(ServerPlayer p, MutableComponent text) {
        p.sendSystemMessage(text.withStyle(s -> s.withColor(GOLD)));
    }

    private static void refuse(ServerPlayer p, String why) {
        p.sendSystemMessage(Component.literal(why).withStyle(ChatFormatting.RED));
        p.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, .6f, 1);
    }
}
