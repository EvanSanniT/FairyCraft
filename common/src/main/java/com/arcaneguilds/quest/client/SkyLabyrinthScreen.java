package com.arcaneguilds.quest.client;

import com.arcaneguilds.magic.client.ClientPayloads;
import com.arcaneguilds.quest.SkyLabyrinthRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/** The Sky Labyrinth's page, at its portal: how it works, today's pay and the best run of the week. */
public class SkyLabyrinthScreen extends Screen {
    private static final int FRAME = 0xff5a4630, SHEET = 0xfff0e4c8, INK = 0xff2b2016, MUTED = 0xff6e5a44, ACCENT = 0xff2f5a8a, W = 300, H = 190;
    private static final int[] DANGERS = {0xff3f9a3a, 0xffd0a020, 0xffc03a30};

    private final CompoundTag data;

    public SkyLabyrinthScreen(CompoundTag data) {
        super(Component.literal("Sky Labyrinth"));
        this.data = data.copy();
    }

    public static void open(CompoundTag data) {
        Minecraft.getInstance().setScreen(new SkyLabyrinthScreen(data));
    }

    @Override
    protected void init() {
        int x = (width - W) / 2, y = (height + H) / 2 - 28;
        addRenderableWidget(Button.builder(Component.literal("Enter the labyrinth"), b -> {
            ClientPayloads.intent("sky_labyrinth", "enter");
            onClose();
        }).bounds(x + 12, y, 170, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose()).bounds(x + W - 90, y, 78, 18).build());
    }

    /** The sheet is part of the background: {@code Screen.render} blurs everything that was drawn before it. */
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
        super.renderBackground(g, mx, my, partialTick);
        int x = (width - W) / 2, y = (height - H) / 2;
        g.fill(x - 2, y - 2, x + W + 2, y + H + 2, FRAME);
        g.fill(x, y, x + W, y + H, SHEET);
        g.fill(x, y, x + W, y + 3, ACCENT);
        g.drawString(font, "Sky Labyrinth", x + 12, y + 10, INK, false);
        String best = data.getInt("best") > 0 ? "Your best: " + data.getInt("best") : "";
        g.drawString(font, best, x + W - 12 - font.width(best), y + 10, MUTED, false);
        for (int i = 0; i < 3; i++) {
            int dx = x + 12 + i * 94;
            g.fill(dx, y + 24, dx + 88, y + 42, DANGERS[i]);
            String s = i == 0 ? "Safe" : i == 1 ? "Risky" : "Dangerous";
            g.drawString(font, s, dx + 44 - font.width(s) / 2, y + 29, 0xffffffff, true);
        }
        int ly = y + 50;
        for (String line : new String[] {
                "Each door tells you the room behind it, its danger and its prize: fights, races, runes, a falling floor, a climb. Then the labyrinth turns and there are three new doors.",
                "There are " + SkyLabyrinthRules.ROOMS + " rooms, and the last is the Keeper's. Take the pot home from the hall whenever you like. If you are beaten in a fight, half of it is gone.",
                data.getBoolean("fresh") ? "Today's first visit pays in full." : "You were here today, so this visit pays a quarter of the Jewel."}) {
            for (var part : font.split(Component.literal(line), W - 24)) {
                g.drawString(font, part, x + 12, ly, line.startsWith("Each") ? INK : MUTED, false);
                ly += 10;
            }
        }
        String top = data.getInt("top") == 0 ? "No record yet this week. Be the first!" : "This week's best: " + data.getString("top_name") + ", " + data.getInt("top") + " points";
        g.drawString(font, font.plainSubstrByWidth(top, W - 24), x + 12, y + H - 42, ACCENT, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
