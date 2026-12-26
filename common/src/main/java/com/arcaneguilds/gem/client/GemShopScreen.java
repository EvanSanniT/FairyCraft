package com.arcaneguilds.gem.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.gem.GemGood;
import com.arcaneguilds.magic.client.ClientPayloads;
import com.arcaneguilds.magic.client.GemHud;
import com.arcaneguilds.magic.client.LedgerEffects;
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
            FRAME = 0xff16121f, NIGHT = 0xff1d3a5c, GOLD = 0xffe8be5c, GOLD_HOVER = 0xffffebbc, OFF = 0xffb8a888, SURE = 0xff8fd18a,
            BRASS = 0xffe0ac46, BRASS_LIGHT = 0xffffe39a, BRASS_DARK = 0xff8a5a24;
    private static final int FOOT = 24, ROW = 42, TITLE = 47;
    private static final ResourceLocation GEM = ArcaneGuilds.id("textures/gui/gem.png");
    private static final ResourceLocation HEADER = ArcaneGuilds.id("textures/gui/gem_shop/header.png");
    private static final List<String> SECTIONS = List.of("everyone", "pets", "you", "guild");
    /** Kept while the server sends the page again after a purchase. */
    private static int scroll;

    private record Click(int x, int y, int w, int h, Runnable act) {}

    private final CompoundTag data;
    private final List<Click> clicks = new ArrayList<>();
    private int x, y, w, h, head, top, bottom, maxScroll;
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
        w = Math.min(width - 16, 336);
        h = Math.min(height - 14, 270);
        x = (width - w) / 2;
        y = (height - h) / 2;
        head = h >= 215 ? 44 : 28;
        top = y + head;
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
        frame(g);
        // the crystal cave: each half keeps to its own edge, so the crystals stay whatever the width
        int tall = head - 2, half = w / 2;
        g.blit(HEADER, x, y, half, tall, 0, 88 - tall * 2, half * 2, tall * 2, 680, 88);
        g.blit(HEADER, x + half, y, w - half, tall, 680 - (w - half) * 2, 88 - tall * 2, (w - half) * 2, tall * 2, 680, 88);
        twinkle(g, tall);
        g.fill(x, y + tall - 1, x + w, y + tall, BRASS_LIGHT);
        g.fill(x, y + tall, x + w, y + tall + 1, BRASS);
        g.fill(x, y + tall + 1, x + w, y + tall + 2, FRAME);
        boolean big = head > 30;
        float size = big ? 1.5f : 1;
        String name = getTitle().getString();
        int tw = (int) (font.width(name) * size), tx = x + (big ? 84 : 48);
        g.pose().pushPose();
        g.pose().translate(tx, y + (tall - 8 * size) / 2, 0);
        g.pose().scale(size, size, 1);
        g.drawString(font, name, 0, 0, 0xfffff0c2, true);
        g.pose().popPose();
        button(g, x + w - 20, y + 5, 15, 15, Component.literal("✕"), GOLD, mx, my, true, this::onClose);
        String have = number(gems());
        int plate = font.width(have) + 34, px = x + w - 26 - plate, py = y + (big ? tall - 24 : 5);
        if (px > tx + tw + 4) {
            GemHud.plaque(g, px, py, plate, 17);
            GemHud.gem(g, px + 2, py - 3, 21);
            g.drawString(font, have, px + 26, py + 5, gems() < 0 ? 0xffff8f86 : 0xfffff0c2, true);
        }

        g.fillGradient(x + 4, top, x + w - 4, bottom, PAPER, 0xffe6cf9f);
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

    /** Ink, brass, ink, and a stud in each corner. */
    private void frame(GuiGraphics g) {
        g.fill(x - 5, y - 5, x + w + 5, y + h + 5, FRAME);
        g.fill(x - 4, y - 4, x + w + 4, y + h + 4, BRASS);
        g.fill(x - 4, y - 4, x + w + 4, y - 3, BRASS_LIGHT);
        g.fill(x - 4, y + h + 3, x + w + 4, y + h + 4, BRASS_DARK);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, FRAME);
        g.fillGradient(x, y, x + w, y + h, NIGHT, 0xff14203f);
        for (int i = 0; i < 4; i++) {
            int sx = (i & 1) == 0 ? x - 6 : x + w - 3, sy = (i & 2) == 0 ? y - 6 : y + h - 3;
            g.fill(sx, sy, sx + 9, sy + 9, FRAME);
            g.fill(sx + 1, sy + 1, sx + 8, sy + 8, BRASS);
            g.fill(sx + 2, sy + 2, sx + 7, sy + 7, 0xff2a78b8);
            g.fill(sx + 2, sy + 2, sx + 5, sy + 5, 0xff8fe6f7);
        }
    }

    /** Lights that come and go in the cave. */
    private void twinkle(GuiGraphics g, int tall) {
        if (LedgerEffects.low()) return;
        long now = net.minecraft.Util.getMillis();
        for (int i = 0; i < 9; i++) {
            double t = Math.sin(now / 700.0 + i * 2.4);
            if (t < .2) continue;
            int sx = x + 12 + (i * 97 + 31) % (w - 24), sy = y + 4 + i * 53 % (tall - 8), a = (int) (t * 220) << 24, r = t > .75 ? 2 : 1;
            g.fill(sx - r, sy, sx + r + 1, sy + 1, a | 0xdffaff);
            g.fill(sx, sy - r, sx + 1, sy + r + 1, a | 0xdffaff);
        }
    }

    /** Everything that scrolls. Returns its height; only measures when {@code g} is null. */
    private int page(GuiGraphics g, int py, int mx, int my) {
        int start = py, left = x + 9, right = x + w - 11;
        for (String section : SECTIONS) {
            if (g != null && py + TITLE > top && py < bottom) scene(g, section, left, right, py + 4);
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

    /** A painted strip with the section's name on a plaque. */
    private void scene(GuiGraphics g, String section, int left, int right, int py) {
        int wide = right - left, tall = TITLE - 7, from = Math.max(0, 640 - (wide - 4) * 2);
        g.fill(left, py, right, py + tall, FRAME);
        g.fill(left + 1, py + 1, right - 1, py + tall - 1, BRASS);
        g.blit(ArcaneGuilds.id("textures/gui/gem_shop/" + section + ".png"), left + 2, py + 2, wide - 4, tall - 4, from, 0, (wide - 4) * 2, 72, 640, 72);
        String name = text("section." + section).getString();
        GemHud.plaque(g, left + 7, py + (tall - 17) / 2, font.width(name) + 14, 17);
        g.drawString(font, name, left + 14, py + (tall - 17) / 2 + 5, 0xfffff0c2, true);
    }

    private void row(GuiGraphics g, GemGood good, CompoundTag t, int left, int right, int py, int mx, int my) {
        boolean over = my >= Math.max(top, py) && my < Math.min(bottom, py + ROW - 3) && mx >= left && mx < right;
        g.fill(left, py, right, py + ROW - 3, over ? BRASS_DARK : 0xffb08c5a);
        g.fillGradient(left + 1, py + 1, right - 1, py + ROW - 4, over ? 0xfffff4d6 : 0xfff7e9c8, over ? 0xfff3dda8 : CARD);
        icon(g, good, left + 4, py + 4);
        boolean owned = t.getBoolean("owned"), poor = gems() < good.price;
        Component no = t.contains("no") ? Component.Serializer.fromJson(t.getString("no"), Minecraft.getInstance().level.registryAccess()) : null;
        int bw = 74, bx = right - bw - 4, tx = left + 41, room = bx - 6 - tx;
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
        button(g, bx, py + 11, bw, 17, label, asked ? SURE : GOLD, mx, inside ? my : -1, can, () -> {
            if (lost) ClientPayloads.intent("gems", "lacrima");
            else if (!asked) {
                sure = good.id();
                sureAt = System.currentTimeMillis();
            } else {
                sure = "";
                ClientPayloads.intent("gems", "buy|" + good.id() + "|" + gems());
            }
        });
        if (!owned && !asked) g.blit(GEM, bx + 5, py + 14, 11, 11, 0, 0, 16, 16, 16, 16);
        if (inside && mx >= left && mx < right && my >= py && my < py + ROW - 3) {
            var out = Component.literal(name + "\n").append(Component.translatable(good.key() + ".about").withStyle(net.minecraft.ChatFormatting.GRAY));
            if (lost) out.append("\n").append(text("again.about"));
            else if (!owned && no != null) out.append("\n").append(no.copy().withStyle(net.minecraft.ChatFormatting.RED));
            else if (!owned && poor) out.append("\n").append(text("more", number(good.price - gems())).copy().withStyle(net.minecraft.ChatFormatting.RED));
            tip = out;
        }
    }

    private static void icon(GuiGraphics g, GemGood good, int ix, int iy) {
        int sky = switch (good.section()) {
            case "everyone" -> 0xffa94e74;
            case "pets" -> 0xff8fd3ea;
            case "you" -> 0xff2b5488;
            default -> 0xff7a5036;
        }, ground = switch (good.section()) {
            case "everyone" -> 0xfff5a65a;
            case "pets" -> 0xff6fbf74;
            case "you" -> 0xff37775f;
            default -> 0xffc58d4e;
        };
        g.fill(ix, iy, ix + 31, iy + 31, FRAME);
        g.fill(ix + 1, iy + 1, ix + 30, iy + 30, BRASS);
        g.fill(ix + 1, iy + 1, ix + 30, iy + 2, BRASS_LIGHT);
        g.fill(ix + 2, iy + 2, ix + 29, iy + 29, FRAME);
        g.fillGradient(ix + 3, iy + 3, ix + 28, iy + 21, sky, sky);
        g.fill(ix + 3, iy + 21, ix + 28, iy + 28, ground);
        g.fill(ix + 3, iy + 21, ix + 28, iy + 22, 0x50ffffff);
        if (good.pet != null) {
            g.blit(ArcaneGuilds.id("textures/gui/pet/" + good.pet.id() + ".png"), ix + 3, iy + 3, 24, 24, 0, 0, 48, 48, 48, 48);
            return;
        }
        var stack = new ItemStack(switch (good) {
            case FESTIVAL -> Items.FIREWORK_ROCKET;
            case HOME -> Items.RED_BED;
            case WELCOME -> Items.OAK_SIGN;
            case MUSIC -> Items.JUKEBOX;
            default -> ModRegistry.WAYFARERS_LACRIMA.get();
        });
        g.pose().pushPose();
        g.pose().translate(ix + 4.5f, iy + 4, 0);
        g.pose().scale(1.375f, 1.375f, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    private void button(GuiGraphics g, int bx, int by, int bw, int bh, Component label, int colour, int mx, int my, boolean on, Runnable act) {
        boolean hover = on && mx >= bx && mx < bx + bw && my >= by && my < by + bh;
        g.fill(bx, by, bx + bw, by + bh, FRAME);
        g.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, !on ? OFF : hover ? GOLD_HOVER : colour);
        g.fill(bx + 1, by + 1, bx + bw - 1, by + 2, on ? 0x90ffffff : 0x40ffffff);
        g.fill(bx + 1, by + bh - 3, bx + bw - 1, by + bh - 1, 0x38502800);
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
