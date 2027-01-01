package com.arcaneguilds.quest.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.client.ClientPayloads;
import com.arcaneguilds.magic.client.MenuLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What a guild sees on its Quest Board: papers pinned on cork. A click takes one down to read it, with a button to take
 * the request, follow it or hand it in. The server's side is {@link com.arcaneguilds.quest.GuildBoard}.
 */
public final class GuildBoardScreen extends Screen {
    private static final ResourceLocation CORK = ArcaneGuilds.id("textures/gui/quest_board/cork.png");
    private static final int WOOD = 0xff7a4e2c, WOOD_LIGHT = 0xff9e6a3e, WOOD_DARK = 0xff54341e, INK = 0xff2a1d15, MUTED = 0xff6b4a2e,
            GREEN = 0xff2f6f2a, RED = 0xff9c2a22, GOLD = 0xff8b5a00, SHADOW = 0x50302010;
    private static final int[] PAPERS = {0xfff4e6c6, 0xffecdab4, 0xfffaf0d8, 0xffe9d5ac}, PINS = {0xffc83232, 0xff3a72d8, 0xffe8b838, 0xff3ca05a};
    private static final int FREE = 1, TAKEN = 2, READY = 3, DONE = 4;
    private static final int CARD_W = 104, CARD_H = 58, GAP = 8;

    private enum Filter {
        ALL("All", ""), DARK("☠ Dark jobs", "dark"), CONTRACTS("Fresh", "contract"), JOBS("Jobs", "job"), SIDE("Side quests", "side"), GUILD("Guild", "guild"), PLAYERS("Players", "player");

        final String label, kind;

        Filter(String label, String kind) {
            this.label = label;
            this.kind = kind;
        }
    }

    private CompoundTag data;
    private Filter filter = Filter.ALL;
    private final List<CompoundTag> shown = new ArrayList<>();
    /** The note taken down to read, by its title and key; empty when none is. */
    private String reading = "";
    private int scroll, maxScroll;
    private int x, y, w, h, top, bottom, columns;

    private GuildBoardScreen(CompoundTag data) {
        super(Component.translatable("block.arcaneguilds.quest_board"));
        this.data = data;
    }

    /** A page from the server: opens the board, or refreshes it if it is open. */
    public static void receive(CompoundTag t) {
        var mc = Minecraft.getInstance();
        if (mc.screen instanceof GuildBoardScreen s) {
            s.data = t.copy();
            s.rebuildWidgets();
        } else if (t.getBoolean("open")) mc.setScreen(new GuildBoardScreen(t.copy()));
    }

    /** The missions of the Magic Council, on the same kind of page. */
    private boolean council() {
        return data.getBoolean("council");
    }

    /** A dark guild's board: black wood, dusky paper, and no tabs for what villains are never asked to do. */
    private boolean dark() {
        return data.getBoolean("dark");
    }

    private boolean has(Filter f) {
        for (var t : data.getList("notes", Tag.TAG_COMPOUND)) if (((CompoundTag) t).getString("kind").equals(f.kind)) return true;
        return false;
    }

    private static String name(CompoundTag n) {
        return n.getString("key") + "/" + n.getString("title");
    }

    @Override
    protected void init() {
        w = Math.min(width - 12, 474);
        h = Math.min(height - 12, 262);
        x = (width - w) / 2;
        y = (height - h) / 2;
        top = y + 40;
        bottom = y + h - 9;
        columns = Math.max(1, (w - 24 + GAP) / (CARD_W + GAP));
        pin();
        var note = open();
        if (note == null && council()) {
            filter = Filter.ALL;
            pin();
            return;
        }
        if (note == null) {
            addRenderableWidget(new Plank(x + w - 86, y + 2, 78, 15, "Reputation", false, () -> ClientPayloads.intent("reputation", "open")));
            var filters = java.util.Arrays.stream(Filter.values()).filter(f -> f == Filter.ALL || (dark() ? has(f) : f != Filter.DARK)).toArray(Filter[]::new);
            if (!java.util.Arrays.asList(filters).contains(filter)) {
                filter = Filter.ALL;
                pin();
            }
            int bx = x + 10, room = w - 20;
            int[] widths = MenuLayout.tabWidths(room, filters.length);
            for (int i = 0; i < filters.length; i++) {
                var f = filters[i];
                addRenderableWidget(new Plank(bx, y + 21, widths[i] - 2, 15, f.label, f == filter, () -> {
                    filter = f;
                    scroll = 0;
                    rebuildWidgets();
                }));
                bx += widths[i];
            }
            return;
        }
        int px = sheetX(), py = sheetY(), pw = sheetW(), ph = sheetH();
        String action = action(note);
        int bw = action.isEmpty() ? 0 : Math.max(96, font.width(action) + 16);
        if (bw > 0) addRenderableWidget(new Plank(px + pw / 2 - bw - 3, py + ph - 24, bw, 17, action, true,
                () -> ClientPayloads.intent(council() ? "council_board" : "guild_board", note.getString("key"))));
        addRenderableWidget(new Plank(bw > 0 ? px + pw / 2 + 3 : px + pw / 2 - 40, py + ph - 24, 80, 17, "Pin it back", false, () -> {
            reading = "";
            rebuildWidgets();
        }));
        if (note.getInt("state") == TAKEN && (note.getString("kind").equals("contract") || note.getString("kind").equals("dark"))) addRenderableWidget(new Plank(px + pw - 66, py + ph - 43, 58, 15, "Give it up", false, () -> {
            ClientPayloads.intent(council() ? "council_board" : "guild_board", "drop|" + note.getString("key").substring(6));
            reading = "";
            rebuildWidgets();
        }));
    }

    /** The notes of the chosen kind: what can be handed in first, then what is taken, then what suits the player best. */
    private void pin() {
        shown.clear();
        int mine = data.getInt("rating");
        for (var t : data.getList("notes", Tag.TAG_COMPOUND)) if (filter == Filter.ALL || filter.kind.equals(((CompoundTag) t).getString("kind"))) shown.add((CompoundTag) t);
        shown.sort(Comparator.comparingInt((CompoundTag n) -> switch (n.getInt("state")) {
            case READY -> 0;
            case FREE -> n.getBoolean("s_rank") || n.getString("kind").equals("dark") ? 1 : n.getInt("rating") > mine ? 3 : 2;
            case DONE -> 4;
            default -> quest(n) ? 1 : 2;
        }).thenComparingInt(n -> n.getInt("rating") > mine ? n.getInt("rating") : -n.getInt("rating")));
        int rows = (shown.size() + columns - 1) / columns;
        maxScroll = Math.max(0, rows * (CARD_H + GAP) + 6 - (bottom - top));
        scroll = Math.clamp(scroll, 0, maxScroll);
    }

    private static boolean quest(CompoundTag n) {
        return n.getString("key").startsWith("quest|");
    }

    private CompoundTag open() {
        if (reading.isEmpty()) return null;
        for (var t : data.getList("notes", Tag.TAG_COMPOUND)) if (name((CompoundTag) t).equals(reading)) return (CompoundTag) t;
        return null;                                                    // handed in for good, or somebody else was faster
    }

    private String action(CompoundTag n) {
        return switch (n.getInt("state")) {
            case FREE -> n.getInt("rating") > data.getInt("rating") ? "Take it anyway" : council() ? "Take this mission" : n.getString("kind").equals("dark") ? "Take this job" : "Take this request";
            case READY -> "Hand it in";
            case TAKEN -> quest(n) ? "Follow this quest" : "";
            default -> "";
        };
    }

    private int sheetW() {
        return Math.min(w - 24, 250);
    }

    private int sheetH() {
        return h - 34;
    }

    private int sheetX() {
        return x + (w - sheetW()) / 2;
    }

    private int sheetY() {
        return y + 25;
    }

    // ---- drawing ----

    /** The board is part of the background: {@code Screen.render} blurs everything that was drawn before it. */
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        super.renderBackground(g, mx, my, partial);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, dark() ? 0xff0c0810 : WOOD_DARK);
        g.fill(x, y, x + w, y + h, dark() ? 0xff2a2030 : WOOD);
        g.fill(x, y, x + w, y + 1, dark() ? 0xff5a3a78 : WOOD_LIGHT);
        g.fill(x + 6, y + 18, x + w - 6, y + h - 6, dark() ? 0xff0c0810 : WOOD_DARK);
        for (int cx = x + 7; cx < x + w - 7; cx += 64)
            for (int cy = y + 19; cy < y + h - 7; cy += 64)
                g.blit(CORK, cx, cy, 0, 0, Math.min(64, x + w - 7 - cx), Math.min(64, y + h - 7 - cy), 64, 64);
        if (dark()) {                                                    // scorched cork in violet light
            g.fillGradient(x + 7, y + 19, x + w - 7, y + h - 7, 0xb0180c24, 0xd0301040);
            for (int i = 0; i < 9; i++) {                                // claw marks
                int cx = x + 20 + Math.floorMod(i * 97, w - 60), cy = y + 60 + Math.floorMod(i * 53, h - 100);
                for (int k = 0; k < 14; k++) g.fill(cx + k / 2 + i % 3 * 5, cy + k, cx + k / 2 + i % 3 * 5 + 1, cy + k + 2, 0x60a060d0);
            }
        }
        String title = data.getString("guild").isEmpty() ? getTitle().getString() : data.getString("guild") + (council() ? " · Missions" : dark() ? " · Dark Jobs ☠" : " · Quest Board");
        int tw = font.width(title) + 20;
        g.fill(x + (w - tw) / 2 - 1, y + 2, x + (w + tw) / 2 + 1, y + 17, WOOD_DARK);
        g.fill(x + (w - tw) / 2, y + 3, x + (w + tw) / 2, y + 16, dark() ? 0xffb488e0 : 0xffe8be5c);
        g.drawString(font, title, x + (w - font.width(title)) / 2, y + 6, INK, false);
        if (council() && open() == null) {
            String rank = data.getString("rank");
            g.drawString(font, rank, x + (w - font.width(rank)) / 2, y + 25, 0xffc8e4ff, true);
        }
        g.drawString(font, "Your rating: " + data.getInt("rating"), x + 9, y + 6, 0xffffe3ac, false);
        var note = open();
        if (note != null) {
            sheet(g, note);
            return;
        }
        g.enableScissor(x + 7, top, x + w - 7, bottom);
        if (shown.isEmpty()) {
            String none = "Nothing pinned here right now.";
            g.drawString(font, none, x + (w - font.width(none)) / 2, (top + bottom) / 2 - 4, dark() ? 0xffd8b8f0 : INK, false);
        }
        for (int i = 0; i < shown.size(); i++) {
            int cx = cardX(i), cy = cardY(i);
            if (cy + CARD_H + 4 < top || cy - 4 > bottom) continue;
            card(g, shown.get(i), cx, cy, my >= top && my < bottom && mx >= cx && mx < cx + CARD_W && my >= cy && my < cy + CARD_H);
        }
        g.disableScissor();
        if (maxScroll > 0) {
            int track = bottom - top, knob = Math.max(16, track * track / (track + maxScroll));
            int ky = top + (track - knob) * scroll / maxScroll;
            g.fill(x + w - 11, top, x + w - 8, bottom, SHADOW);
            g.fill(x + w - 11, ky, x + w - 8, ky + knob, WOOD_LIGHT);
        }
    }

    private int cardX(int i) {
        int row = columns * CARD_W + (columns - 1) * GAP;
        return x + (w - row) / 2 - 2 + (i % columns) * (CARD_W + GAP) + jitter(i, 5);
    }

    private int cardY(int i) {
        return top + 4 + (i / columns) * (CARD_H + GAP) - scroll + jitter(i, 11);
    }

    /** Nobody pins papers in a perfectly straight row. */
    private static int jitter(int i, int salt) {
        return Math.floorMod(i * 7 + salt * 3 + i / 3, 5) - 2;
    }

    private void paper(GuiGraphics g, int cx, int cy, int pw, int ph, int look, boolean dim) {
        g.fill(cx + 2, cy + 3, cx + pw + 3, cy + ph + 3, SHADOW);
        g.fill(cx, cy, cx + pw, cy + ph, 0xff96764e);
        g.fill(cx + 1, cy + 1, cx + pw - 1, cy + ph - 1, dim ? 0xffc9b48c : PAPERS[Math.floorMod(look, PAPERS.length)]);
        int pin = PINS[Math.floorMod(look / 3, PINS.length)], mid = cx + pw / 2;
        g.fill(mid - 2, cy - 2, mid + 2, cy + 2, pin);
        g.fill(mid - 1, cy - 2, mid, cy - 1, 0xffffffff);
    }

    private static int kindColour(String kind) {
        return switch (kind) {
            case "contract" -> 0xffb8402f;
            case "job" -> 0xff3a62a8;
            case "side" -> 0xff3c8a52;
            case "dark" -> 0xff2a1830;
            case "guild" -> 0xffb8862a;
            default -> 0xff7b4cb8;
        };
    }

    private void card(GuiGraphics g, CompoundTag n, int cx, int cy, boolean hover) {
        int state = n.getInt("state");
        if (hover) g.fill(cx - 1, cy - 1, cx + CARD_W + 1, cy + CARD_H + 1, 0xffffe28a);
        else if (n.getBoolean("s_rank")) g.fill(cx - 1, cy - 1, cx + CARD_W + 1, cy + CARD_H + 1, 0xffffc94a);
        paper(g, cx, cy, CARD_W, CARD_H, name(n).hashCode(), state == DONE);
        if (n.getString("kind").equals("dark") || n.getBoolean("cursed")) g.fill(cx + 1, cy + 1, cx + CARD_W - 1, cy + CARD_H - 1, 0x60502070);
        g.fill(cx + 1, cy + CARD_H - 3, cx + CARD_W - 1, cy + CARD_H - 1, kindColour(n.getString("kind")));
        int ty = cy + 5;
        var lines = MenuLayout.wrap(n.getString("title"), CARD_W - 10, font::width);
        for (int i = 0; i < Math.min(3, lines.size()); i++, ty += 9)
            g.drawString(font, i == 2 && lines.size() > 3 ? MenuLayout.fit(lines.get(i) + " …", CARD_W - 10, font::width) : lines.get(i), cx + 5, ty, state == DONE ? MUTED : INK, false);
        int by = cy + CARD_H - 13;
        String left = switch (state) {
            case READY -> "Hand it in!";
            case DONE -> "Done";
            case TAKEN -> progress(n);
            default -> n.getInt("jewel") > 0 ? com.arcaneguilds.land.Jewels.amount(n.getInt("jewel")) : "";
        };
        if (state == FREE && n.getBoolean("cursed")) left = "Cursed · " + left;
        g.drawString(font, MenuLayout.fit(left, CARD_W - 32, font::width), cx + 5, by, state == READY ? GREEN : state == FREE ? GOLD : MUTED, false);
        if (n.getInt("rating") > 0) {
            String r = (n.getBoolean("s_rank") ? "S " : n.getBoolean("boss") ? "☠ " : "") + n.getInt("rating");
            g.drawString(font, r, cx + CARD_W - 5 - font.width(r), by, n.getInt("rating") > data.getInt("rating") ? RED : MUTED, false);
        }
    }

    private static String progress(CompoundTag n) {
        var tasks = n.getList("tasks", Tag.TAG_COMPOUND);
        for (int i = 0; i < tasks.size(); i++) {
            var t = tasks.getCompound(i);
            if (t.getInt("have") < t.getInt("need")) return (quest(n) ? "Taken · " : "") + t.getInt("have") + "/" + t.getInt("need");
        }
        return quest(n) ? "Taken" : "";
    }

    /** One request, taken down to read. */
    private void sheet(GuiGraphics g, CompoundTag n) {
        int px = sheetX(), py = sheetY(), pw = sheetW(), ph = sheetH(), left = px + 14, room = pw - 28, end = py + ph - 28;
        paper(g, px, py, pw, ph, name(n).hashCode(), false);
        g.fill(px + 1, py + 1, px + pw - 1, py + 4, kindColour(n.getString("kind")));
        int ty = py + 11;
        for (String l : MenuLayout.wrap(n.getString("title"), room, font::width)) {
            g.drawString(font, l, px + (pw - font.width(l)) / 2, ty, INK, false);
            ty += 10;
        }
        String client = n.getString("client");
        if (!n.getString("rank").isEmpty()) client += ", for " + n.getString("rank") + "s";
        if (!client.isEmpty()) {
            String l = MenuLayout.fit((council() ? "From: " : "Asked for by: ") + client, room, font::width);
            g.drawString(font, l, px + (pw - font.width(l)) / 2, ty + 1, MUTED, false);
            ty += 11;
        }
        g.fill(left, ty + 2, px + pw - 14, ty + 3, 0xffb89a6a);
        ty += 7;
        for (String l : MenuLayout.wrap(com.arcaneguilds.core.KeyText.local(n.getString("text")), room, font::width)) {
            if (ty > end - 44) break;
            g.drawString(font, l, left, ty, INK, false);
            ty += 10;
        }
        ty += 4;
        var tasks = n.getList("tasks", Tag.TAG_COMPOUND);
        for (int i = 0; i < tasks.size() && ty < end - 32; i++) {
            var t = tasks.getCompound(i);
            boolean done = t.getInt("have") >= t.getInt("need");
            String count = t.getInt("need") > 1 ? "  " + t.getInt("have") + "/" + t.getInt("need") : "";
            String l = MenuLayout.fit((done ? "✔ " : "• ") + com.arcaneguilds.core.KeyText.local(t.getString("text")), room - font.width(count), font::width);
            g.drawString(font, l + count, left, ty, done ? GREEN : INK, false);
            ty += 10;
        }
        int rating = n.getInt("rating");
        ty = end - 24;
        if (rating > 0) {
            boolean hard = rating > data.getInt("rating");
            g.drawString(font, "Power rating " + rating + (hard ? " · harder than you are used to" : ""), left, ty, hard ? RED : MUTED, false);
        }
        ty += 10;
        String foot = n.getInt("state") == DONE ? "Done. A new one goes up at the next reset."
                : !n.getString("to").isEmpty() ? "Hand it in: " + n.getString("to") : n.getString("reward").isEmpty() ? "" : "Reward: " + n.getString("reward");
        for (var l : MenuLayout.wrap(foot, room, font::width).stream().limit(2).toList()) {
            g.drawString(font, l, left, ty, n.getInt("state") == DONE ? MUTED : GOLD, false);
            ty += 9;
        }
    }

    // ---- the mouse ----

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (open() != null) {
            if (mx < sheetX() || mx > sheetX() + sheetW() || my < sheetY() || my > sheetY() + sheetH()) {
                reading = "";
                rebuildWidgets();
                return true;
            }
            return false;
        }
        if (my < top || my >= bottom) return false;
        for (int i = 0; i < shown.size(); i++) {
            int cx = cardX(i), cy = cardY(i);
            if (mx < cx || mx >= cx + CARD_W || my < cy || my >= cy + CARD_H) continue;
            reading = name(shown.get(i));
            Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 1.1f));
            rebuildWidgets();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (open() != null) return false;
        scroll = Math.clamp(scroll - (int) Math.signum(sy) * 22, 0, maxScroll);
        return true;
    }

    /** Escape pins a note back first, then leaves the board. */
    @Override
    public void onClose() {
        if (open() == null) {
            super.onClose();
            return;
        }
        reading = "";
        rebuildWidgets();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** A wooden button. */
    private static final class Plank extends Button {
        private final boolean lit;

        Plank(int x, int y, int w, int h, String label, boolean lit, Runnable action) {
            super(x, y, w, h, Component.literal(label), b -> action.run(), DEFAULT_NARRATION);
            this.lit = lit;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            var font = Minecraft.getInstance().font;
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            g.fill(x, y, x + w, y + h, WOOD_DARK);
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, isHoveredOrFocused() ? 0xffffebbc : lit ? 0xffe8be5c : 0xffd9b98a);
            String text = MenuLayout.fit(getMessage().getString(), w - 6, font::width);
            g.drawString(font, text, x + (w - font.width(text)) / 2, y + (h - 8) / 2, INK, false);
        }
    }
}
