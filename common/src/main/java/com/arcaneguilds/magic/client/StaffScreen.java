package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.arcaneguilds.magic.client.PlayerMenuScreen.ACCENT;
import static com.arcaneguilds.magic.client.PlayerMenuScreen.FRAME;
import static com.arcaneguilds.magic.client.PlayerMenuScreen.INK;
import static com.arcaneguilds.magic.client.PlayerMenuScreen.MUTED;
import static com.arcaneguilds.magic.client.PlayerMenuScreen.ROW;
import static com.arcaneguilds.magic.client.PlayerMenuScreen.SHEET;
import static com.arcaneguilds.magic.client.PlayerMenuScreen.STRIP;

/** The staff menu ({@code /staff}): draws the page the server sent and sends back which button was pressed. */
public final class StaffScreen extends Screen {
    private static final String[] TABS = {"quests", "player", "give", "tests", "world", "players"};
    private static final String[] TITLES = {"Quests", "Player", "Give", "Test setups", "World", "Pick player"};
    private static final int ROW_H = 25, SIDE_H = 13, BUTTON_H = 14;

    private record Click(int x, int y, int w, int h, Runnable action) {
        boolean at(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private CompoundTag page;
    private EditBox search;
    private String query = "";
    /** Rows that match the search. */
    private List<CompoundTag> rows = List.of();
    private final List<Click> clicks = new ArrayList<>();
    private int x, y, w, h, side, scroll, sideScroll;
    /** A button that wants a second click, and until when. */
    private String sure = "";
    private long sureUntil;

    private StaffScreen(CompoundTag page) {
        super(Component.literal("Staff menu"));
        this.page = page;
    }

    static void receive(CompoundTag page) {
        var mc = Minecraft.getInstance();
        if (mc.screen instanceof StaffScreen s) s.show(page);
        else if (page.getBoolean("open")) mc.setScreen(new StaffScreen(page));
        else if (!page.getString("said").isEmpty() && mc.player != null)
            mc.player.displayClientMessage(Component.literal(page.getString("said")), false);
    }

    private void show(CompoundTag next) {
        boolean moved = !next.getString("tab").equals(page.getString("tab")) || !next.getString("section").equals(page.getString("section"));
        if (!next.getString("tab").equals(page.getString("tab"))) sideScroll = 0;
        page = next;
        if (moved) {
            scroll = 0;
            query = "";
        }
        rebuildWidgets();
    }

    private void ask(String tab, String section, String target) {
        ClientPayloads.intent("staff_view", tab + "|" + section + "|" + target);
    }

    @Override
    protected void init() {
        var f = MenuLayout.frame(width, height);
        x = f.x();
        y = f.y();
        w = f.w();
        h = f.h();
        side = f.compact() ? 92 : 128;
        int[] tw = MenuLayout.tabWidths(w - 20, TABS.length);
        int tx = x + 10;
        for (int i = 0; i < TABS.length; i++) {
            String tab = TABS[i];
            addRenderableWidget(new PlayerMenuScreen.ParchmentButton(tx, y + 26, tw[i], 18, TITLES[i], tab.equals(page.getString("tab")),
                    () -> ask(tab, "", page.getString("target"))));
            tx += tw[i];
        }
        addRenderableWidget(new PlayerMenuScreen.ParchmentButton(x + w - 70, y + h - 23, 60, 18, "Close", false, this::onClose));
        search = new EditBox(font, x + side + 16, y + 49, w - side - 28, 14, Component.literal("Search"));
        search.setHint(Component.literal("Type to search this page"));
        search.setValue(query);
        search.setResponder(s -> {
            query = s;
            scroll = 0;
            filter();
        });
        addRenderableWidget(search);
        filter();
    }

    private void filter() {
        String q = query.toLowerCase(Locale.ROOT).trim();
        var out = new ArrayList<CompoundTag>();
        for (Tag t : page.getList("rows", Tag.TAG_COMPOUND)) {
            var r = (CompoundTag) t;
            if (q.isEmpty() || (r.getString("title") + " " + r.getString("sub")).toLowerCase(Locale.ROOT).contains(q)) out.add(r);
        }
        rows = out;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int listTop() {
        return y + 67;
    }

    private int bottom() {
        return y + h - 29;
    }

    private int rowsShown() {
        return Math.max(1, (bottom() - listTop()) / ROW_H);
    }

    private int sideShown() {
        return Math.max(1, (bottom() - y - 49) / SIDE_H);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        g.blit(ArcaneGuilds.id("textures/gui/magnolia.png"), x, y, w, h, 0, 0, 480, 256, 480, 256);
        g.drawString(font, "Staff menu", x + 12, y + 9, 0xffffe3ac, true);
        String who = MenuLayout.fit("For " + page.getString("target") + " · " + page.getString("about"), w - 40 - font.width("Staff menu"), font::width);
        g.drawString(font, who, x + w - 12 - font.width(who), y + 9, 0xffe6cf9f, true);
        g.fill(x + 8, bottom() + 1, x + w - 8, bottom() + 2, FRAME);
        clicks.clear();
        sections(g, mx, my);
        String tip = list(g, mx, my);
        String said = page.getString("said");
        if (!said.isEmpty()) {
            var lines = MenuLayout.wrap(said, w - 92, font::width);
            for (int i = 0; i < Math.min(2, lines.size()); i++)
                g.drawString(font, i == 1 && lines.size() > 2 ? MenuLayout.fit(lines.get(1) + "…", w - 92, font::width) : lines.get(i),
                        x + 12, bottom() + (lines.size() == 1 ? 10 : 5) + i * 10, ACCENT, false);
        }
        for (var c : children()) if (c instanceof net.minecraft.client.gui.components.Renderable r) r.render(g, mx, my, partial);
        if (!tip.isEmpty()) {
            var lines = new ArrayList<FormattedCharSequence>();
            for (String part : tip.split("\n"))
                for (String line : MenuLayout.wrap(part, 230, font::width)) lines.add(Component.literal(line).getVisualOrderText());
            g.renderTooltip(font, lines, mx, my);
        }
    }

    private void sections(GuiGraphics g, int mx, int my) {
        ListTag all = page.getList("sections", Tag.TAG_COMPOUND);
        int shown = sideShown();
        sideScroll = Math.clamp(sideScroll, 0, Math.max(0, all.size() - shown));
        int left = x + 10, sy = y + 49;
        for (int i = sideScroll; i < Math.min(all.size(), sideScroll + shown); i++, sy += SIDE_H) {
            var s = all.getCompound(i);
            String id = s.getString("id"), count = s.getString("count");
            if (id.isEmpty()) {
                g.drawString(font, MenuLayout.fit(s.getString("title"), side - 4, font::width), left + 1, sy + 3, ACCENT, false);
                continue;
            }
            var c = new Click(left, sy, side, SIDE_H - 1, () -> ask(page.getString("tab"), id, page.getString("target")));
            boolean on = id.equals(page.getString("section"));
            g.fill(left, sy, left + side, sy + SIDE_H - 1, on ? 0xffe0b96d : c.at(mx, my) ? 0xffffebbc : ROW);
            if (on) g.fill(left, sy, left + 2, sy + SIDE_H - 1, ACCENT);
            int cw = font.width(count);
            if (cw > 0) g.drawString(font, count, left + side - cw - 3, sy + 2, MUTED, false);
            g.drawString(font, MenuLayout.fit(s.getString("title"), side - cw - 11, font::width), left + 5, sy + 2, INK, false);
            clicks.add(c);
        }
        bar(g, left + side + 1, y + 49, shown * SIDE_H, sideScroll, shown, all.size());
    }

    /** Draws the rows; returns the tooltip under the mouse, or "". */
    private String list(GuiGraphics g, int mx, int my) {
        int shown = rowsShown(), left = x + side + 16, right = x + w - 14, ry = listTop();
        scroll = Math.clamp(scroll, 0, Math.max(0, rows.size() - shown));
        String tip = "";
        if (rows.isEmpty()) g.drawString(font, "Nothing found", left + 4, ry + 6, MUTED, false);
        for (int i = scroll; i < Math.min(rows.size(), scroll + shown); i++, ry += ROW_H) {
            var r = rows.get(i);
            g.fill(left, ry, right, ry + ROW_H - 2, SHEET);
            g.fill(left, ry + ROW_H - 3, right, ry + ROW_H - 2, STRIP);
            g.fill(left, ry, left + 3, ry + ROW_H - 2, 0xff000000 | r.getInt("colour"));
            ListTag buttons = r.getList("buttons", Tag.TAG_COMPOUND);
            int bx = right - 3;
            for (int b = buttons.size() - 1; b >= 0; b--) {
                var button = buttons.getCompound(b);
                String run = button.getString("run"), how = button.getString("how");
                boolean asking = run.equals(sure) && System.currentTimeMillis() < sureUntil;
                String label = asking ? "Sure?" : button.getString("label");
                int bw = font.width(label) + 8;
                bx -= bw;
                var c = new Click(bx, ry + 5, bw, BUTTON_H, () -> press(run, how));
                boolean over = c.at(mx, my);
                g.fill(bx, ry + 5, bx + bw, ry + 5 + BUTTON_H, over ? 0xff844922 : 0xff795c40);
                g.fill(bx + 1, ry + 6, bx + bw - 1, ry + 4 + BUTTON_H, asking ? 0xffe8a08a : over ? 0xffffebbc : ROW);
                g.drawString(font, label, bx + 4, ry + 8, INK, false);
                clicks.add(c);
                bx -= 2;
            }
            int room = bx - left - 8;
            String title = r.getString("title"), sub = r.getString("sub");
            g.drawString(font, MenuLayout.fit(title, room, font::width), left + 7, ry + (sub.isEmpty() ? 8 : 3), INK, false);
            if (!sub.isEmpty()) g.drawString(font, MenuLayout.fit(sub, room, font::width), left + 7, ry + 13, MUTED, false);
            if (mx >= left && mx < bx && my >= ry && my < ry + ROW_H - 2) {
                tip = r.getString("tip");
                if (font.width(sub) > room || font.width(title) > room) tip = title + "\n" + sub + (tip.isEmpty() ? "" : "\n" + tip);
            }
        }
        bar(g, right + 1, listTop(), shown * ROW_H - 2, scroll, shown, rows.size());
        return tip;
    }

    private static void bar(GuiGraphics g, int bx, int by, int bh, int from, int shown, int total) {
        if (total <= shown) return;
        g.fill(bx, by, bx + 2, by + bh, STRIP);
        int size = Math.max(8, bh * shown / total), at = (bh - size) * from / (total - shown);
        g.fill(bx, by + at, bx + 2, by + at + size, FRAME);
    }

    private void press(String run, String how) {
        if (run.startsWith("@")) {
            ask("player", "", run.substring(1));
            return;
        }
        if (how.equals("sure") && !(run.equals(sure) && System.currentTimeMillis() < sureUntil)) {
            sure = run;
            sureUntil = System.currentTimeMillis() + 4000;
            return;
        }
        sure = "";
        ClientPayloads.intent("staff_run", page.getString("tab") + "|" + page.getString("section") + "|" + page.getString("target") + "|" + run);
        if (how.equals("close")) onClose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) for (var c : clicks) if (c.at(mx, my)) {
            Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1));
            c.action.run();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int by = (int) Math.signum(sy);
        if (mx < x + side + 13) sideScroll -= by * 2;
        else scroll -= by;
        return true;
    }
}
