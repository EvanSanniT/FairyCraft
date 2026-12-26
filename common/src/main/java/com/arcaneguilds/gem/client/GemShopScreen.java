package com.arcaneguilds.gem.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.gem.GemGood;
import com.arcaneguilds.magic.client.ClientPayloads;
import com.arcaneguilds.magic.client.MenuLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code /shop}: what gems buy. Prices and what can be bought come from the server, which checks everything again when
 * something is bought. Every purchase takes two clicks.
 */
public final class GemShopScreen extends Screen {
    private static final int PAPER = 0xfff4e6c6, CARD = 0xffecdab4, INK = 0xff2a1d15, MUTED = 0xff6b4a2e, GREEN = 0xff2f6f2a,
            FRAME = 0xff16121f, NIGHT = 0xff1d3a5c, SKY = 0xff2f6d94, EDGE = 0xff7fd8f0, GOLD = 0xffe8be5c, GOLD_HOVER = 0xffffebbc, OFF = 0xffb8a888, SURE = 0xff8fd18a;
    private static final int HEAD = 24, FOOT = 24, ROW = 40, TITLE = 16;
    private static final ResourceLocation GEM = ArcaneGuilds.id("textures/gui/gem.png");
    private static final List<String> SECTIONS = List.of("everyone", "pets", "you", "guild");
    /** Kept while the server sends the page again after a purchase. */
    private static int scroll;

    private record Click(int x, int y, int w, int h, Runnable act) {}

    private final CompoundTag data;
    private final List<Click> clicks = new ArrayList<>();
    private int x, y, w, h, top, bottom, maxScroll;
    /** The good whose button was pressed once, and when. */
    private String sure = "";
    private long sureAt;
    private Component tip;

    private GemShopScreen(CompoundTag data) {
        super(text("title"));
        this.data = data;
    }

    public static void receive(CompoundTag t) {
        var mc = Minecraft.getInstance();
        if (!(mc.screen instanceof GemShopScreen)) scroll = 0;
        mc.setScreen(new GemShopScreen(t.copy()));
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gem.arcaneguilds.page." + key, args);
    }

    @Override
    protected void init() {
        w = Math.min(width - 12, 330);
        h = Math.min(height - 12, 250);
        x = (width - w) / 2;
        y = (height - h) / 2;
        top = y + HEAD;
        bottom = y + h - FOOT;
        maxScroll = Math.max(0, page(null, 0, 0, 0) - (bottom - top));
        scroll = Math.clamp(scroll, 0, maxScroll);
    }

    private ListTag goods() {
        return data.getList("goods", Tag.TAG_COMPOUND);
    }

    private long gems() {
        return data.getLong("gems");
    }

    private static String number(long n) {
        return String.format(java.util.Locale.ROOT, "%,d", n);
    }

    /** For the picture bench: scrolls to a card and presses its button. */
    public void press(String good) {
        int py = 0;
        for (String section : SECTIONS) {
            py += TITLE;
            for (Tag t : goods()) {
                var g = GemGood.of(((CompoundTag) t).getString("id"));
                if (g == null || !g.section().equals(section)) continue;
                if (g.id().equals(good)) {
                    scroll = Math.clamp(py - 40, 0, maxScroll);
                    mouseScrolled(0, 0, 0, 0);
                    if (sure.equals(good)) ClientPayloads.intent("gems", "buy|" + good + "|" + gems());
                    sure = good;
                    sureAt = System.currentTimeMillis();
                    return;
                }
                py += ROW;
            }
        }
    }

    /** Drawn with the background: {@code Screen.render} blurs everything that was drawn before it. */
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        super.renderBackground(g, mx, my, partial);
        clicks.clear();
        tip = null;
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, FRAME);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, EDGE);
        g.fill(x, y, x + w, y + h, NIGHT);
        g.fill(x, y, x + w, y + HEAD - 2, SKY);
        g.drawString(font, getTitle(), x + 8, y + 7, 0xffffffff, true);
        button(g, x + w - 19, y + 4, 15, 15, Component.literal("✕"), GOLD, mx, my, true, this::onClose);
        String have = number(gems());
        int plate = font.width(have) + 22, px = x + w - 24 - plate;
        g.fill(px, y + 4, px + plate, y + 19, FRAME);
        g.fill(px + 1, y + 5, px + plate - 1, y + 18, PAPER);
        g.blit(GEM, px + 4, y + 6, 11, 11, 0, 0, 16, 16, 16, 16);
        g.drawString(font, have, px + 17, y + 8, gems() < 0 ? 0xff9c2b2b : INK, false);

        g.fill(x + 4, top, x + w - 4, bottom, PAPER);
        g.enableScissor(x + 4, top, x + w - 4, bottom);
        page(g, top - scroll, mx, my);
        g.disableScissor();
        if (maxScroll > 0) {
            int track = bottom - top, knob = Math.max(16, track * track / (track + maxScroll)), ky = top + (track - knob) * scroll / maxScroll;
            g.fill(x + w - 7, top, x + w - 4, bottom, 0x50302010);
            g.fill(x + w - 7, ky, x + w - 4, ky + knob, 0xff54341e);
        }
        String store = data.getString("store");
        int room = w - 16;
        if (!store.isEmpty()) {
            room -= 92;
            button(g, x + w - 92, bottom + 4, 86, 16, text("get"), GOLD, mx, my, true, () -> ConfirmLinkScreen.confirmLinkNow(this, store, false));
        }
        g.drawString(font, MenuLayout.fit(text("foot").getString(), room, font::width), x + 8, bottom + 8, 0xffcfe6f2, false);
    }

    /** Everything that scrolls. Returns its height; only measures when {@code g} is null. */
    private int page(GuiGraphics g, int py, int mx, int my) {
        int start = py, left = x + 9, right = x + w - 11;
        for (String section : SECTIONS) {
            if (g != null) g.drawString(font, text("section." + section), left, py + 5, MUTED, false);
            py += TITLE;
            for (Tag t : goods()) {
                var good = GemGood.of(((CompoundTag) t).getString("id"));
                if (good == null || !good.section().equals(section)) continue;
                if (g != null && py + ROW > top && py < bottom) row(g, good, (CompoundTag) t, left, right, py, mx, my);
                py += ROW;
            }
        }
        return py + 4 - start;
    }

    private void row(GuiGraphics g, GemGood good, CompoundTag t, int left, int right, int py, int mx, int my) {
        g.fill(left, py, right, py + ROW - 3, CARD);
        icon(g, good, left + 4, py + 6);
        boolean owned = t.getBoolean("owned"), poor = gems() < good.price;
        Component no = t.contains("no") ? Component.Serializer.fromJson(t.getString("no"), Minecraft.getInstance().level.registryAccess()) : null;
        int bw = 74, bx = right - bw - 4, tx = left + 33, room = bx - 6 - tx;
        String name = Component.translatable(good.key()).getString() + (t.contains("most") ? " (" + t.getInt("have") + "/" + t.getInt("most") + ")" : "");
        g.drawString(font, MenuLayout.fit(name, room, font::width), tx, py + 4, INK, false);
        String about = Component.translatable(good.key() + ".about").getString();
        var lines = MenuLayout.wrap(about, room, font::width);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            String line = i == 1 && lines.size() > 2 ? MenuLayout.fit(String.join(" ", lines.subList(1, lines.size())), room, font::width) : lines.get(i);
            g.drawString(font, line, tx, py + 15 + i * 10, MUTED, false);
        }

        boolean asked = sure.equals(good.id()) && System.currentTimeMillis() - sureAt < 4000;
        boolean lost = t.getBoolean("lost");
        Component label = lost ? text("again") : owned ? text("owned") : asked ? text("sure") : Component.literal(number(good.price));
        boolean can = lost || !owned && no == null && !poor;
        boolean inside = my >= top && my < bottom;
        button(g, bx, py + 10, bw, 17, label, asked ? SURE : GOLD, mx, inside ? my : -1, can, () -> {
            if (lost) ClientPayloads.intent("gems", "lacrima");
            else if (!asked) {
                sure = good.id();
                sureAt = System.currentTimeMillis();
            } else {
                sure = "";
                ClientPayloads.intent("gems", "buy|" + good.id() + "|" + gems());
            }
        });
        if (!owned && !asked) g.blit(GEM, bx + 5, py + 13, 11, 11, 0, 0, 16, 16, 16, 16);
        if (inside && mx >= left && mx < right && my >= py && my < py + ROW - 3) {
            var out = Component.literal(name + "\n").append(Component.translatable(good.key() + ".about").withStyle(net.minecraft.ChatFormatting.GRAY));
            if (lost) out.append("\n").append(text("again.about"));
            else if (!owned && no != null) out.append("\n").append(no.copy().withStyle(net.minecraft.ChatFormatting.RED));
            else if (!owned && poor) out.append("\n").append(text("more", number(good.price - gems())).copy().withStyle(net.minecraft.ChatFormatting.RED));
            tip = out;
        }
    }

    private static void icon(GuiGraphics g, GemGood good, int ix, int iy) {
        if (good.pet != null) {
            g.blit(ArcaneGuilds.id("textures/gui/pet/" + good.pet.id() + ".png"), ix, iy, 24, 24, 0, 0, 48, 48, 48, 48);
            return;
        }
        var stack = new ItemStack(switch (good) {
            case FESTIVAL -> Items.FIREWORK_ROCKET;
            case HOME -> Items.RED_BED;
            case WELCOME -> Items.OAK_SIGN;
            case MUSIC -> Items.JUKEBOX;
            default -> ModRegistry.WAYFARERS_LACRIMA.get();
        });
        g.renderItem(stack, ix + 4, iy + 4);
    }

    private void button(GuiGraphics g, int bx, int by, int bw, int bh, Component label, int colour, int mx, int my, boolean on, Runnable act) {
        boolean hover = on && mx >= bx && mx < bx + bw && my >= by && my < by + bh;
        g.fill(bx, by, bx + bw, by + bh, FRAME);
        g.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, !on ? OFF : hover ? GOLD_HOVER : colour);
        String text = MenuLayout.fit(label.getString(), bw - 6, font::width);
        g.drawString(font, text, bx + (bw - font.width(text)) / 2, by + (bh - 8) / 2, on ? INK : MUTED, false);
        if (on) clicks.add(new Click(bx, by, bw, bh, act));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        if (tip != null) g.renderTooltip(font, font.split(tip, 190), mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        for (var c : List.copyOf(clicks)) {
            if (mx < c.x || mx >= c.x + c.w || my < c.y || my >= c.y + c.h) continue;
            // a card's button that is scrolled half out of the page only counts where it shows
            if (c.y >= top - 40 && c.y < bottom && c.h == 17 && (my < top || my >= bottom)) continue;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            c.act.run();
            return true;
        }
        return super.mouseClicked(mx, my, button);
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
}
