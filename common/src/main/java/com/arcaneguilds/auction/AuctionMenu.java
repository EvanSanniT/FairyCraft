package com.arcaneguilds.auction;

import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.land.LandRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * The auction house window: a six-row chest whose slots are buttons, like Jewel Economy's bank and shops. Item type
 * tabs and the sort button on top, 36 listings, then paging, the player's money and their own listings. A click on a
 * listing asks before it buys, so a page that moves under the cursor never buys the wrong thing.
 *
 * <p>Everything shown is a copy and {@link #clicked} never moves an item, so nothing can be taken out of the window.
 */
public final class AuctionMenu extends ChestMenu {
    static final int ROWS = 6, SORT = 8, FIRST = 9;
    static final int PREV = 45, MONEY = 47, SEARCH = 48, MINE = 49, HELP = 51, NEXT = 53;
    static final int ITEM = 22;
    /** Both answers sit on the bottom row, where the list is empty: a double click on a listing can't buy it. */
    static final int YES = 46, NO = 52;

    private static final Item[] TABS = {Items.CHEST, Items.DIAMOND_SWORD, Items.IRON_PICKAXE, Items.DIAMOND_CHESTPLATE,
            Items.ENCHANTED_BOOK, Items.GRASS_BLOCK, Items.GOLDEN_APPLE, Items.LAPIS_LAZULI};

    private final SimpleContainer box;
    private final ServerPlayer viewer;
    private AuctionRules.Category category = AuctionRules.Category.ALL;
    private AuctionRules.Sort sort = AuctionRules.Sort.NEWEST;
    private String search;
    private boolean mine;
    private int page;
    /** The listing being confirmed, or 0. */
    private int confirming;
    /** Listing ids on the page, by position. */
    private final List<Integer> shown = new ArrayList<>();
    private int drawn;

    AuctionMenu(int id, Inventory inv, ServerPlayer viewer, String search, boolean mine) {
        this(id, inv, new SimpleContainer(ROWS * 9), viewer, search, mine);
    }

    private AuctionMenu(int id, Inventory inv, SimpleContainer box, ServerPlayer viewer, String search, boolean mine) {
        super(MenuType.GENERIC_9x6, id, inv, box, ROWS);
        this.box = box;
        this.viewer = viewer;
        this.search = search.length() > 40 ? search.substring(0, 40) : search;
        this.mine = mine;
        draw();
    }

    // ---- clicks ----

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        // The client has already guessed an ordinary chest click. Slots are put right by the usual sync after this,
        // but swapping to the off hand isn't a slot of this window, so send that again.
        if (type == ClickType.SWAP && button == Inventory.SLOT_OFFHAND) viewer.inventoryMenu.sendAllDataToRemote();
        if (type != ClickType.PICKUP || slot < 0 || slot >= ROWS * 9 || button < 0 || button > 1) return;
        if (!box.getItem(slot).isEmpty() && press(slot, button == 1)) {
            viewer.playNotifySound(SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.MASTER, .3f, 1);
            draw();
        }
    }

    private boolean press(int slot, boolean right) {
        if (confirming != 0) {
            if (slot == YES) AuctionHouse.buy(viewer, confirming);
            else if (slot != NO) return false;
            confirming = 0;
            return true;
        }
        if (slot >= FIRST && slot < FIRST + AuctionRules.PAGE) {
            int at = slot - FIRST;
            if (at >= shown.size()) return false;
            int id = shown.get(at);
            var l = AuctionData.get(viewer.server).get(id);
            if (mine || l != null && l.seller().equals(viewer.getUUID())) AuctionHouse.takeBack(viewer, id);
            else confirming = id;
            return true;
        }
        switch (slot) {
            case SORT -> {
                sort = sort.step(right ? -1 : 1);
                page = 0;
            }
            case PREV -> page--;
            case NEXT -> page++;
            case SEARCH -> {
                search = "";
                page = 0;
            }
            case MINE -> {
                mine = !mine;
                page = 0;
            }
            default -> {
                if (slot >= TABS.length) return false;
                category = AuctionRules.Category.values()[slot];
                page = 0;
            }
        }
        return true;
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

    /** Another player's sale or purchase shows up at once in every open window. */
    @Override
    public void broadcastChanges() {
        if (drawn != AuctionData.get(viewer.server).version()) draw();
        super.broadcastChanges();
    }

    // ---- drawing ----

    private void draw() {
        AuctionData data = AuctionData.get(viewer.server);
        long now = System.currentTimeMillis();
        drawn = data.version();
        box.clearContent();
        shown.clear();
        if (confirming != 0) {
            var l = data.get(confirming);
            if (l != null && !l.expired(now)) {
                drawConfirm(l, now);
                return;
            }
            confirming = 0;
        }
        var all = mine ? data.of(viewer.getUUID()) : data.browse(category, sort, search, now);
        page = AuctionRules.clampPage(page, all.size());
        int at = FIRST;
        for (var l : AuctionRules.page(all, page)) {
            shown.add(l.id());
            box.setItem(at++, listed(l, now));
        }
        if (all.isEmpty()) box.setItem(FIRST + 13, button(Items.PAPER, mine ? "You have nothing listed" : "Nothing for sale here",
                mine || search.isEmpty() ? "Hold an item and type /ah sell <price>." : "Nothing matches \"" + search + "\"."));
        if (!mine) {
            for (var c : AuctionRules.Category.values()) {
                var tab = button(TABS[c.ordinal()], c.label, c == category ? "Showing these" : "Click to show only these");
                if (c == category) tab.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                box.setItem(c.ordinal(), tab);
            }
            List<Component> lines = new ArrayList<>();
            for (var s : AuctionRules.Sort.values())
                lines.add(plain((s == sort ? "> " : "  ") + s.label, s == sort ? ChatFormatting.GREEN : ChatFormatting.GRAY));
            lines.add(plain("Click for the next, right-click to go back", ChatFormatting.DARK_GRAY));
            box.setItem(SORT, icon(Items.HOPPER, "Sort by", lines));
            box.setItem(SEARCH, search.isEmpty() ? button(Items.SPYGLASS, "Search", "Type /ah search <text>.")
                    : button(Items.SPYGLASS, "Search: " + search, "Click to clear."));
        }
        int pages = AuctionRules.pages(all.size());
        if (page > 0) box.setItem(PREV, button(Items.ARROW, "Previous page", "Page " + (page + 1) + " of " + pages));
        if (page < pages - 1) box.setItem(NEXT, button(Items.ARROW, "Next page", "Page " + (page + 1) + " of " + pages));
        box.setItem(MONEY, money());
        box.setItem(MINE, mine ? button(Items.CHEST, "Back to the auction house", "See what everyone is selling.")
                : button(Items.ENDER_CHEST, "My listings", data.of(viewer.getUUID()).size() + " of " + AuctionHouse.maxListings(viewer)
                        + " in use", "Click to see them or take one back."));
        box.setItem(HELP, button(Items.BOOK, "How to sell", "Hold an item and type /ah sell <price>.",
                "The price is for the whole stack.", "/ah sell <price> <count> sells part of it."));
    }

    private void drawConfirm(AuctionData.Listing l, long now) {
        box.setItem(4, button(Items.PAPER, "Buy this?", "It costs " + LandRules.jewels(l.price()) + "."));
        box.setItem(ITEM, listed(l, now));
        boolean enough = Jewels.balance(viewer.server, viewer.getUUID()) >= l.price();
        box.setItem(YES, button(enough ? Items.LIME_CONCRETE : Items.GRAY_CONCRETE,
                enough ? "Buy for " + LandRules.jewels(l.price()) : "You can't afford this", "From " + l.sellerName()));
        box.setItem(NO, button(Items.RED_CONCRETE, "Cancel", "Back to the listings"));
        box.setItem(MINE, money());
    }

    private ItemStack money() {
        return button(Items.GOLD_INGOT, "Your Jewels: " + LandRules.jewels(Jewels.balance(viewer.server, viewer.getUUID())),
                Jewels.usingJewelEconomy() ? "Bank and purse together" : "In your wallet");
    }

    /** The item for sale, with its price, seller and time left under its own tooltip. */
    private ItemStack listed(AuctionData.Listing l, long now) {
        ItemStack s = l.stack().copy();
        List<Component> lines = new ArrayList<>(s.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
        // a lore longer than vanilla allows would throw; ours needs up to seven lines
        while (lines.size() > ItemLore.MAX_LINES - 7) lines.removeLast();
        lines.add(Component.empty());
        lines.add(plain("Price: " + LandRules.jewels(l.price()), ChatFormatting.GOLD));
        if (l.count() > 1) lines.add(plain(String.format(java.util.Locale.ROOT, "%,.1f J each", (double) l.price() / l.count()),
                ChatFormatting.GRAY));
        lines.add(plain("Seller: " + l.sellerName(), ChatFormatting.GRAY));
        boolean own = l.seller().equals(viewer.getUUID());
        lines.add(l.expired(now) ? plain("Ended without a buyer", ChatFormatting.RED)
                : plain("Ends in " + AuctionRules.timeLeft(l.expiresAt() - now), ChatFormatting.GRAY));
        if (viewer.hasPermissions(2)) lines.add(plain("Staff: /ah remove " + l.id(), ChatFormatting.DARK_GRAY));
        if (confirming == 0) lines.add(plain(own ? "Click to take it back" : "Click to buy", ChatFormatting.YELLOW));
        s.set(DataComponents.LORE, new ItemLore(lines));
        return s;
    }

    private static ItemStack button(Item item, String title, String... lines) {
        List<Component> lore = new ArrayList<>();
        for (String line : lines) lore.add(plain(line, ChatFormatting.GRAY));
        return icon(item, title, lore);
    }

    private static ItemStack icon(Item item, String title, List<Component> lore) {
        ItemStack s = new ItemStack(item);
        s.set(DataComponents.CUSTOM_NAME, plain(title, ChatFormatting.YELLOW));
        s.set(DataComponents.LORE, new ItemLore(lore));
        s.set(DataComponents.HIDE_ADDITIONAL_TOOLTIP, net.minecraft.util.Unit.INSTANCE);
        s.set(DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY.withTooltip(false));
        return s;
    }

    private static MutableComponent plain(String text, ChatFormatting colour) {
        return Component.literal(text).withStyle(s -> s.withColor(colour).withItalic(false));
    }
}
