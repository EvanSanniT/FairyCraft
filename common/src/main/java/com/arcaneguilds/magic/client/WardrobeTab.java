package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.magic.cosmetic.Wardrobe.Category;
import com.arcaneguilds.magic.cosmetic.Wardrobe.Entry;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Objects;

/**
 * Step 4.13 (Part 1): Renders the Wardrobe tab inside the K menu ({@link PlayerMenuScreen}).
 * Organizes Guild Marks (7 placements, 4 motifs, 8 inks), 12 Capes, 12 Outfits,
 * 8 Aura Colours, and 6 Spell Trail Tints, with hover tooltips showing exact unlock sources.
 */
final class WardrobeTab {
    private WardrobeTab() {}

    interface ClickSink {
        void add(int x, int y, int w, int h, Runnable action);
    }

    private static final int INK = PlayerMenuScreen.INK;
    private static final int MUTED = PlayerMenuScreen.MUTED;
    private static final int FRAME = PlayerMenuScreen.FRAME;
    private static final int STRIP = PlayerMenuScreen.STRIP;
    private static final int ROW = PlayerMenuScreen.ROW;

    enum Section {
        ALL("All"),
        MARK("Guild Mark"),
        CAPES("Capes"),
        OUTFITS("Outfits"),
        TINTS("Auras & Tints");

        final String label;

        Section(String label) {
            this.label = label;
        }
    }

    static Section section = Section.ALL;
    static int scroll;
    static int maxScroll;

    static Component draw(GuiGraphics g, Font font, int x0, int top, int x1, int bottom,
                          int mx, int my, int accent, int prestige, ClickSink clicks) {
        int room = x1 - x0 - 16;
        int left = x0 + 8;
        int subY = top + 3;

        // Sub-filter strip
        int bx = left;
        for (Section s : Section.values()) {
            int bw = Math.min(92, font.width(s.label) + 12);
            if (bx + bw > x1 - 6) break;
            boolean sel = s == section;
            boolean hov = inside(mx, my, bx, subY, bw, 14);
            g.fill(bx, subY, bx + bw, subY + 14, FRAME);
            g.fill(bx + 1, subY + 1, bx + bw - 1, subY + 13, sel ? accent : hov ? 0xffffebbc : STRIP);
            g.drawString(font, s.label, bx + (bw - font.width(s.label)) / 2, subY + 3, sel ? 0xffffffff : INK, false);
            clicks.add(bx, subY, bw, 14, () -> {
                section = s;
                scroll = 0;
            });
            bx += bw + 4;
        }

        // Subtitle on right if room permits
        String sub = "Zero stats · earned in-world";
        if (bx + font.width(sub) + 6 < x1 - 8) {
            g.drawString(font, sub, x1 - 8 - font.width(sub), subY + 3, MUTED, false);
        }

        int listTop = subY + 18;
        int listBottom = bottom - 3;
        Wardrobe.Look look = WardrobeClient.localLook();
        Component[] tip = {null};

        // Pass 1: measure total height for smooth scroll
        int contentHeight = measureContent(section, room);
        int viewHeight = Math.max(16, listBottom - listTop);
        maxScroll = Math.max(0, contentHeight - viewHeight);
        scroll = Math.clamp(scroll, 0, maxScroll);

        g.enableScissor(left - 2, listTop, x1 - 6, listBottom);
        int[] cy = {listTop - scroll};

        if (section == Section.ALL || section == Section.MARK) {
            drawCategoryHeader(g, font, left, cy, room, "Guild Mark · Spot", accent, null, clicks);
            drawTileGrid(g, font, left, cy, room, listTop, listBottom, mx, my, accent, prestige,
                    Wardrobe.byCategory(Category.MARK_SPOT), look.markSpot(), tip, clicks);

            drawCategoryHeader(g, font, left, cy, room, "Guild Mark · Crest", accent, null, clicks);
            drawTileGrid(g, font, left, cy, room, listTop, listBottom, mx, my, accent, prestige,
                    Wardrobe.byCategory(Category.MARK_MOTIF), look.markMotif(), tip, clicks);

            drawCategoryHeader(g, font, left, cy, room, "Guild Mark · Ink", accent, null, clicks);
            drawTileGrid(g, font, left, cy, room, listTop, listBottom, mx, my, accent, prestige,
                    Wardrobe.byCategory(Category.MARK_COLOUR), look.markColour(), tip, clicks);
        }

        if (section == Section.ALL || section == Section.CAPES) {
            Runnable clearCape = look.cape().isEmpty() ? null : () -> WardrobeClient.equip("clear:cape");
            drawCategoryHeader(g, font, left, cy, room, "Capes", accent, clearCape, clicks);
            drawTileGrid(g, font, left, cy, room, listTop, listBottom, mx, my, accent, prestige,
                    Wardrobe.byCategory(Category.CAPE), look.cape(), tip, clicks);
        }

        if (section == Section.ALL || section == Section.OUTFITS) {
            Runnable clearOutfit = look.outfit().isEmpty() ? null : () -> WardrobeClient.equip("clear:outfit");
            drawCategoryHeader(g, font, left, cy, room, "Outfits", accent, clearOutfit, clicks);
            drawTileGrid(g, font, left, cy, room, listTop, listBottom, mx, my, accent, prestige,
                    Wardrobe.byCategory(Category.OUTFIT), look.outfit(), tip, clicks);
            Runnable clearAccessory = look.accessory().isEmpty() ? null : () -> WardrobeClient.equip("clear:accessory");
            drawCategoryHeader(g, font, left, cy, room, "Accessories", accent, clearAccessory, clicks);
            drawTileGrid(g, font, left, cy, room, listTop, listBottom, mx, my, accent, prestige,
                    Wardrobe.byCategory(Category.ACCESSORY), look.accessory(), tip, clicks);
        }

        if (section == Section.ALL || section == Section.TINTS) {
            drawCategoryHeader(g, font, left, cy, room, "Second Origin & Power-Up Aura (8)", accent, null, clicks);
            drawTileGrid(g, font, left, cy, room, listTop, listBottom, mx, my, accent, prestige,
                    Wardrobe.byCategory(Category.AURA_COLOUR), look.auraColour(), tip, clicks);

            drawCategoryHeader(g, font, left, cy, room, "Spell Trail Tint (6)", accent, null, clicks);
            drawTileGrid(g, font, left, cy, room, listTop, listBottom, mx, my, accent, prestige,
                    Wardrobe.byCategory(Category.SPELL_TINT), look.spellTint(), tip, clicks);
        }

        cy[0] += 4;
        if (cy[0] + 10 >= listTop && cy[0] <= listBottom) {
            String note = Component.translatable("wardrobe.arcaneguilds.part2_teaser").getString();
            g.drawString(font, MenuLayout.fit(note, room, font::width), left, cy[0], MUTED, false);
        }
        g.disableScissor();
        return tip[0];
    }

    private static int measureContent(Section sec, int room) {
        int h = 0;
        if (sec == Section.ALL || sec == Section.MARK) {
            h += 16 + gridHeight(Wardrobe.byCategory(Category.MARK_SPOT).size(), room);
            h += 16 + gridHeight(Wardrobe.byCategory(Category.MARK_MOTIF).size(), room);
            h += 16 + gridHeight(Wardrobe.byCategory(Category.MARK_COLOUR).size(), room);
        }
        if (sec == Section.ALL || sec == Section.CAPES) {
            h += 16 + gridHeight(Wardrobe.byCategory(Category.CAPE).size(), room);
        }
        if (sec == Section.ALL || sec == Section.OUTFITS) {
            h += 16 + gridHeight(Wardrobe.byCategory(Category.OUTFIT).size(), room);
            h += 16 + gridHeight(Wardrobe.byCategory(Category.ACCESSORY).size(), room);
        }
        if (sec == Section.ALL || sec == Section.TINTS) {
            h += 16 + gridHeight(Wardrobe.byCategory(Category.AURA_COLOUR).size(), room);
            h += 16 + gridHeight(Wardrobe.byCategory(Category.SPELL_TINT).size(), room);
        }
        return h + 20;
    }

    private static int gridHeight(int count, int room) {
        int cellW = Math.max(88, Math.min(130, room / 3));
        int cols = Math.max(1, (room + 4) / (cellW + 4));
        int rows = (count + cols - 1) / cols;
        return rows * 25 + 6;
    }

    private static void drawCategoryHeader(GuiGraphics g, Font font, int left, int[] cy, int room, String title,
                                           int accent, Runnable clearAction, ClickSink clicks) {
        g.fill(left, cy[0], left + room, cy[0] + 13, STRIP);
        g.fill(left, cy[0], left + 3, cy[0] + 13, accent);
        g.drawString(font, title, left + 7, cy[0] + 3, INK, false);
        if (clearAction != null) {
            String clr = "Clear";
            int cw = font.width(clr) + 8;
            int cx = left + room - cw - 2;
            g.fill(cx, cy[0] + 1, cx + cw, cy[0] + 12, ROW);
            g.drawString(font, clr, cx + 4, cy[0] + 3, MUTED, false);
            clicks.add(cx, cy[0] + 1, cw, 11, clearAction);
        }
        cy[0] += 16;
    }

    private static void drawTileGrid(GuiGraphics g, Font font, int left, int[] cy, int room,
                                     int clipTop, int clipBot, int mx, int my, int accent, int prestige,
                                     List<Entry> entries, String equippedId, Component[] tip, ClickSink clicks) {
        int cellW = Math.max(88, Math.min(130, room / 3));
        int cols = Math.max(1, (room + 4) / (cellW + 4));
        int actualW = (room - (cols - 1) * 4) / cols;
        int rowH = 22;

        for (int i = 0; i < entries.size(); i++) {
            int col = i % cols;
            int row = i / cols;
            int sx = left + col * (actualW + 4);
            int sy = cy[0] + row * (rowH + 3);
            if (sy + rowH < clipTop || sy > clipBot) continue;

            Entry e = entries.get(i);
            boolean unlocked = WardrobeClient.hasUnlocked(e.id()) && prestige >= e.minPrestige();
            boolean equipped = Objects.equals(e.id(), equippedId);
            boolean hover = mx >= sx && mx < sx + actualW && my >= Math.max(clipTop, sy)
                    && my < Math.min(clipBot, sy + rowH);

            g.fill(sx, sy, sx + actualW, sy + rowH, equipped ? accent : FRAME);
            g.fill(sx + 1, sy + 1, sx + actualW - 1, sy + rowH - 1,
                    equipped ? 0xfffce4ac : !unlocked ? 0xffd7c6a4 : hover ? 0xffffebbc : ROW);

            ResourceLocation icon = ArcaneGuilds.id(e.iconTexture());
            g.blit(icon, sx + 3, sy + 3, 16, 16, 0, 0, 24, 24, 24, 24);
            if (!unlocked) g.fill(sx + 3, sy + 3, sx + 19, sy + 19, 0x60403020);

            String label = Component.translatableWithFallback(e.translationKey(), e.title()).getString();
            int textColor = unlocked ? INK : MUTED;
            String fitted = MenuLayout.fit(label, actualW - 24, font::width);
            g.drawString(font, fitted, sx + 22, sy + 7, textColor, false);

            if (hover) {
                String status = equipped ? "Equipped" : unlocked ? "Click to equip"
                        : (e.minPrestige() > prestige ? "Requires Prestige III · " : "Locked · ") + e.sourceHint();
                String effect = Component.translatableWithFallback(e.translationKey() + ".effect", "").getString();
                tip[0] = Component.literal(e.title() + "\n" + (effect.isEmpty() ? "" : effect + "\n") + status);
            }
            if (unlocked) {
                clicks.add(sx, sy, actualW, rowH, () -> WardrobeClient.equip(e.id()));
            }
        }
        int rows = (entries.size() + cols - 1) / cols;
        cy[0] += rows * (rowH + 3) + 6;
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
