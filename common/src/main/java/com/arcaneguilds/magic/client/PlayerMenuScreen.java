package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.PersonalBests;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Step 2.5: the player menu on K, in the spirit of Dragon Block C (Evan, Dec 8). A mage's magic is
 * fixed after the first pick, so after it K opens this menu instead of the Ledger. Five tabs; parts
 * that later steps fill say so. Parchment and ink like the Ledger: no drop shadow under dark ink,
 * every string measured (see {@link MenuLayout}).
 */
public final class PlayerMenuScreen extends Screen {
    public enum Tab {
        CHARACTER("Character"),
        TECHNIQUES("Techniques"),
        FORMS("Forms"),
        ARSENAL("Arsenal"),
        RECORDS("Records");

        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    static final int INK = 0xff2a1d15, MUTED = 0xff6b4a2e, ACCENT = 0xff8a412e,
            FRAME = 0xff8a6a44, SHEET = 0xfff4e4c2, STRIP = 0xffdcbd84, ROW = 0xffeed7af;

    private Tab tab = Tab.CHARACTER;
    private int x, y, w, h;
    private boolean compact;

    public PlayerMenuScreen() {
        super(Component.literal("Mage Record"));
    }

    /** Look-dev bench only: opens straight at one tab. */
    static PlayerMenuScreen benchPreview(Tab tab) {
        var s = new PlayerMenuScreen();
        s.tab = tab;
        return s;
    }

    private static CompoundTag state() {
        return ClientPayloads.state;
    }

    private School school() {
        return School.find(state().getString("school"));
    }

    @Override
    protected void init() {
        var f = MenuLayout.frame(width, height);
        x = f.x();
        y = f.y();
        w = f.w();
        h = f.h();
        compact = f.compact();
        // Ask for fresh numbers (records change on hits without a sync of their own).
        if (!AutoBench.running()) ClientPayloads.intent("state", "");
        Tab[] tabs = Tab.values();
        int[] widths = MenuLayout.tabWidths(w - 20, tabs.length);
        int tx = x + 10;
        for (int i = 0; i < tabs.length; i++) {
            Tab t = tabs[i];
            addRenderableWidget(new ParchmentButton(tx, y + 26, widths[i], 18,
                    (t == tab ? "• " : "") + t.label, t == tab, () -> {
                        tab = t;
                        rebuildWidgets();
                    }));
            tx += widths[i];
        }
        addRenderableWidget(new ParchmentButton(x + w - 70, y + h - 23, 60, 18, "Close", false, this::onClose));
        if (tab == Tab.CHARACTER && state().getInt("pending") != 0) {
            addRenderableWidget(new ParchmentButton(x + 10, y + h - 23, 84, 18, "Claim gear", false,
                    () -> ClientPayloads.intent("claim", "")));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        g.blit(ArcaneGuilds.id("textures/gui/magnolia.png"), x, y, w, h, 0, 0, 480, 256, 480, 256);
        var school = school();
        String title = school == null ? "Mage Record" : "Mage Record · " + school.title().getString();
        g.drawString(font, MenuLayout.fit(title, w - 24, font::width), x + 12, y + 9, 0xffffe3ac, true);
        int top = y + 48, bottom = y + h - 29;
        g.fill(x + 8, bottom + 1, x + w - 8, bottom + 2, FRAME);
        Component tooltip = null;
        if (school == null) {
            panel(g, x + 8, top, x + w - 8, bottom - 3, null);
            centred(g, "Pick your magic first: sign the Magnolia Guild Ledger.", (top + bottom) / 2 - 4, INK);
        } else {
            tooltip = switch (tab) {
                case CHARACTER -> character(g, school, top, bottom - 3, mx, my);
                case TECHNIQUES -> techniques(g, school, top, bottom - 3, mx, my);
                case FORMS -> forms(g, school, top, bottom - 3);
                case ARSENAL -> arsenal(g, school, top, bottom - 3);
                case RECORDS -> records(g, top, bottom - 3);
            };
        }
        // Screen.render would paint a background over the paper; draw only the widgets.
        for (var child : children()) if (child instanceof Renderable r) r.render(g, mx, my, partial);
        if (tooltip != null) g.renderTooltip(font, tooltip, mx, my);
    }

    // ---------------------------------------------------------------- tabs

    private Component character(GuiGraphics g, School school, int top, int bottom, int mx, int my) {
        var s = state();
        int lv = Math.max(1, s.getInt("level"));
        int prestige = Math.max(0, s.getInt("prestige"));
        MageRank rank = MageRank.forLevel(lv);
        int modelW = compact ? 0 : 92;
        if (modelW > 0) {
            panel(g, x + 8, top, x + 8 + modelW, bottom, null);
            if (minecraft != null && minecraft.player != null) {
                InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 12, top + 6, x + 4 + modelW, bottom - 18,
                        Math.max(20, (bottom - top) / 3), 0.0625f, mx, my, minecraft.player);
                String name = MenuLayout.fit(minecraft.player.getGameProfile().getName(), modelW - 8, font::width);
                g.drawString(font, name, x + 8 + (modelW - font.width(name)) / 2, bottom - 13, INK, false);
            }
        }
        int px0 = x + 8 + (modelW > 0 ? modelW + 4 : 0), px1 = x + w - 8;
        panel(g, px0, top, px1, bottom, null);
        int left = px0 + 8, room = px1 - 8 - left;
        // Rank seal chip, then "Lv 63 · B II", the rank title and the XP bar.
        g.fill(left, top + 6, left + 12, top + 18, INK);
        g.fill(left + 1, top + 7, left + 11, top + 17, rank.color);
        g.drawString(font, rank.letter, left + 6 - font.width(rank.letter) / 2, top + 8, INK, false);
        String label = MageRank.formatLabel(lv, prestige) + "   " + rank.title;
        g.drawString(font, MenuLayout.fit(label, room - 16, font::width), left + 16, top + 8, INK, false);
        float xpFrac = Math.clamp(s.getFloat("xp_frac"), 0f, 1f);
        g.fill(left, top + 21, left + room, top + 24, 0xffc9ad7c);
        g.fill(left, top + 21, left + (int) (room * xpFrac), top + 24, rank.color);
        int chartR = compact || room < 230 ? 0 : 30;
        int statRoom = chartR > 0 ? room - (chartR * 2 + 26) : room;
        int colW = MenuLayout.statColumn(statRoom, 10, 40);
        Component tip = null;
        Stat[] all = Stat.values();
        int sy0 = top + 30;
        for (int i = 0; i < all.length; i++) {
            int col = i & 1, row = i >> 1;
            int sx = left + col * (colW + 10), sy = sy0 + row * 12;
            int val = ClientPayloads.syncedStat(all[i]);
            boolean hover = mx >= sx && mx < sx + colW && my >= sy - 1 && my < sy + 10;
            if (hover) {
                g.fill(sx - 1, sy - 1, sx + colW, sy + 10, 0x40ffffff);
                tip = Component.literal(Stats.describe(all[i], val));
            }
            statDot(g, sx, sy + 1, all[i].color);
            String num = Integer.toString(val);
            String name = MenuLayout.fit(all[i].title, colW - 12 - font.width(num) - 4, font::width);
            g.drawString(font, name, sx + 9, sy, INK, false);
            g.drawString(font, num, sx + colW - font.width(num), sy, INK, false);
        }
        if (chartR > 0) {
            int cx = left + room - chartR - 10, cy = sy0 + chartR + 4;
            StatShapeWidget.render(g, font, cx, cy, chartR, school.id, Stats.weightsFor(school), mx, my, tip == null);
        }
        int y2 = sy0 + 4 * 12 + 6;
        String hp = minecraft != null && minecraft.player != null
                ? "Health " + Math.round(minecraft.player.getHealth()) + " / " + Math.round(minecraft.player.getMaxHealth())
                : "";
        String mana = "Ethernano " + (int) s.getFloat("mana") + " / " + (int) s.getFloat("max");
        String clashes = "Clashes won " + s.getInt("clashes_won");
        for (String line : new String[] {hp, mana, clashes}) {
            if (line.isEmpty() || y2 + 9 > bottom - 4) continue;
            g.drawString(font, MenuLayout.fit(line, room, font::width), left, y2, MUTED, false);
            y2 += 11;
        }
        return tip;
    }

    private Component techniques(GuiGraphics g, School school, int top, int bottom, int mx, int my) {
        int top2 = panel(g, x + 8, top, x + w - 8, bottom, "Starter moves");
        int left = x + 16, room = w - 32;
        Component tip = null;
        int cy = top2;
        for (var m : school.starterDefs()) {
            if (cy + 30 > bottom - 14) break;
            boolean hover = mx >= left && mx < left + room && my >= cy && my < cy + 28;
            g.fill(left, cy, left + room, cy + 28, FRAME);
            g.fill(left + 1, cy + 1, left + room - 1, cy + 27, hover ? 0xffffebbc : ROW);
            g.fill(left + 2, cy + 2, left + 4, cy + 26, ACCENT);
            String name = Component.translatableWithFallback(m.translationKey(), m.title()).getString();
            String role = MagicChoiceScreen.role(m);
            g.drawString(font, MenuLayout.fit(name, room - 16 - font.width(role) - 8, font::width), left + 8, cy + 4, INK, false);
            g.drawString(font, role, left + room - 6 - font.width(role), cy + 4, MUTED, false);
            String meta = meta(m);
            g.drawString(font, MenuLayout.fit(meta, room - 14, font::width), left + 8, cy + 16, MUTED, false);
            if (hover) tip = Component.literal(name + ": " + meta);
            cy += 32;
        }
        var def = MagicKits.active().schools().get(school.id);
        int pool = def == null ? 0 : def.poolMoves().size();
        // Never name the future pool before it can be learned (Evan, Dec 6): only how many there are.
        String more = pool > 0
                ? pool + " more moves to learn. Learning arrives in step 2.7, the 4-move loadout in 2.6."
                : "More moves to learn arrive in step 2.7, the 4-move loadout in 2.6.";
        for (String line : MenuLayout.wrap(more, room, font::width)) {
            if (cy + 9 > bottom - 4) break;
            g.drawString(font, line, left, cy + 2, MUTED, false);
            cy += 10;
        }
        return tip;
    }

    private Component forms(GuiGraphics g, School school, int top, int bottom) {
        int top2 = panel(g, x + 8, top, x + w - 8, bottom, "Forms");
        int left = x + 16, room = w - 32, cy = top2;
        List<MoveDef> forms = new ArrayList<>();
        for (var m : school.starterDefs())
            if (KnownBehaviors.FORM.equals(m.behavior().type())) forms.add(m);
        for (var m : forms) {
            if (cy + 26 > bottom - 30) break;
            g.fill(left, cy, left + room, cy + 24, FRAME);
            g.fill(left + 1, cy + 1, left + room - 1, cy + 23, ROW);
            g.fill(left + 2, cy + 2, left + 4, cy + 22, ACCENT);
            String name = Component.translatableWithFallback(m.translationKey(), m.title()).getString();
            boolean held = m.behavior().flag("persist", true);
            String kind = held ? "Partial form · usable now" : "Attack form · usable now";
            g.drawString(font, MenuLayout.fit(name, room - 14, font::width), left + 8, cy + 3, INK, false);
            double drain = held ? m.behavior().num("drain_per_sec", com.arcaneguilds.magic.Casting.FORM_DRAIN) : 0;
            String meta = drain > 0 ? kind + " · drains " + PersonalBests.format(drain) + " Ethernano/s" : kind;
            g.drawString(font, MenuLayout.fit(meta, room - 14, font::width), left + 8, cy + 13, MUTED, false);
            cy += 28;
        }
        if (forms.isEmpty()) {
            g.drawString(font, MenuLayout.fit("This magic has no forms yet.", room, font::width), left, cy, MUTED, false);
            cy += 12;
        }
        String full = switch (school) {
            case CELESTIAL_SPIRIT -> "Star Dress: wear a Zodiac spirit's dress from Prestige III, one for each gold key you hold.";
            default -> "Full transformations that stay up while you have Ethernano unlock from Prestige I. Each one is earned in its own story quest later.";
        };
        for (String line : MenuLayout.wrap(full, room, font::width)) {
            if (cy + 9 > bottom - 4) break;
            g.drawString(font, line, left, cy + 2, MUTED, false);
            cy += 10;
        }
        return null;
    }

    private Component arsenal(GuiGraphics g, School school, int top, int bottom) {
        int top2 = panel(g, x + 8, top, x + w - 8, bottom, "Arsenal");
        int left = x + 16, room = w - 32, cy = top2;
        String what = switch (school) {
            case CELESTIAL_SPIRIT -> "Your silver and gold keys will be kept here.";
            case SWORD_MAGIC -> "Your armours and blades, Common to Legendary, will be kept here.";
            default -> "The gear and items your magic collects will be kept here.";
        };
        for (String line : MenuLayout.wrap(what + " Coming in step 2.7.", room, font::width)) {
            if (cy + 9 > bottom - 4) break;
            g.drawString(font, line, left, cy, INK, false);
            cy += 10;
        }
        return null;
    }

    private Component records(GuiGraphics g, int top, int bottom) {
        int top2 = panel(g, x + 8, top, x + w - 8, bottom, "Personal bests");
        var r = state().getCompound("records");
        var s = state();
        String[][] rows = {
            {PersonalBests.Kind.BIGGEST_HIT.label, PersonalBests.format(r.getFloat("biggest_hit"))},
            {PersonalBests.Kind.STRONGEST_STRUGGLE.label, PersonalBests.format(r.getFloat("strongest_struggle"))},
            {PersonalBests.Kind.CLASHES_MINUTE.label, Integer.toString(r.getInt("most_clashes_minute"))},
            {PersonalBests.Kind.BOSSES.label, Integer.toString(r.getInt("bosses_defeated"))},
            {PersonalBests.Kind.HIGHEST_LEVEL.label, Integer.toString(Math.max(Math.max(1, r.getInt("highest_level")), s.getInt("level")))},
            {"Clashes won", Integer.toString(s.getInt("clashes_won"))},
        };
        int left = x + 16, room = w - 32, cy = top2;
        for (int i = 0; i < rows.length; i++) {
            if (cy + 12 > bottom - 24) break;
            if ((i & 1) == 0) g.fill(left - 2, cy - 2, left + room + 2, cy + 10, 0x30dcbd84);
            String val = rows[i][1];
            g.drawString(font, MenuLayout.fit(rows[i][0], room - font.width(val) - 10, font::width), left, cy, INK, false);
            g.drawString(font, val, left + room - font.width(val), cy, INK, false);
            cy += 13;
        }
        String later = "Combinations found arrive in step 2.12, Unison Raids in 2.13.";
        for (String line : MenuLayout.wrap(later, room, font::width)) {
            if (cy + 9 > bottom - 4) break;
            g.drawString(font, line, left, cy + 4, MUTED, false);
            cy += 10;
        }
        return null;
    }

    /** "14 dmg · 8 Ethernano · 1 s cooldown"; forms say "Form" instead of a damage number. */
    static String meta(MoveDef m) {
        boolean form = KnownBehaviors.FORM.equals(m.behavior().type()) && m.damage() <= 0;
        String head = form ? "Form" : MagicChoiceScreen.moveDamageLabel(m);
        int cd = m.cooldownTicks();
        String tail = cd <= 0 ? "no cooldown" : PersonalBests.format(cd / 20.0) + " s cooldown";
        return head + " · " + m.cost() + " Ethernano · " + tail;
    }

    // ---------------------------------------------------------------- drawing helpers

    /** A framed sheet; returns the top of its body (under an optional header strip). */
    private int panel(GuiGraphics g, int x0, int y0, int x1, int y1, String header) {
        g.fill(x0, y0, x1, y1, FRAME);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, SHEET);
        if (header == null) return y0 + 6;
        g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 13, STRIP);
        g.fill(x0 + 1, y0 + 13, x1 - 1, y0 + 14, FRAME);
        g.drawString(font, MenuLayout.fit(header, x1 - x0 - 12, font::width), x0 + 6, y0 + 4, INK, false);
        return y0 + 18;
    }

    private void centred(GuiGraphics g, String text, int cy, int color) {
        var lines = MenuLayout.wrap(text, w - 40, font::width);
        int yy = cy - (lines.size() - 1) * 5;
        for (String line : lines) {
            g.drawString(font, line, x + (w - font.width(line)) / 2, yy, color, false);
            yy += 10;
        }
    }

    /** The coloured stat pip used next to dark-ink stat names (Evan, Dec 9: readable labels). */
    static void statDot(GuiGraphics g, int x, int y, int color) {
        g.fill(x, y, x + 6, y + 6, INK);
        g.fill(x + 1, y + 1, x + 5, y + 5, color | 0xff000000);
    }

    /** The Ledger's parchment button, shared look. */
    static final class ParchmentButton extends Button {
        private final boolean selected;

        ParchmentButton(int x, int y, int w, int h, String label, boolean selected, Runnable action) {
            super(x, y, w, h, Component.literal(label), b -> action.run(), DEFAULT_NARRATION);
            this.selected = selected;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean focus = isHoveredOrFocused();
            var font = net.minecraft.client.Minecraft.getInstance().font;
            g.fill(x, y, x + w, y + h, focus ? 0xff844922 : 0xff795c40);
            g.fill(x + 1, y + 1, x + w - 1, y + h - 2, selected ? 0xffe0b96d : focus ? 0xffffebbc : 0xffeed7af);
            g.fill(x + 2, y + 2, x + 4, y + h - 3, selected ? 0xff8a412e : 0xffb68a54);
            String text = MenuLayout.fit(getMessage().getString(), w - 10, font::width);
            g.drawString(font, text, x + 4 + (w - 4 - font.width(text)) / 2, y + (h - 8) / 2, INK, false);
        }
    }
}
