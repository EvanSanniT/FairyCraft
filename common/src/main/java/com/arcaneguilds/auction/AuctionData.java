package com.arcaneguilds.auction;

import com.mojang.logging.LogUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Everything up for auction, saved with the world, and the sales sellers haven't been told about yet. */
public final class AuctionData extends SavedData {
    private static final String FILE = "arcaneguilds_auctions";
    private static final Factory<AuctionData> FACTORY = new Factory<>(AuctionData::new, AuctionData::load, null);

    /** A bid; its Jewels are held by the auction house until it is beaten, or paid to the seller at the end. */
    public record Bid(UUID who, String name, long amount, long at) {}

    /**
     * One stack for sale. {@code bin} (buy it now): at the price {@code ask}; otherwise an auction that starts at it.
     * {@code bids} are oldest first. {@code settled}: an auction that ended with a bid and has paid its seller, whose
     * item waits for the winner. {@code expiresAt} is in epoch milliseconds. Never hand out {@code stack} itself.
     */
    public record Listing(int id, UUID seller, String sellerName, ItemStack stack, long ask, long expiresAt,
                          AuctionRules.Category category, String itemId, boolean bin, List<Bid> bids, boolean settled) implements AuctionRules.Entry {
        /** What it costs now: the price, or the top bid. */
        @Override
        public long price() {
            return bids.isEmpty() ? ask : top().amount();
        }

        @Override
        public int bidCount() {
            return bids.size();
        }

        /** The leading bid, or null. */
        public Bid top() {
            return bids.isEmpty() ? null : bids.getLast();
        }

        public boolean leads(UUID who) {
            return !bids.isEmpty() && top().who().equals(who);
        }

        public long nextBid() {
            return AuctionRules.nextBid(ask, bids.isEmpty() ? 0 : top().amount());
        }

        private Listing with(long expiresAt, List<Bid> bids, boolean settled) {
            return new Listing(id, seller, sellerName, stack, ask, expiresAt, category, itemId, bin, List.copyOf(bids), settled);
        }

        @Override
        public int count() {
            return stack.getCount();
        }

        public boolean expired(long now) {
            return now >= expiresAt;
        }
    }

    /** Sales made while a seller was away. */
    public record Sales(int count, long jewels) {}

    private final Map<Integer, Listing> listings = new LinkedHashMap<>();
    private final Map<UUID, Sales> unseen = new HashMap<>();
    /** Listings whose item can't be read (its mod was removed): kept as they were, in case it comes back. */
    private final List<CompoundTag> unreadable = new ArrayList<>();
    private int nextId = 1;
    /** Goes up on every change, so open menus know to redraw. */
    private int version;

    public static AuctionData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    public int version() {
        return version;
    }

    private void changed() {
        version++;
        setDirty();
    }

    /** A new buy-it-now listing. */
    public Listing add(UUID seller, String sellerName, ItemStack stack, long price, long expiresAt) {
        return add(seller, sellerName, stack, price, expiresAt, true);
    }

    public Listing add(UUID seller, String sellerName, ItemStack stack, long price, long expiresAt, boolean bin) {
        Listing l = listing(nextId++, seller, sellerName, stack.copy(), price, expiresAt, bin, List.of(), false);
        listings.put(l.id(), l);
        changed();
        return l;
    }

    private static Listing listing(int id, UUID seller, String name, ItemStack stack, long price, long expiresAt, boolean bin,
                                   List<Bid> bids, boolean settled) {
        return new Listing(id, seller, name, stack, price, expiresAt, AuctionItems.category(stack), AuctionItems.id(stack), bin, bids, settled);
    }

    /** The listing, or null if it has been sold or taken back. */
    public Listing get(int id) {
        return listings.get(id);
    }

    public Listing remove(int id) {
        Listing l = listings.remove(id);
        if (l != null) changed();
        return l;
    }

    /** Puts a listing back exactly as it was, when a sale couldn't go through. */
    void restore(Listing l) {
        listings.put(l.id(), l);
        changed();
    }

    /** Adds a bid whose Jewels have been taken, and moves the end if it was close. Returns the listing as it is now. */
    Listing bid(Listing l, Bid bid) {
        var bids = new ArrayList<>(l.bids());
        bids.add(bid);
        if (bids.size() > AuctionRules.MAX_BIDS) bids.removeFirst();
        Listing now = l.with(AuctionRules.endAfterBid(l.expiresAt(), bid.at()), bids, false);
        listings.put(l.id(), now);
        changed();
        return now;
    }

    /** Auctions that are over and were bid on, and whose seller hasn't been paid. Each is marked as paid here, once. */
    List<Listing> settle(long now) {
        List<Listing> out = new ArrayList<>();
        for (Listing l : listings.values()) if (!l.settled() && !l.bids().isEmpty() && l.expired(now)) out.add(l);
        for (Listing l : out) listings.put(l.id(), l.with(l.expiresAt(), l.bids(), true));
        if (!out.isEmpty()) changed();
        return out;
    }

    /** Ends a listing now, with its bids struck out (the caller gives the top one back); its seller can take the item back. */
    public Listing expire(int id, long now) {
        Listing l = listings.get(id);
        if (l == null || l.expired(now)) return null;
        listings.put(id, l.with(now, List.of(), false));
        changed();
        return l;
    }

    /** What buyers can see, in the chosen order. */
    public List<Listing> browse(AuctionRules.Category category, AuctionRules.Sort sort, String search, long now) {
        return browse(category, sort, AuctionRules.Kind.ALL, null, search, now);
    }

    /** {@code tier}: only items of this rarity, or null for all. */
    public List<Listing> browse(AuctionRules.Category category, AuctionRules.Sort sort, AuctionRules.Kind kind, Rarity tier, String search, long now) {
        List<Listing> out = new ArrayList<>();
        for (Listing l : listings.values())
            if (!l.expired(now) && (category == AuctionRules.Category.ALL || l.category() == category)
                    && kind.shows(l.bin()) && (tier == null || l.stack().getRarity() == tier)
                    && AuctionItems.matches(l, search)) out.add(l);
        out.sort(AuctionRules.order(sort));
        return out;
    }

    /** Auctions this player has bid on that are still running, and those they won and haven't collected (first). */
    public List<Listing> bidOn(UUID who, long now) {
        List<Listing> out = new ArrayList<>();
        for (Listing l : listings.values())
            if (l.expired(now) ? l.leads(who) : l.bids().stream().anyMatch(b -> b.who().equals(who))) out.add(l);
        out.sort(java.util.Comparator.comparing((Listing l) -> !l.expired(now)).thenComparing(AuctionRules.order(AuctionRules.Sort.ENDING)));
        return out;
    }

    /** A player's own listings, those that ended without a buyer included, newest first. */
    public List<Listing> of(UUID seller) {
        List<Listing> out = new ArrayList<>();
        for (Listing l : listings.values()) if (l.seller().equals(seller) && !l.settled()) out.add(l);
        out.sort(AuctionRules.order(AuctionRules.Sort.NEWEST));
        return out;
    }

    void soldWhileAway(UUID seller, long price) {
        unseen.merge(seller, new Sales(1, price), (a, b) -> new Sales(a.count + b.count, a.jewels + b.jewels));
        setDirty();
    }

    /** Sales the seller hasn't been told about, or null. They are forgotten once taken. */
    public Sales takeSales(UUID seller) {
        Sales s = unseen.remove(seller);
        if (s != null) setDirty();
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Listing l : listings.values()) {
            CompoundTag e = new CompoundTag();
            e.putInt("id", l.id());
            e.putUUID("seller", l.seller());
            e.putString("name", l.sellerName());
            e.put("item", l.stack().save(registries));
            e.putLong("price", l.ask());
            e.putLong("expires", l.expiresAt());
            if (!l.bin()) {
                e.putBoolean("auction", true);
                e.putBoolean("settled", l.settled());
                ListTag bids = new ListTag();
                for (Bid b : l.bids()) {
                    CompoundTag t = new CompoundTag();
                    t.putUUID("who", b.who());
                    t.putString("name", b.name());
                    t.putLong("amount", b.amount());
                    t.putLong("at", b.at());
                    bids.add(t);
                }
                e.put("bids", bids);
            }
            list.add(e);
        }
        for (CompoundTag e : unreadable) list.add(e.copy());
        tag.put("listings", list);
        tag.putInt("next", nextId);
        ListTag sales = new ListTag();
        unseen.forEach((id, s) -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("seller", id);
            e.putInt("count", s.count);
            e.putLong("jewels", s.jewels);
            sales.add(e);
        });
        tag.put("sales", sales);
        return tag;
    }

    public static AuctionData load(CompoundTag tag, HolderLookup.Provider registries) {
        AuctionData d = new AuctionData();
        for (Tag t : tag.getList("listings", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) t;
            ItemStack stack = ItemStack.parse(registries, e.getCompound("item")).orElse(ItemStack.EMPTY);
            d.nextId = Math.max(d.nextId, e.getInt("id") + 1);
            if (stack.isEmpty()) {
                LogUtils.getLogger().warn("Auction #{} by {} holds an item that can't be read; it is kept but not shown",
                        e.getInt("id"), e.getString("name"));
                d.unreadable.add(e.copy());
                continue;
            }
            List<Bid> bids = new ArrayList<>();
            for (Tag b : e.getList("bids", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) b;
                bids.add(new Bid(c.getUUID("who"), c.getString("name"), c.getLong("amount"), c.getLong("at")));
            }
            // a listing from before auctions could be bid on has no "auction": all of those were buy-it-now
            Listing l = listing(e.getInt("id"), e.getUUID("seller"), e.getString("name"), stack, e.getLong("price"), e.getLong("expires"),
                    !e.getBoolean("auction"), List.copyOf(bids), e.getBoolean("settled"));
            d.listings.put(l.id(), l);
        }
        d.nextId = Math.max(d.nextId, tag.getInt("next"));
        for (Tag t : tag.getList("sales", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) t;
            d.unseen.put(e.getUUID("seller"), new Sales(e.getInt("count"), e.getLong("jewels")));
        }
        return d;
    }
}
