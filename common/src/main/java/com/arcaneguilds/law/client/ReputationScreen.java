package com.arcaneguilds.law.client;

import com.arcaneguilds.law.LawRules;
import com.arcaneguilds.magic.client.ClientPayloads;
import com.arcaneguilds.magic.client.MenuLayout;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Reputation page: on the left a mage's own name, bounty and record and their guild's rank, on the right the top guilds
 * and the most wanted, as posters. Opened from the Character page, from any quest board and with {@code /reputation}.
 */
public final class ReputationScreen extends Screen {
    private static final int INK = 0xff2b1d12, MUTED = 0xff5f4a34, PAPER = 0xffefdfba, PAPER2 = 0xffe3cd9c, EDGE = 0xff8a6a3e,
            FRAME = 0xff3a2418, RED = 0xffa8321e, GREEN = 0xff256330, GOLD = 0xff7a5008, BLUE = 0xff2a4f9e;

    private CompoundTag data;
    private final @Nullable Screen back;
    private int x, y, w, h, mid, top, bottom;
    private boolean sure;

    private ReputationScreen(CompoundTag data, @Nullable Screen back) {
        super(Component.literal("Reputation"));
        this.data = data;
        this.back = back;
    }

    public static void receive(CompoundTag t) {
        var mc = Minecraft.getInstance();
        if (mc.screen instanceof ReputationScreen s) {
            s.data = t.copy();
            s.rebuildWidgets();
        } else if (t.getBoolean("open")) mc.setScreen(new ReputationScreen(t.copy(), mc.screen));
    }

    @Override
    protected void init() {
        w = Math.min(width - 12, 440);
        h = Math.min(height - 12, 244);
        x = (width - w) / 2;
        y = (height - h) / 2;
        top = y + 22;
        bottom = y + h - 8;
        mid = x + w * 54 / 100;
        long bounty = data.getLong("bounty");
        if (bounty > 0) addRenderableWidget(new Stamp(mid - 10 - 92, top + 5, 92, 15, sure ? "Sure? Click again" : "Pay the bounty", () -> {
            if (sure) ClientPayloads.intent("reputation", "pay");
            sure = !sure;
            rebuildWidgets();
        }, false));
        else if (officer()) addRenderableWidget(new Stamp(mid - 10 - 92, top + 5, 92, 15, "Council missions", () -> minecraft.player.connection.sendCommand("council"), true));
    }

    private boolean officer() {
        return !data.getString("council").isEmpty();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(back);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static String number(long n) {
        return String.format(Locale.ROOT, "%,d", n);
    }

    private int line(GuiGraphics g, String s, int lx, int ly, int room, int colour) {
        g.drawString(font, MenuLayout.fit(s, room, font::width), lx, ly, colour, false);
        return ly + 10;
    }

    private static void sheet(GuiGraphics g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, EDGE);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, PAPER);
    }

    private static void bar(GuiGraphics g, int bx, int by, int bw, float part, int colour) {
        g.fill(bx, by, bx + bw, by + 4, 0xffc9ad7c);
        g.fill(bx, by, bx + Math.round(bw * Math.clamp(part, 0, 1)), by + 4, colour);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        super.renderBackground(g, mx, my, partial);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xff1c100a);
        g.fill(x, y, x + w, y + h, FRAME);
        g.fill(x, y, x + w, y + 1, 0xff7a5236);
        g.drawString(font, "Reputation", x + (w - font.width("Reputation")) / 2, y + 7, 0xffffe3ac, false);
        mine(g);
        guilds(g);
    }

    private void mine(GuiGraphics g) {
        int x0 = x + 7, x1 = mid - 3, lx = x0 + 7, room = x1 - x0 - 14;
        boolean guild = data.contains("guild");
        int split = bottom - (guild ? 62 : 24);
        sheet(g, x0, top, x1, split - 3);
        int rep = data.getInt("reputation");
        var name = LawRules.name(rep);
        long bounty = data.getLong("bounty"), debt = data.getLong("debt"), placed = data.getLong("placed");
        int ly = top + 6;
        int beside = bounty > 0 || officer() ? room - 96 : room;
        line(g, data.getString("name"), lx, ly, beside, INK);
        ly = line(g, name.title, lx, ly + 11, beside, 0xff000000 | name.colour) + 1;
        LawRules.Name next = null;
        for (var n : LawRules.Name.values()) if (next == null && n.from > Math.max(0, rep)) next = n;
        bar(g, lx, ly, room, rep < 0 ? rep / (float) LawRules.Name.ENEMY.from : next == null ? 1 : rep / (float) next.from, rep < 0 ? RED : 0xff000000 | name.colour);
        ly = line(g, "Reputation " + number(rep) + (next == null ? "" : " · " + next.title + " at " + number(next.from)), lx, ly + 7, room, MUTED) + 3;
        if (bounty > 0) {
            int stars = LawRules.stars(bounty);
            for (int i = 0; i < 5; i++) LawClient.star(g, lx + i * 11, ly, i < stars ? 0xffd89a1a : 0xffcbb488);
            ly = line(g, "Bounty " + number(bounty) + " J", lx + 60, ly + 1, room - 60, RED) + 2;
            ly = line(g, stars == 0 ? "Too small for the Rune Knights, so far." : "Rune Knights hunt you outside the city.", lx, ly, room, MUTED);
            if (stars > 0) ly = line(g, "If they win, you pay " + number(data.getLong("fine")) + " J and stay wanted.", lx, ly, room, MUTED);
            ly = line(g, "Or pay it in full, in the city.", lx, ly, room, MUTED) + 2;
        } else ly = line(g, "No bounty: the Council has nothing on you.", lx, ly, room, GREEN) + 2;
        if (officer()) ly = line(g, "⚖ " + data.getString("council"), lx, ly, room, BLUE) + 2;
        if (placed > 0) ly = line(g, "Players put " + number(placed) + " J on your head.", lx, ly, room, RED) + 2;
        if (debt > 0) ly = line(g, "Bank: -" + number(debt) + " J owed to the Council.", lx, ly, room, RED) + 2;
        var deeds = data.getList("deeds", Tag.TAG_COMPOUND);
        if (deeds.isEmpty()) line(g, "Finish quests and defend towns to make a name.", lx, ly, room, MUTED);
        for (var t : deeds) {
            if (ly + 10 > split - 6) break;
            var d = (CompoundTag) t;
            int p = d.getInt("points");
            String s = (p > 0 ? "+" : "") + p, ago = ago(d.getLong("ago"));
            g.drawString(font, s, lx, ly, p < 0 ? RED : GREEN, false);
            g.drawString(font, ago, lx + room - font.width(ago), ly, MUTED, false);
            line(g, d.getString("text"), lx + 28, ly, room - 32 - font.width(ago), INK);
            ly += 10;
        }
        sheet(g, x0, split, x1, bottom);
        if (!guild) {
            line(g, "No guild. A guild makes a name of its own.", lx, split + 7, room, MUTED);
            return;
        }
        var t = data.getCompound("guild");
        int have = t.getInt("reputation");
        var rank = LawRules.guildRank(have);
        var up = rank.next();
        boolean dark = t.getBoolean("dark");
        ly = line(g, (dark ? "☠ " : "") + t.getString("name") + " · " + rank.title(dark), lx, split + 6, room, INK) + 2;
        bar(g, lx, ly, room, up == null ? 1 : Math.max(0, have - rank.from) / (float) (up.from - rank.from), GOLD);
        ly = line(g, (dark ? "Infamy " : "") + number(have) + " · " + rank.perks(), lx, ly + 7, room, MUTED);
        ly = line(g, up == null ? "The highest rank there is." : up.title(dark) + " at " + number(up.from) + ":", lx, ly, room, INK);
        if (up != null) line(g, up.perks(), lx, ly, room, GREEN);
    }

    private static String ago(long minutes) {
        return minutes < 1 ? "now" : minutes < 60 ? minutes + " min" : minutes < 60 * 48 ? minutes / 60 + " h" : minutes / (60 * 24) + " days";
    }

    private void guilds(GuiGraphics g) {
        int x0 = mid + 3, x1 = x + w - 7, room = x1 - x0 - 14, half = (top + bottom) / 2;
        list(g, "Top guilds", data.getList("guilds", Tag.TAG_COMPOUND), x0, top, x1, half - 2, room, false);
        list(g, "Most wanted", data.getList("wanted", Tag.TAG_COMPOUND), x0, half + 1, x1, bottom, room, true);
    }

    private void list(GuiGraphics g, String title, net.minecraft.nbt.ListTag rows, int x0, int y0, int x1, int y1, int room, boolean wanted) {
        sheet(g, x0, y0, x1, y1);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 14, wanted ? 0xff7c2a1c : 0xff7a5a22);
        g.drawString(font, title, x0 + (x1 - x0 - font.width(title)) / 2, y0 + 4, 0xffffe9c0, false);
        int ly = y0 + 18, i = 0;
        if (rows.isEmpty()) line(g, wanted ? "Nobody. Brightmarch is at peace." : "No guilds yet.", x0 + 7, ly, room, MUTED);
        for (var r : rows) {
            if (ly + 9 > y1 - 2) break;
            var t = (CompoundTag) r;
            if (i++ % 2 == 1) g.fill(x0 + 3, ly - 1, x1 - 3, ly + 9, PAPER2);
            String value = wanted ? number(t.getLong("bounty")) + " J" : number(t.getInt("reputation"));
            int vw = font.width(value), stars = wanted ? t.getInt("stars") : 0;
            g.drawString(font, value, x1 - 7 - vw, ly, wanted ? RED : GOLD, false);
            String s = stars > 0 ? "★".repeat(stars) : "";
            line(g, i + ". " + (t.getBoolean("dark") ? "☠ " : "") + t.getString("name"), x0 + 7, ly, room - vw - 6 - font.width(s), INK);
            if (stars > 0) g.drawString(font, s, x1 - 11 - vw - font.width(s), ly, 0xff8a4a08, false);
            ly += 10;
        }
    }

    /** A small stamped button. */
    private final class Stamp extends AbstractButton {
        private final Runnable act;
        private final boolean blue;

        Stamp(int bx, int by, int bw, int bh, String text, Runnable act, boolean blue) {
            super(bx, by, bw, bh, Component.literal(text));
            this.act = act;
            this.blue = blue;
        }

        @Override
        public void onPress() {
            act.run();
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            g.fill(getX(), getY(), getX() + width, getY() + height, blue ? 0xff14264f : 0xff5a1a10);
            g.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, blue ? isHoveredOrFocused() ? 0xff4a74cf : BLUE : isHoveredOrFocused() ? 0xffc8503a : 0xffa8321e);
            String s = getMessage().getString();
            g.drawString(font, s, getX() + (width - font.width(s)) / 2, getY() + (height - 8) / 2, 0xffffecd0, false);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }
}
