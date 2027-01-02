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
        dispatcher.register(Commands.literal("ahs").then(Commands.argument("text", StringArgumentType.greedyString()).executes(c ->
                search(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "text")))));
        dispatcher.register(Commands.literal("ah")
                .executes(c -> open(c.getSource().getPlayerOrException(), AuctionMenu.Screen.MAIN))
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
                        search(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "text")))))
                .then(Commands.literal("listings").executes(c -> open(c.getSource().getPlayerOrException(), AuctionMenu.Screen.MANAGE)))
                .then(Commands.literal("bids").executes(c -> open(c.getSource().getPlayerOrException(), AuctionMenu.Screen.BIDS)))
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

                        /ah: browse, bid, and put items up
                        /ah sell <price>: sell the whole stack in your hand (500, 10k and 1.5m all work)
                        /ah sell <price> <count>: sell only some of it, <price> for the lot
                        /ah search <text> or /ahs <text>: find an item or a seller
                        /ah listings: your own listings
                        /ah bids: what you bid on and what you won""")
                        .withStyle(s -> s.withColor(ChatFormatting.WHITE).withBold(false)))
                .append(Component.literal("\nListings last up to " + AuctionRules.DURATION / AuctionRules.HOUR + " hours, up to "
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

    private static int open(ServerPlayer p, AuctionMenu.Screen screen) {
        return open(p, new AuctionMenu.State(), screen) ? 1 : 0;
    }

    private static int search(ServerPlayer p, String text) {
        var state = new AuctionMenu.State();
        state.search(text);
        return open(p, state, AuctionMenu.Screen.BROWSER) ? 1 : 0;
    }

    /** Opens a screen of the auction house, in place of the one that is open. */
    static boolean open(ServerPlayer p, AuctionMenu.State state, AuctionMenu.Screen screen) {
        String no = busy(p);
        if (no != null) {
            refuse(p, no);
            return false;
        }
        settle(p.server);
        // without telling the client to close first: its mouse would jump to the middle with every click
        p.doCloseContainer();
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> new AuctionMenu(id, inv, p, state, screen), Component.literal(screen.title(state))));
        return true;
    }

    /** Asks for a line of text in an anvil, then carries on with it. */
    static void ask(ServerPlayer p, String title, String start, java.util.function.Function<String, String> check, java.util.function.Consumer<String> then) {
        p.doCloseContainer();
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> new AuctionInput(id, inv, p, start, check, then), Component.literal(title)));
    }

    /** {@code /ah sell}: {@code count} 0 sells the whole held stack. The price is for everything listed together. */
    public static boolean sell(ServerPlayer p, String typedPrice, int count) {
        long price = AuctionRules.parsePrice(typedPrice);
        if (price < 0 && busy(p) == null && !p.isCreative()) {
            refuse(p, "\"" + typedPrice + "\" isn't a price. " + PRICES);
            return false;
        }
        return list(p, p.getMainHandItem(), count, price, true, AuctionRules.DURATION);
    }

    static final String PRICES = "Use whole Jewels from " + LandRules.jewels(AuctionRules.MIN_PRICE) + " to " + LandRules.jewels(AuctionRules.MAX_PRICE)
            + ", like 500, 10k or 1.5m.";

    /** Puts {@code count} (0 for all) of a stack the player carries up for sale: {@code bin} at a price, or as an auction from it. */
    static boolean list(ServerPlayer p, ItemStack held, int count, long price, boolean bin, long duration) {
        AuctionData data = AuctionData.get(p.server);
        settle(p.server);
        String no = busy(p);
        if (no == null && p.isCreative()) no = "You can't sell items in creative mode.";
        if (no == null && (price < AuctionRules.MIN_PRICE || price > AuctionRules.MAX_PRICE)) no = "Set a price first. " + PRICES;
        if (no == null) no = AuctionItems.refusal(held, p.registryAccess());
        if (no == null && count > held.getCount()) no = "You are only holding " + held.getCount() + ".";
        if (no == null && data.of(p.getUUID()).size() >= maxListings(p))
            no = "You already have " + maxListings(p) + " listings. Take one back with /ah listings first.";
        if (no != null) {
            refuse(p, no);
            return false;
        }
        ItemStack sold = held.split(count <= 0 ? held.getCount() : count);
        data.add(p.getUUID(), p.getGameProfile().getName(), sold, price, System.currentTimeMillis() + duration, bin);
        p.inventoryMenu.broadcastChanges();
        tell(p, Component.literal("Listed ").append(name(sold)).append((bin ? " for " : " with bids from ")
                + LandRules.jewels(price) + ". It stays up for " + AuctionRules.duration(duration) + "; /ah listings takes it back" + (bin ? "." : " while nobody has bid.")));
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
        if (no == null && !l.bin()) no = "That is an auction: bid on it instead.";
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

    /**
     * Bids on an auction. The Jewels are taken at once and held here; whoever led before gets theirs back at once, also
     * when they are away. Raising your own bid costs only the difference.
     */
    public static boolean bid(ServerPlayer p, int id, long amount) {
        MinecraftServer server = p.server;
        AuctionData data = AuctionData.get(server);
        var l = data.get(id);
        long now = System.currentTimeMillis();
        String no = busy(p);
        if (no == null && (l == null || l.expired(now))) no = "That auction is over.";
        if (no == null && l.bin()) no = "That is for sale at its price, not for bids.";
        if (no == null && l.seller().equals(p.getUUID())) no = "You can't bid on your own auction.";
        if (no == null && amount > AuctionRules.MAX_PRICE) no = "Bids go up to " + LandRules.jewels(AuctionRules.MAX_PRICE) + ".";
        if (no == null && (amount < l.nextBid() || l.top() != null && amount <= l.top().amount())) no = "Someone bid in the meantime. Bid at least " + LandRules.jewels(l.nextBid()) + ".";
        var before = no == null ? l.top() : null;
        boolean own = before != null && before.who().equals(p.getUUID());
        long cost = no == null ? own ? amount - before.amount() : amount : 0;
        if (no == null && Jewels.balance(server, p.getUUID()) < cost)
            no = "That bid takes " + LandRules.jewels(cost) + "; you have " + LandRules.jewels(Jewels.balance(server, p.getUUID())) + ".";
        String what = no == null ? l.count() + "x " + l.stack().getHoverName().getString() : "";
        if (no == null && !Jewels.charge(server, p.getUUID(), cost, "FairyCraft: bid on " + what + " from " + l.sellerName()))
            no = "The payment didn't go through. Nothing was taken.";
        if (no != null) {
            refuse(p, no);
            return false;
        }
        data.bid(l, new AuctionData.Bid(p.getUUID(), p.getGameProfile().getName(), amount, now));
        if (before != null && !own) {
            Jewels.pay(server, before.who(), before.amount(), "FairyCraft: outbid on " + what);
            ServerPlayer out = server.getPlayerList().getPlayer(before.who());
            if (out != null) {
                tell(out, Component.literal(p.getGameProfile().getName() + " outbid you on ").append(name(l.stack())).append(" with "
                        + LandRules.jewels(amount) + ". Your " + LandRules.jewels(before.amount()) + " are back. /ah bids"));
                out.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, .6f, .8f);
            }
        }
        tell(p, Component.literal("You bid " + LandRules.jewels(amount) + " on ").append(name(l.stack())).append(". If you are outbid, it comes back to you."));
        p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, .6f, 1);
        ServerPlayer seller = server.getPlayerList().getPlayer(l.seller());
        if (seller != null) tell(seller, Component.literal(p.getGameProfile().getName() + " bid " + LandRules.jewels(amount) + " on your ").append(name(l.stack())).append("."));
        return true;
    }

    /** Pays the sellers of auctions that have ended with a bid. Looked at when anyone uses the auction house or joins. */
    static void settle(MinecraftServer server) {
        AuctionData data = AuctionData.get(server);
        for (var l : data.settle(System.currentTimeMillis())) {
            var top = l.top();
            Jewels.pay(server, l.seller(), top.amount(), "FairyCraft: auctioned " + l.count() + "x " + l.stack().getHoverName().getString() + " to " + top.name());
            ServerPlayer seller = server.getPlayerList().getPlayer(l.seller()), winner = server.getPlayerList().getPlayer(top.who());
            if (seller == null) data.soldWhileAway(l.seller(), top.amount());
            else tell(seller, Component.literal(top.name() + " won your auction of ").append(name(l.stack())).append(" for " + LandRules.jewels(top.amount()) + "."));
            if (winner != null) tell(winner, Component.literal("You won ").append(name(l.stack())).append(" for " + LandRules.jewels(top.amount()) + ". Collect with /ah bids."));
        }
    }

    /** Hands the winner of an auction their item. */
    public static boolean collect(ServerPlayer p, int id) {
        settle(p.server);
        AuctionData data = AuctionData.get(p.server);
        var l = data.get(id);
        String no = busy(p);
        if (no == null && (l == null || !l.settled() || !l.leads(p.getUUID()))) no = "There is nothing to collect there.";
        if (no == null && !AuctionItems.fits(p.getInventory(), l.stack())) no = "Make room in your inventory first.";
        if (no != null) {
            refuse(p, no);
            return false;
        }
        data.remove(id);
        give(p, l.stack());
        tell(p, Component.literal("Collected ").append(name(l.stack())).append("."));
        p.playNotifySound(SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, .6f, 1);
        return true;
    }

    /** Hands a seller's own listing back, whether or not it has expired; not once it has a bid. */
    public static boolean takeBack(ServerPlayer p, int id) {
        AuctionData data = AuctionData.get(p.server);
        var l = data.get(id);
        String no = busy(p);
        if (no == null && (l == null || !l.seller().equals(p.getUUID()))) no = "That listing is gone: it was sold or taken back.";
        if (no == null && !l.bids().isEmpty()) no = "Someone has bid on that, so it runs to its end.";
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
        if (l.top() != null) {
            Jewels.pay(src.getServer(), l.top().who(), l.top().amount(), "FairyCraft: auction taken down");
            ServerPlayer bidder = src.getServer().getPlayerList().getPlayer(l.top().who());
            if (bidder != null) tell(bidder, Component.literal("Staff took down the auction of ").append(name(l.stack())).append(". Your "
                    + LandRules.jewels(l.top().amount()) + " are back."));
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
        settle(p.server);
        AuctionData data = AuctionData.get(p.server);
        var sales = data.takeSales(p.getUUID());
        if (sales != null) tell(p, Component.literal("While you were away, " + sales.count() + (sales.count() == 1 ? " auction" : " auctions")
                + " sold for " + LandRules.jewels(sales.jewels()) + "."));
        long now = System.currentTimeMillis();
        long ended = data.of(p.getUUID()).stream().filter(l -> l.expired(now)).count();
        if (ended > 0) tell(p, Component.literal(ended + (ended == 1 ? " auction" : " auctions")
                + " ended without a buyer. Collect with /ah listings."));
        long won = data.bidOn(p.getUUID(), now).stream().filter(AuctionData.Listing::settled).count();
        if (won > 0) tell(p, Component.literal("You won " + won + (won == 1 ? " auction" : " auctions") + ". Collect with /ah bids."));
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

    static void refuse(ServerPlayer p, String why) {
        p.sendSystemMessage(Component.literal(why).withStyle(ChatFormatting.RED));
        p.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, .6f, 1);
    }
}
