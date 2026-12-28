package com.arcaneguilds.relic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.relic.Relic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;

/** The relics' page: how many of each were found, by whom, and a riddle about where the others are. */
public final class RelicScreen extends Screen {
    private static final int FRAME = 0xff5a4630, SHEET = 0xfff0e4c8, CARD = 0xfffaf3e0, INK = 0xff2b2016, MUTED = 0xff6e5a44, ACCENT = 0xff7b2f4a, W = 300, H = 212, CELL = 54;

    private final CompoundTag data;
    private Relic seen = Relic.CROWN;

    private RelicScreen(CompoundTag data) {
        super(Component.translatable("relic.arcaneguilds.page"));
        this.data = data.copy();
    }

    public static void open(CompoundTag data) {
        Minecraft.getInstance().setScreen(new RelicScreen(data));
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose()).bounds((width + W) / 2 - 90, (height + H) / 2 - 24, 78, 18).build());
    }

    /** Hovering or clicking picks one; it stays picked, so its text can be read. */
    @Override
    public void mouseMoved(double mx, double my) {
        int cx = (int) Math.floor((mx - (width - W) / 2.0 - 11) / (CELL + 2)), cy = (int) Math.floor((my - (height - H) / 2.0 - 36) / (CELL - 2));
        if (cx >= 0 && cx < 5 && cy >= 0 && cy < 2) seen = Relic.values()[cy * 5 + cx];
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
        super.renderBackground(g, mx, my, partialTick);
        int x = (width - W) / 2, y = (height - H) / 2;
        g.fill(x - 2, y - 2, x + W + 2, y + H + 2, FRAME);
        g.fill(x, y, x + W, y + H, SHEET);
        g.fill(x, y, x + W, y + 3, ACCENT);
        g.drawString(font, title, x + 12, y + 10, INK, false);
        g.drawString(font, font.plainSubstrByWidth("Only " + Relic.COPIES + " of each will ever exist on this server.", W - 24), x + 12, y + 22, MUTED, false);
        for (var r : Relic.values()) {
            int i = r.ordinal(), cx = x + 11 + i % 5 * (CELL + 2), cy = y + 36 + i / 5 * (CELL - 2), n = data.getList(r.id(), Tag.TAG_STRING).size();
            g.fill(cx, cy, cx + CELL, cy + CELL - 4, r == seen ? ACCENT : 0xff4a3927);
            g.fill(cx + 1, cy + 1, cx + CELL - 1, cy + CELL - 5, n > 0 ? CARD : 0xffded7c8);
            // nobody has seen it yet: only its shape
            if (n == 0) g.setColor(.16f, .12f, .1f, .55f);
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            g.blit(ArcaneGuilds.id("textures/item/relic_" + r.id() + ".png"), cx + (CELL - 32) / 2, cy + 3, 0, 0, 32, 32, 32, 32);
            g.setColor(1, 1, 1, 1);
            String left = n + "/" + Relic.COPIES;
            g.drawString(font, left, cx + (CELL - font.width(left)) / 2, cy + CELL - 15, n >= Relic.COPIES ? ACCENT : n > 0 ? INK : MUTED, false);
        }
        var who = new ArrayList<String>();
        for (var t : data.getList(seen.id(), Tag.TAG_STRING)) who.add((who.size() + 1) + ". " + t.getAsString());
        int ly = y + 144;
        g.drawString(font, who.isEmpty() ? Component.literal("???") : Component.translatable("item.arcaneguilds.relic_" + seen.id()), x + 12, ly, ACCENT, false);
        ly += 11;
        for (var line : font.split(Component.literal(who.size() >= Relic.COPIES ? "All of them are found. Someone may sell you theirs." : seen.clue), W - 24)) {
            g.drawString(font, line, x + 12, ly, INK, false);
            ly += 10;
        }
        for (var line : font.split(Component.literal(who.isEmpty() ? "Nobody has found one yet." : String.join("  ", who)), W - 110)) {
            if (ly > y + H - 10) break;
            g.drawString(font, line, x + 12, ly, MUTED, false);
            ly += 10;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
