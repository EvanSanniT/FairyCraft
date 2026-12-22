package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.guide.Goals;
import com.arcaneguilds.core.guide.Guidebook;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SchoolMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The Guidebook (mage menu, Guide tab): chapters on the left, one page at a time on the right. The first entry is the
 * mage's own next step and goals, sent by the server ({@link Goals}); the rest is {@link Guidebook}'s bundled text,
 * plus one page for each school, made from the magic data.
 */
public final class GuideTab {
    private GuideTab() {}

    private static final String STEPS = "";
    private static final int ROW = 13, LINE = 10, COMMAND = 0xff2f5f8a, DONE = 0xff4e8a3a;

    private static CompoundTag goals = new CompoundTag();
    /** What the reader has open; kept while the game runs, so the book reopens where they left it. */
    private static String chapter = STEPS;
    private static int page, scroll, maxScroll, listScroll, listMaxScroll, listRight;

    static void receive(CompoundTag t) {
        goals = t.copy();
    }

    static void open() {
        Minecraft.getInstance().setScreen(PlayerMenuScreen.openGuide());
    }

    private static void go(String id, int to) {
        chapter = id;
        page = to;
        scroll = 0;
    }

    /** Wheel over the chapter list moves the list, anywhere else the page. */
    static boolean scrolled(double mx, double sy) {
        int by = (int) Math.signum(sy);
        if (mx < listRight) listScroll = Math.clamp(listScroll - by, 0, listMaxScroll);
        else scroll = Math.clamp(scroll - by * 2 * LINE, 0, maxScroll);
        return true;
    }

    private static Component text(String id, Object... args) {
        return Component.translatable("guide.arcaneguilds." + id, args);
    }

    static void draw(GuiGraphics g, Font font, int x0, int y0, int x1, int y1, int mx, int my, int accent,
                     QuestBook.Clicks clicks) {
        g.fill(x0, y0, x1, y1, PlayerMenuScreen.FRAME);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, PlayerMenuScreen.SHEET);
        listRight = x0 + Math.min(124, (x1 - x0) / 3);
        g.fill(listRight, y0 + 1, listRight + 1, y1 - 1, PlayerMenuScreen.FRAME);
        drawList(g, font, x0 + 1, y0 + 2, y1 - 1, mx, my, accent, clicks);

        int left = listRight + 8, right = x1 - 8;
        var pages = pages();
        page = Math.clamp(page, 0, Math.max(0, pages.size() - 1));
        boolean steps = chapter.equals(STEPS);
        int top = y0 + 6, foot = steps ? y1 - 4 : y1 - 17;
        String title = steps ? text("steps").getString() : pages.get(page).title();
        g.drawString(font, MenuLayout.fit(title, right - left, font::width), left, top, accent, false);
        g.fill(left, top + 10, right, top + 11, PlayerMenuScreen.STRIP);
        top += 15;

        // Clicks on what has scrolled out of view must not count.
        final int viewTop = top;
        QuestBook.Clicks inside = (cx, cy, cw, ch, action) -> {
            if (cy >= viewTop - 2 && cy + ch <= foot + 2) clicks.add(cx, cy, cw, ch, action);
        };
        g.enableScissor(left - 2, top, right + 2, foot);
        int end = steps ? drawSteps(g, font, left, top - scroll, right, mx, my, inside)
                : drawPage(g, font, pages.get(page), left, top - scroll, right, mx, my, inside);
        g.disableScissor();
        int height = end + scroll - top;
        maxScroll = Math.max(0, height - (foot - top));
        scroll = Math.min(scroll, maxScroll);
        if (maxScroll > 0) {
            int track = foot - top, bar = Math.max(10, track * track / height);
            int by = top + (track - bar) * scroll / maxScroll;
            g.fill(x1 - 5, top, x1 - 3, foot, PlayerMenuScreen.STRIP);
            g.fill(x1 - 5, by, x1 - 3, by + bar, PlayerMenuScreen.FRAME);
        }
        if (!steps && pages.size() > 1) {
            int fy = y1 - 13;
            String at = (page + 1) + " / " + pages.size();
            int mid = (left + right) / 2;
            g.drawString(font, at, mid - font.width(at) / 2, fy, PlayerMenuScreen.MUTED, false);
            if (page > 0) button(g, font, "◀", mid - 44, fy - 2, mx, my, clicks, () -> go(chapter, page - 1));
            if (page < pages.size() - 1) button(g, font, "▶", mid + 30, fy - 2, mx, my, clicks, () -> go(chapter, page + 1));
        }
    }

    private static void drawList(GuiGraphics g, Font font, int x, int top, int bottom, int mx, int my, int accent,
                                 QuestBook.Clicks clicks) {
        var book = Guidebook.get();
        int fits = (bottom - top) / ROW;
        listMaxScroll = Math.max(0, book.chapters().size() + 1 - fits);
        listScroll = Math.min(listScroll, listMaxScroll);
        for (int row = 0; row < fits && row + listScroll <= book.chapters().size(); row++) {
            int i = row + listScroll, y = top + row * ROW;
            var c = i == 0 ? null : book.chapters().get(i - 1);
            String id = c == null ? STEPS : c.id();
            boolean on = id.equals(chapter), over = mx >= x && mx < listRight && my >= y && my < y + ROW;
            if (on || over) g.fill(x, y, listRight, y + ROW, on ? PlayerMenuScreen.STRIP : PlayerMenuScreen.ROW);
            if (on) g.fill(x, y, x + 2, y + ROW, accent);
            icon(g, c == null ? "arcaneguilds:guidebook" : c.icon(), x + 4, y + 1);
            String label = c == null ? text("steps").getString() : c.title();
            g.drawString(font, MenuLayout.fit(label, listRight - x - 20, font::width), x + 18, y + 3,
                    PlayerMenuScreen.INK, false);
            clicks.add(x, y, listRight - x, ROW, () -> go(id, 0));
        }
        if (listMaxScroll > 0) {
            int track = fits * ROW, bar = Math.max(10, track * fits / (fits + listMaxScroll));
            int by = top + (track - bar) * listScroll / listMaxScroll;
            g.fill(listRight - 2, top, listRight, top + track, PlayerMenuScreen.STRIP);
            g.fill(listRight - 2, by, listRight, by + bar, PlayerMenuScreen.FRAME);
        }
    }

    /** An item drawn at 11 pixels. */
    private static void icon(GuiGraphics g, String id, int x, int y) {
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(11 / 16f, 11 / 16f, 1);
        g.renderItem(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))), 0, 0);
        pose.popPose();
    }

    // ------------------------------------------------------------------ the mage's own page

    private static int drawSteps(GuiGraphics g, Font font, int left, int y, int right, int mx, int my,
                                 QuestBook.Clicks clicks) {
        if (goals.isEmpty()) return y;
        g.drawString(font, text("steps.now"), left, y, PlayerMenuScreen.MUTED, false);
        y += 11;
        var mc = Minecraft.getInstance();
        Component next = mc.level == null ? null
                : Component.Serializer.fromJson(goals.getString("next"), mc.level.registryAccess());
        // The chat line starts in lower case after "Next:"; here it stands alone.
        String line = next == null ? goals.getString("next") : next.getString();
        if (!line.isEmpty()) line = Character.toUpperCase(line.charAt(0)) + line.substring(1);
        var wrapped = MenuLayout.wrap(line, right - left - 10, font::width);
        g.fill(left, y - 2, right, y + wrapped.size() * LINE + 2, PlayerMenuScreen.ROW);
        for (String l : wrapped) {
            g.drawString(font, l, left + 5, y, PlayerMenuScreen.INK, false);
            y += LINE;
        }
        y += 7;
        String stage = "";
        var list = goals.getList("goals", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            var goal = list.getCompound(i);
            if (!goal.getString("stage").equals(stage)) {
                stage = goal.getString("stage");
                if (i > 0) y += 4;
                g.drawString(font, text("stage." + stage), left, y, PlayerMenuScreen.MUTED, false);
                y += 12;
            }
            boolean done = goal.getBoolean("done");
            boolean over = mx >= left && mx < right && my >= y - 1 && my < y + 10;
            if (over) g.fill(left, y - 2, right, y + 9, PlayerMenuScreen.ROW);
            box(g, left + 2, y - 1, done);
            String label = MenuLayout.fit(text("goal." + goal.getString("id")).getString(), right - left - 18, font::width);
            g.drawString(font, label, left + 15, y, done ? DONE : PlayerMenuScreen.INK, false);
            String to = goal.getString("chapter");
            clicks.add(left, y - 2, right - left, 11, () -> go(to, 0));
            y += 11;
        }
        g.drawString(font, text("steps.hint"), left, y + 3, PlayerMenuScreen.MUTED, false);
        return y + 14;
    }

    /** A 9-pixel tick box. */
    private static void box(GuiGraphics g, int x, int y, boolean ticked) {
        g.fill(x, y, x + 9, y + 9, PlayerMenuScreen.FRAME);
        g.fill(x + 1, y + 1, x + 8, y + 8, PlayerMenuScreen.SHEET);
        if (!ticked) return;
        for (int i = 0; i < 2; i++) g.fill(x + 2 + i, y + 4 + i, x + 3 + i, y + 6 + i, DONE);
        for (int i = 0; i < 4; i++) g.fill(x + 3 + i, y + 5 - i, x + 4 + i, y + 7 - i, DONE);
    }

    // ------------------------------------------------------------------ pages

    /** The open chapter's pages, with the ones the game writes itself. */
    private static List<Guidebook.Page> pages() {
        var c = Guidebook.get().chapter(chapter);
        if (c == null) return List.of();
        if (!c.generated().equals("schools")) return c.pages();
        var out = new ArrayList<>(c.pages());
        out.add(new Guidebook.Page(text("index").getString(), List.of(text("index.hint").getString()), null, null, null));
        for (var s : startingSchools()) out.add(schoolPage(s));
        return out;
    }

    private static List<School> startingSchools() {
        return Arrays.stream(School.values()).filter(s -> !s.lostMagic).toList();
    }

    private static Guidebook.Page schoolPage(School s) {
        var lines = new ArrayList<String>();
        lines.add(SchoolMenu.pathLabel(s) + " · " + s.character);
        lines.add(Component.translatable("school.role." + s.id.replace(':', '.')).getString());
        lines.add(s.help);
        var starters = s.starterDefs();
        if (!starters.isEmpty()) lines.add(text("school.starters").getString());
        for (var m : starters)
            lines.add("- " + m.title() + ": " + text("school.mana", com.arcaneguilds.magic.Power.shown(m.cost())).getString());
        return new Guidebook.Page(s.title().getString(), lines, null, null, null);
    }

    private static int drawPage(GuiGraphics g, Font font, Guidebook.Page p, int left, int y, int right, int mx, int my,
                                QuestBook.Clicks clicks) {
        var book = Guidebook.get();
        for (String line : p.lines()) {
            boolean bullet = line.startsWith("- ");
            int indent = bullet ? 8 : 0;
            if (bullet) g.fill(left + 2, y + 3, left + 4, y + 5, PlayerMenuScreen.MUTED);
            y = wrap(g, font, book.rich(bullet ? line.substring(2) : line, COMMAND), left + indent, y, right - left - indent) + 4;
        }
        for (var row : p.keys()) {
            int keyWidth = (right - left) * 2 / 5;
            int a = wrap(g, font, book.rich(row.get(0), COMMAND).withStyle(s -> s.withBold(true)), left, y, keyWidth - 6);
            int b = wrap(g, font, book.rich(row.get(1), COMMAND), left + keyWidth, y, right - left - keyWidth);
            y = Math.max(a, b) + 3;
        }
        if (p.table() != null) y = table(g, font, p.table(), left, y, right);
        var chapterNow = book.chapter(chapter);
        if (chapterNow != null && chapterNow.generated().equals("schools") && page == chapterNow.pages().size())
            y = schoolIndex(g, font, left, y, right, mx, my, chapterNow.pages().size() + 1, clicks);
        int bx = left;
        for (var c : p.commands()) {
            int w = font.width(c.label()) + 10;
            if (bx > left && bx + w > right) {
                bx = left;
                y += 15;
            }
            button(g, font, c.label(), bx, y, mx, my, clicks, () -> run(c.command()));
            bx += w + 5;
        }
        return p.commands().isEmpty() ? y : y + 15;
    }

    private static int schoolIndex(GuiGraphics g, Font font, int left, int y, int right, int mx, int my, int firstPage,
                                   QuestBook.Clicks clicks) {
        var schools = startingSchools();
        int columns = right - left > 210 ? 3 : 2, w = (right - left) / columns;
        for (int i = 0; i < schools.size(); i++) {
            int cx = left + i % columns * w, cy = y + i / columns * 13, to = firstPage + i;
            boolean over = mx >= cx && mx < cx + w - 2 && my >= cy && my < cy + 12;
            if (over) g.fill(cx, cy, cx + w - 2, cy + 12, PlayerMenuScreen.ROW);
            g.fill(cx + 1, cy + 1, cx + 3, cy + 11, PlayerMenuScreen.accentFor(schools.get(i)));
            g.drawString(font, MenuLayout.fit(schools.get(i).title().getString(), w - 10, font::width), cx + 6, cy + 2,
                    PlayerMenuScreen.INK, false);
            clicks.add(cx, cy, w - 2, 12, () -> go(chapter, to));
        }
        return y + (schools.size() + columns - 1) / columns * 13 + 3;
    }

    private static int table(GuiGraphics g, Font font, Guidebook.Table t, int left, int y, int right) {
        int columns = t.head().size();
        int[] widths = new int[columns];
        var book = Guidebook.get();
        // Every column but the last is as wide as its text, up to a fair share.
        int room = right - left;
        for (int c = 0; c < columns - 1; c++) {
            int want = font.width(t.head().get(c));
            for (var row : t.rows()) want = Math.max(want, font.width(book.rich(row.get(c), COMMAND)));
            widths[c] = Math.min(want + 10, (right - left) * 3 / 5);
            room -= widths[c];
        }
        widths[columns - 1] = room;
        g.fill(left, y - 2, right, y + 10, PlayerMenuScreen.STRIP);
        int x = left + 3;
        for (int c = 0; c < columns; c++) {
            g.drawString(font, t.head().get(c), x, y, PlayerMenuScreen.INK, false);
            x += widths[c];
        }
        y += 13;
        for (var row : t.rows()) {
            int end = y;
            x = left + 3;
            for (int c = 0; c < columns; c++) {
                end = Math.max(end, wrap(g, font, book.rich(row.get(c), COMMAND), x, y, widths[c] - 6));
                x += widths[c];
            }
            y = end + 1;
            g.fill(left, y, right, y + 1, PlayerMenuScreen.STRIP);
            y += 4;
        }
        return y + 1;
    }

    private static int wrap(GuiGraphics g, Font font, Component line, int x, int y, int room) {
        for (var part : font.split(line, Math.max(20, room))) {
            g.drawString(font, part, x, y, PlayerMenuScreen.INK, false);
            y += LINE;
        }
        return y;
    }

    private static void button(GuiGraphics g, Font font, String label, int x, int y, int mx, int my,
                               QuestBook.Clicks clicks, Runnable action) {
        int w = font.width(label) + 10;
        boolean over = mx >= x && mx < x + w && my >= y && my < y + 12;
        g.fill(x, y, x + w, y + 12, over ? 0xff844922 : 0xff795c40);
        g.fill(x + 1, y + 1, x + w - 1, y + 11, over ? 0xffffebbc : PlayerMenuScreen.ROW);
        g.drawString(font, label, x + 5, y + 2, PlayerMenuScreen.INK, false);
        clicks.add(x, y, w, 12, action);
    }

    /** Runs a command as if typed. The menu closes so its answer in chat can be read. */
    private static void run(String command) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.setScreen(null);
        mc.player.connection.sendCommand(command.substring(1));
    }

    /** Look bench: a mage a few steps in. {@code at} is "" for their own page, or "chapter:page". */
    static void benchSample(String at) {
        int colon = at == null ? -1 : at.indexOf(':');
        if (colon < 0) go(STEPS, 0);
        else go(at.substring(0, colon), Integer.parseInt(at.substring(colon + 1)));
        var t = new CompoundTag();
        t.putString("next", "\"talk to the Worried Boy at 112, 71, -40, who has a story quest for you: A Worried Son.\"");
        var list = new net.minecraft.nbt.ListTag();
        for (var goal : Goals.ALL) {
            var n = new CompoundTag();
            n.putString("id", goal.id());
            n.putString("stage", goal.stage().name().toLowerCase(java.util.Locale.ROOT));
            n.putString("chapter", goal.chapter());
            n.putBoolean("done", list.size() < 3);
            list.add(n);
        }
        t.put("goals", list);
        goals = t;
    }
}
