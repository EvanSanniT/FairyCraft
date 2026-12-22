package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.*;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MagicChoiceScreen extends Screen {
    enum Page {
        BROWSE,
        DETAILS,
        SIGN,
        RECEIPT
    }

    private School.Path tab = School.Path.CASTER;
    private School school;
    private Page page = Page.BROWSE;
    private boolean waiting, stats;
    private int clock, preview = -100, retry, scroll, benchHoverSlot = -1;
    private int x, y, w, h, list;
    private boolean compact;

    public MagicChoiceScreen() {
        super(Component.literal("Magnolia Guild Ledger"));
    }

    /** Look-dev bench only: opens the Ledger preconfigured at a chosen school, page and costs toggle. */
    static MagicChoiceScreen benchPreview(School school, boolean stats, Page page) {
        return benchPreview(school, stats, page, -1);
    }

    static MagicChoiceScreen benchPreview(School school, boolean stats, Page page, int hoverSlot) {
        MagicChoiceScreen screen = new MagicChoiceScreen();
        screen.school = school;
        if (school != null) screen.tab = school.path;
        screen.stats = stats;
        screen.page = page;
        screen.benchHoverSlot = hoverSlot;
        return screen;
    }

    private void button(String label, int left, int top, int wide, Runnable action) {
        button(label, left, top, wide, 18, action);
    }

    private void button(String label, int left, int top, int wide, int tall, Runnable action) {
        addRenderableWidget(
                new Button(
                        left,
                        top,
                        wide,
                        tall,
                        Component.literal(label),
                        b -> action.run(),
                        supplier -> supplier.get()) {
                    @Override
                    protected void renderWidget(GuiGraphics g, int mx, int my, float part) {
                        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
                        boolean selected = label.startsWith("•") || label.startsWith("›");
                        boolean focus = isHoveredOrFocused();
                        g.fill(x, y, x + w, y + h, focus ? 0xff844922 : 0xff795c40);
                        g.fill(
                                x + 1,
                                y + 1,
                                x + w - 1,
                                y + h - 2,
                                selected ? 0xffe0b96d : focus ? 0xffffebbc : 0xffeed7af);
                        g.fill(x + 2, y + 2, x + 4, y + h - 3, selected ? 0xff8a412e : 0xffb68a54);
                        // No drop shadow: a dark shadow under dark ink smears the label (Evan, Dec 8).
                        String text = getMessage().getString();
                        int room = w - 12;
                        if (font.width(text) > room) text = text.replace("Transformation", "Transform");
                        int tw = font.width(text);
                        float k = tw > room ? room / (float) tw : 1f;
                        g.pose().pushPose();
                        g.pose().translate(x + 4 + (w - 4) / 2, y + (h - 1) / 2, 0);
                        g.pose().scale(k, k, 1f);
                        g.drawString(font, text, -tw / 2, -4, 0xff2a1d15, false);
                        g.pose().popPose();
                    }
                });
    }

    private void change(Page p) {
        page = p;
        rebuildWidgets();
    }

    private void pick(School s) {
        school = s;
        preview = -100;
        stats = false;
        change(compact ? Page.DETAILS : Page.BROWSE);
    }

    /** Step 2.8: a small role chip ("Attacker") starting at {@code x0}, drawn only if it ends before {@code limit}. */
    private void roleChip(GuiGraphics g, School school, int x0, int y, int limit) {
        var role = com.arcaneguilds.magic.MagicKits.role(school.id);
        if (role == com.arcaneguilds.magic.kit.MagicRole.NONE) return;
        int right = x0 + font.width(role.label) + 8;
        if (right > limit) return;
        g.fill(x0, y - 1, right, y + 10, 0xff000000 | role.colour);
        g.fill(x0 + 1, y, right - 1, y + 9, 0xff2b1d12);
        g.drawString(font, role.label, x0 + 4, y + 1, 0xff000000 | role.colour, false);
    }

    /** Step 2.8: " Attacker: hits harder ..." appended to a school's help line. */
    static String roleEdge(School school) {
        var role = com.arcaneguilds.magic.MagicKits.role(school.id);
        return role == com.arcaneguilds.magic.kit.MagicRole.NONE ? "" : " " + role.label + ": " + role.edge;
    }

    static String path(School.Path p) {
        return switch (p) {
            case CASTER -> "Caster";
            case HOLDER -> "Holder";
            case TRANSFORMATION -> "Transformation";
            case MISC -> "Misc";
        };
    }

    private String gear() {
        return switch (school) {
            case SWORD_MAGIC -> "Heaven’s Wheel blade";
            case CARD_MAGIC -> "Cana’s enchanted deck";
            case GUNS_MAGIC -> "Alzack’s paired focus and Bisca’s focus";
            case CELESTIAL_SPIRIT -> "Leo and Aquarius keys (kept in inventory)";
            case SEITH_MAGIC -> "Bickslow’s soul dolls";
            case EDOLAS_STAVES -> "Mystogan’s Edolas staves";
            case GRAVITY_SWORD -> "Archenemy";
            default -> "No equipment required";
        };
    }

    @Override
    public Component getNarrationMessage() {
        if (school == null)
            return Component.literal(
                    "Magnolia Guild Ledger. "
                            + path(tab)
                            + ". Select a school to inspect its practice request.");
        String techniques =
                school.starterDefs().stream()
                        .map(m -> Component.translatableWithFallback(m.translationKey(), m.title()).getString())
                        .collect(java.util.stream.Collectors.joining(" and "));
        String step =
                switch (page) {
                    case SIGN ->
                            waiting
                                    ? "Checking enrollment."
                                    : "Confirm binding to this school or go back.";
                    case RECEIPT -> "Enrollment confirmed. Practice request.";
                    default -> "Practice preview available.";
                };
        return Component.literal(
                path(school.path)
                        + ". "
                        + com.arcaneguilds.magic.MagicKits.role(school.id).label
                        + ". "
                        + school.title().getString()
                        + ". "
                        + school.character
                        + ". "
                        + techniques
                        + ". "
                        + com.arcaneguilds.core.KeyText.local(school.help)
                        + " "
                        + gear()
                        + ". "
                        + step);
    }

    private School bound() {
        return ClientPayloads.state.getBoolean("practice")
                ? null
                : School.find(ClientPayloads.state.getString("school"));
    }

    @Override
    protected void init() {
        w = Math.min(width - 12, 490);
        h = Math.min(height - 8, 260);
        x = (width - w) / 2;
        y = (height - h) / 2;
        compact = w < 410;
        list = compact ? w - 20 : 124;
        if (page == Page.SIGN) {
            button(
                    "Back",
                    x + 10,
                    y + h - 26,
                    66,
                    () -> change(compact ? Page.DETAILS : Page.BROWSE));
            button(
                    waiting ? "Checking enrollment…" : "Confirm Binding",
                    x + w - 150,
                    y + h - 26,
                    140,
                    () -> {
                        if (!waiting) {
                            waiting = true;
                            retry = clock + 60;
                            ClientPayloads.intent("bind", school.id);
                            rebuildWidgets();
                        }
                    });
            return;
        }
        if (page == Page.RECEIPT) {
            button("Done", x + w - 84, y + h - 26, 74, this::onClose);
            return;
        }
        if (page != Page.DETAILS) {
            int n = 0;
            for (var p : School.Path.values()) {
                int wide = (w - 20) / School.Path.values().length;
                button(
                        (p == tab ? "• " : "") + path(p),
                        x + 10 + n++ * wide,
                        y + 29,
                        wide,
                        () -> {
                            tab = p;
                            school = null;
                            preview = -100;
                            scroll = 0;
                            change(Page.BROWSE);
                        });
            }
            var shown = tabSchools();
            int vis = visibleRows();
            boolean scrolled = shown.size() > vis;
            int rowWide = scrolled ? list - 16 : list;
            scroll = Math.clamp(scroll, 0, Math.max(0, shown.size() - vis));
            int row = y + (compact ? 62 : 68);
            for (int i = scroll; i < Math.min(shown.size(), scroll + vis); i++) {
                var s = shown.get(i);
                button(
                        (s == school ? "› " : "") + s.title().getString(),
                        x + (compact ? 10 : 12),
                        row,
                        rowWide,
                        16,
                        () -> pick(s));
                row += 17;
            }
            if (scrolled) {
                if (scroll > 0)
                    button("▲", x + 12 + rowWide + 2, y + 68, 14, 16, () -> {
                        scroll--;
                        rebuildWidgets();
                    });
                if (scroll + vis < shown.size())
                    button("▼", x + 12 + rowWide + 2, y + 68 + (vis - 1) * 17, 14, 16, () -> {
                        scroll++;
                        rebuildWidgets();
                    });
            }
        }
        button(
                page == Page.DETAILS ? "Back" : "Not now",
                x + 10,
                y + h - 23,
                65,
                () -> {
                    if (page == Page.DETAILS) change(Page.BROWSE);
                    else onClose();
                });
        if (page == Page.BROWSE) button(Component.translatable("armour.arcaneguilds.tab").getString(),
                x + 81, y + h - 23, 65, () -> minecraft.setScreen(PlayerMenuScreen.openArmour(this)));
        button(
                reduced() ? "Motion: low" : "Motion: full",
                x + w - 95,
                y + 5,
                85,
                () -> {
                    LedgerEffects.setLow(!reduced());
                    rebuildWidgets();
                });
        if (school != null && (!compact || page == Page.DETAILS)) {
            if (bound() == null) {
                boolean activeTrial = ClientPayloads.state.getBoolean("practice")
                        && school == School.find(ClientPayloads.state.getString("school"));
                int tryWide = compact ? 42 : 48;
                button(
                        activeTrial ? "End Try" : "Try",
                        x + w - 175 - tryWide - 4,
                        y + h - 23,
                        tryWide,
                        () -> {
                            ClientPayloads.intent(activeTrial ? "leave_try" : "try", activeTrial ? "" : school.id);
                            onClose();
                        });
            }
            button(
                    "Practice Preview",
                    x + w - 175,
                    y + h - 23,
                    72,
                    () -> {
                        preview = clock;
                    });
            button(
                    bound() == null
                            ? "Sign the Ledger"
                            : ClientPayloads.state.getInt("pending") != 0
                                    ? "Claim gear"
                                    : "Enrollment",
                    x + w - 101,
                    y + h - 23,
                    91,
                    () -> {
                        if (bound() == null) change(Page.SIGN);
                        else if (ClientPayloads.state.getInt("pending") != 0)
                            ClientPayloads.intent("claim", "");
                        else {
                            school = bound();
                            change(Page.RECEIPT);
                        }
                    });
            button(
                    stats ? "Hide costs" : "Costs",
                    x + w - 64,
                    y + (compact || page == Page.DETAILS ? 32 : 54),
                    52,
                    () -> {
                        stats = !stats;
                        rebuildWidgets();
                    });
        }
    }

    private boolean reduced() {
        return LedgerEffects.low();
    }

    void ack(boolean reply) {
        if (waiting && (reply || bound() != null)) {
            waiting = false;
            if (bound() != null) {
                school = bound();
                change(Page.RECEIPT);
            } else rebuildWidgets();
        }
    }

    private java.util.List<School> tabSchools() {
        return java.util.Arrays.stream(School.values()).filter(s -> !s.lostMagic && s.path == tab).toList();
    }

    private int visibleRows() {
        return Math.max(1, (h - 32 - 68) / 17);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (page == Page.BROWSE && tabSchools().size() > visibleRows()) {
            scroll = Math.clamp(scroll + (dy < 0 ? 1 : -1), 0, Math.max(0, tabSchools().size() - visibleRows()));
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    @Override
    public void tick() {
        clock++;
        if (waiting && clock >= retry) {
            ClientPayloads.intent("state", "");
            retry = clock + 60;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (page == Page.SIGN && !waiting) {
            change(compact ? Page.DETAILS : Page.BROWSE);
            return;
        }
        super.onClose();
    }

    private void wrap(GuiGraphics g, String s, int left, int top, int wide, int color) {
        g.drawWordWrap(font, Component.literal(s), left, top, wide, color);
    }

    private static final int INK = 0xff2a1d15, MUTED = 0xff6b4a2e, ACCENT = 0xff8a412e,
            FRAME = 0xff8a6a44, SHEET = 0xfff4e4c2, STRIP = 0xffdcbd84;

    /** A framed sheet of lighter paper; returns the top of its body, under an optional header strip. */
    private int panel(GuiGraphics g, int x0, int y0, int x1, int y1, String header) {
        g.fill(x0, y0, x1, y1, FRAME);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, SHEET);
        if (header == null) return y0 + 6;
        g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 13, STRIP);
        g.fill(x0 + 1, y0 + 13, x1 - 1, y0 + 14, FRAME);
        g.drawString(font, header, x0 + 6, y0 + 4, INK, false);
        return y0 + 18;
    }

    private void big(GuiGraphics g, String s, int left, int top, boolean centred) {
        g.pose().pushPose();
        g.pose().translate(left - (centred ? font.width(s) * 3 / 4 : 0), top, 0);
        g.pose().scale(1.5f, 1.5f, 1f);
        g.drawString(font, s, 0, 0, INK, false);
        g.pose().popPose();
    }

    /** Word-wraps with measured lines; returns the y under the last line. */
    private int lines(GuiGraphics g, String s, int left, int top, int wide, int color, boolean centred) {
        for (var line : font.split(Component.literal(s), wide)) {
            int lx = centred ? left + (wide - font.width(line)) / 2 : left;
            g.drawString(font, line, lx, top, color, false);
            top += 10;
        }
        return top;
    }

    static String role(com.arcaneguilds.magic.kit.MoveDef d) {
        if (d == null || d.role() == null) return "";
        return switch (d.role()) {
            case SINGLE_TARGET -> "Single target";
            case AOE -> "Area";
            case DEFENSIVE -> "Defensive";
        };
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        g.blit(ArcaneGuilds.id("textures/gui/magnolia.png"), x, y, w, h, 0, 0, 480, 256, 480, 256);
        g.drawString(font, "Magnolia Guild Ledger", x + 12, y + 10, 0xffffe3ac, true);
        int pb = y + h - 29;
        g.fill(x + 8, pb + 1, x + w - 8, pb + 2, FRAME);
        com.arcaneguilds.magic.kit.MoveDef hoveredMove = null;
        int hoverLeft = 0, hoverRight = 0, hoverTop = 0;
        if (page == Page.SIGN || page == Page.RECEIPT) {
            int left = x + 17, wide = w - 34;
            int top = panel(g, x + 8, y + 28, x + w - 8, pb - 3, page == Page.SIGN ? "Sign your enrollment" : "Enrolled in Magnolia");
            if (page == Page.RECEIPT) {
                int sx = x + w - 40, sy = top + 18;
                g.fill(sx - 14, sy - 14, sx + 14, sy + 13, 0xff914833);
                g.fill(sx - 10, sy - 16, sx + 10, sy + 15, 0xff914833);
                g.drawCenteredString(font, "FC", sx, sy - 4, 0xffffdf95);
            }
            big(g, school.title().getString(), left, top + 4, false);
            g.drawString(font, path(school.path) + " magic, as used by " + school.character, left, top + 22, MUTED, false);
            lines(
                    g,
                    page == Page.SIGN
                            ? "Your magic is yours for life. " + gear() + ". Your guild membership is kept."
                            : "Practice request: "
                                    + com.arcaneguilds.core.KeyText.local(school.help)
                                    + " Cast ["
                                    + ClientEvents.glyph(ClientEvents.CAST)
                                    + "]. "
                                    + (ClientPayloads.state.getInt("pending") != 0
                                            ? "Make inventory space and use /ledger claim."
                                            : "Try it in a clear lane away from other players."),
                    left,
                    top + 40,
                    wide - 40,
                    INK,
                    false);
        } else {
            if (page != Page.DETAILS && !compact)
                panel(g, x + 8, y + 50, x + list + 16, pb - 3,
                        switch (tab) {
                            case CASTER -> "Cast from yourself";
                            case HOLDER -> "Cast through equipment";
                            case TRANSFORMATION -> "Take on a form";
                            case MISC -> "Magic that fits no element";
                        });
            if (!compact || page == Page.DETAILS) {
                // Evan (Dec 9): on the details page the school list is hidden, so the panel takes the full width.
                boolean full = compact || page == Page.DETAILS;
                int px0 = full ? x + 8 : x + list + 22, px1 = x + w - 8,
                        pt = full ? y + 28 : y + 50, pbot = pb - 3;
                int left = px0 + 8, wide = px1 - px0 - 16;
                if (school == null) {
                    panel(g, px0, pt, px1, pbot, null);
                    int mid = (pt + pbot) / 2 - 24;
                    big(g, "Choose your magic", px0 + (px1 - px0) / 2, mid, true);
                    lines(g, "Pick a school on the left to read about it. Try it first, then sign the ledger when you know what kind of mage you want to be.",
                            left + 10, mid + 22, wide - 20, MUTED, true);
                } else {
                    int top = panel(g, px0, pt, px1, pbot, null);
                    big(g, school.title().getString(), left, top, false);
                    g.drawString(font, path(school.path) + " magic, as used by " + school.character,
                            left, top + (compact ? 14 : 16), MUTED, false);
                    // Right after the big title, left of the Hide costs button; skipped when there's no room.
                    roleChip(g, school, left + font.width(school.title().getString()) * 3 / 2 + 8, top + 1, px1 - 84);
                    int ty = top + (compact ? 25 : 30);
                    g.fill(left, ty, px1 - 8, ty + 1, FRAME);
                    ty += compact ? 3 : 5;
                    g.drawString(font, "Starter moves", left, ty, ACCENT, false);
                    ty += compact ? 10 : 12;
                    int idx = 0;
                    int rowH = compact ? 12 : 14;
                    int rowStep = compact ? 13 : 16;
                    for (var move : school.starterDefs()) {
                        boolean rowHover = benchHoverSlot == idx
                                || (mx >= left && mx <= px1 - 8 && my >= ty && my <= ty + rowH);
                        g.fill(left, ty, px1 - 8, ty + rowH, FRAME);
                        g.fill(left + 1, ty + 1, px1 - 9, ty + rowH - 1, rowHover ? 0xffffebbc : 0xffeed7af);
                        g.fill(left + 2, ty + 2, left + 4, ty + rowH - 2, ACCENT);
                        g.drawString(font, Component.translatableWithFallback(move.translationKey(), move.title()),
                                left + 8, ty + (compact ? 2 : 3), INK, false);
                        String r = stats ? com.arcaneguilds.magic.Power.shown(move.cost()) + " Mana, " + com.arcaneguilds.magic.progress.Mastery.cooldownTicks(move, 1) + " ticks" : role(move);
                        g.drawString(font, r, px1 - 12 - font.width(r), ty + (compact ? 2 : 3), MUTED, false);
                        if (rowHover && hoveredMove == null) {
                            hoveredMove = move;
                            hoverLeft = left;
                            hoverRight = px1 - 8;
                            hoverTop = ty;
                        }
                        ty += rowStep;
                        idx++;
                    }
                    int bottomLimit = pbot - 14;
                    int availH = bottomLimit - (ty + 2);
                    int chartRadius = availH >= 64 ? 23 : (availH >= 48 ? 17 : (availH >= 34 ? 12 : 0));
                    int textWide = chartRadius > 0 ? Math.max(80, wide - (chartRadius * 2 + 34)) : wide;
                    int afterHelp = lines(g, com.arcaneguilds.core.KeyText.local(school.help) + roleEdge(school), left, ty + (compact ? 2 : 4), textWide, INK, false);
                    if (chartRadius > 0) {
                        int chartCx = px1 - 12 - chartRadius - 12;
                        int chartCy = (ty + 2 + bottomLimit) / 2;
                        StatShapeWidget.render(
                                g, font, chartCx, chartCy, chartRadius,
                                school.id, com.arcaneguilds.magic.progress.Stats.weightsFor(school),
                                mx, my, hoveredMove == null);
                    }
                    String cast = "Cast [" + ClientEvents.glyph(ClientEvents.CAST) + "]  •  "
                            + (school.path == School.Path.TRANSFORMATION
                                    ? "Exit [" + ClientEvents.glyph(ClientEvents.EXIT) + "]"
                                    : school.path == School.Path.HOLDER ? gear() : "Item-free");
                    if (pbot - 12 > Math.max(afterHelp - 1, ty + 2)) g.drawString(font, cast, left, pbot - 12, MUTED, false);
                }
            }
        }
        // Screen.render draws a background before its children; keep our authored paper visible.
        for (var child : children()) if (child instanceof net.minecraft.client.gui.components.Renderable widget) widget.render(g, mx, my, partial);
        if (hoveredMove != null && school != null)
            renderMoveHoverCard(g, hoveredMove, hoverLeft, hoverRight, hoverTop, partial);
    }

    private void renderMoveHoverCard(
            GuiGraphics g,
            com.arcaneguilds.magic.kit.MoveDef move,
            int anchorLeft,
            int anchorRight,
            int anchorTop,
            float partial) {
        String title = Component.translatableWithFallback(move.translationKey(), move.title()).getString();
        String roleLabel = role(move);
        String meta = moveDamageLabel(move) + " · " + com.arcaneguilds.magic.Power.shown(move.cost()) + " Mana · " + com.arcaneguilds.magic.progress.Mastery.cooldownTicks(move, 1) + "t";
        int panelW = 48, panelH = 34, panelGap = 3;
        int stripW = panelW * 3 + panelGap * 2;
        int cardW = Math.min(width - 8, Math.max(stripW + 12,
                Math.max(font.width(title) + font.width(roleLabel) + 20, font.width(meta) + 12)));
        int cardH = 6 + 11 + 10 + 4 + panelH + 11 + 5;
        int cx = Math.clamp((anchorLeft + anchorRight - cardW) / 2, 4, Math.max(4, width - cardW - 4));
        int cy = anchorTop + 16;
        if (cy + cardH > height - 4) cy = anchorTop - cardH - 2;
        cy = Math.clamp(cy, 4, Math.max(4, height - cardH - 4));

        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(cx, cy, cx + cardW, cy + cardH, FRAME);
        g.fill(cx + 1, cy + 1, cx + cardW - 1, cy + cardH - 1, SHEET);
        g.fill(cx + 1, cy + 1, cx + cardW - 1, cy + 13, STRIP);
        g.fill(cx + 1, cy + 13, cx + cardW - 1, cy + 14, FRAME);
        g.fill(cx + 2, cy + 2, cx + 4, cy + 12, ACCENT);
        g.drawString(font, title, cx + 7, cy + 3, INK, false);
        g.drawString(font, roleLabel, cx + cardW - 6 - font.width(roleLabel), cy + 3, MUTED, false);
        g.drawString(font, meta, cx + 6, cy + 17, MUTED, false);

        var art = ArcaneGuilds.id("textures/gui/" + school.name().toLowerCase(java.util.Locale.ROOT) + ".png");
        int beat = Math.clamp((clock - preview) / 15, 0, 2);
        boolean playing = !reduced() && clock - preview >= 0 && clock - preview < 45;
        int sx = cx + (cardW - stripW) / 2;
        int sy = cy + 29;
        String[] labels = {"Tell", "Move", "Result"};
        for (int i = 0; i < 3; i++) {
            int xx = sx + i * (panelW + panelGap);
            boolean active = playing && beat == i;
            int lift = active ? (int) (2 * Math.sin(Math.PI * ((clock - preview) % 15 + partial) / 15)) : 0;
            g.fill(xx - 1, sy - 1 - lift, xx + panelW + 1, sy + panelH + 1 - lift, active ? 0xff985a31 : 0xffb79970);
            g.blit(art, xx, sy - lift, panelW, panelH, i * 48, 0, 48, 34, 144, 34);
            g.drawString(font, labels[i], xx, sy + panelH + 3, MUTED, false);
        }
        g.pose().popPose();
    }

    static String moveDamageLabel(com.arcaneguilds.magic.kit.MoveDef d) {
        if (d.damage() <= 0) return "Defense";
        var b = d.behavior();
        // Step 2.8: shown x display_scale (12 reads 120).
        int scale = com.arcaneguilds.magic.Power.config().displayScale();
        int perHit = (int) Math.round(d.damage() * scale);
        return switch (b.type()) {
            case com.arcaneguilds.magic.kit.KnownBehaviors.BIND -> {
                int dur = Math.max(1, b.integer("duration_ticks", 20));
                int interval = Math.max(1, b.integer("interval_ticks", 20));
                int hits = (dur - 1) / interval + 1;
                yield hits > 1 ? (perHit * hits) + " dmg (" + perHit + "x" + hits + ")" : perHit + " dmg";
            }
            case com.arcaneguilds.magic.kit.KnownBehaviors.PROJECTILE -> {
                int hits = b.integer("max_hits_per_target", 0);
                yield hits > 1 ? (perHit * hits) + " dmg (" + perHit + "x" + hits + ")" : perHit + " dmg";
            }
            case com.arcaneguilds.magic.kit.KnownBehaviors.FORM -> {
                int hits = Math.max(1, b.integer("combo_hits", 1));
                yield hits > 1 ? (perHit * hits) + " dmg (" + perHit + "x" + hits + ")" : perHit + " dmg";
            }
            case com.arcaneguilds.magic.kit.KnownBehaviors.LANE -> {
                int follow = (int) Math.round(b.num("follow_up_damage", 0) * scale);
                yield follow > 0 ? (perHit + follow) + " dmg (" + perHit + "+" + follow + ")" : perHit + " dmg";
            }
            default -> perHit + " dmg";
        };
    }
}
