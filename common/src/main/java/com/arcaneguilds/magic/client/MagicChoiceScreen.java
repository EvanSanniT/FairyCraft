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
    /** Opened during a try-out: a narrow window starts at the school's own page. */
    private boolean atTrial;
    /** The school last tried in this session. */
    private static School tried;

    public MagicChoiceScreen() {
        super(Component.literal("Rosehaven Guild Ledger"));
        if (!ClientEvents.schoolTrial()) {
            // Back from a try-out: at the school they tried, where Sign the Ledger is.
            if (tried != null && !ClientPayloads.state.getBoolean("practice") && ClientPayloads.state.getString("school").isEmpty()) {
                school = tried;
                tab = school.path;
                atTrial = true;
            }
            return;
        }
        // Trying a school out: open at it, where Sign the Ledger and End Try are.
        school = School.find(ClientPayloads.state.getString("school"));
        if (school == null) return;
        tab = school.path;
        atTrial = true;
    }

    /** Look-dev bench only: opens the Ledger preconfigured at a chosen school, page and costs toggle. */
    static MagicChoiceScreen benchPreview(School school, boolean stats, Page page) {
        return benchPreview(school, stats, page, -1);
    }

    static MagicChoiceScreen benchPreview(School school, boolean stats, Page page, int hoverSlot) {
        MagicChoiceScreen screen = new MagicChoiceScreen();
        screen.atTrial = false;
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

    /** A cooldown as players read it: "1 s", "0.8 s". */
    static String seconds(int ticks) {
        return (ticks % 20 == 0 ? Integer.toString(ticks / 20) : String.format(java.util.Locale.ROOT, "%.2f", ticks / 20.0).replaceAll("0+$", "")) + " s";
    }

    private String gear() {
        var gear = school.startGear();
        return gear.isEmpty() ? "You need no items" : "You start with " + String.join(" and ", gear);
    }

    @Override
    public Component getNarrationMessage() {
        if (school == null)
            return Component.literal(
                    "Rosehaven Guild Ledger. "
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
                        + school.style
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
        if (atTrial && compact) page = Page.DETAILS;
        atTrial = false;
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
            if (training()) button("Go to the Training Grounds", x + w - 254, y + h - 26, 164, () -> {
                onClose();
                if (minecraft.player != null) minecraft.player.connection.sendCommand("warp training");
            });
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
                            tried = school;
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

    /** True when this world has Training Grounds and the new mage's lessons wait there. */
    private static boolean training() {
        return ClientPayloads.state.getCompound("quest_next").getBoolean("training");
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
        g.drawString(font, "Rosehaven Guild Ledger", x + 12, y + 10, 0xffffe3ac, true);
        int pb = y + h - 29;
        g.fill(x + 8, pb + 1, x + w - 8, pb + 2, FRAME);
        com.arcaneguilds.magic.kit.MoveDef hoveredMove = null;
        int hoverLeft = 0, hoverRight = 0, hoverTop = 0;
        if (page == Page.SIGN || page == Page.RECEIPT) {
            int left = x + 17, wide = w - 34;
            int top = panel(g, x + 8, y + 28, x + w - 8, pb - 3, page == Page.SIGN ? "Sign your enrollment" : "Enrolled in Rosehaven");
            if (page == Page.RECEIPT) {
                int sx = x + w - 40, sy = top + 18;
                g.fill(sx - 14, sy - 14, sx + 14, sy + 13, 0xff914833);
                g.fill(sx - 10, sy - 16, sx + 10, sy + 15, 0xff914833);
                g.drawCenteredString(font, "FC", sx, sy - 4, 0xffffdf95);
            }
            big(g, school.title().getString(), left, top + 4, false);
            g.drawString(font, path(school.path) + " magic: " + school.style, left, top + 22, MUTED, false);
            lines(
                    g,
                    page == Page.SIGN
                            ? "This is the magic you will learn and grow with. " + gear() + "."
                            : "Practice request: "
                                    + com.arcaneguilds.core.KeyText.local(school.help)
                                    + " Cast ["
                                    + ClientEvents.glyph(ClientEvents.CAST)
                                    + "]. "
                                    + (ClientPayloads.state.getInt("pending") != 0
                                            ? "Make inventory space and use /ledger claim."
                                            : training()
                                                    ? "Try it on the Training Grounds, where your first lessons are."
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
                    g.drawString(font, MenuLayout.fit(path(school.path) + " magic: " + school.style,
                            Math.max(60, wide - 58), font::width),
                            left, top + (compact ? 14 : 16), MUTED, false);
                    // Right after the big title, left of the Hide costs button; skipped when there's no room.
                    roleChip(g, school, left + font.width(school.title().getString()) * 3 / 2 + 8, top + 1, px1 - 84);
                    int ty = top + (compact ? 25 : 29);
                    String roleLine = Component.translatableWithFallback("school.role." + school.id.replace(':', '.'), "").getString();
                    if (!roleLine.isEmpty()) {
                        g.drawString(font, MenuLayout.fit(roleLine, wide, font::width), left, ty, ACCENT, false);
                        ty += compact ? 9 : 11;
                    }
                    g.fill(left, ty, px1 - 8, ty + 1, FRAME);
                    ty += compact ? 3 : 4;
                    g.drawString(font, "Starter moves", left, ty, ACCENT, false);
                    ty += compact ? 9 : 11;
                    int idx = 0;
                    int rowH = compact ? 12 : 14;
                    int rowStep = compact ? 13 : 16;
                    com.arcaneguilds.magic.client.fx.SchoolFx schoolFx = MagicFx.school(school.id);
                    for (var move : school.starterDefs()) {
                        boolean rowHover = benchHoverSlot == idx
                                || (mx >= left && mx <= px1 - 8 && my >= ty && my <= ty + rowH);
                        g.fill(left, ty, px1 - 8, ty + rowH, FRAME);
                        g.fill(left + 1, ty + 1, px1 - 9, ty + rowH - 1, rowHover ? 0xffffebbc : 0xffeed7af);
                        g.fill(left + 2, ty + 2, left + 4, ty + rowH - 2, 0xff000000 | schoolFx.edge);
                        drawShapeIcon(g, move.shape(), left + 7, ty + (rowH - 8) / 2, schoolFx.primary, schoolFx.edge);
                        String r = stats ? com.arcaneguilds.magic.Power.shown(move.cost()) + " Mana, " + seconds(com.arcaneguilds.magic.progress.Mastery.cooldownTicks(move, 1)) : role(move);
                        int rw = font.width(r);
                        int nameRoom = Math.max(40, (px1 - 12 - rw - 6) - (left + 18));
                        g.drawString(font, MenuLayout.fit(
                                Component.translatableWithFallback(move.translationKey(), move.title()).getString(),
                                nameRoom, font::width), left + 18, ty + (compact ? 2 : 3), INK, false);
                        g.drawString(font, r, px1 - 12 - rw, ty + (compact ? 2 : 3), MUTED, false);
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
                    String help = com.arcaneguilds.core.KeyText.local(school.help) + roleEdge(school);
                    int chartRadius = availH >= 64 ? 22 : (availH >= 48 ? 16 : (availH >= 34 ? 11 : 0));
                    int stageW = (!compact && availH >= 36 && wide >= 220) ? 72 : 0;
                    int rightReserve = (chartRadius > 0 ? chartRadius * 2 + 36 : 0) + (stageW > 0 ? stageW + 8 : 0);
                    // On small windows the help text needs the whole width; without it the last lines left the panel.
                    if (rightReserve > 0 && ty + (compact ? 2 : 4) + 10 * font.split(
                            Component.literal(help), Math.max(80, wide - rightReserve)).size() > pbot) {
                        chartRadius = 0;
                        stageW = 0;
                        rightReserve = 0;
                    }
                    int textWide = rightReserve > 0 ? Math.max(80, wide - rightReserve) : wide;
                    int afterHelp = lines(g, help, left, ty + (compact ? 2 : 4), textWide, INK, false);
                    if (chartRadius > 0) {
                        int chartCx = px1 - 12 - chartRadius - 10;
                        int chartCy = (ty + 2 + bottomLimit) / 2;
                        StatShapeWidget.render(
                                g, font, chartCx, chartCy, chartRadius,
                                school.id, com.arcaneguilds.magic.progress.Stats.weightsFor(school),
                                mx, my, hoveredMove == null);
                        if (stageW > 0) {
                            var previewMove = hoveredMove != null ? hoveredMove
                                    : school.starterDefs().isEmpty() ? null : school.starterDefs().get(0);
                            int stageH = Math.min(38, availH - 4);
                            int stageX = chartCx - chartRadius - 22 - stageW;        // clear of the FOC and SPD labels
                            int stageY = chartCy - stageH / 2;
                            if (previewMove != null && stageX >= left + textWide + 2)
                                drawMiniPreview(g, previewMove, stageX, stageY, stageW, stageH, schoolFx, partial);
                        }
                    }
                    String cast = "Cast [" + ClientEvents.glyph(ClientEvents.CAST) + "]  •  "
                            + (school.path == School.Path.TRANSFORMATION
                                    ? "Transform [" + ClientEvents.glyph(ClientEvents.EXIT) + "]"
                                    : school.path == School.Path.HOLDER ? "Draw an item [" + ClientEvents.glyph(ClientEvents.ITEM) + "]" : "Item-free");
                    if (pbot - 12 > Math.max(afterHelp - 1, ty + 2))
                        g.drawString(font, MenuLayout.fit(cast, wide, font::width), left, pbot - 12, MUTED, false);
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
        String meta = moveDamageLabel(move) + " · " + com.arcaneguilds.magic.Power.shown(move.cost()) + " Mana · " + seconds(com.arcaneguilds.magic.progress.Mastery.cooldownTicks(move, 1));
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

    /** Small 8x8 pixel-art shape icon matching a starter move's geometry. */
    private static void drawShapeIcon(GuiGraphics g, com.arcaneguilds.magic.kit.MoveShape shape, int x, int y, int primaryRgb, int edgeRgb) {
        int c = 0xff000000 | primaryRgb;
        int e = 0xff000000 | edgeRgb;
        g.fill(x, y, x + 8, y + 8, 0xc01a1410);
        if (shape == null) {
            g.fill(x + 2, y + 2, x + 6, y + 6, c);
            return;
        }
        switch (shape) {
            case BOLT -> {
                g.fill(x + 1, y + 3, x + 5, y + 5, e);
                g.fill(x + 4, y + 2, x + 7, y + 6, c);
            }
            case STRIKE -> {
                for (int i = 0; i < 6; i++) g.fill(x + 1 + i, y + 6 - i, x + 2 + i, y + 7 - i, i >= 3 ? c : e);
            }
            case CONE -> {
                g.fill(x + 1, y + 3, x + 3, y + 5, e);
                g.fill(x + 3, y + 2, x + 5, y + 6, c);
                g.fill(x + 5, y + 1, x + 7, y + 7, c);
            }
            case LANE -> {
                g.fill(x + 1, y + 2, x + 7, y + 6, e);
                g.fill(x + 1, y + 3, x + 7, y + 5, c);
            }
            case BURST -> {
                g.fill(x + 2, y + 1, x + 6, y + 7, e);
                g.fill(x + 1, y + 2, x + 7, y + 6, e);
                g.fill(x + 2, y + 2, x + 6, y + 6, c);
            }
            case RAIN -> {
                g.fill(x + 1, y + 1, x + 2, y + 4, c);
                g.fill(x + 3, y + 3, x + 5, y + 6, c);
                g.fill(x + 6, y + 1, x + 7, y + 5, e);
            }
            case WALL -> {
                g.fill(x + 2, y + 1, x + 6, y + 7, e);
                g.fill(x + 3, y + 2, x + 5, y + 6, c);
            }
            case SHIELD -> {
                g.fill(x + 1, y + 1, x + 7, y + 5, e);
                g.fill(x + 2, y + 2, x + 6, y + 5, c);
                g.fill(x + 2, y + 5, x + 6, y + 6, e);
                g.fill(x + 3, y + 6, x + 5, y + 7, c);
            }
            case ARMOR -> {
                g.fill(x + 1, y + 1, x + 7, y + 3, c);
                g.fill(x + 2, y + 3, x + 6, y + 7, e);
                g.fill(x + 3, y + 3, x + 5, y + 5, c);
            }
            case SUMMON -> {
                g.fill(x + 2, y + 1, x + 6, y + 3, c);
                g.fill(x + 3, y + 3, x + 5, y + 7, e);
                g.fill(x + 1, y + 4, x + 7, y + 5, c);
            }
        }
    }

    /** Lightweight looping mini stage showing a starter move's own silhouette and school palette. */
    private void drawMiniPreview(GuiGraphics g, com.arcaneguilds.magic.kit.MoveDef move, int x0, int y0, int pw, int ph,
                                 com.arcaneguilds.magic.client.fx.SchoolFx fx, float partial) {
        g.fill(x0, y0, x0 + pw, y0 + ph, FRAME);
        g.fill(x0 + 1, y0 + 1, x0 + pw - 1, y0 + ph - 1, 0xff1d1824);
        int floorY = y0 + ph - 6;
        g.fill(x0 + 1, floorY, x0 + pw - 1, y0 + ph - 1, 0xff2b2435);
        int primary = 0xff000000 | fx.primary;
        int edge = 0xff000000 | fx.edge;
        int core = 0xff000000 | MagicFx.tint(move, clock);
        // Caster silhouette (left) and target silhouette (right)
        int cx = x0 + 9, cy = floorY - 12;
        g.fill(cx, cy, cx + 4, cy + 4, 0xffd9d0be);
        g.fill(cx - 1, cy + 4, cx + 5, floorY, 0xff706580);
        int tx = x0 + pw - 13, ty = floorY - 12;
        g.fill(tx, ty, tx + 4, ty + 4, 0xffa85a5a);
        g.fill(tx - 1, ty + 4, tx + 5, floorY, 0xff6b3a3a);
        // Loop 0..1 every 36 ticks; clean mid-frame still under reduced motion.
        double t = reduced() ? 0.55 : (((clock + partial) % 36.0) / 36.0);
        int sx = cx + 6, sy = cy + 6, ex = tx - 2;
        int px = sx + (int) Math.round((ex - sx) * Math.min(1.0, t * 1.15));
        switch (move.shape() == null ? com.arcaneguilds.magic.kit.MoveShape.BOLT : move.shape()) {
            case BOLT, LANE -> {
                g.fill(sx, sy - 1, Math.min(ex, px + 3), sy + 2, edge);
                g.fill(Math.max(sx, px - 6), sy, Math.min(ex, px + 4), sy + 1, primary);
                if (t > 0.7) g.fill(tx - 2, sy - 4, tx + 6, sy + 4, 0x80000000 | (core & 0xffffff));
            }
            case RAIN -> {
                for (int i = 0; i < 3; i++) {
                    double rt = (t + i * 0.22) % 1.0;
                    int rx = x0 + 20 + i * 14 + (int) (rt * 8);
                    int ry = y0 + 5 + (int) (rt * (floorY - y0 - 8));
                    g.fill(rx, ry, rx + 2, ry + 5, i == 1 ? primary : edge);
                }
            }
            case BURST, CONE -> {
                int r = (int) (3 + Math.sin(t * Math.PI) * 11);
                int bx = move.shape() == com.arcaneguilds.magic.kit.MoveShape.BURST ? tx + 2 : sx + r;
                g.fill(bx - r, sy - r / 2, bx + r, sy + r / 2, 0x90000000 | (edge & 0xffffff));
                g.fill(bx - r / 2, sy - r / 3, bx + r / 2, sy + r / 3, primary);
            }
            case WALL, SHIELD -> {
                int wh = (int) (4 + Math.min(1.0, t * 2.0) * 12);
                int wx = cx + 10;
                g.fill(wx, floorY - wh, wx + 4, floorY, edge);
                g.fill(wx + 1, floorY - wh + 1, wx + 3, floorY - 1, primary);
            }
            case STRIKE -> {
                int s = (int) (t * 14);
                g.fill(tx - 6 + s / 2, ty + s / 2, tx - 3 + s / 2, ty + 8 + s / 3, primary);
                g.fill(tx - 5 + s / 2, ty + 1 + s / 2, tx - 4 + s / 2, ty + 7 + s / 3, core);
            }
            default -> {
                int r = 3 + (int) (Math.sin(t * Math.PI * 2) * 2);
                g.fill(cx + 8 - r, cy + 4 - r, cx + 8 + r, cy + 4 + r, edge);
                g.fill(cx + 10, cy + 2, cx + 13, cy + 5, primary);
            }
        }
        String tag = MenuLayout.fit(move.title(), pw - 4, font::width);
        g.pose().pushPose();
        g.pose().translate(x0 + 2, y0 + 2, 0);
        g.pose().scale(0.6f, 0.6f, 1f);
        g.drawString(font, tag, 0, 0, 0xfff3e8cc, false);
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
