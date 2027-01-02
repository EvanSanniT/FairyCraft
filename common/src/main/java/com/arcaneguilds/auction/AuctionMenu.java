package com.arcaneguilds.auction;

import com.arcaneguilds.auction.AuctionRules.Category;
import com.arcaneguilds.auction.AuctionRules.Kind;
import com.arcaneguilds.auction.AuctionRules.Sort;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.land.LandRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * The auction house windows, laid out like the auction house of Hypixel SkyBlock (Brad, Jan 2 2027): a front page with
 * the browser, your bids and your auctions; a browser with the item types down the left and the filters along the
 * bottom; a page for each listing, and one that asks before any Jewels move. Each is a chest whose slots are buttons.
 *
 * <p>Everything shown is a copy and {@link #clicked} never moves an item, so nothing can be taken out of a window. An
 * item chosen for sale stays in the player's bag until the listing is made.
 */
public final class AuctionMenu extends ChestMenu {
    /** The pages and their rows. */
    enum Screen {
        MAIN(4), BROWSER(6), VIEW(6), CONFIRM(3), HISTORY(4), BIDS(5), MANAGE(5), CREATE(6), DURATION(4);

        final int rows;

        Screen(int rows) {
            this.rows = rows;
        }

        String title(State s) {
            return switch (this) {
                case MAIN -> "Auction House";
                case BROWSER -> s.search.isEmpty() ? "Auctions Browser" : "Auctions: \"" + s.search + "\"";
                case VIEW -> s.bin ? "BIN Auction View" : "Auction View";
                case CONFIRM -> s.bin ? "Confirm Purchase" : "Confirm Bid";
                case HISTORY -> "Bid History";
                case BIDS -> "Your Bids";
                case MANAGE -> "Manage Auctions";
                case CREATE -> s.sellBin ? "Create BIN Auction" : "Create Auction";
                case DURATION -> "Auction Duration";
            };
        }
    }

    /** What the player has chosen so far; it goes along from page to page. */
    static final class State {
        private Category category = Category.ALL;
        private Sort sort = Sort.PRICE_HIGH;
        private Kind kind = Kind.ALL;
        private Rarity tier;
        private String search = "";
        private int page, listPage;
        /** The listing looked at, whether it is buy-it-now, what would be bid, and the page it was opened from. */
        private int listing;
        private boolean bin = true;
        private long bid;
        private Screen from = Screen.BROWSER;
        /** The sale being set up: which slot of the bag, a copy of what was in it, and its terms. */
        private int slot = -1;
        private ItemStack draft = ItemStack.EMPTY;
        private long price;
        private boolean sellBin = true;
        private long duration = AuctionRules.DURATION;

        void search(String text) {
            search = text.length() > 40 ? text.substring(0, 40) : text.trim();
            page = 0;
        }
    }

    // the front page
    static final int BROWSER = 11, BIDS = 13, MANAGE = 15, HELP = 30, CLOSE = 31, MONEY = 32;
    // the browser: item types in the left column, listings in the middle, buttons along the bottom
    static final int PREV = 46, RESET = 47, SEARCH = 48, BACK = 49, SORT = 50, TIER = 51, KIND = 52, NEXT = 53;
    static final int[] LISTED = {11, 12, 13, 14, 15, 16, 20, 21, 22, 23, 24, 25, 29, 30, 31, 32, 33, 34, 38, 39, 40, 41, 42, 43};
    // a listing, and setting one up
    static final int ITEM = 13, LEFT = 29, MIDDLE = 31, RIGHT = 33, SWITCH = 48;
    // confirming
    static final int YES = 11, NO = 15;
    // your bids and your auctions
    static final int[] OWN = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
    static final int OWN_PREV = 36, OWN_ALL = 39, OWN_BACK = 40, OWN_CREATE = 41, OWN_NEXT = 44;
    /** Back on the four-row pages, and the first duration. */
    static final int LOW_BACK = 31, FIRST_DURATION = 11;

    /** The icon and the colour of the frame for each item type. */
    private static final Item[] TABS = {Items.CHEST, Items.GOLDEN_SWORD, Items.DIAMOND_CHESTPLATE, Items.ENCHANTED_BOOK, Items.APPLE,
            Items.COBBLESTONE, Items.STICK};
    private static final Item[] FRAMES = {Items.BLACK_STAINED_GLASS_PANE, Items.ORANGE_STAINED_GLASS_PANE, Items.BLUE_STAINED_GLASS_PANE,
            Items.GREEN_STAINED_GLASS_PANE, Items.RED_STAINED_GLASS_PANE, Items.BROWN_STAINED_GLASS_PANE, Items.PURPLE_STAINED_GLASS_PANE};

    private final SimpleContainer box;
    private final ServerPlayer viewer;
    private final State s;
    private final Screen screen;
    /** Listing ids on the page, by position. */
    private final List<Integer> shown = new ArrayList<>();
    private int drawn, age;

    AuctionMenu(int id, Inventory inv, ServerPlayer viewer, State state, Screen screen) {
        this(id, inv, new SimpleContainer(screen.rows * 9), viewer, state, screen);
    }

    private AuctionMenu(int id, Inventory inv, SimpleContainer box, ServerPlayer viewer, State state, Screen screen) {
        super(switch (screen.rows) {
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            default -> MenuType.GENERIC_9x6;
        }, id, inv, box, screen.rows);
        this.box = box;
        this.viewer = viewer;
        this.s = state;
        this.screen = screen;
        draw();
    }

    // ---- clicks ----

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        // The client has already guessed an ordinary chest click. Slots are put right by the usual sync after this,
        // but swapping to the off hand isn't a slot of this window, so send that again.
        if (type == ClickType.SWAP && button == Inventory.SLOT_OFFHAND) viewer.inventoryMenu.sendAllDataToRemote();
        if (type != ClickType.PICKUP || slot < 0 || slot >= slots.size() || button < 0 || button > 1) return;
        if (slot >= box.getContainerSize()) {
            if (screen == Screen.CREATE && choose(getSlot(slot))) done();
            return;
        }
        if (!box.getItem(slot).isEmpty() && press(slot, button == 1)) done();
    }

    private void done() {
        viewer.playNotifySound(SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.MASTER, .3f, 1);
        if (viewer.containerMenu == this) draw();
    }

    private boolean go(Screen to) {
        AuctionHouse.open(viewer, s, to);
        return true;
    }

    private boolean press(int slot, boolean right) {
        return switch (screen) {
            case MAIN -> main(slot);
            case BROWSER -> browser(slot, right);
            case VIEW -> view(slot);
            case CONFIRM -> confirm(slot);
            case HISTORY -> slot == LOW_BACK && go(Screen.VIEW);
            case BIDS, MANAGE -> own(slot);
            case CREATE -> create(slot);
            case DURATION -> duration(slot);
        };
    }

    private boolean main(int slot) {
        switch (slot) {
            case BROWSER -> go(Screen.BROWSER);
            case BIDS -> go(Screen.BIDS);
            // as on SkyBlock: with nothing up for sale, this goes straight to putting something up
            case MANAGE -> go(AuctionData.get(viewer.server).of(viewer.getUUID()).isEmpty() ? Screen.CREATE : Screen.MANAGE);
            case CLOSE -> viewer.closeContainer();
            default -> {
                return false;
            }
        }
        return true;
    }

    private boolean browser(int slot, boolean right) {
        for (int i = 0; i < LISTED.length; i++) if (LISTED[i] == slot) return i < shown.size() && look(shown.get(i));
        if (slot % 9 == 0) {
            var tab = Category.values()[slot / 9 + 1];
            s.category = s.category == tab ? Category.ALL : tab;
            s.page = 0;
            return true;
        }
        switch (slot) {
            case PREV -> s.page = right ? 0 : s.page - 1;
            case NEXT -> s.page = right ? Integer.MAX_VALUE : s.page + 1;
            case RESET -> {
                boolean searched = !s.search.isEmpty();
                s.category = Category.ALL;
                s.sort = Sort.PRICE_HIGH;
                s.kind = Kind.ALL;
                s.tier = null;
                s.search("");
                if (searched) go(Screen.BROWSER);
            }
            case SEARCH -> {
                if (right && !s.search.isEmpty()) {
                    s.search("");
                    go(Screen.BROWSER);
                } else AuctionHouse.ask(viewer, "Search the auctions", s.search, t -> null, t -> {
                    s.search(t);
                    go(Screen.BROWSER);
                });
            }
            case BACK -> go(Screen.MAIN);
            case SORT -> {
                s.sort = s.sort.step(right ? -1 : 1);
                s.page = 0;
            }
            case TIER -> {
                int n = Rarity.values().length + 1, at = Math.floorMod((s.tier == null ? 0 : s.tier.ordinal() + 1) + (right ? -1 : 1), n);
                s.tier = at == 0 ? null : Rarity.values()[at - 1];
                s.page = 0;
            }
            case KIND -> {
                s.kind = s.kind.step(right ? -1 : 1);
                s.page = 0;
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Opens the page of a listing. */
    private boolean look(int id) {
        var l = AuctionData.get(viewer.server).get(id);
        if (l == null) return true;
        s.listing = id;
        s.bin = l.bin();
        s.bid = 0;
        s.from = screen;
        return go(Screen.VIEW);
    }

    private boolean view(int slot) {
        var l = AuctionData.get(viewer.server).get(s.listing);
        if (slot == BACK) return go(s.from);
        if (l == null || l.expired(System.currentTimeMillis())) return false;
        boolean own = l.seller().equals(viewer.getUUID());
        if (slot == RIGHT && !l.bin()) return go(Screen.HISTORY);
        if (own) {
            if (slot != MIDDLE || !l.bids().isEmpty()) return false;
            return AuctionHouse.takeBack(viewer, l.id()) ? go(Screen.MANAGE) : true;
        }
        if (l.bin()) return slot == MIDDLE && affords(l.price()) && go(Screen.CONFIRM);
        if (slot == LEFT) {
            long bid = bid(l);
            if (!affords(cost(l, bid))) return false;
            s.bid = bid;
            return go(Screen.CONFIRM);
        }
        if (slot != MIDDLE) return false;
        AuctionHouse.ask(viewer, "Your bid", "" + bid(l), t -> {
            long n = AuctionRules.parsePrice(t);
            return n < 0 ? "Type an amount like 500, 10k or 1.5m" : n < l.nextBid() ? "Bid at least " + LandRules.jewels(l.nextBid()) : null;
        }, t -> {
            s.bid = AuctionRules.parsePrice(t);
            go(Screen.VIEW);
        });
        return true;
    }

    /** What the player would bid: what they typed, or the least that counts. */
    private long bid(AuctionData.Listing l) {
        return Math.max(s.bid, l.nextBid());
    }

    /** What a bid takes now: the difference, if they already lead. */
    private long cost(AuctionData.Listing l, long bid) {
        return l.leads(viewer.getUUID()) ? bid - l.top().amount() : bid;
    }

    private boolean affords(long jewels) {
        return Jewels.balance(viewer.server, viewer.getUUID()) >= jewels;
    }

    private boolean confirm(int slot) {
        if (slot == NO) return go(Screen.VIEW);
        if (slot != YES) return false;
        boolean went = s.bin ? AuctionHouse.buy(viewer, s.listing) : AuctionHouse.bid(viewer, s.listing, s.bid);
        s.bid = 0;
        return go(AuctionData.get(viewer.server).get(s.listing) == null || went && s.bin ? s.from : Screen.VIEW);
    }

    private boolean own(int slot) {
        var data = AuctionData.get(viewer.server);
        long now = System.currentTimeMillis();
        for (int i = 0; i < OWN.length; i++) if (OWN[i] == slot) {
            var l = i < shown.size() ? data.get(shown.get(i)) : null;
            if (l == null) return false;
            if (!l.expired(now)) return look(l.id());
            AuctionHouse.settle(viewer.server);
            if (screen == Screen.BIDS) AuctionHouse.collect(viewer, l.id());
            else AuctionHouse.takeBack(viewer, l.id());
            return true;
        }
        switch (slot) {
            case OWN_PREV -> s.listPage--;
            case OWN_NEXT -> s.listPage++;
            case OWN_ALL -> {
                for (var l : mine(now)) {
                    if (!l.expired(now)) continue;
                    // the first that doesn't fit says so; the rest wait with it
                    if (!(screen == Screen.BIDS ? AuctionHouse.collect(viewer, l.id()) : AuctionHouse.takeBack(viewer, l.id()))) break;
                }
            }
            case OWN_BACK -> {
                s.listPage = 0;
                go(Screen.MAIN);
            }
            case OWN_CREATE -> {
                if (screen != Screen.MANAGE) return false;
                go(Screen.CREATE);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private List<AuctionData.Listing> mine(long now) {
        var data = AuctionData.get(viewer.server);
        return screen == Screen.BIDS ? data.bidOn(viewer.getUUID(), now) : data.of(viewer.getUUID());
    }

    // ---- putting something up ----

    /** Chooses an item of the player's bag. It stays there; only its place and a copy are kept. */
    private boolean choose(Slot slot) {
        ItemStack in = slot.getItem();
        if (in.isEmpty()) return false;
        String no = AuctionItems.refusal(in, viewer.registryAccess());
        if (no != null) {
            AuctionHouse.refuse(viewer, no);
            return false;
        }
        s.slot = slot.getContainerSlot();
        s.draft = in.copy();
        return true;
    }

    /** The chosen stack where it lies in the bag, or empty if it was moved or changed since. */
    private ItemStack chosen() {
        if (s.slot < 0 || s.slot >= viewer.getInventory().items.size()) return ItemStack.EMPTY;
        ItemStack in = viewer.getInventory().getItem(s.slot);
        return !in.isEmpty() && ItemStack.matches(in, s.draft) ? in : ItemStack.EMPTY;
    }

    private void forget() {
        s.slot = -1;
        s.draft = ItemStack.EMPTY;
    }

    private boolean create(int slot) {
        switch (slot) {
            case ITEM -> forget();
            case LEFT -> {
                ItemStack in = chosen();
                if (in.isEmpty() || s.price <= 0) return false;
                if (!AuctionHouse.list(viewer, in, 0, s.price, s.sellBin, s.duration)) return true;
                forget();
                s.price = 0;
                go(Screen.MANAGE);
            }
            case MIDDLE -> AuctionHouse.ask(viewer, s.sellBin ? "Item price" : "Starting bid", s.price <= 0 ? "" : "" + s.price,
                    t -> AuctionRules.parsePrice(t) < 0 ? "Type an amount like 500, 10k or 1.5m" : null, t -> {
                        s.price = AuctionRules.parsePrice(t);
                        go(Screen.CREATE);
                    });
            case RIGHT -> go(Screen.DURATION);
            case SWITCH -> {
                s.sellBin = !s.sellBin;
                go(Screen.CREATE);
            }
            case BACK -> go(AuctionData.get(viewer.server).of(viewer.getUUID()).isEmpty() ? Screen.MAIN : Screen.MANAGE);
            default -> {
                return false;
            }
        }
        return true;
    }

    private boolean duration(int slot) {
        int at = slot - FIRST_DURATION;
        if (at >= 0 && at < AuctionRules.DURATIONS.length) s.duration = AuctionRules.DURATIONS[at];
        else if (slot != LOW_BACK) return false;
        return go(Screen.CREATE);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive();
    }

    /** Another player's sale, purchase or bid shows up at once in every open window, and the clocks run on. */
    @Override
    public void broadcastChanges() {
        if (drawn != AuctionData.get(viewer.server).version() || ++age >= 20) draw();
        super.broadcastChanges();
    }

    // ---- drawing ----

    private void draw() {
        AuctionData data = AuctionData.get(viewer.server);
        long now = System.currentTimeMillis();
        drawn = data.version();
        age = 0;
        box.clearContent();
        shown.clear();
        frame(screen == Screen.BROWSER ? FRAMES[s.category.ordinal()] : Items.BLACK_STAINED_GLASS_PANE);
        switch (screen) {
            case MAIN -> drawMain(data, now);
            case BROWSER -> drawBrowser(data, now);
            case VIEW -> drawView(data.get(s.listing), now);
            case CONFIRM -> drawConfirm(data.get(s.listing), now);
            case HISTORY -> drawHistory(data.get(s.listing), now);
            case BIDS, MANAGE -> drawOwn(data, now);
            case CREATE -> drawCreate();
            case DURATION -> drawDurations();
        }
    }

    private void frame(Item pane) {
        ItemStack f = new ItemStack(pane);
        f.set(DataComponents.HIDE_TOOLTIP, Unit.INSTANCE);
        for (int i = 0; i < box.getContainerSize(); i++) box.setItem(i, f.copy());
    }

    private void drawMain(AuctionData data, long now) {
        int all = data.browse(Category.ALL, Sort.NEWEST, "", now).size();
        box.setItem(BROWSER, button(Items.GOLD_BLOCK, "Auctions Browser", "Find items for sale by players", "across the server!", "",
                all == 1 ? "1 item for sale" : all + " items for sale", "", "!Click to browse!"));
        var bids = data.bidOn(viewer.getUUID(), now);
        long won = bids.stream().filter(l -> l.expired(now)).count(), top = bids.stream().filter(l -> !l.expired(now) && l.leads(viewer.getUUID())).count();
        box.setItem(BIDS, bids.isEmpty() ? button(Items.GOLDEN_CARROT, "View Bids", "You have no outstanding bids.", "", "Bid on something in the", "Auctions Browser!")
                : button(Items.GOLDEN_CARROT, "View Bids", "You have bid on " + bids.size() + (bids.size() == 1 ? " auction" : " auctions") + ".",
                        "You lead " + top + " of them.", won > 0 ? "+" + won + " won, ready to collect" : "", "", "!Click to view!"));
        var own = data.of(viewer.getUUID());
        long ended = own.stream().filter(l -> l.expired(now)).count();
        box.setItem(MANAGE, own.isEmpty() ? button(Items.GOLDEN_HORSE_ARMOR, "Create Auction", "Set your own items on auction", "for other players to purchase.", "", "!Click to become rich!")
                : button(Items.GOLDEN_HORSE_ARMOR, "Manage Auctions", "You own " + own.size() + " of " + AuctionHouse.maxListings(viewer) + " auctions.",
                        ended > 0 ? "+" + ended + " ended, ready to take back" : "", "", "!Click to manage!"));
        box.setItem(HELP, button(Items.BOOK, "How to sell", "Create Auction, or hold an item", "and type /ah sell <price>.", "", "BIN means buy it now: a fixed price.", "An auction goes to the top bid."));
        box.setItem(CLOSE, button(Items.BARRIER, "Close"));
        box.setItem(MONEY, money());
    }

    private void drawBrowser(AuctionData data, long now) {
        var all = data.browse(s.category, s.sort, s.kind, s.tier, s.search, now);
        s.page = AuctionRules.clampPage(s.page, all.size(), LISTED.length);
        for (int slot : LISTED) box.setItem(slot, ItemStack.EMPTY);
        for (var l : AuctionRules.page(all, s.page, LISTED.length)) {
            box.setItem(LISTED[shown.size()], listed(l, now, "Click to inspect!"));
            shown.add(l.id());
        }
        if (all.isEmpty()) box.setItem(22, button(Items.PAPER, "No auctions found", "Nothing matches these filters.", "", "To sell something yourself, hold it", "and type /ah sell <price>."));
        for (var c : Category.values()) {
            if (c == Category.ALL) continue;
            boolean on = c == s.category;
            var tab = button(TABS[c.ordinal()], c.label, "Category", "", on ? "+Currently browsing!" : "!Click to view items!", on ? "Click to show every category" : "");
            if (on) tab.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            box.setItem((c.ordinal() - 1) * 9, tab);
        }
        int pages = AuctionRules.pages(all.size(), LISTED.length);
        if (s.page > 0) box.setItem(PREV, button(Items.ARROW, "Previous Page", "(" + (s.page + 1) + "/" + pages + ")", "", "Right-click for the first page", "!Click to turn page!"));
        if (s.page < pages - 1) box.setItem(NEXT, button(Items.ARROW, "Next Page", "(" + (s.page + 1) + "/" + pages + ")", "", "Right-click for the last page", "!Click to turn page!"));
        if (s.category != Category.ALL || s.sort != Sort.PRICE_HIGH || s.kind != Kind.ALL || s.tier != null || !s.search.isEmpty())
            box.setItem(RESET, button(Items.ANVIL, "Reset Settings", "Clears the search, the category", "and every filter.", "", "!Click to reset!"));
        box.setItem(SEARCH, s.search.isEmpty() ? button(Items.OAK_SIGN, "Search", "Find items by name, type", "or seller.", "", "!Click to search!")
                : button(Items.OAK_SIGN, "Search", "Filtered: \"" + s.search + "\"", "", "Right-click to clear", "!Click to edit filter!"));
        box.setItem(BACK, button(Items.ARROW, "Go Back", "To Auction House"));
        box.setItem(SORT, choice(Items.HOPPER, "Sort", java.util.Arrays.stream(Sort.values()).map(v -> v.label).toList(), s.sort.ordinal()));
        List<String> tiers = new ArrayList<>(List.of("No filter"));
        for (var r : Rarity.values()) tiers.add(tier(r));
        box.setItem(TIER, choice(Items.ENDER_EYE, "Item Tier", tiers, s.tier == null ? 0 : s.tier.ordinal() + 1));
        box.setItem(KIND, choice(switch (s.kind) {
            case ALL -> Items.POWERED_RAIL;
            case BIN -> Items.GOLD_INGOT;
            case AUCTION -> Items.GOLD_BLOCK;
        }, "BIN Filter", java.util.Arrays.stream(Kind.values()).map(v -> v.label).toList(), s.kind.ordinal()));
    }

    private static String tier(Rarity r) {
        String n = r.getSerializedName();
        return Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }

    private void drawView(AuctionData.Listing l, long now) {
        box.setItem(BACK, button(Items.ARROW, "Go Back"));
        if (l == null || l.expired(now)) {
            box.setItem(ITEM, button(Items.BARRIER, "This auction is over", l == null ? "It was sold or taken back." : "Nobody can buy or bid any more."));
            return;
        }
        box.setItem(ITEM, listed(l, now, null));
        boolean own = l.seller().equals(viewer.getUUID());
        if (!l.bin()) {
            List<Component> lines = new ArrayList<>(history(l, now, 5));
            if (!l.bids().isEmpty()) {
                lines.add(Component.empty());
                lines.add(plain("Click to view all!", ChatFormatting.YELLOW));
            }
            box.setItem(RIGHT, icon(Items.FILLED_MAP, "Bid History", lines));
        }
        if (own) {
            box.setItem(MIDDLE, l.bids().isEmpty() ? button(Items.RED_TERRACOTTA, "Cancel Auction", "Nobody has " + (l.bin() ? "bought it" : "bid") + " yet, so you", "can take your item back.", "", "!Click to cancel!")
                    : button(Items.GRAY_TERRACOTTA, "Your auction", "It has bids, so it runs to its end.", "The top bid is paid to you then."));
            return;
        }
        if (l.bin()) {
            boolean enough = affords(l.price());
            box.setItem(MIDDLE, button(enough ? Items.GOLD_NUGGET : Items.POISONOUS_POTATO, "Buy Item Right Now", "$Price: " + LandRules.jewels(l.price()), "",
                    enough ? "!Click to purchase!" : "-Cannot afford!"));
            return;
        }
        long bid = bid(l), cost = cost(l, bid);
        boolean lead = l.leads(viewer.getUUID());
        box.setItem(LEFT, button(affords(cost) ? Items.GOLD_NUGGET : Items.POISONOUS_POTATO, "Submit Bid", "$New bid: " + LandRules.jewels(bid),
                lead ? "Your bid: " + LandRules.jewels(l.top().amount()) + ", so this takes " + LandRules.jewels(cost) : "", lead ? "+You have the top bid!" : "", "",
                affords(cost) ? "!Click to bid!" : "-Cannot afford bid!"));
        box.setItem(MIDDLE, button(Items.GOLD_INGOT, "Bid Amount: " + LandRules.jewels(bid), "You need to bid at least", LandRules.jewels(l.nextBid()) + " to hold the top bid", "on this auction.", "",
                "The top bid on auction end", "wins the item. If you are", "outbid, you get your Jewels back.", "", "!Click to edit amount!"));
    }

    private void drawConfirm(AuctionData.Listing l, long now) {
        box.setItem(NO, button(Items.RED_TERRACOTTA, "Cancel"));
        if (l == null || l.expired(now)) {
            box.setItem(ITEM, button(Items.BARRIER, "This auction is over"));
            return;
        }
        box.setItem(ITEM, listed(l, now, null));
        box.setItem(YES, s.bin ? button(Items.LIME_TERRACOTTA, "Confirm", "Purchasing: " + AuctionHouse.name(l.stack()).getString(), "$Cost: " + LandRules.jewels(l.price()))
                : button(Items.LIME_TERRACOTTA, "Confirm", "Bidding on: " + AuctionHouse.name(l.stack()).getString(), "$Your bid: " + LandRules.jewels(s.bid)));
    }

    private void drawHistory(AuctionData.Listing l, long now) {
        box.setItem(LOW_BACK, button(Items.ARROW, "Go Back"));
        box.setItem(ITEM, l == null ? button(Items.BARRIER, "This auction is over") : icon(Items.FILLED_MAP, "Bid History", history(l, now, 20)));
    }

    /** The last {@code n} bids, newest first. */
    private static List<Component> history(AuctionData.Listing l, long now, int n) {
        if (l.bids().isEmpty()) return List.of(plain("No bids have been placed on", ChatFormatting.GRAY), plain("this item yet.", ChatFormatting.GRAY));
        List<Component> out = new ArrayList<>();
        out.add(plain("Total bids: " + l.bids().size(), ChatFormatting.GRAY));
        for (int i = l.bids().size() - 1; i >= Math.max(0, l.bids().size() - n); i--) {
            var b = l.bids().get(i);
            out.add(plain(LandRules.jewels(b.amount()), ChatFormatting.GOLD).append(plain(" by " + b.name() + ", " + AuctionRules.timeLeft(now - b.at()) + " ago", ChatFormatting.GRAY)));
        }
        return out;
    }

    private void drawOwn(AuctionData data, long now) {
        boolean bids = screen == Screen.BIDS;
        var all = mine(now);
        s.listPage = AuctionRules.clampPage(s.listPage, all.size(), OWN.length);
        for (int slot : OWN) box.setItem(slot, ItemStack.EMPTY);
        for (var l : AuctionRules.page(all, s.listPage, OWN.length)) {
            box.setItem(OWN[shown.size()], listed(l, now, l.expired(now) ? "Click to collect!" : "Click to inspect!"));
            shown.add(l.id());
        }
        if (all.isEmpty()) box.setItem(22, bids ? button(Items.PAPER, "No bids", "You haven't bid on anything.") : button(Items.PAPER, "No auctions", "You have nothing up for sale."));
        int pages = AuctionRules.pages(all.size(), OWN.length);
        if (s.listPage > 0) box.setItem(OWN_PREV, button(Items.ARROW, "Previous Page", "(" + (s.listPage + 1) + "/" + pages + ")"));
        if (s.listPage < pages - 1) box.setItem(OWN_NEXT, button(Items.ARROW, "Next Page", "(" + (s.listPage + 1) + "/" + pages + ")"));
        long done = all.stream().filter(l -> l.expired(now)).count();
        if (done > 0) box.setItem(OWN_ALL, button(Items.CAULDRON, "Claim All", done + (done == 1 ? " auction" : " auctions") + " ended.", "", "!Click to claim!"));
        box.setItem(OWN_BACK, button(Items.ARROW, "Go Back", "To Auction House"));
        if (!bids) box.setItem(OWN_CREATE, button(Items.GOLDEN_HORSE_ARMOR, "Create Auction", "Set your own items on auction", "for other players to purchase.", "",
                all.size() + " of " + AuctionHouse.maxListings(viewer) + " in use", "!Click to create!"));
    }

    private void drawCreate() {
        ItemStack in = chosen();
        if (in.isEmpty() && s.slot >= 0) forget();
        if (in.isEmpty()) box.setItem(ITEM, button(Items.STONE_BUTTON, "Click an item in your inventory!", "Selects it to be auctioned.", "It stays in your bag until you", "create the auction."));
        else box.setItem(ITEM, extended(in.copy(), List.of(Component.empty(), plain("Click to pick another", ChatFormatting.YELLOW))));
        boolean ready = !in.isEmpty() && s.price > 0;
        String what = s.sellBin ? "Item price" : "Starting bid";
        box.setItem(LEFT, ready ? button(Items.GREEN_TERRACOTTA, s.sellBin ? "Create BIN Auction" : "Create Auction", "Item: " + AuctionHouse.name(in).getString(),
                "$" + what + ": " + LandRules.jewels(s.price), in.getCount() > 1 ? AuctionRules.each(s.price, in.getCount()) : "", "Duration: " + AuctionRules.duration(s.duration), "", "!Click to submit!")
                : button(Items.RED_TERRACOTTA, s.sellBin ? "Create BIN Auction" : "Create Auction", in.isEmpty() ? "-Choose an item first" : "", s.price <= 0 ? "-Set a price first" : ""));
        box.setItem(MIDDLE, button(s.sellBin ? Items.GOLD_INGOT : Items.POWERED_RAIL, what + (s.price > 0 ? ": " + LandRules.jewels(s.price) : ": not set"),
                s.sellBin ? "The price at which you want to" : "The lowest bid you accept.", s.sellBin ? "sell this item, for the whole stack." : "Bids go up from there.", "", "!Click to edit!"));
        box.setItem(RIGHT, button(Items.CLOCK, "Duration: " + AuctionRules.duration(s.duration), s.sellBin ? "How long the item will be" : "How long players will be",
                s.sellBin ? "up for sale." : "able to place bids.", "", "!Click to edit!"));
        box.setItem(SWITCH, s.sellBin ? button(Items.GOLD_BLOCK, "Switch to Auction", "With an auction, players compete", "by bidding on your item.", "", "!Click to switch!")
                : button(Items.GOLD_INGOT, "Switch to BIN", "BIN means buy it now: players", "buy at once, for a fixed price.", "", "!Click to switch!"));
        box.setItem(BACK, button(Items.ARROW, "Go Back"));
    }

    private void drawDurations() {
        Item[] clay = {Items.RED_TERRACOTTA, Items.PINK_TERRACOTTA, Items.ORANGE_TERRACOTTA, Items.YELLOW_TERRACOTTA, Items.LIME_TERRACOTTA};
        for (int i = 0; i < AuctionRules.DURATIONS.length; i++) {
            long d = AuctionRules.DURATIONS[i];
            var b = button(clay[i], AuctionRules.duration(d), d == s.duration ? "+Selected" : "!Click to pick!");
            if (d == s.duration) b.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            box.setItem(FIRST_DURATION + i, b);
        }
        box.setItem(LOW_BACK, button(Items.ARROW, "Go Back"));
    }

    private ItemStack money() {
        return button(Items.GOLD_INGOT, "Your Jewels: " + LandRules.jewels(Jewels.balance(viewer.server, viewer.getUUID())),
                Jewels.usingJewelEconomy() ? "Bank and purse together" : "In your wallet");
    }

    /** The item for sale, with its price, seller and time left under its own tooltip. */
    private ItemStack listed(AuctionData.Listing l, long now, String click) {
        List<Component> lines = new ArrayList<>();
        boolean own = l.seller().equals(viewer.getUUID()), over = l.expired(now), lead = l.leads(viewer.getUUID());
        lines.add(plain("-----------------", ChatFormatting.DARK_GRAY));
        lines.add(plain("Seller: " + l.sellerName(), ChatFormatting.GRAY));
        if (l.bin()) lines.add(row("Buy it now: ", l.price()));
        else if (l.bids().isEmpty()) lines.add(row("Starting bid: ", l.price()));
        else {
            lines.add(plain("Bids: " + l.bids().size() + (l.bids().size() == 1 ? " bid" : " bids"), ChatFormatting.GRAY));
            lines.add(row("Top bid: ", l.price()));
            lines.add(plain("Bidder: " + l.top().name(), ChatFormatting.GRAY));
        }
        if (l.count() > 1) lines.add(plain(AuctionRules.each(l.price(), l.count()), ChatFormatting.DARK_GRAY));
        if (own) lines.add(plain("This is your own auction!", ChatFormatting.GREEN));
        else if (lead) lines.add(plain(over ? "You won this!" : "You have the top bid!", ChatFormatting.GREEN));
        else if (screen == Screen.BIDS) lines.add(plain("You have been outbid!", ChatFormatting.RED));
        lines.add(over ? plain(l.bids().isEmpty() ? "Ended without a buyer" : "Ended", ChatFormatting.RED)
                : plain("Ends in: ", ChatFormatting.GRAY).append(plain(AuctionRules.timeLeft(l.expiresAt() - now), ChatFormatting.YELLOW)));
        if (viewer.hasPermissions(2)) lines.add(plain("Staff: /ah remove " + l.id(), ChatFormatting.DARK_GRAY));
        if (click != null) lines.add(plain(click, ChatFormatting.YELLOW));
        return extended(l.stack().copy(), lines);
    }

    private static MutableComponent row(String label, long jewels) {
        return plain(label, ChatFormatting.GRAY).append(plain(LandRules.jewels(jewels), ChatFormatting.GOLD));
    }

    private static ItemStack extended(ItemStack s, List<Component> more) {
        List<Component> lines = new ArrayList<>(s.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
        // a lore longer than vanilla allows would throw
        while (lines.size() > ItemLore.MAX_LINES - more.size()) lines.removeLast();
        lines.addAll(more);
        s.set(DataComponents.LORE, new ItemLore(lines));
        return s;
    }

    /** A button whose lines start with ! (what a click does), + (good), - (bad) or $ (Jewels); an empty one after another is left out. */
    private static ItemStack button(Item item, String title, String... lines) {
        List<Component> lore = new ArrayList<>();
        for (String line : lines) {
            if (line.isEmpty()) {
                if (!lore.isEmpty() && !lore.getLast().getString().isEmpty()) lore.add(Component.empty());
                continue;
            }
            lore.add(switch (line.charAt(0)) {
                case '!' -> plain(line.substring(1), ChatFormatting.YELLOW);
                case '+' -> plain(line.substring(1), ChatFormatting.GREEN);
                case '-' -> plain(line.substring(1), ChatFormatting.RED);
                case '$' -> plain(line.substring(1), ChatFormatting.GOLD);
                default -> plain(line, ChatFormatting.GRAY);
            });
        }
        while (!lore.isEmpty() && lore.getLast().getString().isEmpty()) lore.removeLast();
        return icon(item, title, lore);
    }

    /** A filter: every choice under its name, the one in use marked. */
    private static ItemStack choice(Item item, String title, List<String> names, int at) {
        List<Component> lines = new ArrayList<>(List.of(Component.empty()));
        for (int i = 0; i < names.size(); i++) lines.add(plain((i == at ? "\u25b6 " : "  ") + names.get(i), i == at ? ChatFormatting.DARK_AQUA : ChatFormatting.GRAY));
        lines.add(Component.empty());
        lines.add(plain("Right-click to go backwards!", ChatFormatting.AQUA));
        lines.add(plain("Click to switch!", ChatFormatting.YELLOW));
        return icon(item, title, lines);
    }

    private static ItemStack icon(Item item, String title, List<Component> lore) {
        ItemStack s = new ItemStack(item);
        s.set(DataComponents.CUSTOM_NAME, plain(title, ChatFormatting.GREEN));
        s.set(DataComponents.LORE, new ItemLore(lore));
        s.set(DataComponents.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
        s.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY.withTooltip(false));
        return s;
    }

    private static MutableComponent plain(String text, ChatFormatting colour) {
        return Component.literal(text).withStyle(s -> s.withColor(colour).withItalic(false));
    }
}
