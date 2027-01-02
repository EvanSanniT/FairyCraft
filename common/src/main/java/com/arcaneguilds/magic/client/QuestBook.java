package com.arcaneguilds.magic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Step 4.3: the Quest Book (K menu, Quests tab) and the tracked quest line on the HUD.
 *
 * <p>Left: chapters (the story first, then side, tutorial and repeatable ones; the next locked story chapter shows
 * as a title only). Right: the chosen chapter as a node map: each quest a node at its {@code x, y} from the data,
 * lines from each quest to the ones it requires, colour by state (locked grey, offered gold, active accent, done
 * green), bosses as a bigger diamond. Hover a node for its tasks, progress and reward; click an active one to
 * follow it on the HUD.
 */
public final class QuestBook {
    private QuestBook() {}

    /** The last book the server sent. */
    static CompoundTag book = new CompoundTag();
    static String chapter = "";
    static int listScroll;
    static final java.util.Set<String> dismissedLeads = new java.util.HashSet<>();

    static final int LOCKED = 0xff786040, OFFERED = 0xffc9922a, DONE = 0xff4e8a3a;
    /** One map unit in the data is this many pixels before fitting the panel. */
    static final int GRID = 28, GRID_WIDE = 88;

    static void receive(CompoundTag t) {
        book = t.copy();
        var chapters = chapters();
        boolean known = false;
        for (int i = 0; i < chapters.size(); i++) if (chapters.getCompound(i).getString("id").equals(chapter)) known = true;
        if (!known) chapter = defaultChapter();
    }

    static ListTag chapters() {
        return book.getList("chapters", Tag.TAG_COMPOUND);
    }

    /** The chapter holding the tracked quest, else the first open story chapter with something left to do. */
    static String defaultChapter() {
        var chapters = chapters();
        String track = book.getString("track");
        for (int i = 0; i < chapters.size(); i++) {
            var c = chapters.getCompound(i);
            if (!track.isBlank() && track.startsWith(c.getString("id") + "/")) return c.getString("id");
        }
        for (int i = 0; i < chapters.size(); i++) {
            var c = chapters.getCompound(i);
            if (!c.getBoolean("open") || c.getString("kind").equals("trip")) continue;
            var nodes = c.getList("nodes", Tag.TAG_COMPOUND);
            for (int n = 0; n < nodes.size(); n++) if (nodes.getCompound(n).getInt("state") != 3) return c.getString("id");
        }
        return chapters.isEmpty() ? "" : chapters.getCompound(0).getString("id");
    }

    interface Clicks {
        void add(int x, int y, int w, int h, Runnable action);
    }

    /** Draws the tab inside {@code x0..x1, y0..y1}; returns a tooltip for the node under the mouse, or null. */
    static List<Component> draw(GuiGraphics g, Font font, int x0, int y0, int x1, int y1, int mx, int my, int accent,
                                Clicks clicks) {
        int ink = PlayerMenuScreen.INK, muted = PlayerMenuScreen.MUTED;
        g.fill(x0, y0, x1, y1, PlayerMenuScreen.FRAME);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, PlayerMenuScreen.SHEET);
        boolean hidden = ClientPayloads.state.getBoolean("quest_hidden");
        String toggle = hidden ? "[Show tracker]" : "[Hide tracker]";
        int width = font.width(toggle), toggleX = x1 - width - 6;
        boolean hoverToggle = mx >= toggleX && mx < toggleX + width && my >= y1 - 15 && my < y1 - 4;
        g.drawString(font, toggle, toggleX, y1 - 14, hoverToggle ? PlayerMenuScreen.ACCENT : ink, false);
        clicks.add(toggleX, y1 - 15, width, 11, () -> {
            var player = Minecraft.getInstance().player;
            if (player != null) player.connection.sendCommand("guide hints");
        });
        var chapters = chapters();
        if (chapters.isEmpty()) {
            String msg = "No quests yet. Choose your magic first, then come back here.";
            var lines = MenuLayout.wrap(msg, x1 - x0 - 30, font::width);
            int cy = (y0 + y1) / 2 - lines.size() * 5;
            for (String l : lines) {
                g.drawString(font, l, (x0 + x1 - font.width(l)) / 2, cy, ink, false);
                cy += 10;
            }
            return null;
        }
        // chapter list
        int listW = Math.min(118, (x1 - x0) / 3);
        int lx = x0 + 5, ly = y0 + 5;
        g.fill(x0 + listW + 6, y0 + 1, x0 + listW + 7, y1 - 1, PlayerMenuScreen.FRAME);
        String lastKind = "";
        int rowsFit = (y1 - y0 - 10) / 12;
        int total = chapters.size();
        listScroll = Math.clamp(listScroll, 0, Math.max(0, total - rowsFit + 2));
        g.enableScissor(x0 + 1, y0 + 1, x0 + listW + 6, y1 - 1);
        int cy = ly - listScroll * 12;
        CompoundTag shown = null;
        List<Component> full = null;         // the whole name of a chapter whose name is cut in the list
        for (int i = 0; i < chapters.size(); i++) {
            var c = chapters.getCompound(i);
            String kind = c.getString("kind");
            if (!kind.equals(lastKind)) {
                g.drawString(font, heading(kind), lx, cy, muted, false);
                cy += 11;
                lastKind = kind;
            }
            boolean open = c.getBoolean("open");
            boolean on = c.getString("id").equals(chapter);
            if (on) {
                g.fill(lx - 2, cy - 2, x0 + listW + 4, cy + 10, PlayerMenuScreen.STRIP);
                shown = c;
            }
            String label = (open ? "" : "(locked) ") + c.getString("title");
            int done = 0, all = 0;
            var nodes = c.getList("nodes", Tag.TAG_COMPOUND);
            for (int n = 0; n < nodes.size(); n++) {
                all++;
                if (nodes.getCompound(n).getInt("state") == 3) done++;
            }
            String count = open && all > 0 ? done + "/" + all : "";
            FitText.line(g, font, label, lx + 4, cy, listW - 8 - font.width(count), open ? ink : LOCKED);
            if (font.width(label) > listW - 8 - font.width(count) && mx >= lx - 2 && mx < x0 + listW + 4 && my >= cy - 2 && my < cy + 10
                    && my > y0 && my < y1) full = List.of(Component.literal(label));
            if (!count.isEmpty()) g.drawString(font, count, x0 + listW + 2 - font.width(count), cy, muted, false);
            if (open) {
                String id = c.getString("id");
                int rowY = cy;
                if (rowY > y0 && rowY < y1 - 8) clicks.add(lx - 2, rowY - 2, listW, 12, () -> {
                    chapter = id;
                    dismissedLeads.clear();
                });
            }
            cy += 12;
        }
        g.disableScissor();
        // the map
        int mx0 = x0 + listW + 12, my0 = y0 + 6, mx1 = x1 - 6, my1 = y1 - 6;
        if (shown == null) return full;
        g.drawString(font, MenuLayout.fit(shown.getString("title") + " · power rating " + shown.getInt("rating"),
                mx1 - mx0, font::width), mx0, my0, ink, false);
        String summary = com.arcaneguilds.core.KeyText.local(shown.getString("summary"));
        int top = my0 + 12;
        if (!summary.isBlank()) {
            for (String l : MenuLayout.wrap(summary, mx1 - mx0, font::width).stream().limit(y1 - y0 > 130 ? 3 : 2).toList()) {
                g.drawString(font, l, mx0, top, muted, false);
                top += 10;
            }
        }
        top += 4;
        var nodes = shown.getList("nodes", Tag.TAG_COMPOUND);
        if (nodes.isEmpty()) return full;
        CompoundTag actionNode = null;
        for (int i = 0; i < nodes.size(); i++) {
            var n = nodes.getCompound(i);
            if (n.getBoolean("fieldReport")) {
                actionNode = n;
                break;
            }
            if (actionNode == null && n.getBoolean("fieldStart") && !dismissedLeads.contains(n.getString("id")))
                actionNode = n;
        }
        int stripH = actionNode == null ? 0 : 24;
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        for (int i = 0; i < nodes.size(); i++) {
            var n = nodes.getCompound(i);
            minX = Math.min(minX, n.getInt("x"));
            maxX = Math.max(maxX, n.getInt("x"));
            minY = Math.min(minY, n.getInt("y"));
            maxY = Math.max(maxY, n.getInt("y"));
        }
        int spanX = Math.max(1, maxX - minX), spanY = Math.max(1, maxY - minY);
        int areaW = mx1 - mx0 - 24, areaH = my1 - top - 22 - stripH;
        // Wide steps, so the names under the marks can be read; the rows keep room for names on two lines.
        int side = 34;
        double step = Math.min(GRID_WIDE, (areaW + 24 - 2 * side) / (double) spanX), stepY = Math.min(GRID + 14, areaH / (double) spanY);
        int ox = mx0 + (int) ((mx1 - mx0 - step * (maxX - minX)) / 2), oy = top + 8;
        Map<String, int[]> at = new HashMap<>();
        for (int i = 0; i < nodes.size(); i++) {
            var n = nodes.getCompound(i);
            at.put(n.getString("id"), new int[]{ox + (int) Math.round((n.getInt("x") - minX) * step),
                    oy + (int) Math.round((n.getInt("y") - minY) * stepY)});
        }
        // Papers that don't follow from one another are a list with their whole names, as long as they fit.
        int rows = Math.max(1, areaH / 15), columns = (nodes.size() + rows - 1) / rows, wide = (mx1 - mx0) / Math.max(1, columns);
        boolean list = nodes.size() > 1 && columns <= 2;
        for (int i = 0; i < nodes.size(); i++) for (var before : nodes.getCompound(i).getList("requires", Tag.TAG_STRING)) list &= !at.containsKey(before.getAsString());
        if (list) for (int i = 0; i < nodes.size(); i++)
            at.put(nodes.getCompound(i).getString("id"), new int[]{mx0 + 8 + i / rows * wide, top + 8 + i % rows * 15});
        for (int i = 0; i < nodes.size(); i++) {
            var n = nodes.getCompound(i);
            int[] b = at.get(n.getString("id"));
            var req = n.getList("requires", Tag.TAG_STRING);
            for (int r = 0; r < req.size(); r++) {
                int[] a = at.get(req.getString(r));
                if (a != null) line(g, a[0], a[1], b[0], b[1], n.getInt("state") == 0 ? LOCKED : muted);
            }
        }
        List<Component> tip = null;
        String track = book.getString("track");
        for (int i = 0; i < nodes.size(); i++) {
            var n = nodes.getCompound(i);
            int[] p = at.get(n.getString("id"));
            int state = n.getInt("state");
            int colour = switch (state) {
                case 1 -> OFFERED;
                case 2 -> accent;
                case 3 -> DONE;
                default -> LOCKED;
            };
            int r = n.getBoolean("boss") ? 7 : 5;
            diamond(g, p[0], p[1], r + 1, PlayerMenuScreen.INK);
            diamond(g, p[0], p[1], r, colour);
            if (n.getString("id").equals(track)) diamond(g, p[0], p[1], 2, 0xffffffff);
            // A label may only use the room up to the nearest node on the same row, so neighbours never overlap.
            int room = 2 * Math.min(p[0] - mx0, mx1 - p[0]);
            room = Math.min(room, 90);
            for (int[] o : at.values())
                if (o != p && Math.abs(o[1] - p[1]) < font.lineHeight + 4) room = Math.min(room, Math.abs(o[0] - p[0]) - 6);
            room = Math.max(room, 20);
            if (list) {
                String title = MenuLayout.fit(n.getString("title"), wide - 24, font::width);
                int tw = font.width(title);
                g.drawString(font, title, p[0] + 12, p[1] - 4, state == 0 ? LOCKED : ink, false);
                int left = p[0] - r - 2;
                if (mx >= left && mx <= p[0] + 12 + tw && my >= p[1] - 7 && my <= p[1] + 7) tip = tooltip(n);
                if (state == 1 || state == 2) go(clicks, book, n, state, left, p[1] - 7, tw + 14 + r, 14);
                continue;
            }
            int tw = 0;
            if (state != 0 || n.getBoolean("boss")) {
                int nameY = p[1] + r + 3;
                for (String part : label(n.getString("title"), room, font)) {
                    tw = Math.max(tw, font.width(part));
                    g.drawString(font, part, p[0] - font.width(part) / 2, nameY, state == 0 ? LOCKED : ink, false);
                    nameY += 9;
                }
            }
            boolean hover = Math.abs(mx - p[0]) <= Math.max(r + 2, tw / 2) && my >= p[1] - r - 2 && my <= p[1] + r + 12;
            if (hover) tip = tooltip(n);
            if (state == 1 || state == 2) go(clicks, book, n, state, p[0] - Math.max(r + 2, tw / 2), p[1] - r - 2, Math.max(2 * r + 4, tw), 2 * r + 14);
        }
        var led = ClientPayloads.state.getCompound(ClientPayloads.state.getCompound("quest").isEmpty() ? "quest_next" : "quest");
        if (actionNode != null) {
            boolean report = actionNode.getBoolean("fieldReport");
            boolean routeChoice = !report && actionNode.getBoolean("routeChoice");
            String actionId = actionNode.getString("id");
            long reportPeriod = actionNode.getLong("reportPeriod");
            String actionText = report
                    ? Component.translatable(actionNode.getString("actionKey").isEmpty()
                            ? "quest.arcaneguilds.flow.report_here" : actionNode.getString("actionKey")).getString()
                    : Component.translatable(actionNode.getString("actionKey")).getString();
            String leadLine = report
                    ? Component.translatable("quest.arcaneguilds.flow.hud_ready").getString()
                    : Component.translatable(actionNode.getString("leadKey")).getString();
            int sy = my1 - 44;
            g.fill(mx0, sy - 2, mx1, sy + 21, PlayerMenuScreen.STRIP);
            g.drawString(font, MenuLayout.fit(leadLine, mx1 - mx0 - 6, font::width), mx0 + 3, sy, ink, false);
            String primary = "[" + actionText + "]";
            int pw = font.width(primary), bx = mx0 + 3, by = sy + 11;
            boolean overP = mx >= bx && mx < bx + pw && my >= by - 1 && my < by + 9;
            g.drawString(font, primary, bx, by, overP ? PlayerMenuScreen.ACCENT : 0xff256330, false);
            clicks.add(bx, by - 1, pw, 10, () -> {
                if (report) {
                    ClientPayloads.intent("quest_report", reportPeriod > 0 ? actionId + "@" + reportPeriod : actionId);
                } else {
                    dismissedLeads.remove(actionId);
                    ClientPayloads.intent("quest_continue", routeChoice ? actionId + "@horde" : actionId);
                }
            });
            int nextX = bx + pw + 8;
            if (routeChoice) {
                String alt = "[" + Component.translatable("quest.arcaneguilds.flow.silence_drums").getString() + "]";
                int aw = font.width(alt);
                boolean overA = mx >= nextX && mx < nextX + aw && my >= by - 1 && my < by + 9;
                g.drawString(font, alt, nextX, by, overA ? PlayerMenuScreen.ACCENT : 0xff1e567a, false);
                clicks.add(nextX, by - 1, aw, 10, () -> {
                    dismissedLeads.remove(actionId);
                    ClientPayloads.intent("quest_continue", actionId + "@seal");
                });
                nextX += aw + 8;
            }
            if (!report) {
                String later = "[" + Component.translatable("quest.arcaneguilds.flow.save_later").getString() + "]";
                int lw2 = font.width(later);
                boolean overL = mx >= nextX && mx < nextX + lw2 && my >= by - 1 && my < by + 9;
                g.drawString(font, later, nextX, by, overL ? PlayerMenuScreen.ACCENT : muted, false);
                clicks.add(nextX, by - 1, lw2, 10, () -> dismissedLeads.add(actionId));
            }
        }
        if (led.contains("tx")) {                                           // the free ride to where the quest leads
            String go = "[Take me there]";
            int gy = my1 - 20, gw = font.width(go);
            boolean over = mx >= mx0 && mx < mx0 + gw && my >= gy - 1 && my < gy + 9;
            g.drawString(font, go, mx0, gy, over ? PlayerMenuScreen.ACCENT : 0xff256330, false);
            clicks.add(mx0, gy - 1, gw, 10, () -> {
                var mc = Minecraft.getInstance();
                mc.setScreen(null);
                if (mc.player != null) mc.player.connection.sendCommand("drive");
            });
        }
        if (led.contains("tx")) {                                           // step 4.11: map pin for the tracked quest
            String pin = "[Pin on map]";
            int pw = font.width(pin), px = mx1 - pw, py = my1 - 20;
            boolean over = mx >= px && mx < px + pw && my >= py - 1 && my < py + 9;
            g.drawString(font, pin, px, py, over ? PlayerMenuScreen.ACCENT : 0xff7a5008, false);
            clicks.add(px, py - 1, pw, 10, QuestBook::pinOnMap);
        }
        int footerWidth = Math.max(0, toggleX - mx0 - 5);
        String rating = "Your power rating: " + book.getInt("rating");
        if (font.width(rating) > footerWidth) rating = "Power: " + book.getInt("rating");
        String foot = MenuLayout.fit(rating, footerWidth, font::width);
        for (String key : new String[] {" · click a gold quest", " · click a gold quest to go for it"})
            if (font.width(rating + key) <= footerWidth) foot = rating + key;
        g.drawString(font, foot, mx0, my1 - 8, muted, false);
        return tip == null ? full : tip;
    }

    /** A quest's name on at most two lines of {@code room} pixels; only what still doesn't fit is cut. */
    static List<String> label(String title, int room, net.minecraft.client.gui.Font font) {
        var lines = MenuLayout.wrap(title, room, font::width);
        if (lines.size() <= 2) return lines.stream().map(l -> MenuLayout.fit(l, room, font::width)).toList();
        String rest = String.join(" ", lines.subList(1, lines.size()));
        return List.of(MenuLayout.fit(lines.get(0), room, font::width), MenuLayout.fit(rest, room, font::width));
    }

    static String heading(String kind) {
        return switch (kind) {
            case "trip" -> "One trip";
            case "story" -> "Story";
            case "tutorial" -> "How it works";
            case "daily" -> "Daily jobs";
            case "weekly" -> "Weekly jobs";
            default -> "Side stories";
        };
    }

    static List<Component> tooltip(CompoundTag n) {
        var out = new ArrayList<Component>();
        out.add(Component.literal(n.getString("title")).withStyle(s -> s.withColor(0xffe0b0).withBold(true)));
        String giver = n.getString("giver");
        out.add(Component.literal("Power rating " + n.getInt("rating") + (giver.isBlank() ? "" : " · from the " + giver))
                .withStyle(s -> s.withColor(0xaaaaaa)));
        if (!n.getString("place").isBlank()) out.add(Component.literal("Leads to " + n.getString("place")).withStyle(s -> s.withColor(0x8fd0ff)));
        if (!n.getString("summary").isBlank()) out.add(com.arcaneguilds.core.KeyText.of(n.getString("summary")));
        int state = n.getInt("state");
        if (state != 0) {
            if (n.getBoolean("fieldReport"))
                out.add(Component.translatable("quest.arcaneguilds.flow.hud_ready").withStyle(s -> s.withColor(0x7fcf6a)));
            else if (n.getBoolean("fieldStart") && !n.getString("actionKey").isEmpty())
                out.add(Component.translatable(n.getString("actionKey")).withStyle(s -> s.withColor(0xffd75e)));
            else if (state == 1) out.add(Component.literal("Click to go for it. The arrow shows the way.").withStyle(s -> s.withColor(0xffd75e)));
            var tasks = n.getList("tasks", Tag.TAG_COMPOUND);
            for (int i = 0; i < tasks.size(); i++) {
                var t = tasks.getCompound(i);
                boolean done = t.getInt("have") >= t.getInt("need");
                String count = t.getInt("need") > 1 ? " " + t.getInt("have") + "/" + t.getInt("need") : "";
                out.add(com.arcaneguilds.core.KeyText.of((done ? "✔ " : "• ") + t.getString("text") + count)
                        .withStyle(s -> s.withColor(done ? 0x7fcf6a : 0xffffff)));
            }
        } else {
            out.add(Component.literal("Locked: finish the quests before it first.").withStyle(s -> s.withColor(0xaaaaaa)));
        }
        if (!n.getString("reward").isBlank())
            out.add(Component.literal("Reward: " + n.getString("reward")).withStyle(s -> s.withColor(0xf0c060)));
        int rematchBest = n.getInt("rematch_best");
        if (rematchBest > 0) {
            String lbl = com.arcaneguilds.quest.BossRematchRules.label(rematchBest);
            if (!lbl.isBlank()) {
                out.add(Component.literal("Best rematch beaten: " + lbl).withStyle(s -> s.withColor(0xc59aff)));
            }
        }
        return out;
    }

    static void diamond(GuiGraphics g, int cx, int cy, int r, int colour) {
        for (int dy = -r; dy <= r; dy++) {
            int half = r - Math.abs(dy);
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, colour);
        }
    }

    /** A 1-pixel line made of short steps (GuiGraphics has no line primitive). */
    static void line(GuiGraphics g, int x0, int y0, int x1, int y1, int colour) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps == 0) return;
        for (int i = 0; i <= steps; i += 1) {
            int x = x0 + (x1 - x0) * i / steps, y = y0 + (y1 - y0) * i / steps;
            g.fill(x, y, x + 1, y + 1, colour);
        }
    }

    /** Look bench: the first story chapter with two quests done and the third under way. */
    static void benchSample() {
        var catalog = com.arcaneguilds.quest.QuestCatalog.active();
        var log = new CompoundTag();
        var done = new CompoundTag();
        var active = new CompoundTag();
        var story = catalog.story();
        if (!story.isEmpty()) {
            var quests = catalog.quests(story.get(0));
            for (int i = 0; i < quests.size(); i++) {
                if (i < 2) done.putLong(quests.get(i).id(), 1);
                else if (i == 2) {
                    int[] prog = new int[quests.get(i).tasks().size()];
                    if (prog.length > 0) prog[0] = quests.get(i).tasks().get(0).need();
                    active.putIntArray(quests.get(i).id(), prog);
                    log.putString("track", quests.get(i).id());
                }
            }
        }
        log.put("done", done);
        log.put("active", active);
        var sample = com.arcaneguilds.quest.Quests.book(catalog, log, 6);
        var chapters = sample.getList("chapters", Tag.TAG_COMPOUND);
        if (!chapters.isEmpty()) {    // and a trip: the same quests as one list
            var trip = chapters.getCompound(0).copy();
            trip.putString("id", "trip:0");
            trip.putString("title", "Rosehaven");
            trip.putString("kind", "trip");
            trip.putString("summary", "3 quests lead to this part of the world. Fetch them first, then do them all in one trip.");
            var nodes = trip.getList("nodes", Tag.TAG_COMPOUND);
            while (nodes.size() > 3) nodes.remove(3);
            for (int i = 0; i < nodes.size(); i++) for (String key : List.of("requires", "fieldReport", "fieldStart")) nodes.getCompound(i).remove(key);
            chapters.add(0, trip);
        }
        receive(sample);
    }

    // ------------------------------------------------------------------ HUD

    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    /** Step 4.11: an arrow and the distance to the tracked quest's next place, or "" when it has none. */
    static String direction(Minecraft mc, CompoundTag q) {
        if (!q.contains("tx") || mc.player == null || mc.level == null) return "";
        if (!mc.level.dimension().location().toString().equals(q.getString("tdim")))
            return "In " + dimName(q.getString("tdim"));
        double dx = q.getInt("tx") + .5 - mc.player.getX(), dz = q.getInt("tz") + .5 - mc.player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < 4) return "You're here";
        double yaw = Math.toDegrees(Math.atan2(-dx, dz));
        double rel = net.minecraft.util.Mth.wrapDegrees(yaw - mc.player.getYRot());
        int i = Math.floorMod((int) Math.round(rel / 45.0), 8);
        int dy = q.getInt("ty") - mc.player.getBlockY();
        String height = Math.abs(dy) < 8 ? "" : dy > 0 ? " (up " + dy + ")" : " (down " + -dy + ")";
        return (ClientPayloads.arrowsVisible() ? ARROWS[i] + " " : "") + (int) dist + " blocks" + height;
    }

    /** Whether the free ride ({@code /drive}) goes to the tracked place from here: far off in the Overworld, or in or out of the Spirit World. */
    private static boolean rides(Minecraft mc, CompoundTag q) {
        if (!q.contains("tx") || mc.player == null || mc.level == null) return false;
        String here = mc.level.dimension().location().toString(), there = q.getString("tdim"), spirits = "arcaneguilds:spirit_world";
        if (!here.equals(there)) return here.equals(spirits) || there.equals(spirits);
        return here.equals("minecraft:overworld")
                && Math.hypot(q.getInt("tx") - mc.player.getX(), q.getInt("tz") - mc.player.getZ()) >= com.arcaneguilds.quest.Rides.FAR;
    }

    /** Where a point in front of the camera lies on the screen: x, y, and 1 when it is in view or 0 when it is held at the edge. */
    static double[] onScreen(double right, double up, double ahead, double fov, int width, int height, int margin) {
        double f = height / 2.0 / Math.tan(Math.toRadians(fov) / 2), cx = width / 2.0, cy = height / 2.0;
        if (ahead > .1) {
            double x = cx + right / ahead * f, y = cy - up / ahead * f;
            if (x >= margin && x <= width - margin && y >= margin && y <= height - margin) return new double[]{x, y, 1};
        }
        // Out of view: on the edge, on the side one has to turn to. Behind counts as beside.
        double side = Math.abs(right) < 1e-6 ? 1 : Math.signum(right), turn = Math.toDegrees(Math.atan2(Math.abs(right), ahead));
        if (ahead > .1 && turn < Math.toDegrees(Math.atan(cx / f))) return new double[]{Math.clamp(cx + right / ahead * f, margin, width - margin), up > 0 ? margin : height - margin, 0};
        return new double[]{side > 0 ? width - margin : margin, Math.clamp(cy - up / Math.max(8, Math.hypot(right, ahead)) * f, margin, height * .62), 0};
    }

    /** A gold diamond over the place the quest leads to, or at the edge of the screen on the side it lies. */
    private static void marker(GuiGraphics g, Minecraft mc, CompoundTag q) {
        if (!q.contains("tx") || !mc.level.dimension().location().toString().equals(q.getString("tdim"))) return;
        var cam = mc.gameRenderer.getMainCamera();
        var to = new org.joml.Vector3f((float) (q.getInt("tx") + .5 - cam.getPosition().x), (float) (q.getInt("ty") + 3.2 - cam.getPosition().y),
                (float) (q.getInt("tz") + .5 - cam.getPosition().z));
        double dist = to.length();
        if (dist < 7) return;
        to.rotate(cam.rotation().conjugate(new org.joml.Quaternionf()));
        double[] at = onScreen(to.x, to.y, -to.z, mc.options.fov().get(), g.guiWidth(), g.guiHeight(), 26);
        int x = (int) Math.round(at[0]), y = (int) Math.round(at[1]);
        boolean seen = at[2] > 0;
        for (int r = 8; r >= 2; r -= 2) {
            int c = r == 8 ? 0xe0201408 : r == 2 ? 0xfffff4c8 : seen ? 0xffffc93c : 0xfff0a838;
            for (int i = -r; i <= r; i++) g.fill(x - r + Math.abs(i), y + i, x + r - Math.abs(i) + 1, y + i + 1, c);
        }
        if (!seen && (x <= 26 || x >= g.guiWidth() - 26)) {                              // a little arrowhead on the side to turn to
            int s = x <= 26 ? -1 : 1;
            for (int i = 0; i < 5; i++) g.fill(x + s * (11 + i), y - 4 + i, x + s * (11 + i) + 1, y + 5 - i, 0xffffd75e);
        }
        g.drawCenteredString(mc.font, (int) dist + " m", x, y + 11, 0xffffe9b0);
    }

    static String dimName(String id) {
        String path = id.substring(id.indexOf(':') + 1).replace("the_", "").replace('_', ' ');
        return path.isEmpty() ? id : Character.toUpperCase(path.charAt(0)) + path.substring(1);
    }

    /** Makes a quest clickable: one on offer leads to whoever gives it, one that is going is followed. */
    private static void go(Clicks clicks, CompoundTag book, CompoundTag n, int state, int x, int y, int w, int h) {
        String id = n.getString("id");
        clicks.add(x, y, w, h, () -> {
            ClientPayloads.intent(state == 1 ? "quest_take" : "quest_track", id);
            book.putString("track", id);
        });
    }

    /** Step 4.11: a Xaero's Minimap waypoint for the tracked quest's place (it turns this chat line into a button). */
    static void pinOnMap() {
        var mc = Minecraft.getInstance();
        var q = ClientPayloads.state.getCompound(ClientPayloads.state.getCompound("quest").isEmpty() ? "quest_next" : "quest");
        if (!q.contains("tx") || mc.player == null) return;
        String dim = q.getString("tdim");
        String container = switch (dim) {
            case "minecraft:overworld" -> "overworld";
            case "minecraft:the_nether" -> "the-nether";
            case "minecraft:the_end" -> "the-end";
            default -> "dim%" + dim.replace(':', '$');
        };
        String name = q.getString("title").replace(':', ' ');
        String initial = name.isEmpty() ? "Q" : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
        mc.gui.getChat().addMessage(Component.literal("xaero-waypoint:" + name + ":" + initial + ":" + q.getInt("tx")
                + ":" + q.getInt("ty") + ":" + q.getInt("tz") + ":6:false:0:Internal-" + container + "-waypoints"));
        mc.gui.getChat().addMessage(Component.literal("Quest place: " + q.getInt("tx") + " " + q.getInt("ty") + " "
                + q.getInt("tz") + " (" + dimName(dim) + ")").withStyle(st -> st.withColor(0xf0c060)));
    }

    /** The tracked quest, top right (under the Edolas journey panel when that is up), then a running world event. */
    static void hud(GuiGraphics g) {
        panelsLeft = JourneyHud.bottom > 0 ? JourneyHud.left : Integer.MAX_VALUE;
        panelsBottom = JourneyHud.bottom;
        if (!ClientPayloads.hintsVisible()) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen() || mc.screen != null) return;
        var font = mc.font;
        int y = Math.max(6, JourneyHud.bottom + 4);
        var q = ClientPayloads.state.getCompound("quest");
        boolean next = q.isEmpty();
        if (next) q = ClientPayloads.state.getCompound("quest_next");
        if (!q.isEmpty()) {
            String task = q.getString("task") + (q.contains("need") ? " " + q.getInt("have") + "/" + q.getInt("need") : "");
            var lines = new ArrayList<>(font.split(com.arcaneguilds.core.KeyText.of(task), HudMath.rightPanelWrapWidth(g.guiWidth(), 150)));
            String way = direction(mc, q);
            if (!way.isEmpty()) lines.add(Component.literal(way).withStyle(s -> s.withColor(0xf0c060)).getVisualOrderText());
            if (rides(mc, q)) lines.add((ClientEvents.RIDE.isUnbound() ? Component.translatable("quest.arcaneguilds.take_me_unbound")
                    : Component.translatable("quest.arcaneguilds.take_me", ClientEvents.glyph(ClientEvents.RIDE))).withStyle(s -> s.withColor(0x7fcf6a)).getVisualOrderText());
            if (ClientPayloads.arrowsVisible()) marker(g, mc, q);
            y = panel(g, (next ? "Next: " : "") + q.getString("title") + (q.contains("steps") ? " · step " + q.getInt("step") + "/" + q.getInt("steps") : ""), lines, y, 0xffc9922a, 0xfff0c060) + 4;
        }
        var ev = ClientPayloads.state.getCompound("world_event");     // step 4.11
        if (!ev.isEmpty()) {
            var lines = new ArrayList<net.minecraft.util.FormattedCharSequence>();
            int left = ev.getInt("left");
            boolean town = ev.contains("text");
            String count = town ? ev.getString("text") : ev.contains("faces") ? "Faces left: " + ev.getInt("faces") : "Wave " + ev.getInt("wave") + "/3";
            lines.add(Component.literal(count + ", " + left / 60 + ":" + String.format("%02d", left % 60) + " left")
                    .getVisualOrderText());
            String way = direction(mc, ev);
            if (!way.isEmpty()) lines.add(Component.literal(way).withStyle(s -> s.withColor(0xff9a7a)).getVisualOrderText());
            panel(g, (town ? "" : "World Event: ") + ev.getString("title"), lines, y, 0xffd8452b, 0xffff9a7a);
        }
    }

    /** Where the panels at the top right began and ended this frame. */
    private static int panelsLeft = Integer.MAX_VALUE, panelsBottom;

    /** Where a pop-up at the top starts so that it is in the middle, or beside the quest panels when they would cover it. */
    static int besides(GuiGraphics g, int wide, int y, int tall) {
        int x = (g.guiWidth() - wide) / 2;
        return y < panelsBottom && x + wide > panelsLeft - 4 ? Math.max(2, panelsLeft - 4 - wide) : x;
    }

    /** One HUD panel at the top right; returns its bottom. */
    static int panel(GuiGraphics g, String title, java.util.List<net.minecraft.util.FormattedCharSequence> lines, int y, int accent, int titleColour) {
        var font = Minecraft.getInstance().font;
        int width = font.width(title);
        for (var l : lines) width = Math.max(width, font.width(l));
        width += 10;
        int height = 6 + 11 + lines.size() * 10;
        int x = Math.max(2, g.guiWidth() - width - 6);
        panelsLeft = Math.min(panelsLeft, x);
        panelsBottom = Math.max(panelsBottom, y + height);
        g.fill(x, y, x + width, y + height, 0x90101018);
        g.fill(x, y, x + 2, y + height, accent);
        g.drawString(font, title, x + 6, y + 4, titleColour, true);
        int cy = y + 15;
        for (var l : lines) {
            g.drawString(font, l, x + 6, cy, 0xffe8e8e8, true);
            cy += 10;
        }
        return y + height;
    }
}
