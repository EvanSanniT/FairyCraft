package com.arcaneguilds.auction;

import com.mojang.logging.LogUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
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

    /** One stack for sale at one price. {@code expiresAt} is in epoch milliseconds. Never hand out {@code stack} itself. */
    public record Listing(int id, UUID seller, String sellerName, ItemStack stack, long price, long expiresAt,
                          AuctionRules.Category category, String itemId) implements AuctionRules.Entry {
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

    public Listing add(UUID seller, String sellerName, ItemStack stack, long price, long expiresAt) {
        Listing l = listing(nextId++, seller, sellerName, stack.copy(), price, expiresAt);
        listings.put(l.id(), l);
        changed();
        return l;
    }

    private static Listing listing(int id, UUID seller, String name, ItemStack stack, long price, long expiresAt) {
        return new Listing(id, seller, name, stack, price, expiresAt, AuctionItems.category(stack), AuctionItems.id(stack));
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

    /** Ends a listing now; its seller can take the item back. */
    public Listing expire(int id, long now) {
        Listing l = listings.get(id);
        if (l == null || l.expired(now)) return null;
        listings.put(id, new Listing(id, l.seller(), l.sellerName(), l.stack(), l.price(), now, l.category(), l.itemId()));
        changed();
        return l;
    }

    /** What buyers can see, in the chosen order. */
    public List<Listing> browse(AuctionRules.Category category, AuctionRules.Sort sort, String search, long now) {
        List<Listing> out = new ArrayList<>();
        for (Listing l : listings.values())
            if (!l.expired(now) && (category == AuctionRules.Category.ALL || l.category() == category)
                    && AuctionItems.matches(l, search)) out.add(l);
        out.sort(AuctionRules.order(sort));
        return out;
    }

    /** A player's own listings, expired ones included, newest first. */
    public List<Listing> of(UUID seller) {
        List<Listing> out = new ArrayList<>();
        for (Listing l : listings.values()) if (l.seller().equals(seller)) out.add(l);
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
            e.putLong("price", l.price());
            e.putLong("expires", l.expiresAt());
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
            Listing l = listing(e.getInt("id"), e.getUUID("seller"), e.getString("name"), stack, e.getLong("price"), e.getLong("expires"));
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
