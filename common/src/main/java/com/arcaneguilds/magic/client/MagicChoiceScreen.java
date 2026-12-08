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
    private int clock, preview = -100, retry, scroll;
    private int x, y, w, h, list;
    private boolean compact;

    public MagicChoiceScreen() {
        super(Component.literal("Magnolia Guild Ledger"));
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
                school.moves.stream()
                        .map(m -> m.display().getString())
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
                        + school.title().getString()
                        + ". "
                        + school.character
                        + ". "
                        + techniques
                        + ". "
                        + school.help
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
        list = compact ? w - 20 : 116;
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
            int row = y + 62;
            for (int i = scroll; i < Math.min(shown.size(), scroll + vis); i++) {
                var s = shown.get(i);
                button(
                        (s == school ? "› " : "") + s.title().getString(),
                        x + 10,
                        row,
                        rowWide,
                        16,
                        () -> pick(s));
                row += 17;
            }
            if (scrolled) {
                if (scroll > 0)
                    button("▲", x + 10 + rowWide + 2, y + 62, 14, 16, () -> {
                        scroll--;
                        rebuildWidgets();
                    });
                if (scroll + vis < shown.size())
                    button("▼", x + 10 + rowWide + 2, y + 62 + (vis - 1) * 17, 14, 16, () -> {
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
                    x + w - 65,
                    y + (compact ? 26 : 49),
                    55,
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
        return java.util.Arrays.stream(School.values()).filter(s -> s.path == tab).toList();
    }

    private int visibleRows() {
        return Math.max(1, (h - 26 - 62) / 17);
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

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        g.blit(ArcaneGuilds.id("textures/gui/magnolia.png"), x, y, w, h, 0, 0, 480, 256, 480, 256);
        int ink = 0xff38271d;
        g.drawString(font, "Magnolia Guild Ledger", x + 12, y + 10, 0xffffe3ac, true);
        if (page == Page.SIGN || page == Page.RECEIPT) {
            if (page == Page.RECEIPT) {
                int sx = x + w - 45, sy = y + 62;
                g.fill(sx - 14, sy - 14, sx + 14, sy + 13, 0xff914833);
                g.fill(sx - 10, sy - 16, sx + 10, sy + 15, 0xff914833);
                g.drawCenteredString(font, "FC", sx, sy - 4, 0xffffdf95);
            }
            g.drawString(
                    font,
                    page == Page.SIGN ? "Sign your enrollment" : "◆  Enrolled in Magnolia",
                    x + 17,
                    y + 52,
                    ink,
                    false);
            g.drawString(
                    font,
                    path(school.path) + "  /  " + school.title().getString(),
                    x + 17,
                    y + 72,
                    ink,
                    false);
            wrap(
                    g,
                    page == Page.SIGN
                            ? "This binds your school. "
                                    + gear()
                                    + ". Your guild membership is preserved."
                            : "Practice request: "
                                    + school.help
                                    + " Cast ["
                                    + ClientEvents.glyph(ClientEvents.CAST)
                                    + "]. "
                                    + (ClientPayloads.state.getInt("pending") != 0
                                            ? "Make inventory space and use /ledger claim."
                                            : "Try it in a clear lane away from other players."),
                    x + 17,
                    y + 94,
                    w - 45,
                    ink);
        } else {
            if (page != Page.DETAILS && !compact)
                g.fill(
                        x + 8,
                        y + 60,
                        x + list + 12,
                        y + 63 + 17 * Math.min(tabSchools().size(), visibleRows()),
                        0xffab8459);
            if (page != Page.DETAILS)
                g.drawString(
                        font,
                        switch (tab) {
                            case CASTER -> "Cast from yourself";
                            case HOLDER -> "Cast through equipment";
                            case TRANSFORMATION -> "Take on a form";
                            case MISC -> "Magic that fits no element";
                        },
                        x + 11,
                        y + 51,
                        ink,
                        false);
            if (!compact || page == Page.DETAILS) {
                int left = compact ? x + 15 : x + list + 24,
                        top = y + (compact ? 32 : 69),
                        wide = x + w - left - 15;
                if (school == null)
                    wrap(
                            g,
                            "Welcome to Magnolia. Sign the ledger when you know what kind of mage"
                                    + " you want to be. Choose a request slip to inspect it.",
                            left,
                            top + 12,
                            wide,
                            ink);
                else {
                    g.drawString(font, school.character, left, top, ink, false);
                    int ty = top + 13;
                    for (var move : school.moves) {
                        g.drawString(font, move.display(), left, ty, 0xff704326, false);
                        ty += 10;
                    }
                    wrap(
                            g,
                            stats
                                    ? school.moves.stream()
                                            .map(
                                                    m ->
                                                            m.cost
                                                                    + " Ethernano / "
                                                                    + m.cooldown
                                                                    + " ticks")
                                            .collect(java.util.stream.Collectors.joining("  •  "))
                                    : school.help,
                            left,
                            ty + 2,
                            wide,
                            ink);
                    int by = y + h - (compact ? 69 : 82);
                    if (by > ty + 22) {
                        g.drawString(
                                font,
                                "Cast ["
                                        + ClientEvents.glyph(ClientEvents.CAST)
                                        + "]  •  "
                                        + (school.path == School.Path.TRANSFORMATION
                                                ? "Exit ["
                                                        + ClientEvents.glyph(ClientEvents.EXIT)
                                                        + "]"
                                                : school.path == School.Path.HOLDER
                                                        ? gear()
                                                        : "Item-free"),
                                left,
                                by - 12,
                                ink,
                                false);
                        var art =
                                ArcaneGuilds.id(
                                        "textures/gui/"
                                                + school.name().toLowerCase(java.util.Locale.ROOT)
                                                + ".png");
                        int beat = Math.clamp((clock - preview) / 15, 0, 2);
                        boolean playing =
                                !reduced() && clock - preview >= 0 && clock - preview < 45;
                        for (int i = 0; i < 3; i++) {
                            int xx = left + i * (wide / 3), yy = by;
                            boolean active = playing && beat == i;
                            int size = Math.min(compact ? 43 : 60, wide / 3 - 4),
                                    height = (int) (size * .65);
                            int lift =
                                    active
                                            ? (int)
                                                    (3
                                                            * Math.sin(
                                                                    Math.PI
                                                                            * ((clock - preview)
                                                                                            % 15
                                                                                    + partial)
                                                                            / 15))
                                            : 0;
                            g.fill(
                                    xx - 1,
                                    yy - 1 - lift,
                                    xx + size + 1,
                                    yy + height + 1 - lift,
                                    active ? 0xff985a31 : 0xffb79970);
                            g.blit(art, xx, yy - lift, size, height, i * 48, 0, 48, 34, 144, 34);
                            g.drawString(
                                    font,
                                    new String[] {"Tell", "Move", "Result"}[i],
                                    xx,
                                    yy + height + 1,
                                    ink,
                                    false);
                        }
                    }
                }
            }
        }
        // Screen.render draws a background before its children; keep our authored paper visible.
        for (var child : children()) if (child instanceof net.minecraft.client.gui.components.Renderable widget) widget.render(g, mx, my, partial);
    }
}
