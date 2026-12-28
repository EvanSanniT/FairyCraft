package com.arcaneguilds.quest.client;

import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.client.ClientPayloads;
import com.arcaneguilds.quest.PandemoniumRules;
import com.arcaneguilds.quest.PandemoniumRules.Rank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Pandemonium's page: what the castle is and who holds the record, and inside, how many monsters to take on next. */
public class PandemoniumScreen extends Screen {
    private static final int FRAME = 0xff5a4630, SHEET = 0xfff0e4c8, CARD = 0xfffaf3e0, INK = 0xff2b2016, MUTED = 0xff6e5a44, ACCENT = 0xff7b2f4a,
            GREEN = 0xff2f6a3a, W = 300, H = 212;
    /** The number stays where the player left it, from round to round. */
    private static int count = 5;

    private final CompoundTag data;
    private final int[] castle;
    private final int left;
    private final boolean inside;

    public PandemoniumScreen(CompoundTag data) {
        super(Component.literal("Pandemonium"));
        this.data = data.copy();
        castle = data.getIntArray("castle").length == Rank.values().length ? data.getIntArray("castle") : PandemoniumRules.full();
        left = PandemoniumRules.left(castle);
        inside = data.getBoolean("inside");
        count = Math.clamp(count, 1, Math.max(1, left));
    }

    public static void open(CompoundTag data) {
        Minecraft.getInstance().setScreen(new PandemoniumScreen(data));
    }

    @Override
    protected void init() {
        int x = (width - W) / 2, y = (height - H) / 2;
        if (!inside) {
            button("Enter the castle", x + 12, y + H - 28, 170, () -> act("enter"));
            button("Close", x + W - 90, y + H - 28, 78, this::onClose);
            return;
        }
        int bx = x + 12, by = y + 128;
        for (int step : new int[] {-10, -1, 1, 10}) {
            int at = step < 0 ? bx + (step == -10 ? 0 : 34) : x + 114 + (step == 1 ? 0 : 34);
            button((step > 0 ? "+" : "") + step, at, by, 32, () -> count = Math.clamp(count + step, 1, left));
        }
        button("Half", x + W - 104, by, 44, () -> count = Math.max(1, left / 2));
        button("All " + left, x + W - 56, by, 44, () -> count = left);
        button("Send them in!", x + 12, y + H - 28, 150, () -> act("pick|" + count));
        int pot = data.getInt("points") + data.getInt("bonus");
        button(pot == 0 ? "Go home" : "Take the pot home", x + W - 130, y + H - 28, 118, () -> act("leave"));
    }

    private void button(String text, int x, int y, int w, Runnable does) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> does.run()).bounds(x, y, w, 18).build());
    }

    private void act(String what) {
        ClientPayloads.intent("pandemonium", what);
        onClose();
    }

    private String jewel(double points) {
        return Jewels.amount(Math.round(points * data.getDouble("jewel") / 10) * 10);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (!inside) return false;
        count = Math.clamp(count + (int) Math.signum(dy), 1, left);
        return true;
    }

    /** The sheet is part of the background: {@code Screen.render} blurs everything that was drawn before it. */
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
        super.renderBackground(g, mx, my, partialTick);
        int x = (width - W) / 2, y = (height - H) / 2;
        g.fill(x - 2, y - 2, x + W + 2, y + H + 2, FRAME);
        g.fill(x, y, x + W, y + H, SHEET);
        g.fill(x, y, x + W, y + 3, ACCENT);
        g.drawString(font, inside ? "Pandemonium, round " + data.getInt("round") : "Pandemonium", x + 12, y + 10, INK, false);
        String best = data.getInt("best") > 0 ? "Your best: " + data.getInt("best") : "";
        g.drawString(font, best, x + W - 12 - font.width(best), y + 10, MUTED, false);

        // who is still in there
        int cw = 52;
        for (var r : Rank.values()) {
            int cx = x + 12 + r.ordinal() * (cw + 4), cy = y + 24, n = castle[r.ordinal()];
            g.fill(cx, cy, cx + cw, cy + 40, 0xff4a3927);
            g.fill(cx + 1, cy + 1, cx + cw - 1, cy + 39, n > 0 ? CARD : 0xffded7c8);
            g.fill(cx + 1, cy + 1, cx + cw - 1, cy + 4, 0xff000000 | (n > 0 ? r.tint : 0x9a9184));
            centred(g, "Class " + r, cx + cw / 2, cy + 8, n > 0 ? INK : MUTED);
            centred(g, n + " left", cx + cw / 2, cy + 18, n > 0 ? INK : MUTED);
            centred(g, r.points + (r.points == 1 ? " point" : " points"), cx + cw / 2, cy + 28, MUTED);
        }
        if (!inside) {
            int ly = y + 72;
            for (String line : new String[] {
                    "A hundred monsters live in this castle. Each round you pick how many come out, but not which. The more at once, the more each is worth, up to three times as much for all hundred.",
                    "Take the pot home between any two rounds. If you fall, you keep what the beaten monsters are worth, but the bonus is gone.",
                    data.getBoolean("fresh") ? "Today's first visit pays in full. It also brings materials for upgrading armour." : "You were here today, so this visit pays a quarter of the Jewel. Materials come every time."})
                for (var part : font.split(Component.literal(line), W - 24)) {
                    g.drawString(font, part, x + 12, ly, line.startsWith("A hundred") ? INK : MUTED, false);
                    ly += 10;
                }
            String top = data.getInt("top") == 0 ? "No record yet this week. Be the first!" : "This week's best: " + data.getString("top_name") + ", " + data.getInt("top") + " points";
            g.drawString(font, font.plainSubstrByWidth(top, W - 24), x + 12, y + H - 42, ACCENT, false);
            return;
        }
        int points = data.getInt("points"), bonus = data.getInt("bonus");
        g.drawString(font, "In the pot: " + jewel(points + bonus), x + 12, y + 72, INK, false);
        g.drawString(font, bonus == 0 ? "Clear a round with more than one monster for a bonus." : jewel(points) + " is safe, " + jewel(bonus) + " is lost if you fall.", x + 12, y + 83, MUTED, false);
        g.drawString(font, "How many this time?", x + 12, y + 104, INK, false);
        centred(g, String.valueOf(count), x + 96, y + 133, ACCENT);
        int worth = PandemoniumRules.worth(castle, count);
        g.drawString(font, "Worth " + String.format(Locale.ROOT, "%.1f", PandemoniumRules.times(count)) + " times as much, about " + jewel(worth) + ".", x + 12, y + 116, GREEN, false);
        String danger = castle[Rank.S.ordinal()] == 0 ? "The Class S monster is beaten." : count == left ? "The Class S monster will come." :
                "The Class S monster comes with a chance of " + Math.max(1, Math.round(100f * count / left)) + "%.";
        g.drawString(font, danger, x + 12, y + 156, castle[Rank.S.ordinal()] == 0 ? MUTED : ACCENT, false);
        g.drawString(font, "Clearing a round heals a quarter of your health.", x + 12, y + 167, MUTED, false);
    }

    private void centred(GuiGraphics g, String s, int cx, int y, int colour) {
        g.drawString(font, s, cx - font.width(s) / 2, y, colour, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
