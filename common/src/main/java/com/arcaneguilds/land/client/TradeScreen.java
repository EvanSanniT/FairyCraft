package com.arcaneguilds.land.client;

import com.arcaneguilds.land.LandRules;
import com.arcaneguilds.land.TradeMenu;
import com.arcaneguilds.land.TradeShops;
import com.arcaneguilds.magic.client.ClientPayloads;
import com.arcaneguilds.magic.client.ItemPictures;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A shopkeeper's trades in the villager window: the list on the left, the picked trade and its item on the right, the
 * bag below. It is drawn from the game's own villager art, stretched a little so a price in the millions fits.
 */
public final class TradeScreen extends AbstractContainerScreen<TradeMenu> {
    private static final ResourceLocation WINDOW = ResourceLocation.withDefaultNamespace("textures/gui/container/villager.png");
    private static final ResourceLocation ARROW = ResourceLocation.withDefaultNamespace("container/villager/trade_arrow");
    private static final ResourceLocation NO_ARROW = ResourceLocation.withDefaultNamespace("container/villager/trade_arrow_out_of_stock");
    private static final ResourceLocation SCROLLER = ResourceLocation.withDefaultNamespace("container/villager/scroller");
    private static final ResourceLocation NO_SCROLLER = ResourceLocation.withDefaultNamespace("container/villager/scroller_disabled");
    private static final ResourceLocation BUTTON = ResourceLocation.withDefaultNamespace("widget/button");
    private static final ResourceLocation BUTTON_LIT = ResourceLocation.withDefaultNamespace("widget/button_highlighted");

    private static final int ROWS = 7, ROW_H = 20, EXTRA = TradeMenu.EXTRA, ROW_W = 88 + EXTRA, TOP = 18, TRACK = 139, THUMB = 27;
    /** More trades than this get a search box. */
    private static final int SEARCH_FROM = 20;
    private static final int INK = 0x404040, RED = 0xA02020, PANEL = 0xFFC6C6C6;

    /** The trades the search leaves, as places in the menu's list. */
    private final List<Integer> rows = new ArrayList<>();
    private EditBox search;
    private int scroll, chosen = -1;
    private boolean dragging;

    public TradeScreen(TradeMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 276 + EXTRA;
        inventoryLabelX = 107 + EXTRA;
        filter("");
    }

    @Override
    protected void init() {
        super.init();
        if (menu.offers().size() < SEARCH_FROM) return;
        String was = search == null ? "" : search.getValue();
        search = new EditBox(font, leftPos + 8, topPos + 6, ROW_W, 10, Component.literal("Search"));
        search.setBordered(false);
        search.setMaxLength(40);
        search.setHint(Component.literal("Search...").withStyle(ChatFormatting.GRAY));
        search.setValue(was);
        search.setResponder(this::filter);
        addRenderableWidget(search);
    }

    private void filter(String text) {
        rows.clear();
        String want = text.toLowerCase(Locale.ROOT).trim();
        for (int i = 0; i < menu.offers().size(); i++)
            if (want.isEmpty() || menu.offers().get(i).stack().getHoverName().getString().toLowerCase(Locale.ROOT).contains(want)) rows.add(i);
        scroll = 0;
    }

    private int most() {
        return Math.max(0, rows.size() - ROWS);
    }

    /** Whether this Arsenal item is already the player's. */
    private static boolean owned(TradeShops.Offer o) {
        return !o.entry().isEmpty() && ClientPayloads.ownsItem(o.entry());
    }

    private boolean can(TradeShops.Offer o) {
        return menu.balance() >= o.price() && !owned(o);
    }

    // ---- drawing ----

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        g.blit(WINDOW, x, y, 0, 0, 60, imageHeight, 512, 256);
        // one plain column of the list panel, repeated: this is where the window gets its extra width
        for (int i = 0; i < EXTRA; i++) g.blit(WINDOW, x + 60 + i, y, 60, 0, 1, imageHeight, 512, 256);
        g.blit(WINDOW, x + 60 + EXTRA, y, 60, 0, 216, imageHeight, 512, 256);
        // a price needs no slots to put items in
        g.fill(x + 134 + EXTRA, y + 35, x + 182 + EXTRA, y + 56, PANEL);
        if (search != null) g.fill(x + 5, y + 4, x + 5 + ROW_W, y + 16, 0xFF202020);

        var pick = chosen < 0 ? null : menu.offers().get(chosen);
        if (pick != null) {
            String cost = LandRules.jewels(pick.price());
            int right = x + 182 + EXTRA, left = right - font.width(cost);
            boolean enough = menu.balance() >= pick.price();
            g.drawString(font, cost, left, y + 41, enough ? INK : RED, false);
            g.renderItem(new ItemStack(Items.GOLD_NUGGET), left - 18, y + 37);
            if (!can(pick)) g.blitSprite(ResourceLocation.withDefaultNamespace("container/villager/out_of_stock"), x + 182 + EXTRA, y + 35, 0, 28, 21);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        if (search == null) g.drawString(font, "Trades", 5 + ROW_W / 2 - font.width("Trades") / 2, 6, INK, false);
        int mid = 104 + EXTRA + 84;
        String who = title.getString();     // without the name tag's own colour, which can be too pale to read here
        g.drawString(font, who, mid - font.width(who) / 2, 6, INK, false);
        var pick = chosen < 0 ? null : menu.offers().get(chosen);
        String line = pick == null ? "Pick a trade" : owned(pick) ? "Already in your Arsenal" : pick.stack().getHoverName().getString();
        line = font.plainSubstrByWidth(line, 160);
        g.drawString(font, line, mid - font.width(line) / 2, 21, INK, false);
        String have = "You have " + LandRules.jewels(menu.balance());
        g.drawString(font, have, inventoryLabelX, 60, INK, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, INK, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        int x = leftPos + 5, hovered = rowAt(mx, my);
        for (int i = 0; i < ROWS && scroll + i < rows.size(); i++) {
            int index = rows.get(scroll + i), y = topPos + TOP + i * ROW_H;
            var o = menu.offers().get(index);
            g.blitSprite(hovered == index || chosen == index ? BUTTON_LIT : BUTTON, x, y, ROW_W, ROW_H);
            g.renderItem(new ItemStack(Items.GOLD_NUGGET), x + 2, y + 2);
            boolean can = can(o);
            g.drawString(font, owned(o) ? "Yours" : LandRules.jewels(o.price()), x + 19, y + 6, can ? 0xFFFFFF : owned(o) ? 0xB0FFB0 : 0xFF9090);
            g.blitSprite(can ? ARROW : NO_ARROW, x + ROW_W - 31, y + 6, 10, 9);
            item(g, o, x + ROW_W - 19, y + 2);
        }
        int track = leftPos + 94 + EXTRA, max = most();
        int at = max == 0 ? 0 : Math.round((TRACK - THUMB) * (scroll / (float) max));
        g.blitSprite(max == 0 ? NO_SCROLLER : SCROLLER, track, topPos + TOP + at, 6, THUMB);

        if (hovered >= 0) {
            var o = menu.offers().get(hovered);
            var lines = new ArrayList<>(getTooltipFromContainerItem(o.stack()));
            lines.add(Component.empty());
            lines.add(Component.literal("Price: " + LandRules.jewels(o.price())).withStyle(ChatFormatting.GOLD));
            if (owned(o)) lines.add(Component.literal("Already in your Arsenal").withStyle(ChatFormatting.GREEN));
            else if (menu.balance() < o.price()) lines.add(Component.literal("You need " + LandRules.jewels(o.price() - menu.balance()) + " more")
                    .withStyle(ChatFormatting.RED));
            g.renderTooltip(font, lines, o.stack().getTooltipImage(), mx, my);
        } else renderTooltip(g, mx, my);
    }

    /** The result slot shows an Arsenal item's own picture too. */
    @Override
    protected void renderSlot(GuiGraphics g, net.minecraft.world.inventory.Slot slot) {
        if (slot.index == TradeMenu.RESULT && chosen >= 0 && !menu.offers().get(chosen).entry().isEmpty())
            item(g, menu.offers().get(chosen), slot.x, slot.y);
        else super.renderSlot(g, slot);
    }

    private void item(GuiGraphics g, TradeShops.Offer o, int x, int y) {
        var picture = o.entry().isEmpty() ? null : ItemPictures.of(o.entry());
        if (picture != null) g.blit(picture, x, y, 16, 16, 0, 0, 24, 24, 24, 24);
        else {
            g.renderItem(o.stack(), x, y);
            g.renderItemDecorations(font, o.stack(), x, y);
        }
    }

    // ---- mouse and keys ----

    /** The trade under the mouse, or -1. */
    private int rowAt(double mx, double my) {
        double x = mx - leftPos - 5, y = my - topPos - TOP;
        if (x < 0 || x >= ROW_W || y < 0 || y >= ROWS * ROW_H) return -1;
        int at = scroll + (int) (y / ROW_H);
        return at < rows.size() ? rows.get(at) : -1;
    }

    private boolean onTrack(double mx, double my) {
        return mx >= leftPos + 93 + EXTRA && mx < leftPos + 101 + EXTRA && my >= topPos + TOP && my < topPos + TOP + TRACK;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int row = rowAt(mx, my);
        if (row >= 0 && button == 0) {
            chosen = row;
            menu.clickMenuButton(minecraft.player, row);
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, row);
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            return true;
        }
        if (onTrack(mx, my) && most() > 0) {
            dragging = true;
            return mouseDragged(mx, my, button, 0, 0);
        }
        if (search != null && !search.isMouseOver(mx, my)) search.setFocused(false);
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!dragging) return super.mouseDragged(mx, my, button, dx, dy);
        double at = (my - topPos - TOP - THUMB / 2.0) / (TRACK - THUMB);
        scroll = Mth.clamp((int) Math.round(at * most()), 0, most());
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Mth.clamp(scroll - (int) Math.signum(sy), 0, most());
        return true;
    }

    /** Typing in the search box must not close the window or throw items. */
    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (search != null && search.isFocused() && key != com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE)
            return search.keyPressed(key, scan, mods) || true;
        return super.keyPressed(key, scan, mods);
    }
}
