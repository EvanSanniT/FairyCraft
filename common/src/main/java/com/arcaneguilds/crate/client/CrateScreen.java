package com.arcaneguilds.crate.client;

import com.arcaneguilds.crate.CrateKind;
import com.arcaneguilds.crate.CrateRegistry;
import com.arcaneguilds.crate.CrateRules;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.client.ClientPayloads;
import com.arcaneguilds.magic.client.MenuLayout;
import com.arcaneguilds.magic.client.PrizeArt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * A crate's prizes with the exact chance of each, how its key is earned, and the button that opens it. The numbers come
 * from the server ({@link com.arcaneguilds.crate.Crates#show}) and are the ones it rolls with.
 */
public final class CrateScreen extends Screen {
    private static final int PAPER = 0xfff4e6c6, STRIPE = 0xffecdab4, INK = 0xff2a1d15, MUTED = 0xff6b4a2e, WOOD_DARK = 0xff54341e, SHADOW = 0x50302010, GREEN = 0xff2f6f2a;
    private static final int HEAD = 24, FOOT = 27, ROW = 22;

    private CompoundTag data;
    private CrateKind kind;
    private int x, y, w, h, top, bottom, scroll, maxScroll;

    private CrateScreen(CompoundTag data) {
        super(Component.translatable("block.arcaneguilds.crate_" + data.getString("crate")));
        this.data = data;
        kind = CrateKind.of(data.getString("crate"));
    }

    public static void receive(CompoundTag t) {
        if (CrateKind.of(t.getString("crate")) != null) Minecraft.getInstance().setScreen(new CrateScreen(t.copy()));
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("crate.arcaneguilds.page." + key, args);
    }

    @Override
    protected void init() {
        w = Math.min(width - 12, 300);
        h = Math.min(height - 12, 244);
        x = (width - w) / 2;
        y = (height - h) / 2;
        top = y + HEAD;
        bottom = y + h - FOOT;
        maxScroll = Math.max(0, page(null, 0, 0, 0) - (bottom - top));
        scroll = Math.clamp(scroll, 0, maxScroll);
        int keys = data.getInt("keys");
        var label = data.getBoolean("shut") ? text("shut") : !data.contains("pos") ? text("at_crate") : keys < 1 ? text("no_key") : text("open");
        boolean here = !data.getBoolean("shut") && data.contains("pos") && keys > 0;
        int many = here ? 52 : 0;
        var open = new Plate(x + w - 114, y + h - 22, 108 - many, 17, label, () -> use(""));
        open.active = here;
        addRenderableWidget(open);
        if (here) {
            var three = new Plate(x + w - 6 - many + 3, y + h - 22, many - 3, 17, text("open_many", CrateRules.MANY), () -> use("|" + CrateRules.MANY));
            three.active = keys >= CrateRules.MANY;
            var tip = text("open_many.tip", CrateRules.MANY, keys);
            three.setTooltip(net.minecraft.client.gui.components.Tooltip.create(tip));
            addRenderableWidget(three);
        }
        addRenderableWidget(new Plate(x + w - 19, y + 4, 15, 15, Component.literal("✕"), this::onClose));
    }

    private void use(String more) {
        onClose();
        ClientPayloads.intent("crate", "open|" + kind.id() + "|" + data.getLong("pos") + more);
    }

    private ListTag prizes() {
        return data.getList("prizes", Tag.TAG_COMPOUND);
    }

    // ---- drawing ----

    /** Drawn with the background: {@code Screen.render} blurs everything that was drawn before it. */
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        super.renderBackground(g, mx, my, partial);
        int dark = shade(kind.colour, .55f), main = 0xff000000 | kind.colour, second = 0xff000000 | kind.second;
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xff16121f);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, second);
        g.fill(x, y, x + w, y + h, dark);
        g.fill(x, y, x + w, y + HEAD - 2, main);
        g.fill(x, y + HEAD - 3, x + w, y + HEAD - 2, dark);
        g.renderItem(new ItemStack(CrateRegistry.ITEMS.get(kind).get()), x + 4, y + 2);
        g.drawString(font, MenuLayout.fit(getTitle().getString(), w - 50, font::width), x + 25, y + 7, 0xffffffff, true);

        g.fill(x + 4, top, x + w - 4, bottom, PAPER);
        g.enableScissor(x + 4, top, x + w - 4, bottom);
        page(g, top - scroll, mx, my);
        g.disableScissor();
        if (maxScroll > 0) {
            int track = bottom - top, knob = Math.max(16, track * track / (track + maxScroll)), ky = top + (track - knob) * scroll / maxScroll;
            g.fill(x + w - 7, top, x + w - 4, bottom, SHADOW);
            g.fill(x + w - 7, ky, x + w - 4, ky + knob, WOOD_DARK);
        }
        foot(g);
    }

    /** What the player has: keys, and fragments on their way to the next one. */
    private void foot(GuiGraphics g) {
        int fy = y + h - 22, keys = data.getInt("keys");
        g.renderItem(new ItemStack(CrateRegistry.KEYS.get(kind).get()), x + 5, fy);
        g.drawString(font, "x" + keys, x + 23, fy + 5, 0xffffffff, true);
        if (!kind.fragments) return;
        int have = data.getInt("fragments"), bx = x + 50;
        g.renderItem(new ItemStack(CrateRegistry.FRAGMENTS.get(kind).get()), bx, fy);
        g.drawString(font, have + "/" + CrateRules.FRAGMENTS, bx + 18, fy + 1, 0xffffffff, true);
        int room = 66, full = Math.min(room, room * have / CrateRules.FRAGMENTS);
        g.fill(bx + 18, fy + 11, bx + 18 + room, fy + 15, 0xff16121f);
        g.fill(bx + 19, fy + 12, bx + 17 + Math.max(1, full), fy + 14, have >= CrateRules.FRAGMENTS ? 0xff8ce070 : 0xff000000 | kind.second);
    }

    /** Everything that scrolls, from {@code py} down. Returns its height; only measures when {@code g} is null. */
    private int page(GuiGraphics g, int py, int mx, int my) {
        int start = py, left = x + 9, room = w - 24;
        py += 5;
        if (data.getBoolean("shut")) return lines(g, text("closed").getString(), left, py, room, MUTED) + 4 - start;
        var list = prizes();
        double sum = 0;
        for (var p : list) sum += ((CompoundTag) p).getDouble("chance");
        if (sum <= 0) py = lines(g, text("complete", Jewels.amount(data.getInt("complete"))).getString(), left, py, room, GREEN) + 4;
        else py = rarities(g, left, py, room);
        for (int i = 0; i < list.size(); i++, py += ROW) if (g != null && py + ROW > top && py < bottom) row(g, list.getCompound(i), i, py);
        py += 5;
        if (data.getInt("complete") > 0 && sum > 0) py = lines(g, text("no_repeats", Jewels.amount(data.getInt("complete"))).getString(), left, py, room, MUTED) + 5;
        py = lines(g, text("earn").getString(), left, py, room, INK) + 1;
        for (int i = 1; i <= kind.earn.size(); i++)
            py = lines(g, "• " + Component.translatable("crate.arcaneguilds.earn." + kind.id() + "." + i).getString(), left, py, room, MUTED);
        if (kind.fragments) py = lines(g, "• " + text("join", CrateRules.FRAGMENTS).getString(), left, py, room, MUTED);
        return py + 5 - start;
    }

    /** The chance of each rarity: a bar in their colours, and the numbers under it. Returns where the rows start. */
    private int rarities(GuiGraphics g, int left, int py, int room) {
        var list = prizes();
        double[] chances = new double[list.size()];
        int[] of = new int[list.size()];
        for (int i = 0; i < of.length; i++) {
            chances[i] = list.getCompound(i).getDouble("chance");
            of[i] = list.getCompound(i).getInt("rarity");
        }
        double[] sums = CrateRules.byRarity(chances, of);
        if (g != null) {
            g.fill(left - 1, py - 1, left + room + 1, py + 8, 0xff16121f);
            double at = 0;
            for (int r = 0; r < sums.length; r++) {
                int from = left + (int) Math.round(at * room / 100), to = left + (int) Math.round((at += sums[r]) * room / 100);
                if (sums[r] > 0) g.fill(from, py, Math.max(to, from + 1), py + 7, PrizeArt.rarity(r).color);
            }
        }
        py += 12;
        int tx = left;
        for (int r = 0; r < sums.length; r++) {
            if (sums[r] <= 0) continue;
            String s = PrizeArt.rarity(r).label + " " + CrateRules.percent(sums[r]);
            int wide = font.width(s) + 17;
            if (tx > left && tx + wide - 8 > left + room) {
                tx = left;
                py += 11;
            }
            if (g != null) {
                g.fill(tx, py + 1, tx + 6, py + 7, 0xff16121f);
                g.fill(tx + 1, py + 2, tx + 5, py + 6, PrizeArt.rarity(r).color);
                g.drawString(font, s, tx + 9, py, INK, false);
            }
            tx += wide;
        }
        return py + 15;
    }

    private int lines(GuiGraphics g, String text, int left, int py, int room, int colour) {
        for (String l : MenuLayout.wrap(text, room, font::width)) {
            if (g != null) g.drawString(font, l, left, py, colour, false);
            py += 10;
        }
        return py;
    }

    private void row(GuiGraphics g, CompoundTag p, int i, int py) {
        int left = x + 6, right = x + w - 9;
        boolean owned = p.getBoolean("owned");
        if (i % 2 == 0) g.fill(left, py, right, py + ROW, STRIPE);
        g.fill(left, py + 1, left + 3, py + ROW - 1, PrizeArt.rarity(p).color);
        PrizeArt.icon(g, p, left + 7, py + 3);
        String chance = CrateRules.percent(p.getDouble("chance"));
        int cw = font.width(chance);
        g.drawString(font, chance, right - 5 - cw, py + 7, owned ? MUTED : INK, false);
        int tx = left + 28, room = right - 12 - cw - tx;
        g.drawString(font, MenuLayout.fit(PrizeArt.name(p).getString(), room, font::width), tx, py + 3, owned ? MUTED : INK, false);
        String below = PrizeArt.rarity(p).label + (owned ? " · " + text("owned").getString() : "");
        g.drawString(font, MenuLayout.fit(below, room, font::width), tx, py + 12, owned ? GREEN : MUTED, false);
    }

    private static int shade(int rgb, float by) {
        return 0xff000000 | (int) ((rgb >> 16 & 255) * by) << 16 | (int) ((rgb >> 8 & 255) * by) << 8 | (int) ((rgb & 255) * by);
    }

    /** The full item, for a prize the mouse rests on. */
    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        if (data.getBoolean("shut") || mx < x + 6 || mx > x + 32 || my < top || my >= bottom) return;
        var list = prizes();
        double sum = 0;
        for (var p : list) sum += ((CompoundTag) p).getDouble("chance");
        int first = top - scroll + 5 + (sum <= 0 ? lines(null, text("complete", Jewels.amount(data.getInt("complete"))).getString(), 0, 0, w - 24, 0) + 4 : rarities(null, 0, 0, w - 24));
        int i = Math.floorDiv(my - first, ROW);
        if (i < 0 || i >= list.size()) return;
        var stack = PrizeArt.stack(list.getCompound(i));
        if (!stack.isEmpty()) g.renderTooltip(font, stack, mx, my);
        else if (list.getCompound(i).contains("look"))
            g.renderTooltip(font, font.split(Component.translatable("cosmetic.arcaneguilds." + list.getCompound(i).getString("look") + ".effect"), 180), mx, my);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.clamp(scroll - (int) Math.signum(sy) * ROW, 0, maxScroll);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN || key == org.lwjgl.glfw.GLFW.GLFW_KEY_UP) {
            scroll = Math.clamp(scroll + (key == org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN ? ROW : -ROW), 0, maxScroll);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static final class Plate extends Button {
        Plate(int x, int y, int w, int h, Component label, Runnable action) {
            super(x, y, w, h, label, b -> action.run(), DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            var font = Minecraft.getInstance().font;
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            g.fill(x, y, x + w, y + h, 0xff16121f);
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, !active ? 0xffb8a888 : isHoveredOrFocused() ? 0xffffebbc : 0xffe8be5c);
            String text = MenuLayout.fit(getMessage().getString(), w - 6, font::width);
            g.drawString(font, text, x + (w - font.width(text)) / 2, y + (h - 8) / 2, active ? INK : MUTED, false);
        }
    }
}
